package com.example.data.repository

import com.example.data.local.ChannelDao
import com.example.data.local.EpgDao
import com.example.data.local.LibraryDao
import com.example.data.local.UserPreferencesRepository
import com.example.data.model.ChannelEntity
import com.example.data.model.ChannelWithPrograms
import com.example.data.model.CountryInfo
import com.example.data.model.EpgProgramEntity
import com.example.data.model.SeriesGroup
import com.example.data.model.UserRatingEntity
import com.example.data.model.VerificationStatus
import com.example.data.model.WatchHistoryEntity
import com.example.data.model.WatchlistEntity
import com.example.data.network.LyngsatSeedCatalog
import com.example.data.network.LyngsatStreamFallbackResolver
import com.example.data.network.LyngsatSyncService
import com.example.data.network.XmltvGuideService
import com.example.data.network.XmltvSyncReport
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapLatest

data class SyncProgressSummary(
    val countryName: String,
    val totalDiscovered: Int,
    val verifiedStreams: Int
)

class ChannelRepository(
    private val channelDao: ChannelDao,
    private val epgDao: EpgDao,
    private val libraryDao: LibraryDao,
    private val syncService: LyngsatSyncService,
    private val preferencesRepository: UserPreferencesRepository,
    private val xmltvGuideService: XmltvGuideService = XmltvGuideService()
) {
    val countries: List<CountryInfo> = LyngsatSeedCatalog.supportedCountries

    @OptIn(ExperimentalCoroutinesApi::class)
    val channelsWithProgramsFlow: Flow<List<ChannelWithPrograms>> =
        combine(
            channelDao.observeChannelTableSignal().mapLatest {
                channelDao.getAllChannelsPaged()
            },
            epgDao.observeAllPrograms()
        ) { channels, programs ->
            val now = System.currentTimeMillis()
            val programsByChannel = programs.groupBy { it.channelId }
            channels.map { channel ->
                val chPrograms = programsByChannel[channel.id].orEmpty()
                val current = chPrograms.firstOrNull { now in it.startTimeMillis..it.endTimeMillis }
                    ?: chPrograms.firstOrNull()
                val next = current?.let { cur ->
                    chPrograms.firstOrNull { it.startTimeMillis >= cur.endTimeMillis }
                }
                ChannelWithPrograms(
                    channel = channel,
                    currentProgram = current,
                    nextProgram = next
                )
            }
        }

    val allProgramsFlow: Flow<List<EpgProgramEntity>> = epgDao.observeAllPrograms()
    val watchHistoryFlow: Flow<List<WatchHistoryEntity>> = libraryDao.observeWatchHistory()
    val watchlistsFlow: Flow<List<WatchlistEntity>> = libraryDao.observeWatchlists()
    val userRatingsFlow: Flow<List<UserRatingEntity>> = libraryDao.observeUserRatings()

    suspend fun channelCount(): Int = channelDao.countChannels()

    suspend fun ensureSeededAndFresh(
        isNetworkAvailable: Boolean = true,
        extraBundledCatalog: List<ChannelEntity> = emptyList()
    ) {
        val coreSeed = LyngsatSeedCatalog.initialChannels()
        val coreSeedIds = coreSeed.mapTo(HashSet()) { it.id }
        val seed = (coreSeed + extraBundledCatalog).distinctBy { it.id }
        val existingById = channelDao.getAllChannelsPaged().associateBy { it.id }

        // Remove known decommissioned / 403 / 404 legacy URLs from prior installs
        val deadSubstrings = listOf(
            "commondatastorage.googleapis.com",
            "bitgravity.com",
            "akamaihd.net",
            "d3eyhgoylams0m.cloudfront.net",
            "delivery.skycdp.com",
            "nhkwlive-ojp.akamaized.net",
            "content.uplynk.com/channel/3324",
            "d2n0069hmnqmmx.cloudfront.net",
            "abc-iview-mediapackagestreams-2.akamaized.net",
            "rtvelivestream.akamaized.net",
            "dwamdstream106.akamaized.net",
            "Charade_1963_512kb.mp4",
            "his_girl_friday_512kb.mp4",
            "DOA_1949_512kb.mp4",
            "night_of_the_living_dead_512kb.mp4",
            "lu_BJKBTGgo",
            "9Auq9mYxFEE",
            "fXv3qGni0UI",
            "68025Z1u518",
            "aEjfHV0YbII",
            "ktvhdsg.ekantipur.com",
            "fueltv-fueltv-2-gb.samsung.wurl.com",
            "ntv1.akamaized.net"
        )
        val obsoleteSeedIds = setOf(
            "in_dd_news", "in_dd_india", "in_dd_gyan_darshan",
            "us_abc_news", "gb_sky_news", "fr_euronews_en",
            "de_dw_de", "au_abc_news", "es_rtve_24h",
            "yt_dw_news", "yt_sky_news", "vod_rally_heritage",
            "arc_charade_1963", "arc_doa_1949", "arc_night_living_dead",
            "vod_tears_of_steel", "arc_his_girl_friday",
            "tt_neon_burnout", "tt_skyline_escape", "tt_studio_beats",
            "tt_kinetic_joy", "tt_apex_speed",
            "vod_killers_from_space", "vod_teenagers_outer_space",
            "vod_cosmos_war_planets", "vod_three_stooges",
            "vod_popeye_president", "vod_fast_furious_1954",
            "tt_popeye_classic",
            "yt_kota_s1e2", "yt_kota_s1e3", "yt_malgudi_ep1"
        )

        val bundledSeedIds = if (extraBundledCatalog.isNotEmpty()) {
            seed.mapTo(HashSet()) { it.id }
        } else {
            emptySet()
        }
        val deleteIds = mutableListOf<String>()
        val backupUpdates = mutableListOf<ChannelEntity>()
        existingById.values.forEach { ch ->
            val hasDeadPrimary = ch.id in obsoleteSeedIds ||
                deadSubstrings.any { sub -> ch.streamUrl.contains(sub, ignoreCase = true) } ||
                (bundledSeedIds.isNotEmpty() &&
                    ch.id !in bundledSeedIds &&
                    ch.contentType == com.example.data.model.ContentSourceType.LIVE_TV &&
                    !ch.isCloudManaged &&
                    (ch.sourceOrigin.equals("VYORA_VERIFIED", ignoreCase = true) ||
                        ch.sourceOrigin.equals("IPTV_ORG_VERIFIED", ignoreCase = true)))
            val hasDeadBackup = ch.backupStreamUrl?.let { backup ->
                deadSubstrings.any { sub -> backup.contains(sub, ignoreCase = true) }
            } == true

            if (hasDeadPrimary) {
                deleteIds += ch.id
            } else if (hasDeadBackup) {
                backupUpdates += ch.copy(backupStreamUrl = null)
            }
        }

        // Insert missing seeds + bundled verified catalog and refresh curated core metadata while preserving favorites & parental locks
        val toUpsert = seed.mapNotNull { fresh ->
            val prev = existingById[fresh.id]
            when {
                prev == null -> fresh
                fresh.id in coreSeedIds && (
                    prev.streamUrl != fresh.streamUrl ||
                        (!prev.isPublished && prev.sourceOrigin == fresh.sourceOrigin) ||
                        prev.name != fresh.name ||
                        prev.description != fresh.description ||
                        prev.category != fresh.category ||
                        prev.logoUrl != fresh.logoUrl ||
                        prev.ratingScore != fresh.ratingScore ||
                        prev.reviewCount != fresh.reviewCount ||
                        prev.releaseYear != fresh.releaseYear ||
                        prev.genresCsv != fresh.genresCsv ||
                        prev.seriesId != fresh.seriesId ||
                        prev.seriesTitle != fresh.seriesTitle ||
                        prev.seasonNumber != fresh.seasonNumber ||
                        prev.episodeNumber != fresh.episodeNumber ||
                        prev.xmltvChannelId != fresh.xmltvChannelId ||
                        prev.imdbRating != fresh.imdbRating ||
                        prev.rottenTomatoesScore != fresh.rottenTomatoesScore ||
                        prev.acclaimBadge != fresh.acclaimBadge ||
                        prev.curatedRank != fresh.curatedRank ||
                        prev.isFeatured != fresh.isFeatured
                    ) -> fresh.copy(
                    isFavorite = prev.isFavorite,
                    isLockedByParent = prev.isLockedByParent
                )
                prev.countryCode != fresh.countryCode ||
                    prev.countryName != fresh.countryName ||
                    prev.flagEmoji != fresh.flagEmoji ||
                    prev.language != fresh.language ||
                    prev.isFeatured != fresh.isFeatured ||
                    prev.acclaimBadge != fresh.acclaimBadge ||
                    prev.sourceOrigin != fresh.sourceOrigin ||
                    prev.ratingScore != fresh.ratingScore -> prev.copy(
                    countryCode = fresh.countryCode,
                    countryName = fresh.countryName,
                    flagEmoji = fresh.flagEmoji,
                    language = fresh.language,
                    audioLanguages = fresh.audioLanguages,
                    genresCsv = fresh.genresCsv,
                    isFeatured = fresh.isFeatured,
                    acclaimBadge = fresh.acclaimBadge,
                    sourceOrigin = fresh.sourceOrigin,
                    ratingScore = fresh.ratingScore
                )
                else -> null
            }
        }
        if (deleteIds.isNotEmpty() || backupUpdates.isNotEmpty() || toUpsert.isNotEmpty()) {
            channelDao.applySeedSyncBatch(
                deleteIds = deleteIds,
                backupUpdates = backupUpdates,
                toUpsert = toUpsert
            )
        }

        val now = System.currentTimeMillis()
        val liveChannelsForEpg = channelDao.getAllChannelsPaged()
            .filter { it.contentType == com.example.data.model.ContentSourceType.LIVE_TV }
            .sortedByDescending { it.isFeatured }
            .take(250)
        val activeChannelIds = epgDao.observeAllPrograms().first()
            .filter { now in it.startTimeMillis..it.endTimeMillis }
            .mapTo(HashSet()) { it.channelId }
        val channelsNeedingEpg = if (epgDao.countActivePrograms(now) < 5) {
            liveChannelsForEpg
        } else {
            liveChannelsForEpg.filter { it.id !in activeChannelIds }
        }
        if (channelsNeedingEpg.isNotEmpty()) {
            epgDao.deleteExpiredPrograms(now - 2 * 60 * 60 * 1000L)
            epgDao.upsertPrograms(LyngsatSeedCatalog.generateRollingEpgForChannels(channelsNeedingEpg, now))
        }

        if (!isNetworkAvailable) return

        val prefs = preferencesRepository.preferencesFlow.first()
        val hasUnverified = channelDao.getAllChannelsPaged().any {
            it.verificationStatus == VerificationStatus.UNVERIFIED.name && it.id in coreSeedIds
        }
        if (hasUnverified) {
            verifyAllExistingChannels()
        } else if (prefs.lastSyncTimestamp == 0L) {
            preferencesRepository.setLastSyncTimestamp(now)
        }

        val xmltvIntervalMs = 6L * 60L * 60L * 1000L
        if (now - prefs.lastXmltvSyncTimestamp >= xmltvIntervalMs) {
            refreshXmltvGuide(force = false)
        }
    }

    suspend fun refreshXmltvGuide(force: Boolean = true): XmltvSyncReport {
        val now = System.currentTimeMillis()
        val prefs = preferencesRepository.preferencesFlow.first()
        if (!force && now - prefs.lastXmltvSyncTimestamp < 6L * 60L * 60L * 1000L) {
            return XmltvSyncReport(emptyList(), emptySet(), 0)
        }
        val channels = channelDao.getAllChannelsPaged()
        val report = xmltvGuideService.fetchProgramsForChannels(channels, now)
        if (report.programs.isNotEmpty()) {
            epgDao.deleteExpiredPrograms(now - 2 * 60 * 60 * 1000L)
            report.matchedChannelIds.chunked(40).forEach { batchIds ->
                epgDao.deleteProgramsForChannels(batchIds)
            }
            epgDao.upsertPrograms(report.programs)
        }
        if (report.feedsFetched > 0) {
            preferencesRepository.setLastXmltvSyncTimestamp(now)
        }
        return report
    }

    suspend fun findFreshStreamForChannel(channel: ChannelEntity): ChannelEntity? {
        // Tier 1: Ultra-fast parallel race over backupStreamUrl + cached in-memory mirrors (<2.6s)
        val cachedMirrors = LyngsatStreamFallbackResolver.candidateMirrorsFor(
            channelName = channel.name,
            primaryUrl = channel.streamUrl,
            backupUrl = channel.backupStreamUrl
        )
        val fastHit = LyngsatStreamFallbackResolver.resolveFastestWorkingMirror(cachedMirrors)
        if (fastHit != null) {
            channelDao.updateStreamUrl(channel.id, fastHit)
            channelDao.updateVerification(
                channel.id,
                VerificationStatus.VERIFIED.name,
                40L,
                System.currentTimeMillis()
            )
            return channel.copy(
                streamUrl = fastHit,
                backupStreamUrl = channel.streamUrl,
                verificationStatus = VerificationStatus.VERIFIED.name,
                latencyMs = 40L
            )
        }

        // Tier 2: Targeted raw M3U mirror lookup (no full-country deep probe stall)
        val rawCandidates = syncService.findCandidateMirrorUrls(channel.name, channel.countryCode)
            .filter { it != channel.streamUrl }
        if (rawCandidates.isNotEmpty()) {
            LyngsatStreamFallbackResolver.registerMirrors(channel.name, rawCandidates)
            val m3uHit = LyngsatStreamFallbackResolver.resolveFastestWorkingMirror(rawCandidates)
            if (m3uHit != null) {
                channelDao.updateStreamUrl(channel.id, m3uHit)
                channelDao.updateVerification(
                    channel.id,
                    VerificationStatus.VERIFIED.name,
                    65L,
                    System.currentTimeMillis()
                )
                return channel.copy(
                    streamUrl = m3uHit,
                    backupStreamUrl = channel.streamUrl,
                    verificationStatus = VerificationStatus.VERIFIED.name,
                    latencyMs = 65L
                )
            }
        }

        // Tier 3: Full LyngSat + IPTV-Org country sync fallback
        val country = countries.firstOrNull {
            it.code.equals(channel.countryCode, ignoreCase = true)
        } ?: return null
        val result = syncService.syncCountryStreams(country)
        if (result.syncedChannels.isEmpty()) return null

        val targetKey = channel.name.lowercase().replace(Regex("[^a-z0-9]"), "")
        val matched = result.syncedChannels.firstOrNull { candidate ->
            val candidateKey = candidate.name.lowercase().replace(Regex("[^a-z0-9]"), "")
            candidate.verificationStatus == VerificationStatus.VERIFIED.name &&
                (candidateKey == targetKey || candidateKey.contains(targetKey) || targetKey.contains(candidateKey))
        } ?: return null

        if (matched.streamUrl != channel.streamUrl) {
            LyngsatStreamFallbackResolver.registerMirror(channel.name, matched.streamUrl)
            channelDao.updateStreamUrl(channel.id, matched.streamUrl)
            channelDao.updateVerification(
                channel.id,
                VerificationStatus.VERIFIED.name,
                matched.latencyMs,
                System.currentTimeMillis()
            )
            return channel.copy(
                streamUrl = matched.streamUrl,
                backupStreamUrl = matched.backupStreamUrl ?: channel.backupStreamUrl,
                verificationStatus = VerificationStatus.VERIFIED.name,
                latencyMs = matched.latencyMs
            )
        }
        return null
    }

    suspend fun markChannelUnreachable(channelId: String) {
        val prev = channelDao.getChannelById(channelId) ?: return
        channelDao.updateVerificationAndProbe(
            channelId = channelId,
            status = VerificationStatus.UNREACHABLE.name,
            latencyMs = 0L,
            verifiedAt = System.currentTimeMillis(),
            qualityLabel = prev.qualityLabel,
            hasCaptions = prev.hasCaptions,
            probeSummary = "Stream offline • Auto-hidden"
        )
        channelDao.setPublished(channelId, false)
    }

    suspend fun verifyAllExistingChannels(): Int {
        val channels = channelDao.getAllChannelsPaged()
        val now = System.currentTimeMillis()
        var verifiedCount = 0
        channels.chunked(8).forEach { chunk ->
            val byId = chunk.associateBy { it.id }
            val results = syncService.verifyChannelsBatchDetailed(chunk)
            results.forEach { (id, report) ->
                val prev = byId[id]
                val isOk = report.status == VerificationStatus.VERIFIED
                // Do not auto-hide curated streams on transient client timeouts (latencyMs == 0L)
                val isHardFailure = !isOk && report.latencyMs > 0L
                val mergedQuality = if (isOk) {
                    report.detectedQuality.ifBlank { prev?.qualityLabel ?: "HD" }
                } else {
                    prev?.qualityLabel ?: "HD"
                }
                val mergedCaptions = (prev?.hasCaptions == true) || report.hasCaptions
                if (isOk || isHardFailure) {
                    channelDao.updateVerificationAndProbe(
                        channelId = id,
                        status = report.status.name,
                        latencyMs = report.latencyMs,
                        verifiedAt = now,
                        qualityLabel = mergedQuality,
                        hasCaptions = mergedCaptions,
                        probeSummary = report.probeSummary.ifBlank { prev?.probeSummary.orEmpty() }
                    )
                    channelDao.setPublished(id, isOk)
                }
                if (isOk || (prev?.isPublished == true && !isHardFailure)) verifiedCount++
            }
        }
        preferencesRepository.setLastSyncTimestamp(now)
        return verifiedCount
    }

    suspend fun syncCountryFromLyngsat(country: CountryInfo): SyncProgressSummary {
        val result = syncService.syncCountryStreams(country)
        val verifiedIncoming = result.syncedChannels.filter {
            it.verificationStatus == VerificationStatus.VERIFIED.name
        }
        if (verifiedIncoming.isNotEmpty()) {
            // Preserve user's favorite and parental lock flags for existing IDs
            val existing = channelDao.getAllChannelsPaged().associateBy { it.id }
            val merged = verifiedIncoming.map { incoming ->
                val prev = existing[incoming.id]
                if (prev != null) {
                    incoming.copy(
                        isFavorite = prev.isFavorite,
                        isLockedByParent = prev.isLockedByParent,
                        isFeatured = prev.isFeatured,
                        backupStreamUrl = incoming.backupStreamUrl ?: prev.backupStreamUrl,
                        isPublished = true
                    )
                } else {
                    incoming.copy(isPublished = true)
                }
            }
            channelDao.upsertChannelsInBatches(merged)
            epgDao.upsertPrograms(LyngsatSeedCatalog.generateRollingEpgForChannels(merged))
        }
        preferencesRepository.setLastSyncTimestamp(System.currentTimeMillis())
        return SyncProgressSummary(
            countryName = country.name,
            totalDiscovered = result.totalChecked,
            verifiedStreams = verifiedIncoming.size
        )
    }

    suspend fun verifySingleChannel(channelId: String): Pair<VerificationStatus, Long> {
        val channel = channelDao.getChannelById(channelId) ?: return VerificationStatus.UNVERIFIED to 0L
        channelDao.updateVerification(channelId, VerificationStatus.CHECKING.name, 0L, System.currentTimeMillis())
        val report = syncService.verifyStreamDeep(channel.streamUrl, channel.contentType)
        val now = System.currentTimeMillis()
        if (report.status == VerificationStatus.UNREACHABLE && !channel.backupStreamUrl.isNullOrBlank()) {
            val backupReport = syncService.verifyStreamDeep(channel.backupStreamUrl, channel.contentType)
            if (backupReport.status == VerificationStatus.VERIFIED) {
                channelDao.updateStreamUrl(channelId, channel.backupStreamUrl)
                channelDao.updateVerificationAndProbe(
                    channelId = channelId,
                    status = backupReport.status.name,
                    latencyMs = backupReport.latencyMs,
                    verifiedAt = now,
                    qualityLabel = backupReport.detectedQuality.ifBlank { channel.qualityLabel },
                    hasCaptions = channel.hasCaptions || backupReport.hasCaptions,
                    probeSummary = backupReport.probeSummary.ifBlank { channel.probeSummary }
                )
                channelDao.setPublished(channelId, true)
                return backupReport.status to backupReport.latencyMs
            }
        }
        val ok = report.status == VerificationStatus.VERIFIED
        channelDao.updateVerificationAndProbe(
            channelId = channelId,
            status = report.status.name,
            latencyMs = report.latencyMs,
            verifiedAt = now,
            qualityLabel = if (ok) report.detectedQuality.ifBlank { channel.qualityLabel } else channel.qualityLabel,
            hasCaptions = channel.hasCaptions || report.hasCaptions,
            probeSummary = report.probeSummary.ifBlank { channel.probeSummary }
        )
        channelDao.setPublished(channelId, ok)
        return report.status to report.latencyMs
    }

    suspend fun toggleFavorite(channelId: String, currentFavorite: Boolean) {
        channelDao.setFavorite(channelId, !currentFavorite)
    }

    suspend fun setChannelParentalLock(channelId: String, locked: Boolean) {
        channelDao.setLockedByParent(channelId, locked)
    }

    suspend fun upsertDiscoveredChannel(channel: ChannelEntity) {
        channelDao.upsertChannel(channel)
        epgDao.upsertPrograms(LyngsatSeedCatalog.generateRollingEpgForChannels(listOf(channel)))
    }

    suspend fun bulkUpsertDiscoveredCatalog(channels: List<ChannelEntity>) {
        if (channels.isEmpty()) return
        val existingById = channelDao.getAllChannelsPaged().associateBy { it.id }
        val merged = channels.map { incoming ->
            val prev = existingById[incoming.id]
            if (prev != null) {
                incoming.copy(
                    isFavorite = prev.isFavorite,
                    isLockedByParent = prev.isLockedByParent,
                    isFeatured = prev.isFeatured || incoming.isFeatured
                )
            } else {
                incoming
            }
        }
        channelDao.upsertChannelsInBatches(merged, batchSize = 250)
    }

    suspend fun queryCatalogPage(
        sourceType: String? = null,
        categoryFilter: String? = null,
        limit: Int = 60,
        offset: Int = 0
    ): List<ChannelEntity> = channelDao.queryCatalogPage(sourceType, categoryFilter, limit, offset)

    suspend fun setChannelPublished(channelId: String, published: Boolean) {
        channelDao.setPublished(channelId, published)
    }

    suspend fun setChannelFeatured(channelId: String, featured: Boolean) {
        channelDao.setFeatured(channelId, featured)
    }

    suspend fun deleteChannelById(channelId: String) {
        channelDao.deleteChannelById(channelId)
    }

    suspend fun quarantineBrokenStream(
        channelId: String,
        reason: String = "Stream URL or preview quarantined by Studio health audit"
    ) {
        val prev = channelDao.getChannelById(channelId) ?: return
        channelDao.upsertChannel(
            prev.copy(
                healthStatus = com.example.data.model.StreamHealthStatus.QUARANTINED.name,
                isPublished = false,
                probeSummary = reason.take(120)
            )
        )
    }

    suspend fun updateEditorialSlotAndConsensus(
        channelId: String,
        slot: com.example.data.model.EditorialSlot,
        positivePct: Int
    ) {
        val prev = channelDao.getChannelById(channelId) ?: return
        channelDao.upsertChannel(
            prev.copy(
                editorialSlot = slot.name,
                isFeatured = slot == com.example.data.model.EditorialSlot.HERO || prev.isFeatured,
                criticPositivePct = positivePct.coerceIn(0, 100)
            )
        )
    }

    suspend fun getChannelById(channelId: String): ChannelEntity? = channelDao.getChannelById(channelId)

    // ---- Watch History, Watchlists & Viewer Ratings ----

    suspend fun saveWatchProgress(entry: WatchHistoryEntity) {
        libraryDao.upsertWatchHistory(entry)
    }

    suspend fun mergeCloudWatchHistory(cloudEntries: List<WatchHistoryEntity>) {
        if (cloudEntries.isEmpty()) return
        val toUpsert = cloudEntries.mapNotNull { cloud ->
            val local = libraryDao.getWatchHistory(cloud.streamId)
            if (local == null || cloud.watchedAtMs > local.watchedAtMs) cloud else null
        }
        if (toUpsert.isNotEmpty()) {
            libraryDao.upsertWatchHistoryList(toUpsert)
        }
    }

    suspend fun deleteWatchHistory(streamId: String) {
        libraryDao.deleteWatchHistory(streamId)
    }

    suspend fun clearAllWatchHistory() {
        libraryDao.clearAllWatchHistory()
    }

    suspend fun upsertWatchlist(watchlist: WatchlistEntity) {
        libraryDao.upsertWatchlist(watchlist)
    }

    suspend fun mergeCloudWatchlists(cloudLists: List<WatchlistEntity>) {
        if (cloudLists.isEmpty()) return
        val toUpsert = cloudLists.mapNotNull { cloud ->
            val local = libraryDao.getWatchlistById(cloud.id)
            if (local == null || cloud.updatedAtMs >= local.updatedAtMs) cloud else null
        }
        if (toUpsert.isNotEmpty()) {
            libraryDao.upsertWatchlists(toUpsert)
        }
    }

    suspend fun deleteWatchlist(watchlistId: String) {
        libraryDao.deleteWatchlist(watchlistId)
    }

    suspend fun upsertUserRating(rating: UserRatingEntity) {
        libraryDao.upsertUserRating(rating)
    }

    suspend fun mergeCloudRatings(cloudRatings: List<UserRatingEntity>) {
        if (cloudRatings.isEmpty()) return
        libraryDao.upsertUserRatings(cloudRatings)
    }

    suspend fun clearUserLocalLibraryData() {
        channelDao.clearAllFavorites()
        libraryDao.clearAllWatchHistory()
        libraryDao.clearAllWatchlists()
        libraryDao.clearAllUserRatings()
    }

    companion object {
        fun groupIntoSeries(channels: List<ChannelWithPrograms>): List<SeriesGroup> {
            return channels
                .filter {
                    it.channel.isSeriesEpisode &&
                        !com.example.data.model.DiscoveryHelpers.isUnsafeOrBanned(it.channel)
                }
                .groupBy { it.channel.seriesId }
                .mapNotNull { (seriesId, rawEpisodes) ->
                    val episodes = rawEpisodes.sortedWith(
                        compareBy<ChannelWithPrograms> { it.channel.seasonNumber }
                            .thenBy { it.channel.episodeNumber }
                            .thenBy { it.channel.name }
                    )
                    val lead = episodes.firstOrNull()?.channel ?: return@mapNotNull null
                    val title = lead.seriesTitle.ifBlank { lead.name }
                    val kind = com.example.data.network.CuratedPlaylistsCatalog.inferSeriesKind(
                        seriesId = seriesId,
                        title = title,
                        category = lead.category
                    )
                    val seasonLabels = com.example.data.network.CuratedPlaylistsCatalog
                        .seasonLabelsBySeries[seriesId].orEmpty()
                    SeriesGroup(
                        seriesId = seriesId,
                        title = title,
                        posterUrl = episodes.firstOrNull { it.channel.logoUrl.isNotBlank() }?.channel?.logoUrl
                            ?: lead.logoUrl,
                        language = lead.language,
                        category = lead.category,
                        genresCsv = lead.genresCsv,
                        ratingScore = episodes.maxOf { it.channel.ratingScore },
                        qualityLabel = lead.qualityLabel,
                        releaseYear = episodes.maxOf { it.channel.releaseYear },
                        description = lead.description,
                        episodes = episodes,
                        imdbRating = episodes.maxOf { it.channel.imdbRating },
                        rottenTomatoesScore = episodes.maxOf { it.channel.rottenTomatoesScore },
                        acclaimBadge = episodes.firstOrNull { it.channel.acclaimBadge.isNotBlank() }?.channel?.acclaimBadge.orEmpty(),
                        curatedRank = episodes.minOf { it.channel.curatedRank },
                        seriesKind = kind,
                        seasonLabels = seasonLabels
                    )
                }
                .sortedWith(
                    compareBy<SeriesGroup> {
                        com.example.data.network.CuratedPlaylistsCatalog.kindSortPriority(it.seriesKind)
                    }
                        .thenBy { it.curatedRank }
                        .thenByDescending { it.imdbRating }
                        .thenByDescending { it.episodes.size }
                        .thenByDescending { it.ratingScore }
                )
        }
    }
}
