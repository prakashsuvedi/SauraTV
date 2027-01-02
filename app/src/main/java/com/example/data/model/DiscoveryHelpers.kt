package com.example.data.model

import com.example.player.StreamUrlUtils

enum class AudienceRegionFilter(val label: String) {
    ALL("All Regions"),
    INDIA_HINDI("India & Hindi"),
    GLOBAL_ENGLISH("Global English")
}

enum class SportsDiscipline(val label: String) {
    ALL("All Sports"),
    CRICKET("Cricket"),
    FOOTBALL("Football"),
    ACTION_MOTOR("Action & Motor")
}

enum class VibeQuickPick(val label: String, val subtitle: String) {
    LIVE_NEWS("Live News", "Breaking global & India desks"),
    HINDI_SERIES("Hindi Series", "Aspirants, Kota Factory & classics"),
    MOVIE_NIGHT("Movie Night", "Top rated free cinema"),
    ACTION_SPORTS("Live Sports", "24/7 sports channels & hubs"),
    DOCS_SCIFI("Docs & Sci-Fi", "Cosmos, history & cyberpunk")
}

data class SportsPartition(
    val inAppLiveChannels: List<ChannelWithPrograms>,
    val partnerPortals: List<ChannelWithPrograms>
)

enum class WatchlistFilterType(val label: String) {
    ALL("All"),
    FAST_CHANNELS("FAST Channels"),
    MOVIES_SHOWS("Movies & Shows"),
    SERIES("Series")
}

enum class LiveTvSourceFilter(val label: String) {
    ALL("All (LyngSat + FAST)"),
    LYNGSAT_CURATED("LyngSat Verified"),
    FAST_CHANNELS("FAST Streams")
}

enum class LiveTvPrimaryGenre(val label: String, val matchCategory: String) {
    ALL("All", "All"),
    NEWS("News", "News"),
    SPORTS("Sports", "Sports"),
    ENTERTAINMENT("Entertainment", "Entertainment"),
    MOVIES("Movies", "Movies"),
    COMEDY("Comedy", "Comedy"),
    INFOTAINMENT("Infotainment", "Infotainment"),
    KIDS("Kids", "Kids"),
    MUSIC("Music", "Music"),
    DEVOTIONAL("Devotional", "Devotional")
}

enum class CinemaIndustryFilter(val label: String) {
    ALL("All Cinema"),
    HINDI("Hindi Cinema"),
    HOLLYWOOD("Hollywood & Global")
}

enum class CinemaMoodFilter(val label: String, val subtitle: String) {
    ALL("All Moods", "Every genre & decade"),
    FEEL_GOOD_ROMANCE("Feel-Good & Romance", "Heartwarming love stories & family dramas"),
    EDGE_OF_SEAT_THRILLS("Edge-of-Seat Thrills", "Mystery, crime noir & gripping suspense"),
    LAUGH_OUT_LOUD("Laugh Out Loud", "Slapstick, Mr. Bean, Chaplin & Bollywood comedies"),
    MIND_BENDING_SCIFI("Mind-Bending & Cosmic", "Sci-fi, time travel & space docs"),
    LATE_NIGHT_CHILLS("Late-Night Chills", "Cult horror, haunted classics & dark thrillers"),
    HIGH_OCTANE_ACTION("High-Octane Action", "Adventure, stunts & hero sagas"),
    NOSTALGIC_RETRO("Nostalgic Retro", "90s, 2000s & golden-age classics")
}

enum class CartoonComedyFilter(val label: String) {
    ALL("All Comedy & Toons"),
    MOTU_PATLU("Motu Patlu & Kids"),
    MR_BEAN("Mr. Bean"),
    CLASSIC_COMEDY("Chaplin, Keaton & Stooges"),
    GOLDEN_CARTOONS("Popeye & Golden Toons"),
    KIDS_STORIES("Hindi Stories")
}

enum class ViewerExperienceType(
    val label: String,
    val tagline: String,
    val actionHint: String
) {
    ALL("For Everyone", "High-demand mix across all channels", "Balanced Spotlight"),
    CINEMA_BUFF("Cinema Lover", "Top IMDb films, Hindi & Hollywood hits", "Movies Grid"),
    LIVE_TV_NEWS("Live TV & News", "24/7 global broadcasts & breaking news", "Live TV Grid"),
    SPORTS_FAN("Sports Arena", "Live cricket, football & match schedules", "Sports Hub"),
    KIDS_FAMILY("Kids & Family", "Motu Patlu, Mr. Bean & Golden Cartoons", "Cartoons Grid"),
    AUDIO_PODCASTS("Radio & Podcasts", "FM by country & podcasts by topic", "Audio Hub"),
    STORY_NIGHT("Night Stories", "Hindi, English & Nepali kids & daily night tales", "Stories Hub"),
    RETRO_90S("90s & 2000s Retro", "Nostalgic movies, TV & retro FM", "90s Showcase"),
    BINGE_SERIES("Series & Sagas", "Complete sequential multi-episode shows", "All Series"),
    SPIRITUAL_DEVOTIONAL("Spiritual & Darshan", "Pashupatinath live, Aarti, Kirtans & Sacred Mantras", "Spiritual"),
    YOGA_WELLNESS("Yoga & Wellness", "Surya Namaskar, Pranayama, Meditation & Sound Healing", "Yoga")
}

data class RadioCountryBucket(
    val countryCode: String,
    val displayName: String,
    val flagEmoji: String,
    val stationCount: Int
)

enum class RadioStyleFilter(val label: String) {
    ALL("All Styles"),
    BOLLYWOOD("Bollywood & Desi"),
    RETRO_90S("Retro 90s"),
    NEWS_TALK("News & Talk"),
    MUSIC_HITS("Music Hits"),
    CHILL_JAZZ("Chill & Jazz"),
    SPORTS("Sports Radio"),
    DEVOTIONAL("Devotional")
}

enum class PodcastTopicCategory(
    val label: String,
    val shortLabel: String,
    val aboutSummary: String,
    val defaultSearchTerm: String
) {
    ALL(
        label = "All Topics",
        shortLabel = "All",
        aboutSummary = "Browse every podcast show & episode organized across crime, comedy, science, history & more.",
        defaultSearchTerm = "hindi stories india"
    ),
    TRUE_CRIME(
        label = "True Crime & Mystery",
        shortLabel = "True Crime",
        aboutSummary = "Real investigations, unsolved mysteries, detective stories & suspense thrillers.",
        defaultSearchTerm = "true crime mystery thriller"
    ),
    COMEDY(
        label = "Comedy & Stand-Up",
        shortLabel = "Comedy",
        aboutSummary = "Stand-up specials, Hindi & English humor, satire sketches & feel-good laughs.",
        defaultSearchTerm = "comedy standup"
    ),
    HISTORY_DOCS(
        label = "History & Documentaries",
        shortLabel = "History & Docs",
        aboutSummary = "Deep-dive documentaries, world empires, cinema history & cultural archives.",
        defaultSearchTerm = "history documentary"
    ),
    SCIFI_FICTION(
        label = "Sci-Fi, Books & Fiction",
        shortLabel = "Sci-Fi & Books",
        aboutSummary = "Immersive audio dramas, sci-fi adventures, classic literature & narrated audiobooks.",
        defaultSearchTerm = "sci fi audio drama audiobook"
    ),
    TECH_SCIENCE(
        label = "Science, Tech & AI",
        shortLabel = "Tech & Science",
        aboutSummary = "Space exploration, AI breakthroughs, startups, physics & future discoveries.",
        defaultSearchTerm = "technology science space"
    ),
    NEWS_BUSINESS(
        label = "News, Politics & Culture",
        shortLabel = "News & Society",
        aboutSummary = "Daily news briefings, world affairs, entertainment talk & social commentary.",
        defaultSearchTerm = "news politics society"
    ),
    HEALTH_LEARNING(
        label = "Health, Mind & Learning",
        shortLabel = "Mind & Learning",
        aboutSummary = "Mental wellness, mindfulness, language learning, leisure & everyday self-growth.",
        defaultSearchTerm = "mental health mindfulness"
    )
}

object DiscoveryHelpers {
    fun filterWatchlistChannels(
        items: List<ChannelWithPrograms>,
        filter: WatchlistFilterType
    ): List<ChannelWithPrograms> {
        return when (filter) {
            WatchlistFilterType.ALL -> items
            WatchlistFilterType.FAST_CHANNELS -> items.filter {
                it.channel.contentType == ContentSourceType.LIVE_TV
            }
            WatchlistFilterType.MOVIES_SHOWS -> items.filter {
                it.channel.contentType == ContentSourceType.VOD ||
                    it.channel.contentType == ContentSourceType.YOUTUBE ||
                    it.channel.contentType == ContentSourceType.TIKTOK
            }
            WatchlistFilterType.SERIES -> items.filter {
                it.channel.isSeriesEpisode
            }
        }
    }

    fun isLyngsatChannel(channel: ChannelEntity): Boolean {
        return channel.lyngsatPageUrl.contains("lyngsat.com", ignoreCase = true) ||
            channel.sourceOrigin.contains("LYNGSAT", ignoreCase = true) ||
            channel.sourceOrigin.equals("SEED_CATALOG", ignoreCase = true)
    }

    fun matchesLiveTvSource(channel: ChannelEntity, filter: LiveTvSourceFilter): Boolean {
        return when (filter) {
            LiveTvSourceFilter.ALL -> true
            LiveTvSourceFilter.LYNGSAT_CURATED -> isLyngsatChannel(channel)
            LiveTvSourceFilter.FAST_CHANNELS -> !isLyngsatChannel(channel)
        }
    }

    fun matchesLiveTvCategory(channel: ChannelEntity, category: String): Boolean {
        if (category.equals("All", ignoreCase = true)) return true
        if (GenreCatalog.matchesGenre(channel, category)) return true
        if (category.equals("Entertainment", ignoreCase = true)) {
            return channel.category.equals("General", ignoreCase = true) ||
                channel.category.equals("Lifestyle", ignoreCase = true) ||
                channel.category.equals("Drama", ignoreCase = true) ||
                channel.category.equals("Culture", ignoreCase = true)
        }
        return false
    }

    fun matchesLiveTvSearch(
        channel: ChannelEntity,
        query: String,
        currentProgramTitle: String? = null
    ): Boolean {
        val clean = query.trim()
        if (clean.isEmpty()) return true
        return channel.name.contains(clean, ignoreCase = true) ||
            channel.countryName.contains(clean, ignoreCase = true) ||
            channel.countryCode.equals(clean, ignoreCase = true) ||
            channel.category.contains(clean, ignoreCase = true) ||
            channel.language.contains(clean, ignoreCase = true) ||
            channel.genresCsv.contains(clean, ignoreCase = true) ||
            channel.sourceOrigin.contains(clean, ignoreCase = true) ||
            (currentProgramTitle?.contains(clean, ignoreCase = true) == true)
    }

    fun matchesSelectedEras(
        channel: ChannelEntity,
        selectedEras: Set<DecadeEraFilter>,
        fallbackEra: DecadeEraFilter = DecadeEraFilter.ALL
    ): Boolean {
        val active = selectedEras.filter { it != DecadeEraFilter.ALL }
        if (active.isEmpty()) {
            return fallbackEra.matches(
                channel.releaseYear,
                channel.name,
                channel.description,
                channel.genresCsv
            )
        }
        return active.any { era ->
            era.matches(channel.releaseYear, channel.name, channel.description, channel.genresCsv)
        }
    }

    fun matchesCinemaIndustry(channel: ChannelEntity, industry: CinemaIndustryFilter): Boolean {
        val isHindiOrIndian = channel.language.contains("Hindi", ignoreCase = true) ||
            channel.audioLanguages.contains("Hindi", ignoreCase = true) ||
            channel.countryCode.equals("in", ignoreCase = true) ||
            channel.countryName.contains("India", ignoreCase = true) ||
            GenreCatalog.matchesGenre(channel, "Hindi")
        return when (industry) {
            CinemaIndustryFilter.ALL -> true
            CinemaIndustryFilter.HINDI -> isHindiOrIndian
            CinemaIndustryFilter.HOLLYWOOD -> {
                !channel.countryCode.equals("in", ignoreCase = true) &&
                    !channel.language.equals("Hindi", ignoreCase = true) &&
                    !GenreCatalog.matchesGenre(channel, "Hindi") &&
                    (channel.language.contains("English", ignoreCase = true) ||
                        channel.countryCode.lowercase() in setOf("us", "gb", "uk", "ca", "au", "fr", "de", "jp", "kr", "es", "it", "gl") ||
                        !isHindiOrIndian)
            }
        }
    }

    fun matchesCinemaMood(channel: ChannelEntity, mood: CinemaMoodFilter): Boolean {
        if (mood == CinemaMoodFilter.ALL) return true
        val haystack = "${channel.name} ${channel.category} ${channel.genresCsv} ${channel.description}".lowercase()
        return when (mood) {
            CinemaMoodFilter.ALL -> true
            CinemaMoodFilter.FEEL_GOOD_ROMANCE -> {
                GenreCatalog.matchesAnyPreferredGenre(channel, listOf("Romance", "Drama", "Family")) ||
                    haystack.contains("romance") ||
                    haystack.contains("love") ||
                    haystack.contains("dil") ||
                    haystack.contains("family") ||
                    haystack.contains("friendship")
            }
            CinemaMoodFilter.EDGE_OF_SEAT_THRILLS -> {
                GenreCatalog.matchesAnyPreferredGenre(channel, listOf("Mystery", "Thriller", "Crime")) ||
                    haystack.contains("detective") ||
                    haystack.contains("noir") ||
                    haystack.contains("sherlock") ||
                    haystack.contains("byomkesh") ||
                    haystack.contains("suspense") ||
                    haystack.contains("murder")
            }
            CinemaMoodFilter.LAUGH_OUT_LOUD -> {
                GenreCatalog.matchesAnyPreferredGenre(channel, listOf("Comedy", "Animated")) ||
                    haystack.contains("comedy") ||
                    haystack.contains("bean") ||
                    haystack.contains("chaplin") ||
                    haystack.contains("keaton") ||
                    haystack.contains("motu") ||
                    haystack.contains("patlu") ||
                    haystack.contains("chalti")
            }
            CinemaMoodFilter.MIND_BENDING_SCIFI -> {
                GenreCatalog.matchesAnyPreferredGenre(channel, listOf("Sci-Fi", "Time Travel", "Science", "Documentary")) ||
                    haystack.contains("sci-fi") ||
                    haystack.contains("cosmos") ||
                    haystack.contains("space") ||
                    haystack.contains("time travel") ||
                    haystack.contains("nasa") ||
                    haystack.contains("future")
            }
            CinemaMoodFilter.LATE_NIGHT_CHILLS -> {
                GenreCatalog.matchesGenre(channel, "Horror") ||
                    haystack.contains("horror") ||
                    haystack.contains("haunted") ||
                    haystack.contains("nosferatu") ||
                    haystack.contains("vampire") ||
                    haystack.contains("ghost") ||
                    haystack.contains("dracula") ||
                    haystack.contains("zombie")
            }
            CinemaMoodFilter.HIGH_OCTANE_ACTION -> {
                GenreCatalog.matchesAnyPreferredGenre(channel, listOf("Action", "Sports")) ||
                    haystack.contains("action") ||
                    haystack.contains("adventure") ||
                    haystack.contains("western") ||
                    haystack.contains("stunt") ||
                    haystack.contains("martial") ||
                    haystack.contains("war")
            }
            CinemaMoodFilter.NOSTALGIC_RETRO -> {
                DecadeEraFilter.ERA_90S.matches(channel.releaseYear, channel.name, channel.description, channel.genresCsv) ||
                    DecadeEraFilter.ERA_2000S.matches(channel.releaseYear, channel.name, channel.description, channel.genresCsv) ||
                    DecadeEraFilter.CLASSIC_VAULT.matches(channel.releaseYear, channel.name, channel.description, channel.genresCsv)
            }
        }
    }

    fun matchesAudience(channel: ChannelEntity, filter: AudienceRegionFilter): Boolean {
        return when (filter) {
            AudienceRegionFilter.ALL -> true
            AudienceRegionFilter.INDIA_HINDI -> {
                channel.language.contains("Hindi", ignoreCase = true) ||
                    channel.countryCode.equals("in", ignoreCase = true) ||
                    channel.countryName.contains("India", ignoreCase = true) ||
                    GenreCatalog.matchesGenre(channel, "Hindi")
            }
            AudienceRegionFilter.GLOBAL_ENGLISH -> {
                channel.language.contains("English", ignoreCase = true) ||
                    channel.audioLanguages.contains("English", ignoreCase = true) ||
                    channel.countryCode.equals("us", ignoreCase = true) ||
                    channel.countryCode.equals("gb", ignoreCase = true) ||
                    channel.countryCode.equals("uk", ignoreCase = true)
            }
        }
    }

    fun matchesSportsDiscipline(channel: ChannelEntity, discipline: SportsDiscipline): Boolean {
        if (discipline == SportsDiscipline.ALL) return true
        val haystack = "${channel.name} ${channel.category} ${channel.genresCsv} ${channel.description}".lowercase()
        return when (discipline) {
            SportsDiscipline.ALL -> true
            SportsDiscipline.CRICKET -> haystack.contains("cricket") || haystack.contains("icc")
            SportsDiscipline.FOOTBALL -> {
                haystack.contains("football") ||
                    haystack.contains("soccer") ||
                    haystack.contains("fifa") ||
                    haystack.contains("champions")
            }
            SportsDiscipline.ACTION_MOTOR -> {
                haystack.contains("red bull") ||
                    haystack.contains("motor") ||
                    haystack.contains("f1") ||
                    haystack.contains("fuel") ||
                    haystack.contains("freesports") ||
                    haystack.contains("action") ||
                    haystack.contains("extreme") ||
                    haystack.contains("mma") ||
                    haystack.contains("olympic")
            }
        }
    }

    fun partitionSportsChannels(
        channels: List<ChannelWithPrograms>,
        discipline: SportsDiscipline
    ): SportsPartition {
        val scoped = channels.filter { matchesSportsDiscipline(it.channel, discipline) }
        val (portals, inApp) = scoped.partition { StreamUrlUtils.isLivePortalUrl(it.channel.streamUrl) }
        return SportsPartition(
            inAppLiveChannels = inApp,
            partnerPortals = portals
        )
    }

    fun parseDurationMinutes(durationLabel: String): Int? {
        val clean = durationLabel.trim()
        if (clean.isEmpty()) return null
        val hourMatch = Regex("^(\\d+)h\\s*(\\d+)m$", RegexOption.IGNORE_CASE).find(clean)
        if (hourMatch != null) {
            val h = hourMatch.groupValues[1].toIntOrNull() ?: return null
            val m = hourMatch.groupValues[2].toIntOrNull() ?: 0
            return h * 60 + m
        }
        val colonMatch = Regex("^(\\d+):(\\d+)$").find(clean)
        if (colonMatch != null) {
            return colonMatch.groupValues[1].toIntOrNull()
        }
        return null
    }

    fun isFeatureLengthMovie(channel: ChannelEntity): Boolean {
        val type = channel.contentType
        if (type != ContentSourceType.VOD && type != ContentSourceType.YOUTUBE) return false
        if (channel.isSeriesEpisode || channel.seriesId.isNotBlank()) return false
        if (channel.id == "yt_nasa_live") return false
        if (channel.acclaimBadge.equals("CLIP", ignoreCase = true) ||
            channel.category.equals("Story", ignoreCase = true) ||
            channel.sourceOrigin.contains("Saigrace", ignoreCase = true)
        ) {
            return false
        }

        val lowerName = channel.name.lowercase()
        val episodeRegex = Regex("\\b(s\\d+\\s*e\\d+|ep\\.?\\s*\\d+|episode\\s*\\d+|step\\s+\\d+)\\b", RegexOption.IGNORE_CASE)
        if (episodeRegex.containsMatchIn(lowerName)) return false
        val nonFeatureTokens = listOf(
            "official trailer", "teaser", "coming soon", "promo",
            "movie scene", "best scene", "comedy scene", "action scene",
            "romantic scene", "emotional scene", "climax scene", "police station scene",
            "best scenes", "funny clips", "jukebox", "video song", "audio song",
            "dd morning show", "msme samvaad", "ted-ed", "releasing tomorrow", "releasing on "
        )
        if (nonFeatureTokens.any { lowerName.contains(it) } ||
            lowerName.endsWith(" scene") ||
            lowerName.endsWith(" scenes")
        ) {
            return false
        }

        if (type == ContentSourceType.VOD) {
            val mins = parseDurationMinutes(channel.durationLabel)
            if (mins != null && mins < 40) return false
            return true
        }

        val ytMins = parseDurationMinutes(channel.durationLabel)
        if (ytMins != null && ytMins < 40) return false
        val durLower = channel.durationLabel.lowercase()
        if (durLower.contains("sec") || durLower.contains("short")) return false

        // YouTube feature gate: must not be live news/music desk, TED-Ed explainer, or Doordarshan TV show
        if (GenreCatalog.matchesGenre(channel, "News") ||
            GenreCatalog.matchesGenre(channel, "Music") ||
            channel.sourceOrigin.equals("TED-Ed", ignoreCase = true) ||
            channel.sourceOrigin.equals("Doordarshan National", ignoreCase = true) ||
            channel.sourceOrigin.equals("Shemaroo Kids", ignoreCase = true) ||
            channel.sourceOrigin.equals("WowKidz (Motu Patlu & Kids)", ignoreCase = true) ||
            channel.sourceOrigin.equals("The Viral Fever", ignoreCase = true) ||
            channel.sourceOrigin.equals("Mr Bean Official", ignoreCase = true) ||
            channel.sourceOrigin.equals("Classic Mr Bean", ignoreCase = true) ||
            channel.sourceOrigin.equals("Popeye & Friends Official", ignoreCase = true)
        ) {
            return false
        }
        if (channel.sourceOrigin.equals("NASA Official", ignoreCase = true) &&
            !channel.description.contains("Full Documentary", ignoreCase = true) &&
            !lowerName.contains("full documentary")
        ) {
            return false
        }
        return true
    }

    private val unsafeOrBannedRegex = Regex(
        "\\b(child\\s+molester|pedophil|incest|bestiality|snuff|porn|xxx|erotic)\\b",
        RegexOption.IGNORE_CASE
    )

    fun isUnsafeOrBanned(channel: ChannelEntity): Boolean {
        if (channel.id == "ia_CHILD") return true
        return unsafeOrBannedRegex.containsMatchIn("${channel.id} ${channel.name} ${channel.description}")
    }

    fun isDevotionalEpic(channel: ChannelEntity): Boolean {
        val sid = channel.seriesId.lowercase()
        if (sid.startsWith("series_ramayan") ||
            sid.startsWith("series_mahabharat") ||
            sid.startsWith("series_shri_krishna") ||
            sid.startsWith("series_vishnu") ||
            sid.startsWith("series_shiv")
        ) return true
        val hay = "${channel.id} ${channel.seriesTitle} ${channel.name}".lowercase()
        return hay.contains("ramayan") || hay.contains("mahabharat") ||
            hay.contains("shri krishna") || hay.contains("sri krishna")
    }

    fun isCrimeAnthology(channel: ChannelEntity): Boolean {
        val sid = channel.seriesId.lowercase()
        if (sid.startsWith("series_crime_patrol") ||
            sid.startsWith("series_savdhaan_india") ||
            sid.startsWith("series_byomkesh_bakshi")
        ) return true
        val hay = "${channel.id} ${channel.seriesTitle} ${channel.name}".lowercase()
        return hay.contains("crime patrol") || hay.contains("savdhaan india") ||
            hay.contains("sabhadhan india") || hay.contains("byomkesh bakshi")
    }

    fun isHistoryMovie(channel: ChannelEntity): Boolean {
        if (isUnsafeOrBanned(channel) || isDevotionalEpic(channel) || isCrimeAnthology(channel)) return false
        val hay = "${channel.name} ${channel.category} ${channel.genresCsv} ${channel.description}".lowercase()
        val hasKeyword = Regex(
            "\\b(history|historical|war|world war|wwii|ww2|battle|army|navy|submarine|empire|dynasty|revolution|biography|biopic|period drama|mother india|memphis belle|we dive at dawn|cyrano|winchester)\\b"
        ).containsMatchIn(hay)
        return hasKeyword || (channel.releaseYear in 1900..1975 && isFeatureLengthMovie(channel))
    }

    fun documentaryPillarLabel(channel: ChannelEntity): String {
        val hay = "${channel.id} ${channel.name} ${channel.category} ${channel.genresCsv} ${channel.sourceOrigin}".lowercase()
        return when {
            Regex("\\b(space|nasa|artemis|apollo|iss|spacewalk|galaxy|james webb|moon|mars|cosmos|astronomy|rocket)\\b").containsMatchIn(hay) ->
                "Space & Astronomy"
            Regex("\\b(pompeii|maya|ancient|civilization|empire|world war|wwii|history|historical|prelinger|archive)\\b").containsMatchIn(hay) ->
                "History & Civilizations"
            Regex("\\b(coral|ocean|arctic|wildlife|nature|volcan|climate|reef|nat geo|national geographic)\\b").containsMatchIn(hay) ->
                "Nature & Earth"
            Regex("\\b(computer|software|digital|cyber|robot|internet|windows|technology|engineering)\\b").containsMatchIn(hay) ->
                "Science & Tech"
            else -> "World Affairs & Society"
        }
    }

    fun isSpiritualDevotional(channel: ChannelEntity): Boolean {
        if (isDevotionalEpic(channel)) return true
        if (channel.category.equals("Spiritual", ignoreCase = true) ||
            channel.category.equals("Devotional", ignoreCase = true) ||
            channel.category.equals("Spiritual & Devotional", ignoreCase = true)
        ) return true
        val hay = "${channel.id} ${channel.name} ${channel.category} ${channel.genresCsv}".lowercase()
        return hay.contains("spiritual") || hay.contains("devotional") || hay.contains("aarti") ||
            hay.contains("kirtan") || hay.contains("pashupatinath") || hay.contains("gurbani") ||
            hay.contains("harmandir") || hay.contains("bhajan") || hay.contains("buddhist") ||
            hay.contains("om mani") || hay.contains("bhagavad gita")
    }

    fun isYogaWellness(channel: ChannelEntity): Boolean {
        if (channel.category.equals("Yoga", ignoreCase = true) ||
            channel.category.equals("Wellness", ignoreCase = true)
        ) return true
        val hay = "${channel.id} ${channel.name} ${channel.category} ${channel.genresCsv}".lowercase()
        return hay.contains("yoga") || hay.contains("wellness") || hay.contains("surya namaskar") ||
            hay.contains("pranayama") || hay.contains("meditation") || hay.contains("sound bath") ||
            hay.contains("breathwork")
    }

    fun isCartoonOrComedyClassic(channel: ChannelEntity): Boolean {
        val hay = "${channel.name} ${channel.category} ${channel.genresCsv} ${channel.sourceOrigin} ${channel.seriesTitle}".lowercase()
        val lowerName = channel.name.lowercase()
        if (lowerName.contains("promo") || lowerName.contains("trailer") || lowerName.contains("flood")) {
            return false
        }
        return GenreCatalog.matchesGenre(channel, "Animated") ||
            GenreCatalog.matchesGenre(channel, "Kids") ||
            hay.contains("bean") ||
            hay.contains("motu") ||
            hay.contains("patlu") ||
            hay.contains("popeye") ||
            hay.contains("superman") ||
            hay.contains("betty boop") ||
            hay.contains("casper") ||
            hay.contains("chaplin") ||
            hay.contains("keaton") ||
            hay.contains("stooges") ||
            hay.contains("slapstick")
    }

    fun matchesCartoonComedyFilter(channel: ChannelEntity, filter: CartoonComedyFilter): Boolean {
        if (filter == CartoonComedyFilter.ALL) return true
        val hay = "${channel.name} ${channel.seriesTitle} ${channel.sourceOrigin} ${channel.genresCsv}".lowercase()
        return when (filter) {
            CartoonComedyFilter.ALL -> true
            CartoonComedyFilter.MOTU_PATLU -> hay.contains("motu") || hay.contains("patlu") || hay.contains("wowkidz")
            CartoonComedyFilter.MR_BEAN -> hay.contains("bean")
            CartoonComedyFilter.CLASSIC_COMEDY -> {
                hay.contains("chaplin") ||
                    hay.contains("keaton") ||
                    hay.contains("stooges") ||
                    hay.contains("slapstick") ||
                    channel.seriesId == "arc_series_chaplin_classics" ||
                    channel.seriesId == "arc_series_buster_keaton" ||
                    channel.seriesId == "arc_series_three_stooges" ||
                    channel.seriesId == "arc_series_classic_slapstick" ||
                    (GenreCatalog.matchesGenre(channel, "Comedy") && !hay.contains("bean") && !hay.contains("motu"))
            }
            CartoonComedyFilter.GOLDEN_CARTOONS -> {
                hay.contains("popeye") ||
                    hay.contains("superman") ||
                    hay.contains("betty boop") ||
                    hay.contains("woody woodpecker") ||
                    hay.contains("casper") ||
                    hay.contains("merrie melodies") ||
                    channel.seriesId == "arc_series_popeye_cartoons" ||
                    channel.seriesId == "arc_series_fleischer_superman" ||
                    channel.seriesId == "arc_series_betty_boop" ||
                    channel.seriesId == "arc_series_golden_cartoons"
            }
            CartoonComedyFilter.KIDS_STORIES -> {
                hay.contains("shemaroo kids") ||
                    hay.contains("akbar birbal") ||
                    hay.contains("kahani") ||
                    hay.contains("stories for kids") ||
                    channel.seriesId == "yt_studio_shemaroo_kids"
            }
        }
    }

    fun popularityScore(channel: ChannelEntity, hasLiveEpg: Boolean = false): Double {
        val featuredBoost = if (channel.isFeatured) 250.0 else 0.0
        val curatedBoost = if (channel.curatedRank in 1..250) (251 - channel.curatedRank) * 4.5 else 0.0
        val imdbBoost = if (channel.imdbRating > 0f) channel.imdbRating * 35.0 else 0.0
        val rtBoost = if (channel.rottenTomatoesScore > 0) channel.rottenTomatoesScore * 0.6 else 0.0
        val ratingBoost = channel.ratingScore * 20.0
        val reviewBoost = kotlin.math.ln((channel.reviewCount.coerceAtLeast(0) + 1).toDouble()) * 18.0
        val lyngsatBoost = if (channel.contentType == ContentSourceType.LIVE_TV && isLyngsatChannel(channel)) 120.0 else 0.0
        val epgBoost = if (hasLiveEpg) 45.0 else 0.0
        val qualityBoost = GenreCatalog.qualityRank(channel.qualityLabel) * 15.0
        val acclaimBoost = if (channel.acclaimBadge.isNotBlank()) 30.0 else 0.0
        return featuredBoost + curatedBoost + imdbBoost + rtBoost + ratingBoost +
            reviewBoost + lyngsatBoost + epgBoost + qualityBoost + acclaimBoost
    }

    fun freshnessScore(channel: ChannelEntity, nowMs: Long = System.currentTimeMillis()): Double {
        val yearBoost = when {
            channel.releaseYear >= 2025 -> 260.0
            channel.releaseYear >= 2023 -> 210.0
            channel.releaseYear >= 2020 -> 150.0
            channel.releaseYear >= 2015 -> 95.0
            channel.releaseYear >= 2005 -> 40.0
            else -> 0.0
        }
        val verifiedAgeHours = if (channel.lastVerifiedAt > 0L) {
            ((nowMs - channel.lastVerifiedAt).coerceAtLeast(0L) / 3_600_000.0)
        } else {
            999.0
        }
        val crawlBoost = when {
            verifiedAgeHours <= 24.0 -> 90.0
            verifiedAgeHours <= 72.0 -> 55.0
            verifiedAgeHours <= 168.0 -> 30.0
            else -> 0.0
        }
        val originBoost = when {
            channel.sourceOrigin.equals("YOUTUBE_RSS", true) ||
                channel.sourceOrigin.equals("ADMIN_CMS", true) ||
                channel.sourceOrigin.equals("LYNGSAT_SYNC", true) -> 45.0
            else -> 0.0
        }
        return yearBoost + crawlBoost + originBoost
    }

    fun latestContentScore(
        channel: ChannelEntity,
        hasLiveEpg: Boolean = false,
        nowMs: Long = System.currentTimeMillis()
    ): Double {
        val basePop = popularityScore(channel, hasLiveEpg)
        val fresh = freshnessScore(channel, nowMs)
        val verifiedBonus = if (channel.verificationStatus == VerificationStatus.VERIFIED.name) 60.0 else 0.0
        return fresh * 1.45 + basePop * 0.55 + verifiedBonus
    }

    fun isSafeForKidsCorner(channel: ChannelEntity): Boolean {
        if (channel.isLockedByParent) return false
        val hay = "${channel.name} ${channel.category} ${channel.genresCsv} ${channel.description} ${channel.sourceOrigin}".lowercase()
        val blockedKeywords = listOf(
            "horror", "ghost", "murder", "crime", "gangster", "mafia", "thriller",
            "slasher", "blood", "terror", "adult", "nsfw", "xxx", "18+", "casino",
            "betting", "politics", "debate", "breaking news", "news 24", "news18",
            "aaj tak", "republic", "ndtv", "zee news", "abp news", "gun", "war zone"
        )
        if (blockedKeywords.any { hay.contains(it) }) return false

        val rawRating = channel.maturityRating.uppercase()
        val rating = MaturityRating.fromCode(channel.maturityRating)
        val ratingAllowed = rating == MaturityRating.G || rawRating == "TV-Y" || rawRating == "TV-Y7"
        val hasExplicitKidsSignal = GenreCatalog.matchesGenre(channel, "Kids") ||
            GenreCatalog.matchesGenre(channel, "Animated") ||
            GenreCatalog.matchesGenre(channel, "Cartoons") ||
            hay.contains("kids") ||
            hay.contains("cartoon") ||
            hay.contains("bal katha") ||
            hay.contains("fairy tale") ||
            hay.contains("bedtime") ||
            hay.contains("motu") ||
            hay.contains("patlu") ||
            hay.contains("mr bean") ||
            hay.contains("mr. bean") ||
            hay.contains("popeye") ||
            hay.contains("e-vidya") ||
            hay.contains("evidya") ||
            hay.contains("education") ||
            hay.contains("science") ||
            hay.contains("ted-ed")

        if (!ratingAllowed) return false
        if (channel.contentType == ContentSourceType.LIVE_TV && !hasExplicitKidsSignal) return false
        return hasExplicitKidsSignal || rawRating == "TV-Y" || rawRating == "TV-Y7"
    }

    fun normalizeRadioCountryCode(rawCode: String): String {
        val code = rawCode.trim().lowercase()
        return when (code) {
            "", "int", "global", "world", "xx" -> "gl"
            "uk" -> "gb"
            else -> code
        }
    }

    fun normalizeRadioCountryName(rawCode: String, rawName: String): String {
        val code = normalizeRadioCountryCode(rawCode)
        val trimmed = rawName.trim()
        return when (code) {
            "np" -> "Nepal"
            "in" -> "India"
            "us" -> "United States"
            "gb" -> "United Kingdom"
            "ae" -> "UAE"
            "de" -> "Germany"
            "ru" -> "Russia"
            "nl" -> "Netherlands"
            "fr" -> "France"
            "ca" -> "Canada"
            "au" -> "Australia"
            "es" -> "Spain"
            "mx" -> "Mexico"
            "it" -> "Italy"
            "pl" -> "Poland"
            "ar" -> "Argentina"
            "co" -> "Colombia"
            "gl" -> "Global"
            else -> trimmed
                .removePrefix("The ")
                .removePrefix("the ")
                .ifBlank { code.uppercase() }
        }
    }

    fun buildRadioCountryBuckets(radios: List<ChannelWithPrograms>): List<RadioCountryBucket> {
        if (radios.isEmpty()) return emptyList()
        val grouped = LinkedHashMap<String, MutableList<ChannelEntity>>()
        radios.forEach { item ->
            val ch = item.channel
            val code = normalizeRadioCountryCode(ch.countryCode)
            grouped.getOrPut(code) { mutableListOf() }.add(ch)
        }
        return grouped.entries.map { (code, list) ->
            val sample = list.first()
            RadioCountryBucket(
                countryCode = code,
                displayName = normalizeRadioCountryName(code, sample.countryName),
                flagEmoji = sample.flagEmoji.ifBlank { if (code == "gl") "🌐" else "📻" },
                stationCount = list.size
            )
        }.sortedWith(
            compareByDescending<RadioCountryBucket> { it.countryCode == "in" }
                .thenByDescending { it.stationCount }
                .thenBy { it.displayName }
        )
    }

    fun matchesRadioCountry(channel: ChannelEntity, selectedCountryCode: String): Boolean {
        if (selectedCountryCode.equals("ALL", ignoreCase = true)) return true
        return normalizeRadioCountryCode(channel.countryCode) ==
            normalizeRadioCountryCode(selectedCountryCode)
    }

    fun matchesRadioStyle(channel: ChannelEntity, style: RadioStyleFilter): Boolean {
        if (style == RadioStyleFilter.ALL) return true
        val hay = "${channel.name} ${channel.category} ${channel.genresCsv} ${channel.language}".lowercase()
        return when (style) {
            RadioStyleFilter.ALL -> true
            RadioStyleFilter.BOLLYWOOD -> hay.contains("bollywood") || hay.contains("hindi") || hay.contains("desi") || hay.contains("filmi")
            RadioStyleFilter.RETRO_90S -> hay.contains("retro") || hay.contains("90s") || hay.contains("classic") || hay.contains("oldies") || hay.contains("80s")
            RadioStyleFilter.NEWS_TALK -> hay.contains("news") || hay.contains("talk") || hay.contains("air ") || hay.contains("bbc") || hay.contains("npr")
            RadioStyleFilter.MUSIC_HITS -> hay.contains("music") || hay.contains("hits") || hay.contains("pop") || hay.contains("top 40") || hay.contains("fm")
            RadioStyleFilter.CHILL_JAZZ -> hay.contains("chill") || hay.contains("jazz") || hay.contains("lofi") || hay.contains("ambient") || hay.contains("lounge")
            RadioStyleFilter.SPORTS -> hay.contains("sport") || hay.contains("cricket") || hay.contains("espn") || hay.contains("talksport")
            RadioStyleFilter.DEVOTIONAL -> hay.contains("devotional") || hay.contains("bhakti") || hay.contains("gurbani") || hay.contains("kirtan") || hay.contains("spiritual")
        }
    }

    fun resolvePodcastTopic(channel: ChannelEntity): PodcastTopicCategory {
        val hay = "${channel.category} ${channel.genresCsv} ${channel.name} ${channel.description}".lowercase()
        return when {
            hay.contains("true crime") || hay.contains("crime") || hay.contains("mystery") ||
                hay.contains("detective") || hay.contains("forensic") || hay.contains("thriller") -> PodcastTopicCategory.TRUE_CRIME
            hay.contains("comedy") || hay.contains("stand-up") || hay.contains("standup") ||
                hay.contains("joke") || hay.contains("चुटकुले") || hay.contains("satire") -> PodcastTopicCategory.COMEDY
            hay.contains("history") || hay.contains("documentary") || hay.contains("film history") -> PodcastTopicCategory.HISTORY_DOCS
            hay.contains("science fiction") || hay.contains("sci-fi") || hay.contains("fiction") ||
                hay.contains("book") || hay.contains("drama") || hay.contains("कहानी") || hay.contains("story") -> PodcastTopicCategory.SCIFI_FICTION
            hay.contains("technology") || hay.contains("tech") || hay.contains("science") ||
                hay.contains("ai") || hay.contains("space") -> PodcastTopicCategory.TECH_SCIENCE
            hay.contains("news") || hay.contains("politics") || hay.contains("society") ||
                hay.contains("social") || hay.contains("culture") || hay.contains("business") || hay.contains("entertainment") -> PodcastTopicCategory.NEWS_BUSINESS
            hay.contains("mental health") || hay.contains("health") || hay.contains("language learning") ||
                hay.contains("leisure") || hay.contains("wellness") || hay.contains("mindful") -> PodcastTopicCategory.HEALTH_LEARNING
            else -> PodcastTopicCategory.HISTORY_DOCS
        }
    }

    fun matchesPodcastTopic(channel: ChannelEntity, topic: PodcastTopicCategory): Boolean {
        if (topic == PodcastTopicCategory.ALL) return true
        return resolvePodcastTopic(channel) == topic
    }

    fun matchesPodcastShowTopic(show: PodcastShow, topic: PodcastTopicCategory): Boolean {
        if (topic == PodcastTopicCategory.ALL) return true
        val hay = "${show.genre} ${show.title} ${show.author}".lowercase()
        return when (topic) {
            PodcastTopicCategory.ALL -> true
            PodcastTopicCategory.TRUE_CRIME -> hay.contains("crime") || hay.contains("mystery") || hay.contains("thriller")
            PodcastTopicCategory.COMEDY -> hay.contains("comedy") || hay.contains("standup") || hay.contains("funny")
            PodcastTopicCategory.HISTORY_DOCS -> hay.contains("history") || hay.contains("documentary") || hay.contains("arts")
            PodcastTopicCategory.SCIFI_FICTION -> hay.contains("fiction") || hay.contains("book") || hay.contains("drama") || hay.contains("story") || hay.contains("sci-fi")
            PodcastTopicCategory.TECH_SCIENCE -> hay.contains("tech") || hay.contains("science") || hay.contains("space")
            PodcastTopicCategory.NEWS_BUSINESS -> hay.contains("news") || hay.contains("politics") || hay.contains("business") || hay.contains("society") || hay.contains("culture") || hay.contains("sport")
            PodcastTopicCategory.HEALTH_LEARNING -> hay.contains("health") || hay.contains("fitness") || hay.contains("education") || hay.contains("learning") || hay.contains("leisure")
        }
    }

    fun buildPodcastTopicCounts(episodes: List<ChannelWithPrograms>): Map<PodcastTopicCategory, Int> {
        val counts = LinkedHashMap<PodcastTopicCategory, Int>()
        counts[PodcastTopicCategory.ALL] = episodes.size
        PodcastTopicCategory.entries.filter { it != PodcastTopicCategory.ALL }.forEach { counts[it] = 0 }
        episodes.forEach { item ->
            val topic = resolvePodcastTopic(item.channel)
            counts[topic] = (counts[topic] ?: 0) + 1
        }
        return counts
    }
}
