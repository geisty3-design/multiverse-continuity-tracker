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
     * Resolves the exact episode bounds (e.g., `1..7` or `8..16`) for interleaved TV split blocks.
     */
    val episodeBounds: IntRange
        get() = com.multiverse.continuity.data.repository.MultiverseRepository.parseEpisodeBounds(catalog)

    /**
     * Exact set of checked episode numbers within [episodeBounds].
     */
    val effectiveCheckedEpisodeSet: Set<Int>
        get() {
            val boundsList = episodeBounds.toList()
            if (isWatched) return boundsList.toSet()
            val explicit = watchState?.checkedEpisodeNumbers.orEmpty().filter { it in episodeBounds }.toSet()
            return if (explicit.isNotEmpty()) {
                explicit
            } else {
                boundsList.take(effectiveWatchedEpisodes).toSet()
            }
        }

    /**
     * Wave 2 #1: Exact next unwatched episode number within this continuity block (or `null` if complete / movie).
     */
    val nextUnwatchedEpisodeNumber: Int?
        get() {
            if (!isTvMultiEpisode || isWatched) return null
            val checked = effectiveCheckedEpisodeSet
            return episodeBounds.firstOrNull { it !in checked }
        }

    /**
     * Wave 2 #1: Resolves offline episode title, runtime, and pacing tag for [nextUnwatchedEpisodeNumber].
     */
    val nextUnwatchedEpisodeMeta: Pair<Int, com.multiverse.continuity.data.repository.OfflineEpisodeMeta>?
        get() {
            val nextEp = nextUnwatchedEpisodeNumber ?: return null
            val seriesId = catalog.parentSeriesTmdbId
                ?: catalog.tmdbId.split(":").getOrNull(1)?.toIntOrNull()
                ?: 0
            val seasonNum = catalog.seasonNumber
                ?: catalog.tmdbId.split(":").getOrNull(2)?.removePrefix("s")?.toIntOrNull()
                ?: 1
            return nextEp to com.multiverse.continuity.data.repository.OfflineEpisodeCatalog.resolveEpisode(
                seriesId = seriesId,
                seasonNum = seasonNum,
                epNum = nextEp,
                landmarkFallback = null
            )
        }

    /**
     * Wave 2 #6: Per-episode weighted remaining runtime math across unchecked episodes in [episodeBounds]
     * (accounts for variable-length episodes such as WandaVision's 29m sitcom openers vs. 43m finales).
     */
    val remainingRuntimeMinutes: Int
        get() {
            if (isWatched) return 0
            if (totalEpisodes <= 1) return catalog.runtimeMinutes.coerceAtLeast(0)
            val boundsList = episodeBounds.toList()
            if (boundsList.size != totalEpisodes) {
                val unwatchedRatio = (totalEpisodes - effectiveWatchedEpisodes).toFloat() / totalEpisodes.toFloat()
                return (catalog.runtimeMinutes * unwatchedRatio).toInt().coerceAtLeast(0)
            }
            val seriesId = catalog.parentSeriesTmdbId
                ?: catalog.tmdbId.split(":").getOrNull(1)?.toIntOrNull()
                ?: 0
            val seasonNum = catalog.seasonNumber
                ?: catalog.tmdbId.split(":").getOrNull(2)?.removePrefix("s")?.toIntOrNull()
                ?: 1
            val defaultEpLen = (catalog.runtimeMinutes.toDouble() / totalEpisodes.toDouble()).coerceAtLeast(1.0)
            val epWeights = boundsList.associateWith { epNum ->
                (com.multiverse.continuity.data.repository.OfflineEpisodeCatalog
                    .resolveEpisode(seriesId, seasonNum, epNum, null)
                    .runtimeMinutes?.toDouble() ?: defaultEpLen).coerceAtLeast(1.0)
            }
            val totalWeight = epWeights.values.sum().coerceAtLeast(1.0)
            val checked = effectiveCheckedEpisodeSet
            val remainingWeight = boundsList
                .filter { it !in checked }
                .sumOf { epWeights[it] ?: defaultEpLen }
            return kotlin.math.round(catalog.runtimeMinutes * (remainingWeight / totalWeight)).toInt().coerceAtLeast(0)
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
