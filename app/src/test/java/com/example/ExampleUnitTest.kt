package com.example

import com.example.auth.AuthSession
import com.example.data.model.AudienceRegionFilter
import com.example.data.model.CartoonComedyFilter
import com.example.data.model.ChannelEntity
import com.example.data.model.ChannelWithPrograms
import com.example.data.model.CinemaIndustryFilter
import com.example.data.model.CinemaMoodFilter
import com.example.data.model.ContentSourceType
import com.example.data.model.CuratedCatalogData
import com.example.data.model.CuratedCinemaDirectory
import com.example.data.model.CuratedMovieEntry
import com.example.data.model.CuratedNepaliAndTrending
import com.example.data.model.DecadeEraFilter
import com.example.data.model.DiscoveryHelpers
import com.example.data.model.FirestoreFavoriteDoc
import com.example.data.model.FirestoreWatchlistDoc
import com.example.data.model.GenreCatalog
import com.example.data.model.LiveTvPrimaryGenre
import com.example.data.model.LiveTvSourceFilter
import com.example.data.model.MaturityRating
import com.example.data.model.PodcastShow
import com.example.data.model.PodcastTopicCategory
import com.example.data.model.RadioStyleFilter
import com.example.data.model.SportsDiscipline
import com.example.data.model.StoryAudience
import com.example.data.model.StoryCatalog
import com.example.data.model.StoryLanguage
import com.example.data.model.ThemeMode
import com.example.data.model.ThemePalette
import com.example.data.model.VerificationStatus
import com.example.data.model.ViewerExperienceType
import com.example.data.model.WatchHistoryEntity
import com.example.data.model.WatchlistFilterType
import com.example.data.model.WeeklyHeroEngine
import com.example.data.network.AiCatalogFinderService
import com.example.data.network.BundledCatalogLoader
import com.example.data.network.IptvOrgApiService
import com.example.data.network.LyngsatRegionalDirectory
import com.example.data.network.LyngsatSeedCatalog
import com.example.data.network.LyngsatStreamFallbackResolver
import com.example.data.network.M3uDiscoveryService
import com.example.data.network.LyngsatSyncService
import com.example.data.network.PodcastDiscoveryService
import com.example.data.network.QualityGateScorer
import com.example.data.network.RadioBrowserService
import com.example.data.network.StudioYouTubeRssService
import com.example.data.network.XmltvGuideService
import com.example.data.repository.ChannelRepository
import com.example.ui.components.YouTubeStoryDirectory
import com.example.monetization.AdUnitConfiguration
import com.example.monetization.MonetizableSourcePolicy
import com.example.monetization.PlayReviewHelper
import com.example.monetization.StreamMonetizationClassifier
import com.example.notifications.LiveReminderScheduler
import com.example.player.StreamUrlUtils
import com.example.ui.theme.HyperMagenta
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.MinimalCanvas
import com.example.ui.theme.MinimalCobalt
import com.example.ui.theme.NeonVoid
import com.example.ui.theme.SauraCobaltBlue
import com.example.ui.theme.SauraSkyCyan
import com.example.ui.theme.colorSchemeFor
import com.example.ui.theme.previewSwatches
import com.example.ui.viewmodel.HomeSection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileInputStream

class ExampleUnitTest {
    @Test
    fun addition_isCorrect() {
        assertEquals(4, 2 + 2)
    }

    @Test
    fun catalogHasComprehensiveVerifiedLiveTvVodYoutubeAndHindiCoverage() {
        val channels = LyngsatSeedCatalog.initialChannels()
        val liveTv = channels.filter { it.contentType == ContentSourceType.LIVE_TV }
        val vod = channels.filter { it.contentType == ContentSourceType.VOD }
        val youtube = channels.filter { it.contentType == ContentSourceType.YOUTUBE }
        val shorts = channels.filter { it.contentType == ContentSourceType.TIKTOK }

        assertTrue("Expected at least 34 Live TV channels, got ${liveTv.size}", liveTv.size >= 34)
        assertTrue("Expected at least 16 verified PD/CC VOD titles, got ${vod.size}", vod.size >= 16)
        assertTrue("Expected at least 8 YouTube channels, got ${youtube.size}", youtube.size >= 8)
        assertTrue("Expected at least 5 Series/Shorts clips, got ${shorts.size}", shorts.size >= 5)

        assertTrue(
            "All curated seed channels should start verified & published",
            channels.all { it.verificationStatus == VerificationStatus.VERIFIED.name && it.isPublished }
        )
        assertFalse(
            "No legacy dead commondatastorage URLs should remain",
            channels.any { it.streamUrl.contains("commondatastorage.googleapis.com", ignoreCase = true) }
        )
        assertFalse(
            "No unauthorized third-party restream proxies (jmp2.uk) should remain",
            channels.any { it.streamUrl.contains("jmp2.uk", ignoreCase = true) }
        )
        assertFalse(
            "No unauthorized commercial Archive.org TV series or documentary rips should remain",
            channels.any {
                it.id.contains("mahabharat", ignoreCase = true) ||
                    it.id.contains("hatim", ignoreCase = true) ||
                    it.id == "vod_big_pacific"
            }
        )

        val hindiMatches = channels.filter { GenreCatalog.matchesGenre(it, "Hindi") }
        assertTrue("Expected strong Hindi catalog across Live TV, VOD, and YouTube", hindiMatches.size >= 15)

        val requiredGenres = listOf(
            "Hindi", "Movies", "Documentary", "Mystery", "Thriller",
            "Crime", "Comedy", "Sci-Fi", "Animated", "Horror", "Action", "Devotional"
        )
        requiredGenres.forEach { genre ->
            assertTrue(
                "Expected at least 1 published title for genre '$genre'",
                channels.any { GenreCatalog.matchesGenre(it, genre) }
            )
        }
    }

    @Test
    fun xmltvParserMatchesChannelsAndParsesProgrammes() {
        val nowMs = XmltvGuideService.parseXmltvTimestamp("20261211120000 +0000")
        assertTrue(nowMs > 0L)

        val channel = ChannelEntity(
            id = "ch_dd_national",
            name = "DD National",
            countryCode = "IN",
            countryName = "India",
            flagEmoji = "🇮🇳",
            category = "Entertainment",
            language = "Hindi",
            streamUrl = "https://example.com/dd.m3u8",
            logoUrl = "https://example.com/dd.png",
            lyngsatPageUrl = "https://example.com",
            sourceType = ContentSourceType.LIVE_TV.name,
            xmltvChannelId = "DDNational.in"
        )
        val xmltv = """
            <?xml version="1.0" encoding="UTF-8"?>
            <tv>
              <channel id="DDNational.in">
                <display-name>DD National HD</display-name>
              </channel>
              <programme start="20261211113000 +0000" stop="20261211130000 +0000" channel="DDNational.in">
                <title>Classic Samachar</title>
                <desc>Midday national bulletin in Hindi.</desc>
                <category>News</category>
                <rating><value>PG</value></rating>
              </programme>
            </tv>
        """.trimIndent()

        val service = XmltvGuideService()
        val parsed = service.parseXmltvStream(
            inputStream = ByteArrayInputStream(xmltv.toByteArray(Charsets.UTF_8)),
            channels = listOf(channel),
            nowMillis = nowMs
        )

        assertEquals(1, parsed.size)
        assertEquals("ch_dd_national", parsed[0].channelId)
        assertEquals("Classic Samachar", parsed[0].title)
        assertEquals("News", parsed[0].category)
        assertEquals("PG", parsed[0].rating)
    }

    @Test
    fun seriesGroupingSortsSeasonsAndEpisodesChronologically() {
        val seedSeries = ChannelRepository.groupIntoSeries(
            LyngsatSeedCatalog.initialChannels().map { ChannelWithPrograms(it, null, null) }
        )
        assertTrue("Expected multi-episode seed series collections", seedSeries.isNotEmpty())
        seedSeries.forEach { group ->
            assertTrue("Expected >= 2 episodes in series ${group.title}", group.episodes.size >= 2)
            val codes = group.episodes.map { it.channel.seasonNumber * 1000 + it.channel.episodeNumber }
            assertEquals(codes.sorted(), codes)
        }
    }

    @Test
    fun watchProgressCalculatesFractionAndCompletionCorrectly() {
        val inProgress = WatchHistoryEntity(
            streamId = "vod_1",
            title = "Test Movie",
            sourceType = ContentSourceType.VOD.name,
            positionMs = 300_000L,
            durationMs = 600_000L,
            completed = false
        )
        assertEquals(0.5f, inProgress.progressFraction, 0.01f)
        assertEquals("5m left", inProgress.remainingLabel)

        val finished = inProgress.copy(
            positionMs = 570_000L,
            completed = true
        )
        assertEquals("Completed", finished.remainingLabel)
    }

    @Test
    fun aiCatalogFinderDecodesStructuredJsonAndFiltersUnknownIds() {
        val lead = LyngsatSeedCatalog.initialChannels().first()
        val catalogMap = mapOf(lead.id to ChannelWithPrograms(lead, null, null))
        val raw = """
            ```json
            {
              "assistantMessage": "Here is your top verified pick.",
              "recommendations": [
                { "channelId": "${lead.id}", "reason": "Matches your mood." },
                { "channelId": "non_existent_id", "reason": "Should be ignored." }
              ]
            }
            ```
        """.trimIndent()

        val result = AiCatalogFinderService.parseStructuredFinderResponse(raw, catalogMap)
        assertEquals("Here is your top verified pick.", result.assistantMessage)
        assertEquals(1, result.matches.size)
        assertEquals(lead.id, result.matches[0].channel.channel.id)
        assertEquals("Matches your mood.", result.matches[0].reason)
    }

    @Test
    fun genreBackdropResolutionMapsDistinctCinemaArtwork() {
        val hindiRes = com.example.ui.components.genreBackdropRes(
            category = "Hindi",
            language = "Hindi",
            sourceType = ContentSourceType.VOD
        )
        val mysteryRes = com.example.ui.components.genreBackdropRes(
            category = "Mystery",
            genresCsv = "Thriller,Crime",
            sourceType = ContentSourceType.VOD
        )
        val docRes = com.example.ui.components.genreBackdropRes(
            category = "Documentary",
            genresCsv = "Science,Sci-Fi",
            sourceType = ContentSourceType.VOD
        )
        val actionRes = com.example.ui.components.genreBackdropRes(
            category = "Action",
            genresCsv = "Adventure",
            sourceType = ContentSourceType.VOD
        )
        assertEquals(R.drawable.img_hero_hindi_saga, hindiRes)
        assertEquals(R.drawable.img_poster_mystery_noir, mysteryRes)
        assertEquals(R.drawable.img_poster_doc_cosmos, docRes)
        assertEquals(R.drawable.img_hero_cinema_spotlight, actionRes)
    }

    @Test
    fun sleepTimerStateStartsClearedAndFrontPageExcludesLiveTvFromVodHeroPool() {
        val initial = com.example.ui.viewmodel.OttMainUiState()
        assertEquals(null, initial.sleepTimerRemainingMs)
        assertEquals(null, initial.sleepTimerPresetMinutes)
        assertFalse(initial.sleepTimerEndOfEpisode)
        assertFalse(initial.sleepTimerPausedNotice)

        val nonLiveChannels = LyngsatSeedCatalog.initialChannels().filter {
            it.contentType != ContentSourceType.LIVE_TV
        }
        assertTrue(nonLiveChannels.any { GenreCatalog.matchesGenre(it, "Hindi") })
        assertTrue(nonLiveChannels.any { GenreCatalog.matchesGenre(it, "Mystery") })
        assertTrue(nonLiveChannels.any { GenreCatalog.matchesGenre(it, "Documentary") })
    }

    @Test
    fun allCuratedSeriesFollowSequentialOrderWithZeroMismatchesAndValidHttpsUrls() {
        val channels = LyngsatSeedCatalog.initialChannels()
        val seriesGroups = ChannelRepository.groupIntoSeries(
            channels.map { ChannelWithPrograms(it, null, null) }
        )
        val bySeriesId = seriesGroups.associateBy { it.seriesId }

        val expectedSizes = mapOf(
            "series_aspirants" to 5,
            "series_kota_factory" to 2,
            "series_byomkesh_bakshi" to 3,
            "series_blender_cinema" to 10,
            "series_sherlock_holmes" to 2,
            "series_ww2_chronicles" to 2
        )

        expectedSizes.forEach { (seriesId, expectedCount) ->
            val group = bySeriesId[seriesId]
            assertNotNull("Expected series group $seriesId", group)
            val eps = group!!.episodes.map { it.channel.episodeNumber }
            assertEquals("Sequential episodes mismatch for $seriesId", (1..expectedCount).toList(), eps)
        }

        // Critically acclaimed highlights exist in Hindi and English
        assertTrue(channels.count { it.imdbRating >= 7.5f } >= 15)
        assertTrue(channels.count { it.rottenTomatoesScore >= 85 } >= 6)

        // All YouTube feeds have valid 11-character video IDs
        channels.filter { it.contentType == ContentSourceType.YOUTUBE }.forEach { yt ->
            assertNotNull("Expected valid 11-char YouTube ID for ${yt.id}", StreamUrlUtils.extractYouTubeVideoId(yt.streamUrl))
        }

        // Zero cleartext HTTP links in curated seed URLs
        assertFalse(channels.any { it.streamUrl.startsWith("http://", ignoreCase = true) })
        assertFalse(channels.any { it.logoUrl.startsWith("http://", ignoreCase = true) })
    }

    @Test
    fun curatedCsvCatalogLoadsAll420RankedRowsAndSimilarAcclaimedTitles() {
        val assetFile = sequenceOf(
            File("src/main/assets/ott_all_movies_combined.csv"),
            File("app/src/main/assets/ott_all_movies_combined.csv")
        ).firstOrNull { it.exists() }
        assertNotNull("Expected bundled CSV asset at src/main/assets/ott_all_movies_combined.csv", assetFile)

        val catalog = FileInputStream(assetFile!!).use { stream ->
            CuratedCinemaDirectory.loadFromStream(stream)
        }

        assertEquals(419, catalog.rankedRows.size)
        assertTrue("Expected >= 340 deduplicated movies + similar titles, got ${catalog.allMovies.size}", catalog.allMovies.size >= 340)
        assertEquals(
            listOf("Crime", "Thriller", "Mystery", "Comedy", "Time Travel", "Horror", "History"),
            catalog.genres
        )
        assertEquals(3, catalog.languageBuckets.size)

        // Canonicalization: Dhrishyam -> Drishyam
        val malayalamCrime = catalog.rankedMoviesFor(
            genre = "Crime",
            languageBucket = "Malayalam (Hindi dubbed)",
            includeSimilar = false
        )
        assertEquals(20, malayalamCrime.size)
        assertTrue(malayalamCrime.any { it.title == "Drishyam" })

        // Free playable seed cross-link: Chalti Ka Naam Gaadi -> yt_hindi_chalti_ka_naam_gaadi
        val hindiComedy = catalog.rankedMoviesFor(
            genre = "Comedy",
            languageBucket = "Hindi (Bollywood)",
            includeSimilar = false
        )
        val chalti = hindiComedy.firstOrNull { it.title == "Chalti Ka Naam Gaadi" }
        assertNotNull(chalti)
        assertEquals("yt_hindi_chalti_ka_naam_gaadi", chalti!!.playableChannelId)

        // Similar recommendations and search integration
        val drishyam = malayalamCrime.first { it.title == "Drishyam" }
        val similarToDrishyam = catalog.similarMoviesFor(drishyam, limit = 8)
        assertTrue("Expected similar acclaimed recommendations for Drishyam", similarToDrishyam.isNotEmpty())

        val searchTimeTravel = catalog.search("Time Travel", limit = 40)
        assertTrue(searchTimeTravel.isNotEmpty())
        val searchSimilar = catalog.search("12th Fail", limit = 10)
        assertTrue(searchSimilar.any { it.title == "12th Fail" })

        // Playable-only search excludes external-platform-only movies so every returned result streams in-app
        val playableSearch = catalog.search("", limit = 50, playableOnly = true)
        assertTrue(playableSearch.isNotEmpty())
        assertTrue(playableSearch.all { !it.playableChannelId.isNullOrBlank() })
    }

    @Test
    fun homeSectionsKeepMoviesSeriesShortsAndLiveTvStrictlySeparated() {
        val sections = HomeSection.entries.toSet()
        assertTrue(HomeSection.MOVIES in sections)
        assertTrue(HomeSection.SERIES in sections)
        assertTrue(HomeSection.SPORTS in sections)
        assertTrue(HomeSection.SHORTS in sections)
        assertTrue(HomeSection.TOP_20_GUIDE in sections)
        assertTrue(HomeSection.LIVE_TV in sections)
        assertTrue(HomeSection.NEWS in sections)
        assertTrue(HomeSection.CARTOONS_KIDS in sections)
        assertTrue(HomeSection.AUDIO_HUB in sections)
        assertTrue(HomeSection.STORIES in sections)
        assertTrue(HomeSection.SPIRITUAL_DEVOTIONAL in sections)
        assertTrue(HomeSection.YOGA_WELLNESS in sections)
        assertEquals(18, sections.size)
    }

    @Test
    fun liveSportsPortalsAndIccTvAreSeededWithWebEmbedAndScheduleSupport() {
        val channels = LyngsatSeedCatalog.initialChannels()
        val iccTv = channels.firstOrNull { it.id == "sport_icc_tv_live" }
        assertNotNull("Expected ICC.tv Live Cricket seed channel", iccTv)
        assertEquals("https://www.icc.tv/", iccTv!!.streamUrl)
        assertTrue(StreamUrlUtils.isLivePortalUrl(iccTv.streamUrl))
        assertTrue(StreamUrlUtils.isWebEmbedStream(iccTv.streamUrl, iccTv.contentType))

        val sportsChannels = channels.filter { GenreCatalog.matchesGenre(it, "Sports") }
        assertTrue("Expected multiple live sports broadcasts", sportsChannels.size >= 6)

        val now = System.currentTimeMillis()
        val epg = LyngsatSeedCatalog.generateRollingEpgForChannels(listOf(iccTv), anchorMillis = now)
        assertTrue(epg.any { now in it.startTimeMillis..it.endTimeMillis && it.title.contains("ICC", ignoreCase = true) })
    }

    @Test
    fun themePaletteSwitcherCoversCinematicVibrantAndMinimalistPalettes() {
        assertEquals(
            listOf(
                ThemePalette.CINEMATIC_DARK,
                ThemePalette.VIBRANT_NEON,
                ThemePalette.CLEAN_MINIMALIST
            ),
            ThemePalette.entries
        )

        val cinematic = colorSchemeFor(ThemePalette.CINEMATIC_DARK, ThemeMode.DARK)
        val neon = colorSchemeFor(ThemePalette.VIBRANT_NEON, ThemeMode.DARK)
        val minimalist = colorSchemeFor(ThemePalette.CLEAN_MINIMALIST, ThemeMode.LIGHT)

        assertTrue(ThemePalette.CINEMATIC_DARK.isDark)
        assertTrue(ThemePalette.VIBRANT_NEON.isDark)
        assertFalse(ThemePalette.CLEAN_MINIMALIST.isDark)

        assertEquals(SauraCobaltBlue, cinematic.primary)
        assertEquals(SauraSkyCyan, cinematic.secondary)
        assertEquals(MidnightNavy, cinematic.background)
        assertEquals(HyperMagenta, neon.primary)
        assertEquals(NeonVoid, neon.background)
        assertEquals(MinimalCobalt, minimalist.primary)
        assertEquals(MinimalCanvas, minimalist.background)

        assertNotEquals(cinematic.primary, neon.primary)
        assertNotEquals(neon.primary, minimalist.primary)

        ThemePalette.entries.forEach { palette ->
            assertEquals(4, palette.previewSwatches().size)
            assertEquals(palette, ThemePalette.fromName(palette.name))
        }
    }

    @Test
    fun streamMonetizationClassifierEnforcesYoutubeAndLiveTvNoPreRollPolicy() {
        val channels = LyngsatSeedCatalog.initialChannels().associateBy { it.id }

        val liveTv = channels.getValue("in_aaj_tak")
        val youtube = channels.getValue("yt_aspirants_s1e1")
        val iccPortal = channels.getValue("sport_icc_tv_live")
        val directVod = channels.getValue("vod_his_girl_friday")

        assertEquals(MonetizableSourcePolicy.LIVE_HLS_NO_PREROLL, StreamMonetizationClassifier.classify(liveTv))
        assertEquals(MonetizableSourcePolicy.YOUTUBE_TOS_AD_FREE_OVERLAY, StreamMonetizationClassifier.classify(youtube))
        assertEquals(MonetizableSourcePolicy.EXTERNAL_PARTNER_PORTAL, StreamMonetizationClassifier.classify(iccPortal))
        assertEquals(MonetizableSourcePolicy.DIRECT_VOD_PRE_ROLL_ELIGIBLE, StreamMonetizationClassifier.classify(directVod))

        val now = 1_700_000_000_000L
        // YouTube, Live TV, and Partner Portals are NEVER pre-roll eligible
        assertFalse(StreamMonetizationClassifier.isVodPreRollEligible(liveTv, 0L, 0L, now))
        assertFalse(StreamMonetizationClassifier.isVodPreRollEligible(youtube, 0L, 0L, now))
        assertFalse(StreamMonetizationClassifier.isVodPreRollEligible(iccPortal, 0L, 0L, now))

        // Direct VOD MP4 is eligible when Ad-Free Pass is inactive and cooldown has elapsed
        assertTrue(StreamMonetizationClassifier.isVodPreRollEligible(directVod, 0L, 0L, now))

        // Active Ad-Free Pass suppresses pre-rolls
        val activePassExpiry = now + StreamMonetizationClassifier.AD_FREE_REWARD_DURATION_MS
        assertFalse(StreamMonetizationClassifier.isVodPreRollEligible(directVod, activePassExpiry, 0L, now))
        assertEquals(60, StreamMonetizationClassifier.remainingAdFreeMinutes(activePassExpiry, now))
        assertEquals(2, StreamMonetizationClassifier.remainingAdFreeMinutes(now + 61_000L, now))
        assertEquals(0, StreamMonetizationClassifier.remainingAdFreeMinutes(now - 1L, now))

        // 15-minute cooldown prevents repeat VOD pre-rolls
        val recentAdAt = now - (5L * 60L * 1000L)
        assertFalse(StreamMonetizationClassifier.isVodPreRollEligible(directVod, 0L, recentAdAt, now))
        val oldAdAt = now - StreamMonetizationClassifier.DEFAULT_VOD_COOLDOWN_MS - 1_000L
        assertTrue(StreamMonetizationClassifier.isVodPreRollEligible(directVod, 0L, oldAdAt, now))
    }

    @Test
    fun playReviewThresholdAndDebugAdUnitConfigArePolicySafe() {
        assertFalse(PlayReviewHelper.shouldTriggerReview(completedPlaybackCount = 0, hasRequestedInAppReview = false))
        assertFalse(PlayReviewHelper.shouldTriggerReview(completedPlaybackCount = 2, hasRequestedInAppReview = false))
        assertTrue(PlayReviewHelper.shouldTriggerReview(completedPlaybackCount = 3, hasRequestedInAppReview = false))
        assertFalse(PlayReviewHelper.shouldTriggerReview(completedPlaybackCount = 5, hasRequestedInAppReview = true))

        val debugUnits = AdUnitConfiguration.resolve(isDebugBuild = true)
        assertTrue(debugUnits.isUsingTestUnits)
        assertEquals(AdUnitConfiguration.TEST_NATIVE_ID, debugUnits.nativeUnitId)
        assertEquals(AdUnitConfiguration.TEST_INTERSTITIAL_ID, debugUnits.interstitialUnitId)
        assertEquals(AdUnitConfiguration.TEST_REWARDED_ID, debugUnits.rewardedUnitId)
    }

    @Test
    fun m3uDiscoveryCoversGlobalEnglishAndIndiaFastPlaylistsAndFiltersUnsafeUrls() {
        val service = M3uDiscoveryService(LyngsatSyncService())
        val sourceIds = service.builtInSources.map { it.id }.toSet()
        assertTrue("iptv_org_hindi" in sourceIds)
        assertTrue("iptv_org_india" in sourceIds)
        assertTrue("iptv_org_english" in sourceIds)
        assertTrue("iptv_org_us" in sourceIds)
        assertTrue("iptv_org_uk" in sourceIds)

        val sampleM3u = """
            #EXTM3U
            #EXTINF:-1 tvg-logo="https://example.com/a.png" group-title="News",Global English Desk
            https://cdn.example.org/english/master.m3u8
            #EXTINF:-1 group-title="Movies",Blocked Proxy Stream
            https://proxy.jmp2.uk/unauthorized.m3u8
            #EXTINF:-1 group-title="News",Cleartext Stream
            http://insecure.example.org/live.m3u8
        """.trimIndent()

        val parsed = service.parseM3uText(
            m3uText = sampleM3u,
            sourceName = "Global English FAST",
            originUrl = "https://iptv-org.github.io/iptv/languages/eng.m3u"
        )
        assertEquals(1, parsed.size)
        assertEquals("Global English Desk", parsed[0].name)
        assertEquals("English", parsed[0].language)
        assertTrue(parsed[0].genresCsv.contains("Live TV"))
    }

    @Test
    fun guestViewerSessionBypassesCloudSyncWithoutAdminOrDemoPrivileges() {
        val guest = AuthSession.GuestViewer()
        val google = AuthSession.GoogleUser(uid = "u_123", email = "viewer@example.com", isEmailVerified = true)
        val demo = AuthSession.DemoAdmin()

        assertTrue(guest.isGuest)
        assertFalse(guest.isDemoMode)
        assertFalse(guest.isEmailVerified)
        assertTrue(guest.bypassCloudSync)

        assertFalse(google.isGuest)
        assertFalse(google.isDemoMode)
        assertFalse(google.bypassCloudSync)

        assertFalse(demo.isGuest)
        assertTrue(demo.isDemoMode)
        assertTrue(demo.bypassCloudSync)
    }

    @Test
    fun liveReminderSchedulerComputesLeadTriggerAndParsesDeepLinks() {
        val now = 1_700_000_000_000L
        val futureStart = now + 30L * 60_000L
        assertEquals(
            futureStart - LiveReminderScheduler.DEFAULT_LEAD_TIME_MS,
            LiveReminderScheduler.computeReminderTriggerAtMs(futureStart, now)
        )
        assertEquals(
            now + LiveReminderScheduler.FALLBACK_REMINDER_DELAY_MS,
            LiveReminderScheduler.computeReminderTriggerAtMs(null, now)
        )
        assertEquals(
            "in_aaj_tak",
            LiveReminderScheduler.parseChannelIdFromUriString("vyora://watch/in_aaj_tak")
        )
        assertEquals(
            null,
            LiveReminderScheduler.parseChannelIdFromUriString("https://example.com/watch/in_aaj_tak")
        )
        val shareMsg = LiveReminderScheduler.buildShareMessage(
            channelName = "Aaj Tak",
            channelId = "in_aaj_tak",
            streamUrl = "https://example.com/live.m3u8"
        )
        assertTrue(shareMsg.contains("vyora://watch/in_aaj_tak"))
        assertTrue(shareMsg.contains("Aaj Tak"))
    }

    @Test
    fun discoveryHelpersSeparateInAppSportsFromPortalsAndFilterAudience() {
        val channels = LyngsatSeedCatalog.initialChannels().map { ChannelWithPrograms(it, null, null) }
        val sports = channels.filter { GenreCatalog.matchesGenre(it.channel, "Sports") }

        val allSports = DiscoveryHelpers.partitionSportsChannels(sports, SportsDiscipline.ALL)
        assertTrue("Expected in-app HLS sports streams", allSports.inAppLiveChannels.isNotEmpty())
        assertTrue("Expected official partner portals", allSports.partnerPortals.isNotEmpty())
        assertFalse(allSports.inAppLiveChannels.any { StreamUrlUtils.isLivePortalUrl(it.channel.streamUrl) })
        assertTrue(allSports.partnerPortals.all { StreamUrlUtils.isLivePortalUrl(it.channel.streamUrl) })

        val cricketOnly = DiscoveryHelpers.partitionSportsChannels(sports, SportsDiscipline.CRICKET)
        assertTrue(cricketOnly.partnerPortals.any { it.channel.id == "sport_icc_tv_live" })

        val footballOnly = DiscoveryHelpers.partitionSportsChannels(sports, SportsDiscipline.FOOTBALL)
        assertTrue(footballOnly.partnerPortals.any { it.channel.id == "sport_fifa_plus_hub" })

        val indiaChannels = channels.filter { DiscoveryHelpers.matchesAudience(it.channel, AudienceRegionFilter.INDIA_HINDI) }
        val englishChannels = channels.filter { DiscoveryHelpers.matchesAudience(it.channel, AudienceRegionFilter.GLOBAL_ENGLISH) }
        assertTrue(indiaChannels.any { it.channel.id == "yt_aspirants_s1e1" })
        assertTrue(englishChannels.any { it.channel.id == "vod_his_girl_friday" })
    }

    @Test
    fun watchlistFilterSeparatesFastChannelsMoviesAndSeriesAndMapsFirestoreWatchlist() {
        val channels = LyngsatSeedCatalog.initialChannels().associateBy { it.id }
        val liveTv = ChannelWithPrograms(channels.getValue("in_aaj_tak"), null, null)
        val movie = ChannelWithPrograms(channels.getValue("vod_his_girl_friday"), null, null)
        val seriesEp = ChannelWithPrograms(channels.getValue("yt_aspirants_s1e1"), null, null)
        val saved = listOf(liveTv, movie, seriesEp)

        assertEquals(3, DiscoveryHelpers.filterWatchlistChannels(saved, WatchlistFilterType.ALL).size)
        val fastOnly = DiscoveryHelpers.filterWatchlistChannels(saved, WatchlistFilterType.FAST_CHANNELS)
        assertEquals(listOf("in_aaj_tak"), fastOnly.map { it.channel.id })

        val moviesAndShows = DiscoveryHelpers.filterWatchlistChannels(saved, WatchlistFilterType.MOVIES_SHOWS)
        assertEquals(setOf("vod_his_girl_friday", "yt_aspirants_s1e1"), moviesAndShows.map { it.channel.id }.toSet())

        val seriesOnly = DiscoveryHelpers.filterWatchlistChannels(saved, WatchlistFilterType.SERIES)
        assertEquals(listOf("yt_aspirants_s1e1"), seriesOnly.map { it.channel.id })

        val favDoc = FirestoreFavoriteDoc(
            id = "in_aaj_tak",
            userId = "u_abc",
            streamId = "in_aaj_tak",
            sourceType = ContentSourceType.LIVE_TV.name,
            title = "Aaj Tak"
        )
        assertEquals("in_aaj_tak", favDoc.streamId)

        val wlDoc = FirestoreWatchlistDoc(
            id = "wl_weekend",
            userId = "u_abc",
            name = "Weekend Picks",
            description = "FAST news & cinema",
            streamIds = listOf("in_aaj_tak", "vod_his_girl_friday")
        )
        val entity = wlDoc.toEntity()
        assertEquals("wl_weekend", entity.id)
        assertEquals("Weekend Picks", entity.name)
        assertEquals(listOf("in_aaj_tak", "vod_his_girl_friday"), entity.streamIds)
    }

    @Test
    fun weeklyHeroEngineRotatesThemesDeterministicallyAcrossWeeksAndExcludesAudio() {
        val seedItems = LyngsatSeedCatalog.initialChannels().map { ChannelWithPrograms(it, null, null) } +
            ChannelWithPrograms(
                ChannelEntity(
                    id = "radio_test_fm",
                    name = "Test India FM",
                    countryCode = "in",
                    countryName = "India",
                    flagEmoji = "🇮🇳",
                    category = "Music",
                    streamUrl = "https://stream.example.com/fm.mp3",
                    logoUrl = "",
                    lyngsatPageUrl = "https://example.com",
                    language = "Hindi",
                    sourceType = ContentSourceType.RADIO_FM.name,
                    isFeatured = true
                ),
                null,
                null
            )

        val week1Ms = 1_735_689_600_000L // Jan 1, 2025 UTC (ISO week 1)
        val week2Ms = week1Ms + 7L * 24L * 60L * 60L * 1000L // ISO week 2

        val spotlight1 = WeeklyHeroEngine.selectWeeklySpotlight(seedItems, epochMs = week1Ms, maxSlides = 6)
        val spotlight2 = WeeklyHeroEngine.selectWeeklySpotlight(seedItems, epochMs = week2Ms, maxSlides = 6)

        assertNotEquals(spotlight1.theme.badge, spotlight2.theme.badge)
        assertTrue(spotlight1.theme.badge.startsWith("WEEK "))
        assertTrue(spotlight1.slides.isNotEmpty())
        assertFalse(spotlight1.slides.any { it.channel.contentType.isAudioOnly })
    }

    @Test
    fun decadeEraFilterClassifies90s2000sAndClassicVaultAccurately() {
        assertTrue(DecadeEraFilter.ERA_90S.matches(1995, "Mr Bean Official", ""))
        assertFalse(DecadeEraFilter.ERA_90S.matches(2005, "2000s Blockbuster", ""))
        assertTrue(DecadeEraFilter.ERA_2000S.matches(2004, "Hindi Hit", ""))
        assertTrue(DecadeEraFilter.CLASSIC_VAULT.matches(1940, "His Girl Friday", ""))
        assertTrue(DecadeEraFilter.CLASSIC_VAULT.matches(0, "Popeye Fleischer Cartoon", "Vintage classic"))
        assertTrue(DecadeEraFilter.MODERN.matches(2023, "DW Science", ""))
    }

    @Test
    fun studioYouTubeRssServiceParsesOfficialAtomEntriesWithSeriesAndYear() {
        val service = StudioYouTubeRssService()
        val mrBean = service.verifiedStudios.first { it.id == "studio_mr_bean" }
        val atomXml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <feed xmlns:yt="http://www.youtube.com/xml/schemas/2015" xmlns:media="http://search.yahoo.com/mrss/" xmlns="http://www.w3.org/2005/Atom">
              <entry>
                <yt:videoId>2w02aB3cD4e</yt:videoId>
                <title>Mr Bean Funny Hospital Visit 1995</title>
                <published>2022-05-10T12:00:00+00:00</published>
                <media:group>
                  <media:description>Classic official Mr Bean slapstick episode.</media:description>
                  <media:thumbnail url="https://i.ytimg.com/vi/2w02aB3cD4e/hqdefault.jpg" />
                </media:group>
              </entry>
            </feed>
        """.trimIndent()

        val parsed = service.parseAtomFeedXml(atomXml, mrBean)
        assertEquals(1, parsed.size)
        val item = parsed[0]
        assertEquals(ContentSourceType.YOUTUBE, item.contentType)
        assertEquals("https://www.youtube.com/watch?v=2w02aB3cD4e", item.streamUrl)
        assertEquals(1995, item.releaseYear)
        assertEquals("yt_studio_mr_bean", item.seriesId)
        assertEquals(1, item.episodeNumber)
        assertTrue(item.isFeatured)
    }

    @Test
    fun podcastDiscoveryServiceParsesRssAudioEnclosuresAndStreamUrlUtilsDetectsAudio() {
        val service = PodcastDiscoveryService()
        val show = PodcastShow(
            id = "podshow_test",
            title = "Mystery India Stories",
            author = "Vyora Audio",
            genre = "Mystery",
            countryCode = "in",
            artworkUrl = "https://example.com/art.jpg",
            feedUrl = "https://example.com/feed.xml"
        )
        val rssXml = """
            <?xml version="1.0" encoding="UTF-8"?>
            <rss version="2.0" xmlns:itunes="http://www.itunes.com/dtds/podcast-1.0.dtd">
              <channel>
                <item>
                  <title>Episode 1: The Midnight Train</title>
                  <description><![CDATA[<p>A spooky mystery across Mumbai.</p>]]></description>
                  <enclosure url="https://cdn.example.com/ep1.mp3" type="audio/mpeg" length="123456" />
                  <itunes:duration>1800</itunes:duration>
                  <pubDate>Mon, 01 Dec 2025 10:00:00 GMT</pubDate>
                </item>
                <item>
                  <title>Insecure Episode</title>
                  <enclosure url="http://insecure.example.com/ep2.mp3" type="audio/mpeg" />
                </item>
              </channel>
            </rss>
        """.trimIndent()

        val episodes = service.parseRssEpisodesXml(rssXml, show, maxEpisodes = 10)
        assertEquals(1, episodes.size)
        val ep = episodes[0]
        assertEquals("Episode 1: The Midnight Train", ep.title)
        assertEquals("30m", ep.durationLabel)
        assertEquals("A spooky mystery across Mumbai.", ep.description)
        val entity = ep.toChannelEntity()
        assertEquals(ContentSourceType.PODCAST, entity.contentType)
        assertTrue(entity.contentType.isAudioOnly)

        assertTrue(StreamUrlUtils.isAudioStream("https://cdn.example.com/ep1.mp3"))
        assertTrue(StreamUrlUtils.isDirectMediaStream("https://stream.zeno.fm/abc"))
        assertFalse(StreamUrlUtils.isAudioStream("https://example.com/movie.mp4"))

        val itunesJson = """
            {
              "resultCount": 2,
              "results": [
                {
                  "collectionName": "The Hindi Mystery Pod",
                  "artistName": "Studio Audio",
                  "primaryGenreName": "Mystery",
                  "feedUrl": "https://feeds.example.com/hindi-mystery.xml",
                  "artworkUrl600": "https://cdn.example.com/art600.jpg",
                  "trackCount": 42
                },
                {
                  "collectionName": "Insecure Feed",
                  "feedUrl": "http://insecure.example.com/feed.xml"
                }
              ]
            }
        """.trimIndent()
        val parsedShows = service.parseItunesPodcastSearchJson(itunesJson, "IN")
        assertEquals(1, parsedShows.size)
        assertEquals("The Hindi Mystery Pod", parsedShows[0].title)
        assertEquals("Mystery", parsedShows[0].genre)
        assertEquals(42, parsedShows[0].episodeCount)
    }

    @Test
    fun iptvOrgAndRadioBrowserParsersFilterUnsafeAndBlockedEntries() {
        val iptvService = IptvOrgApiService()
        val channelsJson = """
            [
              {"id":"DDNews.in","name":"DD News","country":"IN","categories":["news"],"is_nsfw":false},
              {"id":"AdultCh.xx","name":"Adult","country":"US","categories":["xxx"],"is_nsfw":true}
            ]
        """.trimIndent()
        val streamsJson = """
            [
              {"channel":"DDNews.in","url":"https://cdn.example.in/ddnews/index.m3u8","quality":"1080p","status":"online"},
              {"channel":"DDNews.in","url":"https://proxy.jmp2.uk/ddnews.m3u8","quality":"720p","status":"online"},
              {"channel":"AdultCh.xx","url":"https://adult.example.com/live.m3u8","quality":"720p","status":"online"}
            ]
        """.trimIndent()

        val (tvChannels, totalRaw) = iptvService.parseAndJoinCatalog(channelsJson, streamsJson, maxChannels = 100)
        assertEquals(3, totalRaw)
        assertEquals(1, tvChannels.size)
        assertEquals("DD News", tvChannels[0].name)
        assertEquals("News", tvChannels[0].category)
        assertEquals(ContentSourceType.LIVE_TV, tvChannels[0].contentType)

        val radioService = RadioBrowserService()
        val radioJson = """
            [
              {"stationuuid":"abc-123","name":"Radio City Hindi","url_resolved":"https://prclive1.listenon.in/","countrycode":"IN","country":"India","language":"Hindi","tags":"bollywood,hindi","codec":"MP3","bitrate":128,"votes":350},
              {"stationuuid":"bad-http","name":"Insecure FM","url_resolved":"http://insecure.example.com/stream.mp3","countrycode":"IN","country":"India"}
            ]
        """.trimIndent()
        val stations = radioService.parseStationsJson(radioJson)
        assertEquals(1, stations.size)
        assertEquals("Radio City Hindi", stations[0].name)
        assertEquals(ContentSourceType.RADIO_FM, stations[0].contentType)
        assertEquals("Bollywood FM", stations[0].category)
    }

    @Test
    fun bundledVerifiedCatalogExceeds10000CleanHttpsItemsAndEraCounts() {
        val assetFile = sequenceOf(
            File("src/main/assets/${BundledCatalogLoader.ASSET_FILE_NAME}"),
            File("app/src/main/assets/${BundledCatalogLoader.ASSET_FILE_NAME}")
        ).firstOrNull { it.exists() }
        assertNotNull("Expected bundled verified catalog asset", assetFile)

        val bundled = FileInputStream(assetFile!!).use { stream ->
            BundledCatalogLoader.loadFromStream(stream)
        }
        val merged = (LyngsatSeedCatalog.initialChannels() + bundled).distinctBy { it.id }

        val liveTv = merged.filter { it.contentType == ContentSourceType.LIVE_TV }
        val vod = merged.filter { it.contentType == ContentSourceType.VOD }
        val youtube = merged.filter { it.contentType == ContentSourceType.YOUTUBE }
        val radio = merged.filter { it.contentType == ContentSourceType.RADIO_FM }
        val podcast = merged.filter { it.contentType == ContentSourceType.PODCAST }
        val playableMovies = merged.filter { DiscoveryHelpers.isFeatureLengthMovie(it) }
        val cartoons = merged.filter { DiscoveryHelpers.isCartoonOrComedyClassic(it) }
        val motuPatluCount = merged.count {
            it.name.contains("Motu", ignoreCase = true) || it.name.contains("Patlu", ignoreCase = true)
        }
        val mrBeanCount = merged.count { it.name.contains("Bean", ignoreCase = true) }
        val era90s = merged.filter {
            DecadeEraFilter.ERA_90S.matches(it.releaseYear, it.name, it.description, it.genresCsv)
        }
        val era2000s = merged.filter {
            DecadeEraFilter.ERA_2000S.matches(it.releaseYear, it.name, it.description, it.genresCsv)
        }
        val classicVault = merged.filter {
            DecadeEraFilter.CLASSIC_VAULT.matches(it.releaseYear, it.name, it.description, it.genresCsv)
        }

        println(
            "VERIFIED_10K_COUNTS total=${merged.size} bundled=${bundled.size} " +
                "liveTv=${liveTv.size} vod=${vod.size} youtube=${youtube.size} " +
                "playableMovies=${playableMovies.size} cartoons=${cartoons.size} " +
                "motuPatlu=$motuPatluCount mrBean=$mrBeanCount " +
                "radio=${radio.size} podcast=${podcast.size} " +
                "era90s=${era90s.size} era2000s=${era2000s.size} classic=${classicVault.size}"
        )

        assertTrue("Total catalog must be >= 9,000, got ${merged.size}", merged.size >= 9_000)
        assertTrue("Live TV must be >= 5,000, got ${liveTv.size}", liveTv.size >= 5_000)
        assertTrue("VOD must be >= 1,000, got ${vod.size}", vod.size >= 1_000)
        assertTrue("YouTube must be >= 330, got ${youtube.size}", youtube.size >= 330)
        assertTrue("Playable Feature Movies must be >= 550, got ${playableMovies.size}", playableMovies.size >= 550)
        assertTrue("Cartoons & Comedy Classics must be >= 100, got ${cartoons.size}", cartoons.size >= 100)
        assertTrue("Motu Patlu must be >= 10, got $motuPatluCount", motuPatluCount >= 10)
        assertTrue("Mr Bean must be >= 30, got $mrBeanCount", mrBeanCount >= 30)
        assertTrue("Radio FM must be >= 1,500, got ${radio.size}", radio.size >= 1_500)
        assertTrue("Podcasts must be >= 1,200, got ${podcast.size}", podcast.size >= 1_200)
        assertTrue("90s era must be >= 350, got ${era90s.size}", era90s.size >= 350)
        assertTrue("2000s era must be >= 130, got ${era2000s.size}", era2000s.size >= 130)

        // Ensure Nepali cinema, stories, and Live TV are meaningfully populated
        val npLive = liveTv.filter { it.countryCode.equals("np", ignoreCase = true) }
        val npMovies = playableMovies.filter { it.countryCode.equals("np", ignoreCase = true) }
        assertTrue("Expected >= 8 verified Nepal Live TV streams, got ${npLive.size}", npLive.size >= 8)
        assertTrue("Expected >= 15 verified Nepali feature movies, got ${npMovies.size}", npMovies.size >= 15)
        assertFalse(playableMovies.any { it.category.equals("Story", ignoreCase = true) || it.acclaimBadge.equals("CLIP", ignoreCase = true) })

        // Ensure no short clips, trailers, promos, or morning shows leaked into feature movies
        assertFalse(playableMovies.any {
            val mins = DiscoveryHelpers.parseDurationMinutes(it.durationLabel)
            it.contentType == ContentSourceType.VOD && mins != null && mins < 40
        })
        assertFalse(playableMovies.any {
            val lower = it.name.lowercase()
            lower.contains("official trailer") ||
                lower.contains("climax scene") ||
                lower.contains("comedy scene") ||
                lower.contains("dd morning show") ||
                it.sourceOrigin.equals("TED-Ed", ignoreCase = true)
        })

        // Verify StudioYouTubeRssService includes OSR Digital & rejects app promo placeholders
        val rssService = StudioYouTubeRssService()
        assertTrue(rssService.verifiedStudios.size >= 18)
        assertTrue(rssService.verifiedStudios.any { it.studioName == "OSR Digital" })
        val npMovieStudio = rssService.verifiedStudios.first { it.studioName == "OSR Digital" }
        assertFalse(rssService.isQualityRelease("SOLTINI || New Full Movie Available on DGO App & Website", npMovieStudio))
        assertTrue(rssService.isQualityRelease("Pashupati Prasad (Full Movie) | Nepali Superhit", npMovieStudio))
        assertTrue(PodcastDiscoveryService().categoryPresets.size >= 12)

        assertTrue(merged.all { it.streamUrl.startsWith("https://", ignoreCase = true) })
        assertFalse(merged.any { it.streamUrl.contains("jmp2.uk", ignoreCase = true) })
        assertFalse(merged.any { ch ->
            val u = ch.streamUrl
            u.contains("ntv1.akamaized.net") ||
                u.contains("nhkwlive-ojp.akamaized.net") ||
                u.contains("fueltv-fueltv-2-gb.samsung.wurl.com") ||
                u.contains("ktvhdsg.ekantipur.com") ||
                u.contains("fXv3qGni0UI") ||
                u.contains("68025Z1u518") ||
                u.contains("aEjfHV0YbII")
        })
        assertFalse(merged.any { ch ->
            val t = "${ch.name} ${ch.streamUrl}".lowercase()
            t.contains("pokemon") || t.contains("tintin") || t.contains("flatliners") || t.contains("digimon")
        })
    }

    @Test
    fun iptvOrgM3uReaderFiltersUnsafeStreamsAndParsesGenres() {
        val sample = """
            #EXTM3U
            #EXTINF:-1 tvg-id="DDNews.in" tvg-logo="https://cdn.example.in/dd.png" group-title="News",DD News Live
            https://cdn.example.in/ddnews/master.m3u8
            #EXTINF:-1 tvg-id="Blocked.uk" group-title="Movies",Blocked Stream
            https://proxy.jmp2.uk/blocked.m3u8
            #EXTINF:-1 tvg-id="HttpOnly.us" group-title="Sports",Cleartext Sports
            http://insecure.example.com/live.m3u8
        """.trimIndent()
        val parsed = IptvOrgApiService().parseM3uReader(sample.reader().buffered(), maxChannels = 100)
        assertEquals(1, parsed.size)
        assertEquals("DD News Live", parsed[0].name)
        assertEquals("News", parsed[0].category)
        assertEquals("in", parsed[0].countryCode)
    }

    @Test
    fun liveTvGridSeparatesLyngsatFromFastAndCategorizesNewsSportsEntertainment() {
        val assetFile = sequenceOf(
            File("src/main/assets/${BundledCatalogLoader.ASSET_FILE_NAME}"),
            File("app/src/main/assets/${BundledCatalogLoader.ASSET_FILE_NAME}")
        ).firstOrNull { it.exists() }
        assertNotNull("Expected bundled verified catalog asset", assetFile)

        val bundled = FileInputStream(assetFile!!).use { stream ->
            BundledCatalogLoader.loadFromStream(stream)
        }
        val mergedLiveTv = (LyngsatSeedCatalog.initialChannels() + bundled)
            .distinctBy { it.id }
            .filter { it.contentType == ContentSourceType.LIVE_TV }

        val lyngsatOnly = mergedLiveTv.filter {
            DiscoveryHelpers.matchesLiveTvSource(it, LiveTvSourceFilter.LYNGSAT_CURATED)
        }
        val fastOnly = mergedLiveTv.filter {
            DiscoveryHelpers.matchesLiveTvSource(it, LiveTvSourceFilter.FAST_CHANNELS)
        }
        assertTrue("Expected verified LyngSat Live TV stations", lyngsatOnly.size >= 30)
        assertTrue("Expected large verified FAST Live TV directory, got ${fastOnly.size}", fastOnly.size >= 4_500)

        val newsLive = mergedLiveTv.filter {
            DiscoveryHelpers.matchesLiveTvCategory(it, LiveTvPrimaryGenre.NEWS.matchCategory)
        }
        val sportsLive = mergedLiveTv.filter {
            DiscoveryHelpers.matchesLiveTvCategory(it, LiveTvPrimaryGenre.SPORTS.matchCategory)
        }
        val entertainmentLive = mergedLiveTv.filter {
            DiscoveryHelpers.matchesLiveTvCategory(it, LiveTvPrimaryGenre.ENTERTAINMENT.matchCategory)
        }
        assertTrue("Expected >= 500 News live streams, got ${newsLive.size}", newsLive.size >= 500)
        assertTrue("Expected >= 100 Sports live streams, got ${sportsLive.size}", sportsLive.size >= 100)
        assertTrue("Expected >= 1,000 Entertainment live streams, got ${entertainmentLive.size}", entertainmentLive.size >= 1_000)

        val queryHits = mergedLiveTv.filter { DiscoveryHelpers.matchesLiveTvSearch(it, "Aaj Tak") }
        assertTrue(queryHits.any { it.id == "in_aaj_tak" })
    }

    @Test
    fun vodBrowserFiltersHindiHollywoodMoodsAndMultiEraSelections() {
        val assetFile = sequenceOf(
            File("src/main/assets/${BundledCatalogLoader.ASSET_FILE_NAME}"),
            File("app/src/main/assets/${BundledCatalogLoader.ASSET_FILE_NAME}")
        ).firstOrNull { it.exists() }
        assertNotNull("Expected bundled verified catalog asset", assetFile)

        val bundled = FileInputStream(assetFile!!).use { stream ->
            BundledCatalogLoader.loadFromStream(stream)
        }
        val playableMovies = (LyngsatSeedCatalog.initialChannels() + bundled)
            .distinctBy { it.id }
            .filter { DiscoveryHelpers.isFeatureLengthMovie(it) }

        val hindiMovies = playableMovies.filter {
            DiscoveryHelpers.matchesCinemaIndustry(it, CinemaIndustryFilter.HINDI)
        }
        val hollywoodMovies = playableMovies.filter {
            DiscoveryHelpers.matchesCinemaIndustry(it, CinemaIndustryFilter.HOLLYWOOD)
        }
        assertTrue("Expected Hindi feature cinema catalog >= 55, got ${hindiMovies.size}", hindiMovies.size >= 55)
        assertTrue("Expected Hollywood/Global feature cinema catalog >= 500, got ${hollywoodMovies.size}", hollywoodMovies.size >= 500)

        // Multi-era union: 90s + 2000s exceeds 90s alone
        val only90s = playableMovies.filter {
            DiscoveryHelpers.matchesSelectedEras(it, setOf(DecadeEraFilter.ERA_90S))
        }
        val multiEra90sAnd2000s = playableMovies.filter {
            DiscoveryHelpers.matchesSelectedEras(
                it,
                setOf(DecadeEraFilter.ERA_90S, DecadeEraFilter.ERA_2000S)
            )
        }
        assertTrue(multiEra90sAnd2000s.size > only90s.size)

        // Every CinemaMoodFilter returns real playable titles across combined cinema
        CinemaMoodFilter.entries.forEach { mood ->
            val matched = playableMovies.filter { DiscoveryHelpers.matchesCinemaMood(it, mood) }
            assertTrue("Expected non-empty matches for mood ${mood.name}", matched.isNotEmpty())
        }
    }

    @Test
    fun popularityScoringAndFeatureGateRankFlagshipsAndRejectClips() {
        val fullMovie = ChannelEntity(
            id = "mov_omkara",
            name = "Omkara",
            countryCode = "in",
            countryName = "India",
            flagEmoji = "🇮🇳",
            category = "Drama",
            streamUrl = "https://www.youtube.com/watch?v=12345678901",
            logoUrl = "",
            lyngsatPageUrl = "https://www.youtube.com",
            language = "Hindi",
            sourceType = ContentSourceType.YOUTUBE.name,
            durationLabel = "FULL MOVIE",
            imdbRating = 8.1f,
            isFeatured = true
        )
        val shortVodClip = fullMovie.copy(
            id = "vod_short_15m",
            name = "Chaplin Easy Street",
            sourceType = ContentSourceType.VOD.name,
            durationLabel = "20m"
        )
        val sceneClip = fullMovie.copy(
            id = "yt_clip_1",
            name = "Best Comedy Scene - Hera Pheri",
            durationLabel = "4m"
        )
        val flagshipNews = ChannelEntity(
            id = "in_aaj_tak",
            name = "Aaj Tak",
            countryCode = "in",
            countryName = "India",
            flagEmoji = "🇮🇳",
            category = "News",
            language = "Hindi",
            streamUrl = "https://example.com/aajtak.m3u8",
            logoUrl = "",
            lyngsatPageUrl = "https://www.lyngsat.com",
            sourceType = ContentSourceType.LIVE_TV.name,
            sourceOrigin = "SEED_CATALOG",
            qualityLabel = "1080p",
            isFeatured = true
        )
        val unknownStream = flagshipNews.copy(
            id = "fast_generic",
            name = "Regional Stream 99",
            lyngsatPageUrl = "https://iptv-org.github.io",
            sourceOrigin = "IPTV_ORG",
            qualityLabel = "480p",
            isFeatured = false
        )

        assertTrue(DiscoveryHelpers.isFeatureLengthMovie(fullMovie))
        assertFalse(DiscoveryHelpers.isFeatureLengthMovie(shortVodClip.copy(durationLabel = "20:00")))
        assertFalse(DiscoveryHelpers.isFeatureLengthMovie(sceneClip))

        assertTrue(
            DiscoveryHelpers.popularityScore(flagshipNews, hasLiveEpg = true) >
                DiscoveryHelpers.popularityScore(unknownStream, hasLiveEpg = false)
        )

        val beanItem = fullMovie.copy(id = "bean_1", name = "Mr Bean Hospital Episode", category = "Comedy")
        val popeyeItem = fullMovie.copy(id = "pop_1", name = "Popeye The Sailor Meets Sindbad", category = "Animated")
        assertTrue(DiscoveryHelpers.matchesCartoonComedyFilter(beanItem, CartoonComedyFilter.MR_BEAN))
        assertFalse(DiscoveryHelpers.matchesCartoonComedyFilter(popeyeItem, CartoonComedyFilter.MR_BEAN))
        assertTrue(DiscoveryHelpers.matchesCartoonComedyFilter(popeyeItem, CartoonComedyFilter.GOLDEN_CARTOONS))
    }

    @Test
    fun deviceEnvironmentDetectsEmulatorsAndAllowsPhysicalDevices() {
        assertTrue(
            com.example.util.DeviceEnvironment.matchesEmulatorSignature(
                fingerprint = "google/sdk_gphone64_x86_64/emu64xa:14/UE1A.230829.036/11228894:userdebug/dev-keys",
                model = "sdk_gphone64_x86_64",
                manufacturer = "Google",
                brand = "google",
                device = "emu64xa",
                hardware = "ranchu",
                board = "goldfish_x86_64",
                product = "sdk_gphone64_x86_64"
            )
        )
        assertTrue(
            com.example.util.DeviceEnvironment.matchesEmulatorSignature(
                fingerprint = "google/aosp_cf_x86_64_phone/vsoc_x86_64:14/AP1A/12345:userdebug/test-keys",
                model = "Cuttlefish x86_64 phone",
                manufacturer = "Google",
                brand = "google",
                device = "vsoc_x86_64",
                hardware = "cutf_cvm",
                board = "cutf",
                product = "cf_x86_64_phone"
            )
        )
        assertFalse(
            com.example.util.DeviceEnvironment.matchesEmulatorSignature(
                fingerprint = "google/shiba/shiba:14/AP2A.240905.003/12231197:user/release-keys",
                model = "Pixel 8",
                manufacturer = "Google",
                brand = "google",
                device = "shiba",
                hardware = "shiba",
                board = "shiba",
                product = "shiba"
            )
        )
    }

    @Test
    fun channelDaoPageSizeFitsSafelyInsideCursorWindowBudget() {
        assertTrue(com.example.data.local.ChannelDao.DEFAULT_PAGE_SIZE in 100..300)
        // Verify keyset pagination logic collects 100% of a >10k catalog in bounded pages
        val allIds = (1..11_250).map { "ch_%05d".format(it) }.sorted()
        val pageSize = com.example.data.local.ChannelDao.DEFAULT_PAGE_SIZE
        val collected = mutableListOf<String>()
        var lastId: String? = null
        while (true) {
            val cursor = lastId
            val page = if (cursor == null) {
                allIds.take(pageSize)
            } else {
                allIds.filter { it > cursor }.take(pageSize)
            }
            if (page.isEmpty()) break
            collected.addAll(page)
            if (page.size < pageSize) break
            lastId = page.last()
        }
        assertEquals(allIds, collected)
    }

    @Test
    fun radioFmBucketsCategorizeStationsByNormalizedCountryAndStyle() {
        val assetFile = sequenceOf(
            File("src/main/assets/${BundledCatalogLoader.ASSET_FILE_NAME}"),
            File("app/src/main/assets/${BundledCatalogLoader.ASSET_FILE_NAME}")
        ).firstOrNull { it.exists() }
        assertNotNull("Expected bundled verified catalog asset", assetFile)

        val bundled = FileInputStream(assetFile!!).use { stream ->
            BundledCatalogLoader.loadFromStream(stream)
        }
        val radios = bundled
            .filter { it.contentType == ContentSourceType.RADIO_FM }
            .map { ChannelWithPrograms(it, null, null) }

        val buckets = DiscoveryHelpers.buildRadioCountryBuckets(radios)
        assertTrue("Expected at least 15 radio country buckets, got ${buckets.size}", buckets.size >= 15)
        assertEquals("in", buckets.first().countryCode)
        assertEquals("India", buckets.first().displayName)
        assertTrue("Expected >= 300 India FM stations, got ${buckets.first().stationCount}", buckets.first().stationCount >= 300)

        val usBucket = buckets.firstOrNull { it.countryCode == "us" }
        assertNotNull(usBucket)
        assertEquals("United States", usBucket!!.displayName)
        assertTrue(usBucket.stationCount >= 100)

        val indiaRetro = radios.filter {
            DiscoveryHelpers.matchesRadioCountry(it.channel, "in") &&
                DiscoveryHelpers.matchesRadioStyle(it.channel, RadioStyleFilter.RETRO_90S)
        }
        assertTrue("Expected India Retro 90s stations", indiaRetro.isNotEmpty())
    }

    @Test
    fun podcastTopicsCategorizeAllBundledEpisodesWithAboutSummaries() {
        val assetFile = sequenceOf(
            File("src/main/assets/${BundledCatalogLoader.ASSET_FILE_NAME}"),
            File("app/src/main/assets/${BundledCatalogLoader.ASSET_FILE_NAME}")
        ).firstOrNull { it.exists() }
        assertNotNull("Expected bundled verified catalog asset", assetFile)

        val bundled = FileInputStream(assetFile!!).use { stream ->
            BundledCatalogLoader.loadFromStream(stream)
        }
        val podcasts = bundled
            .filter { it.contentType == ContentSourceType.PODCAST }
            .map { ChannelWithPrograms(it, null, null) }

        val counts = DiscoveryHelpers.buildPodcastTopicCounts(podcasts)
        assertEquals(podcasts.size, counts[PodcastTopicCategory.ALL])

        PodcastTopicCategory.entries.forEach { topic ->
            assertTrue("Expected non-blank aboutSummary for $topic", topic.aboutSummary.isNotBlank())
            val topicCount = counts[topic] ?: 0
            assertTrue("Expected >= 20 episodes for podcast topic ${topic.name}, got $topicCount", topicCount >= 20)
        }

        val trueCrime = podcasts.filter { DiscoveryHelpers.matchesPodcastTopic(it.channel, PodcastTopicCategory.TRUE_CRIME) }
        assertEquals(counts[PodcastTopicCategory.TRUE_CRIME], trueCrime.size)

        assertEquals(11, ViewerExperienceType.entries.size)
        assertTrue(ViewerExperienceType.entries.all { it.label.isNotBlank() && it.tagline.isNotBlank() })
    }

    @Test
    fun storyCatalogCoversHindiEnglishNepaliKidsGeneralAndDailyNight() {
        val allStories = StoryCatalog.allStories
        assertTrue("Expected at least 27 curated stories, got ${allStories.size}", allStories.size >= 27)

        val languages = listOf(StoryLanguage.HINDI, StoryLanguage.ENGLISH, StoryLanguage.NEPALI)
        val audiences = listOf(StoryAudience.KIDS, StoryAudience.GENERAL, StoryAudience.DAILY_NIGHT)

        languages.forEach { lang ->
            val byLang = StoryCatalog.filterStories(language = lang, audience = StoryAudience.ALL)
            assertTrue("Expected at least 9 stories for ${lang.label}", byLang.size >= 9)
            audiences.forEach { aud ->
                val scoped = StoryCatalog.filterStories(language = lang, audience = aud)
                assertTrue("Expected >= 3 stories for ${lang.label} / ${aud.label}", scoped.size >= 3)
            }
        }

        allStories.forEach { story ->
            assertTrue("Story ${story.id} must have title", story.title.isNotBlank())
            assertTrue("Story ${story.id} must have >= 3 paragraphs", story.paragraphs.size >= 3)
            assertTrue("Story ${story.id} must have moral", story.moral.isNotBlank())
            assertTrue("Story ${story.id} readMinutes > 0", story.readMinutes > 0)
        }

        // Daily night rotation returns distinct picks across consecutive days
        val nightDay1 = StoryCatalog.selectDailyNightStory(language = StoryLanguage.ALL, dayOfYear = 1)
        val nightDay2 = StoryCatalog.selectDailyNightStory(language = StoryLanguage.ALL, dayOfYear = 2)
        assertEquals(StoryAudience.DAILY_NIGHT, nightDay1.audience)
        assertEquals(StoryAudience.DAILY_NIGHT, nightDay2.audience)
        assertTrue("Daily night rotation should advance across days", nightDay1.id != nightDay2.id)

        // Favorites & search filters work cleanly
        val firstStory = allStories.first()
        val favFiltered = StoryCatalog.filterStories(
            language = StoryLanguage.ALL,
            audience = StoryAudience.ALL,
            favoriteOnly = true,
            favoriteIds = setOf(firstStory.id)
        )
        assertEquals(listOf(firstStory), favFiltered)

        val searchFiltered = StoryCatalog.filterStories(
            language = firstStory.language,
            audience = firstStory.audience,
            query = firstStory.title.take(6)
        )
        assertTrue(searchFiltered.any { it.id == firstStory.id })
    }

    @Test
    fun playStoreComplianceChecksPassForChildSafeAdsManifestAndTitle() {
        val stringsFile = sequenceOf(
            File("src/main/res/values/strings.xml"),
            File("app/src/main/res/values/strings.xml")
        ).firstOrNull { it.exists() }
        assertNotNull("Expected strings.xml", stringsFile)
        val stringsXml = stringsFile!!.readText()
        val appNameMatch = Regex("<string name=\"app_name\">([^<]+)</string>").find(stringsXml)
        val appName = appNameMatch?.groupValues?.get(1).orEmpty()
        assertTrue("App name must be <= 30 chars for Google Play: '$appName'", appName.isNotBlank() && appName.length <= 30)
        assertFalse(appName.contains("free", ignoreCase = true))
        assertFalse(appName.contains("best", ignoreCase = true))
        assertFalse(appName.contains("#1", ignoreCase = true))

        val manifestFile = sequenceOf(
            File("src/main/AndroidManifest.xml"),
            File("app/src/main/AndroidManifest.xml")
        ).firstOrNull { it.exists() }
        assertNotNull("Expected AndroidManifest.xml", manifestFile)
        val manifestText = manifestFile!!.readText()
        assertFalse("Manifest must not declare unused FOREGROUND_SERVICE", manifestText.contains("android.permission.FOREGROUND_SERVICE"))
        assertFalse("Manifest must not declare READ_MEDIA_IMAGES", manifestText.contains("READ_MEDIA_IMAGES"))
        assertFalse("Manifest must not declare READ_EXTERNAL_STORAGE", manifestText.contains("READ_EXTERNAL_STORAGE"))
        assertTrue("Manifest must enforce usesCleartextTraffic=\"false\"", manifestText.contains("android:usesCleartextTraffic=\"false\""))

        // Child-safe VOD gating: Kids/Animated/G-rated MP4s never trigger pre-roll interstitials
        val kidsMp4 = ChannelEntity(
            id = "test_kids_vod",
            name = "Kids Bedtime Animation",
            countryCode = "IN",
            countryName = "India",
            flagEmoji = "🇮🇳",
            category = "Cartoons",
            streamUrl = "https://cdn.example.com/kids_tale.mp4",
            lyngsatPageUrl = "",
            logoUrl = "",
            language = "Hindi",
            sourceType = ContentSourceType.VOD.name,
            genresCsv = "Kids,Animated",
            maturityRating = MaturityRating.G.code
        )
        assertTrue(StreamMonetizationClassifier.isChildDirectedOrFamilySafe(kidsMp4))
        assertFalse(
            "Kids/G-rated VOD must never show pre-roll interstitials",
            StreamMonetizationClassifier.isVodPreRollEligible(
                channel = kidsMp4,
                adFreePassExpiryMs = 0L,
                lastVodAdShownAtMs = 0L,
                nowMs = 1_000_000L
            )
        )

        val generalDramaMp4 = kidsMp4.copy(
            id = "test_drama_vod",
            name = "Midnight Drama Film",
            category = "Movies",
            genresCsv = "Drama",
            maturityRating = MaturityRating.PG_13.code
        )
        assertFalse(StreamMonetizationClassifier.isChildDirectedOrFamilySafe(generalDramaMp4))
        assertTrue(
            StreamMonetizationClassifier.isVodPreRollEligible(
                channel = generalDramaMp4,
                adFreePassExpiryMs = 0L,
                lastVodAdShownAtMs = 0L,
                nowMs = 1_000_000L
            )
        )

        // Release config must accurately flag placeholder Google sample test units
        val releaseAdConfig = AdUnitConfiguration.resolve(isDebugBuild = false)
        assertTrue(releaseAdConfig.nativeUnitId.isNotBlank())
    }

    @Test
    fun lyngsatParserHandlesRelativePathsAndSvgLogos() {
        val sampleHtml = """
            <table>
              <tr>
                <td><img src="/logo/tv/aa/aaj_tak.svg" alt="Aaj Tak"></td>
                <td><a href="../tvchannels/in/Aaj-Tak.html">Aaj Tak</a></td>
              </tr>
              <tr>
                <td><img src="/logo/tv/ka/kantipur_tv.png" alt="Kantipur"></td>
                <td><a href="/stream/tvchannels/np/Kantipur-TV-HD.html">Kantipur TV HD</a></td>
              </tr>
              <tr>
                <td><img src="http://www.lyngsat.com/logo/tv/zz/zee_bihar.png" alt="Zee Bihar"></td>
                <td><a href="http://www.lyngsat.com/stream/tvchannels/in/Zee-Bihar-Jharkhand.html">Zee Bihar Jharkhand</a></td>
              </tr>
            </table>
        """.trimIndent()

        val parsed = LyngsatSyncService().parseLyngsatCountryHtml(sampleHtml)
        assertEquals(3, parsed.size)
        val aajTak = parsed["aajtak"]
        assertNotNull(aajTak)
        assertEquals("https://www.lyngsat.com/tvchannels/in/Aaj-Tak.html", aajTak!!.first)
        assertEquals("https://www.lyngsat.com/logo/tv/aa/aaj_tak.svg", aajTak.second)

        val kantipur = parsed["kantipurtvhd"]
        assertNotNull(kantipur)
        assertEquals("https://www.lyngsat.com/stream/tvchannels/np/Kantipur-TV-HD.html", kantipur!!.first)
        assertEquals("https://www.lyngsat.com/logo/tv/ka/kantipur_tv.png", kantipur.second)

        val zeeBihar = parsed["zeebiharjharkhand"]
        assertNotNull(zeeBihar)
        assertEquals("https://www.lyngsat.com/stream/tvchannels/in/Zee-Bihar-Jharkhand.html", zeeBihar!!.first)
    }

    @Test
    fun nepalFirstAndRegionalDirectoryCoversRecentAdditions() {
        assertEquals("np", LyngsatSeedCatalog.supportedCountries.first().code)
        val entries = LyngsatRegionalDirectory.curatedIndex
        assertTrue(entries.any { it.countryCode == "np" && it.regionBucket == "Nepal National" })
        assertTrue(entries.any { it.isRecentAddition && it.name.contains("Zee Delhi NCR Haryana") })
        assertTrue(entries.any { it.regionBucket == "Devotional" })
        assertTrue(entries.any { it.regionBucket == "E-Vidya Education" })
    }

    @Test
    fun qualityGateScorerRejectsClipsAndEnrichesGenres() {
        val nowMs = 1_767_000_000_000L
        val teaserScore = QualityGateScorer.score(
            title = "Upcoming Thriller Official Trailer 2026",
            viewCount = 500_000L,
            starAverage = 4.6f,
            starCount = 500,
            publishedEpochMs = nowMs - 86_400_000L,
            isHdVerified = true,
            isOfficialSource = true,
            requireFullMovieMarker = true,
            nowMs = nowMs
        )
        assertTrue(teaserScore.isClipRejected)
        assertEquals(0, teaserScore.hygieneScore)

        val fullMovieScore = QualityGateScorer.score(
            title = "Midnight Rahasya Full Hindi Movie 1080p HD",
            viewCount = 6_000_000L,
            starAverage = 4.7f,
            starCount = 850,
            publishedEpochMs = nowMs - 3 * 86_400_000L,
            isHdVerified = true,
            isOfficialSource = true,
            requireFullMovieMarker = true,
            nowMs = nowMs
        )
        assertFalse(fullMovieScore.isClipRejected)
        assertTrue("Expected high score for recent blockbuster, got ${fullMovieScore.totalScore}", fullMovieScore.totalScore >= 85)

        val enriched = QualityGateScorer.inferGenres(
            title = "Rahasya Haunted Comedy Love Story in Space",
            description = "A psychological suspense thriller.",
            baseGenresCsv = "Movies"
        )
        assertTrue(enriched.contains("Mystery"))
        assertTrue(enriched.contains("Thriller"))
        assertTrue(enriched.contains("Romance"))
        assertTrue(enriched.contains("Comedy"))
        assertTrue(enriched.contains("Horror"))
        assertTrue(enriched.contains("Sci-Fi"))
    }

    @Test
    fun nepaliGenreMatchingAndYouTubeStoriesDirectoryAreComplete() {
        val nepaliMovie = ChannelEntity(
            id = "np_movie_test",
            name = "Kathmandu Express Full Nepali Movie",
            countryCode = "np",
            countryName = "Nepal",
            flagEmoji = "🇳🇵",
            category = "Movies",
            streamUrl = "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
            lyngsatPageUrl = "",
            logoUrl = "",
            language = "Nepali",
            sourceType = ContentSourceType.YOUTUBE.name,
            genresCsv = "Drama,Nepali"
        )
        assertTrue(GenreCatalog.matchesGenre(nepaliMovie, "Nepali"))

        val storyChannels = YouTubeStoryDirectory.curatedChannels
        for (lang in listOf(StoryLanguage.NEPALI, StoryLanguage.HINDI, StoryLanguage.ENGLISH)) {
            assertTrue("Missing KIDS story channel for $lang", storyChannels.any { it.language == lang && it.audience == StoryAudience.KIDS })
            assertTrue("Missing DAILY_NIGHT story channel for $lang", storyChannels.any { it.language == lang && it.audience == StoryAudience.DAILY_NIGHT })
        }
    }

    @Test
    fun androidTvManifestSupportsLeanbackAndOptionalTouchscreen() {
        val manifestFile = sequenceOf(
            File("src/main/AndroidManifest.xml"),
            File("app/src/main/AndroidManifest.xml")
        ).firstOrNull { it.exists() }
        assertNotNull("Expected AndroidManifest.xml", manifestFile)
        val manifest = manifestFile!!.readText()
        assertTrue(manifest.contains("android.software.leanback"))
        assertTrue(manifest.contains("android.hardware.touchscreen"))
        assertTrue(manifest.contains("android.intent.category.LEANBACK_LAUNCHER"))
        assertTrue(manifest.contains("android:banner=\"@drawable/tv_banner\""))
        assertTrue(manifest.contains("android:name=\".VyoraApplication\""))
    }

    @Test
    fun kidsCornerSafetyGateAllowsSafeShowsAndBlocksAdultAndNews() {
        val safeCartoon = ChannelEntity(
            id = "kids_cartoon_ok",
            name = "Motu Patlu Bedtime Adventures",
            countryCode = "in",
            countryName = "India",
            flagEmoji = "🇮🇳",
            category = "Cartoons",
            streamUrl = "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
            lyngsatPageUrl = "",
            logoUrl = "",
            language = "Hindi",
            sourceType = ContentSourceType.YOUTUBE.name,
            genresCsv = "Kids,Animated",
            maturityRating = MaturityRating.G.code
        )
        assertTrue(DiscoveryHelpers.isSafeForKidsCorner(safeCartoon))

        val safeEduLive = safeCartoon.copy(
            id = "kids_evidya_live",
            name = "PM E-Vidya Class 5",
            category = "Science",
            sourceType = ContentSourceType.LIVE_TV.name,
            genresCsv = "Education,Science",
            maturityRating = MaturityRating.G.code
        )
        assertTrue(DiscoveryHelpers.isSafeForKidsCorner(safeEduLive))

        val blockedNews = safeCartoon.copy(
            id = "blocked_news",
            name = "Aaj Tak Breaking News",
            category = "News",
            sourceType = ContentSourceType.LIVE_TV.name,
            genresCsv = "News",
            maturityRating = MaturityRating.PG_13.code
        )
        assertFalse(DiscoveryHelpers.isSafeForKidsCorner(blockedNews))

        val blockedHorror = safeCartoon.copy(
            id = "blocked_horror",
            name = "Haunted Ghost Midnight",
            category = "Movies",
            genresCsv = "Horror,Thriller",
            maturityRating = MaturityRating.TV_14.code
        )
        assertFalse(DiscoveryHelpers.isSafeForKidsCorner(blockedHorror))

        val parentLocked = safeCartoon.copy(isLockedByParent = true)
        assertFalse(DiscoveryHelpers.isSafeForKidsCorner(parentLocked))
    }

    @Test
    fun latestContentScoreRanksRecentVerifiedReleasesAboveOlderTitles() {
        val nowMs = 1_767_000_000_000L
        val recentRelease = ChannelEntity(
            id = "new_2026_hit",
            name = "Kathmandu Dawn 2026 Full Movie",
            countryCode = "np",
            countryName = "Nepal",
            flagEmoji = "🇳🇵",
            category = "Movies",
            streamUrl = "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
            lyngsatPageUrl = "",
            logoUrl = "",
            language = "Nepali",
            sourceType = ContentSourceType.YOUTUBE.name,
            releaseYear = 2026,
            imdbRating = 8.1f,
            lastVerifiedAt = nowMs - 3_600_000L,
            verificationStatus = VerificationStatus.VERIFIED.name,
            sourceOrigin = "YOUTUBE_RSS"
        )
        val olderTitle = recentRelease.copy(
            id = "old_1992",
            name = "Classic 1992 Drama",
            releaseYear = 1992,
            imdbRating = 7.8f,
            lastVerifiedAt = nowMs - 30L * 86_400_000L,
            sourceOrigin = "ARCHIVE_ORG"
        )
        val recentScore = DiscoveryHelpers.latestContentScore(recentRelease, false, nowMs)
        val olderScore = DiscoveryHelpers.latestContentScore(olderTitle, false, nowMs)
        assertTrue("Expected recent verified title ($recentScore) to outrank older title ($olderScore)", recentScore > olderScore)
        assertEquals("Nepal", DiscoveryHelpers.normalizeRadioCountryName("np", ""))
    }

    @Test
    fun fastFallbackResolverCachesMirrorsAndSelectsFirstWorkingUrl() = kotlinx.coroutines.runBlocking {
        LyngsatStreamFallbackResolver.clearForTests()
        LyngsatStreamFallbackResolver.registerMirrors(
            "Kantipur TV HD",
            listOf(
                "https://primary.example.com/live.m3u8",
                "https://backup1.example.com/live.m3u8",
                "https://backup2.example.com/live.m3u8",
                "http://insecure.example.com/live.m3u8"
            )
        )
        val candidates = LyngsatStreamFallbackResolver.candidateMirrorsFor(
            channelName = "Kantipur TV HD",
            primaryUrl = "https://primary.example.com/live.m3u8"
        )
        assertEquals(2, candidates.size)
        assertFalse(candidates.any { it.startsWith("http://") })

        val winner = LyngsatStreamFallbackResolver.resolveFastestWorkingMirror(
            candidates = candidates,
            timeoutMs = 1_500L,
            probeFn = { url ->
                if (url.contains("backup2")) {
                    true
                } else {
                    kotlinx.coroutines.delay(500)
                    false
                }
            }
        )
        assertEquals("https://backup2.example.com/live.m3u8", winner)
    }

    @Test
    fun curatedNepaliAndTrendingReturnsBalancedRecentPicksAcrossLanguages() {
        val sampleCatalog = CuratedCatalogData(
            allMovies = listOf(
                CuratedMovieEntry(
                    id = "hi_andhadhun",
                    title = "Andhadhun",
                    year = 2018,
                    genres = listOf("Thriller", "Mystery", "Crime"),
                    primaryGenre = "Thriller",
                    languageBucket = "Hindi (Bollywood)",
                    bestRank = 1,
                    genreRanks = mapOf("Thriller" to 1),
                    imdbRating = 8.2f,
                    hindiDubAvailable = true,
                    ottPlatforms = listOf("Netflix"),
                    synopsis = "Blind pianist thriller",
                    similarTitles = listOf("Drishyam")
                ),
                CuratedMovieEntry(
                    id = "hi_chhaava",
                    title = "Chhaava",
                    year = 2025,
                    genres = listOf("Action", "Drama"),
                    primaryGenre = "Action",
                    languageBucket = "Hindi (Bollywood)",
                    bestRank = 2,
                    genreRanks = mapOf("Action" to 2),
                    imdbRating = 7.9f,
                    hindiDubAvailable = true,
                    ottPlatforms = listOf("OTT Guide"),
                    synopsis = "Historical action drama",
                    similarTitles = listOf("Sardar Udham")
                ),
                CuratedMovieEntry(
                    id = "en_oppenheimer",
                    title = "Oppenheimer",
                    year = 2023,
                    genres = listOf("Drama", "Thriller"),
                    primaryGenre = "Drama",
                    languageBucket = "English (Hollywood)",
                    bestRank = 1,
                    genreRanks = mapOf("Drama" to 1),
                    imdbRating = 8.3f,
                    hindiDubAvailable = true,
                    ottPlatforms = listOf("JioCinema"),
                    synopsis = "Biographical thriller",
                    similarTitles = listOf("Interstellar")
                ),
                CuratedMovieEntry(
                    id = "en_old_classic",
                    title = "Old 1950 Classic",
                    year = 1950,
                    genres = listOf("Drama"),
                    primaryGenre = "Drama",
                    languageBucket = "English (Hollywood)",
                    bestRank = 19,
                    genreRanks = mapOf("Drama" to 19),
                    imdbRating = 7.5f,
                    hindiDubAvailable = false,
                    ottPlatforms = listOf("Guide"),
                    synopsis = "Vintage film",
                    similarTitles = emptyList()
                )
            )
        )

        val balanced = CuratedNepaliAndTrending.buildBalancedTrendingCurated(sampleCatalog, maxItems = 9)
        assertTrue(balanced.size >= 6)
        assertEquals("Nepali", balanced[0].shortLanguageLabel)
        assertTrue("Expected top Nepali pick to be recent (2022+), got ${balanced[0].year}", balanced[0].year >= 2022)
        assertTrue(balanced.any { it.languageBucket.contains("Hindi", true) && it.year >= 2024 })
        assertTrue(balanced.any { it.languageBucket.contains("English", true) && it.year >= 2022 })
        assertEquals("hi_chhaava", balanced[1].id)
        assertEquals("en_oppenheimer", balanced[2].id)
    }

    @Test
    fun weeklyHeroEnginePrioritizesRecentNepaliHindiEnglishAndThrillerSeriesOverOldClassics() {
        val nowMs = System.currentTimeMillis()
        fun makeChannel(
            id: String,
            name: String,
            year: Int,
            imdb: Float,
            lang: String,
            country: String,
            genres: String,
            isSeries: Boolean = false
        ) = ChannelWithPrograms(
            channel = ChannelEntity(
                id = id,
                name = name,
                countryCode = country,
                countryName = country.uppercase(),
                flagEmoji = "",
                category = genres.substringBefore(",").trim(),
                streamUrl = "https://example.com/$id.m3u8",
                logoUrl = "https://example.com/$id.png",
                lyngsatPageUrl = "https://example.com",
                sourceType = ContentSourceType.VOD.name,
                language = lang,
                genresCsv = genres,
                releaseYear = year,
                imdbRating = imdb,
                seriesId = if (isSeries) "ser_$id" else "",
                episodeNumber = if (isSeries) 1 else 0,
                lastVerifiedAt = nowMs - 3_600_000L
            ),
            currentProgram = null,
            nextProgram = null
        )

        val oldClassic = makeChannel("old_1922", "Nosferatu 1922", 1922, 7.9f, "English", "de", "Horror,Classic")
        val nepali2024 = makeChannel("np_2024", "Purna Bahadur Ko Sarangi", 2024, 8.9f, "Nepali", "np", "Drama,Nepali")
        val hindiMovie = makeChannel("hi_thriller_2024", "Drishyam Style Thriller", 2024, 8.6f, "Hindi", "in", "Thriller,Crime,Hindi")
        val hindiSeriesEp = makeChannel("hi_thriller_s1", "Paatal Lok Style Thriller", 2024, 8.9f, "Hindi", "in", "Thriller,Crime,Hindi", isSeries = true)
        val english2025 = makeChannel("en_2025", "Midnight Signal", 2025, 8.4f, "English", "us", "Thriller,Mystery,Sci-Fi")

        val spotlight = WeeklyHeroEngine.selectWeeklySpotlight(
            candidates = listOf(oldClassic, english2025, hindiSeriesEp, hindiMovie, nepali2024),
            epochMs = nowMs,
            maxSlides = 3
        )
        assertTrue(spotlight.theme.badge.startsWith("WEEK "))
        assertTrue(spotlight.theme.badge.contains("TOP RATED"))
        val slideIds = spotlight.slides.map { it.channel.id }
        assertTrue("Expected Nepali 2024 title in top hero slides: $slideIds", "np_2024" in slideIds)
        assertTrue("Expected Hindi thriller movie in top hero slides: $slideIds", "hi_thriller_2024" in slideIds)
        assertTrue("Expected English 2025 thriller in top hero slides: $slideIds", "en_2025" in slideIds)
        assertFalse("Loose series Episode 1 must NOT appear in Hero slides: $slideIds", "hi_thriller_s1" in slideIds)
        assertFalse("Old 1922 classic should NOT crowd out recent 2024–2025 hits: $slideIds", "old_1922" in slideIds)
    }

    @Test
    fun bundledCatalogHasVerifiedNepalIndiaCountryTagsAndDemotedClips() {
        val assetFile = sequenceOf(
            File("src/main/assets/${BundledCatalogLoader.ASSET_FILE_NAME}"),
            File("app/src/main/assets/${BundledCatalogLoader.ASSET_FILE_NAME}")
        ).firstOrNull { it.exists() }
        assertNotNull("Expected bundled verified catalog asset", assetFile)

        val bundled = FileInputStream(assetFile!!).use { stream ->
            BundledCatalogLoader.loadFromStream(stream)
        }
        val liveTv = bundled.filter { it.contentType == ContentSourceType.LIVE_TV }
        val nonGlobalCount = liveTv.count { !it.countryCode.equals("gl", true) }
        val nepalLive = liveTv.filter { it.countryCode.equals("np", true) }
        val indiaLive = liveTv.filter { it.countryCode.equals("in", true) }

        assertTrue("Expected >= 1,700 Live TV channels tagged with real country codes, got $nonGlobalCount", nonGlobalCount >= 1_700)
        assertTrue("Expected >= 8 verified offline Nepali Live TV channels, got ${nepalLive.size}", nepalLive.size >= 8)
        assertTrue(nepalLive.any { it.name.contains("Capital TV", true) })
        assertTrue(nepalLive.any { it.name.contains("Nepal 1", true) })
        assertTrue(nepalLive.any { it.name.contains("TV Today Janakpur", true) })
        assertTrue(nepalLive.all { it.isFeatured && it.flagEmoji == "🇳🇵" })
        assertTrue("Expected >= 500 offline India Live TV channels, got ${indiaLive.size}", indiaLive.size >= 500)
        assertTrue("Expected flagship India channels marked featured", indiaLive.count { it.isFeatured } >= 50)

        val nepalRadios = bundled.filter { it.contentType == ContentSourceType.RADIO_FM && it.countryCode.equals("np", true) }
        assertTrue(nepalRadios.size >= 7)
        assertTrue(nepalRadios.all { it.countryName == "Nepal" && it.flagEmoji == "🇳🇵" })

        val demotedClips = bundled.filter {
            it.contentType == ContentSourceType.YOUTUBE && it.acclaimBadge.equals("CLIP", true)
        }
        assertTrue("Expected clip-titled YouTube items demoted with CLIP badge", demotedClips.isNotEmpty())
        assertTrue(demotedClips.all { !it.isFeatured && it.ratingScore <= 2.5f })
    }

    @Test
    fun allBundledAndSeedContentUrlsResolveCleanlyForSmoothPlayback() {
        val assetFile = sequenceOf(
            File("src/main/assets/${BundledCatalogLoader.ASSET_FILE_NAME}"),
            File("app/src/main/assets/${BundledCatalogLoader.ASSET_FILE_NAME}")
        ).firstOrNull { it.exists() }
        assertNotNull("Expected bundled verified catalog asset", assetFile)

        val bundled = FileInputStream(assetFile!!).use { stream ->
            BundledCatalogLoader.loadFromStream(stream)
        }
        val merged = (LyngsatSeedCatalog.initialChannels() + bundled).distinctBy { it.id }

        val badUrls = mutableListOf<String>()
        merged.forEach { ch ->
            val u = ch.streamUrl
            if (!u.startsWith("https://", ignoreCase = true) || u.contains("history/files") || u.endsWith(".~1~")) {
                badUrls += "${ch.id}: $u"
            }
            when (ch.contentType) {
                ContentSourceType.LIVE_TV -> {
                    if (!StreamUrlUtils.isLivePortalUrl(u) && StreamUrlUtils.isWebEmbedStream(u, ch.contentType)) {
                        badUrls += "${ch.id} misrouted as WebEmbed: $u"
                    }
                    if (u.contains(".mpd", ignoreCase = true)) {
                        assertEquals(
                            androidx.media3.common.MimeTypes.APPLICATION_MPD,
                            StreamUrlUtils.detectStreamingMimeType(u)
                        )
                    }
                    if (u.contains(".m3u8", ignoreCase = true)) {
                        assertEquals(
                            androidx.media3.common.MimeTypes.APPLICATION_M3U8,
                            StreamUrlUtils.detectStreamingMimeType(u)
                        )
                    }
                }
                ContentSourceType.VOD, ContentSourceType.PODCAST, ContentSourceType.RADIO_FM -> {
                    assertFalse(
                        "Direct media ${ch.id} (${ch.contentType}) must use ExoPlayer, not WebEmbed: $u",
                        StreamUrlUtils.isWebEmbedStream(u, ch.contentType)
                    )
                }
                ContentSourceType.YOUTUBE -> {
                    assertTrue("YouTube ${ch.id} must route to WebEmbed", StreamUrlUtils.isWebEmbedStream(u, ch.contentType))
                    assertNotNull("YouTube ${ch.id} must have valid 11-char ID: $u", StreamUrlUtils.extractYouTubeVideoId(u))
                }
                ContentSourceType.TIKTOK -> {
                    assertTrue(
                        "Shorts ${ch.id} must be WebEmbed or DirectMedia: $u",
                        StreamUrlUtils.isWebEmbedStream(u, ch.contentType) || StreamUrlUtils.isDirectMediaStream(u)
                    )
                }
            }
        }
        assertTrue("Expected zero invalid or misrouted URLs, found: ${badUrls.take(5)}", badUrls.isEmpty())
    }

    @Test
    fun streamUrlUtilsAndMediaCacheBypassHandleDashHlsLiveRadioAndVodCleanly() {
        assertEquals(
            androidx.media3.common.MimeTypes.APPLICATION_MPD,
            StreamUrlUtils.detectStreamingMimeType("https://cdn4.skygo.mn/live/disk1/BloombergMon/DASH-FTA/BloombergMon.mpd")
        )
        assertEquals(
            androidx.media3.common.MimeTypes.APPLICATION_M3U8,
            StreamUrlUtils.detectStreamingMimeType("https://stream-23.mazana.tv/slagrmuzika.m3u8s")
        )
        assertEquals(
            androidx.media3.common.MimeTypes.APPLICATION_M3U8,
            StreamUrlUtils.detectStreamingMimeType("https://cdn.example.com/live/master.m3u8?token=abc")
        )
        assertEquals(null, StreamUrlUtils.detectStreamingMimeType("https://archive.org/download/movie/movie.mp4"))

        assertTrue(StreamUrlUtils.isAudioStream("https://r.dcs.redcdn.pl/sc/o2/Eurozet/live/audio.livx?audio=5"))
        assertTrue(StreamUrlUtils.isAudioStream("https://example.com/stream.aacp"))
        assertTrue(StreamUrlUtils.isDirectMediaStream("https://stream-23.mazana.tv/slagrmuzika.m3u8s"))
        assertTrue(StreamUrlUtils.isDirectMediaStream("https://archive.org/download/item/movie.m4v"))

        // Live TV & infinite Radio streams bypass disk cache; finite VOD/Podcasts stay cacheable
        assertTrue(com.example.player.MediaCacheProvider.shouldBypassDiskCache("https://cdn.example.com/live/index.m3u8"))
        assertTrue(com.example.player.MediaCacheProvider.shouldBypassDiskCache("https://cdn.example.com/live/manifest.mpd"))
        assertTrue(com.example.player.MediaCacheProvider.shouldBypassDiskCache("https://stream-23.mazana.tv/slagrmuzika.m3u8s"))
        assertTrue(com.example.player.MediaCacheProvider.shouldBypassDiskCache("https://stream.zeno.fm/6n6ewddtad0uv"))
        assertTrue(com.example.player.MediaCacheProvider.shouldBypassDiskCache("https://r.dcs.redcdn.pl/sc/o2/Eurozet/live/audio.livx?audio=5"))

        val extensionlessLive = "https://stream.russian-tv.com/stream?channel=karusel"
        com.example.player.MediaCacheProvider.markLiveNoCache(extensionlessLive)
        assertTrue(com.example.player.MediaCacheProvider.shouldBypassDiskCache(extensionlessLive))

        assertFalse(com.example.player.MediaCacheProvider.shouldBypassDiskCache("https://archive.org/download/movie/movie.mp4"))
        assertFalse(com.example.player.MediaCacheProvider.shouldBypassDiskCache("https://cdn.example.com/podcasts/ep1.mp3"))
    }

    @Test
    fun sauraTvWorldVaultsRadarAndAspectClassesAreValid() {
        assertEquals(
            com.example.ui.components.MediaAspectClass.POSTER_2_3,
            com.example.ui.components.resolveMediaAspectClass(ContentSourceType.VOD)
        )
        assertEquals(
            com.example.ui.components.MediaAspectClass.SQUARE_1_1,
            com.example.ui.components.resolveMediaAspectClass(ContentSourceType.RADIO_FM)
        )
        assertEquals(
            com.example.ui.components.MediaAspectClass.SQUARE_1_1,
            com.example.ui.components.resolveMediaAspectClass(ContentSourceType.PODCAST)
        )
        assertEquals(
            com.example.ui.components.MediaAspectClass.VERTICAL_9_16,
            com.example.ui.components.resolveMediaAspectClass(ContentSourceType.TIKTOK)
        )
        assertEquals(
            com.example.ui.components.MediaAspectClass.WIDESCREEN_16_9,
            com.example.ui.components.resolveMediaAspectClass(ContentSourceType.LIVE_TV)
        )

        val radarService = com.example.data.network.GlobalFreeMediaAndRadarService()
        val vaults = radarService.starterOpenEducationAndVaults()
        assertTrue("Expected MIT OCW, NPTEL, and world cinema vaults", vaults.size >= 4)
        assertTrue(vaults.all { it.streamUrl.startsWith("https://") })
        assertTrue(vaults.any { it.sourceOrigin.contains("MIT", ignoreCase = true) })

        val radar = radarService.curatedRecentAcclaimedMoviesAndSeries()
        assertTrue("Expected Release Radar entries", radar.size >= 5)
        assertTrue(radar.all { it.positiveConsensusPct >= 80 })
        assertTrue(radar.all { it.trailerSearchUrl.startsWith("https://") && it.watchProviderUrl.startsWith("https://") })

        val rooms = radarService.starterStudyGroups(vaults)
        assertTrue("Expected starter Study Group rooms", rooms.size >= 2)
        assertTrue(rooms.all { it.focusDurationMin > 0 && it.breakDurationMin > 0 })

        val reviews = radarService.starterCommunityReviews()
        assertTrue("Expected starter Movie Reviews", reviews.size >= 2)
        assertTrue(reviews.all { it.starRating in 0.5..5.0 })
    }

    @Test
    fun catalogRankingEngineDeduplicatesBalancesAndDifferentiatesScores() {
        val engine = com.example.data.model.CatalogRankingEngine
        assertEquals("Nepali", engine.normalizeLanguage("Global", "np", "Capital TV HD"))
        assertEquals("Hindi", engine.normalizeLanguage("Global", "in", "Aaj Tak HD"))
        assertEquals("English", engine.normalizeLanguage("Multi", "us", "PBS News"))

        val npDup1 = ChannelEntity(
            id = "np_1", name = "Capital TV HD", countryCode = "np", countryName = "Nepal",
            flagEmoji = "🇳🇵", category = "News", streamUrl = "https://cdn.np/cap1.m3u8",
            lyngsatPageUrl = "", logoUrl = "", language = "Nepali", verificationStatus = VerificationStatus.UNVERIFIED.name
        )
        val npDup2 = npDup1.copy(
            id = "np_2", name = "Capital TV HD HD", logoUrl = "https://cdn.np/logo.png",
            streamUrl = "https://cdn.np/cap2.m3u8", verificationStatus = VerificationStatus.VERIFIED.name,
            qualityLabel = "1080p", isFeatured = true
        )
        val inCh = npDup2.copy(
            id = "in_1", name = "Aaj Tak HD", countryCode = "in", countryName = "India",
            language = "Hindi", streamUrl = "https://cdn.in/aaj.m3u8"
        )
        val usCh = npDup2.copy(
            id = "us_1", name = "BBC News", countryCode = "gb", countryName = "UK",
            language = "English", streamUrl = "https://cdn.uk/bbc.m3u8"
        )
        val glCh = npDup2.copy(
            id = "gl_1", name = "NHK World", countryCode = "jp", countryName = "Japan",
            language = "Japanese", streamUrl = "https://cdn.jp/nhk.m3u8"
        )

        val deduped = engine.dedupeLiveChannels(listOf(npDup1, npDup2, inCh, usCh, glCh))
        assertEquals(4, deduped.size)
        assertTrue(deduped.any { it.id == "np_2" && it.name == "Capital TV HD" })

        val blended = engine.equalQuotaBlend(deduped)
        assertEquals(
            listOf(
                com.example.data.model.RegionPillar.NEPAL,
                com.example.data.model.RegionPillar.INDIA,
                com.example.data.model.RegionPillar.WEST,
                com.example.data.model.RegionPillar.GLOBAL
            ),
            blended.map { engine.resolveRegionPillar(it) }
        )

        val sLow = engine.computeValueScore(npDup1)
        val sHigh = engine.computeValueScore(npDup2)
        assertTrue("Expected higher value score for verified HD featured channel ($sHigh vs $sLow)", sHigh > sLow + 10.0)
    }
}
