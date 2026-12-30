package com.example.ui.screens

import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.compose.ContentFrame
import androidx.media3.ui.compose.SURFACE_TYPE_TEXTURE_VIEW
import com.example.data.model.ChannelEntity
import com.example.data.model.ContentSourceType
import com.example.player.SharedExoPlayerFactory
import com.example.player.StreamUrlUtils
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.SafeEmbedWebView
import com.example.ui.components.SourceTypeBadge
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.PrismAmber
import com.example.ui.theme.PrismCoral
import com.example.ui.viewmodel.OttMainUiState

@OptIn(UnstableApi::class)
@Composable
fun ShortsScreen(
    state: OttMainUiState,
    isChannelRestricted: (ChannelEntity) -> Boolean,
    onWatchChannel: (ChannelEntity) -> Unit,
    onToggleFavorite: (ChannelEntity) -> Unit,
    onOpenStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val shorts = state.tiktokShorts
    var isMuted by remember { mutableStateOf(false) }
    var isManuallyPaused by remember { mutableStateOf(false) }
    var reelError by remember { mutableStateOf<String?>(null) }
    var retryCounter by remember { mutableIntStateOf(0) }

    val hasNetwork: () -> Boolean = remember(context) {
        {
            val cm = context.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val network = cm?.activeNetwork
            val caps = if (network != null) cm.getNetworkCapabilities(network) else null
            caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        }
    }

    val exoPlayer = remember(context) {
        SharedExoPlayerFactory.buildPlayer(context, isShorts = true).apply {
            repeatMode = Player.REPEAT_MODE_ONE
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    reelError = null
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                if (error.errorCode == PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW) {
                    exoPlayer.seekToDefaultPosition()
                    exoPlayer.prepare()
                    return
                }
                reelError = if (!hasNetwork()) {
                    "No internet connection. Reconnect and tap Retry."
                } else {
                    "Reel unavailable or timed out. Tap Retry or swipe to next."
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.stop()
            exoPlayer.release()
        }
    }

    if (shorts.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(ObsidianNight),
            contentAlignment = Alignment.Center
        ) {
            EmptyStatePanel(
                title = "No Vertical Shorts Yet",
                subtitle = "Add TikTok links or vertical MP4 reels inside Studio to start swiping.",
                actionLabel = "Add Reel in Studio",
                onAction = onOpenStudio
            )
        }
        return
    }

    val pagerState = rememberPagerState(pageCount = { shorts.size })
    val settledIndex = pagerState.settledPage.coerceIn(0, shorts.lastIndex)
    val settledChannel = shorts[settledIndex].channel
    val settledRestricted = isChannelRestricted(settledChannel)
    val settledIsWebEmbed = StreamUrlUtils.isWebEmbedStream(settledChannel.streamUrl, ContentSourceType.TIKTOK)

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, exoPlayer, settledRestricted, settledIsWebEmbed) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> exoPlayer.pause()
                Lifecycle.Event.ON_RESUME -> {
                    if (!isManuallyPaused && !settledRestricted && !settledIsWebEmbed && reelError == null) {
                        exoPlayer.play()
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    com.example.ui.components.KeepScreenAwake(
        enabled = !isManuallyPaused && !settledRestricted && reelError == null
    )

    LaunchedEffect(settledChannel.id, settledRestricted, settledIsWebEmbed, retryCounter) {
        isManuallyPaused = false
        reelError = null
        if (settledRestricted || settledIsWebEmbed) {
            exoPlayer.pause()
            exoPlayer.clearMediaItems()
        } else if (!hasNetwork()) {
            exoPlayer.pause()
            reelError = "Offline mode: reconnect to load reels."
        } else {
            val mediaItem = MediaItem.Builder()
                .setMediaId(settledChannel.id)
                .setUri(settledChannel.streamUrl)
                .apply {
                    StreamUrlUtils.detectStreamingMimeType(settledChannel.streamUrl)?.let { setMimeType(it) }
                }
                .build()
            exoPlayer.setMediaItem(mediaItem)
            exoPlayer.volume = if (isMuted) 0f else 1f
            exoPlayer.playWhenReady = true
            exoPlayer.prepare()
            exoPlayer.play()
        }
    }

    LaunchedEffect(isMuted) {
        exoPlayer.volume = if (isMuted) 0f else 1f
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianNight)
    ) {
        VerticalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .testTag("shorts_vertical_pager")
        ) { pageIndex ->
            val item = shorts[pageIndex]
            val ch = item.channel
            val isCurrentPage = pageIndex == settledIndex
            val restricted = isChannelRestricted(ch)
            val isWebEmbed = StreamUrlUtils.isWebEmbedStream(ch.streamUrl, ContentSourceType.TIKTOK)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        if (isCurrentPage && !restricted && !isWebEmbed) {
                            if (exoPlayer.isPlaying) {
                                exoPlayer.pause()
                                isManuallyPaused = true
                            } else {
                                exoPlayer.play()
                                isManuallyPaused = false
                            }
                        }
                    }
            ) {
                if (restricted) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Locked short",
                            tint = AmberGold,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = "Parental Lock Active",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Button(
                            onClick = { onWatchChannel(ch) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PrismAmber,
                                contentColor = Color.White
                            )
                        ) {
                            Text("Enter PIN to Unlock", fontWeight = FontWeight.Bold)
                        }
                    }
                } else if (isCurrentPage && isWebEmbed) {
                    val ytId = StreamUrlUtils.extractYouTubeVideoId(ch.streamUrl)
                    val tiktokId = StreamUrlUtils.extractTikTokVideoId(ch.streamUrl)
                    val embedUrl = when {
                        ytId != null -> StreamUrlUtils.buildYouTubeEmbedUrl(ytId)
                        tiktokId != null -> StreamUrlUtils.buildTikTokEmbedUrl(tiktokId)
                        else -> ch.streamUrl
                    }
                    SafeEmbedWebView(
                        embedUrl = embedUrl,
                        externalUrl = ch.streamUrl,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (isCurrentPage) {
                    ContentFrame(
                        player = exoPlayer,
                        modifier = Modifier.fillMaxSize(),
                        surfaceType = SURFACE_TYPE_TEXTURE_VIEW,
                        contentScale = ContentScale.Crop
                    )
                    reelError?.let { err ->
                        Column(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White
                            )
                            Button(
                                onClick = { retryCounter++ },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PrismAmber,
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Retry", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    if (isManuallyPaused && reelError == null) {
                        Surface(
                            modifier = Modifier
                                .size(68.dp)
                                .align(Alignment.Center),
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Paused",
                                    tint = Color.White,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                        }
                    }
                }

                // Top & Bottom Gradients
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0x6607080D),
                                    Color.Transparent,
                                    Color.Transparent,
                                    Color(0xDD07080D)
                                )
                            )
                        )
                )

                // Top Reels Header Badge
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .align(Alignment.TopCenter),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.Black.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
                    ) {
                        Text(
                            text = "SHORTS  •  ${pageIndex + 1}/${shorts.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = PrismAmber.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, PrismAmber.copy(alpha = 0.5f)),
                        modifier = Modifier.clickable(onClick = onOpenStudio)
                    ) {
                        Text(
                            text = "+ Add Reel",
                            style = MaterialTheme.typography.labelMedium,
                            color = PrismAmber,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                // Bottom Overlay Metadata + Right Rail Actions
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 16.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SourceTypeBadge(sourceType = ContentSourceType.TIKTOK)
                            Text(
                                text = ch.creatorHandle.ifBlank { "@sauratv.creator" },
                                style = MaterialTheme.typography.labelLarge,
                                color = PrismAmber,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = ch.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (ch.description.isNotBlank()) {
                            Text(
                                text = ch.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFCBD5E1),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Right Action Rail
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ShortsRailIcon(
                            icon = if (ch.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            label = if (ch.isFavorite) "Saved" else "Like",
                            tint = if (ch.isFavorite) PrismCoral else Color.White,
                            onClick = { onToggleFavorite(ch) }
                        )
                        ShortsRailIcon(
                            icon = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            label = if (isMuted) "Muted" else "Audio",
                            tint = Color.White,
                            onClick = { isMuted = !isMuted }
                        )
                        ShortsRailIcon(
                            icon = Icons.Default.OpenInFull,
                            label = "Full",
                            tint = PrismAmber,
                            onClick = {
                                exoPlayer.pause()
                                onWatchChannel(ch)
                            }
                        )
                        ShortsRailIcon(
                            icon = Icons.Default.Share,
                            label = "Share",
                            tint = Color.White,
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, "Watch ${ch.name} on SauraTV: ${ch.streamUrl}")
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share Reel"))
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShortsRailIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.52f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
        ) {
            IconButton(
                onClick = onClick,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint
                )
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White
        )
    }
}
