package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.UserRatingEntity
import com.example.data.model.WatchHistoryEntity
import com.example.data.model.WatchlistEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LibraryDao {
    // Watch History & Continue Watching
    @Query("SELECT * FROM watch_history ORDER BY watchedAtMs DESC")
    fun observeWatchHistory(): Flow<List<WatchHistoryEntity>>

    @Query("SELECT * FROM watch_history WHERE streamId = :streamId LIMIT 1")
    suspend fun getWatchHistory(streamId: String): WatchHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWatchHistory(entry: WatchHistoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWatchHistoryList(entries: List<WatchHistoryEntity>)

    @Query("DELETE FROM watch_history WHERE streamId = :streamId")
    suspend fun deleteWatchHistory(streamId: String)

    @Query("DELETE FROM watch_history")
    suspend fun clearAllWatchHistory()

    // Custom Watchlists
    @Query("SELECT * FROM watchlists ORDER BY updatedAtMs DESC")
    fun observeWatchlists(): Flow<List<WatchlistEntity>>

    @Query("SELECT * FROM watchlists WHERE id = :watchlistId LIMIT 1")
    suspend fun getWatchlistById(watchlistId: String): WatchlistEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWatchlist(watchlist: WatchlistEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWatchlists(watchlists: List<WatchlistEntity>)

    @Query("DELETE FROM watchlists WHERE id = :watchlistId")
    suspend fun deleteWatchlist(watchlistId: String)

    @Query("DELETE FROM watchlists")
    suspend fun clearAllWatchlists()

    // Viewer Ratings
    @Query("SELECT * FROM user_ratings ORDER BY updatedAtMs DESC")
    fun observeUserRatings(): Flow<List<UserRatingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUserRating(rating: UserRatingEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUserRatings(ratings: List<UserRatingEntity>)

    @Query("DELETE FROM user_ratings WHERE streamId = :streamId")
    suspend fun deleteUserRating(streamId: String)

    @Query("DELETE FROM user_ratings")
    suspend fun clearAllUserRatings()
}
