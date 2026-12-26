package com.multiverse.continuity

import com.multiverse.continuity.core.model.EarthId
import com.multiverse.continuity.core.model.MediaType
import com.multiverse.continuity.core.model.PlacementSource
import com.multiverse.continuity.data.local.entity.MediaCatalogEntity
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import com.multiverse.continuity.data.local.entity.UserWatchStateEntity
import com.multiverse.continuity.domain.continuity.CausalEdgeType
import com.multiverse.continuity.domain.continuity.ContinuityGraphAnalyzer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ContinuityGraphAnalyzerTest {

    private fun entry(
        id: String,
        title: String,
        earth: EarthId,
        sortKey: Double,
        runtime: Int,
        totalEps: Int = 1,
        prereqs: List<String> = emptyList(),
        watched: Boolean = false,
        watchedEps: Int = 0
    ): TimelineEntryRelation {
        val cat = MediaCatalogEntity(
            tmdbId = id,
            mediaType = if (totalEps > 1) MediaType.TV else MediaType.MOVIE,
            title = title,
            posterUrl = null,
            releaseDate = "2027-12-17",
            productionStudio = "Marvel Studios",
            earthId = earth,
            inUniverseYearStart = 2027,
            chronologicalSortKey = sortKey,
            narrativeMultiverseSortKey = sortKey,
            placementSource = PlacementSource.CURATED,
            placementReasoning = "Test",
            runtimeMinutes = runtime,
            totalEpisodes = totalEps,
            prerequisiteTmdbIds = prereqs
        )
        val ws = UserWatchStateEntity(
            tmdbId = id,
            isWatched = watched,
            watchedEpisodesCount = watchedEps
        )
        return TimelineEntryRelation(catalog = cat, watchState = ws)
    }

    @Test
    fun `computePrepPlan resolves transitive prerequisites and partial TV episode remaining runtime`() {
        val lokiS1 = entry("tv:84958:s1", "Loki S1", EarthId.TVA_VOID, 10.0, runtime = 300, totalEps = 6, watched = true, watchedEps = 6)
        val lokiS2 = entry("tv:84958:s2", "Loki S2", EarthId.TVA_VOID, 20.0, runtime = 300, totalEps = 6, prereqs = listOf("tv:84958:s1"), watched = false, watchedEps = 3)
        val logan = entry("movie:263115", "Logan", EarthId.EARTH_10005, 30.0, runtime = 140, watched = false)
        val dpw = entry("movie:533535", "Deadpool & Wolverine", EarthId.EARTH_10005, 40.0, runtime = 128, prereqs = listOf("tv:84958:s2", "movie:263115"))
        val doomsday = entry("movie:1003596", "Avengers: Doomsday", EarthId.EARTH_616, 50.0, runtime = 165, prereqs = listOf("movie:533535"))

        val all = listOf(lokiS1, lokiS2, logan, dpw, doomsday)

        val plan = ContinuityGraphAnalyzer.computePrepPlan(
            targetTmdbId = "movie:1003596",
            allActiveEntries = all,
            includeTransitiveChain = true,
            unwatchedOnly = true,
            dailyHoursBudget = 2.0f,
            today = LocalDate.of(2026, 12, 25)
        )

        assertNotNull(plan)
        // Total transitive prerequisites: Loki S1 (watched), Loki S2 (half watched = 150m left), Logan (140m), DP&W (128m)
        assertEquals(4, plan!!.totalPrerequisiteCount)
        assertEquals(1, plan.completedPrerequisiteCount)
        assertEquals(3, plan.visibleChecklist.size)
        assertEquals(150 + 140 + 128, plan.remainingRuntimeMinutes)

        val edges = ContinuityGraphAnalyzer.extractEdges(all)
        assertTrue(edges.any { it.fromTmdbId == "movie:533535" && it.toTmdbId == "movie:1003596" && it.isCrossEarthIncursion })
    }

    @Test
    fun `Graph 2_0 shortest pathfinder, Multiverse Convergence Bridge, Ready Next, DownstreamUnlockImpact, and named relic edges work accurately`() {
        val lokiS1 = entry("tv:84958:s1", "Loki S1", EarthId.TVA_VOID, 10.0, runtime = 300, totalEps = 6, watched = true, watchedEps = 6)
        val lokiS2 = entry("tv:84958:s2", "Loki S2", EarthId.TVA_VOID, 20.0, runtime = 300, totalEps = 6, prereqs = listOf("tv:84958:s1"), watched = false)
        val logan = entry("movie:263115", "Logan", EarthId.EARTH_10005, 30.0, runtime = 140, watched = false)
        val dpw = entry("movie:533535", "Deadpool & Wolverine", EarthId.EARTH_10005, 40.0, runtime = 128, prereqs = listOf("tv:84958:s2", "movie:263115"))
        val ffFirstSteps = entry("movie:617126", "The Fantastic Four: First Steps", EarthId.ALTERNATE, 45.0, runtime = 130, watched = false)
        val doomsday = entry("movie:1003596", "Avengers: Doomsday", EarthId.EARTH_616, 50.0, runtime = 165, prereqs = listOf("movie:533535", "movie:617126"))

        val wandaVision = TimelineEntryRelation(
            catalog = MediaCatalogEntity(
                tmdbId = "tv:85271:s1",
                mediaType = MediaType.TV,
                title = "WandaVision",
                posterUrl = null,
                releaseDate = "2021-01-15",
                productionStudio = "Marvel Studios",
                earthId = EarthId.EARTH_616,
                inUniverseYearStart = 2023,
                chronologicalSortKey = 12.0,
                narrativeMultiverseSortKey = 12.0,
                placementSource = PlacementSource.CURATED,
                placementReasoning = "Wanda claims the Darkhold in Westview",
                postCreditsHint = "Wanda astral-projects reading the Darkhold",
                runtimeMinutes = 345,
                totalEpisodes = 9
            ),
            watchState = UserWatchStateEntity(tmdbId = "tv:85271:s1", isWatched = true, watchedEpisodesCount = 9)
        )
        val multiverseOfMadness = TimelineEntryRelation(
            catalog = MediaCatalogEntity(
                tmdbId = "movie:453395",
                mediaType = MediaType.MOVIE,
                title = "Doctor Strange in the Multiverse of Madness",
                posterUrl = null,
                releaseDate = "2022-05-06",
                productionStudio = "Marvel Studios",
                earthId = EarthId.EARTH_616,
                inUniverseYearStart = 2024,
                chronologicalSortKey = 25.0,
                narrativeMultiverseSortKey = 25.0,
                placementSource = PlacementSource.CURATED,
                placementReasoning = "Darkhold dreamwalking across Earth-838",
                runtimeMinutes = 126,
                prerequisiteTmdbIds = listOf("tv:85271:s1")
            ),
            watchState = null
        )

        val all = listOf(lokiS1, lokiS2, logan, dpw, ffFirstSteps, doomsday, wandaVision, multiverseOfMadness)

        // 1. Directed Causal Chain
        val directed = ContinuityGraphAnalyzer.traceContinuityPath("tv:84958:s1", "movie:1003596", all)
        assertTrue(directed.isDirectedCausalChain)
        assertEquals(
            listOf("tv:84958:s1", "tv:84958:s2", "movie:533535", "movie:1003596"),
            directed.nodeIds
        )
        assertEquals(3, directed.unwatchedCount)

        // 2. Parallel Cross-Earth Sibling Branches -> Multiverse Convergence Nexus Bridge at Avengers: Doomsday
        val bridge = ContinuityGraphAnalyzer.traceContinuityPath("movie:533535", "movie:617126", all)
        assertFalse(bridge.isDirectedCausalChain)
        assertEquals("movie:1003596", bridge.convergenceNexusId)
        assertEquals(
            listOf("movie:533535", "movie:1003596", "movie:617126"),
            bridge.nodeIds
        )

        // 3. Ready Next & Blocker Count
        val watchedSet = all.filter { it.isWatched }.map { it.catalog.tmdbId }.toSet()
        assertTrue(ContinuityGraphAnalyzer.isUnlockedAndReadyNext(lokiS2, watchedSet))
        assertTrue(ContinuityGraphAnalyzer.isUnlockedAndReadyNext(multiverseOfMadness, watchedSet))
        assertFalse(ContinuityGraphAnalyzer.isUnlockedAndReadyNext(dpw, watchedSet))
        assertEquals(2, ContinuityGraphAnalyzer.unmetPrerequisiteCount(dpw, watchedSet))

        val readyList = ContinuityGraphAnalyzer.computeUnlockedReadyNextEntries(all)
        assertEquals(listOf("tv:84958:s2", "movie:453395"), readyList.map { it.catalog.tmdbId })

        // 4. DownstreamUnlockImpact: Loki S2 advances DP&W (1/2 prereqs met) and transitively feeds into Avengers: Doomsday
        val lokiS2Impact = ContinuityGraphAnalyzer.computeDownstreamUnlockImpact("tv:84958:s2", all)
        assertTrue(lokiS2Impact.newlyUnlockedOrImmediate.isEmpty())
        assertEquals("movie:533535", lokiS2Impact.partiallyAdvanced.first().first.catalog.tmdbId)
        assertEquals("1/2 prereqs met", lokiS2Impact.partiallyAdvanced.first().second)
        assertTrue(lokiS2Impact.transitiveMilestonePayoffs.any { it.catalog.tmdbId == "movie:1003596" })

        // 5. Typed Causal Edge Labels (Cross-Earth Incursion + Specific Named Darkhold Relic)
        val (incursionType, incursionReason) = ContinuityGraphAnalyzer.classifyEdgeReason(dpw, doomsday)
        assertEquals(CausalEdgeType.CROSS_EARTH_INCURSION, incursionType)
        assertTrue(incursionReason.contains("Earth-10005"))

        val (relicType, relicReason) = ContinuityGraphAnalyzer.classifyEdgeReason(wandaVision, multiverseOfMadness)
        assertEquals(CausalEdgeType.RELIC_OR_STONE, relicType)
        assertTrue(relicReason.contains("Darkhold"))
    }
}


