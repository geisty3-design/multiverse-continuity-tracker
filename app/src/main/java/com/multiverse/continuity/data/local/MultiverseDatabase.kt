package com.multiverse.continuity.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.multiverse.continuity.data.local.dao.MediaCatalogDao
import com.multiverse.continuity.data.local.dao.UserWatchStateDao
import com.multiverse.continuity.data.local.entity.MediaCatalogEntity
import com.multiverse.continuity.data.local.entity.UserWatchStateEntity

@Database(
    entities = [
        MediaCatalogEntity::class,
        UserWatchStateEntity::class
    ],
    version = 2,
    exportSchema = true
)
@TypeConverters(RoomConverters::class)
abstract class MultiverseDatabase : RoomDatabase() {

    abstract fun mediaCatalogDao(): MediaCatalogDao
    abstract fun userWatchStateDao(): UserWatchStateDao

    companion object {
        private const val DATABASE_NAME = "multiverse_continuity.db"

        /**
         * Non-destructive v1 -> v2 schema upgrade preserving 100% of existing
         * [UserWatchStateEntity] watch logs and `USER_PINNED` catalog entries.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE media_catalog ADD COLUMN sagaName TEXT NOT NULL DEFAULT 'Multiverse Saga'")
                db.execSQL("ALTER TABLE media_catalog ADD COLUMN runtimeMinutes INTEGER NOT NULL DEFAULT 120")
                db.execSQL("ALTER TABLE media_catalog ADD COLUMN totalEpisodes INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE media_catalog ADD COLUMN postCreditsCount INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE media_catalog ADD COLUMN postCreditsHint TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE media_catalog ADD COLUMN prerequisiteTmdbIds TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE media_catalog ADD COLUMN isExpandedLegacyLayer INTEGER NOT NULL DEFAULT 0")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_media_catalog_sagaName ON media_catalog(sagaName)")

                db.execSQL("ALTER TABLE user_watch_state ADD COLUMN watchedEpisodesCount INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_watch_state ADD COLUMN midCreditsWatched INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_watch_state ADD COLUMN postCreditsWatched INTEGER NOT NULL DEFAULT 0")
            }
        }

        @Volatile
        private var INSTANCE: MultiverseDatabase? = null

        fun getInstance(context: Context): MultiverseDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MultiverseDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = false)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
