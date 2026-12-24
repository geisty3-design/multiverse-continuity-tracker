package com.multiverse.continuity.data.local.entity

import androidx.room.Embedded
import androidx.room.Relation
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

    val showNewAutoPlacedBadge: Boolean
        get() = catalog.placementSource.isAutoPlaced && !catalog.isPlacementConfirmed

    val isUserPinned: Boolean
        get() = catalog.placementSource == PlacementSource.USER_PINNED ||
            watchState?.customSortOverrideKey != null
}
