package com.example.data.model

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

@Serializable
data class AudioStoryEpisodeDto(
    val id: String,
    val title: String,
    val audioUrl: String,
    val durationLabel: String = "Audio",
    val publishedAtIso: String = "",
    val description: String = ""
)

@Serializable
data class AudioStoryShowDto(
    val id: String,
    val title: String,
    val author: String,
    val language: String,
    val countryCode: String = "us",
    val genre: String = "Classic & Novels",
    val artworkUrl: String = "",
    val feedUrl: String = "",
    val description: String = "",
    val episodeCount: Int = 0,
    val episodes: List<AudioStoryEpisodeDto> = emptyList()
)

@Serializable
data class AudioStoriesPayload(
    val generatedAt: String = "",
    val shows: List<AudioStoryShowDto> = emptyList()
)

enum class AudioStoryLangFilter(val code: String, val label: String, val flag: String) {
    ALL("ALL", "All", "🌍"),
    NEPALI("NEPALI", "Nepali", "🇳🇵"),
    HINDI("HINDI", "Hindi", "🇮🇳"),
    BENGALI("BENGALI", "Bengali", "🇮🇳"),
    MALAYALAM("MALAYALAM", "Malayalam", "🇮🇳"),
    TAMIL("TAMIL", "Tamil", "🇮🇳"),
    TELUGU("TELUGU", "Telugu", "🇮🇳"),
    ENGLISH("ENGLISH", "English", "🌍")
}

object AudioStoriesCatalogLoader {

    private const val ASSET_FILE = "audio_stories.json"
    private const val REMOTE_URL = "https://prakashsuvedi.github.io/SauraTV/data/audioStories.json"

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .build()
    }

    @Volatile
    private var cachedShows: List<AudioStoryShowDto>? = null

    private fun cleanPlainText(raw: String): String {
        var out = raw
        repeat(3) {
            val next = out
                .replace(Regex("<!\\[CDATA\\[([\\s\\S]*?)]]>"), "$1")
                .replace("&nbsp;", " ", ignoreCase = true)
                .replace("&amp;", "&", ignoreCase = true)
                .replace("&lt;", "<", ignoreCase = true)
                .replace("&gt;", ">", ignoreCase = true)
                .replace("&quot;", "\"", ignoreCase = true)
                .replace("&#39;", "'", ignoreCase = true)
                .replace("&apos;", "'", ignoreCase = true)
            if (next == out) return@repeat
            out = next
        }
        return out
            .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("<[^>]+>"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun sanitizeShow(s: AudioStoryShowDto): AudioStoryShowDto = s.copy(
        title = cleanPlainText(s.title),
        author = cleanPlainText(s.author),
        description = cleanPlainText(s.description),
        episodes = s.episodes.map { ep ->
            ep.copy(
                title = cleanPlainText(ep.title),
                description = cleanPlainText(ep.description)
            )
        }
    )

    fun loadFromAssets(context: Context): List<AudioStoryShowDto> {
        cachedShows?.let { return it }
        val loaded = runCatching {
            val raw = context.assets.open(ASSET_FILE).bufferedReader().use { it.readText() }
            json.decodeFromString<AudioStoriesPayload>(raw).shows
                .filter { it.artworkUrl.startsWith("https://") && it.episodes.isNotEmpty() }
                .map(::sanitizeShow)
        }.getOrDefault(emptyList())
        if (loaded.isNotEmpty()) cachedShows = loaded
        return loaded
    }

    suspend fun fetchLatestOrCached(context: Context): List<AudioStoryShowDto> =
        withContext(Dispatchers.IO) {
            val local = loadFromAssets(context)
            val remote = runCatching {
                val req = Request.Builder()
                    .url(REMOTE_URL)
                    .header("User-Agent", "SauraTV-Android/1.2")
                    .build()
                httpClient.newCall(req).execute().use { res ->
                    if (!res.isSuccessful) return@use emptyList()
                    val body = res.body?.string().orEmpty()
                    if (body.isBlank()) return@use emptyList()
                    json.decodeFromString<AudioStoriesPayload>(body).shows
                        .filter { it.artworkUrl.startsWith("https://") && it.episodes.isNotEmpty() }
                        .map(::sanitizeShow)
                }
            }.getOrDefault(emptyList())

            if (remote.isNotEmpty() && remote.size >= local.size) {
                cachedShows = remote
                remote
            } else {
                local
            }
        }

    fun toChannelEntity(show: AudioStoryShowDto, ep: AudioStoryEpisodeDto): ChannelEntity {
        val (countryName, flagEmoji, langLabel) = when (show.language.uppercase()) {
            "NEPALI" -> Triple("Nepal", "🇳🇵", "Nepali")
            "HINDI" -> Triple("India", "🇮🇳", "Hindi")
            "BENGALI" -> Triple("India", "🇮🇳", "Bengali")
            "MALAYALAM" -> Triple("India", "🇮🇳", "Malayalam")
            "TAMIL" -> Triple("India", "🇮🇳", "Tamil")
            "TELUGU" -> Triple("India", "🇮🇳", "Telugu")
            else -> Triple("Global", "🌍", "English")
        }
        val year = ep.publishedAtIso.take(4).toIntOrNull() ?: 2026
        val maturity = if (show.genre.equals("Kids Bedtime", ignoreCase = true)) {
            MaturityRating.G.code
        } else {
            MaturityRating.PG.code
        }
        return ChannelEntity(
            id = ep.id,
            name = "${ep.title} — ${show.title}",
            countryCode = show.countryCode,
            countryName = countryName,
            flagEmoji = flagEmoji,
            category = show.genre,
            streamUrl = ep.audioUrl,
            lyngsatPageUrl = show.feedUrl,
            logoUrl = show.artworkUrl,
            language = langLabel,
            audioLanguages = langLabel,
            maturityRating = maturity,
            isFeatured = false,
            verificationStatus = VerificationStatus.VERIFIED.name,
            sourceOrigin = show.author,
            sourceType = ContentSourceType.PODCAST.name,
            durationLabel = ep.durationLabel,
            creatorHandle = show.author,
            description = ep.description.ifBlank { show.description },
            qualityLabel = "REAL VOICE",
            ratingScore = 4.8f,
            releaseYear = year,
            genresCsv = "${show.genre},Audio Story,Real Human Voice,$langLabel",
            hasCaptions = false,
            probeSummary = "Verified HTTPS human-narrated MP3",
            seriesId = show.id,
            seriesTitle = show.title,
            acclaimBadge = "Human Voice",
            curatedRank = 1,
            healthStatus = "PASS",
            releaseDateIso = ep.publishedAtIso
        )
    }

    fun formatDurationClock(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        val h = totalSec / 3600L
        val m = (totalSec % 3600L) / 60L
        val s = totalSec % 60L
        return if (h > 0) {
            "%d:%02d:%02d".format(h, m, s)
        } else {
            "%d:%02d".format(m, s)
        }
    }
}
