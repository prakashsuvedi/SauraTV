package com.example.ui.viewmodel

import android.app.Activity
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.OfflineAudioManager
import com.example.data.OfflineAudioUiState
import com.example.data.local.PrismDatabase
import com.example.data.local.UserPreferences
import com.example.data.local.UserPreferencesRepository
import com.example.data.model.AudioStoryEpisodeDto
import com.example.data.model.AudioStoryShowDto
import com.example.data.model.ChannelEntity
import com.example.data.model.ChannelWithPrograms
import com.example.data.model.CinemaIndustryFilter
import com.example.data.model.CinemaMoodFilter
import com.example.data.model.ContentSourceType
import com.example.data.model.CountryInfo
import com.example.data.model.CuratedCatalogData
import com.example.data.model.CuratedCinemaDirectory
import com.example.data.model.CuratedMovieEntry
import com.example.data.model.CuratedNepaliAndTrending
import com.example.data.model.DailyHabitStats
import com.example.data.model.DecadeEraFilter
import com.example.data.model.DiscoveryHelpers
import com.example.data.model.EditorialSlot
import com.example.data.model.EpgProgramEntity
import com.example.data.model.FirestoreStreamDoc
import com.example.data.model.FirestoreUserRatingDoc
import com.example.data.model.FirestoreWatchHistoryDoc
import com.example.data.model.FirestoreWatchlistDoc
import com.example.data.model.GenreCatalog
import com.example.data.model.LiveTvPrimaryGenre
import com.example.data.model.LiveTvSourceFilter
import com.example.data.model.MaturityRating
import com.example.data.model.MediaReviewAggregateDoc
import com.example.data.model.MediaReviewEntryDoc
import com.example.data.model.PodcastShow
import com.example.data.model.PodcastTopicCategory
import com.example.data.model.RadioCountryBucket
import com.example.data.model.ReleaseRadarItem
import com.example.data.model.ReviewVerdictTag
import com.example.data.model.SeriesGroup
import com.example.data.model.StreamHealthStatus
import com.example.data.model.StudyFocusPhase
import com.example.data.model.StudyGroupMemberDoc
import com.example.data.model.StudyGroupNoteDoc
import com.example.data.model.StudyGroupRoomDoc
import com.example.data.model.ThemeMode
import com.example.data.model.ThemePalette
import com.example.data.model.UserRatingEntity
import com.example.data.model.VerificationStatus
import com.example.data.model.WatchHistoryEntity
import com.example.data.model.WatchlistEntity
import com.example.data.model.WeeklyHeroEngine
import com.example.data.model.WeeklyHeroSpotlight
import com.example.data.model.AiMoodUiState
import com.example.data.model.EpisodeRecapUiState
import com.example.data.model.NewsDigestUiState
import com.example.data.model.NewsRegionPillar
import com.example.data.model.SportsNewsUiState
import com.example.data.network.AiCatalogFinderService
import com.example.data.network.AiFinderUiState
import com.example.data.network.ArchiveVodDiscoveryService
import com.example.data.network.BundledCatalogLoader
import com.example.data.network.GlobalFreeMediaAndRadarService
import com.example.data.network.LiveSportsAndNewsService
import com.example.data.network.LyngsatSyncService
import com.example.data.network.M3uDiscoveryService
import com.example.data.network.M3uRepoSource
import com.example.data.network.MegaCatalogCoordinator
import com.example.data.network.MegaCatalogState
import com.example.data.network.SauraAiCompanionService
import com.example.data.remote.FirestoreCommunityRepository
import com.example.data.remote.FirestoreStreamRepository
import com.example.data.repository.ChannelRepository
import com.google.firebase.firestore.FirebaseFirestore
import com.example.player.MediaCacheProvider
import com.example.player.PlaybackUiState
import com.example.player.PlayerControllerManager
import com.example.player.StreamUrlUtils
import com.example.player.TrackOption
import com.example.player.VideoQualityPreset
import com.example.monetization.MonetizationRuntimeState
import com.example.monetization.PlayReviewHelper
import com.example.monetization.StreamMonetizationClassifier
import com.example.monetization.VodPreRollRequest
import com.example.monetization.VyoraAdCoordinator
import com.example.notifications.LiveReminderScheduler
import com.example.auth.GoogleAuthHelper
import com.google.android.gms.ads.nativead.NativeAd
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

sealed interface PinPromptRequest {
    data class UnlockChannel(val channel: ChannelEntity) : PinPromptRequest
    data class ToggleChannelLock(val channel: ChannelEntity) : PinPromptRequest
    data object DisableParentalLock : PinPromptRequest
    data object SetupNewPin : PinPromptRequest
    data object SetupPinForKidsCorner : PinPromptRequest
    data object ExitKidsCorner : PinPromptRequest
    data class ChangeMaxRating(val rating: MaturityRating) : PinPromptRequest
}

enum class StreamScope(val label: String) {
    GLOBAL_CLOUD("Global Catalog"),
    PERSONAL_CLOUD("Personal Cloud"),
    LOCAL_CURATED("LyngSat Local")
}

data class StudioStreamItem(
    val doc: FirestoreStreamDoc?,
    val channel: ChannelEntity,
    val scope: StreamScope
)

enum class CatalogSortOption(val label: String) {
    FEATURED("Featured"),
    TOP_RATED("Top Rated"),
    ERA_90S_FIRST("90s First"),
    ERA_2000S_FIRST("2000s First"),
    MODERN_HITS_FIRST("Modern Hits"),
    CLASSIC_FIRST("Classic Vault"),
    BEST_QUALITY("Best Quality"),
    NEWEST("Newest → Oldest"),
    OLDEST("Oldest → Newest"),
    TITLE_ASC("A → Z"),
    TITLE_DESC("Z → A")
}

enum class SearchScopeTab(val label: String) {
    MOVIES("Playable Movies"),
    ALL("All In-App"),
    SERIES("Series"),
    SPORTS("Live Sports"),
    LIVE_TV("Live TV"),
    GITHUB_M3U("M3U8 Index")
}

enum class HomeSection(val label: String, val subtitle: String) {
    FRONT_PAGE("Home", ""),
    LIVE_TV("Live TV", "Verified broadcast channels across India, US, UK & more"),
    NEWS("Live News", "24/7 verified India & global news networks ranked by popularity"),
    SPORTS("Live Sports", "ICC.tv Cricket, FIFA+ Football, live sports & real-time match schedules"),
    MOVIES("Movies & Cinema", "Full-length HD films & cinema classics ranked by popularity"),
    SERIES("All Series", "Sequential multi-episode series & sagas"),
    SHORTS("Shorts & Reels", "All vertical reels & highlights"),
    YOUTUBE("YouTube HD", "Verified YouTube cinema, classics & live desks"),
    SPOTLIGHT("Critics' Choice & Spotlight", "Top IMDb & Rotten Tomatoes cinema & shows"),
    HINDI_CINEMA("Hindi Cinema & Series", "Bollywood classics, series & Hindi-dubbed hits"),
    MYSTERY_CRIME("Mystery, Crime & Thriller", "Detective noir, suspense & acclaimed thrillers"),
    DOCS_SCIFI("Acclaimed Docs & 4K Sci-Fi", "Cosmos, history chronicles & open 4K sci-fi"),
    CARTOONS_KIDS("Comedy & Cartoons", "Motu Patlu, Mr. Bean, Chaplin, Keaton & Golden Cartoons"),
    AUDIO_HUB("Radio, FM & Podcasts", "Popular Indian & global FM radio plus RSS podcasts"),
    STORIES("Stories & Night Tales", "Hindi, English & Nepali kids, family & daily night stories"),
    TOP_20_GUIDE("Playable Cinema Picks", "Curated movies ready to stream inside SauraTV"),
    SPIRITUAL_DEVOTIONAL("Spiritual & Devotional", "Pashupatinath live, Aarti, Kirtans & Sacred Mantras"),
    YOGA_WELLNESS("Yoga & Mindful Wellness", "Surya Namaskar, Pranayama, Meditation & Sound Bath")
}

data class StudioStreamDraft(
    val existingId: String? = null,
    val title: String = "",
    val sourceType: ContentSourceType = ContentSourceType.LIVE_TV,
    val streamUrl: String = "",
    val backupStreamUrl: String = "",
    val thumbnailUrl: String = "",
    val countryCode: String = "us",
    val countryName: String = "United States",
    val flagEmoji: String = "🇺🇸",
    val category: String = "Entertainment",
    val language: String = "English",
    val audioLanguages: String = "English",
    val maturityRating: MaturityRating = MaturityRating.PG,
    val durationLabel: String = "",
    val creatorHandle: String = "",
    val description: String = "",
    val qualityLabel: String = "HD",
    val ratingScore: Float = 4.6f,
    val reviewCount: Int = 0,
    val releaseYear: Int = 0,
    val genresCsv: String = "",
    val hasCaptions: Boolean = false,
    val probeSummary: String = "",
    val published: Boolean = true,
    val featured: Boolean = false,
    val lockedByParent: Boolean = false,
    val targetScope: StreamScope = StreamScope.PERSONAL_CLOUD,
    val seriesId: String = "",
    val seriesTitle: String = "",
    val seasonNumber: Int = 0,
    val episodeNumber: Int = 0,
    val xmltvChannelId: String = "",
    val criticPositivePct: Int = 85,
    val editorialSlot: EditorialSlot = EditorialSlot.NONE
)

data class LinkVerificationState(
    val testedUrl: String = "",
    val isVerifying: Boolean = false,
    val status: VerificationStatus? = null,
    val latencyMs: Long = 0L,
    val detailMessage: String? = null,
    val detectedQuality: String = "HD",
    val hasCaptions: Boolean = false,
    val probeSummary: String = ""
)

data class CatalogFiltersState(
    val selectedSourceType: ContentSourceType? = null,
    val selectedHomeSection: HomeSection = HomeSection.FRONT_PAGE,
    val selectedCuratedGenre: String = "Crime",
    val selectedCuratedLanguage: String = "Hindi (Bollywood)",
    val curatedIncludeSimilar: Boolean = true,
    val selectedCountryCode: String = "ALL",
    val selectedCategory: String = "All",
    val selectedDecadeEra: DecadeEraFilter = DecadeEraFilter.ALL,
    val selectedVodEras: Set<DecadeEraFilter> = emptySet(),
    val selectedCinemaIndustry: CinemaIndustryFilter = CinemaIndustryFilter.ALL,
    val selectedCinemaMood: CinemaMoodFilter = CinemaMoodFilter.ALL,
    val selectedVodGenre: String = "All",
    val selectedYoutubeGenre: String = "All",
    val vodSortOption: CatalogSortOption = CatalogSortOption.TOP_RATED,
    val liveTvSourceFilter: LiveTvSourceFilter = LiveTvSourceFilter.ALL,
    val liveTvSearchQuery: String = "",
    val searchQuery: String = "",
    val selectedSearchTab: SearchScopeTab = SearchScopeTab.MOVIES,
    val isSyncing: Boolean = false,
    val syncStatusMessage: String? = null,
    val isSyncingArchive: Boolean = false,
    val archiveStatusMessage: String? = null,
    val cacheUsedMb: Double = 0.0,
    val pinPrompt: PinPromptRequest? = null,
    val pinErrorMessage: String? = null,
    val isAdminBusy: Boolean = false,
    val adminStatusMessage: String? = null,
    val adminErrorMessage: String? = null,
    val linkVerification: LinkVerificationState = LinkVerificationState()
)

data class M3uDiscoveryState(
    val builtInSources: List<M3uRepoSource> = emptyList(),
    val loadedSourceIds: Set<String> = emptySet(),
    val selectedSourceFilterId: String? = null,
    val totalIndexedStreams: Int = 0,
    val totalMatchesInIndex: Int = 0,
    val discoveredResults: List<ChannelEntity> = emptyList(),
    val isIndexing: Boolean = false,
    val isBatchVerifying: Boolean = false,
    val verifiedOnlyFilter: Boolean = false,
    val verifyingChannelIds: Set<String> = emptySet(),
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

data class OttMainUiState(
    val allChannels: List<ChannelWithPrograms> = emptyList(),
    val filteredChannels: List<ChannelWithPrograms> = emptyList(),
    val featuredChannels: List<ChannelWithPrograms> = emptyList(),
    val liveTvChannels: List<ChannelWithPrograms> = emptyList(),
    val liveTvGridChannels: List<ChannelWithPrograms> = emptyList(),
    val newsLiveChannels: List<ChannelWithPrograms> = emptyList(),
    val totalLiveTvDirectoryCount: Int = 0,
    val liveTvCategoryCounts: Map<String, Int> = emptyMap(),
    val sportsChannels: List<ChannelWithPrograms> = emptyList(),
    val youtubeChannels: List<ChannelWithPrograms> = emptyList(),
    val vodChannels: List<ChannelWithPrograms> = emptyList(),
    val playableMovies: List<ChannelWithPrograms> = emptyList(),
    val playableMovieSearchResults: List<ChannelWithPrograms> = emptyList(),
    val personalizedVod: List<ChannelWithPrograms> = emptyList(),
    val personalizedYoutube: List<ChannelWithPrograms> = emptyList(),
    val filteredVodChannels: List<ChannelWithPrograms> = emptyList(),
    val filteredYoutubeChannels: List<ChannelWithPrograms> = emptyList(),
    val tiktokShorts: List<ChannelWithPrograms> = emptyList(),
    val favoriteChannels: List<ChannelWithPrograms> = emptyList(),
    val searchResults: List<ChannelWithPrograms> = emptyList(),
    val studioStreams: List<StudioStreamItem> = emptyList(),
    val epgPrograms: List<EpgProgramEntity> = emptyList(),
    val countries: List<CountryInfo> = emptyList(),
    val categories: List<String> = GenreCatalog.homeCategories,
    val preferredGenres: List<String> = emptyList(),
    val preferences: UserPreferences = UserPreferences(),
    val filters: CatalogFiltersState = CatalogFiltersState(),
    val discovery: M3uDiscoveryState = M3uDiscoveryState(),
    val currentUserId: String = "",
    val currentUserEmail: String = "",
    val isGlobalAdmin: Boolean = false,
    val isBootstrappedAdmin: Boolean = false,
    val isDemoMode: Boolean = false,
    val isGuestMode: Boolean = false,
    val isLoaded: Boolean = false,
    val continueWatching: List<com.example.data.model.WatchHistoryEntity> = emptyList(),
    val watchHistory: List<com.example.data.model.WatchHistoryEntity> = emptyList(),
    val seriesGroups: List<com.example.data.model.SeriesGroup> = emptyList(),
    val watchlists: List<com.example.data.model.WatchlistEntity> = emptyList(),
    val userRatings: Map<String, Int> = emptyMap(),
    val sleepTimerRemainingMs: Long? = null,
    val sleepTimerPresetMinutes: Int? = null,
    val sleepTimerEndOfEpisode: Boolean = false,
    val sleepTimerPausedNotice: Boolean = false,
    val isSyncingXmltv: Boolean = false,
    val epgSourceLabel: String = "Rolling Guide",
    val aiFinderState: com.example.data.network.AiFinderUiState = com.example.data.network.AiFinderUiState.Idle,
    val curatedCatalog: CuratedCatalogData = CuratedCatalogData(),
    val filteredCuratedMovies: List<CuratedMovieEntry> = emptyList(),
    val curatedSearchResults: List<CuratedMovieEntry> = emptyList(),
    val liveNowHighlights: List<ChannelWithPrograms> = emptyList(),
    val radioChannels: List<ChannelWithPrograms> = emptyList(),
    val podcastEpisodeChannels: List<ChannelWithPrograms> = emptyList(),
    val cartoonsChannels: List<ChannelWithPrograms> = emptyList(),
    val weeklySpotlight: WeeklyHeroSpotlight = WeeklyHeroEngine.selectWeeklySpotlight(emptyList()),
    val megaCatalog: MegaCatalogState = MegaCatalogState(),
    val monetization: MonetizationRuntimeState = MonetizationRuntimeState(),
    val liveTvCountryCounts: Map<String, Int> = emptyMap(),
    val liveTvGenreGroups: List<Pair<String, List<ChannelWithPrograms>>> = emptyList(),
    val radioCountryBuckets: List<RadioCountryBucket> = emptyList(),
    val podcastTopicCounts: Map<PodcastTopicCategory, Int> = emptyMap(),
    val topLatestContent: List<ChannelWithPrograms> = emptyList(),
    val topRatedTrendingBalanced: List<ChannelWithPrograms> = emptyList(),
    val thrillerSeriesGroups: List<com.example.data.model.SeriesGroup> = emptyList(),
    val curatedTrendingMovies: List<CuratedMovieEntry> = CuratedNepaliAndTrending.recentTopNepaliMovies,
    val verifiedRegionalLiveTv: List<ChannelWithPrograms> = emptyList(),
    val kidsSafeChannels: List<ChannelWithPrograms> = emptyList(),
    val releaseRadarItems: List<ReleaseRadarItem> = emptyList(),
    val recentPositiveMovies: List<ChannelWithPrograms> = emptyList(),
    val openStudyCourses: List<ChannelWithPrograms> = emptyList(),
    val communityReviews: List<MediaReviewEntryDoc> = emptyList(),
    val reviewAggregates: Map<String, MediaReviewAggregateDoc> = emptyMap(),
    val studyGroups: List<StudyGroupRoomDoc> = emptyList(),
    val selectedStudyGroupId: String = "room_mit_algorithms",
    val activeStudyMembers: List<StudyGroupMemberDoc> = emptyList(),
    val activeStudyNotes: List<StudyGroupNoteDoc> = emptyList(),
    val habitStats: DailyHabitStats = DailyHabitStats()
)

@OptIn(ExperimentalCoroutinesApi::class)
class OttViewModel(
    application: Application,
    private val firestoreRepository: FirestoreStreamRepository,
    private val currentUserId: String,
    private val currentUserEmail: String,
    private val isEmailVerified: Boolean,
    private val isDemoMode: Boolean = false,
    private val isGuestMode: Boolean = false
) : AndroidViewModel(application) {
    private val bypassCloudSync: Boolean = isDemoMode || isGuestMode

    private val db = PrismDatabase.getInstance(application)
    private val preferencesRepository = UserPreferencesRepository(application)
    private val syncService = LyngsatSyncService()
    private val m3uDiscoveryService = M3uDiscoveryService(syncService)
    private val archiveVodDiscoveryService = ArchiveVodDiscoveryService()
    private val otaShardSyncService = com.example.data.network.OtaShardSyncService(application)
    private val repository = ChannelRepository(
        channelDao = db.channelDao(),
        epgDao = db.epgDao(),
        libraryDao = db.libraryDao(),
        syncService = syncService,
        preferencesRepository = preferencesRepository
    )

    val playerManager = PlayerControllerManager(application)
    val playbackState: StateFlow<PlaybackUiState> = playerManager.state

    val adCoordinator = VyoraAdCoordinator(application)
    val nativeAds: StateFlow<List<NativeAd>> = adCoordinator.nativeAds
    private val _pendingVodPreRoll = MutableStateFlow<VodPreRollRequest?>(null)
    val pendingVodPreRoll: StateFlow<VodPreRollRequest?> = _pendingVodPreRoll
    private val _pendingInAppReview = MutableStateFlow(false)
    val pendingInAppReview: StateFlow<Boolean> = _pendingInAppReview
    private val completedIdsThisSession = mutableSetOf<String>()

    private val filtersState = MutableStateFlow(CatalogFiltersState())
    private val curatedCatalogData: CuratedCatalogData by lazy {
        CuratedCinemaDirectory.loadFromAssets(application)
    }
    private val discoveryState = MutableStateFlow(
        M3uDiscoveryState(builtInSources = m3uDiscoveryService.builtInSources)
    )
    private val unlockedChannelIdsThisSession = MutableStateFlow<Set<String>>(emptySet())
    private var m3uSearchJob: Job? = null

    private val sleepTimerRemainingFlow = MutableStateFlow<Long?>(null)
    private val sleepTimerPresetMinutesFlow = MutableStateFlow<Int?>(null)
    private val sleepTimerEndOfEpisodeFlow = MutableStateFlow(false)
    private val sleepTimerPausedNoticeFlow = MutableStateFlow(false)
    private val isSyncingXmltvFlow = MutableStateFlow(false)
    private val aiFinderService = AiCatalogFinderService()
    private val aiFinderStateFlow = MutableStateFlow<AiFinderUiState>(AiFinderUiState.Idle)
    private val megaCatalogCoordinator = MegaCatalogCoordinator(archiveVodDiscoveryService = archiveVodDiscoveryService)
    private val communityRepository = FirestoreCommunityRepository(
        FirebaseFirestore.getInstance(application.getString(com.example.R.string.firestore_database_id))
    )
    private val globalFreeMediaService = GlobalFreeMediaAndRadarService()
    private val releaseRadarFlow = MutableStateFlow(globalFreeMediaService.curatedRecentAcclaimedMoviesAndSeries())
    private val starterStudyRoomsFlow = MutableStateFlow(globalFreeMediaService.starterStudyGroups(emptyList()))
    private val starterReviewsFlow = MutableStateFlow(globalFreeMediaService.starterCommunityReviews())
    private val selectedStudyGroupIdFlow = MutableStateFlow("room_mit_algorithms")
    private val localStudyNotesFlow = MutableStateFlow<List<StudyGroupNoteDoc>>(emptyList())
    private var sleepTimerJob: Job? = null
    private val offlineAudioManager = OfflineAudioManager(application)
    val offlineAudioStates: StateFlow<Map<String, OfflineAudioUiState>> = offlineAudioManager.states
    private val autoFailedStreamIds = LinkedHashSet<String>()
    private var autoBackupHopCount: Int = 0
    private var failoverJob: Job? = null

    private val liveSportsNewsService = LiveSportsAndNewsService()
    private val sauraAiCompanionService = SauraAiCompanionService()
    private val _sportsNewsState = MutableStateFlow<SportsNewsUiState>(SportsNewsUiState.Idle)
    val sportsNewsState: StateFlow<SportsNewsUiState> = _sportsNewsState
    private val _aiMoodState = MutableStateFlow<AiMoodUiState>(AiMoodUiState.Idle)
    val aiMoodState: StateFlow<AiMoodUiState> = _aiMoodState
    private val _episodeRecapStates = MutableStateFlow<Map<String, EpisodeRecapUiState>>(emptyMap())
    val episodeRecapStates: StateFlow<Map<String, EpisodeRecapUiState>> = _episodeRecapStates
    private val _newsDigestState = MutableStateFlow<NewsDigestUiState>(NewsDigestUiState.Idle)
    val newsDigestState: StateFlow<NewsDigestUiState> = _newsDigestState

    private val isBootstrappedAdmin: Boolean =
        isDemoMode || FirestoreStreamRepository.isBootstrappedAdmin(currentUserEmail, isEmailVerified)

    private val isAdminFlow = if (bypassCloudSync) {
        flowOf(isDemoMode)
    } else {
        firestoreRepository
            .observeIsAdmin(currentUserId, currentUserEmail, isEmailVerified)
            .catch { e ->
                if (e is CancellationException) throw e
                emit(isBootstrappedAdmin)
            }
    }

    private val publishedStreamsFlow = if (bypassCloudSync) {
        flowOf(emptyList())
    } else {
        firestoreRepository
            .observePublishedStreams()
            .catch { e ->
                if (e is CancellationException) throw e
                emit(emptyList())
            }
    }

    private val adminStreamsFlow = if (bypassCloudSync) {
        flowOf(emptyList())
    } else {
        isAdminFlow.flatMapLatest { isAdmin ->
            if (isAdmin) {
                firestoreRepository.observeAdminManagedStreams(isBootstrappedAdmin, currentUserId)
                    .catch { e ->
                        if (e is CancellationException) throw e
                        filtersState.update { it.copy(adminErrorMessage = e.localizedMessage) }
                        emit(emptyList())
                    }
            } else {
                flowOf(emptyList())
            }
        }
    }

    private val personalStreamsFlow = if (bypassCloudSync) {
        flowOf(emptyList())
    } else {
        firestoreRepository
            .observePersonalStreams(currentUserId)
            .catch { e ->
                if (e is CancellationException) throw e
                emit(emptyList())
            }
    }

    private val cloudFavoritesFlow = if (bypassCloudSync) {
        flowOf(emptyList())
    } else {
        firestoreRepository
            .observeFavorites(currentUserId)
            .catch { e ->
                if (e is CancellationException) throw e
                emit(emptyList())
            }
    }

    private val cloudPrefsFlow = if (bypassCloudSync) {
        flowOf(null)
    } else {
        firestoreRepository
            .observeCloudPreferences(currentUserId)
            .catch { e ->
                if (e is CancellationException) throw e
                emit(null)
            }
    }

    private data class CloudSnapshotBundle(
        val isAdmin: Boolean,
        val published: List<FirestoreStreamDoc>,
        val adminManaged: List<FirestoreStreamDoc>,
        val personal: List<FirestoreStreamDoc>,
        val favoriteIds: Set<String>
    )

    private val cloudBundleFlow = combine(
        isAdminFlow,
        publishedStreamsFlow,
        adminStreamsFlow,
        personalStreamsFlow,
        cloudFavoritesFlow
    ) { isAdmin, published, adminManaged, personal, favorites ->
        CloudSnapshotBundle(
            isAdmin = isAdmin,
            published = published,
            adminManaged = adminManaged,
            personal = personal,
            favoriteIds = favorites.map { it.streamId }.toSet()
        )
    }

    private data class LocalLibraryBundle(
        val history: List<WatchHistoryEntity>,
        val watchlists: List<WatchlistEntity>,
        val ratings: List<UserRatingEntity>
    )

    private val localLibraryBundleFlow = combine(
        repository.watchHistoryFlow,
        repository.watchlistsFlow,
        repository.userRatingsFlow
    ) { history, watchlists, ratings ->
        LocalLibraryBundle(history, watchlists, ratings)
    }

    private data class CommunityBundle(
        val releaseRadar: List<ReleaseRadarItem>,
        val reviews: List<MediaReviewEntryDoc>,
        val reviewAggregates: Map<String, MediaReviewAggregateDoc>,
        val studyGroups: List<StudyGroupRoomDoc>,
        val selectedStudyGroupId: String,
        val activeStudyMembers: List<StudyGroupMemberDoc>,
        val activeStudyNotes: List<StudyGroupNoteDoc>
    )

    private val cloudReviewsFlow = if (bypassCloudSync) {
        flowOf(emptyList())
    } else {
        communityRepository.observeRecentCommunityReviews().catch { e ->
            if (e is CancellationException) throw e
            emit(emptyList())
        }
    }

    private val cloudReviewAggregatesFlow = if (bypassCloudSync) {
        flowOf(emptyMap())
    } else {
        communityRepository.observeReviewAggregates().catch { e ->
            if (e is CancellationException) throw e
            emit(emptyMap())
        }
    }

    private val cloudStudyGroupsFlow = if (bypassCloudSync) {
        flowOf(emptyList())
    } else {
        communityRepository.observePublicStudyGroups().catch { e ->
            if (e is CancellationException) throw e
            emit(emptyList())
        }
    }

    private val activeStudyMembersFlow = selectedStudyGroupIdFlow.flatMapLatest { groupId ->
        if (bypassCloudSync || groupId.isBlank()) {
            flowOf(emptyList())
        } else {
            communityRepository.observeStudyMembers(groupId).catch { e ->
                if (e is CancellationException) throw e
                emit(emptyList())
            }
        }
    }

    private val activeStudyNotesFlow = combine(
        selectedStudyGroupIdFlow.flatMapLatest { groupId ->
            if (bypassCloudSync || groupId.isBlank()) {
                flowOf(emptyList())
            } else {
                communityRepository.observeStudyNotes(groupId).catch { e ->
                    if (e is CancellationException) throw e
                    emit(emptyList())
                }
            }
        },
        localStudyNotesFlow,
        selectedStudyGroupIdFlow
    ) { cloudNotes, localNotes, activeId ->
        (cloudNotes + localNotes.filter { it.streamId == activeId || activeId == "room_mit_algorithms" })
            .distinctBy { it.id }
    }

    private val communityReviewsAndGroupsFlow = combine(
        releaseRadarFlow,
        cloudReviewsFlow,
        starterReviewsFlow,
        cloudReviewAggregatesFlow,
        cloudStudyGroupsFlow
    ) { radar, cloudRev, starterRev, aggs, cloudRooms ->
        listOf<Any>(radar, (cloudRev + starterRev).distinctBy { it.id }, aggs, cloudRooms)
    }

    @Suppress("UNCHECKED_CAST")
    private val communityBundleFlow = combine(
        communityReviewsAndGroupsFlow,
        starterStudyRoomsFlow,
        selectedStudyGroupIdFlow,
        activeStudyMembersFlow,
        activeStudyNotesFlow
    ) { list, starterRooms, selectedGroupId, members, notes ->
        val radar = list[0] as List<ReleaseRadarItem>
        val reviews = list[1] as List<MediaReviewEntryDoc>
        val aggs = list[2] as Map<String, MediaReviewAggregateDoc>
        val cloudRooms = list[3] as List<StudyGroupRoomDoc>
        val mergedRooms = (cloudRooms + starterRooms).distinctBy { it.id }
        val resolvedRoomId = if (mergedRooms.any { it.id == selectedGroupId }) {
            selectedGroupId
        } else {
            mergedRooms.firstOrNull()?.id ?: selectedGroupId
        }
        CommunityBundle(
            releaseRadar = radar,
            reviews = reviews,
            reviewAggregates = aggs,
            studyGroups = mergedRooms,
            selectedStudyGroupId = resolvedRoomId,
            activeStudyMembers = members,
            activeStudyNotes = notes
        )
    }

    private data class PlaybackExtrasBundle(
        val sleepTimerRemainingMs: Long?,
        val sleepTimerPresetMinutes: Int?,
        val sleepTimerEndOfEpisode: Boolean,
        val sleepTimerPausedNotice: Boolean,
        val isSyncingXmltv: Boolean,
        val aiFinderState: AiFinderUiState,
        val monetization: MonetizationRuntimeState,
        val megaCatalog: MegaCatalogState,
        val community: CommunityBundle
    )

    private val sleepTimerBundleFlow = combine(
        sleepTimerRemainingFlow,
        sleepTimerPresetMinutesFlow,
        sleepTimerEndOfEpisodeFlow,
        sleepTimerPausedNoticeFlow,
        communityBundleFlow
    ) { remaining, presetMin, endOfEp, pausedNotice, community ->
        listOf<Any?>(remaining, presetMin, endOfEp, pausedNotice, community)
    }

    private val playbackExtrasBundleFlow = combine(
        sleepTimerBundleFlow,
        isSyncingXmltvFlow,
        aiFinderStateFlow,
        adCoordinator.runtimeState,
        megaCatalogCoordinator.state
    ) { timerList, syncingXmltv, aiFinder, monetizationState, megaState ->
        PlaybackExtrasBundle(
            sleepTimerRemainingMs = timerList[0] as Long?,
            sleepTimerPresetMinutes = timerList[1] as Int?,
            sleepTimerEndOfEpisode = timerList[2] as Boolean,
            sleepTimerPausedNotice = timerList[3] as Boolean,
            isSyncingXmltv = syncingXmltv,
            aiFinderState = aiFinder,
            monetization = monetizationState,
            megaCatalog = megaState,
            community = timerList[4] as CommunityBundle
        )
    }

    private data class BaseCatalogSnapshot(
        val mergedPrefs: UserPreferences,
        val programs: List<EpgProgramEntity>,
        val epgSourceLabel: String,
        val studioItems: List<StudioStreamItem>,
        val allChannels: List<ChannelWithPrograms>,
        val featureVodOnly: List<ChannelWithPrograms>,
        val playableMovies: List<ChannelWithPrograms>,
        val youtubeChannels: List<ChannelWithPrograms>,
        val tiktokShorts: List<ChannelWithPrograms>,
        val combinedLiveTvDirectory: List<ChannelWithPrograms>,
        val newsLiveChannels: List<ChannelWithPrograms>,
        val liveTvCountryCounts: Map<String, Int>,
        val liveTvGenreGroups: List<Pair<String, List<ChannelWithPrograms>>>,
        val sportsChannels: List<ChannelWithPrograms>,
        val rankedRadioChannels: List<ChannelWithPrograms>,
        val radioCountryBuckets: List<RadioCountryBucket>,
        val rankedPodcastChannels: List<ChannelWithPrograms>,
        val podcastTopicCounts: Map<PodcastTopicCategory, Int>,
        val rankedCartoonsChannels: List<ChannelWithPrograms>,
        val featuredChannels: List<ChannelWithPrograms>,
        val favoriteChannels: List<ChannelWithPrograms>,
        val favoriteIdSet: Set<String>,
        val seriesGroups: List<SeriesGroup>,
        val liveNowHighlights: List<ChannelWithPrograms>,
        val scoreMap: Map<String, Double>,
        val topLatestContent: List<ChannelWithPrograms>,
        val topRatedTrendingBalanced: List<ChannelWithPrograms>,
        val thrillerSeriesGroups: List<SeriesGroup>,
        val verifiedRegionalLiveTv: List<ChannelWithPrograms>,
        val kidsSafeChannels: List<ChannelWithPrograms>,
        val isGlobalAdmin: Boolean,
        val nowMs: Long
    )

    private val baseCatalogFlow: StateFlow<BaseCatalogSnapshot?> = combine(
        repository.channelsWithProgramsFlow,
        repository.allProgramsFlow,
        preferencesRepository.preferencesFlow,
        cloudPrefsFlow,
        cloudBundleFlow,
        discoveryState.map { it.totalIndexedStreams }.distinctUntilChanged()
    ) { args ->
        @Suppress("UNCHECKED_CAST")
        val localChannels = args[0] as List<ChannelWithPrograms>
        @Suppress("UNCHECKED_CAST")
        val programs = args[1] as List<EpgProgramEntity>
        val localPrefs = args[2] as UserPreferences
        val cloudPrefs = args[3] as com.example.data.model.FirestorePreferencesDoc?
        val cloud = args[4] as CloudSnapshotBundle

        val mergedPrefs = if (cloudPrefs != null) {
            val cloudGenres = GenreCatalog.parseGenresCsv(cloudPrefs.preferredGenresCsv.orEmpty())
            val cloudMode = ThemeMode.fromName(cloudPrefs.themeMode)
            val resolvedPalette = when {
                cloudMode == ThemeMode.LIGHT -> ThemePalette.CLEAN_MINIMALIST
                localPrefs.themePalette == ThemePalette.VIBRANT_NEON -> ThemePalette.VIBRANT_NEON
                else -> ThemePalette.CINEMATIC_DARK
            }
            localPrefs.copy(
                themeMode = cloudMode,
                themePalette = resolvedPalette,
                preferredAudioLanguage = cloudPrefs.preferredAudioLanguage,
                maxAllowedRating = MaturityRating.fromCode(cloudPrefs.maxAllowedRating),
                parentalLockEnabled = cloudPrefs.parentalLockEnabled,
                lowLatencyModeEnabled = cloudPrefs.lowLatencyEnabled,
                verifiedOnlyFilter = cloudPrefs.verifiedOnly,
                preferredGenres = if (cloudGenres.isNotEmpty()) cloudGenres else localPrefs.preferredGenres,
                hdOnlyVodFilter = cloudPrefs.hdOnlyVodFilter ?: localPrefs.hdOnlyVodFilter
            )
        } else {
            localPrefs
        }

        val programsByChannel = if (programs.isEmpty()) emptyMap() else programs.groupBy { it.channelId }
        val now = System.currentTimeMillis()

        val channelMap = LinkedHashMap<String, ChannelWithPrograms>(localChannels.size + 80)
        com.example.data.model.ClassicDisneyCatalog.allClassics.forEach { item ->
            channelMap[item.channel.id] = item
        }
        val studioItems = mutableListOf<StudioStreamItem>()

        val personalById = cloud.personal.associateBy { it.id }
        val adminById = cloud.adminManaged.associateBy { it.id }

        cloud.published.forEach { doc ->
            val fav = doc.id in cloud.favoriteIds
            val entity = doc.toChannelEntity(isFavorite = fav, isPersonal = false)
            val progs = programsByChannel[entity.id].orEmpty()
            val cur = progs.firstOrNull { now in it.startTimeMillis..it.endTimeMillis } ?: progs.firstOrNull()
            val nxt = cur?.let { c -> progs.firstOrNull { it.startTimeMillis >= c.endTimeMillis } }
            channelMap[entity.id] = ChannelWithPrograms(entity, cur, nxt)
        }

        cloud.personal.forEach { doc ->
            val fav = doc.id in cloud.favoriteIds
            val entity = doc.toChannelEntity(isFavorite = fav, isPersonal = true)
            if (doc.published) {
                val progs = programsByChannel[entity.id].orEmpty()
                val cur = progs.firstOrNull { now in it.startTimeMillis..it.endTimeMillis } ?: progs.firstOrNull()
                val nxt = cur?.let { c -> progs.firstOrNull { it.startTimeMillis >= c.endTimeMillis } }
                channelMap[entity.id] = ChannelWithPrograms(entity, cur, nxt)
            }
            studioItems += StudioStreamItem(doc = doc, channel = entity, scope = StreamScope.PERSONAL_CLOUD)
        }

        if (cloud.isAdmin) {
            cloud.adminManaged.forEach { doc ->
                val fav = doc.id in cloud.favoriteIds
                val entity = doc.toChannelEntity(isFavorite = fav, isPersonal = false)
                studioItems += StudioStreamItem(doc = doc, channel = entity, scope = StreamScope.GLOBAL_CLOUD)
            }
        }

        var localStudioCount = 0
        localChannels.forEach { item ->
            val fav = if (!bypassCloudSync) {
                item.channel.id in cloud.favoriteIds
            } else {
                item.channel.isFavorite
            }
            val updatedItem = if (item.channel.isFavorite == fav) item else item.copy(channel = item.channel.copy(isFavorite = fav))
            val ch = updatedItem.channel
            if (ch.isPublished && !channelMap.containsKey(ch.id)) {
                channelMap[ch.id] = updatedItem
            }
            val isBulkCatalog = ch.sourceOrigin == "IPTV-Org FTA" ||
                ch.sourceOrigin == "RADIO_BROWSER_FM" ||
                ch.sourceOrigin == "PODCAST_RSS"
            val includeInStudio = !adminById.containsKey(ch.id) &&
                !personalById.containsKey(ch.id) &&
                (!isBulkCatalog || !ch.isPublished || ch.verificationStatus == VerificationStatus.UNREACHABLE.name || localStudioCount < 350)

            if (includeInStudio && localStudioCount < 500) {
                localStudioCount++
                val demoPreviewDoc = if (isDemoMode) {
                    FirestoreStreamDoc(
                        id = ch.id,
                        ownerId = ch.ownerId.ifBlank { currentUserId },
                        title = ch.name,
                        sourceType = ch.sourceType,
                        streamUrl = ch.streamUrl,
                        backupStreamUrl = ch.backupStreamUrl,
                        thumbnailUrl = ch.logoUrl.takeIf { it.isNotBlank() },
                        countryCode = ch.countryCode,
                        countryName = ch.countryName,
                        flagEmoji = ch.flagEmoji,
                        category = ch.category,
                        language = ch.language,
                        audioLanguages = ch.audioLanguages,
                        maturityRating = ch.maturityRating,
                        durationLabel = ch.durationLabel,
                        creatorHandle = ch.creatorHandle,
                        description = ch.description,
                        qualityLabel = ch.qualityLabel,
                        ratingScore = ch.ratingScore.toDouble(),
                        reviewCount = ch.reviewCount,
                        releaseYear = ch.releaseYear,
                        genresCsv = ch.genresCsv,
                        hasCaptions = ch.hasCaptions,
                        probeSummary = ch.probeSummary,
                        seriesId = ch.seriesId.takeIf { it.isNotBlank() },
                        seriesTitle = ch.seriesTitle.takeIf { it.isNotBlank() },
                        seasonNumber = ch.seasonNumber.takeIf { it > 0 },
                        episodeNumber = ch.episodeNumber.takeIf { it > 0 },
                        xmltvChannelId = ch.xmltvChannelId.takeIf { it.isNotBlank() },
                        imdbRating = ch.imdbRating.takeIf { it > 0f }?.toDouble(),
                        rottenTomatoesScore = ch.rottenTomatoesScore.takeIf { it > 0 },
                        acclaimBadge = ch.acclaimBadge.takeIf { it.isNotBlank() },
                        curatedRank = ch.curatedRank.takeIf { it < 999 },
                        published = ch.isPublished,
                        featured = ch.isFeatured,
                        lockedByParent = ch.isLockedByParent
                    )
                } else null
                val resolvedScope = if (isDemoMode && ch.ownerId == currentUserId) {
                    StreamScope.GLOBAL_CLOUD
                } else {
                    StreamScope.LOCAL_CURATED
                }
                studioItems += StudioStreamItem(
                    doc = demoPreviewDoc,
                    channel = ch,
                    scope = resolvedScope
                )
            }
        }

        val allChannels = ArrayList<ChannelWithPrograms>(channelMap.size)
        val liveTv = ArrayList<ChannelWithPrograms>()
        val youtube = ArrayList<ChannelWithPrograms>()
        val vod = ArrayList<ChannelWithPrograms>()
        val tiktok = ArrayList<ChannelWithPrograms>()
        val radioChannels = ArrayList<ChannelWithPrograms>()
        val podcastEpisodeChannels = ArrayList<ChannelWithPrograms>()
        val cartoonsChannels = ArrayList<ChannelWithPrograms>()
        val scoreMap = HashMap<String, Double>(channelMap.size)

        for (item in channelMap.values) {
            val ch = item.channel
            if (ch.verificationStatus == VerificationStatus.UNREACHABLE.name ||
                ch.healthStatus.equals(StreamHealthStatus.QUARANTINED.name, ignoreCase = true)
            ) continue
            allChannels.add(item)
            scoreMap[ch.id] = DiscoveryHelpers.popularityScore(ch, item.currentProgram != null)
            when (ch.contentType) {
                ContentSourceType.LIVE_TV -> liveTv.add(item)
                ContentSourceType.YOUTUBE -> youtube.add(item)
                ContentSourceType.VOD -> vod.add(item)
                ContentSourceType.TIKTOK -> tiktok.add(item)
                ContentSourceType.RADIO_FM -> radioChannels.add(item)
                ContentSourceType.PODCAST -> podcastEpisodeChannels.add(item)
            }
            if (DiscoveryHelpers.isCartoonOrComedyClassic(ch)) {
                cartoonsChannels.add(item)
            }
        }

        fun scoreOf(item: ChannelWithPrograms): Double =
            scoreMap[item.channel.id] ?: DiscoveryHelpers.popularityScore(item.channel, item.currentProgram != null)

        val rankedRadioChannels = radioChannels.sortedByDescending { scoreOf(it) }
        val rankedPodcastChannels = podcastEpisodeChannels.sortedByDescending { scoreOf(it) }
        val rankedCartoonsChannels = cartoonsChannels.sortedByDescending { scoreOf(it) }
        val sortedYoutube = youtube.sortedByDescending { scoreOf(it) }
        val featureVodOnly = vod.filter { DiscoveryHelpers.isFeatureLengthMovie(it.channel) }
            .sortedByDescending { scoreOf(it) }
        val playableMovies = (featureVodOnly + sortedYoutube.filter { DiscoveryHelpers.isFeatureLengthMovie(it.channel) })
            .distinctBy { it.channel.id }
            .sortedWith(
                compareByDescending<ChannelWithPrograms> { scoreOf(it) }
                    .thenByDescending { it.channel.imdbRating }
                    .thenByDescending { it.channel.ratingScore }
            )

        val favoriteIdSet = if (!bypassCloudSync) {
            cloud.favoriteIds
        } else {
            localChannels.filter { it.channel.isFavorite }.map { it.channel.id }.toSet()
        }

        val combinedLiveTvDirectory = rememberCombinedLiveTv(
            dbLiveTv = liveTv,
            indexedM3uSnapshot = m3uDiscoveryService.getAllIndexedSnapshot(),
            favoriteIdSet = favoriteIdSet
        ).sortedByDescending { scoreOf(it) }

        val liveTvCountryCounts = combinedLiveTvDirectory.groupingBy {
            it.channel.countryCode.lowercase()
        }.eachCount()

        val liveTvGenresList = listOf(
            "Sports", "News", "Entertainment", "Comedy",
            "Infotainment", "Movies", "Kids", "Music", "Devotional"
        )
        val liveTvGenreBuckets = liveTvGenresList.associateWith { ArrayList<ChannelWithPrograms>() }
        combinedLiveTvDirectory.forEach { item ->
            liveTvGenresList.forEach { genre ->
                if (GenreCatalog.matchesGenre(item.channel, genre)) {
                    liveTvGenreBuckets[genre]?.add(item)
                }
            }
        }
        val liveTvGenreGroups = liveTvGenresList.mapNotNull { genre ->
            val list = liveTvGenreBuckets[genre]
            if (!list.isNullOrEmpty()) genre to list else null
        }

        val newsLiveChannels = liveTvGenreBuckets["News"].orEmpty()

        val sportsChannels = allChannels
            .filter { GenreCatalog.matchesGenre(it.channel, "Sports") }
            .sortedWith(
                compareBy<ChannelWithPrograms> { StreamUrlUtils.isLivePortalUrl(it.channel.streamUrl) }
                    .thenByDescending { scoreOf(it) }
            )

        val featured = allChannels.filter { it.channel.isFeatured }.ifEmpty { allChannels.take(6) }
        val favorites = allChannels.filter { it.channel.isFavorite }
        val series = ChannelRepository.groupIntoSeries(allChannels)
        val epgSourceLabel = if (programs.any { it.id.startsWith("xmltv_") }) "XMLTV Live Guide" else "Rolling Guide"
        val liveNowHighlights = liveTv
            .sortedWith(
                compareByDescending<ChannelWithPrograms> { it.channel.id in mergedPrefs.reminderChannelIds }
                    .thenByDescending { scoreOf(it) }
            )
            .take(10)

        val radioCountryBuckets = DiscoveryHelpers.buildRadioCountryBuckets(rankedRadioChannels)
        val podcastTopicCounts = DiscoveryHelpers.buildPodcastTopicCounts(rankedPodcastChannels)

        // Top Latest Content: newest, clip-free, quality-ranked movies + YouTube studio releases + series leads
        val seriesLeads = series.mapNotNull { group ->
            group.episodes.minByOrNull { it.channel.episodeNumber.coerceAtLeast(1) }
        }
        val topLatestContent = (playableMovies + seriesLeads + sortedYoutube.filter {
            !it.channel.acclaimBadge.equals("CLIP", ignoreCase = true) &&
                !com.example.data.network.QualityGateScorer.isClipOrPromo(it.channel.name, requireFullMovieMarker = false)
        })
            .distinctBy { it.channel.id }
            .sortedByDescending {
                DiscoveryHelpers.latestContentScore(it.channel, it.currentProgram != null, now)
            }
            .take(36)

        // Thriller / Mystery / Crime / High-IMDb Series ordered first for the Home Series carousel
        val thrillerSeriesGroups = series.sortedByDescending { group ->
            val lead = group.episodes.firstOrNull()?.channel
            val text = "${group.title} ${lead?.genresCsv.orEmpty()} ${lead?.description.orEmpty()}"
            val thrillerBonus = if (
                text.contains("Thriller", true) ||
                text.contains("Mystery", true) ||
                text.contains("Crime", true) ||
                text.contains("Detective", true) ||
                text.contains("Suspense", true) ||
                text.contains("Horror", true)
            ) 50.0 else 0.0
            val yearBonus = when {
                (lead?.releaseYear ?: 0) >= 2021 -> 35.0
                (lead?.releaseYear ?: 0) >= 2015 -> 20.0
                else -> 0.0
            }
            val imdbBonus = (lead?.imdbRating ?: 0f) * 10.0
            val episodeCountBonus = (group.episodes.size.coerceAtMost(20)) * 0.5
            thrillerBonus + yearBonus + imdbBonus + episodeCountBonus
        }

        // Balanced round-robin Nepali -> Hindi -> English recent & top-rated trending items
        fun isNepaliTrending(item: ChannelWithPrograms): Boolean {
            val ch = item.channel
            return ch.countryCode.equals("np", true) ||
                ch.language.contains("Nepali", true) ||
                ch.genresCsv.contains("Nepali", true) ||
                ch.name.contains("Nepali", true)
        }
        fun isHindiTrending(item: ChannelWithPrograms): Boolean {
            val ch = item.channel
            return ch.countryCode.equals("in", true) ||
                ch.language.contains("Hindi", true) ||
                ch.genresCsv.contains("Hindi", true) ||
                ch.genresCsv.contains("Bollywood", true) ||
                ch.description.contains("Hindi", true)
        }
        fun isEnglishTrending(item: ChannelWithPrograms): Boolean {
            val ch = item.channel
            return !isNepaliTrending(item) && !isHindiTrending(item) &&
                (ch.language.contains("English", true) ||
                    ch.countryCode.lowercase() in setOf("us", "gb", "ca", "au") ||
                    ch.genresCsv.contains("Hollywood", true) ||
                    ch.genresCsv.contains("Thriller", true) ||
                    ch.genresCsv.contains("Sci-Fi", true))
        }
        fun trendingScore(item: ChannelWithPrograms): Double {
            val ch = item.channel
            val thrillerBonus = if (
                ch.genresCsv.contains("Thriller", true) ||
                ch.genresCsv.contains("Mystery", true) ||
                ch.genresCsv.contains("Crime", true)
            ) 14.0 else 0.0
            val seriesBonus = if (ch.isSeriesEpisode) 8.0 else 0.0
            return DiscoveryHelpers.latestContentScore(ch, item.currentProgram != null, now) +
                (ch.imdbRating * 6.0) + thrillerBonus + seriesBonus
        }
        val npTrending = topLatestContent.filter(::isNepaliTrending).sortedByDescending(::trendingScore)
        val hiTrending = topLatestContent.filter(::isHindiTrending).sortedByDescending(::trendingScore)
        val enTrending = topLatestContent.filter(::isEnglishTrending).sortedByDescending(::trendingScore)
        val topRatedTrendingBalanced = buildList<ChannelWithPrograms> {
            val seen = HashSet<String>()
            val maxLen = maxOf(npTrending.size, hiTrending.size, enTrending.size)
            for (i in 0 until maxLen) {
                if (size >= 24) break
                npTrending.getOrNull(i)?.let { if (seen.add(it.channel.id)) add(it) }
                if (size >= 24) break
                hiTrending.getOrNull(i)?.let { if (seen.add(it.channel.id)) add(it) }
                if (size >= 24) break
                enTrending.getOrNull(i)?.let { if (seen.add(it.channel.id)) add(it) }
            }
            topLatestContent.forEach { cand ->
                if (size < 24 && seen.add(cand.channel.id)) add(cand)
            }
        }

        // Balanced Nepali, Hindi & English verified Live TV for instant Home visibility
        val nepaliLive = combinedLiveTvDirectory.filter {
            it.channel.countryCode.equals("np", true) ||
                it.channel.language.contains("Nepali", true) ||
                it.channel.genresCsv.contains("Nepali", true)
        }.sortedWith(
            compareByDescending<ChannelWithPrograms> { it.channel.sourceOrigin.contains("NEPAL", true) }
                .thenByDescending { it.channel.isFeatured }
                .thenByDescending { it.channel.ratingScore }
        )
        val hindiLive = combinedLiveTvDirectory.filter {
            it.channel.countryCode.equals("in", true) &&
                (it.channel.language.contains("Hindi", true) || it.channel.genresCsv.contains("Hindi", true) || !it.channel.language.equals("English", true))
        }.sortedWith(
            compareByDescending<ChannelWithPrograms> { it.channel.isFeatured }
                .thenByDescending { it.channel.ratingScore }
        )
        val englishLive = combinedLiveTvDirectory.filter {
            it.channel.countryCode.lowercase() in setOf("gb", "us", "ca", "au") ||
                it.channel.language.contains("English", true)
        }.sortedWith(
            compareByDescending<ChannelWithPrograms> { it.channel.isFeatured }
                .thenByDescending { it.channel.ratingScore }
        )
        val verifiedRegionalLiveTv = buildList<ChannelWithPrograms> {
            val maxLen = maxOf(nepaliLive.size, hindiLive.size, englishLive.size).coerceAtMost(12)
            for (idx in 0 until maxLen) {
                nepaliLive.getOrNull(idx)?.let { if (none { ex -> ex.channel.id == it.channel.id }) add(it) }
                hindiLive.getOrNull(idx)?.let { if (none { ex -> ex.channel.id == it.channel.id }) add(it) }
                englishLive.getOrNull(idx)?.let { if (none { ex -> ex.channel.id == it.channel.id }) add(it) }
            }
            if (size < 18) {
                combinedLiveTvDirectory.forEach { cand ->
                    if (size < 24 && none { ex -> ex.channel.id == cand.channel.id }) add(cand)
                }
            }
        }

        val kidsSafeChannels = allChannels
            .filter { DiscoveryHelpers.isSafeForKidsCorner(it.channel) }
            .sortedByDescending { scoreOf(it) }

        BaseCatalogSnapshot(
            mergedPrefs = mergedPrefs,
            programs = programs,
            epgSourceLabel = epgSourceLabel,
            studioItems = studioItems,
            allChannels = allChannels,
            featureVodOnly = featureVodOnly,
            playableMovies = playableMovies,
            youtubeChannels = sortedYoutube,
            tiktokShorts = tiktok,
            combinedLiveTvDirectory = combinedLiveTvDirectory,
            newsLiveChannels = newsLiveChannels,
            liveTvCountryCounts = liveTvCountryCounts,
            liveTvGenreGroups = liveTvGenreGroups,
            sportsChannels = sportsChannels,
            rankedRadioChannels = rankedRadioChannels,
            radioCountryBuckets = radioCountryBuckets,
            rankedPodcastChannels = rankedPodcastChannels,
            podcastTopicCounts = podcastTopicCounts,
            rankedCartoonsChannels = rankedCartoonsChannels,
            featuredChannels = featured,
            favoriteChannels = favorites,
            favoriteIdSet = favoriteIdSet,
            seriesGroups = series,
            liveNowHighlights = liveNowHighlights,
            scoreMap = scoreMap,
            topLatestContent = topLatestContent,
            topRatedTrendingBalanced = topRatedTrendingBalanced,
            thrillerSeriesGroups = thrillerSeriesGroups,
            verifiedRegionalLiveTv = verifiedRegionalLiveTv,
            kidsSafeChannels = kidsSafeChannels,
            isGlobalAdmin = cloud.isAdmin,
            nowMs = now
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    val uiState: StateFlow<OttMainUiState> = combine(
        baseCatalogFlow,
        filtersState,
        discoveryState,
        localLibraryBundleFlow,
        playbackExtrasBundleFlow
    ) { snapshot, filters, discovery, library, extras ->
        if (snapshot == null) {
            return@combine OttMainUiState(
                countries = repository.countries,
                filters = filters,
                discovery = discovery,
                currentUserId = currentUserId,
                currentUserEmail = currentUserEmail,
                isBootstrappedAdmin = isBootstrappedAdmin,
                isGlobalAdmin = isBootstrappedAdmin,
                isDemoMode = isDemoMode,
                isGuestMode = isGuestMode,
                curatedCatalog = curatedCatalogData,
                curatedTrendingMovies = CuratedNepaliAndTrending.buildBalancedTrendingCurated(
                    curatedCatalogData,
                    maxItems = 24
                ),
                megaCatalog = extras.megaCatalog,
                monetization = extras.monetization,
                releaseRadarItems = extras.community.releaseRadar,
                communityReviews = extras.community.reviews,
                reviewAggregates = extras.community.reviewAggregates,
                studyGroups = extras.community.studyGroups,
                selectedStudyGroupId = extras.community.selectedStudyGroupId,
                activeStudyMembers = extras.community.activeStudyMembers,
                activeStudyNotes = extras.community.activeStudyNotes
            )
        }

        val mergedPrefs = snapshot.mergedPrefs
        val userGenres = mergedPrefs.preferredGenres
        val allChannels = snapshot.allChannels
        val playableMovies = snapshot.playableMovies
        val youtube = snapshot.youtubeChannels
        val tiktok = snapshot.tiktokShorts
        val liveTv = snapshot.combinedLiveTvDirectory
        val scoreMap = snapshot.scoreMap

        fun scoreOf(item: ChannelWithPrograms): Double =
            scoreMap[item.channel.id] ?: DiscoveryHelpers.popularityScore(item.channel, item.currentProgram != null)

        val sortCatalog: (List<ChannelWithPrograms>) -> List<ChannelWithPrograms> = { list ->
            val eraPriority: (ChannelEntity, CatalogSortOption) -> Int = { ch, option ->
                val is90s = DecadeEraFilter.ERA_90S.matches(ch.releaseYear, ch.name, ch.description, ch.genresCsv)
                val is2000s = DecadeEraFilter.ERA_2000S.matches(ch.releaseYear, ch.name, ch.description, ch.genresCsv)
                val isModern = DecadeEraFilter.MODERN.matches(ch.releaseYear, ch.name, ch.description, ch.genresCsv)
                val isClassic = DecadeEraFilter.CLASSIC_VAULT.matches(ch.releaseYear, ch.name, ch.description, ch.genresCsv)
                when (option) {
                    CatalogSortOption.ERA_90S_FIRST -> when {
                        is90s -> 0; is2000s -> 1; isClassic -> 2; isModern -> 3; else -> 4
                    }
                    CatalogSortOption.ERA_2000S_FIRST -> when {
                        is2000s -> 0; is90s -> 1; isModern -> 2; isClassic -> 3; else -> 4
                    }
                    CatalogSortOption.MODERN_HITS_FIRST -> when {
                        isModern -> 0; is2000s -> 1; is90s -> 2; isClassic -> 3; else -> 4
                    }
                    CatalogSortOption.CLASSIC_FIRST -> when {
                        isClassic -> 0; is90s -> 1; is2000s -> 2; isModern -> 3; else -> 4
                    }
                    else -> 0
                }
            }
            when (filters.vodSortOption) {
                CatalogSortOption.TOP_RATED -> list.sortedWith(
                    compareByDescending<ChannelWithPrograms> { scoreOf(it) }
                        .thenByDescending { it.channel.imdbRating }
                        .thenByDescending { it.channel.ratingScore }
                )
                CatalogSortOption.ERA_90S_FIRST,
                CatalogSortOption.ERA_2000S_FIRST,
                CatalogSortOption.MODERN_HITS_FIRST,
                CatalogSortOption.CLASSIC_FIRST -> list.sortedWith(
                    compareBy<ChannelWithPrograms> { eraPriority(it.channel, filters.vodSortOption) }
                        .thenByDescending { scoreOf(it) }
                        .thenByDescending { it.channel.releaseYear }
                )
                CatalogSortOption.BEST_QUALITY -> list.sortedWith(
                    compareByDescending<ChannelWithPrograms> { GenreCatalog.qualityRank(it.channel.qualityLabel) }
                        .thenByDescending { scoreOf(it) }
                )
                CatalogSortOption.NEWEST -> list.sortedWith(
                    compareByDescending<ChannelWithPrograms> { it.channel.releaseYear }
                        .thenByDescending { scoreOf(it) }
                )
                CatalogSortOption.OLDEST -> list.sortedWith(
                    compareBy<ChannelWithPrograms> { if (it.channel.releaseYear > 0) it.channel.releaseYear else Int.MAX_VALUE }
                        .thenBy { it.channel.name.lowercase() }
                )
                CatalogSortOption.TITLE_ASC -> list.sortedBy { it.channel.name.lowercase() }
                CatalogSortOption.TITLE_DESC -> list.sortedByDescending { it.channel.name.lowercase() }
                CatalogSortOption.FEATURED -> list.sortedWith(
                    compareByDescending<ChannelWithPrograms> { it.channel.isFeatured }
                        .thenByDescending { scoreOf(it) }
                )
            }
        }

        val prioritizePreferred: (List<ChannelWithPrograms>) -> List<ChannelWithPrograms> = { preSorted ->
            val sorted = if (filters.vodSortOption == CatalogSortOption.TOP_RATED) preSorted else sortCatalog(preSorted)
            if (userGenres.isEmpty()) {
                sorted
            } else {
                val (preferred, rest) = sorted.partition {
                    GenreCatalog.matchesAnyPreferredGenre(it.channel, userGenres)
                }
                preferred + rest
            }
        }

        val categoryMatches: (ChannelEntity) -> Boolean = { ch ->
            filters.selectedCategory.equals("All", ignoreCase = true) ||
                GenreCatalog.matchesGenre(ch, filters.selectedCategory)
        }

        val eraMatches: (ChannelEntity) -> Boolean = { ch ->
            filters.selectedDecadeEra.matches(ch.releaseYear, ch.name, ch.description, ch.genresCsv)
        }

        val personalizedVod = prioritizePreferred(snapshot.featureVodOnly)
            .filter { categoryMatches(it.channel) && eraMatches(it.channel) }
        val personalizedYoutube = prioritizePreferred(youtube)
            .filter { categoryMatches(it.channel) && eraMatches(it.channel) }

        val sortedMoviesForFilter = if (filters.vodSortOption == CatalogSortOption.TOP_RATED) {
            playableMovies
        } else {
            sortCatalog(playableMovies)
        }

        val hasActiveVodFilter = !filters.selectedVodGenre.equals("All", true) ||
            mergedPrefs.hdOnlyVodFilter ||
            filters.selectedVodEras.isNotEmpty() ||
            filters.selectedDecadeEra != DecadeEraFilter.ALL ||
            filters.selectedCinemaIndustry != CinemaIndustryFilter.ALL ||
            filters.selectedCinemaMood != CinemaMoodFilter.ALL

        val filteredVod = if (!hasActiveVodFilter) {
            sortedMoviesForFilter
        } else {
            sortedMoviesForFilter.filter { item ->
                val ch = item.channel
                val matchesGenre = when {
                    filters.selectedVodGenre.equals("All", true) -> true
                    filters.selectedVodGenre.equals("For You", true) ->
                        userGenres.isEmpty() || GenreCatalog.matchesAnyPreferredGenre(ch, userGenres)
                    else -> GenreCatalog.matchesGenre(ch, filters.selectedVodGenre)
                }
                val matchesHd = !mergedPrefs.hdOnlyVodFilter || GenreCatalog.isHighDefinition(ch.qualityLabel)
                val matchesMultiEra = DiscoveryHelpers.matchesSelectedEras(
                    ch,
                    filters.selectedVodEras,
                    filters.selectedDecadeEra
                )
                val matchesIndustry = DiscoveryHelpers.matchesCinemaIndustry(ch, filters.selectedCinemaIndustry)
                val matchesMood = DiscoveryHelpers.matchesCinemaMood(ch, filters.selectedCinemaMood)
                matchesGenre && matchesHd && matchesMultiEra && matchesIndustry && matchesMood
            }
        }

        val sortedYoutubeForFilter = if (filters.vodSortOption == CatalogSortOption.TOP_RATED) {
            youtube
        } else {
            sortCatalog(youtube)
        }

        val filteredYoutube = sortedYoutubeForFilter.filter { item ->
            val ch = item.channel
            val matchesGenre = when {
                filters.selectedYoutubeGenre.equals("All", true) -> true
                filters.selectedYoutubeGenre.equals("For You", true) ->
                    userGenres.isEmpty() || GenreCatalog.matchesAnyPreferredGenre(ch, userGenres)
                else -> GenreCatalog.matchesGenre(ch, filters.selectedYoutubeGenre)
            }
            val matchesHd = !mergedPrefs.hdOnlyVodFilter || GenreCatalog.isHighDefinition(ch.qualityLabel)
            matchesGenre && matchesHd && eraMatches(ch)
        }

        val filtered = when (filters.selectedSourceType) {
            ContentSourceType.VOD -> filteredVod
            ContentSourceType.YOUTUBE -> filteredYoutube
            ContentSourceType.RADIO_FM -> snapshot.rankedRadioChannels.filter { categoryMatches(it.channel) }
            ContentSourceType.PODCAST -> snapshot.rankedPodcastChannels.filter { categoryMatches(it.channel) }
            ContentSourceType.TIKTOK -> tiktok.filter { item ->
                val ch = item.channel
                categoryMatches(ch) && (!mergedPrefs.verifiedOnlyFilter || ch.verificationStatus == VerificationStatus.VERIFIED.name)
            }
            ContentSourceType.LIVE_TV -> liveTv.filter { item ->
                val ch = item.channel
                val matchesCountry = filters.selectedCountryCode == "ALL" ||
                    ch.countryCode.equals(filters.selectedCountryCode, ignoreCase = true)
                val matchesVerified = !mergedPrefs.verifiedOnlyFilter ||
                    ch.verificationStatus == VerificationStatus.VERIFIED.name
                matchesCountry && categoryMatches(ch) && matchesVerified
            }
            null -> {
                (snapshot.featureVodOnly + youtube + tiktok).filter { item ->
                    val ch = item.channel
                    val matchesVerified = !mergedPrefs.verifiedOnlyFilter ||
                        ch.verificationStatus == VerificationStatus.VERIFIED.name
                    categoryMatches(ch) && eraMatches(ch) && matchesVerified
                }
            }
        }

        val query = filters.searchQuery.trim()
        val searchMatches = if (query.isEmpty()) {
            allChannels
        } else {
            allChannels.filter { item ->
                val ch = item.channel
                ch.name.contains(query, ignoreCase = true) ||
                    ch.countryName.contains(query, ignoreCase = true) ||
                    ch.category.contains(query, ignoreCase = true) ||
                    ch.genresCsv.contains(query, ignoreCase = true) ||
                    ch.language.contains(query, ignoreCase = true) ||
                    ch.creatorHandle.contains(query, ignoreCase = true) ||
                    ch.contentType.label.contains(query, ignoreCase = true) ||
                    ch.description.contains(query, ignoreCase = true) ||
                    (item.currentProgram?.title?.contains(query, ignoreCase = true) == true)
            }
        }

        val playableMovieSearchResults = if (query.isEmpty()) {
            playableMovies
        } else {
            playableMovies.filter { item ->
                val ch = item.channel
                ch.name.contains(query, ignoreCase = true) ||
                    ch.category.contains(query, ignoreCase = true) ||
                    ch.genresCsv.contains(query, ignoreCase = true) ||
                    ch.language.contains(query, ignoreCase = true) ||
                    ch.description.contains(query, ignoreCase = true) ||
                    ch.releaseYear.toString() == query ||
                    ch.countryName.contains(query, ignoreCase = true)
            }
        }

        val sourceAndCountryScopedLiveTv = if (
            filters.selectedCountryCode == "ALL" &&
            filters.liveTvSourceFilter == LiveTvSourceFilter.ALL &&
            !mergedPrefs.verifiedOnlyFilter
        ) {
            liveTv
        } else {
            liveTv.filter { item ->
                val ch = item.channel
                val matchesCountry = filters.selectedCountryCode == "ALL" ||
                    ch.countryCode.equals(filters.selectedCountryCode, ignoreCase = true)
                val matchesSource = DiscoveryHelpers.matchesLiveTvSource(ch, filters.liveTvSourceFilter)
                val matchesVerified = !mergedPrefs.verifiedOnlyFilter ||
                    ch.verificationStatus == VerificationStatus.VERIFIED.name
                matchesCountry && matchesSource && matchesVerified
            }
        }

        val liveTvCategoryCounts = if (
            filters.selectedCountryCode == "ALL" &&
            filters.liveTvSourceFilter == LiveTvSourceFilter.ALL &&
            !mergedPrefs.verifiedOnlyFilter
        ) {
            buildMap {
                put("All", liveTv.size)
                snapshot.liveTvGenreGroups.forEach { (genre, list) -> put(genre, list.size) }
            }
        } else {
            LiveTvPrimaryGenre.entries.associate { genre ->
                val count = if (genre == LiveTvPrimaryGenre.ALL) {
                    sourceAndCountryScopedLiveTv.size
                } else {
                    sourceAndCountryScopedLiveTv.count {
                        DiscoveryHelpers.matchesLiveTvCategory(it.channel, genre.matchCategory)
                    }
                }
                genre.matchCategory to count
            }
        }

        val liveTvGridChannels = if (
            filters.selectedCategory.equals("All", ignoreCase = true) &&
            filters.liveTvSearchQuery.isBlank()
        ) {
            sourceAndCountryScopedLiveTv
        } else {
            sourceAndCountryScopedLiveTv.filter { item ->
                DiscoveryHelpers.matchesLiveTvCategory(item.channel, filters.selectedCategory) &&
                    DiscoveryHelpers.matchesLiveTvSearch(
                        item.channel,
                        filters.liveTvSearchQuery,
                        item.currentProgram?.title
                    )
            }
        }

        val continueWatching = library.history.filter { !it.completed }
        val userRatingsMap = library.ratings.associate { it.streamId to it.rating.toInt() }

        val curatedRankedMatches = curatedCatalogData.rankedMoviesFor(
            genre = filters.selectedCuratedGenre,
            languageBucket = filters.selectedCuratedLanguage,
            includeSimilar = filters.curatedIncludeSimilar,
            playableOnly = true
        )
        val curatedSearchMatches = curatedCatalogData.search(
            query = query,
            limit = 60,
            playableOnly = true
        )

        val syncedDiscovery = if (discovery.discoveredResults.isEmpty()) {
            discovery
        } else {
            discovery.copy(
                discoveredResults = discovery.discoveredResults.map { ch ->
                    ch.copy(isFavorite = ch.id in snapshot.favoriteIdSet)
                }
            )
        }

        val curatedTrendingMovies = CuratedNepaliAndTrending.buildBalancedTrendingCurated(
            curatedCatalogData,
            maxItems = 24
        )

        val seriesHeroLeads = snapshot.thrillerSeriesGroups
            .mapNotNull { it.episodes.minByOrNull { ep -> ep.channel.episodeNumber.coerceAtLeast(1) } }
            .take(12)
        val weeklySpotlight = WeeklyHeroEngine.selectWeeklySpotlight(
            candidates = (snapshot.topRatedTrendingBalanced +
                playableMovies.take(80) +
                seriesHeroLeads +
                snapshot.featuredChannels.filter { it.channel.contentType != ContentSourceType.LIVE_TV })
                .distinctBy { it.channel.id },
            selectedCategory = filters.selectedCategory,
            selectedEra = filters.selectedDecadeEra,
            epochMs = snapshot.nowMs
        )

        OttMainUiState(
            allChannels = allChannels,
            filteredChannels = filtered,
            featuredChannels = snapshot.featuredChannels,
            liveTvChannels = liveTv,
            liveTvGridChannels = liveTvGridChannels,
            newsLiveChannels = snapshot.newsLiveChannels,
            totalLiveTvDirectoryCount = liveTv.size,
            liveTvCategoryCounts = liveTvCategoryCounts,
            sportsChannels = snapshot.sportsChannels,
            youtubeChannels = youtube,
            vodChannels = snapshot.featureVodOnly,
            playableMovies = playableMovies,
            playableMovieSearchResults = playableMovieSearchResults,
            personalizedVod = personalizedVod,
            personalizedYoutube = personalizedYoutube,
            filteredVodChannels = filteredVod,
            filteredYoutubeChannels = filteredYoutube,
            tiktokShorts = tiktok,
            favoriteChannels = snapshot.favoriteChannels,
            searchResults = searchMatches,
            studioStreams = snapshot.studioItems,
            epgPrograms = snapshot.programs,
            countries = repository.countries,
            preferredGenres = userGenres,
            preferences = mergedPrefs,
            filters = filters,
            discovery = syncedDiscovery,
            currentUserId = currentUserId,
            currentUserEmail = currentUserEmail,
            isGlobalAdmin = snapshot.isGlobalAdmin,
            isBootstrappedAdmin = isBootstrappedAdmin,
            isDemoMode = isDemoMode,
            isGuestMode = isGuestMode,
            isLoaded = true,
            continueWatching = continueWatching,
            watchHistory = library.history,
            seriesGroups = snapshot.seriesGroups,
            watchlists = library.watchlists,
            userRatings = userRatingsMap,
            sleepTimerRemainingMs = extras.sleepTimerRemainingMs,
            sleepTimerPresetMinutes = extras.sleepTimerPresetMinutes,
            sleepTimerEndOfEpisode = extras.sleepTimerEndOfEpisode,
            sleepTimerPausedNotice = extras.sleepTimerPausedNotice,
            isSyncingXmltv = extras.isSyncingXmltv,
            epgSourceLabel = snapshot.epgSourceLabel,
            aiFinderState = extras.aiFinderState,
            curatedCatalog = curatedCatalogData,
            filteredCuratedMovies = curatedRankedMatches,
            curatedSearchResults = curatedSearchMatches,
            liveNowHighlights = snapshot.liveNowHighlights,
            radioChannels = snapshot.rankedRadioChannels,
            podcastEpisodeChannels = snapshot.rankedPodcastChannels,
            cartoonsChannels = snapshot.rankedCartoonsChannels,
            weeklySpotlight = weeklySpotlight,
            megaCatalog = extras.megaCatalog,
            monetization = extras.monetization,
            liveTvCountryCounts = snapshot.liveTvCountryCounts,
            liveTvGenreGroups = snapshot.liveTvGenreGroups,
            radioCountryBuckets = snapshot.radioCountryBuckets,
            podcastTopicCounts = snapshot.podcastTopicCounts,
            topLatestContent = snapshot.topLatestContent,
            topRatedTrendingBalanced = snapshot.topRatedTrendingBalanced,
            thrillerSeriesGroups = snapshot.thrillerSeriesGroups,
            curatedTrendingMovies = curatedTrendingMovies,
            verifiedRegionalLiveTv = snapshot.verifiedRegionalLiveTv,
            kidsSafeChannels = snapshot.kidsSafeChannels,
            releaseRadarItems = extras.community.releaseRadar,
            recentPositiveMovies = playableMovies.filter { item ->
                item.channel.resolvedPositivePct >= 80 ||
                    item.channel.editorialSlot.equals(EditorialSlot.RECENT_POSITIVE.name, ignoreCase = true)
            }.sortedWith(
                compareByDescending<ChannelWithPrograms> {
                    it.channel.editorialSlot.equals(EditorialSlot.RECENT_POSITIVE.name, ignoreCase = true)
                }.thenByDescending { it.channel.releaseYear }
                    .thenByDescending { it.channel.resolvedPositivePct }
            ).take(20),
            openStudyCourses = allChannels.filter { item ->
                val ch = item.channel
                ch.editorialSlot.equals(EditorialSlot.STUDY_FEATURED.name, ignoreCase = true) ||
                    ch.category.contains("Study", ignoreCase = true) ||
                    ch.genresCsv.contains("Study", ignoreCase = true) ||
                    ch.sourceOrigin.contains("MIT", ignoreCase = true) ||
                    ch.sourceOrigin.contains("NPTEL", ignoreCase = true) ||
                    ch.sourceOrigin.contains("NASA", ignoreCase = true)
            }.distinctBy { it.channel.id }.take(20),
            communityReviews = extras.community.reviews,
            reviewAggregates = extras.community.reviewAggregates,
            studyGroups = extras.community.studyGroups,
            selectedStudyGroupId = extras.community.selectedStudyGroupId,
            activeStudyMembers = extras.community.activeStudyMembers,
            activeStudyNotes = extras.community.activeStudyNotes,
            habitStats = DailyHabitStats(
                currentStreakDays = mergedPrefs.currentStreakDays,
                longestStreakDays = mergedPrefs.longestStreakDays,
                lastActiveDateIso = mergedPrefs.lastActiveDateIso,
                streakFreezeAvailable = mergedPrefs.streakFreezeAvailable,
                dailyActiveMinutes = mergedPrefs.dailyActiveMinutes
            )
        )
    }.flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = OttMainUiState(
                countries = repository.countries,
                currentUserId = currentUserId,
                currentUserEmail = currentUserEmail,
                isBootstrappedAdmin = isBootstrappedAdmin,
                isGlobalAdmin = isBootstrappedAdmin,
                isDemoMode = isDemoMode,
                isGuestMode = isGuestMode
            )
        )

    init {
        playerManager.onStreamHostUnreachable = null
        playerManager.onAutoBackupChannelNeeded = { failedChannel, reason ->
            triggerAutoBackupSwitch(failedChannel, reason)
        }
        playerManager.onMediaEnded = { endedChannel ->
            recordCompletedPlayback(endedChannel.id)
            if (sleepTimerEndOfEpisodeFlow.value) {
                sleepTimerEndOfEpisodeFlow.value = false
                sleepTimerPresetMinutesFlow.value = null
                playerManager.pausePlayback()
                playerManager.setPlayerVolume(1.0f)
                sleepTimerPausedNoticeFlow.value = true
            } else {
                advanceAudioStoryQueue(endedChannel)
            }
        }
        playerManager.onSkipToNext = {
            playerManager.state.value.activeChannel?.let { advanceAudioStoryQueue(it) }
        }
        playerManager.onSkipToPrevious = {
            rewindAudioStoryQueue()
        }
        playerManager.startNetworkMonitoring()
        viewModelScope.launch {
            val online = playerManager.hasActiveNetwork()
            if (online && !isDemoMode) {
                viewModelScope.launch(Dispatchers.IO) {
                    runCatching { otaShardSyncService.syncChangedShards() }
                }
            }
            val prefs = preferencesRepository.preferencesFlow.first()
            playerManager.setDataSaverMode(prefs.dataSaverEnabled)
            val currentDbCount = withContext(Dispatchers.IO) { repository.channelCount() }
            val needsBundledSeed = currentDbCount < 1000 || prefs.bundledCatalogSeedVersion < 5
            val bundledCatalog = if (needsBundledSeed) {
                withContext(Dispatchers.IO) {
                    BundledCatalogLoader.loadFromAssets(getApplication())
                }
            } else {
                emptyList()
            }
            repository.ensureSeededAndFresh(
                isNetworkAvailable = online,
                extraBundledCatalog = bundledCatalog
            )
            if (needsBundledSeed) {
                preferencesRepository.setBundledCatalogSeedVersion(5)
            }
            refreshCacheMetrics()
            launch {
                val bundle = runCatching { globalFreeMediaService.fetchLiveDiscoveryBundle() }.getOrNull()
                if (bundle != null) {
                    if (bundle.openCoursesAndVaults.isNotEmpty()) {
                        repository.bulkUpsertDiscoveredCatalog(bundle.openCoursesAndVaults)
                    }
                    if (bundle.releaseRadar.isNotEmpty()) {
                        releaseRadarFlow.value = bundle.releaseRadar
                    }
                    if (bundle.starterStudyRooms.isNotEmpty()) {
                        starterStudyRoomsFlow.value = bundle.starterStudyRooms
                    }
                    if (bundle.starterReviews.isNotEmpty()) {
                        starterReviewsFlow.value = bundle.starterReviews
                    }
                }
            }
            launch {
                recordHabitSessionMinutes(1)
            }
            if (online) {
                val shouldAutoCrawl = !prefs.dataSaverEnabled || !playerManager.isMeteredNetwork()
                if (shouldAutoCrawl) {
                    megaCatalogCoordinator.syncAllPillarsAsync(
                        scope = viewModelScope,
                        repository = repository,
                        isNetworkAvailable = true
                    )
                }
            }
        }
        if (!bypassCloudSync) {
            viewModelScope.launch {
                launch {
                    firestoreRepository.observeWatchHistory(currentUserId).catch { }.collect { cloudHistory ->
                        repository.mergeCloudWatchHistory(cloudHistory.map { it.toEntity() })
                    }
                }
                launch {
                    firestoreRepository.observeWatchlists(currentUserId).catch { }.collect { cloudLists ->
                        repository.mergeCloudWatchlists(cloudLists.map { it.toEntity() })
                    }
                }
                launch {
                    firestoreRepository.observeUserRatings(currentUserId).catch { }.collect { cloudRatings ->
                        repository.mergeCloudRatings(cloudRatings.map { it.toEntity() })
                    }
                }
                launch {
                    val prefs = preferencesRepository.preferencesFlow.first()
                    if (prefs.pendingGuestFavoriteIds.isNotEmpty()) {
                        val localById = repository.channelsWithProgramsFlow.first().associateBy { it.channel.id }
                        prefs.pendingGuestFavoriteIds.forEach { streamId ->
                            val ch = localById[streamId]?.channel ?: repository.getChannelById(streamId)
                            firestoreRepository.setCloudFavorite(
                                uid = currentUserId,
                                streamId = streamId,
                                sourceType = ch?.contentType ?: ContentSourceType.LIVE_TV,
                                title = ch?.name ?: "Saved Stream",
                                favorite = true
                            )
                        }
                        preferencesRepository.clearPendingGuestFavoriteIds()
                    }
                    if (prefs.pendingGuestWatchlistIds.isNotEmpty()) {
                        val localLists = repository.watchlistsFlow.first()
                        prefs.pendingGuestWatchlistIds.forEach { wlId ->
                            localLists.firstOrNull { it.id == wlId }?.let { localList ->
                                firestoreRepository.saveWatchlist(currentUserId, localList)
                            }
                        }
                        preferencesRepository.clearPendingGuestWatchlistIds()
                    }
                }
            }
        }
    }

    override fun onCleared() {
        adCoordinator.destroy()
        playerManager.disconnect()
        super.onCleared()
    }

    fun selectSourceFilter(sourceType: ContentSourceType?) {
        val mappedSection = when (sourceType) {
            ContentSourceType.LIVE_TV -> HomeSection.LIVE_TV
            ContentSourceType.VOD -> HomeSection.MOVIES
            ContentSourceType.YOUTUBE -> HomeSection.YOUTUBE
            ContentSourceType.TIKTOK -> HomeSection.SHORTS
            ContentSourceType.RADIO_FM, ContentSourceType.PODCAST -> HomeSection.AUDIO_HUB
            null -> HomeSection.FRONT_PAGE
        }
        filtersState.update {
            it.copy(
                selectedSourceType = sourceType,
                selectedHomeSection = mappedSection
            )
        }
    }

    private fun rememberCombinedLiveTv(
        dbLiveTv: List<ChannelWithPrograms>,
        indexedM3uSnapshot: List<ChannelEntity>,
        favoriteIdSet: Set<String>
    ): List<ChannelWithPrograms> {
        if (indexedM3uSnapshot.isEmpty()) return dbLiveTv
        val combined = ArrayList<ChannelWithPrograms>(dbLiveTv.size + indexedM3uSnapshot.size)
        val seenIds = HashSet<String>(dbLiveTv.size + indexedM3uSnapshot.size)
        val seenUrls = HashSet<String>(dbLiveTv.size + indexedM3uSnapshot.size)
        dbLiveTv.forEach { item ->
            combined.add(item)
            seenIds.add(item.channel.id)
            seenUrls.add(item.channel.streamUrl.trim().lowercase())
        }
        indexedM3uSnapshot.forEach { raw ->
            if (raw.contentType == ContentSourceType.LIVE_TV &&
                raw.verificationStatus != VerificationStatus.UNREACHABLE.name &&
                seenIds.add(raw.id) &&
                seenUrls.add(raw.streamUrl.trim().lowercase())
            ) {
                val synced = if ((raw.id in favoriteIdSet) == raw.isFavorite) {
                    raw
                } else {
                    raw.copy(isFavorite = raw.id in favoriteIdSet)
                }
                combined.add(ChannelWithPrograms(synced, null, null))
            }
        }
        return combined
    }

    fun selectDecadeEra(era: DecadeEraFilter) {
        filtersState.update {
            it.copy(
                selectedDecadeEra = era,
                selectedVodEras = if (era == DecadeEraFilter.ALL) emptySet() else setOf(era)
            )
        }
    }

    fun toggleVodEraFilter(era: DecadeEraFilter) {
        filtersState.update { state ->
            if (era == DecadeEraFilter.ALL) {
                state.copy(selectedVodEras = emptySet(), selectedDecadeEra = DecadeEraFilter.ALL)
            } else {
                val current = state.selectedVodEras.toMutableSet()
                if (!current.add(era)) {
                    current.remove(era)
                }
                val nextSingle = if (current.size == 1) current.first() else DecadeEraFilter.ALL
                state.copy(selectedVodEras = current, selectedDecadeEra = nextSingle)
            }
        }
    }

    fun selectCinemaIndustry(industry: CinemaIndustryFilter) {
        filtersState.update { it.copy(selectedCinemaIndustry = industry) }
    }

    fun selectCinemaMood(mood: CinemaMoodFilter) {
        filtersState.update { it.copy(selectedCinemaMood = mood) }
    }

    fun resetVodBrowserFilters() {
        filtersState.update {
            it.copy(
                selectedVodGenre = "All",
                selectedYoutubeGenre = "All",
                selectedDecadeEra = DecadeEraFilter.ALL,
                selectedVodEras = emptySet(),
                selectedCinemaIndustry = CinemaIndustryFilter.ALL,
                selectedCinemaMood = CinemaMoodFilter.ALL
            )
        }
        setHdOnlyVodFilter(false)
    }

    fun selectLiveTvSourceFilter(filter: LiveTvSourceFilter) {
        filtersState.update { it.copy(liveTvSourceFilter = filter) }
    }

    fun updateLiveTvSearchQuery(query: String) {
        filtersState.update { it.copy(liveTvSearchQuery = query) }
    }

    fun loadFullLiveTvFastDirectory() {
        if (discoveryState.value.isIndexing) return
        if (!playerManager.hasActiveNetwork()) {
            discoveryState.update {
                it.copy(errorMessage = "Offline mode: reconnect to load the 10,000+ FAST M3U directory.")
            }
            return
        }
        viewModelScope.launch {
            discoveryState.update {
                it.copy(
                    isIndexing = true,
                    errorMessage = null,
                    statusMessage = "Syncing 10,000+ LyngSat & Global FAST broadcasts..."
                )
            }
            val result = m3uDiscoveryService.loadExpandedFastDirectory()
            discoveryState.update {
                it.copy(
                    isIndexing = false,
                    loadedSourceIds = m3uDiscoveryService.loadedSourceIds(),
                    totalIndexedStreams = result.totalIndexedCount,
                    statusMessage = if (result.errorMessage == null) {
                        "Indexed ${result.totalIndexedCount} live FAST channels into SauraTV Live TV"
                    } else null,
                    errorMessage = result.errorMessage
                )
            }
            refreshDiscoveredSearchResults(filtersState.value.searchQuery)
        }
    }

    fun refreshMegaCatalog() {
        megaCatalogCoordinator.syncAllPillarsAsync(
            scope = viewModelScope,
            repository = repository,
            isNetworkAvailable = playerManager.hasActiveNetwork(),
            force = true
        )
    }

    fun searchLiveRadioStations(query: String = "", countryCode: String = "", tag: String = "") {
        viewModelScope.launch {
            megaCatalogCoordinator.searchLiveRadioAndCache(
                query = query,
                countryCode = countryCode,
                tag = tag,
                repository = repository
            )
        }
    }

    fun searchPodcasts(term: String, country: String = "IN") {
        viewModelScope.launch {
            megaCatalogCoordinator.searchPodcastShows(term = term, country = country)
        }
    }

    fun selectPodcastShow(show: PodcastShow) {
        viewModelScope.launch {
            megaCatalogCoordinator.selectAndLoadPodcastShow(show = show, repository = repository)
        }
    }

    fun clearSelectedPodcastShow() {
        megaCatalogCoordinator.clearSelectedPodcastShow()
    }

    fun loadMoreArchiveMoviesForGenre(genre: String, page: Int) {
        if (!playerManager.hasActiveNetwork()) return
        viewModelScope.launch(Dispatchers.IO) {
            val summary = archiveVodDiscoveryService.discoverByGenre(genre, rows = 18, page = page)
            if (summary.fetchedItems.isNotEmpty()) {
                val published = summary.fetchedItems.map {
                    it.copy(
                        isPublished = true,
                        verificationStatus = VerificationStatus.VERIFIED.name
                    )
                }
                repository.bulkUpsertDiscoveredCatalog(published)
            }
        }
    }

    fun selectHomeSection(
        section: HomeSection,
        curatedGenre: String? = null,
        curatedLanguage: String? = null
    ) {
        val mappedSource = when (section) {
            HomeSection.LIVE_TV, HomeSection.NEWS -> ContentSourceType.LIVE_TV
            HomeSection.MOVIES -> ContentSourceType.VOD
            HomeSection.YOUTUBE -> ContentSourceType.YOUTUBE
            HomeSection.SHORTS -> ContentSourceType.TIKTOK
            HomeSection.AUDIO_HUB -> ContentSourceType.RADIO_FM
            else -> null
        }
        filtersState.update {
            it.copy(
                selectedHomeSection = section,
                selectedSourceType = mappedSource,
                selectedCuratedGenre = curatedGenre ?: it.selectedCuratedGenre,
                selectedCuratedLanguage = curatedLanguage ?: it.selectedCuratedLanguage
            )
        }
        if ((section == HomeSection.LIVE_TV || section == HomeSection.NEWS) &&
            m3uDiscoveryService.totalIndexedCount() == 0 &&
            playerManager.hasActiveNetwork()
        ) {
            loadFullLiveTvFastDirectory()
        }
    }

    fun selectCuratedGenre(genre: String) {
        filtersState.update { it.copy(selectedCuratedGenre = genre) }
    }

    fun selectCuratedLanguage(languageBucket: String) {
        filtersState.update { it.copy(selectedCuratedLanguage = languageBucket) }
    }

    fun toggleCuratedIncludeSimilar() {
        filtersState.update { it.copy(curatedIncludeSimilar = !it.curatedIncludeSimilar) }
    }

    fun selectCountry(countryCode: String) {
        filtersState.update { it.copy(selectedCountryCode = countryCode) }
        if (countryCode != "ALL") {
            val existingCount = uiState.value.liveTvCountryCounts[countryCode.lowercase()] ?: 0
            if (existingCount <= 3) {
                val country = repository.countries.firstOrNull {
                    it.code.equals(countryCode, ignoreCase = true)
                }
                if (country != null) {
                    syncCountry(country)
                }
            }
        }
    }

    fun selectCategory(category: String) {
        if (filtersState.value.selectedHomeSection == HomeSection.FRONT_PAGE &&
            category.equals("Sports", ignoreCase = true)
        ) {
            selectHomeSection(HomeSection.SPORTS)
            return
        }
        filtersState.update { it.copy(selectedCategory = category) }
    }

    fun selectSearchScope(scope: SearchScopeTab) {
        filtersState.update { it.copy(selectedSearchTab = scope) }
    }

    fun loadLiveSportsM3uFeeds() {
        val sportsSource = m3uDiscoveryService.builtInSources.firstOrNull { it.id == "iptv_org_sports" }
            ?: return
        loadBuiltInM3uSource(sportsSource)
    }

    fun updateSearchQuery(query: String) {
        filtersState.update { it.copy(searchQuery = query) }
        m3uSearchJob?.cancel()
        m3uSearchJob = viewModelScope.launch {
            delay(220)
            val trimmed = query.trim()
            if (trimmed.length >= 2 &&
                m3uDiscoveryService.totalIndexedCount() == 0 &&
                !trimmed.startsWith("http", ignoreCase = true) &&
                playerManager.hasActiveNetwork()
            ) {
                discoveryState.update { it.copy(isIndexing = true, errorMessage = null) }
                val res = m3uDiscoveryService.ensureCoreIndexLoaded()
                discoveryState.update {
                    it.copy(
                        isIndexing = false,
                        loadedSourceIds = m3uDiscoveryService.loadedSourceIds(),
                        totalIndexedStreams = res.totalIndexedCount,
                        errorMessage = res.errorMessage
                    )
                }
            }
            refreshDiscoveredSearchResults(trimmed)
        }
    }

    fun loadCoreM3uIndex() {
        if (discoveryState.value.isIndexing) return
        if (!playerManager.hasActiveNetwork()) {
            discoveryState.update {
                it.copy(errorMessage = "Offline mode: reconnect to load live GitHub & IPTV-Org M3U8 indexes.")
            }
            return
        }
        viewModelScope.launch {
            discoveryState.update {
                it.copy(
                    isIndexing = true,
                    errorMessage = null,
                    statusMessage = "Indexing Free-TV & IPTV-Org GitHub playlists..."
                )
            }
            val result = m3uDiscoveryService.ensureCoreIndexLoaded()
            discoveryState.update {
                it.copy(
                    isIndexing = false,
                    loadedSourceIds = m3uDiscoveryService.loadedSourceIds(),
                    totalIndexedStreams = result.totalIndexedCount,
                    statusMessage = if (result.errorMessage == null) {
                        "Indexed ${result.totalIndexedCount} free streams from GitHub repositories"
                    } else null,
                    errorMessage = result.errorMessage
                )
            }
            refreshDiscoveredSearchResults(filtersState.value.searchQuery)
        }
    }

    fun loadBuiltInM3uSource(source: M3uRepoSource) {
        if (discoveryState.value.isIndexing) return
        val alreadyLoaded = source.id in m3uDiscoveryService.loadedSourceIds()
        if (!alreadyLoaded && !playerManager.hasActiveNetwork()) {
            discoveryState.update {
                it.copy(errorMessage = "Offline mode: reconnect to fetch ${source.name}.")
            }
            return
        }
        viewModelScope.launch {
            discoveryState.update {
                it.copy(
                    isIndexing = !alreadyLoaded,
                    selectedSourceFilterId = source.id,
                    errorMessage = null,
                    statusMessage = if (!alreadyLoaded) "Loading ${source.name}..." else null
                )
            }
            val result = m3uDiscoveryService.loadBuiltInSource(source)
            discoveryState.update {
                it.copy(
                    isIndexing = false,
                    loadedSourceIds = m3uDiscoveryService.loadedSourceIds(),
                    totalIndexedStreams = result.totalIndexedCount,
                    statusMessage = if (result.errorMessage == null) {
                        "${source.name}: ${result.discoveredCount} free streams ready"
                    } else null,
                    errorMessage = result.errorMessage
                )
            }
            refreshDiscoveredSearchResults(filtersState.value.searchQuery)
        }
    }

    fun selectM3uSourceFilter(sourceId: String?) {
        discoveryState.update { it.copy(selectedSourceFilterId = sourceId) }
        viewModelScope.launch {
            refreshDiscoveredSearchResults(filtersState.value.searchQuery)
        }
    }

    fun importCustomM3uOrStreamUrl(
        rawInput: String,
        playIfSingle: Boolean = false,
        onPlay: (String) -> Unit = {}
    ) {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) {
            discoveryState.update {
                it.copy(errorMessage = "Paste a GitHub .m3u/.m3u8 URL or direct live stream link.")
            }
            return
        }
        if (!playerManager.hasActiveNetwork()) {
            discoveryState.update {
                it.copy(errorMessage = "Offline mode: internet connection required to fetch remote streams.")
            }
            return
        }
        viewModelScope.launch {
            discoveryState.update {
                it.copy(
                    isIndexing = true,
                    errorMessage = null,
                    statusMessage = "Fetching M3U playlist or stream..."
                )
            }
            val result = m3uDiscoveryService.importPlaylistOrStreamUrl(trimmed)
            discoveryState.update {
                it.copy(
                    isIndexing = false,
                    loadedSourceIds = m3uDiscoveryService.loadedSourceIds(),
                    totalIndexedStreams = result.totalIndexedCount,
                    statusMessage = if (result.errorMessage == null) {
                        "${result.sourceName}: ${result.discoveredCount} stream(s) indexed"
                    } else null,
                    errorMessage = result.errorMessage
                )
            }
            val normalizedUrl = m3uDiscoveryService.normalizeGithubOrPlaylistUrl(trimmed)
            refreshDiscoveredSearchResults(if (result.discoveredCount > 1) "" else normalizedUrl)
            if (playIfSingle && result.discoveredCount == 1 && result.errorMessage == null) {
                val match = m3uDiscoveryService.getAllIndexedSnapshot()
                    .firstOrNull { it.streamUrl == normalizedUrl }
                    ?: discoveryState.value.discoveredResults.firstOrNull()
                if (match != null) {
                    playDiscoveredM3uStream(match, onPlay)
                }
            }
        }
    }

    fun verifyDiscoveredM3uStream(channel: ChannelEntity) {
        if (!playerManager.hasActiveNetwork()) {
            discoveryState.update {
                it.copy(errorMessage = "Offline mode: reconnect to verify stream health.")
            }
            return
        }
        viewModelScope.launch {
            discoveryState.update {
                it.copy(verifyingChannelIds = it.verifyingChannelIds + channel.id, errorMessage = null)
            }
            val report = withContext(Dispatchers.IO) {
                syncService.verifyStreamDeep(channel.streamUrl, channel.contentType)
            }
            val updated = channel.copy(
                verificationStatus = report.status.name,
                latencyMs = report.latencyMs,
                lastVerifiedAt = System.currentTimeMillis(),
                qualityLabel = report.detectedQuality.ifBlank { channel.qualityLabel },
                hasCaptions = channel.hasCaptions || report.hasCaptions,
                probeSummary = report.probeSummary.ifBlank { channel.probeSummary }
            )
            discoveryState.update { state ->
                state.copy(
                    verifyingChannelIds = state.verifyingChannelIds - channel.id,
                    discoveredResults = state.discoveredResults.map { item ->
                        if (item.id == updated.id) updated else item
                    },
                    statusMessage = if (updated.verificationStatus == VerificationStatus.VERIFIED.name) {
                        "${updated.name} is VERIFIED (${updated.qualityLabel} • ${updated.latencyMs}ms)"
                    } else null,
                    errorMessage = if (updated.verificationStatus != VerificationStatus.VERIFIED.name) {
                        "${updated.name} failed verification: ${report.reason}"
                    } else null
                )
            }
        }
    }

    fun verifyDiscoveredBatch() {
        if (discoveryState.value.isBatchVerifying) return
        if (!playerManager.hasActiveNetwork()) {
            discoveryState.update {
                it.copy(errorMessage = "Offline mode: reconnect to verify discovered streams.")
            }
            return
        }
        val candidates = discoveryState.value.discoveredResults.take(15)
        if (candidates.isEmpty()) return

        viewModelScope.launch {
            discoveryState.update {
                it.copy(
                    isBatchVerifying = true,
                    errorMessage = null,
                    statusMessage = "Probing ${candidates.size} streams for HD playback..."
                )
            }
            val updatedMap = withContext(Dispatchers.IO) {
                coroutineScope {
                    candidates.map { ch ->
                        async {
                            val report = syncService.verifyStreamDeep(ch.streamUrl, ch.contentType)
                            ch.id to ch.copy(
                                verificationStatus = report.status.name,
                                latencyMs = report.latencyMs,
                                lastVerifiedAt = System.currentTimeMillis(),
                                qualityLabel = report.detectedQuality.ifBlank { ch.qualityLabel },
                                hasCaptions = ch.hasCaptions || report.hasCaptions,
                                probeSummary = report.probeSummary.ifBlank { ch.probeSummary }
                            )
                        }
                    }.awaitAll().toMap()
                }
            }
            val verifiedCount = updatedMap.values.count {
                it.verificationStatus == VerificationStatus.VERIFIED.name
            }
            discoveryState.update { state ->
                val updatedList = state.discoveredResults.map { item ->
                    updatedMap[item.id] ?: item
                }
                state.copy(
                    isBatchVerifying = false,
                    discoveredResults = updatedList,
                    statusMessage = "Verified $verifiedCount/${candidates.size} HD playable streams"
                )
            }
        }
    }

    fun toggleDiscoveryVerifiedOnly() {
        discoveryState.update {
            it.copy(verifiedOnlyFilter = !it.verifiedOnlyFilter)
        }
    }

    fun playDiscoveredM3uStream(channel: ChannelEntity, onAllowed: (String) -> Unit) {
        viewModelScope.launch {
            if (channel.verificationStatus == VerificationStatus.VERIFIED.name) {
                val ready = channel.copy(isPublished = true)
                repository.upsertDiscoveredChannel(ready)
                requestPlayChannel(ready, onAllowed)
                return@launch
            }
            if (!playerManager.hasActiveNetwork()) {
                discoveryState.update {
                    it.copy(errorMessage = "Offline mode: reconnect to verify & play \"${channel.name}\".")
                }
                return@launch
            }
            discoveryState.update {
                it.copy(
                    verifyingChannelIds = it.verifyingChannelIds + channel.id,
                    errorMessage = null,
                    statusMessage = "Verifying \"${channel.name}\" before playback..."
                )
            }
            val report = withContext(Dispatchers.IO) {
                syncService.verifyStreamDeep(channel.streamUrl, channel.contentType)
            }
            val updated = channel.copy(
                verificationStatus = report.status.name,
                latencyMs = report.latencyMs,
                lastVerifiedAt = System.currentTimeMillis(),
                isPublished = report.status == VerificationStatus.VERIFIED,
                qualityLabel = report.detectedQuality.ifBlank { channel.qualityLabel },
                hasCaptions = channel.hasCaptions || report.hasCaptions,
                probeSummary = report.probeSummary.ifBlank { channel.probeSummary }
            )
            discoveryState.update { state ->
                state.copy(
                    verifyingChannelIds = state.verifyingChannelIds - channel.id,
                    discoveredResults = state.discoveredResults.map { if (it.id == updated.id) updated else it },
                    statusMessage = if (report.status == VerificationStatus.VERIFIED) {
                        "Verified (${updated.qualityLabel}) — launching \"${updated.name}\""
                    } else null,
                    errorMessage = if (report.status != VerificationStatus.VERIFIED) {
                        "\"${channel.name}\" is unplayable (${report.reason}) and stays hidden."
                    } else null
                )
            }
            if (report.status == VerificationStatus.VERIFIED) {
                repository.upsertDiscoveredChannel(updated)
                requestPlayChannel(updated, onAllowed)
            }
        }
    }

    fun saveDiscoveredStreamToCloud(channel: ChannelEntity) {
        viewModelScope.launch {
            if (!playerManager.hasActiveNetwork() && channel.verificationStatus != VerificationStatus.VERIFIED.name) {
                discoveryState.update {
                    it.copy(errorMessage = "Offline mode: reconnect to verify \"${channel.name}\" before adding.")
                }
                return@launch
            }
            discoveryState.update {
                it.copy(
                    verifyingChannelIds = it.verifyingChannelIds + channel.id,
                    errorMessage = null,
                    statusMessage = "Probing \"${channel.name}\" before publishing..."
                )
            }
            val report = if (channel.verificationStatus == VerificationStatus.VERIFIED.name) {
                com.example.data.network.StreamVerificationReport(
                    status = VerificationStatus.VERIFIED,
                    latencyMs = channel.latencyMs.coerceAtLeast(25L),
                    reason = "Verified stream",
                    detectedQuality = channel.qualityLabel,
                    hasCaptions = channel.hasCaptions,
                    probeSummary = channel.probeSummary
                )
            } else {
                withContext(Dispatchers.IO) {
                    syncService.verifyStreamDeep(channel.streamUrl, channel.contentType)
                }
            }
            val updated = channel.copy(
                verificationStatus = report.status.name,
                latencyMs = report.latencyMs,
                lastVerifiedAt = System.currentTimeMillis(),
                isPublished = report.status == VerificationStatus.VERIFIED,
                qualityLabel = report.detectedQuality.ifBlank { channel.qualityLabel },
                hasCaptions = channel.hasCaptions || report.hasCaptions,
                probeSummary = report.probeSummary.ifBlank { channel.probeSummary }
            )
            discoveryState.update { state ->
                state.copy(
                    verifyingChannelIds = state.verifyingChannelIds - channel.id,
                    discoveredResults = state.discoveredResults.map { if (it.id == updated.id) updated else it }
                )
            }

            if (report.status != VerificationStatus.VERIFIED) {
                discoveryState.update {
                    it.copy(
                        statusMessage = null,
                        errorMessage = "Blocked adding \"${channel.name}\": ${report.reason}"
                    )
                }
                return@launch
            }

            repository.upsertDiscoveredChannel(updated)
            val targetScope = if (uiState.value.isGlobalAdmin) {
                StreamScope.GLOBAL_CLOUD
            } else {
                StreamScope.PERSONAL_CLOUD
            }
            saveStudioStream(
                StudioStreamDraft(
                    title = updated.name,
                    sourceType = updated.contentType,
                    streamUrl = updated.streamUrl,
                    thumbnailUrl = updated.logoUrl,
                    countryCode = updated.countryCode,
                    countryName = updated.countryName,
                    flagEmoji = updated.flagEmoji,
                    category = updated.category,
                    language = updated.language,
                    audioLanguages = updated.audioLanguages,
                    maturityRating = MaturityRating.fromCode(updated.maturityRating),
                    durationLabel = updated.durationLabel,
                    creatorHandle = updated.sourceOrigin,
                    description = updated.description,
                    qualityLabel = updated.qualityLabel,
                    ratingScore = updated.ratingScore,
                    reviewCount = updated.reviewCount,
                    releaseYear = updated.releaseYear,
                    genresCsv = updated.genresCsv,
                    hasCaptions = updated.hasCaptions,
                    probeSummary = updated.probeSummary,
                    published = true,
                    targetScope = targetScope
                )
            )
            discoveryState.update {
                it.copy(statusMessage = "Verified (${updated.qualityLabel}) & added \"${updated.name}\"")
            }
        }
    }

    fun dismissDiscoveryMessages() {
        discoveryState.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    private suspend fun refreshDiscoveredSearchResults(query: String) {
        val cleanQuery = if (query.trim().startsWith("http", ignoreCase = true)) {
            m3uDiscoveryService.normalizeGithubOrPlaylistUrl(query)
        } else {
            query
        }
        val (totalMatches, items) = m3uDiscoveryService.searchIndex(
            query = cleanQuery,
            sourceIdFilter = discoveryState.value.selectedSourceFilterId,
            limit = 120
        )
        discoveryState.update {
            it.copy(
                totalMatchesInIndex = totalMatches,
                discoveredResults = items,
                totalIndexedStreams = m3uDiscoveryService.totalIndexedCount(),
                loadedSourceIds = m3uDiscoveryService.loadedSourceIds()
            )
        }
    }

    fun syncCountry(country: CountryInfo) {
        if (filtersState.value.isSyncing) return
        if (!playerManager.hasActiveNetwork()) {
            filtersState.update {
                it.copy(syncStatusMessage = "Offline mode: showing cached ${country.name} channels")
            }
            return
        }
        viewModelScope.launch {
            filtersState.update {
                it.copy(
                    isSyncing = true,
                    syncStatusMessage = "Syncing ${country.name} from LyngSat Stream..."
                )
            }
            val summary = repository.syncCountryFromLyngsat(country)
            val msg = if (summary.totalDiscovered > 0) {
                "${summary.countryName}: ${summary.verifiedStreams}/${summary.totalDiscovered} live streams verified"
            } else {
                "Using offline cached ${summary.countryName} channels"
            }
            filtersState.update { it.copy(isSyncing = false, syncStatusMessage = msg) }
        }
    }

    fun verifyAllChannels() {
        if (filtersState.value.isSyncing) return
        if (!playerManager.hasActiveNetwork()) {
            filtersState.update {
                it.copy(syncStatusMessage = "Offline mode: reconnect to verify live stream links")
            }
            return
        }
        viewModelScope.launch {
            filtersState.update {
                it.copy(
                    isSyncing = true,
                    syncStatusMessage = "Verifying LyngSat & media links..."
                )
            }
            val verified = repository.verifyAllExistingChannels()
            val total = uiState.value.allChannels.size
            filtersState.update {
                it.copy(
                    isSyncing = false,
                    syncStatusMessage = "Verified $verified/$total channels ready for playback"
                )
            }
        }
    }

    fun dismissSyncMessage() {
        filtersState.update { it.copy(syncStatusMessage = null) }
    }

    fun isChannelRestricted(channel: ChannelEntity, prefs: UserPreferences = uiState.value.preferences): Boolean {
        if (prefs.kidsCornerLocked) {
            return !DiscoveryHelpers.isSafeForKidsCorner(channel)
        }
        if (!prefs.parentalLockEnabled) return false
        if (channel.id in unlockedChannelIdsThisSession.value) return false
        if (channel.isLockedByParent) return true
        val chLevel = MaturityRating.fromCode(channel.maturityRating).level
        return chLevel > prefs.maxAllowedRating.level
    }

    fun requestPlayChannel(
        channel: ChannelEntity,
        onAllowed: (String) -> Unit,
        resumePositionMs: Long? = null
    ) {
        val prefs = uiState.value.preferences
        if (prefs.kidsCornerLocked && !DiscoveryHelpers.isSafeForKidsCorner(channel)) {
            filtersState.update {
                it.copy(syncStatusMessage = "Kids Corner only plays safe, child-friendly shows.")
            }
            return
        }
        if (isChannelRestricted(channel, prefs)) {
            filtersState.update {
                it.copy(
                    pinPrompt = PinPromptRequest.UnlockChannel(channel),
                    pinErrorMessage = null
                )
            }
            return
        }
        autoBackupHopCount = 0
        autoFailedStreamIds.clear()
        val targetResumeMs = resumePositionMs ?: resumePositionFor(channel.id)
        val monetization = adCoordinator.runtimeState.value
        val adLoadedForGate = monetization.isInterstitialReady || monetization.isRewardedReady
        val shouldOfferVodGate = !isDemoMode &&
            !prefs.kidsCornerLocked &&
            adLoadedForGate &&
            StreamMonetizationClassifier.isVodPreRollEligible(
                channel = channel,
                adFreePassExpiryMs = prefs.adFreePassExpiryMs,
                lastVodAdShownAtMs = prefs.lastVodAdShownAtMs
            )

        if (shouldOfferVodGate) {
            _pendingVodPreRoll.value = VodPreRollRequest(
                channel = channel,
                resumePositionMs = targetResumeMs,
                onAllowed = onAllowed
            )
        } else {
            startChannelPlayback(channel, targetResumeMs)
            onAllowed(channel.id)
        }
    }

    private val audioStoryQueue = mutableListOf<ChannelEntity>()
    private val audioStoryHistory = mutableListOf<ChannelEntity>()

    fun playAudioStoryWithQueue(
        episode: ChannelEntity,
        remainingEpisodes: List<ChannelEntity>,
        resumePositionMs: Long,
        onAllowed: (String) -> Unit
    ) {
        audioStoryQueue.clear()
        audioStoryQueue.addAll(remainingEpisodes)
        requestPlayChannel(episode, onAllowed, resumePositionMs = resumePositionMs)
    }

    private fun advanceAudioStoryQueue(current: ChannelEntity) {
        val next = if (audioStoryQueue.isNotEmpty()) audioStoryQueue.removeAt(0) else return
        audioStoryHistory.add(current)
        if (audioStoryHistory.size > 20) audioStoryHistory.removeAt(0)
        val resumeMs = resumePositionFor(next.id)
        startChannelPlayback(next, resumeMs)
    }

    private fun rewindAudioStoryQueue() {
        val prev = if (audioStoryHistory.isNotEmpty()) audioStoryHistory.removeAt(audioStoryHistory.lastIndex) else return
        playerManager.state.value.activeChannel?.let { cur ->
            audioStoryQueue.add(0, cur)
        }
        val resumeMs = resumePositionFor(prev.id)
        startChannelPlayback(prev, resumeMs)
    }

    fun proceedWithVodPreRoll(activity: Activity) {
        val request = _pendingVodPreRoll.value ?: return
        _pendingVodPreRoll.value = null
        adCoordinator.showVodPreRollInterstitial(
            activity = activity,
            onShown = {
                viewModelScope.launch {
                    preferencesRepository.setLastVodAdShownAtMs(System.currentTimeMillis())
                }
            },
            onComplete = {
                startChannelPlayback(request.channel, request.resumePositionMs)
                request.onAllowed(request.channel.id)
            }
        )
    }

    fun unlockAdFreePassFromPreRoll(activity: Activity) {
        val request = _pendingVodPreRoll.value ?: return
        _pendingVodPreRoll.value = null
        adCoordinator.showRewardedAdFreePass(
            activity = activity,
            onRewardEarned = {
                val expiry = System.currentTimeMillis() + StreamMonetizationClassifier.AD_FREE_REWARD_DURATION_MS
                viewModelScope.launch {
                    preferencesRepository.setAdFreePassExpiryMs(expiry)
                }
            },
            onFinished = {
                startChannelPlayback(request.channel, request.resumePositionMs)
                request.onAllowed(request.channel.id)
            }
        )
    }

    fun unlockAdFreePassFromSettings(activity: Activity) {
        adCoordinator.showRewardedAdFreePass(
            activity = activity,
            onRewardEarned = {
                val expiry = System.currentTimeMillis() + StreamMonetizationClassifier.AD_FREE_REWARD_DURATION_MS
                viewModelScope.launch {
                    preferencesRepository.setAdFreePassExpiryMs(expiry)
                    filtersState.update {
                        it.copy(syncStatusMessage = "60-Minute Ad-Free Pass unlocked! Enjoy uninterrupted streaming.")
                    }
                }
            },
            onFinished = {}
        )
    }

    fun skipVodPreRollDirectly() {
        val request = _pendingVodPreRoll.value ?: return
        _pendingVodPreRoll.value = null
        startChannelPlayback(request.channel, request.resumePositionMs)
        request.onAllowed(request.channel.id)
    }

    fun dismissPendingVodPreRoll() {
        _pendingVodPreRoll.value = null
    }

    fun toggleLiveReminder(channelId: String) {
        val currentIds = uiState.value.preferences.reminderChannelIds
        val enabling = channelId !in currentIds
        val item = uiState.value.allChannels.firstOrNull { it.channel.id == channelId }
        val channelName = item?.channel?.name ?: "Live Show"
        val programTitle = item?.nextProgram?.title
            ?: item?.currentProgram?.title
            ?: "${item?.channel?.category ?: "Live"} Broadcast"

        viewModelScope.launch {
            preferencesRepository.toggleReminderChannelId(channelId)
            val appContext = getApplication<Application>()
            if (enabling) {
                LiveReminderScheduler.scheduleReminder(
                    context = appContext,
                    channelId = channelId,
                    channelName = channelName,
                    programTitle = programTitle,
                    nextProgramStartMs = item?.nextProgram?.startTimeMillis
                )
                filtersState.update {
                    it.copy(syncStatusMessage = "Reminder set for $channelName • We'll alert you before start")
                }
            } else {
                LiveReminderScheduler.cancelReminder(appContext, channelId)
                filtersState.update {
                    it.copy(syncStatusMessage = "Reminder cleared for $channelName")
                }
            }
        }
    }

    fun initializeAdsAndConsent(activity: Activity) {
        adCoordinator.gatherConsentAndInitialize(activity)
    }

    fun showPrivacyConsentForm(activity: Activity) {
        adCoordinator.showPrivacyOptionsForm(activity)
    }

    fun markInAppReviewRequested() {
        _pendingInAppReview.value = false
        viewModelScope.launch {
            preferencesRepository.setHasRequestedInAppReview(true)
        }
    }

    private fun recordCompletedPlayback(channelId: String) {
        if (!completedIdsThisSession.add(channelId)) return
        viewModelScope.launch {
            preferencesRepository.incrementCompletedPlaybackCount()
            val prefs = uiState.value.preferences
            val nextCount = prefs.completedPlaybackCount + 1
            if (PlayReviewHelper.shouldTriggerReview(nextCount, prefs.hasRequestedInAppReview)) {
                _pendingInAppReview.value = true
            }
        }
    }

    fun downloadAudioStory(show: AudioStoryShowDto, episode: AudioStoryEpisodeDto) {
        offlineAudioManager.startDownload(show, episode)
    }

    fun deleteDownloadedAudioStory(episodeId: String) {
        offlineAudioManager.deleteDownload(episodeId)
    }

    fun startChannelPlaybackById(channelId: String) {
        autoBackupHopCount = 0
        autoFailedStreamIds.clear()
        viewModelScope.launch {
            val resolved = uiState.value.allChannels.firstOrNull { it.channel.id == channelId }?.channel
                ?: uiState.value.studioStreams.firstOrNull { it.channel.id == channelId }?.channel
                ?: repository.getChannelById(channelId)
                ?: return@launch
            startChannelPlayback(resolved, resumePositionFor(resolved.id))
        }
    }

    private fun triggerAutoBackupSwitch(failedChannel: ChannelEntity, reason: String): Boolean {
        if (!playerManager.hasActiveNetwork()) return false
        if (autoBackupHopCount >= 2) return false
        if (failedChannel.id in autoFailedStreamIds) return false

        autoFailedStreamIds += failedChannel.id
        autoBackupHopCount += 1

        failoverJob?.cancel()
        failoverJob = viewModelScope.launch {
            val prefs = uiState.value.preferences
            if (failedChannel.contentType == ContentSourceType.LIVE_TV && !failedChannel.isCloudManaged) {
                val refreshed = repository.findFreshStreamForChannel(failedChannel)
                if (refreshed != null && refreshed.streamUrl.isNotBlank() && refreshed.streamUrl != failedChannel.streamUrl) {
                    val notice = "Auto-switched after $reason: ${refreshed.name}"
                    filtersState.update { it.copy(syncStatusMessage = notice) }
                    playerManager.playChannel(
                        channel = refreshed,
                        lowLatency = prefs.lowLatencyModeEnabled,
                        preferredAudioLang = prefs.preferredAudioLanguage,
                        isRetryFromSync = true,
                        backupFailoverNotice = notice
                    )
                    return@launch
                }
            }

            val candidates = uiState.value.allChannels
                .asSequence()
                .map { it.channel }
                .filter { cand ->
                    cand.id != failedChannel.id &&
                        cand.id !in autoFailedStreamIds &&
                        cand.streamUrl.isNotBlank() &&
                        cand.streamUrl != failedChannel.streamUrl &&
                        !isChannelRestricted(cand, prefs) &&
                        cand.contentType == failedChannel.contentType
                }
                .sortedWith(
                    compareByDescending<ChannelEntity> {
                        it.verificationStatus == VerificationStatus.VERIFIED.name
                    }.thenByDescending {
                        it.category.equals(failedChannel.category, ignoreCase = true)
                    }.thenByDescending {
                        it.language.equals(failedChannel.language, ignoreCase = true)
                    }.thenByDescending {
                        it.countryCode.equals(failedChannel.countryCode, ignoreCase = true)
                    }.thenBy {
                        if (it.latencyMs > 0L) it.latencyMs else Long.MAX_VALUE
                    }
                )
                .toList()

            val backup = candidates.firstOrNull()
            if (backup != null) {
                val resolvedUrl = offlineAudioManager.resolvePlayableUrl(backup.id, backup.streamUrl)
                val finalChannel = if (resolvedUrl != backup.streamUrl) backup.copy(streamUrl = resolvedUrl) else backup
                val notice = "Auto-switched to backup: ${finalChannel.name}"
                filtersState.update { it.copy(syncStatusMessage = notice) }
                playerManager.playChannel(
                    channel = finalChannel,
                    lowLatency = prefs.lowLatencyModeEnabled,
                    preferredAudioLang = prefs.preferredAudioLanguage,
                    isRetryFromSync = true,
                    backupFailoverNotice = notice
                )
            } else {
                playerManager.reportFailoverExhausted(
                    failedChannel.id,
                    "No healthy backup stream found after $reason. Tap Retry or choose another channel."
                )
            }
        }
        return true
    }

    private fun startChannelPlayback(channel: ChannelEntity, resumePositionMs: Long = 0L) {
        failoverJob?.cancel()
        failoverJob = null
        sleepTimerPausedNoticeFlow.value = false
        val prefs = uiState.value.preferences
        val resolvedUrl = offlineAudioManager.resolvePlayableUrl(channel.id, channel.streamUrl)
        val playableChannel = if (resolvedUrl != channel.streamUrl) {
            channel.copy(streamUrl = resolvedUrl)
        } else {
            channel
        }
        playerManager.setPlayerVolume(1.0f)
        playerManager.playChannel(
            channel = playableChannel,
            lowLatency = prefs.lowLatencyModeEnabled,
            preferredAudioLang = prefs.preferredAudioLanguage,
            resumePositionMs = resumePositionMs
        )
    }

    fun toggleFavorite(channel: ChannelEntity) {
        val nextFavorite = !channel.isFavorite
        viewModelScope.launch {
            val existing = repository.getChannelById(channel.id)
            if (existing == null) {
                repository.upsertDiscoveredChannel(
                    channel.copy(isFavorite = nextFavorite, isPublished = true)
                )
            } else if (bypassCloudSync || !channel.isCloudManaged) {
                repository.toggleFavorite(channel.id, channel.isFavorite)
            }
            if (isGuestMode) {
                preferencesRepository.setPendingGuestFavorite(channel.id, nextFavorite)
            }
            if (!bypassCloudSync) {
                firestoreRepository.setCloudFavorite(
                    uid = currentUserId,
                    streamId = channel.id,
                    sourceType = channel.contentType,
                    title = channel.name,
                    favorite = nextFavorite
                )
            }
        }
    }

    // ---- Admin & Creator Studio Actions (With Verify-Before-Add Gate) ----

    fun verifyCandidateStreamUrl(url: String, sourceType: ContentSourceType) {
        val trimmed = url.trim()
        if (trimmed.length < 5 || (!trimmed.startsWith("http://", true) && !trimmed.startsWith("https://", true))) {
            filtersState.update {
                it.copy(
                    linkVerification = LinkVerificationState(
                        testedUrl = trimmed,
                        isVerifying = false,
                        status = VerificationStatus.UNREACHABLE,
                        detailMessage = "Enter a valid http:// or https:// stream URL"
                    )
                )
            }
            return
        }
        if (!playerManager.hasActiveNetwork()) {
            filtersState.update {
                it.copy(
                    linkVerification = LinkVerificationState(
                        testedUrl = trimmed,
                        isVerifying = false,
                        status = VerificationStatus.UNREACHABLE,
                        detailMessage = "No internet connection to verify stream"
                    )
                )
            }
            return
        }
        viewModelScope.launch {
            filtersState.update {
                it.copy(
                    adminErrorMessage = null,
                    linkVerification = LinkVerificationState(
                        testedUrl = trimmed,
                        isVerifying = true,
                        status = VerificationStatus.CHECKING,
                        detailMessage = "Testing stream manifest, media segment, or embed..."
                    )
                )
            }
            val report = withContext(Dispatchers.IO) {
                syncService.verifyStreamDeep(trimmed, sourceType)
            }
            filtersState.update {
                it.copy(
                    linkVerification = LinkVerificationState(
                        testedUrl = trimmed,
                        isVerifying = false,
                        status = report.status,
                        latencyMs = report.latencyMs,
                        detailMessage = report.reason,
                        detectedQuality = report.detectedQuality,
                        hasCaptions = report.hasCaptions,
                        probeSummary = report.probeSummary
                    )
                )
            }
        }
    }

    fun clearCandidateVerification() {
        filtersState.update {
            it.copy(linkVerification = LinkVerificationState())
        }
    }

    fun previewVerifiedCandidate(
        title: String,
        streamUrl: String,
        sourceType: ContentSourceType,
        onPlay: (String) -> Unit
    ) {
        val url = streamUrl.trim()
        val linkState = filtersState.value.linkVerification
        if (linkState.testedUrl != url || linkState.status != VerificationStatus.VERIFIED) {
            filtersState.update {
                it.copy(adminErrorMessage = "Verify the stream link first before previewing or adding.")
            }
            return
        }
        val safeTitle = title.trim().ifBlank { "Verified Stream Preview" }
        val previewId = "preview_${url.hashCode().toUInt()}"
        val previewChannel = ChannelEntity(
            id = previewId,
            name = safeTitle,
            countryCode = "us",
            countryName = "Global",
            flagEmoji = "🌐",
            category = "Entertainment",
            streamUrl = url,
            lyngsatPageUrl = url,
            logoUrl = StreamUrlUtils.extractYouTubeVideoId(url)?.let {
                StreamUrlUtils.buildYouTubeThumbnailUrl(it)
            }.orEmpty(),
            language = "English",
            audioLanguages = "English",
            maturityRating = MaturityRating.PG.code,
            verificationStatus = VerificationStatus.VERIFIED.name,
            latencyMs = linkState.latencyMs,
            lastVerifiedAt = System.currentTimeMillis(),
            sourceOrigin = "VERIFIED_PREVIEW",
            sourceType = sourceType.name,
            durationLabel = if (sourceType == ContentSourceType.LIVE_TV) "LIVE" else sourceType.shortLabel,
            description = linkState.probeSummary.ifBlank { "Verified stream (${linkState.latencyMs}ms)" },
            isPublished = false,
            qualityLabel = linkState.detectedQuality,
            hasCaptions = linkState.hasCaptions,
            probeSummary = linkState.probeSummary
        )
        startChannelPlayback(previewChannel)
        onPlay(previewChannel.id)
    }

    fun syncArchiveVodGenre(genre: String) {
        if (filtersState.value.isSyncingArchive) return
        if (!playerManager.hasActiveNetwork()) {
            filtersState.update {
                it.copy(adminErrorMessage = "Internet required to fetch and probe Archive.org $genre films.")
            }
            return
        }
        viewModelScope.launch {
            filtersState.update {
                it.copy(
                    isSyncingArchive = true,
                    adminErrorMessage = null,
                    archiveStatusMessage = "Fetching $genre titles from Archive.org & probing HD streams..."
                )
            }
            val summary = archiveVodDiscoveryService.discoverByGenre(genre, rows = 8)
            if (summary.fetchedItems.isEmpty()) {
                filtersState.update {
                    it.copy(
                        isSyncingArchive = false,
                        archiveStatusMessage = null,
                        adminErrorMessage = summary.errorMessage ?: "No $genre streams discovered from Archive.org."
                    )
                }
                return@launch
            }

            val reports = withContext(Dispatchers.IO) {
                syncService.verifyChannelsBatchDetailed(summary.fetchedItems)
            }.toMap()

            val now = System.currentTimeMillis()
            val probedItems = summary.fetchedItems.map { item ->
                val report = reports[item.id]
                val ok = report?.status == VerificationStatus.VERIFIED
                val mergedQuality = if (ok && !report?.detectedQuality.isNullOrBlank() &&
                    GenreCatalog.qualityRank(report!!.detectedQuality) > GenreCatalog.qualityRank(item.qualityLabel)
                ) {
                    report.detectedQuality
                } else {
                    item.qualityLabel
                }
                item.copy(
                    verificationStatus = report?.status?.name ?: VerificationStatus.UNREACHABLE.name,
                    latencyMs = report?.latencyMs ?: 0L,
                    lastVerifiedAt = now,
                    isPublished = ok,
                    qualityLabel = mergedQuality,
                    hasCaptions = item.hasCaptions || (report?.hasCaptions == true),
                    probeSummary = report?.probeSummary?.ifBlank { item.probeSummary } ?: item.probeSummary
                )
            }

            probedItems.forEach { entity ->
                repository.upsertDiscoveredChannel(entity)
            }

            val verifiedItems = probedItems.filter { it.verificationStatus == VerificationStatus.VERIFIED.name }
            if (uiState.value.isGlobalAdmin && !isDemoMode) {
                verifiedItems.forEach { entity ->
                    val doc = FirestoreStreamDoc(
                        id = entity.id,
                        ownerId = currentUserId,
                        title = entity.name,
                        sourceType = entity.sourceType,
                        streamUrl = entity.streamUrl,
                        thumbnailUrl = entity.logoUrl.takeIf { it.isNotBlank() },
                        countryCode = entity.countryCode,
                        countryName = entity.countryName,
                        flagEmoji = entity.flagEmoji,
                        category = entity.category,
                        language = entity.language,
                        audioLanguages = entity.audioLanguages,
                        maturityRating = entity.maturityRating,
                        durationLabel = entity.durationLabel,
                        creatorHandle = entity.creatorHandle.takeIf { it.isNotBlank() },
                        description = entity.description.takeIf { it.isNotBlank() },
                        qualityLabel = entity.qualityLabel,
                        ratingScore = entity.ratingScore.toDouble(),
                        reviewCount = entity.reviewCount,
                        releaseYear = entity.releaseYear,
                        genresCsv = entity.genresCsv,
                        hasCaptions = entity.hasCaptions,
                        probeSummary = entity.probeSummary,
                        seriesId = entity.seriesId.takeIf { it.isNotBlank() },
                        seriesTitle = entity.seriesTitle.takeIf { it.isNotBlank() },
                        seasonNumber = entity.seasonNumber.takeIf { it > 0 },
                        episodeNumber = entity.episodeNumber.takeIf { it > 0 },
                        imdbRating = entity.imdbRating.takeIf { it > 0f }?.toDouble(),
                        rottenTomatoesScore = entity.rottenTomatoesScore.takeIf { it > 0 },
                        acclaimBadge = entity.acclaimBadge.takeIf { it.isNotBlank() },
                        curatedRank = entity.curatedRank.takeIf { it < 999 },
                        published = true,
                        featured = false,
                        lockedByParent = false
                    )
                    firestoreRepository.saveManagedStream(doc, currentUserId, false)
                }
            }

            val failedCount = probedItems.size - verifiedItems.size
            filtersState.update {
                it.copy(
                    isSyncingArchive = false,
                    archiveStatusMessage = "Archive.org $genre: ${verifiedItems.size} verified HD streams published" +
                        if (failedCount > 0) " ($failedCount hidden in Needs Fix)" else "",
                    adminStatusMessage = "Probed & imported ${verifiedItems.size} verified $genre movies"
                )
            }
        }
    }

    fun dismissArchiveStatus() {
        filtersState.update { it.copy(archiveStatusMessage = null) }
    }

    fun reverifyStudioStream(item: StudioStreamItem) {
        if (!playerManager.hasActiveNetwork()) {
            filtersState.update {
                it.copy(adminErrorMessage = "Offline mode: reconnect to verify \"${item.channel.name}\".")
            }
            return
        }
        viewModelScope.launch {
            filtersState.update {
                it.copy(
                    isAdminBusy = true,
                    adminErrorMessage = null,
                    adminStatusMessage = "Verifying \"${item.channel.name}\"..."
                )
            }
            val (status, latency) = repository.verifySingleChannel(item.channel.id)
            filtersState.update {
                it.copy(
                    isAdminBusy = false,
                    adminStatusMessage = if (status == VerificationStatus.VERIFIED) {
                        "\"${item.channel.name}\" verified (${latency}ms) and active on UI"
                    } else null,
                    adminErrorMessage = if (status != VerificationStatus.VERIFIED) {
                        "\"${item.channel.name}\" is unreachable and stays hidden from UI"
                    } else null
                )
            }
        }
    }

    fun saveStudioStream(draft: StudioStreamDraft) {
        val title = draft.title.trim()
        val url = draft.streamUrl.trim()
        if (title.isEmpty() || url.length < 5) {
            filtersState.update {
                it.copy(adminErrorMessage = "Enter a stream title and valid URL (https://...).")
            }
            return
        }

        val resolvedThumb = if (draft.thumbnailUrl.isNotBlank()) {
            draft.thumbnailUrl.trim()
        } else {
            val ytId = StreamUrlUtils.extractYouTubeVideoId(url)
            if (ytId != null) StreamUrlUtils.buildYouTubeThumbnailUrl(ytId) else ""
        }

        val resolvedDuration = draft.durationLabel.trim().ifBlank {
            when (draft.sourceType) {
                ContentSourceType.LIVE_TV -> "LIVE"
                ContentSourceType.YOUTUBE -> "VIDEO"
                ContentSourceType.VOD -> "VOD"
                ContentSourceType.TIKTOK -> "REEL"
                ContentSourceType.RADIO_FM -> "LIVE FM"
                ContentSourceType.PODCAST -> "POD"
            }
        }

        val isUpdate = !draft.existingId.isNullOrBlank()
        val useGlobalScope = draft.targetScope == StreamScope.GLOBAL_CLOUD && uiState.value.isGlobalAdmin

        viewModelScope.launch {
            filtersState.update { it.copy(isAdminBusy = true, adminErrorMessage = null) }

            val cachedCheck = filtersState.value.linkVerification
            val report = if (cachedCheck.testedUrl == url && cachedCheck.status == VerificationStatus.VERIFIED) {
                com.example.data.network.StreamVerificationReport(
                    status = VerificationStatus.VERIFIED,
                    latencyMs = cachedCheck.latencyMs.coerceAtLeast(20L),
                    reason = cachedCheck.detailMessage ?: "Verified stream",
                    detectedQuality = cachedCheck.detectedQuality,
                    hasCaptions = cachedCheck.hasCaptions,
                    probeSummary = cachedCheck.probeSummary
                )
            } else {
                withContext(Dispatchers.IO) {
                    syncService.verifyStreamDeep(url, draft.sourceType)
                }
            }

            val resolvedQuality = if (draft.qualityLabel.isNotBlank() && draft.qualityLabel != "HD") {
                draft.qualityLabel
            } else {
                report.detectedQuality.ifBlank { "HD" }
            }
            val resolvedCaptions = draft.hasCaptions || report.hasCaptions
            val resolvedProbe = report.probeSummary.ifBlank { draft.probeSummary }
            val resolvedGenres = draft.genresCsv.trim().ifBlank { draft.category.trim() }

            filtersState.update {
                it.copy(
                    linkVerification = LinkVerificationState(
                        testedUrl = url,
                        isVerifying = false,
                        status = report.status,
                        latencyMs = report.latencyMs,
                        detailMessage = report.reason,
                        detectedQuality = resolvedQuality,
                        hasCaptions = resolvedCaptions,
                        probeSummary = resolvedProbe
                    )
                )
            }

            if (report.status != VerificationStatus.VERIFIED) {
                filtersState.update {
                    it.copy(
                        isAdminBusy = false,
                        adminErrorMessage = "Verification failed: ${report.reason}. Only verified playable streams can be added to the UI."
                    )
                }
                return@launch
            }

            if (isGuestMode) {
                filtersState.update {
                    it.copy(
                        isAdminBusy = false,
                        adminErrorMessage = "Sign in with Google in Settings to save personal or admin streams to Cloud Studio."
                    )
                }
                return@launch
            }

            if (isDemoMode) {
                val safeId = draft.existingId?.takeIf { it.isNotBlank() }
                    ?: FirestoreStreamRepository.sanitizeId(
                        "${draft.sourceType.name.lowercase()}_$title",
                        prefix = "demo"
                    )
                val entity = ChannelEntity(
                    id = safeId,
                    name = title,
                    countryCode = draft.countryCode.trim().lowercase().ifBlank { "us" },
                    countryName = draft.countryName.trim().ifBlank { "Global" },
                    flagEmoji = draft.flagEmoji.trim().ifBlank { "🌐" },
                    category = draft.category.trim().ifBlank { "Entertainment" },
                    streamUrl = url,
                    backupStreamUrl = draft.backupStreamUrl.trim().takeIf { it.isNotEmpty() },
                    lyngsatPageUrl = url,
                    logoUrl = resolvedThumb,
                    language = draft.language.trim().ifBlank { "English" },
                    audioLanguages = draft.audioLanguages.trim().ifBlank { draft.language.ifBlank { "English" } },
                    maturityRating = draft.maturityRating.code,
                    isFeatured = draft.featured,
                    isLockedByParent = draft.lockedByParent,
                    verificationStatus = VerificationStatus.VERIFIED.name,
                    latencyMs = report.latencyMs,
                    lastVerifiedAt = System.currentTimeMillis(),
                    sourceOrigin = if (useGlobalScope) "ADMIN_SANDBOX" else "CREATOR_SANDBOX",
                    sourceType = draft.sourceType.name,
                    durationLabel = resolvedDuration,
                    creatorHandle = draft.creatorHandle.trim(),
                    description = draft.description.trim(),
                    qualityLabel = resolvedQuality,
                    ratingScore = draft.ratingScore.coerceIn(0f, 5f),
                    reviewCount = draft.reviewCount.coerceAtLeast(0),
                    releaseYear = draft.releaseYear.coerceIn(0, 2100),
                    genresCsv = resolvedGenres,
                    hasCaptions = resolvedCaptions,
                    probeSummary = resolvedProbe,
                    isPublished = draft.published,
                    ownerId = currentUserId,
                    isCloudManaged = false,
                    seriesId = draft.seriesId.trim(),
                    seriesTitle = draft.seriesTitle.trim(),
                    seasonNumber = draft.seasonNumber.coerceAtLeast(0),
                    episodeNumber = draft.episodeNumber.coerceAtLeast(0),
                    xmltvChannelId = draft.xmltvChannelId.trim()
                )
                repository.upsertDiscoveredChannel(entity)
                filtersState.update {
                    it.copy(
                        isAdminBusy = false,
                        adminStatusMessage = "Verified ($resolvedQuality • ${report.latencyMs}ms) & ${if (isUpdate) "updated" else "added"} \"$title\""
                    )
                }
                return@launch
            }

            val doc = FirestoreStreamDoc(
                id = draft.existingId.orEmpty(),
                ownerId = currentUserId,
                title = title,
                sourceType = draft.sourceType.name,
                streamUrl = url,
                backupStreamUrl = draft.backupStreamUrl.trim().takeIf { it.isNotEmpty() },
                thumbnailUrl = resolvedThumb.takeIf { it.isNotEmpty() },
                countryCode = draft.countryCode.trim().lowercase().ifBlank { "us" },
                countryName = draft.countryName.trim().ifBlank { "Global" },
                flagEmoji = draft.flagEmoji.trim().ifBlank { "🌐" },
                category = draft.category.trim().ifBlank { "Entertainment" },
                language = draft.language.trim().ifBlank { "English" },
                audioLanguages = draft.audioLanguages.trim().ifBlank { draft.language.ifBlank { "English" } },
                maturityRating = draft.maturityRating.code,
                durationLabel = resolvedDuration,
                creatorHandle = draft.creatorHandle.trim().takeIf { it.isNotEmpty() },
                description = draft.description.trim().takeIf { it.isNotEmpty() },
                qualityLabel = resolvedQuality,
                ratingScore = draft.ratingScore.coerceIn(0f, 5f).toDouble(),
                reviewCount = draft.reviewCount.coerceAtLeast(0),
                releaseYear = draft.releaseYear.takeIf { it > 0 },
                genresCsv = resolvedGenres.takeIf { it.isNotEmpty() },
                hasCaptions = resolvedCaptions,
                probeSummary = resolvedProbe.takeIf { it.isNotEmpty() },
                published = draft.published,
                featured = draft.featured,
                lockedByParent = draft.lockedByParent,
                seriesId = draft.seriesId.trim().takeIf { it.isNotEmpty() },
                seriesTitle = draft.seriesTitle.trim().takeIf { it.isNotEmpty() },
                seasonNumber = draft.seasonNumber.takeIf { it > 0 },
                episodeNumber = draft.episodeNumber.takeIf { it > 0 },
                xmltvChannelId = draft.xmltvChannelId.trim().takeIf { it.isNotEmpty() },
                criticPositivePct = draft.criticPositivePct.coerceIn(0, 100),
                editorialSlot = draft.editorialSlot.name
            )

            val result = if (useGlobalScope) {
                firestoreRepository.saveManagedStream(doc, currentUserId, isUpdate)
            } else {
                firestoreRepository.savePersonalStream(doc, currentUserId, isUpdate)
            }
            result.onSuccess {
                val label = if (useGlobalScope) "Global Catalog" else "Personal Cloud"
                filtersState.update {
                    it.copy(
                        isAdminBusy = false,
                        adminStatusMessage = "Verified (${report.latencyMs}ms) & added \"$title\" to $label"
                    )
                }
            }.onFailure { err ->
                filtersState.update {
                    it.copy(
                        isAdminBusy = false,
                        adminErrorMessage = err.localizedMessage ?: "Failed to save stream to cloud."
                    )
                }
            }
        }
    }

    fun toggleStudioPublished(item: StudioStreamItem) {
        if (isGuestMode) {
            filtersState.update {
                it.copy(adminErrorMessage = "Sign in with Google in Settings to publish or unpublish cloud streams.")
            }
            return
        }
        if (isDemoMode) {
            val next = !item.channel.isPublished
            viewModelScope.launch {
                repository.setChannelPublished(item.channel.id, next)
                filtersState.update {
                    it.copy(
                        adminStatusMessage = "${item.channel.name} is now ${if (next) "Live" else "Hidden"}"
                    )
                }
            }
            return
        }
        val doc = item.doc ?: return
        val updated = doc.copy(published = !doc.published)
        viewModelScope.launch {
            val res = when (item.scope) {
                StreamScope.GLOBAL_CLOUD -> firestoreRepository.saveManagedStream(updated, currentUserId, true)
                StreamScope.PERSONAL_CLOUD -> firestoreRepository.savePersonalStream(updated, currentUserId, true)
                StreamScope.LOCAL_CURATED -> Result.success(item.channel.id)
            }
            res.onFailure { err ->
                filtersState.update { it.copy(adminErrorMessage = err.localizedMessage) }
            }
        }
    }

    fun toggleStudioFeatured(item: StudioStreamItem) {
        if (isGuestMode) {
            filtersState.update {
                it.copy(adminErrorMessage = "Sign in with Google in Settings to update Spotlight Hero picks.")
            }
            return
        }
        if (isDemoMode) {
            val next = !item.channel.isFeatured
            viewModelScope.launch {
                repository.setChannelFeatured(item.channel.id, next)
                filtersState.update {
                    it.copy(
                        adminStatusMessage = if (next) {
                            "\"${item.channel.name}\" featured in Spotlight Hero"
                        } else {
                            "Removed \"${item.channel.name}\" from Spotlight Hero"
                        }
                    )
                }
            }
            return
        }
        val doc = item.doc ?: return
        val updated = doc.copy(featured = !doc.featured)
        viewModelScope.launch {
            val res = when (item.scope) {
                StreamScope.GLOBAL_CLOUD -> firestoreRepository.saveManagedStream(updated, currentUserId, true)
                StreamScope.PERSONAL_CLOUD -> firestoreRepository.savePersonalStream(updated, currentUserId, true)
                StreamScope.LOCAL_CURATED -> Result.success(item.channel.id)
            }
            res.onFailure { err ->
                filtersState.update { it.copy(adminErrorMessage = err.localizedMessage) }
            }
        }
    }

    fun deleteStudioStream(item: StudioStreamItem) {
        if (isGuestMode) {
            filtersState.update {
                it.copy(adminErrorMessage = "Sign in with Google in Settings to manage cloud streams.")
            }
            return
        }
        if (isDemoMode) {
            viewModelScope.launch {
                repository.deleteChannelById(item.channel.id)
                filtersState.update {
                    it.copy(adminStatusMessage = "Deleted \"${item.channel.name}\"")
                }
            }
            return
        }
        val doc = item.doc ?: return
        viewModelScope.launch {
            filtersState.update { it.copy(isAdminBusy = true, adminErrorMessage = null) }
            val res = when (item.scope) {
                StreamScope.GLOBAL_CLOUD -> firestoreRepository.deleteManagedStream(doc.id)
                StreamScope.PERSONAL_CLOUD -> firestoreRepository.deletePersonalStream(currentUserId, doc.id)
                StreamScope.LOCAL_CURATED -> Result.success(Unit)
            }
            res.onSuccess {
                filtersState.update {
                    it.copy(isAdminBusy = false, adminStatusMessage = "Deleted \"${doc.title}\"")
                }
            }.onFailure { err ->
                filtersState.update {
                    it.copy(isAdminBusy = false, adminErrorMessage = err.localizedMessage)
                }
            }
        }
    }

    fun grantAdminAccess(targetUid: String, targetEmail: String, displayName: String) {
        if (isGuestMode) {
            filtersState.update {
                it.copy(adminErrorMessage = "Sign in with Google as an Admin to grant roles.")
            }
            return
        }
        if (isDemoMode) {
            val cleanEmail = targetEmail.trim()
            if (targetUid.isBlank() || !cleanEmail.contains("@")) {
                filtersState.update {
                    it.copy(adminErrorMessage = "Enter a valid User UID and email address.")
                }
            } else {
                filtersState.update {
                    it.copy(adminStatusMessage = "Test Admin Sandbox: granted Admin Studio preview role to $cleanEmail")
                }
            }
            return
        }
        viewModelScope.launch {
            filtersState.update { it.copy(isAdminBusy = true, adminErrorMessage = null) }
            val res = firestoreRepository.grantAdminAccess(targetUid, targetEmail, displayName)
            res.onSuccess {
                filtersState.update {
                    it.copy(isAdminBusy = false, adminStatusMessage = "Admin access granted to $targetEmail")
                }
            }.onFailure { err ->
                filtersState.update {
                    it.copy(isAdminBusy = false, adminErrorMessage = err.localizedMessage)
                }
            }
        }
    }

    fun dismissAdminMessages() {
        filtersState.update { it.copy(adminStatusMessage = null, adminErrorMessage = null) }
    }

    // ---- Parental Controls & Preferences Sync ----

    fun requestToggleChannelParentalLock(channel: ChannelEntity) {
        val prefs = uiState.value.preferences
        if (prefs.parentalLockEnabled && prefs.hasPinConfigured && channel.isLockedByParent) {
            filtersState.update {
                it.copy(pinPrompt = PinPromptRequest.ToggleChannelLock(channel), pinErrorMessage = null)
            }
        } else {
            viewModelScope.launch {
                repository.setChannelParentalLock(channel.id, !channel.isLockedByParent)
            }
        }
    }

    fun requestEnableOrDisableParentalLock(enable: Boolean) {
        val prefs = uiState.value.preferences
        if (enable) {
            if (prefs.hasPinConfigured) {
                viewModelScope.launch {
                    preferencesRepository.setParentalLock(true)
                    syncPrefsToCloud(prefs.copy(parentalLockEnabled = true))
                }
            } else {
                filtersState.update {
                    it.copy(pinPrompt = PinPromptRequest.SetupNewPin, pinErrorMessage = null)
                }
            }
        } else {
            if (prefs.hasPinConfigured) {
                filtersState.update {
                    it.copy(pinPrompt = PinPromptRequest.DisableParentalLock, pinErrorMessage = null)
                }
            } else {
                viewModelScope.launch {
                    preferencesRepository.setParentalLock(false)
                    syncPrefsToCloud(prefs.copy(parentalLockEnabled = false))
                }
            }
        }
    }

    fun requestChangeMaxRating(rating: MaturityRating) {
        val prefs = uiState.value.preferences
        if (prefs.parentalLockEnabled && prefs.hasPinConfigured && rating.level > prefs.maxAllowedRating.level) {
            filtersState.update {
                it.copy(pinPrompt = PinPromptRequest.ChangeMaxRating(rating), pinErrorMessage = null)
            }
        } else {
            viewModelScope.launch {
                preferencesRepository.setMaxAllowedRating(rating)
                syncPrefsToCloud(prefs.copy(maxAllowedRating = rating))
            }
        }
    }

    fun requestSetupNewPin() {
        filtersState.update {
            it.copy(pinPrompt = PinPromptRequest.SetupNewPin, pinErrorMessage = null)
        }
    }

    fun enterKidsCorner() {
        val prefs = uiState.value.preferences
        if (!prefs.hasPinConfigured) {
            filtersState.update {
                it.copy(pinPrompt = PinPromptRequest.SetupPinForKidsCorner, pinErrorMessage = null)
            }
            return
        }
        viewModelScope.launch {
            preferencesRepository.setKidsCornerLocked(true)
            filtersState.update { it.copy(pinPrompt = null, pinErrorMessage = null) }
        }
    }

    fun requestExitKidsCorner() {
        val prefs = uiState.value.preferences
        if (!prefs.hasPinConfigured) {
            viewModelScope.launch {
                preferencesRepository.setKidsCornerLocked(false)
            }
            return
        }
        filtersState.update {
            it.copy(pinPrompt = PinPromptRequest.ExitKidsCorner, pinErrorMessage = null)
        }
    }

    fun submitPin(pinInput: String, onUnlockedChannel: (String) -> Unit = {}) {
        val prompt = filtersState.value.pinPrompt ?: return
        val prefs = uiState.value.preferences

        if (prompt is PinPromptRequest.SetupNewPin || prompt is PinPromptRequest.SetupPinForKidsCorner) {
            if (pinInput.length != 4 || !pinInput.all { it.isDigit() }) {
                filtersState.update { it.copy(pinErrorMessage = "Enter a 4-digit numeric PIN") }
                return
            }
            viewModelScope.launch {
                preferencesRepository.setParentalLock(enabled = true, pin = pinInput)
                if (prompt is PinPromptRequest.SetupPinForKidsCorner) {
                    preferencesRepository.setKidsCornerLocked(true)
                }
                syncPrefsToCloud(prefs.copy(parentalLockEnabled = true))
                filtersState.update { it.copy(pinPrompt = null, pinErrorMessage = null) }
            }
            return
        }

        val matchesConfiguredPin = if (prefs.parentalPinHash.isEmpty()) {
            pinInput == "1234"
        } else {
            preferencesRepository.verifyPin(pinInput, prefs.parentalPinHash)
        }
        if (!matchesConfiguredPin) {
            filtersState.update { it.copy(pinErrorMessage = "Incorrect PIN (default is 1234 unless changed in Settings).") }
            return
        }

        filtersState.update { it.copy(pinPrompt = null, pinErrorMessage = null) }
        when (prompt) {
            is PinPromptRequest.UnlockChannel -> {
                unlockedChannelIdsThisSession.update { it + prompt.channel.id }
                startChannelPlayback(prompt.channel)
                onUnlockedChannel(prompt.channel.id)
            }
            is PinPromptRequest.ToggleChannelLock -> {
                viewModelScope.launch {
                    repository.setChannelParentalLock(prompt.channel.id, !prompt.channel.isLockedByParent)
                }
            }
            is PinPromptRequest.DisableParentalLock -> {
                viewModelScope.launch {
                    preferencesRepository.setParentalLock(false)
                    syncPrefsToCloud(prefs.copy(parentalLockEnabled = false))
                }
            }
            is PinPromptRequest.ExitKidsCorner -> {
                viewModelScope.launch {
                    preferencesRepository.setKidsCornerLocked(false)
                }
            }
            is PinPromptRequest.ChangeMaxRating -> {
                viewModelScope.launch {
                    preferencesRepository.setMaxAllowedRating(prompt.rating)
                    syncPrefsToCloud(prefs.copy(maxAllowedRating = prompt.rating))
                }
            }
            PinPromptRequest.SetupNewPin, PinPromptRequest.SetupPinForKidsCorner -> Unit
        }
    }

    fun dismissPinPrompt() {
        filtersState.update { it.copy(pinPrompt = null, pinErrorMessage = null) }
    }

    fun setThemeMode(mode: ThemeMode) {
        val prefs = uiState.value.preferences
        val syncedPalette = when {
            mode == ThemeMode.LIGHT -> ThemePalette.CLEAN_MINIMALIST
            prefs.themePalette == ThemePalette.CLEAN_MINIMALIST -> ThemePalette.CINEMATIC_DARK
            else -> prefs.themePalette
        }
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
            syncPrefsToCloud(prefs.copy(themeMode = mode, themePalette = syncedPalette))
        }
    }

    fun setThemePalette(palette: ThemePalette) {
        val prefs = uiState.value.preferences
        val mappedMode = if (palette.isDark) ThemeMode.DARK else ThemeMode.LIGHT
        viewModelScope.launch {
            preferencesRepository.setThemePalette(palette)
            syncPrefsToCloud(prefs.copy(themeMode = mappedMode, themePalette = palette))
        }
    }

    fun setPreferredAudioLanguage(code: String) {
        val prefs = uiState.value.preferences
        viewModelScope.launch {
            preferencesRepository.setPreferredAudioLanguage(code)
            playerManager.applyPreferredAudioLanguage(code)
            syncPrefsToCloud(prefs.copy(preferredAudioLanguage = code))
        }
    }

    fun setLowLatencyMode(enabled: Boolean) {
        val prefs = uiState.value.preferences
        viewModelScope.launch {
            preferencesRepository.setLowLatencyMode(enabled)
            syncPrefsToCloud(prefs.copy(lowLatencyModeEnabled = enabled))
        }
    }

    fun setVerifiedOnlyFilter(enabled: Boolean) {
        val prefs = uiState.value.preferences
        viewModelScope.launch {
            preferencesRepository.setVerifiedOnlyFilter(enabled)
            syncPrefsToCloud(prefs.copy(verifiedOnlyFilter = enabled))
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch { preferencesRepository.setOnboardingCompleted(true) }
    }

    fun replayOnboarding() {
        viewModelScope.launch { preferencesRepository.setOnboardingCompleted(false) }
    }

    fun clearMediaCache() {
        viewModelScope.launch(Dispatchers.IO) {
            MediaCacheProvider.clearCache(getApplication())
            refreshCacheMetrics()
        }
    }

    fun refreshCacheMetrics() {
        viewModelScope.launch(Dispatchers.IO) {
            val bytes = MediaCacheProvider.getCacheUsedBytes(getApplication())
            val mb = bytes.toDouble() / (1024.0 * 1024.0)
            filtersState.update { it.copy(cacheUsedMb = mb) }
        }
    }

    fun selectVodGenre(genre: String) {
        filtersState.update { it.copy(selectedVodGenre = genre) }
    }

    fun selectYoutubeGenre(genre: String) {
        filtersState.update { it.copy(selectedYoutubeGenre = genre) }
    }

    fun selectVodSort(sort: CatalogSortOption) {
        filtersState.update { it.copy(vodSortOption = sort) }
    }

    fun setHdOnlyVodFilter(enabled: Boolean) {
        val prefs = uiState.value.preferences
        viewModelScope.launch {
            preferencesRepository.setHdOnlyVodFilter(enabled)
            syncPrefsToCloud(prefs.copy(hdOnlyVodFilter = enabled))
        }
    }

    fun setDataSaverEnabled(enabled: Boolean) {
        playerManager.setDataSaverMode(enabled)
        viewModelScope.launch {
            preferencesRepository.setDataSaverEnabled(enabled)
        }
    }

    fun crawlIndiaAndNepalLive() {
        if (filtersState.value.isSyncing) return
        viewModelScope.launch {
            filtersState.update {
                it.copy(
                    isSyncing = true,
                    syncStatusMessage = "Crawling LyngSat & IPTV-Org for Nepal & India..."
                )
            }
            val nepalCountry = CountryInfo("np", "Nepal", "🇳🇵", "Nepal", "Asia")
            val indiaCountry = CountryInfo("in", "India", "🇮🇳", "India", "Asia")
            val npSummary = repository.syncCountryFromLyngsat(nepalCountry)
            val inSummary = repository.syncCountryFromLyngsat(indiaCountry)
            refreshCacheMetrics()
            filtersState.update {
                it.copy(
                    isSyncing = false,
                    syncStatusMessage = "Synced Nepal (${npSummary.verifiedStreams}) & India (${inSummary.verifiedStreams}) verified live streams."
                )
            }
        }
    }

    fun crawlYouTubeMoviesAndStories() {
        if (filtersState.value.isSyncing) return
        viewModelScope.launch {
            filtersState.update {
                it.copy(
                    isSyncing = true,
                    syncStatusMessage = "Crawling official YouTube Cinema & Story RSS feeds..."
                )
            }
            val service = com.example.data.network.StudioYouTubeRssService()
            val movieItems = withContext(Dispatchers.IO) {
                runCatching { service.fetchAllStudioFeeds() }.getOrDefault(emptyList())
            }
            val storyItems = withContext(Dispatchers.IO) {
                service.verifiedStorySources.flatMap { src ->
                    runCatching { service.fetchStudioFeed(src) }.getOrDefault(emptyList())
                }
            }
            val combined = (movieItems + storyItems).distinctBy { it.id }
            if (combined.isNotEmpty()) {
                repository.bulkUpsertDiscoveredCatalog(combined)
                refreshCacheMetrics()
            }
            filtersState.update {
                it.copy(
                    isSyncing = false,
                    syncStatusMessage = "Crawled ${movieItems.size} quality-scored movies/shows & ${storyItems.size} YouTube story releases."
                )
            }
        }
    }

    fun togglePreferredGenre(genre: String) {
        val current = uiState.value.preferences.preferredGenres
        val next = if (current.any { it.equals(genre, ignoreCase = true) }) {
            current.filterNot { it.equals(genre, ignoreCase = true) }
        } else {
            current + genre
        }
        setPreferredGenres(next)
    }

    fun setPreferredGenres(genres: List<String>) {
        val prefs = uiState.value.preferences
        viewModelScope.launch {
            preferencesRepository.setPreferredGenres(genres)
            syncPrefsToCloud(prefs.copy(preferredGenres = genres))
        }
    }

    private suspend fun syncPrefsToCloud(prefs: UserPreferences) {
        if (bypassCloudSync) return
        firestoreRepository.saveCloudPreferences(
            uid = currentUserId,
            themeMode = prefs.themeMode,
            preferredAudioLanguage = prefs.preferredAudioLanguage,
            maxAllowedRating = prefs.maxAllowedRating,
            parentalLockEnabled = prefs.parentalLockEnabled,
            lowLatencyEnabled = prefs.lowLatencyModeEnabled,
            verifiedOnly = prefs.verifiedOnlyFilter,
            preferredGenres = prefs.preferredGenres,
            hdOnlyVodFilter = prefs.hdOnlyVodFilter
        )
    }

    // ---- Watch History & Continue Watching ----

    fun savePlaybackProgress(channel: ChannelEntity, positionMs: Long, durationMs: Long) {
        if (positionMs <= 0L || durationMs <= 0L) return
        val now = System.currentTimeMillis()
        val fraction = (positionMs.toDouble() / durationMs.toDouble()).toFloat().coerceIn(0f, 1f)
        val completed = fraction >= 0.92f
        val entry = WatchHistoryEntity(
            streamId = channel.id,
            title = channel.name,
            sourceType = channel.contentType.name,
            thumbnailUrl = channel.logoUrl,
            category = channel.category,
            durationLabel = channel.durationLabel,
            positionMs = positionMs,
            durationMs = durationMs,
            completed = completed,
            seriesId = channel.seriesId,
            seasonNumber = channel.seasonNumber,
            episodeNumber = channel.episodeNumber,
            watchedAtMs = now
        )
        viewModelScope.launch {
            repository.saveWatchProgress(entry)
            if (!bypassCloudSync) {
                firestoreRepository.saveWatchProgress(currentUserId, entry)
            }
        }
        if (completed) {
            recordCompletedPlayback(channel.id)
        }
    }

    fun toggleEpisodeComplete(channel: ChannelEntity, completed: Boolean) {
        val now = System.currentTimeMillis()
        val existing = uiState.value.watchHistory.firstOrNull { it.streamId == channel.id }
        val durationMs = (existing?.durationMs ?: 1000L).coerceAtLeast(1000L)
        val entry = WatchHistoryEntity(
            streamId = channel.id,
            title = channel.name,
            sourceType = channel.contentType.name,
            thumbnailUrl = channel.logoUrl,
            category = channel.category,
            durationLabel = channel.durationLabel,
            positionMs = if (completed) durationMs else 0L,
            durationMs = durationMs,
            completed = completed,
            seriesId = channel.seriesId,
            seasonNumber = channel.seasonNumber,
            episodeNumber = channel.episodeNumber,
            watchedAtMs = now
        )
        viewModelScope.launch {
            repository.saveWatchProgress(entry)
            if (!bypassCloudSync) {
                firestoreRepository.saveWatchProgress(currentUserId, entry)
            }
        }
        if (completed) {
            recordCompletedPlayback(channel.id)
        }
    }

    fun resumePositionFor(channelId: String): Long {
        val item = uiState.value.continueWatching.firstOrNull { it.streamId == channelId }
        return if (item != null && !item.completed) item.positionMs else 0L
    }

    fun removeWatchHistoryItem(streamId: String) {
        viewModelScope.launch {
            repository.deleteWatchHistory(streamId)
            if (!bypassCloudSync) {
                firestoreRepository.deleteWatchHistoryEntry(currentUserId, streamId)
            }
        }
    }

    fun clearAllWatchHistory() {
        viewModelScope.launch {
            repository.clearAllWatchHistory()
            if (!bypassCloudSync) {
                firestoreRepository.clearAllWatchHistory(currentUserId)
            }
        }
    }

    fun clearLocalSessionLibraryOnSignOut() {
        viewModelScope.launch {
            repository.clearUserLocalLibraryData()
            preferencesRepository.clearPendingGuestFavoriteIds()
            preferencesRepository.clearPendingGuestWatchlistIds()
        }
    }

    fun toggleFavoriteStory(storyId: String) {
        viewModelScope.launch {
            preferencesRepository.toggleFavoriteStoryId(storyId)
        }
    }

    fun deleteAccountAndCloudData(
        context: android.content.Context,
        onResult: (success: Boolean, message: String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                stopPlayback()
                if (!bypassCloudSync && currentUserId.isNotBlank()) {
                    val cloudRes = firestoreRepository.deleteUserCloudData(currentUserId)
                    if (cloudRes.isFailure) {
                        onResult(
                            false,
                            cloudRes.exceptionOrNull()?.localizedMessage
                                ?: "Unable to clear cloud data right now. Please check your connection."
                        )
                        return@launch
                    }
                    val user = Firebase.auth.currentUser
                    if (user != null) {
                        user.delete().await()
                    }
                }
                repository.clearUserLocalLibraryData()
                preferencesRepository.clearAccountSessionKeys()
                GoogleAuthHelper.signOut(context)
                onResult(true, "Your account and personal data have been permanently deleted.")
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                val msg = if (e.message?.contains("recent", ignoreCase = true) == true) {
                    "For security, please sign out and sign in again with Google before deleting your account."
                } else {
                    e.localizedMessage ?: "Account deletion failed. Please try again."
                }
                onResult(false, msg)
            }
        }
    }

    fun nextEpisodeFor(channelId: String): ChannelEntity? {
        val all = uiState.value.allChannels
        val currentItem = all.firstOrNull { it.channel.id == channelId } ?: return null
        val currentChannel = currentItem.channel
        if (!currentChannel.isSeriesEpisode || currentChannel.seriesId.isBlank()) return null
        val group = uiState.value.seriesGroups.firstOrNull { it.seriesId == currentChannel.seriesId } ?: return null
        val idx = group.episodes.indexOfFirst { it.channel.id == currentChannel.id }
        if (idx in 0 until group.episodes.size - 1) {
            return group.episodes[idx + 1].channel
        }
        return null
    }

    // ---- Watchlists & Playlists ----

    fun createWatchlist(name: String, description: String = "") {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return
        val now = System.currentTimeMillis()
        val id = "wl_$now"
        val entity = WatchlistEntity(
            id = id,
            name = cleanName,
            description = description.trim(),
            streamIdsCsv = "",
            updatedAtMs = now
        )
        viewModelScope.launch {
            repository.upsertWatchlist(entity)
            if (isGuestMode) {
                preferencesRepository.setPendingGuestWatchlist(id, true)
            }
            if (!bypassCloudSync) {
                firestoreRepository.saveWatchlist(currentUserId, entity)
            }
        }
    }

    fun toggleStreamInWatchlist(watchlistId: String, streamId: String) {
        viewModelScope.launch {
            val list = uiState.value.watchlists.firstOrNull { it.id == watchlistId } ?: return@launch
            val currentIds = list.streamIds.toMutableList()
            if (streamId in currentIds) {
                currentIds.remove(streamId)
            } else {
                currentIds.add(streamId)
            }
            val updated = list.copy(
                streamIdsCsv = currentIds.joinToString(","),
                updatedAtMs = System.currentTimeMillis()
            )
            repository.upsertWatchlist(updated)
            if (isGuestMode) {
                preferencesRepository.setPendingGuestWatchlist(watchlistId, true)
            }
            if (!bypassCloudSync) {
                firestoreRepository.saveWatchlist(currentUserId, updated)
            }
        }
    }

    fun deleteWatchlist(watchlistId: String) {
        viewModelScope.launch {
            repository.deleteWatchlist(watchlistId)
            if (isGuestMode) {
                preferencesRepository.setPendingGuestWatchlist(watchlistId, false)
            }
            if (!bypassCloudSync) {
                firestoreRepository.deleteWatchlist(currentUserId, watchlistId)
            }
        }
    }

    // ---- Viewer Ratings ----

    fun submitUserRating(streamId: String, rating: Int, reviewNote: String = "") {
        val clamped = rating.coerceIn(1, 5)
        val entity = UserRatingEntity(
            streamId = streamId,
            rating = clamped.toFloat(),
            reviewNote = reviewNote.trim(),
            updatedAtMs = System.currentTimeMillis()
        )
        viewModelScope.launch {
            repository.upsertUserRating(entity)
            if (!bypassCloudSync) {
                firestoreRepository.saveUserRating(currentUserId, entity)
            }
        }
    }

    // ---- Live XMLTV EPG Sync ----

    fun refreshXmltvGuide(force: Boolean = true) {
        if (isSyncingXmltvFlow.value) return
        viewModelScope.launch {
            isSyncingXmltvFlow.value = true
            filtersState.update { it.copy(syncStatusMessage = "Syncing live XMLTV schedules from epg.pw...") }
            val report = repository.refreshXmltvGuide(force = force)
            isSyncingXmltvFlow.value = false
            val msg = if (report.errorMessage == null) {
                "XMLTV Live Guide synced (${report.programs.size} programs across ${report.matchedChannelIds.size} channels)"
            } else {
                "XMLTV Guide: using rolling guide (${report.errorMessage})"
            }
            filtersState.update { it.copy(syncStatusMessage = msg) }
        }
    }

    // ---- Theater Extras (Speed, Audio Only, Sleep Timer) ----

    fun setPlaybackSpeed(speed: Float) = playerManager.setPlaybackSpeed(speed)
    fun setAudioOnlyMode(enabled: Boolean) = playerManager.setAudioOnlyMode(enabled)

    fun setSleepTimerMinutes(minutes: Int) {
        sleepTimerJob?.cancel()
        sleepTimerEndOfEpisodeFlow.value = false
        sleepTimerPausedNoticeFlow.value = false
        if (minutes <= 0) {
            playerManager.setPlayerVolume(1.0f)
            sleepTimerPresetMinutesFlow.value = null
            sleepTimerRemainingFlow.value = null
            return
        }
        val targetDurationMs = minutes * 60 * 1000L
        playerManager.setPlayerVolume(1.0f)
        sleepTimerPresetMinutesFlow.value = minutes
        sleepTimerRemainingFlow.value = targetDurationMs
        sleepTimerJob = viewModelScope.launch {
            var remaining = targetDurationMs
            while (remaining > 0L) {
                delay(1000L)
                remaining = (remaining - 1000L).coerceAtLeast(0L)
                sleepTimerRemainingFlow.value = if (remaining > 0L) remaining else null
                if (remaining in 1L..10_000L) {
                    val fadedVol = (remaining.toFloat() / 10_000f).coerceIn(0.05f, 1.0f)
                    playerManager.setPlayerVolume(fadedVol)
                }
            }
            val currentPlayback = playerManager.state.value
            val currentChannel = currentPlayback.activeChannel
            val player = currentPlayback.player
            if (currentChannel != null && player != null) {
                val pos = player.currentPosition.coerceAtLeast(0L)
                val dur = player.duration.takeIf { it > 0L } ?: 0L
                if (pos > 0L && dur > 0L) {
                    savePlaybackProgress(currentChannel, pos, dur)
                }
            }
            playerManager.pausePlayback()
            playerManager.setPlayerVolume(1.0f)
            sleepTimerRemainingFlow.value = null
            sleepTimerPresetMinutesFlow.value = null
            sleepTimerPausedNoticeFlow.value = true
        }
    }

    fun setSleepTimerEndOfEpisode(enabled: Boolean) {
        sleepTimerJob?.cancel()
        playerManager.setPlayerVolume(1.0f)
        sleepTimerRemainingFlow.value = null
        sleepTimerPresetMinutesFlow.value = null
        sleepTimerPausedNoticeFlow.value = false
        sleepTimerEndOfEpisodeFlow.value = enabled
    }

    fun dismissSleepTimerPausedNotice() {
        sleepTimerPausedNoticeFlow.value = false
    }

    // ---- Ask SauraTV AI Finder ----

    fun askAiCatalogFinder(query: String) {
        val clean = query.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            aiFinderStateFlow.value = AiFinderUiState.Loading
            try {
                val allCatalog = uiState.value.allChannels
                val result = aiFinderService.findMatchingStreams(clean, allCatalog)
                aiFinderStateFlow.value = AiFinderUiState.Success(
                    query = clean,
                    assistantMessage = result.assistantMessage,
                    matches = result.matches
                )
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                aiFinderStateFlow.value = AiFinderUiState.Error(
                    e.localizedMessage ?: "Unable to get AI recommendations right now."
                )
            }
        }
    }

    fun clearAiCatalogFinder() {
        aiFinderStateFlow.value = AiFinderUiState.Idle
    }

    // ---- Live Sports Tracker, Breaking News Desk & AI Mood / Recaps ----

    fun refreshSportsAndNews(forceLoadingIndicator: Boolean = false) {
        viewModelScope.launch {
            if (forceLoadingIndicator || _sportsNewsState.value is SportsNewsUiState.Idle || _sportsNewsState.value is SportsNewsUiState.Error) {
                _sportsNewsState.value = SportsNewsUiState.Loading
            }
            try {
                val snapshot = liveSportsNewsService.fetchLiveSnapshot()
                val timeLabel = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
                _sportsNewsState.value = SportsNewsUiState.Ready(
                    matches = snapshot.matches,
                    headlines = snapshot.headlines,
                    updatedAtLabel = timeLabel
                )
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                if (_sportsNewsState.value !is SportsNewsUiState.Ready) {
                    _sportsNewsState.value = SportsNewsUiState.Error(
                        e.localizedMessage ?: "Live sports & news feeds are temporarily unavailable."
                    )
                }
            }
        }
    }

    fun resolveChannelForSportsOrNews(
        query: String,
        region: NewsRegionPillar,
        isNews: Boolean
    ): ChannelEntity? = LiveSportsAndNewsService.resolveChannelForSportOrNews(
        query = query,
        regionHint = region,
        catalog = uiState.value.allChannels,
        isNews = isNews
    )?.channel

    fun generateMoodPlaylist(moodPrompt: String) {
        val clean = moodPrompt.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            _aiMoodState.value = AiMoodUiState.Loading
            try {
                val result = sauraAiCompanionService.curateMoodPlaylist(clean, uiState.value.allChannels)
                _aiMoodState.value = AiMoodUiState.Success(
                    moodPrompt = clean,
                    rationale = result.rationale,
                    picks = result.picks
                )
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                _aiMoodState.value = AiMoodUiState.Error(
                    e.localizedMessage ?: "Mood curation is temporarily unavailable."
                )
            }
        }
    }

    fun clearMoodPlaylist() {
        _aiMoodState.value = AiMoodUiState.Idle
    }

    fun generateSpoilerSafeRecap(
        itemId: String,
        title: String,
        category: String,
        description: String,
        progressPct: Int
    ) {
        val current = _episodeRecapStates.value[itemId]
        if (current is EpisodeRecapUiState.Ready || current is EpisodeRecapUiState.Loading) return
        viewModelScope.launch {
            _episodeRecapStates.update { it + (itemId to EpisodeRecapUiState.Loading) }
            try {
                val recap = sauraAiCompanionService.generateSpoilerSafeRecap(
                    itemId = itemId,
                    title = title,
                    category = category,
                    description = description,
                    progressPct = progressPct
                )
                _episodeRecapStates.update { it + (itemId to EpisodeRecapUiState.Ready(recap)) }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                _episodeRecapStates.update {
                    it + (itemId to EpisodeRecapUiState.Error(
                        e.localizedMessage ?: "Recap unavailable right now."
                    ))
                }
            }
        }
    }

    fun summarizeBreakingNewsHeadlines() {
        val ready = _sportsNewsState.value as? SportsNewsUiState.Ready ?: return
        if (ready.headlines.isEmpty()) return
        viewModelScope.launch {
            _newsDigestState.value = NewsDigestUiState.Loading
            try {
                val digest = sauraAiCompanionService.summarizeBreakingNews(ready.headlines)
                _newsDigestState.value = NewsDigestUiState.Ready(digest)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                _newsDigestState.value = NewsDigestUiState.Error(
                    e.localizedMessage ?: "Calm digest is temporarily unavailable."
                )
            }
        }
    }

    fun selectVideoQuality(preset: VideoQualityPreset) = playerManager.selectVideoQuality(preset)
    fun selectAudioTrack(option: TrackOption) = playerManager.selectAudioTrack(option)
    fun selectSubtitleTrack(option: TrackOption) = playerManager.selectSubtitleTrack(option)
    fun disableSubtitles() = playerManager.disableSubtitles()
    fun seekToLiveEdge() = playerManager.seekToLiveEdge()
    fun togglePlayPause() {
        sleepTimerPausedNoticeFlow.value = false
        playerManager.setPlayerVolume(1.0f)
        playerManager.togglePlayPause()
    }
    fun pausePlayback() = playerManager.pausePlayback()
    fun stopPlayback() {
        failoverJob?.cancel()
        failoverJob = null
        sleepTimerJob?.cancel()
        sleepTimerRemainingFlow.value = null
        sleepTimerPresetMinutesFlow.value = null
        sleepTimerEndOfEpisodeFlow.value = false
        sleepTimerPausedNoticeFlow.value = false
        playerManager.setPlayerVolume(1.0f)
        playerManager.stopPlayback()
    }

    // ---- Daily Habit Loop, Movie Reviews Hub & Study Groups Lounge ----

    fun recordHabitSessionMinutes(minutesDelta: Int = 1) {
        viewModelScope.launch {
            preferencesRepository.recordDailyHabitMinutes(minutesDelta)
            val updated = preferencesRepository.preferencesFlow.first()
            if (!bypassCloudSync) {
                communityRepository.syncDailyStreakToCloud(
                    uid = currentUserId,
                    streakDays = updated.currentStreakDays,
                    longestStreakDays = updated.longestStreakDays,
                    lastActiveDateIso = updated.lastActiveDateIso,
                    streakFreezeAvailable = updated.streakFreezeAvailable,
                    dailyActiveMinutes = updated.dailyActiveMinutes
                )
            }
        }
    }

    fun triggerOneTapInstantPlay(onAllowed: (String) -> Unit) {
        val state = uiState.value
        val resumeChannel = state.continueWatching.firstOrNull()?.let { hist ->
            state.allChannels.firstOrNull { it.channel.id == hist.streamId }?.let { it to hist.positionMs }
        }
        if (resumeChannel != null) {
            recordHabitSessionMinutes(2)
            requestPlayChannel(resumeChannel.first.channel, onAllowed, resumePositionMs = resumeChannel.second)
            return
        }
        val bestCandidate = state.recentPositiveMovies.firstOrNull { !isChannelRestricted(it.channel) }
            ?: state.playableMovies.firstOrNull { !isChannelRestricted(it.channel) }
            ?: state.liveTvChannels.firstOrNull { !isChannelRestricted(it.channel) }
            ?: state.allChannels.firstOrNull { !isChannelRestricted(it.channel) }
        if (bestCandidate != null) {
            recordHabitSessionMinutes(2)
            requestPlayChannel(bestCandidate.channel, onAllowed)
        }
    }

    fun submitCommunityReview(
        streamId: String,
        streamTitle: String,
        posterUrl: String?,
        starRating: Double,
        headline: String,
        reviewText: String,
        containsSpoilers: Boolean,
        verdictTag: ReviewVerdictTag
    ) {
        if (reviewText.trim().isEmpty()) return
        val author = currentUserEmail.substringBefore("@").ifBlank { "SauraTV Viewer" }
        val optimistic = MediaReviewEntryDoc(
            id = if (bypassCloudSync) "rev_${System.currentTimeMillis()}" else currentUserId,
            userId = currentUserId,
            authorName = author,
            streamId = streamId,
            streamTitle = streamTitle,
            posterUrl = posterUrl,
            starRating = starRating.coerceIn(0.5, 5.0),
            headline = headline.trim().ifBlank { verdictTag.label },
            reviewText = reviewText.trim(),
            containsSpoilers = containsSpoilers,
            verdictTag = verdictTag.name,
            watchedDateIso = java.time.LocalDate.now().toString(),
            helpfulCount = 1
        )
        starterReviewsFlow.update { cur ->
            (listOf(optimistic) + cur.filterNot { it.streamId == streamId && it.userId == currentUserId })
        }
        viewModelScope.launch {
            if (!bypassCloudSync) {
                communityRepository.submitCommunityReview(
                    uid = currentUserId,
                    authorName = author,
                    streamId = streamId,
                    streamTitle = streamTitle,
                    posterUrl = posterUrl,
                    starRating = starRating,
                    headline = headline,
                    reviewText = reviewText,
                    containsSpoilers = containsSpoilers,
                    verdictTag = verdictTag
                )
            }
            submitUserRating(streamId, starRating.roundToInt().coerceIn(1, 5), headline)
            recordHabitSessionMinutes(2)
        }
    }

    fun voteHelpfulReview(streamId: String, reviewOwnerUid: String) {
        starterReviewsFlow.update { list ->
            list.map { rev ->
                if (rev.streamId == streamId && rev.userId == reviewOwnerUid) {
                    rev.copy(helpfulCount = rev.helpfulCount + 1)
                } else rev
            }
        }
        if (bypassCloudSync) return
        viewModelScope.launch {
            communityRepository.toggleHelpfulVote(currentUserId, streamId, reviewOwnerUid)
        }
    }

    fun selectStudyGroup(groupId: String) {
        selectedStudyGroupIdFlow.value = groupId
    }

    fun createStudyGroup(
        title: String,
        subjectArea: String,
        description: String,
        activeStreamId: String?,
        activeStreamTitle: String?,
        focusDurationMin: Int,
        breakDurationMin: Int
    ) {
        if (title.trim().isEmpty()) return
        val hostName = currentUserEmail.substringBefore("@").ifBlank { "SauraTV Scholar" }
        val nowMs = System.currentTimeMillis()
        val roomId = "grp_${nowMs % 1_000_000}"
        val optimisticRoom = StudyGroupRoomDoc(
            id = roomId,
            hostUid = currentUserId,
            hostName = hostName,
            title = title.trim(),
            subjectArea = subjectArea.trim().ifBlank { "General Focus" },
            description = description.trim(),
            visibility = "PUBLIC",
            activeStreamId = activeStreamId,
            activeStreamTitle = activeStreamTitle,
            playlistStreamIds = listOfNotNull(activeStreamId),
            focusPhase = StudyFocusPhase.FOCUS.name,
            focusDurationMin = focusDurationMin.coerceIn(5, 120),
            breakDurationMin = breakDurationMin.coerceIn(1, 30),
            phaseStartedAtMs = nowMs,
            phaseEndsAtMs = nowMs + focusDurationMin.coerceIn(5, 120) * 60_000L,
            memberCount = 1
        )
        starterStudyRoomsFlow.update { listOf(optimisticRoom) + it }
        selectedStudyGroupIdFlow.value = roomId
        if (bypassCloudSync) return
        viewModelScope.launch {
            val res = communityRepository.createStudyGroup(
                hostUid = currentUserId,
                hostName = hostName,
                title = title,
                subjectArea = subjectArea,
                description = description,
                visibility = "PUBLIC",
                activeStreamId = activeStreamId,
                activeStreamTitle = activeStreamTitle,
                focusDurationMin = focusDurationMin,
                breakDurationMin = breakDurationMin
            )
            res.onSuccess { createdId ->
                selectedStudyGroupIdFlow.value = createdId
            }
        }
    }

    fun joinOrUpdateStudyGoal(group: StudyGroupRoomDoc, goalText: String, completed: Boolean) {
        val displayName = currentUserEmail.substringBefore("@").ifBlank { "SauraTV Learner" }
        if (bypassCloudSync) return
        viewModelScope.launch {
            communityRepository.joinOrUpdateMemberGoal(
                groupId = group.id,
                uid = currentUserId,
                displayName = displayName,
                goalText = goalText,
                roomVisibility = group.visibility,
                streakDays = uiState.value.habitStats.currentStreakDays,
                goalCompleted = completed
            )
        }
    }

    fun toggleStudyPomodoroPhase(group: StudyGroupRoomDoc) {
        val nextPhase = if (group.phase == StudyFocusPhase.FOCUS) StudyFocusPhase.BREAK else StudyFocusPhase.FOCUS
        val nextDuration = if (nextPhase == StudyFocusPhase.FOCUS) group.focusDurationMin else group.breakDurationMin
        val nowMs = System.currentTimeMillis()
        starterStudyRoomsFlow.update { rooms ->
            rooms.map { r ->
                if (r.id == group.id) {
                    r.copy(
                        focusPhase = nextPhase.name,
                        phaseStartedAtMs = nowMs,
                        phaseEndsAtMs = nowMs + nextDuration * 60_000L
                    )
                } else r
            }
        }
        recordHabitSessionMinutes(if (nextPhase == StudyFocusPhase.BREAK) group.focusDurationMin else 1)
        if (bypassCloudSync) return
        viewModelScope.launch {
            communityRepository.togglePomodoroPhase(group.id, nextPhase, nextDuration)
        }
    }

    fun postStudyNote(
        group: StudyGroupRoomDoc,
        timestampLabel: String,
        noteText: String
    ) {
        val body = noteText.trim()
        if (body.isEmpty()) return
        val author = currentUserEmail.substringBefore("@").ifBlank { "Learner" }
        val localNote = StudyGroupNoteDoc(
            id = "note_${System.currentTimeMillis()}",
            userId = currentUserId,
            authorName = author,
            streamId = group.id,
            timestampLabel = timestampLabel.trim().ifBlank { "00:00" },
            noteText = body,
            roomVisibility = group.visibility
        )
        localStudyNotesFlow.update { listOf(localNote) + it }
        if (bypassCloudSync) return
        viewModelScope.launch {
            communityRepository.postStudyNote(
                groupId = group.id,
                uid = currentUserId,
                authorName = author,
                streamId = group.activeStreamId,
                timestampLabel = timestampLabel,
                noteText = body,
                roomVisibility = group.visibility
            )
        }
    }

    fun batchImportWorldPack(packType: String) {
        viewModelScope.launch {
            filtersState.update {
                it.copy(
                    isAdminBusy = true,
                    adminErrorMessage = null,
                    adminStatusMessage = "Importing $packType pack into SauraTV..."
                )
            }
            val bundle = runCatching { globalFreeMediaService.fetchLiveDiscoveryBundle() }.getOrNull()
            if (bundle == null) {
                filtersState.update {
                    it.copy(isAdminBusy = false, adminErrorMessage = "Network error while loading global media pack.")
                }
                return@launch
            }
            val selectedItems = when {
                packType.contains("EDU", true) -> bundle.openCoursesAndVaults.filter {
                    it.category.contains("Study", true) || it.sourceOrigin.contains("MIT", true) || it.sourceOrigin.contains("NPTEL", true)
                }
                packType.contains("NASA", true) -> bundle.openCoursesAndVaults.filter {
                    it.sourceOrigin.contains("NASA", true)
                }
                packType.contains("VAULT", true) -> bundle.openCoursesAndVaults.filter {
                    it.sourceOrigin.contains("Archive", true) || it.sourceOrigin.contains("Mosfilm", true)
                }
                else -> bundle.openCoursesAndVaults
            }.ifEmpty { bundle.openCoursesAndVaults }

            repository.bulkUpsertDiscoveredCatalog(selectedItems)
            if (bundle.releaseRadar.isNotEmpty()) {
                releaseRadarFlow.value = bundle.releaseRadar
            }
            filtersState.update {
                it.copy(
                    isAdminBusy = false,
                    adminStatusMessage = "Imported ${selectedItems.size} verified $packType titles + ${bundle.releaseRadar.size} Release Radar entries."
                )
            }
        }
    }

    fun quarantineBrokenStream(channelId: String) {
        viewModelScope.launch {
            repository.quarantineBrokenStream(channelId)
            filtersState.update {
                it.copy(adminStatusMessage = "Quarantined broken stream ($channelId) from viewer surfaces.")
            }
        }
    }

    fun quarantineAllBrokenStreams() {
        viewModelScope.launch {
            val all = uiState.value.studioStreams
            val broken = all.filter { item ->
                val ch = item.channel
                ch.verificationStatus == VerificationStatus.UNREACHABLE.name ||
                    !ch.streamUrl.startsWith("http", ignoreCase = true)
            }
            broken.forEach { item ->
                repository.quarantineBrokenStream(item.channel.id)
            }
            filtersState.update {
                it.copy(adminStatusMessage = "Health audit complete: quarantined ${broken.size} broken streams.")
            }
        }
    }

    fun pinEditorialSlot(channelId: String, slot: EditorialSlot, positivePct: Int = 90) {
        viewModelScope.launch {
            repository.updateEditorialSlotAndConsensus(channelId, slot, positivePct)
            filtersState.update {
                it.copy(adminStatusMessage = "Updated editorial slot -> ${slot.label}")
            }
        }
    }

    companion object {
        fun factory(
            application: Application,
            firestoreRepository: FirestoreStreamRepository,
            currentUserId: String,
            currentUserEmail: String,
            isEmailVerified: Boolean,
            isDemoMode: Boolean = false,
            isGuestMode: Boolean = false
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                OttViewModel(
                    application = application,
                    firestoreRepository = firestoreRepository,
                    currentUserId = currentUserId,
                    currentUserEmail = currentUserEmail,
                    isEmailVerified = isEmailVerified,
                    isDemoMode = isDemoMode,
                    isGuestMode = isGuestMode
                )
            }
        }
    }
}
