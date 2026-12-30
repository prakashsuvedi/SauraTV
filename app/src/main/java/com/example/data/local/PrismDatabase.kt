package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.ChannelEntity
import com.example.data.model.EpgProgramEntity
import com.example.data.model.UserRatingEntity
import com.example.data.model.WatchHistoryEntity
import com.example.data.model.WatchlistEntity

@Database(
    entities = [
        ChannelEntity::class,
        EpgProgramEntity::class,
        WatchHistoryEntity::class,
        WatchlistEntity::class,
        UserRatingEntity::class
    ],
    version = 8,
    exportSchema = false
)
abstract class PrismDatabase : RoomDatabase() {
    abstract fun channelDao(): ChannelDao
    abstract fun epgDao(): EpgDao
    abstract fun libraryDao(): LibraryDao

    companion object {
        @Volatile
        private var INSTANCE: PrismDatabase? = null

        fun getInstance(context: Context): PrismDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PrismDatabase::class.java,
                    "prismtv_ott.db"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
