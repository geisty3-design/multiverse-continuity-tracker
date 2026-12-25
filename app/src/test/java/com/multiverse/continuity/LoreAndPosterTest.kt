package com.multiverse.continuity

import com.multiverse.continuity.core.model.EarthId
import com.multiverse.continuity.core.model.MarvelOrganization
import com.multiverse.continuity.core.model.MediaType
import com.multiverse.continuity.core.model.PlacementSource
import com.multiverse.continuity.data.local.entity.MediaCatalogEntity
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import com.multiverse.continuity.data.local.entity.UserWatchStateEntity
import com.multiverse.continuity.data.remote.gemini.CreateInteractionRequestDto
import com.multiverse.continuity.data.remote.gemini.GeminiInteractionsApiService
import com.multiverse.continuity.data.remote.gemini.InteractionResponseDto
import com.multiverse.continuity.domain.lore.CodexCategory
import com.multiverse.continuity.domain.lore.MultiverseCodexCatalog
import com.multiverse.continuity.domain.lore.WatcherContinuityEngine
import com.multiverse.continuity.ui.stats.ProgressPosterGenerator
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LoreAndPosterTest {

    @Test
    fun `all Codex entries and Thematic Tracks reference valid multiverse_seed_json tmdbIds`() {
        val candidates = listOf(
            File("src/main/assets/multiverse_seed.json"),
            File("app/src/main/assets/multiverse_seed.json")
        )
        val seedFile = candidates.firstOrNull { it.exists() }
        assertTrue("Expected multiverse_seed.json to exist", seedFile != null)

        val root = Json.parseToJsonElement(seedFile!!.readText()).jsonObject
        val seedIds = root.getValue("items").jsonArray
            .map { it.jsonObject.getValue("tmdbId").jsonPrimitive.content }
            .toSet()

        assertTrue(MultiverseCodexCatalog.CODEX_ENTRIES.size >= 20)
        assertTrue(
            MultiverseCodexCatalog.CODEX_ENTRIES.count {
                it.category == CodexCategory.ORGANIZATION_TEAM
            } >= 8
        )
        for (entry in MultiverseCodexCatalog.CODEX_ENTRIES) {
            assertTrue("Codex ${entry.id} has empty appearances", entry.appearanceTmdbIds.isNotEmpty())
            for (id in entry.appearanceTmdbIds) {
                assertTrue("Codex ${entry.id} references unknown tmdbId $id", id in seedIds)
            }
        }

        assertTrue(MultiverseCodexCatalog.CURATED_THEMATIC_TRACKS.size >= 6)
        for (track in MultiverseCodexCatalog.CURATED_THEMATIC_TRACKS) {
            assertTrue("Track ${track.id} has empty tmdbIds", track.tmdbIds.isNotEmpty())
            for (id in track.tmdbIds) {
                assertTrue("Track ${track.id} references unknown tmdbId $id", id in seedIds)
            }
        }
    }

    @Test
    fun `interleaved TV series split around crossover movies and sister shows accurately`() {
        val seedFile = listOf(
            File("src/main/assets/multiverse_seed.json"),
            File("app/src/main/assets/multiverse_seed.json")
        ).first { it.exists() }
        val root = Json.parseToJsonElement(seedFile.readText()).jsonObject
        assertEquals(4, root.getValue("schemaVersion").jsonPrimitive.content.toInt())

        val items = root.getValue("items").jsonArray.map { it.jsonObject }
        val byId = items.associateBy { it.getValue("tmdbId").jsonPrimitive.content }

        fun nar(id: String) = byId.getValue(id).getValue("narrativeMultiverseSortKey").jsonPrimitive.content.toDouble()
        fun chr(id: String) = byId.getValue(id).getValue("chronologicalSortKey").jsonPrimitive.content.toDouble()

        // Agents of S.H.I.E.L.D. S1 around Thor: The Dark World and Captain America: The Winter Soldier
        assertTrue(nar("tv:1403:s1") < nar("movie:76338"))
        assertTrue(nar("movie:76338") < nar("tv:1403:s1:e8-16"))
        assertTrue(nar("tv:1403:s1:e8-16") < nar("movie:100402"))
        assertTrue(nar("movie:100402") < nar("tv:1403:s1:e17-22"))

        assertTrue(chr("tv:1403:s1") < chr("movie:76338"))
        assertTrue(chr("movie:76338") < chr("tv:1403:s1:e8-16"))
        assertTrue(chr("tv:1403:s1:e8-16") < chr("movie:100402"))
        assertTrue(chr("movie:100402") < chr("tv:1403:s1:e17-22"))

        // Daredevil S2 interwoven with Luke Cage S1
        assertTrue(nar("tv:61889:s2") < nar("tv:62126:s1"))
        assertTrue(nar("tv:62126:s1") < nar("tv:61889:s2:e5-13"))
        assertTrue(nar("tv:61889:s2:e5-13") < nar("tv:62126:s1:e7-13"))

        // I Am Groot S1 Ep 1 strictly between Guardians Vol. 1 and Vol. 2
        assertTrue(chr("movie:118340") < chr("tv:114471:s1"))
        assertTrue(chr("tv:114471:s1") < chr("movie:283995"))
        assertTrue(chr("movie:283995") < chr("tv:114471:s1:e2-5"))

        // Total episode counts across split blocks match exact real-world season episode counts
        fun sumEps(prefix: String): Int = items
            .filter {
                val id = it.getValue("tmdbId").jsonPrimitive.content
                id == prefix || id.startsWith("$prefix:")
            }
            .sumOf { it.getValue("totalEpisodes").jsonPrimitive.content.toInt() }

        assertEquals(22, sumEps("tv:1403:s1"))
        assertEquals(22, sumEps("tv:1403:s2"))
        assertEquals(22, sumEps("tv:1403:s3"))
        assertEquals(22, sumEps("tv:1403:s4"))
        assertEquals(22, sumEps("tv:1403:s5"))
        assertEquals(13, sumEps("tv:1403:s7"))
        assertEquals(13, sumEps("tv:61889:s2"))
        assertEquals(13, sumEps("tv:62126:s1"))
        assertEquals(13, sumEps("tv:62126:s2"))
        assertEquals(10, sumEps("tv:67466:s3"))
        assertEquals(5, sumEps("tv:114471:s1"))
        assertEquals(76, sumEps("tv:4574:s1"))
        assertEquals(65, sumEps("tv:888:s1"))
    }

    @Test
    fun `MarvelOrganization separates studios and television divisions cleanly`() {
        fun stubCatalog(studio: String) = MediaCatalogEntity(
            tmdbId = "test:1",
            mediaType = MediaType.MOVIE,
            title = "Sample",
            posterUrl = null,
            releaseDate = "2026-01-01",
            productionStudio = studio,
            earthId = EarthId.EARTH_616,
            inUniverseYearStart = 2026,
            chronologicalSortKey = 1.0,
            narrativeMultiverseSortKey = 1.0,
            placementSource = PlacementSource.CURATED,
            placementReasoning = "Test"
        )

        assertEquals(MarvelOrganization.MARVEL_STUDIOS, MarvelOrganization.fromCatalog(stubCatalog("Marvel Studios")))
        assertEquals(MarvelOrganization.MARVEL_ANIMATION, MarvelOrganization.fromCatalog(stubCatalog("Marvel Studios Animation")))
        assertEquals(MarvelOrganization.ABC_MARVEL_TV, MarvelOrganization.fromCatalog(stubCatalog("ABC / Marvel Television")))
        assertEquals(MarvelOrganization.NETFLIX_DEFENDERS, MarvelOrganization.fromCatalog(stubCatalog("Netflix / Marvel Television")))
        assertEquals(MarvelOrganization.HULU_FREEFORM_TV, MarvelOrganization.fromCatalog(stubCatalog("Hulu / Marvel Television")))
        assertEquals(MarvelOrganization.FOX_MUTANTS_FF, MarvelOrganization.fromCatalog(stubCatalog("20th Century Fox")))
        assertEquals(MarvelOrganization.SONY_SPIDER_VERSE, MarvelOrganization.fromCatalog(stubCatalog("Columbia Pictures")))
        assertEquals(MarvelOrganization.LEGACY_PARTNERS, MarvelOrganization.fromCatalog(stubCatalog("New Line Cinema")))
    }

    @Test
    fun `WatcherContinuityEngine offline fallback preserves spoiler shield and cites watched entries`() = runTest {
        val stubGemini = object : GeminiInteractionsApiService {
            override suspend fun createInteraction(
                apiKey: String,
                apiRevision: String,
                body: CreateInteractionRequestDto
            ): InteractionResponseDto {
                error("Should not invoke network when API key is blank")
            }
        }
        val engine = WatcherContinuityEngine(
            geminiApi = stubGemini,
            apiKeyProvider = { null }
        )

        val lokiWatched = TimelineEntryRelation(
            catalog = MediaCatalogEntity(
                tmdbId = "tv:84958:s2",
                mediaType = MediaType.TV,
                title = "Loki (Season 2)",
                posterUrl = null,
                releaseDate = "2023-10-05",
                productionStudio = "Marvel Studios",
                earthId = EarthId.TVA_VOID,
                inUniverseYearStart = 2012,
                chronologicalSortKey = 500.0,
                narrativeMultiverseSortKey = 500.0,
                placementSource = PlacementSource.CURATED,
                placementReasoning = "Temporal Loom finale"
            ),
            watchState = UserWatchStateEntity(
                tmdbId = "tv:84958:s2",
                isWatched = true
            )
        )
        val doomsdayUnwatched = TimelineEntryRelation(
            catalog = MediaCatalogEntity(
                tmdbId = "movie:1003596",
                mediaType = MediaType.MOVIE,
                title = "Avengers: Doomsday",
                posterUrl = null,
                releaseDate = "2026-12-18",
                productionStudio = "Marvel Studios",
                earthId = EarthId.EARTH_616,
                inUniverseYearStart = 2028,
                chronologicalSortKey = 1200.0,
                narrativeMultiverseSortKey = 1200.0,
                placementSource = PlacementSource.CURATED,
                placementReasoning = "Multiverse incursion climax"
            ),
            watchState = null
        )

        val reply = engine.askTheWatcher(
            userQuestion = "Recap Loki and how he connects to what's next",
            activeEntries = listOf(lokiWatched, doomsdayUnwatched),
            enforceSpoilerShield = true
        )

        assertFalse(reply.isPoweredByGemini)
        assertTrue(reply.spoilerShieldActive)
        assertTrue(reply.answerMarkdown.contains("Loki"))
    }

    @Test
    fun `ProgressPosterGenerator maps completion percentages to Marvel continuity ranks`() {
        assertEquals("Sacred Timeline Initiate", ProgressPosterGenerator.computeContinuityRank(0))
        assertEquals("Hell's Kitchen Vigilante", ProgressPosterGenerator.computeContinuityRank(15))
        assertEquals("Veteran Agent of S.H.I.E.L.D.", ProgressPosterGenerator.computeContinuityRank(35))
        assertEquals("Sorcerer Supreme of Continuity", ProgressPosterGenerator.computeContinuityRank(60))
        assertEquals("Multiverse Anchor Being", ProgressPosterGenerator.computeContinuityRank(80))
        assertEquals("God of Stories • Chosen of Uatu", ProgressPosterGenerator.computeContinuityRank(98))
    }

    @Test
    fun `all MicroChronologyCatalog intercut steps reference valid multiverse_seed_json tmdbIds`() {
        val seedFile = listOf(
            File("src/main/assets/multiverse_seed.json"),
            File("app/src/main/assets/multiverse_seed.json")
        ).first { it.exists() }
        val root = Json.parseToJsonElement(seedFile.readText()).jsonObject
        val seedIds = root.getValue("items").jsonArray
            .map { it.jsonObject.getValue("tmdbId").jsonPrimitive.content }
            .toSet()

        val guides = com.multiverse.continuity.domain.lore.MicroChronologyCatalog.GUIDES
        assertTrue("Expected at least 6 micro-chronology guides", guides.size >= 6)
        for (guide in guides) {
            assertTrue("Guide ${guide.id} must have >= 3 intercut steps", guide.steps.size >= 3)
            for (step in guide.steps) {
                assertTrue(
                    "MicroChronology guide ${guide.id} step ${step.stepNumber} references unknown tmdbId ${step.tmdbId}",
                    step.tmdbId in seedIds
                )
            }
        }
    }

    @Test
    fun `McuHistoricalEra and MultiverseRepository parseEpisodeBounds map years and split episode blocks accurately`() {
        assertEquals(
            com.multiverse.continuity.core.model.McuHistoricalEra.ORIGINS_WWII,
            com.multiverse.continuity.core.model.McuHistoricalEra.fromYear(1943)
        )
        assertEquals(
            com.multiverse.continuity.core.model.McuHistoricalEra.COLD_WAR_90S,
            com.multiverse.continuity.core.model.McuHistoricalEra.fromYear(1995)
        )
        assertEquals(
            com.multiverse.continuity.core.model.McuHistoricalEra.LEGACY_2000S,
            com.multiverse.continuity.core.model.McuHistoricalEra.fromYear(2004)
        )
        assertEquals(
            com.multiverse.continuity.core.model.McuHistoricalEra.AVENGERS_DAWN,
            com.multiverse.continuity.core.model.McuHistoricalEra.fromYear(2012)
        )
        assertEquals(
            com.multiverse.continuity.core.model.McuHistoricalEra.CIVIL_WAR_PRE_SNAP,
            com.multiverse.continuity.core.model.McuHistoricalEra.fromYear(2018)
        )
        assertEquals(
            com.multiverse.continuity.core.model.McuHistoricalEra.BLIP_AFTERMATH,
            com.multiverse.continuity.core.model.McuHistoricalEra.fromYear(2023)
        )
        assertEquals(
            com.multiverse.continuity.core.model.McuHistoricalEra.DOOMSDAY_HORIZON,
            com.multiverse.continuity.core.model.McuHistoricalEra.fromYear(2028)
        )

        fun block(id: String, totalEps: Int) = MediaCatalogEntity(
            tmdbId = id,
            mediaType = MediaType.TV,
            title = "Agents of S.H.I.E.L.D.",
            posterUrl = null,
            releaseDate = "2013-09-24",
            productionStudio = "ABC / Marvel Television",
            earthId = EarthId.EARTH_616,
            inUniverseYearStart = 2013,
            chronologicalSortKey = 100.0,
            narrativeMultiverseSortKey = 100.0,
            placementSource = PlacementSource.CURATED,
            placementReasoning = "Test block",
            totalEpisodes = totalEps
        )

        assertEquals(
            1..7,
            com.multiverse.continuity.data.repository.MultiverseRepository.parseEpisodeBounds(block("tv:1403:s1", 7))
        )
        assertEquals(
            8..16,
            com.multiverse.continuity.data.repository.MultiverseRepository.parseEpisodeBounds(block("tv:1403:s1:e8-16", 9))
        )
        assertEquals(
            13..13,
            com.multiverse.continuity.data.repository.MultiverseRepository.parseEpisodeBounds(block("tv:1403:s7:e13", 1))
        )
    }

    @Test
    fun `CoWatchComparisonReport computes overlap and Up Next Together queue without mutating state`() {
        fun entry(
            id: String,
            title: String,
            sortKey: Double,
            watchedByYou: Boolean,
            prereqs: List<String> = emptyList()
        ) = TimelineEntryRelation(
            catalog = MediaCatalogEntity(
                tmdbId = id,
                mediaType = MediaType.MOVIE,
                title = title,
                posterUrl = null,
                releaseDate = "2026-01-01",
                productionStudio = "Marvel Studios",
                earthId = EarthId.EARTH_616,
                inUniverseYearStart = 2026,
                chronologicalSortKey = sortKey,
                narrativeMultiverseSortKey = sortKey,
                placementSource = PlacementSource.CURATED,
                placementReasoning = "Test",
                prerequisiteTmdbIds = prereqs
            ),
            watchState = if (watchedByYou) {
                UserWatchStateEntity(tmdbId = id, isWatched = true, rewatchCount = 2, rewatchHistoryDates = listOf("2026-12-20"))
            } else {
                null
            }
        )

        val localCatalog = listOf(
            entry("movie:1726", "Iron Man", 10.0, watchedByYou = true),
            entry("movie:24428", "The Avengers", 20.0, watchedByYou = true),
            entry("movie:986056", "Thunderbolts*", 30.0, watchedByYou = false),
            entry("movie:617126", "The Fantastic Four: First Steps", 40.0, watchedByYou = false),
            entry(
                "movie:1003596",
                "Avengers: Doomsday",
                50.0,
                watchedByYou = false,
                prereqs = listOf("movie:24428", "movie:986056")
            )
        )

        val partnerJson = """
            {
              "schemaVersion": 3,
              "exportedAtEpochMs": 1766620000000,
              "watchStates": [
                { "tmdbId": "movie:1726", "isWatched": true },
                { "tmdbId": "movie:986056", "isWatched": true }
              ]
            }
        """.trimIndent()

        val report = com.multiverse.continuity.data.repository.WatchStateBackupManager
            .decodeAndCompareCoWatcher(partnerJson, localCatalog)

        assertEquals(2, report.partnerWatchedTotal)
        assertEquals(1, report.bothWatchedCount)        // Iron Man
        assertEquals(1, report.onlyYouWatchedCount)     // The Avengers
        assertEquals(1, report.onlyPartnerWatchedCount) // Thunderbolts*
        assertEquals(2, report.neitherWatchedCount)     // Fantastic Four & Doomsday
        assertEquals(33, report.compatibilityPercent)   // 1 / 3 active union = 33%
        assertEquals("movie:617126", report.upNextTogetherQueue.first().catalog.tmdbId)
        assertEquals(2, report.partnerCatchUpForDoomsday.size)
    }
}
