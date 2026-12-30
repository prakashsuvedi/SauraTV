package com.example.data.network

import com.example.data.model.ChannelEntity
import com.example.data.model.ContentSourceType
import com.example.data.model.CountryInfo
import com.example.data.model.MaturityRating
import com.example.data.model.VerificationStatus
import com.example.player.StreamUrlUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class SyncResult(
    val syncedChannels: List<ChannelEntity>,
    val lyngsatTitlesDiscovered: Int,
    val verifiedCount: Int,
    val totalChecked: Int
)

data class StreamVerificationReport(
    val status: VerificationStatus,
    val latencyMs: Long,
    val reason: String,
    val detectedQuality: String = "HD",
    val hasCaptions: Boolean = false,
    val probeSummary: String = ""
)

class LyngsatSyncService {

    companion object {
        private const val BROWSER_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36"
    }

    val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val verifyClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(7, TimeUnit.SECONDS)
        .readTimeout(9, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    /**
     * Fetches channel metadata from LyngSat Stream country pages and pairs it with
     * public free-to-air HLS (.m3u8) streams from open country playlists.
     */
    suspend fun syncCountryStreams(country: CountryInfo): SyncResult = withContext(Dispatchers.IO) {
        val lyngsatMetadata = fetchLyngsatCountryIndex(country)
        val m3uStreams = fetchCountryFtaPlaylist(country, lyngsatMetadata)

        val maxToCheck = when (country.code.lowercase()) {
            "in" -> 140
            "np" -> 80
            else -> 48
        }
        val merged = coroutineScope {
            m3uStreams.take(maxToCheck).chunked(12).flatMap { chunk ->
                chunk.map { channel ->
                    async(Dispatchers.IO) {
                        val report = verifyStreamDeep(channel.streamUrl, channel.contentType)
                        channel.copy(
                            verificationStatus = report.status.name,
                            latencyMs = report.latencyMs,
                            lastVerifiedAt = System.currentTimeMillis(),
                            isPublished = report.status == VerificationStatus.VERIFIED,
                            qualityLabel = report.detectedQuality.ifBlank { channel.qualityLabel },
                            hasCaptions = channel.hasCaptions || report.hasCaptions,
                            probeSummary = report.probeSummary.ifBlank { channel.probeSummary }
                        )
                    }
                }.awaitAll()
            }
        }

        val verifiedOnly = merged.filter { it.verificationStatus == VerificationStatus.VERIFIED.name }
        SyncResult(
            syncedChannels = verifiedOnly,
            lyngsatTitlesDiscovered = lyngsatMetadata.size,
            verifiedCount = verifiedOnly.size,
            totalChecked = merged.size
        )
    }

    /**
     * Parses https://www.lyngsat.com/stream/tvcountry/{Slug}.html to extract channel names,
     * LyngSat channel links, and official station logos.
     */
    private fun fetchLyngsatCountryIndex(country: CountryInfo): Map<String, Pair<String, String>> {
        val map = mutableMapOf<String, Pair<String, String>>()
        val url = "https://www.lyngsat.com/stream/tvcountry/${country.lyngsatCountrySlug}.html"
        return try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "VYORATV/1.0 (Android OTT)")
                .build()
            verifyClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return emptyMap()
                val html = response.body?.string().orEmpty()
                parseLyngsatCountryHtml(html)
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    internal fun parseLyngsatCountryHtml(html: String): Map<String, Pair<String, String>> {
        val map = mutableMapOf<String, Pair<String, String>>()
        // Exact table cell pairing: supports relative "../tvchannels/...", "/stream/tvchannels/...",
        // absolute LyngSat links, and PNG/JPG/GIF/SVG logos.
        val pairRegex = Regex(
            """<img\s+src=["'](?:https?://(?:www\.)?lyngsat\.com)?(/logo/tv/[^"']+\.(?:png|jpg|jpeg|gif|svg))["'][^>]*>\s*</td>\s*<td[^>]*>.*?href=["'](?:https?://(?:www\.)?lyngsat\.com)?(?:\.\./|/)?(stream/)?(tvchannels/[^"']+\.html)["'][^>]*>([^<]{2,60})</a>""",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )
        pairRegex.findAll(html).forEach { match ->
            val logoPath = "https://www.lyngsat.com${match.groupValues[1]}"
            val streamPrefix = match.groupValues[2]
            val pagePath = "https://www.lyngsat.com/$streamPrefix${match.groupValues[3]}"
            val rawName = match.groupValues[4].trim()
            if (rawName.isNotBlank() && !rawName.contains("LyngSat", ignoreCase = true)) {
                map[normalizeName(rawName)] = pagePath to logoPath
            }
        }
        // Fallback for channels without an adjacent logo cell
        if (map.isEmpty()) {
            val channelRegex = Regex(
                """href=["'](?:https?://(?:www\.)?lyngsat\.com)?(?:\.\./|/)?(stream/)?(tvchannels/[^"']+\.html)["'][^>]*>([^<]{2,60})</a>""",
                RegexOption.IGNORE_CASE
            )
            channelRegex.findAll(html).forEach { match ->
                val streamPrefix = match.groupValues[1]
                val pagePath = "https://www.lyngsat.com/$streamPrefix${match.groupValues[2]}"
                val rawName = match.groupValues[3].trim()
                if (rawName.isNotBlank() && !rawName.contains("LyngSat", ignoreCase = true)) {
                    map.putIfAbsent(normalizeName(rawName), pagePath to "")
                }
            }
        }
        return map
    }

    private fun fetchCountryFtaPlaylist(
        country: CountryInfo,
        lyngsatMetadata: Map<String, Pair<String, String>>
    ): List<ChannelEntity> {
        val iptvCode = if (country.code == "gb") "uk" else country.code.lowercase()
        val m3uUrls = buildList {
            add("https://iptv-org.github.io/iptv/countries/$iptvCode.m3u")
            when (country.code.lowercase()) {
                "np" -> add("https://iptv-org.github.io/iptv/languages/nep.m3u")
                "in" -> add("https://iptv-org.github.io/iptv/languages/hin.m3u")
                "gb", "us", "ca", "au" -> add("https://iptv-org.github.io/iptv/languages/eng.m3u")
            }
        }
        val combined = mutableListOf<ChannelEntity>()
        for (m3uUrl in m3uUrls) {
            val fetched = try {
                val request = Request.Builder()
                    .url(m3uUrl)
                    .header("User-Agent", "VYORATV/2.0 (Android OTT)")
                    .build()
                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) emptyList()
                    else parseM3uPlaylist(response.body?.string().orEmpty(), country, lyngsatMetadata)
                }
            } catch (_: Exception) {
                emptyList()
            }
            combined += fetched
            if (combined.size >= 160) break
        }
        return mergeWithBackupMirrors(combined)
    }

    /**
     * Automated Phase 1 crawler fetching verified Nepali, Hindi, and English Live TV channels
     * from LyngSat directories paired with IPTV-Org country/language M3U streams and backup mirrors.
     */
    suspend fun crawlVerifiedNepaliHindiEnglish(): Map<String, SyncResult> = withContext(Dispatchers.IO) {
        val targets = listOf(
            CountryInfo("np", "Nepal", "🇳🇵", "Nepal", "Asia"),
            CountryInfo("in", "India", "🇮🇳", "India", "Asia"),
            CountryInfo("gb", "United Kingdom", "🇬🇧", "United-Kingdom", "Europe"),
            CountryInfo("us", "United States", "🇺🇸", "United-States", "Americas")
        )
        coroutineScope {
            targets.map { country ->
                async(Dispatchers.IO) {
                    country.code to runCatching { syncCountryStreams(country) }.getOrDefault(
                        SyncResult(emptyList(), 0, 0, 0)
                    )
                }
            }.awaitAll().toMap()
        }
    }

    /**
     * Ultra-fast lookup that fetches only the raw M3U mirror candidates matching [channelName]
     * without deep-probing the entire country playlist.
     */
    suspend fun findCandidateMirrorUrls(
        channelName: String,
        countryCode: String
    ): List<String> = withContext(Dispatchers.IO) {
        val country = LyngsatSeedCatalog.supportedCountries.firstOrNull {
            it.code.equals(countryCode, ignoreCase = true)
        } ?: CountryInfo(countryCode.lowercase(), countryCode.uppercase(), "🌐", countryCode, "Global")
        val targetKey = LyngsatStreamFallbackResolver.normalizeChannelKey(channelName)
        val raw = fetchCountryFtaPlaylist(country, emptyMap())
        buildList {
            raw.forEach { candidate ->
                val candKey = LyngsatStreamFallbackResolver.normalizeChannelKey(candidate.name)
                if (candKey == targetKey || candKey.contains(targetKey) || targetKey.contains(candKey)) {
                    add(candidate.streamUrl)
                    candidate.backupStreamUrl?.let { add(it) }
                }
            }
        }.filter { it.startsWith("https://", true) }.distinct().take(6)
    }

    internal fun mergeWithBackupMirrors(raw: List<ChannelEntity>): List<ChannelEntity> {
        return raw.groupBy { it.id }.map { (_, duplicates) ->
            val primary = duplicates.first()
            val allUrls = duplicates.flatMap { listOfNotNull(it.streamUrl, it.backupStreamUrl) }
                .filter { it.startsWith("https://", true) }
                .distinct()
            if (allUrls.isNotEmpty()) {
                LyngsatStreamFallbackResolver.registerMirrors(primary.name, allUrls)
            }
            val backup = allUrls.firstOrNull { it != primary.streamUrl }
            primary.copy(
                streamUrl = allUrls.firstOrNull() ?: primary.streamUrl,
                backupStreamUrl = backup ?: primary.backupStreamUrl
            )
        }
    }

    private fun parseM3uPlaylist(
        m3uText: String,
        country: CountryInfo,
        lyngsatMetadata: Map<String, Pair<String, String>>
    ): List<ChannelEntity> {
        val results = mutableListOf<ChannelEntity>()
        val regionalByNorm = LyngsatRegionalDirectory.curatedIndex.associateBy { normalizeName(it.name) }
        val lines = m3uText.lines()
        var i = 0
        while (i < lines.size) {
            val line = lines[i].trim()
            if (line.startsWith("#EXTINF:")) {
                val streamLine = lines.getOrNull(i + 1)?.trim().orEmpty()
                if (streamLine.startsWith("https://", ignoreCase = true) &&
                    (streamLine.contains(".m3u8", ignoreCase = true) || streamLine.contains("hls", ignoreCase = true))
                ) {
                    val channelName = line.substringAfterLast(",").trim()
                        .replace(Regex("""\s*\(\d+p\)\s*"""), "")
                        .replace(Regex("""\s*\[.*?\]\s*"""), "")
                        .trim()
                    val logoAttr = extractAttr(line, "tvg-logo")
                    val groupAttr = extractAttr(line, "group-title")
                    if (channelName.isNotBlank() &&
                        !groupAttr.contains("XXX", ignoreCase = true) &&
                        !groupAttr.contains("Adult", ignoreCase = true)
                    ) {
                        val normalized = normalizeName(channelName)
                        val lyngsatPair = lyngsatMetadata[normalized]
                        val regionalEntry = regionalByNorm[normalized]
                        val mappedCategory = regionalEntry?.category ?: mapCategory(groupAttr)
                        val rating = mapMaturity(mappedCategory)
                        val lang = regionalEntry?.language ?: inferLanguage(country.code)
                        val regionBucket = LyngsatRegionalDirectory.inferRegionBucket(channelName, country.code, mappedCategory)
                        val genresCsv = listOf(mappedCategory, lang.substringBefore(" /"), regionBucket)
                            .filter { it.isNotBlank() }
                            .distinctBy { it.lowercase() }
                            .joinToString(",")
                        val cleanId = "${country.code}_${normalized.take(24)}"
                        val lyngsatUrl = lyngsatPair?.first
                            ?: regionalEntry?.let { "https://www.lyngsat.com/stream/tvchannels/${it.lyngsatSlug}" }
                            ?: "https://www.lyngsat.com/stream/tvcountry/${country.lyngsatCountrySlug}.html"

                        LyngsatStreamFallbackResolver.registerMirror(channelName, streamLine)

                        results += ChannelEntity(
                            id = cleanId,
                            name = channelName,
                            countryCode = country.code,
                            countryName = country.name,
                            flagEmoji = country.flagEmoji,
                            category = mappedCategory,
                            streamUrl = streamLine,
                            lyngsatPageUrl = lyngsatUrl,
                            logoUrl = lyngsatPair?.second?.ifBlank { logoAttr } ?: logoAttr,
                            language = lang,
                            audioLanguages = inferAudioTracks(country.code),
                            genresCsv = genresCsv,
                            maturityRating = rating.code,
                            sourceOrigin = if (lyngsatPair != null || regionalEntry != null) "LYNGSAT_SYNC" else "FTA_M3U_SYNC"
                        )
                    }
                    i += 2
                    continue
                }
            }
            i++
        }
        return results
    }

    suspend fun verifyChannelsBatch(channels: List<ChannelEntity>): List<Triple<String, VerificationStatus, Long>> =
        verifyChannelsBatchDetailed(channels).map { (id, report) ->
            Triple(id, report.status, report.latencyMs)
        }

    suspend fun verifyChannelsBatchDetailed(channels: List<ChannelEntity>): List<Pair<String, StreamVerificationReport>> =
        coroutineScope {
            channels.chunked(8).flatMap { chunk ->
                chunk.map { channel ->
                    async(Dispatchers.IO) {
                        val report = verifyStreamDeep(channel.streamUrl, channel.contentType)
                        if (report.status == VerificationStatus.UNREACHABLE && !channel.backupStreamUrl.isNullOrBlank()) {
                            val backupReport = verifyStreamDeep(channel.backupStreamUrl, channel.contentType)
                            channel.id to backupReport
                        } else {
                            channel.id to report
                        }
                    }
                }.awaitAll()
            }
        }

    fun verifyStreamUrl(url: String): Pair<VerificationStatus, Long> {
        val report = verifyStreamDeep(url, null)
        return report.status to report.latencyMs
    }

    fun verifyStreamDeep(url: String, expectedType: ContentSourceType? = null): StreamVerificationReport {
        val cleanUrl = url.trim()
        if (!cleanUrl.startsWith("http://", true) && !cleanUrl.startsWith("https://", true)) {
            return StreamVerificationReport(
                status = VerificationStatus.UNREACHABLE,
                latencyMs = 0L,
                reason = "URL must start with http:// or https://"
            )
        }

        val start = System.currentTimeMillis()
        val lower = cleanUrl.lowercase()

        // 1. YouTube verification via official oEmbed API (verifies video exists and embed is allowed)
        val isYouTube = lower.contains("youtube.com") || lower.contains("youtu.be") ||
            expectedType == ContentSourceType.YOUTUBE
        if (isYouTube && !StreamUrlUtils.isDirectMediaStream(cleanUrl)) {
            val ytId = StreamUrlUtils.extractYouTubeVideoId(cleanUrl)
            val watchUrl = ytId?.let { "https://www.youtube.com/watch?v=$it" } ?: cleanUrl
            return try {
                val encoded = URLEncoder.encode(watchUrl, "UTF-8")
                val request = Request.Builder()
                    .url("https://www.youtube.com/oembed?url=$encoded&format=json")
                    .header("User-Agent", BROWSER_USER_AGENT)
                    .get()
                    .build()
                verifyClient.newCall(request).execute().use { response ->
                    val latency = (System.currentTimeMillis() - start).coerceAtLeast(15L)
                    if (!response.isSuccessful) {
                        return StreamVerificationReport(
                            VerificationStatus.UNREACHABLE,
                            latency,
                            "YouTube embed unavailable (HTTP ${response.code})"
                        )
                    }
                    val body = response.peekBody(4096).string()
                    if (body.contains("\"title\"") && body.contains("\"html\"")) {
                        StreamVerificationReport(
                            status = VerificationStatus.VERIFIED,
                            latencyMs = latency,
                            reason = "YouTube stream embed verified",
                            detectedQuality = "1080p",
                            hasCaptions = true,
                            probeSummary = "YouTube 1080p Embed • ${latency}ms"
                        )
                    } else {
                        StreamVerificationReport(
                            status = VerificationStatus.UNREACHABLE,
                            latencyMs = latency,
                            reason = "YouTube video blocked from embedding",
                            probeSummary = "Embed blocked"
                        )
                    }
                }
            } catch (e: Exception) {
                StreamVerificationReport(
                    status = VerificationStatus.UNREACHABLE,
                    latencyMs = 0L,
                    reason = e.localizedMessage ?: "YouTube check failed",
                    probeSummary = "YouTube unreachable"
                )
            }
        }

        // 2. TikTok web link verification via TikTok oEmbed API
        if (lower.contains("tiktok.com") && !StreamUrlUtils.isDirectMediaStream(cleanUrl)) {
            return try {
                val encoded = URLEncoder.encode(cleanUrl, "UTF-8")
                val request = Request.Builder()
                    .url("https://www.tiktok.com/oembed?url=$encoded")
                    .header("User-Agent", BROWSER_USER_AGENT)
                    .get()
                    .build()
                verifyClient.newCall(request).execute().use { response ->
                    val latency = (System.currentTimeMillis() - start).coerceAtLeast(15L)
                    val body = response.peekBody(4096).string()
                    if (response.isSuccessful && body.contains("\"html\"")) {
                        StreamVerificationReport(
                            status = VerificationStatus.VERIFIED,
                            latencyMs = latency,
                            reason = "TikTok embed verified",
                            detectedQuality = "1080p",
                            hasCaptions = false,
                            probeSummary = "TikTok 1080p Embed • ${latency}ms"
                        )
                    } else {
                        StreamVerificationReport(
                            status = VerificationStatus.UNREACHABLE,
                            latencyMs = latency,
                            reason = "TikTok video unavailable (HTTP ${response.code})",
                            probeSummary = "HTTP ${response.code}"
                        )
                    }
                }
            } catch (e: Exception) {
                StreamVerificationReport(
                    status = VerificationStatus.UNREACHABLE,
                    latencyMs = 0L,
                    reason = e.localizedMessage ?: "TikTok verification failed",
                    probeSummary = "TikTok unreachable"
                )
            }
        }

        // 2b. Official live sports & event web portals (e.g., ICC.tv, FIFA+, Olympics Live)
        if (StreamUrlUtils.isLivePortalUrl(cleanUrl) && !StreamUrlUtils.isDirectMediaStream(cleanUrl)) {
            return try {
                val request = Request.Builder()
                    .url(cleanUrl)
                    .header("User-Agent", BROWSER_USER_AGENT)
                    .get()
                    .build()
                verifyClient.newCall(request).execute().use { response ->
                    val latency = (System.currentTimeMillis() - start).coerceAtLeast(15L)
                    if (response.isSuccessful || response.code in 200..399) {
                        StreamVerificationReport(
                            status = VerificationStatus.VERIFIED,
                            latencyMs = latency,
                            reason = "Official live broadcast portal reachable",
                            detectedQuality = "LIVE WEB",
                            hasCaptions = true,
                            probeSummary = "Live Broadcast Hub • ${latency}ms"
                        )
                    } else {
                        StreamVerificationReport(
                            status = VerificationStatus.UNREACHABLE,
                            latencyMs = latency,
                            reason = "Live portal returned HTTP ${response.code}",
                            probeSummary = "HTTP ${response.code}"
                        )
                    }
                }
            } catch (e: Exception) {
                StreamVerificationReport(
                    status = VerificationStatus.UNREACHABLE,
                    latencyMs = 0L,
                    reason = e.localizedMessage ?: "Live portal unreachable",
                    probeSummary = "Portal unreachable"
                )
            }
        }

        // 3. HLS (.m3u8) or direct video (.mp4/.webm/.ts) verification + HD/CC probing
        return try {
            val looksLikeHls = lower.contains(".m3u8") || lower.contains("hls")
            val requestBuilder = Request.Builder()
                .url(cleanUrl)
                .header("User-Agent", BROWSER_USER_AGENT)
                .header("Accept", "*/*")
                .get()
            if (!looksLikeHls) {
                requestBuilder.header("Range", "bytes=0-4095")
            }

            verifyClient.newCall(requestBuilder.build()).execute().use { response ->
                val latency = (System.currentTimeMillis() - start).coerceAtLeast(12L)
                if (!response.isSuccessful && response.code != 206) {
                    return StreamVerificationReport(
                        status = VerificationStatus.UNREACHABLE,
                        latencyMs = latency,
                        reason = "Stream returned HTTP ${response.code}",
                        probeSummary = "HTTP ${response.code}"
                    )
                }

                val contentType = response.header("Content-Type").orEmpty().lowercase()
                val contentRange = response.header("Content-Range").orEmpty()
                val contentLength = response.header("Content-Length")?.toLongOrNull() ?: 0L
                val peek = response.peekBody(65536).string()
                val trimmedPeek = peek.trimStart()

                if (trimmedPeek.startsWith("<!doctype", ignoreCase = true) ||
                    trimmedPeek.startsWith("<html", ignoreCase = true)
                ) {
                    return StreamVerificationReport(
                        status = VerificationStatus.UNREACHABLE,
                        latencyMs = latency,
                        reason = "URL returned an HTML error page instead of video",
                        probeSummary = "HTML response"
                    )
                }

                if (peek.contains("#EXTM3U", ignoreCase = true)) {
                    val baseHttpUrl = response.request.url
                    val (hlsQuality, hlsCaptions) = inspectHlsCapabilities(peek)
                    val variantOrSegmentUrl = extractFirstPlaylistTarget(peek, baseHttpUrl, wantVariant = true)
                    if (variantOrSegmentUrl != null) {
                        val segmentOk = verifyChildPlaylistAndFirstSegment(variantOrSegmentUrl)
                        val totalLatency = (System.currentTimeMillis() - start).coerceAtLeast(15L)
                        val summary = "HLS $hlsQuality${if (hlsCaptions) " • CC" else ""} • ${totalLatency}ms"
                        return if (segmentOk.first) {
                            StreamVerificationReport(
                                status = VerificationStatus.VERIFIED,
                                latencyMs = totalLatency,
                                reason = "HLS $hlsQuality playlist & segment playable",
                                detectedQuality = hlsQuality,
                                hasCaptions = hlsCaptions,
                                probeSummary = summary
                            )
                        } else {
                            StreamVerificationReport(
                                status = VerificationStatus.UNREACHABLE,
                                latencyMs = totalLatency,
                                reason = segmentOk.second,
                                detectedQuality = hlsQuality,
                                hasCaptions = hlsCaptions,
                                probeSummary = segmentOk.second
                            )
                        }
                    }

                    val firstSegment = extractFirstPlaylistTarget(peek, baseHttpUrl, wantVariant = false)
                    if (firstSegment != null) {
                        val segCheck = verifyMediaBytes(firstSegment)
                        val totalLatency = (System.currentTimeMillis() - start).coerceAtLeast(15L)
                        val summary = "HLS $hlsQuality${if (hlsCaptions) " • CC" else ""} • ${totalLatency}ms"
                        return if (segCheck.first) {
                            StreamVerificationReport(
                                status = VerificationStatus.VERIFIED,
                                latencyMs = totalLatency,
                                reason = "HLS $hlsQuality live segment verified",
                                detectedQuality = hlsQuality,
                                hasCaptions = hlsCaptions,
                                probeSummary = summary
                            )
                        } else {
                            StreamVerificationReport(
                                status = VerificationStatus.UNREACHABLE,
                                latencyMs = totalLatency,
                                reason = segCheck.second,
                                detectedQuality = hlsQuality,
                                hasCaptions = hlsCaptions,
                                probeSummary = segCheck.second
                            )
                        }
                    }

                    return StreamVerificationReport(
                        status = VerificationStatus.VERIFIED,
                        latencyMs = latency,
                        reason = "HLS $hlsQuality manifest reachable",
                        detectedQuality = hlsQuality,
                        hasCaptions = hlsCaptions,
                        probeSummary = "HLS $hlsQuality • ${latency}ms"
                    )
                }

                val isDirectMedia = contentType.contains("mpegurl") ||
                    contentType.contains("video/") ||
                    contentType.contains("audio/") ||
                    contentType.contains("octet-stream") ||
                    contentType.contains("mp2t") ||
                    StreamUrlUtils.isDirectMediaStream(cleanUrl)

                if (isDirectMedia && peek.isNotEmpty()) {
                    val totalSizeBytes = parseTotalBytesFromHeaders(contentRange, contentLength)
                    val directQuality = inferDirectVideoQuality(cleanUrl, totalSizeBytes)
                    StreamVerificationReport(
                        status = VerificationStatus.VERIFIED,
                        latencyMs = latency,
                        reason = "Direct $directQuality media stream verified",
                        detectedQuality = directQuality,
                        hasCaptions = false,
                        probeSummary = "Direct $directQuality • ${latency}ms"
                    )
                } else {
                    StreamVerificationReport(
                        status = VerificationStatus.UNREACHABLE,
                        latencyMs = latency,
                        reason = "Unsupported or empty stream response ($contentType)",
                        probeSummary = "Unsupported response"
                    )
                }
            }
        } catch (e: Exception) {
            StreamVerificationReport(
                status = VerificationStatus.UNREACHABLE,
                latencyMs = 0L,
                reason = e.localizedMessage ?: "Host unreachable or timed out",
                probeSummary = "Timed out / unreachable"
            )
        }
    }

    private fun inspectHlsCapabilities(playlistBody: String): Pair<String, Boolean> {
        var maxHeight = 0
        var maxBandwidth = 0L
        val resRegex = Regex("""RESOLUTION=\d+x(\d+)""", RegexOption.IGNORE_CASE)
        val bwRegex = Regex("""BANDWIDTH=(\d+)""", RegexOption.IGNORE_CASE)

        resRegex.findAll(playlistBody).forEach { match ->
            val h = match.groupValues.getOrNull(1)?.toIntOrNull() ?: 0
            if (h > maxHeight) maxHeight = h
        }
        bwRegex.findAll(playlistBody).forEach { match ->
            val bw = match.groupValues.getOrNull(1)?.toLongOrNull() ?: 0L
            if (bw > maxBandwidth) maxBandwidth = bw
        }

        val hasCaptions = playlistBody.contains("TYPE=SUBTITLES", ignoreCase = true) ||
            playlistBody.contains("TYPE=CLOSED-CAPTIONS", ignoreCase = true)

        val quality = when {
            maxHeight >= 2160 -> "4K"
            maxHeight >= 1080 -> "1080p"
            maxHeight >= 720 -> "720p"
            maxHeight >= 480 -> "HD"
            maxBandwidth >= 4_200_000L -> "1080p"
            maxBandwidth >= 2_000_000L -> "720p"
            else -> "HD"
        }
        return quality to hasCaptions
    }

    private fun parseTotalBytesFromHeaders(contentRange: String, contentLength: Long): Long {
        if (contentRange.contains("/")) {
            val totalStr = contentRange.substringAfterLast("/").trim()
            totalStr.toLongOrNull()?.let { return it }
        }
        return contentLength
    }

    private fun inferDirectVideoQuality(url: String, totalBytes: Long): String {
        val lower = url.lowercase()
        return when {
            lower.contains("2160") || lower.contains("4k") -> "4K"
            lower.contains("1080") || totalBytes >= 650_000_000L -> "1080p"
            lower.contains("720") || totalBytes >= 220_000_000L -> "720p"
            else -> "HD"
        }
    }

    private fun extractFirstPlaylistTarget(
        playlistBody: String,
        baseUrl: okhttp3.HttpUrl,
        wantVariant: Boolean
    ): String? {
        val lines = playlistBody.lines()
        if (wantVariant) {
            for (i in lines.indices) {
                val line = lines[i].trim()
                if (line.startsWith("#EXT-X-STREAM-INF", ignoreCase = true)) {
                    val next = lines.drop(i + 1)
                        .map { it.trim() }
                        .firstOrNull { it.isNotEmpty() && !it.startsWith("#") }
                    if (next != null) {
                        return baseUrl.resolve(next)?.toString()
                    }
                }
            }
            return null
        } else {
            val firstMedia = lines
                .map { it.trim() }
                .firstOrNull { it.isNotEmpty() && !it.startsWith("#") }
                ?: return null
            return baseUrl.resolve(firstMedia)?.toString()
        }
    }

    private fun verifyChildPlaylistAndFirstSegment(childPlaylistUrl: String): Pair<Boolean, String> {
        return try {
            val req = Request.Builder()
                .url(childPlaylistUrl)
                .header("User-Agent", BROWSER_USER_AGENT)
                .header("Accept", "*/*")
                .get()
                .build()
            verifyClient.newCall(req).execute().use { res ->
                if (!res.isSuccessful) {
                    return false to "Variant playlist returned HTTP ${res.code}"
                }
                val body = res.peekBody(65536).string()
                if (!body.contains("#EXTM3U", ignoreCase = true)) {
                    return false to "Variant stream is not a valid M3U8 playlist"
                }
                val firstSeg = extractFirstPlaylistTarget(body, res.request.url, wantVariant = false)
                if (firstSeg != null) {
                    verifyMediaBytes(firstSeg)
                } else {
                    true to "Variant playlist valid"
                }
            }
        } catch (e: Exception) {
            false to (e.localizedMessage ?: "Variant playlist unreachable")
        }
    }

    private fun verifyMediaBytes(mediaUrl: String): Pair<Boolean, String> {
        return try {
            val req = Request.Builder()
                .url(mediaUrl)
                .header("User-Agent", BROWSER_USER_AGENT)
                .header("Range", "bytes=0-1023")
                .get()
                .build()
            verifyClient.newCall(req).execute().use { res ->
                if (res.isSuccessful || res.code == 206) {
                    true to "Media segment OK"
                } else {
                    false to "Media segment returned HTTP ${res.code}"
                }
            }
        } catch (e: Exception) {
            false to (e.localizedMessage ?: "Media segment unreachable")
        }
    }

    private fun extractAttr(line: String, attr: String): String {
        val regex = Regex("""$attr="([^"]*)"""")
        return regex.find(line)?.groupValues?.getOrNull(1).orEmpty()
    }

    private fun normalizeName(raw: String): String =
        raw.lowercase().replace(Regex("[^a-z0-9]"), "")

    private fun mapCategory(group: String): String = when {
        group.contains("news", ignoreCase = true) -> "News"
        group.contains("sport", ignoreCase = true) -> "Sports"
        group.contains("kid", ignoreCase = true) || group.contains("animation", ignoreCase = true) -> "Kids"
        group.contains("doc", ignoreCase = true) -> "Documentary"
        group.contains("science", ignoreCase = true) || group.contains("edu", ignoreCase = true) || group.contains("vidya", ignoreCase = true) -> "Science"
        group.contains("relig", ignoreCase = true) || group.contains("devot", ignoreCase = true) -> "Devotional"
        group.contains("music", ignoreCase = true) -> "Music"
        group.contains("movie", ignoreCase = true) || group.contains("cinema", ignoreCase = true) -> "Movies"
        group.contains("entertain", ignoreCase = true) -> "Entertainment"
        else -> "General"
    }

    private fun mapMaturity(category: String): MaturityRating = when (category) {
        "Kids", "Science" -> MaturityRating.G
        "Documentary", "Sports", "Music", "Devotional" -> MaturityRating.PG
        else -> MaturityRating.PG_13
    }

    private fun inferLanguage(countryCode: String): String = when (countryCode.lowercase()) {
        "np" -> "Nepali"
        "in" -> "Hindi / English"
        "fr" -> "French"
        "de", "at" -> "German"
        "jp" -> "Japanese"
        "es" -> "Spanish"
        "qa" -> "Arabic / English"
        "kr" -> "Korean"
        else -> "English"
    }

    private fun inferAudioTracks(countryCode: String): String = when (countryCode.lowercase()) {
        "np" -> "Nepali,English"
        "in" -> "Hindi,English"
        "fr" -> "French,English"
        "de", "at" -> "German,English"
        "jp" -> "Japanese,English"
        "es" -> "Spanish,English"
        "qa" -> "Arabic,English"
        "ca" -> "English,French"
        else -> "English"
    }
}
