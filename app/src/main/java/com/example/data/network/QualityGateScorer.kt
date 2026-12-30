package com.example.data.network

import com.example.data.model.ChannelEntity
import kotlin.math.ln

/**
 * Unified 0–100 Quality & Content Hygiene scorer shared by YouTube RSS ingestion,
 * Movie/Series ranking, and the Admin Studio Live Crawl Review Queue.
 */
data class QualityScoreBreakdown(
    val totalScore: Int,
    val popularityScore: Int,
    val ratingPart: Int,
    val freshnessScore: Int,
    val hdSignalScore: Int,
    val hygieneScore: Int,
    val badge: String,
    val isClipRejected: Boolean
)

object QualityGateScorer {

    private val clipRejectKeywords = listOf(
        "official trailer", "teaser", "coming soon", "promo ", " promo",
        "releasing tomorrow", "releasing on ", "watch now on ", "jukebox",
        "lyrical video", "full audio song", "video song", "logo.3gp",
        "movie scene", "best scene", "comedy scene", "action scene",
        "romantic scene", "emotional scene", "climax scene", "police station scene",
        "funny clips", "best scenes", "song |", "| song", "dialogue",
        "reaction video", "roast", "behind the scenes", "making of", "shorts"
    )

    private val genreKeywords: List<Pair<String, List<String>>> = listOf(
        "Mystery" to listOf("mystery", "detective", "whodunit", "unsolved", "secret", "rahasya", "suspense", "jaasoos"),
        "Thriller" to listOf("thriller", "suspense", "conspiracy", "spy", "assassin", "hostage", "manhunt", "psychological"),
        "Crime" to listOf("crime", "mafia", "gangster", "police", "murder", "heist", "noir", "courtroom", "inspector"),
        "Romance" to listOf("romance", "romantic", "love story", "love ", "pyaar", "ishq", "dil ", "maya", "prem"),
        "Comedy" to listOf("comedy", "funny", "laugh", "hilarious", "parody", "slapstick", "hasya", "mr bean"),
        "Drama" to listOf("drama", "family drama", "emotional", "life story", "biography", "social"),
        "Horror" to listOf("horror", "ghost", "haunted", "bhoot", "paranormal", "scary", "terror", "curse"),
        "Sci-Fi" to listOf("sci-fi", "scifi", "science fiction", "space", "future", "alien", "time travel", "robot", "mars"),
        "Action" to listOf("action", "superhit", "fight", "fighter", "commando", "warrior", "battle", "revenge")
    )

    fun isClipOrPromo(title: String, requireFullMovieMarker: Boolean): Boolean {
        val lower = title.lowercase()
        if (clipRejectKeywords.any { lower.contains(it) } ||
            lower.endsWith(" scene") || lower.endsWith(" scenes")
        ) {
            return true
        }
        if (!requireFullMovieMarker) return false
        return !(lower.contains("full movie") ||
            lower.contains("full hindi movie") ||
            lower.contains("full nepali movie") ||
            lower.contains("nepali movie") ||
            lower.contains("full hd movie") ||
            lower.contains("full 4k movie") ||
            lower.contains("full documentary") ||
            lower.contains("फुल मूवी") ||
            lower.contains("स्पेशल मूवी") ||
            lower.contains("नेपाली चलचित्र") ||
            lower.contains("नेपाली फिल्म") ||
            lower.contains("हिंदी डब्ड मूवी") ||
            lower.contains("हिंदी फिल्म") ||
            lower.contains("फिल्म |") ||
            (lower.contains("superhit") && lower.contains("movie")) ||
            (lower.contains("blockbuster") && lower.contains("movie")))
    }

    fun inferGenres(title: String, description: String, baseGenresCsv: String): String {
        val text = "${title.lowercase()} ${description.lowercase()}"
        val combined = mutableListOf<String>()
        baseGenresCsv.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .forEach { combined += it }
        for ((genre, hints) in genreKeywords) {
            if (hints.any { text.contains(it) } && combined.none { it.equals(genre, true) }) {
                combined += genre
            }
        }
        return combined.distinctBy { it.lowercase() }.joinToString(",")
    }

    fun score(
        title: String,
        viewCount: Long,
        starAverage: Float,
        starCount: Int,
        publishedEpochMs: Long,
        isHdVerified: Boolean,
        isOfficialSource: Boolean,
        requireFullMovieMarker: Boolean,
        nowMs: Long = System.currentTimeMillis()
    ): QualityScoreBreakdown {
        val clipRejected = isClipOrPromo(title, requireFullMovieMarker)

        // 30 pts: popularity / watch-hour proxy (log scale up to ~10M views)
        val popRaw = if (viewCount > 0L) {
            (ln(viewCount.toDouble() + 1.0) / ln(10_000_000.0)).coerceIn(0.0, 1.0)
        } else if (isOfficialSource) {
            0.55
        } else {
            0.25
        }
        val popularityScore = (popRaw * 30.0).toInt().coerceIn(0, 30)

        // 25 pts: review / rating signal
        val effectiveStar = when {
            starAverage > 0f -> starAverage.coerceIn(1f, 5f)
            isOfficialSource -> 4.4f
            else -> 3.8f
        }
        val ratingConfidence = if (starCount >= 200) 1.0 else if (starCount >= 20) 0.9 else 0.8
        val ratingPart = (((effectiveStar / 5f) * 25f) * ratingConfidence).toInt().coerceIn(0, 25)

        // 20 pts: freshness (recent releases boosted for Latest rails)
        val ageDays = if (publishedEpochMs > 0L) {
            ((nowMs - publishedEpochMs).coerceAtLeast(0L) / 86_400_000L).toDouble()
        } else {
            180.0
        }
        val freshnessScore = when {
            ageDays <= 7 -> 20
            ageDays <= 30 -> 17
            ageDays <= 90 -> 14
            ageDays <= 365 -> 10
            else -> 6
        }

        // 15 pts: playback quality & authority
        val hdSignalScore = (if (isHdVerified) 10 else 5) + (if (isOfficialSource) 5 else 2)

        // 10 pts: content hygiene
        val hygieneScore = if (clipRejected) 0 else 10

        val total = (popularityScore + ratingPart + freshnessScore + hdSignalScore + hygieneScore)
            .coerceIn(0, 100)

        val badge = when {
            clipRejected -> "Clip Filtered"
            ageDays <= 14 && total >= 72 -> "New & Hot"
            total >= 84 -> "Top Rated"
            viewCount >= 1_000_000L -> "Most Watched"
            isOfficialSource -> "Official Studio"
            else -> "Verified"
        }

        return QualityScoreBreakdown(
            totalScore = total,
            popularityScore = popularityScore,
            ratingPart = ratingPart,
            freshnessScore = freshnessScore,
            hdSignalScore = hdSignalScore,
            hygieneScore = hygieneScore,
            badge = badge,
            isClipRejected = clipRejected
        )
    }

    fun rankChannel(channel: ChannelEntity): Int {
        val imdbPart = if (channel.imdbRating > 0f) (channel.imdbRating * 3.0).toInt() else 0
        val reviewBoost = (ln(channel.reviewCount.toDouble() + 1.0) * 3.5).toInt().coerceAtMost(25)
        val ratingBoost = (channel.ratingScore * 8.0f).toInt().coerceAtMost(40)
        val curatedBoost = if (channel.curatedRank in 1..200) 20 else 0
        val featuredBoost = if (channel.isFeatured) 15 else 0
        val hdBoost = if (channel.qualityLabel.contains("4K", true) || channel.qualityLabel.contains("1080", true)) 8 else 3
        return imdbPart + reviewBoost + ratingBoost + curatedBoost + featuredBoost + hdBoost
    }
}
