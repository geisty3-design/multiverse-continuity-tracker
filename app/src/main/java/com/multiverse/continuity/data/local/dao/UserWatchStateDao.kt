package com.multiverse.continuity.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.multiverse.continuity.data.local.entity.UserWatchStateEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UserWatchStateDao {

    @Query("SELECT * FROM user_watch_state")
    fun observeAllWatchStates(): Flow<List<UserWatchStateEntity>>

    @Query("SELECT * FROM user_watch_state ORDER BY tmdbId ASC")
    suspend fun getAllWatchStatesSnapshot(): List<UserWatchStateEntity>

    @Query("SELECT * FROM user_watch_state WHERE tmdbId = :tmdbId LIMIT 1")
    suspend fun getById(tmdbId: String): UserWatchStateEntity?

    @Upsert
    suspend fun upsertWatchState(state: UserWatchStateEntity)

    @Upsert
    suspend fun upsertAllWatchStates(states: List<UserWatchStateEntity>)

    @Transaction
    suspend fun updateSortOverrideKey(tmdbId: String, overrideKey: Double?) {
        val current = getById(tmdbId)
        if (current != null) {
            upsertWatchState(current.copy(customSortOverrideKey = overrideKey))
        } else if (overrideKey != null) {
            upsertWatchState(
                UserWatchStateEntity(
                    tmdbId = tmdbId,
                    customSortOverrideKey = overrideKey
                )
            )
        }
    }

    @Transaction
    suspend fun toggleWatched(tmdbId: String, watched: Boolean, todayIsoDate: String) {
        val current = getById(tmdbId)
        val updated = if (current != null) {
            current.copy(
                isWatched = watched,
                watchedDate = if (watched) (current.watchedDate ?: todayIsoDate) else current.watchedDate
            )
        } else {
            UserWatchStateEntity(
                tmdbId = tmdbId,
                isWatched = watched,
                watchedDate = if (watched) todayIsoDate else null
            )
        }
        upsertWatchState(updated)
    }
}
