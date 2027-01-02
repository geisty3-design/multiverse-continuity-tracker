package com.multiverse.continuity.domain.placement

import com.multiverse.continuity.core.model.EarthId
import com.multiverse.continuity.core.model.MediaType
import com.multiverse.continuity.core.model.PlacementSource
import com.multiverse.continuity.data.local.entity.MediaCatalogEntity

/**
 * Normalized metadata for a newly discovered TMDB movie, series, special, or season
 * that requires automatic timeline placement.
 */
data class DiscoveredTmdbCandidate(
    val tmdbId: String,
    val rawTmdbNumericId: Int,
    val mediaType: MediaType,
    val title: String,
    val overview: String,
    val posterUrl: String?,
    val releaseDate: String?,
    val productionStudio: String,
    val companyIds: List<Int> = emptyList(),
    val topCast: List<String> = emptyList(),
    val collectionId: Int? = null,
    val collectionName: String? = null,
    val parentSeriesTmdbId: Int? = null,
    val parentSeriesTitle: String? = null,
    val seasonNumber: Int? = null,
    val backdropUrl: String? = null
)

/**
 * Compact representation of an existing timeline anchor passed to Gemini or the heuristic engine.
 */
data class TimelineAnchorSummary(
    val tmdbId: String,
    val title: String,
    val earthId: EarthId,
    val inUniverseYearStart: Int,
    val chronologicalSortKey: Double,
    val narrativeMultiverseSortKey: Double,
    val releaseDate: String? = null,
    val collectionId: Int? = null,
    val parentSeriesTmdbId: Int? = null,
    val seasonNumber: Int? = null
) {
    companion object {
        fun fromEntity(entity: MediaCatalogEntity): TimelineAnchorSummary = TimelineAnchorSummary(
            tmdbId = entity.tmdbId,
            title = entity.title,
            earthId = entity.earthId,
            inUniverseYearStart = entity.inUniverseYearStart,
            chronologicalSortKey = entity.chronologicalSortKey,
            narrativeMultiverseSortKey = entity.narrativeMultiverseSortKey,
            releaseDate = entity.releaseDate,
            collectionId = entity.collectionId,
            parentSeriesTmdbId = entity.parentSeriesTmdbId,
            seasonNumber = entity.seasonNumber
        )
    }
}

/**
 * Resulting timeline placement computed for a newly discovered title.
 */
data class ResolvedTimelinePlacement(
    val earthId: EarthId,
    val inUniverseYearStart: Int,
    val chronologicalSortKey: Double,
    val narrativeMultiverseSortKey: Double,
    val placementSource: PlacementSource,
    val placementReasoning: String
)

/**
 * Domain contract for placing newly discovered Marvel multiverse titles onto both the
 * strict in-universe chronological timeline and the narrative multiverse watch order.
 */
interface TimelinePlacementResolver {
    suspend fun resolvePlacement(
        candidate: DiscoveredTmdbCandidate,
        anchors: List<TimelineAnchorSummary>,
        batchOffsetIndex: Int = 0
    ): ResolvedTimelinePlacement
}
