package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

/**
 * Firestore document representing an admin-managed or user-curated stream across
 * Live TV, YouTube, VOD Cinema, or TikTok Vertical Shorts.
 * Notice: No `is`-prefixed Boolean fields so Firestore property names match `firestore.rules` 1:1.
 */
@Keep
@IgnoreExtraProperties
data class FirestoreStreamDoc(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val title: String = "",
    val sourceType: String = ContentSourceType.LIVE_TV.name,
    val streamUrl: String = "",
    val backupStreamUrl: String? = null,
    val thumbnailUrl: String? = null,
    val countryCode: String = "GL",
    val countryName: String = "Global",
    val flagEmoji: String = "🌐",
    val category: String = "Entertainment",
    val language: String = "English",
    val audioLanguages: String = "English",
    val maturityRating: String = MaturityRating.PG.code,
    val durationLabel: String? = null,
    val creatorHandle: String? = null,
    val description: String? = null,
    val qualityLabel: String? = null,
    val ratingScore: Double? = null,
    val reviewCount: Int? = null,
    val releaseYear: Int? = null,
    val genresCsv: String? = null,
    val hasCaptions: Boolean? = null,
    val probeSummary: String? = null,
    val seriesId: String? = null,
    val seriesTitle: String? = null,
    val seasonNumber: Int? = null,
    val episodeNumber: Int? = null,
    val xmltvChannelId: String? = null,
    val imdbRating: Double? = null,
    val rottenTomatoesScore: Int? = null,
    val acclaimBadge: String? = null,
    val curatedRank: Int? = null,
    val mediaAspectClass: String? = null,
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val availabilityMode: String? = null,
    val watchProvidersCsv: String? = null,
    val criticPositivePct: Int? = null,
    val editorialSlot: String? = null,
    val healthStatus: String? = null,
    val releaseDateIso: String? = null,
    val published: Boolean = true,
    val featured: Boolean = false,
    val lockedByParent: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toChannelEntity(
        isFavorite: Boolean = false,
        isPersonal: Boolean = false
    ): ChannelEntity {
        val resolvedType = ContentSourceType.fromName(sourceType)
        val effectiveLogo = posterUrl?.takeIf { it.isNotBlank() }
            ?: thumbnailUrl?.takeIf { it.isNotBlank() }
            ?: backdropUrl.orEmpty()
        return ChannelEntity(
            id = id,
            name = title.ifBlank { "Untitled Stream" },
            countryCode = countryCode.ifBlank { "GL" },
            countryName = countryName.ifBlank { "Global" },
            flagEmoji = flagEmoji.ifBlank { "🌐" },
            category = category.ifBlank { "Entertainment" },
            streamUrl = streamUrl,
            backupStreamUrl = backupStreamUrl?.takeIf { it.isNotBlank() },
            lyngsatPageUrl = "https://www.lyngsat.com/stream/",
            logoUrl = effectiveLogo,
            language = language.ifBlank { "English" },
            audioLanguages = audioLanguages.ifBlank { language.ifBlank { "English" } },
            maturityRating = MaturityRating.fromCode(maturityRating).code,
            isFavorite = isFavorite,
            isLockedByParent = lockedByParent,
            isFeatured = featured,
            verificationStatus = if (healthStatus == "QUARANTINED") {
                VerificationStatus.UNREACHABLE.name
            } else {
                VerificationStatus.VERIFIED.name
            },
            latencyMs = 0L,
            lastVerifiedAt = updatedAt?.toDate()?.time ?: 0L,
            sourceOrigin = if (isPersonal) "PERSONAL_STUDIO" else "ADMIN_CLOUD",
            sourceType = resolvedType.name,
            durationLabel = durationLabel?.takeIf { it.isNotBlank() } ?: resolvedType.shortLabel,
            creatorHandle = creatorHandle.orEmpty(),
            description = description.orEmpty(),
            isPublished = published && healthStatus != "QUARANTINED",
            ownerId = ownerId,
            isCloudManaged = true,
            qualityLabel = qualityLabel?.takeIf { it.isNotBlank() } ?: "HD",
            ratingScore = ratingScore?.toFloat()?.coerceIn(0f, 5f) ?: 4.5f,
            reviewCount = reviewCount?.coerceAtLeast(0) ?: 0,
            releaseYear = releaseYear?.coerceIn(0, 2100) ?: 0,
            genresCsv = genresCsv.orEmpty(),
            hasCaptions = hasCaptions ?: false,
            probeSummary = probeSummary.orEmpty(),
            seriesId = seriesId.orEmpty(),
            seriesTitle = seriesTitle.orEmpty(),
            seasonNumber = seasonNumber?.coerceIn(0, 100) ?: 0,
            episodeNumber = episodeNumber?.coerceIn(0, 1000) ?: 0,
            xmltvChannelId = xmltvChannelId.orEmpty(),
            imdbRating = imdbRating?.toFloat()?.coerceIn(0f, 10f) ?: 0f,
            rottenTomatoesScore = rottenTomatoesScore?.coerceIn(0, 100) ?: 0,
            acclaimBadge = acclaimBadge.orEmpty(),
            curatedRank = curatedRank?.coerceIn(1, 999) ?: 999,
            criticPositivePct = criticPositivePct?.coerceIn(0, 100) ?: (rottenTomatoesScore ?: 0),
            availabilityMode = availabilityMode ?: "PLAYABLE_FREE",
            watchProvidersCsv = watchProvidersCsv.orEmpty(),
            editorialSlot = editorialSlot ?: "NONE",
            healthStatus = healthStatus ?: "PASS",
            releaseDateIso = releaseDateIso.orEmpty()
        )
    }

    fun toCreateMap(uid: String): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "ownerId" to uid,
            "title" to title.trim().take(120),
            "sourceType" to ContentSourceType.fromName(sourceType).name,
            "streamUrl" to streamUrl.trim().take(1000),
            "backupStreamUrl" to backupStreamUrl?.trim()?.takeIf { it.isNotEmpty() }?.take(1000),
            "thumbnailUrl" to thumbnailUrl?.trim()?.takeIf { it.isNotEmpty() }?.take(1000),
            "countryCode" to countryCode.trim().uppercase().ifBlank { "GL" }.take(8),
            "countryName" to countryName.trim().ifBlank { "Global" }.take(60),
            "flagEmoji" to flagEmoji.trim().ifBlank { "🌐" }.take(16),
            "category" to category.trim().ifBlank { "Entertainment" }.take(40),
            "language" to language.trim().ifBlank { "English" }.take(40),
            "audioLanguages" to audioLanguages.trim().ifBlank { "English" }.take(120),
            "maturityRating" to MaturityRating.fromCode(maturityRating).code,
            "durationLabel" to durationLabel?.trim()?.takeIf { it.isNotEmpty() }?.take(40),
            "creatorHandle" to creatorHandle?.trim()?.takeIf { it.isNotEmpty() }?.take(80),
            "description" to description?.trim()?.takeIf { it.isNotEmpty() }?.take(500),
            "qualityLabel" to qualityLabel?.trim()?.takeIf { it.isNotEmpty() }?.take(24),
            "ratingScore" to ratingScore?.coerceIn(0.0, 5.0),
            "reviewCount" to reviewCount?.coerceIn(0, 10_000_000),
            "releaseYear" to releaseYear?.coerceIn(0, 2100),
            "genresCsv" to genresCsv?.trim()?.takeIf { it.isNotEmpty() }?.take(240),
            "hasCaptions" to hasCaptions,
            "probeSummary" to probeSummary?.trim()?.takeIf { it.isNotEmpty() }?.take(240),
            "seriesId" to seriesId?.trim()?.takeIf { it.isNotEmpty() }?.take(100),
            "seriesTitle" to seriesTitle?.trim()?.takeIf { it.isNotEmpty() }?.take(120),
            "seasonNumber" to seasonNumber?.coerceIn(0, 100),
            "episodeNumber" to episodeNumber?.coerceIn(0, 1000),
            "xmltvChannelId" to xmltvChannelId?.trim()?.takeIf { it.isNotEmpty() }?.take(120),
            "imdbRating" to imdbRating?.coerceIn(0.0, 10.0),
            "rottenTomatoesScore" to rottenTomatoesScore?.coerceIn(0, 100),
            "acclaimBadge" to acclaimBadge?.trim()?.takeIf { it.isNotEmpty() }?.take(80),
            "curatedRank" to curatedRank?.coerceIn(1, 999),
            "mediaAspectClass" to mediaAspectClass?.takeIf {
                it in setOf("POSTER_2_3", "WIDESCREEN_16_9", "SQUARE_1_1", "VERTICAL_9_16")
            },
            "posterUrl" to posterUrl?.trim()?.takeIf { it.isNotEmpty() }?.take(1000),
            "backdropUrl" to backdropUrl?.trim()?.takeIf { it.isNotEmpty() }?.take(1000),
            "availabilityMode" to availabilityMode?.takeIf {
                it in setOf("PLAYABLE_FREE", "RADAR_EXTERNAL", "TRAILER_ONLY")
            },
            "watchProvidersCsv" to watchProvidersCsv?.trim()?.takeIf { it.isNotEmpty() }?.take(240),
            "criticPositivePct" to criticPositivePct?.coerceIn(0, 100),
            "editorialSlot" to editorialSlot?.takeIf {
                it in setOf("NONE", "HERO", "RECENT_POSITIVE", "RELEASE_RADAR", "STUDY_FEATURED")
            },
            "healthStatus" to healthStatus?.takeIf {
                it in setOf("PASS", "UNCHECKED", "QUARANTINED")
            },
            "releaseDateIso" to releaseDateIso?.trim()?.takeIf { it.isNotEmpty() }?.take(24),
            "published" to published,
            "featured" to featured,
            "lockedByParent" to lockedByParent,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreFavoriteDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val streamId: String = "",
    val sourceType: String = ContentSourceType.LIVE_TV.name,
    val title: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestorePreferencesDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val themeMode: String = ThemeMode.DARK.name,
    val preferredAudioLanguage: String = "auto",
    val maxAllowedRating: String = MaturityRating.PG_13.code,
    val parentalLockEnabled: Boolean = false,
    val lowLatencyEnabled: Boolean = true,
    val verifiedOnly: Boolean = false,
    val preferredGenresCsv: String? = null,
    val hdOnlyVodFilter: Boolean? = null,
    val currentStreakDays: Int? = null,
    val longestStreakDays: Int? = null,
    val lastActiveDateIso: String? = null,
    val streakFreezeAvailable: Boolean? = null,
    val dailyActiveMinutes: Int? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreWatchHistoryDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val streamId: String = "",
    val title: String = "",
    val sourceType: String = ContentSourceType.VOD.name,
    val thumbnailUrl: String? = null,
    val category: String? = null,
    val durationLabel: String? = null,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val completed: Boolean = false,
    val seriesId: String? = null,
    val seasonNumber: Int? = null,
    val episodeNumber: Int? = null,
    val watchedAtMs: Long = 0L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toEntity(): WatchHistoryEntity = WatchHistoryEntity(
        streamId = streamId.ifBlank { id },
        title = title,
        sourceType = sourceType,
        thumbnailUrl = thumbnailUrl.orEmpty(),
        category = category.orEmpty(),
        durationLabel = durationLabel.orEmpty(),
        positionMs = positionMs.coerceAtLeast(0L),
        durationMs = durationMs.coerceAtLeast(0L),
        completed = completed,
        seriesId = seriesId.orEmpty(),
        seasonNumber = seasonNumber ?: 0,
        episodeNumber = episodeNumber ?: 0,
        watchedAtMs = watchedAtMs
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreWatchlistDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val description: String? = null,
    val streamIds: List<String> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toEntity(): WatchlistEntity = WatchlistEntity(
        id = id,
        name = name,
        description = description.orEmpty(),
        streamIdsCsv = streamIds.joinToString(","),
        updatedAtMs = updatedAt?.toDate()?.time ?: 0L
    )
}

@Keep
@IgnoreExtraProperties
data class FirestoreUserRatingDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val streamId: String = "",
    val rating: Double = 5.0,
    val reviewNote: String? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toEntity(): UserRatingEntity = UserRatingEntity(
        streamId = streamId.ifBlank { id },
        rating = rating.toFloat().coerceIn(1f, 5f),
        reviewNote = reviewNote.orEmpty(),
        updatedAtMs = updatedAt?.toDate()?.time ?: 0L
    )
}

@Keep
@IgnoreExtraProperties
data class AdminMemberDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreStreamReportDoc(
    @DocumentId val id: String = "",
    val streamId: String = "",
    val streamTitle: String = "",
    val streamUrl: String = "",
    val reason: String = "buffering_or_offline",
    val reporterId: String = "",
    val resolved: Boolean = false,
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreTakeoverBannerDoc(
    @DocumentId val id: String = "",
    val active: Boolean = false,
    val badge: String = "FEATURED",
    val title: String = "",
    val subtitle: String = "",
    val targetSection: String = "FOR_YOU",
    val targetQuery: String = "",
    val linkedStreamId: String = "",
    val updatedAt: Timestamp? = null
)

