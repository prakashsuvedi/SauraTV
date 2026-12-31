package com.example.ui.screens

import android.annotation.SuppressLint
import android.app.PictureInPictureParams
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import android.os.Build
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Headset
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.VideoLibrary
import com.example.notifications.LiveReminderScheduler
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.text.style.TextAlign
import com.example.ui.components.RatingDialog
import com.example.ui.components.SeriesDetailSheet
import com.example.ui.components.WatchlistPickerSheet
import com.example.ui.theme.SauraCobaltBlue
import com.example.ui.theme.PureWhite
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toAndroidRectF
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toRect
import androidx.media3.common.C
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.compose.ContentFrame
import androidx.media3.ui.compose.SURFACE_TYPE_TEXTURE_VIEW
import com.example.data.model.ChannelEntity
import com.example.data.model.ContentSourceType
import com.example.data.model.VerificationStatus
import com.example.player.PlaybackUiState
import com.example.player.StreamUrlUtils
import com.example.player.TrackOption
import com.example.player.VideoQualityPreset
import com.example.ui.components.AcclaimBadgePill
import com.example.ui.components.ChannelListCard
import com.example.ui.components.ChannelLogoBadge
import com.example.ui.components.LiveVerificationBadge
import com.example.ui.components.PrismCastButton
import com.example.ui.components.SourceTypeBadge
import com.example.ui.components.StarRatingPill
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.PrismAmber
import com.example.ui.theme.PrismCoral
import com.example.ui.theme.SoftLavender
import com.example.ui.theme.StreamingBlue
import com.example.ui.viewmodel.OttMainUiState
import kotlinx.coroutines.delay
import java.util.Locale

internal fun Context.findActivity(): ComponentActivity {
    var current = this
    while (current is ContextWrapper) {
        if (current is ComponentActivity) return current
        current = current.baseContext
    }
    throw IllegalStateException("PlayerScreen must be hosted inside a ComponentActivity")
}

private fun safeAspectRatio(videoSize: VideoSize): Rational {
    if (videoSize == VideoSize.UNKNOWN || videoSize.width <= 0 || videoSize.height <= 0) {
        return Rational(16, 9)
    }
    val raw = videoSize.width.toFloat() / videoSize.height.toFloat()
    val clamped = raw.coerceIn(1f / 2.35f, 2.35f)
    val scaledW = (clamped * 1000).toInt().coerceAtLeast(1)
    return Rational(scaledW, 1000)
}

private fun formatDurationMs(ms: Long): String {
    if (ms <= 0L || ms == C.TIME_UNSET) return "00:00"
    val totalSec = ms / 1000L
    val hours = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return if (hours > 0L) {
        "%d:%02d:%02d".format(hours, mins, secs)
    } else {
        "%02d:%02d".format(mins, secs)
    }
}

private fun formatStreamSpeedTelemetry(bytesPerSec: Long, bandwidthBps: Long): String {
    val effectiveBytes = if (bytesPerSec > 0L) bytesPerSec else (bandwidthBps / 8L).coerceAtLeast(0L)
    if (effectiveBytes <= 0L) return "0.00 MB/s"
    val mbPerSec = effectiveBytes / (1024.0 * 1024.0)
    val mbps = if (bandwidthBps > 0L) bandwidthBps / 1_000_000.0 else (effectiveBytes * 8.0) / 1_000_000.0
    val primary = if (mbPerSec >= 0.01) {
        String.format(Locale.US, "%.2f MB/s", mbPerSec)
    } else {
        "${(effectiveBytes / 1024L).coerceAtLeast(1L)} KB/s"
    }
    return if (mbps >= 0.1) {
        "$primary (${String.format(Locale.US, "%.1f", mbps)} Mb/s)"
    } else {
        primary
    }
}

@SuppressLint("SetJavaScriptEnabled")
@kotlin.OptIn(ExperimentalMaterial3Api::class)
@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    channelId: String,
    uiState: OttMainUiState,
    playbackState: PlaybackUiState,
    isInPipMode: Boolean,
    isChannelRestricted: (ChannelEntity) -> Boolean,
    onEnsurePlaying: (String) -> Unit,
    onWatchChannel: (ChannelEntity) -> Unit,
    onToggleFavorite: (ChannelEntity) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekToLiveEdge: () -> Unit,
    onSelectAudioTrack: (TrackOption) -> Unit,
    onSelectSubtitleTrack: (TrackOption) -> Unit,
    onDisableSubtitles: () -> Unit,
    onSetPreferredLanguage: (String) -> Unit,
    onSelectVideoQuality: (VideoQualityPreset) -> Unit = {},
    onSavePlaybackProgress: (ChannelEntity, Long, Long) -> Unit = { _, _, _ -> },
    onSetPlaybackSpeed: (Float) -> Unit = {},
    onSetAudioOnlyMode: (Boolean) -> Unit = {},
    onSetSleepTimerMinutes: (Int) -> Unit = {},
    onSetSleepTimerEndOfEpisode: (Boolean) -> Unit = {},
    onDismissSleepTimerNotice: () -> Unit = {},
    onSubmitRating: (String, Int) -> Unit = { _, _ -> },
    onCreateWatchlist: (String) -> Unit = {},
    onToggleWatchlist: (String, String) -> Unit = { _, _ -> },
    onFindNextEpisode: (String) -> ChannelEntity? = { null },
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }

    LaunchedEffect(channelId) {
        if (playbackState.activeChannel?.id != channelId) {
            onEnsurePlaying(channelId)
        }
    }

    var isFullscreen by remember { mutableStateOf(false) }
    var controlsVisible by remember { mutableStateOf(true) }
    var showAudioSheet by remember { mutableStateOf(false) }
    var showQualitySheet by remember { mutableStateOf(false) }
    var showTheaterToolsSheet by remember { mutableStateOf(false) }
    var showSleepTimerSheet by remember { mutableStateOf(false) }
    var showChannelZapperSheet by remember { mutableStateOf(false) }
    var showRatingDialog by remember { mutableStateOf(false) }
    var showWatchlistSheet by remember { mutableStateOf(false) }
    var showSeriesSheet by remember { mutableStateOf(false) }
    var upNextDismissedForStreamId by remember { mutableStateOf<String?>(null) }
    var upNextCountdownSeconds by remember { mutableIntStateOf(5) }

    val activeItem = remember(uiState.allChannels, playbackState.activeChannel, channelId) {
        uiState.allChannels.firstOrNull { it.channel.id == (playbackState.activeChannel?.id ?: channelId) }
    }
    val activeChannel = playbackState.activeChannel ?: activeItem?.channel
    val detectedResolutionLabel = remember(playbackState.videoSize, activeChannel, playbackState.selectedVideoQuality) {
        val h = playbackState.videoSize.height
        when {
            h >= 2160 -> "4K"
            h >= 1080 -> "1080p"
            h >= 720 -> "720p"
            h > 0 -> "${h}p"
            else -> activeChannel?.qualityLabel?.ifBlank { playbackState.selectedVideoQuality.shortLabel } ?: "HD"
        }
    }
    val isWebEmbed = remember(activeChannel) {
        activeChannel?.let { StreamUrlUtils.isWebEmbedStream(it.streamUrl, it.contentType) } ?: false
    }
    val isVodOrSeekable = remember(activeChannel, isWebEmbed) {
        !isWebEmbed && activeChannel != null && activeChannel.contentType != ContentSourceType.LIVE_TV
    }

    val isAudioBroadcast = activeChannel?.contentType?.isAudioOnly == true

    com.example.ui.components.KeepScreenAwake(
        enabled = (playbackState.isPlaying || playbackState.isBuffering || isWebEmbed) &&
            !playbackState.audioOnlyMode &&
            !isAudioBroadcast &&
            !uiState.sleepTimerPausedNotice
    )

    var vodPositionMs by remember { mutableLongStateOf(0L) }
    var vodDurationMs by remember { mutableLongStateOf(0L) }
    var isScrubbing by remember { mutableStateOf(false) }

    LaunchedEffect(playbackState.player, isVodOrSeekable) {
        val player = playbackState.player ?: return@LaunchedEffect
        while (isVodOrSeekable) {
            if (!isScrubbing) {
                vodPositionMs = player.currentPosition.coerceAtLeast(0L)
                vodDurationMs = player.duration.takeIf { it > 0L && it != C.TIME_UNSET } ?: 0L
            }
            delay(500L)
        }
    }

    // Playback Progress Heartbeat (Persist progress to Room & Cloud every 3s)
    LaunchedEffect(playbackState.isPlaying, activeChannel) {
        val player = playbackState.player ?: return@LaunchedEffect
        val channel = activeChannel ?: return@LaunchedEffect
        while (playbackState.isPlaying) {
            delay(3000L)
            val pos = player.currentPosition
            val dur = player.duration.takeIf { it > 0L && it != C.TIME_UNSET } ?: 0L
            if (pos > 0L && dur > 0L) {
                onSavePlaybackProgress(channel, pos, dur)
            }
        }
    }

    DisposableEffect(activeChannel, playbackState.player) {
        onDispose {
            val player = playbackState.player
            val channel = activeChannel
            if (player != null && channel != null) {
                val pos = player.currentPosition
                val dur = player.duration.takeIf { it > 0L && it != C.TIME_UNSET } ?: 0L
                if (pos > 0L && dur > 0L) {
                    onSavePlaybackProgress(channel, pos, dur)
                }
            }
        }
    }

    LaunchedEffect(
        controlsVisible,
        playbackState.isPlaying,
        isAudioBroadcast,
        isWebEmbed,
        isScrubbing,
        showAudioSheet,
        showQualitySheet,
        showTheaterToolsSheet,
        showSleepTimerSheet,
        showChannelZapperSheet
    ) {
        val anySheetOpen = showAudioSheet || showQualitySheet || showTheaterToolsSheet || showSleepTimerSheet || showChannelZapperSheet
        if (controlsVisible && playbackState.isPlaying && !isAudioBroadcast && !isWebEmbed && !isScrubbing && !anySheetOpen) {
            delay(4000L)
            controlsVisible = false
        }
    }

    // Up-Next Auto Play Logic for Series
    val nextEpisode = remember(activeChannel?.id, uiState.seriesGroups) {
        activeChannel?.id?.let { onFindNextEpisode(it) }
    }
    val liveNeighborChannels = remember(activeChannel?.id, activeChannel?.contentType, uiState.liveTvChannels) {
        if (activeChannel?.contentType != ContentSourceType.LIVE_TV || uiState.liveTvChannels.size <= 1) {
            null to null
        } else {
            val list = uiState.liveTvChannels
            val idx = list.indexOfFirst { it.channel.id == activeChannel.id }
            if (idx == -1) {
                list.last().channel to list.first().channel
            } else {
                val prev = list[(idx - 1 + list.size) % list.size].channel
                val next = list[(idx + 1) % list.size].channel
                prev to next
            }
        }
    }
    val prevLiveChannel = liveNeighborChannels.first
    val nextLiveChannel = liveNeighborChannels.second
    val isNearEnd = remember(vodPositionMs, vodDurationMs, activeChannel) {
        vodDurationMs > 8000L && vodPositionMs >= (vodDurationMs - 6000L) && activeChannel?.isSeriesEpisode == true
    }
    val showUpNextOverlay = nextEpisode != null && isNearEnd && upNextDismissedForStreamId != activeChannel?.id

    LaunchedEffect(showUpNextOverlay, activeChannel?.id) {
        if (showUpNextOverlay) {
            upNextCountdownSeconds = 5
            while (upNextCountdownSeconds > 0) {
                delay(1000L)
                upNextCountdownSeconds -= 1
            }
            if (nextEpisode != null && upNextDismissedForStreamId != activeChannel?.id) {
                onWatchChannel(nextEpisode)
            }
        }
    }

    val shouldEnterPip by rememberUpdatedState(
        newValue = !isWebEmbed && playbackState.isPlaying && !playbackState.isCasting
    )

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
        DisposableEffect(context) {
            val listener = Runnable {
                if (shouldEnterPip) {
                    val params = PictureInPictureParams.Builder()
                        .setAspectRatio(safeAspectRatio(playbackState.videoSize))
                        .build()
                    activity.enterPictureInPictureMode(params)
                }
            }
            activity.addOnUserLeaveHintListener(listener)
            onDispose { activity.removeOnUserLeaveHintListener(listener) }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                runCatching {
                    activity.setPictureInPictureParams(
                        PictureInPictureParams.Builder()
                            .setAutoEnterEnabled(false)
                            .build()
                    )
                }
            }
        }
    }

    val toggleFullscreen = {
        isFullscreen = !isFullscreen
        activity.requestedOrientation = if (isFullscreen) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    BackHandler(enabled = isFullscreen) {
        toggleFullscreen()
    }

    val enterPipNow = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !isWebEmbed) {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(safeAspectRatio(playbackState.videoSize))
                .build()
            activity.enterPictureInPictureMode(params)
        }
    }

    val pipModifier = Modifier.onGloballyPositioned { layoutCoordinates ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val builder = PictureInPictureParams.Builder()
            if (shouldEnterPip) {
                val rect = layoutCoordinates.boundsInWindow().toAndroidRectF().toRect()
                if (!rect.isEmpty) {
                    builder.setSourceRectHint(rect)
                }
                builder.setAspectRatio(safeAspectRatio(playbackState.videoSize))
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                builder.setAutoEnterEnabled(shouldEnterPip)
            }
            runCatching { activity.setPictureInPictureParams(builder.build()) }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(if (isFullscreen || isInPipMode) Color.Black else MaterialTheme.colorScheme.background)
            .then(if (!isInPipMode && !isFullscreen) Modifier.statusBarsPadding().navigationBarsPadding() else Modifier)
    ) {
        // Unified Video / WebEmbed Surface
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (isFullscreen || isInPipMode) {
                        Modifier.fillMaxSize()
                    } else {
                        Modifier.aspectRatio(16f / 9f)
                    }
                )
                .background(Color.Black)
                .then(pipModifier)
                .clickable(enabled = !isInPipMode && !isWebEmbed) { controlsVisible = !controlsVisible }
                .testTag("player_video_surface")
        ) {
            if (isWebEmbed && activeChannel != null) {
                val embedUrl = remember(activeChannel.streamUrl, activeChannel.contentType) {
                    val ytId = StreamUrlUtils.extractYouTubeVideoId(activeChannel.streamUrl)
                    val ttId = StreamUrlUtils.extractTikTokVideoId(activeChannel.streamUrl)
                    when {
                        ytId != null -> StreamUrlUtils.buildYouTubeEmbedUrl(ytId)
                        ttId != null -> StreamUrlUtils.buildTikTokEmbedUrl(ttId)
                        else -> activeChannel.streamUrl
                    }
                }
                key(embedUrl) {
                    com.example.ui.components.SafeEmbedWebView(
                        embedUrl = embedUrl,
                        externalUrl = activeChannel.streamUrl,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Minimal Top Bar over WebView so Back & Fullscreen always remain accessible
                if (!isInPipMode) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent)))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { if (isFullscreen) toggleFullscreen() else onBack() },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("player_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = Color.White
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (activeChannel.isSeriesEpisode) {
                                IconButton(
                                    onClick = { showSeriesSheet = true },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("embed_episodes_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.VideoLibrary,
                                        contentDescription = "Series Episodes",
                                        tint = Color.White
                                    )
                                }
                            }
                            if (nextEpisode != null) {
                                IconButton(
                                    onClick = { onWatchChannel(nextEpisode) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("embed_next_episode_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SkipNext,
                                        contentDescription = "Next Episode (${nextEpisode.episodeCodeLabel})",
                                        tint = PrismAmber
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(activeChannel.streamUrl)))
                                    }
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.OpenInNew,
                                    contentDescription = "Open Externally",
                                    tint = PrismAmber
                                )
                            }
                            IconButton(
                                onClick = toggleFullscreen,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                                    contentDescription = "Fullscreen",
                                    tint = Color.White
                                )
                            }
                        }
                    }
                }

                if (!isInPipMode) {
                    StreamTelemetryLowerBadge(
                        qualityLabel = detectedResolutionLabel,
                        speedLabel = formatStreamSpeedTelemetry(
                            bytesPerSec = playbackState.measuredBytesPerSec,
                            bandwidthBps = playbackState.streamBandwidthBps
                        ),
                        isActive = playbackState.measuredBytesPerSec > 0L || playbackState.streamBandwidthBps > 0L,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 10.dp, bottom = 46.dp)
                    )
                }
            } else {
                val player = playbackState.player
                if (player != null) {
                    key(playbackState.deviceInfo) {
                        ContentFrame(
                            player = player,
                            modifier = Modifier.fillMaxSize(),
                            surfaceType = SURFACE_TYPE_TEXTURE_VIEW,
                            contentScale = ContentScale.Fit
                        )
                    }
                }

                if (playbackState.isCasting) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(ObsidianNight.copy(alpha = 0.92f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tv,
                                contentDescription = "Casting to Chromecast",
                                tint = PrismAmber,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = "Casting to Chromecast TV",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            activeChannel?.let {
                                Text(
                                    text = "${it.name} • ${it.countryName}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFF94A3B8)
                                )
                            }
                        }
                    }
                }

                if (isAudioBroadcast && activeChannel != null && !playbackState.isCasting) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        MidnightNavy,
                                        Color(0xFF15193B),
                                        ObsidianNight
                                    )
                                )
                            )
                            .testTag("player_audio_studio_stage"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 24.dp)
                        ) {
                            ChannelLogoBadge(
                                logoUrl = activeChannel.logoUrl,
                                channelName = activeChannel.name,
                                size = 76.dp
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = SauraCobaltBlue.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, SauraCobaltBlue.copy(alpha = 0.65f))
                            ) {
                                Text(
                                    text = if (activeChannel.contentType == ContentSourceType.RADIO_FM) {
                                        "LIVE FM RADIO • ${activeChannel.qualityLabel.ifBlank { "STREAM" }}"
                                    } else {
                                        "PODCAST AUDIO • ${activeChannel.countryName}"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = SoftLavender,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                text = activeChannel.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = PureWhite,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "${activeChannel.flagEmoji} ${activeChannel.countryName} • ${activeChannel.language}",
                                style = MaterialTheme.typography.bodySmall,
                                color = SoftLavender.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Audio-Only Mode Overlay
                if (playbackState.audioOnlyMode && !isInPipMode) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xEE080B24)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Headset,
                                contentDescription = null,
                                tint = SauraCobaltBlue,
                                modifier = Modifier.size(52.dp)
                            )
                            Text(
                                text = "Audio-Only Background Mode",
                                style = MaterialTheme.typography.titleLarge,
                                color = PureWhite,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Video decoder is disabled to conserve data and battery. Audio streaming continues.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SoftLavender,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(4.dp))
                            Button(
                                onClick = { onSetAudioOnlyMode(false) },
                                colors = ButtonDefaults.buttonColors(containerColor = SauraCobaltBlue),
                                modifier = Modifier.testTag("enable_video_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Tv,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Enable Video")
                            }
                        }
                    }
                }

                // In-Player Up Next 5-Second Countdown Overlay for Series
                if (showUpNextOverlay && nextEpisode != null && !isInPipMode) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(bottom = 60.dp, end = 16.dp)
                            .width(280.dp)
                    ) {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.9f)),
                            border = BorderStroke(1.5.dp, SauraCobaltBlue),
                            modifier = Modifier.testTag("up_next_auto_play_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Up Next in ${upNextCountdownSeconds}s",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = SauraCobaltBlue
                                    )
                                    IconButton(
                                        onClick = { upNextDismissedForStreamId = activeChannel?.id },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Cancel Up Next",
                                            tint = PureWhite,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = nextEpisode.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = PureWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${nextEpisode.seriesTitle} • ${nextEpisode.episodeCodeLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SoftLavender
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { onWatchChannel(nextEpisode) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(38.dp)
                                            .testTag("play_next_episode_now_button"),
                                        colors = ButtonDefaults.buttonColors(containerColor = SauraCobaltBlue),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("Play Now")
                                    }
                                    OutlinedButton(
                                        onClick = { upNextDismissedForStreamId = activeChannel?.id },
                                        modifier = Modifier.height(38.dp),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text("Cancel")
                                    }
                                }
                            }
                        }
                    }
                }

                if (playbackState.isBuffering && !isInPipMode) {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = PrismAmber
                    )
                }

                if (playbackState.errorMessage != null && !isInPipMode) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.86f))
                            .padding(16.dp)
                    ) {
                        IconButton(
                            onClick = { if (isFullscreen) toggleFullscreen() else onBack() },
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = Color.White
                            )
                        }
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(horizontal = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = if (playbackState.isOffline) "You Are Offline" else "Stream Connection Interrupted",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = playbackState.errorMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFCBD5E1)
                            )
                            Button(onClick = { activeChannel?.let { onEnsurePlaying(it.id) } }) {
                                Icon(imageVector = Icons.Default.Refresh, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Retry")
                            }
                        }
                    }
                }

                // Paused-by-Sleep-Timer Banner
                if (uiState.sleepTimerPausedNotice && !playbackState.isPlaying && !isInPipMode) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.78f))
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                            border = BorderStroke(1.5.dp, SauraCobaltBlue),
                            modifier = Modifier
                                .width(290.dp)
                                .testTag("sleep_timer_paused_banner")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Bedtime,
                                    contentDescription = null,
                                    tint = SauraCobaltBlue,
                                    modifier = Modifier.size(34.dp)
                                )
                                Text(
                                    text = "Sleep Timer Paused Playback",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Playback paused automatically to let you rest. Your spot is saved.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SoftLavender,
                                    textAlign = TextAlign.Center
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = onTogglePlayPause,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("sleep_timer_resume_button"),
                                        colors = ButtonDefaults.buttonColors(containerColor = SauraCobaltBlue)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("Resume")
                                    }
                                    OutlinedButton(
                                        onClick = onDismissSleepTimerNotice,
                                        modifier = Modifier.testTag("sleep_timer_dismiss_button")
                                    ) {
                                        Text("Dismiss")
                                    }
                                }
                            }
                        }
                    }
                }

                // Active Sleep Timer Countdown Pill (Always visible while timer is armed)
                val timerRem = uiState.sleepTimerRemainingMs
                if ((timerRem != null || uiState.sleepTimerEndOfEpisode) && !isInPipMode) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(start = 12.dp, top = if (controlsVisible) 52.dp else 12.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { showSleepTimerSheet = true }
                            .testTag("player_sleep_timer_badge"),
                        shape = RoundedCornerShape(50),
                        color = MidnightNavy.copy(alpha = 0.84f),
                        border = BorderStroke(1.dp, SauraCobaltBlue)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bedtime,
                                contentDescription = "Active sleep timer",
                                tint = SoftLavender,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (timerRem != null) {
                                    "Pause in ${formatDurationMs(timerRem)}"
                                } else {
                                    "Pause at End of Ep"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = PureWhite,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                val failoverText = playbackState.backupFailoverNotice
                    ?: if (playbackState.usingBackupStream) "Backup Stream Active" else null
                if (!failoverText.isNullOrBlank() && !isInPipMode && playbackState.errorMessage == null) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(end = 12.dp, top = if (controlsVisible) 52.dp else 12.dp)
                            .testTag("player_backup_failover_badge"),
                        shape = RoundedCornerShape(50),
                        color = Color(0xCC0F172A),
                        border = BorderStroke(1.dp, PrismAmber.copy(alpha = 0.85f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Backup stream active",
                                tint = PrismAmber,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = failoverText,
                                style = MaterialTheme.typography.labelSmall,
                                color = PureWhite,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // ExoPlayer Overlay Controls
                androidx.compose.animation.AnimatedVisibility(
                    visible = controlsVisible && !isInPipMode && playbackState.errorMessage == null && !uiState.sleepTimerPausedNotice,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color.Black.copy(alpha = 0.72f),
                                        Color.Transparent,
                                        Color.Black.copy(alpha = 0.82f)
                                    )
                                )
                            )
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        // Top Bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.TopCenter),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                IconButton(
                                    onClick = {
                                        if (isFullscreen) toggleFullscreen() else onBack()
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("player_back_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back",
                                        tint = Color.White
                                    )
                                }
                                activeChannel?.let { ch ->
                                    Text(
                                        text = "${ch.flagEmoji} ${ch.name}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable { showQualitySheet = true }
                                        .testTag("player_quality_pill"),
                                    shape = RoundedCornerShape(50),
                                    color = StreamingBlue.copy(alpha = 0.78f)
                                ) {
                                    Text(
                                        text = detectedResolutionLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                PrismCastButton()
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    IconButton(
                                        onClick = enterPipNow,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("player_pip_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PictureInPictureAlt,
                                            contentDescription = "Enter Picture-in-Picture",
                                            tint = Color.White
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { showAudioSheet = true },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("player_audio_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ClosedCaption,
                                        contentDescription = "Audio and subtitle tracks",
                                        tint = if (!playbackState.subtitlesDisabled && playbackState.subtitleTracks.isNotEmpty()) {
                                            PrismAmber
                                        } else {
                                            Color.White
                                        }
                                    )
                                }
                                if (nextEpisode != null) {
                                    IconButton(
                                        onClick = { onWatchChannel(nextEpisode) },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("player_next_episode_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.SkipNext,
                                            contentDescription = "Next Episode (${nextEpisode.episodeCodeLabel})",
                                            tint = PrismAmber
                                        )
                                    }
                                }
                                if (activeChannel?.contentType == ContentSourceType.LIVE_TV) {
                                    IconButton(
                                        onClick = { showChannelZapperSheet = true },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("player_zapper_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Tv,
                                            contentDescription = "Quick Channel Zapper",
                                            tint = Color.White
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { showSleepTimerSheet = true },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("player_sleep_timer_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Bedtime,
                                        contentDescription = "Sleep Timer",
                                        tint = if (uiState.sleepTimerRemainingMs != null || uiState.sleepTimerEndOfEpisode) {
                                            PrismAmber
                                        } else {
                                            Color.White
                                        }
                                    )
                                }
                                IconButton(
                                    onClick = { showTheaterToolsSheet = true },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("player_theater_tools_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Tune,
                                        contentDescription = "Theater Controls",
                                        tint = if (playbackState.audioOnlyMode || uiState.sleepTimerRemainingMs != null || uiState.sleepTimerEndOfEpisode) {
                                            SauraCobaltBlue
                                        } else {
                                            Color.White
                                        }
                                    )
                                }
                                IconButton(
                                    onClick = toggleFullscreen,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("player_fullscreen_button")
                                ) {
                                    Icon(
                                        imageVector = if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                                        contentDescription = "Toggle fullscreen",
                                        tint = Color.White
                                    )
                                }
                            }
                        }

                        // Center Play/Pause
                        if (!playbackState.isBuffering) {
                            Surface(
                                modifier = Modifier
                                    .size(62.dp)
                                    .align(Alignment.Center)
                                    .clip(CircleShape)
                                    .clickable(onClick = onTogglePlayPause)
                                    .testTag("player_play_pause_button"),
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.58f),
                                border = BorderStroke(1.5.dp, PrismAmber.copy(alpha = 0.7f))
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (playbackState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                                        tint = Color.White,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                            }
                        }

                        // Bottom Control Bar: Seekbar for VOD OR Live Edge Pill for Live TV
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isVodOrSeekable && vodDurationMs > 0L) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = formatDurationMs(vodPositionMs),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White
                                    )
                                    Slider(
                                        value = vodPositionMs.toFloat(),
                                        onValueChange = {
                                            isScrubbing = true
                                            vodPositionMs = it.toLong()
                                        },
                                        onValueChangeFinished = {
                                            playbackState.player?.seekTo(vodPositionMs)
                                            isScrubbing = false
                                        },
                                        valueRange = 0f..vodDurationMs.toFloat(),
                                        modifier = Modifier.weight(1f),
                                        colors = SliderDefaults.colors(
                                            thumbColor = PrismAmber,
                                            activeTrackColor = PrismAmber
                                        )
                                    )
                                    Text(
                                        text = formatDurationMs(vodDurationMs),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White
                                    )
                                }
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (prevLiveChannel != null) {
                                        IconButton(
                                            onClick = { onWatchChannel(prevLiveChannel) },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("player_live_prev_channel_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.SkipPrevious,
                                                contentDescription = "Previous Live Channel (${prevLiveChannel.name})",
                                                tint = Color.White
                                            )
                                        }
                                    }
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .clickable(onClick = onSeekToLiveEdge),
                                        shape = RoundedCornerShape(50),
                                        color = LiveCrimson
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Sensors,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = "LIVE EDGE",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    if (nextLiveChannel != null) {
                                        IconButton(
                                            onClick = { onWatchChannel(nextLiveChannel) },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("player_live_next_channel_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.SkipNext,
                                                contentDescription = "Next Live Channel (${nextLiveChannel.name})",
                                                tint = Color.White
                                            )
                                        }
                                    }
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (playbackState.subtitleTracks.isNotEmpty()) {
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                if (playbackState.subtitlesDisabled) {
                                                    onSelectSubtitleTrack(playbackState.subtitleTracks.first())
                                                } else {
                                                    onDisableSubtitles()
                                                }
                                            }
                                            .testTag("player_cc_quick_toggle"),
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (!playbackState.subtitlesDisabled) PrismAmber else Color.Black.copy(alpha = 0.55f),
                                        border = BorderStroke(1.dp, SoftLavender.copy(alpha = 0.5f))
                                    ) {
                                        Text(
                                            text = "CC",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                activeChannel?.let { ch ->
                                    IconButton(
                                        onClick = { onToggleFavorite(ch) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = if (ch.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                            contentDescription = "Favorite stream",
                                            tint = if (ch.isFavorite) PrismCoral else Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Always-visible Lower-Side Quality & Running MB/s Telemetry Badge for ALL streams
                if (!isInPipMode && playbackState.errorMessage == null && !uiState.sleepTimerPausedNotice) {
                    StreamTelemetryLowerBadge(
                        qualityLabel = detectedResolutionLabel,
                        speedLabel = formatStreamSpeedTelemetry(
                            bytesPerSec = playbackState.measuredBytesPerSec,
                            bandwidthBps = playbackState.streamBandwidthBps
                        ),
                        isActive = playbackState.measuredBytesPerSec > 0L || playbackState.streamBandwidthBps > 0L,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 10.dp, bottom = if (controlsVisible) 56.dp else 10.dp)
                    )
                }
            }
        }

        // Below-Video Details & Quick Switch
        if (!isFullscreen && !isInPipMode && activeChannel != null) {
            val related = remember(uiState.allChannels, activeChannel) {
                uiState.allChannels.filter {
                    it.channel.id != activeChannel.id &&
                        (it.channel.contentType == activeChannel.contentType || it.channel.isFeatured)
                }
            }
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ChannelLogoBadge(
                                    logoUrl = activeChannel.logoUrl,
                                    channelName = activeChannel.name,
                                    size = 52.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = activeChannel.name,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${activeChannel.flagEmoji} ${activeChannel.countryName} • ${activeChannel.category} • ${activeChannel.language}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                SourceTypeBadge(sourceType = activeChannel.contentType)
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LiveVerificationBadge(
                                    status = VerificationStatus.fromName(activeChannel.verificationStatus),
                                    latencyMs = activeChannel.latencyMs,
                                    sourceType = activeChannel.contentType,
                                    durationLabel = activeChannel.durationLabel,
                                    showLatency = false,
                                    qualityLabel = detectedResolutionLabel,
                                    hasCaptions = activeChannel.hasCaptions || playbackState.subtitleTracks.isNotEmpty()
                                )
                                if (activeChannel.contentType != ContentSourceType.LIVE_TV && activeChannel.hasCriticalAcclaim) {
                                    AcclaimBadgePill(
                                        imdbRating = activeChannel.imdbRating,
                                        rottenTomatoesScore = activeChannel.rottenTomatoesScore,
                                        acclaimBadge = activeChannel.acclaimBadge
                                    )
                                } else if (activeChannel.contentType != ContentSourceType.LIVE_TV && activeChannel.ratingScore > 0f) {
                                    StarRatingPill(rating = activeChannel.formattedRating)
                                }
                                if (activeChannel.creatorHandle.isNotBlank()) {
                                    Text(
                                        text = activeChannel.creatorHandle,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = PrismAmber,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            if (activeChannel.contentType == ContentSourceType.LIVE_TV && activeItem?.currentProgram != null) {
                                val prog = activeItem.currentProgram
                                Text(
                                    text = "On Now: ${prog.title}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = prog.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                LinearProgressIndicator(
                                    progress = { activeItem.progressFraction(System.currentTimeMillis()) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = PrismAmber
                                )
                            } else if (activeChannel.description.isNotBlank()) {
                                Text(
                                    text = activeChannel.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (!isWebEmbed) {
                                    item {
                                        OutlinedButton(
                                            onClick = { showQualitySheet = true },
                                            modifier = Modifier.testTag("player_quality_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.HighQuality,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Quality: ${playbackState.selectedVideoQuality.shortLabel}")
                                        }
                                    }
                                    item {
                                        OutlinedButton(
                                            onClick = { showAudioSheet = true }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Language,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Audio / CC (${playbackState.audioTracks.size.coerceAtLeast(1)})")
                                        }
                                    }
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                        item {
                                            OutlinedButton(
                                                onClick = enterPipNow
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.PictureInPictureAlt,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Mini PiP")
                                            }
                                        }
                                    }
                                }

                                item {
                                    OutlinedButton(
                                        onClick = { showSleepTimerSheet = true },
                                        modifier = Modifier.testTag("player_sleep_timer_row_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Bedtime,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                            tint = if (uiState.sleepTimerRemainingMs != null || uiState.sleepTimerEndOfEpisode) {
                                                SauraCobaltBlue
                                            } else {
                                                MaterialTheme.colorScheme.primary
                                            }
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        val timerLabel = when {
                                            uiState.sleepTimerRemainingMs != null ->
                                                "Sleep (${formatDurationMs(uiState.sleepTimerRemainingMs)})"
                                            uiState.sleepTimerEndOfEpisode -> "Sleep (End Ep)"
                                            else -> "Sleep Timer"
                                        }
                                        Text(timerLabel)
                                    }
                                }

                                item {
                                    OutlinedButton(
                                        onClick = { showTheaterToolsSheet = true },
                                        modifier = Modifier.testTag("player_theater_tools_row_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Tune,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                            tint = if (playbackState.audioOnlyMode || uiState.sleepTimerRemainingMs != null) SauraCobaltBlue else MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        val label = buildString {
                                            append("Controls (${playbackState.playbackSpeed}x")
                                            if (playbackState.audioOnlyMode) append(" • Audio")
                                            append(")")
                                        }
                                        Text(label)
                                    }
                                }

                                if (activeChannel.contentType == ContentSourceType.LIVE_TV) {
                                    item {
                                        OutlinedButton(
                                            onClick = { showChannelZapperSheet = true },
                                            modifier = Modifier.testTag("player_zapper_row_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Tv,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Quick Zapper")
                                        }
                                    }
                                }

                                if (nextEpisode != null) {
                                    item {
                                        Button(
                                            onClick = { onWatchChannel(nextEpisode) },
                                            modifier = Modifier.testTag("player_next_episode_row_button"),
                                            colors = ButtonDefaults.buttonColors(containerColor = SauraCobaltBlue)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.SkipNext,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Next: ${nextEpisode.episodeCodeLabel}")
                                        }
                                    }
                                }

                                if (activeChannel.isSeriesEpisode) {
                                    item {
                                        Button(
                                            onClick = { showSeriesSheet = true },
                                            modifier = Modifier.testTag("player_series_episodes_button"),
                                            colors = ButtonDefaults.buttonColors(containerColor = StreamingBlue)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.VideoLibrary,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Series Episodes")
                                        }
                                    }
                                }

                                item {
                                    OutlinedButton(
                                        onClick = { showWatchlistSheet = true },
                                        modifier = Modifier.testTag("player_watchlist_row_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PlaylistAdd,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Watchlist")
                                    }
                                }

                                item {
                                    OutlinedButton(
                                        onClick = { showRatingDialog = true },
                                        modifier = Modifier.testTag("player_rate_row_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.StarOutline,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Rate")
                                    }
                                }

                                item {
                                    OutlinedButton(
                                        onClick = {
                                            val shareText = LiveReminderScheduler.buildShareMessage(
                                                channelName = activeChannel.name,
                                                channelId = activeChannel.id,
                                                streamUrl = activeChannel.streamUrl
                                            )
                                            val sendIntent = Intent().apply {
                                                action = Intent.ACTION_SEND
                                                putExtra(Intent.EXTRA_TEXT, shareText)
                                                type = "text/plain"
                                            }
                                            context.startActivity(Intent.createChooser(sendIntent, "Share ${activeChannel.name}"))
                                        },
                                        modifier = Modifier.testTag("player_share_row_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Share,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Share")
                                    }
                                }
                            }
                        }
                    }
                }

                if (nextEpisode != null) {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                            ),
                            border = BorderStroke(1.dp, SauraCobaltBlue.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("binge_up_next_card")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "UP NEXT IN SERIES",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SauraCobaltBlue,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = nextEpisode.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${nextEpisode.seriesTitle} • ${nextEpisode.episodeCodeLabel}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Button(
                                    onClick = { onWatchChannel(nextEpisode) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = SauraCobaltBlue),
                                    modifier = Modifier.testTag("binge_play_next_episode_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SkipNext,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("Play Next", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "Up Next & Related",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                items(related, key = { it.channel.id }) { item ->
                    ChannelListCard(
                        item = item,
                        isRestricted = isChannelRestricted(item.channel),
                        onClick = { onWatchChannel(item.channel) },
                        onFavoriteClick = { onToggleFavorite(item.channel) }
                    )
                }
            }
        }
    }

    if (showAudioSheet && !isWebEmbed) {
        val preferredLanguages = listOf(
            "auto" to "Auto",
            "en" to "English",
            "hi" to "Hindi",
            "es" to "Spanish",
            "fr" to "French",
            "de" to "German",
            "ja" to "Japanese",
            "ar" to "Arabic"
        )
        ModalBottomSheet(
            onDismissRequest = { showAudioSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Audio Tracks & Subtitles",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "Preferred Language Priority",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(preferredLanguages) { (code, label) ->
                        FilterChip(
                            selected = uiState.preferences.preferredAudioLanguage == code,
                            onClick = { onSetPreferredLanguage(code) },
                            label = { Text(label) }
                        )
                    }
                }

                Text(
                    text = "Stream Audio Tracks",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (playbackState.audioTracks.isEmpty()) {
                    Text(
                        text = "Standard audio (${activeChannel?.audioLanguages ?: "Default"})",
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    playbackState.audioTracks.forEach { track ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectAudioTrack(track) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = track.isSelected,
                                onClick = { onSelectAudioTrack(track) }
                            )
                            Text(text = track.label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }

                if (playbackState.subtitleTracks.isNotEmpty()) {
                    Text(
                        text = "Closed Captions / Subtitles",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onDisableSubtitles() }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = playbackState.subtitlesDisabled,
                            onClick = onDisableSubtitles
                        )
                        Text("Off", style = MaterialTheme.typography.bodyLarge)
                    }
                    playbackState.subtitleTracks.forEach { track ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectSubtitleTrack(track) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = track.isSelected,
                                onClick = { onSelectSubtitleTrack(track) }
                            )
                            Text(text = track.label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showQualitySheet && !isWebEmbed) {
        ModalBottomSheet(
            onDismissRequest = { showQualitySheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Streaming Video Quality",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Current stream output: $detectedResolutionLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = SoftLavender
                )
                VideoQualityPreset.entries.forEach { preset ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onSelectVideoQuality(preset)
                                showQualitySheet = false
                            }
                            .padding(vertical = 6.dp)
                            .testTag("quality_option_${preset.name.lowercase()}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = playbackState.selectedVideoQuality == preset,
                            onClick = {
                                onSelectVideoQuality(preset)
                                showQualitySheet = false
                            }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = when (preset) {
                                    VideoQualityPreset.AUTO -> "Adapts smoothly to Wi-Fi & mobile speed"
                                    VideoQualityPreset.ULTRA_BEST -> "Forces highest bitrate track (4K / 1080p)"
                                    VideoQualityPreset.HD_1080 -> "Caps resolution at crisp Full HD 1080p"
                                    VideoQualityPreset.HD_720 -> "Balanced 720p HD for steady mobile data"
                                    VideoQualityPreset.SD_480 -> "Data-saving 480p streaming"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }

    if (showChannelZapperSheet && !isWebEmbed) {
        ChannelZapperSheet(
            liveChannels = uiState.liveTvChannels,
            currentChannelId = activeChannel?.id.orEmpty(),
            onSelectChannel = { channel ->
                onWatchChannel(channel)
                showChannelZapperSheet = false
            },
            onDismiss = { showChannelZapperSheet = false }
        )
    }

    if (showSleepTimerSheet && !isWebEmbed) {
        SleepTimerSheet(
            sleepTimerRemainingMs = uiState.sleepTimerRemainingMs,
            sleepTimerPresetMinutes = uiState.sleepTimerPresetMinutes,
            sleepTimerEndOfEpisode = uiState.sleepTimerEndOfEpisode,
            showEndOfEpisode = activeChannel?.contentType != ContentSourceType.LIVE_TV,
            onSetSleepTimerMinutes = { minutes ->
                onSetSleepTimerMinutes(minutes)
                showSleepTimerSheet = false
            },
            onSetSleepTimerEndOfEpisode = { enabled ->
                onSetSleepTimerEndOfEpisode(enabled)
                showSleepTimerSheet = false
            },
            onDismiss = { showSleepTimerSheet = false }
        )
    }

    if (showTheaterToolsSheet && !isWebEmbed) {
        TheaterToolsSheet(
            currentSpeed = playbackState.playbackSpeed,
            isAudioOnly = playbackState.audioOnlyMode,
            sleepTimerRemainingMs = uiState.sleepTimerRemainingMs,
            sleepTimerPresetMinutes = uiState.sleepTimerPresetMinutes,
            sleepTimerEndOfEpisode = uiState.sleepTimerEndOfEpisode,
            onSelectSpeed = onSetPlaybackSpeed,
            onToggleAudioOnly = onSetAudioOnlyMode,
            onSetSleepTimerMinutes = onSetSleepTimerMinutes,
            onSetSleepTimerEndOfEpisode = onSetSleepTimerEndOfEpisode,
            onDismiss = { showTheaterToolsSheet = false }
        )
    }

    if (showRatingDialog && activeChannel != null) {
        RatingDialog(
            streamTitle = activeChannel.name,
            currentRating = uiState.userRatings[activeChannel.id] ?: 5,
            onRatingSubmit = { stars ->
                onSubmitRating(activeChannel.id, stars)
            },
            onDismiss = { showRatingDialog = false }
        )
    }

    if (showWatchlistSheet && activeChannel != null) {
        WatchlistPickerSheet(
            streamId = activeChannel.id,
            streamTitle = activeChannel.name,
            watchlists = uiState.watchlists,
            onCreateWatchlist = onCreateWatchlist,
            onToggleWatchlist = { wId ->
                onToggleWatchlist(wId, activeChannel.id)
            },
            onDismiss = { showWatchlistSheet = false }
        )
    }

    if (showSeriesSheet && activeChannel != null && activeChannel.isSeriesEpisode) {
        val group = uiState.seriesGroups.firstOrNull { it.seriesId == activeChannel.seriesId }
        if (group != null) {
            SeriesDetailSheet(
                series = group,
                currentChannelId = activeChannel.id,
                watchHistory = uiState.watchHistory,
                onEpisodeClick = { episodeItem ->
                    onWatchChannel(episodeItem.channel)
                },
                onDismiss = { showSeriesSheet = false }
            )
        }
    }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChannelZapperSheet(
    liveChannels: List<com.example.data.model.ChannelWithPrograms>,
    currentChannelId: String,
    onSelectChannel: (ChannelEntity) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("channel_zapper_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Quick Channel Zapper",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${liveChannels.size} live channels",
                    style = MaterialTheme.typography.bodySmall,
                    color = SoftLavender
                )
            }
            Text(
                text = "Switch live channels instantly with zero buffering lag",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            androidx.compose.material3.HorizontalDivider(
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(liveChannels, key = { it.channel.id }) { item ->
                    val ch = item.channel
                    val isCurrent = ch.id == currentChannelId
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelectChannel(ch)
                                onDismiss()
                            }
                            .testTag("zapper_item_${ch.id}"),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isCurrent) SauraCobaltBlue.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceContainerHigh
                        ),
                        border = if (isCurrent) BorderStroke(1.5.dp, SauraCobaltBlue) else null,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ChannelLogoBadge(logoUrl = ch.logoUrl, channelName = ch.name, size = 40.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ch.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                val nowProg = item.currentProgram?.title ?: "${ch.category} • ${ch.language}"
                                Text(
                                    text = nowProg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SoftLavender,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isCurrent) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = SauraCobaltBlue
                                ) {
                                    Text(
                                        text = "NOW PLAYING",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = PureWhite,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SleepTimerSheet(
    sleepTimerRemainingMs: Long?,
    sleepTimerPresetMinutes: Int?,
    sleepTimerEndOfEpisode: Boolean,
    showEndOfEpisode: Boolean,
    onSetSleepTimerMinutes: (Int) -> Unit,
    onSetSleepTimerEndOfEpisode: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val sleepOptions = listOf(
        "Off" to 0,
        "15 min" to 15,
        "30 min" to 30,
        "45 min" to 45,
        "60 min" to 60
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("sleep_timer_sheet")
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Bedtime,
                        contentDescription = null,
                        tint = SauraCobaltBlue
                    )
                    Text(
                        text = "Sleep Timer",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (sleepTimerRemainingMs != null) {
                    Text(
                        text = "${formatDurationMs(sleepTimerRemainingMs)} left",
                        style = MaterialTheme.typography.labelLarge,
                        color = SauraCobaltBlue,
                        fontWeight = FontWeight.Bold
                    )
                } else if (sleepTimerEndOfEpisode) {
                    Text(
                        text = "End of Episode",
                        style = MaterialTheme.typography.labelLarge,
                        color = SauraCobaltBlue,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Text(
                text = "Automatically pause playback after your chosen timer so you never lose your spot.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            sleepOptions.forEach { (label, minutes) ->
                val selected = if (minutes == 0) {
                    sleepTimerRemainingMs == null && !sleepTimerEndOfEpisode
                } else {
                    sleepTimerPresetMinutes == minutes && sleepTimerRemainingMs != null
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSetSleepTimerMinutes(minutes) }
                        .padding(vertical = 4.dp)
                        .testTag("sleep_sheet_option_$minutes"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(
                            selected = selected,
                            onClick = { onSetSleepTimerMinutes(minutes) }
                        )
                        Text(
                            text = if (minutes == 0) "Off (Play continuously)" else "Pause after $label",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                    if (selected && minutes > 0) {
                        Text(
                            text = "Active",
                            style = MaterialTheme.typography.labelSmall,
                            color = SauraCobaltBlue
                        )
                    }
                }
            }

            if (showEndOfEpisode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSetSleepTimerEndOfEpisode(!sleepTimerEndOfEpisode) }
                        .padding(vertical = 4.dp)
                        .testTag("sleep_sheet_end_of_ep"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = sleepTimerEndOfEpisode,
                        onClick = { onSetSleepTimerEndOfEpisode(!sleepTimerEndOfEpisode) }
                    )
                    Text(
                        text = "Pause at End of Current Video / Episode",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (sleepTimerEndOfEpisode) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TheaterToolsSheet(
    currentSpeed: Float,
    isAudioOnly: Boolean,
    sleepTimerRemainingMs: Long?,
    sleepTimerPresetMinutes: Int?,
    sleepTimerEndOfEpisode: Boolean,
    onSelectSpeed: (Float) -> Unit,
    onToggleAudioOnly: (Boolean) -> Unit,
    onSetSleepTimerMinutes: (Int) -> Unit,
    onSetSleepTimerEndOfEpisode: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val speedPresets = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
    val sleepOptions = listOf(
        "Off" to 0,
        "15 min" to 15,
        "30 min" to 30,
        "45 min" to 45,
        "60 min" to 60
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("theater_tools_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Theater Power Controls",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            // Playback Speed
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Playback Speed",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${currentSpeed}x",
                        style = MaterialTheme.typography.labelLarge,
                        color = SauraCobaltBlue,
                        fontWeight = FontWeight.Bold
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(speedPresets) { speed ->
                        FilterChip(
                            selected = kotlin.math.abs(currentSpeed - speed) < 0.05f,
                            onClick = { onSelectSpeed(speed) },
                            label = { Text("${speed}x") },
                            modifier = Modifier.testTag("speed_chip_$speed")
                        )
                    }
                }
            }

            androidx.compose.material3.HorizontalDivider(
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
            )

            // Audio-Only Mode
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Audio-Only Background Mode",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Disables video decoder to save bandwidth & battery while stream keeps playing",
                        style = MaterialTheme.typography.bodySmall,
                        color = SoftLavender
                    )
                }
                Switch(
                    checked = isAudioOnly,
                    onCheckedChange = onToggleAudioOnly,
                    modifier = Modifier.testTag("audio_only_toggle")
                )
            }

            androidx.compose.material3.HorizontalDivider(
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
            )

            // Sleep Timer (Auto-Pause)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Sleep Timer (Auto-Pause)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (sleepTimerRemainingMs != null) {
                        Text(
                            text = "${formatDurationMs(sleepTimerRemainingMs)} remaining",
                            style = MaterialTheme.typography.labelLarge,
                            color = SauraCobaltBlue,
                            fontWeight = FontWeight.Bold
                        )
                    } else if (sleepTimerEndOfEpisode) {
                        Text(
                            text = "End of Episode",
                            style = MaterialTheme.typography.labelLarge,
                            color = SauraCobaltBlue,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(sleepOptions) { (label, minutes) ->
                        val selected = if (minutes == 0) {
                            sleepTimerRemainingMs == null && !sleepTimerEndOfEpisode
                        } else {
                            sleepTimerPresetMinutes == minutes && sleepTimerRemainingMs != null
                        }
                        FilterChip(
                            selected = selected,
                            onClick = { onSetSleepTimerMinutes(minutes) },
                            label = { Text(label) },
                            modifier = Modifier.testTag("sleep_timer_chip_$minutes")
                        )
                    }
                    item {
                        FilterChip(
                            selected = sleepTimerEndOfEpisode,
                            onClick = { onSetSleepTimerEndOfEpisode(!sleepTimerEndOfEpisode) },
                            label = { Text("End of Ep") },
                            modifier = Modifier.testTag("sleep_timer_end_of_ep")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun StreamTelemetryLowerBadge(
    qualityLabel: String,
    speedLabel: String,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.testTag("player_lower_telemetry_badge"),
        shape = RoundedCornerShape(50),
        color = Color(0xCC040814),
        border = BorderStroke(1.dp, StreamingBlue.copy(alpha = 0.52f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (isActive) Color(0xFF22C58B) else PrismAmber)
            )
            Text(
                text = qualityLabel,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF38BDF8),
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "•",
                style = MaterialTheme.typography.labelSmall,
                color = PureWhite.copy(alpha = 0.5f)
            )
            Text(
                text = speedLabel,
                style = MaterialTheme.typography.labelSmall,
                color = PureWhite,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
