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
import org.junit.Assert.assertNotNull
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

        assertTrue("Expected >= 100 Codex entries in Wave 6", MultiverseCodexCatalog.CODEX_ENTRIES.size >= 100)
        assertEquals(
            "All Codex entry IDs must be unique",
            MultiverseCodexCatalog.CODEX_ENTRIES.size,
            MultiverseCodexCatalog.CODEX_ENTRIES.map { it.id }.toSet().size
        )
        assertTrue(
            MultiverseCodexCatalog.CODEX_ENTRIES.count {
                it.category == CodexCategory.ORGANIZATION_TEAM
            } >= 20
        )
        assertTrue(
            MultiverseCodexCatalog.CODEX_ENTRIES.count {
                it.category == CodexCategory.NEXUS_LOCATION
            } >= 13
        )
        for (entry in MultiverseCodexCatalog.CODEX_ENTRIES) {
            assertTrue("Codex ${entry.id} has empty appearances", entry.appearanceTmdbIds.isNotEmpty())
            for (id in entry.appearanceTmdbIds) {
                assertTrue("Codex ${entry.id} references unknown tmdbId $id", id in seedIds)
            }
            for (ms in entry.milestones) {
                assertTrue(
                    "Codex ${entry.id} milestone '${ms.chapterTitle}' references unknown tmdbId ${ms.unlockAfterTmdbId}",
                    ms.unlockAfterTmdbId in seedIds
                )
                assertTrue(
                    "Codex ${entry.id} milestone '${ms.chapterTitle}' must be one of entry.appearanceTmdbIds",
                    ms.unlockAfterTmdbId in entry.appearanceTmdbIds
                )
            }
        }

        assertTrue("Expected >= 24 Actor Variant profiles", MultiverseCodexCatalog.ACTOR_VARIANT_DIRECTORY.size >= 24)
        for (actor in MultiverseCodexCatalog.ACTOR_VARIANT_DIRECTORY) {
            assertTrue("Actor ${actor.id} has empty featuredTmdbIds", actor.featuredTmdbIds.isNotEmpty())
            for (id in actor.featuredTmdbIds) {
                assertTrue("Actor ${actor.id} references unknown tmdbId $id", id in seedIds)
            }
            actor.twistGateTmdbId?.let { gateId ->
                assertTrue("Actor ${actor.id} twistGateTmdbId $gateId not in seedIds", gateId in seedIds)
            }
        }

        assertTrue("Expected >= 12 Continuity Discrepancy Notes", MultiverseCodexCatalog.TIMELINE_DISCREPANCY_NOTES.size >= 12)
        for (note in MultiverseCodexCatalog.TIMELINE_DISCREPANCY_NOTES) {
            assertTrue("Discrepancy ${note.id} has empty relatedTmdbIds", note.relatedTmdbIds.isNotEmpty())
            for (id in note.relatedTmdbIds) {
                assertTrue("Discrepancy ${note.id} references unknown tmdbId $id", id in seedIds)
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
        assertEquals(5, root.getValue("schemaVersion").jsonPrimitive.content.toInt())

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

    @Test
    fun `TrialOfTheWatcherCatalog references valid seed tmdbIds and strictly blocks unwatched spoilers`() {
        val seedFile = listOf(
            File("src/main/assets/multiverse_seed.json"),
            File("app/src/main/assets/multiverse_seed.json")
        ).first { it.exists() }
        val root = Json.parseToJsonElement(seedFile.readText()).jsonObject
        val seedIds = root.getValue("items").jsonArray
            .map { it.jsonObject.getValue("tmdbId").jsonPrimitive.content }
            .toSet()

        val allQuestions = com.multiverse.continuity.domain.lore.TrialOfTheWatcherCatalog.QUESTIONS
        assertTrue("Expected at least 50 quiz questions in Wave 7", allQuestions.size >= 50)
        assertEquals(
            "All quiz question IDs must be unique",
            allQuestions.size,
            allQuestions.map { it.id }.toSet().size
        )
        for (q in allQuestions) {
            assertEquals("Each quiz question must have 4 options", 4, q.options.size)
            assertTrue("correctIndex must be in 0..3", q.correctIndex in 0..3)
            for (reqId in q.requiredWatchedTmdbIds) {
                assertTrue("Quiz ${q.id} references unknown tmdbId $reqId", reqId in seedIds)
            }
        }

        // Unwatched user gets ONLY warmup spoiler-free questions
        val zeroWatchedPool = com.multiverse.continuity.domain.lore.TrialOfTheWatcherCatalog
            .eligibleQuestions(emptySet())
        assertTrue(zeroWatchedPool.isNotEmpty())
        assertTrue(zeroWatchedPool.all { it.requiredWatchedTmdbIds.isEmpty() })

        // Watching Iron Man unlocks Iron Man without leaking Loki S2 or Thunderbolts*
        val ironManOnlyPool = com.multiverse.continuity.domain.lore.TrialOfTheWatcherCatalog
            .eligibleQuestions(setOf("movie:1726"))
        assertTrue(ironManOnlyPool.any { it.id == "q_iron_man_1" })
        assertFalse(ironManOnlyPool.any { it.id == "q_loki_s2_yggdrasil" })
        assertFalse(ironManOnlyPool.any { it.id == "q_thunderbolts" })
    }

    @Test
    fun `Letterboxd CSV importer scales ratings, logs diary rewatches, and preserves existing notes`() {
        fun cat(id: String, title: String, releaseDate: String) = MediaCatalogEntity(
            tmdbId = id,
            mediaType = MediaType.MOVIE,
            title = title,
            posterUrl = null,
            releaseDate = releaseDate,
            productionStudio = "Marvel Studios",
            earthId = EarthId.EARTH_616,
            inUniverseYearStart = 2008,
            chronologicalSortKey = 10.0,
            narrativeMultiverseSortKey = 10.0,
            placementSource = PlacementSource.CURATED,
            placementReasoning = "Test"
        )

        val catalog = listOf(
            cat("movie:1726", "Iron Man", "2008-05-02"),
            cat("movie:986056", "Thunderbolts*", "2025-05-02")
        )
        val existing = mapOf(
            "movie:1726" to UserWatchStateEntity(
                tmdbId = "movie:1726",
                isWatched = true,
                watchedDate = "2020-01-01",
                continuityNotes = "Keep my personal note!"
            )
        )

        val letterboxdDiaryCsv = """
            Date,Name,Year,Letterboxd URI,Rating,Rewatch,Tags,Watched Date
            2026-12-10,Iron Man,2008,https://boxd.it/1,4.5,Yes,,2026-12-10
            2026-12-15,"Thunderbolts*",2025,https://boxd.it/2,4.0,No,,2026-12-15
            2026-12-22,"Thunderbolts*",2025,https://boxd.it/3,4.0,Yes,,2026-12-22
            2026-12-24,The Batman,2022,https://boxd.it/4,5.0,No,,2026-12-24
        """.trimIndent()

        val (updates, report) = com.multiverse.continuity.data.repository.WatchStateBackupManager
            .parseExternalWatchHistoryCsv(letterboxdDiaryCsv, catalog, existing)

        assertEquals("Letterboxd CSV", report.sourceFormatDetected)
        assertEquals(2, report.matchedMarvelCount)

        val ironManState = updates.first { it.tmdbId == "movie:1726" }
        assertEquals("Keep my personal note!", ironManState.continuityNotes)
        assertEquals(4.5f, ironManState.personalRating ?: 0f, 0.01f) // native 4.5 / 5.0 ★

        val thunderboltsState = updates.first { it.tmdbId == "movie:986056" }
        assertEquals(4.0f, thunderboltsState.personalRating ?: 0f, 0.01f) // native 4.0 / 5.0 ★
        assertEquals(1, thunderboltsState.rewatchCount)
        assertTrue("2026-12-22" in thunderboltsState.rewatchHistoryDates)
    }

    @Test
    fun `BingePaceCalculator and MultiverseTier compute premiere pace, ICS events, and S-to-D tiers`() {
        assertEquals(
            com.multiverse.continuity.ui.stats.MultiverseTier.S,
            ProgressPosterGenerator.tierForRating(4.8f)
        )
        assertEquals(
            com.multiverse.continuity.ui.stats.MultiverseTier.A,
            ProgressPosterGenerator.tierForRating(4.0f)
        )
        assertEquals(
            com.multiverse.continuity.ui.stats.MultiverseTier.B,
            ProgressPosterGenerator.tierForRating(3.5f)
        )
        assertEquals(
            com.multiverse.continuity.ui.stats.MultiverseTier.C,
            ProgressPosterGenerator.tierForRating(3.0f)
        )
        assertEquals(
            com.multiverse.continuity.ui.stats.MultiverseTier.D,
            ProgressPosterGenerator.tierForRating(2.0f)
        )

        val sampleUnwatched = listOf(
            TimelineEntryRelation(
                catalog = MediaCatalogEntity(
                    tmdbId = "movie:617126",
                    mediaType = MediaType.MOVIE,
                    title = "The Fantastic Four: First Steps",
                    posterUrl = null,
                    releaseDate = "2025-07-25",
                    productionStudio = "Marvel Studios",
                    earthId = EarthId.ALTERNATE,
                    inUniverseYearStart = 1964,
                    chronologicalSortKey = 50.0,
                    narrativeMultiverseSortKey = 50.0,
                    placementSource = PlacementSource.CURATED,
                    placementReasoning = "Earth-828",
                    runtimeMinutes = 130
                ),
                watchState = null
            ),
            TimelineEntryRelation(
                catalog = MediaCatalogEntity(
                    tmdbId = "movie:969681",
                    mediaType = MediaType.MOVIE,
                    title = "Spider-Man: Brand New Day",
                    posterUrl = null,
                    releaseDate = "2026-07-31",
                    productionStudio = "Marvel Studios",
                    earthId = EarthId.EARTH_616,
                    inUniverseYearStart = 2027,
                    chronologicalSortKey = 60.0,
                    narrativeMultiverseSortKey = 60.0,
                    placementSource = PlacementSource.CURATED,
                    placementReasoning = "Street-level NYC",
                    runtimeMinutes = 135
                ),
                watchState = null
            )
        )

        val today = java.time.LocalDate.of(2026, 12, 25)
        val pace = com.multiverse.continuity.domain.continuity.BingePaceCalculator.computeDeadlinePace(
            remainingMinutes = 265,
            unwatchedChecklist = sampleUnwatched,
            targetReleaseDateIso = "2027-12-17",
            today = today
        )
        assertTrue(pace.usingPremiereReleaseDate)
        assertEquals(2, pace.weeklyMarvelNightsNeeded)
        assertTrue(pace.requiredHoursPerWeek > 0f)

        val ics = com.multiverse.continuity.domain.continuity.BingePaceCalculator.buildWeeklyMarvelNightIcs(
            targetTitle = "Avengers: Secret Wars",
            unwatchedChecklist = sampleUnwatched,
            preferredDayOfWeek = java.time.DayOfWeek.FRIDAY,
            today = today
        )
        assertTrue(ics.contains("BEGIN:VCALENDAR"))
        assertTrue(ics.contains("Marvel Continuity Night #1"))
        assertTrue(ics.contains("Marvel Continuity Night #2"))
    }

    @Test
    fun `OfflineEpisodeCatalog, TimelineEntryRelation Wave 2 episode math, StreamerDeepLinker, and ContentAdvisoryCatalog work accurately`() {
        val wvEp1 = com.multiverse.continuity.data.repository.OfflineEpisodeCatalog.resolveEpisode(
            seriesId = 85271,
            seasonNum = 1,
            epNum = 1,
            landmarkFallback = null
        )
        assertEquals("Filmed Before a Live Studio Audience", wvEp1.title)
        assertEquals(29, wvEp1.runtimeMinutes)
        assertTrue(wvEp1.synopsis.contains("Westview"))

        val shieldS4Lmd = com.multiverse.continuity.data.repository.OfflineEpisodeCatalog.resolveEpisode(
            seriesId = 1403,
            seasonNum = 4,
            epNum = 15,
            landmarkFallback = null
        )
        assertEquals("Self Control", shieldS4Lmd.title)
        assertTrue(shieldS4Lmd.synopsis.contains("Life Model Decoys"))

        val jessicaFinale = com.multiverse.continuity.data.repository.OfflineEpisodeCatalog.resolveEpisode(
            seriesId = 38472,
            seasonNum = 1,
            epNum = 13,
            landmarkFallback = null
        )
        assertEquals("AKA Smile", jessicaFinale.title)
        assertTrue(jessicaFinale.synopsis.isNotBlank())

        val shieldCrossover = com.multiverse.continuity.data.repository.OfflineEpisodeCatalog.resolveEpisode(
            seriesId = 1403,
            seasonNum = 1,
            epNum = 17,
            landmarkFallback = null
        )
        assertEquals(
            com.multiverse.continuity.data.repository.EpisodePacingTag.CROSSOVER_TIE_IN,
            shieldCrossover.pacingTag
        )

        // Wave 2 #1 & #6: Split-block next episode title resolution & variable-length remaining runtime weighting
        val splitShieldBlock = TimelineEntryRelation(
            catalog = MediaCatalogEntity(
                tmdbId = "tv:1403:s1:e17-22",
                mediaType = MediaType.TV,
                title = "Agents of S.H.I.E.L.D. (S1 Ep 17–22)",
                posterUrl = null,
                releaseDate = "2014-04-08",
                productionStudio = "ABC / Marvel Television",
                earthId = EarthId.EARTH_616,
                inUniverseYearStart = 2014,
                chronologicalSortKey = 120.0,
                narrativeMultiverseSortKey = 120.0,
                placementSource = PlacementSource.CURATED,
                placementReasoning = "Post-Winter Soldier HYDRA arc",
                runtimeMinutes = 258,
                totalEpisodes = 6
            ),
            watchState = UserWatchStateEntity(
                tmdbId = "tv:1403:s1:e17-22",
                isWatched = false,
                watchedEpisodesCount = 0
            )
        )
        val nextMeta = splitShieldBlock.nextUnwatchedEpisodeMeta
        assertEquals(17, nextMeta?.first)
        assertEquals("Turn, Turn, Turn (HYDRA Uprising)", nextMeta?.second?.title)
        assertEquals(
            com.multiverse.continuity.data.repository.EpisodePacingTag.CROSSOVER_TIE_IN,
            nextMeta?.second?.pacingTag
        )

        val wandaVisionPartial = TimelineEntryRelation(
            catalog = MediaCatalogEntity(
                tmdbId = "tv:85271:s1",
                mediaType = MediaType.TV,
                title = "WandaVision",
                posterUrl = null,
                releaseDate = "2021-01-15",
                productionStudio = "Marvel Studios",
                earthId = EarthId.EARTH_616,
                inUniverseYearStart = 2023,
                chronologicalSortKey = 400.0,
                narrativeMultiverseSortKey = 400.0,
                placementSource = PlacementSource.CURATED,
                placementReasoning = "Post-Endgame",
                runtimeMinutes = 345, // 3*29 + 6*43 = 87 + 258 = 345
                totalEpisodes = 9
            ),
            watchState = UserWatchStateEntity(
                tmdbId = "tv:85271:s1",
                isWatched = false,
                watchedEpisodesCount = 3,
                checkedEpisodeNumbers = listOf(1, 2, 3)
            )
        )
        // Watching the 3 shorter 29m sitcom openers leaves the 6 longer 43m episodes = 258m (more than uniform 230m!)
        assertEquals(258, wandaVisionPartial.remainingRuntimeMinutes)

        fun stub(id: String, title: String, type: MediaType, studio: String = "Marvel Studios") = MediaCatalogEntity(
            tmdbId = id,
            mediaType = type,
            title = title,
            posterUrl = null,
            releaseDate = "2026-01-01",
            productionStudio = studio,
            earthId = EarthId.EARTH_616,
            inUniverseYearStart = 2026,
            chronologicalSortKey = 10.0,
            narrativeMultiverseSortKey = 10.0,
            placementSource = PlacementSource.CURATED,
            placementReasoning = "Test"
        )

        val dpw = stub("movie:533535", "Deadpool & Wolverine", MediaType.MOVIE)
        val bornAgain = stub("tv:202555:s1", "Daredevil: Born Again", MediaType.TV)
        val ironMan = stub("movie:1726", "Iron Man", MediaType.MOVIE)
        val spiderVerse = stub("movie:324857", "Spider-Man: Into the Spider-Verse", MediaType.MOVIE)
        val doomsday = stub("movie:1003596", "Avengers: Doomsday", MediaType.MOVIE)
        val runaways = stub("tv:67466:s1", "Runaways", MediaType.TV, studio = "Hulu / Marvel Television")

        // Wave 2 #7: StreamerDeepLinker package & web fallback resolution
        val disneyTarget = com.multiverse.continuity.ui.components.StreamerDeepLinker.resolvePrimaryTarget(bornAgain)
        assertEquals("Disney+", disneyTarget.label)
        assertEquals("com.disney.disneyplus", disneyTarget.packageName)
        val huluTarget = com.multiverse.continuity.ui.components.StreamerDeepLinker.resolvePrimaryTarget(runaways)
        assertEquals("Hulu", huluTarget.label)
        assertEquals("com.hulu.plus", huluTarget.packageName)

        assertEquals("R", com.multiverse.continuity.core.model.ContentAdvisoryCatalog.ratingFor(dpw))
        assertTrue(com.multiverse.continuity.core.model.ContentAdvisoryCatalog.isMatureRestricted(dpw))
        assertEquals("TV-MA", com.multiverse.continuity.core.model.ContentAdvisoryCatalog.ratingFor(bornAgain))
        assertTrue(com.multiverse.continuity.core.model.ContentAdvisoryCatalog.isMatureRestricted(bornAgain))
        assertEquals("PG-13", com.multiverse.continuity.core.model.ContentAdvisoryCatalog.ratingFor(ironMan))
        assertFalse(com.multiverse.continuity.core.model.ContentAdvisoryCatalog.isMatureRestricted(ironMan))
        assertEquals("PG", com.multiverse.continuity.core.model.ContentAdvisoryCatalog.ratingFor(spiderVerse))
        assertFalse(com.multiverse.continuity.core.model.ContentAdvisoryCatalog.isMatureRestricted(spiderVerse))

        val comicPointer = com.multiverse.continuity.core.model.ContentAdvisoryCatalog.comicSourceInspiration(doomsday)
        assertTrue(comicPointer.contains("Hickman"))
    }

    @Test
    fun `WatchStateBackupManager encodes Co-Watch MCT2_MCT1 codes, Watchlist MWL2_MWL1 codes, Restore Diff, and Watch-Party Picker`() {
        val sampleIds = setOf("movie:1726", "tv:84958:s1", "movie:1003596")
        val pairingCode = com.multiverse.continuity.data.repository.WatchStateBackupManager
            .encodeCoWatchPairingCode(sampleIds)
        assertTrue(pairingCode.startsWith("MCT2:"))
        val decodedIds = com.multiverse.continuity.data.repository.WatchStateBackupManager
            .decodeCoWatchPairingCode(pairingCode)
        assertEquals(sampleIds, decodedIds)

        val customList = com.multiverse.continuity.data.local.entity.CustomWatchlistEntity(
            listId = "list_1",
            name = "Doomsday Weekend",
            description = "Core incursion prep",
            tmdbIds = listOf("tv:84958:s2", "movie:533535", "movie:1003596"),
            createdAtEpochMs = 1700000000000L
        )
        val wlCode = com.multiverse.continuity.data.repository.WatchStateBackupManager
            .encodeCustomWatchlistShareCode(customList)
        assertTrue(wlCode.startsWith("MWL2:"))
        val decodedWl = com.multiverse.continuity.data.repository.WatchStateBackupManager
            .decodeCustomWatchlistShareCode(wlCode)
        assertEquals("Doomsday Weekend", decodedWl.name)
        assertEquals(listOf("tv:84958:s2", "movie:533535", "movie:1003596"), decodedWl.tmdbIds)

        val existing = listOf(
            UserWatchStateEntity(
                tmdbId = "movie:1726",
                isWatched = true,
                watchedDate = "2020-05-02",
                continuityNotes = "My theater memory",
                ownedFormats = listOf("Steelbook")
            ),
            UserWatchStateEntity(tmdbId = "movie:24428", isWatched = true),
            UserWatchStateEntity(
                tmdbId = "tv:84958:s2",
                isWatched = false,
                watchedEpisodesCount = 2,
                checkedEpisodeNumbers = listOf(1, 2),
                starredEpisodeNumbers = listOf(1),
                episodeNotesJson = """{"1":"Ouroboros debut"}"""
            )
        )
        val incoming = listOf(
            UserWatchStateEntity(
                tmdbId = "movie:1726",
                isWatched = true,
                personalRating = 5.0f,
                continuityNotes = "Tablet IMAX rewatch note",
                ownedFormats = listOf("4K UHD")
            ),
            UserWatchStateEntity(tmdbId = "movie:986056", isWatched = true, personalRating = 4.5f),
            UserWatchStateEntity(
                tmdbId = "tv:84958:s2",
                isWatched = false,
                watchedEpisodesCount = 4,
                checkedEpisodeNumbers = listOf(2, 3, 4),
                starredEpisodeNumbers = listOf(4),
                episodeNotesJson = """{"4":"Temporal Loom cliffhanger"}"""
            )
        )
        val diff = com.multiverse.continuity.data.repository.WatchStateBackupManager.computeRestoreDiff(
            sourceUriString = "gist://abc123",
            existing = existing,
            incoming = incoming,
            incomingWatchlistsCount = 2,
            sourceLabel = "Private GitHub Gist",
            catalogTitlesById = mapOf("movie:986056" to "Thunderbolts*")
        )
        assertEquals(1, diff.newlyWatchedAdditions)
        assertEquals(listOf("Thunderbolts*"), diff.newlyWatchedTitlesSample)
        assertEquals(1, diff.episodeProgressAdvancesCount)
        assertEquals(2, diff.ratingChangesCount)
        assertEquals(0, diff.preservedLocalNotesCount)
        assertEquals(1, diff.mergedNotesCount)
        assertEquals(2, diff.incomingWatchlistsCount)
        assertEquals(1, diff.wouldRemoveInMirrorCount)

        // Wave 4 #4: Verify non-destructive additive merge unions episode checklists, episode notes, owned formats & notes
        val merged = com.multiverse.continuity.data.repository.WatchStateBackupManager
            .mergeWatchStatesNonDestructive(existing, incoming)
        val mergedIronMan = merged.first { it.tmdbId == "movie:1726" }
        assertTrue(mergedIronMan.continuityNotes.contains("My theater memory"))
        assertTrue(mergedIronMan.continuityNotes.contains("Tablet IMAX rewatch note"))
        assertEquals(setOf("Steelbook", "4K UHD"), mergedIronMan.ownedFormats.toSet())
        assertEquals("2020-05-02", mergedIronMan.watchedDate)

        val mergedLoki = merged.first { it.tmdbId == "tv:84958:s2" }
        assertEquals(listOf(1, 2, 3, 4), mergedLoki.checkedEpisodeNumbers)
        assertEquals(4, mergedLoki.watchedEpisodesCount)
        assertEquals(listOf(1, 4), mergedLoki.starredEpisodeNumbers)
        assertTrue(mergedLoki.episodeNotesJson.contains("Ouroboros debut"))
        assertTrue(mergedLoki.episodeNotesJson.contains("Temporal Loom cliffhanger"))

        // Wave 4 #1: Profile JSON watched count helper
        val profileJson = Json.encodeToString(kotlinx.serialization.builtins.ListSerializer(UserWatchStateEntity.serializer()), existing)
        assertEquals(2, com.multiverse.continuity.data.repository.WatchStateBackupManager.countWatchedInProfileJson(profileJson))

        // Wave 4 #6: Trakt Movies + Individual TV Episodes sync payload
        val traktEntries = listOf(
            TimelineEntryRelation(
                catalog = MediaCatalogEntity(
                    tmdbId = "movie:1726",
                    mediaType = MediaType.MOVIE,
                    title = "Iron Man",
                    posterUrl = null,
                    releaseDate = "2008-05-02",
                    productionStudio = "Marvel Studios",
                    earthId = EarthId.EARTH_616,
                    inUniverseYearStart = 2008,
                    chronologicalSortKey = 10.0,
                    narrativeMultiverseSortKey = 10.0,
                    placementSource = PlacementSource.CURATED,
                    placementReasoning = "Test",
                    rawTmdbNumericId = 1726
                ),
                watchState = UserWatchStateEntity(tmdbId = "movie:1726", isWatched = true, watchedDate = "2026-12-20")
            ),
            TimelineEntryRelation(
                catalog = MediaCatalogEntity(
                    tmdbId = "tv:1403:s1:e17-22",
                    mediaType = MediaType.TV,
                    title = "Agents of S.H.I.E.L.D. (S1 Ep 17–22)",
                    posterUrl = null,
                    releaseDate = "2014-04-08",
                    productionStudio = "ABC / Marvel Television",
                    earthId = EarthId.EARTH_616,
                    inUniverseYearStart = 2014,
                    chronologicalSortKey = 120.0,
                    narrativeMultiverseSortKey = 120.0,
                    placementSource = PlacementSource.CURATED,
                    placementReasoning = "HYDRA uprising",
                    parentSeriesTmdbId = 1403,
                    seasonNumber = 1,
                    totalEpisodes = 6
                ),
                watchState = UserWatchStateEntity(
                    tmdbId = "tv:1403:s1:e17-22",
                    isWatched = false,
                    watchedEpisodesCount = 2,
                    checkedEpisodeNumbers = listOf(17, 18),
                    watchedDate = "2026-12-24"
                )
            )
        )
        val (traktJson, traktSummary) = com.multiverse.continuity.data.repository.WatchStateBackupManager
            .buildTraktHistoryPayload(traktEntries)
        assertEquals(1, traktSummary.moviesSynced)
        assertEquals(2, traktSummary.episodesSynced)
        assertTrue(traktJson.contains("\"tmdb\":1726"))
        assertTrue(traktJson.contains("\"tmdb\":1403"))
        assertTrue(traktJson.contains("\"number\":17"))
        assertTrue(traktJson.contains("\"number\":18"))

        fun item(id: String, type: MediaType, runtime: Int, eps: Int = 1) = TimelineEntryRelation(
            catalog = MediaCatalogEntity(
                tmdbId = id,
                mediaType = type,
                title = id,
                posterUrl = null,
                releaseDate = "2026-01-01",
                productionStudio = "Marvel Studios",
                earthId = EarthId.EARTH_616,
                inUniverseYearStart = 2026,
                chronologicalSortKey = 10.0,
                narrativeMultiverseSortKey = 10.0,
                placementSource = PlacementSource.CURATED,
                placementReasoning = "Test",
                runtimeMinutes = runtime,
                totalEpisodes = eps
            ),
            watchState = null
        )
        val candidates = listOf(
            item("tv:84958:s1", MediaType.TV, 290, eps = 6),
            item("movie:617126", MediaType.MOVIE, 130, eps = 1)
        )
        val moviePick = com.multiverse.continuity.data.repository.WatchStateBackupManager.pickWatchPartyCandidate(
            togetherQueue = candidates,
            budget = com.multiverse.continuity.data.repository.WatchPartyTimeBudget.MOVIE_NIGHT
        )
        assertEquals("movie:617126", moviePick?.catalog?.tmdbId)
    }

    @Test
    fun `Watcher 2_0 refreshers, mood recommender, natural prompt builder, and 25 Tiered Analytics Achievements work accurately`() {
        fun rel(
            id: String,
            title: String,
            sortKey: Double,
            watched: Boolean,
            watchedDate: String? = null,
            rating: Float? = null,
            runtime: Int = 130,
            prereqs: List<String> = emptyList(),
            reasoning: String = "Mystic Darkhold incursion",
            tags: List<String> = emptyList()
        ) = TimelineEntryRelation(
            catalog = MediaCatalogEntity(
                tmdbId = id,
                mediaType = MediaType.MOVIE,
                title = title,
                posterUrl = null,
                releaseDate = "2026-05-01",
                productionStudio = "Marvel Studios",
                earthId = EarthId.EARTH_616,
                inUniverseYearStart = 2026,
                chronologicalSortKey = sortKey,
                narrativeMultiverseSortKey = sortKey,
                placementSource = PlacementSource.CURATED,
                placementReasoning = reasoning,
                runtimeMinutes = runtime,
                prerequisiteTmdbIds = prereqs
            ),
            watchState = if (watched) {
                UserWatchStateEntity(
                    tmdbId = id,
                    isWatched = true,
                    watchedDate = watchedDate,
                    personalRating = rating,
                    watchedWithTags = tags,
                    ownedFormats = listOf("4K UHD")
                )
            } else {
                null
            }
        )

        val entries = listOf(
            rel("movie:100402", "Captain America: The Winter Soldier", 10.0, watched = true, watchedDate = "2026-01-10", rating = 5.0f, tags = listOf("IMAX", "Spouse")),
            rel("movie:271110", "Captain America: Civil War", 20.0, watched = true, watchedDate = "2026-12-15", rating = 4.5f, prereqs = listOf("movie:100402"), tags = listOf("IMAX")),
            rel("movie:453395", "Doctor Strange in the Multiverse of Madness", 30.0, watched = false, runtime = 126, prereqs = listOf("movie:100402"), reasoning = "Wanda & the Darkhold Scarlet Witch")
        )

        val today = java.time.LocalDate.of(2026, 12, 25)
        val refreshers = WatcherContinuityEngine.detectTimeGapRefreshers(entries, today = today, minGapDays = 180L)
        assertEquals(1, refreshers.size)
        assertEquals("movie:453395", refreshers.first().upcomingEntry.catalog.tmdbId)
        assertTrue(refreshers.first().daysSinceWatched > 300L)

        val mysticPicks = WatcherContinuityEngine.recommendByMoodAndRuntime(
            mood = com.multiverse.continuity.domain.lore.WatcherMoodVibe.MYSTIC_SUPERNATURAL,
            maxMinutesBudget = 150,
            activeEntries = entries
        )
        assertEquals(1, mysticPicks.size)
        assertEquals("movie:453395", mysticPicks.first().catalog.tmdbId)

        val builtList = WatcherContinuityEngine.buildWatchlistFromNaturalPrompt("Every Darkhold appearance", entries)
        assertTrue("movie:453395" in builtList.tmdbIds)
        assertEquals(
            "Guardian of the Multiverse",
            WatcherContinuityEngine.computeQuizMasteryTitle(uniqueMasteredCount = 13, bestStreak = 8)
        )

        val forecast = com.multiverse.continuity.ui.stats.MultiverseAnalyticsCalculator
            .computeVelocityForecast(entries, today = today)
        assertEquals(1, forecast.blocksLast30Days)
        assertEquals(126, forecast.remainingMinutes)

        val creators = com.multiverse.continuity.ui.stats.MultiverseAnalyticsCalculator
            .computeCreatorAffinity(entries)
        assertTrue(creators.any { it.creatorName.contains("Russo") && it.watchedCount == 2 })

        val tagLeaderboard = com.multiverse.continuity.ui.stats.MultiverseAnalyticsCalculator
            .computeWatchTagLeaderboards(entries)
        assertEquals("IMAX", tagLeaderboard.first().tag)
        assertEquals(2, tagLeaderboard.first().sessionCount)

        val achievements = com.multiverse.continuity.ui.stats.MultiverseAnalyticsCalculator
            .computeTieredAchievements(entries)
        assertEquals(25, achievements.size)
        val physicalAch = achievements.first { it.id == "ach_physical" }
        assertEquals(com.multiverse.continuity.ui.stats.MedalTier.BRONZE, physicalAch.tier)
    }

    @Test
    fun `Wave 5 dark-theater haptic waveforms, chronometer trailer math, and viewing streak days validate accurately`() {
        // 0 stingers -> double micro-tap (4 elements: 0, 65, 95, 65)
        val zeroTimings = com.multiverse.continuity.wear.WearSyncBridge.computeStingerHapticTimings(0)
        assertEquals(4, zeroTimings.size)
        assertEquals(65L, zeroTimings[1])
        assertEquals(65L, zeroTimings[3])

        // 2 stingers (Mid + End) -> 2 distinct 280ms pulses separated by 240ms pause
        val twoTimings = com.multiverse.continuity.wear.WearSyncBridge.computeStingerHapticTimings(2)
        assertEquals(4, twoTimings.size)
        assertEquals(280L, twoTimings[1])
        assertEquals(240L, twoTimings[2])
        assertEquals(280L, twoTimings[3])

        // 3 stingers -> 3 distinct 280ms pulses
        val threeTimings = com.multiverse.continuity.wear.WearSyncBridge.computeStingerHapticTimings(3)
        assertEquals(6, threeTimings.size)
        assertEquals(3, threeTimings.count { it == 280L })

        // TheaterStingerSession duration & lock-screen guidance with +18m trailers
        val startMs = 1_750_000_000_000L
        val totalMin = 150 + 18
        val session = com.multiverse.continuity.wear.TheaterStingerSession(
            tmdbId = "movie:1003596",
            title = "Avengers: Doomsday",
            startedAtEpochMs = startMs,
            endAtEpochMs = startMs + totalMin * 60_000L,
            postCreditsCount = 2,
            trailerOffsetMinutes = 18
        )
        assertEquals(168, session.totalDurationMinutes())
        assertEquals(45, session.elapsedMinutes(startMs + 45 * 60_000L))
        assertEquals(123, session.remainingMinutes(startMs + 45 * 60_000L))
        assertTrue(session.compactLockScreenGuidance.contains("Mid + End Stingers"))

        // Consecutive viewing streak across watchedDate & rewatchHistoryDates
        fun streakEntry(id: String, watchedDate: String?, rewatches: List<String> = emptyList()) =
            TimelineEntryRelation(
                catalog = MediaCatalogEntity(
                    tmdbId = id,
                    mediaType = MediaType.MOVIE,
                    title = id,
                    posterUrl = null,
                    releaseDate = "2026-05-01",
                    productionStudio = "Marvel Studios",
                    earthId = EarthId.EARTH_616,
                    inUniverseYearStart = 2026,
                    chronologicalSortKey = 10.0,
                    narrativeMultiverseSortKey = 10.0,
                    placementSource = PlacementSource.CURATED,
                    placementReasoning = "Test"
                ),
                watchState = UserWatchStateEntity(
                    tmdbId = id,
                    isWatched = true,
                    watchedDate = watchedDate,
                    rewatchHistoryDates = rewatches
                )
            )

        val streakEntries = listOf(
            streakEntry("movie:1", "2026-12-24"),
            streakEntry("movie:2", "2026-12-20", rewatches = listOf("2026-12-25")),
            streakEntry("movie:3", "2026-12-26")
        )
        val streak = com.multiverse.continuity.wear.WearSyncBridge.computeViewingStreakDays(
            activeEntries = streakEntries,
            today = java.time.LocalDate.of(2026, 12, 26)
        )
        assertEquals(3, streak)
    }

    @Test
    fun `Wave 6 multi-stage progressiveReport shields downstream spoilers and StingerVaultAnalysis classifies payoffs`() {
        val ironManCodex = MultiverseCodexCatalog.CODEX_ENTRIES.first { it.id == "iron_man_stark" }

        fun appEntry(
            id: String,
            title: String,
            watched: Boolean,
            pcCount: Int = 0,
            midVerified: Boolean = false,
            postVerified: Boolean = false
        ) = TimelineEntryRelation(
            catalog = MediaCatalogEntity(
                tmdbId = id,
                mediaType = MediaType.MOVIE,
                title = title,
                posterUrl = null,
                releaseDate = "2008-05-02",
                productionStudio = "Marvel Studios",
                earthId = EarthId.EARTH_616,
                inUniverseYearStart = 2008,
                chronologicalSortKey = 10.0,
                narrativeMultiverseSortKey = 10.0,
                placementSource = PlacementSource.CURATED,
                placementReasoning = "Test",
                postCreditsCount = pcCount
            ),
            watchState = if (watched || midVerified || postVerified) {
                UserWatchStateEntity(
                    tmdbId = id,
                    isWatched = watched,
                    midCreditsWatched = midVerified,
                    postCreditsWatched = postVerified
                )
            } else {
                null
            }
        )

        // 0 watched -> Unstarted Arc, shields all milestones
        val unstartedApps = ironManCodex.appearanceTmdbIds.map { appEntry(it, it, watched = false) }
        val unstartedReport = MultiverseCodexCatalog.progressiveReport(ironManCodex, unstartedApps, spoilerShieldOn = true)
        assertTrue(unstartedReport.statusLine.startsWith("Unstarted Arc"))
        assertTrue(unstartedReport.isPartiallyShielded)
        assertTrue(unstartedReport.unlockedChapters.isEmpty())
        assertFalse(unstartedReport.visibleBio.contains("Time Heist"))
        assertFalse(unstartedReport.visibleBio.contains("Nano Gauntlet"))

        // Only Iron Man (2008) watched -> unlocks 2008 Mark I Awakening, strictly shields Endgame snap!
        val oneWatchedApps = ironManCodex.appearanceTmdbIds.map { id ->
            appEntry(id, if (id == "movie:1726") "Iron Man" else id, watched = id == "movie:1726")
        }
        val partialReport = MultiverseCodexCatalog.progressiveReport(ironManCodex, oneWatchedApps, spoilerShieldOn = true)
        assertTrue(partialReport.isPartiallyShielded)
        assertEquals(1, partialReport.unlockedChapters.size)
        assertEquals("2008 Mark I Awakening", partialReport.unlockedChapters.first().chapterTitle)
        assertTrue(partialReport.lockedChaptersCount >= 4)
        assertTrue(partialReport.visibleBio.contains("Afghanistan"))
        assertFalse("Partial watch must NOT leak Endgame Time-Heist", partialReport.visibleBio.contains("Time-Heist"))
        assertFalse("Partial watch must NOT leak Nano Gauntlet", partialReport.visibleBio.contains("Nano Gauntlet"))

        // Spoiler Shield toggled off ("Peek") or 100% complete -> unlocks full loreSummary
        val peekReport = MultiverseCodexCatalog.progressiveReport(ironManCodex, oneWatchedApps, spoilerShieldOn = false)
        assertFalse(peekReport.isPartiallyShielded)
        assertEquals(0, peekReport.lockedChaptersCount)
        assertTrue(peekReport.visibleBio.contains("Time Heist"))

        // Non-milestone entry partially watched -> still shields full loreSummary behind safe ledger
        val sentryCodex = MultiverseCodexCatalog.CODEX_ENTRIES.first { it.id == "sentry_bob_void" }
        val sentryPartialApps = listOf(
            appEntry("movie:986056", "Thunderbolts*", watched = true),
            appEntry("movie:1003596", "Avengers: Doomsday", watched = false),
            appEntry("movie:1003598", "Avengers: Secret Wars", watched = false)
        )
        val sentryPartialReport = MultiverseCodexCatalog.progressiveReport(sentryCodex, sentryPartialApps, spoilerShieldOn = true)
        assertTrue(sentryPartialReport.isPartiallyShielded)
        assertTrue(sentryPartialReport.visibleBio.contains("remain spoiler-shielded"))

        // Stinger Vault Payoff Tracker 2.0 classification & verification checks
        val f4Unverified = appEntry("movie:617126", "The Fantastic Four: First Steps", watched = true, pcCount = 2)
        val f4Analysis = MultiverseCodexCatalog.resolveStingerVaultAnalysis(f4Unverified, sentryPartialApps)
        assertEquals(com.multiverse.continuity.domain.lore.StingerPayoffStatus.PENDING_DOOMSDAY_CLIMAX, f4Analysis.status)
        assertTrue("movie:1003596" in f4Analysis.payoffTmdbIds)
        assertFalse(f4Analysis.isFullyVerifiedByViewer)

        val f4Verified = appEntry(
            "movie:617126",
            "The Fantastic Four: First Steps",
            watched = true,
            pcCount = 2,
            midVerified = true,
            postVerified = true
        )
        assertTrue(MultiverseCodexCatalog.resolveStingerVaultAnalysis(f4Verified, sentryPartialApps).isFullyVerifiedByViewer)

        val im1Verified = appEntry("movie:1726", "Iron Man", watched = true, pcCount = 1, midVerified = true, postVerified = false)
        val im1Analysis = MultiverseCodexCatalog.resolveStingerVaultAnalysis(im1Verified, oneWatchedApps)
        assertEquals(com.multiverse.continuity.domain.lore.StingerPayoffStatus.PAID_OFF, im1Analysis.status)
        assertTrue(im1Analysis.isFullyVerifiedByViewer)
    }

    @Test
    fun `Wave 7 Before You Press Play primer, rewatch-aware Time-Gap Refresher, NL Mood parser, NL Watchlist Builder, and Mastery Ranks work accurately`() = runTest {
        val stubGemini = object : GeminiInteractionsApiService {
            override suspend fun createInteraction(
                apiKey: String,
                apiRevision: String,
                body: CreateInteractionRequestDto
            ): InteractionResponseDto {
                error("Offline fallback expected when API key is null")
            }
        }
        val engine = WatcherContinuityEngine(
            geminiApi = stubGemini,
            apiKeyProvider = { null }
        )

        fun buildItem(
            id: String,
            title: String,
            mediaType: MediaType = MediaType.MOVIE,
            runtime: Int = 130,
            sortKey: Double = 10.0,
            watched: Boolean = false,
            watchedDate: String? = null,
            rewatches: List<String> = emptyList(),
            note: String = "",
            stingerHint: String = "",
            prereqs: List<String> = emptyList(),
            reasoning: String = "Core Multiverse thread"
        ) = TimelineEntryRelation(
            catalog = MediaCatalogEntity(
                tmdbId = id,
                mediaType = mediaType,
                title = title,
                posterUrl = null,
                releaseDate = "2026-05-01",
                productionStudio = "Marvel Studios",
                earthId = EarthId.EARTH_616,
                inUniverseYearStart = 2027,
                chronologicalSortKey = sortKey,
                narrativeMultiverseSortKey = sortKey,
                placementSource = PlacementSource.CURATED,
                placementReasoning = reasoning,
                runtimeMinutes = runtime,
                totalEpisodes = if (mediaType == MediaType.TV) 9 else 1,
                postCreditsCount = if (stingerHint.isNotBlank()) 2 else 0,
                postCreditsHint = stingerHint,
                prerequisiteTmdbIds = prereqs
            ),
            watchState = if (watched) {
                UserWatchStateEntity(
                    tmdbId = id,
                    isWatched = true,
                    watchedDate = watchedDate,
                    rewatchHistoryDates = rewatches,
                    continuityNotes = note
                )
            } else {
                null
            }
        )

        val thunderboltsWatchedStale = buildItem(
            id = "movie:986056",
            title = "Thunderbolts*",
            sortKey = 100.0,
            watched = true,
            watchedDate = "2026-03-01",
            note = "Bob & Yelena at Watchtower",
            stingerHint = "Watchtower satellite detects the Fantastic Four's ship entering Earth-616 orbit."
        )
        val f4RewatchedRecently = buildItem(
            id = "movie:617126",
            title = "The Fantastic Four: First Steps",
            sortKey = 110.0,
            watched = true,
            watchedDate = "2025-07-25",
            rewatches = listOf("2026-12-20"),
            stingerHint = "Sue Storm discovers Doctor Doom beside Franklin Richards."
        )
        val lokiUnwatched = buildItem(
            id = "tv:84958:s2",
            title = "Loki (Season 2)",
            mediaType = MediaType.TV,
            runtime = 280,
            sortKey = 90.0,
            watched = false,
            reasoning = "TVA Temporal Loom & multiverse Yggdrasil"
        )
        val bornAgainS1Stale = buildItem(
            id = "tv:202555:s1",
            title = "Daredevil: Born Again (Season 1)",
            mediaType = MediaType.TV,
            runtime = 405,
            sortKey = 115.0,
            watched = true,
            watchedDate = "2026-04-01",
            note = "Mayor Fisk martial law"
        )
        val bornAgainS2Upcoming = buildItem(
            id = "tv:202555:s2",
            title = "Daredevil: Born Again (Season 2)",
            mediaType = MediaType.TV,
            runtime = 360,
            sortKey = 120.0,
            watched = false,
            reasoning = "Daredevil & Punisher street-level Hell's Kitchen resistance"
        )
        val doomsdayTarget = buildItem(
            id = "movie:1003596",
            title = "Avengers: Doomsday",
            runtime = 160,
            sortKey = 150.0,
            watched = false,
            prereqs = listOf("movie:986056", "movie:617126", "tv:84958:s2"),
            reasoning = "Doctor Doom sparks the Multiverse Incursion climax"
        )

        val catalog = listOf(
            lokiUnwatched,
            thunderboltsWatchedStale,
            f4RewatchedRecently,
            bornAgainS1Stale,
            bornAgainS2Upcoming,
            doomsdayTarget
        )

        // 1. Wave 7 #1: Dedicated "Before You Press Play" 60s Primer
        val primer = engine.generateBeforeYouPressPlayPrimer(doomsdayTarget, catalog)
        assertTrue(primer.spoilerShieldActive)
        assertTrue(primer.answerMarkdown.contains("Watchtower satellite detects"))
        assertTrue(primer.answerMarkdown.contains("Bob & Yelena at Watchtower"))
        assertTrue(primer.answerMarkdown.contains("Loki (Season 2)")) // flags missing direct prereq
        assertTrue("movie:986056" in primer.citedTmdbIds)

        // 2. Wave 7 #3: Rewatch-aware Time-Gap Refresher (Direct Prereq + Same-Series TV Season)
        val today = java.time.LocalDate.of(2026, 12, 29)
        val gaps = WatcherContinuityEngine.detectTimeGapRefreshers(catalog, today = today, minGapDays = 180L)
        // Thunderbolts* (watched 2026-03-01 -> >300d) triggers for Doomsday, while F4 (rewatched 2026-12-20 -> 9d) does NOT!
        val doomsdayGap = gaps.first { it.upcomingEntry.catalog.tmdbId == "movie:1003596" }
        assertEquals("movie:986056", doomsdayGap.priorWatchedEntry.catalog.tmdbId)
        // Same-series Daredevil: Born Again S1 -> S2 also detected automatically!
        val ddGap = gaps.first { it.upcomingEntry.catalog.tmdbId == "tv:202555:s2" }
        assertEquals("tv:202555:s1", ddGap.priorWatchedEntry.catalog.tmdbId)
        val gapRecap = engine.generateTimeGapRefresher(doomsdayGap, catalog)
        assertTrue(gapRecap.answerMarkdown.contains("Bob & Yelena at Watchtower"))

        // 3. Wave 7 #4: Natural-Language Mood & Available-Time Parser + Recommender
        val parsedIntent = WatcherContinuityEngine.parseMoodAndRuntimePrompt(
            "I have 90 minutes and want street-level daredevil kingpin crime"
        )
        assertEquals(com.multiverse.continuity.domain.lore.WatcherMoodVibe.STREET_LEVEL, parsedIntent.mood)
        assertEquals(90, parsedIntent.maxMinutesBudget)
        val recs = WatcherContinuityEngine.recommendWithReasons(
            mood = parsedIntent.mood,
            maxMinutesBudget = parsedIntent.maxMinutesBudget,
            activeEntries = catalog
        )
        assertEquals("tv:202555:s2", recs.first().entry.catalog.tmdbId)
        assertTrue(recs.first().prereqsMet)

        // 4. Wave 7 #5: Multi-Codex Offline Q&A & Unwatched-Only NL Watchlist Builder
        val multiCodexReply = engine.askTheWatcher(
            userQuestion = "How do Doctor Doom and the Fantastic Four connect?",
            activeEntries = catalog,
            enforceSpoilerShield = true
        )
        assertTrue(multiCodexReply.title.contains("Fantastic Four") || multiCodexReply.title.contains("Doctor Doom"))
        assertTrue(multiCodexReply.suggestedFollowUps.isNotEmpty())

        val unwatchedDoomList = WatcherContinuityEngine.buildWatchlistFromNaturalPrompt(
            naturalPrompt = "Doctor Doom & Fantastic Four",
            activeEntries = catalog,
            unwatchedOnly = true
        )
        assertTrue("movie:1003596" in unwatchedDoomList.tmdbIds)
        assertFalse("Watched F4 must be excluded when unwatchedOnly=true", "movie:617126" in unwatchedDoomList.tmdbIds)

        // 5. Wave 7 #6: 6-Tier Quiz Mastery Progress
        val tierProgress = WatcherContinuityEngine.computeQuizMasteryProgress(uniqueMasteredCount = 8, bestStreak = 5)
        assertEquals("TVA Senior Continuity Analyst", tierProgress.currentTitle)
        assertEquals("Guardian of the Multiverse", tierProgress.nextTitle)
        assertTrue(tierProgress.progressFraction in 0.3f..0.4f)
    }

    @Test
    fun `Wave 8 ISO QR encoder, MCT2 bitset deep-links, MWL2 watchlist QR, and Family-Safe Watch-Party Picker 2_0 work end-to-end`() {
        val qrEncoder = com.multiverse.continuity.core.qr.QrCodeMatrixEncoder

        // 1. Verify ISO/IEC 18004 Annex C Format Info & Reed-Solomon reference vector ("HELLO WORLD")
        assertEquals(0x77C4, qrEncoder.computeFormatBits(0b01, 0))
        assertEquals(0x72F3, qrEncoder.computeFormatBits(0b01, 1))
        assertEquals(0x6976, qrEncoder.computeFormatBits(0b01, 7))

        val helloWorldCw = intArrayOf(32, 91, 11, 120, 209, 114, 220, 77, 67, 64, 236, 17, 236, 17, 236, 17)
        val ec = qrEncoder.reedSolomonComputeRemainder(helloWorldCw, qrEncoder.reedSolomonComputeDivisor(10))
        assertEquals(
            listOf(196, 35, 39, 119, 235, 215, 231, 226, 93, 23),
            ec.toList()
        )

        // 2. Verify CanonicalSeedQrIndex matches 100% of multiverse_seed.json
        val seedFile = listOf(
            File("src/main/assets/multiverse_seed.json"),
            File("app/src/main/assets/multiverse_seed.json")
        ).first { it.exists() }
        val root = Json.parseToJsonElement(seedFile.readText()).jsonObject
        val seedItems = root.getValue("items").jsonArray
        val seedIds = seedItems.map { it.jsonObject.getValue("tmdbId").jsonPrimitive.content }.sorted()
        assertTrue(
            "Seed JSON must contain 100% of frozen v1 QR bitset IDs",
            seedIds.containsAll(com.multiverse.continuity.core.qr.CanonicalSeedQrIndex.SEED_TMDB_IDS)
        )

        // 3. Verify compact MCT2 Co-Watch Pairing Code + multiverse://cowatch deep-link QR round-trip
        val watchedSample = com.multiverse.continuity.core.qr.CanonicalSeedQrIndex.SEED_TMDB_IDS
            .filterIndexed { index, _ -> index % 2 == 0 }
        val compactCode = com.multiverse.continuity.data.repository.WatchStateBackupManager
            .encodeCoWatchPairingCode(watchedSample)
        assertTrue("Expected MCT2: prefix, got $compactCode", compactCode.startsWith("MCT2:"))
        assertTrue("Pure seed bitset MCT2 code should be <= 38 chars (was ${compactCode.length})", compactCode.length <= 38)

        val coWatchDeepLink = com.multiverse.continuity.data.repository.WatchStateBackupManager
            .buildCoWatchDeepLink(compactCode)
        val coWatchQr = qrEncoder.encode(coWatchDeepLink)
        assertEquals(17 + 4 * coWatchQr.version, coWatchQr.size)
        // Verify 7x7 Finder corners & fixed Dark Module
        assertTrue(coWatchQr.get(0, 0) && coWatchQr.get(3, 3) && coWatchQr.get(6, 6))
        assertTrue(coWatchQr.get(coWatchQr.size - 1, 0) && coWatchQr.get(0, coWatchQr.size - 1))
        assertTrue(coWatchQr.get(8, coWatchQr.size - 8))
        assertEquals(coWatchDeepLink, qrEncoder.decodeByteModeForVerification(coWatchQr))
        assertEquals(
            watchedSample.toSet(),
            com.multiverse.continuity.data.repository.WatchStateBackupManager.decodeCoWatchPairingCode(coWatchDeepLink)
        )

        // Verify MCT2 hybrid bitset + non-seed TMDB extra IDs round-trip seamlessly
        val withExtras = watchedSample + listOf("movie:999888", "tv:777666:s1")
        val hybridCode = com.multiverse.continuity.data.repository.WatchStateBackupManager
            .encodeCoWatchPairingCode(withExtras)
        assertEquals(
            withExtras.toSet(),
            com.multiverse.continuity.data.repository.WatchStateBackupManager.decodeCoWatchPairingCode(hybridCode)
        )

        // 4. Verify compact MWL2 Watchlist Share Code + multi-block Version 7+ QR round-trip
        val sharedWatchlist = com.multiverse.continuity.data.local.entity.CustomWatchlistEntity(
            listId = "wl_doomsday_party",
            name = "Doomsday Living-Room Marathon",
            description = "Ordered incursion & Earth-828 prep list",
            tmdbIds = listOf(
                "tv:84958:s1", "tv:84958:s2", "movie:533535", "movie:986056",
                "movie:617126", "movie:969681", "movie:1003596", "movie:1003598", "movie:999888"
            ),
            createdAtEpochMs = 1_767_000_000_000L
        )
        val wlCode = com.multiverse.continuity.data.repository.WatchStateBackupManager
            .encodeCustomWatchlistShareCode(sharedWatchlist)
        assertTrue(wlCode.startsWith("MWL2:"))
        val wlDeepLink = com.multiverse.continuity.data.repository.WatchStateBackupManager
            .buildWatchlistDeepLink(wlCode)
        val wlQr = qrEncoder.encode(wlDeepLink)
        assertEquals(wlDeepLink, qrEncoder.decodeByteModeForVerification(wlQr))
        val decodedWl = com.multiverse.continuity.data.repository.WatchStateBackupManager
            .decodeCustomWatchlistShareCode(wlDeepLink)
        assertEquals(sharedWatchlist.name, decodedWl.name)
        assertEquals(sharedWatchlist.description, decodedWl.description)
        assertEquals(sharedWatchlist.tmdbIds, decodedWl.tmdbIds)

        // 5. Verify all 5 audited mature content IDs in ContentAdvisoryCatalog & Family-Safe Watch-Party Picker
        fun makeEntry(id: String, title: String, mediaType: MediaType, mins: Int) = TimelineEntryRelation(
            catalog = MediaCatalogEntity(
                tmdbId = id,
                mediaType = mediaType,
                title = title,
                posterUrl = null,
                releaseDate = "2025-10-01",
                productionStudio = "Marvel",
                earthId = EarthId.EARTH_616,
                inUniverseYearStart = 2025,
                chronologicalSortKey = 10.0,
                narrativeMultiverseSortKey = 10.0,
                placementSource = PlacementSource.CURATED,
                placementReasoning = "Street-level Daredevil & Spider-Man test",
                runtimeMinutes = mins
            ),
            watchState = null
        )

        val punisher89 = makeEntry("movie:8867", "The Punisher (1989)", MediaType.MOVIE, 89)
        val zombies = makeEntry("tv:138504:s1", "Marvel Zombies", MediaType.TV, 120)
        val modok = makeEntry("tv:93289:s1", "Marvel's M.O.D.O.K.", MediaType.TV, 220)
        val hitMonkey = makeEntry("tv:93288:s1", "Marvel's Hit-Monkey", MediaType.TV, 220)
        val helstrom = makeEntry("tv:88987:s1", "Helstrom", MediaType.TV, 480)
        val spidey = makeEntry("movie:969681", "Spider-Man: Brand New Day", MediaType.MOVIE, 130)

        listOf(punisher89, zombies, modok, hitMonkey, helstrom).forEach { matureItem ->
            assertTrue(
                "Expected ${matureItem.catalog.tmdbId} (${matureItem.catalog.title}) to be mature restricted",
                com.multiverse.continuity.core.model.ContentAdvisoryCatalog.isMatureRestricted(matureItem.catalog)
            )
        }
        assertFalse(com.multiverse.continuity.core.model.ContentAdvisoryCatalog.isMatureRestricted(spidey.catalog))

        val familyFiltered = com.multiverse.continuity.data.repository.WatchStateBackupManager
            .filterWatchPartyCandidates(
                togetherQueue = listOf(punisher89, zombies, spidey),
                budget = com.multiverse.continuity.data.repository.WatchPartyTimeBudget.MOVIE_NIGHT,
                vibe = com.multiverse.continuity.domain.lore.WatcherMoodVibe.STREET_LEVEL,
                familySafeOnly = true
            )
        assertEquals(listOf("movie:969681"), familyFiltered.map { it.catalog.tmdbId })

        // 6. Verify Wave 7+ TTS Markdown Sanitizer strips bullets & bold markers cleanly
        val spoken = com.multiverse.continuity.ui.components.WatcherSpeechNarrator.sanitizeMarkdownForSpeech(
            title = "60s Primer: Thunderbolts*",
            markdownBody = "• **Continuity Slot**: Follows **Black Widow** → *Brave New World* ✓"
        )
        assertFalse(spoken.contains("**"))
        assertFalse(spoken.contains("•"))
        assertTrue(spoken.startsWith("60s Primer: Thunderbolts*."))
    }

    @Test
    fun `Wave 9 velocity deadline forecast, pace simulator, composer affinity, phase sparkline, runtime heatmap, stinger audit, and 25-medal closest-next validate accurately`() {
        val candidates = listOf(
            File("src/main/assets/multiverse_seed.json"),
            File("app/src/main/assets/multiverse_seed.json")
        )
        val seedFile = candidates.firstOrNull { it.exists() }
        assertTrue("Expected multiverse_seed.json to exist", seedFile != null)

        val root = Json.parseToJsonElement(seedFile!!.readText()).jsonObject
        val seedEntries = root.getValue("items").jsonArray.map { obj ->
            val j = obj.jsonObject
            val id = j.getValue("tmdbId").jsonPrimitive.content
            val title = j.getValue("title").jsonPrimitive.content
            val releaseDate = j["releaseDate"]?.jsonPrimitive?.content ?: "2026-01-01"
            val studio = j["productionStudio"]?.jsonPrimitive?.content ?: "Marvel Studios"
            val runtime = j["runtimeMinutes"]?.jsonPrimitive?.content?.toIntOrNull() ?: 120
            val postCredits = j["postCreditsCount"]?.jsonPrimitive?.content?.toIntOrNull() ?: 0
            val prereqs = j["prerequisiteTmdbIds"]?.jsonArray
                ?.map { it.jsonPrimitive.content }
                .orEmpty()
            val sagaName = j["sagaName"]?.jsonPrimitive?.content ?: "Multiverse Saga"

            val watchState = when (id) {
                "movie:1726" -> UserWatchStateEntity(
                    tmdbId = id,
                    isWatched = true,
                    watchedDate = "2026-12-10",
                    personalRating = 4.5f,
                    midCreditsWatched = true
                )
                "movie:24428" -> UserWatchStateEntity(
                    tmdbId = id,
                    isWatched = true,
                    watchedDate = "2026-12-11",
                    personalRating = 5.0f,
                    midCreditsWatched = false, // intentionally unverified stinger!
                    postCreditsWatched = false
                )
                "movie:299536" -> UserWatchStateEntity(
                    tmdbId = id,
                    isWatched = true,
                    watchedDate = "2026-12-12",
                    rewatchCount = 1,
                    rewatchHistoryDates = listOf("2026-12-12"),
                    personalRating = 5.0f,
                    midCreditsWatched = true
                )
                "movie:617126" -> UserWatchStateEntity(
                    tmdbId = id,
                    isWatched = true,
                    watchedDate = "2026-12-13",
                    personalRating = 4.5f,
                    midCreditsWatched = true,
                    postCreditsWatched = true
                )
                else -> null
            }

            TimelineEntryRelation(
                catalog = MediaCatalogEntity(
                    tmdbId = id,
                    mediaType = MediaType.MOVIE,
                    title = title,
                    posterUrl = null,
                    releaseDate = releaseDate,
                    productionStudio = studio,
                    earthId = EarthId.EARTH_616,
                    inUniverseYearStart = 2026,
                    chronologicalSortKey = 10.0,
                    narrativeMultiverseSortKey = 10.0,
                    placementSource = PlacementSource.CURATED,
                    placementReasoning = "Wave 9 test",
                    runtimeMinutes = runtime,
                    postCreditsCount = postCredits,
                    prerequisiteTmdbIds = prereqs,
                    sagaName = sagaName
                ),
                watchState = watchState
            )
        }

        val calc = com.multiverse.continuity.ui.stats.MultiverseAnalyticsCalculator
        val refToday = java.time.LocalDate.of(2026, 12, 15)

        // 1. Velocity forecast + Doomsday/Secret Wars deadline pace + Interactive Pace Simulator
        val velocity = calc.computeVelocityForecast(seedEntries, today = refToday)
        assertEquals(4, velocity.activeDaysLast30)
        assertTrue(velocity.blocksLast30Days >= 5) // 4 first-watches + 1 rewatch on Dec 12
        assertTrue(velocity.weeklyHoursPace > 0f)
        assertTrue(velocity.secretWarsPrereqMinutesLeft >= 0)

        val simProjection = calc.projectCompletionForWeeklyHours(
            remainingMinutes = 1200, // 20 hours left
            weeklyHoursTarget = 10f, // 10 hours/week -> 14 days
            today = refToday
        )
        assertEquals(14, simProjection?.first)
        assertEquals(refToday.plusDays(14), simProjection?.second)

        // 2. Creator & Composer Affinity Rankings 2.0
        val allCreators = calc.computeCreatorAffinity(
            seedEntries,
            com.multiverse.continuity.ui.stats.CreatorRoleCategory.ALL
        )
        assertTrue("Expected >= 25 curated creators across directors, showrunners, and composers", allCreators.size >= 25)
        val composersOnly = calc.computeCreatorAffinity(
            seedEntries,
            com.multiverse.continuity.ui.stats.CreatorRoleCategory.COMPOSERS
        )
        assertTrue("Expected >= 8 curated Marvel composers", composersOnly.size >= 8)
        val silvestri = composersOnly.first { it.creatorName == "Alan Silvestri" }
        assertTrue(silvestri.watchedCount >= 2)
        assertEquals(5.0f, silvestri.averageRating ?: 0f, 0.01f)

        // 3. Phase & Era Sparkline 2.0
        val phaseSparkline = calc.computePhaseEraRatingSparkline(seedEntries)
        assertTrue(phaseSparkline.size >= 3)
        val ph1 = phaseSparkline.first { it.shortLabel == "Ph 1" }
        assertEquals("The Avengers", ph1.topRatedTitle)

        // 4. 84-Day Runtime Heatmap & Active Day Streak
        val heatmap = calc.computeDailyRuntimeHeatmap(seedEntries, today = refToday)
        assertEquals(84, heatmap.cells.size)
        assertEquals(4, heatmap.activeDaysLast84)
        assertEquals(4, heatmap.longestActiveDayStreak)
        assertEquals(java.time.LocalDate.of(2026, 12, 12), heatmap.busiestDayDate)
        assertTrue(heatmap.busiestDayMinutes >= 240) // Infinity War watched + rewatched on Dec 12

        // 5. Saga Stinger Matrix & Unverified Watched Stinger Audit
        val stingerMatrix = calc.computeSagaStingerCompletionMatrix(seedEntries)
        assertTrue(stingerMatrix.isNotEmpty())
        val unverified = calc.findWatchedWithUnverifiedStingers(seedEntries)
        assertTrue("The Avengers (movie:24428) was watched with unchecked stingers", unverified.any { it.catalog.tmdbId == "movie:24428" })
        assertFalse("Fantastic Four: First Steps had both stingers verified", unverified.any { it.catalog.tmdbId == "movie:617126" })

        // 6. 25-Medal Tiered Achievement Vault & Closest Next Medal Spotlight
        val medals = calc.computeTieredAchievements(seedEntries)
        assertEquals(25, medals.size)
        val closest = calc.findClosestNextAchievement(medals)
        assertTrue(closest != null && closest.tier != com.multiverse.continuity.ui.stats.MedalTier.GOLD)
    }

    @Test
    fun `Wave 10 184-entry comic source pointers, collector disc shelf analytics, 7 Multiverse palettes, official trailer and featurette links, and custom webisode slotting validate accurately`() {
        val candidates = listOf(
            File("src/main/assets/multiverse_seed.json"),
            File("app/src/main/assets/multiverse_seed.json")
        )
        val seedFile = candidates.firstOrNull { it.exists() }
        assertTrue("Expected multiverse_seed.json to exist", seedFile != null)

        val root = Json.parseToJsonElement(seedFile!!.readText()).jsonObject
        val items = root.getValue("items").jsonArray

        // 1. Verify all 184 catalog entries resolve to an explicit curated Marvel Comics source-run pointer
        val entities = items.mapIndexed { idx, obj ->
            val j = obj.jsonObject
            val id = j.getValue("tmdbId").jsonPrimitive.content
            val title = j.getValue("title").jsonPrimitive.content
            val rawType = j["mediaType"]?.jsonPrimitive?.content ?: "MOVIE"
            val mType = runCatching { MediaType.valueOf(rawType) }.getOrDefault(MediaType.MOVIE)
            val narKey = j["narrativeMultiverseSortKey"]?.jsonPrimitive?.content?.toDoubleOrNull()
                ?: (idx + 1).toDouble()
            MediaCatalogEntity(
                tmdbId = id,
                mediaType = mType,
                title = title,
                posterUrl = null,
                releaseDate = j["releaseDate"]?.jsonPrimitive?.content ?: "2026-01-01",
                productionStudio = j["productionStudio"]?.jsonPrimitive?.content ?: "Marvel Studios",
                earthId = EarthId.EARTH_616,
                inUniverseYearStart = 2026,
                chronologicalSortKey = narKey,
                narrativeMultiverseSortKey = narKey,
                placementSource = PlacementSource.CURATED,
                placementReasoning = "Wave 10 test"
            )
        }
        assertTrue("Expected >= 199 seed entries after Wave 16 expansion, got ${entities.size}", entities.size >= 199)

        for (cat in entities) {
            val ptr = com.multiverse.continuity.core.model.ContentAdvisoryCatalog.comicSourcePointerFor(cat)
            assertTrue("Blank storylineTitle for ${cat.tmdbId}", ptr.storylineTitle.isNotBlank())
            assertTrue("Blank keyIssues for ${cat.tmdbId}", ptr.keyIssues.isNotBlank())
            assertFalse(
                "Expected specific comic creator attribution (not fallback) for ${cat.tmdbId} (${cat.title})",
                ptr.creators == "Marvel Bullpen Creators"
            )
            assertTrue(ptr.marvelUnlimitedUrl.startsWith("https://www.marvel.com/search"))
        }

        // 2. Verify Trailer & Featurette URL builders strip split-season episode labels cleanly
        val shieldSplit = entities.first { it.tmdbId == "tv:1403:s1" }
        val trailerUrl = com.multiverse.continuity.core.model.ContentAdvisoryCatalog.officialTrailerUrl(shieldSplit)
        val featuretteUrl = com.multiverse.continuity.core.model.ContentAdvisoryCatalog.officialFeaturetteUrl(shieldSplit)
        assertTrue(trailerUrl.startsWith("https://www.youtube.com/results?search_query="))
        assertTrue(featuretteUrl.contains("Featurette"))
        assertFalse("Split label should be stripped from YouTube trailer query", trailerUrl.contains("Centipede"))

        // 3. Verify Physical & Digital Collector Shelf Summary & Disc Wishlist
        val collectorEntries = listOf(
            TimelineEntryRelation(
                catalog = entities.first { it.tmdbId == "movie:1726" },
                watchState = UserWatchStateEntity(
                    tmdbId = "movie:1726",
                    isWatched = true,
                    personalRating = 4.5f,
                    ownedFormats = listOf("4K UHD", "Steelbook")
                )
            ),
            TimelineEntryRelation(
                catalog = entities.first { it.tmdbId == "movie:100402" },
                watchState = UserWatchStateEntity(
                    tmdbId = "movie:100402",
                    isWatched = true,
                    personalRating = 5.0f,
                    ownedFormats = listOf("Digital") // watched + digital only -> appears in physical disc wishlist!
                )
            ),
            TimelineEntryRelation(
                catalog = entities.first { it.tmdbId == "movie:24428" },
                watchState = UserWatchStateEntity(
                    tmdbId = "movie:24428",
                    isWatched = true,
                    personalRating = 4.0f,
                    ownedFormats = emptyList() // watched + unowned -> appears in physical disc wishlist!
                )
            )
        )
        val collector = com.multiverse.continuity.ui.stats.MultiverseAnalyticsCalculator
            .computeCollectorLibrarySummary(collectorEntries)
        assertEquals(2, collector.totalOwnedTitles)
        assertEquals(1, collector.physicalDiscTitles)
        assertEquals(1, collector.fourKUhdCount)
        assertEquals(1, collector.steelbookCount)
        assertEquals(1, collector.digitalVodCount)
        assertEquals(
            listOf("movie:100402", "movie:24428"),
            collector.watchedMoviesMissingPhysicalDisc.map { it.catalog.tmdbId }
        )

        // 4. Verify 8 Multiverse Theme Palettes (defaulting to DISNEY_PLUS_NAVY) + High-Contrast Accessibility default
        val palettes = com.multiverse.continuity.data.preferences.MultiverseThemePalette.entries
        assertEquals(8, palettes.size)
        assertTrue(palettes.any { it.name == "DISNEY_PLUS_NAVY" })
        assertTrue(palettes.any { it.name == "WAKANDA_VIBRANIUM" })
        assertTrue(palettes.any { it.name == "DOOM_LATVERIA" })
        val defaultSettings = com.multiverse.continuity.data.preferences.AppSettingsSnapshot()
        assertEquals(
            com.multiverse.continuity.data.preferences.MultiverseThemePalette.DISNEY_PLUS_NAVY,
            defaultSettings.themePalette
        )
        assertFalse(defaultSettings.highContrastAccessibility)

        // 5. Verify Custom Webisode Fractional Slotting strictly precedes target anchor (WHIH S1 before Ant-Man)
        val ordered = entities.sortedBy { it.narrativeMultiverseSortKey }
        val antManIdx = ordered.indexOfFirst { it.tmdbId == "movie:102899" }
        assertTrue(antManIdx > 0)
        val prevKey = ordered[antManIdx - 1].narrativeMultiverseSortKey
        val antManKey = ordered[antManIdx].narrativeMultiverseSortKey
        val whihKey = com.multiverse.continuity.core.model.FractionalSortCalculator.between(prevKey, antManKey)
        assertTrue(whihKey > prevKey && whihKey < antManKey)
    }

    @Test
    fun `Wave 11 omni-search across 6 domains, quick view preset persistence, snooze queue routing, on-deck priority queue, deep episode keyword search, and whole-series split progress validate accurately`() {
        val candidates = listOf(
            File("src/main/assets/multiverse_seed.json"),
            File("app/src/main/assets/multiverse_seed.json")
        )
        val seedFile = candidates.firstOrNull { it.exists() }
        assertTrue("Expected multiverse_seed.json to exist", seedFile != null)

        val root = Json.parseToJsonElement(seedFile!!.readText()).jsonObject
        val items = root.getValue("items").jsonArray

        val catalogRelations = items.mapIndexed { idx, obj ->
            val j = obj.jsonObject
            val id = j.getValue("tmdbId").jsonPrimitive.content
            val title = j.getValue("title").jsonPrimitive.content
            val rawType = j["mediaType"]?.jsonPrimitive?.content ?: "MOVIE"
            val mType = runCatching { MediaType.valueOf(rawType) }.getOrDefault(MediaType.MOVIE)
            val narKey = j["narrativeMultiverseSortKey"]?.jsonPrimitive?.content?.toDoubleOrNull()
                ?: (idx + 1).toDouble()
            val totalEps = j["totalEpisodes"]?.jsonPrimitive?.content?.toIntOrNull() ?: 1
            val postCredits = j["postCreditsCount"]?.jsonPrimitive?.content?.toIntOrNull() ?: 0
            val hint = j["postCreditsHint"]?.jsonPrimitive?.content ?: ""
            val epLabel = j["episodeRangeLabel"]?.jsonPrimitive?.content ?: ""
            val parentSeries = j["parentSeriesTmdbId"]?.jsonPrimitive?.content?.toIntOrNull()
            val seasonNum = j["seasonNumber"]?.jsonPrimitive?.content?.toIntOrNull()

            val entity = MediaCatalogEntity(
                tmdbId = id,
                mediaType = mType,
                title = title,
                posterUrl = null,
                releaseDate = j["releaseDate"]?.jsonPrimitive?.content ?: "2026-01-01",
                productionStudio = j["productionStudio"]?.jsonPrimitive?.content ?: "Marvel Studios",
                earthId = EarthId.EARTH_616,
                inUniverseYearStart = 2026,
                chronologicalSortKey = narKey,
                narrativeMultiverseSortKey = narKey,
                placementSource = PlacementSource.CURATED,
                placementReasoning = "Wave 11 test",
                totalEpisodes = totalEps,
                episodeRangeLabel = epLabel,
                parentSeriesTmdbId = parentSeries,
                seasonNumber = seasonNum,
                postCreditsCount = postCredits,
                postCreditsHint = hint
            )

            // Mark AoS S1 Eps 1-7 (7 eps) watched and attach a personal episode note on Loki S1E5
            val ws = when (id) {
                "tv:1403:s1" -> UserWatchStateEntity(
                    tmdbId = id,
                    isWatched = true,
                    watchedEpisodesCount = totalEps,
                    checkedEpisodeNumbers = (1..totalEps).toList()
                )
                "tv:1403:s1:e8-16" -> UserWatchStateEntity(
                    tmdbId = id,
                    isWatched = false,
                    watchedEpisodesCount = 4,
                    checkedEpisodeNumbers = listOf(8, 9, 10, 11)
                )
                "tv:84958:s1" -> UserWatchStateEntity(
                    tmdbId = id,
                    isWatched = false,
                    watchedEpisodesCount = 2,
                    episodeNotesJson = """{"5":"Alioth & Classic Loki Glorious Purpose cameo!"}"""
                )
                else -> null
            }
            TimelineEntryRelation(catalog = entity, watchState = ws)
        }.sortedBy { it.effectiveNarrativeSortKey }

        val engine = com.multiverse.continuity.domain.continuity.SmartQueueAndSearchEngine

        // 1. Unified Whole-Series Progress across interleaved split blocks (Agents of S.H.I.E.L.D. = 1403)
        val wholeSeriesMap = engine.computeWholeSeriesProgress(catalogRelations)
        val aosSummary = wholeSeriesMap[1403]
        assertTrue("Expected Agents of S.H.I.E.L.D. multi-block split summary", aosSummary != null && aosSummary.isMultiBlockSplit)
        assertTrue(aosSummary!!.totalBlocks >= 10)
        assertEquals(11, aosSummary.watchedEpisodesTotal) // 7 watched in block 1 + 4 in block 2
        assertEquals(136, aosSummary.totalEpisodesAcrossBlocks)

        // Single-season WandaVision (85271) should NOT flag as a multi-block split
        val wandaSummary = wholeSeriesMap[85271]
        assertTrue(wandaSummary != null && !wandaSummary.isMultiBlockSplit)

        // 2. Deep Episode Keyword Search & Personal Episode Note Search
        val turnHits = engine.searchEpisodesAcrossCatalog(catalogRelations, "Turn, Turn, Turn")
        assertTrue(turnHits.isNotEmpty())
        assertEquals("tv:1403:s1:e17-22", turnHits.first().blockTmdbId)
        assertEquals(17, turnHits.first().episodeNumber)

        val genoshaHits = engine.searchEpisodesAcrossCatalog(catalogRelations, "Genosha")
        assertTrue(genoshaHits.any { it.seriesTmdbId == 138502 && it.episodeNumber == 5 })

        val noteHits = engine.searchEpisodesAcrossCatalog(catalogRelations, "Alioth")
        assertTrue(noteHits.any { it.blockTmdbId == "tv:84958:s1" && it.episodeNumber == 5 })

        // 3. Universal Cross-Tab Omni-Search + Spoiler-Guarded Stingers
        val savedThreads = listOf(
            com.multiverse.continuity.data.local.entity.SavedWatcherThreadEntity(
                threadId = "t1",
                question = "How does the Darkhold connect AoS and WandaVision?",
                headline = "Darkhold Mystic Lineage Briefing",
                answerMarkdown = "Agatha Harkness and Aida both read from the Darkhold.",
                isPoweredByGemini = false,
                createdAtEpochMs = 1000L,
                isPinned = true
            )
        )
        val darkholdOmni = engine.executeOmniSearch("Darkhold", catalogRelations, savedThreads)
        assertTrue(darkholdOmni.any { it.category == com.multiverse.continuity.domain.continuity.OmniSearchCategory.CODEX })
        assertTrue(darkholdOmni.any { it.category == com.multiverse.continuity.domain.continuity.OmniSearchCategory.WATCHER_RETCONS })

        val epOmni = engine.executeOmniSearch("Turn, Turn, Turn", catalogRelations, savedThreads)
        val epHit = epOmni.firstOrNull { it.category == com.multiverse.continuity.domain.continuity.OmniSearchCategory.EPISODES }
        assertTrue(epHit != null && epHit.targetTmdbId == "tv:1403:s1:e17-22" && epHit.targetEpisodeNumber == 17)

        val russoOmni = engine.executeOmniSearch("Russo", catalogRelations, savedThreads)
        assertTrue(russoOmni.any { it.category == com.multiverse.continuity.domain.continuity.OmniSearchCategory.PEOPLE })

        // Verify unwatched stingers never leak secret postCreditsHint text in Omni-Search
        val thunderboltsUnwatched = engine.executeOmniSearch("Thunderbolts", catalogRelations, savedThreads)
        val stingerUnwatched = thunderboltsUnwatched.firstOrNull {
            it.category == com.multiverse.continuity.domain.continuity.OmniSearchCategory.STINGERS
        }
        assertTrue(stingerUnwatched != null && stingerUnwatched.subtitle.contains("Spoiler-shielded"))

        // 4. Snooze Series / Defer Branch Smart Queue Control
        val nowMs = 1_800_000_000_000L
        val firstUnwatched = engine.resolveEffectiveUpNext(catalogRelations, emptyList())
        assertTrue(firstUnwatched != null)
        val firstOrg = MarvelOrganization.fromCatalog(firstUnwatched!!.catalog)

        // Snoozing firstUnwatched entry advances Up Next cleanly without marking it watched!
        val entryRule = engine.buildEntrySnoozeRule(firstUnwatched.catalog, 30, nowMs)
        val secondUpNext = engine.resolveEffectiveUpNext(catalogRelations, listOf(entryRule))
        assertTrue(secondUpNext != null && secondUpNext.catalog.tmdbId != firstUnwatched.catalog.tmdbId)
        assertFalse(firstUnwatched.isWatched)

        // Snoozing an entire studio branch skips every unwatched entry in that organization
        val orgRule = engine.buildOrganizationSnoozeRule(firstOrg, 30, nowMs)
        val afterBranchSnooze = engine.resolveEffectiveUpNext(catalogRelations, listOf(orgRule))
        assertTrue(
            afterBranchSnooze != null &&
                MarvelOrganization.fromCatalog(afterBranchSnooze.catalog) != firstOrg
        )

        // Expired snooze rule drops out automatically
        val expiredJson = engine.encodeSnoozeRules(
            listOf(entryRule.copy(expiresAtEpochMs = nowMs - 1000L))
        )
        assertTrue(engine.parseActiveSnoozeRules(expiredJson, nowMs).isEmpty())

        // 5. Quick View Presets JSON Round-Trip & Pinned "On Deck" Priority Queue (Max 5)
        val customPreset = com.multiverse.continuity.domain.continuity.TimelineQuickViewPreset(
            id = "custom_1",
            name = "My 4K Mutant Run",
            viewModeName = "STRICT_CHRONOLOGICAL",
            filterModeName = "UNWATCHED",
            earthIdName = EarthId.EARTH_10005.name,
            isBuiltIn = false
        )
        val encodedPresets = engine.encodeCustomQuickViewPresets(engine.BUILT_IN_QUICK_VIEWS + customPreset)
        val mergedPresets = engine.mergeQuickViewPresets(encodedPresets)
        assertEquals(engine.BUILT_IN_QUICK_VIEWS.size + 1, mergedPresets.size)
        assertEquals(EarthId.EARTH_10005, mergedPresets.last().resolvedEarthFilter)

        val onDeck = engine.resolveOnDeckEntries(
            catalogRelations,
            listOf("movie:1003596", "movie:1003598", "movie:1003596", "movie:617126", "movie:969681", "movie:986056", "movie:533535")
        )
        assertEquals(5, onDeck.size) // Deduplicated + capped at 5 in exact pinned order
        assertEquals("movie:1003596", onDeck.first().catalog.tmdbId)
    }

    @Test
    fun `Wave 12 Scene Flashback Maps, Cameo Radar, Relic Custody, World-Building Index, Musical Leitmotifs and 3-Tier SpoilerShieldLevel work accurately`() {
        val seedFile = listOf(
            File("src/main/assets/multiverse_seed.json"),
            File("app/src/main/assets/multiverse_seed.json")
        ).first { it.exists() }
        val jsonCodec = Json { ignoreUnknownKeys = true }
        val root = Json.parseToJsonElement(seedFile.readText()).jsonObject
        val items = root.getValue("items").jsonArray.map {
            jsonCodec.decodeFromJsonElement(MediaCatalogEntity.serializer(), it)
        }
        val seedIds = items.mapTo(HashSet()) { it.tmdbId }

        val micro = com.multiverse.continuity.domain.lore.MicroChronologyCatalog
        val wb = com.multiverse.continuity.domain.lore.WorldBuildingAndCameoCatalog

        // 1. Validate 100% of tmdbIds across all Wave 12 catalogs exist in multiverse_seed.json
        assertTrue("Expected at least 12 films in SCENE_FLASHBACK_MAP", micro.SCENE_FLASHBACK_MAP.size >= 12)
        for (breakdown in micro.SCENE_FLASHBACK_MAP) {
            assertTrue("Unknown film in SCENE_FLASHBACK_MAP: ${breakdown.tmdbId}", breakdown.tmdbId in seedIds)
            assertTrue("Segments must not be empty for ${breakdown.filmTitle}", breakdown.segments.isNotEmpty())
        }
        assertTrue(micro.sceneBreakdownFor("movie:299534")?.segments?.size ?: 0 >= 7) // Endgame Time Heist

        assertTrue("Expected at least 20 Multiverse Variant Cameos", wb.CAMEO_RADAR.size >= 20)
        assertEquals(wb.CAMEO_RADAR.size, wb.CAMEO_RADAR.map { it.id }.toSet().size)
        for (cameo in wb.CAMEO_RADAR) {
            assertTrue("Unknown appearingInTmdbId ${cameo.appearingInTmdbId}", cameo.appearingInTmdbId in seedIds)
            cameo.priorAppearanceTmdbId?.let { priorId ->
                assertTrue("Unknown priorAppearanceTmdbId $priorId", priorId in seedIds)
            }
        }

        assertTrue("Expected at least 9 Relic Custody Timelines", wb.RELIC_CUSTODY_TIMELINES.size >= 9)
        for (relic in wb.RELIC_CUSTODY_TIMELINES) {
            assertTrue(relic.steps.size >= 3)
            for (step in relic.steps) {
                assertTrue("Unknown relic step tmdbId ${step.tmdbId}", step.tmdbId in seedIds)
            }
        }

        assertTrue("Expected at least 44 Stan Lee & Comic Creator Cameos", wb.STAN_LEE_AND_CREATOR_CAMEOS.size >= 44)
        assertEquals(wb.STAN_LEE_AND_CREATOR_CAMEOS.size, wb.STAN_LEE_AND_CREATOR_CAMEOS.map { it.id }.toSet().size)
        for (cc in wb.STAN_LEE_AND_CREATOR_CAMEOS) {
            assertTrue("Unknown creator cameo tmdbId ${cc.tmdbId}", cc.tmdbId in seedIds)
        }

        assertTrue("Expected at least 10 Mega-Corp & World-Building Threads", wb.WORLD_BUILDING_INDEX.size >= 10)
        for (thread in wb.WORLD_BUILDING_INDEX) {
            assertTrue(thread.appearanceTmdbIds.size >= 4)
            for (id in thread.appearanceTmdbIds) {
                assertTrue("Unknown world-building tmdbId $id", id in seedIds)
            }
        }

        assertTrue("Expected at least 20 Musical Leitmotifs", wb.MUSICAL_LEITMOTIFS.size >= 20)
        for (motif in wb.MUSICAL_LEITMOTIFS) {
            assertTrue("Unknown leitmotif tmdbId ${motif.tmdbId}", motif.tmdbId in seedIds)
        }

        // 2. Validate 3-Tier SpoilerShieldLevel policy
        val strict = com.multiverse.continuity.data.preferences.SpoilerShieldLevel.STRICT_FIRST_WATCH
        val synopsisSafe = com.multiverse.continuity.data.preferences.SpoilerShieldLevel.SYNOPSIS_SAFE
        val rewatcherOpen = com.multiverse.continuity.data.preferences.SpoilerShieldLevel.REWATCHER_OPEN

        assertFalse(strict.shouldRevealEpisodeSynopsis(isEpisodeWatched = false))
        assertTrue(strict.shouldRevealEpisodeSynopsis(isEpisodeWatched = true))
        assertFalse(strict.shouldRevealTwistOrCameo(isEntryWatched = false))

        assertTrue(synopsisSafe.shouldRevealEpisodeSynopsis(isEpisodeWatched = false))
        assertFalse(synopsisSafe.shouldRevealTwistOrCameo(isEntryWatched = false))
        assertTrue(synopsisSafe.shouldRevealTwistOrCameo(isEntryWatched = true))

        assertTrue(rewatcherOpen.shouldRevealEpisodeSynopsis(isEpisodeWatched = false))
        assertTrue(rewatcherOpen.shouldRevealTwistOrCameo(isEntryWatched = false))

        // 3. Validate Omni-Search indexing & 3-tier spoiler gating across Wave 12 entities
        val unwatchedCatalog = items.map { TimelineEntryRelation(catalog = it, watchState = null) }
        val engine = com.multiverse.continuity.domain.continuity.SmartQueueAndSearchEngine

        val roxxonHits = engine.executeOmniSearch("Roxxon", unwatchedCatalog, spoilerShieldLevel = strict)
        assertTrue(roxxonHits.any { it.targetArchiveSubView == "WORLD_EASTER_EGGS" })

        val stanHits = engine.executeOmniSearch("Stan Lee", unwatchedCatalog, spoilerShieldLevel = strict)
        assertTrue(stanHits.any { it.targetArchiveSubView == "CAMEO_CHECKLIST" })

        val tesseractHits = engine.executeOmniSearch("Tesseract", unwatchedCatalog, spoilerShieldLevel = strict)
        assertTrue(tesseractHits.any { it.targetArchiveSubView == "RELIC_CUSTODY" })

        val silvestriHits = engine.executeOmniSearch("Silvestri", unwatchedCatalog, spoilerShieldLevel = strict)
        assertTrue(silvestriHits.any { it.targetArchiveSubView == "WORLD_EASTER_EGGS" })

        val campLehighHits = engine.executeOmniSearch("Camp Lehigh", unwatchedCatalog, spoilerShieldLevel = strict)
        assertTrue(campLehighHits.any { it.targetArchiveSubView == "INTERCUTS" })

        // Unwatched surprise multiverse cameo ('Cavillrine') must NOT leak under STRICT_FIRST_WATCH or SYNOPSIS_SAFE,
        // but unlocks immediately under REWATCHER_OPEN!
        val cavillStrict = engine.executeOmniSearch("Cavillrine", unwatchedCatalog, spoilerShieldLevel = strict)
        assertTrue(cavillStrict.none { it.badge == "Variant Radar" })
        val cavillSynopsisSafe = engine.executeOmniSearch("Cavillrine", unwatchedCatalog, spoilerShieldLevel = synopsisSafe)
        assertTrue(cavillSynopsisSafe.none { it.badge == "Variant Radar" })
        val cavillRewatcher = engine.executeOmniSearch("Cavillrine", unwatchedCatalog, spoilerShieldLevel = rewatcherOpen)
        assertTrue(cavillRewatcher.any { it.badge == "Variant Radar" && it.targetTmdbId == "movie:533535" })
    }

    @Test
    fun `Wave 13 Multi-Day Marathon Calendar, Start Today Pace, Release Radar, Weekly Drops, Ticket Stubs, and Quiet Hours work accurately`() {
        val today = java.time.LocalDate.of(2026, 6, 1)

        val daredevilS1 = TimelineEntryRelation(
            catalog = MediaCatalogEntity(
                tmdbId = "tv:202555:s1",
                mediaType = MediaType.TV,
                title = "Daredevil: Born Again (Season 1)",
                posterUrl = null,
                releaseDate = "2026-05-19",
                productionStudio = "Marvel Television",
                earthId = EarthId.EARTH_616,
                inUniverseYearStart = 2027,
                chronologicalSortKey = 92.0,
                narrativeMultiverseSortKey = 92.0,
                placementSource = PlacementSource.CURATED,
                placementReasoning = "Street-level NYC",
                runtimeMinutes = 450,
                totalEpisodes = 9
            ),
            watchState = UserWatchStateEntity(
                tmdbId = "tv:202555:s1",
                isWatched = false,
                watchedEpisodesCount = 2,
                checkedEpisodeNumbers = listOf(1, 2)
            )
        )

        val brandNewDay = TimelineEntryRelation(
            catalog = MediaCatalogEntity(
                tmdbId = "movie:969681",
                mediaType = MediaType.MOVIE,
                title = "Spider-Man: Brand New Day",
                posterUrl = null,
                releaseDate = "2026-07-31",
                productionStudio = "Marvel Studios",
                earthId = EarthId.EARTH_616,
                inUniverseYearStart = 2027,
                chronologicalSortKey = 94.0,
                narrativeMultiverseSortKey = 94.0,
                placementSource = PlacementSource.CURATED,
                placementReasoning = "NYC crossover",
                runtimeMinutes = 135,
                prerequisiteTmdbIds = listOf("tv:202555:s1")
            ),
            watchState = null
        )

        val doomsday = TimelineEntryRelation(
            catalog = MediaCatalogEntity(
                tmdbId = "movie:1003596",
                mediaType = MediaType.MOVIE,
                title = "Avengers: Doomsday",
                posterUrl = null,
                releaseDate = "2026-12-18",
                productionStudio = "Marvel Studios",
                earthId = EarthId.EARTH_616,
                inUniverseYearStart = 2028,
                chronologicalSortKey = 98.0,
                narrativeMultiverseSortKey = 98.0,
                placementSource = PlacementSource.CURATED,
                placementReasoning = "Multiverse incursion",
                runtimeMinutes = 165,
                prerequisiteTmdbIds = listOf("movie:969681")
            ),
            watchState = null
        )

        // 1. Multi-Day Episode-Aware Marathon Schedule + RFC 5545 .ics export
        val cadenceDays = setOf(java.time.DayOfWeek.TUESDAY, java.time.DayOfWeek.FRIDAY)
        val marathonNights = com.multiverse.continuity.domain.continuity.BingePaceCalculator
            .planMultiDayMarathonSchedule(
                unwatchedChecklist = listOf(daredevilS1, brandNewDay),
                preferredDaysOfWeek = cadenceDays,
                sessionMinutes = 150,
                today = today
            )
        assertTrue("Expected multi-session episode splitting across >=3 nights", marathonNights.size >= 3)
        assertTrue(marathonNights.all { it.date.dayOfWeek in cadenceDays })
        assertTrue(marathonNights.first().titlesSummary.contains("Ep 3"))

        val marathonIcs = com.multiverse.continuity.domain.continuity.BingePaceCalculator
            .buildMultiDayMarathonIcs(
                targetTitle = "Avengers: Doomsday",
                unwatchedChecklist = listOf(daredevilS1, brandNewDay),
                preferredDaysOfWeek = cadenceDays,
                startHour24 = 20,
                sessionMinutes = 150,
                today = today
            )
        assertTrue(marathonIcs.contains("BEGIN:VCALENDAR"))
        assertTrue(marathonIcs.contains("T203000"))
        assertTrue(marathonIcs.contains("Road to Avengers: Doomsday"))

        // 2. Live Start Today Pace
        val readyPace = com.multiverse.continuity.domain.continuity.BingePaceCalculator
            .computeStartTodayPace(emptyList(), "2026-12-18", today = today)
        assertTrue(readyPace.isPremiereReady)
        assertTrue(readyPace.badgeHeadline.contains("100% Premiere-Ready"))

        val activePace = com.multiverse.continuity.domain.continuity.BingePaceCalculator
            .computeStartTodayPace(listOf(daredevilS1, brandNewDay), "2026-12-18", today = today)
        assertFalse(activePace.isPremiereReady)
        assertEquals(1, activePace.remainingFilmCount)
        assertEquals(7, activePace.remainingTvEpisodeCount)
        assertTrue(activePace.badgeHeadline.contains("Start Today Pace:"))

        // 3. Weekly Episode Drop Tracker (2-ep premiere on May 19 -> Ep 1&2 May 19, Ep 3 May 26, Ep 4 Jun 2)
        val radarEngine = com.multiverse.continuity.domain.continuity.ReleaseRadarAndStubEngine
        val drops = radarEngine.computeWeeklyEpisodeDrops(daredevilS1, today = today)!!
        assertFalse(drops.isBingeDropRelease)
        assertTrue(drops.isCurrentlyAiringWindow)
        assertEquals(3, drops.airedEpisodesCount) // Ep 1 (May 19), Ep 2 (May 19), Ep 3 (May 26)
        assertEquals(1, drops.unseenAiredEpisodesCount) // Ep 3 aired & unwatched
        assertEquals(4, drops.nextDropEpisodeNumber)
        assertEquals(java.time.LocalDate.of(2026, 6, 2), drops.nextDropDate)

        val dropIcs = radarEngine.buildSeriesEpisodeDropsIcs(drops)
        assertTrue(dropIcs.contains("BEGIN:VCALENDAR"))
        assertTrue(dropIcs.contains("Episode 4 Premiere"))

        // 4. Release Radar & Production Stages
        val radar = radarEngine.buildReleaseRadar(
            activeEntries = listOf(daredevilS1, brandNewDay, doomsday),
            today = today
        )
        assertEquals(3, radar.size)
        val bndRadar = radar.first { it.entry.catalog.tmdbId == "movie:969681" }
        assertEquals(
            com.multiverse.continuity.domain.continuity.ProductionStage.POST_PRODUCTION,
            bndRadar.productionStage
        )
        val doomRadar = radar.first { it.entry.catalog.tmdbId == "movie:1003596" }
        assertEquals(
            com.multiverse.continuity.domain.continuity.ProductionStage.FILMING,
            doomRadar.productionStage
        )
        assertEquals(0, doomRadar.readinessPercent)

        // 5. Collectible Ticket Stub Vault profile isolation & serial stamp
        val stub616 = com.multiverse.continuity.domain.continuity.TicketStubMemory(
            profileId = "default",
            tmdbId = "movie:1003596",
            titleSnapshot = "Avengers: Doomsday",
            earthCanonicalName = "Earth-616",
            formatName = com.multiverse.continuity.domain.continuity.TicketFormatCrest.IMAX_70MM.name,
            themeName = com.multiverse.continuity.domain.continuity.TicketVisualTheme.COSMIC_GOLD.name,
            venueOrTheater = "AMC Lincoln Square 13",
            auditoriumOrSeat = "Row J Seat 14",
            screeningDateIso = "2026-12-18"
        )
        val stubPartner = stub616.copy(profileId = "profile_partner", venueOrTheater = "Dolby Cinema SF")
        var rawVault = radarEngine.upsertTicketStub("", stub616)
        rawVault = radarEngine.upsertTicketStub(rawVault, stubPartner)

        assertEquals(1, radarEngine.ticketStubsForProfile(rawVault, "default").size)
        assertEquals(1, radarEngine.ticketStubsForProfile(rawVault, "profile_partner").size)
        assertTrue(stub616.stubSerialCode.startsWith("#616-"))

        rawVault = radarEngine.deleteTicketStub(rawVault, "default", "movie:1003596")
        assertTrue(radarEngine.ticketStubsForProfile(rawVault, "default").isEmpty())
        assertEquals(1, radarEngine.ticketStubsForProfile(rawVault, "profile_partner").size)

        // 6. Overnight Quiet Hours wraparound math (22:00 -> 08:00)
        val overnightSettings = com.multiverse.continuity.data.preferences.AppSettingsSnapshot(
            quietHoursEnabled = true,
            quietHoursStartHour = 22,
            quietHoursEndHour = 8
        )
        assertTrue(overnightSettings.isWithinQuietHours(23))
        assertTrue(overnightSettings.isWithinQuietHours(3))
        assertFalse(overnightSettings.isWithinQuietHours(8))
        assertFalse(overnightSettings.isWithinQuietHours(19))
        assertFalse(overnightSettings.copy(quietHoursEnabled = false).isWithinQuietHours(2))
    }

    @Test
    fun `Wave 14 Elo Ranker, Visual Tier Studio, Letterboxd Export Round-Trip, Hot Takes, 4-Pillars, Episode Hall, and Anniversaries work accurately`() {
        val critic = com.multiverse.continuity.domain.continuity.CriticAndRankingEngine

        val winterSoldier = TimelineEntryRelation(
            catalog = MediaCatalogEntity(
                tmdbId = "movie:100402",
                mediaType = MediaType.MOVIE,
                title = "Captain America: The Winter Soldier",
                posterUrl = null,
                releaseDate = "2014-04-04",
                productionStudio = "Marvel Studios",
                earthId = EarthId.EARTH_616,
                inUniverseYearStart = 2014,
                chronologicalSortKey = 20.0,
                narrativeMultiverseSortKey = 20.0,
                placementSource = PlacementSource.CURATED,
                placementReasoning = "HYDRA uprising",
                rawTmdbNumericId = 100402,
                sagaName = "Infinity Saga",
                runtimeMinutes = 136
            ),
            watchState = UserWatchStateEntity(
                tmdbId = "movie:100402",
                isWatched = true,
                watchedDate = "2024-06-15",
                watchedWithTags = listOf("IMAX", "With Friends"),
                personalRating = 3.0f, // Tough critic vs 4.3 global consensus (-1.3)
                continuityNotes = "Espionage thriller peak.",
                rewatchCount = 1,
                rewatchHistoryDates = listOf("2025-06-15")
            )
        )

        val darkWorld = TimelineEntryRelation(
            catalog = MediaCatalogEntity(
                tmdbId = "movie:76338",
                mediaType = MediaType.MOVIE,
                title = "Thor: The Dark World",
                posterUrl = null,
                releaseDate = "2013-11-08",
                productionStudio = "Marvel Studios",
                earthId = EarthId.EARTH_616,
                inUniverseYearStart = 2013,
                chronologicalSortKey = 18.0,
                narrativeMultiverseSortKey = 18.0,
                placementSource = PlacementSource.CURATED,
                placementReasoning = "Reality Stone",
                rawTmdbNumericId = 76338,
                sagaName = "Infinity Saga",
                runtimeMinutes = 112
            ),
            watchState = UserWatchStateEntity(
                tmdbId = "movie:76338",
                isWatched = true,
                watchedDate = "2026-03-07",
                personalRating = 4.5f // Underrated gem vs 3.1 global consensus (+1.4)
            )
        )

        val shieldS1 = TimelineEntryRelation(
            catalog = MediaCatalogEntity(
                tmdbId = "tv:1403:s1",
                mediaType = MediaType.TV,
                title = "Agents of S.H.I.E.L.D. (Season 1)",
                posterUrl = null,
                releaseDate = "2013-09-24",
                productionStudio = "Marvel Television / ABC",
                earthId = EarthId.EARTH_616,
                inUniverseYearStart = 2013,
                chronologicalSortKey = 19.0,
                narrativeMultiverseSortKey = 19.0,
                placementSource = PlacementSource.CURATED,
                placementReasoning = "ABC tie-in",
                rawTmdbNumericId = 1403,
                parentSeriesTmdbId = 1403,
                seasonNumber = 1,
                sagaName = "Marvel Television (ABC/Hulu)",
                runtimeMinutes = 946,
                totalEpisodes = 22
            ),
            watchState = UserWatchStateEntity(
                tmdbId = "tv:1403:s1",
                isWatched = true,
                watchedDate = "2025-08-01",
                personalRating = 4.5f,
                watchedEpisodesCount = 22,
                starredEpisodeNumbers = listOf(17),
                episodeNotesJson = "{\"17\":\"Ward twist changed everything!\"}"
            )
        )

        val entries = listOf(winterSoldier, darkWorld, shieldS1)

        // 1. Pairwise Elo Face-Off math & profile isolation
        var rawElo = critic.recordEloMatchResult(
            rawJson = "",
            profileId = "default",
            leftEntry = winterSoldier,
            rightEntry = darkWorld,
            outcome = com.multiverse.continuity.domain.continuity.EloMatchOutcome.LEFT_WINS
        )
        rawElo = critic.recordEloMatchResult(
            rawJson = rawElo,
            profileId = "default",
            leftEntry = winterSoldier,
            rightEntry = darkWorld,
            outcome = com.multiverse.continuity.domain.continuity.EloMatchOutcome.LEFT_WINS
        )
        val eloMap = critic.eloRecordsForProfile(rawElo, "default")
        assertEquals(2, eloMap["movie:100402"]?.wins)
        assertEquals(2, eloMap["movie:76338"]?.losses)
        assertTrue(critic.eloRecordsForProfile(rawElo, "other_profile").isEmpty())

        val pair = critic.pickNextFaceOffPair(entries, eloMap, randomSeed = 42L)
        assertNotNull(pair)
        assertTrue(pair!!.first.catalog.tmdbId != pair.second.catalog.tmdbId)

        // 2. Visual Tier Studio custom override + Movies-Only scope
        val rawOverrides = critic.upsertTierOverride("", "default", "movie:100402", "S")
        val movieBuckets = critic.buildStudioTierBuckets(
            activeEntries = entries,
            rawTierOverridesJson = rawOverrides,
            rawEloJson = rawElo,
            profileId = "default",
            scope = com.multiverse.continuity.domain.continuity.TierStudioScope.MOVIES_ONLY,
            seedFromElo = false
        )
        assertTrue(movieBuckets[com.multiverse.continuity.ui.stats.MultiverseTier.S].orEmpty().any { it.catalog.tmdbId == "movie:100402" })
        assertTrue(movieBuckets.values.flatten().none { it.catalog.mediaType == MediaType.TV })

        // 3. Letterboxd CSV export + bidirectional round-trip import
        val (letterboxdCsv, rowCount) = com.multiverse.continuity.data.repository.WatchStateBackupManager
            .formatLetterboxdExportCsv(entries)
        assertEquals(3, rowCount) // Winter Soldier (primary + 1 rewatch row) + Dark World (primary)
        assertTrue(letterboxdCsv.startsWith("Title,Year,tmdbID,WatchedDate,Rating,Rewatch,Tags,Review"))
        assertTrue(letterboxdCsv.contains("100402"))
        assertTrue(letterboxdCsv.contains("Espionage thriller peak."))

        val (reimported, lbReport) = com.multiverse.continuity.data.repository.WatchStateBackupManager
            .parseExternalWatchHistoryCsv(
                rawCsv = letterboxdCsv,
                allCatalog = entries.map { it.catalog },
                existingWatchStates = emptyMap()
            )
        assertEquals("Letterboxd CSV", lbReport.sourceFormatDetected)
        assertEquals(2, lbReport.matchedMarvelCount)
        val reimportedWs = reimported.first { it.tmdbId == "movie:100402" }
        assertEquals("Espionage thriller peak.", reimportedWs.continuityNotes)
        assertEquals(1, reimportedWs.rewatchCount)
        assertTrue(reimportedWs.watchedWithTags.any { it == "IMAX" })

        // 4. Hot Takes Personal vs. Global Consensus outliers
        val hotTakes = critic.computeHotTakes(entries)
        assertEquals(3, hotTakes.totalCompared)
        assertTrue(hotTakes.underratedGems.any { it.entry.catalog.tmdbId == "movie:76338" && it.delta > 1.0f })
        assertTrue(hotTakes.toughCriticPicks.any { it.entry.catalog.tmdbId == "movie:100402" && it.delta < -1.0f })

        // 5. 4-Pillar Sub-Ratings rounded 0.5★ average & profile averages
        val fourPillar = com.multiverse.continuity.domain.continuity.FourPillarSubRating(
            profileId = "default",
            tmdbId = "movie:100402",
            storyScore = 5.0f,
            actionCraftScore = 5.0f,
            castVillainScore = 4.5f,
            multiverseImpactScore = 4.0f
        )
        assertEquals(4.5f, fourPillar.computedHeadlineStarRating, 0.01f)
        val rawPillars = critic.upsertFourPillarSubRating("", fourPillar)
        val pillarAvg = critic.computeFourPillarProfileAverages(rawPillars, "default")!!
        assertEquals(1, pillarAvg.ratedProjectsCount)
        assertEquals(5.0f, pillarAvg.avgStory, 0.01f)

        // 6. Top Individual TV Episodes Hall of Fame
        val epHall = critic.buildTopEpisodesHallOfFame(entries)
        assertEquals(1, epHall.size)
        assertEquals("Turn, Turn, Turn (HYDRA Uprising)", epHall.first().episodeTitle)
        assertTrue(epHall.first().isStarred)
        assertEquals("Ward twist changed everything!", epHall.first().personalNote)

        // 7. "On This Day in Your Multiverse" Watch Anniversary (annual + 100-day milestone)
        val annivAnnual = critic.findWatchAnniversaries(
            activeEntries = entries,
            today = java.time.LocalDate.of(2026, 6, 15)
        )
        assertTrue(annivAnnual.any { it.entry.catalog.tmdbId == "movie:100402" && it.yearsAgo == 2 })
        assertTrue(annivAnnual.any { it.entry.catalog.tmdbId == "movie:100402" && it.isRewatch && it.yearsAgo == 1 })

        val anniv100Days = critic.findWatchAnniversaries(
            activeEntries = entries,
            today = java.time.LocalDate.of(2026, 6, 15) // 100 days after 2026-03-07!
        )
        assertTrue(anniv100Days.any { it.entry.catalog.tmdbId == "movie:76338" && it.daysAgo == 100L })
    }

    @Test
    fun `Major Wave 15 v8_0_0 FTS Sub-Millisecond Index, AES-256-GCM Encrypted Delta Sync, Nexus Skip Simulator, and Vision UPC Scanner work accurately`() {
        val ironMan = TimelineEntryRelation(
            catalog = MediaCatalogEntity(
                tmdbId = "movie:1726",
                mediaType = MediaType.MOVIE,
                title = "Iron Man",
                posterUrl = null,
                releaseDate = "2008-05-02",
                productionStudio = "Marvel Studios",
                earthId = EarthId.EARTH_616,
                inUniverseYearStart = 2008,
                chronologicalSortKey = 10.0,
                narrativeMultiverseSortKey = 10.0,
                placementSource = PlacementSource.CURATED,
                placementReasoning = "MCU origin",
                rawTmdbNumericId = 1726,
                sagaName = "Infinity Saga",
                runtimeMinutes = 126
            ),
            watchState = UserWatchStateEntity(
                tmdbId = "movie:1726",
                isWatched = true,
                watchedDate = "2025-05-02",
                personalRating = 4.5f,
                continuityNotes = "Tony Stark cave Mark I armor.",
                ownedFormats = listOf("Blu-ray")
            )
        )

        val dpw = TimelineEntryRelation(
            catalog = MediaCatalogEntity(
                tmdbId = "movie:533535",
                mediaType = MediaType.MOVIE,
                title = "Deadpool & Wolverine",
                posterUrl = null,
                releaseDate = "2024-07-26",
                productionStudio = "Marvel Studios",
                earthId = EarthId.EARTH_10005,
                inUniverseYearStart = 2024,
                chronologicalSortKey = 120.0,
                narrativeMultiverseSortKey = 120.0,
                placementSource = PlacementSource.CURATED,
                placementReasoning = "Anchor Being & TVA Void incursion",
                rawTmdbNumericId = 533535,
                sagaName = "Multiverse Saga",
                runtimeMinutes = 128,
                prerequisiteTmdbIds = listOf("movie:1726")
            ),
            watchState = null
        )

        val doomsday = TimelineEntryRelation(
            catalog = MediaCatalogEntity(
                tmdbId = "movie:1003596",
                mediaType = MediaType.MOVIE,
                title = "Avengers: Doomsday",
                posterUrl = null,
                releaseDate = "2026-12-18",
                productionStudio = "Marvel Studios",
                earthId = EarthId.EARTH_616,
                inUniverseYearStart = 2028,
                chronologicalSortKey = 160.0,
                narrativeMultiverseSortKey = 160.0,
                placementSource = PlacementSource.CURATED,
                placementReasoning = "Doctor Doom multiverse collision",
                rawTmdbNumericId = 1003596,
                sagaName = "Multiverse Saga",
                runtimeMinutes = 165,
                prerequisiteTmdbIds = listOf("movie:533535")
            ),
            watchState = null
        )

        val sideQuest = TimelineEntryRelation(
            catalog = MediaCatalogEntity(
                tmdbId = "special:894205",
                mediaType = MediaType.SPECIAL,
                title = "Werewolf by Night",
                posterUrl = null,
                releaseDate = "2022-10-07",
                productionStudio = "Marvel Studios",
                earthId = EarthId.EARTH_616,
                inUniverseYearStart = 2025,
                chronologicalSortKey = 105.0,
                narrativeMultiverseSortKey = 105.0,
                placementSource = PlacementSource.CURATED,
                placementReasoning = "Bloodstone manor monster hunt",
                rawTmdbNumericId = 894205,
                sagaName = "Multiverse Saga",
                runtimeMinutes = 53,
                prerequisiteTmdbIds = emptyList()
            ),
            watchState = null
        )

        val shieldS1 = TimelineEntryRelation(
            catalog = MediaCatalogEntity(
                tmdbId = "tv:1403:s1",
                mediaType = MediaType.TV,
                title = "Agents of S.H.I.E.L.D. (Season 1)",
                posterUrl = null,
                releaseDate = "2013-09-24",
                productionStudio = "Marvel Television / ABC",
                earthId = EarthId.EARTH_616,
                inUniverseYearStart = 2013,
                chronologicalSortKey = 19.0,
                narrativeMultiverseSortKey = 19.0,
                placementSource = PlacementSource.CURATED,
                placementReasoning = "ABC tie-in",
                rawTmdbNumericId = 1403,
                parentSeriesTmdbId = 1403,
                seasonNumber = 1,
                sagaName = "Marvel Television (ABC/Hulu)",
                runtimeMinutes = 946,
                totalEpisodes = 22
            ),
            watchState = UserWatchStateEntity(
                tmdbId = "tv:1403:s1",
                isWatched = true,
                watchedEpisodesCount = 22,
                episodeNotesJson = "{\"17\":\"Clairvoyant Garrett reveal\"}"
            )
        )

        val entries = listOf(ironMan, dpw, doomsday, sideQuest, shieldS1)

        // 1. Room v7 FTS Corpus Builder, Safe MATCH Sanitizer & Sub-Millisecond Inverted Prefix Index
        val ftsEngine = com.multiverse.continuity.domain.continuity.MultiverseFtsSearchEngine
        assertEquals("turn* hydra*", ftsEngine.buildSafeFtsMatchExpression("Turn, Turn! (AND) \"HYDRA\""))

        val corpus = ftsEngine.buildUnifiedFtsCorpus(
            entries = entries,
            spoilerShieldLevel = com.multiverse.continuity.data.preferences.SpoilerShieldLevel.SYNOPSIS_SAFE
        )
        assertTrue("Expected > 130 unified FTS docs", corpus.size > 130)
        val compiled = ftsEngine.compileMemoryIndex(corpus)
        val telemetry = ftsEngine.executeFtsAcceleratedOmniSearch(
            rawQuery = "Clairvoyant Garrett",
            compiledIndex = compiled,
            activeEntries = entries,
            savedWatcherThreads = emptyList(),
            spoilerShieldLevel = com.multiverse.continuity.data.preferences.SpoilerShieldLevel.SYNOPSIS_SAFE
        )
        assertTrue(telemetry.results.any { it.targetTmdbId == "tv:1403:s1" && it.targetEpisodeNumber == 17 })

        // 2. End-to-End AES-256-GCM Client-Encrypted Multi-Device Delta Vault Sync
        val crypto = com.multiverse.continuity.data.repository.EncryptedDeltaVaultSyncEngine
        val phoneDelta = crypto.buildDeltaPayload(
            allLocalWatchStates = listOf(
                ironMan.watchState!!,
                UserWatchStateEntity(
                    tmdbId = "tv:1403:s1",
                    isWatched = false,
                    watchedEpisodesCount = 3,
                    checkedEpisodeNumbers = listOf(1, 2, 3),
                    episodeNotesJson = "{\"2\":\"0-8-4 Peru temple\"}",
                    ownedFormats = listOf("4K UHD")
                )
            ),
            sourceDeviceLabel = "Pixel 9 Pro"
        )
        val compactToken = crypto.encryptDeltaPayload(
            payload = phoneDelta,
            passphrase = "SacredTimelinePassphrase!",
            asCompactSingleLine = true
        )
        assertTrue(compactToken.startsWith("MCTENC1:"))
        assertFalse(compactToken.contains("Tony Stark cave"))

        val wrongPassResult = runCatching {
            crypto.decryptDeltaPayload(compactToken, "WrongPassword123")
        }
        assertTrue(wrongPassResult.isFailure)

        val decrypted = crypto.decryptDeltaPayload(compactToken, "SacredTimelinePassphrase!")
        assertEquals("Pixel 9 Pro", decrypted.sourceDeviceLabel)
        assertEquals(2, decrypted.deltaWatchStates.size)

        val tabletExisting = listOf(
            UserWatchStateEntity(
                tmdbId = "tv:1403:s1",
                isWatched = false,
                watchedEpisodesCount = 2,
                checkedEpisodeNumbers = listOf(1, 4),
                episodeNotesJson = "{\"4\":\"Akela Amador eye implant\"}",
                ownedFormats = listOf("Steelbook")
            )
        )
        val (mergedStates, _, mergeSummary) = crypto.mergeIncomingDelta(
            existingStates = tabletExisting,
            existingWatchlists = emptyList(),
            deltaPayload = decrypted
        )
        val mergedShield = mergedStates.first { it.tmdbId == "tv:1403:s1" }
        assertEquals(listOf(1, 2, 3, 4), mergedShield.checkedEpisodeNumbers)
        assertEquals(4, mergedShield.watchedEpisodesCount)
        assertTrue(mergedShield.ownedFormats.containsAll(listOf("Steelbook", "4K UHD")))
        assertTrue(mergedShield.episodeNotesJson.contains("0-8-4 Peru temple"))
        assertTrue(mergedShield.episodeNotesJson.contains("Akela Amador eye implant"))
        assertEquals(1, mergeSummary.newlyWatchedCount)

        // 3. Nexus "What If I Skip This?" Incursion Simulator
        val criticalSkip = com.multiverse.continuity.domain.continuity.ContinuityGraphAnalyzer
            .simulateSkipNexusImpact(setOf("movie:533535"), entries)
        assertEquals(
            com.multiverse.continuity.domain.continuity.NexusSkipRiskSeverity.CRITICAL_INCURSION_ANCHOR,
            criticalSkip.severity
        )
        assertTrue(criticalSkip.doomsdayImpacted)
        assertTrue(criticalSkip.fracturedEdgePairs.contains("movie:533535" to "movie:1003596"))

        val safeSkip = com.multiverse.continuity.domain.continuity.ContinuityGraphAnalyzer
            .simulateSkipNexusImpact(setOf("special:894205"), entries)
        assertEquals(
            com.multiverse.continuity.domain.continuity.NexusSkipRiskSeverity.SAFE_SIDE_QUEST,
            safeSkip.severity
        )
        assertFalse(safeSkip.doomsdayImpacted)

        // 4. Camera Vision & Offline Physical Media UPC / Ticket Stub Scanner
        val scanner = com.multiverse.continuity.domain.continuity.MultiverseVisionScannerEngine
        val ironManUpcHit = scanner.resolveOfflineBarcodeOrStubText("786936863727", entries)
        assertNotNull(ironManUpcHit)
        assertEquals("movie:1726", ironManUpcHit!!.matchedEntry?.catalog?.tmdbId)
        assertEquals("4K UHD", ironManUpcHit.suggestedOwnedFormat)

        val dpwSteelbookHit = scanner.resolveOfflineBarcodeOrStubText("043396638921", entries)
        assertNotNull(dpwSteelbookHit)
        assertEquals("movie:533535", dpwSteelbookHit!!.matchedEntry?.catalog?.tmdbId)
        assertEquals("Steelbook", dpwSteelbookHit.suggestedOwnedFormat)

        val stubHit = scanner.resolveOfflineBarcodeOrStubText(
            "Avengers: Doomsday IMAX 70mm AMC 2026-12-18 Seat H12",
            entries
        )
        assertNotNull(stubHit)
        assertEquals(
            com.multiverse.continuity.domain.continuity.VisionScanTargetType.THEATER_TICKET_STUB,
            stubHit!!.scanType
        )
        assertEquals("movie:1003596", stubHit.matchedEntry?.catalog?.tmdbId)
        assertEquals("IMAX_70MM", stubHit.detectedScreeningFormatCode)
        assertEquals("2026-12-18", stubHit.detectedScreeningDateIso)
        assertEquals("H12", stubHit.detectedSeatInfo)
    }

    @Test
    fun verifyWaves16To19_BranchesGraph3WatchPartyAndComicChecklists() {
        // 1. Wave 16: First-Class Earth Registry, Alternate Director's Cuts & 6-Branch Matrix
        assertEquals(EarthId.EARTH_828, EarthId.fromCanonicalOrName("Earth-828"))
        assertEquals(EarthId.EARTH_92131, EarthId.fromCanonicalOrName("Earth-92131"))
        assertEquals(EarthId.EARTH_8096, EarthId.fromCanonicalOrName("Earth-8096"))
        assertEquals(EarthId.EARTH_26496, EarthId.fromCanonicalOrName("Earth-26496"))
        assertEquals(EarthId.EARTH_1610B, EarthId.fromCanonicalOrName("Earth-1610B"))

        val cutEngine = com.multiverse.continuity.domain.continuity.AlternateCutAndBranchEngine
        val dofpCuts = cutEngine.alternateCutsFor("movie:127585")
        assertNotNull(dofpCuts)
        assertTrue(dofpCuts!!.options.any { it.cutId == "rogue_cut" && it.deltaMinutes == 17 && it.runtimeMinutes == 149 })
        val savedCutsJson = cutEngine.encodeUpdatedSelectedCut("", "default", "movie:9480", "directors_cut")
        val ddSelected = cutEngine.selectedCutFor(savedCutsJson, "default", "movie:9480")
        assertNotNull(ddSelected)
        assertEquals(133, ddSelected!!.runtimeMinutes)
        assertEquals("+30m", cutEngine.formatDeltaBadge(ddSelected.deltaMinutes))

        val xmen97Cat = MediaCatalogEntity(
            tmdbId = "tv:138502:s1",
            mediaType = MediaType.TV,
            title = "X-Men '97 (Season 1)",
            posterUrl = null,
            releaseDate = "2024-03-20",
            productionStudio = "Marvel Animation",
            earthId = EarthId.EARTH_92131,
            inUniverseYearStart = 1997,
            chronologicalSortKey = 180.0,
            narrativeMultiverseSortKey = 1080.0,
            placementSource = PlacementSource.CURATED,
            placementReasoning = "90s MAU",
            isExpandedLegacyLayer = false
        )
        assertEquals(
            com.multiverse.continuity.domain.continuity.MultiverseBranchLayer.ANIMATED_90S_MAU,
            cutEngine.classifyBranch(xmen97Cat)
        )
        val disabled90sCsv = cutEngine.toggleBranchInCsv(
            "",
            com.multiverse.continuity.domain.continuity.MultiverseBranchLayer.ANIMATED_90S_MAU,
            enabled = false
        )
        assertFalse(cutEngine.isEntryEnabledByBranchMatrix(xmen97Cat, true, disabled90sCsv))

        // 2. Wave 17: Continuity Graph 3.0 Swimlanes, Scrubber, Spotlight, Macro-Nodes, Keystones & SVG
        val g3 = com.multiverse.continuity.domain.continuity.GraphThreeAnalyticsAndExporter
        val im1 = TimelineEntryRelation(
            catalog = MediaCatalogEntity(
                tmdbId = "movie:1726",
                mediaType = MediaType.MOVIE,
                title = "Iron Man",
                posterUrl = null,
                releaseDate = "2008-05-02",
                productionStudio = "Marvel Studios",
                earthId = EarthId.EARTH_616,
                inUniverseYearStart = 2008,
                chronologicalSortKey = 10.0,
                narrativeMultiverseSortKey = 10.0,
                placementSource = PlacementSource.CURATED,
                placementReasoning = "Phase 1 starter",
                sagaName = "Infinity Saga",
                runtimeMinutes = 126
            ),
            watchState = UserWatchStateEntity(
                tmdbId = "movie:1726",
                isWatched = true,
                personalRating = 4.5f,
                watchedWithTags = listOf("Alex")
            )
        )
        val av1 = TimelineEntryRelation(
            catalog = MediaCatalogEntity(
                tmdbId = "movie:24428",
                mediaType = MediaType.MOVIE,
                title = "The Avengers",
                posterUrl = null,
                releaseDate = "2012-05-04",
                productionStudio = "Marvel Studios",
                earthId = EarthId.EARTH_616,
                inUniverseYearStart = 2012,
                chronologicalSortKey = 20.0,
                narrativeMultiverseSortKey = 20.0,
                placementSource = PlacementSource.CURATED,
                placementReasoning = "Phase 1 finale",
                sagaName = "Infinity Saga",
                runtimeMinutes = 143,
                prerequisiteTmdbIds = listOf("movie:1726")
            ),
            watchState = UserWatchStateEntity(
                tmdbId = "movie:24428",
                isWatched = true,
                personalRating = 5.0f,
                watchedWithTags = listOf("Alex")
            )
        )
        val f4FirstSteps = TimelineEntryRelation(
            catalog = MediaCatalogEntity(
                tmdbId = "movie:617126",
                mediaType = MediaType.MOVIE,
                title = "The Fantastic Four: First Steps",
                posterUrl = null,
                releaseDate = "2025-07-25",
                productionStudio = "Marvel Studios",
                earthId = EarthId.EARTH_828,
                inUniverseYearStart = 1965,
                chronologicalSortKey = 5.0,
                narrativeMultiverseSortKey = 30.0,
                placementSource = PlacementSource.CURATED,
                placementReasoning = "Earth-828",
                sagaName = "Multiverse Saga",
                runtimeMinutes = 130
            ),
            watchState = null
        )
        val doomsday = TimelineEntryRelation(
            catalog = MediaCatalogEntity(
                tmdbId = "movie:1003596",
                mediaType = MediaType.MOVIE,
                title = "Avengers: Doomsday",
                posterUrl = null,
                releaseDate = "2026-12-18",
                productionStudio = "Marvel Studios",
                earthId = EarthId.EARTH_616,
                inUniverseYearStart = 2028,
                chronologicalSortKey = 40.0,
                narrativeMultiverseSortKey = 40.0,
                placementSource = PlacementSource.CURATED,
                placementReasoning = "Doom incursion",
                sagaName = "Multiverse Saga",
                runtimeMinutes = 165,
                prerequisiteTmdbIds = listOf("movie:24428", "movie:617126")
            ),
            watchState = null
        )
        val sampleGraphEntries = listOf(im1, av1, f4FirstSteps, doomsday)

        assertTrue(g3.isIlluminatedAtYear(im1, 2010))
        assertFalse(g3.isIlluminatedAtYear(doomsday, 2020))
        assertTrue(
            g3.matchesSpotlightThread(
                f4FirstSteps,
                com.multiverse.continuity.domain.continuity.ContinuitySpotlightThread.DOCTOR_DOOM_F4
            )
        )
        val keystones = g3.computeKeystoneCentralityScores(sampleGraphEntries)
        assertEquals(2, keystones.getValue("movie:1726").transitiveDownstreamCount)

        val collapsed = g3.applyInfinitySagaMacroCollapse(sampleGraphEntries)
        assertTrue(collapsed.any { it.catalog.tmdbId == "macro:infinity_phase_1" })
        val remappedDoom = collapsed.first { it.catalog.tmdbId == "movie:1003596" }
        assertTrue(remappedDoom.catalog.prerequisiteTmdbIds.contains("macro:infinity_phase_1"))

        val svg = g3.buildStandaloneSvgWallChart(
            clusterTitle = "Doomsday Test",
            earths = listOf(EarthId.EARTH_616, EarthId.EARTH_828),
            nodes = listOf(
                com.multiverse.continuity.domain.continuity.SvgExportNode(
                    tmdbId = "movie:617126",
                    title = "The Fantastic Four: First Steps",
                    earthId = EarthId.EARTH_828,
                    year = 1965,
                    worldX = 240f,
                    worldY = 230f,
                    isWatched = false,
                    isUnlockedReady = true,
                    isOnHighlightedPath = true,
                    isKeystoneApex = true,
                    keystoneDownstreamCount = 2,
                    isDimmedByFilter = false
                )
            ),
            edges = emptyList(),
            highlightedPath = listOf("movie:617126")
        )
        assertTrue(svg.contains("<svg ") && svg.contains("Earth-828") && svg.contains("3840"))

        // 3. Wave 18: Watch-Party Room QR Codec, Blind Rating Reveal, 5x5 Bingo, Trivia & Taste-Match %
        val wp = com.multiverse.continuity.domain.continuity.WatchPartyAndBingoEngine
        var room = wp.createNewRoom("Chris", doomsday.catalog, listOf("movie:1726", "movie:24428"))
        val invite = wp.encodeWatchPartyInviteCode(room)
        assertTrue(invite.startsWith("MWP1:"))
        val decodedRoom = wp.decodeWatchPartyInviteCode(invite)
        assertNotNull(decodedRoom)
        assertEquals(room.roomCode, decodedRoom!!.roomCode)

        room = wp.addGuestParticipant(room, "Alex", listOf("movie:1726", "movie:24428"))
        room = wp.lockParticipantBlindVote(room, "host", 4.5f)
        room = wp.lockParticipantBlindVote(room, room.participants.last().participantId, 5.0f)
        val consensus = wp.computeGroupRatingConsensus(room)
        assertEquals(2, consensus.totalVoters)
        assertEquals(4.75f, consensus.averageStars, 0.01f)

        for (sq in listOf(0, 1, 2, 3, 4)) {
            room = wp.toggleBingoSquare(room, sq)
        }
        val board = wp.buildBingoBoard(doomsday.catalog, room.bingoSeed, room.markedBingoIndices)
        assertEquals(25, board.squares.size)
        assertTrue(board.hasBingo)

        val commonIds = wp.computeCommonWatchedIntersection(room, sampleGraphEntries)
        assertEquals(setOf("movie:1726", "movie:24428"), commonIds)
        val trivia = wp.generateSpoilerSafeRoomTrivia(sampleGraphEntries, commonIds, room.bingoSeed, 4)
        assertTrue(trivia.isNotEmpty())
        assertTrue(trivia.all { it.sourceTmdbId in commonIds })

        val taste = wp.computeCoWatcherTasteMatchAnalytics(sampleGraphEntries, room)
        assertTrue(taste.any { it.partnerLabel == "Alex" && it.tasteMatchPercent >= 80 })

        // 4. Wave 19: Comic Issue Checklists, Adaptation Diffs, >!Spoiler!< / #Theme Journals, Moments & Commentaries
        val w19 = com.multiverse.continuity.domain.lore.ComicChecklistAndZineEngine
        val swCat = doomsday.catalog.copy(tmdbId = "movie:1003598", title = "Avengers: Secret Wars")
        val swPtr = com.multiverse.continuity.core.model.ContentAdvisoryCatalog.comicSourcePointerFor(swCat)
        val swIssues = w19.parseTrackableComicIssues(swCat.tmdbId, swPtr)
        assertTrue("Expected individual Secret Wars issues, got ${swIssues.size}", swIssues.size >= 9)

        val readJson = w19.encodeToggledComicIssue("", "default", swIssues.first().issueKey)
        assertTrue(swIssues.first().issueKey in w19.readIssuesForProfile(readJson, "default"))

        val dossier = w19.adaptationDossierFor(swCat, swPtr)
        assertTrue(dossier.fidelityPercent >= 80 && dossier.faithfulElements.isNotEmpty())

        val journalJson = w19.encodeAddedJournalEntry(
            existingJson = "",
            profileId = "default",
            tmdbId = "movie:1003596",
            titleSnapshot = "Avengers: Doomsday",
            markdownBody = "Incredible incursion scale! >!Doom seizes the Lifeboat!< #Incursion #PeakScore",
            starRatingSnapshot = 5.0f
        )
        val journals = w19.journalEntriesForProfile(journalJson, "default", themeFilter = "#Incursion")
        assertEquals(1, journals.size)
        val spoilerSegs = w19.parseSpoilerSegments(journals.first().markdownBody)
        assertTrue(spoilerSegs.any { it.isSpoiler && it.text.contains("Lifeboat") })

        val momentsJson = w19.encodeAddedSceneMoment(
            "",
            "default",
            "movie:299534",
            "Avengers: Endgame",
            "1:44:12",
            "Cap catches Mjolnir"
        )
        val moments = w19.momentsForProfile(momentsJson, "default", searchQuery = "Mjolnir")
        assertEquals(1, moments.size)
        assertEquals("01:44:12", moments.first().timestampLabel)

        assertNotNull(w19.commentaryTrackFor(im1.catalog))
        val commCsv = w19.toggleCommentaryWatchedCsv("", "default", "movie:1726")
        assertTrue(w19.isCommentaryWatched(commCsv, "default", "movie:1726"))
    }

    @Test
    fun `Major Wave 20 mctpack Chronology Cut Workshop, On-Device Gemini Nano, Universal Link Resolver, AGSL Shader Policy, and AES-256-GCM mctvault Master Archive work accurately`() = runTest {
        fun testEntry(
            id: String,
            title: String,
            sortKey: Double,
            earth: EarthId = EarthId.EARTH_616,
            watched: Boolean = false,
            pinnedOverride: Double? = null,
            rawTmdbNumericId: Int? = null,
            parentSeriesId: Int? = null,
            seasonNumber: Int? = null,
            prereqs: List<String> = emptyList()
        ) = TimelineEntryRelation(
            catalog = MediaCatalogEntity(
                tmdbId = id,
                mediaType = if (id.startsWith("tv:")) MediaType.TV else MediaType.MOVIE,
                title = title,
                posterUrl = null,
                releaseDate = "2026-12-18",
                productionStudio = "Marvel Studios",
                earthId = earth,
                inUniverseYearStart = 2027,
                chronologicalSortKey = sortKey,
                narrativeMultiverseSortKey = sortKey,
                placementSource = if (pinnedOverride != null) PlacementSource.USER_PINNED else PlacementSource.CURATED,
                placementReasoning = "Multiverse incursion convergence.",
                postCreditsCount = 2,
                postCreditsHint = "Doctor Doom steps through the incursion breach.",
                rawTmdbNumericId = rawTmdbNumericId,
                parentSeriesTmdbId = parentSeriesId,
                seasonNumber = seasonNumber,
                prerequisiteTmdbIds = prereqs
            ),
            watchState = if (watched || pinnedOverride != null) {
                UserWatchStateEntity(
                    tmdbId = id,
                    isWatched = watched,
                    watchedDate = if (watched) "2026-12-20" else null,
                    customSortOverrideKey = pinnedOverride,
                    continuityNotes = if (watched) "Key Latveria lead-in!" else ""
                )
            } else {
                null
            }
        )

        val entries = listOf(
            testEntry("movie:1726", "Iron Man", 10.0, watched = true, rawTmdbNumericId = 1726),
            testEntry("movie:533535", "Deadpool & Wolverine", 110.0, earth = EarthId.EARTH_10005, watched = true, rawTmdbNumericId = 533535),
            testEntry("movie:617126", "The Fantastic Four: First Steps", 120.0, earth = EarthId.EARTH_828, watched = true, rawTmdbNumericId = 617126),
            testEntry("tv:202555:s1", "Daredevil: Born Again Season 1", 125.0, parentSeriesId = 202555, seasonNumber = 1),
            testEntry("tv:202555:s2", "Daredevil: Born Again Season 2", 130.0, parentSeriesId = 202555, seasonNumber = 2),
            testEntry("movie:1003596", "Avengers: Doomsday", 140.0, rawTmdbNumericId = 1003596, prereqs = listOf("movie:533535", "movie:617126")),
            testEntry("movie:1003598", "Avengers: Secret Wars", 150.0, rawTmdbNumericId = 1003598, pinnedOverride = 0.001)
        )

        // 1. Chronology Cut Workshop (.mctpack overlays, MCTPACK1: tokens & USER_PINNED preservation)
        val workshop = com.multiverse.continuity.domain.continuity.ChronologyCutWorkshopEngine
        assertEquals(5, workshop.BUILT_IN_PACKS.size)
        val customPack = workshop.createCustomPack(
            title = "Doomsday Rehearsal Cut",
            author = "Chris",
            description = "Focused 3-chapter incursion sprint.",
            strictSubsetOnly = true,
            orderedTmdbIds = listOf("movie:617126", "movie:533535", "movie:1003596")
        )
        val shareToken = workshop.encodeMctPackShareToken(customPack)
        assertTrue(shareToken.startsWith("MCTPACK1:"))
        val decodedPack = workshop.decodeMctPack(shareToken)
        assertNotNull(decodedPack)
        assertEquals(listOf("movie:617126", "movie:533535", "movie:1003596"), decodedPack!!.orderedTmdbIds)

        val overlaidSubset = workshop.applyPackOverlay(entries, customPack)
        assertEquals(listOf("movie:617126", "movie:533535", "movie:1003596"), overlaidSubset.map { it.catalog.tmdbId })

        // Non-subset pack respects USER_PINNED customSortOverrideKey = 0.001 on Secret Wars!
        val nonSubsetPack = customPack.copy(strictSubsetOnly = false)
        val overlaidFull = workshop.applyPackOverlay(entries, nonSubsetPack)
        assertEquals("movie:1003598", overlaidFull.first().catalog.tmdbId)
        assertEquals("movie:617126", overlaidFull[1].catalog.tmdbId)

        // 2. On-Device Gemini Nano (Zero-Key Local AI Primer & Placement)
        val nano = com.multiverse.continuity.domain.lore.OnDeviceGeminiNanoBridge
        val cap = nano.probeCapability(context = null)
        assertTrue(cap.statusHeadline.contains("Local") || cap.statusHeadline.contains("AICore"))

        val doomsdayEntry = entries.first { it.catalog.tmdbId == "movie:1003596" }
        val localPrimer = nano.synthesizeZeroKeyPrimer(null, doomsdayEntry, entries)
        assertTrue(localPrimer.isPoweredByGemini)
        assertTrue(localPrimer.spoilerShieldActive)
        assertTrue(localPrimer.answerMarkdown.contains("First Steps"))
        assertTrue(localPrimer.answerMarkdown.contains("Key Latveria lead-in!"))

        val anchors = entries.map {
            com.multiverse.continuity.domain.placement.TimelineAnchorSummary(
                tmdbId = it.catalog.tmdbId,
                title = it.catalog.title,
                earthId = it.catalog.earthId,
                inUniverseYearStart = it.catalog.inUniverseYearStart,
                chronologicalSortKey = it.catalog.chronologicalSortKey,
                narrativeMultiverseSortKey = it.catalog.narrativeMultiverseSortKey,
                releaseDate = it.catalog.releaseDate,
                collectionId = null,
                parentSeriesTmdbId = it.catalog.parentSeriesTmdbId,
                seasonNumber = it.catalog.seasonNumber
            )
        }
        val f4Candidate = com.multiverse.continuity.domain.placement.DiscoveredTmdbCandidate(
            tmdbId = "movie:999828",
            rawTmdbNumericId = 999828,
            mediaType = MediaType.MOVIE,
            title = "Fantastic Four: First Steps Epilogue",
            posterUrl = null,
            releaseDate = "2027-07-01",
            productionStudio = "Marvel Studios",
            overview = "Reed Richards returns to retro-futuristic Earth-828 before Battleworld.",
            topCast = listOf("Pedro Pascal", "Vanessa Kirby")
        )
        val nanoPlacement = nano.resolveZeroKeyPlacement(null, f4Candidate, anchors)
        assertEquals(EarthId.EARTH_828, nanoPlacement.earthId)
        assertEquals(PlacementSource.AUTO_GEMINI, nanoPlacement.placementSource)

        // 3. Universal Marvel Link Resolver (TMDB, IMDb, YouTube Trailer, Disney+, MCTPACK1:)
        val resolver = com.multiverse.continuity.domain.continuity.UniversalMarvelLinkResolver
        val tmdbHit = resolver.resolveIncomingPayload("https://www.themoviedb.org/movie/1003596-avengers-doomsday", "", entries)
        assertTrue(tmdbHit is com.multiverse.continuity.domain.continuity.ResolvedIncomingShare.CatalogTarget)
        assertEquals("movie:1003596", (tmdbHit as com.multiverse.continuity.domain.continuity.ResolvedIncomingShare.CatalogTarget).entry.catalog.tmdbId)

        val tvSeasonHit = resolver.resolveIncomingPayload("https://www.themoviedb.org/tv/202555-daredevil-born-again/season/2", "", entries)
        assertEquals("tv:202555:s2", (tvSeasonHit as com.multiverse.continuity.domain.continuity.ResolvedIncomingShare.CatalogTarget).entry.catalog.tmdbId)

        val imdbHit = resolver.resolveIncomingPayload("Check this out https://www.imdb.com/title/tt6263850/?ref_=nv_sr_srsg_0", "", entries)
        assertEquals("movie:533535", (imdbHit as com.multiverse.continuity.domain.continuity.ResolvedIncomingShare.CatalogTarget).entry.catalog.tmdbId)

        val ytHit = resolver.resolveIncomingPayload(
            rawText = "https://youtu.be/dQw4w9WgXcQ",
            subjectText = "Marvel Studios' Avengers: Doomsday | Official IMAX Trailer",
            entries = entries
        )
        assertEquals("movie:1003596", (ytHit as com.multiverse.continuity.domain.continuity.ResolvedIncomingShare.CatalogTarget).entry.catalog.tmdbId)

        val packHit = resolver.resolveIncomingPayload("Import my cut! $shareToken", "", entries)
        assertTrue(packHit is com.multiverse.continuity.domain.continuity.ResolvedIncomingShare.ChronologyPack)

        // 4. Battery-Aware 120Hz AGSL Cosmic Shader Policy
        val shaderPolicy = com.multiverse.continuity.ui.theme.AgslCosmicShaderPolicy
        assertTrue(shaderPolicy.shouldActivateShader(userEnabled = true, pureAmoledBlack = false, isPowerSaveMode = false, animatorDurationScale = 1f, sdkInt = 34))
        assertFalse("Must disable on #000000 AMOLED", shaderPolicy.shouldActivateShader(userEnabled = true, pureAmoledBlack = true, isPowerSaveMode = false, animatorDurationScale = 1f, sdkInt = 34))
        assertFalse("Must disable on Battery Saver", shaderPolicy.shouldActivateShader(userEnabled = true, pureAmoledBlack = false, isPowerSaveMode = true, animatorDurationScale = 1f, sdkInt = 34))
        assertFalse("Must disable on Reduced Motion", shaderPolicy.shouldActivateShader(userEnabled = true, pureAmoledBlack = false, isPowerSaveMode = false, animatorDurationScale = 0f, sdkInt = 34))
        assertFalse("Must require API 33+", shaderPolicy.shouldActivateShader(userEnabled = true, pureAmoledBlack = false, isPowerSaveMode = false, animatorDurationScale = 1f, sdkInt = 31))

        // 5. Unified AES-256-GCM Encrypted .mctvault Master Archive Round-Trip
        val masterVault = com.multiverse.continuity.data.repository.MasterVaultArchiveEngine
        val sampleMaster = com.multiverse.continuity.data.repository.MasterVaultPayload(
            exportedAtEpochMs = 1798850000000L,
            activeProfileId = "profile_partner",
            activeProfileName = "Partner Marathon",
            activeProfileBadge = "TVA",
            activeWatchStates = entries.mapNotNull { it.watchState },
            allViewerProfiles = listOf(
                com.multiverse.continuity.data.local.entity.ViewerProfileEntity("default", "Primary Canon", "616", "[]", 100L),
                com.multiverse.continuity.data.local.entity.ViewerProfileEntity("profile_partner", "Partner Marathon", "TVA", "[]", 200L)
            ),
            customChronologyPacksJson = workshop.encodeUpsertedCustomPack("", customPack),
            activeChronologyCutPackId = customPack.packId,
            bestAllTimeQuizStreak = 24
        )
        val encryptedArchive = masterVault.encodeMasterVaultArchive(sampleMaster, passphrase = "SacredTimelineVault9")
        assertTrue(encryptedArchive.contains("MCTVAULT1"))
        assertFalse("Encrypted .mctvault must not leak plaintext profile names", encryptedArchive.contains("Partner Marathon"))

        val (restoredMaster, wasEnc) = masterVault.decodeMasterVaultArchive(encryptedArchive, passphrase = "SacredTimelineVault9")
        assertTrue(wasEnc)
        assertEquals(2, restoredMaster.allViewerProfiles.size)
        assertEquals("Partner Marathon", restoredMaster.activeProfileName)
        assertEquals(customPack.packId, restoredMaster.activeChronologyCutPackId)
        assertEquals(24, restoredMaster.bestAllTimeQuizStreak)

        val wrongPassFailed = runCatching {
            masterVault.decodeMasterVaultArchive(encryptedArchive, passphrase = "WrongPassword")
        }.isFailure
        assertTrue("Wrong passphrase must fail GCM authentication", wrongPassFailed)
    }

    @Test
    fun `v10_0_0 Disney+ Midnight Navy Redesign default theme, 4 Profile Extras destinations, 8 Organization Brand Hubs, and interleaved episode sub-spine resolve accurately`() {
        // 1. Default theme must be DISNEY_PLUS_NAVY out of the box (not Material You wallpaper dynamic)
        val defaultSnapshot = com.multiverse.continuity.data.preferences.AppSettingsSnapshot()
        assertEquals(
            com.multiverse.continuity.data.preferences.MultiverseThemePalette.DISNEY_PLUS_NAVY,
            defaultSnapshot.themePalette
        )

        // 2. Profile Extras menu exposes all 4 tucked-away power destinations cleanly
        val extras = com.multiverse.continuity.ui.profile.ProfileExtraDestination.entries
        assertEquals(4, extras.size)
        assertEquals(
            listOf("PREP", "GRAPH", "LORE", "STATS"),
            extras.map { it.name }
        )

        // 3. All 199 curated seed entries map cleanly into the 8 Disney+ Home Hub Organization Brand tiles
        val seedFile = listOf(
            File("src/main/assets/multiverse_seed.json"),
            File("app/src/main/assets/multiverse_seed.json")
        ).first { it.exists() }
        val jsonCodec = Json { ignoreUnknownKeys = true }
        val items = Json.parseToJsonElement(seedFile.readText()).jsonObject
            .getValue("items").jsonArray
            .map { jsonCodec.decodeFromJsonElement(MediaCatalogEntity.serializer(), it) }

        assertEquals(8, MarvelOrganization.entries.size)
        val groupedByOrg = items.groupBy { MarvelOrganization.fromCatalog(it) }
        assertEquals(
            "Every Organization Brand Hub tile on Disney+ Home Hub must have curated entries",
            8,
            groupedByOrg.keys.size
        )

        // 4. Interleaved Agents of S.H.I.E.L.D. crossover block (S1 E17-22 after Winter Soldier)
        // resolves exact episode bounds 17..22 and next unwatched episode S1 • E17 "Turn, Turn, Turn"
        val aosPostWinterSoldier = items.first { it.tmdbId == "tv:1403:s1:e17-22" }
        val relation = TimelineEntryRelation(catalog = aosPostWinterSoldier, watchState = null)
        assertEquals(17..22, relation.episodeBounds)
        val nextEp = relation.nextUnwatchedEpisodeMeta
        assertNotNull(nextEp)
        assertEquals(17, nextEp!!.first)
        assertTrue(nextEp.second.title.contains("Turn, Turn, Turn"))
    }

    @Test
    fun `Wave 21 v10_1_0 Disney+ Cinematic Photography Pack widescreen backdrops, episode still URL builders, and zero-key title normalization resolve accurately`() {
        // 1. TMDB w1280 backdrop & w780 episode still URL builders
        assertEquals(
            "https://image.tmdb.org/t/p/w1280/hero_scene.jpg",
            com.multiverse.continuity.data.remote.tmdb.TmdbApiService.buildBackdropUrl("/hero_scene.jpg")
        )
        assertEquals(
            "https://image.tmdb.org/t/p/w780/ep17_still.jpg",
            com.multiverse.continuity.data.remote.tmdb.TmdbApiService.buildEpisodeStillUrl("/ep17_still.jpg")
        )
        assertEquals(null, com.multiverse.continuity.data.remote.tmdb.TmdbApiService.buildBackdropUrl(null))
        assertEquals(null, com.multiverse.continuity.data.remote.tmdb.TmdbApiService.buildEpisodeStillUrl(""))

        // 2. ZeroKeyPosterHydrator title normalization shares series lookup across split crossover blocks
        val sampleSplit = MediaCatalogEntity(
            tmdbId = "tv:1403:s1:e17-22",
            mediaType = MediaType.TV,
            title = "Agents of S.H.I.E.L.D. Season 1 (Eps 17–22)",
            posterUrl = "https://upload.wikimedia.org/poster.jpg",
            backdropUrl = "https://upload.wikimedia.org/widescreen_backdrop.jpg",
            releaseDate = "2014-04-08",
            productionStudio = "Marvel Television / ABC",
            earthId = EarthId.EARTH_616,
            inUniverseYearStart = 2014,
            chronologicalSortKey = 21.0,
            narrativeMultiverseSortKey = 21.0,
            placementSource = PlacementSource.CURATED,
            placementReasoning = "Post-Winter Soldier HYDRA arc",
            parentSeriesTmdbId = 1403,
            seasonNumber = 1,
            totalEpisodes = 6
        )
        assertEquals(
            "Agents of S.H.I.E.L.D.",
            com.multiverse.continuity.data.remote.ZeroKeyPosterHydrator.normalizeBaseLookupTitle(sampleSplit)
        )
        val slugs = com.multiverse.continuity.data.remote.ZeroKeyPosterHydrator.buildWikipediaSlugCandidates(
            sampleSplit,
            "Agents of S.H.I.E.L.D."
        )
        assertTrue(slugs.contains("Agents of S.H.I.E.L.D._season_1"))
        assertTrue(slugs.contains("Agents of S.H.I.E.L.D._(TV_series)"))

        // 3. Episode still fallback chain: persistedEpisodeStillUrl -> series pool / backdropUrl -> posterUrl
        assertEquals(
            "https://image.tmdb.org/t/p/w780/turn_turn_turn.jpg",
            com.multiverse.continuity.data.remote.ZeroKeyPosterHydrator.resolveBestEpisodeStillUrl(
                catalog = sampleSplit,
                episodeNumber = 17,
                persistedEpisodeStillUrl = "https://image.tmdb.org/t/p/w780/turn_turn_turn.jpg"
            )
        )
        assertEquals(
            "https://upload.wikimedia.org/widescreen_backdrop.jpg",
            com.multiverse.continuity.data.remote.ZeroKeyPosterHydrator.resolveBestEpisodeStillUrl(
                catalog = sampleSplit,
                episodeNumber = 17,
                persistedEpisodeStillUrl = null
            )
        )

        val epEntity = com.multiverse.continuity.data.local.entity.EpisodeDetailEntity(
            episodeKey = "tv:1403:s1:e17",
            seriesTmdbId = 1403,
            seasonNumber = 1,
            episodeNumber = 17,
            title = "Turn, Turn, Turn",
            stillUrl = "https://image.tmdb.org/t/p/w780/turn_turn_turn.jpg"
        )
        assertEquals("https://image.tmdb.org/t/p/w780/turn_turn_turn.jpg", epEntity.stillUrl)

        // 4. Regression Guard (v10.1.1): Nullable ALTER TABLE columns (`backdropUrl`, `stillUrl`, `posterUrl`)
        // must NEVER carry @ColumnInfo(defaultValue = "NULL"), which causes Room TableInfo validation crashes on upgrade
        val backdropField = MediaCatalogEntity::class.java.getDeclaredField("backdropUrl")
        val backdropColInfo = backdropField.getAnnotation(androidx.room.ColumnInfo::class.java)
        assertTrue(
            "backdropUrl must not declare @ColumnInfo(defaultValue='NULL')",
            backdropColInfo == null || backdropColInfo.defaultValue == androidx.room.ColumnInfo.VALUE_UNSPECIFIED
        )
        val stillField = com.multiverse.continuity.data.local.entity.EpisodeDetailEntity::class.java.getDeclaredField("stillUrl")
        val stillColInfo = stillField.getAnnotation(androidx.room.ColumnInfo::class.java)
        assertTrue(
            "stillUrl must not declare @ColumnInfo(defaultValue='NULL')",
            stillColInfo == null || stillColInfo.defaultValue == androidx.room.ColumnInfo.VALUE_UNSPECIFIED
        )

        // Verify idempotent Room v9 migration hops cover 7->8, 8->9, and direct 7->9
        assertEquals(7, com.multiverse.continuity.data.local.MultiverseDatabase.MIGRATION_7_8.startVersion)
        assertEquals(8, com.multiverse.continuity.data.local.MultiverseDatabase.MIGRATION_7_8.endVersion)
        assertEquals(8, com.multiverse.continuity.data.local.MultiverseDatabase.MIGRATION_8_9.startVersion)
        assertEquals(9, com.multiverse.continuity.data.local.MultiverseDatabase.MIGRATION_8_9.endVersion)
        assertEquals(7, com.multiverse.continuity.data.local.MultiverseDatabase.MIGRATION_7_9.startVersion)
        assertEquals(9, com.multiverse.continuity.data.local.MultiverseDatabase.MIGRATION_7_9.endVersion)
    }
}




