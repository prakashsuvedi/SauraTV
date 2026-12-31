package com.example.player

import android.app.Service
import android.content.Intent
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Binder
import android.os.IBinder
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLivePlaybackSpeedControl
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy
import java.net.UnknownHostException

@OptIn(UnstableApi::class)
internal object SharedExoPlayerFactory {

    private val loadErrorHandlingPolicy = object : DefaultLoadErrorHandlingPolicy(3) {
        override fun getRetryDelayMsFor(loadErrorInfo: LoadErrorHandlingPolicy.LoadErrorInfo): Long {
            var cause: Throwable? = loadErrorInfo.exception
            while (cause != null) {
                if (cause is UnknownHostException) {
                    return C.TIME_UNSET
                }
                cause = cause.cause
            }
            return super.getRetryDelayMsFor(loadErrorInfo)
        }
    }

    fun buildPlayer(
        context: android.content.Context,
        isShorts: Boolean = false
    ): ExoPlayer {
        val appContext = context.applicationContext
        val renderersFactory = DefaultRenderersFactory(appContext)
            .setEnableDecoderFallback(true)

        val trackSelector = DefaultTrackSelector(appContext).apply {
            setParameters(
                buildUponParameters()
                    .setAllowVideoMixedMimeTypeAdaptiveness(true)
                    .setAllowAudioMixedMimeTypeAdaptiveness(true)
            )
        }

        val loadControl = if (isShorts) {
            DefaultLoadControl.Builder()
                .setBufferDurationsMs(
                    /* minBufferMs = */ 2_500,
                    /* maxBufferMs = */ 12_000,
                    /* bufferForPlaybackMs = */ 600,
                    /* bufferForPlaybackAfterRebufferMs = */ 1_500
                )
                .setPrioritizeTimeOverSizeThresholds(true)
                .build()
        } else {
            DefaultLoadControl.Builder()
                .setBufferDurationsMs(
                    /* minBufferMs = */ 4_000,
                    /* maxBufferMs = */ 25_000,
                    /* bufferForPlaybackMs = */ 1_000,
                    /* bufferForPlaybackAfterRebufferMs = */ 2_500
                )
                .setBackBuffer(15_000, true)
                .setPrioritizeTimeOverSizeThresholds(true)
                .build()
        }

        val mediaSourceFactory = DefaultMediaSourceFactory(appContext)
            .setDataSourceFactory(MediaCacheProvider.createCacheDataSourceFactory(appContext))
            .setLoadErrorHandlingPolicy(loadErrorHandlingPolicy)
            .setLiveTargetOffsetMs(3000L)

        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .setUsage(C.USAGE_MEDIA)
            .build()

        return ExoPlayer.Builder(appContext, renderersFactory)
            .setTrackSelector(trackSelector)
            .setLoadControl(loadControl)
            .setMediaSourceFactory(mediaSourceFactory)
            .setLivePlaybackSpeedControl(
                DefaultLivePlaybackSpeedControl.Builder()
                    .setFallbackMaxPlaybackSpeed(1.04f)
                    .setFallbackMinPlaybackSpeed(0.96f)
                    .build()
            )
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()
    }
}

/**
 * In-process ExoPlayer host service backed by Android platform [MediaSession] rather than
 * Media3's MediaSessionService so MediaSessionLegacyStub never probes
 * `content://androidx.car.app.connection` on devices without Android Auto installed.
 */
@OptIn(UnstableApi::class)
class PlaybackService : Service() {

    inner class LocalBinder : Binder() {
        fun getPlayer(): ExoPlayer = ensurePlayer()
        fun setSkipCallbacks(onNext: (() -> Unit)?, onPrevious: (() -> Unit)?) {
            onSkipNextCallback = onNext
            onSkipPreviousCallback = onPrevious
        }
    }

    private val binder = LocalBinder()
    private var exoPlayer: ExoPlayer? = null
    private var platformMediaSession: MediaSession? = null
    private var onSkipNextCallback: (() -> Unit)? = null
    private var onSkipPreviousCallback: (() -> Unit)? = null

    private val playerStateListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            updatePlatformPlaybackState()
            syncPlatformMediaMetadata()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            updatePlatformPlaybackState()
            if (playbackState == Player.STATE_READY) {
                syncPlatformMediaMetadata()
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            syncPlatformMediaMetadata(mediaItem)
            updatePlatformPlaybackState()
        }
    }

    override fun onCreate() {
        super.onCreate()
        ensurePlayer()
        initPlatformMediaSession()
    }

    override fun onBind(intent: Intent?): IBinder = binder

    private fun ensurePlayer(): ExoPlayer {
        exoPlayer?.let { return it }
        return SharedExoPlayerFactory.buildPlayer(this, isShorts = false).also { created ->
            created.addListener(playerStateListener)
            exoPlayer = created
        }
    }

    private fun initPlatformMediaSession() {
        if (platformMediaSession != null) return
        platformMediaSession = runCatching {
            MediaSession(this, "SauraTvSession").apply {
                setCallback(object : MediaSession.Callback() {
                    override fun onPlay() {
                        exoPlayer?.play()
                    }

                    override fun onPause() {
                        exoPlayer?.pause()
                    }

                    override fun onStop() {
                        exoPlayer?.stop()
                    }

                    override fun onSeekTo(pos: Long) {
                        val p = exoPlayer ?: return
                        if (p.isCurrentMediaItemSeekable) {
                            p.seekTo(pos.coerceAtLeast(0L))
                        }
                    }

                    override fun onSkipToNext() {
                        onSkipNextCallback?.invoke()
                    }

                    override fun onSkipToPrevious() {
                        onSkipPreviousCallback?.invoke()
                    }
                })
                isActive = true
            }
        }.getOrNull()
        syncPlatformMediaMetadata()
        updatePlatformPlaybackState()
    }

    private fun syncPlatformMediaMetadata(explicitItem: MediaItem? = null) {
        val session = platformMediaSession ?: return
        val player = exoPlayer ?: return
        val item = explicitItem ?: player.currentMediaItem ?: return
        val md = item.mediaMetadata
        val title = md.title?.toString().orEmpty().ifBlank { "SauraTV Audio" }
        val artist = md.artist?.toString().orEmpty().ifBlank { "SauraTV" }
        val album = md.albumTitle?.toString().orEmpty().ifBlank { "SauraTV Audio Stories" }
        val duration = player.duration.takeIf { it > 0L && it != C.TIME_UNSET } ?: -1L
        val builder = MediaMetadata.Builder()
            .putString(MediaMetadata.METADATA_KEY_TITLE, title)
            .putString(MediaMetadata.METADATA_KEY_ARTIST, artist)
            .putString(MediaMetadata.METADATA_KEY_ALBUM, album)
            .putLong(MediaMetadata.METADATA_KEY_DURATION, duration)
        runCatching { session.setMetadata(builder.build()) }
    }

    private fun updatePlatformPlaybackState() {
        val session = platformMediaSession ?: return
        val player = exoPlayer ?: return
        val state = when {
            player.isPlaying -> PlaybackState.STATE_PLAYING
            player.playbackState == Player.STATE_BUFFERING -> PlaybackState.STATE_BUFFERING
            player.playbackState == Player.STATE_ENDED -> PlaybackState.STATE_STOPPED
            player.playbackState == Player.STATE_IDLE -> PlaybackState.STATE_NONE
            else -> PlaybackState.STATE_PAUSED
        }
        val position = player.currentPosition.coerceAtLeast(0L)
        val speed = player.playbackParameters.speed
        val playbackState = PlaybackState.Builder()
            .setActions(
                PlaybackState.ACTION_PLAY or
                    PlaybackState.ACTION_PAUSE or
                    PlaybackState.ACTION_PLAY_PAUSE or
                    PlaybackState.ACTION_STOP or
                    PlaybackState.ACTION_SEEK_TO or
                    PlaybackState.ACTION_SKIP_TO_NEXT or
                    PlaybackState.ACTION_SKIP_TO_PREVIOUS
            )
            .setState(state, position, speed)
            .build()
        runCatching { session.setPlaybackState(playbackState) }
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = exoPlayer
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        runCatching {
            platformMediaSession?.isActive = false
            platformMediaSession?.release()
        }
        platformMediaSession = null
        exoPlayer?.run {
            removeListener(playerStateListener)
            release()
        }
        exoPlayer = null
        super.onDestroy()
    }
}
