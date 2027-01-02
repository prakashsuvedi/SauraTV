package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.view.WindowManager
import androidx.annotation.OptIn
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SignalWifiOff
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.SportsCricket
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.ui.window.Dialog
import androidx.media3.cast.MediaRouteButton
import androidx.media3.common.util.UnstableApi
import coil.ImageLoader
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.model.ChannelEntity
import com.example.data.model.ChannelWithPrograms
import com.example.data.model.ContentSourceType
import com.example.data.model.CountryInfo
import com.example.data.model.CuratedMovieEntry
import com.example.data.model.GenreCatalog
import com.example.data.model.SeriesGroup
import com.example.data.model.ThemePalette
import com.example.data.model.VerificationStatus
import com.example.data.model.WatchHistoryEntity
import com.example.data.model.WatchlistEntity
import com.example.player.PlaybackUiState
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SauraCobaltBlue
import com.example.ui.theme.SauraIceBlue
import com.example.ui.theme.SauraPitchBlack
import com.example.ui.theme.SauraSkyCyan
import com.example.ui.theme.VerifiedEmerald
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.previewSwatches
import com.example.ui.viewmodel.HomeSection
import com.example.ui.viewmodel.PinPromptRequest
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import kotlinx.coroutines.delay

private tailrec fun Context.findComponentActivityOrNull(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findComponentActivityOrNull()
    else -> null
}

@Composable
fun KeepScreenAwake(enabled: Boolean) {
    val context = LocalContext.current
    val view = LocalView.current
    val activity = remember(context) { context.findComponentActivityOrNull() }

    DisposableEffect(view, activity, enabled) {
        view.keepScreenOn = enabled
        if (enabled) {
            activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            view.keepScreenOn = false
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }
}

@Composable
fun rememberVyoraImageLoader(): ImageLoader {
    val context = LocalContext.current
    return remember(context) {
        ImageLoader.Builder(context)
            .crossfade(true)
            .build()
    }
}

fun genreBackdropRes(
    category: String,
    genresCsv: String = "",
    language: String = "",
    sourceType: ContentSourceType = ContentSourceType.VOD,
    title: String = ""
): Int {
    val combined = "$category $genresCsv $language $title".lowercase()
    return when {
        combined.contains("sport") || combined.contains("cricket") || combined.contains("icc") ||
            combined.contains("fifa") || combined.contains("football") || combined.contains("olympic") ||
            combined.contains("red bull") || combined.contains("fuel") || combined.contains("freesports") ->
            R.drawable.img_banner_live_sports
        combined.contains("aspirants") || combined.contains("kota") || combined.contains("anand") ||
            combined.contains("nadiya") ->
            R.drawable.img_poster_hindi_drama
        combined.contains("malgudi") || combined.contains("devotional") || combined.contains("hindi") ->
            R.drawable.img_hero_hindi_saga
        combined.contains("chaplin") || combined.contains("general") || combined.contains("girl friday") ||
            combined.contains("chalti") || combined.contains("jungle") || combined.contains("comedy") ->
            R.drawable.img_poster_classic_comedy
        combined.contains("mystery") || combined.contains("thriller") || combined.contains("crime") ||
            combined.contains("horror") || combined.contains("sherlock") || combined.contains("noir") ||
            combined.contains("byomkesh") || combined.contains("nosferatu") || combined.contains("stranger") ||
            combined.contains("scarlet") || combined.contains("suddenly") || combined.contains("haunted") ->
            R.drawable.img_poster_mystery_noir
        combined.contains("documentary") || combined.contains("science") || combined.contains("sci-fi") ||
            combined.contains("nasa") || combined.contains("cosmos") || combined.contains("space") ||
            combined.contains("pacific") || combined.contains("wwii") || combined.contains("memphis") ->
            R.drawable.img_poster_doc_cosmos
        sourceType == ContentSourceType.TIKTOK -> R.drawable.img_shorts_backdrop
        combined.contains("action") || combined.contains("adventure") || combined.contains("sintel") ||
            combined.contains("bunny") || combined.contains("charge") || combined.contains("blender") ->
            R.drawable.img_hero_cinema_spotlight
        sourceType == ContentSourceType.VOD -> R.drawable.img_vod_showcase
        else -> R.drawable.img_cinema_hero
    }
}

fun genreBackdropRes(channel: ChannelEntity): Int = genreBackdropRes(
    category = channel.category,
    genresCsv = channel.genresCsv,
    language = channel.language,
    sourceType = channel.contentType,
    title = channel.name
)

enum class MediaAspectClass {
    POSTER_2_3,
    WIDESCREEN_16_9,
    SQUARE_1_1,
    VERTICAL_9_16
}

fun resolveMediaAspectClass(sourceType: ContentSourceType): MediaAspectClass = when (sourceType) {
    ContentSourceType.VOD -> MediaAspectClass.POSTER_2_3
    ContentSourceType.RADIO_FM, ContentSourceType.PODCAST -> MediaAspectClass.SQUARE_1_1
    ContentSourceType.TIKTOK -> MediaAspectClass.VERTICAL_9_16
    else -> MediaAspectClass.WIDESCREEN_16_9
}

internal fun normalizeArtworkUrl(
    url: String,
    aspectClass: MediaAspectClass = MediaAspectClass.WIDESCREEN_16_9
): String {
    val trimmed = url.trim()
    if (trimmed.isBlank()) return ""
    // Skip tiny 88x31 Lyngsat channel sprites
    if (trimmed.contains("lyngsat.com/logo/", ignoreCase = true)) return ""

    // Upgrade insecure http links on known CDNs safely
    val safeHttps = if (trimmed.startsWith("http://", ignoreCase = true) &&
        (trimmed.contains("tmdb.org", true) ||
            trimmed.contains("archive.org", true) ||
            trimmed.contains("imgur.com", true) ||
            trimmed.contains("ibb.co", true) ||
            trimmed.contains("ytimg.com", true) ||
            trimmed.contains("youtube.com", true))
    ) {
        "https://" + trimmed.removePrefix("http://")
    } else {
        trimmed
    }

    // Standardize TMDB image widths so 2:3 posters use w500 and 16:9 backdrops use w1280
    if (safeHttps.contains("image.tmdb.org/t/p/", ignoreCase = true)) {
        val targetTier = when (aspectClass) {
            MediaAspectClass.POSTER_2_3, MediaAspectClass.VERTICAL_9_16 -> "/t/p/w500/"
            MediaAspectClass.WIDESCREEN_16_9 -> "/t/p/w1280/"
            MediaAspectClass.SQUARE_1_1 -> "/t/p/w500/"
        }
        return safeHttps.replace(Regex("/t/p/(?:w\\d+|original)/", RegexOption.IGNORE_CASE), targetTier)
    }

    // Upgrade low-res YouTube thumbnails (never downgrade hqdefault to mqdefault)
    if (safeHttps.contains("img.youtube.com/vi/", ignoreCase = true) ||
        safeHttps.contains("i.ytimg.com/vi/", ignoreCase = true)
    ) {
        return when {
            safeHttps.endsWith("/default.jpg", ignoreCase = true) ->
                safeHttps.replace("/default.jpg", "/hqdefault.jpg", ignoreCase = true)
            safeHttps.endsWith("/mqdefault.jpg", ignoreCase = true) ->
                safeHttps.replace("/mqdefault.jpg", "/hqdefault.jpg", ignoreCase = true)
            else -> safeHttps
        }
    }

    return safeHttps
}

internal fun isYouTubeThumbnailUrl(url: String): Boolean {
    return url.contains("img.youtube.com/vi/", ignoreCase = true) ||
        url.contains("i.ytimg.com/vi/", ignoreCase = true)
}

internal fun tryUpgradeYouTubeToMaxRes(url: String): String {
    if (!isYouTubeThumbnailUrl(url)) return url
    return url.replace(
        Regex("/(default|mqdefault|hqdefault|sddefault)\\.jpg$", RegexOption.IGNORE_CASE),
        "/maxresdefault.jpg"
    )
}

@Composable
fun ChannelMediaArtwork(
    logoUrl: String,
    streamUrl: String = "",
    fallbackRes: Int,
    contentDescription: String?,
    aspectClass: MediaAspectClass = MediaAspectClass.WIDESCREEN_16_9,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val imageLoader = rememberVyoraImageLoader()
    val baseUrl = remember(logoUrl, aspectClass) { normalizeArtworkUrl(logoUrl, aspectClass) }
    val isYtThumb = remember(baseUrl) { isYouTubeThumbnailUrl(baseUrl) }
    val maxResCandidate = remember(baseUrl, aspectClass, isYtThumb) {
        if (isYtThumb && aspectClass == MediaAspectClass.WIDESCREEN_16_9) {
            tryUpgradeYouTubeToMaxRes(baseUrl)
        } else {
            baseUrl
        }
    }
    var useFallbackBaseUrl by remember(maxResCandidate, baseUrl) { mutableStateOf(false) }
    val resolvedUrl = if (useFallbackBaseUrl || maxResCandidate.isBlank()) baseUrl else maxResCandidate
    val isPortraitSlot = aspectClass == MediaAspectClass.POSTER_2_3 || aspectClass == MediaAspectClass.VERTICAL_9_16
    val useLetterboxSafeFit = isYtThumb && isPortraitSlot
    val cropAlignment = when {
        useLetterboxSafeFit -> Alignment.Center
        isPortraitSlot -> Alignment.TopCenter
        else -> Alignment.Center
    }

    Box(modifier = modifier.background(Color(0xFF0A0E17))) {
        Image(
            painter = painterResource(id = fallbackRes),
            contentDescription = contentDescription,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            alignment = cropAlignment,
            alpha = if (useLetterboxSafeFit) 0.35f else 1f
        )

        if (resolvedUrl.isNotBlank()) {
            if (useLetterboxSafeFit) {
                // Softly dimmed ambient backdrop so portrait cards never slice horizontal YouTube text/faces
                SubcomposeAsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(resolvedUrl)
                        .crossfade(true)
                        .build(),
                    imageLoader = imageLoader,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    alpha = 0.28f,
                    error = {}
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x9907090F))
                )
            }
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(context)
                    .data(resolvedUrl)
                    .crossfade(true)
                    .build(),
                imageLoader = imageLoader,
                contentDescription = contentDescription,
                modifier = Modifier.fillMaxSize(),
                contentScale = if (useLetterboxSafeFit) ContentScale.Fit else ContentScale.Crop,
                alignment = cropAlignment,
                onSuccess = { result ->
                    // YouTube returns a 120x90 grey stub when maxresdefault.jpg is missing
                    val w = result.result.drawable.intrinsicWidth
                    val h = result.result.drawable.intrinsicHeight
                    if (!useFallbackBaseUrl && resolvedUrl != baseUrl && w in 1..160 && h in 1..120) {
                        useFallbackBaseUrl = true
                    }
                },
                onError = {
                    if (!useFallbackBaseUrl && resolvedUrl != baseUrl) {
                        useFallbackBaseUrl = true
                    }
                },
                error = {}
            )
        }
    }
}

@Composable
fun LiveBroadcastLogoStage(
    logoUrl: String,
    channelName: String,
    fallbackRes: Int,
    accentColor: Color = SauraCobaltBlue,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val imageLoader = rememberVyoraImageLoader()
    val emblem = remember(channelName) { resolveChannelEmblem(channelName) }
    val resolvedLogo = remember(logoUrl) { normalizeArtworkUrl(logoUrl, MediaAspectClass.SQUARE_1_1) }

    Box(
        modifier = modifier.background(
            Brush.radialGradient(
                colors = listOf(
                    accentColor.copy(alpha = 0.28f),
                    MidnightNavy,
                    SauraPitchBlack
                )
            )
        ),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = fallbackRes),
            contentDescription = null,
            alpha = 0.16f,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFFF4F7FC).copy(alpha = 0.94f),
            border = BorderStroke(1.dp, SauraSkyCyan.copy(alpha = 0.45f)),
            shadowElevation = 6.dp,
            modifier = Modifier
                .size(width = 96.dp, height = 58.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                if (resolvedLogo.isNotBlank()) {
                    SubcomposeAsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(resolvedLogo)
                            .crossfade(true)
                            .build(),
                        imageLoader = imageLoader,
                        contentDescription = "$channelName broadcast logo",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit,
                        error = { ChannelEmblemTile(spec = emblem) },
                        loading = { ChannelEmblemTile(spec = emblem) }
                    )
                } else {
                    ChannelEmblemTile(spec = emblem)
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
fun VyoraCastButton(
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showCastDialog by remember { mutableStateOf(false) }

    // Render a crisp Material Cast button instead of eagerly mounting MediaRouteButton(),
    // which prevents Cast SDK from probing androidx.car.app.connection on app cold start.
    IconButton(
        onClick = { showCastDialog = true },
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("cast_route_button")
    ) {
        Icon(
            imageVector = Icons.Default.Cast,
            contentDescription = "Cast to TV",
            tint = tint
        )
    }

    if (showCastDialog) {
        val castSupported = remember(context) {
            runCatching {
                GoogleApiAvailability.getInstance()
                    .isGooglePlayServicesAvailable(context) == ConnectionResult.SUCCESS
            }.getOrDefault(false)
        }
        AlertDialog(
            onDismissRequest = { showCastDialog = false },
            title = { Text("Cast to TV", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (castSupported) {
                        Text(
                            text = "Tap the Cast icon below to select a Chromecast TV on your Wi-Fi network.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        MediaRouteButton()
                    } else {
                        Text(
                            text = "Chromecast is ready when Google Play Services and a compatible Chromecast receiver are on your Wi-Fi network.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCastDialog = false }) {
                    Text("Done")
                }
            }
        )
    }
}

@Composable
fun PrismCastButton(modifier: Modifier = Modifier) = VyoraCastButton(modifier = modifier)

@Composable
fun BrandLogoMark(
    subtitle: String = "",
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = SauraPitchBlack,
            border = BorderStroke(1.dp, SauraCobaltBlue.copy(alpha = 0.55f))
        ) {
            Image(
                painter = painterResource(id = R.drawable.logo_sauratv_wordmark),
                contentDescription = "SauraTV Logo",
                modifier = Modifier
                    .height(36.dp)
                    .aspectRatio(960f / 380f)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                contentScale = ContentScale.Fit
            )
        }
        if (subtitle.isNotBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun VyoraPromoBannerCard(
    onExploreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .aspectRatio(2.85f)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onExploreClick)
            .testTag("vyora_promo_banner"),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, SauraCobaltBlue.copy(alpha = 0.55f))
    ) {
        Image(
            painter = painterResource(id = R.drawable.logo_sauratv_banner),
            contentDescription = "SauraTV — One World. Endless Entertainment.",
            modifier = Modifier
                .fillMaxSize()
                .background(SauraPitchBlack),
            contentScale = ContentScale.Fit
        )
    }
}

@Composable
fun VyoraPillarIconStrip(
    selectedHomeSection: HomeSection,
    onSelectHomeSection: (HomeSection) -> Unit,
    onExploreClick: () -> Unit,
    onOpenReviewsClick: () -> Unit = {},
    onOpenStudyGroupsClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    data class PillarItem(
        val label: String,
        val iconRes: Int? = null,
        val imageVector: ImageVector? = null,
        val keepOriginalColor: Boolean,
        val selected: Boolean,
        val onClick: () -> Unit,
        val tag: String
    )

    val items = listOf(
        PillarItem(
            label = "For You",
            imageVector = Icons.Default.Movie,
            keepOriginalColor = false,
            selected = selectedHomeSection == HomeSection.FRONT_PAGE,
            onClick = { onSelectHomeSection(HomeSection.FRONT_PAGE) },
            tag = "pillar_front_page"
        ),
        PillarItem(
            label = "Movies",
            iconRes = R.drawable.ic_vyora_movies,
            keepOriginalColor = false,
            selected = selectedHomeSection == HomeSection.MOVIES,
            onClick = {
                onSelectHomeSection(
                    if (selectedHomeSection == HomeSection.MOVIES) HomeSection.FRONT_PAGE else HomeSection.MOVIES
                )
            },
            tag = "pillar_movies"
        ),
        PillarItem(
            label = "Series",
            iconRes = R.drawable.ic_vyora_series,
            keepOriginalColor = false,
            selected = selectedHomeSection == HomeSection.SERIES,
            onClick = {
                onSelectHomeSection(
                    if (selectedHomeSection == HomeSection.SERIES) HomeSection.FRONT_PAGE else HomeSection.SERIES
                )
            },
            tag = "pillar_series"
        ),
        PillarItem(
            label = "Sports",
            imageVector = Icons.Default.SportsCricket,
            keepOriginalColor = false,
            selected = selectedHomeSection == HomeSection.SPORTS,
            onClick = {
                onSelectHomeSection(
                    if (selectedHomeSection == HomeSection.SPORTS) HomeSection.FRONT_PAGE else HomeSection.SPORTS
                )
            },
            tag = "pillar_sports"
        ),
        PillarItem(
            label = "News",
            imageVector = Icons.Default.Newspaper,
            keepOriginalColor = false,
            selected = selectedHomeSection == HomeSection.NEWS,
            onClick = {
                onSelectHomeSection(
                    if (selectedHomeSection == HomeSection.NEWS) HomeSection.FRONT_PAGE else HomeSection.NEWS
                )
            },
            tag = "pillar_news"
        ),
        PillarItem(
            label = "Live TV",
            iconRes = R.drawable.ic_vyora_live_tv,
            keepOriginalColor = false,
            selected = selectedHomeSection == HomeSection.LIVE_TV,
            onClick = {
                onSelectHomeSection(
                    if (selectedHomeSection == HomeSection.LIVE_TV) HomeSection.FRONT_PAGE else HomeSection.LIVE_TV
                )
            },
            tag = "pillar_live_tv"
        ),
        PillarItem(
            label = "Comedy & Toons",
            imageVector = Icons.Default.ChildCare,
            keepOriginalColor = false,
            selected = selectedHomeSection == HomeSection.CARTOONS_KIDS,
            onClick = {
                onSelectHomeSection(
                    if (selectedHomeSection == HomeSection.CARTOONS_KIDS) HomeSection.FRONT_PAGE else HomeSection.CARTOONS_KIDS
                )
            },
            tag = "pillar_cartoons"
        ),
        PillarItem(
            label = "YouTube",
            iconRes = R.drawable.ic_vyora_youtube,
            keepOriginalColor = true,
            selected = selectedHomeSection == HomeSection.YOUTUBE,
            onClick = {
                onSelectHomeSection(
                    if (selectedHomeSection == HomeSection.YOUTUBE) HomeSection.FRONT_PAGE else HomeSection.YOUTUBE
                )
            },
            tag = "pillar_youtube"
        ),
        PillarItem(
            label = "Shorts",
            iconRes = R.drawable.ic_vyora_series,
            keepOriginalColor = false,
            selected = selectedHomeSection == HomeSection.SHORTS,
            onClick = {
                onSelectHomeSection(
                    if (selectedHomeSection == HomeSection.SHORTS) HomeSection.FRONT_PAGE else HomeSection.SHORTS
                )
            },
            tag = "pillar_shorts"
        ),
        PillarItem(
            label = "Radio & Pods",
            imageVector = Icons.Default.Radio,
            keepOriginalColor = false,
            selected = selectedHomeSection == HomeSection.AUDIO_HUB,
            onClick = {
                onSelectHomeSection(
                    if (selectedHomeSection == HomeSection.AUDIO_HUB) HomeSection.FRONT_PAGE else HomeSection.AUDIO_HUB
                )
            },
            tag = "pillar_audio_hub"
        ),
        PillarItem(
            label = "Stories",
            imageVector = Icons.Default.AutoStories,
            keepOriginalColor = false,
            selected = selectedHomeSection == HomeSection.STORIES,
            onClick = {
                onSelectHomeSection(
                    if (selectedHomeSection == HomeSection.STORIES) HomeSection.FRONT_PAGE else HomeSection.STORIES
                )
            },
            tag = "pillar_stories"
        ),
        PillarItem(
            label = "Spiritual",
            imageVector = Icons.Default.AutoAwesome,
            keepOriginalColor = false,
            selected = selectedHomeSection == HomeSection.SPIRITUAL_DEVOTIONAL,
            onClick = {
                onSelectHomeSection(
                    if (selectedHomeSection == HomeSection.SPIRITUAL_DEVOTIONAL) HomeSection.FRONT_PAGE else HomeSection.SPIRITUAL_DEVOTIONAL
                )
            },
            tag = "pillar_spiritual"
        ),
        PillarItem(
            label = "Yoga & Calm",
            imageVector = Icons.Default.Spa,
            keepOriginalColor = false,
            selected = selectedHomeSection == HomeSection.YOGA_WELLNESS,
            onClick = {
                onSelectHomeSection(
                    if (selectedHomeSection == HomeSection.YOGA_WELLNESS) HomeSection.FRONT_PAGE else HomeSection.YOGA_WELLNESS
                )
            },
            tag = "pillar_yoga"
        ),
        PillarItem(
            label = "Reviews",
            imageVector = Icons.Default.RateReview,
            keepOriginalColor = false,
            selected = false,
            onClick = onOpenReviewsClick,
            tag = "pillar_reviews"
        ),
        PillarItem(
            label = "Study Groups",
            imageVector = Icons.Default.Groups,
            keepOriginalColor = false,
            selected = false,
            onClick = onOpenStudyGroupsClick,
            tag = "pillar_study_groups"
        )
    )

    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(items, key = { it.tag }) { pillar ->
            val containerColor by animateColorAsState(
                targetValue = if (pillar.selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                label = "pillarBg"
            )
            val contentColor = if (pillar.selected) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurface
            }
            Surface(
                modifier = Modifier
                    .height(40.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = pillar.onClick)
                    .testTag(pillar.tag),
                shape = RoundedCornerShape(50),
                color = containerColor,
                shadowElevation = if (pillar.selected) 4.dp else 0.dp,
                border = BorderStroke(
                    width = if (pillar.selected) 1.dp else 0.75.dp,
                    color = if (pillar.selected) {
                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f)
                    } else {
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.42f)
                    }
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val iconTint = if (pillar.keepOriginalColor) Color.Unspecified else contentColor
                    if (pillar.imageVector != null) {
                        Icon(
                            imageVector = pillar.imageVector,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(16.dp)
                        )
                    } else if (pillar.iconRes != null) {
                        Icon(
                            painter = painterResource(id = pillar.iconRes),
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = pillar.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (pillar.selected) FontWeight.Bold else FontWeight.Medium,
                        color = contentColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun SourceTypeBadge(
    sourceType: ContentSourceType,
    modifier: Modifier = Modifier
) {
    val (bg, fg, icon) = when (sourceType) {
        ContentSourceType.LIVE_TV -> Triple(
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
            MaterialTheme.colorScheme.onSecondaryContainer,
            Icons.Default.LiveTv
        )
        ContentSourceType.YOUTUBE -> Triple(Color(0x33FF0033), Color(0xFFFF5C77), Icons.Default.PlayCircle)
        ContentSourceType.VOD -> Triple(
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
            MaterialTheme.colorScheme.onPrimaryContainer,
            Icons.Default.Movie
        )
        ContentSourceType.TIKTOK -> Triple(
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
            MaterialTheme.colorScheme.onSecondaryContainer,
            Icons.Default.Smartphone
        )
        ContentSourceType.RADIO_FM -> Triple(
            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.75f),
            MaterialTheme.colorScheme.onTertiaryContainer,
            Icons.Default.Radio
        )
        ContentSourceType.PODCAST -> Triple(
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
            MaterialTheme.colorScheme.onPrimaryContainer,
            Icons.Default.Podcasts
        )
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = sourceType.shortLabel,
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private data class NetworkEmblemSpec(
    val code: String,
    val startColor: Color,
    val endColor: Color,
    val accentColor: Color = PureWhite
)

private fun resolveChannelEmblem(channelName: String): NetworkEmblemSpec {
    val lower = channelName.lowercase()
    return when {
        lower.contains("icc") -> NetworkEmblemSpec("ICC", Color(0xFF0A2E6E), Color(0xFF1E40AF), WarningAmber)
        lower.contains("fifa") -> NetworkEmblemSpec("FIFA+", Color(0xFF03214A), Color(0xFF0284C7), PureWhite)
        lower.contains("olympic") -> NetworkEmblemSpec("OLY", Color(0xFF1E1B4B), Color(0xFF4338CA), WarningAmber)
        lower.contains("red bull") -> NetworkEmblemSpec("RBTV", Color(0xFF18181B), Color(0xFFB91C1C), WarningAmber)
        lower.contains("trace") -> NetworkEmblemSpec("TRACE", Color(0xFF3B0764), Color(0xFF9333EA), PureWhite)
        lower.contains("fuel") -> NetworkEmblemSpec("FUEL", Color(0xFF18181B), Color(0xFFEA580C), PureWhite)
        lower.contains("freesports") -> NetworkEmblemSpec("FREE", Color(0xFF064E3B), Color(0xFF059669), PureWhite)
        lower.contains("aaj tak") -> NetworkEmblemSpec("AAJ", Color(0xFF7F1D1D), Color(0xFFDC2626), PureWhite)
        lower.contains("aaj ki") -> NetworkEmblemSpec("AKK", Color(0xFF7F1D1D), Color(0xFFB91C1C), PureWhite)
        lower.contains("abp ganga") -> NetworkEmblemSpec("ABPG", Color(0xFF881337), Color(0xFFBE123C), PureWhite)
        lower.contains("abp") -> NetworkEmblemSpec("ABP", Color(0xFF881337), Color(0xFFE11D48), PureWhite)
        lower.contains("ndtv") -> NetworkEmblemSpec("NDTV", Color(0xFF111827), Color(0xFF991B1B), PureWhite)
        lower.contains("&tv") -> NetworkEmblemSpec("&TV", Color(0xFF4C1D95), Color(0xFF7C3AED), WarningAmber)
        lower.contains("dd ") || lower.startsWith("dd") -> NetworkEmblemSpec("DD", Color(0xFF1E3A8A), Color(0xFFEA580C), PureWhite)
        lower.contains("bbc") -> NetworkEmblemSpec("BBC", Color(0xFF7F1D1D), Color(0xFFB91C1C), PureWhite)
        lower.contains("al jazeera") -> NetworkEmblemSpec("AJE", Color(0xFF78350F), Color(0xFFD97706), PureWhite)
        lower.contains("france") -> NetworkEmblemSpec("F24", Color(0xFF0C4A6E), Color(0xFF0284C7), PureWhite)
        lower.contains("dw ") || lower.startsWith("dw") -> NetworkEmblemSpec("DW", Color(0xFF0F172A), Color(0xFF2563EB), PureWhite)
        lower.contains("nasa") -> NetworkEmblemSpec("NASA", Color(0xFF0B1F52), Color(0xFF1D4ED8), PureWhite)
        lower.contains("cbs") -> NetworkEmblemSpec("CBS", Color(0xFF0F172A), Color(0xFF1E40AF), PureWhite)
        lower.contains("abc") -> NetworkEmblemSpec("ABC", Color(0xFF111827), Color(0xFF374151), PureWhite)
        lower.contains("nbc") -> NetworkEmblemSpec("NBC", Color(0xFF312E81), Color(0xFF7C3AED), WarningAmber)
        lower.contains("bloomberg") -> NetworkEmblemSpec("BBG", Color(0xFF09090B), Color(0xFF27272A), PureWhite)
        lower.contains("dangal 2") -> NetworkEmblemSpec("DGL2", Color(0xFF7C2D12), Color(0xFFEA580C), WarningAmber)
        lower.contains("dangal") -> NetworkEmblemSpec("DGL", Color(0xFF7C2D12), Color(0xFFC2410C), WarningAmber)
        lower.contains("b4u") -> NetworkEmblemSpec("B4U", Color(0xFF701A75), Color(0xFFC026D3), PureWhite)
        lower.contains("9x jalwa") -> NetworkEmblemSpec("9XJ", Color(0xFF6B21A8), Color(0xFFDB2777), WarningAmber)
        lower.contains("9x") -> NetworkEmblemSpec("9XM", Color(0xFF4C1D95), Color(0xFFDB2777), PureWhite)
        lower.contains("7x") -> NetworkEmblemSpec("7X", Color(0xFF065F46), Color(0xFF10B981), PureWhite)
        lower.contains("24 hour") -> NetworkEmblemSpec("24H", Color(0xFF1E293B), Color(0xFF475569), WarningAmber)
        lower.contains("50 cent") -> NetworkEmblemSpec("50C", Color(0xFF18181B), Color(0xFF991B1B), WarningAmber)
        lower.contains("70s") -> NetworkEmblemSpec("70s", Color(0xFF78350F), Color(0xFFB45309), PureWhite)
        lower.contains("90s") -> NetworkEmblemSpec("90s", Color(0xFF312E81), Color(0xFF6366F1), PureWhite)
        lower.contains("adventure") -> NetworkEmblemSpec("ADV", Color(0xFF064E3B), Color(0xFF0D9488), PureWhite)
        lower.contains("archivos") -> NetworkEmblemSpec("FOR", Color(0xFF1E293B), Color(0xFF334155), PureWhite)
        lower.contains("afv") -> NetworkEmblemSpec("AFV", Color(0xFF1D4ED8), Color(0xFF3B82F6), WarningAmber)
        lower.contains("anger") -> NetworkEmblemSpec("ANG", Color(0xFF7F1D1D), Color(0xFFEF4444), PureWhite)
        lower.contains("botflix") -> NetworkEmblemSpec("BOT", Color(0xFF3B0764), Color(0xFF7C3AED), PureWhite)
        lower.contains("sansad") -> NetworkEmblemSpec("SSTV", Color(0xFF065F46), Color(0xFF047857), WarningAmber)
        lower.contains("aastha") -> NetworkEmblemSpec("AST", Color(0xFF7C2D12), Color(0xFFD97706), PureWhite)
        lower.contains("arirang") -> NetworkEmblemSpec("ARIR", Color(0xFF1E3A8A), Color(0xFF2563EB), PureWhite)
        else -> {
            val paletteChoices = listOf(
                Color(0xFF1E1B4B) to Color(0xFF4338CA),
                Color(0xFF0F172A) to Color(0xFF0369A1),
                Color(0xFF3B0764) to Color(0xFF7E22CE),
                Color(0xFF064E3B) to Color(0xFF047857),
                Color(0xFF7C2D12) to Color(0xFFC2410C)
            )
            val pair = paletteChoices[kotlin.math.abs(channelName.hashCode()) % paletteChoices.size]
            val words = channelName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
            val abbr = when {
                words.size >= 2 -> words.take(3).joinToString("") { it.first().uppercase() }.take(3)
                words.size == 1 -> words.first().take(3).uppercase()
                else -> "TV"
            }
            NetworkEmblemSpec(abbr, pair.first, pair.second, PureWhite)
        }
    }
}

@Composable
private fun ChannelEmblemTile(
    spec: NetworkEmblemSpec,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.linearGradient(listOf(spec.startColor, spec.endColor))),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.14f), Color.Transparent)
                    )
                )
        )
        Text(
            text = spec.code,
            style = if (spec.code.length >= 4) {
                MaterialTheme.typography.labelSmall
            } else {
                MaterialTheme.typography.labelLarge
            },
            fontWeight = FontWeight.Black,
            color = spec.accentColor,
            maxLines = 1
        )
    }
}

@Composable
fun ChannelLogoBadge(
    logoUrl: String,
    channelName: String,
    size: Dp = 48.dp,
    modifier: Modifier = Modifier
) {
    val emblem = remember(channelName) { resolveChannelEmblem(channelName) }
    val cleanLogoUrl = remember(logoUrl) { normalizeArtworkUrl(logoUrl) }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .border(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (cleanLogoUrl.isNotBlank()) {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(cleanLogoUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = "$channelName logo",
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFF3F5FA))
                    .padding(5.dp),
                contentScale = ContentScale.Fit,
                error = {
                    ChannelEmblemTile(spec = emblem)
                },
                loading = {
                    ChannelEmblemTile(spec = emblem)
                }
            )
        } else {
            ChannelEmblemTile(spec = emblem)
        }
    }
}

@Composable
fun LiveVerificationBadge(
    status: VerificationStatus,
    latencyMs: Long,
    sourceType: ContentSourceType = ContentSourceType.LIVE_TV,
    durationLabel: String = "",
    showLatency: Boolean = false,
    qualityLabel: String = "",
    hasCaptions: Boolean = false,
    modifier: Modifier = Modifier
) {
    val cleanQuality = qualityLabel.ifBlank { "HD" }
    val (dotColor, textColor, label) = when (status) {
        VerificationStatus.VERIFIED -> {
            val verifiedText = if (showLatency) {
                when {
                    sourceType == ContentSourceType.LIVE_TV && latencyMs > 0 -> "LIVE • ${latencyMs}ms"
                    sourceType == ContentSourceType.LIVE_TV -> "VERIFIED"
                    durationLabel.isNotBlank() && latencyMs > 0 -> "$durationLabel • ${latencyMs}ms"
                    durationLabel.isNotBlank() -> "$durationLabel • VERIFIED"
                    latencyMs > 0 -> "VERIFIED • ${latencyMs}ms"
                    else -> "VERIFIED"
                }
            } else {
                when {
                    sourceType == ContentSourceType.LIVE_TV -> "LIVE • $cleanQuality"
                    durationLabel.isNotBlank() -> "$cleanQuality • $durationLabel"
                    else -> "$cleanQuality • VERIFIED"
                }
            }
            Triple(VerifiedEmerald, VerifiedEmerald, verifiedText)
        }
        VerificationStatus.CHECKING -> Triple(WarningAmber, WarningAmber, "VERIFYING")
        VerificationStatus.UNREACHABLE -> Triple(LiveCrimson, LiveCrimson, "OFFLINE")
        VerificationStatus.UNVERIFIED -> Triple(
            MaterialTheme.colorScheme.onSurfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            if (sourceType == ContentSourceType.LIVE_TV) cleanQuality else durationLabel.ifBlank { cleanQuality }
        )
    }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = dotColor.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, dotColor.copy(alpha = 0.35f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = textColor,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
        if (hasCaptions && !showLatency) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            ) {
                Text(
                    text = "CC",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
fun StarRatingPill(
    rating: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = MidnightNavy.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Star,
                contentDescription = null,
                tint = WarningAmber,
                modifier = Modifier.size(11.dp)
            )
            Text(
                text = rating,
                style = MaterialTheme.typography.labelSmall,
                color = PureWhite,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun AcclaimBadgePill(
    imdbRating: Float,
    rottenTomatoesScore: Int,
    acclaimBadge: String = "",
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (imdbRating > 0f) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = MidnightNavy.copy(alpha = 0.9f),
                border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.75f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "IMDb",
                        style = MaterialTheme.typography.labelSmall,
                        color = WarningAmber,
                        fontWeight = FontWeight.Black,
                        maxLines = 1
                    )
                    Text(
                        text = String.format(java.util.Locale.US, "%.1f", imdbRating.coerceIn(0f, 10f)),
                        style = MaterialTheme.typography.labelSmall,
                        color = PureWhite,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
        if (rottenTomatoesScore > 0) {
            val rtColor = if (rottenTomatoesScore >= 75) VerifiedEmerald else WarningAmber
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = MidnightNavy.copy(alpha = 0.9f),
                border = BorderStroke(1.dp, rtColor.copy(alpha = 0.65f))
            ) {
                Text(
                    text = "RT ${rottenTomatoesScore.coerceIn(1, 100)}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = rtColor,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    maxLines = 1
                )
            }
        } else if (imdbRating <= 0f && acclaimBadge.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f)
            ) {
                Text(
                    text = acclaimBadge,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun QualityCaptionPills(
    qualityLabel: String,
    hasCaptions: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (qualityLabel.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.92f)
            ) {
                Text(
                    text = qualityLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    maxLines = 1
                )
            }
        }
        if (hasCaptions) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = MidnightNavy.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, SauraIceBlue.copy(alpha = 0.5f))
            ) {
                Text(
                    text = "CC",
                    style = MaterialTheme.typography.labelSmall,
                    color = SauraIceBlue,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun HeroCarouselSection(
    items: List<ChannelWithPrograms>,
    isChannelRestricted: (ChannelEntity) -> Boolean,
    onWatchClick: (ChannelEntity) -> Unit,
    onDetailsClick: (ChannelEntity) -> Unit,
    onFavoriteClick: (ChannelEntity) -> Unit,
    weeklyThemeBadge: String? = null,
    weeklyThemeSubtitle: String? = null,
    personalGreetingHeadline: String? = null,
    personalGreetingSubtitle: String? = null,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    val pagerState = rememberPagerState(pageCount = { items.size })

    LaunchedEffect(items.size) {
        if (items.size > 1) {
            while (true) {
                delay(6_000L)
                if (!pagerState.isScrollInProgress) {
                    val nextPage = (pagerState.currentPage + 1) % items.size
                    pagerState.animateScrollToPage(nextPage)
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .testTag("hero_carousel_billboard")
    ) {
        val bgColor = MaterialTheme.colorScheme.background
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(0.dp),
            pageSpacing = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("hero_carousel_pager")
        ) { page ->
            val item = items[page]
            val ch = item.channel
            val isRestricted = isChannelRestricted(ch)
            val fallbackRes = genreBackdropRes(ch)
            val ctaLabel = when {
                isRestricted -> "Unlock"
                ch.isSeriesEpisode -> "Play Episode"
                ch.contentType == ContentSourceType.VOD -> "Play Movie"
                else -> "Play Now"
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(bgColor)
                    .clickable { onDetailsClick(ch) }
                    .testTag("hero_slide_${ch.id}")
            ) {
                // Crisp native 16:9 widescreen artwork stage — prevents zoomed/sliced YouTube faces & text
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .background(Color(0xFF07090F))
                ) {
                    ChannelMediaArtwork(
                        logoUrl = ch.logoUrl,
                        streamUrl = ch.streamUrl,
                        fallbackRes = fallbackRes,
                        contentDescription = ch.name,
                        aspectClass = MediaAspectClass.WIDESCREEN_16_9,
                        modifier = Modifier.fillMaxSize()
                    )
                    // Strong multi-stop vignette protecting top status/eyebrow and dissolving bottom into obsidian
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color.Black.copy(alpha = 0.78f),
                                    0.26f to Color.Black.copy(alpha = 0.14f),
                                    0.58f to Color.Transparent,
                                    0.80f to bgColor.copy(alpha = 0.68f),
                                    1.0f to bgColor
                                )
                            )
                    )
                    // Subtle side vignette for theatrical framing
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    0.0f to bgColor.copy(alpha = 0.35f),
                                    0.12f to Color.Transparent,
                                    0.88f to Color.Transparent,
                                    1.0f to bgColor.copy(alpha = 0.35f)
                                )
                            )
                    )

                    // Top minimal eyebrow + rating pill inside safe dark gradient
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.Black.copy(alpha = 0.56f),
                            border = BorderStroke(0.5.dp, PureWhite.copy(alpha = 0.18f)),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(LiveCrimson)
                                )
                                val eyebrow = personalGreetingHeadline?.takeIf { it.isNotBlank() }
                                    ?: weeklyThemeBadge?.takeIf { it.isNotBlank() }
                                    ?: "Featured Tonight"
                                Text(
                                    text = eyebrow.uppercase(Locale.US),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        letterSpacing = 0.8.sp,
                                        fontSize = 10.sp
                                    ),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = PureWhite.copy(alpha = 0.95f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        if (ch.hasCriticalAcclaim) {
                            AcclaimBadgePill(
                                imdbRating = ch.imdbRating,
                                rottenTomatoesScore = ch.rottenTomatoesScore,
                                acclaimBadge = ch.acclaimBadge
                            )
                        } else {
                            StarRatingPill(rating = ch.formattedRating)
                        }
                    }
                }

                // Clean matte obsidian title & action zone — zero thumbnail text collision!
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(bgColor)
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            top = 4.dp,
                            bottom = if (items.size > 1) 24.dp else 12.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = ch.name,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 24.sp,
                            lineHeight = 28.sp,
                            letterSpacing = (-0.4).sp
                        ),
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    val matchScore = (if (ch.imdbRating > 0f) (ch.imdbRating * 10 + 12).toInt() else 92).coerceIn(78, 99)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "$matchScore% Match",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = VerifiedEmerald
                        )
                        val subline = buildList {
                            if (ch.releaseYear > 0) add(ch.releaseYear.toString())
                            add(ch.category)
                            if (ch.language.isNotBlank()) add(ch.language)
                        }.joinToString(" • ")
                        Text(
                            text = subline,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.80f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (ch.qualityLabel.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = Color.Transparent,
                                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.36f))
                            ) {
                                Text(
                                    text = ch.qualityLabel.take(6),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.9f),
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                        if (isRestricted) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "Parental locked",
                                tint = WarningAmber,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { onWatchClick(ch) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("hero_watch_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.onBackground,
                                contentColor = MaterialTheme.colorScheme.background
                            ),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                imageVector = if (isRestricted) Icons.Default.Lock else Icons.Default.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(21.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = ctaLabel,
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                        Surface(
                            onClick = { onFavoriteClick(ch) },
                            modifier = Modifier
                                .height(48.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("hero_favorite_button"),
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (ch.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                    contentDescription = "Save to My List",
                                    tint = if (ch.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (ch.isFavorite) "Saved" else "List",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        Surface(
                            onClick = { onDetailsClick(ch) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("hero_details_button"),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = "Details",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (items.size > 1) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(items.size) { index ->
                    val selected = pagerState.currentPage == index
                    val dotWidth by animateDpAsState(
                        targetValue = if (selected) 22.dp else 5.dp,
                        animationSpec = tween(durationMillis = 220),
                        label = "heroDotWidth"
                    )
                    val dotColor by animateColorAsState(
                        targetValue = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.32f),
                        animationSpec = tween(durationMillis = 220),
                        label = "heroDotColor"
                    )
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .height(4.dp)
                            .width(dotWidth)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                }
            }
        }
    }
}

@Composable
fun CinemaWideSliderCard(
    item: ChannelWithPrograms,
    isRestricted: Boolean,
    onClick: () -> Unit,
    onFavoriteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ch = item.channel
    val metaParts = buildList {
        val primaryGenre = ch.displayGenres.firstOrNull { !it.equals("Movies", true) } ?: ch.category
        if (primaryGenre.isNotBlank()) add(primaryGenre)
        if (ch.releaseYear > 0) add(ch.releaseYear.toString())
        if (ch.language.isNotBlank()) add(ch.language)
    }.joinToString(" • ")

    Card(
        modifier = modifier
            .width(248.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("wide_slider_card_${ch.id}"),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 5.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(MidnightNavy)
            ) {
                ChannelMediaArtwork(
                    logoUrl = ch.logoUrl,
                    streamUrl = ch.streamUrl,
                    fallbackRes = genreBackdropRes(ch),
                    contentDescription = ch.name,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(listOf(Color.Transparent, Color(0xBD07080F)))
                        )
                )
                if (ch.imdbRating > 0f) {
                    StarRatingPill(
                        rating = "IMDb ${String.format(Locale.US, "%.1f", ch.imdbRating)}",
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                    )
                } else {
                    StarRatingPill(
                        rating = ch.formattedRating,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                    )
                }
                if (isRestricted) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Locked",
                        tint = WarningAmber,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(16.dp)
                    )
                } else if (ch.durationLabel.isNotBlank()) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp),
                        shape = RoundedCornerShape(6.dp),
                        color = Color.Black.copy(alpha = 0.72f)
                    ) {
                        Text(
                            text = ch.durationLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = PureWhite,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            maxLines = 1
                        )
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = ch.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = metaParts,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onFavoriteClick,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = if (ch.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (ch.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun LiveTvSectionBanner(
    liveChannelCount: Int,
    onOpenLiveTv: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onOpenLiveTv)
            .testTag("home_open_live_tv_banner"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                modifier = Modifier.size(46.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.LiveTv,
                        contentDescription = "Live TV Section",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Live TV Broadcasts",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Text(
                    text = "$liveChannelCount verified channels • Worldwide",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primary
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Watch",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun LiveSportsProgramCard(
    item: ChannelWithPrograms,
    isRestricted: Boolean,
    onWatchLive: () -> Unit,
    onFavoriteClick: () -> Unit,
    isReminded: Boolean = false,
    onToggleReminder: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val ch = item.channel
    val isPortal = com.example.player.StreamUrlUtils.isLivePortalUrl(ch.streamUrl)
    val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val currentSlot = item.currentProgram?.let { p ->
        "${timeFormatter.format(Date(p.startTimeMillis))}–${timeFormatter.format(Date(p.endTimeMillis))}"
    } ?: "LIVE"

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onWatchLive)
            .testTag("live_sports_card_${ch.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(
            width = 0.75.dp,
            color = if (isReminded) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
            }
        )
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_banner_live_sports),
                contentDescription = null,
                modifier = Modifier
                    .matchParentSize(),
                contentScale = ContentScale.Crop,
                alpha = 0.22f
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.94f),
                                MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.78f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        ChannelLogoBadge(
                            logoUrl = ch.logoUrl,
                            channelName = ch.name,
                            size = 44.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = ch.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = item.currentProgram?.title ?: ch.countryName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isPortal) WarningAmber else LiveCrimson
                    ) {
                        Text(
                            text = if (isPortal) "OFFICIAL SITE" else "LIVE • $currentSlot",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isPortal) Color(0xFF07080F) else PureWhite,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onWatchLive,
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .testTag("watch_live_sport_${ch.id}"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = when {
                                isRestricted -> Icons.Default.Lock
                                isPortal -> Icons.Default.OpenInNew
                                else -> Icons.Default.PlayArrow
                            },
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = when {
                                isRestricted -> "Unlock"
                                isPortal -> "Open Match Hub"
                                else -> "Watch Live"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (onToggleReminder != null) {
                        IconButton(
                            onClick = onToggleReminder,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("sport_reminder_toggle_${ch.id}")
                        ) {
                            Icon(
                                imageVector = if (isReminded) Icons.Default.NotificationsActive else Icons.Default.NotificationsNone,
                                contentDescription = if (isReminded) "Remove match reminder" else "Remind me before broadcast",
                                tint = if (isReminded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = onFavoriteClick,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = if (ch.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Save Sports Channel",
                            tint = if (ch.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SpotlightHeroCard(
    item: ChannelWithPrograms,
    isRestricted: Boolean,
    onWatchClick: () -> Unit,
    onFavoriteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val channel = item.channel
    HeroCarouselSection(
        items = listOf(item),
        isChannelRestricted = { isRestricted },
        onWatchClick = { onWatchClick() },
        onDetailsClick = { onWatchClick() },
        onFavoriteClick = { onFavoriteClick() },
        modifier = modifier
    )
}

@Composable
fun YouTubePosterCard(
    item: ChannelWithPrograms,
    isRestricted: Boolean,
    onClick: () -> Unit,
    onFavoriteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ch = item.channel
    val genreText = ch.displayGenres.take(2).joinToString(" • ")
    Card(
        modifier = modifier
            .width(214.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("yt_card_${ch.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(MidnightNavy)
            ) {
                ChannelMediaArtwork(
                    logoUrl = ch.logoUrl,
                    streamUrl = ch.streamUrl,
                    fallbackRes = genreBackdropRes(ch),
                    contentDescription = ch.name,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(listOf(Color.Transparent, Color(0x8A07080F)))
                        )
                )
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp),
                    shape = RoundedCornerShape(6.dp),
                    color = Color.Black.copy(alpha = 0.76f)
                ) {
                    Text(
                        text = ch.durationLabel.ifBlank { "LIVE" },
                        style = MaterialTheme.typography.labelSmall,
                        color = PureWhite,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                if (isRestricted) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Locked",
                        tint = WarningAmber,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(18.dp)
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = ch.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = ch.creatorHandle.ifBlank { genreText.ifBlank { ch.category } },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onFavoriteClick,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = if (ch.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (ch.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun VodPosterCard(
    item: ChannelWithPrograms,
    isRestricted: Boolean,
    onClick: () -> Unit,
    onFavoriteClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val ch = item.channel
    val yearSuffix = if (ch.releaseYear > 0) " • ${ch.releaseYear}" else ""
    val primaryGenre = ch.displayGenres.firstOrNull { !it.equals("Movies", true) } ?: ch.category
    Column(
        modifier = modifier
            .width(136.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag("vod_card_${ch.id}")
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.12f)),
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                ChannelMediaArtwork(
                    logoUrl = ch.logoUrl,
                    streamUrl = ch.streamUrl,
                    fallbackRes = genreBackdropRes(ch),
                    contentDescription = ch.name,
                    aspectClass = MediaAspectClass.POSTER_2_3,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(listOf(Color.Transparent, Color(0xBD07080F)))
                        )
                )
                val ratingChip = if (ch.imdbRating > 0f) {
                    String.format(Locale.US, "%.1f", ch.imdbRating)
                } else {
                    ch.formattedRating
                }
                StarRatingPill(
                    rating = ratingChip,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                )
                if (onFavoriteClick != null) {
                    IconButton(
                        onClick = onFavoriteClick,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .minimumInteractiveComponentSize()
                            .testTag("vod_bookmark_${ch.id}")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.56f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (ch.isFavorite) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                contentDescription = if (ch.isFavorite) "Remove from Watchlist" else "Add to Watchlist",
                                tint = if (ch.isFavorite) MaterialTheme.colorScheme.primary else PureWhite,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
                if (isRestricted) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Locked",
                        tint = WarningAmber,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                            .size(16.dp)
                    )
                }
            }
        }
        Column(
            modifier = Modifier.padding(top = 6.dp, start = 2.dp, end = 2.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = ch.name,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.5.sp),
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "$primaryGenre$yearSuffix",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun TikTokPreviewTile(
    item: ChannelWithPrograms,
    isRestricted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ch = item.channel
    Card(
        modifier = modifier
            .width(124.dp)
            .aspectRatio(9f / 14f)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("tiktok_tile_${ch.id}"),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f))
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            ChannelMediaArtwork(
                logoUrl = ch.logoUrl,
                streamUrl = ch.streamUrl,
                fallbackRes = genreBackdropRes(ch),
                contentDescription = ch.name,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0x22080B24), Color(0xEB080B24))
                        )
                    )
            )
            SourceTypeBadge(
                sourceType = ContentSourceType.TIKTOK,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
            )
            if (isRestricted) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "Locked",
                    tint = WarningAmber,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(16.dp)
                )
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = ch.name,
                    style = MaterialTheme.typography.labelLarge,
                    color = PureWhite,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = ch.creatorHandle.ifBlank { ch.durationLabel },
                    style = MaterialTheme.typography.labelSmall,
                    color = SauraIceBlue,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun CountrySelectorRail(
    countries: List<CountryInfo>,
    selectedCode: String,
    channelCounts: Map<String, Int>,
    onSelectCountry: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            CountryChip(
                flag = "🌍",
                label = "All Countries",
                count = channelCounts.values.sum(),
                selected = selectedCode == "ALL",
                onClick = { onSelectCountry("ALL") }
            )
        }
        items(countries, key = { it.code }) { country ->
            CountryChip(
                flag = country.flagEmoji,
                label = country.name,
                count = channelCounts[country.code.lowercase()] ?: 0,
                selected = selectedCode.equals(country.code, ignoreCase = true),
                onClick = { onSelectCountry(country.code) }
            )
        }
    }
}

@Composable
private fun CountryChip(
    flag: String,
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
        label = "countryChipBg"
    )
    val contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    Surface(
        modifier = Modifier
            .height(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("country_chip_$label"),
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(text = flag, style = MaterialTheme.typography.titleSmall)
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
            if (count > 0) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (selected) Color.Black.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = contentColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun CategoryFilterRow(
    categories: List<String>,
    selectedCategory: String,
    onSelectCategory: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(categories) { category ->
            val selected = category.equals(selectedCategory, ignoreCase = true)
            Surface(
                modifier = Modifier
                    .height(38.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable { onSelectCategory(category) }
                    .testTag("category_chip_$category"),
                shape = RoundedCornerShape(50),
                color = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(
                    1.dp,
                    if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                )
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = category,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun ChannelListCard(
    item: ChannelWithPrograms,
    isRestricted: Boolean,
    onClick: () -> Unit,
    onFavoriteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val channel = item.channel
    val now = System.currentTimeMillis()
    val progress = item.progressFraction(now)
    val subtitleLine = if (channel.contentType == ContentSourceType.LIVE_TV && item.currentProgram != null) {
        "Live: ${item.currentProgram.title}"
    } else {
        buildList {
            add(channel.category)
            if (channel.releaseYear > 0) add(channel.releaseYear.toString())
            if (channel.language.isNotBlank()) add(channel.language)
        }.joinToString(" • ")
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("channel_card_${channel.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.32f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ChannelLogoBadge(
                    logoUrl = channel.logoUrl,
                    channelName = channel.name,
                    size = 48.dp
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = channel.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isRestricted) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "Locked by parental control",
                                tint = WarningAmber,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    Text(
                        text = subtitleLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                val pillText = when {
                    channel.contentType == ContentSourceType.LIVE_TV -> "LIVE"
                    channel.imdbRating > 0f -> "★ ${String.format(Locale.US, "%.1f", channel.imdbRating)}"
                    else -> channel.qualityLabel.ifBlank { "HD" }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (channel.contentType == ContentSourceType.LIVE_TV) {
                        LiveCrimson.copy(alpha = 0.16f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                ) {
                    Text(
                        text = pillText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (channel.contentType == ContentSourceType.LIVE_TV) {
                            LiveCrimson
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                IconButton(
                    onClick = onFavoriteClick,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("favorite_toggle_${channel.id}")
                ) {
                    Icon(
                        imageVector = if (channel.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = if (channel.isFavorite) "Remove from favorites" else "Add to favorites",
                        tint = if (channel.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (channel.contentType == ContentSourceType.LIVE_TV && item.currentProgram != null) {
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }
        }
    }
}

@Composable
fun MiniPlayerBar(
    playbackState: PlaybackUiState,
    onOpenPlayer: (String) -> Unit,
    onTogglePlayPause: () -> Unit,
    onStopPlayback: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val channel = playbackState.activeChannel ?: return
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable { onOpenPlayer(channel.id) }
            .testTag("mini_player_bar"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
        tonalElevation = 8.dp,
        shadowElevation = 10.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ChannelLogoBadge(logoUrl = channel.logoUrl, channelName = channel.name, size = 38.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (playbackState.isCasting) {
                        Icon(
                            imageVector = Icons.Default.Tv,
                            contentDescription = "Casting",
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Casting to TV",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    } else {
                        if (channel.contentType.isAudioOnly) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = channel.contentType.shortLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                        Text(
                            text = "${channel.flagEmoji} ${channel.countryName} • ${channel.contentType.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            if (playbackState.isBuffering) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("mini_player_play_pause_button")
                ) {
                    Icon(
                        imageVector = if (playbackState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            if (onStopPlayback != null) {
                IconButton(
                    onClick = onStopPlayback,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("mini_player_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Stop Playback",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun SyncStatusBanner(
    isSyncing: Boolean,
    message: String?,
    isAdmin: Boolean = false,
    onSyncAllClick: () -> Unit,
    onDismissMessage: () -> Unit,
    onVerifyAndAddClick: (() -> Unit)? = null,
    onEditGenresClick: (() -> Unit)? = null,
    defaultSummary: String? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (isSyncing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                Icon(
                    imageVector = if (message != null || !isAdmin) Icons.Default.CheckCircle else Icons.Default.Sync,
                    contentDescription = "Stream verification status",
                    tint = if (message != null || !isAdmin) VerifiedEmerald else MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = message ?: defaultSummary ?: if (isAdmin) {
                    "Admin Verified HD Streams Active"
                } else {
                    "Verified HD Streams Ready • Zero Storage"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (isAdmin && onVerifyAndAddClick != null && !isSyncing) {
                TextButton(
                    onClick = onVerifyAndAddClick,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("home_verify_add_button")
                ) {
                    Text(
                        text = "Studio",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            } else if (!isAdmin && onEditGenresClick != null && !isSyncing) {
                TextButton(
                    onClick = onEditGenresClick,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("home_edit_genres_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Genres",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
            if (message != null && !isSyncing) {
                TextButton(
                    onClick = onDismissMessage,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text("OK", style = MaterialTheme.typography.labelLarge)
                }
            } else if (isAdmin && !isSyncing) {
                IconButton(
                    onClick = onSyncAllClick,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("verify_streams_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Verify stream links",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
fun ParentalPinDialog(
    prompt: PinPromptRequest,
    errorMessage: String?,
    onSubmitPin: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var pin by remember(prompt) { mutableStateOf("") }
    val title = when (prompt) {
        is PinPromptRequest.SetupNewPin -> "Set 4-Digit Parental PIN"
        is PinPromptRequest.SetupPinForKidsCorner -> "Set PIN for Kids Corner"
        is PinPromptRequest.ExitKidsCorner -> "Exit Kids Corner"
        is PinPromptRequest.UnlockChannel -> "Unlock ${prompt.channel.name}"
        is PinPromptRequest.ToggleChannelLock -> "Unlock Channel Setting"
        is PinPromptRequest.DisableParentalLock -> "Disable Parental Lock"
        is PinPromptRequest.ChangeMaxRating -> "Allow ${prompt.rating.label}"
    }
    val subtitle = when (prompt) {
        is PinPromptRequest.SetupNewPin -> "Create a 4-digit PIN to restrict streams by rating or lock."
        is PinPromptRequest.SetupPinForKidsCorner -> "Create a 4-digit parent PIN to lock and safely exit Kids Corner."
        is PinPromptRequest.ExitKidsCorner -> "Enter your parent PIN to leave Kids Corner."
        else -> "Enter your 4-digit parental PIN to continue."
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "Parental PIN lock",
                    tint = WarningAmber,
                    modifier = Modifier.size(30.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.testTag("parental_pin_default_hint")
                ) {
                    Text(
                        text = if (prompt is PinPromptRequest.SetupPinForKidsCorner || prompt is PinPromptRequest.SetupNewPin) {
                            "Recommended Default PIN: 1234"
                        } else {
                            "Default PIN: 1234 (unless changed in Settings)"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    repeat(4) { index ->
                        val filled = index < pin.length
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(if (filled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                .border(
                                    1.dp,
                                    if (filled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    CircleShape
                                )
                        )
                    }
                }

                if (errorMessage != null) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.labelLarge,
                        color = LiveCrimson
                    )
                }

                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("CLR", "0", "DEL")
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rows.forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            row.forEach { key ->
                                Surface(
                                    modifier = Modifier
                                        .size(62.dp, 48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            when (key) {
                                                "CLR" -> pin = ""
                                                "DEL" -> if (pin.isNotEmpty()) pin = pin.dropLast(1)
                                                else -> if (pin.length < 4) {
                                                    pin += key
                                                    if (pin.length == 4) {
                                                        onSubmitPin(pin)
                                                    }
                                                }
                                            }
                                        }
                                        .testTag("pin_key_$key"),
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (key == "DEL") {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.Backspace,
                                                contentDescription = "Delete digit",
                                                modifier = Modifier.size(18.dp)
                                            )
                                        } else {
                                            Text(
                                                text = key,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        }
    }
}

@Composable
fun EmptyStatePanel(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Icons.Default.SignalWifiOff,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(42.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (actionLabel != null && onAction != null) {
            Button(
                onClick = onAction,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(actionLabel)
            }
        }
    }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GenrePickerSheet(
    selectedGenres: List<String>,
    onToggleGenre: (String) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Personalize Your Genres",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Filter VOD Movies, Documentaries & YouTube For You rails",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (selectedGenres.isNotEmpty()) {
                    TextButton(onClick = onClear) {
                        Text("Clear")
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GenreCatalog.personalizationGenres.forEach { genre ->
                    val selected = selectedGenres.any { it.equals(genre, ignoreCase = true) }
                    FilterChip(
                        selected = selected,
                        onClick = { onToggleGenre(genre) },
                        label = { Text(genre) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("sheet_genre_${genre.lowercase()}")
                    )
                }
            }

            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("genre_picker_done_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = if (selectedGenres.isEmpty()) "Done" else "Apply (${selectedGenres.size} Genres)",
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MediaDetailPreviewSheet(
    item: ChannelWithPrograms,
    isRestricted: Boolean,
    onWatchClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRateClick: (() -> Unit)? = null,
    onWatchlistClick: (() -> Unit)? = null,
    onShareClick: (() -> Unit)? = null,
    onOpenSeriesEpisodes: (() -> Unit)? = null,
    onOpenReviewsClick: (() -> Unit)? = null,
    recapState: com.example.data.model.EpisodeRecapUiState = com.example.data.model.EpisodeRecapUiState.Idle,
    onRequestRecap: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val ch = item.channel
    val fallbackRes = genreBackdropRes(ch)
    val ctaLabel = when {
        isRestricted -> "Unlock with PIN"
        ch.contentType == ContentSourceType.VOD -> "Watch Movie"
        ch.contentType == ContentSourceType.YOUTUBE -> "Play Video"
        else -> "Watch Stream"
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MidnightNavy)
            ) {
                ChannelMediaArtwork(
                    logoUrl = ch.logoUrl,
                    streamUrl = ch.streamUrl,
                    fallbackRes = fallbackRes,
                    contentDescription = ch.name,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC080B24)))
                        )
                )
                SourceTypeBadge(
                    sourceType = ch.contentType,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                )
                if (ch.hasCriticalAcclaim) {
                    AcclaimBadgePill(
                        imdbRating = ch.imdbRating,
                        rottenTomatoesScore = ch.rottenTomatoesScore,
                        acclaimBadge = ch.acclaimBadge,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                    )
                } else {
                    StarRatingPill(
                        rating = ch.formattedRating,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                    )
                }
                QualityCaptionPills(
                    qualityLabel = ch.qualityLabel.ifBlank { "HD" },
                    hasCaptions = ch.hasCaptions,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = ch.name,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                val metaParts = buildList {
                    if (ch.isSeriesEpisode) add("${ch.seriesTitle} • ${ch.episodeCodeLabel}")
                    if (ch.creatorHandle.isNotBlank()) add(ch.creatorHandle)
                    if (ch.releaseYear > 0) add(ch.releaseYear.toString())
                    if (ch.durationLabel.isNotBlank()) add(ch.durationLabel)
                    if (ch.reviewCount > 0) add("${ch.reviewCount} reviews")
                    add(ch.maturityRating)
                }
                Text(
                    text = metaParts.joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (ch.acclaimBadge.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = ch.acclaimBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                ch.displayGenres.forEach { genre ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = genre,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                if (ch.hasCaptions) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ClosedCaption,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Subtitles",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }

            if (ch.description.isNotBlank()) {
                Text(
                    text = ch.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (onRequestRecap != null && ch.contentType != ContentSourceType.LIVE_TV && ch.contentType != ContentSourceType.RADIO_FM) {
                SpoilerSafeRecapBlock(
                    itemId = ch.id,
                    progressPct = 0,
                    recapState = recapState,
                    onRequestRecap = onRequestRecap
                )
            }

            if (ch.isSeriesEpisode && onOpenSeriesEpisodes != null) {
                Button(
                    onClick = {
                        onDismiss()
                        onOpenSeriesEpisodes()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("preview_sheet_series_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.VideoLibrary,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("View Series Collection (${ch.seriesTitle})")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        onDismiss()
                        onWatchClick()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("preview_sheet_watch_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = if (isRestricted) Icons.Default.Lock else Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(ctaLabel, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .height(50.dp)
                        .testTag("preview_sheet_favorite_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = if (ch.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Save to My List",
                        tint = if (ch.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (ch.isFavorite) "Saved" else "My List")
                }
            }

            // Secondary Quick Actions (Rate, Watchlist, Share)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onWatchlistClick != null) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onWatchlistClick()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("preview_sheet_watchlist_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlaylistAdd,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Watchlist", style = MaterialTheme.typography.labelMedium)
                    }
                }
                if (onRateClick != null) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onRateClick()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("preview_sheet_rate_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.StarOutline,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Rate", style = MaterialTheme.typography.labelMedium)
                    }
                }
                if (onShareClick != null) {
                    OutlinedButton(
                        onClick = onShareClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("preview_sheet_share_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Share", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            if (onOpenReviewsClick != null) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenReviewsClick()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("preview_sheet_reviews_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.RateReview,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Read & Write Community Reviews", fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun ContinueWatchingCard(
    entry: WatchHistoryEntity,
    onResumeClick: () -> Unit,
    onRemoveClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .width(226.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onResumeClick)
            .testTag("continue_watching_card_${entry.streamId}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(MidnightNavy)
            ) {
                ChannelMediaArtwork(
                    logoUrl = entry.thumbnailUrl,
                    fallbackRes = genreBackdropRes(
                        category = entry.category,
                        title = entry.title,
                        sourceType = ContentSourceType.fromName(entry.sourceType)
                    ),
                    contentDescription = entry.title,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(listOf(Color.Transparent, Color(0xB307080F)))
                        )
                )

                IconButton(
                    onClick = onRemoveClick,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(26.dp)
                        .background(Color.Black.copy(alpha = 0.58f), CircleShape)
                        .testTag("remove_continue_watching_${entry.streamId}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Remove from Continue Watching",
                        tint = PureWhite,
                        modifier = Modifier.size(14.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .background(PureWhite.copy(alpha = 0.92f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Resume",
                            tint = MidnightNavy,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color.Black.copy(alpha = 0.72f)
                    ) {
                        Text(
                            text = entry.remainingLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = PureWhite,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = { entry.progressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .align(Alignment.BottomCenter),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = Color.White.copy(alpha = 0.22f)
                )
            }

            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subText = if (entry.seriesId.isNotBlank() && entry.episodeNumber > 0) {
                    "S${entry.seasonNumber.coerceAtLeast(1)}:E${entry.episodeNumber} • ${entry.category.ifBlank { "Series" }}"
                } else {
                    entry.category.ifBlank { "VOD" }
                }
                Text(
                    text = subText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun SeriesCollectionCard(
    series: SeriesGroup,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .width(172.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("series_card_${series.seriesId}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
                    .background(MidnightNavy)
            ) {
                ChannelMediaArtwork(
                    logoUrl = series.posterUrl,
                    streamUrl = series.episodes.firstOrNull()?.channel?.streamUrl.orEmpty(),
                    fallbackRes = genreBackdropRes(
                        category = series.category,
                        genresCsv = series.genresCsv,
                        language = series.language,
                        title = series.title
                    ),
                    contentDescription = series.title,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(listOf(Color.Transparent, Color(0xAE07080F)))
                        )
                )

                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.72f),
                    border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.22f)),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                ) {
                    Text(
                        text = "${series.episodes.size} Eps",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }

                val seriesScore = if (series.imdbRating > 0f) {
                    String.format(Locale.US, "%.1f", series.imdbRating)
                } else {
                    series.ratingScore.toString()
                }
                StarRatingPill(
                    rating = seriesScore,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                )
            }

            Column(
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = series.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${series.language} • ${series.category}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SeriesDetailSheet(
    series: SeriesGroup,
    currentChannelId: String? = null,
    watchHistory: List<WatchHistoryEntity> = emptyList(),
    onEpisodeClick: (ChannelWithPrograms) -> Unit,
    onToggleEpisodeComplete: ((ChannelEntity, Boolean) -> Unit)? = null,
    recapState: com.example.data.model.EpisodeRecapUiState = com.example.data.model.EpisodeRecapUiState.Idle,
    onRequestRecap: ((progressPct: Int) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val seasons = remember(series.seriesId, series.episodes.size) { series.seasons }
    val isClassicChrono = remember(series.seriesId, series.title) {
        series.seriesId.startsWith("arc_series_") ||
            series.seriesId == "series_yt_mrbean" ||
            Regex("chaplin|keaton|stooges|slapstick|mr\\s*bean", RegexOption.IGNORE_CASE)
                .containsMatchIn(series.title)
    }
    val isCrimeYearWise = series.seriesKind == "CRIME_ANTHOLOGY"
    var episodeSortMode by remember(series.seriesId) {
        mutableStateOf(if (isClassicChrono) "OLDEST" else "EP_ASC")
    }
    var selectedSeason by remember(series.seriesId) {
        mutableStateOf<Int?>(if (isCrimeYearWise) seasons.firstOrNull() else null)
    }
    val historyByStreamId = remember(watchHistory) {
        watchHistory.associateBy { it.streamId }
    }
    val orderedEpisodes = remember(series.episodes, selectedSeason, episodeSortMode) {
        val seasonFiltered = selectedSeason?.let { s ->
            series.episodes.filter { it.channel.seasonNumber.coerceAtLeast(1) == s }
        } ?: series.episodes
        when (episodeSortMode) {
            "NEWEST" -> seasonFiltered.sortedWith(
                compareByDescending<ChannelWithPrograms> { it.channel.releaseYear }
                    .thenBy { it.channel.name.lowercase() }
            )
            "OLDEST" -> seasonFiltered.sortedWith(
                compareBy<ChannelWithPrograms> {
                    if (it.channel.releaseYear > 0) it.channel.releaseYear else Int.MAX_VALUE
                }.thenBy { it.channel.name.lowercase() }
            )
            "TITLE_ASC" -> seasonFiltered.sortedBy { it.channel.name.lowercase() }
            "TITLE_DESC" -> seasonFiltered.sortedByDescending { it.channel.name.lowercase() }
            else -> seasonFiltered.sortedWith(
                compareBy<ChannelWithPrograms>(
                    { it.channel.seasonNumber.coerceAtLeast(1) },
                    { it.channel.episodeNumber },
                    { it.channel.name }
                )
            )
        }
    }
    val ctaEpisode = remember(series.episodes, historyByStreamId, currentChannelId) {
        val sortedAll = series.episodes.sortedWith(
            compareBy<ChannelWithPrograms>(
                { it.channel.seasonNumber.coerceAtLeast(1) },
                { it.channel.episodeNumber },
                { it.channel.name }
            )
        )
        val resumeItem = sortedAll.firstOrNull { ep ->
            val h = historyByStreamId[ep.channel.id]
            h != null && !h.completed && h.positionMs > 0L
        }
        val firstUnwatched = sortedAll.firstOrNull { ep ->
            historyByStreamId[ep.channel.id]?.completed != true
        }
        val currentIdx = currentChannelId?.let { id ->
            sortedAll.indexOfFirst { it.channel.id == id }
        } ?: -1
        val nextAfterCurrent = if (currentIdx in 0 until sortedAll.lastIndex) sortedAll[currentIdx + 1] else null
        nextAfterCurrent ?: resumeItem ?: firstUnwatched ?: sortedAll.firstOrNull()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("series_detail_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .width(110.dp)
                        .aspectRatio(3f / 4f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MidnightNavy)
                ) {
                    ChannelMediaArtwork(
                        logoUrl = series.posterUrl,
                        streamUrl = series.episodes.firstOrNull()?.channel?.streamUrl.orEmpty(),
                        fallbackRes = genreBackdropRes(
                            category = series.category,
                            genresCsv = series.genresCsv,
                            language = series.language,
                            title = series.title
                        ),
                        contentDescription = series.title,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = series.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    val seriesMeta = buildList {
                        add(series.kindBadgeLabel)
                        add("${series.episodes.size} Sequential Eps")
                        if (series.releaseYear > 0) add(series.releaseYear.toString())
                        add(series.qualityLabel.ifBlank { "HD" })
                        add(series.language)
                    }.joinToString(" • ")
                    Text(
                        text = seriesMeta,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (series.hasCriticalAcclaim) {
                        AcclaimBadgePill(
                            imdbRating = series.imdbRating,
                            rottenTomatoesScore = series.rottenTomatoesScore,
                            acclaimBadge = series.acclaimBadge
                        )
                    } else {
                        StarRatingPill(rating = series.ratingScore.toString())
                    }
                    if (series.description.isNotBlank()) {
                        Text(
                            text = series.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (onRequestRecap != null) {
                val watchedEpisodes = series.episodes.count { historyByStreamId[it.channel.id]?.completed == true }
                val progressPct = if (series.episodes.isNotEmpty()) {
                    ((watchedEpisodes * 100f) / series.episodes.size).toInt()
                } else {
                    0
                }
                SpoilerSafeRecapBlock(
                    itemId = series.seriesId,
                    progressPct = progressPct,
                    recapState = recapState,
                    onRequestRecap = { onRequestRecap(progressPct) }
                )
            }

            val totalEps = series.episodes.size.coerceAtLeast(1)
            val completedEps = series.episodes.count { historyByStreamId[it.channel.id]?.completed == true }
            if (completedEps > 0 || series.seriesKind == "LEARNING_TRACK") {
                val frac = (completedEps.toFloat() / totalEps.toFloat()).coerceIn(0f, 1f)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (series.seriesKind == "LEARNING_TRACK") {
                                "Track Progress: $completedEps / ${series.episodes.size} steps completed"
                            } else {
                                "$completedEps / ${series.episodes.size} episodes completed"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = VerifiedEmerald,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${(frac * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    LinearProgressIndicator(
                        progress = { frac },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50)),
                        color = VerifiedEmerald,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                }
            }

            if (ctaEpisode != null) {
                val ctaHistory = historyByStreamId[ctaEpisode.channel.id]
                val isLearningTrack = series.seriesKind == "LEARNING_TRACK"
                val ctaPrefix = when {
                    currentChannelId != null && currentChannelId != ctaEpisode.channel.id -> "Play Next"
                    ctaHistory != null && !ctaHistory.completed && ctaHistory.positionMs > 0L -> "Resume"
                    isLearningTrack -> "Start"
                    else -> "Start Watching"
                }
                val ctaItemLabel = if (isLearningTrack) "Step ${ctaEpisode.channel.episodeNumber.coerceAtLeast(1)}" else ctaEpisode.channel.episodeCodeLabel
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            onDismiss()
                            onEpisodeClick(ctaEpisode)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("series_primary_cta_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "$ctaPrefix $ctaItemLabel",
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (orderedEpisodes.size > 1) {
                        OutlinedButton(
                            onClick = {
                                val pick = orderedEpisodes.random()
                                onDismiss()
                                onEpisodeClick(pick)
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("series_shuffle_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shuffle,
                                contentDescription = "Play random episode",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Shuffle")
                        }
                    }
                }
            }

            if (seasons.size > 1) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedSeason == null,
                            onClick = { selectedSeason = null },
                            label = { Text(if (isCrimeYearWise) "All Years" else "All Seasons") }
                        )
                    }
                    items(seasons) { s ->
                        val epCount = series.episodes.count { it.channel.seasonNumber.coerceAtLeast(1) == s }
                        FilterChip(
                            selected = selectedSeason == s,
                            onClick = { selectedSeason = s },
                            label = { Text("${series.seasonDisplayLabel(s)} ($epCount)") }
                        )
                    }
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val sortOptions = listOf(
                    "OLDEST" to "Oldest → Newest",
                    "NEWEST" to "Newest → Oldest",
                    "EP_ASC" to "Ep #",
                    "TITLE_ASC" to "A → Z",
                    "TITLE_DESC" to "Z → A"
                )
                items(sortOptions) { (mode, label) ->
                    FilterChip(
                        selected = episodeSortMode == mode,
                        onClick = { episodeSortMode = mode },
                        label = { Text(label) },
                        modifier = Modifier.testTag("series_sort_${mode.lowercase()}")
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

            Text(
                text = when {
                    episodeSortMode == "OLDEST" -> "Chronological Episodes (${orderedEpisodes.size} • Oldest → Newest)"
                    episodeSortMode == "NEWEST" -> "Latest Episodes (${orderedEpisodes.size} • Newest → Oldest)"
                    episodeSortMode == "TITLE_ASC" -> "Alphabetical (${orderedEpisodes.size} • A → Z)"
                    episodeSortMode == "TITLE_DESC" -> "Reverse Alphabetical (${orderedEpisodes.size} • Z → A)"
                    series.seriesKind == "LEARNING_TRACK" -> "Step-by-Step Training Track (Step 1 -> ${orderedEpisodes.size})"
                    else -> "Sequential Episode Guide (1 -> ${orderedEpisodes.size})"
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                orderedEpisodes.forEachIndexed { idx, episodeItem ->
                    val ep = episodeItem.channel
                    val isPlaying = currentChannelId == ep.id
                    val history = historyByStreamId[ep.id]
                    val isCompleted = history?.completed == true
                    val hasProgress = history != null && !isCompleted && history.progressFraction > 0.02f

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onDismiss()
                                onEpisodeClick(episodeItem)
                            }
                            .testTag("series_episode_item_${ep.id}"),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isPlaying) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            }
                        ),
                        border = if (isPlaying) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isPlaying) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                                    },
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (isPlaying) {
                                            Icon(
                                                imageVector = Icons.Default.PlayArrow,
                                                contentDescription = "Playing",
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        } else {
                                            Text(
                                                text = if (series.seriesKind == "LEARNING_TRACK") {
                                                    "Step ${ep.episodeNumber.coerceAtLeast(idx + 1)}"
                                                } else {
                                                    ep.episodeCodeLabel.ifBlank { "#${idx + 1}" }
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                            )
                                        }
                                    }
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${idx + 1}. ${ep.name}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val epMeta = buildList {
                                        if (ep.releaseYear > 0) add(ep.releaseYear.toString())
                                        add(ep.durationLabel.ifBlank { "Episode" })
                                        add(ep.qualityLabel.ifBlank { "HD" })
                                        if (isCompleted) add("Watched")
                                        else if (hasProgress && history != null) add(history.remainingLabel)
                                    }.joinToString(" • ")
                                    Text(
                                        text = epMeta,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isCompleted) VerifiedEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                if (onToggleEpisodeComplete != null) {
                                    IconButton(
                                        onClick = { onToggleEpisodeComplete(ep, !isCompleted) },
                                        modifier = Modifier.testTag("series_toggle_complete_${ep.id}")
                                    ) {
                                        Icon(
                                            imageVector = if (isCompleted) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                            contentDescription = if (isCompleted) "Mark ${ep.name} incomplete" else "Mark ${ep.name} complete",
                                            tint = if (isCompleted) VerifiedEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }

                                Icon(
                                    imageVector = if (isCompleted) Icons.Default.CheckCircle else Icons.Default.PlayCircle,
                                    contentDescription = if (isCompleted) "Watched Episode" else "Play Episode",
                                    tint = when {
                                        isPlaying -> MaterialTheme.colorScheme.primary
                                        isCompleted -> VerifiedEmerald
                                        else -> MaterialTheme.colorScheme.primary
                                    },
                                    modifier = Modifier.size(26.dp)
                                )
                            }

                            if (hasProgress && history != null) {
                                LinearProgressIndicator(
                                    progress = { history.progressFraction },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}

@Composable
fun RatingDialog(
    streamTitle: String,
    currentRating: Int,
    onRatingSubmit: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedStars by remember(currentRating) { mutableStateOf(currentRating.coerceIn(1, 5)) }
    val ratingDescription = when (selectedStars) {
        1 -> "Poor"
        2 -> "Fair"
        3 -> "Good"
        4 -> "Great"
        5 -> "Masterpiece!"
        else -> ""
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("rating_dialog"),
        title = {
            Text(
                text = "Rate \"$streamTitle\"",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Share your rating with the SauraTV community",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    (1..5).forEach { star ->
                        IconButton(
                            onClick = { selectedStars = star },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("star_rate_$star")
                        ) {
                            Icon(
                                imageVector = if (star <= selectedStars) Icons.Default.Star else Icons.Default.StarOutline,
                                contentDescription = "$star stars",
                                tint = if (star <= selectedStars) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                }
                Text(
                    text = ratingDescription,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onRatingSubmit(selectedStars)
                    onDismiss()
                },
                modifier = Modifier.testTag("submit_rating_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text("Submit Rating")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun LegalAndContentPolicyDialog(
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("legal_policy_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Default.Security,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "Privacy & Licensed Content",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "1. Authorized & Public-Domain Sources Only",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "SauraTV strictly indexes verified public-domain classics (pre-1929, US National Archives, and Internet Archive public-domain collections), Creative Commons CC-BY open cinema (Blender Studio), official creator YouTube embeds, and public free-to-air live broadcasters over HTTPS.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "2. Official External Portals & User Links",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "SauraTV hosts zero video files on its servers and never bypasses logins, paywalls, or DRM. Original Hindi, English, and Nepali stories are authored in-app and read aloud using your device's built-in Text-to-Speech engine. Official partner portals open directly in your browser. Users are responsible for ensuring any custom M3U8 link they add is authorized.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "3. Copyright & DMCA Takedown Contact",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "We respect intellectual property rights. Rights holders may report any link for removal or attribution update within 48 hours at prakashsuvedi@gmail.com, or unpublish/remove links immediately in Studio.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "4. Privacy, Parental PIN & Account Deletion",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Watch history, story bookmarks, custom watchlists, and parental PIN settings stay local on your device, with optional Google Sign-In cloud sync via Firebase. SauraTV never sells personal data. Signed-in users can permanently delete their account and cloud data anytime from Settings. Full policy: https://prakashsuvedi.github.io/SauraTV/privacy.html",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text("Close")
            }
        }
    )
}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WatchlistPickerSheet(
    streamId: String,
    streamTitle: String,
    watchlists: List<WatchlistEntity>,
    onCreateWatchlist: (String) -> Unit,
    onToggleWatchlist: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var newWatchlistName by remember { mutableStateOf("") }
    var showCreateField by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("watchlist_picker_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Add to Watchlist",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = streamTitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

            if (watchlists.isEmpty() && !showCreateField) {
                Text(
                    text = "No custom watchlists created yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    watchlists.forEach { list ->
                        val isContained = streamId in list.streamIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleWatchlist(list.id) }
                                .padding(vertical = 8.dp)
                                .testTag("watchlist_item_${list.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = list.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${list.streamIds.size} items",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Checkbox(
                                checked = isContained,
                                onCheckedChange = { onToggleWatchlist(list.id) }
                            )
                        }
                    }
                }
            }

            if (showCreateField) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newWatchlistName,
                        onValueChange = { newWatchlistName = it },
                        placeholder = { Text("Watchlist Name") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("new_watchlist_name_input"),
                        singleLine = true
                    )
                    Button(
                        onClick = {
                            if (newWatchlistName.isNotBlank()) {
                                onCreateWatchlist(newWatchlistName)
                                newWatchlistName = ""
                                showCreateField = false
                            }
                        },
                        modifier = Modifier.testTag("confirm_create_watchlist_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Text("Create")
                    }
                }
            } else {
                OutlinedButton(
                    onClick = { showCreateField = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_watchlist_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.PlaylistAdd,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("New Watchlist")
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}

@Composable
fun CuratedMoviePosterCard(
    movie: CuratedMovieEntry,
    displayRank: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fallbackRes = genreBackdropRes(
        category = movie.primaryGenre,
        genresCsv = movie.genres.joinToString(","),
        language = movie.languageBucket,
        title = movie.title
    )
    Card(
        modifier = modifier
            .width(154.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("curated_movie_card_${movie.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(
            width = 1.dp,
            color = if (movie.playableChannelId != null) VerifiedEmerald.copy(alpha = 0.65f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
        )
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(3f / 4f)
                    .background(MidnightNavy)
            ) {
                Image(
                    painter = painterResource(id = fallbackRes),
                    contentDescription = movie.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(listOf(Color(0x28080B24), Color(0xE0080B24)))
                        )
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (movie.isAdditionalRecommendation) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                ) {
                    Text(
                        text = if (movie.isAdditionalRecommendation) "SIMILAR" else "#$displayRank",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Black,
                        color = if (movie.isAdditionalRecommendation) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                AcclaimBadgePill(
                    imdbRating = movie.imdbRating,
                    rottenTomatoesScore = 0,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (movie.playableChannelId != null) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = VerifiedEmerald
                        ) {
                            Text(
                                text = "PLAY FREE",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = PureWhite,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    } else if (movie.hindiDubAvailable) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MidnightNavy.copy(alpha = 0.88f),
                            border = BorderStroke(1.dp, SauraIceBlue.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "HINDI",
                                style = MaterialTheme.typography.labelSmall,
                                color = SauraIceBlue,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = movie.title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${movie.year} • ${movie.primaryGenre}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (movie.playableChannelId != null) "Play In-App • ${movie.shortLanguageLabel}" else movie.shortLanguageLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (movie.playableChannelId != null) VerifiedEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun CuratedMovieListCard(
    movie: CuratedMovieEntry,
    displayRank: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fallbackRes = genreBackdropRes(
        category = movie.primaryGenre,
        genresCsv = movie.genres.joinToString(","),
        language = movie.languageBucket,
        title = movie.title
    )
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("curated_list_card_${movie.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(64.dp)
                    .aspectRatio(3f / 4f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MidnightNavy)
            ) {
                Image(
                    painter = painterResource(id = fallbackRes),
                    contentDescription = movie.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (movie.isAdditionalRecommendation) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(4.dp)
                ) {
                    Text(
                        text = if (movie.isAdditionalRecommendation) "★" else "#$displayRank",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Black,
                        color = if (movie.isAdditionalRecommendation) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = movie.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${movie.year} • ${movie.genres.joinToString(", ")} • ${movie.shortLanguageLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.tertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AcclaimBadgePill(imdbRating = movie.imdbRating, rottenTomatoesScore = 0)
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = VerifiedEmerald.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, VerifiedEmerald.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = "Play In-App",
                            style = MaterialTheme.typography.labelSmall,
                            color = VerifiedEmerald,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CuratedMovieDetailSheet(
    movie: CuratedMovieEntry,
    similarMovies: List<CuratedMovieEntry>,
    playableChannel: ChannelEntity?,
    userRating: Int?,
    onPlayFreeChannel: (ChannelEntity) -> Unit,
    onSelectSimilarMovie: (CuratedMovieEntry) -> Unit,
    onRateClick: () -> Unit,
    onWatchlistClick: () -> Unit,
    onShareClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val fallbackRes = genreBackdropRes(
        category = movie.primaryGenre,
        genresCsv = movie.genres.joinToString(","),
        language = movie.languageBucket,
        title = movie.title
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("curated_movie_detail_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MidnightNavy)
            ) {
                Image(
                    painter = painterResource(id = fallbackRes),
                    contentDescription = movie.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(listOf(Color(0x28080B24), Color(0xD8080B24)))
                        )
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (movie.isAdditionalRecommendation) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = if (movie.isAdditionalRecommendation) "SIMILAR PICK" else "RANK #${movie.bestRank} • ${movie.primaryGenre.uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (movie.isAdditionalRecommendation) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
                AcclaimBadgePill(
                    imdbRating = movie.imdbRating,
                    rottenTomatoesScore = 0,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (movie.hindiDubAvailable) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MidnightNavy.copy(alpha = 0.88f),
                            border = BorderStroke(1.dp, SauraIceBlue.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = "Hindi Audio Available",
                                style = MaterialTheme.typography.labelSmall,
                                color = SauraIceBlue,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                    if (playableChannel != null) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = VerifiedEmerald
                        ) {
                            Text(
                                text = "FREE STREAM IN-APP",
                                style = MaterialTheme.typography.labelSmall,
                                color = PureWhite,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = movie.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${movie.year} • ${movie.shortLanguageLabel} • IMDb ${movie.formattedImdb}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                movie.genres.forEach { genre ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = genre,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Text(
                text = movie.synopsis,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (playableChannel != null) {
                Button(
                    onClick = {
                        onDismiss()
                        onPlayFreeChannel(playableChannel)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("curated_play_free_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Play Free in SauraTV", fontWeight = FontWeight.Bold)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onWatchlistClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("curated_watchlist_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.PlaylistAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Watchlist", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onRateClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("curated_rate_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.StarOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (userRating != null) "Rated $userRating★" else "Rate",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                OutlinedButton(
                    onClick = onShareClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("curated_share_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Share", style = MaterialTheme.typography.labelMedium)
                }
            }

            if (similarMovies.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                Text(
                    text = "Similar Acclaimed Titles (${similarMovies.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(similarMovies, key = { "sim_${it.id}" }) { similar ->
                        CuratedMoviePosterCard(
                            movie = similar,
                            displayRank = similar.bestRank,
                            onClick = { onSelectSimilarMovie(similar) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun ThemePaletteSwitcherSection(
    selectedPalette: ThemePalette,
    onSelectPalette: (ThemePalette) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ThemePalette.entries.forEach { palette ->
            val isSelected = selectedPalette == palette
            val swatches = remember(palette) { palette.previewSwatches() }
            val canvasColor = swatches[0]
            val surfaceColor = swatches[1]
            val primaryColor = swatches[2]
            val accentColor = swatches[3]

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onSelectPalette(palette) }
                    .testTag("theme_palette_${palette.name}"),
                shape = RoundedCornerShape(16.dp),
                color = if (isSelected) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.6f)
                },
                border = BorderStroke(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                    }
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Mini live palette card swatch preview
                    Surface(
                        modifier = Modifier.size(width = 64.dp, height = 48.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = canvasColor,
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(6.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(14.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(surfaceColor)
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(primaryColor)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(accentColor)
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = palette.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = primaryColor.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = if (palette.isDark) "Dark" else "Light",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (palette.isDark) accentColor else primaryColor,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                        Text(
                            text = palette.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Selected palette",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemePalettePickerSheet(
    selectedPalette: ThemePalette,
    onSelectPalette: (ThemePalette) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("theme_palette_picker_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Choose Color Palette",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Instantly switch SauraTV between Cinematic Dark, Vibrant Neon, and Clean Minimalist themes.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            ThemePaletteSwitcherSection(
                selectedPalette = selectedPalette,
                onSelectPalette = { palette ->
                    onSelectPalette(palette)
                }
            )
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}
