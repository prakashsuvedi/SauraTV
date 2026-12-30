package com.example.data.network

import com.example.data.model.PodcastEpisode
import com.example.data.model.PodcastShow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import org.xml.sax.Attributes
import org.xml.sax.InputSource
import org.xml.sax.helpers.DefaultHandler
import java.io.StringReader
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import javax.xml.parsers.SAXParserFactory

data class PodcastCatalogPreset(
    val id: String,
    val label: String,
    val searchTerm: String,
    val country: String
)

/**
 * Discovers free, public RSS podcasts via Apple iTunes Search API (no API key required)
 * and parses direct HTTPS `<enclosure>` audio URLs from podcast RSS XML feeds for Media3 playback.
 */
class PodcastDiscoveryService(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(16, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
) {
    private val json = Json { ignoreUnknownKeys = true }

    val categoryPresets: List<PodcastCatalogPreset> = listOf(
        PodcastCatalogPreset("pod_india", "India Trending", "hindi stories bollywood india", "IN"),
        PodcastCatalogPreset("pod_mystery", "Mystery & Crime", "mystery thriller detective stories", "US"),
        PodcastCatalogPreset("pod_comedy", "Comedy", "comedy standup laugh", "IN"),
        PodcastCatalogPreset("pod_scifi", "Sci-Fi & Drama", "sci fi audio drama fiction", "US"),
        PodcastCatalogPreset("pod_infotainment", "History & Science", "history science documentary", "US"),
        PodcastCatalogPreset("pod_sports", "Cricket & Sports", "cricket football sports talk", "IN"),
        PodcastCatalogPreset("pod_kids", "Kids Bedtime Stories", "kids bedtime stories", "US"),
        PodcastCatalogPreset("pod_hindi_comedy", "Hindi Storytelling", "hindi comedy storytelling", "IN"),
        PodcastCatalogPreset("pod_90s", "90s Retro & Movies", "90s pop culture movies", "US"),
        PodcastCatalogPreset("pod_horror", "Horror & Spooky", "horror ghost spooky stories", "US"),
        PodcastCatalogPreset("pod_space", "Space & Tech", "science technology space", "US"),
        PodcastCatalogPreset("pod_news", "World News Brief", "world news daily briefing", "GB")
    )

    suspend fun fetchFeaturedPodcastShows(): List<PodcastShow> = withContext(Dispatchers.IO) {
        coroutineScope {
            categoryPresets.map { preset ->
                async {
                    runCatching {
                        searchShows(term = preset.searchTerm, country = preset.country, limit = 12)
                    }.getOrDefault(emptyList())
                }
            }.awaitAll().flatten().distinctBy { it.feedUrl }
        }
    }

    suspend fun searchShows(
        term: String,
        country: String = "IN",
        limit: Int = 20
    ): List<PodcastShow> = withContext(Dispatchers.IO) {
        val q = URLEncoder.encode(term.ifBlank { "stories" }, "UTF-8")
        val url = "https://itunes.apple.com/search?term=$q&entity=podcast&country=${country.uppercase()}&limit=${limit.coerceIn(5, 40)}"
        val body = runCatching {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "VyoraTV/2.0 (Android Podcast Client)")
                .get()
                .build()
            httpClient.newCall(req).execute().use { res ->
                if (!res.isSuccessful) "" else res.body?.string().orEmpty()
            }
        }.getOrDefault("")
        if (body.isBlank()) return@withContext emptyList()
        parseItunesPodcastSearchJson(body, country)
    }

    internal fun parseItunesPodcastSearchJson(jsonText: String, countryCode: String): List<PodcastShow> {
        val root = json.parseToJsonElement(jsonText) as? JsonObject ?: return emptyList()
        val results = root["results"] as? JsonArray ?: return emptyList()
        val shows = mutableListOf<PodcastShow>()
        for (elem in results) {
            val item = elem as? JsonObject ?: continue
            val feedUrl = item["feedUrl"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            val title = item["collectionName"]?.jsonPrimitive?.contentOrNull?.trim()
                ?.ifBlank { item["trackName"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty() }
                .orEmpty()
            if (title.isBlank() || !feedUrl.startsWith("https://", ignoreCase = true)) continue
            val genre = item["primaryGenreName"]?.jsonPrimitive?.contentOrNull?.trim()
                ?.ifBlank { "Podcast" } ?: "Podcast"
            if (genre.contains("explicit", true) && title.contains("xxx", true)) continue
            val artwork = item["artworkUrl600"]?.jsonPrimitive?.contentOrNull?.trim()
                ?.ifBlank { item["artworkUrl100"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty() }
                ?.takeIf { it.startsWith("https://", true) }
                .orEmpty()
            val author = item["artistName"]?.jsonPrimitive?.contentOrNull?.trim()
                ?.ifBlank { "Podcast Creator" } ?: "Podcast Creator"
            val trackCount = item["trackCount"]?.jsonPrimitive?.intOrNull ?: 0
            val id = "podshow_${shortHash(feedUrl)}"
            shows += PodcastShow(
                id = id,
                title = title,
                author = author,
                genre = genre,
                countryCode = countryCode.lowercase(),
                artworkUrl = artwork,
                feedUrl = feedUrl,
                episodeCount = trackCount
            )
        }
        return shows
    }

    suspend fun fetchEpisodesForShow(
        show: PodcastShow,
        maxEpisodes: Int = 20
    ): List<PodcastEpisode> = withContext(Dispatchers.IO) {
        val xml = runCatching {
            val req = Request.Builder()
                .url(show.feedUrl)
                .header("User-Agent", "VyoraTV/2.0 (Android Podcast RSS)")
                .get()
                .build()
            httpClient.newCall(req).execute().use { res ->
                if (!res.isSuccessful) "" else res.body?.string().orEmpty()
            }
        }.getOrDefault("")
        if (xml.isBlank()) return@withContext emptyList()
        parseRssEpisodesXml(xml, show, maxEpisodes)
    }

    internal fun parseRssEpisodesXml(
        xml: String,
        show: PodcastShow,
        maxEpisodes: Int = 20
    ): List<PodcastEpisode> {
        val episodes = mutableListOf<PodcastEpisode>()
        val saxFactory = SAXParserFactory.newInstance().apply {
            isNamespaceAware = true
        }
        val parser = saxFactory.newSAXParser()
        val language = if (show.countryCode.equals("in", true)) "Hindi / English" else "English"

        val handler = object : DefaultHandler() {
            private var inItem = false
            private var currentTag = ""
            private val titleBuf = StringBuilder()
            private val descBuf = StringBuilder()
            private val durationBuf = StringBuilder()
            private val pubDateBuf = StringBuilder()
            private var audioUrl = ""
            private var itemArtwork = ""

            override fun startElement(
                uri: String?,
                localName: String?,
                qName: String?,
                attributes: Attributes?
            ) {
                if (episodes.size >= maxEpisodes) return
                val tag = localName?.takeIf { it.isNotBlank() }
                    ?: qName?.substringAfter(':').orEmpty()
                currentTag = tag
                if (tag == "item") {
                    inItem = true
                    titleBuf.clear()
                    descBuf.clear()
                    durationBuf.clear()
                    pubDateBuf.clear()
                    audioUrl = ""
                    itemArtwork = ""
                } else if (inItem && tag == "enclosure") {
                    val encUrl = attributes?.getValue("url").orEmpty().trim()
                    val encType = attributes?.getValue("type").orEmpty().lowercase()
                    if (encUrl.startsWith("https://", true) &&
                        (encType.isBlank() || encType.contains("audio") || encUrl.contains(".mp3", true) || encUrl.contains(".m4a", true))
                    ) {
                        audioUrl = encUrl
                    }
                } else if (inItem && tag == "image") {
                    val href = attributes?.getValue("href").orEmpty().trim()
                    if (href.startsWith("https://", true)) itemArtwork = href
                }
            }

            override fun characters(ch: CharArray, start: Int, length: Int) {
                if (!inItem || episodes.size >= maxEpisodes) return
                when (currentTag) {
                    "title" -> titleBuf.append(ch, start, length)
                    "description", "summary" -> if (descBuf.length < 450) descBuf.append(ch, start, length)
                    "duration" -> durationBuf.append(ch, start, length)
                    "pubDate" -> pubDateBuf.append(ch, start, length)
                }
            }

            override fun endElement(uri: String?, localName: String?, qName: String?) {
                val tag = localName?.takeIf { it.isNotBlank() }
                    ?: qName?.substringAfter(':').orEmpty()
                if (tag == "item" && inItem && episodes.size < maxEpisodes) {
                    inItem = false
                    val cleanTitle = titleBuf.toString().trim()
                    val cleanAudio = audioUrl.trim()
                    if (cleanTitle.isNotBlank() && cleanAudio.startsWith("https://", true)) {
                        val cleanDesc = descBuf.toString()
                            .replace(Regex("<[^>]*>"), " ")
                            .replace(Regex("\\s+"), " ")
                            .trim()
                            .take(360)
                        episodes += PodcastEpisode(
                            id = "podep_${shortHash("$cleanTitle|$cleanAudio")}",
                            showTitle = show.title,
                            title = cleanTitle.take(100),
                            description = cleanDesc,
                            audioUrl = cleanAudio,
                            artworkUrl = itemArtwork.ifBlank { show.artworkUrl },
                            durationLabel = formatDurationTag(durationBuf.toString().trim()),
                            publishedLabel = pubDateBuf.toString().trim().take(16),
                            genre = show.genre,
                            language = language
                        )
                    }
                }
                currentTag = ""
            }
        }

        parser.parse(InputSource(StringReader(xml)), handler)
        return episodes
    }

    private fun formatDurationTag(raw: String): String {
        if (raw.isBlank()) return "POD"
        if (raw.contains(":")) return raw.take(8)
        val secs = raw.toLongOrNull() ?: return "POD"
        val mins = (secs / 60L).coerceAtLeast(1L)
        return "${mins}m"
    }

    private fun shortHash(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return digest.take(6).joinToString("") { "%02x".format(it) }
    }
}
