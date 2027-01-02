package com.multiverse.continuity.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/**
 * Cached TMDB or curated episode-level metadata for individual TV episodes (`tv:<seriesId>:s<season>:e<ep>`).
 */
@Serializable
@Entity(
    tableName = "episode_details",
    indices = [
        Index(value = ["seriesTmdbId", "seasonNumber", "episodeNumber"])
    ]
)
data class EpisodeDetailEntity(
    @PrimaryKey
    val episodeKey: String,
    val seriesTmdbId: Int,
    val seasonNumber: Int,
    val episodeNumber: Int,
    val title: String,
    val airDate: String? = null,
    val runtimeMinutes: Int = 44,
    val overview: String = "",
    val stillUrl: String? = null
)
