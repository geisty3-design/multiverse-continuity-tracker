package com.multiverse.continuity.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.multiverse.continuity.data.local.dao.MediaCatalogDao
import com.multiverse.continuity.data.local.dao.UserWatchStateDao
import com.multiverse.continuity.data.local.entity.MediaCatalogEntity
import com.multiverse.continuity.data.local.entity.UserWatchStateEntity

@Database(
    entities = [
        MediaCatalogEntity::class,
        UserWatchStateEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(RoomConverters::class)
abstract class MultiverseDatabase : RoomDatabase() {

    abstract fun mediaCatalogDao(): MediaCatalogDao
    abstract fun userWatchStateDao(): UserWatchStateDao

    companion object {
        private const val DATABASE_NAME = "multiverse_continuity.db"

        @Volatile
        private var INSTANCE: MultiverseDatabase? = null

        fun getInstance(context: Context): MultiverseDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MultiverseDatabase::class.java,
                    DATABASE_NAME
                )
                    .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = false)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
