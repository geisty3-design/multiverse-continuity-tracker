package com.multiverse.continuity.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.multiverse.continuity.data.local.entity.EpisodeDetailEntity

@Dao
interface EpisodeDetailDao {

    @Query(
        """
        SELECT * FROM episode_details
        WHERE seriesTmdbId = :seriesId AND seasonNumber = :seasonNumber
        ORDER BY episodeNumber ASC
        """
    )
    suspend fun getSeasonEpisodes(seriesId: Int, seasonNumber: Int): List<EpisodeDetailEntity>

    @Query("SELECT * FROM episode_details")
    suspend fun getAllEpisodesSnapshot(): List<EpisodeDetailEntity>

    @Query("SELECT * FROM episode_details")
    fun observeAllEpisodes(): kotlinx.coroutines.flow.Flow<List<EpisodeDetailEntity>>

    @Query(
        """
        UPDATE episode_details
        SET stillUrl = :stillUrl
        WHERE episodeKey = :episodeKey AND (stillUrl IS NULL OR stillUrl = '')
        """
    )
    suspend fun updateEpisodeStillIfMissing(episodeKey: String, stillUrl: String)

    @Upsert
    suspend fun upsertAll(episodes: List<EpisodeDetailEntity>)
}
