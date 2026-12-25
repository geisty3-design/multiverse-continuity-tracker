package com.multiverse.continuity.data.local.entity

import androidx.room.Embedded
import androidx.room.Relation
import com.multiverse.continuity.core.model.MediaType
import com.multiverse.continuity.core.model.PlacementSource

/**
 * Read-only joined projection combining [MediaCatalogEntity] with optional [UserWatchStateEntity].
 */
data class TimelineEntryRelation(
    @Embedded
    val catalog: MediaCatalogEntity,

    @Relation(
        parentColumn = "tmdbId",
        entityColumn = "tmdbId"
    )
    val watchState: UserWatchStateEntity?
) {
    val effectiveNarrativeSortKey: Double
        get() = watchState?.customSortOverrideKey ?: catalog.narrativeMultiverseSortKey

    val effectiveChronologicalSortKey: Double
        get() = watchState?.customSortOverrideKey ?: catalog.chronologicalSortKey

    val isWatched: Boolean
        get() = watchState?.isWatched == true

    val totalEpisodes: Int
        get() = catalog.totalEpisodes.coerceAtLeast(1)

    val effectiveWatchedEpisodes: Int
        get() = when {
            isWatched -> totalEpisodes
            else -> (watchState?.watchedEpisodesCount ?: 0).coerceIn(0, totalEpisodes)
        }

    val isTvMultiEpisode: Boolean
        get() = catalog.mediaType == MediaType.TV && totalEpisodes > 1

    val episodeProgressFraction: Float
        get() = (effectiveWatchedEpisodes.toFloat() / totalEpisodes.toFloat()).coerceIn(0f, 1f)

    /**
     * Accounts for partially watched TV seasons when computing remaining marathon runtime!
     */
    val remainingRuntimeMinutes: Int
        get() {
            if (isWatched) return 0
            if (totalEpisodes <= 1) return catalog.runtimeMinutes.coerceAtLeast(0)
            val unwatchedRatio = (totalEpisodes - effectiveWatchedEpisodes).toFloat() / totalEpisodes.toFloat()
            return (catalog.runtimeMinutes * unwatchedRatio).toInt().coerceAtLeast(0)
        }

    val watchedRuntimeMinutes: Int
        get() = (catalog.runtimeMinutes - remainingRuntimeMinutes).coerceAtLeast(0)

    val watchedStingersCount: Int
        get() {
            if (catalog.postCreditsCount <= 0) return 0
            var count = 0
            if (watchState?.midCreditsWatched == true) count++
            if (catalog.postCreditsCount >= 2 && watchState?.postCreditsWatched == true) count++
            if (isWatched && count == 0 && watchState?.midCreditsWatched == false && watchState?.postCreditsWatched == false) {
                // Only count explicitly checked stingers for stinger completion metrics
                return 0
            }
            return count.coerceAtMost(catalog.postCreditsCount)
        }

    val showNewAutoPlacedBadge: Boolean
        get() = catalog.placementSource.isAutoPlaced && !catalog.isPlacementConfirmed

    val isUserPinned: Boolean
        get() = catalog.placementSource == PlacementSource.USER_PINNED ||
            watchState?.customSortOverrideKey != null
}
