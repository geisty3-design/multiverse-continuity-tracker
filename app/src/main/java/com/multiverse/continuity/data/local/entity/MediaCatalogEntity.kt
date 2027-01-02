package com.multiverse.continuity.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.multiverse.continuity.core.model.EarthId
import com.multiverse.continuity.core.model.MediaType
import com.multiverse.continuity.core.model.PlacementSource
import kotlinx.serialization.Serializable

/**
 * Core catalog metadata synced from bundled seed data, optional remote manifest overrides,
 * and TMDB Auto-Discovery. Completely decoupled from [UserWatchStateEntity] so catalog
 * auto-updates never overwrite personal watch logs.
 */
@Serializable
@Entity(
    tableName = "media_catalog",
    indices = [
        Index(value = ["narrativeMultiverseSortKey"]),
        Index(value = ["chronologicalSortKey"]),
        Index(value = ["inUniverseYearStart"]),
        Index(value = ["earthId"]),
        Index(value = ["releaseDate"]),
        Index(value = ["parentSeriesTmdbId", "seasonNumber"]),
        Index(value = ["collectionId"]),
        Index(value = ["sagaName"])
    ]
)
data class MediaCatalogEntity(
    @PrimaryKey
    val tmdbId: String,
    val mediaType: MediaType,
    val title: String,
    val posterUrl: String?,
    val releaseDate: String?,
    val productionStudio: String,
    val earthId: EarthId,
    val inUniverseYearStart: Int,
    val chronologicalSortKey: Double,
    val narrativeMultiverseSortKey: Double,
    val placementSource: PlacementSource,
    val placementReasoning: String,
    val overview: String = "",
    val rawTmdbNumericId: Int? = null,
    val parentSeriesTmdbId: Int? = null,
    val seasonNumber: Int? = null,
    val collectionId: Int? = null,
    val isPlacementConfirmed: Boolean = true,
    val lastUpdatedEpochMs: Long = 0L,
    @ColumnInfo(defaultValue = "'Multiverse Saga'")
    val sagaName: String = "Multiverse Saga",
    @ColumnInfo(defaultValue = "120")
    val runtimeMinutes: Int = 120,
    @ColumnInfo(defaultValue = "1")
    val totalEpisodes: Int = 1,
    @ColumnInfo(defaultValue = "0")
    val postCreditsCount: Int = 0,
    @ColumnInfo(defaultValue = "''")
    val postCreditsHint: String = "",
    @ColumnInfo(defaultValue = "'[]'")
    val prerequisiteTmdbIds: List<String> = emptyList(),
    @ColumnInfo(defaultValue = "0")
    val isExpandedLegacyLayer: Boolean = false,
    @ColumnInfo(defaultValue = "''")
    val episodeRangeLabel: String = "",
    @ColumnInfo(defaultValue = "''")
    val crossoverHandoffNote: String = "",
    @ColumnInfo(defaultValue = "''")
    val contentRating: String = "",
    @ColumnInfo(defaultValue = "0")
    val isCustomUserEntry: Boolean = false,
    @ColumnInfo(defaultValue = "NULL")
    val backdropUrl: String? = null
)
