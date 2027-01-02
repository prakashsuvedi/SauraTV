package com.example

import android.Manifest
import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuOpen
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.PictureInPictureModeChangedInfo
import androidx.core.util.Consumer
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.auth.AuthSession
import com.example.auth.AuthSessionManager
import com.example.auth.GoogleAuthHelper
import com.example.auth.configureAppCheck
import com.example.data.remote.FirestoreStreamRepository
import com.example.monetization.PlayReviewHelper
import com.example.monetization.StreamMonetizationClassifier
import com.example.notifications.LiveReminderScheduler
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.ParentalPinDialog
import com.example.ui.components.VodPreRollGateDialog
import com.example.ui.components.VyoraLauncherSplash
import com.example.ui.navigation.FavoritesRoute
import com.example.ui.navigation.GuideRoute
import com.example.ui.navigation.HomeRoute
import com.example.ui.navigation.PlayerRoute
import com.example.ui.navigation.ReviewsRoute
import com.example.ui.navigation.SearchRoute
import com.example.ui.navigation.SettingsRoute
import com.example.ui.navigation.ShortsRoute
import com.example.ui.navigation.SportsNewsRoute
import com.example.ui.navigation.StudyGroupsRoute
import com.example.ui.navigation.StudioRoute
import com.example.ui.screens.AdminStudioScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.EpgGuideScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.ReviewsHubScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShortsScreen
import com.example.ui.screens.SportsNewsScreen
import com.example.ui.screens.StudyGroupsScreen
import com.example.ui.theme.VyoraTvTheme
import com.example.ui.viewmodel.OttViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private data class TopLevelNavItem<T : Any>(
    val route: T,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

class MainActivity : ComponentActivity() {

    private var isInPipMode by mutableStateOf(false)
    private var pendingDeepLinkChannelId by mutableStateOf<String?>(null)

    private val pipModeListener = Consumer<PictureInPictureModeChangedInfo> { info ->
        isInPipMode = info.isInPictureInPictureMode
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        addOnPictureInPictureModeChangedListener(pipModeListener)

        AuthSessionManager.init(this)
        pendingDeepLinkChannelId = LiveReminderScheduler.parseDeepLinkChannelId(intent)

        setContent {
            val context = LocalContext.current
            var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
            val demoAdminActive by AuthSessionManager.demoAdminActive.collectAsStateWithLifecycle()
            val guestBrowseActive by AuthSessionManager.guestBrowseActive.collectAsStateWithLifecycle()
            var showLauncherSplash by rememberSaveable { mutableStateOf(true) }

            DisposableEffect(Unit) {
                val auth = Firebase.auth
                val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                    currentUser = firebaseAuth.currentUser
                }
                auth.addAuthStateListener(listener)
                onDispose { auth.removeAuthStateListener(listener) }
            }

            val activeSession: AuthSession? = when {
                currentUser != null -> AuthSession.GoogleUser(
                    uid = currentUser!!.uid,
                    email = currentUser!!.email.orEmpty(),
                    isEmailVerified = currentUser!!.isEmailVerified
                )
                demoAdminActive -> AuthSession.DemoAdmin()
                guestBrowseActive -> AuthSession.GuestViewer()
                else -> null
            }

            Box(modifier = Modifier.fillMaxSize()) {
                if (activeSession == null) {
                    VyoraTvTheme(themePalette = com.example.data.model.ThemePalette.CINEMATIC_DARK) {
                        AuthScreen(
                            onSignedIn = {
                                currentUser = Firebase.auth.currentUser
                            }
                        )
                    }
                } else {
                    key(activeSession.uid) {
                        val databaseId = remember(context) {
                            context.getString(R.string.firestore_database_id)
                        }
                        val firestoreRepo = remember(databaseId, activeSession.uid) {
                            FirestoreStreamRepository(FirebaseFirestore.getInstance(databaseId))
                        }
                        val viewModel: OttViewModel = viewModel(
                            key = activeSession.uid,
                            factory = OttViewModel.factory(
                                application = context.applicationContext as Application,
                                firestoreRepository = firestoreRepo,
                                currentUserId = activeSession.uid,
                                currentUserEmail = activeSession.email,
                                isEmailVerified = activeSession.isEmailVerified,
                                isDemoMode = activeSession.isDemoMode,
                                isGuestMode = activeSession.isGuest
                            )
                        )
                        val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                        val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()

                        VyoraTvTheme(
                            themePalette = uiState.preferences.themePalette,
                            themeMode = uiState.preferences.themeMode
                        ) {
                            if (uiState.isLoaded && !uiState.preferences.hasCompletedOnboarding) {
                                OnboardingScreen(
                                    selectedGenres = uiState.preferences.preferredGenres,
                                    onToggleGenre = { viewModel.togglePreferredGenre(it) },
                                    onFinishOnboarding = { viewModel.completeOnboarding() }
                                )
                            } else {
                                VyoraAppShell(
                                    viewModel = viewModel,
                                    isInPipMode = isInPipMode,
                                    uiState = uiState,
                                    playbackState = playbackState,
                                    pendingDeepLinkChannelId = pendingDeepLinkChannelId,
                                    onConsumeDeepLink = { pendingDeepLinkChannelId = null }
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = showLauncherSplash,
                    exit = fadeOut(animationSpec = tween(durationMillis = 400)) +
                        scaleOut(targetScale = 1.05f, animationSpec = tween(durationMillis = 400))
                ) {
                    VyoraLauncherSplash(
                        onFinished = { showLauncherSplash = false }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        LiveReminderScheduler.parseDeepLinkChannelId(intent)?.let { id ->
            pendingDeepLinkChannelId = id
        }
    }

    override fun onDestroy() {
        removeOnPictureInPictureModeChangedListener(pipModeListener)
        super.onDestroy()
    }
}

private tailrec fun Context.findActivityOrNull(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivityOrNull()
    else -> null
}

@Composable
private fun VyoraAppShell(
    viewModel: OttViewModel,
    isInPipMode: Boolean,
    uiState: com.example.ui.viewmodel.OttMainUiState,
    playbackState: com.example.player.PlaybackUiState,
    pendingDeepLinkChannelId: String? = null,
    onConsumeDeepLink: () -> Unit = {}
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivityOrNull() }
    val scope = rememberCoroutineScope()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val isPlayerRoute = currentDestination?.hasRoute<PlayerRoute>() == true
    val isShortsRoute = currentDestination?.hasRoute<ShortsRoute>() == true
    LaunchedEffect(isShortsRoute) {
        if (isShortsRoute) {
            viewModel.pausePlayback()
        }
    }
    val nativeAds by viewModel.nativeAds.collectAsStateWithLifecycle()
    val offlineAudioStates by viewModel.offlineAudioStates.collectAsStateWithLifecycle()
    val pendingVodPreRoll by viewModel.pendingVodPreRoll.collectAsStateWithLifecycle()
    val pendingInAppReview by viewModel.pendingInAppReview.collectAsStateWithLifecycle()
    val sportsNewsState by viewModel.sportsNewsState.collectAsStateWithLifecycle()
    val aiMoodState by viewModel.aiMoodState.collectAsStateWithLifecycle()
    val episodeRecapStates by viewModel.episodeRecapStates.collectAsStateWithLifecycle()
    val newsDigestState by viewModel.newsDigestState.collectAsStateWithLifecycle()
    var pendingReminderChannelId by remember { mutableStateOf<String?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        val chId = pendingReminderChannelId
        pendingReminderChannelId = null
        if (!chId.isNullOrBlank()) {
            viewModel.toggleLiveReminder(chId)
        }
    }

    val handleReminderToggle: (String) -> Unit = { channelId ->
        val enabling = channelId !in uiState.preferences.reminderChannelIds
        if (enabling && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                viewModel.toggleLiveReminder(channelId)
            } else {
                pendingReminderChannelId = channelId
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            viewModel.toggleLiveReminder(channelId)
        }
    }

    val handleGoogleSignInUpgrade: () -> Unit = {
        scope.launch {
            GoogleAuthHelper.signInWithGoogle(context)
        }
    }

    LaunchedEffect(activity) {
        if (activity != null && !uiState.isDemoMode) {
            viewModel.initializeAdsAndConsent(activity)
        }
    }

    LaunchedEffect(pendingInAppReview, isPlayerRoute, activity) {
        if (pendingInAppReview && !isPlayerRoute && activity != null) {
            PlayReviewHelper.maybeRequestInAppReview(
                activity = activity,
                completedPlaybackCount = uiState.preferences.completedPlaybackCount,
                hasRequestedInAppReview = uiState.preferences.hasRequestedInAppReview,
                onReviewLaunched = { viewModel.markInAppReviewRequested() }
            )
        }
    }

    val navItems = remember {
        listOf(
            TopLevelNavItem(HomeRoute, "Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
            TopLevelNavItem(ShortsRoute, "Reels", Icons.Filled.PlayCircle, Icons.Outlined.PlayCircle, "nav_shorts"),
            TopLevelNavItem(GuideRoute, "Guide", Icons.Filled.VideoLibrary, Icons.Outlined.VideoLibrary, "nav_guide"),
            TopLevelNavItem(SearchRoute, "Explore", Icons.Filled.Explore, Icons.Outlined.Explore, "nav_search"),
            TopLevelNavItem(FavoritesRoute, "Watchlist", Icons.Filled.Bookmarks, Icons.Outlined.Bookmarks, "nav_watchlist")
        )
    }

    val navigateToTopLevel: (Any) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val openChannelPlayer: (String) -> Unit = { id ->
        navController.navigate(PlayerRoute(channelId = id)) {
            launchSingleTop = true
        }
    }

    LaunchedEffect(pendingDeepLinkChannelId, uiState.isLoaded, uiState.allChannels.size) {
        val targetId = pendingDeepLinkChannelId
        if (!targetId.isNullOrBlank() && uiState.isLoaded) {
            val match = uiState.allChannels.firstOrNull { it.channel.id == targetId }?.channel
            onConsumeDeepLink()
            if (match != null) {
                viewModel.requestPlayChannel(match, openChannelPlayer)
            } else {
                viewModel.startChannelPlaybackById(targetId)
                openChannelPlayer(targetId)
            }
        }
    }

    val isKidsCornerLocked = uiState.preferences.kidsCornerLocked

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp && !isPlayerRoute && !isInPipMode && !isKidsCornerLocked
        var isRailCollapsed by rememberSaveable { mutableStateOf(false) }

        Scaffold(
            contentWindowInsets = if (isPlayerRoute || isShortsRoute || isInPipMode || isKidsCornerLocked) WindowInsets(0) else WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail && !isPlayerRoute && !isInPipMode && !isKidsCornerLocked) {
                    Column {
                        if (playbackState.activeChannel != null && !isShortsRoute) {
                            MiniPlayerBar(
                                playbackState = playbackState,
                                onOpenPlayer = openChannelPlayer,
                                onTogglePlayPause = { viewModel.togglePlayPause() },
                                onStopPlayback = { viewModel.stopPlayback() }
                            )
                        }
                        HorizontalDivider(
                            thickness = 0.75.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                        )
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            tonalElevation = 4.dp
                        ) {
                            navItems.forEach { item ->
                                val selected = currentDestination?.hasRoute(item.route::class) == true
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTopLevel(item.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = item.label,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                    ),
                                    modifier = Modifier.testTag(item.tag)
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    Surface(
                        shadowElevation = 8.dp,
                        tonalElevation = 2.dp,
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Row(modifier = Modifier.fillMaxHeight()) {
                            NavigationRail(
                                modifier = Modifier.fillMaxHeight(),
                                containerColor = MaterialTheme.colorScheme.surface,
                                header = {
                                    IconButton(
                                        onClick = { isRailCollapsed = !isRailCollapsed },
                                        modifier = Modifier.testTag("navigation_rail_collapse_toggle")
                                    ) {
                                        Icon(
                                            imageVector = if (isRailCollapsed) {
                                                Icons.Default.Menu
                                            } else {
                                                Icons.AutoMirrored.Filled.MenuOpen
                                            },
                                            contentDescription = if (isRailCollapsed) "Expand sidebar" else "Collapse sidebar",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            ) {
                                navItems.forEach { item ->
                                    val selected = currentDestination?.hasRoute(item.route::class) == true
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navigateToTopLevel(item.route) },
                                        alwaysShowLabel = !isRailCollapsed,
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = item.label
                                            )
                                        },
                                        label = if (isRailCollapsed) {
                                            null
                                        } else {
                                            { Text(item.label, maxLines = 1) }
                                        },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                                        ),
                                        modifier = Modifier.testTag(item.tag)
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .fillMaxHeight()
                                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.72f))
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = HomeRoute,
                        enterTransition = { fadeIn(animationSpec = tween(130)) },
                        exitTransition = { fadeOut(animationSpec = tween(90)) },
                        popEnterTransition = { fadeIn(animationSpec = tween(130)) },
                        popExitTransition = { fadeOut(animationSpec = tween(90)) }
                    ) {
                        composable<HomeRoute> {
                            HomeScreen(
                                state = uiState,
                                isChannelRestricted = { viewModel.isChannelRestricted(it) },
                                onWatchChannel = { channel ->
                                    viewModel.requestPlayChannel(channel, openChannelPlayer)
                                },
                                onToggleFavorite = { viewModel.toggleFavorite(it) },
                                onSelectHomeSection = { viewModel.selectHomeSection(it) },
                                onSelectCuratedGenre = { viewModel.selectCuratedGenre(it) },
                                onSelectCuratedLanguage = { viewModel.selectCuratedLanguage(it) },
                                onToggleCuratedSimilar = { viewModel.toggleCuratedIncludeSimilar() },
                                onSelectCountry = { viewModel.selectCountry(it) },
                                onSelectCategory = { viewModel.selectCategory(it) },
                                onSelectVodGenre = { viewModel.selectVodGenre(it) },
                                onSelectYoutubeGenre = { viewModel.selectYoutubeGenre(it) },
                                onSelectVodSort = { viewModel.selectVodSort(it) },
                                onToggleHdOnlyVod = { viewModel.setHdOnlyVodFilter(it) },
                                onTogglePreferredGenre = { viewModel.togglePreferredGenre(it) },
                                onClearPreferredGenres = { viewModel.setPreferredGenres(emptyList()) },
                                onSyncCountry = { viewModel.syncCountry(it) },
                                onVerifyAll = { viewModel.verifyAllChannels() },
                                onDismissSyncMsg = { viewModel.dismissSyncMessage() },
                                onOpenFavorites = {
                                    navController.navigate(FavoritesRoute) { launchSingleTop = true }
                                },
                                onOpenSettings = {
                                    navController.navigate(SettingsRoute) { launchSingleTop = true }
                                },
                                onOpenShortsFeed = { navigateToTopLevel(ShortsRoute) },
                                onOpenVerifyAndAdd = { navigateToTopLevel(StudioRoute) },
                                onOpenSearch = { navigateToTopLevel(SearchRoute) },
                                onOpenMovieSearch = {
                                    viewModel.selectSearchScope(com.example.ui.viewmodel.SearchScopeTab.MOVIES)
                                    navigateToTopLevel(SearchRoute)
                                },
                                onLoadSportsM3uFeeds = { viewModel.loadLiveSportsM3uFeeds() },
                                onPlayDiscoveredStream = { ch ->
                                    viewModel.playDiscoveredM3uStream(ch, openChannelPlayer)
                                },
                                onResumeChannel = { channel, posMs ->
                                    viewModel.requestPlayChannel(channel, openChannelPlayer, resumePositionMs = posMs)
                                },
                                onPlayAudioStoryWithQueue = { episode, remaining, resumeMs ->
                                    viewModel.playAudioStoryWithQueue(episode, remaining, resumeMs, openChannelPlayer)
                                },
                                activeStreamId = playbackState.activeChannel?.id,
                                activeStreamTitle = playbackState.activeChannel?.name,
                                isAudioPlaying = playbackState.isPlaying,
                                onTogglePlayPause = { viewModel.togglePlayPause() },
                                onRemoveContinueWatching = { viewModel.removeWatchHistoryItem(it) },
                                onSubmitRating = { streamId, stars -> viewModel.submitUserRating(streamId, stars) },
                                onCreateWatchlist = { name -> viewModel.createWatchlist(name) },
                                onToggleWatchlist = { wId, sId -> viewModel.toggleStreamInWatchlist(wId, sId) },
                                onSetThemePalette = { viewModel.setThemePalette(it) },
                                nativeAds = nativeAds,
                                onToggleLiveReminder = handleReminderToggle,
                                onOpenGuide = { navigateToTopLevel(GuideRoute) },
                                onSignInWithGoogle = handleGoogleSignInUpgrade,
                                onSelectDecadeEra = { viewModel.selectDecadeEra(it) },
                                onRefreshMegaCatalog = { viewModel.refreshMegaCatalog() },
                                onSearchRadioStations = { query, country, tag ->
                                    viewModel.searchLiveRadioStations(query, country, tag)
                                },
                                onSearchPodcasts = { term, country ->
                                    viewModel.searchPodcasts(term, country)
                                },
                                onSelectPodcastShow = { viewModel.selectPodcastShow(it) },
                                onClearSelectedPodcastShow = { viewModel.clearSelectedPodcastShow() },
                                onLoadMoreArchive = { genre, page ->
                                    viewModel.loadMoreArchiveMoviesForGenre(genre, page)
                                },
                                onSelectLiveTvSourceFilter = { viewModel.selectLiveTvSourceFilter(it) },
                                onUpdateLiveTvSearchQuery = { viewModel.updateLiveTvSearchQuery(it) },
                                onLoadFullLiveTvFastDirectory = { viewModel.loadFullLiveTvFastDirectory() },
                                onToggleVodEraFilter = { viewModel.toggleVodEraFilter(it) },
                                onSelectCinemaIndustry = { viewModel.selectCinemaIndustry(it) },
                                onSelectCinemaMood = { viewModel.selectCinemaMood(it) },
                                onResetVodBrowserFilters = { viewModel.resetVodBrowserFilters() },
                                onToggleFavoriteStory = { viewModel.toggleFavoriteStory(it) },
                                onStartNightWindDown = { minutes ->
                                    viewModel.setSleepTimerMinutes(minutes)
                                    android.widget.Toast.makeText(
                                        context,
                                        "Night Wind-Down timer set for $minutes min",
                                        android.widget.Toast.LENGTH_SHORT
                                    ).show()
                                },
                                onEnterKidsCorner = { viewModel.enterKidsCorner() },
                                onInstantPlay = { viewModel.triggerOneTapInstantPlay(openChannelPlayer) },
                                onOpenReviewsHub = {
                                    navController.navigate(ReviewsRoute) { launchSingleTop = true }
                                },
                                onOpenStudyGroups = {
                                    navController.navigate(StudyGroupsRoute) { launchSingleTop = true }
                                },
                                onSelectStudyGroup = { viewModel.selectStudyGroup(it) },
                                onVoteHelpfulReview = { sId, ownerUid ->
                                    viewModel.voteHelpfulReview(sId, ownerUid)
                                },
                                onToggleEpisodeComplete = { ch, completed ->
                                    viewModel.toggleEpisodeComplete(ch, completed)
                                },
                                offlineAudioStates = offlineAudioStates,
                                onDownloadAudioStory = { show, ep ->
                                    viewModel.downloadAudioStory(show, ep)
                                },
                                onDeleteDownloadedAudioStory = { epId ->
                                    viewModel.deleteDownloadedAudioStory(epId)
                                },
                                onSetSleepTimerMinutes = { mins ->
                                    viewModel.setSleepTimerMinutes(mins)
                                },
                                onSetSleepTimerEndOfEpisode = { enabled ->
                                    viewModel.setSleepTimerEndOfEpisode(enabled)
                                },
                                onOpenSportsAndNews = {
                                    navController.navigate(SportsNewsRoute) { launchSingleTop = true }
                                },
                                aiMoodState = aiMoodState,
                                onGenerateMoodPlaylist = { viewModel.generateMoodPlaylist(it) },
                                onClearMoodPlaylist = { viewModel.clearMoodPlaylist() },
                                episodeRecapStates = episodeRecapStates,
                                onRequestRecap = { id, title, cat, desc, pct ->
                                    viewModel.generateSpoilerSafeRecap(id, title, cat, desc, pct)
                                }
                            )
                        }
                        composable<SportsNewsRoute> {
                            SportsNewsScreen(
                                sportsNewsState = sportsNewsState,
                                newsDigestState = newsDigestState,
                                onRefresh = { force -> viewModel.refreshSportsAndNews(force) },
                                onWatchTargetChannel = { query, region, isNews ->
                                    val match = viewModel.resolveChannelForSportsOrNews(query, region, isNews)
                                    if (match != null) {
                                        viewModel.requestPlayChannel(match, openChannelPlayer)
                                    } else {
                                        android.widget.Toast.makeText(
                                            context,
                                            "No matching live channel found right now",
                                            android.widget.Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                onGenerateNewsDigest = { viewModel.summarizeBreakingNewsHeadlines() },
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable<ShortsRoute> {
                            ShortsScreen(
                                state = uiState,
                                isChannelRestricted = { viewModel.isChannelRestricted(it) },
                                onWatchChannel = { channel ->
                                    viewModel.requestPlayChannel(channel, openChannelPlayer)
                                },
                                onToggleFavorite = { viewModel.toggleFavorite(it) },
                                onOpenStudio = { navigateToTopLevel(StudioRoute) }
                            )
                        }
                        composable<GuideRoute> {
                            EpgGuideScreen(
                                state = uiState,
                                isChannelRestricted = { viewModel.isChannelRestricted(it) },
                                onWatchChannel = { channel ->
                                    viewModel.requestPlayChannel(channel, openChannelPlayer)
                                },
                                onSelectCountry = { viewModel.selectCountry(it) },
                                onRefreshXmltv = { viewModel.refreshXmltvGuide(force = true) }
                            )
                        }
                        composable<SearchRoute> {
                            SearchScreen(
                                state = uiState,
                                isChannelRestricted = { viewModel.isChannelRestricted(it) },
                                onQueryChange = { viewModel.updateSearchQuery(it) },
                                onSelectSearchTab = { viewModel.selectSearchScope(it) },
                                onWatchChannel = { channel ->
                                    viewModel.requestPlayChannel(channel, openChannelPlayer)
                                },
                                onToggleFavorite = { viewModel.toggleFavorite(it) },
                                onLoadCoreIndex = { viewModel.loadCoreM3uIndex() },
                                onLoadBuiltInSource = { viewModel.loadBuiltInM3uSource(it) },
                                onSelectSourceFilter = { viewModel.selectM3uSourceFilter(it) },
                                onImportCustomUrl = { url, playIfSingle ->
                                    viewModel.importCustomM3uOrStreamUrl(url, playIfSingle, openChannelPlayer)
                                },
                                onVerifyDiscovered = { viewModel.verifyDiscoveredM3uStream(it) },
                                onVerifyBatch = { viewModel.verifyDiscoveredBatch() },
                                onToggleVerifiedOnly = { viewModel.toggleDiscoveryVerifiedOnly() },
                                onPlayDiscovered = { channel ->
                                    viewModel.playDiscoveredM3uStream(channel, openChannelPlayer)
                                },
                                onSaveDiscoveredToCloud = { viewModel.saveDiscoveredStreamToCloud(it) },
                                onDismissDiscoveryMessages = { viewModel.dismissDiscoveryMessages() },
                                onAskAiFinder = { viewModel.askAiCatalogFinder(it) },
                                onClearAiFinder = { viewModel.clearAiCatalogFinder() },
                                onCreateWatchlist = { viewModel.createWatchlist(it) },
                                onToggleWatchlist = { wId, sId -> viewModel.toggleStreamInWatchlist(wId, sId) },
                                onSubmitRating = { streamId, stars -> viewModel.submitUserRating(streamId, stars) },
                                nativeAds = nativeAds
                            )
                        }
                        composable<StudioRoute> {
                            AdminStudioScreen(
                                state = uiState,
                                onWatchChannel = { channel ->
                                    viewModel.requestPlayChannel(channel, openChannelPlayer)
                                },
                                onVerifyCandidateUrl = { url, type ->
                                    viewModel.verifyCandidateStreamUrl(url, type)
                                },
                                onClearCandidateVerification = { viewModel.clearCandidateVerification() },
                                onPreviewVerifiedCandidate = { title, url, type ->
                                    viewModel.previewVerifiedCandidate(title, url, type, openChannelPlayer)
                                },
                                onSaveStream = { viewModel.saveStudioStream(it) },
                                onTogglePublished = { viewModel.toggleStudioPublished(it) },
                                onToggleFeatured = { viewModel.toggleStudioFeatured(it) },
                                onDeleteStream = { viewModel.deleteStudioStream(it) },
                                onReverifyStream = { viewModel.reverifyStudioStream(it) },
                                onVerifyAllStreams = { viewModel.verifyAllChannels() },
                                onSyncArchiveGenre = { viewModel.syncArchiveVodGenre(it) },
                                onDismissArchiveStatus = { viewModel.dismissArchiveStatus() },
                                onGrantAdminAccess = { uid, email, name ->
                                    viewModel.grantAdminAccess(uid, email, name)
                                },
                                onDismissMessages = { viewModel.dismissAdminMessages() },
                                onSignInWithGoogle = handleGoogleSignInUpgrade,
                                onCrawlIndiaAndNepal = { viewModel.crawlIndiaAndNepalLive() },
                                onCrawlYouTubeMoviesAndStories = { viewModel.crawlYouTubeMoviesAndStories() },
                                onBatchImportWorldPack = { viewModel.batchImportWorldPack(it) },
                                onQuarantineBrokenStream = { viewModel.quarantineBrokenStream(it) },
                                onQuarantineAllBroken = { viewModel.quarantineAllBrokenStreams() },
                                onPinEditorialSlot = { id, slot, pct -> viewModel.pinEditorialSlot(id, slot, pct) }
                            )
                        }
                        composable<ReviewsRoute> {
                            ReviewsHubScreen(
                                state = uiState,
                                onWatchChannel = { channel ->
                                    viewModel.requestPlayChannel(channel, openChannelPlayer)
                                },
                                onSubmitReview = { sId, sTitle, poster, stars, head, body, spoiler, verdict ->
                                    viewModel.submitCommunityReview(sId, sTitle, poster, stars, head, body, spoiler, verdict)
                                },
                                onVoteHelpful = { sId, ownerUid ->
                                    viewModel.voteHelpfulReview(sId, ownerUid)
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable<StudyGroupsRoute> {
                            StudyGroupsScreen(
                                state = uiState,
                                onSelectStudyGroup = { viewModel.selectStudyGroup(it) },
                                onCreateStudyGroup = { title, subj, desc, sId, sTitle, focusMin, breakMin ->
                                    viewModel.createStudyGroup(title, subj, desc, sId, sTitle, focusMin, breakMin)
                                },
                                onJoinOrUpdateGoal = { group, goal, done ->
                                    viewModel.joinOrUpdateStudyGoal(group, goal, done)
                                },
                                onTogglePomodoroPhase = { viewModel.toggleStudyPomodoroPhase(it) },
                                onPostStudyNote = { group, ts, text ->
                                    viewModel.postStudyNote(group, ts, text)
                                },
                                onPlayCourse = { channel ->
                                    viewModel.requestPlayChannel(channel, openChannelPlayer)
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable<FavoritesRoute> {
                            FavoritesScreen(
                                state = uiState,
                                isChannelRestricted = { viewModel.isChannelRestricted(it) },
                                onWatchChannel = { channel ->
                                    viewModel.requestPlayChannel(channel, openChannelPlayer)
                                },
                                onToggleFavorite = { viewModel.toggleFavorite(it) },
                                onResumeChannel = { channel, posMs ->
                                    viewModel.requestPlayChannel(channel, openChannelPlayer, resumePositionMs = posMs)
                                },
                                onRemoveHistoryItem = { viewModel.removeWatchHistoryItem(it) },
                                onClearAllHistory = { viewModel.clearAllWatchHistory() },
                                onCreateWatchlist = { viewModel.createWatchlist(it) },
                                onToggleWatchlist = { wId, sId -> viewModel.toggleStreamInWatchlist(wId, sId) },
                                onDeleteWatchlist = { viewModel.deleteWatchlist(it) },
                                onExploreChannels = { navigateToTopLevel(HomeRoute) },
                                onExploreMovies = {
                                    viewModel.selectSearchScope(com.example.ui.viewmodel.SearchScopeTab.MOVIES)
                                    navigateToTopLevel(SearchRoute)
                                },
                                onSignInWithGoogle = handleGoogleSignInUpgrade
                            )
                        }
                        composable<SettingsRoute> {
                            SettingsScreen(
                                state = uiState,
                                onSetThemeMode = { viewModel.setThemeMode(it) },
                                onSetThemePalette = { viewModel.setThemePalette(it) },
                                onToggleParentalLock = { viewModel.requestEnableOrDisableParentalLock(it) },
                                onChangeMaxRating = { viewModel.requestChangeMaxRating(it) },
                                onSetupNewPin = { viewModel.requestSetupNewPin() },
                                onToggleChannelParentalLock = { viewModel.requestToggleChannelParentalLock(it) },
                                onSetPreferredAudioLang = { viewModel.setPreferredAudioLanguage(it) },
                                onSetLowLatencyMode = { viewModel.setLowLatencyMode(it) },
                                onSetVerifiedOnly = { viewModel.setVerifiedOnlyFilter(it) },
                                onTogglePreferredGenre = { viewModel.togglePreferredGenre(it) },
                                onSetHdOnlyVodFilter = { viewModel.setHdOnlyVodFilter(it) },
                                onSetDataSaverEnabled = { viewModel.setDataSaverEnabled(it) },
                                onClearCache = { viewModel.clearMediaCache() },
                                onVerifyAllStreams = { viewModel.verifyAllChannels() },
                                onReplayOnboarding = { viewModel.replayOnboarding() },
                                onOpenStudio = { navigateToTopLevel(StudioRoute) },
                                onUnlockAdFreePass = {
                                    activity?.let { viewModel.unlockAdFreePassFromSettings(it) }
                                },
                                onManagePrivacyConsent = {
                                    activity?.let { viewModel.showPrivacyConsentForm(it) }
                                },
                                onSignInWithGoogle = handleGoogleSignInUpgrade,
                                onSignOut = {
                                    viewModel.stopPlayback()
                                    viewModel.clearLocalSessionLibraryOnSignOut()
                                    scope.launch {
                                        GoogleAuthHelper.signOut(context)
                                    }
                                },
                                onDeleteAccount = { onResult ->
                                    viewModel.deleteAccountAndCloudData(context, onResult)
                                },
                                onEnterKidsCorner = { viewModel.enterKidsCorner() }
                            )
                        }
                        composable<PlayerRoute> { entry ->
                            val args = entry.toRoute<PlayerRoute>()
                            PlayerScreen(
                                channelId = args.channelId,
                                uiState = uiState,
                                playbackState = playbackState,
                                isInPipMode = isInPipMode,
                                isChannelRestricted = { viewModel.isChannelRestricted(it) },
                                onEnsurePlaying = { id -> viewModel.startChannelPlaybackById(id) },
                                onWatchChannel = { channel ->
                                    viewModel.requestPlayChannel(channel, openChannelPlayer)
                                },
                                onToggleFavorite = { viewModel.toggleFavorite(it) },
                                onTogglePlayPause = { viewModel.togglePlayPause() },
                                onSeekToLiveEdge = { viewModel.seekToLiveEdge() },
                                onSelectAudioTrack = { viewModel.selectAudioTrack(it) },
                                onSelectSubtitleTrack = { viewModel.selectSubtitleTrack(it) },
                                onDisableSubtitles = { viewModel.disableSubtitles() },
                                onSetPreferredLanguage = { viewModel.setPreferredAudioLanguage(it) },
                                onSelectVideoQuality = { viewModel.selectVideoQuality(it) },
                                onSavePlaybackProgress = { channel, posMs, durMs ->
                                    viewModel.savePlaybackProgress(channel, posMs, durMs)
                                },
                                onSetPlaybackSpeed = { viewModel.setPlaybackSpeed(it) },
                                onSetAudioOnlyMode = { viewModel.setAudioOnlyMode(it) },
                                onSetSleepTimerMinutes = { viewModel.setSleepTimerMinutes(it) },
                                onSetSleepTimerEndOfEpisode = { viewModel.setSleepTimerEndOfEpisode(it) },
                                onDismissSleepTimerNotice = { viewModel.dismissSleepTimerPausedNotice() },
                                onSubmitRating = { streamId, stars -> viewModel.submitUserRating(streamId, stars) },
                                onCreateWatchlist = { viewModel.createWatchlist(it) },
                                onToggleWatchlist = { wId, sId -> viewModel.toggleStreamInWatchlist(wId, sId) },
                                onFindNextEpisode = { id -> viewModel.nextEpisodeFor(id) },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                    if (isKidsCornerLocked && !isPlayerRoute) {
                        com.example.ui.screens.KidsCornerScreen(
                            state = uiState,
                            onWatchSafeChannel = { channel ->
                                viewModel.requestPlayChannel(channel, openChannelPlayer)
                            },
                            onToggleFavoriteStory = { viewModel.toggleFavoriteStory(it) },
                            onStartNightWindDown = { minutes ->
                                viewModel.setSleepTimerMinutes(minutes)
                                android.widget.Toast.makeText(
                                    context,
                                    "Bedtime sleep timer set for $minutes min",
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            },
                            onRequestExitKidsCorner = { viewModel.requestExitKidsCorner() },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }

    uiState.filters.pinPrompt?.let { prompt ->
        ParentalPinDialog(
            prompt = prompt,
            errorMessage = uiState.filters.pinErrorMessage,
            onSubmitPin = { pin ->
                viewModel.submitPin(pin, onUnlockedChannel = openChannelPlayer)
            },
            onDismiss = { viewModel.dismissPinPrompt() }
        )
    }

    if (!isKidsCornerLocked) pendingVodPreRoll?.let { request ->
        VodPreRollGateDialog(
            request = request,
            isInterstitialReady = uiState.monetization.isInterstitialReady,
            isRewardedReady = uiState.monetization.isRewardedReady,
            onUnlockAdFree = {
                if (activity != null) {
                    viewModel.unlockAdFreePassFromPreRoll(activity)
                } else {
                    viewModel.skipVodPreRollDirectly()
                }
            },
            onProceedPreRoll = {
                if (activity != null) {
                    viewModel.proceedWithVodPreRoll(activity)
                } else {
                    viewModel.skipVodPreRollDirectly()
                }
            },
            onSkipDirectly = { viewModel.skipVodPreRollDirectly() },
            onDismiss = { viewModel.dismissPendingVodPreRoll() }
        )
    }
}
