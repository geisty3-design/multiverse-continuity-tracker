package com.multiverse.continuity.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.multiverse.continuity.data.local.entity.SavedWatcherThreadEntity
import com.multiverse.continuity.data.local.entity.SyncChangelogEntity
import com.multiverse.continuity.data.local.entity.ViewerProfileEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface VaultAndLoreDao {

    // Viewer Profiles
    @Query("SELECT * FROM viewer_profiles ORDER BY updatedAtEpochMs DESC")
    fun observeViewerProfiles(): Flow<List<ViewerProfileEntity>>

    @Query("SELECT * FROM viewer_profiles ORDER BY updatedAtEpochMs DESC")
    suspend fun getAllViewerProfilesSnapshot(): List<ViewerProfileEntity>

    @Query("SELECT * FROM viewer_profiles WHERE profileId = :profileId LIMIT 1")
    suspend fun getViewerProfileById(profileId: String): ViewerProfileEntity?

    @Upsert
    suspend fun upsertViewerProfile(profile: ViewerProfileEntity)

    @Query("DELETE FROM viewer_profiles WHERE profileId = :profileId")
    suspend fun deleteViewerProfile(profileId: String)

    // Saved Watcher Q&A Threads
    @Query("SELECT * FROM saved_watcher_threads ORDER BY isPinned DESC, createdAtEpochMs DESC")
    fun observeSavedWatcherThreads(): Flow<List<SavedWatcherThreadEntity>>

    @Upsert
    suspend fun upsertWatcherThread(thread: SavedWatcherThreadEntity)

    @Query("DELETE FROM saved_watcher_threads WHERE threadId = :threadId")
    suspend fun deleteWatcherThread(threadId: String)

    // TMDB Release-Date Shift & Discovery Changelog
    @Query("SELECT * FROM sync_changelog ORDER BY timestampEpochMs DESC LIMIT 100")
    fun observeSyncChangelog(): Flow<List<SyncChangelogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSyncChangelog(entry: SyncChangelogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllSyncChangelogs(entries: List<SyncChangelogEntity>)
}
