package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsCricket
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.OfflineAudioManager
import com.example.data.OfflineAudioUiState
import com.example.data.OfflineDownloadStatus
import com.example.data.model.AudienceRegionFilter
import com.example.data.model.AudioStoryEpisodeDto
import com.example.data.model.CartoonComedyFilter
import com.example.data.model.ChannelEntity
import com.example.data.model.ChannelWithPrograms
import com.example.data.model.CinemaIndustryFilter
import com.example.data.model.CinemaMoodFilter
import com.example.data.model.ContentSourceType
import com.example.data.model.CountryInfo
import com.example.data.model.DecadeEraFilter
import com.example.data.model.DiscoveryHelpers
import com.example.data.model.GenreCatalog
import com.example.data.model.LiveTvSourceFilter
import com.example.data.model.PodcastShow
import com.example.data.model.PodcastTopicCategory
import com.example.data.model.RadioStyleFilter
import com.example.data.model.SeriesGroup
import com.example.data.model.SportsDiscipline
import com.example.data.model.StoryAudience
import com.example.data.model.StoryCatalog
import com.example.data.model.StoryEntry
import com.example.data.model.StoryLanguage
import com.example.data.model.ThemePalette
import com.example.data.model.VibeQuickPick
import com.example.data.model.ViewerExperienceType
import com.example.notifications.LiveReminderScheduler
import com.example.ui.components.AdFreeStatusPill
import com.example.ui.components.AudioHubMode
import com.example.ui.components.AudioStationTileCard
import com.example.ui.components.audioHubItems
import com.example.ui.components.BrandLogoMark
import com.example.ui.components.CategoryFilterRow
import com.example.ui.components.ChannelListCard
import com.example.ui.components.CinemaWideSliderCard
import com.example.ui.components.ContinueWatchingCard
import com.example.ui.components.CountrySelectorRail
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.GenrePickerSheet
import com.example.ui.components.HeroCarouselSection
import com.example.ui.components.HomeCuratedPicksRail
import com.example.ui.components.HomeDailyHabitQuickBar
import com.example.ui.components.HomeDailyStreakConciergeCard
import com.example.ui.components.HomeLoadingSkeletonSection
import com.example.ui.components.HomeRecentPositiveMoviesRail
import com.example.ui.components.HomeReleaseRadarCarousel
import com.example.ui.components.HomeReviewsPreviewRail
import com.example.ui.components.HomeStudyAndCoursesRail
import com.example.ui.components.HomeThrillerSeriesRail
import com.example.ui.components.HomeTop10RankedRail
import com.example.ui.components.HomeTopRatedTrendingCarousel
import com.example.ui.components.LiveSportsGridCard
import com.example.ui.components.LiveSportsProgramCard
import com.example.ui.components.LiveTvDirectoryControlBar
import com.example.ui.components.LiveTvGridCard
import com.example.ui.components.LiveTvSectionBanner
import com.example.ui.components.VodBrowserControlPanel
import com.example.ui.components.VodCatalogGridCard
import com.example.ui.components.MediaDetailPreviewSheet
import com.example.ui.components.MegaCatalogExplorerSheet
import com.example.ui.components.NativeAdFeedCard
import com.example.ui.components.OnNowLiveHighlightStrip
import com.example.ui.components.RatingDialog
import com.example.ui.components.SeriesCollectionCard
import com.example.ui.components.SeriesDetailSheet
import com.example.ui.components.StoryCardTile
import com.example.ui.components.StoryReaderDialog
import com.example.ui.components.SyncStatusBanner
import com.example.ui.components.ThemePalettePickerSheet
import com.example.ui.components.TikTokPreviewTile
import com.example.ui.components.VodPosterCard
import com.example.ui.components.VyoraCastButton
import com.example.ui.components.VyoraPillarIconStrip
import com.example.ui.components.WatchlistPickerSheet
import com.example.ui.components.YouTubePosterCard
import com.example.data.model.AudioStoriesCatalogLoader
import com.example.data.model.AudioStoryLangFilter
import com.example.data.model.AiMoodUiState
import com.example.data.model.AudioStoryShowDto
import com.example.data.model.EpisodeRecapUiState
import com.example.ui.components.AiMoodPickerSection
import com.example.ui.components.realAudioStoriesItems
import com.example.ui.components.storiesHubItems
import com.example.monetization.StreamMonetizationClassifier
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.PureWhite
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.viewmodel.CatalogSortOption
import com.example.ui.viewmodel.HomeSection
import com.example.ui.viewmodel.OttMainUiState
import com.google.android.gms.ads.nativead.NativeAd

@Composable
fun HomeScreen(
    state: OttMainUiState,
    isChannelRestricted: (ChannelEntity) -> Boolean,
    onWatchChannel: (ChannelEntity) -> Unit,
    onToggleFavorite: (ChannelEntity) -> Unit,
    onSelectHomeSection: (HomeSection) -> Unit,
    onSelectCuratedGenre: (String) -> Unit,
    onSelectCuratedLanguage: (String) -> Unit,
    onToggleCuratedSimilar: () -> Unit,
    onSelectCountry: (String) -> Unit,
    onSelectCategory: (String) -> Unit,
    onSelectVodGenre: (String) -> Unit,
    onSelectYoutubeGenre: (String) -> Unit,
    onSelectVodSort: (CatalogSortOption) -> Unit,
    onToggleHdOnlyVod: (Boolean) -> Unit,
    onTogglePreferredGenre: (String) -> Unit,
    onClearPreferredGenres: () -> Unit,
    onSyncCountry: (CountryInfo) -> Unit,
    onVerifyAll: () -> Unit,
    onDismissSyncMsg: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenShortsFeed: () -> Unit,
    onOpenVerifyAndAdd: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenMovieSearch: () -> Unit = onOpenSearch,
    onLoadSportsM3uFeeds: () -> Unit = {},
    onPlayDiscoveredStream: (ChannelEntity) -> Unit = onWatchChannel,
    onResumeChannel: (ChannelEntity, Long) -> Unit = { ch, _ -> onWatchChannel(ch) },
    onPlayAudioStoryWithQueue: (ChannelEntity, List<ChannelEntity>, Long) -> Unit = { ep, _, resumeMs -> onResumeChannel(ep, resumeMs) },
    onRemoveContinueWatching: (String) -> Unit = {},
    onSubmitRating: (streamId: String, rating: Int) -> Unit = { _, _ -> },
    onCreateWatchlist: (name: String) -> Unit = {},
    onToggleWatchlist: (watchlistId: String, streamId: String) -> Unit = { _, _ -> },
    onSetThemePalette: (ThemePalette) -> Unit = {},
    nativeAds: List<NativeAd> = emptyList(),
    onToggleLiveReminder: (String) -> Unit = {},
    onOpenGuide: () -> Unit = {},
    onSignInWithGoogle: () -> Unit = {},
    onSelectDecadeEra: (DecadeEraFilter) -> Unit = {},
    onRefreshMegaCatalog: () -> Unit = {},
    onSearchRadioStations: (query: String, countryCode: String, tag: String) -> Unit = { _, _, _ -> },
    onSearchPodcasts: (term: String, country: String) -> Unit = { _, _ -> },
    onSelectPodcastShow: (PodcastShow) -> Unit = {},
    onClearSelectedPodcastShow: () -> Unit = {},
    onLoadMoreArchive: (genre: String, page: Int) -> Unit = { _, _ -> },
    onSelectLiveTvSourceFilter: (LiveTvSourceFilter) -> Unit = {},
    onUpdateLiveTvSearchQuery: (String) -> Unit = {},
    onLoadFullLiveTvFastDirectory: () -> Unit = {},
    onToggleVodEraFilter: (DecadeEraFilter) -> Unit = {},
    onSelectCinemaIndustry: (CinemaIndustryFilter) -> Unit = {},
    onSelectCinemaMood: (CinemaMoodFilter) -> Unit = {},
    onResetVodBrowserFilters: () -> Unit = {},
    onToggleFavoriteStory: (String) -> Unit = {},
    onStartNightWindDown: (Int) -> Unit = {},
    onEnterKidsCorner: () -> Unit = {},
    onInstantPlay: () -> Unit = {},
    onOpenReviewsHub: () -> Unit = {},
    onOpenStudyGroups: () -> Unit = {},
    onSelectStudyGroup: (String) -> Unit = {},
    onVoteHelpfulReview: (String, String) -> Unit = { _, _ -> },
    activeStreamId: String? = null,
    activeStreamTitle: String? = null,
    isAudioPlaying: Boolean = false,
    onTogglePlayPause: () -> Unit = {},
    offlineAudioStates: Map<String, OfflineAudioUiState> = emptyMap(),
    onDownloadAudioStory: (AudioStoryShowDto, AudioStoryEpisodeDto) -> Unit = { _, _ -> },
    onDeleteDownloadedAudioStory: (String) -> Unit = {},
    onSetSleepTimerMinutes: (Int) -> Unit = {},
    onSetSleepTimerEndOfEpisode: (Boolean) -> Unit = {},
    onOpenSportsAndNews: () -> Unit = {},
    aiMoodState: AiMoodUiState = AiMoodUiState.Idle,
    onGenerateMoodPlaylist: (String) -> Unit = {},
    onClearMoodPlaylist: () -> Unit = {},
    episodeRecapStates: Map<String, EpisodeRecapUiState> = emptyMap(),
    onRequestRecap: (itemId: String, title: String, category: String, description: String, progressPct: Int) -> Unit = { _, _, _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showGenrePickerSheet by remember { mutableStateOf(false) }
    var showThemePickerSheet by remember { mutableStateOf(false) }
    var previewChannelId by remember { mutableStateOf<String?>(null) }
    var selectedSeries by remember { mutableStateOf<SeriesGroup?>(null) }
    var ratingStreamId by remember { mutableStateOf<String?>(null) }
    var watchlistStreamId by remember { mutableStateOf<String?>(null) }
    var selectedViewerType by rememberSaveable { mutableStateOf(ViewerExperienceType.ALL) }
    var selectedAudienceFilter by rememberSaveable { mutableStateOf(AudienceRegionFilter.ALL) }
    var selectedSportsDiscipline by rememberSaveable { mutableStateOf(SportsDiscipline.ALL) }
    var selectedCartoonFilter by rememberSaveable { mutableStateOf(CartoonComedyFilter.ALL) }
    var audioMode by rememberSaveable { mutableStateOf(AudioHubMode.ALL) }
    var selectedRadioCountry by rememberSaveable { mutableStateOf("ALL") }
    var selectedRadioStyle by rememberSaveable { mutableStateOf(RadioStyleFilter.ALL) }
    var radioQuery by rememberSaveable { mutableStateOf("") }
    var radioDisplayLimit by remember(selectedRadioCountry, selectedRadioStyle, radioQuery, audioMode) {
        mutableIntStateOf(60)
    }
    var selectedPodcastTopic by rememberSaveable { mutableStateOf(PodcastTopicCategory.ALL) }
    var podcastQuery by rememberSaveable { mutableStateOf("") }
    var podcastDisplayLimit by remember(selectedPodcastTopic, podcastQuery, audioMode, state.megaCatalog.selectedPodcastShow) {
        mutableIntStateOf(40)
    }
    var selectedStoryLanguage by rememberSaveable { mutableStateOf(StoryLanguage.ALL) }
    var selectedStoryAudience by rememberSaveable { mutableStateOf(StoryAudience.ALL) }
    var storyQuery by rememberSaveable { mutableStateOf("") }
    var storyFavoritesOnly by rememberSaveable { mutableStateOf(false) }
    var useRealAudioStories by rememberSaveable { mutableStateOf(true) }
    var realAudioShows by remember { mutableStateOf<List<AudioStoryShowDto>>(emptyList()) }
    var realAudioLang by rememberSaveable { mutableStateOf(AudioStoryLangFilter.ALL) }
    var realAudioMood by rememberSaveable { mutableStateOf("ALL") }
    var realAudioSavedOfflineOnly by rememberSaveable { mutableStateOf(false) }
    var selectedRealAudioShowId by rememberSaveable { mutableStateOf<String?>(null) }
    var showHomeFiltersExpanded by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        val local = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            AudioStoriesCatalogLoader.loadFromAssets(context)
        }
        if (local.isNotEmpty()) realAudioShows = local
        val fresh = AudioStoriesCatalogLoader.fetchLatestOrCached(context)
        if (fresh.isNotEmpty()) realAudioShows = fresh
    }
    var selectedHomeLiveLang by rememberSaveable { mutableStateOf("ALL") }
    var activeStory by remember { mutableStateOf<StoryEntry?>(null) }
    var autoStartStoryAudio by remember { mutableStateOf(false) }
    var guestBannerDismissed by rememberSaveable { mutableStateOf(false) }
    var explorerTitle by remember { mutableStateOf<String?>(null) }
    var explorerArchiveGenre by remember { mutableStateOf<String?>(null) }
    var explorerItems by remember { mutableStateOf<List<ChannelWithPrograms>>(emptyList()) }
    var archiveVodPage by rememberSaveable { mutableIntStateOf(2) }
    var isVodGridView by rememberSaveable { mutableStateOf(true) }
    var liveTvDisplayLimit by remember(
        state.filters.selectedCategory,
        state.filters.selectedCountryCode,
        state.filters.liveTvSourceFilter,
        state.filters.liveTvSearchQuery
    ) { mutableIntStateOf(120) }
    var newsDisplayLimit by remember(
        state.filters.selectedCountryCode,
        state.filters.liveTvSearchQuery
    ) { mutableIntStateOf(120) }
    var cartoonDisplayLimit by remember(selectedCartoonFilter) { mutableIntStateOf(120) }
    var scopedSectionDisplayLimit by remember(
        state.filters.selectedHomeSection,
        state.filters.selectedDecadeEra,
        selectedAudienceFilter
    ) { mutableIntStateOf(120) }
    var vodDisplayLimit by remember(
        state.filters.selectedVodGenre,
        state.filters.selectedYoutubeGenre,
        state.filters.selectedVodEras,
        state.filters.selectedDecadeEra,
        state.filters.selectedCinemaIndustry,
        state.filters.selectedCinemaMood,
        state.filters.vodSortOption,
        state.preferences.hdOnlyVodFilter,
        state.filters.selectedHomeSection
    ) { mutableIntStateOf(120) }

    val openExplorer: (String, List<ChannelWithPrograms>, String?) -> Unit = { title, items, archiveGenre ->
        explorerTitle = title
        explorerItems = items
        explorerArchiveGenre = archiveGenre
    }

    val previewItem = remember(previewChannelId, state.allChannels) {
        previewChannelId?.let { id -> state.allChannels.firstOrNull { it.channel.id == id } }
    }
    val channelCountsByCountry = state.liveTvCountryCounts
    val selectedCountry = remember(state.countries, state.filters.selectedCountryCode) {
        state.countries.firstOrNull {
            it.code.equals(state.filters.selectedCountryCode, ignoreCase = true)
        }
    }

    val activeSection = state.filters.selectedHomeSection
    val isFrontPage = activeSection == HomeSection.FRONT_PAGE
    if (!isFrontPage) {
        BackHandler { onSelectHomeSection(HomeSection.FRONT_PAGE) }
    }

    val selectedCategory = state.filters.selectedCategory
    val selectedEra = state.filters.selectedDecadeEra
    val isAllCategory = selectedCategory.equals("All", ignoreCase = true)

    val heroSlides = remember(
        state.weeklySpotlight,
        state.personalizedVod,
        state.personalizedYoutube,
        state.featuredChannels,
        selectedCategory,
        selectedEra,
        selectedAudienceFilter
    ) {
        val weeklyFiltered = state.weeklySpotlight.slides.filter {
            DiscoveryHelpers.matchesAudience(it.channel, selectedAudienceFilter)
        }
        if (weeklyFiltered.isNotEmpty()) {
            weeklyFiltered
        } else {
            val pool = (state.personalizedVod + state.personalizedYoutube)
                .filter {
                    it.channel.contentType != ContentSourceType.LIVE_TV &&
                        (isAllCategory || GenreCatalog.matchesGenre(it.channel, selectedCategory)) &&
                        selectedEra.matches(it.channel.releaseYear, it.channel.name, it.channel.description) &&
                        DiscoveryHelpers.matchesAudience(it.channel, selectedAudienceFilter)
                }
            val featuredFirst = pool.filter { it.channel.isFeatured }
            val diversified = buildList<ChannelWithPrograms> {
                featuredFirst.forEach { candidate ->
                    if (size < 6 && none { existing -> existing.channel.id == candidate.channel.id }) {
                        add(candidate)
                    }
                }
                pool.forEach { candidate ->
                    if (size < 6 && none { existing -> existing.channel.id == candidate.channel.id }) {
                        add(candidate)
                    }
                }
            }
            diversified.ifEmpty {
                state.featuredChannels.filter {
                    !it.channel.contentType.isAudioOnly &&
                        DiscoveryHelpers.matchesAudience(it.channel, selectedAudienceFilter)
                }.take(5)
            }
        }
    }

    val baseVodItems = if (isAllCategory) {
        state.playableMovies
    } else {
        state.playableMovies.filter { GenreCatalog.matchesGenre(it.channel, selectedCategory) }
    }
    val baseYtItems = if (isAllCategory) state.personalizedYoutube.ifEmpty { state.youtubeChannels } else state.personalizedYoutube
    val vodRailItems = remember(baseVodItems, selectedAudienceFilter, selectedEra) {
        baseVodItems.filter {
            DiscoveryHelpers.matchesAudience(it.channel, selectedAudienceFilter) &&
                selectedEra.matches(it.channel.releaseYear, it.channel.name, it.channel.description, it.channel.genresCsv)
        }
    }
    val ytRailItems = remember(baseYtItems, selectedAudienceFilter, selectedEra) {
        baseYtItems.filter {
            DiscoveryHelpers.matchesAudience(it.channel, selectedAudienceFilter) &&
                selectedEra.matches(it.channel.releaseYear, it.channel.name, it.channel.description, it.channel.genresCsv)
        }
    }
    val allSpotlightItems = remember(vodRailItems) {
        (vodRailItems.filter { it.channel.isFeatured || it.channel.imdbRating >= 7.5f } + vodRailItems)
            .distinctBy { it.channel.id }
    }
    val trendingWideItems = remember(allSpotlightItems) {
        allSpotlightItems.take(12)
    }
    val hindiCinemaItems = remember(state.playableMovies, state.youtubeChannels, selectedEra) {
        val narrativeSeriesIds = setOf(
            "series_aspirants",
            "series_kota_factory",
            "series_byomkesh_bakshi",
            "series_malgudi_days"
        )
        (state.playableMovies + state.youtubeChannels.filter { it.channel.seriesId in narrativeSeriesIds })
            .filter {
                GenreCatalog.matchesGenre(it.channel, "Hindi") &&
                    selectedEra.matches(it.channel.releaseYear, it.channel.name, it.channel.description, it.channel.genresCsv)
            }
            .distinctBy { it.channel.id }
    }
    val mysteryCrimeItems = remember(state.playableMovies, selectedEra) {
        state.playableMovies.filter {
            (GenreCatalog.matchesGenre(it.channel, "Mystery") ||
                GenreCatalog.matchesGenre(it.channel, "Thriller") ||
                GenreCatalog.matchesGenre(it.channel, "Crime") ||
                GenreCatalog.matchesGenre(it.channel, "Horror")) &&
                selectedEra.matches(it.channel.releaseYear, it.channel.name, it.channel.description, it.channel.genresCsv)
        }.distinctBy { it.channel.id }
    }
    val documentarySciFiItems = remember(state.playableMovies, selectedEra) {
        state.playableMovies.filter {
            (GenreCatalog.matchesGenre(it.channel, "Documentary") ||
                GenreCatalog.matchesGenre(it.channel, "Sci-Fi") ||
                GenreCatalog.matchesGenre(it.channel, "Infotainment") ||
                GenreCatalog.matchesGenre(it.channel, "Science") ||
                GenreCatalog.matchesGenre(it.channel, "History")) &&
                selectedEra.matches(it.channel.releaseYear, it.channel.name, it.channel.description, it.channel.genresCsv)
        }.distinctBy { it.channel.id }
    }
    val romanceDramaItems = remember(state.playableMovies, selectedEra) {
        state.playableMovies.filter {
            (GenreCatalog.matchesGenre(it.channel, "Romance") ||
                GenreCatalog.matchesGenre(it.channel, "Drama")) &&
                selectedEra.matches(it.channel.releaseYear, it.channel.name, it.channel.description, it.channel.genresCsv)
        }.distinctBy { it.channel.id }
    }
    val horrorVaultItems = remember(state.playableMovies, selectedEra) {
        state.playableMovies.filter {
            GenreCatalog.matchesGenre(it.channel, "Horror") &&
                selectedEra.matches(it.channel.releaseYear, it.channel.name, it.channel.description, it.channel.genresCsv)
        }.distinctBy { it.channel.id }
    }
    val cartoonRailItems = remember(state.cartoonsChannels, selectedEra) {
        state.cartoonsChannels.filter {
            selectedEra.matches(it.channel.releaseYear, it.channel.name, it.channel.description, it.channel.genresCsv)
        }
    }
    val eraFocusedItems = remember(
        state.vodChannels,
        state.youtubeChannels,
        state.cartoonsChannels,
        state.radioChannels,
        selectedEra
    ) {
        if (selectedEra == DecadeEraFilter.ALL) {
            emptyList()
        } else {
            (state.vodChannels + state.youtubeChannels + state.cartoonsChannels + state.radioChannels)
                .distinctBy { it.channel.id }
                .filter {
                    selectedEra.matches(
                        it.channel.releaseYear,
                        it.channel.name,
                        it.channel.description,
                        it.channel.genresCsv
                    )
                }
        }
    }
    val liveTvByGenreGroups = state.liveTvGenreGroups
    val filteredSeriesGroups = remember(state.seriesGroups, selectedCategory, selectedAudienceFilter) {
        state.seriesGroups.filter { s ->
            val categoryOk = selectedCategory.equals("All", true) ||
                s.episodes.any { GenreCatalog.matchesGenre(it.channel, selectedCategory) }
            val audienceOk = s.episodes.any { DiscoveryHelpers.matchesAudience(it.channel, selectedAudienceFilter) }
            categoryOk && audienceOk
        }
    }
    val sportsPartition = remember(state.sportsChannels, selectedSportsDiscipline) {
        DiscoveryHelpers.partitionSportsChannels(state.sportsChannels, selectedSportsDiscipline)
    }
    val discoveredSports = remember(state.discovery.discoveredResults, selectedSportsDiscipline) {
        state.discovery.discoveredResults.filter {
            (it.category.contains("Sport", true) || it.sourceOrigin.contains("Sport", true)) &&
                DiscoveryHelpers.matchesSportsDiscipline(it, selectedSportsDiscipline)
        }
    }
    val scopedNews = remember(
        state.newsLiveChannels,
        state.filters.selectedCountryCode,
        state.filters.liveTvSearchQuery
    ) {
        state.newsLiveChannels.filter { item ->
            val matchesCountry = state.filters.selectedCountryCode == "ALL" ||
                item.channel.countryCode.equals(state.filters.selectedCountryCode, ignoreCase = true)
            matchesCountry && DiscoveryHelpers.matchesLiveTvSearch(
                item.channel,
                state.filters.liveTvSearchQuery,
                item.currentProgram?.title
            )
        }
    }
    val filteredCartoons = remember(state.cartoonsChannels, selectedCartoonFilter) {
        state.cartoonsChannels.filter {
            DiscoveryHelpers.matchesCartoonComedyFilter(it.channel, selectedCartoonFilter)
        }
    }
    val liveYouTubeStories = remember(state.allChannels) {
        state.allChannels
            .map { it.channel }
            .filter {
                it.contentType == ContentSourceType.YOUTUBE &&
                    (it.category.equals("Story", ignoreCase = true) ||
                        it.genresCsv.contains("Story", ignoreCase = true) ||
                        it.genresCsv.contains("Night Story", ignoreCase = true))
            }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val columns = if (maxWidth >= 680.dp) 2 else 1
        val adaptiveGridCols = if (maxWidth >= 900.dp) 4 else if (maxWidth >= 600.dp) 3 else 2

        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Vyora TV Sleek Header
            item(span = { GridItemSpan(columns) }) {
                val adFreeMinutes = StreamMonetizationClassifier.remainingAdFreeMinutes(
                    state.preferences.adFreePassExpiryMs
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                        tonalElevation = 2.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BrandLogoMark(modifier = Modifier.weight(1f))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = onOpenMovieSearch,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("home_search_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = "Search Playable Movies",
                                        tint = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                                IconButton(
                                    onClick = { showThemePickerSheet = true },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("home_theme_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Palette,
                                        contentDescription = "Switch Theme Palette",
                                        tint = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                                IconButton(
                                    onClick = onOpenVerifyAndAdd,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("home_studio_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AdminPanelSettings,
                                        contentDescription = "Creator & Admin Studio",
                                        tint = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                                VyoraCastButton(tint = MaterialTheme.colorScheme.onBackground)
                                IconButton(
                                    onClick = onOpenSettings,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("home_settings_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Settings,
                                        contentDescription = "Settings",
                                        tint = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                            }
                        }
                    }
                    if (adFreeMinutes > 0) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.Start
                        ) {
                            AdFreeStatusPill(
                                remainingMinutes = adFreeMinutes,
                                onClick = onOpenSettings
                            )
                        }
                    }
                }
            }

            // Pillar Navigation Strip (For You, Movies, Series, Sports, News, Live TV, Reviews, Study)
            item(span = { GridItemSpan(columns) }) {
                VyoraPillarIconStrip(
                    selectedHomeSection = activeSection,
                    onSelectHomeSection = onSelectHomeSection,
                    onExploreClick = onOpenMovieSearch,
                    onOpenReviewsClick = onOpenReviewsHub,
                    onOpenStudyGroupsClick = onOpenStudyGroups
                )
            }

            if (state.isGuestMode && !guestBannerDismissed && isFrontPage) {
                item(span = { GridItemSpan(columns) }) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .testTag("guest_sync_prompt_banner"),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PersonOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Guest Mode • Sign in to sync Watchlist",
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            TextButton(
                                onClick = onSignInWithGoogle,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.testTag("home_guest_google_signin_button")
                            ) {
                                Text("Sign In", fontWeight = FontWeight.Bold)
                            }
                            IconButton(
                                onClick = { guestBannerDismissed = true },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Dismiss sign-in prompt",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Show sync banner only while actively syncing or displaying a fresh status message
            if (state.filters.isSyncing || !state.filters.syncStatusMessage.isNullOrBlank()) {
                item(span = { GridItemSpan(columns) }) {
                    SyncStatusBanner(
                        isSyncing = state.filters.isSyncing,
                        message = state.filters.syncStatusMessage,
                        isAdmin = state.isGlobalAdmin,
                        onSyncAllClick = onVerifyAll,
                        onDismissMessage = onDismissSyncMsg,
                        onVerifyAndAddClick = onOpenVerifyAndAdd,
                        onEditGenresClick = { showGenrePickerSheet = true }
                    )
                }
            }

            if (!isFrontPage) {
                item(span = { GridItemSpan(columns) }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(50))
                                    .clickable { onSelectHomeSection(HomeSection.FRONT_PAGE) }
                                    .testTag("back_to_front_page_button"),
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                            ) {
                                Box(
                                    modifier = Modifier.size(38.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back to Home",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Text(
                                text = activeSection.label,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // =========================================================================
            // FRONT PAGE: Instant Top-Rated Recent Hero + Trending Carousels Above Fold
            // =========================================================================
            if (isFrontPage) {
                val showCinema = selectedViewerType == ViewerExperienceType.ALL ||
                    selectedViewerType == ViewerExperienceType.CINEMA_BUFF ||
                    selectedViewerType == ViewerExperienceType.RETRO_90S
                val showSeries = selectedViewerType == ViewerExperienceType.ALL ||
                    selectedViewerType == ViewerExperienceType.BINGE_SERIES ||
                    selectedViewerType == ViewerExperienceType.RETRO_90S
                val showSports = selectedViewerType == ViewerExperienceType.ALL ||
                    selectedViewerType == ViewerExperienceType.SPORTS_FAN
                val showKids = selectedViewerType == ViewerExperienceType.ALL ||
                    selectedViewerType == ViewerExperienceType.KIDS_FAMILY
                val showAudio = selectedViewerType == ViewerExperienceType.ALL ||
                    selectedViewerType == ViewerExperienceType.AUDIO_PODCASTS ||
                    selectedViewerType == ViewerExperienceType.RETRO_90S
                val showStories = selectedViewerType == ViewerExperienceType.ALL ||
                    selectedViewerType == ViewerExperienceType.STORY_NIGHT ||
                    selectedViewerType == ViewerExperienceType.KIDS_FAMILY
                val showLiveTv = selectedViewerType == ViewerExperienceType.ALL ||
                    selectedViewerType == ViewerExperienceType.LIVE_TV_NEWS

                // 0. Instant skeleton loader while Room finishes cold-start emission
                if (!state.isLoaded) {
                    item(
                        key = "home_loading_skeleton_item",
                        span = { GridItemSpan(columns) },
                        contentType = "skeleton"
                    ) {
                        HomeLoadingSkeletonSection()
                    }
                }

                // 1. Compact Hero Carousel (Top-Rated Recent Nepali, Hindi, English & Thriller Series)
                if (heroSlides.isNotEmpty()) {
                    item(
                        key = "home_hero_carousel_item",
                        span = { GridItemSpan(columns) },
                        contentType = "hero"
                    ) {
                        val currentHour = remember {
                            java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
                        }
                        val timeSalutation = when {
                            currentHour in 5..11 -> "Good morning"
                            currentHour in 12..16 -> "Good afternoon"
                            else -> "Good evening"
                        }
                        val authDisplayName = remember(state.currentUserEmail) {
                            com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.displayName?.trim().orEmpty()
                        }
                        val greetingHeadline = remember(authDisplayName, state.currentUserEmail, timeSalutation) {
                            val rawFromGoogle = authDisplayName.takeIf {
                                it.isNotBlank() && !it.equals("Account", true) && !it.equals("Guest", true)
                            }.orEmpty()
                            val emailToken = state.currentUserEmail
                                .substringBefore("@")
                                .split('.', '_', '-')
                                .firstOrNull { it.isNotBlank() }
                                ?.replace(Regex("\\d+$"), "")
                                .orEmpty()
                            val candidate = rawFromGoogle.ifBlank { emailToken }.trim()
                            if (candidate.isBlank()) {
                                "$timeSalutation, Welcome to SauraTV"
                            } else {
                                val honorificMatch = Regex("^(Mr\\.?|Ms\\.?|Mrs\\.?|Dr\\.?)\\s+([A-Za-z]+)", RegexOption.IGNORE_CASE)
                                    .find(candidate)
                                val formattedName = if (honorificMatch != null) {
                                    val prefix = honorificMatch.groupValues[1].trimEnd('.') + "."
                                    val first = honorificMatch.groupValues[2].replaceFirstChar { c -> c.uppercase() }
                                    "$prefix $first"
                                } else {
                                    val first = candidate.split(Regex("\\s+")).firstOrNull().orEmpty()
                                        .replaceFirstChar { c -> c.uppercase() }
                                    "Mr. $first"
                                }
                                "$timeSalutation, $formattedName"
                            }
                        }
                        val greetingSubtitle = when {
                            currentHour in 5..11 -> "Fresh live broadcasts, podcasts, and curated morning cinema"
                            currentHour in 12..16 -> "Top-value free cinema, series episodes, and live global radio"
                            else -> "Tonight's highest-rated movies, broadcasts & deep-sleep stories"
                        }
                        HeroCarouselSection(
                            items = heroSlides,
                            isChannelRestricted = isChannelRestricted,
                            onWatchClick = { onWatchChannel(it) },
                            onDetailsClick = { previewChannelId = it.id },
                            onFavoriteClick = { onToggleFavorite(it) },
                            weeklyThemeBadge = state.weeklySpotlight.theme.badge,
                            weeklyThemeSubtitle = state.weeklySpotlight.theme.title,
                            personalGreetingHeadline = greetingHeadline,
                            personalGreetingSubtitle = greetingSubtitle
                        )
                    }
                }

                // 2. Netflix-style Top 10 Ranked Rail immediately beneath Hero Billboard
                val top10Source = state.topRatedTrendingBalanced
                    .ifEmpty { state.recentPositiveMovies }
                    .ifEmpty { state.topLatestContent }
                    .ifEmpty { vodRailItems }
                if (top10Source.size >= 3 && selectedViewerType != ViewerExperienceType.AUDIO_PODCASTS) {
                    item(
                        key = "home_top10_ranked_item",
                        span = { GridItemSpan(columns) },
                        contentType = "carousel"
                    ) {
                        HomeTop10RankedRail(
                            items = top10Source,
                            onCardClick = { previewChannelId = it.channel.id },
                            onSeeAllClick = { openExplorer("Top 10 on SauraTV Today", top10Source, null) }
                        )
                    }
                }

                // 3. Compact Quick Hub, Daily Streak & Collapsible Mood Concierge
                item(
                    key = "home_daily_streak_concierge_item",
                    span = { GridItemSpan(columns) },
                    contentType = "streak_concierge"
                ) {
                    val resumeEntry = state.continueWatching.firstOrNull()
                    val npLiveCount = state.liveTvCountryCounts["np"] ?: state.liveTvCountryCounts["NP"] ?: 0
                    val inLiveCount = state.liveTvCountryCounts["in"] ?: state.liveTvCountryCounts["IN"] ?: 0
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        HomeDailyHabitQuickBar(
                            nepaliLiveCount = npLiveCount,
                            indiaLiveCount = inLiveCount,
                            onLiveTvClick = { onSelectHomeSection(HomeSection.LIVE_TV) },
                            onNightStoriesClick = { onSelectHomeSection(HomeSection.STORIES) },
                            onKidsCornerClick = onEnterKidsCorner,
                            onSportsNewsClick = onOpenSportsAndNews
                        )
                        HomeDailyStreakConciergeCard(
                            habitStats = state.habitStats,
                            resumeTitle = resumeEntry?.title,
                            onInstantPlayClick = onInstantPlay,
                            onOpenStudyGroups = onOpenStudyGroups,
                            onOpenReviewsHub = onOpenReviewsHub
                        )
                        AiMoodPickerSection(
                            aiMoodState = aiMoodState,
                            onGenerateMoodPlaylist = onGenerateMoodPlaylist,
                            onClearMoodPlaylist = onClearMoodPlaylist,
                            onWatchChannel = onWatchChannel
                        )
                    }
                }

                // 2B. Saved Offline Audio Stories Rail (1-tap commute & flight playback)
                val savedOfflineItems = offlineAudioStates.values
                    .filter { it.status == OfflineDownloadStatus.SAVED && it.record != null }
                    .sortedByDescending { it.record?.savedAtMs ?: 0L }
                if (savedOfflineItems.isNotEmpty()) {
                    item(
                        key = "home_saved_offline_stories_item",
                        span = { GridItemSpan(columns) },
                        contentType = "carousel"
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SliderSectionHeader(
                                title = "Saved Offline Stories (${savedOfflineItems.size})",
                                actionLabel = "Stories Hub",
                                onActionClick = {
                                    useRealAudioStories = true
                                    realAudioSavedOfflineOnly = true
                                    onSelectHomeSection(HomeSection.STORIES)
                                },
                                actionTag = "see_all_saved_offline"
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(savedOfflineItems.take(10), key = { "home_off_${it.episodeId}" }) { off ->
                                    val rec = off.record ?: return@items
                                    Surface(
                                        onClick = {
                                            val matchingShow = realAudioShows.firstOrNull { it.id == rec.showId }
                                            val matchingEp = matchingShow?.episodes?.firstOrNull { it.id == rec.episodeId }
                                            val entity = if (matchingShow != null && matchingEp != null) {
                                                AudioStoriesCatalogLoader.toChannelEntity(matchingShow, matchingEp)
                                            } else {
                                                AudioStoriesCatalogLoader.toChannelEntity(
                                                    AudioStoryShowDto(
                                                        id = rec.showId.ifBlank { "offline_show" },
                                                        title = rec.showTitle.ifBlank { "Offline Story" },
                                                        author = "SauraTV Offline",
                                                        language = rec.language.ifBlank { "English" },
                                                        artworkUrl = rec.artworkUrl
                                                    ),
                                                    AudioStoryEpisodeDto(
                                                        id = rec.episodeId,
                                                        title = rec.title,
                                                        audioUrl = off.localPath ?: "",
                                                        durationLabel = rec.durationLabel
                                                    )
                                                )
                                            }
                                            val resumeMs = state.continueWatching
                                                .firstOrNull { it.streamId == rec.episodeId && !it.completed }
                                                ?.positionMs ?: 0L
                                            onPlayAudioStoryWithQueue(entity, emptyList(), resumeMs)
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                                        modifier = Modifier
                                            .width(220.dp)
                                            .minimumInteractiveComponentSize()
                                            .testTag("home_offline_card_${rec.episodeId}")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "OFFLINE • ${OfflineAudioManager.formatBytes(rec.byteSize)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = rec.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = rec.showTitle.ifBlank { rec.durationLabel },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Recent Movies with Wide Positive Reviews (>= 80% consensus, 2:3 uniform posters)
                if (showCinema && state.recentPositiveMovies.isNotEmpty()) {
                    item(
                        key = "home_recent_positive_movies_item",
                        span = { GridItemSpan(columns) },
                        contentType = "carousel"
                    ) {
                        HomeRecentPositiveMoviesRail(
                            items = state.recentPositiveMovies,
                            isChannelRestricted = isChannelRestricted,
                            onCardClick = { previewChannelId = it.channel.id },
                            onFavoriteClick = { onToggleFavorite(it) },
                            onOpenReviewsHub = onOpenReviewsHub
                        )
                    }
                }

                // 4. Latest Movie & Series Releases Radar (Legal trailers & Where to Stream)
                if (state.releaseRadarItems.isNotEmpty()) {
                    item(
                        key = "home_release_radar_item",
                        span = { GridItemSpan(columns) },
                        contentType = "carousel"
                    ) {
                        HomeReleaseRadarCarousel(
                            items = state.releaseRadarItems,
                            onPlayLinkedChannel = { streamId ->
                                state.allChannels.firstOrNull { it.channel.id == streamId }?.let {
                                    onWatchChannel(it.channel)
                                }
                            },
                            onOpenReviewsHub = onOpenReviewsHub
                        )
                    }
                }

                // 5. Study Groups & Open University Courses (MIT OCW, IIT NPTEL, NASA+)
                if (state.studyGroups.isNotEmpty() || state.openStudyCourses.isNotEmpty()) {
                    item(
                        key = "home_study_groups_courses_item",
                        span = { GridItemSpan(columns) },
                        contentType = "carousel"
                    ) {
                        HomeStudyAndCoursesRail(
                            studyGroups = state.studyGroups,
                            openCourses = state.openStudyCourses,
                            onSelectStudyGroup = onSelectStudyGroup,
                            onPlayCourse = { onWatchChannel(it) },
                            onOpenStudyLounge = onOpenStudyGroups
                        )
                    }
                }

                // 6. Verified Live TV: Nepali, Hindi & English (instant 1-tap language switch)
                if (showLiveTv && state.verifiedRegionalLiveTv.isNotEmpty()) {
                    val filteredHomeLive = state.verifiedRegionalLiveTv.filter { item ->
                        when (selectedHomeLiveLang) {
                            "NP" -> item.channel.countryCode.equals("np", true) ||
                                item.channel.language.contains("Nepali", true) ||
                                item.channel.genresCsv.contains("Nepali", true)
                            "HI" -> item.channel.countryCode.equals("in", true) &&
                                (item.channel.language.contains("Hindi", true) || !item.channel.language.equals("English", true))
                            "EN" -> item.channel.countryCode.lowercase() in setOf("gb", "us", "ca", "au") ||
                                item.channel.language.contains("English", true)
                            else -> true
                        }
                    }.ifEmpty { state.verifiedRegionalLiveTv }
                    item(
                        key = "home_verified_live_tv_item",
                        span = { GridItemSpan(columns) },
                        contentType = "carousel"
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SliderSectionHeader(
                                title = "Live TV • Nepali, Hindi & English",
                                actionLabel = "Live TV Grid",
                                onActionClick = { onSelectHomeSection(HomeSection.LIVE_TV) },
                                actionTag = "see_all_home_regional_live"
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val langTabs = listOf(
                                    "ALL" to "All (${state.verifiedRegionalLiveTv.size})",
                                    "NP" to "Nepali",
                                    "HI" to "Hindi",
                                    "EN" to "English"
                                )
                                items(langTabs, key = { "home_live_lang_${it.first}" }) { (code, label) ->
                                    FilterChip(
                                        selected = selectedHomeLiveLang == code,
                                        onClick = { selectedHomeLiveLang = code },
                                        label = { Text(label) },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("home_live_lang_${code.lowercase()}")
                                    )
                                }
                            }
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(
                                    items = filteredHomeLive.take(16),
                                    key = { "home_live_${it.channel.id}" },
                                    contentType = { "live_card" }
                                ) { item ->
                                    LiveSportsProgramCard(
                                        item = item,
                                        isRestricted = isChannelRestricted(item.channel),
                                        onWatchLive = { onWatchChannel(item.channel) },
                                        onFavoriteClick = { onToggleFavorite(item.channel) },
                                        isReminded = item.channel.id in state.preferences.reminderChannelIds,
                                        onToggleReminder = { onToggleLiveReminder(item.channel.id) },
                                        modifier = Modifier.width(284.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 7. Trending Community Reviews Preview -> Opens Movie Reviews Hub
                if (state.communityReviews.isNotEmpty()) {
                    item(
                        key = "home_community_reviews_preview_item",
                        span = { GridItemSpan(columns) },
                        contentType = "carousel"
                    ) {
                        HomeReviewsPreviewRail(
                            reviews = state.communityReviews,
                            onOpenReviewsHub = onOpenReviewsHub,
                            onVoteHelpful = onVoteHelpfulReview
                        )
                    }
                }

                // 7B. Top-Rated Recent & Trending Carousel (Balanced Nepali / Hindi / English)
                val homeTrendingPool = state.topRatedTrendingBalanced
                    .ifEmpty { state.topLatestContent }
                    .ifEmpty { vodRailItems }
                    .filter {
                        (isAllCategory || GenreCatalog.matchesGenre(it.channel, selectedCategory)) &&
                            DiscoveryHelpers.matchesAudience(it.channel, selectedAudienceFilter) &&
                            selectedEra.matches(it.channel.releaseYear, it.channel.name, it.channel.description, it.channel.genresCsv)
                    }
                if (homeTrendingPool.isNotEmpty() && selectedViewerType != ViewerExperienceType.AUDIO_PODCASTS) {
                    item(
                        key = "home_top_rated_trending_item",
                        span = { GridItemSpan(columns) },
                        contentType = "carousel"
                    ) {
                        HomeTopRatedTrendingCarousel(
                            items = homeTrendingPool,
                            isChannelRestricted = isChannelRestricted,
                            onCardClick = { previewChannelId = it.channel.id },
                            onFavoriteClick = { onToggleFavorite(it) },
                            onSeeAllClick = { filtered ->
                                openExplorer("Top-Rated Recent & Trending", filtered, null)
                            }
                        )
                    }
                }

                // 8. Thriller, Mystery & Acclaimed Series + Critics' Top Picks
                val homeThrillerSeries = state.thrillerSeriesGroups
                    .ifEmpty { filteredSeriesGroups }
                if (showSeries && homeThrillerSeries.isNotEmpty()) {
                    item(
                        key = "home_thriller_series_item",
                        span = { GridItemSpan(columns) },
                        contentType = "carousel"
                    ) {
                        HomeThrillerSeriesRail(
                            seriesGroups = homeThrillerSeries,
                            onSelectSeries = { group -> selectedSeries = group },
                            onSeeAllClick = { onSelectHomeSection(HomeSection.SERIES) }
                        )
                    }
                }

                if (showCinema && state.curatedTrendingMovies.isNotEmpty()) {
                    item(
                        key = "home_curated_picks_item",
                        span = { GridItemSpan(columns) },
                        contentType = "carousel"
                    ) {
                        HomeCuratedPicksRail(
                            movies = state.curatedTrendingMovies,
                            onPlayLinkedChannel = { channelId ->
                                state.allChannels.firstOrNull { it.channel.id == channelId }?.let { match ->
                                    previewChannelId = match.channel.id
                                }
                            },
                            onSeeAllClick = onOpenMovieSearch
                        )
                    }
                }

                // 6. Clean Collapsible Viewer Type + Filter & Mood Control Strip
                item(
                    key = "home_viewer_type_and_filters",
                    span = { GridItemSpan(columns) },
                    contentType = "filter_strip"
                ) {
                    val activeFilterCount = listOf(
                        selectedViewerType != ViewerExperienceType.ALL,
                        selectedAudienceFilter != AudienceRegionFilter.ALL,
                        selectedEra != DecadeEraFilter.ALL,
                        !isAllCategory
                    ).count { it }

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = { showHomeFiltersExpanded = !showHomeFiltersExpanded },
                                shape = RoundedCornerShape(14.dp),
                                color = if (showHomeFiltersExpanded || activeFilterCount > 0) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                border = BorderStroke(
                                    0.75.dp,
                                    if (showHomeFiltersExpanded || activeFilterCount > 0) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                    } else {
                                        MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                    }
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("home_toggle_filters_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.FilterList,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = if (activeFilterCount > 0) {
                                                "Filter & Mood ($activeFilterCount active)"
                                            } else {
                                                "Filter & Mood • ${state.allChannels.size} titles"
                                            },
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = if (showHomeFiltersExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = if (showHomeFiltersExpanded) "Collapse filters" else "Expand filters",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            Surface(
                                onClick = onEnterKidsCorner,
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("home_enter_kids_corner_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ChildCare,
                                        contentDescription = "Open PIN-Protected Kids Corner",
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Kids (PIN)",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(visible = showHomeFiltersExpanded) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(ViewerExperienceType.entries, key = { it.name }) { viewerType ->
                                        val selected = selectedViewerType == viewerType
                                        val typeIcon = when (viewerType) {
                                            ViewerExperienceType.ALL -> Icons.Default.AutoAwesome
                                            ViewerExperienceType.CINEMA_BUFF -> Icons.Default.Movie
                                            ViewerExperienceType.LIVE_TV_NEWS -> Icons.Default.LiveTv
                                            ViewerExperienceType.SPORTS_FAN -> Icons.Default.SportsCricket
                                            ViewerExperienceType.KIDS_FAMILY -> Icons.Default.ChildCare
                                            ViewerExperienceType.AUDIO_PODCASTS -> Icons.Default.Radio
                                            ViewerExperienceType.RETRO_90S -> Icons.Default.History
                                            ViewerExperienceType.BINGE_SERIES -> Icons.Default.VideoLibrary
                                            ViewerExperienceType.STORY_NIGHT -> Icons.Default.AutoStories
                                        }
                                        Surface(
                                            onClick = {
                                                selectedViewerType = viewerType
                                                if (viewerType == ViewerExperienceType.RETRO_90S && selectedEra == DecadeEraFilter.ALL) {
                                                    onSelectDecadeEra(DecadeEraFilter.ERA_90S)
                                                } else if (viewerType != ViewerExperienceType.RETRO_90S && selectedEra != DecadeEraFilter.ALL) {
                                                    onSelectDecadeEra(DecadeEraFilter.ALL)
                                                }
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.surfaceContainerHigh
                                            },
                                            border = BorderStroke(
                                                width = if (selected) 1.dp else 0.75.dp,
                                                color = if (selected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                                }
                                            ),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("viewer_type_${viewerType.name.lowercase()}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    imageVector = typeIcon,
                                                    contentDescription = null,
                                                    tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Column {
                                                    Text(
                                                        text = viewerType.label,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Text(
                                                        text = viewerType.actionHint,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (selected) {
                                                            MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurfaceVariant
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    LazyRow(
                                        modifier = Modifier.weight(1f),
                                        contentPadding = PaddingValues(start = 16.dp, end = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        items(AudienceRegionFilter.entries, key = { "aud_${it.name}" }) { audience ->
                                            FilterChip(
                                                selected = selectedAudienceFilter == audience,
                                                onClick = { selectedAudienceFilter = audience },
                                                label = { Text(audience.label) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                                    selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                                                ),
                                                modifier = Modifier.testTag("audience_filter_${audience.name.lowercase()}")
                                            )
                                        }
                                        items(
                                            DecadeEraFilter.entries.filter { it != DecadeEraFilter.ALL },
                                            key = { "era_${it.name}" }
                                        ) { era ->
                                            val eraSelected = selectedEra == era
                                            FilterChip(
                                                selected = eraSelected,
                                                onClick = {
                                                    onSelectDecadeEra(if (eraSelected) DecadeEraFilter.ALL else era)
                                                },
                                                label = { Text(era.badge) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                                ),
                                                modifier = Modifier.testTag("era_filter_${era.name.lowercase()}")
                                            )
                                        }
                                        items(state.categories.take(6), key = { "cat_$it" }) { cat ->
                                            if (!cat.equals("All", true)) {
                                                val catSelected = selectedCategory.equals(cat, true)
                                                FilterChip(
                                                    selected = catSelected,
                                                    onClick = {
                                                        onSelectCategory(if (catSelected) "All" else cat)
                                                    },
                                                    label = { Text(cat) },
                                                    colors = FilterChipDefaults.filterChipColors(
                                                        selectedContainerColor = MaterialTheme.colorScheme.tertiary,
                                                        selectedLabelColor = MaterialTheme.colorScheme.onTertiary
                                                    )
                                                )
                                            }
                                        }
                                    }
                                    IconButton(
                                        onClick = { showGenrePickerSheet = true },
                                        modifier = Modifier
                                            .padding(end = 6.dp)
                                            .minimumInteractiveComponentSize()
                                            .testTag("open_genre_picker_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Tune,
                                            contentDescription = "Personalize Genres",
                                            tint = if (state.preferredGenres.isNotEmpty()) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        if (selectedViewerType != ViewerExperienceType.ALL) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${selectedViewerType.label} Experience",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = selectedViewerType.tagline,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Button(
                                        onClick = {
                                            when (selectedViewerType) {
                                                ViewerExperienceType.CINEMA_BUFF -> onSelectHomeSection(HomeSection.MOVIES)
                                                ViewerExperienceType.LIVE_TV_NEWS -> onSelectHomeSection(HomeSection.LIVE_TV)
                                                ViewerExperienceType.SPORTS_FAN -> onSelectHomeSection(HomeSection.SPORTS)
                                                ViewerExperienceType.KIDS_FAMILY -> onSelectHomeSection(HomeSection.CARTOONS_KIDS)
                                                ViewerExperienceType.AUDIO_PODCASTS -> onSelectHomeSection(HomeSection.AUDIO_HUB)
                                                ViewerExperienceType.RETRO_90S -> onSelectHomeSection(HomeSection.MOVIES)
                                                ViewerExperienceType.BINGE_SERIES -> onSelectHomeSection(HomeSection.SERIES)
                                                ViewerExperienceType.STORY_NIGHT -> onSelectHomeSection(HomeSection.STORIES)
                                                ViewerExperienceType.ALL -> Unit
                                            }
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text("Open ${selectedViewerType.actionHint}", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                }

                // 0. Selected Era Showcase (appears immediately when 90s / 2000s / Classic Vault is tapped)
                if (selectedEra != DecadeEraFilter.ALL && eraFocusedItems.isNotEmpty()) {
                    item(span = { GridItemSpan(columns) }) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SliderSectionHeader(
                                title = "${selectedEra.label} Picks (${eraFocusedItems.size})",
                                actionLabel = "See all",
                                onActionClick = { openExplorer("${selectedEra.label} Picks", eraFocusedItems, null) },
                                actionTag = "see_all_era_picks"
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(eraFocusedItems.take(18), key = { "era_${it.channel.id}" }) { item ->
                                    VodPosterCard(
                                        item = item,
                                        isRestricted = isChannelRestricted(item.channel),
                                        onClick = { previewChannelId = item.channel.id },
                                        onFavoriteClick = { onToggleFavorite(item.channel) }
                                    )
                                }
                            }
                        }
                    }
                }

                // 1. Continue Watching Horizontal Slider (only on unfiltered Home)
                if (isAllCategory && selectedViewerType == ViewerExperienceType.ALL && state.continueWatching.isNotEmpty()) {
                    item(span = { GridItemSpan(columns) }) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SliderSectionHeader(
                                title = "Continue Watching",
                                actionLabel = "See all",
                                onActionClick = onOpenFavorites,
                                actionTag = "see_all_continue_watching"
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(state.continueWatching, key = { it.streamId }) { entry ->
                                    ContinueWatchingCard(
                                        entry = entry,
                                        onResumeClick = {
                                            val match = state.allChannels.firstOrNull { it.channel.id == entry.streamId }?.channel
                                            if (match != null) {
                                                onResumeChannel(match, entry.positionMs)
                                            }
                                        },
                                        onRemoveClick = { onRemoveContinueWatching(entry.streamId) }
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Critics' Choice & High-Demand Cinema Spotlight
                if (showCinema && trendingWideItems.isNotEmpty()) {
                    item(span = { GridItemSpan(columns) }) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SliderSectionHeader(
                                title = if (isAllCategory) "Critics' Choice Cinema" else "$selectedCategory Spotlight",
                                actionLabel = "Movies Grid",
                                onActionClick = { onSelectHomeSection(HomeSection.MOVIES) },
                                actionTag = "see_all_spotlight"
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(trendingWideItems, key = { "wide_${it.channel.id}" }) { item ->
                                    CinemaWideSliderCard(
                                        item = item,
                                        isRestricted = isChannelRestricted(item.channel),
                                        onClick = { previewChannelId = item.channel.id },
                                        onFavoriteClick = { onToggleFavorite(item.channel) }
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Sequential Series & Multi-Episode Sagas
                if (showSeries && filteredSeriesGroups.isNotEmpty()) {
                    item(span = { GridItemSpan(columns) }) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SliderSectionHeader(
                                title = "Series & Sagas",
                                actionLabel = "See all",
                                onActionClick = { onSelectHomeSection(HomeSection.SERIES) },
                                actionTag = "see_all_series"
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(filteredSeriesGroups.take(14), key = { it.seriesId }) { series ->
                                    SeriesCollectionCard(
                                        series = series,
                                        onClick = { selectedSeries = series }
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. Live Sports & Matchday Programs
                if (isAllCategory && showSports && state.sportsChannels.isNotEmpty()) {
                    item(span = { GridItemSpan(columns) }) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SliderSectionHeader(
                                title = "Live Sports Arena",
                                actionLabel = "See all",
                                onActionClick = { onSelectHomeSection(HomeSection.SPORTS) },
                                actionTag = "see_all_sports"
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(state.sportsChannels.take(14), key = { "front_sport_${it.channel.id}" }) { item ->
                                    LiveSportsProgramCard(
                                        item = item,
                                        isRestricted = isChannelRestricted(item.channel),
                                        onWatchLive = { onWatchChannel(item.channel) },
                                        onFavoriteClick = { onToggleFavorite(item.channel) },
                                        isReminded = item.channel.id in state.preferences.reminderChannelIds,
                                        onToggleReminder = { onToggleLiveReminder(item.channel.id) },
                                        modifier = Modifier.width(304.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Sponsored Native Feed Card (AdMob Native Wrapper - never shown on Kids or Story views)
                if (nativeAds.isNotEmpty() &&
                    selectedViewerType != ViewerExperienceType.KIDS_FAMILY &&
                    selectedViewerType != ViewerExperienceType.STORY_NIGHT &&
                    !StreamMonetizationClassifier.isAdFreePassActive(state.preferences.adFreePassExpiryMs)
                ) {
                    item(span = { GridItemSpan(columns) }) {
                        NativeAdFeedCard(
                            nativeAd = nativeAds.firstOrNull(),
                            isAdFreePassActive = false,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }

                // 5. Hindi Cinema & Series + Popular Movies
                if (isAllCategory && showCinema && hindiCinemaItems.isNotEmpty()) {
                    item(span = { GridItemSpan(columns) }) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SliderSectionHeader(
                                title = "Hindi Cinema & Hits",
                                actionLabel = "See all",
                                onActionClick = { onSelectHomeSection(HomeSection.HINDI_CINEMA) },
                                actionTag = "see_all_hindi"
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(hindiCinemaItems.take(16), key = { "hi_${it.channel.id}" }) { item ->
                                    CinemaWideSliderCard(
                                        item = item,
                                        isRestricted = isChannelRestricted(item.channel),
                                        onClick = { previewChannelId = item.channel.id },
                                        onFavoriteClick = { onToggleFavorite(item.channel) }
                                    )
                                }
                            }
                        }
                    }
                }

                if (showCinema && vodRailItems.isNotEmpty()) {
                    item(span = { GridItemSpan(columns) }) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SliderSectionHeader(
                                title = if (isAllCategory) "Popular Movies (${vodRailItems.size})" else "$selectedCategory Movies",
                                actionLabel = "See all",
                                onActionClick = { onSelectHomeSection(HomeSection.MOVIES) },
                                actionTag = "see_all_movies"
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(vodRailItems.take(18), key = { it.channel.id }) { item ->
                                    VodPosterCard(
                                        item = item,
                                        isRestricted = isChannelRestricted(item.channel),
                                        onClick = { previewChannelId = item.channel.id },
                                        onFavoriteClick = { onToggleFavorite(item.channel) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Cinema Lover Extra Collections (only when Cinema Lover viewer mode is selected)
                if (selectedViewerType == ViewerExperienceType.CINEMA_BUFF) {
                    if (mysteryCrimeItems.isNotEmpty()) {
                        item(span = { GridItemSpan(columns) }) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SliderSectionHeader(
                                    title = "Mystery, Crime & Thrillers",
                                    actionLabel = "See all (${mysteryCrimeItems.size})",
                                    onActionClick = { onSelectHomeSection(HomeSection.MYSTERY_CRIME) },
                                    actionTag = "see_all_mystery"
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(mysteryCrimeItems.take(14), key = { "mys_${it.channel.id}" }) { item ->
                                        VodPosterCard(
                                            item = item,
                                            isRestricted = isChannelRestricted(item.channel),
                                            onClick = { previewChannelId = item.channel.id },
                                            onFavoriteClick = { onToggleFavorite(item.channel) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (documentarySciFiItems.isNotEmpty()) {
                        item(span = { GridItemSpan(columns) }) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SliderSectionHeader(
                                    title = "Acclaimed Docs & Sci-Fi",
                                    actionLabel = "See all (${documentarySciFiItems.size})",
                                    onActionClick = { onSelectHomeSection(HomeSection.DOCS_SCIFI) },
                                    actionTag = "see_all_docs"
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(documentarySciFiItems.take(14), key = { "doc_${it.channel.id}" }) { item ->
                                        CinemaWideSliderCard(
                                            item = item,
                                            isRestricted = isChannelRestricted(item.channel),
                                            onClick = { previewChannelId = item.channel.id },
                                            onFavoriteClick = { onToggleFavorite(item.channel) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (romanceDramaItems.isNotEmpty()) {
                        item(span = { GridItemSpan(columns) }) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SliderSectionHeader(
                                    title = "Love, Romance & Drama",
                                    actionLabel = "See all (${romanceDramaItems.size})",
                                    onActionClick = { openExplorer("Love, Romance & Drama", romanceDramaItems, "Romance") },
                                    actionTag = "see_all_romance"
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(romanceDramaItems.take(14), key = { "rom_${it.channel.id}" }) { item ->
                                        VodPosterCard(
                                            item = item,
                                            isRestricted = isChannelRestricted(item.channel),
                                            onClick = { previewChannelId = item.channel.id },
                                            onFavoriteClick = { onToggleFavorite(item.channel) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (horrorVaultItems.isNotEmpty()) {
                        item(span = { GridItemSpan(columns) }) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SliderSectionHeader(
                                    title = "Horror & Midnight Vault",
                                    actionLabel = "See all (${horrorVaultItems.size})",
                                    onActionClick = { openExplorer("Horror & Midnight Vault", horrorVaultItems, "Horror") },
                                    actionTag = "see_all_horror"
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(horrorVaultItems.take(14), key = { "hor_${it.channel.id}" }) { item ->
                                        VodPosterCard(
                                            item = item,
                                            isRestricted = isChannelRestricted(item.channel),
                                            onClick = { previewChannelId = item.channel.id },
                                            onFavoriteClick = { onToggleFavorite(item.channel) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 6. Cartoons & Family Comedy (Motu Patlu, Mr. Bean, Popeye, Golden Animation)
                if (isAllCategory && showKids && cartoonRailItems.isNotEmpty()) {
                    item(span = { GridItemSpan(columns) }) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SliderSectionHeader(
                                title = "Kids, Cartoons & Comedy",
                                actionLabel = "See all (${cartoonRailItems.size})",
                                onActionClick = { onSelectHomeSection(HomeSection.CARTOONS_KIDS) },
                                actionTag = "see_all_cartoons"
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(cartoonRailItems.take(16), key = { "toon_${it.channel.id}" }) { item ->
                                    CinemaWideSliderCard(
                                        item = item,
                                        isRestricted = isChannelRestricted(item.channel),
                                        onClick = { previewChannelId = item.channel.id },
                                        onFavoriteClick = { onToggleFavorite(item.channel) }
                                    )
                                }
                            }
                        }
                    }
                }

                // 7. Audio Gateway: FM Radio by Country + Podcasts by Topic (1-Tap Deep Entry)
                if (isAllCategory && showAudio && (state.radioChannels.isNotEmpty() || state.podcastEpisodeChannels.isNotEmpty())) {
                    item(span = { GridItemSpan(columns) }) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SliderSectionHeader(
                                title = "Radio FM by Country & Topic Podcasts",
                                actionLabel = "Open Audio Hub",
                                onActionClick = {
                                    audioMode = AudioHubMode.ALL
                                    onSelectHomeSection(HomeSection.AUDIO_HUB)
                                },
                                actionTag = "see_all_audio_hub"
                            )
                            // Direct Country Jump Chips for Radio FM
                            if (state.radioCountryBuckets.isNotEmpty()) {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(state.radioCountryBuckets.take(10), key = { "home_rc_${it.countryCode}" }) { bucket ->
                                        FilterChip(
                                            selected = false,
                                            onClick = {
                                                selectedRadioCountry = bucket.countryCode
                                                audioMode = AudioHubMode.RADIO_FM
                                                onSelectHomeSection(HomeSection.AUDIO_HUB)
                                            },
                                            label = { Text("${bucket.flagEmoji} ${bucket.displayName} FM (${bucket.stationCount})") }
                                        )
                                    }
                                }
                            }
                            // Direct Topic Jump Chips for Podcasts
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(
                                    PodcastTopicCategory.entries.filter { it != PodcastTopicCategory.ALL },
                                    key = { "home_pt_${it.name}" }
                                ) { topic ->
                                    val count = state.podcastTopicCounts[topic] ?: 0
                                    FilterChip(
                                        selected = false,
                                        onClick = {
                                            onClearSelectedPodcastShow()
                                            selectedPodcastTopic = topic
                                            audioMode = AudioHubMode.PODCASTS
                                            onSelectHomeSection(HomeSection.AUDIO_HUB)
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.Podcasts,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        },
                                        label = { Text("${topic.shortLabel} ($count)") }
                                    )
                                }
                            }
                            if (state.radioChannels.isNotEmpty()) {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(state.radioChannels.take(10), key = { "front_radio_${it.channel.id}" }) { item ->
                                        AudioStationTileCard(
                                            item = item,
                                            onPlay = { onWatchChannel(item.channel) },
                                            onToggleFavorite = { onToggleFavorite(item.channel) },
                                            modifier = Modifier.width(184.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 7B. Multilingual Stories & Daily Night Sanctuary (Hindi, English & Nepali)
                if (isAllCategory && showStories) {
                    item(span = { GridItemSpan(columns) }) {
                        val dailyNightStory = remember { StoryCatalog.selectDailyNightStory() }
                        val frontStoryShowcase = remember(dailyNightStory) {
                            (listOf(dailyNightStory) +
                                StoryCatalog.filterStories(StoryLanguage.HINDI, StoryAudience.DAILY_NIGHT).take(1) +
                                StoryCatalog.filterStories(StoryLanguage.NEPALI, StoryAudience.DAILY_NIGHT).take(1) +
                                StoryCatalog.filterStories(StoryLanguage.HINDI, StoryAudience.KIDS).take(1) +
                                StoryCatalog.filterStories(StoryLanguage.NEPALI, StoryAudience.KIDS).take(1) +
                                StoryCatalog.filterStories(StoryLanguage.ENGLISH, StoryAudience.KIDS).take(1) +
                                StoryCatalog.filterStories(StoryLanguage.HINDI, StoryAudience.GENERAL).take(1) +
                                StoryCatalog.filterStories(StoryLanguage.NEPALI, StoryAudience.GENERAL).take(1) +
                                StoryCatalog.filterStories(StoryLanguage.ENGLISH, StoryAudience.GENERAL).take(1))
                                .distinctBy { it.id }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SliderSectionHeader(
                                title = "Stories & Daily Night Tales",
                                actionLabel = "Stories Hub (${StoryCatalog.allStories.size})",
                                onActionClick = { onSelectHomeSection(HomeSection.STORIES) },
                                actionTag = "see_all_stories"
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                item {
                                    FilterChip(
                                        selected = false,
                                        onClick = {
                                            selectedStoryLanguage = StoryLanguage.ALL
                                            selectedStoryAudience = StoryAudience.DAILY_NIGHT
                                            autoStartStoryAudio = false
                                            activeStory = dailyNightStory
                                        },
                                        label = { Text("🌙 Tonight's Night Story") },
                                        modifier = Modifier.testTag("front_tonight_story_chip")
                                    )
                                }
                                item {
                                    FilterChip(
                                        selected = false,
                                        onClick = {
                                            selectedStoryLanguage = StoryLanguage.HINDI
                                            selectedStoryAudience = StoryAudience.ALL
                                            onSelectHomeSection(HomeSection.STORIES)
                                        },
                                        label = { Text("🇮🇳 Hindi Stories") },
                                        modifier = Modifier.testTag("front_hindi_stories_chip")
                                    )
                                }
                                item {
                                    FilterChip(
                                        selected = false,
                                        onClick = {
                                            selectedStoryLanguage = StoryLanguage.NEPALI
                                            selectedStoryAudience = StoryAudience.ALL
                                            onSelectHomeSection(HomeSection.STORIES)
                                        },
                                        label = { Text("🇳🇵 Nepali Stories") },
                                        modifier = Modifier.testTag("front_nepali_stories_chip")
                                    )
                                }
                                item {
                                    FilterChip(
                                        selected = false,
                                        onClick = {
                                            selectedStoryLanguage = StoryLanguage.ENGLISH
                                            selectedStoryAudience = StoryAudience.ALL
                                            onSelectHomeSection(HomeSection.STORIES)
                                        },
                                        label = { Text("🇬🇧 English Stories") },
                                        modifier = Modifier.testTag("front_english_stories_chip")
                                    )
                                }
                                item {
                                    FilterChip(
                                        selected = false,
                                        onClick = {
                                            selectedStoryLanguage = StoryLanguage.ALL
                                            selectedStoryAudience = StoryAudience.KIDS
                                            onSelectHomeSection(HomeSection.STORIES)
                                        },
                                        label = { Text("🧸 Kids Bedtime") },
                                        modifier = Modifier.testTag("front_kids_stories_chip")
                                    )
                                }
                            }
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(frontStoryShowcase, key = { "front_story_${it.id}" }) { story ->
                                    StoryCardTile(
                                        story = story,
                                        isFavorite = story.id in state.preferences.favoriteStoryIds,
                                        onRead = {
                                            autoStartStoryAudio = false
                                            activeStory = story
                                        },
                                        onListen = {
                                            autoStartStoryAudio = true
                                            activeStory = story
                                        },
                                        onToggleFavorite = { onToggleFavoriteStory(story.id) },
                                        modifier = Modifier.width(260.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // 8. Live TV Channels by Genre + On Now + Directory Entry
                if (isAllCategory && showLiveTv) {
                    if (liveTvByGenreGroups.isNotEmpty()) {
                        item(span = { GridItemSpan(columns) }) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SliderSectionHeader(
                                    title = "Live TV by Category (${state.liveTvChannels.size})",
                                    actionLabel = "Live TV Grid",
                                    onActionClick = { onSelectHomeSection(HomeSection.LIVE_TV) },
                                    actionTag = "see_all_live_genres"
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    items(liveTvByGenreGroups, key = { "tv_genre_${it.first}" }) { (genre, matchedList) ->
                                        Card(
                                            modifier = Modifier
                                                .width(152.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                                .clickable {
                                                    if (genre.equals("News", true)) {
                                                        onSelectHomeSection(HomeSection.NEWS)
                                                    } else if (genre.equals("Sports", true)) {
                                                        onSelectHomeSection(HomeSection.SPORTS)
                                                    } else {
                                                        onSelectCategory(genre)
                                                        onSelectHomeSection(HomeSection.LIVE_TV)
                                                    }
                                                }
                                                .testTag("live_tv_genre_tile_${genre.lowercase()}"),
                                            shape = RoundedCornerShape(16.dp),
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.LiveTv,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text(
                                                    text = genre,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${matchedList.size} channels",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (state.liveNowHighlights.isNotEmpty()) {
                        item(span = { GridItemSpan(columns) }) {
                            OnNowLiveHighlightStrip(
                                highlights = state.liveNowHighlights,
                                reminderIds = state.preferences.reminderChannelIds,
                                isChannelRestricted = isChannelRestricted,
                                onWatchChannel = onWatchChannel,
                                onToggleReminder = onToggleLiveReminder,
                                onOpenGuide = onOpenGuide
                            )
                        }
                    }

                    item(span = { GridItemSpan(columns) }) {
                        LiveTvSectionBanner(
                            liveChannelCount = state.totalLiveTvDirectoryCount.coerceAtLeast(state.liveTvChannels.size),
                            onOpenLiveTv = { onSelectHomeSection(HomeSection.LIVE_TV) }
                        )
                    }
                }

                // 9. Empty state if active filter yields zero matches
                if ((!isAllCategory || selectedAudienceFilter != AudienceRegionFilter.ALL) &&
                    trendingWideItems.isEmpty() &&
                    filteredSeriesGroups.isEmpty() &&
                    vodRailItems.isEmpty() &&
                    ytRailItems.isEmpty()
                ) {
                    item(span = { GridItemSpan(columns) }) {
                        EmptyStatePanel(
                            title = if (isAllCategory) {
                                "No ${selectedAudienceFilter.label} titles"
                            } else {
                                "No $selectedCategory titles"
                            },
                            subtitle = "Reset filters or check Live TV and Live Sports.",
                            actionLabel = "Show All",
                            onAction = {
                                onSelectCategory("All")
                                selectedAudienceFilter = AudienceRegionFilter.ALL
                            }
                        )
                    }
                }
            } else {
                // =========================================================================
                // DEDICATED "SEE ALL" SECTION VIEWS (Strictly scoped per section)
                // =========================================================================
                when (activeSection) {
                    HomeSection.LIVE_TV -> {
                        val liveGridItems = if (state.totalLiveTvDirectoryCount > 0) {
                            state.liveTvGridChannels
                        } else {
                            state.filteredChannels
                        }
                        val shownLiveItems = liveGridItems.take(liveTvDisplayLimit)

                        item(span = { GridItemSpan(columns) }) {
                            LiveTvDirectoryControlBar(
                                totalDirectoryCount = state.totalLiveTvDirectoryCount.coerceAtLeast(state.liveTvChannels.size),
                                filteredCount = liveGridItems.size,
                                indexedFastCount = state.discovery.totalIndexedStreams,
                                isIndexingFast = state.discovery.isIndexing,
                                fastStatusMessage = state.discovery.statusMessage ?: state.discovery.errorMessage,
                                selectedCategory = state.filters.selectedCategory,
                                categoryCounts = state.liveTvCategoryCounts,
                                selectedSourceFilter = state.filters.liveTvSourceFilter,
                                searchQuery = state.filters.liveTvSearchQuery,
                                countries = state.countries,
                                selectedCountryCode = state.filters.selectedCountryCode,
                                selectedCountry = selectedCountry,
                                channelCountsByCountry = channelCountsByCountry,
                                isSyncingCountry = state.filters.isSyncing,
                                onSearchQueryChange = onUpdateLiveTvSearchQuery,
                                onSelectCategory = onSelectCategory,
                                onSelectSourceFilter = onSelectLiveTvSourceFilter,
                                onSelectCountry = onSelectCountry,
                                onSyncCountry = onSyncCountry,
                                onSyncFastDirectory = onLoadFullLiveTvFastDirectory
                            )
                        }
                        item(span = { GridItemSpan(columns) }) {
                            val title = buildString {
                                if (selectedCountry != null) {
                                    append("${selectedCountry.flagEmoji} ${selectedCountry.name} ")
                                }
                                if (!isAllCategory) {
                                    append("${state.filters.selectedCategory} ")
                                }
                                append("Live TV & FAST Grid")
                            }
                            SectionCountHeading(
                                title = title,
                                countText = "Showing ${shownLiveItems.size} of ${liveGridItems.size}"
                            )
                        }
                        if (liveGridItems.isEmpty()) {
                            item(span = { GridItemSpan(columns) }) {
                                EmptyStatePanel(
                                    title = "No matching live channels",
                                    subtitle = "Clear search, source, country, or genre filters to browse all 10,000+ Live TV & FAST streams.",
                                    actionLabel = "Reset Live TV Filters",
                                    onAction = {
                                        onSelectCountry("ALL")
                                        onSelectCategory("All")
                                        onSelectLiveTvSourceFilter(LiveTvSourceFilter.ALL)
                                        onUpdateLiveTvSearchQuery("")
                                    }
                                )
                            }
                        } else {
                            val gridRows = shownLiveItems.chunked(adaptiveGridCols)
                            items(
                                items = gridRows,
                                key = { row -> "live_row_${row.first().channel.id}" },
                                span = { GridItemSpan(columns) }
                            ) { rowItems ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    rowItems.forEach { item ->
                                        Box(modifier = Modifier.weight(1f)) {
                                            LiveTvGridCard(
                                                item = item,
                                                isRestricted = isChannelRestricted(item.channel),
                                                onClick = { onWatchChannel(item.channel) },
                                                onFavoriteClick = { onToggleFavorite(item.channel) }
                                            )
                                        }
                                    }
                                    repeat(adaptiveGridCols - rowItems.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                            if (liveGridItems.size > shownLiveItems.size) {
                                val remaining = liveGridItems.size - shownLiveItems.size
                                item(span = { GridItemSpan(columns) }) {
                                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                        OutlinedButton(
                                            onClick = { liveTvDisplayLimit += 120 },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .minimumInteractiveComponentSize()
                                                .testTag("live_tv_load_more_button"),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Text("Load More Live Channels (+120 of $remaining remaining)")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HomeSection.NEWS -> {
                        val shownNews = scopedNews.take(newsDisplayLimit)

                        item(span = { GridItemSpan(columns) }) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = LiveCrimson.copy(alpha = 0.16f),
                                            modifier = Modifier.size(42.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Default.Newspaper,
                                                    contentDescription = "Live News Networks",
                                                    tint = LiveCrimson,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "24/7 Live News Grid (${state.newsLiveChannels.size})",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "India national & global desks sorted by popularity",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = state.filters.liveTvSearchQuery,
                                    onValueChange = onUpdateLiveTvSearchQuery,
                                    placeholder = {
                                        Text(
                                            "Search Aaj Tak, DD News, BBC, WION, Bloomberg...",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(imageVector = Icons.Default.Search, contentDescription = "Search Live News")
                                    },
                                    trailingIcon = {
                                        if (state.filters.liveTvSearchQuery.isNotBlank()) {
                                            IconButton(
                                                onClick = { onUpdateLiveTvSearchQuery("") },
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("news_clear_search_button")
                                            ) {
                                                Icon(imageVector = Icons.Default.Close, contentDescription = "Clear news search")
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp)
                                        .testTag("news_search_input")
                                )

                                CountrySelectorRail(
                                    countries = state.countries,
                                    selectedCode = state.filters.selectedCountryCode,
                                    channelCounts = channelCountsByCountry,
                                    onSelectCountry = onSelectCountry
                                )
                            }
                        }

                        item(span = { GridItemSpan(columns) }) {
                            val title = if (selectedCountry != null) {
                                "${selectedCountry.flagEmoji} ${selectedCountry.name} Live News"
                            } else {
                                "Top Live News Desks"
                            }
                            SectionCountHeading(
                                title = title,
                                countText = "Showing ${shownNews.size} of ${scopedNews.size}"
                            )
                        }

                        if (scopedNews.isEmpty()) {
                            item(span = { GridItemSpan(columns) }) {
                                EmptyStatePanel(
                                    title = "No matching news channels",
                                    subtitle = "Reset country or search filter to browse all verified 24/7 news channels.",
                                    actionLabel = "Reset News Filters",
                                    onAction = {
                                        onSelectCountry("ALL")
                                        onUpdateLiveTvSearchQuery("")
                                    }
                                )
                            }
                        } else {
                            val newsRows = shownNews.chunked(adaptiveGridCols)
                            items(
                                items = newsRows,
                                key = { row -> "news_row_${row.first().channel.id}" },
                                span = { GridItemSpan(columns) }
                            ) { rowItems ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    rowItems.forEach { item ->
                                        Box(modifier = Modifier.weight(1f)) {
                                            LiveTvGridCard(
                                                item = item,
                                                isRestricted = isChannelRestricted(item.channel),
                                                onClick = { onWatchChannel(item.channel) },
                                                onFavoriteClick = { onToggleFavorite(item.channel) }
                                            )
                                        }
                                    }
                                    repeat(adaptiveGridCols - rowItems.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                            if (scopedNews.size > shownNews.size) {
                                val remaining = scopedNews.size - shownNews.size
                                item(span = { GridItemSpan(columns) }) {
                                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                        OutlinedButton(
                                            onClick = { newsDisplayLimit += 120 },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .minimumInteractiveComponentSize()
                                                .testTag("news_load_more_button"),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Text("Load More News Channels (+120 of $remaining remaining)")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HomeSection.SERIES -> {
                        item(span = { GridItemSpan(columns) }) {
                            CategoryFilterRow(
                                categories = state.categories,
                                selectedCategory = state.filters.selectedCategory,
                                onSelectCategory = onSelectCategory
                            )
                        }
                        item(span = { GridItemSpan(columns) }) {
                            SectionCountHeading(
                                title = "All Sequential Series & Sagas",
                                countText = "${filteredSeriesGroups.size} series"
                            )
                        }
                        if (filteredSeriesGroups.isEmpty()) {
                            item(span = { GridItemSpan(columns) }) {
                                EmptyStatePanel(
                                    title = "No matching series",
                                    subtitle = "Reset category filter to browse all multi-episode series collections.",
                                    actionLabel = "Show All Series",
                                    onAction = { onSelectCategory("All") }
                                )
                            }
                        } else {
                            val seriesRows = filteredSeriesGroups.chunked(adaptiveGridCols)
                            items(
                                items = seriesRows,
                                key = { row -> "series_row_${row.first().seriesId}" },
                                span = { GridItemSpan(columns) }
                            ) { rowSeries ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    rowSeries.forEach { series ->
                                        SeriesCollectionCard(
                                            series = series,
                                            onClick = { selectedSeries = series },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    repeat(adaptiveGridCols - rowSeries.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    HomeSection.SHORTS -> {
                        item(span = { GridItemSpan(columns) }) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "All Vertical Reels & Shorts (${state.tiktokShorts.size})",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Tap any tile to play or launch continuous vertical feed",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Button(
                                        onClick = onOpenShortsFeed,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.testTag("launch_fullscreen_reels_button")
                                    ) {
                                        Icon(Icons.Default.PlayCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Swipe Feed", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                        if (state.tiktokShorts.isEmpty()) {
                            item(span = { GridItemSpan(columns) }) {
                                EmptyStatePanel(
                                    title = "No Shorts Available",
                                    subtitle = "Add verified short reels in Admin Studio to view them here."
                                )
                            }
                        } else {
                            val shortCols = if (maxWidth >= 680.dp) 4 else 3
                            val shortRows = state.tiktokShorts.chunked(shortCols)
                            items(
                                items = shortRows,
                                key = { row -> "shorts_grid_row_${row.first().channel.id}" },
                                span = { GridItemSpan(columns) }
                            ) { rowItems ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowItems.forEach { item ->
                                        TikTokPreviewTile(
                                            item = item,
                                            isRestricted = isChannelRestricted(item.channel),
                                            onClick = { onWatchChannel(item.channel) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    repeat(shortCols - rowItems.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    HomeSection.SPORTS -> {
                        item(span = { GridItemSpan(columns) }) {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                            ) {
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_banner_live_sports),
                                        contentDescription = null,
                                        modifier = Modifier.matchParentSize(),
                                        contentScale = ContentScale.Crop,
                                        alpha = 0.35f
                                    )
                                    Box(
                                        modifier = Modifier
                                            .matchParentSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(
                                                        Color(0x5507080F),
                                                        Color(0xEB07080F)
                                                    )
                                                )
                                            )
                                    )
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = "Live Sports Arena",
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = PureWhite
                                        )
                                        Text(
                                            text = "Instant In-App Sports Channels + Official Rights-Holder Portals",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = PureWhite.copy(alpha = 0.8f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (state.discovery.isIndexing) {
                                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                        }
                                        Button(
                                            onClick = onLoadSportsM3uFeeds,
                                            enabled = !state.discovery.isIndexing,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(44.dp)
                                                .testTag("load_more_live_sports_button"),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = PureWhite,
                                                contentColor = Color(0xFF07080F)
                                            )
                                        ) {
                                            Icon(Icons.Default.LiveTv, contentDescription = null, modifier = Modifier.size(17.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = if (discoveredSports.isNotEmpty()) {
                                                    "Refresh Sports Feeds (${discoveredSports.size})"
                                                } else {
                                                    "Sync Open Sports TV Feeds"
                                                },
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Sport discipline sub-filter pills
                        item(span = { GridItemSpan(columns) }) {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(SportsDiscipline.entries) { discipline ->
                                    FilterChip(
                                        selected = selectedSportsDiscipline == discipline,
                                        onClick = { selectedSportsDiscipline = discipline },
                                        label = { Text(discipline.label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        modifier = Modifier.testTag("sports_discipline_${discipline.name.lowercase()}")
                                    )
                                }
                            }
                        }

                        // 1. Instant In-App Live Sports Grid
                        if (sportsPartition.inAppLiveChannels.isNotEmpty()) {
                            item(span = { GridItemSpan(columns) }) {
                                SectionCountHeading(
                                    title = "Instant In-App Live Sports",
                                    countText = "${sportsPartition.inAppLiveChannels.size} channels"
                                )
                            }
                            val inAppSportsRows = sportsPartition.inAppLiveChannels.chunked(adaptiveGridCols)
                            items(
                                items = inAppSportsRows,
                                key = { row -> "sec_inapp_sport_row_${row.first().channel.id}" },
                                span = { GridItemSpan(columns) }
                            ) { rowItems ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    rowItems.forEach { item ->
                                        Box(modifier = Modifier.weight(1f)) {
                                            LiveSportsGridCard(
                                                item = item,
                                                isRestricted = isChannelRestricted(item.channel),
                                                isReminded = item.channel.id in state.preferences.reminderChannelIds,
                                                onWatchLive = { onWatchChannel(item.channel) },
                                                onFavoriteClick = { onToggleFavorite(item.channel) },
                                                onToggleReminder = { onToggleLiveReminder(item.channel.id) }
                                            )
                                        }
                                    }
                                    repeat(adaptiveGridCols - rowItems.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }

                        // 2. Discovered M3U Open Sports TV Grid
                        if (discoveredSports.isNotEmpty()) {
                            item(span = { GridItemSpan(columns) }) {
                                SectionCountHeading(
                                    title = "Open Sports TV",
                                    countText = "${discoveredSports.size}"
                                )
                            }
                            val m3uSportsRows = discoveredSports.take(60).chunked(adaptiveGridCols)
                            items(
                                items = m3uSportsRows,
                                key = { row -> "m3u_sport_row_${row.first().id}" },
                                span = { GridItemSpan(columns) }
                            ) { rowChannels ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    rowChannels.forEach { channel ->
                                        Box(modifier = Modifier.weight(1f)) {
                                            LiveTvGridCard(
                                                item = ChannelWithPrograms(channel, null, null),
                                                isRestricted = isChannelRestricted(channel),
                                                onClick = { onPlayDiscoveredStream(channel) },
                                                onFavoriteClick = { onToggleFavorite(channel) }
                                            )
                                        }
                                    }
                                    repeat(adaptiveGridCols - rowChannels.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }

                        // 3. Official Rights-Holder Partner Portals Grid
                        if (sportsPartition.partnerPortals.isNotEmpty()) {
                            item(span = { GridItemSpan(columns) }) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "Official Partner Match Hubs (${sportsPartition.partnerPortals.size})",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Authorized rights-holder websites (ICC.tv, FIFA+, Olympics) open in your browser",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            val portalRows = sportsPartition.partnerPortals.chunked(adaptiveGridCols)
                            items(
                                items = portalRows,
                                key = { row -> "sec_portal_sport_row_${row.first().channel.id}" },
                                span = { GridItemSpan(columns) }
                            ) { rowItems ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    rowItems.forEach { item ->
                                        Box(modifier = Modifier.weight(1f)) {
                                            LiveSportsGridCard(
                                                item = item,
                                                isRestricted = isChannelRestricted(item.channel),
                                                isReminded = item.channel.id in state.preferences.reminderChannelIds,
                                                onWatchLive = { onWatchChannel(item.channel) },
                                                onFavoriteClick = { onToggleFavorite(item.channel) },
                                                onToggleReminder = { onToggleLiveReminder(item.channel.id) }
                                            )
                                        }
                                    }
                                    repeat(adaptiveGridCols - rowItems.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }

                        if (sportsPartition.inAppLiveChannels.isEmpty() &&
                            sportsPartition.partnerPortals.isEmpty() &&
                            discoveredSports.isEmpty()
                        ) {
                            item(span = { GridItemSpan(columns) }) {
                                EmptyStatePanel(
                                    title = "No ${selectedSportsDiscipline.label} feeds right now",
                                    subtitle = "Sync Open Sports TV or switch back to All Sports.",
                                    actionLabel = "Show All Sports",
                                    onAction = { selectedSportsDiscipline = SportsDiscipline.ALL }
                                )
                            }
                        }
                    }

                    HomeSection.TOP_20_GUIDE -> {
                        val shownTopPicks = state.playableMovies.take(scopedSectionDisplayLimit)
                        item(span = { GridItemSpan(columns) }) {
                            SectionCountHeading(
                                title = "Top Picks & Playable Cinema",
                                countText = "Showing ${shownTopPicks.size} of ${state.playableMovies.size}"
                            )
                        }
                        if (state.playableMovies.isEmpty()) {
                            item(span = { GridItemSpan(columns) }) {
                                EmptyStatePanel(
                                    title = "No playable movies listed",
                                    subtitle = "Open Movies or Search to browse all in-app streams."
                                )
                            }
                        } else {
                            val topRows = shownTopPicks.chunked(adaptiveGridCols)
                            items(
                                items = topRows,
                                key = { row -> "playable_row_${row.first().channel.id}" },
                                span = { GridItemSpan(columns) }
                            ) { rowItems ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    rowItems.forEach { item ->
                                        Box(modifier = Modifier.weight(1f)) {
                                            VodCatalogGridCard(
                                                item = item,
                                                isRestricted = isChannelRestricted(item.channel),
                                                onClick = { previewChannelId = item.channel.id },
                                                onFavoriteClick = { onToggleFavorite(item.channel) }
                                            )
                                        }
                                    }
                                    repeat(adaptiveGridCols - rowItems.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                            if (state.playableMovies.size > shownTopPicks.size) {
                                val remaining = state.playableMovies.size - shownTopPicks.size
                                item(span = { GridItemSpan(columns) }) {
                                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                        OutlinedButton(
                                            onClick = { scopedSectionDisplayLimit += 120 },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .minimumInteractiveComponentSize()
                                                .testTag("top_picks_load_more_button"),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Text("Show More Movies (+120 of $remaining remaining)")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HomeSection.MOVIES, HomeSection.YOUTUBE -> {
                        val isVod = activeSection == HomeSection.MOVIES
                        val genres = if (isVod) GenreCatalog.vodFilterGenres else GenreCatalog.youtubeFilterGenres
                        val selectedGenre = if (isVod) state.filters.selectedVodGenre else state.filters.selectedYoutubeGenre
                        val itemsList = if (isVod) state.filteredVodChannels else state.filteredYoutubeChannels
                        val shownItems = itemsList.take(vodDisplayLimit)

                        item(span = { GridItemSpan(columns) }) {
                            VodBrowserControlPanel(
                                genres = genres,
                                selectedGenre = selectedGenre,
                                selectedIndustry = state.filters.selectedCinemaIndustry,
                                selectedMood = state.filters.selectedCinemaMood,
                                selectedMultiEras = state.filters.selectedVodEras,
                                selectedFallbackEra = selectedEra,
                                hdOnlyVodFilter = state.preferences.hdOnlyVodFilter,
                                vodSortOption = state.filters.vodSortOption,
                                isGridView = isVodGridView,
                                isVodSection = isVod,
                                onSelectIndustry = onSelectCinemaIndustry,
                                onSelectMood = onSelectCinemaMood,
                                onToggleMultiEra = { era ->
                                    if (isVod) onToggleVodEraFilter(era) else onSelectDecadeEra(era)
                                },
                                onSelectGenre = { genre ->
                                    if (isVod) onSelectVodGenre(genre) else onSelectYoutubeGenre(genre)
                                },
                                onToggleHdOnlyVod = onToggleHdOnlyVod,
                                onSelectVodSort = onSelectVodSort,
                                onToggleLayoutMode = { isVodGridView = !isVodGridView },
                                onEditGenres = { showGenrePickerSheet = true }
                            )
                        }
                        item(span = { GridItemSpan(columns) }) {
                            val activeEraLabel = when {
                                isVod && state.filters.selectedVodEras.isNotEmpty() ->
                                    state.filters.selectedVodEras.joinToString("+") { it.badge }
                                selectedEra != DecadeEraFilter.ALL -> selectedEra.badge
                                else -> ""
                            }
                            val filterTags = buildList {
                                if (isVod && state.filters.selectedCinemaIndustry != CinemaIndustryFilter.ALL) {
                                    add(state.filters.selectedCinemaIndustry.label)
                                }
                                if (isVod && state.filters.selectedCinemaMood != CinemaMoodFilter.ALL) {
                                    add(state.filters.selectedCinemaMood.label)
                                }
                                if (activeEraLabel.isNotBlank()) add(activeEraLabel)
                            }
                            val suffix = if (filterTags.isEmpty()) "" else " • ${filterTags.joinToString(" • ")}"
                            SectionCountHeading(
                                title = if (isVod) "Movies & Docs (${state.filters.selectedVodGenre}$suffix)" else "YouTube HD (${state.filters.selectedYoutubeGenre}$suffix)",
                                countText = "Showing ${shownItems.size} of ${itemsList.size}"
                            )
                        }
                        if (itemsList.isEmpty()) {
                            item(span = { GridItemSpan(columns) }) {
                                EmptyStatePanel(
                                    title = "No matching titles",
                                    subtitle = "Reset industry, mood, multi-era, genre, or HD filters to browse all free movies.",
                                    actionLabel = "Reset Filters",
                                    onAction = onResetVodBrowserFilters
                                )
                            }
                        } else {
                            if (isVodGridView) {
                                val vodRows = shownItems.chunked(adaptiveGridCols)
                                items(
                                    items = vodRows,
                                    key = { row -> "${activeSection.name}_grid_row_${row.first().channel.id}" },
                                    span = { GridItemSpan(columns) }
                                ) { rowItems ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        rowItems.forEach { item ->
                                            Box(modifier = Modifier.weight(1f)) {
                                                VodCatalogGridCard(
                                                    item = item,
                                                    isRestricted = isChannelRestricted(item.channel),
                                                    onClick = { previewChannelId = item.channel.id },
                                                    onFavoriteClick = { onToggleFavorite(item.channel) }
                                                )
                                            }
                                        }
                                        repeat(adaptiveGridCols - rowItems.size) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            } else {
                                items(shownItems, key = { "sec_${activeSection.name}_${it.channel.id}" }) { item ->
                                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                        ChannelListCard(
                                            item = item,
                                            isRestricted = isChannelRestricted(item.channel),
                                            onClick = { previewChannelId = item.channel.id },
                                            onFavoriteClick = { onToggleFavorite(item.channel) }
                                        )
                                    }
                                }
                            }
                            if (itemsList.size > shownItems.size) {
                                val remaining = itemsList.size - shownItems.size
                                item(span = { GridItemSpan(columns) }) {
                                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                        OutlinedButton(
                                            onClick = { vodDisplayLimit += 120 },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .minimumInteractiveComponentSize()
                                                .testTag("vod_load_more_button"),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Text("Show More ${if (isVod) "Movies" else "Channels"} (+120 of $remaining remaining)")
                                        }
                                    }
                                }
                            }
                            if (isVod) {
                                item(span = { GridItemSpan(columns) }) {
                                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                val targetGenre = if (selectedGenre.equals("All", true) || selectedGenre.equals("For You", true)) {
                                                    "Mystery"
                                                } else {
                                                    selectedGenre
                                                }
                                                onLoadMoreArchive(targetGenre, archiveVodPage)
                                                archiveVodPage += 1
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .minimumInteractiveComponentSize()
                                                .testTag("load_more_archive_movies_button"),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.CloudDownload,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text("Load More Classic Films (Page $archiveVodPage)")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HomeSection.CARTOONS_KIDS -> {
                        val shownCartoons = filteredCartoons.take(cartoonDisplayLimit)

                        item(span = { GridItemSpan(columns) }) {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(CartoonComedyFilter.entries, key = { it.name }) { filter ->
                                    FilterChip(
                                        selected = selectedCartoonFilter == filter,
                                        onClick = { selectedCartoonFilter = filter },
                                        label = { Text(filter.label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        modifier = Modifier.testTag("cartoon_filter_${filter.name.lowercase()}")
                                    )
                                }
                            }
                        }
                        item(span = { GridItemSpan(columns) }) {
                            SectionCountHeading(
                                title = "Comedy, Cartoons & Kids Classics",
                                countText = "Showing ${shownCartoons.size} of ${filteredCartoons.size}"
                            )
                        }
                        if (filteredCartoons.isEmpty()) {
                            item(span = { GridItemSpan(columns) }) {
                                EmptyStatePanel(
                                    title = "No matching comedy or cartoon titles",
                                    subtitle = "Reset filter or sync verified official studios & golden animation.",
                                    actionLabel = if (selectedCartoonFilter != CartoonComedyFilter.ALL) "Show All Comedy & Toons" else "Sync Cartoons",
                                    onAction = {
                                        if (selectedCartoonFilter != CartoonComedyFilter.ALL) {
                                            selectedCartoonFilter = CartoonComedyFilter.ALL
                                        } else {
                                            onRefreshMegaCatalog()
                                        }
                                    }
                                )
                            }
                        } else {
                            val cartoonRows = shownCartoons.chunked(adaptiveGridCols)
                            items(
                                items = cartoonRows,
                                key = { row -> "toon_grid_row_${row.first().channel.id}" },
                                span = { GridItemSpan(columns) }
                            ) { rowItems ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    rowItems.forEach { item ->
                                        Box(modifier = Modifier.weight(1f)) {
                                            VodCatalogGridCard(
                                                item = item,
                                                isRestricted = isChannelRestricted(item.channel),
                                                onClick = { previewChannelId = item.channel.id },
                                                onFavoriteClick = { onToggleFavorite(item.channel) }
                                            )
                                        }
                                    }
                                    repeat(adaptiveGridCols - rowItems.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                            if (filteredCartoons.size > shownCartoons.size) {
                                val remaining = filteredCartoons.size - shownCartoons.size
                                item(span = { GridItemSpan(columns) }) {
                                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                        OutlinedButton(
                                            onClick = { cartoonDisplayLimit += 120 },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .minimumInteractiveComponentSize()
                                                .testTag("cartoon_load_more_button"),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Text("Show More Comedy & Cartoons (+120 of $remaining remaining)")
                                        }
                                    }
                                }
                            }
                            item(span = { GridItemSpan(columns) }) {
                                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            onLoadMoreArchive("Animated", archiveVodPage)
                                            archiveVodPage += 1
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .testTag("load_more_cartoons_button"),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Load More Golden-Age Cartoons (Page $archiveVodPage)")
                                    }
                                }
                            }
                        }
                    }

                    HomeSection.AUDIO_HUB -> {
                        audioHubItems(
                            columns = columns,
                            adaptiveGridCols = adaptiveGridCols,
                            isWideScreen = maxWidth >= 680.dp,
                            radioChannels = state.radioChannels,
                            radioCountryBuckets = state.radioCountryBuckets,
                            podcastEpisodes = state.podcastEpisodeChannels,
                            podcastTopicCounts = state.podcastTopicCounts,
                            megaCatalog = state.megaCatalog,
                            audioMode = audioMode,
                            onSelectAudioMode = { audioMode = it },
                            selectedRadioCountry = selectedRadioCountry,
                            onSelectRadioCountry = { selectedRadioCountry = it },
                            selectedRadioStyle = selectedRadioStyle,
                            onSelectRadioStyle = { selectedRadioStyle = it },
                            radioQuery = radioQuery,
                            onRadioQueryChange = { radioQuery = it },
                            radioDisplayLimit = radioDisplayLimit,
                            onLoadMoreRadio = { radioDisplayLimit += 60 },
                            selectedPodcastTopic = selectedPodcastTopic,
                            onSelectPodcastTopic = { selectedPodcastTopic = it },
                            podcastQuery = podcastQuery,
                            onPodcastQueryChange = { podcastQuery = it },
                            podcastDisplayLimit = podcastDisplayLimit,
                            onLoadMorePodcasts = { podcastDisplayLimit += 40 },
                            onWatchChannel = onWatchChannel,
                            onToggleFavorite = onToggleFavorite,
                            onSearchRadio = onSearchRadioStations,
                            onSearchPodcasts = onSearchPodcasts,
                            onSelectPodcastShow = onSelectPodcastShow,
                            onClearSelectedPodcastShow = onClearSelectedPodcastShow
                        )
                    }

                    HomeSection.SPOTLIGHT,
                    HomeSection.HINDI_CINEMA,
                    HomeSection.MYSTERY_CRIME,
                    HomeSection.DOCS_SCIFI -> {
                        val scopedItems = when (activeSection) {
                            HomeSection.SPOTLIGHT -> allSpotlightItems
                            HomeSection.HINDI_CINEMA -> hindiCinemaItems
                            HomeSection.MYSTERY_CRIME -> mysteryCrimeItems
                            HomeSection.DOCS_SCIFI -> documentarySciFiItems
                            else -> emptyList()
                        }
                        val shownScoped = scopedItems.take(scopedSectionDisplayLimit)

                        item(span = { GridItemSpan(columns) }) {
                            SectionCountHeading(
                                title = activeSection.label,
                                countText = "Showing ${shownScoped.size} of ${scopedItems.size}"
                            )
                        }
                        if (scopedItems.isEmpty()) {
                            item(span = { GridItemSpan(columns) }) {
                                EmptyStatePanel(
                                    title = "No matching ${activeSection.label} titles",
                                    subtitle = "Reset era or audience filters to browse full movies.",
                                    actionLabel = "Reset Era Filter",
                                    onAction = {
                                        onSelectDecadeEra(DecadeEraFilter.ALL)
                                        selectedAudienceFilter = AudienceRegionFilter.ALL
                                    }
                                )
                            }
                        } else {
                            val scopedRows = shownScoped.chunked(adaptiveGridCols)
                            items(
                                items = scopedRows,
                                key = { row -> "scope_grid_${activeSection.name}_${row.first().channel.id}" },
                                span = { GridItemSpan(columns) }
                            ) { rowItems ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    rowItems.forEach { item ->
                                        Box(modifier = Modifier.weight(1f)) {
                                            VodCatalogGridCard(
                                                item = item,
                                                isRestricted = isChannelRestricted(item.channel),
                                                onClick = { previewChannelId = item.channel.id },
                                                onFavoriteClick = { onToggleFavorite(item.channel) }
                                            )
                                        }
                                    }
                                    repeat(adaptiveGridCols - rowItems.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                            if (scopedItems.size > shownScoped.size) {
                                val remaining = scopedItems.size - shownScoped.size
                                item(span = { GridItemSpan(columns) }) {
                                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                        OutlinedButton(
                                            onClick = { scopedSectionDisplayLimit += 120 },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .minimumInteractiveComponentSize()
                                                .testTag("scoped_section_load_more_button"),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Text("Show More ${activeSection.label} (+120 of $remaining remaining)")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HomeSection.STORIES -> {
                        item(span = { GridItemSpan(columns) }, key = "stories_mode_switcher") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = useRealAudioStories,
                                    onClick = { useRealAudioStories = true },
                                    label = { Text("🎧 Real Human Audio (${realAudioShows.size})") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier.testTag("stories_mode_real_audio_chip")
                                )
                                FilterChip(
                                    selected = !useRealAudioStories,
                                    onClick = { useRealAudioStories = false },
                                    label = { Text("📖 Written Tales (${StoryCatalog.allStories.size})") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                                    ),
                                    modifier = Modifier.testTag("stories_mode_written_chip")
                                )
                            }
                        }

                        if (useRealAudioStories) {
                            realAudioStoriesItems(
                                columns = columns,
                                adaptiveGridCols = adaptiveGridCols,
                                shows = realAudioShows,
                                selectedLanguage = realAudioLang,
                                onSelectLanguage = {
                                    realAudioLang = it
                                    realAudioMood = "ALL"
                                },
                                selectedMood = realAudioMood,
                                onSelectMood = { realAudioMood = it },
                                selectedShowId = selectedRealAudioShowId,
                                onSelectShowId = { selectedRealAudioShowId = it },
                                continueWatching = state.continueWatching,
                                onPlayEpisodeWithQueue = onPlayAudioStoryWithQueue,
                                activeStreamId = activeStreamId,
                                activeStreamTitle = activeStreamTitle,
                                isAudioPlaying = isAudioPlaying,
                                onTogglePlayPause = onTogglePlayPause,
                                offlineAudioStates = offlineAudioStates,
                                savedOfflineOnly = realAudioSavedOfflineOnly,
                                onToggleSavedOfflineOnly = { realAudioSavedOfflineOnly = !realAudioSavedOfflineOnly },
                                onDownloadEpisode = onDownloadAudioStory,
                                onDeleteOfflineEpisode = onDeleteDownloadedAudioStory,
                                sleepTimerRemainingMs = state.sleepTimerRemainingMs,
                                sleepTimerPresetMinutes = state.sleepTimerPresetMinutes,
                                sleepTimerEndOfEpisode = state.sleepTimerEndOfEpisode,
                                onSetSleepTimerMinutes = onSetSleepTimerMinutes,
                                onSetSleepTimerEndOfEpisode = onSetSleepTimerEndOfEpisode
                            )
                        } else {
                            storiesHubItems(
                                columns = columns,
                                adaptiveGridCols = adaptiveGridCols,
                                allStories = StoryCatalog.allStories,
                                selectedLanguage = selectedStoryLanguage,
                                onSelectLanguage = {
                                    selectedStoryLanguage = it
                                    selectedStoryAudience = StoryAudience.ALL
                                },
                                selectedAudience = selectedStoryAudience,
                                onSelectAudience = { selectedStoryAudience = it },
                                storyQuery = storyQuery,
                                onStoryQueryChange = { storyQuery = it },
                                favoritesOnly = storyFavoritesOnly,
                                onToggleFavoritesOnly = { storyFavoritesOnly = !storyFavoritesOnly },
                                favoriteStoryIds = state.preferences.favoriteStoryIds,
                                onToggleFavoriteStory = onToggleFavoriteStory,
                                onOpenStory = { story, autoAudio ->
                                    autoStartStoryAudio = autoAudio
                                    activeStory = story
                                },
                                liveYouTubeStoryItems = liveYouTubeStories,
                                onPlayYouTubeStory = { storyChannel ->
                                    val ytId = com.example.player.StreamUrlUtils.extractYouTubeVideoId(storyChannel.streamUrl)
                                    if (ytId != null) {
                                        onWatchChannel(storyChannel)
                                    } else {
                                        runCatching {
                                            val intent = android.content.Intent(
                                                android.content.Intent.ACTION_VIEW,
                                                android.net.Uri.parse(storyChannel.streamUrl)
                                            )
                                            context.startActivity(intent)
                                        }
                                    }
                                },
                                onStartNightWindDown = onStartNightWindDown
                            )
                        }
                    }

                    HomeSection.FRONT_PAGE -> Unit
                }
            }
        }
    }

    if (showGenrePickerSheet) {
        GenrePickerSheet(
            selectedGenres = state.preferredGenres,
            onToggleGenre = onTogglePreferredGenre,
            onClear = onClearPreferredGenres,
            onDismiss = { showGenrePickerSheet = false }
        )
    }

    if (showThemePickerSheet) {
        ThemePalettePickerSheet(
            selectedPalette = state.preferences.themePalette,
            onSelectPalette = onSetThemePalette,
            onDismiss = { showThemePickerSheet = false }
        )
    }

    previewItem?.let { item ->
        MediaDetailPreviewSheet(
            item = item,
            isRestricted = isChannelRestricted(item.channel),
            onWatchClick = { onWatchChannel(item.channel) },
            onToggleFavorite = { onToggleFavorite(item.channel) },
            onRateClick = { ratingStreamId = item.channel.id },
            onWatchlistClick = { watchlistStreamId = item.channel.id },
            onShareClick = {
                val shareText = LiveReminderScheduler.buildShareMessage(
                    channelName = item.channel.name,
                    channelId = item.channel.id,
                    streamUrl = item.channel.streamUrl
                )
                val sendIntent = Intent().apply {
                    action = Intent.ACTION_SEND
                    putExtra(Intent.EXTRA_TEXT, shareText)
                    type = "text/plain"
                }
                context.startActivity(Intent.createChooser(sendIntent, "Share ${item.channel.name}"))
            },
            onOpenSeriesEpisodes = {
                val group = state.seriesGroups.firstOrNull { it.seriesId == item.channel.seriesId }
                if (group != null) {
                    selectedSeries = group
                }
            },
            onOpenReviewsClick = onOpenReviewsHub,
            recapState = episodeRecapStates[item.channel.id] ?: EpisodeRecapUiState.Idle,
            onRequestRecap = {
                onRequestRecap(
                    item.channel.id,
                    item.channel.name,
                    item.channel.category,
                    item.channel.description,
                    0
                )
            },
            onDismiss = { previewChannelId = null }
        )
    }

    selectedSeries?.let { series ->
        val watchedCount = series.episodes.count { ep ->
            state.watchHistory.any { it.streamId == ep.channel.id && it.completed }
        }
        val pct = if (series.episodes.isNotEmpty()) ((watchedCount * 100f) / series.episodes.size).toInt() else 0
        SeriesDetailSheet(
            series = series,
            watchHistory = state.watchHistory,
            onEpisodeClick = { episodeItem ->
                onWatchChannel(episodeItem.channel)
            },
            recapState = episodeRecapStates[series.seriesId] ?: EpisodeRecapUiState.Idle,
            onRequestRecap = { progress ->
                val epSnippet = series.episodes.take(3).joinToString(" ") { "${it.channel.name}: ${it.channel.description}" }
                onRequestRecap(
                    series.seriesId,
                    series.title,
                    series.category,
                    "${series.description} $epSnippet",
                    progress.coerceAtLeast(pct)
                )
            },
            onDismiss = { selectedSeries = null }
        )
    }

    ratingStreamId?.let { streamId ->
        val channelTitle = state.allChannels.firstOrNull { it.channel.id == streamId }?.channel?.name
        val curatedTitle = state.curatedCatalog.findById(streamId)?.title
        RatingDialog(
            streamTitle = channelTitle ?: curatedTitle ?: "Movie",
            currentRating = state.userRatings[streamId] ?: 5,
            onRatingSubmit = { stars ->
                onSubmitRating(streamId, stars)
            },
            onDismiss = { ratingStreamId = null }
        )
    }

    watchlistStreamId?.let { streamId ->
        val channelTitle = state.allChannels.firstOrNull { it.channel.id == streamId }?.channel?.name
        val curatedTitle = state.curatedCatalog.findById(streamId)?.title
        WatchlistPickerSheet(
            streamId = streamId,
            streamTitle = channelTitle ?: curatedTitle ?: "Movie",
            watchlists = state.watchlists,
            onCreateWatchlist = { name ->
                onCreateWatchlist(name)
            },
            onToggleWatchlist = { wId ->
                onToggleWatchlist(wId, streamId)
            },
            onDismiss = { watchlistStreamId = null }
        )
    }

    explorerTitle?.let { sheetTitle ->
        MegaCatalogExplorerSheet(
            title = sheetTitle,
            items = explorerItems,
            initialEra = selectedEra,
            archiveGenreForLoadMore = explorerArchiveGenre,
            isChannelRestricted = isChannelRestricted,
            onItemClick = { ch ->
                if (ch.contentType == ContentSourceType.LIVE_TV || ch.contentType.isAudioOnly) {
                    onWatchChannel(ch)
                } else {
                    previewChannelId = ch.id
                }
            },
            onToggleFavorite = onToggleFavorite,
            onLoadMoreArchive = onLoadMoreArchive,
            onDismiss = { explorerTitle = null }
        )
    }

    activeStory?.let { story ->
        StoryReaderDialog(
            story = story,
            autoStartAudio = autoStartStoryAudio,
            isFavorite = story.id in state.preferences.favoriteStoryIds,
            onToggleFavorite = { onToggleFavoriteStory(story.id) },
            onDismiss = {
                activeStory = null
                autoStartStoryAudio = false
            }
        )
    }
}

@Composable
private fun SectionCountHeading(
    title: String,
    countText: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = countText,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SliderSectionHeader(
    title: String,
    actionLabel: String,
    onActionClick: () -> Unit,
    actionTag: String? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        TextButton(
            onClick = onActionClick,
            modifier = if (actionTag != null) Modifier.testTag(actionTag) else Modifier
        ) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
