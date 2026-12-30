package com.example.data.remote

import com.example.data.model.AdminMemberDoc
import com.example.data.model.ContentSourceType
import com.example.data.model.FirestoreFavoriteDoc
import com.example.data.model.FirestorePreferencesDoc
import com.example.data.model.FirestoreStreamDoc
import com.example.data.model.FirestoreUserRatingDoc
import com.example.data.model.FirestoreWatchHistoryDoc
import com.example.data.model.FirestoreWatchlistDoc
import com.example.data.model.MaturityRating
import com.example.data.model.ThemeMode
import com.example.data.model.UserRatingEntity
import com.example.data.model.WatchHistoryEntity
import com.example.data.model.WatchlistEntity
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await
import java.util.UUID

class FirestoreStreamRepository(
    private val db: FirebaseFirestore
) {
    companion object {
        const val BOOTSTRAPPED_ADMIN_EMAIL = "prakashsuvedi@gmail.com"
        private val VALID_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]{1,128}$")

        fun isBootstrappedAdmin(email: String?, emailVerified: Boolean): Boolean =
            emailVerified && email?.trim()?.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true) == true

        fun sanitizeId(raw: String, prefix: String): String {
            val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                .trim('_')
                .take(80)
            return if (cleaned.isNotEmpty() && VALID_ID_REGEX.matches(cleaned)) {
                cleaned
            } else {
                "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(12)}"
            }
        }
    }

    fun observePublishedStreams(): Flow<List<FirestoreStreamDoc>> = callbackFlow {
        val registration = db.collection("managed_streams")
            .whereEqualTo("published", true)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    val mapped = FirestoreErrorHandler.handleFirestoreError(
                        error = error,
                        operationType = OperationType.LIST,
                        path = "managed_streams?published=true"
                    )
                    close(mapped ?: error)
                    return@addSnapshotListener
                }
                val docs = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(
                        FirestoreStreamDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }.orEmpty()
                trySend(docs)
            }
        awaitClose { registration.remove() }
    }

    fun observeAdminManagedStreams(
        isBootstrappedAdmin: Boolean,
        uid: String
    ): Flow<List<FirestoreStreamDoc>> {
        if (uid.isBlank()) return flowOf(emptyList())
        return callbackFlow {
            val query = if (isBootstrappedAdmin) {
                db.collection("managed_streams")
            } else {
                db.collection("managed_streams").whereEqualTo("ownerId", uid)
            }
            val registration = query.addSnapshotListener { snapshot, error ->
                if (error != null) {
                    val mapped = FirestoreErrorHandler.handleFirestoreError(
                        error = error,
                        operationType = OperationType.LIST,
                        path = "managed_streams"
                    )
                    close(mapped ?: error)
                    return@addSnapshotListener
                }
                val docs = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(
                        FirestoreStreamDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }.orEmpty()
                trySend(docs)
            }
            awaitClose { registration.remove() }
        }
    }

    fun observePersonalStreams(uid: String): Flow<List<FirestoreStreamDoc>> {
        if (uid.isBlank()) return flowOf(emptyList())
        val path = "users/$uid/personal_streams"
        return callbackFlow {
            val registration = db.collection("users")
                .document(uid)
                .collection("personal_streams")
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        val mapped = FirestoreErrorHandler.handleFirestoreError(
                            error = error,
                            operationType = OperationType.LIST,
                            path = path
                        )
                        close(mapped ?: error)
                        return@addSnapshotListener
                    }
                    val docs = snapshot?.documents?.mapNotNull { doc ->
                        doc.toObject(
                            FirestoreStreamDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }.orEmpty()
                    trySend(docs)
                }
            awaitClose { registration.remove() }
        }
    }

    fun observeIsAdmin(
        uid: String,
        email: String?,
        emailVerified: Boolean
    ): Flow<Boolean> {
        if (isBootstrappedAdmin(email, emailVerified)) return flowOf(true)
        if (uid.isBlank()) return flowOf(false)
        val path = "admins/$uid"
        return callbackFlow {
            val registration = db.collection("admins")
                .document(uid)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        if (error.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                            trySend(false)
                            return@addSnapshotListener
                        }
                        FirestoreErrorHandler.handleFirestoreError(
                            error = error,
                            operationType = OperationType.GET,
                            path = path
                        )
                        trySend(false)
                        return@addSnapshotListener
                    }
                    trySend(snapshot?.exists() == true)
                }
            awaitClose { registration.remove() }
        }
    }

    fun observeFavorites(uid: String): Flow<List<FirestoreFavoriteDoc>> {
        if (uid.isBlank()) return flowOf(emptyList())
        val path = "users/$uid/favorites"
        return callbackFlow {
            val registration = db.collection("users")
                .document(uid)
                .collection("favorites")
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        val mapped = FirestoreErrorHandler.handleFirestoreError(
                            error = error,
                            operationType = OperationType.LIST,
                            path = path
                        )
                        close(mapped ?: error)
                        return@addSnapshotListener
                    }
                    val docs = snapshot?.documents?.mapNotNull { doc ->
                        doc.toObject(
                            FirestoreFavoriteDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }.orEmpty()
                    trySend(docs)
                }
            awaitClose { registration.remove() }
        }
    }

    fun observeCloudPreferences(uid: String): Flow<FirestorePreferencesDoc?> {
        if (uid.isBlank()) return flowOf(null)
        val path = "users/$uid/preferences/main"
        return callbackFlow {
            val registration = db.collection("users")
                .document(uid)
                .collection("preferences")
                .document("main")
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        val mapped = FirestoreErrorHandler.handleFirestoreError(
                            error = error,
                            operationType = OperationType.GET,
                            path = path
                        )
                        close(mapped ?: error)
                        return@addSnapshotListener
                    }
                    val doc = snapshot?.takeIf { it.exists() }?.toObject(
                        FirestorePreferencesDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    trySend(doc)
                }
            awaitClose { registration.remove() }
        }
    }

    suspend fun saveManagedStream(
        doc: FirestoreStreamDoc,
        uid: String,
        isUpdate: Boolean
    ): Result<String> {
        val resolvedId = sanitizeId(
            doc.id.ifBlank { "${doc.sourceType.lowercase()}_${doc.title}" },
            prefix = "adm"
        )
        val path = "managed_streams/$resolvedId"
        return try {
            val docRef = db.collection("managed_streams").document(resolvedId)
            if (isUpdate) {
                docRef.update(buildStreamUpdateMap(doc)).await()
            } else {
                docRef.set(doc.toCreateMap(uid)).await()
            }
            Result.success(resolvedId)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            FirestoreErrorHandler.handleFirestoreError(
                error = e,
                operationType = if (isUpdate) OperationType.UPDATE else OperationType.CREATE,
                path = path
            )
            Result.failure(e)
        }
    }

    suspend fun deleteManagedStream(streamId: String): Result<Unit> {
        val safeId = sanitizeId(streamId, prefix = "adm")
        val path = "managed_streams/$safeId"
        return try {
            db.collection("managed_streams").document(safeId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun savePersonalStream(
        doc: FirestoreStreamDoc,
        uid: String,
        isUpdate: Boolean
    ): Result<String> {
        val resolvedId = sanitizeId(
            doc.id.ifBlank { "${doc.sourceType.lowercase()}_${doc.title}" },
            prefix = "usr"
        )
        val path = "users/$uid/personal_streams/$resolvedId"
        return try {
            val docRef = db.collection("users")
                .document(uid)
                .collection("personal_streams")
                .document(resolvedId)
            if (isUpdate) {
                docRef.update(buildStreamUpdateMap(doc)).await()
            } else {
                docRef.set(doc.toCreateMap(uid)).await()
            }
            Result.success(resolvedId)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            FirestoreErrorHandler.handleFirestoreError(
                error = e,
                operationType = if (isUpdate) OperationType.UPDATE else OperationType.CREATE,
                path = path
            )
            Result.failure(e)
        }
    }

    suspend fun deletePersonalStream(uid: String, streamId: String): Result<Unit> {
        val safeId = sanitizeId(streamId, prefix = "usr")
        val path = "users/$uid/personal_streams/$safeId"
        return try {
            db.collection("users")
                .document(uid)
                .collection("personal_streams")
                .document(safeId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun setCloudFavorite(
        uid: String,
        streamId: String,
        sourceType: ContentSourceType,
        title: String,
        favorite: Boolean
    ): Result<Unit> {
        if (uid.isBlank()) return Result.failure(IllegalStateException("User not signed in"))
        val safeStreamId = sanitizeId(streamId, prefix = "fav")
        val path = "users/$uid/favorites/$safeStreamId"
        return try {
            val docRef = db.collection("users")
                .document(uid)
                .collection("favorites")
                .document(safeStreamId)
            if (!favorite) {
                docRef.delete().await()
            } else {
                val existing = docRef.get().await()
                if (existing.exists()) {
                    docRef.update(
                        mapOf(
                            "sourceType" to sourceType.name,
                            "title" to title.trim().ifBlank { "Stream" }.take(120),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    docRef.set(
                        mapOf(
                            "userId" to uid,
                            "streamId" to safeStreamId,
                            "sourceType" to sourceType.name,
                            "title" to title.trim().ifBlank { "Stream" }.take(120),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveCloudPreferences(
        uid: String,
        themeMode: ThemeMode,
        preferredAudioLanguage: String,
        maxAllowedRating: MaturityRating,
        parentalLockEnabled: Boolean,
        lowLatencyEnabled: Boolean,
        verifiedOnly: Boolean,
        preferredGenres: List<String> = emptyList(),
        hdOnlyVodFilter: Boolean = false
    ): Result<Unit> {
        if (uid.isBlank()) return Result.failure(IllegalStateException("User not signed in"))
        val path = "users/$uid/preferences/main"
        return try {
            val docRef = db.collection("users")
                .document(uid)
                .collection("preferences")
                .document("main")
            val existing = docRef.get().await()
            val safeLang = preferredAudioLanguage.trim().ifBlank { "auto" }.take(16)
                .let { if (it.length < 2) "auto" else it }
            val safeGenresCsv = preferredGenres.map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinctBy { it.lowercase() }
                .joinToString(",")
                .take(300)
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "themeMode" to themeMode.name,
                        "preferredAudioLanguage" to safeLang,
                        "maxAllowedRating" to maxAllowedRating.code,
                        "parentalLockEnabled" to parentalLockEnabled,
                        "lowLatencyEnabled" to lowLatencyEnabled,
                        "verifiedOnly" to verifiedOnly,
                        "preferredGenresCsv" to safeGenresCsv,
                        "hdOnlyVodFilter" to hdOnlyVodFilter,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "themeMode" to themeMode.name,
                        "preferredAudioLanguage" to safeLang,
                        "maxAllowedRating" to maxAllowedRating.code,
                        "parentalLockEnabled" to parentalLockEnabled,
                        "lowLatencyEnabled" to lowLatencyEnabled,
                        "verifiedOnly" to verifiedOnly,
                        "preferredGenresCsv" to safeGenresCsv,
                        "hdOnlyVodFilter" to hdOnlyVodFilter,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun grantAdminAccess(
        targetUid: String,
        targetEmail: String,
        displayName: String
    ): Result<Unit> {
        val cleanUid = targetUid.trim()
        if (!VALID_ID_REGEX.matches(cleanUid)) {
            return Result.failure(IllegalArgumentException("Enter a valid Firebase User UID (alphanumeric, -, _)."))
        }
        val cleanEmail = targetEmail.trim().take(160)
        if (cleanEmail.length < 3 || !cleanEmail.contains("@")) {
            return Result.failure(IllegalArgumentException("Enter a valid admin email address."))
        }
        val cleanName = displayName.trim().ifBlank { cleanEmail.substringBefore("@") }.take(80)
        val path = "admins/$cleanUid"
        return try {
            db.collection("admins").document(cleanUid).set(
                mapOf(
                    "userId" to cleanUid,
                    "email" to cleanEmail,
                    "displayName" to cleanName,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeWatchHistory(uid: String): Flow<List<FirestoreWatchHistoryDoc>> {
        if (uid.isBlank()) return flowOf(emptyList())
        val path = "users/$uid/watch_history"
        return callbackFlow {
            val registration = db.collection("users")
                .document(uid)
                .collection("watch_history")
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        val mapped = FirestoreErrorHandler.handleFirestoreError(
                            error = error,
                            operationType = OperationType.LIST,
                            path = path
                        )
                        close(mapped ?: error)
                        return@addSnapshotListener
                    }
                    val docs = snapshot?.documents?.mapNotNull { doc ->
                        doc.toObject(
                            FirestoreWatchHistoryDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }.orEmpty()
                    trySend(docs)
                }
            awaitClose { registration.remove() }
        }
    }

    suspend fun saveWatchProgress(uid: String, entry: WatchHistoryEntity): Result<Unit> {
        if (uid.isBlank()) return Result.failure(IllegalStateException("User not signed in"))
        val safeId = sanitizeId(entry.streamId, prefix = "wh")
        val path = "users/$uid/watch_history/$safeId"
        return try {
            val docRef = db.collection("users")
                .document(uid)
                .collection("watch_history")
                .document(safeId)
            val safeTitle = entry.title.trim().ifBlank { "Stream" }.take(120)
            val safeSourceType = ContentSourceType.fromName(entry.sourceType).name
            val safePosition = entry.positionMs.coerceIn(0L, 86_400_000L)
            val safeDuration = entry.durationMs.coerceIn(0L, 86_400_000L)
            val safeWatchedAt = entry.watchedAtMs.coerceAtLeast(0L)
            val existing = docRef.get().await()
            if (existing.exists()) {
                val updateMap = mutableMapOf<String, Any>(
                    "title" to safeTitle,
                    "sourceType" to safeSourceType,
                    "positionMs" to safePosition,
                    "durationMs" to safeDuration,
                    "completed" to entry.completed,
                    "watchedAtMs" to safeWatchedAt,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                updateMap["thumbnailUrl"] = entry.thumbnailUrl.trim().takeIf { it.isNotEmpty() }?.take(1000)
                    ?: FieldValue.delete()
                updateMap["category"] = entry.category.trim().takeIf { it.isNotEmpty() }?.take(40)
                    ?: FieldValue.delete()
                updateMap["durationLabel"] = entry.durationLabel.trim().takeIf { it.isNotEmpty() }?.take(40)
                    ?: FieldValue.delete()
                updateMap["seriesId"] = entry.seriesId.trim().takeIf { it.isNotEmpty() }?.take(100)
                    ?: FieldValue.delete()
                if (entry.seasonNumber > 0) updateMap["seasonNumber"] = entry.seasonNumber.coerceIn(0, 100)
                if (entry.episodeNumber > 0) updateMap["episodeNumber"] = entry.episodeNumber.coerceIn(0, 1000)
                docRef.update(updateMap).await()
            } else {
                val raw = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "streamId" to safeId,
                    "title" to safeTitle,
                    "sourceType" to safeSourceType,
                    "thumbnailUrl" to entry.thumbnailUrl.trim().takeIf { it.isNotEmpty() }?.take(1000),
                    "category" to entry.category.trim().takeIf { it.isNotEmpty() }?.take(40),
                    "durationLabel" to entry.durationLabel.trim().takeIf { it.isNotEmpty() }?.take(40),
                    "positionMs" to safePosition,
                    "durationMs" to safeDuration,
                    "completed" to entry.completed,
                    "seriesId" to entry.seriesId.trim().takeIf { it.isNotEmpty() }?.take(100),
                    "seasonNumber" to entry.seasonNumber.takeIf { it > 0 }?.coerceIn(0, 100),
                    "episodeNumber" to entry.episodeNumber.takeIf { it > 0 }?.coerceIn(0, 1000),
                    "watchedAtMs" to safeWatchedAt,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                @Suppress("UNCHECKED_CAST")
                docRef.set(raw.filterValues { it != null } as Map<String, Any>).await()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteWatchHistoryEntry(uid: String, streamId: String): Result<Unit> {
        if (uid.isBlank()) return Result.failure(IllegalStateException("User not signed in"))
        val safeId = sanitizeId(streamId, prefix = "wh")
        val path = "users/$uid/watch_history/$safeId"
        return try {
            db.collection("users").document(uid).collection("watch_history").document(safeId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun clearAllWatchHistory(uid: String): Result<Unit> {
        if (uid.isBlank()) return Result.failure(IllegalStateException("User not signed in"))
        val path = "users/$uid/watch_history"
        return try {
            val col = db.collection("users").document(uid).collection("watch_history")
            val snapshot = col.get().await()
            if (!snapshot.isEmpty) {
                snapshot.documents.chunked(400).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { doc -> batch.delete(doc.reference) }
                    batch.commit().await()
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeWatchlists(uid: String): Flow<List<FirestoreWatchlistDoc>> {
        if (uid.isBlank()) return flowOf(emptyList())
        val path = "users/$uid/watchlists"
        return callbackFlow {
            val registration = db.collection("users")
                .document(uid)
                .collection("watchlists")
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        val mapped = FirestoreErrorHandler.handleFirestoreError(
                            error = error,
                            operationType = OperationType.LIST,
                            path = path
                        )
                        close(mapped ?: error)
                        return@addSnapshotListener
                    }
                    val docs = snapshot?.documents?.mapNotNull { doc ->
                        doc.toObject(
                            FirestoreWatchlistDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }.orEmpty()
                    trySend(docs)
                }
            awaitClose { registration.remove() }
        }
    }

    suspend fun saveWatchlist(uid: String, watchlist: WatchlistEntity): Result<String> {
        if (uid.isBlank()) return Result.failure(IllegalStateException("User not signed in"))
        val safeId = sanitizeId(watchlist.id.ifBlank { "wl_${watchlist.name}" }, prefix = "wl")
        val path = "users/$uid/watchlists/$safeId"
        return try {
            val docRef = db.collection("users").document(uid).collection("watchlists").document(safeId)
            val safeName = watchlist.name.trim().ifBlank { "Watchlist" }.take(60)
            val safeDesc = watchlist.description.trim().takeIf { it.isNotEmpty() }?.take(200)
            val safeIds = watchlist.streamIds.distinct().take(200)
            val existing = docRef.get().await()
            if (existing.exists()) {
                val updateMap = mutableMapOf<String, Any>(
                    "name" to safeName,
                    "streamIds" to safeIds,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                updateMap["description"] = safeDesc ?: FieldValue.delete()
                docRef.update(updateMap).await()
            } else {
                val raw = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "name" to safeName,
                    "description" to safeDesc,
                    "streamIds" to safeIds,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                @Suppress("UNCHECKED_CAST")
                docRef.set(raw.filterValues { it != null } as Map<String, Any>).await()
            }
            Result.success(safeId)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteWatchlist(uid: String, watchlistId: String): Result<Unit> {
        if (uid.isBlank()) return Result.failure(IllegalStateException("User not signed in"))
        val safeId = sanitizeId(watchlistId, prefix = "wl")
        val path = "users/$uid/watchlists/$safeId"
        return try {
            db.collection("users").document(uid).collection("watchlists").document(safeId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeUserRatings(uid: String): Flow<List<FirestoreUserRatingDoc>> {
        if (uid.isBlank()) return flowOf(emptyList())
        val path = "users/$uid/ratings"
        return callbackFlow {
            val registration = db.collection("users")
                .document(uid)
                .collection("ratings")
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        val mapped = FirestoreErrorHandler.handleFirestoreError(
                            error = error,
                            operationType = OperationType.LIST,
                            path = path
                        )
                        close(mapped ?: error)
                        return@addSnapshotListener
                    }
                    val docs = snapshot?.documents?.mapNotNull { doc ->
                        doc.toObject(
                            FirestoreUserRatingDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }.orEmpty()
                    trySend(docs)
                }
            awaitClose { registration.remove() }
        }
    }

    suspend fun saveUserRating(uid: String, rating: UserRatingEntity): Result<Unit> {
        if (uid.isBlank()) return Result.failure(IllegalStateException("User not signed in"))
        val safeId = sanitizeId(rating.streamId, prefix = "rt")
        val path = "users/$uid/ratings/$safeId"
        return try {
            val docRef = db.collection("users").document(uid).collection("ratings").document(safeId)
            val safeScore = rating.rating.toDouble().coerceIn(1.0, 5.0)
            val safeNote = rating.reviewNote.trim().takeIf { it.isNotEmpty() }?.take(240)
            val existing = docRef.get().await()
            if (existing.exists()) {
                val updateMap = mutableMapOf<String, Any>(
                    "rating" to safeScore,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                updateMap["reviewNote"] = safeNote ?: FieldValue.delete()
                docRef.update(updateMap).await()
            } else {
                val raw = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "streamId" to safeId,
                    "rating" to safeScore,
                    "reviewNote" to safeNote,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                @Suppress("UNCHECKED_CAST")
                docRef.set(raw.filterValues { it != null } as Map<String, Any>).await()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteUserCloudData(uid: String): Result<Unit> {
        if (uid.isBlank()) return Result.success(Unit)
        return try {
            val userDoc = db.collection("users").document(uid)
            val subCollections = listOf(
                "favorites",
                "watch_history",
                "watchlists",
                "ratings",
                "personal_streams",
                "preferences"
            )
            subCollections.forEach { sub ->
                val snapshot = userDoc.collection(sub).get().await()
                if (!snapshot.isEmpty) {
                    snapshot.documents.chunked(400).forEach { chunk ->
                        val batch = db.batch()
                        chunk.forEach { doc -> batch.delete(doc.reference) }
                        batch.commit().await()
                    }
                }
            }
            userDoc.delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, "users/$uid")
            Result.failure(e)
        }
    }

    private fun buildStreamUpdateMap(doc: FirestoreStreamDoc): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "title" to doc.title.trim().take(120),
            "sourceType" to ContentSourceType.fromName(doc.sourceType).name,
            "streamUrl" to doc.streamUrl.trim().take(1000),
            "countryCode" to doc.countryCode.trim().uppercase().ifBlank { "GL" }.take(8),
            "countryName" to doc.countryName.trim().ifBlank { "Global" }.take(60),
            "flagEmoji" to doc.flagEmoji.trim().ifBlank { "🌐" }.take(16),
            "category" to doc.category.trim().ifBlank { "Entertainment" }.take(40),
            "language" to doc.language.trim().ifBlank { "English" }.take(40),
            "audioLanguages" to doc.audioLanguages.trim().ifBlank { "English" }.take(120),
            "maturityRating" to MaturityRating.fromCode(doc.maturityRating).code,
            "published" to doc.published,
            "featured" to doc.featured,
            "lockedByParent" to doc.lockedByParent,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        map["backupStreamUrl"] = doc.backupStreamUrl?.trim()?.takeIf { it.isNotEmpty() }?.take(1000)
            ?: FieldValue.delete()
        map["thumbnailUrl"] = doc.thumbnailUrl?.trim()?.takeIf { it.isNotEmpty() }?.take(1000)
            ?: FieldValue.delete()
        map["durationLabel"] = doc.durationLabel?.trim()?.takeIf { it.isNotEmpty() }?.take(40)
            ?: FieldValue.delete()
        map["creatorHandle"] = doc.creatorHandle?.trim()?.takeIf { it.isNotEmpty() }?.take(80)
            ?: FieldValue.delete()
        map["description"] = doc.description?.trim()?.takeIf { it.isNotEmpty() }?.take(500)
            ?: FieldValue.delete()
        map["qualityLabel"] = doc.qualityLabel?.trim()?.takeIf { it.isNotEmpty() }?.take(24)
            ?: FieldValue.delete()
        map["ratingScore"] = doc.ratingScore?.coerceIn(0.0, 5.0) ?: FieldValue.delete()
        map["reviewCount"] = doc.reviewCount?.coerceIn(0, 10_000_000) ?: FieldValue.delete()
        map["releaseYear"] = doc.releaseYear?.coerceIn(0, 2100) ?: FieldValue.delete()
        map["genresCsv"] = doc.genresCsv?.trim()?.takeIf { it.isNotEmpty() }?.take(240)
            ?: FieldValue.delete()
        map["hasCaptions"] = doc.hasCaptions ?: FieldValue.delete()
        map["probeSummary"] = doc.probeSummary?.trim()?.takeIf { it.isNotEmpty() }?.take(240)
            ?: FieldValue.delete()
        map["seriesId"] = doc.seriesId?.trim()?.takeIf { it.isNotEmpty() }?.take(100)
            ?: FieldValue.delete()
        map["seriesTitle"] = doc.seriesTitle?.trim()?.takeIf { it.isNotEmpty() }?.take(120)
            ?: FieldValue.delete()
        map["seasonNumber"] = doc.seasonNumber?.coerceIn(0, 100) ?: FieldValue.delete()
        map["episodeNumber"] = doc.episodeNumber?.coerceIn(0, 1000) ?: FieldValue.delete()
        map["xmltvChannelId"] = doc.xmltvChannelId?.trim()?.takeIf { it.isNotEmpty() }?.take(120)
            ?: FieldValue.delete()
        map["imdbRating"] = doc.imdbRating?.coerceIn(0.0, 10.0) ?: FieldValue.delete()
        map["rottenTomatoesScore"] = doc.rottenTomatoesScore?.coerceIn(0, 100) ?: FieldValue.delete()
        map["acclaimBadge"] = doc.acclaimBadge?.trim()?.takeIf { it.isNotEmpty() }?.take(80)
            ?: FieldValue.delete()
        map["curatedRank"] = doc.curatedRank?.coerceIn(1, 999) ?: FieldValue.delete()
        map["mediaAspectClass"] = doc.mediaAspectClass?.takeIf {
            it in setOf("POSTER_2_3", "WIDESCREEN_16_9", "SQUARE_1_1", "VERTICAL_9_16")
        } ?: FieldValue.delete()
        map["posterUrl"] = doc.posterUrl?.trim()?.takeIf { it.isNotEmpty() }?.take(1000)
            ?: FieldValue.delete()
        map["backdropUrl"] = doc.backdropUrl?.trim()?.takeIf { it.isNotEmpty() }?.take(1000)
            ?: FieldValue.delete()
        map["availabilityMode"] = doc.availabilityMode?.takeIf {
            it in setOf("PLAYABLE_FREE", "RADAR_EXTERNAL", "TRAILER_ONLY")
        } ?: FieldValue.delete()
        map["watchProvidersCsv"] = doc.watchProvidersCsv?.trim()?.takeIf { it.isNotEmpty() }?.take(240)
            ?: FieldValue.delete()
        map["criticPositivePct"] = doc.criticPositivePct?.coerceIn(0, 100) ?: FieldValue.delete()
        map["editorialSlot"] = doc.editorialSlot?.takeIf {
            it in setOf("NONE", "HERO", "RECENT_POSITIVE", "RELEASE_RADAR", "STUDY_FEATURED")
        } ?: FieldValue.delete()
        map["healthStatus"] = doc.healthStatus?.takeIf {
            it in setOf("PASS", "UNCHECKED", "QUARANTINED")
        } ?: FieldValue.delete()
        map["releaseDateIso"] = doc.releaseDateIso?.trim()?.takeIf { it.isNotEmpty() }?.take(24)
            ?: FieldValue.delete()
        return map
    }
}
