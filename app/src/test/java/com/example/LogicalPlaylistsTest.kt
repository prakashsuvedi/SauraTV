package com.example

import com.example.data.model.ChannelEntity
import com.example.data.model.ChannelWithPrograms
import com.example.data.model.DiscoveryHelpers
import com.example.data.network.CuratedPlaylistsCatalog
import com.example.data.repository.ChannelRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LogicalPlaylistsTest {

    @Test
    fun devotionalEpicsAreGroupedSequentiallyBySeasonAndEpisode() {
        val wrapped = CuratedPlaylistsCatalog.allEpisodes().map {
            ChannelWithPrograms(it, null, null)
        }
        val groups = ChannelRepository.groupIntoSeries(wrapped)

        val ramayan = groups.firstOrNull { it.seriesId == "series_ramayan_tilak" }
        assertNotNull("Expected Ramayan series", ramayan)
        assertEquals(CuratedPlaylistsCatalog.KIND_DEVOTIONAL_EPIC, ramayan!!.seriesKind)
        assertEquals(listOf(1, 2), ramayan.seasons)
        val s1Eps = ramayan.episodes.filter { it.channel.seasonNumber == 1 }.map { it.channel.episodeNumber }
        assertEquals((1..11).toList(), s1Eps)

        val mahabharat = groups.firstOrNull { it.seriesId == "series_mahabharat_brchopra" }
        assertNotNull("Expected Mahabharat series", mahabharat)
        assertEquals(12, mahabharat!!.episodes.size)

        val krishna = groups.firstOrNull { it.seriesId == "series_shri_krishna_tilak" }
        assertNotNull("Expected Shri Krishna series", krishna)
        assertEquals((1..10).toList(), krishna!!.episodes.map { it.channel.episodeNumber })
    }

    @Test
    fun crimeAnthologiesAreGroupedYearWiseWithNewestYearFirst() {
        val wrapped = CuratedPlaylistsCatalog.allEpisodes().map {
            ChannelWithPrograms(it, null, null)
        }
        val groups = ChannelRepository.groupIntoSeries(wrapped)

        val crimePatrol = groups.firstOrNull { it.seriesId == "series_crime_patrol" }
        assertNotNull("Expected Crime Patrol series", crimePatrol)
        assertEquals(CuratedPlaylistsCatalog.KIND_CRIME_ANTHOLOGY, crimePatrol!!.seriesKind)
        assertEquals(listOf(2027, 2026, 2023), crimePatrol.seasons)
        assertTrue(crimePatrol.seasonDisplayLabel(2023).contains("2023"))

        val savdhaan = groups.firstOrNull { it.seriesId == "series_savdhaan_india" }
        assertNotNull("Expected Savdhaan India series", savdhaan)
        assertEquals(listOf(2026, 2025, 2024), savdhaan!!.seasons)
    }

    @Test
    fun unsafeEntriesAreFilteredAndHistoryAndDocumentariesClassifyCorrectly() {
        val banned = ChannelEntity(
            id = "ia_CHILD",
            name = "The Child Molester (1964)",
            countryCode = "us",
            countryName = "US",
            flagEmoji = "",
            category = "Classic Cinema",
            streamUrl = "https://example.com",
            lyngsatPageUrl = "https://example.com",
            logoUrl = "",
            language = "English",
            maturityRating = "PG",
            isFeatured = false,
            verificationStatus = "VERIFIED",
            sourceOrigin = "Archive",
            sourceType = "VOD",
            durationLabel = "Feature Film",
            creatorHandle = "Archive",
            description = "",
            qualityLabel = "HD",
            ratingScore = 3.0f,
            releaseYear = 1964,
            genresCsv = "Classic",
            hasCaptions = false,
            probeSummary = ""
        )
        assertTrue(DiscoveryHelpers.isUnsafeOrBanned(banned))
        assertFalse(DiscoveryHelpers.isHistoryMovie(banned))

        val historyFilm = banned.copy(
            id = "arc_We_Dive_at_Dawn_1943",
            name = "We Dive at Dawn",
            releaseYear = 1943,
            durationLabel = "1h 32m",
            genresCsv = "War,History,Classic"
        )
        assertTrue(DiscoveryHelpers.isHistoryMovie(historyFilm))

        val spaceDoc = banned.copy(
            id = "ytrss_nasa_1",
            name = "James Webb Space Telescope Galaxies",
            category = "Documentary",
            sourceOrigin = "NASA Official",
            genresCsv = "Science,Space,Documentary"
        )
        assertEquals("Space & Astronomy", DiscoveryHelpers.documentaryPillarLabel(spaceDoc))
    }

    @Test
    fun comedyHorrorKidsEarlyCinemaDocsTracksAndShortFilmsArePresent() {
        val all = CuratedPlaylistsCatalog.allEpisodes()
        val wrapped = all.map { ChannelWithPrograms(it, null, null) }
        val groups = ChannelRepository.groupIntoSeries(wrapped)

        assertEquals(CuratedPlaylistsCatalog.KIND_CLASSIC_COMEDY, groups.first { it.seriesId == "series_tmkoc" }.seriesKind)
        assertEquals(CuratedPlaylistsCatalog.KIND_HORROR_ANTHOLOGY, groups.first { it.seriesId == "series_zee_horror_show" }.seriesKind)
        assertEquals(CuratedPlaylistsCatalog.KIND_HORROR_ANTHOLOGY, groups.first { it.seriesId == "series_aahat" }.seriesKind)
        assertEquals(CuratedPlaylistsCatalog.KIND_KIDS_SERIES, groups.first { it.seriesId == "series_moomin_90s" }.seriesKind)
        assertEquals(CuratedPlaylistsCatalog.KIND_KIDS_SERIES, groups.first { it.seriesId == "series_tom_and_jerry" }.seriesKind)
        assertEquals(CuratedPlaylistsCatalog.KIND_KIDS_SERIES, groups.first { it.seriesId == "series_ben_10" }.seriesKind)
        assertEquals(CuratedPlaylistsCatalog.KIND_EARLY_CINEMA_DOC, groups.first { it.seriesId == "doc_first_movies" }.seriesKind)
        assertEquals(CuratedPlaylistsCatalog.KIND_DOCUMENTARY_SERIES, groups.first { it.seriesId == "doc_ancient_civilizations" }.seriesKind)
        assertEquals(CuratedPlaylistsCatalog.KIND_DOCUMENTARY_SERIES, groups.first { it.seriesId == "doc_inventions_science" }.seriesKind)
        assertTrue(groups.first { it.seriesId == "series_aahat" }.episodes.size >= 8)
        assertTrue(groups.first { it.seriesId == "series_zee_horror_show" }.episodes.size >= 9)
        assertTrue(groups.first { it.seriesId == "series_tmkoc" }.episodes.size >= 8)
        assertTrue(groups.first { it.seriesId == "series_ben_10" }.episodes.size >= 7)
        assertTrue(groups.first { it.seriesId == "series_moomin_90s" }.episodes.size >= 8)
        assertTrue(groups.first { it.seriesId == "series_tom_and_jerry" }.episodes.size >= 8)
        assertTrue(groups.first { it.seriesId == "doc_first_movies" }.episodes.size >= 6)
        assertTrue(groups.first { it.seriesId == "doc_ancient_civilizations" }.episodes.size >= 8)
        assertTrue(groups.first { it.seriesId == "doc_inventions_science" }.episodes.size >= 8)
        assertTrue(groups.first { it.seriesId == "track_ai_ml" }.episodes.size >= 7)
        assertTrue(groups.first { it.seriesId == "track_networking_cyber" }.episodes.size >= 6)
        assertTrue(groups.first { it.seriesId == "track_python_datascience" }.episodes.size >= 9)
        assertTrue(groups.first { it.seriesId == "track_digital_marketing" }.episodes.size >= 6)
        assertTrue(all.count { it.id.startsWith("short_") } >= 16)
        assertEquals("News", CuratedPlaylistsCatalog.resolveLiveTvLogicalCategory("Breaking News"))
        assertEquals("Songs & Music", CuratedPlaylistsCatalog.resolveLiveTvLogicalCategory("Music"))
        assertEquals("Infotainment", CuratedPlaylistsCatalog.resolveLiveTvLogicalCategory("Documentary"))
    }
}
