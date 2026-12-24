package com.multiverse.continuity

import com.multiverse.continuity.core.model.EarthId
import com.multiverse.continuity.core.model.MediaType
import com.multiverse.continuity.core.model.PlacementSource
import com.multiverse.continuity.domain.placement.DiscoveredTmdbCandidate
import com.multiverse.continuity.domain.placement.HeuristicTimelinePlacementResolver
import com.multiverse.continuity.domain.placement.TimelineAnchorSummary
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HeuristicTimelinePlacementResolverTest {

    private val resolver = HeuristicTimelinePlacementResolver()

    private val sampleAnchors = listOf(
        TimelineAnchorSummary(
            tmdbId = "movie:1771",
            title = "Captain America: The First Avenger",
            earthId = EarthId.EARTH_616,
            inUniverseYearStart = 1943,
            chronologicalSortKey = 20.0,
            narrativeMultiverseSortKey = 70.0,
            releaseDate = "2011-07-22"
        ),
        TimelineAnchorSummary(
            tmdbId = "movie:299537",
            title = "Captain Marvel",
            earthId = EarthId.EARTH_616,
            inUniverseYearStart = 1995,
            chronologicalSortKey = 120.0,
            narrativeMultiverseSortKey = 310.0,
            releaseDate = "2019-03-08"
        ),
        TimelineAnchorSummary(
            tmdbId = "tv:138502:s3",
            title = "X-Men '97 (Season 3)",
            earthId = EarthId.ALTERNATE,
            inUniverseYearStart = 1999,
            chronologicalSortKey = 160.0,
            narrativeMultiverseSortKey = 1050.0,
            releaseDate = "2027-07-14",
            parentSeriesTmdbId = 138502,
            seasonNumber = 3
        ),
        TimelineAnchorSummary(
            tmdbId = "movie:1003596",
            title = "Avengers: Doomsday",
            earthId = EarthId.EARTH_616,
            inUniverseYearStart = 2028,
            chronologicalSortKey = 1020.0,
            narrativeMultiverseSortKey = 1020.0,
            releaseDate = "2026-12-18",
            collectionId = 86311
        ),
        TimelineAnchorSummary(
            tmdbId = "movie:1003598",
            title = "Avengers: Secret Wars",
            earthId = EarthId.EARTH_616,
            inUniverseYearStart = 2028,
            chronologicalSortKey = 1050.0,
            narrativeMultiverseSortKey = 1060.0,
            releaseDate = "2027-12-17",
            collectionId = 86311
        )
    )

    @Test
    fun `season lineage inherits parent Earth and places fractionally after preceding season`() = runTest {
        val season4 = DiscoveredTmdbCandidate(
            tmdbId = "tv:138502:s4",
            rawTmdbNumericId = 138502,
            mediaType = MediaType.TV,
            title = "X-Men '97 (Season 4)",
            overview = "The X-Men face Onslaught.",
            posterUrl = null,
            releaseDate = "2028-08-01",
            productionStudio = "Marvel Studios Animation",
            companyIds = listOf(420, 13252),
            parentSeriesTmdbId = 138502,
            parentSeriesTitle = "X-Men '97",
            seasonNumber = 4
        )

        val resolved = resolver.resolvePlacement(season4, sampleAnchors)

        assertEquals(EarthId.ALTERNATE, resolved.earthId)
        assertEquals(PlacementSource.AUTO_HEURISTIC, resolved.placementSource)
        assertTrue(resolved.chronologicalSortKey > 160.0 && resolved.chronologicalSortKey < 1020.0)
        assertTrue(resolved.narrativeMultiverseSortKey > 1050.0 && resolved.narrativeMultiverseSortKey < 1060.0)
    }

    @Test
    fun `period year mention in overview interpolates between historical anchors`() = runTest {
        val periodSpecial = DiscoveredTmdbCandidate(
            tmdbId = "special:999001",
            rawTmdbNumericId = 999001,
            mediaType = MediaType.SPECIAL,
            title = "Hank Pym: Cold War",
            overview = "Set in 1974, S.H.I.E.L.D. operative Hank Pym infiltrates East Berlin.",
            posterUrl = null,
            releaseDate = "2028-04-10",
            productionStudio = "Marvel Studios",
            companyIds = listOf(420)
        )

        val resolved = resolver.resolvePlacement(periodSpecial, sampleAnchors)

        assertEquals(EarthId.EARTH_616, resolved.earthId)
        assertEquals(1974, resolved.inUniverseYearStart)
        assertTrue(resolved.chronologicalSortKey > 20.0 && resolved.chronologicalSortKey < 120.0)
    }

    @Test
    fun `undated future MCU projects slot after Secret Wars ordered by releaseDate`() = runTest {
        val feb2028Film = DiscoveredTmdbCandidate(
            tmdbId = "movie:999101",
            rawTmdbNumericId = 999101,
            mediaType = MediaType.MOVIE,
            title = "Untitled Marvel Mutant Project",
            overview = "Plot under wraps.",
            posterUrl = null,
            releaseDate = "2028-02-18",
            productionStudio = "Marvel Studios",
            companyIds = listOf(420)
        )
        val nov2028Film = feb2028Film.copy(
            tmdbId = "movie:999102",
            rawTmdbNumericId = 999102,
            title = "Nova",
            releaseDate = "2028-11-03"
        )

        val first = resolver.resolvePlacement(feb2028Film, sampleAnchors, batchOffsetIndex = 0)
        val second = resolver.resolvePlacement(nov2028Film, sampleAnchors, batchOffsetIndex = 1)

        assertTrue(first.chronologicalSortKey > 1050.0)
        assertTrue(second.chronologicalSortKey > first.chronologicalSortKey)
        assertTrue(second.narrativeMultiverseSortKey > first.narrativeMultiverseSortKey)
    }
}
