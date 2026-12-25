package com.multiverse.continuity.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.multiverse.continuity.data.local.entity.CustomWatchlistEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomWatchlistDao {

    @Query("SELECT * FROM custom_watchlists ORDER BY createdAtEpochMs DESC")
    fun observeAllCustomWatchlists(): Flow<List<CustomWatchlistEntity>>

    @Query("SELECT * FROM custom_watchlists ORDER BY createdAtEpochMs DESC")
    suspend fun getAllSnapshot(): List<CustomWatchlistEntity>

    @Upsert
    suspend fun upsertWatchlist(watchlist: CustomWatchlistEntity)

    @Upsert
    suspend fun upsertAll(watchlists: List<CustomWatchlistEntity>)

    @Query("DELETE FROM custom_watchlists WHERE listId = :listId")
    suspend fun deleteWatchlist(listId: String)
}
