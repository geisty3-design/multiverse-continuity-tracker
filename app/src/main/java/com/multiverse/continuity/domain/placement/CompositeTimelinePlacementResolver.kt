package com.multiverse.continuity.domain.placement

import com.multiverse.continuity.core.model.PlacementSource
import com.multiverse.continuity.data.remote.manifest.ManifestOverrideItemDto

/**
 * Orchestrates the 3-tier timeline placement pipeline:
 *  a) Optional Remote Manifest override (verified CURATED coordinates)
 *  b) Gemini structured JSON analysis (`gemini-helium`) when a Gemini API key is configured
 *  c) Offline / no-key deterministic heuristic fallback
 */
class CompositeTimelinePlacementResolver(
    private val geminiResolver: GeminiTimelinePlacementResolver,
    private val heuristicResolver: HeuristicTimelinePlacementResolver = HeuristicTimelinePlacementResolver()
) : TimelinePlacementResolver {

    @Volatile
    private var activeManifestOverrides: Map<String, ManifestOverrideItemDto> = emptyMap()

    fun updateManifestOverrides(overrides: List<ManifestOverrideItemDto>) {
        activeManifestOverrides = overrides.associateBy { it.tmdbId }
    }

    fun findManifestOverride(tmdbId: String): ResolvedTimelinePlacement? {
        val hit = activeManifestOverrides[tmdbId] ?: return null
        return ResolvedTimelinePlacement(
            earthId = hit.earthId,
            inUniverseYearStart = hit.inUniverseYearStart,
            chronologicalSortKey = hit.chronologicalSortKey,
            narrativeMultiverseSortKey = hit.narrativeMultiverseSortKey,
            placementSource = PlacementSource.CURATED,
            placementReasoning = hit.placementReasoning
        )
    }

    override suspend fun resolvePlacement(
        candidate: DiscoveredTmdbCandidate,
        anchors: List<TimelineAnchorSummary>,
        batchOffsetIndex: Int
    ): ResolvedTimelinePlacement {
        // Tier 1: Remote manifest verified override
        findManifestOverride(candidate.tmdbId)?.let { return it }

        // Tier 2: Gemini structured output (when key configured and online)
        geminiResolver.tryResolveWithGemini(candidate, anchors)?.let { return it }

        // Tier 3: Deterministic offline/no-key heuristic
        return heuristicResolver.resolvePlacement(candidate, anchors, batchOffsetIndex)
    }
}
