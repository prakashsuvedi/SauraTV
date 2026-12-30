package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

enum class MediaAvailabilityMode(val badge: String) {
    PLAYABLE_FREE("Play Free Now"),
    RADAR_EXTERNAL("Release Radar"),
    TRAILER_ONLY("Trailer & Guide");

    companion object {
        fun fromName(value: String?): MediaAvailabilityMode =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: PLAYABLE_FREE
    }
}

enum class EditorialSlot(val label: String) {
    NONE("Standard"),
    HERO("Hero Spotlight"),
    RECENT_POSITIVE("Recent Positive"),
    RELEASE_RADAR("Release Radar"),
    STUDY_FEATURED("Study Featured");

    companion object {
        fun fromName(value: String?): EditorialSlot =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: NONE
    }
}

enum class StreamHealthStatus(val label: String) {
    PASS("PASS"),
    UNCHECKED("UNCHECKED"),
    QUARANTINED("QUARANTINED");

    companion object {
        fun fromName(value: String?): StreamHealthStatus =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: PASS
    }
}

enum class ReviewVerdictTag(val label: String, val isPositive: Boolean) {
    MUST_WATCH("Must Watch", true),
    HIDDEN_GEM("Hidden Gem", true),
    SOLID_WATCH("Solid Watch", true),
    MIXED("Mixed", false),
    SKIP("Skip", false);

    companion object {
        fun fromName(value: String?): ReviewVerdictTag =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: MUST_WATCH
    }
}

enum class StudyFocusPhase(val label: String) {
    FOCUS("Focus Sprint"),
    BREAK("Short Break"),
    PAUSED("Paused");

    companion object {
        fun fromName(value: String?): StudyFocusPhase =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: FOCUS
    }
}

data class ReleaseRadarItem(
    val id: String,
    val title: String,
    val mediaKind: String, // "MOVIE" or "SERIES"
    val platformTag: String, // "Netflix", "Prime Video", "Apple TV+", "Theatrical", "YouTube Free", "SauraTV Vault"
    val releaseDateIso: String,
    val countdownLabel: String,
    val genresCsv: String,
    val language: String,
    val positiveConsensusPct: Int,
    val ratingLabel: String,
    val synopsis: String,
    val posterUrl: String,
    val trailerSearchUrl: String,
    val watchProviderUrl: String,
    val playableStreamId: String? = null,
    val isPlayableInApp: Boolean = false
)

data class DailyHabitStats(
    val currentStreakDays: Int = 1,
    val longestStreakDays: Int = 1,
    val lastActiveDateIso: String = "",
    val streakFreezeAvailable: Boolean = true,
    val dailyActiveMinutes: Int = 0,
    val dailyGoalMinutes: Int = 15
) {
    val goalProgressFraction: Float
        get() = (dailyActiveMinutes.toFloat() / dailyGoalMinutes.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
}

@Keep
@IgnoreExtraProperties
data class MediaReviewAggregateDoc(
    @DocumentId val id: String = "",
    val streamId: String = "",
    val streamTitle: String = "",
    val avgRating: Double = 4.5,
    val totalReviews: Int = 0,
    val positivePct: Int = 90,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MediaReviewEntryDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "SauraTV Viewer",
    val streamId: String = "",
    val streamTitle: String = "",
    val posterUrl: String? = null,
    val starRating: Double = 4.5,
    val headline: String = "",
    val reviewText: String = "",
    val containsSpoilers: Boolean = false,
    val verdictTag: String = ReviewVerdictTag.MUST_WATCH.name,
    val watchedDateIso: String = "",
    val helpfulCount: Int = 0,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val verdict: ReviewVerdictTag
        get() = ReviewVerdictTag.fromName(verdictTag)
}

@Keep
@IgnoreExtraProperties
data class StudyGroupRoomDoc(
    @DocumentId val id: String = "",
    val hostUid: String = "",
    val hostName: String = "SauraTV Host",
    val title: String = "",
    val subjectArea: String = "General Focus",
    val description: String? = null,
    val visibility: String = "PUBLIC",
    val inviteCode: String? = null,
    val activeStreamId: String? = null,
    val activeStreamTitle: String? = null,
    val playlistStreamIds: List<String> = emptyList(),
    val focusPhase: String = StudyFocusPhase.FOCUS.name,
    val focusDurationMin: Int = 25,
    val breakDurationMin: Int = 5,
    val phaseStartedAtMs: Long = 0L,
    val phaseEndsAtMs: Long = 0L,
    val memberCount: Int = 1,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val phase: StudyFocusPhase
        get() = StudyFocusPhase.fromName(focusPhase)
}

@Keep
@IgnoreExtraProperties
data class StudyGroupMemberDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Learner",
    val goalText: String = "",
    val goalCompleted: Boolean = false,
    val streakDays: Int = 1,
    val studyMinutes: Int = 0,
    val roomVisibility: String = "PUBLIC",
    val joinedAtMs: Long = 0L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudyGroupNoteDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "Learner",
    val streamId: String? = null,
    val timestampLabel: String = "00:00",
    val noteText: String = "",
    val roomVisibility: String = "PUBLIC",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)
