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
import okhttp3.OkHttpClient
import okhttp3.Request
import org.xml.sax.Attributes
import org.xml.sax.InputSource
import org.xml.sax.helpers.DefaultHandler
import java.io.StringReader
import java.util.concurrent.TimeUnit
import javax.xml.parsers.SAXParserFactory

data class StudioYouTubeSource(
    val id: String,
    val studioName: String,
    val channelId: String,
    val defaultGenre: String,
    val genresCsv: String,
    val language: String,
    val countryCode: String,
    val countryName: String,
    val flagEmoji: String,
    val maturity: MaturityRating = MaturityRating.PG,
    val seriesTitleHint: String = "",
    val defaultEraYear: Int = 2000,
    val isStoryFeed: Boolean = false,
    val storyAudience: String = "",
    val playlistId: String = ""
)

data class YouTubeStoryItem(
    val id: String,
    val title: String,
    val channelName: String,
    val language: String,
    val audience: String, // "Kids", "Family", "Daily Night"
    val watchUrl: String,
    val thumbnailUrl: String,
    val description: String,
    val viewCount: Long = 0L,
    val qualityScore: Int = 80
)

/**
 * Fetches legal, verified full episodes, movies, comedy, and kids animation directly
 * from rights-holder official YouTube Atom/XML RSS feeds (`youtube.com/feeds/videos.xml`).
 * Zero stream scraping, zero API key required, played strictly via official YouTube embed compliance.
 */
class StudioYouTubeRssService(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(16, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
) {
    val verifiedStudios: List<StudioYouTubeSource> = listOf(
        StudioYouTubeSource(
            id = "studio_mr_bean",
            studioName = "Mr Bean Official",
            channelId = "UCkAGrHCLFmlK3H2kd6isipg",
            defaultGenre = "Comedy",
            genresCsv = "Comedy,Classic,Family,Series,90s",
            language = "English",
            countryCode = "gb",
            countryName = "United Kingdom",
            flagEmoji = "🇬🇧",
            maturity = MaturityRating.G,
            seriesTitleHint = "Mr Bean Official",
            defaultEraYear = 1995
        ),
        StudioYouTubeSource(
            id = "studio_classic_mr_bean",
            studioName = "Classic Mr Bean",
            channelId = "UCEwIUtFBhaI2L2PuKv0KL2g",
            defaultGenre = "Comedy",
            genresCsv = "Comedy,Classic,Family,Series,90s",
            language = "English",
            countryCode = "gb",
            countryName = "United Kingdom",
            flagEmoji = "🇬🇧",
            maturity = MaturityRating.G,
            seriesTitleHint = "Mr Bean Official",
            defaultEraYear = 1993
        ),
        StudioYouTubeSource(
            id = "studio_wow_kidz",
            studioName = "WowKidz (Motu Patlu & Kids)",
            channelId = "UCqJJbvUhO5bybTZT-dKSe7w",
            defaultGenre = "Animated",
            genresCsv = "Animated,Kids,Comedy,Hindi,Series",
            language = "Hindi",
            countryCode = "in",
            countryName = "India",
            flagEmoji = "🇮🇳",
            maturity = MaturityRating.G,
            seriesTitleHint = "Motu Patlu & WowKidz",
            defaultEraYear = 2015
        ),
        StudioYouTubeSource(
            id = "studio_shemaroo_kids",
            studioName = "Shemaroo Kids",
            channelId = "UC9iBBFfq7L3ipvodSLrU8gQ",
            defaultGenre = "Animated",
            genresCsv = "Animated,Kids,Family,Hindi,Series",
            language = "Hindi",
            countryCode = "in",
            countryName = "India",
            flagEmoji = "🇮🇳",
            maturity = MaturityRating.G,
            seriesTitleHint = "Shemaroo Kids Stories",
            defaultEraYear = 2015
        ),
        StudioYouTubeSource(
            id = "studio_popeye_friends",
            studioName = "Popeye & Friends Official",
            channelId = "UCqvXAiNyn8pd9SVPclWfJTg",
            defaultGenre = "Animated",
            genresCsv = "Animated,Kids,Comedy,Classic,Series",
            language = "English",
            countryCode = "us",
            countryName = "United States",
            flagEmoji = "🇺🇸",
            maturity = MaturityRating.G,
            seriesTitleHint = "Popeye & Friends",
            defaultEraYear = 1955
        ),
        StudioYouTubeSource(
            id = "studio_rajshri",
            studioName = "Rajshri Official",
            channelId = "UCEKWXRsfUHkan-D_ljU8Asw",
            defaultGenre = "Romance",
            genresCsv = "Hindi,Romance,Drama,Movies,Classic,90s",
            language = "Hindi",
            countryCode = "in",
            countryName = "India",
            flagEmoji = "🇮🇳",
            maturity = MaturityRating.PG,
            defaultEraYear = 1994
        ),
        StudioYouTubeSource(
            id = "studio_ultra_bollywood",
            studioName = "Ultra Bollywood",
            channelId = "UCmL1WlDI8UkXDXCXcBQN9CA",
            defaultGenre = "Movies",
            genresCsv = "Hindi,Movies,90s,2000s,Drama,Romance",
            language = "Hindi",
            countryCode = "in",
            countryName = "India",
            flagEmoji = "🇮🇳",
            maturity = MaturityRating.PG,
            defaultEraYear = 1999
        ),
        StudioYouTubeSource(
            id = "studio_shemaroo_movies",
            studioName = "Shemaroo Movies",
            channelId = "UCBOmfqgTZi7yDp4-3Lr_3lA",
            defaultGenre = "Movies",
            genresCsv = "Hindi,Movies,Comedy,Drama,Action,90s",
            language = "Hindi",
            countryCode = "in",
            countryName = "India",
            flagEmoji = "🇮🇳",
            maturity = MaturityRating.PG,
            defaultEraYear = 1998
        ),
        StudioYouTubeSource(
            id = "studio_venus_movies",
            studioName = "Venus Movies",
            channelId = "UCpcsv3Ow-8IhoUGDEfPetsQ",
            defaultGenre = "Movies",
            genresCsv = "Hindi,Movies,Romance,Action,90s,2000s",
            language = "Hindi",
            countryCode = "in",
            countryName = "India",
            flagEmoji = "🇮🇳",
            maturity = MaturityRating.PG,
            defaultEraYear = 1997
        ),
        StudioYouTubeSource(
            id = "studio_b4u_movies",
            studioName = "B4U Movies",
            channelId = "UCAB29sl-DN4Gq3GL1Cj_OlQ",
            defaultGenre = "Movies",
            genresCsv = "Hindi,Movies,Comedy,Drama,2000s",
            language = "Hindi",
            countryCode = "in",
            countryName = "India",
            flagEmoji = "🇮🇳",
            maturity = MaturityRating.PG,
            defaultEraYear = 2003
        ),
        StudioYouTubeSource(
            id = "studio_goldmines",
            studioName = "Goldmines Telefilms",
            channelId = "UCyoXW-Dse7fURq30EWl_CUA",
            defaultGenre = "Action",
            genresCsv = "Hindi,Movies,Action,Thriller,Drama",
            language = "Hindi",
            countryCode = "in",
            countryName = "India",
            flagEmoji = "🇮🇳",
            maturity = MaturityRating.PG_13,
            defaultEraYear = 2018
        ),
        StudioYouTubeSource(
            id = "studio_tvf",
            studioName = "The Viral Fever",
            channelId = "UCNJcSUSzUeFm8W9P7UUlSeQ",
            defaultGenre = "Drama",
            genresCsv = "Hindi,Drama,Comedy,Series",
            language = "Hindi",
            countryCode = "in",
            countryName = "India",
            flagEmoji = "🇮🇳",
            maturity = MaturityRating.PG_13,
            seriesTitleHint = "TVF Originals",
            defaultEraYear = 2021
        ),
        StudioYouTubeSource(
            id = "studio_dw_doc",
            studioName = "DW Documentary",
            channelId = "UCW39zufHfsuGgpLviKh297Q",
            defaultGenre = "Infotainment",
            genresCsv = "Infotainment,Documentary,Science,History,Mystery",
            language = "English",
            countryCode = "de",
            countryName = "Germany",
            flagEmoji = "🇩🇪",
            maturity = MaturityRating.PG,
            defaultEraYear = 2023
        ),
        StudioYouTubeSource(
            id = "studio_ted_ed",
            studioName = "TED-Ed",
            channelId = "UCsooa4yRKGN_zEE8iknghZA",
            defaultGenre = "Infotainment",
            genresCsv = "Infotainment,Science,History,Animated,Series",
            language = "English",
            countryCode = "us",
            countryName = "United States",
            flagEmoji = "🇺🇸",
            maturity = MaturityRating.G,
            seriesTitleHint = "TED-Ed Science & History",
            defaultEraYear = 2022
        ),
        StudioYouTubeSource(
            id = "studio_nasa",
            studioName = "NASA Official",
            channelId = "UCLA_DiR1FfKNvjuUpBHmylQ",
            defaultGenre = "Science",
            genresCsv = "Science,Sci-Fi,Documentary,Infotainment,Series",
            language = "English",
            countryCode = "us",
            countryName = "United States",
            flagEmoji = "🇺🇸",
            maturity = MaturityRating.G,
            seriesTitleHint = "NASA Missions & Space",
            defaultEraYear = 2024
        ),
        StudioYouTubeSource(
            id = "studio_doordarshan",
            studioName = "Doordarshan National",
            channelId = "UCSjPe5kinQtwcyHcFJyyMfw",
            defaultGenre = "Entertainment",
            genresCsv = "Hindi,Classic,History,Drama,90s,Series",
            language = "Hindi",
            countryCode = "in",
            countryName = "India",
            flagEmoji = "🇮🇳",
            maturity = MaturityRating.PG,
            seriesTitleHint = "Doordarshan Originals",
            defaultEraYear = 1995
        ),
        // ============================================================
        // NEPAL OFFICIAL CINEMA & FREE-TO-AIR BROADCASTERS
        // ============================================================
        StudioYouTubeSource(
            id = "studio_highlights_nepal",
            studioName = "HighlightsNepal",
            channelId = "UCrzyJYtjLOTfnUur8hsr7ow",
            defaultGenre = "Movies",
            genresCsv = "Nepali,Movies,Drama,Comedy,Romance,Action,Thriller",
            language = "Nepali",
            countryCode = "np",
            countryName = "Nepal",
            flagEmoji = "🇳🇵",
            maturity = MaturityRating.PG,
            defaultEraYear = 2022
        ),
        StudioYouTubeSource(
            id = "studio_budha_subba_movies",
            studioName = "Budha Subba Digital",
            channelId = "UC3Jc8KiWhGUlPSVW6YhO5Ug",
            defaultGenre = "Movies",
            genresCsv = "Nepali,Movies,Romance,Comedy,Drama,Thriller,Classic",
            language = "Nepali",
            countryCode = "np",
            countryName = "Nepal",
            flagEmoji = "🇳🇵",
            maturity = MaturityRating.PG,
            defaultEraYear = 2020,
            playlistId = "PLPSUaA7HqKP8z39DiZvwhrKXhRm0D6Mb_"
        ),
        StudioYouTubeSource(
            id = "studio_osr_digital",
            studioName = "OSR Digital",
            channelId = "UCxCoea3ulOukfXiYAm87ZIA",
            defaultGenre = "Movies",
            genresCsv = "Nepali,Movies,Comedy,Drama,Romance",
            language = "Nepali",
            countryCode = "np",
            countryName = "Nepal",
            flagEmoji = "🇳🇵",
            maturity = MaturityRating.PG,
            defaultEraYear = 2021
        ),
        StudioYouTubeSource(
            id = "studio_kantipur_tv",
            studioName = "Kantipur TV HD",
            channelId = "UC3yDoaqQzOd1bNP74ZrGPTA",
            defaultGenre = "News",
            genresCsv = "Nepali,News,Live TV,Entertainment,Documentary",
            language = "Nepali",
            countryCode = "np",
            countryName = "Nepal",
            flagEmoji = "🇳🇵",
            maturity = MaturityRating.PG,
            seriesTitleHint = "Kantipur Samachar & Shows",
            defaultEraYear = 2026
        ),
        StudioYouTubeSource(
            id = "studio_himalaya_tv",
            studioName = "Himalaya TV",
            channelId = "UCczsYSRGukY9LA7Fd_govMw",
            defaultGenre = "Entertainment",
            genresCsv = "Nepali,News,Entertainment,Reality,Series",
            language = "Nepali",
            countryCode = "np",
            countryName = "Nepal",
            flagEmoji = "🇳🇵",
            maturity = MaturityRating.PG,
            seriesTitleHint = "Himalaya TV Nepal",
            defaultEraYear = 2026
        )
    )

    val verifiedStorySources: List<StudioYouTubeSource> = listOf(
        StudioYouTubeSource(
            id = "story_saigrace_ne",
            studioName = "Saigrace Pokharel",
            channelId = "UCqPbJJw1gQZqGFFb9hwBmBA",
            defaultGenre = "Story",
            genresCsv = "Nepali,Story,Night Story,Romance,Drama",
            language = "Nepali",
            countryCode = "np",
            countryName = "Nepal",
            flagEmoji = "🇳🇵",
            maturity = MaturityRating.PG,
            isStoryFeed = true,
            storyAudience = "Daily Night"
        ),
        StudioYouTubeSource(
            id = "story_kookoo_hi",
            studioName = "Koo Koo TV Hindi",
            channelId = "UCZNr3-bxFbzfLzbiJ_rJ5zw",
            defaultGenre = "Story",
            genresCsv = "Hindi,Story,Kids,Moral,Animated,Night Story",
            language = "Hindi",
            countryCode = "in",
            countryName = "India",
            flagEmoji = "🇮🇳",
            maturity = MaturityRating.G,
            isStoryFeed = true,
            storyAudience = "Kids"
        ),
        StudioYouTubeSource(
            id = "story_english_fairy",
            studioName = "English Fairy Tales",
            channelId = "UC8mWYDxedkJmUReAiA3ze9w",
            defaultGenre = "Story",
            genresCsv = "English,Story,Kids,Fairy Tale,Animated,Night Story",
            language = "English",
            countryCode = "us",
            countryName = "United States",
            flagEmoji = "🇺🇸",
            maturity = MaturityRating.G,
            isStoryFeed = true,
            storyAudience = "Kids"
        ),
        StudioYouTubeSource(
            id = "story_get_sleepy_en",
            studioName = "Get Sleepy",
            channelId = "UCtOOJcon2npC5P3aebUzKpQ",
            defaultGenre = "Story",
            genresCsv = "English,Story,Night Story,Sleep,Relaxation",
            language = "English",
            countryCode = "gb",
            countryName = "United Kingdom",
            flagEmoji = "🇬🇧",
            maturity = MaturityRating.PG,
            isStoryFeed = true,
            storyAudience = "Daily Night"
        )
    )

    suspend fun fetchAllStudioFeeds(): List<ChannelEntity> = withContext(Dispatchers.IO) {
        coroutineScope {
            verifiedStudios.map { studio ->
                async {
                    runCatching { fetchStudioFeed(studio) }.getOrDefault(emptyList())
                }
            }.awaitAll().flatten().distinctBy { it.id }
                .sortedByDescending { QualityGateScorer.rankChannel(it) }
        }
    }

    suspend fun fetchStoryFeeds(): List<YouTubeStoryItem> = withContext(Dispatchers.IO) {
        coroutineScope {
            verifiedStorySources.map { source ->
                async {
                    runCatching {
                        fetchStudioFeed(source).map { entity ->
                            YouTubeStoryItem(
                                id = entity.id,
                                title = entity.name,
                                channelName = source.studioName,
                                language = source.language,
                                audience = source.storyAudience.ifBlank { "Family" },
                                watchUrl = entity.streamUrl,
                                thumbnailUrl = entity.logoUrl,
                                description = entity.description,
                                viewCount = entity.reviewCount.toLong() * 500L,
                                qualityScore = (entity.ratingScore * 20f).toInt().coerceIn(60, 99)
                            )
                        }
                    }.getOrDefault(emptyList())
                }
            }.awaitAll().flatten().distinctBy { it.id }
        }
    }

    suspend fun fetchStudioFeed(studio: StudioYouTubeSource): List<ChannelEntity> = withContext(Dispatchers.IO) {
        val url = if (studio.playlistId.isNotBlank()) {
            "https://www.youtube.com/feeds/videos.xml?playlist_id=${studio.playlistId}"
        } else {
            "https://www.youtube.com/feeds/videos.xml?channel_id=${studio.channelId}"
        }
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "VyoraTV/2.0 (Official YouTube RSS Reader)")
            .get()
            .build()
        val xml = httpClient.newCall(req).execute().use { res ->
            if (!res.isSuccessful) return@withContext emptyList()
            res.body?.string().orEmpty()
        }
        if (xml.isBlank()) return@withContext emptyList()
        parseAtomFeedXml(xml, studio)
    }

    internal fun parseAtomFeedXml(
        xml: String,
        studio: StudioYouTubeSource
    ): List<ChannelEntity> {
        val results = mutableListOf<ChannelEntity>()
        val saxFactory = SAXParserFactory.newInstance().apply {
            isNamespaceAware = true
        }
        val parser = saxFactory.newSAXParser()

        val handler = object : DefaultHandler() {
            private var inEntry = false
            private var currentTag = ""
            private val videoIdBuf = StringBuilder()
            private val titleBuf = StringBuilder()
            private val publishedBuf = StringBuilder()
            private val descBuf = StringBuilder()
            private var thumbUrl = ""
            private var viewCount = 0L
            private var starAverage = 0f
            private var starCount = 0
            private var entryIndex = 0

            override fun startElement(
                uri: String?,
                localName: String?,
                qName: String?,
                attributes: Attributes?
            ) {
                val tag = localName?.takeIf { it.isNotBlank() }
                    ?: qName?.substringAfter(':').orEmpty()
                currentTag = tag
                if (tag == "entry") {
                    inEntry = true
                    videoIdBuf.clear()
                    titleBuf.clear()
                    publishedBuf.clear()
                    descBuf.clear()
                    thumbUrl = ""
                    viewCount = 0L
                    starAverage = 0f
                    starCount = 0
                } else if (inEntry && tag == "thumbnail") {
                    val attrUrl = attributes?.getValue("url").orEmpty()
                    if (attrUrl.isNotBlank()) thumbUrl = attrUrl
                } else if (inEntry && tag == "statistics") {
                    viewCount = attributes?.getValue("views")?.toLongOrNull() ?: viewCount
                } else if (inEntry && tag == "starRating") {
                    starAverage = attributes?.getValue("average")?.toFloatOrNull() ?: starAverage
                    starCount = attributes?.getValue("count")?.toIntOrNull() ?: starCount
                }
            }

            override fun characters(ch: CharArray, start: Int, length: Int) {
                if (!inEntry) return
                when (currentTag) {
                    "videoId" -> videoIdBuf.append(ch, start, length)
                    "title" -> titleBuf.append(ch, start, length)
                    "published" -> publishedBuf.append(ch, start, length)
                    "description" -> if (descBuf.length < 500) descBuf.append(ch, start, length)
                }
            }

            override fun endElement(uri: String?, localName: String?, qName: String?) {
                val tag = localName?.takeIf { it.isNotBlank() }
                    ?: qName?.substringAfter(':').orEmpty()
                if (tag == "entry" && inEntry) {
                    inEntry = false
                    val cleanId = videoIdBuf.toString().trim()
                    val cleanTitle = titleBuf.toString().trim()
                    val published = publishedBuf.toString().trim()
                    val description = descBuf.toString().trim()
                    val isMovieStudio = studio.genresCsv.contains("Movies", ignoreCase = true)
                    val qualityOk = if (studio.isStoryFeed) {
                        cleanTitle.isNotBlank() && !QualityGateScorer.isClipOrPromo(cleanTitle, requireFullMovieMarker = false)
                    } else {
                        isQualityRelease(cleanTitle, studio)
                    }
                    if (cleanId.length == 11 && cleanTitle.isNotBlank() && qualityOk) {
                        entryIndex++
                        val displayTitle = cleanDisplayTitle(cleanTitle)
                        val extractedYear = Regex("""\b(19\d{2}|20[0-2]\d)\b""")
                            .find("$cleanTitle $published")
                            ?.groupValues
                            ?.getOrNull(1)
                            ?.toIntOrNull()
                            ?: studio.defaultEraYear
                        val publishedEpoch = parseIsoPublishedMs(published)
                        val breakdown = QualityGateScorer.score(
                            title = cleanTitle,
                            viewCount = viewCount,
                            starAverage = starAverage,
                            starCount = starCount,
                            publishedEpochMs = publishedEpoch,
                            isHdVerified = true,
                            isOfficialSource = true,
                            requireFullMovieMarker = isMovieStudio && !studio.isStoryFeed
                        )
                        val enrichedGenres = QualityGateScorer.inferGenres(
                            title = cleanTitle,
                            description = description,
                            baseGenresCsv = studio.genresCsv
                        )
                        val isDocFeature = studio.id == "studio_dw_doc" ||
                            (studio.id == "studio_nasa" && cleanTitle.contains("Full Documentary", ignoreCase = true))
                        val seriesId = when {
                            isDocFeature || studio.isStoryFeed -> ""
                            studio.seriesTitleHint.isNotBlank() -> "yt_${studio.id}"
                            else -> ""
                        }
                        val resolvedThumb = thumbUrl.ifBlank {
                            "https://img.youtube.com/vi/$cleanId/hqdefault.jpg"
                        }
                        val watchUrl = "https://www.youtube.com/watch?v=$cleanId"
                        val computedRating = if (starAverage > 0f) {
                            starAverage.coerceIn(3.5f, 5.0f)
                        } else {
                            (3.8f + (breakdown.totalScore / 100f) * 1.1f).coerceIn(4.0f, 4.9f)
                        }
                        val computedReviews = when {
                            starCount > 0 -> starCount
                            viewCount > 0L -> (viewCount / 500L).toInt().coerceIn(50, 500_000)
                            else -> 420
                        }
                        results += ChannelEntity(
                            id = "ytrss_${studio.id}_$cleanId",
                            name = displayTitle.take(90),
                            countryCode = studio.countryCode,
                            countryName = studio.countryName,
                            flagEmoji = studio.flagEmoji,
                            category = studio.defaultGenre,
                            streamUrl = watchUrl,
                            lyngsatPageUrl = "https://www.youtube.com/channel/${studio.channelId}",
                            logoUrl = resolvedThumb,
                            language = studio.language,
                            audioLanguages = studio.language,
                            maturityRating = studio.maturity.code,
                            isFeatured = breakdown.totalScore >= 82 || entryIndex <= 2,
                            verificationStatus = VerificationStatus.VERIFIED.name,
                            sourceOrigin = studio.studioName,
                            sourceType = ContentSourceType.YOUTUBE.name,
                            durationLabel = when {
                                studio.isStoryFeed -> studio.storyAudience.ifBlank { "STORY" }.uppercase()
                                isMovieStudio || isDocFeature -> "FULL MOVIE"
                                else -> "EPISODE"
                            },
                            creatorHandle = studio.studioName,
                            description = description.ifBlank {
                                "Official verified release from ${studio.studioName}: $cleanTitle"
                            }.take(460),
                            isPublished = true,
                            qualityLabel = "1080p",
                            ratingScore = computedRating,
                            reviewCount = computedReviews,
                            releaseYear = extractedYear,
                            genresCsv = enrichedGenres,
                            hasCaptions = true,
                            probeSummary = when {
                                studio.isStoryFeed -> "Story • ${studio.language} • ${studio.storyAudience}"
                                isMovieStudio || isDocFeature -> "Score ${breakdown.totalScore} • Feature Film • ${studio.studioName}"
                                else -> "Score ${breakdown.totalScore} • Verified Series • ${studio.studioName}"
                            },
                            seriesId = seriesId,
                            seriesTitle = if (seriesId.isNotBlank()) studio.seriesTitleHint else "",
                            seasonNumber = if (seriesId.isNotBlank()) 1 else 0,
                            episodeNumber = if (seriesId.isNotBlank()) entryIndex else 0,
                            acclaimBadge = breakdown.badge,
                            curatedRank = (100 - breakdown.totalScore).coerceIn(1, 200)
                        )
                    }
                }
                currentTag = ""
            }
        }

        parser.parse(InputSource(StringReader(xml)), handler)
        return results
    }

    private fun parseIsoPublishedMs(iso: String): Long {
        if (iso.length < 10) return 0L
        return runCatching {
            val fmt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).apply {
                timeZone = java.util.TimeZone.getTimeZone("UTC")
            }
            fmt.parse(iso.take(10))?.time ?: 0L
        }.getOrDefault(0L)
    }

    internal fun isQualityRelease(title: String, studio: StudioYouTubeSource): Boolean {
        val lower = title.lowercase()
        val universalReject = listOf(
            "official trailer", "teaser", "coming soon", "promo ", " promo",
            "releasing tomorrow", "releasing on ", "watch now on ", "available on ",
            "streaming now on", "dgo app", "mero streaming", "#shorts",
            "jukebox", "lyrical video", "full audio song", "video song", "logo.3gp"
        )
        if (universalReject.any { lower.contains(it) }) return false

        val isMovieStudio = studio.genresCsv.contains("Movies", ignoreCase = true)
        if (!isMovieStudio) return true

        val clipReject = listOf(
            "movie scene", "best scene", "comedy scene", "action scene",
            "romantic scene", "emotional scene", "climax scene", "police station scene",
            "funny clips", "best scenes", "song |", "| song", "dialogue"
        )
        if (clipReject.any { lower.contains(it) } || lower.endsWith(" scene") || lower.endsWith(" scenes")) {
            return false
        }
        return lower.contains("full movie") ||
            lower.contains("full hindi movie") ||
            lower.contains("full hd movie") ||
            lower.contains("full 4k movie") ||
            lower.contains("फुल मूवी") ||
            lower.contains("स्पेशल मूवी") ||
            lower.contains("हिंदी डब्ड मूवी") ||
            lower.contains("हिंदी फिल्म") ||
            lower.contains("फिल्म |") ||
            (lower.contains("superhit") && lower.contains("movie") && !lower.contains("scene")) ||
            (lower.contains("blockbuster") && lower.contains("movie") && !lower.contains("scene"))
    }

    internal fun cleanDisplayTitle(rawTitle: String): String {
        val segments = rawTitle.split("|")
            .map { it.trim() }
            .filter { it.isNotBlank() }
        val nonGarbage = segments.filter { seg ->
            val l = seg.lowercase()
            !l.startsWith("watch ") &&
                !l.contains("@") &&
                !l.contains("full movie") &&
                !l.contains("full hindi movie") &&
                !l.contains("superhit") &&
                !l.contains("blockbuster") &&
                !l.contains("action movies") &&
                !l.contains("hindi dubbed") &&
                !l.contains("4k") &&
                !l.contains("full hd")
        }
        val chosen = (nonGarbage.firstOrNull { seg ->
            seg.any { it in 'A'..'Z' || it in 'a'..'z' } && seg.length in 3..52
        } ?: segments.firstOrNull() ?: rawTitle)
            .replace(Regex("[\\uD83C-\\uDBFF\\uDC00-\\uDFFF]+"), "")
            .replace(Regex("\\s*\\(?(full\\s+hindi\\s+movie|full\\s+movie|full\\s+hd|4k\\s+ultra\\s+hd|4k|hd)\\)?\\s*", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("\\s+"), " ")
            .trim(' ', '-', ':', '|', '•')
        return if (chosen.length >= 3) chosen else rawTitle.trim()
    }
}
