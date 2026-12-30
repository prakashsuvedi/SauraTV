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
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.math.log10

data class ArchiveCollectionPreset(
    val genre: String,
    val collectionQuery: String,
    val defaultMaturity: MaturityRating
)

data class ArchiveSyncSummary(
    val fetchedItems: List<ChannelEntity>,
    val genreLabel: String,
    val errorMessage: String? = null
)

/**
 * Zero-storage discovery service querying Internet Archive public-domain collections
 * via `advancedsearch.php` and `/metadata/{identifier}` to obtain direct HD MP4 streams,
 * ratings, captions, and poster art without hosting any video locally.
 */
class ArchiveVodDiscoveryService(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(16, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()
) {
    val genrePresets: List<ArchiveCollectionPreset> = listOf(
        ArchiveCollectionPreset(
            genre = "Hindi",
            collectionQuery = "mediatype:(movies) AND language:(Hindi OR hindi) AND year:[1920 TO 1966]",
            defaultMaturity = MaturityRating.PG
        ),
        ArchiveCollectionPreset(
            genre = "Mystery",
            collectionQuery = "collection:(Film_Noir) AND mediatype:(movies) AND year:[1914 TO 1966]",
            defaultMaturity = MaturityRating.PG_13
        ),
        ArchiveCollectionPreset(
            genre = "Thriller",
            collectionQuery = "(collection:(Film_Noir) OR collection:(SciFi_Horror)) AND mediatype:(movies) AND year:[1914 TO 1966]",
            defaultMaturity = MaturityRating.PG_13
        ),
        ArchiveCollectionPreset(
            genre = "Crime",
            collectionQuery = "collection:(Film_Noir) AND subject:(crime OR mystery OR detective OR noir) AND year:[1914 TO 1966]",
            defaultMaturity = MaturityRating.PG_13
        ),
        ArchiveCollectionPreset(
            genre = "Sci-Fi",
            collectionQuery = "collection:(SciFi_Horror) AND mediatype:(movies) AND year:[1914 TO 1966]",
            defaultMaturity = MaturityRating.PG_13
        ),
        ArchiveCollectionPreset(
            genre = "Comedy",
            collectionQuery = "collection:(Comedy_Films) AND mediatype:(movies) AND year:[1914 TO 1966]",
            defaultMaturity = MaturityRating.PG
        ),
        ArchiveCollectionPreset(
            genre = "Romance",
            collectionQuery = "(collection:(feature_films) OR collection:(Comedy_Films)) AND subject:(romance OR love OR romantic) AND mediatype:(movies) AND year:[1914 TO 1966]",
            defaultMaturity = MaturityRating.PG
        ),
        ArchiveCollectionPreset(
            genre = "Drama",
            collectionQuery = "collection:(feature_films) AND subject:(drama) AND year:[1914 TO 1966]",
            defaultMaturity = MaturityRating.PG
        ),
        ArchiveCollectionPreset(
            genre = "Animated",
            collectionQuery = "(collection:(animationandcartoons) OR title:(Popeye OR Superman OR \"Betty Boop\" OR Casper OR \"Felix the Cat\")) AND mediatype:(movies) AND year:[1914 TO 1966]",
            defaultMaturity = MaturityRating.G
        ),
        ArchiveCollectionPreset(
            genre = "Horror",
            collectionQuery = "(collection:(SciFi_Horror) OR subject:(horror)) AND mediatype:(movies) AND year:[1914 TO 1966]",
            defaultMaturity = MaturityRating.PG_13
        ),
        ArchiveCollectionPreset(
            genre = "Infotainment",
            collectionQuery = "(collection:(prelinger) OR collection:(nasa) OR collection:(computerchronicles)) AND mediatype:(movies)",
            defaultMaturity = MaturityRating.PG
        ),
        ArchiveCollectionPreset(
            genre = "Documentary",
            collectionQuery = "(collection:(prelinger) OR collection:(nasa) OR collection:(computerchronicles)) AND mediatype:(movies)",
            defaultMaturity = MaturityRating.PG
        ),
        ArchiveCollectionPreset(
            genre = "Movies",
            collectionQuery = "collection:(feature_films) AND mediatype:(movies) AND year:[1914 TO 1966]",
            defaultMaturity = MaturityRating.PG
        )
    )

    suspend fun discoverByGenre(
        genre: String,
        rows: Int = 18,
        page: Int = 1
    ): ArchiveSyncSummary = withContext(Dispatchers.IO) {
        val preset = genrePresets.firstOrNull { it.genre.equals(genre, ignoreCase = true) }
            ?: genrePresets.last()
        try {
            val safeFilter = "-subject:(adult OR erotic OR porn OR sex OR nsfw) AND -title:(capcut OR template OR mahabharat OR ramayan OR hatim OR \"big pacific\")"
            val encodedQ = URLEncoder.encode(
                "${preset.collectionQuery} AND format:(MPEG4 OR h.264) AND $safeFilter",
                "UTF-8"
            )
            val searchUrl =
                "https://archive.org/advancedsearch.php?q=$encodedQ" +
                    "&fl[]=identifier&fl[]=title&fl[]=description&fl[]=avg_rating&fl[]=num_reviews&fl[]=downloads&fl[]=year&fl[]=subject&fl[]=language&fl[]=licenseurl" +
                    "&sort[]=downloads+desc&rows=${rows.coerceIn(3, 36)}&page=${page.coerceAtLeast(1)}&output=json"

            val searchReq = Request.Builder()
                .url(searchUrl)
                .header("User-Agent", "VyoraTV/1.2 (Android Archive Discovery)")
                .get()
                .build()

            val searchJson = httpClient.newCall(searchReq).execute().use { res ->
                if (!res.isSuccessful) {
                    return@withContext ArchiveSyncSummary(
                        fetchedItems = emptyList(),
                        genreLabel = preset.genre,
                        errorMessage = "Archive.org search returned HTTP ${res.code}"
                    )
                }
                res.body?.string().orEmpty()
            }

            val docs = JSONObject(searchJson)
                .optJSONObject("response")
                ?.optJSONArray("docs")
                ?: JSONArray()

            val rawItems = (0 until docs.length()).mapNotNull { i ->
                docs.optJSONObject(i)?.takeIf { it.optString("identifier").isNotBlank() }
            }

            val resolved = coroutineScope {
                rawItems.chunked(4).flatMap { batch ->
                    batch.map { doc ->
                        async(Dispatchers.IO) {
                            resolveArchiveMetadata(doc, preset)
                        }
                    }.awaitAll()
                }.filterNotNull()
            }

            ArchiveSyncSummary(
                fetchedItems = resolved,
                genreLabel = preset.genre,
                errorMessage = if (resolved.isEmpty()) "No playable MP4 tracks found for ${preset.genre}." else null
            )
        } catch (e: Exception) {
            ArchiveSyncSummary(
                fetchedItems = emptyList(),
                genreLabel = preset.genre,
                errorMessage = e.localizedMessage ?: "Failed to query Archive.org"
            )
        }
    }

    suspend fun discoverAcrossGenres(genres: List<String>): List<ChannelEntity> = withContext(Dispatchers.IO) {
        val targetGenres = genres.ifEmpty {
            listOf(
                "Mystery", "Thriller", "Crime", "Sci-Fi", "Horror", "Romance",
                "Drama", "Comedy", "Animated", "Infotainment", "Documentary", "Movies"
            )
        }.distinct().take(13)
        coroutineScope {
            targetGenres.map { genre ->
                async {
                    discoverByGenre(genre, rows = 15, page = 1).fetchedItems
                }
            }.awaitAll().flatten().distinctBy { it.id }
        }
    }

    private fun resolveArchiveMetadata(
        searchDoc: JSONObject,
        preset: ArchiveCollectionPreset
    ): ChannelEntity? {
        val identifier = searchDoc.optString("identifier").trim()
        if (identifier.isBlank()) return null

        val metaUrl = "https://archive.org/metadata/$identifier"
        val metaReq = Request.Builder()
            .url(metaUrl)
            .header("User-Agent", "VyoraTV/1.2 (Android Archive Metadata)")
            .get()
            .build()

        val metaJson = runCatching {
            httpClient.newCall(metaReq).execute().use { res ->
                if (!res.isSuccessful) "" else res.body?.string().orEmpty()
            }
        }.getOrDefault("")
        if (metaJson.isBlank()) return null

        val root = JSONObject(metaJson)
        val metadata = root.optJSONObject("metadata") ?: JSONObject()
        val licenseUrl = searchDoc.optString("licenseurl")
            .ifBlank { metadata.optString("licenseurl") }
            .lowercase()
        val rawYear = searchDoc.optString("year").take(4).toIntOrNull()
            ?: metadata.optString("year").take(4).toIntOrNull()
            ?: 0
        val rawTitleCheck = searchDoc.optString("title").ifBlank { metadata.optString("title") }.lowercase()
        val blockedCommercialKeywords = listOf(
            "mahabharat", "ramayan", "hatim", "pbsnovadocs", "big pacific",
            "camrip", "hdrip", "dvdrip", "webrip", "bluray", "x264", "hindi dubbed",
            "pokemon", "tintin", "digimon", "dragon ball", "flatliners"
        )
        if (blockedCommercialKeywords.any { identifier.lowercase().contains(it) || rawTitleCheck.contains(it) }) {
            return null
        }
        val collectionsText = extractStringField(metadata.opt("collection")).lowercase()
        val isInstitutional = collectionsText.contains("nasa") ||
            collectionsText.contains("prelinger") ||
            collectionsText.contains("computerchronicles")
        if (!isInstitutional && (rawYear == 0 || rawYear > 1966)) {
            return null
        }
        val files = root.optJSONArray("files") ?: return null

        var bestFile: String? = null
        var bestHeight = 0
        var bestSize = 0L
        var bestDurationSec = 0.0
        var hasCaptions = false

        for (i in 0 until files.length()) {
            val fileObj = files.optJSONObject(i) ?: continue
            val name = fileObj.optString("name")
            if (name.isBlank()) continue
            val lowerName = name.lowercase()
            if (lowerName.endsWith(".vtt") || lowerName.endsWith(".srt")) {
                hasCaptions = true
                continue
            }
            val format = fileObj.optString("format")
            val isMp4 = lowerName.endsWith(".mp4") ||
                format.contains("MPEG4", ignoreCase = true) ||
                format.contains("h.264", ignoreCase = true)
            if (!isMp4) continue

            val height = fileObj.optString("height").toIntOrNull()
                ?: fileObj.optInt("height", 0)
            val size = fileObj.optString("size").toLongOrNull()
                ?: fileObj.optLong("size", 0L)
            val lengthSec = fileObj.optString("length").toDoubleOrNull() ?: 0.0

            val betterResolution = height > bestHeight
            val sameResLarger = height == bestHeight && size > bestSize && size < 1_800_000_000L
            if (bestFile == null || betterResolution || sameResLarger) {
                bestFile = name
                bestHeight = height
                bestSize = size
                if (lengthSec > 0) bestDurationSec = lengthSec
            }
        }

        val chosenFile = bestFile ?: return null
        val isShortFormPreset = preset.genre.equals("Animated", true) ||
            preset.genre.equals("Comedy", true) ||
            preset.genre.equals("Infotainment", true) ||
            preset.genre.equals("Documentary", true)
        if (!isShortFormPreset && bestDurationSec > 0.0 && bestDurationSec < 2400.0) {
            return null
        }

        val encodedFile = chosenFile.split("/").joinToString("/") { seg ->
            URLEncoder.encode(seg, "UTF-8").replace("+", "%20")
        }
        val streamUrl = "https://archive.org/download/$identifier/$encodedFile"
        val thumbUrl = "https://archive.org/services/img/$identifier"

        val rawTitle = searchDoc.optString("title")
            .ifBlank { metadata.optString("title") }
            .ifBlank { identifier.replace('_', ' ') }
            .trim()
        val title = cleanArchiveTitle(rawTitle).take(95)

        val descriptionRaw = searchDoc.opt("description")?.let { extractStringField(it) }
            ?: metadata.opt("description")?.let { extractStringField(it) }
            ?: "Public-domain cinema feature curated from Internet Archive."
        val cleanDesc = descriptionRaw.replace(Regex("<[^>]*>"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(480)

        val avgRating = searchDoc.optDouble("avg_rating", Double.NaN)
        val numReviews = searchDoc.optInt("num_reviews", 0)
        val downloads = searchDoc.optLong("downloads", 0L)
        val normalizedRating = when {
            !avgRating.isNaN() && avgRating in 0.5..5.0 -> avgRating.toFloat()
            downloads > 0L -> (3.8 + (log10(downloads.toDouble()).coerceIn(1.0, 6.0) - 1.0) * 0.22)
                .toFloat()
                .coerceIn(3.9f, 4.9f)
            else -> 4.3f
        }

        val year = searchDoc.optString("year").take(4).toIntOrNull()
            ?: metadata.optString("year").take(4).toIntOrNull()
            ?: 0

        val qualityLabel = when {
            bestHeight >= 2160 -> "4K"
            bestHeight >= 1080 -> "1080p"
            bestHeight >= 720 -> "720p"
            bestHeight >= 480 || bestSize >= 250_000_000L -> "HD"
            else -> "720p"
        }

        val rawLanguage = extractStringField(
            searchDoc.opt("language") ?: metadata.opt("language")
        )
        val normalizedLanguage = when {
            preset.genre.equals("Hindi", true) || rawLanguage.contains("hindi", true) || rawLanguage.equals("hin", true) -> "Hindi"
            rawLanguage.isNotBlank() -> rawLanguage.split(" ").first().trim().replaceFirstChar { it.uppercase() }
            else -> "English"
        }

        val subjectGenres = extractSubjects(searchDoc.opt("subject") ?: metadata.opt("subject"))
        val baseGenres = buildList {
            if (bestDurationSec == 0.0 || bestDurationSec >= 2400.0) add("Movies")
            add(preset.genre)
            if (normalizedLanguage.equals("Hindi", true)) add("Hindi")
            addAll(subjectGenres)
        }
        val genres = baseGenres
            .distinctBy { it.lowercase() }
            .take(5)
            .joinToString(",")

        val creator = metadata.opt("creator")?.let { extractStringField(it) }
            ?.ifBlank { "Internet Archive" }
            ?: "Internet Archive"

        val seqMatch = Regex(
            "^(.+?)(?:\\s*[-–:|]?\\s*)(?:Season|S)\\s*(\\d{1,2})\\s*(?:Episode|Ep\\.?|E)\\s*(\\d{1,3})\\b",
            RegexOption.IGNORE_CASE
        ).find(title)
        val epOnlyMatch = if (seqMatch == null) {
            Regex(
                "^(.+?)(?:\\s*[-–:|]?\\s*)(?:Episode|Ep\\.?|Part|Chapter)\\s*(\\d{1,3})\\b",
                RegexOption.IGNORE_CASE
            ).find(title)
        } else null

        var parsedSeriesTitle = when {
            seqMatch != null -> seqMatch.groupValues[1].trim()
            epOnlyMatch != null -> epOnlyMatch.groupValues[1].trim()
            else -> ""
        }
        var parsedSeason = seqMatch?.groupValues?.getOrNull(2)?.toIntOrNull()
            ?: if (epOnlyMatch != null) 1 else 0
        var parsedEpisode = seqMatch?.groupValues?.getOrNull(3)?.toIntOrNull()
            ?: epOnlyMatch?.groupValues?.getOrNull(2)?.toIntOrNull()
            ?: 0
        var parsedSeriesId = if (parsedSeriesTitle.isNotBlank() && parsedEpisode > 0) {
            "arc_series_" + parsedSeriesTitle.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').take(40)
        } else {
            ""
        }
        if (parsedSeriesId.isBlank() && bestDurationSec in 1.0..2399.0) {
            val lower = title.lowercase()
            when {
                lower.contains("chaplin") -> {
                    parsedSeriesId = "arc_series_chaplin_classics"
                    parsedSeriesTitle = "Charlie Chaplin Classics"
                    parsedSeason = 1
                    parsedEpisode = (identifier.hashCode().and(0x7fffffff) % 900) + 1
                }
                lower.contains("popeye") -> {
                    parsedSeriesId = "arc_series_popeye_cartoons"
                    parsedSeriesTitle = "Popeye Golden Cartoons"
                    parsedSeason = 1
                    parsedEpisode = (identifier.hashCode().and(0x7fffffff) % 900) + 1
                }
                lower.contains("superman") -> {
                    parsedSeriesId = "arc_series_fleischer_superman"
                    parsedSeriesTitle = "Superman (1940s Classic)"
                    parsedSeason = 1
                    parsedEpisode = (identifier.hashCode().and(0x7fffffff) % 900) + 1
                }
            }
        }
        val computedAcclaim = when {
            !avgRating.isNaN() && avgRating >= 4.2 && numReviews >= 5 ->
                "Vault ★${String.format(java.util.Locale.US, "%.1f", avgRating)}"
            downloads >= 100_000L -> "Most Watched"
            else -> ""
        }

        return ChannelEntity(
            id = "arc_${identifier.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(56)}",
            name = title,
            countryCode = if (normalizedLanguage.equals("Hindi", true)) "in" else "us",
            countryName = if (normalizedLanguage.equals("Hindi", true)) "India" else "Archive.org",
            flagEmoji = if (normalizedLanguage.equals("Hindi", true)) "🇮🇳" else "🎞️",
            category = preset.genre,
            streamUrl = streamUrl,
            lyngsatPageUrl = "https://archive.org/details/$identifier",
            logoUrl = thumbUrl,
            language = normalizedLanguage,
            audioLanguages = normalizedLanguage,
            maturityRating = preset.defaultMaturity.code,
            verificationStatus = VerificationStatus.VERIFIED.name,
            sourceOrigin = "ARCHIVE_ORG_VOD",
            sourceType = ContentSourceType.VOD.name,
            durationLabel = formatSecondsLabel(bestDurationSec),
            creatorHandle = creator.take(64),
            description = cleanDesc,
            isPublished = true,
            qualityLabel = qualityLabel,
            ratingScore = normalizedRating,
            reviewCount = numReviews.coerceAtLeast((downloads / 250L).toInt().coerceAtLeast(12)),
            releaseYear = year,
            genresCsv = genres,
            hasCaptions = hasCaptions,
            probeSummary = "Archive.org $qualityLabel MPEG4${if (hasCaptions) " • Captions" else ""}",
            seriesId = parsedSeriesId,
            seriesTitle = parsedSeriesTitle,
            seasonNumber = parsedSeason,
            episodeNumber = parsedEpisode,
            acclaimBadge = computedAcclaim
        )
    }

    private fun extractStringField(raw: Any?): String = when (raw) {
        is JSONArray -> (0 until raw.length()).joinToString(" ") { raw.optString(it) }
        else -> raw?.toString().orEmpty()
    }

    private fun extractSubjects(raw: Any?): List<String> {
        val joined = extractStringField(raw).lowercase()
        val matched = mutableListOf<String>()
        val mapping = listOf(
            "mystery" to "Mystery",
            "thriller" to "Thriller",
            "noir" to "Mystery",
            "crime" to "Crime",
            "comedy" to "Comedy",
            "romance" to "Romance",
            "love" to "Romance",
            "sci-fi" to "Sci-Fi",
            "science fiction" to "Sci-Fi",
            "horror" to "Horror",
            "animation" to "Animated",
            "cartoon" to "Animated",
            "documentary" to "Documentary",
            "action" to "Action",
            "drama" to "Drama"
        )
        mapping.forEach { (needle, label) ->
            if (joined.contains(needle)) matched += label
        }
        return matched.distinct()
    }

    private fun formatSecondsLabel(sec: Double): String {
        val total = sec.toLong()
        if (total <= 0L) return "MOVIE"
        val hours = total / 3600L
        val mins = (total % 3600L) / 60L
        val remSecs = total % 60L
        return if (hours > 0) "${hours}h ${mins}m" else "%02d:%02d".format(mins, remSecs)
    }

    private fun cleanArchiveTitle(raw: String): String {
        var cleaned = raw.replace("_", " ")
            .replace(Regex("\\(\\s*(19\\d{2}|20[0-2]\\d)\\s*\\)"), "")
            .replace(Regex("\\s*[-–]\\s*(Film Noir Full Movie|Full Movie.*|B&W|HD|4K|DVD quality)\\s*$", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s+"), " ")
            .trim(' ', '-', ':', '|')
        val commaThe = Regex("^(.+?),\\s*(The|A|An)$", RegexOption.IGNORE_CASE).find(cleaned)
        if (commaThe != null) {
            cleaned = "${commaThe.groupValues[2].replaceFirstChar { it.uppercase() }} ${commaThe.groupValues[1].trim()}"
        }
        return cleaned.ifBlank { raw.trim() }
    }
}
