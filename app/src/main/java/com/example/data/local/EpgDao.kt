package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.EpgProgramEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface EpgDao {
    @Query("SELECT * FROM epg_programs ORDER BY startTimeMillis ASC")
    fun observeAllPrograms(): Flow<List<EpgProgramEntity>>

    @Query("SELECT * FROM epg_programs WHERE channelId = :channelId ORDER BY startTimeMillis ASC")
    suspend fun getProgramsForChannel(channelId: String): List<EpgProgramEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPrograms(programs: List<EpgProgramEntity>)

    @Query("DELETE FROM epg_programs WHERE endTimeMillis < :cutoffMillis")
    suspend fun deleteExpiredPrograms(cutoffMillis: Long)

    @Query("DELETE FROM epg_programs WHERE channelId IN (:channelIds)")
    suspend fun deleteProgramsForChannels(channelIds: List<String>)

    @Query("SELECT COUNT(*) FROM epg_programs WHERE endTimeMillis > :nowMillis")
    suspend fun countActivePrograms(nowMillis: Long): Int
}
