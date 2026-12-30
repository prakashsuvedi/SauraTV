package com.example.data.network

import com.example.data.model.ChannelEntity
import com.example.data.model.ContentSourceType
import com.example.data.model.MaturityRating
import com.example.data.model.VerificationStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class RadioSyncSummary(
    val stations: List<ChannelEntity>,
    val errorMessage: String? = null
)

/**
 * Discovers live, legal online FM and internet radio stations from the community
 * open-data Radio Browser API (`api.radio-browser.info`) across India & Global tags.
 */
class RadioBrowserService(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(16, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
) {
    private val json = Json { ignoreUnknownKeys = true }

    private val mirrors = listOf(
        "https://de1.api.radio-browser.info",
        "https://nl1.api.radio-browser.info",
        "https://at1.api.radio-browser.info"
    )

    suspend fun fetchStarterAndRegionalStations(limitPerRegion: Int = 350): RadioSyncSummary =
        withContext(Dispatchers.IO) {
            try {
                val results = coroutineScope {
                    listOf(
                        async { searchStations(limit = 1500) },
                        async { searchStations(countryCode = "NP", limit = 250) },
                        async { searchStations(tag = "nepali", limit = 200) },
                        async { searchStations(countryCode = "IN", limit = limitPerRegion) },
                        async { searchStations(countryCode = "US", limit = limitPerRegion) },
                        async { searchStations(countryCode = "GB", limit = 250) },
                        async { searchStations(tag = "bollywood", limit = 250) },
                        async { searchStations(tag = "hindi", limit = 250) },
                        async { searchStations(tag = "90s", limit = 300) },
                        async { searchStations(tag = "2000s", limit = 200) },
                        async { searchStations(tag = "jazz", limit = 250) },
                        async { searchStations(tag = "news", limit = 250) }
                    ).awaitAll().flatten().distinctBy { it.streamUrl }
                }
                RadioSyncSummary(
                    stations = results,
                    errorMessage = if (results.isEmpty()) "Unable to reach Radio Browser mirrors." else null
                )
            } catch (e: Exception) {
                RadioSyncSummary(
                    stations = emptyList(),
                    errorMessage = e.localizedMessage ?: "Failed to fetch live radio stations"
                )
            }
        }

    suspend fun searchStations(
        query: String = "",
        countryCode: String = "",
        tag: String = "",
        limit: Int = 60
    ): List<ChannelEntity> = withContext(Dispatchers.IO) {
        val params = buildList {
            add("hidebroken=true")
            add("order=votes")
            add("reverse=true")
            add("limit=${limit.coerceIn(10, 1500)}")
            if (query.isNotBlank()) add("name=${URLEncoder.encode(query.trim(), "UTF-8")}")
            if (countryCode.isNotBlank()) add("countrycode=${URLEncoder.encode(countryCode.trim().uppercase(), "UTF-8")}")
            if (tag.isNotBlank()) add("tag=${URLEncoder.encode(tag.trim().lowercase(), "UTF-8")}")
        }.joinToString("&")

        for (mirror in mirrors) {
            val raw = runCatching {
                val req = Request.Builder()
                    .url("$mirror/json/stations/search?$params")
                    .header("User-Agent", "VyoraTV/2.0 (Android Radio Browser)")
                    .get()
                    .build()
                httpClient.newCall(req).execute().use { res ->
                    if (!res.isSuccessful) "" else res.body?.string().orEmpty()
                }
            }.getOrDefault("")
            if (raw.startsWith("[")) {
                return@withContext parseStationsJson(raw)
            }
        }
        emptyList()
    }

    internal fun parseStationsJson(jsonText: String): List<ChannelEntity> {
        val arr = json.parseToJsonElement(jsonText).jsonArray
        val out = mutableListOf<ChannelEntity>()
        val seenUrls = HashSet<String>()

        for (elem in arr) {
            val obj = elem as? JsonObject ?: continue
            val uuid = obj["stationuuid"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val name = obj["name"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val streamUrl = obj["url_resolved"]?.jsonPrimitive?.contentOrNull?.trim()
                ?.ifBlank { obj["url"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty() }
                .orEmpty()
            if (uuid.isBlank() || name.isBlank() || !streamUrl.startsWith("https://", ignoreCase = true)) {
                continue
            }
            if (!seenUrls.add(streamUrl)) continue

            val tagsRaw = obj["tags"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            if (isAdultTag(name, tagsRaw)) continue

            val countryCode = obj["countrycode"]?.jsonPrimitive?.contentOrNull?.trim()?.lowercase()
                ?.ifBlank { "gl" } ?: "gl"
            val countryName = obj["country"]?.jsonPrimitive?.contentOrNull?.trim()
                ?.ifBlank { "Global" } ?: "Global"
            val languageRaw = obj["language"]?.jsonPrimitive?.contentOrNull?.trim()
                ?.ifBlank {
                    when (countryCode) {
                        "np" -> "Nepali"
                        "in" -> "Hindi / Indian"
                        else -> "English"
                    }
                } ?: when (countryCode) {
                    "np" -> "Nepali"
                    "in" -> "Hindi / Indian"
                    else -> "English"
                }
            val favicon = obj["favicon"]?.jsonPrimitive?.contentOrNull?.trim()
                ?.takeIf { it.startsWith("https://", true) }.orEmpty()
            val codec = obj["codec"]?.jsonPrimitive?.contentOrNull?.trim()?.uppercase()
                ?.ifBlank { "MP3" } ?: "MP3"
            val bitrate = (obj["bitrate"]?.jsonPrimitive?.intOrNull ?: 128).coerceAtLeast(32)
            val votes = (obj["votes"]?.jsonPrimitive?.intOrNull ?: 0).coerceAtLeast(0)
            val primaryGenre = inferRadioCategory(tagsRaw, name)
            val genres = buildList {
                add("Radio")
                add(primaryGenre)
                if (countryCode == "np" || languageRaw.contains("nepali", true)) add("Nepali")
                if (countryCode == "in" || languageRaw.contains("hindi", true)) add("Hindi")
                tagsRaw.split(",")
                    .map { it.trim().replaceFirstChar { c -> c.uppercase() } }
                    .filter { it.length in 2..20 }
                    .take(3)
                    .forEach { add(it) }
            }.distinct().joinToString(",")

            val homepage = obj["homepage"]?.jsonPrimitive?.contentOrNull?.trim()
                ?.ifBlank { "https://www.radio-browser.info/" }
                ?: "https://www.radio-browser.info/"

            out += ChannelEntity(
                id = "radio_${uuid.replace(Regex("[^a-zA-Z0-9_-]"), "").take(48)}",
                name = name.take(90),
                countryCode = countryCode,
                countryName = countryName,
                flagEmoji = flagForCountry(countryCode),
                category = primaryGenre,
                streamUrl = streamUrl,
                lyngsatPageUrl = homepage,
                logoUrl = favicon,
                language = languageRaw.replaceFirstChar { it.uppercase() }.take(40),
                audioLanguages = languageRaw.take(40),
                maturityRating = MaturityRating.PG.code,
                isFeatured = votes >= 150,
                verificationStatus = VerificationStatus.VERIFIED.name,
                sourceOrigin = "RADIO_BROWSER_FM",
                sourceType = ContentSourceType.RADIO_FM.name,
                durationLabel = "LIVE FM",
                creatorHandle = "$countryName • ${bitrate}kbps $codec",
                description = "Live $primaryGenre radio from $countryName${if (tagsRaw.isNotBlank()) " • $tagsRaw" else ""}".take(420),
                isPublished = true,
                qualityLabel = "${bitrate}k $codec",
                ratingScore = (4.1f + (votes.coerceAtMost(500) / 500f) * 0.8f).coerceIn(4.0f, 4.9f),
                reviewCount = votes.coerceAtLeast(15),
                genresCsv = genres,
                probeSummary = "Radio Browser • ${bitrate}kbps $codec"
            )
        }
        return out
    }

    private fun isAdultTag(name: String, tags: String): Boolean {
        val t = "$name $tags".lowercase()
        return t.contains("xxx") || t.contains("adult") || t.contains("erotic") || t.contains("nsfw")
    }

    private fun inferRadioCategory(tags: String, name: String): String {
        val text = "$tags $name".lowercase()
        return when {
            text.contains("bollywood") || text.contains("hindi") || text.contains("filmi") -> "Bollywood FM"
            text.contains("news") || text.contains("akashvani") || text.contains("bbc") -> "News"
            text.contains("sport") || text.contains("cricket") -> "Sports"
            text.contains("comedy") -> "Comedy"
            text.contains("devotional") || text.contains("bhajan") || text.contains("spiritual") -> "Devotional"
            text.contains("90s") || text.contains("retro") || text.contains("classic") -> "Retro FM"
            text.contains("lofi") || text.contains("chill") || text.contains("jazz") -> "Chill & Jazz"
            else -> "Music"
        }
    }

    private fun flagForCountry(code: String): String = when (code.lowercase()) {
        "np" -> "🇳🇵"
        "in" -> "🇮🇳"
        "us" -> "🇺🇸"
        "gb", "uk" -> "🇬🇧"
        "ca" -> "🇨🇦"
        "au" -> "🇦🇺"
        "de" -> "🇩🇪"
        "fr" -> "🇫🇷"
        "jp" -> "🇯🇵"
        "ae" -> "🇦🇪"
        else -> "📻"
    }
}
