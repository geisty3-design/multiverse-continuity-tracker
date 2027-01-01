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

    @Upsert
    suspend fun upsertAll(episodes: List<EpisodeDetailEntity>)
}
