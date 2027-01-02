package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class ThemeMode(val label: String) {
    DARK("Obsidian"),
    LIGHT("Alabaster"),
    SYSTEM("System");

    companion object {
        fun fromName(name: String): ThemeMode =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: DARK
    }
}

enum class ThemePalette(
    val displayName: String,
    val subtitle: String,
    val isDark: Boolean
) {
    CINEMATIC_DARK(
        displayName = "Cinematic Dark",
        subtitle = "Deep obsidian theater with royal violet & sapphire accents",
        isDark = true
    ),
    VIBRANT_NEON(
        displayName = "Vibrant Neon",
        subtitle = "Electric cyber night with glowing magenta & hyper cyan",
        isDark = true
    ),
    CLEAN_MINIMALIST(
        displayName = "Clean Minimalist",
        subtitle = "Crisp architectural daylight with slate ink & Swiss cobalt",
        isDark = false
    );

    companion object {
        fun fromName(name: String): ThemePalette =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: CINEMATIC_DARK
    }
}

enum class ContentSourceType(val label: String, val shortLabel: String) {
    LIVE_TV("Live TV", "LIVE"),
    YOUTUBE("YouTube", "YT"),
    VOD("VOD Cinema", "VOD"),
    TIKTOK("TikTok Shorts", "REEL"),
    RADIO_FM("Live Radio & FM", "FM"),
    PODCAST("Podcasts", "POD");

    val isAudioOnly: Boolean
        get() = this == RADIO_FM || this == PODCAST

    companion object {
        fun fromName(value: String): ContentSourceType =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: LIVE_TV
    }
}

enum class DecadeEraFilter(val label: String, val badge: String) {
    ALL("All Eras", "ALL"),
    ERA_90S("90s Golden Era", "90s"),
    ERA_2000S("2000s Hits", "00s"),
    CLASSIC_VAULT("Classic Vault", "CLASSIC"),
    MODERN("2010s–Now", "NEW");

    fun matches(releaseYear: Int, title: String = "", description: String = "", genresCsv: String = ""): Boolean {
        if (this == ALL) return true
        if (releaseYear in 1990..1999) return this == ERA_90S
        if (releaseYear in 2000..2009) return this == ERA_2000S
        if (releaseYear in 1900..1989) return this == CLASSIC_VAULT
        if (releaseYear >= 2010) return this == MODERN
        val hint = "$title $description $genresCsv".lowercase()
        return when (this) {
            ALL -> true
            ERA_90S -> hint.contains("199") || hint.contains("90s")
            ERA_2000S -> hint.contains("200") || hint.contains("2000s")
            CLASSIC_VAULT -> hint.contains("classic") || hint.contains("vintage") || hint.contains("retro") || hint.contains("noir") || hint.contains("popeye") || hint.contains("fleischer")
            MODERN -> hint.contains("202") || hint.contains("201") || hint.contains("new") || hint.contains("trending")
        }
    }
}

enum class MaturityRating(val code: String, val label: String, val level: Int) {
    G("G", "Kids Only (G)", 0),
    PG("PG", "Family (PG)", 1),
    PG_13("PG-13", "Teen (PG-13)", 2),
    TV_14("TV-14", "All Channels (14+)", 3);

    companion object {
        fun fromCode(code: String): MaturityRating =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: PG
    }
}

enum class VerificationStatus(val label: String) {
    VERIFIED("Verified"),
    CHECKING("Verifying"),
    UNREACHABLE("Offline"),
    UNVERIFIED("Unverified");

    companion object {
        fun fromName(value: String): VerificationStatus =
            entries.firstOrNull { it.name == value } ?: UNVERIFIED
    }
}

object GenreCatalog {
    val personalizationGenres: List<String> = listOf(
        "Nepali",
        "Hindi",
        "Movies",
        "Mystery",
        "Thriller",
        "Crime",
        "Comedy",
        "Sci-Fi",
        "Horror",
        "Romance",
        "Drama",
        "Animated",
        "Documentary",
        "Time Travel",
        "History",
        "Action",
        "Family",
        "Classic",
        "Infotainment",
        "Science",
        "Music",
        "Sports",
        "News",
        "Devotional"
    )

    val homeCategories: List<String> = listOf(
        "All",
        "Nepali",
        "Hindi",
        "Sports",
        "Entertainment",
        "News",
        "Comedy",
        "Infotainment",
        "Mystery",
        "Thriller",
        "Sci-Fi",
        "Horror",
        "Romance",
        "Drama",
        "Movies",
        "Animated",
        "Kids",
        "Documentary",
        "Time Travel",
        "History",
        "Action",
        "Music",
        "Science",
        "Devotional"
    )

    val vodFilterGenres: List<String> = listOf(
        "All",
        "For You",
        "Nepali",
        "Hindi",
        "Mystery",
        "Thriller",
        "Crime",
        "Sci-Fi",
        "Horror",
        "Romance",
        "Drama",
        "Comedy",
        "Animated",
        "Time Travel",
        "History",
        "Documentary",
        "Action",
        "Family",
        "Classic",
        "Movies",
        "Sports"
    )

    val youtubeFilterGenres: List<String> = listOf(
        "All",
        "For You",
        "Nepali",
        "Hindi",
        "Animated",
        "Comedy",
        "Movies",
        "Documentary",
        "Sci-Fi",
        "Mystery",
        "Crime",
        "Action",
        "Romance",
        "Drama",
        "Science",
        "Music",
        "News",
        "Entertainment"
    )

    fun parseGenresCsv(csv: String): List<String> =
        csv.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }

    fun allGenresForChannel(channel: ChannelEntity): List<String> {
        val fromCsv = parseGenresCsv(channel.genresCsv)
        val combined = mutableListOf<String>()
        if (channel.category.isNotBlank()) combined += channel.category.trim()
        combined += fromCsv
        if (channel.language.contains("Nepali", ignoreCase = true) ||
            channel.audioLanguages.contains("Nepali", ignoreCase = true) ||
            channel.countryCode.equals("np", ignoreCase = true)
        ) {
            combined += "Nepali"
        }
        if (channel.language.contains("Hindi", ignoreCase = true) ||
            channel.audioLanguages.contains("Hindi", ignoreCase = true)
        ) {
            combined += "Hindi"
        }
        if (channel.contentType == ContentSourceType.VOD && combined.none { it.equals("Movies", true) }) {
            combined += "Movies"
        }
        return combined.distinctBy { it.lowercase() }
    }

    fun matchesGenre(channel: ChannelEntity, genre: String): Boolean {
        if (genre.equals("All", ignoreCase = true)) return true
        if (genre.equals("Nepali", ignoreCase = true)) {
            return channel.countryCode.equals("np", ignoreCase = true) ||
                channel.language.contains("Nepali", ignoreCase = true) ||
                channel.audioLanguages.contains("Nepali", ignoreCase = true) ||
                channel.genresCsv.contains("Nepali", ignoreCase = true)
        }
        if (genre.equals("Hindi", ignoreCase = true)) {
            return channel.language.contains("Hindi", ignoreCase = true) ||
                channel.audioLanguages.contains("Hindi", ignoreCase = true) ||
                channel.countryCode.equals("in", ignoreCase = true) &&
                (channel.category.equals("Hindi", ignoreCase = true) ||
                    channel.genresCsv.contains("Hindi", ignoreCase = true)) ||
                allGenresForChannel(channel).any { it.equals("Hindi", ignoreCase = true) }
        }
        val genres = allGenresForChannel(channel)
        return genres.any { it.equals(genre, ignoreCase = true) || it.contains(genre, ignoreCase = true) }
    }

    fun matchesAnyPreferredGenre(channel: ChannelEntity, preferredGenres: List<String>): Boolean {
        if (preferredGenres.isEmpty()) return false
        return preferredGenres.any { matchesGenre(channel, it) }
    }

    fun qualityRank(qualityLabel: String): Int {
        val q = qualityLabel.uppercase()
        return when {
            q.contains("4K") || q.contains("2160") -> 4
            q.contains("1080") || q.contains("FHD") -> 3
            q.contains("720") -> 2
            q.contains("HD") -> 1
            else -> 0
        }
    }

    fun isHighDefinition(qualityLabel: String): Boolean = qualityRank(qualityLabel) >= 1
}

data class CountryInfo(
    val code: String,
    val name: String,
    val flagEmoji: String,
    val lyngsatCountrySlug: String,
    val region: String
)

@Entity(
    tableName = "channels",
    indices = [
        Index(value = ["sourceType"]),
        Index(value = ["category"]),
        Index(value = ["countryCode"]),
        Index(value = ["releaseYear"]),
        Index(value = ["isPublished"])
    ]
)
data class ChannelEntity(
    @PrimaryKey val id: String,
    val name: String,
    val countryCode: String,
    val countryName: String,
    val flagEmoji: String,
    val category: String,
    val streamUrl: String,
    val backupStreamUrl: String? = null,
    val lyngsatPageUrl: String,
    val logoUrl: String,
    val language: String,
    val audioLanguages: String = "English",
    val maturityRating: String = MaturityRating.PG.code,
    val isFavorite: Boolean = false,
    val isLockedByParent: Boolean = false,
    val isFeatured: Boolean = false,
    val verificationStatus: String = VerificationStatus.UNVERIFIED.name,
    val latencyMs: Long = 0L,
    val lastVerifiedAt: Long = 0L,
    val sourceOrigin: String = "LYNGSAT_CURATED",
    val sourceType: String = ContentSourceType.LIVE_TV.name,
    val durationLabel: String = "LIVE",
    val creatorHandle: String = "",
    val description: String = "",
    val isPublished: Boolean = true,
    val ownerId: String = "",
    val isCloudManaged: Boolean = false,
    val qualityLabel: String = "HD",
    val ratingScore: Float = 4.5f,
    val reviewCount: Int = 0,
    val releaseYear: Int = 0,
    val genresCsv: String = "",
    val hasCaptions: Boolean = false,
    val probeSummary: String = "",
    val seriesId: String = "",
    val seriesTitle: String = "",
    val seasonNumber: Int = 0,
    val episodeNumber: Int = 0,
    val xmltvChannelId: String = "",
    val imdbRating: Float = 0f,
    val rottenTomatoesScore: Int = 0,
    val acclaimBadge: String = "",
    val curatedRank: Int = 999,
    val criticPositivePct: Int = 0,
    val availabilityMode: String = "PLAYABLE_FREE",
    val watchProvidersCsv: String = "",
    val editorialSlot: String = "NONE",
    val healthStatus: String = "PASS",
    val releaseDateIso: String = ""
) {
    val contentType: ContentSourceType
        get() = ContentSourceType.fromName(sourceType)

    val resolvedPositivePct: Int
        get() = when {
            criticPositivePct > 0 -> criticPositivePct.coerceIn(0, 100)
            rottenTomatoesScore > 0 -> rottenTomatoesScore.coerceIn(0, 100)
            imdbRating > 0f -> (imdbRating * 10f).toInt().coerceIn(50, 99)
            else -> (ratingScore * 20f).toInt().coerceIn(60, 99)
        }

    val formattedRating: String
        get() = String.format(java.util.Locale.US, "%.1f", ratingScore.coerceIn(0f, 5f))

    val formattedImdb: String
        get() = if (imdbRating > 0f) String.format(java.util.Locale.US, "%.1f", imdbRating.coerceIn(0f, 10f)) else ""

    val formattedRt: String
        get() = if (rottenTomatoesScore > 0) "${rottenTomatoesScore.coerceIn(1, 100)}%" else ""

    val hasCriticalAcclaim: Boolean
        get() = imdbRating > 0f || rottenTomatoesScore > 0 || criticPositivePct > 0 || acclaimBadge.isNotBlank()

    val acclaimRankScore: Double
        get() {
            val imdbPart = if (imdbRating > 0f) imdbRating * 10.0 else ratingScore * 16.0
            val rtPart = if (rottenTomatoesScore > 0) rottenTomatoesScore * 0.25 else criticPositivePct * 0.25
            val rankBoost = if (curatedRank in 1..200) (201 - curatedRank) * 0.35 else 0.0
            return imdbPart + rtPart + rankBoost + ratingScore * 2.0
        }

    val displayGenres: List<String>
        get() = GenreCatalog.allGenresForChannel(this)

    val isSeriesEpisode: Boolean
        get() = seriesId.isNotBlank() && episodeNumber > 0

    val episodeCodeLabel: String
        get() = if (seasonNumber > 0 && episodeNumber > 0) {
            "S${seasonNumber} E${episodeNumber}"
        } else if (episodeNumber > 0) {
            "Ep $episodeNumber"
        } else {
            ""
        }
}

@Entity(tableName = "epg_programs")
data class EpgProgramEntity(
    @PrimaryKey val id: String,
    val channelId: String,
    val title: String,
    val description: String,
    val category: String,
    val rating: String,
    val startTimeMillis: Long,
    val endTimeMillis: Long,
    val language: String
)

@Entity(tableName = "watch_history")
data class WatchHistoryEntity(
    @PrimaryKey val streamId: String,
    val title: String,
    val sourceType: String,
    val thumbnailUrl: String = "",
    val category: String = "",
    val durationLabel: String = "",
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val completed: Boolean = false,
    val seriesId: String = "",
    val seasonNumber: Int = 0,
    val episodeNumber: Int = 0,
    val watchedAtMs: Long = 0L
) {
    val progressFraction: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    val remainingLabel: String
        get() {
            if (completed) return "Completed"
            if (durationMs <= 0L) return "In Progress"
            val remMinutes = ((durationMs - positionMs).coerceAtLeast(0L) / 60_000L).toInt()
            return if (remMinutes <= 0) "<1m left" else "${remMinutes}m left"
        }
}

@Entity(tableName = "watchlists")
data class WatchlistEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String = "",
    val streamIdsCsv: String = "",
    val updatedAtMs: Long = 0L
) {
    val streamIds: List<String>
        get() = GenreCatalog.parseGenresCsv(streamIdsCsv)
}

@Entity(tableName = "user_ratings")
data class UserRatingEntity(
    @PrimaryKey val streamId: String,
    val rating: Float,
    val reviewNote: String = "",
    val updatedAtMs: Long = 0L
)

data class SeriesGroup(
    val seriesId: String,
    val title: String,
    val posterUrl: String,
    val language: String,
    val category: String,
    val genresCsv: String,
    val ratingScore: Float,
    val qualityLabel: String,
    val releaseYear: Int,
    val description: String,
    val episodes: List<ChannelWithPrograms>,
    val imdbRating: Float = 0f,
    val rottenTomatoesScore: Int = 0,
    val acclaimBadge: String = "",
    val curatedRank: Int = 999,
    val seriesKind: String = "",
    val seasonLabels: Map<Int, String> = emptyMap()
) {
    val seasons: List<Int>
        get() {
            val base = episodes.map { it.channel.seasonNumber.coerceAtLeast(1) }.distinct().sorted()
            return if (seriesKind == "CRIME_ANTHOLOGY") base.reversed() else base
        }

    fun seasonDisplayLabel(season: Int): String {
        seasonLabels[season]?.let { return it }
        if (season in 1900..2100) return "Year $season"
        return "Season $season"
    }

    val kindBadgeLabel: String
        get() = when (seriesKind) {
            "DEVOTIONAL_EPIC" -> "🕉️ Devotional Epic"
            "CRIME_ANTHOLOGY" -> "🕵️ Crime • Year-Wise"
            "HORROR_ANTHOLOGY" -> "👻 Horror Anthology"
            "KIDS_SERIES" -> "🧸 Kids Series"
            "EARLY_CINEMA_DOC" -> "🎬 Early Cinema"
            "LEARNING_TRACK" -> "🎓 Training Track"
            "DOCUMENTARY_SERIES" -> "🌍 Documentary Playlist"
            "CLASSIC_COMEDY" -> "🎭 Comedy Series"
            else -> "Series Playlist"
        }

    val hasCriticalAcclaim: Boolean
        get() = imdbRating > 0f || rottenTomatoesScore > 0 || acclaimBadge.isNotBlank()

    val formattedImdb: String
        get() = if (imdbRating > 0f) String.format(java.util.Locale.US, "%.1f", imdbRating.coerceIn(0f, 10f)) else ""

    val formattedRt: String
        get() = if (rottenTomatoesScore > 0) "${rottenTomatoesScore.coerceIn(1, 100)}%" else ""
}

data class ChannelWithPrograms(
    val channel: ChannelEntity,
    val currentProgram: EpgProgramEntity?,
    val nextProgram: EpgProgramEntity?
) {
    fun progressFraction(nowMillis: Long): Float {
        val current = currentProgram ?: return 0f
        val duration = (current.endTimeMillis - current.startTimeMillis).coerceAtLeast(1L)
        return ((nowMillis - current.startTimeMillis).toFloat() / duration.toFloat()).coerceIn(0f, 1f)
    }
}

data class PodcastShow(
    val id: String,
    val title: String,
    val author: String,
    val genre: String,
    val countryCode: String,
    val artworkUrl: String,
    val feedUrl: String,
    val episodeCount: Int = 0
)

data class PodcastEpisode(
    val id: String,
    val showTitle: String,
    val title: String,
    val description: String,
    val audioUrl: String,
    val artworkUrl: String,
    val durationLabel: String,
    val publishedLabel: String,
    val genre: String,
    val language: String
) {
    fun toChannelEntity(): ChannelEntity = ChannelEntity(
        id = id,
        name = title,
        countryCode = if (language.contains("Hindi", true)) "in" else "gl",
        countryName = showTitle,
        flagEmoji = "🎙️",
        category = genre.ifBlank { "Podcast" },
        streamUrl = audioUrl,
        lyngsatPageUrl = audioUrl,
        logoUrl = artworkUrl,
        language = language,
        audioLanguages = language,
        maturityRating = MaturityRating.PG.code,
        verificationStatus = VerificationStatus.VERIFIED.name,
        sourceOrigin = "PODCAST_RSS",
        sourceType = ContentSourceType.PODCAST.name,
        durationLabel = durationLabel.ifBlank { "POD" },
        creatorHandle = showTitle,
        description = description.ifBlank { "Podcast episode from $showTitle" },
        isPublished = true,
        qualityLabel = "AUDIO",
        ratingScore = 4.6f,
        genresCsv = "Podcast,$genre,$language"
    )
}
