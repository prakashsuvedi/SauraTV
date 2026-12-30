package com.example.data.remote

import com.example.data.model.MediaReviewAggregateDoc
import com.example.data.model.MediaReviewEntryDoc
import com.example.data.model.ReviewVerdictTag
import com.example.data.model.StudyFocusPhase
import com.example.data.model.StudyGroupMemberDoc
import com.example.data.model.StudyGroupNoteDoc
import com.example.data.model.StudyGroupRoomDoc
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import java.util.UUID
import kotlin.math.roundToInt

/**
 * Shared Firestore repository powering SauraTV's Movie Reviews Hub, Consensus Aggregates,
 * Study Group Lounge (Pomodoro focus sync, member goal check-ins, timestamped notes),
 * and Daily Habit Streak telemetry synced across Android & Web.
 */
class FirestoreCommunityRepository(
    private val db: FirebaseFirestore
) {
    fun observeRecentCommunityReviews(): Flow<List<MediaReviewEntryDoc>> = callbackFlow {
        val reg = db.collectionGroup("reviews")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .limit(40)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    FirestoreErrorHandler.handleFirestoreError(
                        error = error,
                        operationType = OperationType.LIST,
                        path = "reviews(collectionGroup)"
                    )
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val docs = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(
                        MediaReviewEntryDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }.orEmpty()
                trySend(docs)
            }
        awaitClose { reg.remove() }
    }

    fun observeStreamReviews(streamId: String): Flow<List<MediaReviewEntryDoc>> = callbackFlow {
        val safeStreamId = FirestoreStreamRepository.sanitizeId(streamId, "rev")
        val path = "media_reviews/$safeStreamId/reviews"
        val reg = db.collection("media_reviews")
            .document(safeStreamId)
            .collection("reviews")
            .orderBy("helpfulCount", Query.Direction.DESCENDING)
            .limit(30)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, path)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val docs = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(
                        MediaReviewEntryDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }.orEmpty()
                trySend(docs)
            }
        awaitClose { reg.remove() }
    }

    fun observeReviewAggregates(): Flow<Map<String, MediaReviewAggregateDoc>> = callbackFlow {
        val reg = db.collection("media_reviews")
            .limit(80)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, "media_reviews")
                    trySend(emptyMap())
                    return@addSnapshotListener
                }
                val map = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(
                        MediaReviewAggregateDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )?.let { agg -> agg.streamId.ifBlank { doc.id } to agg }
                }?.toMap().orEmpty()
                trySend(map)
            }
        awaitClose { reg.remove() }
    }

    suspend fun submitCommunityReview(
        uid: String,
        authorName: String,
        streamId: String,
        streamTitle: String,
        posterUrl: String?,
        starRating: Double,
        headline: String,
        reviewText: String,
        containsSpoilers: Boolean,
        verdictTag: ReviewVerdictTag
    ): Result<Unit> {
        if (uid.isBlank()) return Result.failure(IllegalStateException("Sign in with Google to publish a review."))
        val safeStreamId = FirestoreStreamRepository.sanitizeId(streamId, "rev")
        val path = "media_reviews/$safeStreamId/reviews/$uid"
        return try {
            val safeRating = starRating.coerceIn(0.5, 5.0)
            val safeTitle = streamTitle.trim().ifBlank { "Feature Title" }.take(120)
            val safeAuthor = authorName.trim().ifBlank { "SauraTV Viewer" }.take(80)
            val safeHeadline = headline.trim().ifBlank { verdictTag.label }.take(120)
            val safeBody = reviewText.trim().take(1000)
            if (safeBody.isEmpty()) {
                return Result.failure(IllegalArgumentException("Please write a short review."))
            }
            val todayIso = LocalDate.now().toString()
            val reviewRef = db.collection("media_reviews")
                .document(safeStreamId)
                .collection("reviews")
                .document(uid)
            val existing = reviewRef.get().await()
            if (existing.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "authorName" to safeAuthor,
                    "streamTitle" to safeTitle,
                    "starRating" to safeRating,
                    "headline" to safeHeadline,
                    "reviewText" to safeBody,
                    "containsSpoilers" to containsSpoilers,
                    "verdictTag" to verdictTag.name,
                    "watchedDateIso" to todayIso,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                val cleanPoster = posterUrl?.trim()?.takeIf { it.isNotEmpty() }?.take(1000)
                if (cleanPoster != null) updates["posterUrl"] = cleanPoster
                reviewRef.update(updates).await()
            } else {
                val createMap = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "authorName" to safeAuthor,
                    "streamId" to safeStreamId,
                    "streamTitle" to safeTitle,
                    "posterUrl" to posterUrl?.trim()?.takeIf { it.isNotEmpty() }?.take(1000),
                    "starRating" to safeRating,
                    "headline" to safeHeadline,
                    "reviewText" to safeBody,
                    "containsSpoilers" to containsSpoilers,
                    "verdictTag" to verdictTag.name,
                    "watchedDateIso" to todayIso,
                    "helpfulCount" to 0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                @Suppress("UNCHECKED_CAST")
                reviewRef.set(createMap.filterValues { it != null } as Map<String, Any>).await()
            }

            // Recompute consensus aggregate cleanly
            val allSnap = db.collection("media_reviews").document(safeStreamId).collection("reviews").get().await()
            val entries = allSnap.documents.mapNotNull { it.toObject(MediaReviewEntryDoc::class.java) }
            val count = entries.size.coerceAtLeast(1)
            val avg = (entries.sumOf { it.starRating } / count.toDouble()).coerceIn(0.5, 5.0)
            val posCount = entries.count { it.starRating >= 3.5 || it.verdict.isPositive }
            val posPct = ((posCount.toDouble() / count.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)

            val aggRef = db.collection("media_reviews").document(safeStreamId)
            aggRef.set(
                mapOf(
                    "streamId" to safeStreamId,
                    "streamTitle" to safeTitle,
                    "avgRating" to ((avg * 10.0).roundToInt() / 10.0),
                    "totalReviews" to count,
                    "positivePct" to posPct,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleHelpfulVote(
        voterUid: String,
        streamId: String,
        reviewOwnerUid: String
    ): Result<Boolean> {
        if (voterUid.isBlank()) return Result.failure(IllegalStateException("Sign in to vote helpful."))
        val safeStreamId = FirestoreStreamRepository.sanitizeId(streamId, "rev")
        val reviewRef = db.collection("media_reviews")
            .document(safeStreamId)
            .collection("reviews")
            .document(reviewOwnerUid)
        val voteRef = reviewRef.collection("votes").document(voterUid)
        return try {
            val existingVote = voteRef.get().await()
            if (existingVote.exists()) {
                return Result.success(true)
            }
            voteRef.set(
                mapOf(
                    "voterUid" to voterUid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val curCount = (reviewRef.get().await().getLong("helpfulCount") ?: 0L).toInt()
            reviewRef.update(
                mapOf(
                    "helpfulCount" to (curCount + 1).coerceAtMost(1_000_000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(true)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, reviewRef.path)
            Result.failure(e)
        }
    }

    fun observePublicStudyGroups(): Flow<List<StudyGroupRoomDoc>> = callbackFlow {
        val reg = db.collection("study_groups")
            .whereEqualTo("visibility", "PUBLIC")
            .limit(40)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, "study_groups")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val rooms = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(
                        StudyGroupRoomDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }.orEmpty().sortedByDescending { it.memberCount }
                trySend(rooms)
            }
        awaitClose { reg.remove() }
    }

    fun observeStudyMembers(groupId: String): Flow<List<StudyGroupMemberDoc>> = callbackFlow {
        val safeGroupId = FirestoreStreamRepository.sanitizeId(groupId, "grp")
        val path = "study_groups/$safeGroupId/members"
        val reg = db.collection("study_groups")
            .document(safeGroupId)
            .collection("members")
            .limit(40)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, path)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val docs = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(
                        StudyGroupMemberDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }.orEmpty()
                trySend(docs)
            }
        awaitClose { reg.remove() }
    }

    fun observeStudyNotes(groupId: String): Flow<List<StudyGroupNoteDoc>> = callbackFlow {
        val safeGroupId = FirestoreStreamRepository.sanitizeId(groupId, "grp")
        val path = "study_groups/$safeGroupId/notes"
        val reg = db.collection("study_groups")
            .document(safeGroupId)
            .collection("notes")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(50)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, path)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val docs = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(
                        StudyGroupNoteDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }.orEmpty()
                trySend(docs)
            }
        awaitClose { reg.remove() }
    }

    suspend fun createStudyGroup(
        hostUid: String,
        hostName: String,
        title: String,
        subjectArea: String,
        description: String,
        visibility: String,
        activeStreamId: String?,
        activeStreamTitle: String?,
        focusDurationMin: Int,
        breakDurationMin: Int
    ): Result<String> {
        if (hostUid.isBlank()) return Result.failure(IllegalStateException("Sign in with Google to host a study room."))
        val safeTitle = title.trim().ifBlank { "Focus Sprint Room" }.take(100)
        val groupId = FirestoreStreamRepository.sanitizeId("grp_${safeTitle}_${System.currentTimeMillis() % 100000}", "grp")
        val path = "study_groups/$groupId"
        return try {
            val nowMs = System.currentTimeMillis()
            val focusMin = focusDurationMin.coerceIn(5, 120)
            val breakMin = breakDurationMin.coerceIn(1, 30)
            val cleanVis = if (visibility.equals("INVITE", true)) "INVITE" else "PUBLIC"
            val roomData = mutableMapOf<String, Any?>(
                "hostUid" to hostUid,
                "hostName" to hostName.trim().ifBlank { "SauraTV Host" }.take(80),
                "title" to safeTitle,
                "subjectArea" to subjectArea.trim().ifBlank { "General Focus" }.take(40),
                "description" to description.trim().takeIf { it.isNotEmpty() }?.take(300),
                "visibility" to cleanVis,
                "inviteCode" to if (cleanVis == "INVITE") UUID.randomUUID().toString().take(6).uppercase() else null,
                "activeStreamId" to activeStreamId?.trim()?.takeIf { it.isNotEmpty() }?.take(128),
                "activeStreamTitle" to activeStreamTitle?.trim()?.takeIf { it.isNotEmpty() }?.take(120),
                "playlistStreamIds" to listOfNotNull(activeStreamId?.takeIf { it.isNotBlank() }).take(25),
                "focusPhase" to StudyFocusPhase.FOCUS.name,
                "focusDurationMin" to focusMin,
                "breakDurationMin" to breakMin,
                "phaseStartedAtMs" to nowMs,
                "phaseEndsAtMs" to (nowMs + focusMin * 60_000L),
                "memberCount" to 1,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            @Suppress("UNCHECKED_CAST")
            db.collection("study_groups").document(groupId).set(roomData.filterValues { it != null } as Map<String, Any>).await()
            joinOrUpdateMemberGoal(groupId, hostUid, hostName, "Complete ${focusMin}m focus sprint", cleanVis, 1, false)
            Result.success(groupId)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinOrUpdateMemberGoal(
        groupId: String,
        uid: String,
        displayName: String,
        goalText: String,
        roomVisibility: String,
        streakDays: Int,
        goalCompleted: Boolean
    ): Result<Unit> {
        if (uid.isBlank()) return Result.failure(IllegalStateException("Sign in to join study group."))
        val safeGroupId = FirestoreStreamRepository.sanitizeId(groupId, "grp")
        val memberRef = db.collection("study_groups").document(safeGroupId).collection("members").document(uid)
        val cleanVis = if (roomVisibility.equals("INVITE", true)) "INVITE" else "PUBLIC"
        return try {
            val existing = memberRef.get().await()
            if (existing.exists()) {
                memberRef.update(
                    mapOf(
                        "displayName" to displayName.trim().ifBlank { "Learner" }.take(80),
                        "goalText" to goalText.trim().take(160),
                        "goalCompleted" to goalCompleted,
                        "streakDays" to streakDays.coerceIn(0, 36500),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                memberRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to displayName.trim().ifBlank { "Learner" }.take(80),
                        "goalText" to goalText.trim().take(160),
                        "goalCompleted" to goalCompleted,
                        "streakDays" to streakDays.coerceIn(0, 36500),
                        "studyMinutes" to 0,
                        "roomVisibility" to cleanVis,
                        "joinedAtMs" to System.currentTimeMillis(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                val roomSnap = db.collection("study_groups").document(safeGroupId).get().await()
                if (roomSnap.exists()) {
                    val cur = (roomSnap.getLong("memberCount") ?: 1L).toInt()
                    db.collection("study_groups").document(safeGroupId).update(
                        mapOf(
                            "memberCount" to (cur + 1).coerceIn(1, 5000),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, memberRef.path)
            Result.failure(e)
        }
    }

    suspend fun togglePomodoroPhase(
        groupId: String,
        nextPhase: StudyFocusPhase,
        durationMin: Int
    ): Result<Unit> {
        val safeGroupId = FirestoreStreamRepository.sanitizeId(groupId, "grp")
        val nowMs = System.currentTimeMillis()
        val endsMs = nowMs + durationMin.coerceIn(1, 120) * 60_000L
        return try {
            db.collection("study_groups").document(safeGroupId).update(
                mapOf(
                    "focusPhase" to nextPhase.name,
                    "phaseStartedAtMs" to nowMs,
                    "phaseEndsAtMs" to endsMs,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, "study_groups/$safeGroupId")
            Result.failure(e)
        }
    }

    suspend fun postStudyNote(
        groupId: String,
        uid: String,
        authorName: String,
        streamId: String?,
        timestampLabel: String,
        noteText: String,
        roomVisibility: String
    ): Result<Unit> {
        if (uid.isBlank()) return Result.failure(IllegalStateException("Sign in to post study notes."))
        val safeBody = noteText.trim().take(500)
        if (safeBody.isEmpty()) return Result.failure(IllegalArgumentException("Note text cannot be empty."))
        val safeGroupId = FirestoreStreamRepository.sanitizeId(groupId, "grp")
        val noteId = FirestoreStreamRepository.sanitizeId("n_${uid.take(8)}_${System.currentTimeMillis()}", "note")
        val cleanVis = if (roomVisibility.equals("INVITE", true)) "INVITE" else "PUBLIC"
        val noteRef = db.collection("study_groups").document(safeGroupId).collection("notes").document(noteId)
        return try {
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "authorName" to authorName.trim().ifBlank { "Learner" }.take(80),
                "streamId" to streamId?.trim()?.takeIf { it.isNotEmpty() }?.take(128),
                "timestampLabel" to timestampLabel.trim().ifBlank { "00:00" }.take(16),
                "noteText" to safeBody,
                "roomVisibility" to cleanVis,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            @Suppress("UNCHECKED_CAST")
            noteRef.set(payload.filterValues { it != null } as Map<String, Any>).await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.CREATE, noteRef.path)
            Result.failure(e)
        }
    }

    suspend fun syncDailyStreakToCloud(
        uid: String,
        streakDays: Int,
        longestStreakDays: Int,
        lastActiveDateIso: String,
        streakFreezeAvailable: Boolean,
        dailyActiveMinutes: Int
    ) {
        if (uid.isBlank()) return
        val prefRef = db.collection("users").document(uid).collection("preferences").document("main")
        runCatching {
            val snap = prefRef.get().await()
            if (snap.exists()) {
                prefRef.update(
                    mapOf(
                        "currentStreakDays" to streakDays.coerceIn(0, 36500),
                        "longestStreakDays" to longestStreakDays.coerceIn(0, 36500),
                        "lastActiveDateIso" to lastActiveDateIso.take(24),
                        "streakFreezeAvailable" to streakFreezeAvailable,
                        "dailyActiveMinutes" to dailyActiveMinutes.coerceIn(0, 1440),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }
    }
}
