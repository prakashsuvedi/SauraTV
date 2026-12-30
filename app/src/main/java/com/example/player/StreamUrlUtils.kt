package com.example.player

import android.net.Uri
import androidx.media3.common.MimeTypes
import com.example.data.model.ContentSourceType

object StreamUrlUtils {

    private val ytRegex = Regex(
        """(?:youtube\.com/(?:watch\?(?:.*&)?v=|embed/|v/|live/|shorts/)|youtu\.be/)([A-Za-z0-9_-]{11})""",
        RegexOption.IGNORE_CASE
    )

    private val tiktokRegex = Regex(
        """tiktok\.com/@[^/]+/video/(\d+)""",
        RegexOption.IGNORE_CASE
    )

    fun extractYouTubeVideoId(url: String): String? {
        val trimmed = url.trim()
        val match = ytRegex.find(trimmed)
        if (match != null) return match.groupValues[1]
        val parsed = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return null
        return parsed.getQueryParameter("v")?.takeIf { it.length == 11 }
    }

    fun buildYouTubeEmbedUrl(videoId: String): String =
        "https://www.youtube-nocookie.com/embed/$videoId?autoplay=1&playsinline=1&rel=0&modestbranding=1&enablejsapi=1"

    fun buildYouTubeThumbnailUrl(videoId: String): String =
        "https://img.youtube.com/vi/$videoId/hqdefault.jpg"

    fun extractTikTokVideoId(url: String): String? =
        tiktokRegex.find(url.trim())?.groupValues?.getOrNull(1)

    fun buildTikTokEmbedUrl(videoId: String): String =
        "https://www.tiktok.com/embed/v2/$videoId"

    fun isLivePortalUrl(url: String): Boolean {
        val lower = url.trim().lowercase()
        return lower.contains("icc.tv") ||
            lower.contains("plus.fifa.com") ||
            lower.contains("fifa.com/fifaplus") ||
            lower.contains("olympics.com/en/live")
    }

    fun isWebEmbedStream(url: String, sourceType: ContentSourceType): Boolean {
        val trimmed = url.trim()
        if (isDirectMediaStream(trimmed)) return false
        if (isLivePortalUrl(trimmed)) return true
        if (extractYouTubeVideoId(trimmed) != null) return true
        if (sourceType == ContentSourceType.YOUTUBE && (trimmed.contains("youtube.com", true) || trimmed.contains("youtu.be", true))) {
            return true
        }
        if (extractTikTokVideoId(trimmed) != null) return true
        if (sourceType == ContentSourceType.TIKTOK && trimmed.contains("tiktok.com", true)) {
            return true
        }
        val lower = trimmed.lowercase()
        return lower.contains("twitch.tv/") ||
            lower.contains("dailymotion.com/") ||
            lower.contains("vimeo.com/") ||
            lower.contains("kick.com/") ||
            lower.contains("rumble.com/embed")
    }

    fun isAudioStream(url: String): Boolean {
        val lower = url.lowercase().substringBefore('?')
        return lower.endsWith(".mp3") ||
            lower.endsWith(".aac") ||
            lower.endsWith(".aacp") ||
            lower.endsWith(".m4a") ||
            lower.endsWith(".ogg") ||
            lower.endsWith(".opus") ||
            lower.endsWith(".flac") ||
            lower.endsWith(".livx") ||
            lower.endsWith(".nsv") ||
            lower.endsWith(".audio") ||
            lower.contains("icecast") ||
            lower.contains("shoutcast") ||
            lower.contains("streamtheworld") ||
            lower.contains("zeno.fm") ||
            lower.contains("prasarbharati") ||
            (lower.contains("akamaized.net/hls/live") && lower.contains("radio"))
    }

    fun isDirectMediaStream(url: String): Boolean {
        val lower = url.lowercase().substringBefore('?')
        return lower.contains(".m3u8") ||
            lower.contains(".mpd") ||
            lower.contains(".mp4") ||
            lower.contains(".m4v") ||
            lower.contains(".webm") ||
            lower.contains(".mkv") ||
            lower.contains(".ts") ||
            lower.endsWith("/manifest") ||
            lower.endsWith("playlist.php") ||
            isAudioStream(url)
    }

    fun detectStreamingMimeType(url: String): String? {
        val lower = url.trim().lowercase()
        return when {
            lower.contains(".mpd") || lower.contains("/dash/") ->
                MimeTypes.APPLICATION_MPD
            lower.contains(".m3u8") ->
                MimeTypes.APPLICATION_M3U8
            else -> null
        }
    }
}
