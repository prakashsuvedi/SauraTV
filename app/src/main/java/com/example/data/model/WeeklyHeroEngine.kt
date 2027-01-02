package com.example.data.model

import java.util.Calendar
import java.util.TimeZone

data class WeeklyHeroTheme(
    val weekOfYear: Int,
    val badge: String,
    val title: String,
    val subtitle: String,
    val preferredGenres: List<String>,
    val preferredEra: DecadeEraFilter = DecadeEraFilter.ALL
)

data class WeeklyHeroSpotlight(
    val theme: WeeklyHeroTheme,
    val slides: List<ChannelWithPrograms>
)

/**
 * Deterministic ISO-week Hero rotation engine so viewers discover a fresh themed lineup
 * every calendar week across 90s/2000s hits, comedy, mystery thrillers, sci-fi, cartoons, and Indian cinema.
 */
object WeeklyHeroEngine {

    private val weeklyThemes = listOf(
        WeeklyHeroTheme(
            weekOfYear = 1,
            badge = "COMEDY & CARTOONS",
            title = "Laugh Riot: Mr. Bean, Motu Patlu & Golden Animation",
            subtitle = "Official slapstick comedy, Popeye, Superman & family favorites",
            preferredGenres = listOf("Comedy", "Animated", "Kids", "Classic"),
            preferredEra = DecadeEraFilter.ERA_90S
        ),
        WeeklyHeroTheme(
            weekOfYear = 2,
            badge = "MYSTERY & NOIR",
            title = "Midnight Mystery, Crime & Thriller Vault",
            subtitle = "Whodunits, detective noir & edge-of-your-seat Indian thrillers",
            preferredGenres = listOf("Mystery", "Thriller", "Crime", "Horror"),
            preferredEra = DecadeEraFilter.ALL
        ),
        WeeklyHeroTheme(
            weekOfYear = 3,
            badge = "BOLLYWOOD & DRAMA",
            title = "Indian Cinema Legends: Rajshri, Shemaroo & Romance",
            subtitle = "Evergreen Bollywood dramas, 90s nostalgia & Hindi-dubbed hits",
            preferredGenres = listOf("Hindi", "Romance", "Drama", "Movies"),
            preferredEra = DecadeEraFilter.ALL
        ),
        WeeklyHeroTheme(
            weekOfYear = 4,
            badge = "SCI-FI & COSMOS",
            title = "Time Travel, Deep Space & 4K Infotainment",
            subtitle = "Open sci-fi features, NASA live missions & mind-bending timelines",
            preferredGenres = listOf("Sci-Fi", "Time Travel", "Documentary", "Infotainment", "Science"),
            preferredEra = DecadeEraFilter.ALL
        ),
        WeeklyHeroTheme(
            weekOfYear = 5,
            badge = "2000s & ACTION",
            title = "2000s Blockbusters, Sports & Live Arena",
            subtitle = "High-voltage cinema picks plus 24/7 global sports & news desks",
            preferredGenres = listOf("Action", "Sports", "Thriller", "Movies"),
            preferredEra = DecadeEraFilter.ERA_2000S
        ),
        WeeklyHeroTheme(
            weekOfYear = 6,
            badge = "HORROR & CULT",
            title = "After Dark: Classic Horror & Cult Sci-Fi",
            subtitle = "Spine-chilling midnight classics & atmospheric supernatural tales",
            preferredGenres = listOf("Horror", "Mystery", "Sci-Fi", "Thriller"),
            preferredEra = DecadeEraFilter.CLASSIC_VAULT
        )
    )

    fun isoWeekNumber(epochMs: Long = System.currentTimeMillis()): Int {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            firstDayOfWeek = Calendar.MONDAY
            minimalDaysInFirstWeek = 4
            timeInMillis = epochMs
        }
        return cal.get(Calendar.WEEK_OF_YEAR).coerceAtLeast(1)
    }

    fun themeForWeek(epochMs: Long = System.currentTimeMillis()): WeeklyHeroTheme {
        val week = isoWeekNumber(epochMs)
        val template = weeklyThemes[(week - 1).mod(weeklyThemes.size)]
        return template.copy(
            weekOfYear = week,
            badge = "WEEK $week • ${template.badge}"
        )
    }

    fun selectWeeklySpotlight(
        candidates: List<ChannelWithPrograms>,
        selectedCategory: String = "All",
        selectedEra: DecadeEraFilter = DecadeEraFilter.ALL,
        audienceFilter: AudienceRegionFilter = AudienceRegionFilter.ALL,
        epochMs: Long = System.currentTimeMillis(),
        maxSlides: Int = 6
    ): WeeklyHeroSpotlight {
        val theme = themeForWeek(epochMs)
        val isAllCat = selectedCategory.equals("All", ignoreCase = true)

        val episodePattern = Regex("\\b(s\\d+\\s*e\\d+|ep\\.?\\s*\\d+|episode\\s*\\d+|step\\s+\\d+)\\b", RegexOption.IGNORE_CASE)
        val scoped = candidates.filter { item ->
            val ch = item.channel
            !ch.contentType.isAudioOnly &&
                ch.contentType != ContentSourceType.TIKTOK &&
                ch.contentType != ContentSourceType.LIVE_TV &&
                !ch.isSeriesEpisode &&
                ch.seriesId.isBlank() &&
                !episodePattern.containsMatchIn(ch.name) &&
                (isAllCat || GenreCatalog.matchesGenre(ch, selectedCategory)) &&
                selectedEra.matches(ch.releaseYear, ch.name, ch.description) &&
                DiscoveryHelpers.matchesAudience(ch, audienceFilter)
        }

        val scored = scoped.sortedByDescending { item ->
            val ch = item.channel
            val recencyBonus = when {
                ch.releaseYear >= 2024 -> 52.0
                ch.releaseYear >= 2021 -> 40.0
                ch.releaseYear >= 2016 -> 26.0
                ch.releaseYear >= 2010 -> 14.0
                ch.releaseYear in 1990..2009 -> 4.0
                else -> -10.0
            }
            val crawlFreshnessBonus = if (ch.lastVerifiedAt > 0L && (epochMs - ch.lastVerifiedAt) <= 72L * 3_600_000L) 16.0 else 0.0
            val imdbBonus = if (ch.imdbRating >= 7.0f) (ch.imdbRating - 5.0f) * 14.0 else 0.0
            val thrillerBonus = if (GenreCatalog.matchesGenre(ch, "Thriller") || GenreCatalog.matchesGenre(ch, "Mystery") || GenreCatalog.matchesGenre(ch, "Crime")) 16.0 else 0.0
            val weeklyGenreHit = theme.preferredGenres.count { g -> GenreCatalog.matchesGenre(ch, g) } * 6.0
            val eraHit = if (theme.preferredEra != DecadeEraFilter.ALL &&
                theme.preferredEra != DecadeEraFilter.CLASSIC_VAULT &&
                theme.preferredEra.matches(ch.releaseYear, ch.name, ch.description)
            ) 6.0 else 0.0
            val featuredBonus = if (ch.isFeatured) 22.0 else 0.0
            val vodBonus = if (ch.contentType == ContentSourceType.VOD || ch.contentType == ContentSourceType.YOUTUBE) 10.0 else 0.0
            val artworkBonus = if (ch.logoUrl.isNotBlank()) 6.0 else 0.0
            val nepaliBoost = if (ch.countryCode.equals("np", true) || ch.language.contains("Nepali", true)) 12.0 else 0.0
            recencyBonus + crawlFreshnessBonus + imdbBonus + thrillerBonus +
                weeklyGenreHit + eraHit + featuredBonus + vodBonus + artworkBonus + nepaliBoost + ch.acclaimRankScore
        }

        // Ensure balanced diversity across Nepali, Hindi, English, and Thriller movies
        val chosen = mutableListOf<ChannelWithPrograms>()
        val seenIds = HashSet<String>()
        val seenSeries = HashSet<String>()

        fun tryAdd(item: ChannelWithPrograms): Boolean {
            if (chosen.size >= maxSlides) return false
            val ch = item.channel
            if (ch.id in seenIds) return false
            if (ch.seriesId.isNotBlank() && !seenSeries.add(ch.seriesId)) return false
            seenIds += ch.id
            chosen += item
            return true
        }

        // 1. Guarantee one top-rated Nepali title if available
        scored.firstOrNull {
            it.channel.countryCode.equals("np", true) || it.channel.language.contains("Nepali", true)
        }?.let { tryAdd(it) }

        // 2. Guarantee one top-rated Hindi movie
        scored.firstOrNull {
            it.channel.id !in seenIds && it.channel.language.contains("Hindi", true)
        }?.let { tryAdd(it) }

        // 3. Guarantee one Thriller/Mystery/Crime hit movie
        scored.firstOrNull {
            it.channel.id !in seenIds &&
                (GenreCatalog.matchesGenre(it.channel, "Thriller") ||
                    GenreCatalog.matchesGenre(it.channel, "Mystery") ||
                    GenreCatalog.matchesGenre(it.channel, "Crime"))
        }?.let { tryAdd(it) }

        // 4. Guarantee one top-rated English title
        scored.firstOrNull {
            it.channel.id !in seenIds && it.channel.language.contains("English", true)
        }?.let { tryAdd(it) }

        // 5. Fill remaining slots with highest scored diversified picks
        scored.forEach { item ->
            if (chosen.size < maxSlides) {
                tryAdd(item)
            }
        }

        val themeSuffix = theme.badge.substringAfter("• ", missingDelimiterValue = theme.badge)
        val spotlightTheme = theme.copy(
            badge = "WEEK ${theme.weekOfYear} • TOP RATED • $themeSuffix",
            title = "Nepali, Hindi & English Hits • Thriller Series & Trending"
        )

        return WeeklyHeroSpotlight(
            theme = spotlightTheme,
            slides = chosen
        )
    }
}
