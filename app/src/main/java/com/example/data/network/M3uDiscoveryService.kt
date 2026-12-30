package com.example.data.network

import com.example.data.model.ChannelEntity
import com.example.data.model.ContentSourceType
import com.example.data.model.MaturityRating
import com.example.data.model.VerificationStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class M3uRepoSource(
    val id: String,
    val name: String,
    val badge: String,
    val rawUrl: String,
    val description: String
)

data class M3uIndexLoadResult(
    val sourceName: String,
    val discoveredCount: Int,
    val totalIndexedCount: Int,
    val errorMessage: String? = null
)

class M3uDiscoveryService(
    private val syncService: LyngsatSyncService
) {
    private val fetchClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(18, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val indexMutex = Mutex()
    private val indexedBySource = ConcurrentHashMap<String, List<ChannelEntity>>()

    val builtInSources: List<M3uRepoSource> = listOf(
        M3uRepoSource(
            id = "iptv_org_hindi",
            name = "Hindi Live & Movies",
            badge = "HINDI",
            rawUrl = "https://iptv-org.github.io/iptv/languages/hin.m3u",
            description = "Free-to-air Hindi news, Bollywood cinema, music, and devotional channels"
        ),
        M3uRepoSource(
            id = "iptv_org_india",
            name = "India FTA",
            badge = "INDIA",
            rawUrl = "https://iptv-org.github.io/iptv/countries/in.m3u",
            description = "All verified free-to-air Indian regional and national live channels"
        ),
        M3uRepoSource(
            id = "iptv_org_english",
            name = "Global English FAST",
            badge = "ENGLISH",
            rawUrl = "https://iptv-org.github.io/iptv/languages/eng.m3u",
            description = "Free-to-air English news, movies, documentaries, and entertainment worldwide"
        ),
        M3uRepoSource(
            id = "free_tv_github",
            name = "Free-TV FTA Directory",
            badge = "FTA",
            rawUrl = "https://raw.githubusercontent.com/Free-TV/IPTV/master/playlist.m3u8",
            description = "Curated high-uptime free-to-air international TV from Free-TV/IPTV"
        ),
        M3uRepoSource(
            id = "iptv_org_us",
            name = "USA Free TV",
            badge = "USA",
            rawUrl = "https://iptv-org.github.io/iptv/countries/us.m3u",
            description = "US public broadcasters, FAST movie channels, and live news"
        ),
        M3uRepoSource(
            id = "iptv_org_uk",
            name = "UK Free TV",
            badge = "UK",
            rawUrl = "https://iptv-org.github.io/iptv/countries/uk.m3u",
            description = "UK free-to-air news, culture, and live entertainment networks"
        ),
        M3uRepoSource(
            id = "iptv_org_global",
            name = "IPTV-Org World",
            badge = "GLOBAL",
            rawUrl = "https://iptv-org.github.io/iptv/index.m3u",
            description = "Open-source global directory of public M3U8 broadcasts"
        ),
        M3uRepoSource(
            id = "iptv_org_news",
            name = "World News",
            badge = "NEWS",
            rawUrl = "https://iptv-org.github.io/iptv/categories/news.m3u",
            description = "24/7 international news & financial broadcasts"
        ),
        M3uRepoSource(
            id = "iptv_org_movies",
            name = "Public Cinema FTA",
            badge = "CINEMA",
            rawUrl = "https://iptv-org.github.io/iptv/categories/movies.m3u",
            description = "Free-to-air movie channels and classic cinema broadcasts"
        ),
        M3uRepoSource(
            id = "iptv_org_classic",
            name = "Classic Films",
            badge = "CLASSIC",
            rawUrl = "https://iptv-org.github.io/iptv/categories/classic.m3u",
            description = "Classic cinema, mystery, thriller, and vintage television broadcasts"
        ),
        M3uRepoSource(
            id = "iptv_org_sports",
            name = "Live Sports",
            badge = "SPORTS",
            rawUrl = "https://iptv-org.github.io/iptv/categories/sports.m3u",
            description = "Public sports networks, motorsport, and extreme sports feeds"
        ),
        M3uRepoSource(
            id = "iptv_org_music",
            name = "Music TV",
            badge = "MUSIC",
            rawUrl = "https://iptv-org.github.io/iptv/categories/music.m3u",
            description = "Global music video channels and live radio TV"
        ),
        M3uRepoSource(
            id = "iptv_org_doc",
            name = "Documentary",
            badge = "DOCS",
            rawUrl = "https://iptv-org.github.io/iptv/categories/documentary.m3u",
            description = "Science, nature, wildlife, and history streams"
        ),
        M3uRepoSource(
            id = "iptv_org_kids",
            name = "Kids & Edu",
            badge = "KIDS",
            rawUrl = "https://iptv-org.github.io/iptv/categories/kids.m3u",
            description = "Family-safe animation and educational broadcasts"
        ),
        M3uRepoSource(
            id = "iptv_org_classic_vod",
            name = "Comedy & Classics",
            badge = "COMEDY",
            rawUrl = "https://iptv-org.github.io/iptv/categories/comedy.m3u",
            description = "Open comedy, classic films, and entertainment broadcasts"
        ),
        M3uRepoSource(
            id = "iptv_org_animation",
            name = "Animated & Sci-Fi",
            badge = "ANIM",
            rawUrl = "https://iptv-org.github.io/iptv/categories/animation.m3u",
            description = "Open animation, sci-fi, and family cinema feeds"
        )
    )

    fun totalIndexedCount(): Int = getAllIndexedSnapshot().size

    fun loadedSourceIds(): Set<String> = indexedBySource.keys.toSet()

    fun getAllIndexedSnapshot(): List<ChannelEntity> {
        val seenUrls = HashSet<String>()
        val combined = mutableListOf<ChannelEntity>()
        indexedBySource.values.forEach { list ->
            list.forEach { ch ->
                if (seenUrls.add(ch.streamUrl)) {
                    combined += ch
                }
            }
        }
        return combined
    }

    suspend fun ensureCoreIndexLoaded(): M3uIndexLoadResult = withContext(Dispatchers.IO) {
        if (indexedBySource.isNotEmpty()) {
            return@withContext M3uIndexLoadResult(
                sourceName = "GitHub Free Stream Index",
                discoveredCount = totalIndexedCount(),
                totalIndexedCount = totalIndexedCount()
            )
        }
        indexMutex.withLock {
            if (indexedBySource.isEmpty()) {
                val primarySources = builtInSources.take(4)
                coroutineScope {
                    primarySources.map { src ->
                        async {
                            runCatching { fetchAndIndexSourceInternal(src.id, src.name, src.rawUrl) }
                        }
                    }.awaitAll()
                }
            }
        }
        val count = totalIndexedCount()
        M3uIndexLoadResult(
            sourceName = "GitHub Free Stream Index",
            discoveredCount = count,
            totalIndexedCount = count,
            errorMessage = if (count == 0) "Unable to reach GitHub M3U indexes. Check internet connection." else null
        )
    }

    suspend fun loadExpandedFastDirectory(): M3uIndexLoadResult = withContext(Dispatchers.IO) {
        val targetIds = setOf(
            "iptv_org_global",
            "free_tv_github",
            "iptv_org_news",
            "iptv_org_sports",
            "iptv_org_movies",
            "iptv_org_india",
            "iptv_org_english",
            "iptv_org_hindi"
        )
        indexMutex.withLock {
            val pendingSources = builtInSources.filter {
                it.id in targetIds && indexedBySource[it.id].isNullOrEmpty()
            }
            if (pendingSources.isNotEmpty()) {
                coroutineScope {
                    pendingSources.map { src ->
                        async {
                            runCatching { fetchAndIndexSourceInternal(src.id, src.name, src.rawUrl) }
                        }
                    }.awaitAll()
                }
            }
        }
        val count = totalIndexedCount()
        M3uIndexLoadResult(
            sourceName = "Global FAST + LyngSat M3U Directory",
            discoveredCount = count,
            totalIndexedCount = count,
            errorMessage = if (count == 0) "Unable to reach FAST M3U directory. Check internet connection." else null
        )
    }

    suspend fun loadBuiltInSource(source: M3uRepoSource): M3uIndexLoadResult = withContext(Dispatchers.IO) {
        val existing = indexedBySource[source.id]
        if (!existing.isNullOrEmpty()) {
            return@withContext M3uIndexLoadResult(
                sourceName = source.name,
                discoveredCount = existing.size,
                totalIndexedCount = totalIndexedCount()
            )
        }
        try {
            val channels = fetchAndIndexSourceInternal(source.id, source.name, source.rawUrl)
            M3uIndexLoadResult(
                sourceName = source.name,
                discoveredCount = channels.size,
                totalIndexedCount = totalIndexedCount(),
                errorMessage = if (channels.isEmpty()) "No playable streams found in ${source.name}." else null
            )
        } catch (e: Exception) {
            M3uIndexLoadResult(
                sourceName = source.name,
                discoveredCount = 0,
                totalIndexedCount = totalIndexedCount(),
                errorMessage = e.localizedMessage ?: "Failed to load ${source.name}"
            )
        }
    }

    suspend fun importPlaylistOrStreamUrl(rawInput: String): M3uIndexLoadResult = withContext(Dispatchers.IO) {
        val trimmed = rawInput.trim()
        if (!trimmed.startsWith("http://", true) && !trimmed.startsWith("https://", true)) {
            return@withContext M3uIndexLoadResult(
                sourceName = "Custom Source",
                discoveredCount = 0,
                totalIndexedCount = totalIndexedCount(),
                errorMessage = "Enter a valid http:// or https:// GitHub repo, .m3u/.m3u8, or stream URL."
            )
        }

        val normalizedUrl = normalizeGithubOrPlaylistUrl(trimmed)
        val sourceKey = "custom_${shortHash(normalizedUrl)}"

        // Direct media or embed link (single .m3u8 master, .mp4, YouTube, TikTok)
        if (isLikelySinglePlayableStream(normalizedUrl)) {
            val bodyOrPlaylist = runCatching { fetchText(normalizedUrl) }.getOrNull().orEmpty()
            // If URL ends in .m3u8, check whether it's an IPTV playlist (#EXTINF) or single media HLS master (#EXT-X-STREAM-INF / segments)
            if (bodyOrPlaylist.contains("#EXTINF:", ignoreCase = true)) {
                val parsed = parseM3uText(bodyOrPlaylist, "Custom GitHub/M3U", normalizedUrl)
                indexedBySource[sourceKey] = parsed
                return@withContext M3uIndexLoadResult(
                    sourceName = "Playlist Import",
                    discoveredCount = parsed.size,
                    totalIndexedCount = totalIndexedCount()
                )
            }
            val singleChannel = buildAdHocStreamEntity(normalizedUrl)
            indexedBySource[sourceKey] = listOf(singleChannel)
            return@withContext M3uIndexLoadResult(
                sourceName = singleChannel.name,
                discoveredCount = 1,
                totalIndexedCount = totalIndexedCount()
            )
        }

        return@withContext try {
            val parsed = fetchAndIndexSourceInternal(sourceKey, "GitHub / M3U Import", normalizedUrl)
            M3uIndexLoadResult(
                sourceName = "GitHub / M3U Import",
                discoveredCount = parsed.size,
                totalIndexedCount = totalIndexedCount(),
                errorMessage = if (parsed.isEmpty()) "No streams found at that URL." else null
            )
        } catch (e: Exception) {
            M3uIndexLoadResult(
                sourceName = "Custom Import",
                discoveredCount = 0,
                totalIndexedCount = totalIndexedCount(),
                errorMessage = e.localizedMessage ?: "Unable to fetch M3U playlist."
            )
        }
    }

    suspend fun searchIndex(
        query: String,
        sourceIdFilter: String? = null,
        limit: Int = 120
    ): Pair<Int, List<ChannelEntity>> = withContext(Dispatchers.Default) {
        val pool = if (!sourceIdFilter.isNullOrBlank()) {
            indexedBySource[sourceIdFilter].orEmpty()
        } else {
            getAllIndexedSnapshot()
        }
        val clean = query.trim()
        val matched = if (clean.isEmpty()) {
            pool
        } else {
            val tokens = clean.lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }
            pool.filter { ch ->
                tokens.all { token ->
                    ch.name.contains(token, ignoreCase = true) ||
                        ch.countryName.contains(token, ignoreCase = true) ||
                        ch.countryCode.equals(token, ignoreCase = true) ||
                        ch.category.contains(token, ignoreCase = true) ||
                        ch.language.contains(token, ignoreCase = true) ||
                        ch.sourceOrigin.contains(token, ignoreCase = true) ||
                        ch.streamUrl.contains(token, ignoreCase = true)
                }
            }
        }
        matched.size to matched.take(limit)
    }

    suspend fun verifyDiscoveredChannel(channel: ChannelEntity): ChannelEntity = withContext(Dispatchers.IO) {
        val (status, latency) = syncService.verifyStreamUrl(channel.streamUrl)
        val updated = channel.copy(
            verificationStatus = status.name,
            latencyMs = latency,
            lastVerifiedAt = System.currentTimeMillis()
        )
        indexedBySource.entries.forEach { entry ->
            val idx = entry.value.indexOfFirst { it.id == channel.id }
            if (idx >= 0) {
                val mutable = entry.value.toMutableList()
                mutable[idx] = updated
                indexedBySource[entry.key] = mutable
            }
        }
        updated
    }

    fun normalizeGithubOrPlaylistUrl(input: String): String {
        val trimmed = input.trim()
        // github.com/{user}/{repo}/blob/{branch}/{path} -> raw.githubusercontent.com/{user}/{repo}/{branch}/{path}
        val blobRegex = Regex("""^https?://github\.com/([^/]+)/([^/]+)/blob/([^/]+)/(.+)$""", RegexOption.IGNORE_CASE)
        blobRegex.find(trimmed)?.let { m ->
            val (owner, repo, branch, path) = m.destructured
            return "https://raw.githubusercontent.com/$owner/$repo/$branch/$path"
        }
        // gist.github.com/{user}/{id} -> .../raw
        if (trimmed.contains("gist.github.com/", ignoreCase = true) && !trimmed.contains("/raw", ignoreCase = true)) {
            return "${trimmed.trimEnd('/')}/raw"
        }
        return trimmed
    }

    fun buildAdHocStreamEntity(url: String, customTitle: String = ""): ChannelEntity {
        val cleanUrl = url.trim()
        val lower = cleanUrl.lowercase()
        val inferredType = when {
            lower.contains("youtube.com") || lower.contains("youtu.be") -> ContentSourceType.YOUTUBE
            lower.contains("tiktok.com") -> ContentSourceType.TIKTOK
            com.example.player.StreamUrlUtils.isAudioStream(lower) -> ContentSourceType.RADIO_FM
            lower.endsWith(".mp4") || lower.endsWith(".webm") -> ContentSourceType.VOD
            else -> ContentSourceType.LIVE_TV
        }
        val inferredName = customTitle.ifBlank {
            cleanUrl.substringAfterLast('/')
                .substringBefore('?')
                .ifBlank { "Live M3U8 Stream" }
                .take(42)
        }
        return ChannelEntity(
            id = "adhoc_${shortHash(cleanUrl)}",
            name = inferredName,
            countryCode = "gl",
            countryName = "Global",
            flagEmoji = "🌐",
            category = when (inferredType) {
                ContentSourceType.YOUTUBE -> "Entertainment"
                ContentSourceType.VOD -> "Entertainment"
                ContentSourceType.TIKTOK -> "Entertainment"
                ContentSourceType.RADIO_FM -> "Radio"
                ContentSourceType.PODCAST -> "Podcast"
                ContentSourceType.LIVE_TV -> "General"
            },
            streamUrl = cleanUrl,
            lyngsatPageUrl = cleanUrl,
            logoUrl = "",
            language = "Global",
            audioLanguages = "Auto",
            maturityRating = MaturityRating.PG.code,
            verificationStatus = VerificationStatus.UNVERIFIED.name,
            sourceOrigin = "DIRECT_STREAM_URL",
            sourceType = inferredType.name,
            durationLabel = if (inferredType == ContentSourceType.LIVE_TV) "M3U8" else inferredType.shortLabel,
            creatorHandle = cleanUrl.substringAfter("://").substringBefore('/'),
            description = "Direct stream imported from $cleanUrl"
        )
    }

    private fun isLikelySinglePlayableStream(url: String): Boolean {
        val lower = url.lowercase().substringBefore('?')
        return lower.contains("youtube.com") ||
            lower.contains("youtu.be") ||
            lower.contains("tiktok.com") ||
            lower.endsWith(".mp4") ||
            lower.endsWith(".mpd") ||
            lower.endsWith(".webm") ||
            lower.endsWith(".ts") ||
            lower.endsWith(".m3u8")
    }

    private fun fetchAndIndexSourceInternal(
        sourceId: String,
        sourceName: String,
        url: String
    ): List<ChannelEntity> {
        val body = fetchText(url)
        val parsed = parseM3uText(body, sourceName, url)
        if (parsed.isNotEmpty()) {
            indexedBySource[sourceId] = parsed
        }
        return parsed
    }

    private fun fetchText(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "VYORATV/2.0 (Android M3U Discovery)")
            .get()
            .build()
        fetchClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("HTTP ${response.code} fetching $url")
            }
            return response.body?.string().orEmpty()
        }
    }

    internal fun parseM3uText(
        m3uText: String,
        sourceName: String,
        originUrl: String
    ): List<ChannelEntity> {
        val results = mutableListOf<ChannelEntity>()
        val lines = m3uText.lineSequence().iterator()
        var pendingExtInf: String? = null

        while (lines.hasNext()) {
            val line = lines.next().trim()
            if (line.isEmpty()) continue
            if (line.startsWith("#EXTINF:", ignoreCase = true)) {
                pendingExtInf = line
                continue
            }
            if (line.startsWith("#")) continue

            if (pendingExtInf != null && line.startsWith("https://", true)) {
                val info = pendingExtInf
                pendingExtInf = null

                val rawTitle = info.substringAfterLast(",").trim()
                    .replace(Regex("""\s*\(\d+p\)\s*"""), " ")
                    .replace(Regex("""\s*\[[^\]]*\]\s*"""), " ")
                    .replace(Regex("""\s+"""), " ")
                    .trim()
                val groupAttr = extractAttr(info, "group-title")
                if (rawTitle.isBlank() ||
                    isBlockedAdultStream(rawTitle, groupAttr) ||
                    isBlockedUnauthorizedProxy(line)
                ) {
                    continue
                }

                val logoAttr = extractAttr(info, "tvg-logo")
                val countryAttr = extractAttr(info, "tvg-country").uppercase()
                val languageAttr = extractAttr(info, "tvg-language")
                val (countryCode, countryName, flagEmoji) = resolveCountryMeta(countryAttr, rawTitle, groupAttr)
                val category = mapCategory(groupAttr, rawTitle)
                val rating = mapMaturity(category)
                val id = "m3u_${shortHash("$rawTitle|$line")}"
                val isVod = category in setOf("Movies", "Mystery", "Thriller", "Crime", "Comedy", "Sci-Fi", "Animated") &&
                    (line.endsWith(".mp4", true) || line.endsWith(".webm", true))
                val inferredQuality = when {
                    info.contains("4k", true) || info.contains("2160", true) -> "4K"
                    info.contains("1080", true) || info.contains("fhd", true) -> "1080p"
                    info.contains("720", true) -> "720p"
                    else -> "HD"
                }

                val inferredLanguage = when {
                    languageAttr.isNotBlank() -> languageAttr
                    originUrl.contains("/hin.m3u", true) || rawTitle.contains("hindi", true) -> "Hindi"
                    originUrl.contains("/eng.m3u", true) || originUrl.contains("/us.m3u", true) || originUrl.contains("/uk.m3u", true) -> "English"
                    originUrl.contains("/in.m3u", true) -> "Hindi / English"
                    else -> "Global"
                }
                val genresList = buildList {
                    add(category)
                    if (!isVod) add("Live TV")
                    if (inferredLanguage.contains("Hindi", true) ||
                        originUrl.contains("/hin.m3u", true) ||
                        rawTitle.contains("hindi", true)
                    ) {
                        add("Hindi")
                    }
                }.distinct()

                results += ChannelEntity(
                    id = id,
                    name = rawTitle.take(96),
                    countryCode = countryCode,
                    countryName = countryName,
                    flagEmoji = flagEmoji,
                    category = category,
                    streamUrl = line,
                    lyngsatPageUrl = originUrl,
                    logoUrl = logoAttr,
                    language = inferredLanguage,
                    audioLanguages = inferredLanguage.ifBlank { "Auto" },
                    maturityRating = rating.code,
                    verificationStatus = VerificationStatus.UNVERIFIED.name,
                    sourceOrigin = sourceName,
                    sourceType = if (isVod) ContentSourceType.VOD.name else ContentSourceType.LIVE_TV.name,
                    durationLabel = if (isVod) "MOVIE" else "LIVE",
                    creatorHandle = sourceName,
                    description = "Free open stream from $sourceName",
                    qualityLabel = inferredQuality,
                    ratingScore = 4.3f,
                    reviewCount = 48,
                    genresCsv = genresList.joinToString(","),
                    hasCaptions = info.contains("cc", true) || info.contains("sub", true)
                )
            } else {
                pendingExtInf = null
            }
        }
        return results.distinctBy { it.streamUrl }
    }

    private fun extractAttr(line: String, attr: String): String {
        val regex = Regex("""$attr="([^"]*)"""", RegexOption.IGNORE_CASE)
        return regex.find(line)?.groupValues?.getOrNull(1)?.trim().orEmpty()
    }

    private fun isBlockedAdultStream(title: String, group: String): Boolean {
        val combined = "$title $group".lowercase()
        return combined.contains("xxx") ||
            combined.contains("adult") ||
            combined.contains("porn") ||
            combined.contains("erotic") ||
            combined.contains("nsfw") ||
            combined.contains("18+")
    }

    private fun isBlockedUnauthorizedProxy(streamUrl: String): Boolean {
        val lower = streamUrl.lowercase()
        return lower.contains("jmp2.uk") ||
            lower.contains("ustvgo") ||
            lower.contains("123tv") ||
            lower.contains("cricfree") ||
            lower.contains("vipleague") ||
            lower.contains("vipbox") ||
            lower.contains("streameast") ||
            lower.contains("crichd") ||
            lower.contains("apsattv")
    }

    private fun mapCategory(group: String, title: String): String {
        val text = "$group $title".lowercase()
        return when {
            text.contains("devotional") || text.contains("religious") || text.contains("spiritual") || text.contains("aastha") -> "Devotional"
            text.contains("mystery") || text.contains("noir") -> "Mystery"
            text.contains("thriller") -> "Thriller"
            text.contains("horror") -> "Horror"
            text.contains("crime") || text.contains("detective") -> "Crime"
            text.contains("comedy") || text.contains("humor") -> "Comedy"
            text.contains("sci-fi") || text.contains("scifi") -> "Sci-Fi"
            text.contains("anim") || text.contains("cartoon") -> "Animated"
            text.contains("news") || text.contains("24/") -> "News"
            text.contains("sport") || text.contains("football") || text.contains("cricket") -> "Sports"
            text.contains("kid") || text.contains("family") -> "Kids"
            text.contains("doc") || text.contains("nature") || text.contains("history") -> "Documentary"
            text.contains("science") || text.contains("edu") || text.contains("space") -> "Science"
            text.contains("music") || text.contains("radio") || text.contains("hits") -> "Music"
            text.contains("movie") || text.contains("cinema") || text.contains("film") -> "Movies"
            text.contains("classic") -> "Classic"
            text.contains("hindi") -> "Hindi"
            else -> "Entertainment"
        }
    }

    private fun mapMaturity(category: String): MaturityRating = when (category) {
        "Kids", "Science" -> MaturityRating.G
        "Documentary", "Sports", "Music" -> MaturityRating.PG
        else -> MaturityRating.PG_13
    }

    private fun resolveCountryMeta(
        tvgCountry: String,
        title: String,
        group: String
    ): Triple<String, String, String> {
        val code = tvgCountry.split(";").firstOrNull()?.trim()?.uppercase().orEmpty()
        return when (code) {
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
            "QA" -> Triple("qa", "Qatar", "🇶🇦")
            "AE" -> Triple("ae", "UAE", "🇦🇪")
            "NP" -> Triple("np", "Nepal", "🇳🇵")
            "SG" -> Triple("sg", "Singapore", "🇸🇬")
            else -> {
                val hint = "$title $group".lowercase()
                when {
                    hint.contains("india") || hint.contains("hindi") -> Triple("in", "India", "🇮🇳")
                    hint.contains("uk") || hint.contains("bbc") || hint.contains("british") -> Triple("gb", "United Kingdom", "🇬🇧")
                    hint.contains("usa") || hint.contains("america") -> Triple("us", "United States", "🇺🇸")
                    else -> Triple(code.lowercase().ifBlank { "gl" }, code.ifBlank { "Global" }, "🌐")
                }
            }
        }
    }

    private fun shortHash(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return digest.take(6).joinToString("") { "%02x".format(it) }
    }
}
