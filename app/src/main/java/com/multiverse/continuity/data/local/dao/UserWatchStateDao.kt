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

    @Query("DELETE FROM user_watch_state WHERE tmdbId = :tmdbId")
    suspend fun deleteById(tmdbId: String)

    @Query("DELETE FROM user_watch_state")
    suspend fun clearAllWatchStates()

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
    suspend fun toggleWatched(
        tmdbId: String,
        watched: Boolean,
        todayIsoDate: String,
        totalEpisodes: Int = 1
    ) {
        val safeTotal = totalEpisodes.coerceAtLeast(1)
        val current = getById(tmdbId)
        val updated = if (current != null) {
            current.copy(
                isWatched = watched,
                watchedDate = if (watched) (current.watchedDate ?: todayIsoDate) else current.watchedDate,
                watchedEpisodesCount = if (watched) safeTotal else 0
            )
        } else {
            UserWatchStateEntity(
                tmdbId = tmdbId,
                isWatched = watched,
                watchedDate = if (watched) todayIsoDate else null,
                watchedEpisodesCount = if (watched) safeTotal else 0
            )
        }
        upsertWatchState(updated)
    }

    @Transaction
    suspend fun incrementEpisodeProgress(
        tmdbId: String,
        totalEpisodes: Int,
        todayIsoDate: String
    ) {
        val safeTotal = totalEpisodes.coerceAtLeast(1)
        val current = getById(tmdbId)
        val currentCount = if (current?.isWatched == true) safeTotal else (current?.watchedEpisodesCount ?: 0)
        val nextCount = (currentCount + 1).coerceAtMost(safeTotal)
        val completed = nextCount >= safeTotal

        val updated = if (current != null) {
            current.copy(
                watchedEpisodesCount = nextCount,
                isWatched = completed,
                watchedDate = if (completed) (current.watchedDate ?: todayIsoDate) else current.watchedDate
            )
        } else {
            UserWatchStateEntity(
                tmdbId = tmdbId,
                watchedEpisodesCount = nextCount,
                isWatched = completed,
                watchedDate = if (completed) todayIsoDate else null
            )
        }
        upsertWatchState(updated)
    }
}
