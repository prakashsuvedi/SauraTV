package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.data.model.ChannelEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ChannelDao {
    @Query("SELECT COUNT(*) FROM channels")
    fun observeChannelTableSignal(): Flow<Int>

    @Query("SELECT * FROM channels ORDER BY id ASC LIMIT :limit")
    suspend fun getFirstChannelsPage(limit: Int): List<ChannelEntity>

    @Query("SELECT * FROM channels WHERE id > :afterId ORDER BY id ASC LIMIT :limit")
    suspend fun getChannelsAfterId(afterId: String, limit: Int): List<ChannelEntity>

    /**
     * Reads the full channel catalog in small keyset-paginated batches (< 1 MB per CursorWindow)
     * inside a single consistent SQLite snapshot transaction so Android's 2 MB CursorWindow
     * never overflows or encounters heterogeneous-row re-windowing crashes.
     */
    @Transaction
    suspend fun getAllChannelsPaged(pageSize: Int = DEFAULT_PAGE_SIZE): List<ChannelEntity> {
        val total = countChannels()
        if (total <= 0) return emptyList()
        val result = ArrayList<ChannelEntity>(total)
        var lastId: String? = null
        while (true) {
            val page = if (lastId == null) {
                getFirstChannelsPage(pageSize)
            } else {
                getChannelsAfterId(lastId, pageSize)
            }
            if (page.isEmpty()) break
            result.addAll(page)
            if (page.size < pageSize) break
            val nextLastId = page.last().id
            if (nextLastId == lastId) break
            lastId = nextLastId
        }
        return result.sortedWith(
            compareByDescending<ChannelEntity> { it.isFeatured }
                .thenByDescending { it.isFavorite }
                .thenBy { it.name }
        )
    }

    @Query("SELECT * FROM channels WHERE id = :channelId LIMIT 1")
    suspend fun getChannelById(channelId: String): ChannelEntity?

    @Query("SELECT * FROM channels WHERE isFavorite = 1 ORDER BY name ASC LIMIT 500")
    fun observeFavorites(): Flow<List<ChannelEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMissingChannels(channels: List<ChannelEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChannels(channels: List<ChannelEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChannel(channel: ChannelEntity)

    @Transaction
    suspend fun upsertChannelsInBatches(channels: List<ChannelEntity>, batchSize: Int = 500) {
        if (channels.isEmpty()) return
        channels.chunked(batchSize).forEach { batch ->
            upsertChannels(batch)
        }
    }

    @Transaction
    suspend fun applySeedSyncBatch(
        deleteIds: List<String>,
        backupUpdates: List<ChannelEntity>,
        toUpsert: List<ChannelEntity>
    ) {
        deleteIds.forEach { deleteChannelById(it) }
        if (backupUpdates.isNotEmpty()) {
            backupUpdates.chunked(500).forEach { upsertChannels(it) }
        }
        if (toUpsert.isNotEmpty()) {
            toUpsert.chunked(500).forEach { upsertChannels(it) }
        }
    }

    @Query("DELETE FROM channels WHERE id = :channelId")
    suspend fun deleteChannelById(channelId: String)

    @Query("UPDATE channels SET isFavorite = :isFavorite WHERE id = :channelId")
    suspend fun setFavorite(channelId: String, isFavorite: Boolean)

    @Query("UPDATE channels SET isFavorite = 0")
    suspend fun clearAllFavorites()

    @Query("UPDATE channels SET isLockedByParent = :isLocked WHERE id = :channelId")
    suspend fun setLockedByParent(channelId: String, isLocked: Boolean)

    @Query("UPDATE channels SET isPublished = :published WHERE id = :channelId")
    suspend fun setPublished(channelId: String, published: Boolean)

    @Query("UPDATE channels SET isFeatured = :featured WHERE id = :channelId")
    suspend fun setFeatured(channelId: String, featured: Boolean)

    @Query(
        "UPDATE channels SET verificationStatus = :status, latencyMs = :latencyMs, lastVerifiedAt = :verifiedAt WHERE id = :channelId"
    )
    suspend fun updateVerification(
        channelId: String,
        status: String,
        latencyMs: Long,
        verifiedAt: Long
    )

    @Query(
        "UPDATE channels SET verificationStatus = :status, latencyMs = :latencyMs, lastVerifiedAt = :verifiedAt, qualityLabel = :qualityLabel, hasCaptions = :hasCaptions, probeSummary = :probeSummary WHERE id = :channelId"
    )
    suspend fun updateVerificationAndProbe(
        channelId: String,
        status: String,
        latencyMs: Long,
        verifiedAt: Long,
        qualityLabel: String,
        hasCaptions: Boolean,
        probeSummary: String
    )

    @Query("UPDATE channels SET streamUrl = :streamUrl WHERE id = :channelId")
    suspend fun updateStreamUrl(channelId: String, streamUrl: String)

    @Query("SELECT COUNT(*) FROM channels")
    suspend fun countChannels(): Int

    @Query("SELECT COUNT(*) FROM channels WHERE isPublished = 1 AND sourceType = :sourceType")
    fun observeCountBySourceType(sourceType: String): Flow<Int>

    @Query(
        """
        SELECT * FROM channels
        WHERE isPublished = 1
          AND (:sourceType IS NULL OR sourceType = :sourceType)
          AND (:categoryFilter IS NULL OR category LIKE '%' || :categoryFilter || '%' OR genresCsv LIKE '%' || :categoryFilter || '%')
        ORDER BY isFeatured DESC, ratingScore DESC, name ASC
        LIMIT :limit OFFSET :offset
        """
    )
    suspend fun queryCatalogPage(
        sourceType: String?,
        categoryFilter: String?,
        limit: Int,
        offset: Int
    ): List<ChannelEntity>

    companion object {
        const val DEFAULT_PAGE_SIZE = 250
    }
}
