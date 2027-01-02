package com.multiverse.continuity.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.multiverse.continuity.data.local.dao.CustomWatchlistDao
import com.multiverse.continuity.data.local.dao.EpisodeDetailDao
import com.multiverse.continuity.data.local.dao.MediaCatalogDao
import com.multiverse.continuity.data.local.dao.MultiverseSearchFtsDao
import com.multiverse.continuity.data.local.dao.UserWatchStateDao
import com.multiverse.continuity.data.local.dao.VaultAndLoreDao
import com.multiverse.continuity.data.local.entity.CustomWatchlistEntity
import com.multiverse.continuity.data.local.entity.EpisodeDetailEntity
import com.multiverse.continuity.data.local.entity.MediaCatalogEntity
import com.multiverse.continuity.data.local.entity.MultiverseSearchFtsEntity
import com.multiverse.continuity.data.local.entity.SavedWatcherThreadEntity
import com.multiverse.continuity.data.local.entity.SyncChangelogEntity
import com.multiverse.continuity.data.local.entity.UserWatchStateEntity
import com.multiverse.continuity.data.local.entity.ViewerProfileEntity

@Database(
    entities = [
        MediaCatalogEntity::class,
        UserWatchStateEntity::class,
        CustomWatchlistEntity::class,
        EpisodeDetailEntity::class,
        ViewerProfileEntity::class,
        SavedWatcherThreadEntity::class,
        SyncChangelogEntity::class,
        MultiverseSearchFtsEntity::class
    ],
    version = 9,
    exportSchema = true
)
@TypeConverters(RoomConverters::class)
abstract class MultiverseDatabase : RoomDatabase() {

    abstract fun mediaCatalogDao(): MediaCatalogDao
    abstract fun userWatchStateDao(): UserWatchStateDao
    abstract fun customWatchlistDao(): CustomWatchlistDao
    abstract fun episodeDetailDao(): EpisodeDetailDao
    abstract fun vaultAndLoreDao(): VaultAndLoreDao
    abstract fun searchFtsDao(): MultiverseSearchFtsDao

    companion object {
        private const val DATABASE_NAME = "multiverse_continuity.db"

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

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `custom_watchlists` (
                        `listId` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `tmdbIds` TEXT NOT NULL,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`listId`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE media_catalog ADD COLUMN episodeRangeLabel TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE media_catalog ADD COLUMN crossoverHandoffNote TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_watch_state ADD COLUMN checkedEpisodeNumbers TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE user_watch_state ADD COLUMN rewatchCount INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_watch_state ADD COLUMN rewatchHistoryDates TEXT NOT NULL DEFAULT '[]'")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `episode_details` (
                        `episodeKey` TEXT NOT NULL,
                        `seriesTmdbId` INTEGER NOT NULL,
                        `seasonNumber` INTEGER NOT NULL,
                        `episodeNumber` INTEGER NOT NULL,
                        `title` TEXT NOT NULL,
                        `airDate` TEXT,
                        `runtimeMinutes` INTEGER NOT NULL,
                        `overview` TEXT NOT NULL,
                        PRIMARY KEY(`episodeKey`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_episode_details_seriesTmdbId_seasonNumber_episodeNumber` ON `episode_details` (`seriesTmdbId`, `seasonNumber`, `episodeNumber`)"
                )
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE media_catalog ADD COLUMN contentRating TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE media_catalog ADD COLUMN isCustomUserEntry INTEGER NOT NULL DEFAULT 0")

                db.execSQL("ALTER TABLE user_watch_state ADD COLUMN starredEpisodeNumbers TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE user_watch_state ADD COLUMN episodeNotesJson TEXT NOT NULL DEFAULT '{}'")
                db.execSQL("ALTER TABLE user_watch_state ADD COLUMN ownedFormats TEXT NOT NULL DEFAULT '[]'")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `viewer_profiles` (
                        `profileId` TEXT NOT NULL,
                        `displayName` TEXT NOT NULL,
                        `avatarBadge` TEXT NOT NULL,
                        `watchStatesJson` TEXT NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`profileId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `saved_watcher_threads` (
                        `threadId` TEXT NOT NULL,
                        `question` TEXT NOT NULL,
                        `headline` TEXT NOT NULL,
                        `answerMarkdown` TEXT NOT NULL,
                        `isPoweredByGemini` INTEGER NOT NULL,
                        `createdAtEpochMs` INTEGER NOT NULL,
                        `isPinned` INTEGER NOT NULL,
                        PRIMARY KEY(`threadId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `sync_changelog` (
                        `logId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `timestampEpochMs` INTEGER NOT NULL,
                        `changeType` TEXT NOT NULL,
                        `tmdbId` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `detailMessage` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        /**
         * Major Wave 15 (v8.0.0) #7:
         * Non-destructive Room v7 migration adding the SQLite FTS full-text index table (`multiverse_search_fts`)
         * while leaving `media_catalog`, `user_watch_state`, `viewer_profiles`, and all personal logs 100% untouched.
         */
        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE VIRTUAL TABLE IF NOT EXISTS `multiverse_search_fts` USING FTS4(`docKey` TEXT NOT NULL, `category` TEXT NOT NULL, `targetId` TEXT NOT NULL, `title` TEXT NOT NULL, `subtitle` TEXT NOT NULL, `bodyText` TEXT NOT NULL, `earthName` TEXT NOT NULL)"
                )
            }
        }

        private fun addColumnIfMissing(
            db: SupportSQLiteDatabase,
            tableName: String,
            columnName: String,
            sqlTypeAndConstraints: String
        ) {
            var exists = false
            db.query("PRAGMA table_info(`$tableName`)").use { cursor ->
                val nameColIdx = cursor.getColumnIndex("name")
                while (cursor.moveToNext()) {
                    if (nameColIdx >= 0 && cursor.getString(nameColIdx).equals(columnName, ignoreCase = true)) {
                        exists = true
                        break
                    }
                }
            }
            if (!exists) {
                db.execSQL("ALTER TABLE `$tableName` ADD COLUMN `$columnName` $sqlTypeAndConstraints")
            }
        }

        /**
         * Wave 21 (v10.1.0 / v10.1.1) Disney+ Cinematic Photography Pack:
         * Non-destructive, idempotent Room migrations adding widescreen 16:9 `backdropUrl` to `media_catalog`
         * and 16:9 episode `stillUrl` to `episode_details` while keeping all watch logs untouched.
         */
        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "media_catalog", "backdropUrl", "TEXT")
                addColumnIfMissing(db, "episode_details", "stillUrl", "TEXT")
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "media_catalog", "backdropUrl", "TEXT")
                addColumnIfMissing(db, "episode_details", "stillUrl", "TEXT")
            }
        }

        val MIGRATION_7_9 = object : Migration(7, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "media_catalog", "backdropUrl", "TEXT")
                addColumnIfMissing(db, "episode_details", "stillUrl", "TEXT")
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
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9,
                        MIGRATION_7_9
                    )
                    .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = false)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
