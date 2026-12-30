package com.example.data.network

import com.example.data.model.ChannelEntity
import com.example.data.model.ContentSourceType
import com.example.data.model.EpgProgramEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.xml.sax.Attributes
import org.xml.sax.helpers.DefaultHandler
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import java.util.zip.GZIPInputStream
import javax.xml.parsers.SAXParserFactory

data class XmltvSyncReport(
    val programs: List<EpgProgramEntity>,
    val matchedChannelIds: Set<String>,
    val feedsFetched: Int,
    val errorMessage: String? = null
)

class XmltvGuideService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    val publicXmltvFeeds: List<String> = listOf(
        "https://epg.pw/xmltv/epg_IN.xml",
        "https://epg.pw/xmltv/epg_US.xml",
        "https://epg.pw/xmltv/epg_GB.xml"
    )

    suspend fun fetchProgramsForChannels(
        channels: List<ChannelEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): XmltvSyncReport = withContext(Dispatchers.IO) {
        val liveChannels = channels.filter {
            it.contentType == ContentSourceType.LIVE_TV || it.xmltvChannelId.isNotBlank()
        }
        if (liveChannels.isEmpty()) {
            return@withContext XmltvSyncReport(emptyList(), emptySet(), 0)
        }

        val collected = mutableListOf<EpgProgramEntity>()
        val matchedIds = mutableSetOf<String>()
        var feedsOk = 0
        var lastError: String? = null

        for (feedUrl in publicXmltvFeeds) {
            runCatching {
                val request = Request.Builder()
                    .url(feedUrl)
                    .header("User-Agent", "VYORATV/2.0 (Android; XMLTV-EPG)")
                    .build()
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("HTTP ${response.code} from XMLTV feed")
                    }
                    feedsOk++
                    val bodyStream = response.body?.byteStream() ?: return@use
                    val isGzip = feedUrl.endsWith(".gz", ignoreCase = true) ||
                        response.header("Content-Encoding")?.contains("gzip", ignoreCase = true) == true
                    val stream: InputStream = if (isGzip) GZIPInputStream(bodyStream) else bodyStream
                    stream.use { input ->
                        val parsed = parseXmltvStream(input, liveChannels, nowMillis)
                        parsed.forEach { prog ->
                            matchedIds += prog.channelId
                            collected += prog
                        }
                    }
                }
            }.onFailure { err ->
                lastError = err.localizedMessage ?: "XMLTV sync error"
            }
        }

        val deduped = collected
            .distinctBy { it.id }
            .sortedBy { it.startTimeMillis }

        XmltvSyncReport(
            programs = deduped,
            matchedChannelIds = matchedIds,
            feedsFetched = feedsOk,
            errorMessage = if (feedsOk == 0) lastError else null
        )
    }

    fun parseXmltvStream(
        inputStream: InputStream,
        channels: List<ChannelEntity>,
        nowMillis: Long = System.currentTimeMillis()
    ): List<EpgProgramEntity> {
        val windowStart = nowMillis - 2 * 60 * 60 * 1000L
        val windowEnd = nowMillis + 24 * 60 * 60 * 1000L

        val channelsByNormalizedKey = HashMap<String, MutableList<ChannelEntity>>()
        channels.forEach { ch ->
            if (ch.xmltvChannelId.isNotBlank()) {
                val key = normalizeName(ch.xmltvChannelId)
                if (key.isNotEmpty()) {
                    channelsByNormalizedKey.getOrPut(key) { mutableListOf() }.add(ch)
                }
            }
            val nameKey = normalizeName(ch.name)
            if (nameKey.isNotEmpty()) {
                channelsByNormalizedKey.getOrPut(nameKey) { mutableListOf() }.add(ch)
            }
            val strippedHd = nameKey.removeSuffix("hd").removeSuffix("tv")
            if (strippedHd.length >= 4 && strippedHd != nameKey) {
                channelsByNormalizedKey.getOrPut(strippedHd) { mutableListOf() }.add(ch)
            }
        }

        val xmltvIdToChannels = HashMap<String, List<ChannelEntity>>()
        val perChannelCount = HashMap<String, Int>()
        val results = mutableListOf<EpgProgramEntity>()

        val factory = SAXParserFactory.newInstance().apply {
            isNamespaceAware = false
        }
        val saxParser = factory.newSAXParser()

        val handler = object : DefaultHandler() {
            var currentXmlChannelId = ""
            val currentDisplayNames = mutableListOf<String>()

            var progChannelXmlId = ""
            var progStartMs = 0L
            var progStopMs = 0L
            var progTitle = ""
            var progDesc = ""
            var progCategory = ""
            var progRating = ""

            var inChannelTag = false
            var inProgrammeTag = false
            var inRatingValue = false
            var captureTarget = ""
            val textBuf = StringBuilder()

            override fun startElement(
                uri: String?,
                localName: String?,
                qName: String?,
                attributes: Attributes?
            ) {
                val tag = (localName?.takeIf { it.isNotEmpty() } ?: qName.orEmpty()).lowercase(Locale.US)
                textBuf.setLength(0)
                captureTarget = ""
                when (tag) {
                    "channel" -> {
                        inChannelTag = true
                        currentXmlChannelId = attributes?.getValue("id").orEmpty().trim()
                        currentDisplayNames.clear()
                    }
                    "display-name" -> if (inChannelTag) captureTarget = "display-name"
                    "programme" -> {
                        inProgrammeTag = true
                        progChannelXmlId = attributes?.getValue("channel").orEmpty().trim()
                        progStartMs = parseXmltvTimestamp(attributes?.getValue("start"))
                        progStopMs = parseXmltvTimestamp(attributes?.getValue("stop"))
                        progTitle = ""
                        progDesc = ""
                        progCategory = ""
                        progRating = ""
                        inRatingValue = false
                    }
                    "title" -> if (inProgrammeTag && progTitle.isEmpty()) captureTarget = "title"
                    "desc" -> if (inProgrammeTag && progDesc.isEmpty()) captureTarget = "desc"
                    "category" -> if (inProgrammeTag && progCategory.isEmpty()) captureTarget = "category"
                    "rating" -> if (inProgrammeTag) inRatingValue = true
                    "value" -> if (inProgrammeTag && inRatingValue && progRating.isEmpty()) captureTarget = "value"
                }
            }

            override fun characters(ch: CharArray?, start: Int, length: Int) {
                if (captureTarget.isNotEmpty() && ch != null) {
                    textBuf.append(ch, start, length)
                }
            }

            override fun endElement(uri: String?, localName: String?, qName: String?) {
                val tag = (localName?.takeIf { it.isNotEmpty() } ?: qName.orEmpty()).lowercase(Locale.US)
                val captured = textBuf.toString().trim()
                when (tag) {
                    "display-name" -> if (captureTarget == "display-name" && captured.isNotEmpty()) {
                        currentDisplayNames += captured
                    }
                    "title" -> if (captureTarget == "title" && progTitle.isEmpty()) {
                        progTitle = captured
                    }
                    "desc" -> if (captureTarget == "desc" && progDesc.isEmpty()) {
                        progDesc = captured
                    }
                    "category" -> if (captureTarget == "category" && progCategory.isEmpty()) {
                        progCategory = captured
                    }
                    "value" -> if (captureTarget == "value" && progRating.isEmpty()) {
                        progRating = captured
                    }
                    "rating" -> inRatingValue = false
                    "channel" -> {
                        if (inChannelTag && currentXmlChannelId.isNotEmpty()) {
                            val matched = resolveMatchingChannels(
                                xmlChannelId = currentXmlChannelId,
                                displayNames = currentDisplayNames,
                                channelsByNormalizedKey = channelsByNormalizedKey,
                                allChannels = channels
                            )
                            if (matched.isNotEmpty()) {
                                xmltvIdToChannels[currentXmlChannelId] = matched
                            }
                        }
                        inChannelTag = false
                    }
                    "programme" -> {
                        if (inProgrammeTag) {
                            val targetChannels = xmltvIdToChannels[progChannelXmlId]
                                ?: resolveMatchingChannels(
                                    xmlChannelId = progChannelXmlId,
                                    displayNames = emptyList(),
                                    channelsByNormalizedKey = channelsByNormalizedKey,
                                    allChannels = channels
                                ).takeIf { it.isNotEmpty() }

                            if (targetChannels != null &&
                                progTitle.isNotEmpty() &&
                                progStartMs > 0L &&
                                progStopMs > progStartMs &&
                                progStopMs >= windowStart &&
                                progStartMs <= windowEnd
                            ) {
                                targetChannels.forEach { ch ->
                                    val count = perChannelCount[ch.id] ?: 0
                                    if (count < 14) {
                                        perChannelCount[ch.id] = count + 1
                                        results += EpgProgramEntity(
                                            id = "xmltv_${ch.id}_$progStartMs",
                                            channelId = ch.id,
                                            title = progTitle.take(120),
                                            description = progDesc.ifBlank {
                                                "${ch.name} live schedule (${progCategory.ifBlank { ch.category }})"
                                            }.take(260),
                                            category = progCategory.ifBlank { ch.category },
                                            rating = progRating.ifBlank { ch.maturityRating },
                                            startTimeMillis = progStartMs,
                                            endTimeMillis = progStopMs,
                                            language = ch.language
                                        )
                                    }
                                }
                            }
                        }
                        inProgrammeTag = false
                    }
                }
                captureTarget = ""
                textBuf.setLength(0)
            }
        }

        saxParser.parse(inputStream, handler)
        return results
    }

    private fun resolveMatchingChannels(
        xmlChannelId: String,
        displayNames: List<String>,
        channelsByNormalizedKey: Map<String, List<ChannelEntity>>,
        allChannels: List<ChannelEntity>
    ): List<ChannelEntity> {
        val candidates = mutableListOf<ChannelEntity>()
        val idKey = normalizeName(xmlChannelId)
        if (idKey.isNotEmpty()) {
            channelsByNormalizedKey[idKey]?.let { candidates += it }
        }
        displayNames.forEach { name ->
            val key = normalizeName(name)
            if (key.isNotEmpty()) {
                channelsByNormalizedKey[key]?.let { candidates += it }
                val stripped = key.removeSuffix("hd").removeSuffix("in").removeSuffix("us")
                if (stripped.length >= 4 && stripped != key) {
                    channelsByNormalizedKey[stripped]?.let { candidates += it }
                }
            }
        }
        if (candidates.isEmpty() && displayNames.isNotEmpty()) {
            val normalizedDisplays = displayNames.map { normalizeName(it) }.filter { it.length >= 5 }
            allChannels.forEach { ch ->
                val targetKey = normalizeName(ch.xmltvChannelId.ifBlank { ch.name })
                if (targetKey.length >= 5 &&
                    normalizedDisplays.any { disp -> disp == targetKey || disp.startsWith(targetKey) || targetKey.startsWith(disp) }
                ) {
                    candidates += ch
                }
            }
        }
        return candidates.distinctBy { it.id }
    }

    companion object {
        fun normalizeName(raw: String): String =
            raw.lowercase(Locale.US)
                .replace(Regex("[^a-z0-9]"), "")

        fun parseXmltvTimestamp(raw: String?): Long {
            val clean = raw?.trim().orEmpty()
            if (clean.length < 12) return 0L

            val digitsPart = clean.take(14).padEnd(14, '0')
            val tzPart = clean.drop(14).trim().replace(":", "")

            return try {
                val sdf = SimpleDateFormat("yyyyMMddHHmmss", Locale.US)
                sdf.timeZone = parseTimeZoneOffset(tzPart)
                sdf.parse(digitsPart)?.time ?: 0L
            } catch (_: Exception) {
                0L
            }
        }

        private fun parseTimeZoneOffset(tzToken: String): TimeZone {
            if (tzToken.isBlank()) return TimeZone.getTimeZone("UTC")
            if (tzToken.equals("Z", ignoreCase = true) || tzToken.equals("UTC", ignoreCase = true)) {
                return TimeZone.getTimeZone("UTC")
            }
            val match = Regex("^([+-])(\\d{2})(\\d{2})$").find(tzToken) ?: return TimeZone.getTimeZone("UTC")
            val sign = match.groupValues[1]
            val hours = match.groupValues[2]
            val mins = match.groupValues[3]
            return TimeZone.getTimeZone("GMT$sign$hours:$mins")
        }
    }
}
