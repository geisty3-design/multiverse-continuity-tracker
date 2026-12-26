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
    fun `Graph 2_0 shortest continuity pathfinder, Ready Next detection, and typed causal edges work accurately`() {
        val lokiS1 = entry("tv:84958:s1", "Loki S1", EarthId.TVA_VOID, 10.0, runtime = 300, totalEps = 6, watched = true, watchedEps = 6)
        val lokiS2 = entry("tv:84958:s2", "Loki S2", EarthId.TVA_VOID, 20.0, runtime = 300, totalEps = 6, prereqs = listOf("tv:84958:s1"), watched = false)
        val logan = entry("movie:263115", "Logan", EarthId.EARTH_10005, 30.0, runtime = 140, watched = false)
        val dpw = entry("movie:533535", "Deadpool & Wolverine", EarthId.EARTH_10005, 40.0, runtime = 128, prereqs = listOf("tv:84958:s2", "movie:263115"))
        val doomsday = entry("movie:1003596", "Avengers: Doomsday", EarthId.EARTH_616, 50.0, runtime = 165, prereqs = listOf("movie:533535"))

        val all = listOf(lokiS1, lokiS2, logan, dpw, doomsday)

        val shortestPath = ContinuityGraphAnalyzer.findShortestContinuityPath("tv:84958:s1", "movie:1003596", all)
        assertEquals(
            listOf("tv:84958:s1", "tv:84958:s2", "movie:533535", "movie:1003596"),
            shortestPath
        )

        val watchedSet = setOf("tv:84958:s1")
        assertTrue(ContinuityGraphAnalyzer.isUnlockedAndReadyNext(lokiS2, watchedSet))
        assertFalse(ContinuityGraphAnalyzer.isUnlockedAndReadyNext(dpw, watchedSet))
        assertFalse(ContinuityGraphAnalyzer.isUnlockedAndReadyNext(lokiS1, watchedSet))

        val (edgeType, reason) = ContinuityGraphAnalyzer.classifyEdgeReason(dpw, doomsday)
        assertEquals(CausalEdgeType.CROSS_EARTH_INCURSION, edgeType)
        assertTrue(reason.contains("Earth-10005"))
    }
}

