package com.example.monetization

import android.app.Activity
import android.util.Log
import com.google.android.play.core.review.ReviewManagerFactory

object PlayReviewHelper {
    private const val TAG = "PlayReviewHelper"
    const val MIN_COMPLETED_PLAYS_FOR_REVIEW = 3

    fun shouldTriggerReview(
        completedPlaybackCount: Int,
        hasRequestedInAppReview: Boolean
    ): Boolean = !hasRequestedInAppReview && completedPlaybackCount >= MIN_COMPLETED_PLAYS_FOR_REVIEW

    fun maybeRequestInAppReview(
        activity: Activity,
        completedPlaybackCount: Int,
        hasRequestedInAppReview: Boolean,
        onReviewLaunched: () -> Unit
    ) {
        if (!shouldTriggerReview(completedPlaybackCount, hasRequestedInAppReview)) return
        try {
            val manager = ReviewManagerFactory.create(activity)
            val request = manager.requestReviewFlow()
            request.addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val reviewInfo = task.result
                    manager.launchReviewFlow(activity, reviewInfo)
                        .addOnCompleteListener {
                            onReviewLaunched()
                        }
                } else {
                    Log.d(TAG, "In-App Review flow unavailable: ${task.exception?.message}")
                }
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Play In-App Review skipped safely: ${t.message}")
        }
    }
}
