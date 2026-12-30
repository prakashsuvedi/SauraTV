package com.example.data.network

import com.example.data.model.ChannelEntity
import com.example.data.model.PodcastEpisode
import com.example.data.model.PodcastShow
import com.example.data.repository.ChannelRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MegaCatalogState(
    val isSyncingMegaCatalog: Boolean = false,
    val syncStageLabel: String = "",
    val liveTvSyncedCount: Int = 0,
    val lyngsatNepaliSyncedCount: Int = 0,
    val lyngsatIndiaSyncedCount: Int = 0,
    val lyngsatEnglishSyncedCount: Int = 0,
    val vodSyncedCount: Int = 0,
    val studioYouTubeSyncedCount: Int = 0,
    val storyYouTubeSyncedCount: Int = 0,
    val radioSyncedCount: Int = 0,
    val podcastShows: List<PodcastShow> = emptyList(),
    val selectedPodcastShow: PodcastShow? = null,
    val selectedPodcastEpisodes: List<PodcastEpisode> = emptyList(),
    val isLoadingPodcastEpisodes: Boolean = false,
    val isSearchingAudio: Boolean = false,
    val lastSyncedAtMs: Long = 0L,
    val statusNotice: String? = null
)

/**
 * Coordinates background, piracy-free mega-catalog ingestion across LyngSat regional Live TV
 * (Nepal, India, UK/US), IPTV-Org JSON API, Internet Archive public-domain VOD & Golden Age
 * Cartoons, verified Official Studio YouTube Atom RSS feeds, Radio Browser live FM stations,
 * and iTunes/RSS Podcasts.
 */
class MegaCatalogCoordinator(
    private val iptvOrgApiService: IptvOrgApiService = IptvOrgApiService(),
    private val studioYouTubeRssService: StudioYouTubeRssService = StudioYouTubeRssService(),
    private val archiveVodDiscoveryService: ArchiveVodDiscoveryService = ArchiveVodDiscoveryService(),
    private val radioBrowserService: RadioBrowserService = RadioBrowserService(),
    private val podcastDiscoveryService: PodcastDiscoveryService = PodcastDiscoveryService(),
    private val lyngsatSyncService: LyngsatSyncService = LyngsatSyncService()
) {
    private val _state = MutableStateFlow(MegaCatalogState())
    val state: StateFlow<MegaCatalogState> = _state.asStateFlow()

    fun syncAllPillarsAsync(
        scope: CoroutineScope,
        repository: ChannelRepository,
        isNetworkAvailable: Boolean,
        force: Boolean = false
    ) {
        if (!isNetworkAvailable) return
        val current = _state.value
        if (current.isSyncingMegaCatalog) return
        val ageMs = System.currentTimeMillis() - current.lastSyncedAtMs
        if (!force && current.lastSyncedAtMs > 0L && ageMs < 30 * 60 * 1000L) return

        scope.launch(Dispatchers.IO) {
            _state.update {
                it.copy(
                    isSyncingMegaCatalog = true,
                    syncStageLabel = "Syncing 10,000+ Live TV, VOD, Cartoons, Radio & Podcasts...",
                    statusNotice = null
                )
            }
            try {
                coroutineScope {
                    val studioJob = async {
                        runCatching { studioYouTubeRssService.fetchAllStudioFeeds() }
                            .getOrDefault(emptyList())
                            .also { items ->
                                if (items.isNotEmpty()) {
                                    repository.bulkUpsertDiscoveredCatalog(items)
                                    _state.update { it.copy(studioYouTubeSyncedCount = items.size) }
                                }
                            }
                    }

                    val radioJob = async {
                        runCatching { radioBrowserService.fetchStarterAndRegionalStations(limitPerRegion = 350).stations }
                            .getOrDefault(emptyList())
                            .also { stations ->
                                if (stations.isNotEmpty()) {
                                    repository.bulkUpsertDiscoveredCatalog(stations)
                                    _state.update { it.copy(radioSyncedCount = stations.size) }
                                }
                            }
                    }

                    val podcastJob = async {
                        runCatching { podcastDiscoveryService.fetchFeaturedPodcastShows() }
                            .getOrDefault(emptyList())
                            .also { shows ->
                                if (shows.isNotEmpty()) {
                                    _state.update { it.copy(podcastShows = shows) }
                                    val leadShow = shows.first()
                                    val preloaded = shows.take(12).mapNotNull { show ->
                                        val eps = runCatching {
                                            podcastDiscoveryService.fetchEpisodesForShow(show, maxEpisodes = 25)
                                        }.getOrDefault(emptyList())
                                        if (eps.isNotEmpty()) show to eps else null
                                    }
                                    val allEntities = preloaded.flatMap { pair -> pair.second.map { it.toChannelEntity() } }
                                    if (allEntities.isNotEmpty()) {
                                        repository.bulkUpsertDiscoveredCatalog(allEntities)
                                    }
                                    val leadEps = preloaded.firstOrNull { it.first.id == leadShow.id }?.second
                                        ?: preloaded.firstOrNull()?.second.orEmpty()
                                    if (leadEps.isNotEmpty()) {
                                        _state.update {
                                            it.copy(
                                                selectedPodcastShow = preloaded.first().first,
                                                selectedPodcastEpisodes = leadEps
                                            )
                                        }
                                    }
                                }
                            }
                    }

                    val archiveJob = async {
                        runCatching {
                            archiveVodDiscoveryService.discoverAcrossGenres(
                                listOf(
                                    "Mystery", "Thriller", "Crime", "Sci-Fi", "Horror",
                                    "Romance", "Drama", "Comedy", "Animated", "Infotainment",
                                    "Documentary", "Movies"
                                )
                            )
                        }.getOrDefault(emptyList()).also { vodItems ->
                            if (vodItems.isNotEmpty()) {
                                repository.bulkUpsertDiscoveredCatalog(vodItems)
                                _state.update { it.copy(vodSyncedCount = vodItems.size) }
                            }
                        }
                    }

                    val iptvJob = async {
                        runCatching { iptvOrgApiService.fetchLiveTvMegaCatalog(maxChannels = 7500) }
                            .getOrNull()
                            ?.channels
                            .orEmpty()
                            .also { tvChannels ->
                                if (tvChannels.isNotEmpty()) {
                                    repository.bulkUpsertDiscoveredCatalog(tvChannels)
                                    _state.update { it.copy(liveTvSyncedCount = tvChannels.size) }
                                }
                            }
                    }

                    val storyJob = async {
                        runCatching {
                            studioYouTubeRssService.verifiedStorySources.flatMap { src ->
                                runCatching { studioYouTubeRssService.fetchStudioFeed(src) }.getOrDefault(emptyList())
                            }
                        }.getOrDefault(emptyList()).also { storyItems ->
                            if (storyItems.isNotEmpty()) {
                                repository.bulkUpsertDiscoveredCatalog(storyItems)
                                _state.update { it.copy(storyYouTubeSyncedCount = storyItems.size) }
                            }
                        }
                    }

                    val lyngsatJob = async {
                        runCatching { lyngsatSyncService.crawlVerifiedNepaliHindiEnglish() }
                            .getOrDefault(emptyMap())
                            .also { byCountry ->
                                val allVerified = byCountry.values.flatMap { it.syncedChannels }
                                if (allVerified.isNotEmpty()) {
                                    repository.bulkUpsertDiscoveredCatalog(allVerified)
                                    val npCount = byCountry["np"]?.verifiedCount ?: 0
                                    val inCount = byCountry["in"]?.verifiedCount ?: 0
                                    val enCount = (byCountry["gb"]?.verifiedCount ?: 0) +
                                        (byCountry["us"]?.verifiedCount ?: 0)
                                    _state.update {
                                        it.copy(
                                            lyngsatNepaliSyncedCount = npCount,
                                            lyngsatIndiaSyncedCount = inCount,
                                            lyngsatEnglishSyncedCount = enCount
                                        )
                                    }
                                }
                            }
                    }

                    studioJob.await()
                    storyJob.await()
                    lyngsatJob.await()
                    radioJob.await()
                    podcastJob.await()
                    archiveJob.await()
                    iptvJob.await()
                }
                _state.update {
                    it.copy(
                        isSyncingMegaCatalog = false,
                        syncStageLabel = "",
                        lastSyncedAtMs = System.currentTimeMillis()
                    )
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        isSyncingMegaCatalog = false,
                        syncStageLabel = "",
                        statusNotice = e.localizedMessage
                    )
                }
            }
        }
    }

    suspend fun searchLiveRadioAndCache(
        query: String,
        countryCode: String,
        tag: String,
        repository: ChannelRepository
    ): List<ChannelEntity> {
        _state.update { it.copy(isSearchingAudio = true, statusNotice = null) }
        return try {
            val stations = radioBrowserService.searchStations(
                query = query,
                countryCode = countryCode,
                tag = tag,
                limit = 80
            )
            if (stations.isNotEmpty()) {
                repository.bulkUpsertDiscoveredCatalog(stations)
            }
            _state.update {
                it.copy(
                    isSearchingAudio = false,
                    radioSyncedCount = maxOf(it.radioSyncedCount, stations.size),
                    statusNotice = if (stations.isEmpty()) "No live FM stations matched \"$query\"." else null
                )
            }
            stations
        } catch (e: Exception) {
            _state.update {
                it.copy(isSearchingAudio = false, statusNotice = e.localizedMessage)
            }
            emptyList()
        }
    }

    suspend fun searchPodcastShows(term: String, country: String = "IN") {
        _state.update { it.copy(isSearchingAudio = true, statusNotice = null) }
        try {
            val found = podcastDiscoveryService.searchShows(term = term, country = country, limit = 24)
            _state.update {
                it.copy(
                    isSearchingAudio = false,
                    podcastShows = if (found.isNotEmpty()) found else it.podcastShows,
                    statusNotice = if (found.isEmpty()) "No podcasts found for \"$term\"." else null
                )
            }
        } catch (e: Exception) {
            _state.update { it.copy(isSearchingAudio = false, statusNotice = e.localizedMessage) }
        }
    }

    suspend fun selectAndLoadPodcastShow(
        show: PodcastShow,
        repository: ChannelRepository
    ) {
        _state.update {
            it.copy(
                selectedPodcastShow = show,
                isLoadingPodcastEpisodes = true,
                statusNotice = null
            )
        }
        try {
            val episodes = podcastDiscoveryService.fetchEpisodesForShow(show, maxEpisodes = 25)
            if (episodes.isNotEmpty()) {
                repository.bulkUpsertDiscoveredCatalog(episodes.map { it.toChannelEntity() })
            }
            _state.update {
                it.copy(
                    isLoadingPodcastEpisodes = false,
                    selectedPodcastEpisodes = episodes,
                    statusNotice = if (episodes.isEmpty()) "No playable HTTPS episodes found in ${show.title}." else null
                )
            }
        } catch (e: Exception) {
            _state.update {
                it.copy(
                    isLoadingPodcastEpisodes = false,
                    statusNotice = e.localizedMessage
                )
            }
        }
    }

    fun clearSelectedPodcastShow() {
        _state.update {
            it.copy(
                selectedPodcastShow = null,
                selectedPodcastEpisodes = emptyList()
            )
        }
    }
}
