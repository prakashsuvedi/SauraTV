package com.example.data.network

import com.example.data.model.ChannelEntity
import com.example.data.model.ContentSourceType
import com.example.data.model.MaturityRating
import com.example.data.model.VerificationStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

data class IptvOrgSyncReport(
    val channels: List<ChannelEntity>,
    val totalRawStreams: Int,
    val genreCounts: Map<String, Int>,
    val errorMessage: String? = null
)

/**
 * Fetches structured free-to-air & FAST live TV metadata from the open iptv-org JSON API
 * (`channels.json` + `streams.json`), filters out NSFW/closed/blocked-proxy entries,
 * and maps thousands of legal streams into Vyora TV sequential genres & country buckets.
 */
class IptvOrgApiService(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(28, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun fetchLiveTvMegaCatalog(
        maxChannels: Int = 7500
    ): IptvOrgSyncReport = withContext(Dispatchers.IO) {
        try {
            val m3uChannels = runCatching { fetchAndParseM3uStream(INDEX_M3U_URL, maxChannels) }
                .getOrDefault(emptyList())
            if (m3uChannels.isNotEmpty()) {
                val counts = m3uChannels.groupingBy { it.category }.eachCount()
                return@withContext IptvOrgSyncReport(
                    channels = m3uChannels,
                    totalRawStreams = m3uChannels.size,
                    genreCounts = counts
                )
            }

            val (channelsJson, streamsJson) = coroutineScope {
                val cDeferred = async { fetchJsonString(CHANNELS_URL) }
                val sDeferred = async { fetchJsonString(STREAMS_URL) }
                cDeferred.await() to sDeferred.await()
            }

            if (channelsJson.isBlank() || streamsJson.isBlank()) {
                return@withContext IptvOrgSyncReport(
                    channels = emptyList(),
                    totalRawStreams = 0,
                    genreCounts = emptyMap(),
                    errorMessage = "Empty response from IPTV-Org catalog API."
                )
            }

            val parsed = parseAndJoinCatalog(channelsJson, streamsJson, maxChannels)
            val counts = parsed.first.groupingBy { it.category }.eachCount()
            IptvOrgSyncReport(
                channels = parsed.first,
                totalRawStreams = parsed.second,
                genreCounts = counts
            )
        } catch (e: Exception) {
            IptvOrgSyncReport(
                channels = emptyList(),
                totalRawStreams = 0,
                genreCounts = emptyMap(),
                errorMessage = e.localizedMessage ?: "Failed to sync IPTV-Org directory"
            )
        }
    }

    private fun fetchAndParseM3uStream(url: String, maxChannels: Int): List<ChannelEntity> {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "VyoraTV/2.0 (Android IPTV Discovery)")
            .get()
            .build()
        httpClient.newCall(req).execute().use { res ->
            if (!res.isSuccessful) return emptyList()
            val body = res.body ?: return emptyList()
            return parseM3uReader(body.charStream().buffered(), maxChannels)
        }
    }

    internal fun parseM3uReader(reader: java.io.BufferedReader, maxChannels: Int): List<ChannelEntity> {
        val seenUrls = HashSet<String>()
        val candidates = ArrayList<Pair<Int, ChannelEntity>>(maxChannels.coerceAtLeast(250))
        var pendingMeta = ""
        reader.forEachLine { rawLine ->
            val line = rawLine.trim()
            if (line.startsWith("#EXTINF:", ignoreCase = true)) {
                pendingMeta = line
            } else if (line.startsWith("https://", ignoreCase = true) && pendingMeta.isNotEmpty()) {
                val meta = pendingMeta
                pendingMeta = ""
                if (isBlockedProxyOrAdult(line, meta)) return@forEachLine
                if (!seenUrls.add(line)) return@forEachLine

                val title = meta.substringAfterLast(',').trim().ifBlank { "Live Channel" }.take(96)
                if (isBlockedProxyOrAdult(title, "")) return@forEachLine

                val tvgId = Regex("""tvg-id="([^"]*)"""").find(meta)?.groupValues?.getOrNull(1).orEmpty()
                val logo = Regex("""tvg-logo="([^"]*)"""").find(meta)?.groupValues?.getOrNull(1)
                    ?.takeIf { it.startsWith("https://", true) }.orEmpty()
                val group = Regex("""group-title="([^"]*)"""").find(meta)?.groupValues?.getOrNull(1).orEmpty()

                val rawCats = group.split(";").map { it.trim() }.filter { it.isNotEmpty() }
                val countryRaw = tvgId.substringAfterLast('.', "").uppercase()
                    .takeIf { it.length == 2 } ?: "GL"
                val (countryCode, countryName, flagEmoji) = countryMeta(countryRaw)
                val mappedCategory = mapIptvCategory(rawCats, title)
                val language = inferLanguage(countryCode, title)
                val priority = computePriorityScore(countryCode, mappedCategory, "HD", language)
                val genres = buildList {
                    add(mappedCategory)
                    add("Live TV")
                    if (language.contains("Hindi", true)) add("Hindi")
                    rawCats.forEach { normalizeSingleCategory(it)?.let { n -> add(n) } }
                }.distinct().joinToString(",")

                candidates += priority to ChannelEntity(
                    id = "iptvorg_${shortHash(tvgId.ifBlank { line })}",
                    name = title,
                    countryCode = countryCode,
                    countryName = countryName,
                    flagEmoji = flagEmoji,
                    category = mappedCategory,
                    streamUrl = line,
                    lyngsatPageUrl = "https://iptv-org.github.io/",
                    logoUrl = logo,
                    language = language,
                    audioLanguages = language,
                    maturityRating = if (mappedCategory == "Kids") MaturityRating.G.code else MaturityRating.PG.code,
                    isFeatured = priority >= 80,
                    verificationStatus = VerificationStatus.VERIFIED.name,
                    sourceOrigin = "IPTV-Org FTA",
                    sourceType = ContentSourceType.LIVE_TV.name,
                    durationLabel = "LIVE",
                    creatorHandle = countryName,
                    description = "Free-to-air $mappedCategory channel from $countryName ($language)",
                    isPublished = true,
                    qualityLabel = "HD",
                    ratingScore = if (priority >= 80) 4.6f else 4.3f,
                    reviewCount = 45 + (priority / 2),
                    genresCsv = genres,
                    xmltvChannelId = tvgId,
                    probeSummary = "IPTV-Org FTA • HD"
                )
            } else if (!line.startsWith("#")) {
                pendingMeta = ""
            }
        }
        return candidates
            .sortedByDescending { it.first }
            .map { it.second }
            .take(maxChannels.coerceAtLeast(100))
    }

    internal fun parseAndJoinCatalog(
        channelsJson: String,
        streamsJson: String,
        maxChannels: Int = 2500
    ): Pair<List<ChannelEntity>, Int> {
        val channelsArray = json.parseToJsonElement(channelsJson).jsonArray
        val streamsArray = json.parseToJsonElement(streamsJson).jsonArray

        val channelMetaById = HashMap<String, JsonObject>(channelsArray.size)
        for (elem in channelsArray) {
            val obj = elem as? JsonObject ?: continue
            val id = obj["id"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            if (id.isBlank()) continue
            if (obj["is_nsfw"]?.jsonPrimitive?.booleanOrNull == true) continue
            if (!obj["closed"]?.jsonPrimitive?.contentOrNull.isNullOrBlank()) continue
            channelMetaById[id] = obj
        }

        val seenUrls = HashSet<String>()
        val seenChannelIds = HashSet<String>()
        val priorScore = mutableListOf<Pair<Int, ChannelEntity>>()

        for (elem in streamsArray) {
            val st = elem as? JsonObject ?: continue
            val chId = st["channel"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val url = st["url"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            if (chId.isBlank() || !url.startsWith("https://", ignoreCase = true)) continue

            val status = st["status"]?.jsonPrimitive?.contentOrNull?.lowercase().orEmpty()
            if (status.contains("blocked") || status.contains("error") || status.contains("timeout")) continue
            if (isBlockedProxyOrAdult(url, chId)) continue
            if (!seenUrls.add(url)) continue

            val meta = channelMetaById[chId] ?: continue
            if (!seenChannelIds.add(chId)) continue

            val name = meta["name"]?.jsonPrimitive?.contentOrNull?.trim()
                ?.ifBlank { st["title"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty() }
                .orEmpty()
            if (name.isBlank() || isBlockedProxyOrAdult(name, "")) continue

            val countryRaw = meta["country"]?.jsonPrimitive?.contentOrNull?.trim()?.uppercase()
                ?.ifBlank { "GL" } ?: "GL"
            val (countryCode, countryName, flagEmoji) = countryMeta(countryRaw)

            val rawCats = meta["categories"] as? JsonArray
            val catNames = rawCats?.mapNotNull { it.jsonPrimitive.contentOrNull?.trim() }.orEmpty()
            val mappedCategory = mapIptvCategory(catNames, name)
            val quality = st["quality"]?.jsonPrimitive?.contentOrNull?.trim()?.ifBlank { "HD" } ?: "HD"
            val network = meta["network"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val website = meta["website"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val language = inferLanguage(countryCode, name)

            val priority = computePriorityScore(countryCode, mappedCategory, quality, language)
            val genres = buildList {
                add(mappedCategory)
                add("Live TV")
                if (language.contains("Hindi", true)) add("Hindi")
                catNames.forEach { raw ->
                    val normalized = normalizeSingleCategory(raw)
                    if (normalized != null) add(normalized)
                }
            }.distinct().joinToString(",")

            val entity = ChannelEntity(
                id = "iptvorg_${shortHash(chId)}",
                name = name.take(96),
                countryCode = countryCode,
                countryName = countryName,
                flagEmoji = flagEmoji,
                category = mappedCategory,
                streamUrl = url,
                lyngsatPageUrl = website.ifBlank { "https://iptv-org.github.io/" },
                logoUrl = "",
                language = language,
                audioLanguages = language,
                maturityRating = if (mappedCategory == "Kids") MaturityRating.G.code else MaturityRating.PG.code,
                isFeatured = priority >= 80,
                verificationStatus = VerificationStatus.VERIFIED.name,
                sourceOrigin = if (network.isNotBlank()) network.take(48) else "IPTV-Org FTA",
                sourceType = ContentSourceType.LIVE_TV.name,
                durationLabel = "LIVE",
                creatorHandle = network.ifBlank { countryName },
                description = "Free-to-air $mappedCategory channel from $countryName ($language)",
                isPublished = true,
                qualityLabel = quality.take(12),
                ratingScore = if (priority >= 80) 4.6f else 4.3f,
                reviewCount = 45 + (priority / 2),
                genresCsv = genres,
                xmltvChannelId = chId,
                probeSummary = "IPTV-Org FTA • $quality"
            )
            priorScore += priority to entity
        }

        val sorted = priorScore
            .sortedByDescending { it.first }
            .map { it.second }
            .take(maxChannels.coerceAtLeast(100))

        return sorted to streamsArray.size
    }

    private fun fetchJsonString(url: String): String {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "VyoraTV/2.0 (Android IPTV Discovery)")
            .get()
            .build()
        httpClient.newCall(req).execute().use { res ->
            if (!res.isSuccessful) {
                throw IllegalStateException("HTTP ${res.code} fetching $url")
            }
            return res.body?.string().orEmpty()
        }
    }

    private fun computePriorityScore(
        countryCode: String,
        category: String,
        quality: String,
        language: String
    ): Int {
        var score = 20
        if (countryCode in setOf("np", "in", "us", "gb", "uk", "ca", "au")) score += 35
        if (countryCode == "np" || countryCode == "in") score += 12
        if (language.contains("Nepali", true) || language.contains("Hindi", true) || language.contains("English", true)) score += 20
        if (category in setOf("Sports", "News", "Movies", "Entertainment", "Comedy", "Infotainment", "Kids", "Devotional")) score += 15
        if (quality.contains("1080", true) || quality.contains("720", true) || quality.contains("4k", true)) score += 10
        return score
    }

    private fun normalizeSingleCategory(raw: String): String? = when (raw.trim().lowercase()) {
        "sports", "sport" -> "Sports"
        "news" -> "News"
        "entertainment", "general" -> "Entertainment"
        "comedy" -> "Comedy"
        "movies", "classic" -> "Movies"
        "documentary", "science", "education", "culture", "travel", "lifestyle" -> "Infotainment"
        "kids", "animation" -> "Kids"
        "music" -> "Music"
        "religious" -> "Devotional"
        else -> null
    }

    private fun mapIptvCategory(rawCats: List<String>, title: String): String {
        val cats = rawCats.map { it.lowercase() }
        val t = title.lowercase()
        return when {
            cats.any { it.contains("sport") } || t.contains("sport") || t.contains("cricket") -> "Sports"
            cats.any { it == "comedy" } || t.contains("comedy") -> "Comedy"
            cats.any { it == "news" || it == "business" || it == "legislative" } -> "News"
            cats.any { it == "movies" } || t.contains("cinema") || t.contains("movie") -> "Movies"
            cats.any { it == "animation" } -> "Animated"
            cats.any { it == "kids" || it == "family" } -> "Kids"
            cats.any { it == "documentary" || it == "science" || it == "education" || it == "culture" } -> "Infotainment"
            cats.any { it == "music" } -> "Music"
            cats.any { it == "religious" } -> "Devotional"
            cats.any { it == "classic" } -> "Classic"
            else -> "Entertainment"
        }
    }

    private fun inferLanguage(countryCode: String, name: String): String {
        val lower = name.lowercase()
        return when {
            lower.contains("nepali") || lower.contains("kantipur") || lower.contains("himalaya") ||
                lower.contains("nepal") || countryCode == "np" -> "Nepali"
            lower.contains("hindi") || lower.contains("bhojpuri") || lower.contains("punjabi") -> "Hindi"
            lower.contains("marathi") -> "Marathi"
            lower.contains("bengali") || lower.contains("bangla") -> "Bengali"
            lower.contains("tamil") -> "Tamil"
            lower.contains("telugu") -> "Telugu"
            lower.contains("kannada") -> "Kannada"
            lower.contains("malayalam") -> "Malayalam"
            lower.contains("gujarati") -> "Gujarati"
            lower.contains("odia") -> "Odia"
            lower.contains("assam") -> "Assamese"
            countryCode == "in" -> "Hindi / Indian"
            countryCode in setOf("us", "gb", "uk", "ca", "au", "nz", "ie", "sg") -> "English"
            countryCode == "fr" -> "French"
            countryCode == "de" || countryCode == "at" -> "German"
            countryCode == "es" || countryCode == "mx" || countryCode == "ar" -> "Spanish"
            countryCode == "jp" -> "Japanese"
            countryCode == "kr" -> "Korean"
            else -> "Global"
        }
    }

    private fun isBlockedProxyOrAdult(url: String, idOrName: String): Boolean {
        val combined = "${url.lowercase()} ${idOrName.lowercase()}"
        val blocked = listOf(
            "xxx", "adult", "porn", "erotic", "nsfw", "18+",
            "jmp2.uk", "ustvgo", "123tv", "cricfree", "vipleague",
            "vipbox", "streameast", "crichd", "apsattv"
        )
        return blocked.any { combined.contains(it) }
    }

    private fun countryMeta(codeUpper: String): Triple<String, String, String> = when (codeUpper) {
        "IN" -> Triple("in", "India", "🇮🇳")
        "US" -> Triple("us", "United States", "🇺🇸")
        "GB", "UK" -> Triple("gb", "United Kingdom", "🇬🇧")
        "CA" -> Triple("ca", "Canada", "🇨🇦")
        "AU" -> Triple("au", "Australia", "🇦🇺")
        "DE" -> Triple("de", "Germany", "🇩🇪")
        "FR" -> Triple("fr", "France", "🇫🇷")
        "JP" -> Triple("jp", "Japan", "🇯🇵")
        "KR" -> Triple("kr", "South Korea", "🇰🇷")
        "ES" -> Triple("es", "Spain", "🇪🇸")
        "IT" -> Triple("it", "Italy", "🇮🇹")
        "BR" -> Triple("br", "Brazil", "🇧🇷")
        "AE" -> Triple("ae", "UAE", "🇦🇪")
        "QA" -> Triple("qa", "Qatar", "🇶🇦")
        "NP" -> Triple("np", "Nepal", "🇳🇵")
        "SG" -> Triple("sg", "Singapore", "🇸🇬")
        else -> Triple(codeUpper.lowercase(), codeUpper, "🌐")
    }

    private fun shortHash(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return digest.take(6).joinToString("") { "%02x".format(it) }
    }

    companion object {
        const val INDEX_M3U_URL = "https://iptv-org.github.io/iptv/index.m3u"
        const val CHANNELS_URL = "https://iptv-org.github.io/api/channels.json"
        const val STREAMS_URL = "https://iptv-org.github.io/api/streams.json"
    }
}
