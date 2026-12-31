package com.example.player

import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.TrafficStats
import android.net.Uri
import android.os.IBinder
import android.os.Process
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.DeviceInfo
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.HttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.analytics.AnalyticsListener
import com.example.data.model.ChannelEntity
import com.example.data.model.ContentSourceType
import com.example.data.network.LyngsatStreamFallbackResolver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.net.UnknownHostException
import java.util.Locale

enum class VideoQualityPreset(
    val label: String,
    val shortLabel: String,
    val maxWidth: Int,
    val maxHeight: Int,
    val minBitrate: Int,
    val maxBitrate: Int,
    val forceHighestBitrate: Boolean
) {
    AUTO("Auto HD", "Auto", Int.MAX_VALUE, Int.MAX_VALUE, 0, Int.MAX_VALUE, false),
    ULTRA_BEST("Best Available (4K / 1080p)", "Best HD", Int.MAX_VALUE, Int.MAX_VALUE, 2_000_000, Int.MAX_VALUE, true),
    HD_1080("Full HD (1080p Max)", "1080p", 1920, 1080, 0, Int.MAX_VALUE, false),
    HD_720("HD Saver (720p)", "720p", 1280, 720, 0, 3_200_000, false),
    SD_480("Data Saver (480p)", "480p", 854, 480, 0, 1_500_000, false)
}

data class TrackOption(
    val id: String,
    val label: String,
    val languageCode: String,
    val groupIndex: Int,
    val trackIndex: Int,
    val isSelected: Boolean
)

data class PlaybackUiState(
    val player: Player? = null,
    val activeChannel: ChannelEntity? = null,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val isCasting: Boolean = false,
    val isOffline: Boolean = false,
    val deviceInfo: DeviceInfo? = null,
    val videoSize: VideoSize = VideoSize.UNKNOWN,
    val selectedVideoQuality: VideoQualityPreset = VideoQualityPreset.AUTO,
    val audioTracks: List<TrackOption> = emptyList(),
    val subtitleTracks: List<TrackOption> = emptyList(),
    val subtitlesDisabled: Boolean = true,
    val errorMessage: String? = null,
    val usingBackupStream: Boolean = false,
    val backupFailoverNotice: String? = null,
    val playbackSpeed: Float = 1.0f,
    val audioOnlyMode: Boolean = false,
    val dataSaverEnabled: Boolean = false,
    val measuredBytesPerSec: Long = 0L,
    val streamBandwidthBps: Long = 0L
)

@OptIn(UnstableApi::class)
class PlayerControllerManager(context: Context) {

    private val appContext = context.applicationContext
    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private var isServiceBound = false
    private var isBindingInProgress = false
    private var boundPlaybackService: PlaybackService.LocalBinder? = null

    private val playbackServiceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: android.content.ComponentName?, service: IBinder?) {
            isBindingInProgress = false
            val binder = service as? PlaybackService.LocalBinder
            boundPlaybackService = binder
            binder?.setSkipCallbacks(
                onNext = { onSkipToNext?.invoke() },
                onPrevious = { onSkipToPrevious?.invoke() }
            )
            val boundPlayer = binder?.getPlayer()
            if (boundPlayer != null) {
                attachActivePlayer(boundPlayer)
            } else {
                attachActivePlayer(buildDirectFallbackExoPlayer())
            }
        }

        override fun onServiceDisconnected(name: android.content.ComponentName?) {
            isServiceBound = false
            isBindingInProgress = false
            boundPlaybackService?.setSkipCallbacks(null, null)
            boundPlaybackService = null
            _state.value.player?.removeListener(playerListener)
            _state.update { it.copy(player = null) }
        }
    }

    private val _state = MutableStateFlow(PlaybackUiState(isOffline = !hasActiveNetwork()))
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private var pendingChannel: ChannelEntity? = null
    private var pendingLowLatency: Boolean = true
    private var pendingPreferredLang: String = "auto"
    private var pendingResumePositionMs: Long = 0L
    private var retriedRefreshForChannelId: String? = null
    private var currentLoadedStreamUrl: String? = null
    private val triedStreamUrlsForChannel = LinkedHashSet<String>()
    private val telemetryScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val mainScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var speedSamplerJob: Job? = null
    private var bufferingWatchdogJob: Job? = null
    private var hasPlaybackStartedOnceForItem: Boolean = false

    private val analyticsListener = object : AnalyticsListener {
        override fun onBandwidthEstimate(
            eventTime: AnalyticsListener.EventTime,
            totalLoadTimeMs: Int,
            totalBytesLoaded: Long,
            bitrateEstimate: Long
        ) {
            if (bitrateEstimate > 0L) {
                _state.update { it.copy(streamBandwidthBps = bitrateEstimate) }
            }
        }
    }

    var onStreamHostUnreachable: ((ChannelEntity) -> Unit)? = null
    var onAutoBackupChannelNeeded: ((ChannelEntity, String) -> Boolean)? = null
    var onMediaEnded: ((ChannelEntity) -> Unit)? = null
    var onSkipToNext: (() -> Unit)? = null
    var onSkipToPrevious: (() -> Unit)? = null

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            _state.update { it.copy(isOffline = false) }
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            val hasInternet = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            _state.update { it.copy(isOffline = !hasInternet) }
        }

        override fun onLost(network: Network) {
            if (!hasActiveNetwork()) {
                _state.update { it.copy(isOffline = true) }
            }
        }
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val buffering = playbackState == Player.STATE_BUFFERING
            if (playbackState == Player.STATE_READY) {
                hasPlaybackStartedOnceForItem = true
                bufferingWatchdogJob?.cancel()
                bufferingWatchdogJob = null
                if (pendingResumePositionMs > 0L) {
                    val player = _state.value.player
                    if (player != null && player.isCurrentMediaItemSeekable) {
                        val safeDuration = player.duration.takeIf { it > 0L }
                        val target = if (safeDuration != null) {
                            pendingResumePositionMs.coerceIn(0L, (safeDuration - 3_000L).coerceAtLeast(0L))
                        } else {
                            pendingResumePositionMs
                        }
                        player.seekTo(target)
                    }
                    pendingResumePositionMs = 0L
                }
            } else if (playbackState == Player.STATE_BUFFERING) {
                val activeUrl = currentLoadedStreamUrl ?: _state.value.activeChannel?.streamUrl.orEmpty()
                val activeCh = _state.value.activeChannel
                if (!isLocalFileUri(activeUrl) &&
                    (activeCh == null || !StreamUrlUtils.isWebEmbedStream(activeUrl, activeCh.contentType))
                ) {
                    startBufferingWatchdog()
                }
            } else {
                bufferingWatchdogJob?.cancel()
                bufferingWatchdogJob = null
            }

            if (playbackState == Player.STATE_ENDED) {
                _state.value.activeChannel?.let { endedChannel ->
                    onMediaEnded?.invoke(endedChannel)
                }
            }
            _state.update {
                it.copy(
                    isBuffering = buffering,
                    errorMessage = if (playbackState == Player.STATE_READY) null else it.errorMessage
                )
            }
        }

        override fun onVideoSizeChanged(videoSize: VideoSize) {
            _state.update { it.copy(videoSize = videoSize) }
        }

        override fun onDeviceInfoChanged(deviceInfo: DeviceInfo) {
            val isRemote = deviceInfo.playbackType == DeviceInfo.PLAYBACK_TYPE_REMOTE
            _state.update { it.copy(isCasting = isRemote, deviceInfo = deviceInfo) }
        }

        override fun onTracksChanged(tracks: Tracks) {
            parseTracks(tracks)
        }

        override fun onPlayerError(error: PlaybackException) {
            bufferingWatchdogJob?.cancel()
            bufferingWatchdogJob = null
            val player = _state.value.player ?: return
            if (error.errorCode == PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW) {
                player.seekToDefaultPosition()
                player.prepare()
                return
            }

            val currentChannel = _state.value.activeChannel
            val activeUrl = currentLoadedStreamUrl ?: currentChannel?.streamUrl.orEmpty()
            val isLocalFile = isLocalFileUri(activeUrl)
            val unknownHost = isUnknownHostError(error)
            if (!isLocalFile && (!hasActiveNetwork() || (unknownHost && !hasValidatedNetwork()))) {
                _state.update {
                    it.copy(
                        isBuffering = false,
                        isPlaying = false,
                        isOffline = true,
                        errorMessage = "No internet connection. Reconnect to Wi-Fi or mobile data and tap Retry."
                    )
                }
                return
            }

            if (currentChannel != null && !isLocalFile) {
                val nextMirror = LyngsatStreamFallbackResolver.candidateMirrorsFor(
                    channelName = currentChannel.name,
                    primaryUrl = activeUrl,
                    backupUrl = currentChannel.backupStreamUrl
                ).firstOrNull { candidate -> candidate !in triedStreamUrlsForChannel }

                if (nextMirror != null) {
                    _state.update {
                        it.copy(
                            usingBackupStream = true,
                            backupFailoverNotice = "Stream error — switched to backup mirror",
                            errorMessage = null,
                            isBuffering = true
                        )
                    }
                    loadStream(
                        player = player,
                        channel = currentChannel,
                        streamUrl = nextMirror,
                        lowLatency = pendingLowLatency,
                        preferredAudioLang = pendingPreferredLang
                    )
                    return
                }
            }

            if (currentChannel != null && !isLocalFile) {
                if (isHostOrNetworkError(error) && retriedRefreshForChannelId != currentChannel.id) {
                    retriedRefreshForChannelId = currentChannel.id
                    onStreamHostUnreachable?.invoke(currentChannel)
                }
                if (onAutoBackupChannelNeeded?.invoke(currentChannel, "playback error") == true) {
                    _state.update {
                        it.copy(
                            isBuffering = true,
                            errorMessage = null
                        )
                    }
                    return
                }
            }

            val friendlyError = if (isHostOrNetworkError(error)) {
                "Stream host is currently unreachable. Tap Retry or sync fresh LyngSat links."
            } else {
                error.localizedMessage ?: "Stream temporarily unavailable. Try verifying links or switching channel."
            }

            _state.update {
                it.copy(
                    isBuffering = false,
                    isPlaying = false,
                    errorMessage = friendlyError
                )
            }
        }
    }

    private fun isLocalFileUri(url: String): Boolean {
        return url.startsWith("file://", ignoreCase = true) || url.startsWith("/")
    }

    private fun startBufferingWatchdog() {
        bufferingWatchdogJob?.cancel()
        val timeoutMs = if (hasPlaybackStartedOnceForItem) 15_000L else 12_000L
        bufferingWatchdogJob = mainScope.launch {
            delay(timeoutMs)
            val snap = _state.value
            val currentChannel = snap.activeChannel ?: return@launch
            val player = snap.player ?: return@launch
            if (player.playbackState != Player.STATE_BUFFERING || !player.playWhenReady) return@launch
            val activeUrl = currentLoadedStreamUrl ?: currentChannel.streamUrl
            if (isLocalFileUri(activeUrl)) return@launch

            val nextMirror = LyngsatStreamFallbackResolver.candidateMirrorsFor(
                channelName = currentChannel.name,
                primaryUrl = activeUrl,
                backupUrl = currentChannel.backupStreamUrl
            ).firstOrNull { candidate -> candidate !in triedStreamUrlsForChannel }

            if (nextMirror != null) {
                _state.update {
                    it.copy(
                        usingBackupStream = true,
                        backupFailoverNotice = "Stream stalled — switched to backup mirror",
                        errorMessage = null,
                        isBuffering = true
                    )
                }
                loadStream(
                    player = player,
                    channel = currentChannel,
                    streamUrl = nextMirror,
                    lowLatency = pendingLowLatency,
                    preferredAudioLang = pendingPreferredLang
                )
                return@launch
            }

            if (hasActiveNetwork()) {
                val handled = onAutoBackupChannelNeeded?.invoke(currentChannel, "buffering stall timeout") == true
                if (!handled) {
                    _state.update {
                        it.copy(
                            isBuffering = false,
                            isPlaying = false,
                            errorMessage = "Stream stalled on buffering. Tap Retry or pick another channel."
                        )
                    }
                }
            }
        }
    }

    fun reportFailoverExhausted(channelId: String, message: String) {
        if (_state.value.activeChannel?.id == channelId) {
            bufferingWatchdogJob?.cancel()
            bufferingWatchdogJob = null
            _state.update {
                it.copy(
                    isBuffering = false,
                    isPlaying = false,
                    errorMessage = message
                )
            }
        }
    }

    fun hasActiveNetwork(): Boolean {
        val cm = connectivityManager ?: return true
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun isMeteredNetwork(): Boolean {
        val cm = connectivityManager ?: return false
        return cm.isActiveNetworkMetered
    }

    private fun hasValidatedNetwork(): Boolean {
        val cm = connectivityManager ?: return true
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    private fun isUnknownHostError(error: PlaybackException): Boolean {
        var cause: Throwable? = error
        while (cause != null) {
            if (cause is UnknownHostException) {
                return true
            }
            cause = cause.cause
        }
        return false
    }

    private fun isHostOrNetworkError(error: PlaybackException): Boolean {
        var cause: Throwable? = error
        while (cause != null) {
            if (cause is UnknownHostException || cause is HttpDataSource.HttpDataSourceException) {
                return true
            }
            cause = cause.cause
        }
        return error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ||
            error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ||
            error.errorCode == PlaybackException.ERROR_CODE_IO_UNSPECIFIED
    }

    private var isNetworkMonitoring = false

    fun startNetworkMonitoring() {
        _state.update { it.copy(isOffline = !hasActiveNetwork()) }
        if (isNetworkMonitoring) return
        runCatching {
            connectivityManager?.registerDefaultNetworkCallback(networkCallback)
            isNetworkMonitoring = true
        }
    }

    private var fallbackExoPlayer: androidx.media3.exoplayer.ExoPlayer? = null

    fun connect() {
        startNetworkMonitoring()
        if (_state.value.player != null || isBindingInProgress) return
        val bindIntent = Intent(appContext, PlaybackService::class.java)
        isBindingInProgress = true
        val bound = runCatching {
            appContext.bindService(bindIntent, playbackServiceConnection, Context.BIND_AUTO_CREATE)
        }.getOrDefault(false)
        if (bound) {
            isServiceBound = true
        } else {
            isBindingInProgress = false
            attachActivePlayer(buildDirectFallbackExoPlayer())
        }
    }

    private fun startSpeedTelemetrySampler() {
        if (speedSamplerJob?.isActive == true) return
        speedSamplerJob = telemetryScope.launch {
            val uid = Process.myUid()
            var lastRx = TrafficStats.getUidRxBytes(uid)
            var lastTs = System.currentTimeMillis()
            while (isActive) {
                delay(1000L)
                val nowTs = System.currentTimeMillis()
                val nowRx = TrafficStats.getUidRxBytes(uid)
                if (_state.value.activeChannel != null &&
                    lastRx != TrafficStats.UNSUPPORTED.toLong() &&
                    nowRx != TrafficStats.UNSUPPORTED.toLong() &&
                    nowRx >= lastRx
                ) {
                    val dtSec = ((nowTs - lastTs).coerceAtLeast(250L)) / 1000.0
                    val instantBps = ((nowRx - lastRx) / dtSec).toLong().coerceAtLeast(0L)
                    _state.update { cur ->
                        val prev = cur.measuredBytesPerSec
                        val smoothed = if (prev > 0L) ((prev * 0.4) + (instantBps * 0.6)).toLong() else instantBps
                        cur.copy(measuredBytesPerSec = smoothed)
                    }
                }
                lastRx = nowRx
                lastTs = nowTs
            }
        }
    }

    private fun attachActivePlayer(player: Player) {
        player.addListener(playerListener)
        (player as? ExoPlayer)?.addAnalyticsListener(analyticsListener)
        startSpeedTelemetrySampler()
        val isRemote = player.deviceInfo.playbackType == DeviceInfo.PLAYBACK_TYPE_REMOTE
        _state.update {
            it.copy(
                player = player,
                isPlaying = player.isPlaying,
                isBuffering = player.playbackState == Player.STATE_BUFFERING,
                isCasting = isRemote,
                deviceInfo = player.deviceInfo,
                videoSize = player.videoSize
            )
        }
        parseTracks(player.currentTracks)
        pendingChannel?.let { channel ->
            pendingChannel = null
            playChannel(channel, pendingLowLatency, pendingPreferredLang, false, pendingResumePositionMs)
        }
    }

    private fun buildDirectFallbackExoPlayer(): ExoPlayer {
        fallbackExoPlayer?.let { return it }
        return SharedExoPlayerFactory.buildPlayer(appContext, isShorts = false)
            .also { fallbackExoPlayer = it }
    }

    fun disconnect() {
        bufferingWatchdogJob?.cancel()
        bufferingWatchdogJob = null
        speedSamplerJob?.cancel()
        speedSamplerJob = null
        if (isNetworkMonitoring) {
            runCatching { connectivityManager?.unregisterNetworkCallback(networkCallback) }
            isNetworkMonitoring = false
        }
        (_state.value.player as? ExoPlayer)?.removeAnalyticsListener(analyticsListener)
        _state.value.player?.removeListener(playerListener)
        boundPlaybackService?.setSkipCallbacks(null, null)
        boundPlaybackService = null
        if (isServiceBound) {
            runCatching { appContext.unbindService(playbackServiceConnection) }
            isServiceBound = false
        }
        isBindingInProgress = false
        fallbackExoPlayer?.release()
        fallbackExoPlayer = null
        _state.update { it.copy(player = null, measuredBytesPerSec = 0L, streamBandwidthBps = 0L) }
    }

    fun playChannel(
        channel: ChannelEntity,
        lowLatency: Boolean = true,
        preferredAudioLang: String = "auto",
        isRetryFromSync: Boolean = false,
        resumePositionMs: Long = 0L,
        backupFailoverNotice: String? = null
    ) {
        pendingLowLatency = lowLatency
        pendingPreferredLang = preferredAudioLang
        pendingResumePositionMs = if (channel.contentType != com.example.data.model.ContentSourceType.LIVE_TV &&
            resumePositionMs >= 5_000L
        ) {
            resumePositionMs
        } else {
            0L
        }
        if (!isRetryFromSync) {
            retriedRefreshForChannelId = null
            triedStreamUrlsForChannel.clear()
        }

        val isLocalFile = isLocalFileUri(channel.streamUrl)
        if (!isLocalFile && !hasActiveNetwork()) {
            _state.value.player?.stop()
            _state.update {
                it.copy(
                    activeChannel = channel,
                    isPlaying = false,
                    isBuffering = false,
                    isOffline = true,
                    backupFailoverNotice = null,
                    errorMessage = "No internet connection. Reconnect to Wi-Fi or mobile data and tap Retry."
                )
            }
            return
        }

        if (StreamUrlUtils.isWebEmbedStream(channel.streamUrl, channel.contentType)) {
            _state.value.player?.stop()
            _state.value.player?.clearMediaItems()
            currentLoadedStreamUrl = channel.streamUrl
            startSpeedTelemetrySampler()
            _state.update {
                it.copy(
                    activeChannel = channel,
                    isPlaying = true,
                    isBuffering = false,
                    isOffline = false,
                    videoSize = VideoSize.UNKNOWN,
                    audioTracks = emptyList(),
                    subtitleTracks = emptyList(),
                    errorMessage = null,
                    usingBackupStream = false,
                    backupFailoverNotice = null,
                    measuredBytesPerSec = 0L,
                    streamBandwidthBps = 0L
                )
            }
            return
        }

        val player = _state.value.player
        if (player == null) {
            pendingChannel = channel
            connect()
            _state.update {
                it.copy(
                    activeChannel = channel,
                    errorMessage = null,
                    isOffline = !isLocalFile && !hasActiveNetwork(),
                    usingBackupStream = isRetryFromSync,
                    backupFailoverNotice = if (isRetryFromSync) backupFailoverNotice else null,
                    videoSize = VideoSize.UNKNOWN,
                    audioTracks = emptyList(),
                    subtitleTracks = emptyList(),
                    isBuffering = true
                )
            }
            return
        }

        _state.update {
            it.copy(
                activeChannel = channel,
                errorMessage = null,
                isOffline = !isLocalFile && !hasActiveNetwork(),
                usingBackupStream = isRetryFromSync,
                backupFailoverNotice = if (isRetryFromSync) backupFailoverNotice else null,
                videoSize = VideoSize.UNKNOWN,
                audioTracks = emptyList(),
                subtitleTracks = emptyList(),
                isBuffering = true
            )
        }
        loadStream(player, channel, channel.streamUrl, lowLatency, preferredAudioLang)
    }

    private fun loadStream(
        player: Player,
        channel: ChannelEntity,
        streamUrl: String,
        lowLatency: Boolean,
        preferredAudioLang: String
    ) {
        val isLocalFile = isLocalFileUri(streamUrl)
        if (!isLocalFile && !hasActiveNetwork()) {
            player.stop()
            _state.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    isOffline = true,
                    errorMessage = "No internet connection. Reconnect to Wi-Fi or mobile data and tap Retry."
                )
            }
            return
        }

        hasPlaybackStartedOnceForItem = false
        bufferingWatchdogJob?.cancel()
        bufferingWatchdogJob = null
        currentLoadedStreamUrl = streamUrl
        triedStreamUrlsForChannel += streamUrl
        player.volume = 1.0f
        if (channel.contentType == ContentSourceType.LIVE_TV ||
            channel.contentType == ContentSourceType.RADIO_FM
        ) {
            MediaCacheProvider.markLiveNoCache(streamUrl)
        }

        val builder = MediaItem.Builder()
            .setMediaId(channel.id)
            .setUri(streamUrl)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(channel.name)
                    .setArtist("${channel.flagEmoji} ${channel.countryName} • ${channel.category}")
                    .apply {
                        if (channel.logoUrl.isNotBlank()) {
                            setArtworkUri(Uri.parse(channel.logoUrl))
                        }
                    }
                    .build()
            )

        StreamUrlUtils.detectStreamingMimeType(streamUrl)?.let { detectedMime ->
            builder.setMimeType(detectedMime)
        }

        if (channel.contentType == ContentSourceType.LIVE_TV) {
            builder.setLiveConfiguration(
                MediaItem.LiveConfiguration.Builder()
                    .setTargetOffsetMs(if (lowLatency) 3_000L else 6_000L)
                    .setMinOffsetMs(if (lowLatency) 1_500L else 3_000L)
                    .setMaxOffsetMs(if (lowLatency) 8_000L else 15_000L)
                    .setMaxPlaybackSpeed(1.04f)
                    .setMinPlaybackSpeed(0.96f)
                    .build()
            )
        }

        val audioContentType = when (channel.contentType) {
            ContentSourceType.RADIO_FM -> C.AUDIO_CONTENT_TYPE_MUSIC
            ContentSourceType.PODCAST -> C.AUDIO_CONTENT_TYPE_SPEECH
            else -> C.AUDIO_CONTENT_TYPE_MOVIE
        }
        player.setAudioAttributes(
            AudioAttributes.Builder()
                .setContentType(audioContentType)
                .setUsage(C.USAGE_MEDIA)
                .build(),
            true
        )

        applyPreferredAudioLanguage(preferredAudioLang)
        val effectiveQuality = if (_state.value.dataSaverEnabled && isMeteredNetwork()) {
            VideoQualityPreset.SD_480
        } else {
            _state.value.selectedVideoQuality
        }
        applyVideoQualityPreset(effectiveQuality)
        applyAudioOnlyTrackSetting(player, _state.value.audioOnlyMode)
        if (channel.contentType != ContentSourceType.LIVE_TV) {
            player.setPlaybackSpeed(_state.value.playbackSpeed)
        } else {
            player.setPlaybackSpeed(1.0f)
        }
        player.setMediaItem(builder.build())
        player.playWhenReady = true
        player.prepare()
        player.play()
    }

    fun selectVideoQuality(preset: VideoQualityPreset) {
        _state.update { it.copy(selectedVideoQuality = preset) }
        applyVideoQualityPreset(preset)
    }

    fun setPlaybackSpeed(speed: Float) {
        val safeSpeed = speed.coerceIn(0.5f, 2.0f)
        _state.update { it.copy(playbackSpeed = safeSpeed) }
        val active = _state.value.activeChannel
        if (active == null || active.contentType != com.example.data.model.ContentSourceType.LIVE_TV) {
            _state.value.player?.setPlaybackSpeed(safeSpeed)
        }
    }

    fun setAudioOnlyMode(enabled: Boolean) {
        _state.update { it.copy(audioOnlyMode = enabled) }
        _state.value.player?.let { applyAudioOnlyTrackSetting(it, enabled) }
    }

    fun setDataSaverMode(enabled: Boolean) {
        _state.update { it.copy(dataSaverEnabled = enabled) }
        val effectivePreset = if (enabled && isMeteredNetwork()) {
            VideoQualityPreset.SD_480
        } else {
            _state.value.selectedVideoQuality
        }
        applyVideoQualityPreset(effectivePreset)
    }

    fun seekToPosition(positionMs: Long) {
        val player = _state.value.player ?: return
        if (player.isCurrentMediaItemSeekable) {
            player.seekTo(positionMs.coerceAtLeast(0L))
        }
    }

    private fun applyAudioOnlyTrackSetting(player: Player, audioOnly: Boolean) {
        player.trackSelectionParameters = player.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, audioOnly)
            .build()
    }

    private fun applyVideoQualityPreset(preset: VideoQualityPreset) {
        val player = _state.value.player ?: return
        val builder = player.trackSelectionParameters.buildUpon()
        if (preset == VideoQualityPreset.AUTO) {
            builder.clearVideoSizeConstraints()
            builder.setMinVideoBitrate(0)
            builder.setMaxVideoBitrate(Int.MAX_VALUE)
            builder.setForceHighestSupportedBitrate(false)
        } else if (preset == VideoQualityPreset.ULTRA_BEST) {
            builder.clearVideoSizeConstraints()
            builder.setMinVideoBitrate(preset.minBitrate)
            builder.setMaxVideoBitrate(Int.MAX_VALUE)
            builder.setForceHighestSupportedBitrate(true)
        } else {
            builder.setMaxVideoSize(preset.maxWidth, preset.maxHeight)
            builder.setMinVideoBitrate(preset.minBitrate)
            builder.setMaxVideoBitrate(preset.maxBitrate)
            builder.setForceHighestSupportedBitrate(false)
        }
        player.trackSelectionParameters = builder.build()
    }

    fun applyPreferredAudioLanguage(langCode: String) {
        val player = _state.value.player ?: return
        val paramsBuilder = player.trackSelectionParameters.buildUpon()
        if (langCode == "auto" || langCode.isBlank()) {
            paramsBuilder.setPreferredAudioLanguages()
        } else {
            paramsBuilder.setPreferredAudioLanguage(langCode)
        }
        player.trackSelectionParameters = paramsBuilder.build()
    }

    fun selectAudioTrack(option: TrackOption) {
        val player = _state.value.player ?: return
        val groups = player.currentTracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }
        val group = groups.getOrNull(option.groupIndex) ?: return
        player.trackSelectionParameters = player.trackSelectionParameters
            .buildUpon()
            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, option.trackIndex))
            .build()
    }

    fun selectSubtitleTrack(option: TrackOption) {
        val player = _state.value.player ?: return
        val groups = player.currentTracks.groups.filter { it.type == C.TRACK_TYPE_TEXT }
        val group = groups.getOrNull(option.groupIndex) ?: return
        player.trackSelectionParameters = player.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, option.trackIndex))
            .build()
        _state.update { it.copy(subtitlesDisabled = false) }
    }

    fun disableSubtitles() {
        val player = _state.value.player ?: return
        player.trackSelectionParameters = player.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            .build()
        _state.update { it.copy(subtitlesDisabled = true) }
    }

    fun seekToLiveEdge() {
        val player = _state.value.player ?: return
        player.seekToDefaultPosition()
        player.play()
    }

    fun setPlayerVolume(volume: Float) {
        _state.value.player?.volume = volume.coerceIn(0f, 1f)
    }

    fun togglePlayPause() {
        val player = _state.value.player ?: return
        if (player.isPlaying) {
            player.pause()
        } else {
            player.volume = 1.0f
            player.play()
        }
    }

    fun pausePlayback() {
        bufferingWatchdogJob?.cancel()
        bufferingWatchdogJob = null
        _state.value.player?.let { player ->
            if (player.isPlaying) {
                player.pause()
            } else {
                player.playWhenReady = false
            }
        }
        _state.update { it.copy(isPlaying = false, isBuffering = false) }
    }

    fun stopPlayback() {
        bufferingWatchdogJob?.cancel()
        bufferingWatchdogJob = null
        _state.value.player?.volume = 1.0f
        _state.value.player?.stop()
        _state.value.player?.clearMediaItems()
        _state.update {
            it.copy(
                activeChannel = null,
                isPlaying = false,
                isBuffering = false,
                backupFailoverNotice = null
            )
        }
    }

    private fun parseTracks(tracks: Tracks) {
        val audioList = mutableListOf<TrackOption>()
        val textList = mutableListOf<TrackOption>()
        var audioGroupIdx = 0
        var textGroupIdx = 0

        tracks.groups.forEach { group ->
            when (group.type) {
                C.TRACK_TYPE_AUDIO -> {
                    for (i in 0 until group.length) {
                        if (!group.isTrackSupported(i)) continue
                        val format = group.getTrackFormat(i)
                        val langCode = format.language ?: "und"
                        val displayLang = formatLanguageLabel(langCode, format.label, "Audio ${audioList.size + 1}")
                        val bitrateSuffix = if (format.bitrate > 0) " • ${format.bitrate / 1000} kbps" else ""
                        audioList += TrackOption(
                            id = "a_${audioGroupIdx}_$i",
                            label = "$displayLang$bitrateSuffix",
                            languageCode = langCode,
                            groupIndex = audioGroupIdx,
                            trackIndex = i,
                            isSelected = group.isTrackSelected(i)
                        )
                    }
                    audioGroupIdx++
                }
                C.TRACK_TYPE_TEXT -> {
                    for (i in 0 until group.length) {
                        if (!group.isTrackSupported(i)) continue
                        val format = group.getTrackFormat(i)
                        val langCode = format.language ?: "und"
                        val displayLang = formatLanguageLabel(langCode, format.label, "Subtitles ${textList.size + 1}")
                        textList += TrackOption(
                            id = "t_${textGroupIdx}_$i",
                            label = displayLang,
                            languageCode = langCode,
                            groupIndex = textGroupIdx,
                            trackIndex = i,
                            isSelected = group.isTrackSelected(i)
                        )
                    }
                    textGroupIdx++
                }
            }
        }

        _state.update {
            it.copy(
                audioTracks = audioList,
                subtitleTracks = textList,
                subtitlesDisabled = textList.none { t -> t.isSelected }
            )
        }
    }

    private fun formatLanguageLabel(code: String, rawLabel: String?, fallback: String): String {
        val localeName = if (code != "und" && code.isNotBlank()) {
            Locale.forLanguageTag(code).getDisplayLanguage(Locale.ENGLISH)
                .replaceFirstChar { c -> c.uppercase() }
                .ifBlank { code.uppercase() }
        } else {
            ""
        }
        return when {
            !rawLabel.isNullOrBlank() && localeName.isNotBlank() && !rawLabel.equals(localeName, true) ->
                "$localeName ($rawLabel)"
            localeName.isNotBlank() -> localeName
            !rawLabel.isNullOrBlank() -> rawLabel
            else -> fallback
        }
    }
}
