package com.multiverse.continuity.data.repository

import com.multiverse.continuity.core.model.FractionalSortCalculator
import com.multiverse.continuity.core.model.MediaType
import com.multiverse.continuity.core.model.PlacementSource
import com.multiverse.continuity.data.local.dao.MediaCatalogDao
import com.multiverse.continuity.data.local.dao.UserWatchStateDao
import com.multiverse.continuity.data.local.entity.MediaCatalogEntity
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import com.multiverse.continuity.data.local.entity.UserWatchStateEntity
import com.multiverse.continuity.data.preferences.AppSettingsDataStore
import com.multiverse.continuity.data.remote.manifest.RemoteManifestApiService
import com.multiverse.continuity.data.remote.tmdb.TmdbApiService
import com.multiverse.continuity.data.remote.tmdb.TmdbMovieDetailDto
import com.multiverse.continuity.data.remote.tmdb.TmdbSeasonSummaryDto
import com.multiverse.continuity.data.remote.tmdb.TmdbTvDetailDto
import com.multiverse.continuity.domain.placement.CompositeTimelinePlacementResolver
import com.multiverse.continuity.domain.placement.DiscoveredTmdbCandidate
import com.multiverse.continuity.domain.placement.TimelineAnchorSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.LocalDate

data class SyncExecutionReport(
    val newItemsDiscovered: Int,
    val existingItemsRefreshed: Int,
    val manifestOverridesApplied: Int,
    val summaryMessage: String
)

class MultiverseRepository(
    private val mediaCatalogDao: MediaCatalogDao,
    private val userWatchStateDao: UserWatchStateDao,
    private val customWatchlistDao: com.multiverse.continuity.data.local.dao.CustomWatchlistDao,
    private val episodeDetailDao: com.multiverse.continuity.data.local.dao.EpisodeDetailDao? = null,
    private val vaultAndLoreDao: com.multiverse.continuity.data.local.dao.VaultAndLoreDao? = null,
    private val searchFtsDao: com.multiverse.continuity.data.local.dao.MultiverseSearchFtsDao? = null,
    private val seedCatalogLoader: SeedCatalogLoader,
    private val settingsDataStore: AppSettingsDataStore,
    private val tmdbApiService: TmdbApiService,
    private val remoteManifestApiService: RemoteManifestApiService,
    private val placementResolver: CompositeTimelinePlacementResolver,
    private val onHomeWidgetRefreshRequested: () -> Unit = {},
    private val onWatchStateMutated: (String) -> Unit = {}
) {
    private val syncMutex = Mutex()

    val timelineEntriesFlow: Flow<List<TimelineEntryRelation>> =
        mediaCatalogDao.observeAllTimelineEntries()

    val customWatchlistsFlow: Flow<List<com.multiverse.continuity.data.local.entity.CustomWatchlistEntity>> =
        customWatchlistDao.observeAllCustomWatchlists()

    val savedWatcherThreadsFlow: Flow<List<com.multiverse.continuity.data.local.entity.SavedWatcherThreadEntity>> =
        vaultAndLoreDao?.observeSavedWatcherThreads() ?: kotlinx.coroutines.flow.flowOf(emptyList())

    val syncChangelogFlow: Flow<List<com.multiverse.continuity.data.local.entity.SyncChangelogEntity>> =
        vaultAndLoreDao?.observeSyncChangelog() ?: kotlinx.coroutines.flow.flowOf(emptyList())

    val viewerProfilesFlow: Flow<List<com.multiverse.continuity.data.local.entity.ViewerProfileEntity>> =
        vaultAndLoreDao?.observeViewerProfiles() ?: kotlinx.coroutines.flow.flowOf(emptyList())

    val episodeStillsMapFlow: Flow<Map<String, String>> =
        episodeDetailDao?.observeAllEpisodes()
            ?.map { list ->
                list.mapNotNull { ep ->
                    val url = ep.stillUrl?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    ep.episodeKey to url
                }.toMap()
            }
            ?: kotlinx.coroutines.flow.flowOf(emptyMap())

    suspend fun saveCustomWatchlist(watchlist: com.multiverse.continuity.data.local.entity.CustomWatchlistEntity) {
        customWatchlistDao.upsertWatchlist(watchlist)
    }

    suspend fun deleteCustomWatchlist(listId: String) {
        customWatchlistDao.deleteWatchlist(listId)
    }

    suspend fun saveWatcherThread(thread: com.multiverse.continuity.data.local.entity.SavedWatcherThreadEntity) {
        vaultAndLoreDao?.upsertWatcherThread(thread)
    }

    suspend fun deleteWatcherThread(threadId: String) {
        vaultAndLoreDao?.deleteWatcherThread(threadId)
    }

    suspend fun loadEpisodesForCatalogBlock(
        entry: MediaCatalogEntity
    ): List<com.multiverse.continuity.data.local.entity.EpisodeDetailEntity> = withContext(Dispatchers.IO) {
        if (entry.mediaType != MediaType.TV) return@withContext emptyList()
        val bounds = parseEpisodeBounds(entry)
        val seriesId = entry.parentSeriesTmdbId ?: entry.rawTmdbNumericId ?: 0
        val seasonNum = entry.seasonNumber ?: 1

        // 1. Check Room cache first
        var cached = episodeDetailDao?.takeIf { seriesId > 0 }
            ?.getSeasonEpisodes(seriesId, seasonNum)
            .orEmpty()

        // 2. Fetch live TMDB episode titles & air dates if token is configured and block isn't cached yet
        val rawToken = settingsDataStore.getSnapshot().tmdbReadAccessToken.trim()
        val coversBounds = bounds.all { epNum -> cached.any { it.episodeNumber == epNum } }
        if (!coversBounds && rawToken.isNotBlank() && seriesId > 0) {
            val bearer = if (rawToken.startsWith("Bearer ", ignoreCase = true)) rawToken else "Bearer $rawToken"
            val tmdbSeason = runCatching {
                tmdbApiService.getTvSeasonDetails(
                    bearerAuth = bearer,
                    seriesId = seriesId,
                    seasonNumber = seasonNum
                )
            }.getOrNull()
            if (tmdbSeason != null && tmdbSeason.episodes.isNotEmpty()) {
                val perEpDefaultRuntime = (entry.runtimeMinutes / entry.totalEpisodes.coerceAtLeast(1)).coerceAtLeast(20)
                val entities = tmdbSeason.episodes.map { dto ->
                    val offlineMeta = OfflineEpisodeCatalog.resolveEpisode(
                        seriesId = seriesId,
                        seasonNum = seasonNum,
                        epNum = dto.episodeNumber,
                        landmarkFallback = landmarkEpisodeTitle(seriesId, seasonNum, dto.episodeNumber)
                    )
                    com.multiverse.continuity.data.local.entity.EpisodeDetailEntity(
                        episodeKey = "tv:$seriesId:s$seasonNum:e${dto.episodeNumber}",
                        seriesTmdbId = seriesId,
                        seasonNumber = seasonNum,
                        episodeNumber = dto.episodeNumber,
                        title = dto.name.ifBlank { offlineMeta.title },
                        airDate = dto.airDate,
                        runtimeMinutes = dto.runtime?.takeIf { it > 0 }
                            ?: offlineMeta.runtimeMinutes
                            ?: perEpDefaultRuntime,
                        overview = dto.overview.ifBlank { offlineMeta.synopsis },
                        stillUrl = TmdbApiService.buildEpisodeStillUrl(dto.stillPath)
                    )
                }
                episodeDetailDao?.upsertAll(entities)
                cached = entities
            }
        }

        val cachedByNum = cached.associateBy { it.episodeNumber }
        val fallbackRuntime = (entry.runtimeMinutes / entry.totalEpisodes.coerceAtLeast(1)).coerceAtLeast(20)

        bounds.map { epNum ->
            val fromCache = cachedByNum[epNum]
            if (fromCache != null && fromCache.overview.isNotBlank()) {
                fromCache
            } else {
                val offlineMeta = OfflineEpisodeCatalog.resolveEpisode(
                    seriesId = seriesId,
                    seasonNum = seasonNum,
                    epNum = epNum,
                    landmarkFallback = landmarkEpisodeTitle(seriesId, seasonNum, epNum)
                )
                fromCache?.copy(overview = offlineMeta.synopsis)
                    ?: com.multiverse.continuity.data.local.entity.EpisodeDetailEntity(
                        episodeKey = "tv:$seriesId:s$seasonNum:e$epNum",
                        seriesTmdbId = seriesId,
                        seasonNumber = seasonNum,
                        episodeNumber = epNum,
                        title = offlineMeta.title,
                        airDate = entry.releaseDate,
                        runtimeMinutes = offlineMeta.runtimeMinutes ?: fallbackRuntime,
                        overview = offlineMeta.synopsis
                    )
            }
        }
    }

    companion object {
        private val EPISODE_SUFFIX_REGEX = Regex(""":e(\d+)(?:-(\d+))?$""")

        fun parseEpisodeBounds(entry: MediaCatalogEntity): IntRange {
            val match = EPISODE_SUFFIX_REGEX.find(entry.tmdbId)
            if (match != null) {
                val start = match.groupValues[1].toIntOrNull() ?: 1
                val end = match.groupValues.getOrNull(2)?.takeIf { it.isNotBlank() }?.toIntOrNull() ?: start
                if (end >= start) return start..end
            }
            val total = entry.totalEpisodes.coerceAtLeast(1)
            return 1..total
        }

        fun landmarkEpisodeTitle(seriesId: Int, seasonNum: Int, epNum: Int): String? =
            when ("$seriesId:$seasonNum:$epNum") {
                "1403:1:1" -> "Pilot (Centipede Project)"
                "1403:1:7" -> "The Hub (Pause After -> Thor: The Dark World)"
                "1403:1:8" -> "The Well (Greenwich Battle Cleanup)"
                "1403:1:16" -> "End of the Beginning (Pause After -> The Winter Soldier)"
                "1403:1:17" -> "Turn, Turn, Turn (HYDRA Uprising)"
                "1403:2:19" -> "The Dirty Half Dozen (Theta Protocol -> Age of Ultron)"
                "1403:2:20" -> "Scars (Sokovia Fallout)"
                "1403:3:19" -> "Failed Experiments (Pause After -> Civil War)"
                "1403:3:20" -> "Emancipation (Sokovia Accords Fallout)"
                "1403:4:1" -> "The Ghost (Ghost Rider Debut)"
                "1403:4:8" -> "The Laws of Inferno Dynamics (Pause After -> Slingshot)"
                "1403:4:9" -> "Broken Promises (LMD Pod Begins)"
                "1403:4:15" -> "Self Control"
                "1403:4:16" -> "What If... (Agents of HYDRA Framework)"
                "1403:5:18" -> "All Roads Lead... (Pause After -> Ant-Man & the Wasp)"
                "1403:5:19" -> "Option Two (Thanos's Forces Attack NYC)"
                "1403:5:22" -> "The End (Simultaneous Pre-Snap Finale)"
                "1403:7:1" -> "The New Deal (1931 New York)"
                "1403:7:3" -> "Alien Commies from the Future! (1955 Agent Sousa)"
                "1403:7:4" -> "Out of the Past (Daniel Sousa Joins Zephyr)"
                "1403:7:9" -> "As I Have Always Been (Time Loop)"
                "1403:7:13" -> "What We're Fighting For (Quantum Return)"
                "61889:2:4" -> "Penny and Dime (Punisher Arc Climax)"
                "61889:2:13" -> "A Cold Day in Hell's Kitchen (Claire Quits Metro-General)"
                "62126:1:7" -> "Manifest (Claire Arrives in Harlem)"
                "62126:2:10" -> "The Main Ingredient (Danny Rand / Iron Fist Team-Up)"
                "67466:3:8" -> "Devil's Torture Chamber (Cloak & Dagger Crossover Pt. 1)"
                "67466:3:9" -> "Left Your Eyeballs (Cloak & Dagger Crossover Pt. 2)"
                "84958:1:6" -> "For All Time. Always. (Sacred Timeline Branches)"
                "84958:2:6" -> "Glorious Purpose (Loki's Yggdrasil Throne)"
                "85271:1:9" -> "The Series Finale (Scarlet Witch & Darkhold)"
                "88329:1:5" -> "Ronin (Kingpin Reveal & New Statue of Liberty)"
                "92782:1:6" -> "No Normal (Carol Danvers Post-Credits Swap -> The Marvels)"
                "138502:1:5" -> "Remember It (Genosha)"
                "138502:1:10" -> "Tolerance Is Extinction — Part 3"
                "888:1:17" -> "Neogenic Nightmare Ch. 4: The Mutant Agenda (X-Men Crossover)"
                "888:1:18" -> "Neogenic Nightmare Ch. 5: Mutants' Revenge (Wolverine & Beast)"
                else -> null
            }
    }

    suspend fun fetchUsStreamingProviders(entry: MediaCatalogEntity): List<String> = withContext(Dispatchers.IO) {
        val rawToken = settingsDataStore.getSnapshot().tmdbReadAccessToken.trim()
        val numericId = entry.rawTmdbNumericId
        if (rawToken.isBlank() || numericId == null) {
            return@withContext inferOfflineStreamingFallback(entry)
        }
        val bearer = if (rawToken.startsWith("Bearer ", ignoreCase = true)) rawToken else "Bearer $rawToken"
        val response = runCatching {
            if (entry.mediaType == MediaType.TV) {
                tmdbApiService.getTvWatchProviders(bearerAuth = bearer, seriesId = numericId)
            } else {
                tmdbApiService.getMovieWatchProviders(bearerAuth = bearer, movieId = numericId)
            }
        }.getOrNull()

        val us = response?.results?.get("US")
        val names = buildList {
            us?.flatrate?.forEach { add("${it.providerName} (Stream)") }
            us?.free?.forEach { add("${it.providerName} (Free)") }
            us?.ads?.forEach { add("${it.providerName} (Ads)") }
            if (isEmpty()) {
                us?.rent?.take(2)?.forEach { add("${it.providerName} (Rent)") }
            }
        }.distinct()

        names.ifEmpty { inferOfflineStreamingFallback(entry) }
    }

    private fun inferOfflineStreamingFallback(entry: MediaCatalogEntity): List<String> {
        val studio = entry.productionStudio.lowercase()
        return when {
            studio.contains("marvel studios") || studio.contains("abc") ||
                studio.contains("netflix") || studio.contains("20th century") ||
                studio.contains("freeform") -> listOf("Disney+")
            studio.contains("hulu") || studio.contains("fx") -> listOf("Hulu / Disney+")
            studio.contains("columbia") || studio.contains("sony") -> listOf("Disney+ / Digital VOD")
            else -> listOf("Check Disney+ / VOD")
        }
    }

    data class OfficialVideoLinks(
        val trailerUrl: String,
        val trailerLabel: String,
        val featuretteUrl: String,
        val featuretteLabel: String,
        val isDirectTmdbYoutubeVideo: Boolean
    )

    /**
     * Wave 10 #4: Resolves direct official YouTube Trailer & Marvel Featurette links from TMDB `/videos`
     * when a TMDB Read Access Token is configured, falling back seamlessly offline to curated YouTube queries.
     */
    suspend fun fetchOfficialVideoLinks(entry: MediaCatalogEntity): OfficialVideoLinks =
        withContext(Dispatchers.IO) {
            val fallbackTrailer = com.multiverse.continuity.core.model.ContentAdvisoryCatalog.officialTrailerUrl(entry)
            val fallbackFeaturette = com.multiverse.continuity.core.model.ContentAdvisoryCatalog.officialFeaturetteUrl(entry)

            val rawToken = settingsDataStore.getSnapshot().tmdbReadAccessToken.trim()
            val numericId = entry.parentSeriesTmdbId ?: entry.rawTmdbNumericId
            if (rawToken.isBlank() || numericId == null) {
                return@withContext OfficialVideoLinks(
                    trailerUrl = fallbackTrailer,
                    trailerLabel = "Trailer",
                    featuretteUrl = fallbackFeaturette,
                    featuretteLabel = "Featurette",
                    isDirectTmdbYoutubeVideo = false
                )
            }

            val bearer = if (rawToken.startsWith("Bearer ", ignoreCase = true)) rawToken else "Bearer $rawToken"
            val videos = runCatching {
                if (entry.mediaType == MediaType.TV) {
                    tmdbApiService.getTvVideos(bearerAuth = bearer, seriesId = numericId)
                } else {
                    tmdbApiService.getMovieVideos(bearerAuth = bearer, movieId = numericId)
                }
            }.getOrNull()?.results.orEmpty()
                .filter { it.site.equals("YouTube", ignoreCase = true) && it.key.isNotBlank() }

            val bestTrailer = videos
                .sortedByDescending { it.official }
                .firstOrNull { it.type.equals("Trailer", ignoreCase = true) }
                ?: videos.sortedByDescending { it.official }
                    .firstOrNull { it.type.equals("Teaser", ignoreCase = true) }

            val bestFeaturette = videos
                .sortedByDescending { it.official }
                .firstOrNull {
                    it.type.equals("Featurette", ignoreCase = true) ||
                        it.type.equals("Behind the Scenes", ignoreCase = true) ||
                        (it.key != bestTrailer?.key && it.type.equals("Clip", ignoreCase = true))
                }

            OfficialVideoLinks(
                trailerUrl = bestTrailer?.let { "https://www.youtube.com/watch?v=${it.key}" } ?: fallbackTrailer,
                trailerLabel = if (bestTrailer != null) "Official Trailer" else "Trailer",
                featuretteUrl = bestFeaturette?.let { "https://www.youtube.com/watch?v=${it.key}" } ?: fallbackFeaturette,
                featuretteLabel = if (bestFeaturette != null) "Marvel Featurette" else "Featurette",
                isDirectTmdbYoutubeVideo = bestTrailer != null || bestFeaturette != null
            )
        }

    /**
     * Ensures the bundled `assets/multiverse_seed.json` catalog is loaded on first launch and
     * merges any newly shipped seed entries / v2.0 metadata (`sagaName`, `runtimeMinutes`,
     * `totalEpisodes`, `postCreditsCount`, `postCreditsHint`, `prerequisiteTmdbIds`) on app
     * upgrades without overwriting personal watch logs or `USER_PINNED` positions.
     */
    suspend fun ensureSeedCatalogLoaded() = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            val envelope = seedCatalogLoader.loadBundledSeedEnvelope()
            val appliedVersion = settingsDataStore.getSnapshot().appliedSeedVersion
            val existingCount = mediaCatalogDao.countCatalogItems()
            val isFirstOrUpgradedSeed = existingCount == 0 ||
                envelope.schemaVersion > appliedVersion

            mediaCatalogDao.upsertCatalogPreservingPins(
                items = envelope.items,
                overwriteExistingPlacement = isFirstOrUpgradedSeed,
                updatePrerequisites = true
            )

            if (existingCount > 0 && appliedVersion in 1..3 && envelope.schemaVersion >= 4) {
                carryOverSplitSeasonWatchProgress(envelope.items)
            }

            if (envelope.schemaVersion > appliedVersion) {
                settingsDataStore.recordAppliedSeedVersion(envelope.schemaVersion)
            }
        }
        runCatching { refreshSqliteFtsIndex() }
        onHomeWidgetRefreshRequested()
    }

    /**
     * Major Wave 15 (`v8.0.0`) #7:
     * Rebuilds Room v7's SQLite FTS virtual table (`multiverse_search_fts`) across all catalog overviews,
     * 1,500+ offline & cached TMDB TV episodes, 111 Codex entries, Relic/Cameo lore, and personal reviews.
     */
    suspend fun refreshSqliteFtsIndex(): Int = withContext(Dispatchers.IO) {
        val ftsDao = searchFtsDao ?: return@withContext 0
        val entries = mediaCatalogDao.getAllTimelineEntriesSnapshot()
        val episodes = episodeDetailDao?.getAllEpisodesSnapshot().orEmpty()
        val shield = settingsDataStore.getSnapshot().spoilerShieldLevel
        val docs = com.multiverse.continuity.domain.continuity.MultiverseFtsSearchEngine
            .buildUnifiedFtsCorpus(
                entries = entries,
                cachedEpisodes = episodes,
                spoilerShieldLevel = shield
            )
        ftsDao.rebuildFtsIndex(docs)
        docs.size
    }

    /**
     * Preserves personal watch logs when a previously single-entry TV season (`tv:<id>:s<N>`) is
     * separated into interleaved episode blocks (`tv:<id>:s<N>`, `tv:<id>:s<N>:e...`).
     */
    private suspend fun carryOverSplitSeasonWatchProgress(seedItems: List<MediaCatalogEntity>) {
        val splitGroups = seedItems
            .filter { it.mediaType == MediaType.TV && it.tmdbId.startsWith("tv:") }
            .groupBy { item ->
                val parts = item.tmdbId.split(":")
                if (parts.size >= 3) "${parts[0]}:${parts[1]}:${parts[2]}" else item.tmdbId
            }
            .filter { (_, blocks) -> blocks.size > 1 }

        for ((baseSeasonId, blocks) in splitGroups) {
            val orderedBlocks = blocks.sortedBy { it.narrativeMultiverseSortKey }
            val baseWatch = userWatchStateDao.getById(baseSeasonId) ?: continue
            val hasExistingSiblingLogs = orderedBlocks
                .drop(1)
                .any { sibling -> userWatchStateDao.getById(sibling.tmdbId) != null }
            if (hasExistingSiblingLogs) continue

            if (baseWatch.isWatched) {
                val updates = orderedBlocks.map { block ->
                    if (block.tmdbId == baseSeasonId) {
                        baseWatch.copy(watchedEpisodesCount = block.totalEpisodes.coerceAtLeast(1))
                    } else {
                        UserWatchStateEntity(
                            tmdbId = block.tmdbId,
                            isWatched = true,
                            watchedDate = baseWatch.watchedDate,
                            watchedWithTags = baseWatch.watchedWithTags,
                            personalRating = baseWatch.personalRating,
                            continuityNotes = "",
                            watchedEpisodesCount = block.totalEpisodes.coerceAtLeast(1)
                        )
                    }
                }
                userWatchStateDao.upsertAllWatchStates(updates)
            } else if (baseWatch.watchedEpisodesCount > 0) {
                var remaining = baseWatch.watchedEpisodesCount
                val updates = mutableListOf<UserWatchStateEntity>()
                for (block in orderedBlocks) {
                    val cap = block.totalEpisodes.coerceAtLeast(1)
                    val assigned = remaining.coerceIn(0, cap)
                    remaining = (remaining - assigned).coerceAtLeast(0)
                    val blockCompleted = assigned >= cap
                    if (block.tmdbId == baseSeasonId) {
                        updates += baseWatch.copy(
                            isWatched = blockCompleted,
                            watchedEpisodesCount = assigned
                        )
                    } else if (assigned > 0) {
                        updates += UserWatchStateEntity(
                            tmdbId = block.tmdbId,
                            isWatched = blockCompleted,
                            watchedDate = if (blockCompleted) baseWatch.watchedDate else null,
                            watchedWithTags = baseWatch.watchedWithTags,
                            watchedEpisodesCount = assigned
                        )
                    }
                }
                if (updates.isNotEmpty()) {
                    userWatchStateDao.upsertAllWatchStates(updates)
                }
            }
        }
    }

    suspend fun runFullSync(): Result<SyncExecutionReport> = withContext(Dispatchers.IO) {
        runCatching {
            ensureSeedCatalogLoaded()

            syncMutex.withLock {
                val now = System.currentTimeMillis()
                val settings = settingsDataStore.getSnapshot()
                var manifestApplied = 0
                var newDiscovered = 0
                var existingRefreshed = 0

                // Step A: Optional remote GitHub raw JSON manifest overrides
                if (settings.remoteManifestUrl.isNotBlank()) {
                    val manifestResult = runCatching {
                        remoteManifestApiService.fetchManifest(settings.remoteManifestUrl)
                    }
                    manifestResult.getOrNull()?.let { manifest ->
                        placementResolver.updateManifestOverrides(manifest.overrides)
                        for (override in manifest.overrides) {
                            val existing = mediaCatalogDao.getById(override.tmdbId)
                            if (existing != null && existing.placementSource != PlacementSource.USER_PINNED) {
                                mediaCatalogDao.updatePlacementIfNotUserPinned(
                                    tmdbId = override.tmdbId,
                                    earthId = override.earthId,
                                    inUniverseYearStart = override.inUniverseYearStart,
                                    chronologicalSortKey = override.chronologicalSortKey,
                                    narrativeMultiverseSortKey = override.narrativeMultiverseSortKey,
                                    placementSource = PlacementSource.CURATED,
                                    placementReasoning = override.placementReasoning,
                                    isPlacementConfirmed = true,
                                    updatedAtEpochMs = now
                                )
                                manifestApplied++
                            }
                        }
                    }
                } else {
                    placementResolver.updateManifestOverrides(emptyList())
                }

                // Step B: TMDB v3 Auto-Discovery
                val rawToken = settings.tmdbReadAccessToken.trim()
                if (rawToken.isBlank()) {
                    val msg = if (manifestApplied > 0) {
                        "Applied $manifestApplied remote manifest overrides (add TMDB token in Settings for live TMDB discovery)."
                    } else {
                        "Seed catalog verified (configure TMDB Read Access Token in Settings for live discovery)."
                    }
                    settingsDataStore.recordSyncOutcome(now, msg)
                    return@withLock SyncExecutionReport(
                        newItemsDiscovered = 0,
                        existingItemsRefreshed = 0,
                        manifestOverridesApplied = manifestApplied,
                        summaryMessage = msg
                    )
                }

                val bearerHeader = if (rawToken.startsWith("Bearer ", ignoreCase = true)) {
                    rawToken
                } else {
                    "Bearer $rawToken"
                }

                val currentCatalog = mediaCatalogDao.getAllCatalogItemsSnapshot().toMutableList()
                val existingById = currentCatalog.associateBy { it.tmdbId }.toMutableMap()
                val existingByNumericMovieId = currentCatalog
                    .filter { it.mediaType != MediaType.TV && it.rawTmdbNumericId != null }
                    .associateBy { it.rawTmdbNumericId!! }

                val discoveredMovieIds = linkedSetOf<Int>()
                for (page in 1..2) {
                    tmdbApiService.discoverMovies(
                        bearerAuth = bearerHeader,
                        withCompaniesPipeOr = TmdbApiService.MARVEL_COMPANIES_PIPE_QUERY,
                        page = page
                    ).results.forEach { discoveredMovieIds.add(it.id) }
                }
                tmdbApiService.discoverMovies(
                    bearerAuth = bearerHeader,
                    withKeywords = TmdbApiService.MARVEL_COMICS_KEYWORD_ID,
                    page = 1
                ).results.forEach { discoveredMovieIds.add(it.id) }

                val discoveredTvIds = linkedSetOf<Int>()
                for (page in 1..2) {
                    tmdbApiService.discoverTv(
                        bearerAuth = bearerHeader,
                        withCompaniesPipeOr = TmdbApiService.MARVEL_COMPANIES_PIPE_QUERY,
                        page = page
                    ).results.forEach { discoveredTvIds.add(it.id) }
                }
                tmdbApiService.discoverTv(
                    bearerAuth = bearerHeader,
                    withKeywords = TmdbApiService.MARVEL_COMICS_KEYWORD_ID,
                    page = 1
                ).results.forEach { discoveredTvIds.add(it.id) }

                currentCatalog.mapNotNull { it.parentSeriesTmdbId }.forEach { discoveredTvIds.add(it) }

                var batchOffset = 0

                for (movieId in discoveredMovieIds) {
                    val detail = runCatching {
                        tmdbApiService.getMovieDetails(bearerAuth = bearerHeader, movieId = movieId)
                    }.getOrNull() ?: continue

                    if (!isEligibleMarvelMovie(detail)) continue

                    val matchedExisting = existingByNumericMovieId[movieId]
                        ?: existingById["movie:$movieId"]
                        ?: existingById["special:$movieId"]
                        ?: existingById["short:$movieId"]

                    if (matchedExisting != null) {
                        val refreshed = refreshExistingFromMovieDetail(matchedExisting, detail, now)
                        if (refreshed) existingRefreshed++
                    } else {
                        val candidate = detail.toDiscoveredCandidate()
                        val anchors = existingById.values.map(TimelineAnchorSummary::fromEntity)
                        val placement = placementResolver.resolvePlacement(
                            candidate = candidate,
                            anchors = anchors,
                            batchOffsetIndex = batchOffset++
                        )
                        val newEntity = MediaCatalogEntity(
                            tmdbId = candidate.tmdbId,
                            mediaType = candidate.mediaType,
                            title = candidate.title,
                            posterUrl = candidate.posterUrl,
                            releaseDate = candidate.releaseDate,
                            productionStudio = candidate.productionStudio,
                            earthId = placement.earthId,
                            inUniverseYearStart = placement.inUniverseYearStart,
                            chronologicalSortKey = placement.chronologicalSortKey,
                            narrativeMultiverseSortKey = placement.narrativeMultiverseSortKey,
                            placementSource = placement.placementSource,
                            placementReasoning = placement.placementReasoning,
                            overview = candidate.overview,
                            rawTmdbNumericId = candidate.rawTmdbNumericId,
                            collectionId = candidate.collectionId,
                            isPlacementConfirmed = !placement.placementSource.isAutoPlaced,
                            lastUpdatedEpochMs = now,
                            sagaName = "Multiverse Saga",
                            runtimeMinutes = (detail.runtime ?: 125).coerceAtLeast(15),
                            totalEpisodes = 1,
                            postCreditsCount = if (candidate.mediaType == MediaType.MOVIE) 2 else 0,
                            backdropUrl = candidate.backdropUrl
                        )
                        mediaCatalogDao.upsertCatalogPreservingPins(
                            items = listOf(newEntity),
                            overwriteExistingPlacement = false,
                            updatePrerequisites = false
                        )
                        vaultAndLoreDao?.insertSyncChangelog(
                            com.multiverse.continuity.data.local.entity.SyncChangelogEntity(
                                timestampEpochMs = now,
                                changeType = "NEW_DISCOVERY",
                                tmdbId = newEntity.tmdbId,
                                title = newEntity.title,
                                detailMessage = "Auto-discovered ${newEntity.mediaType.displayLabel} (${newEntity.releaseDate ?: "TBA"}) → ${newEntity.earthId.canonicalName} via ${newEntity.placementSource.badgeLabel}."
                            )
                        )
                        existingById[newEntity.tmdbId] = newEntity
                        newDiscovered++
                    }
                }

                for (seriesId in discoveredTvIds) {
                    val detail = runCatching {
                        tmdbApiService.getTvDetails(bearerAuth = bearerHeader, seriesId = seriesId)
                    }.getOrNull() ?: continue

                    if (!isEligibleMarvelTv(detail)) continue

                    val validSeasons = detail.seasons
                        .filter { it.seasonNumber >= 1 }
                        .ifEmpty {
                            listOf(
                                TmdbSeasonSummaryDto(
                                    id = detail.id,
                                    seasonNumber = 1,
                                    name = "Season 1",
                                    overview = detail.overview,
                                    airDate = detail.firstAirDate,
                                    posterPath = detail.posterPath,
                                    episodeCount = 8
                                )
                            )
                        }

                    for (season in validSeasons) {
                        val seasonKey = "tv:${detail.id}:s${season.seasonNumber}"
                        val matchingBlocks = existingById.values.filter {
                            it.tmdbId == seasonKey || it.tmdbId.startsWith("$seasonKey:")
                        }
                        if (matchingBlocks.isNotEmpty()) {
                            var anyChanged = false
                            for (block in matchingBlocks) {
                                val refreshed = refreshExistingFromTvSeason(
                                    existing = block,
                                    detail = detail,
                                    season = season,
                                    isSplitSeasonBlock = matchingBlocks.size > 1 || block.episodeRangeLabel.isNotBlank(),
                                    now = now
                                )
                                if (refreshed) anyChanged = true
                            }
                            if (anyChanged) existingRefreshed++
                        } else {
                            val candidate = detail.toSeasonCandidate(
                                season = season,
                                totalRegularSeasons = validSeasons.size
                            )
                            val anchors = existingById.values.map(TimelineAnchorSummary::fromEntity)
                            val placement = placementResolver.resolvePlacement(
                                candidate = candidate,
                                anchors = anchors,
                                batchOffsetIndex = batchOffset++
                            )
                            val epCount = season.episodeCount.takeIf { it > 0 } ?: 8
                            val predecessorKey = if (season.seasonNumber > 1) {
                                "tv:${detail.id}:s${season.seasonNumber - 1}"
                            } else null

                            val newEntity = MediaCatalogEntity(
                                tmdbId = candidate.tmdbId,
                                mediaType = MediaType.TV,
                                title = candidate.title,
                                posterUrl = candidate.posterUrl,
                                releaseDate = candidate.releaseDate,
                                productionStudio = candidate.productionStudio,
                                earthId = placement.earthId,
                                inUniverseYearStart = placement.inUniverseYearStart,
                                chronologicalSortKey = placement.chronologicalSortKey,
                                narrativeMultiverseSortKey = placement.narrativeMultiverseSortKey,
                                placementSource = placement.placementSource,
                                placementReasoning = placement.placementReasoning,
                                overview = candidate.overview,
                                rawTmdbNumericId = detail.id,
                                parentSeriesTmdbId = detail.id,
                                seasonNumber = season.seasonNumber,
                                isPlacementConfirmed = !placement.placementSource.isAutoPlaced,
                                lastUpdatedEpochMs = now,
                                sagaName = "Multiverse Saga",
                                runtimeMinutes = epCount * 44,
                                totalEpisodes = epCount,
                                prerequisiteTmdbIds = listOfNotNull(predecessorKey),
                                backdropUrl = candidate.backdropUrl
                            )
                            mediaCatalogDao.upsertCatalogPreservingPins(
                                items = listOf(newEntity),
                                overwriteExistingPlacement = false,
                                updatePrerequisites = false
                            )
                            vaultAndLoreDao?.insertSyncChangelog(
                                com.multiverse.continuity.data.local.entity.SyncChangelogEntity(
                                    timestampEpochMs = now,
                                    changeType = "NEW_DISCOVERY",
                                    tmdbId = newEntity.tmdbId,
                                    title = newEntity.title,
                                    detailMessage = "Auto-discovered TV Season ($epCount eps • ${newEntity.releaseDate ?: "TBA"}) → ${newEntity.earthId.canonicalName}."
                                )
                            )
                            existingById[newEntity.tmdbId] = newEntity
                            newDiscovered++
                        }
                    }
                }

                val summary = buildString {
                    append("Synced: $newDiscovered new")
                    append(", $existingRefreshed refreshed")
                    if (manifestApplied > 0) append(", $manifestApplied manifest overrides")
                }
                settingsDataStore.recordSyncOutcome(now, summary)
                onHomeWidgetRefreshRequested()

                SyncExecutionReport(
                    newItemsDiscovered = newDiscovered,
                    existingItemsRefreshed = existingRefreshed,
                    manifestOverridesApplied = manifestApplied,
                    summaryMessage = summary
                )
            }
        }
    }

    suspend fun toggleWatched(tmdbId: String, watched: Boolean) {
        val totalEps = mediaCatalogDao.getById(tmdbId)?.totalEpisodes ?: 1
        userWatchStateDao.toggleWatched(
            tmdbId = tmdbId,
            watched = watched,
            todayIsoDate = LocalDate.now().toString(),
            totalEpisodes = totalEps
        )
        onHomeWidgetRefreshRequested()
        if (watched) onWatchStateMutated(tmdbId)
    }

    suspend fun incrementWatchedEpisode(tmdbId: String) {
        val totalEps = mediaCatalogDao.getById(tmdbId)?.totalEpisodes ?: 1
        userWatchStateDao.incrementEpisodeProgress(
            tmdbId = tmdbId,
            totalEpisodes = totalEps,
            todayIsoDate = LocalDate.now().toString()
        )
        onHomeWidgetRefreshRequested()
        onWatchStateMutated(tmdbId)
    }

    /**
     * Major Wave 15 (`v8.0.0`) #6:
     * Checks off a specific individual episode directly from the 4x3 Home-Screen Episode Checklist Widget,
     * advancing `checkedEpisodeNumbers`, `watchedEpisodesCount`, and `isWatched` when the block completes.
     */
    suspend fun checkSpecificEpisodeFromWidget(tmdbId: String, episodeNumber: Int) =
        withContext(Dispatchers.IO) {
            val catalog = mediaCatalogDao.getById(tmdbId) ?: return@withContext
            val bounds = parseEpisodeBounds(catalog)
            val totalInBlock = bounds.count().coerceAtLeast(1)
            val prev = userWatchStateDao.getById(tmdbId)
            val base = prev ?: UserWatchStateEntity(tmdbId = tmdbId)

            // Backfill implicitly watched leading episodes if count > checked set size
            val implicitSet = bounds.take(base.watchedEpisodesCount.coerceAtLeast(0)).toSet()
            val updatedChecked = (base.checkedEpisodeNumbers.toSet() + implicitSet + episodeNumber)
                .filter { it in bounds }
                .sorted()
            val newWatchedCount = updatedChecked.size.coerceIn(0, totalInBlock)
            val blockCompleted = newWatchedCount >= totalInBlock
            val today = LocalDate.now().toString()

            userWatchStateDao.upsertWatchState(
                base.copy(
                    isWatched = base.isWatched || blockCompleted,
                    watchedDate = if (blockCompleted) (base.watchedDate ?: today) else base.watchedDate,
                    watchedEpisodesCount = newWatchedCount,
                    checkedEpisodeNumbers = updatedChecked
                )
            )
            onHomeWidgetRefreshRequested()
            onWatchStateMutated(tmdbId)
        }

    suspend fun saveUserWatchState(watchState: UserWatchStateEntity) {
        userWatchStateDao.upsertWatchState(watchState)
        onHomeWidgetRefreshRequested()
        if (watchState.isWatched || watchState.watchedEpisodesCount > 0) {
            onWatchStateMutated(watchState.tmdbId)
        }
    }

    /**
     * Captures pre-mutation snapshots for the target [tmdbIds], marks them watched (or unwatched),
     * and returns the pre-mutation map so a 1-tap Undo Snackbar can restore exact prior state.
     */
    suspend fun batchMarkWatched(
        tmdbIds: List<String>,
        watched: Boolean = true
    ): Map<String, UserWatchStateEntity?> = withContext(Dispatchers.IO) {
        if (tmdbIds.isEmpty()) return@withContext emptyMap()
        val today = LocalDate.now().toString()
        val priorMap = linkedMapOf<String, UserWatchStateEntity?>()
        val updates = mutableListOf<UserWatchStateEntity>()

        for (id in tmdbIds.distinct()) {
            val prev = userWatchStateDao.getById(id)
            priorMap[id] = prev
            val catalog = mediaCatalogDao.getById(id)
            val totalEps = (catalog?.totalEpisodes ?: 1).coerceAtLeast(1)
            val allEpNums = if (watched && catalog?.mediaType == MediaType.TV) {
                parseEpisodeBounds(catalog).toList()
            } else {
                emptyList()
            }
            updates += (prev ?: UserWatchStateEntity(tmdbId = id)).copy(
                isWatched = watched,
                watchedDate = if (watched) (prev?.watchedDate ?: today) else prev?.watchedDate,
                watchedEpisodesCount = if (watched) totalEps else 0,
                checkedEpisodeNumbers = if (watched) allEpNums else emptyList()
            )
        }
        userWatchStateDao.upsertAllWatchStates(updates)
        onHomeWidgetRefreshRequested()
        priorMap
    }

    /**
     * Wave 11 #5: Multi-Select Batch Action Mode — atomically applies watched state, custom watched date,
     * watchedWithTags, and/or physical/digital ownedFormats across arbitrary selected timeline entries
     * while returning pre-mutation snapshots for instant 1-tap Undo.
     */
    suspend fun batchApplyMultiSelectPatch(
        tmdbIds: List<String>,
        markWatched: Boolean? = null,
        watchedDateOverride: String? = null,
        addWatchedWithTags: List<String> = emptyList(),
        addOwnedFormats: List<String> = emptyList()
    ): Map<String, UserWatchStateEntity?> = withContext(Dispatchers.IO) {
        if (tmdbIds.isEmpty()) return@withContext emptyMap()
        val today = LocalDate.now().toString()
        val priorMap = linkedMapOf<String, UserWatchStateEntity?>()
        val updates = mutableListOf<UserWatchStateEntity>()

        for (id in tmdbIds.distinct()) {
            val prev = userWatchStateDao.getById(id)
            priorMap[id] = prev
            val catalog = mediaCatalogDao.getById(id)
            val totalEps = (catalog?.totalEpisodes ?: 1).coerceAtLeast(1)
            val base = prev ?: UserWatchStateEntity(tmdbId = id)

            val targetWatched = markWatched ?: base.isWatched
            val targetDate = when {
                !watchedDateOverride.isNullOrBlank() -> watchedDateOverride.trim()
                markWatched == true -> base.watchedDate?.takeIf { it.isNotBlank() } ?: today
                else -> base.watchedDate
            }
            val targetEpCount = when (markWatched) {
                true -> totalEps
                false -> 0
                null -> base.watchedEpisodesCount
            }
            val targetCheckedEps = when (markWatched) {
                true -> if (catalog?.mediaType == MediaType.TV) parseEpisodeBounds(catalog).toList() else emptyList()
                false -> emptyList()
                null -> base.checkedEpisodeNumbers
            }

            val mergedTags = (base.watchedWithTags + addWatchedWithTags)
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
            val mergedFormats = (base.ownedFormats + addOwnedFormats)
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()

            updates += base.copy(
                isWatched = targetWatched,
                watchedDate = targetDate,
                watchedEpisodesCount = targetEpCount,
                checkedEpisodeNumbers = targetCheckedEps,
                watchedWithTags = mergedTags,
                ownedFormats = mergedFormats
            )
        }
        userWatchStateDao.upsertAllWatchStates(updates)
        onHomeWidgetRefreshRequested()
        priorMap
    }

    suspend fun restoreWatchStateSnapshots(priorStates: Map<String, UserWatchStateEntity?>) =
        withContext(Dispatchers.IO) {
            val toUpsert = mutableListOf<UserWatchStateEntity>()
            for ((tmdbId, prev) in priorStates) {
                if (prev == null) {
                    userWatchStateDao.deleteById(tmdbId)
                } else {
                    toUpsert += prev
                }
            }
            if (toUpsert.isNotEmpty()) {
                userWatchStateDao.upsertAllWatchStates(toUpsert)
            }
            onHomeWidgetRefreshRequested()
        }

    suspend fun insertCustomUserEntry(customEntry: MediaCatalogEntity) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val pinnedCustom = customEntry.copy(
            placementSource = PlacementSource.USER_PINNED,
            isPlacementConfirmed = true,
            isCustomUserEntry = true,
            lastUpdatedEpochMs = now
        )
        mediaCatalogDao.upsertCatalogPreservingPins(
            items = listOf(pinnedCustom),
            overwriteExistingPlacement = true,
            updatePrerequisites = true
        )
        vaultAndLoreDao?.insertSyncChangelog(
            com.multiverse.continuity.data.local.entity.SyncChangelogEntity(
                timestampEpochMs = now,
                changeType = "CUSTOM_ENTRY",
                tmdbId = pinnedCustom.tmdbId,
                title = pinnedCustom.title,
                detailMessage = "Added custom ${pinnedCustom.earthId.canonicalName} entry (${pinnedCustom.inUniverseYearStart})."
            )
        )
        onHomeWidgetRefreshRequested()
    }

    suspend fun deleteCustomUserEntry(tmdbId: String) = withContext(Dispatchers.IO) {
        val existing = mediaCatalogDao.getById(tmdbId) ?: return@withContext
        if (!existing.isCustomUserEntry) return@withContext
        mediaCatalogDao.deleteCustomUserEntry(tmdbId)
        userWatchStateDao.deleteById(tmdbId)
        vaultAndLoreDao?.insertSyncChangelog(
            com.multiverse.continuity.data.local.entity.SyncChangelogEntity(
                timestampEpochMs = System.currentTimeMillis(),
                changeType = "CUSTOM_ENTRY",
                tmdbId = tmdbId,
                title = existing.title,
                detailMessage = "Removed custom continuity entry '${existing.title}'."
            )
        )
        onHomeWidgetRefreshRequested()
    }

    suspend fun confirmAutoPlacement(tmdbId: String) {
        mediaCatalogDao.confirmAutoPlacement(
            tmdbId = tmdbId,
            updatedAtEpochMs = System.currentTimeMillis()
        )
    }

    suspend fun pinItemBetweenNeighbors(
        tmdbId: String,
        neighborBeforeKey: Double?,
        neighborAfterKey: Double?,
        neighborBeforeTitle: String?,
        neighborAfterTitle: String?
    ) {
        val fractionalKey = FractionalSortCalculator.between(neighborBeforeKey, neighborAfterKey)
        val existing = mediaCatalogDao.getById(tmdbId)
        val chronoKey = existing?.chronologicalSortKey ?: fractionalKey
        val reason = when {
            neighborBeforeTitle != null && neighborAfterTitle != null ->
                "User-pinned between \"$neighborBeforeTitle\" and \"$neighborAfterTitle\" (key ${"%.4f".format(fractionalKey)})."
            neighborBeforeTitle != null ->
                "User-pinned directly after \"$neighborBeforeTitle\" (key ${"%.4f".format(fractionalKey)})."
            neighborAfterTitle != null ->
                "User-pinned directly before \"$neighborAfterTitle\" (key ${"%.4f".format(fractionalKey)})."
            else ->
                "User-pinned custom timeline order (key ${"%.4f".format(fractionalKey)})."
        }

        val now = System.currentTimeMillis()
        mediaCatalogDao.pinCustomPlacement(
            tmdbId = tmdbId,
            newChronologicalKey = chronoKey,
            newNarrativeKey = fractionalKey,
            pinReason = reason,
            updatedAtEpochMs = now
        )
        userWatchStateDao.updateSortOverrideKey(tmdbId = tmdbId, overrideKey = fractionalKey)
        if (existing != null) {
            vaultAndLoreDao?.insertSyncChangelog(
                com.multiverse.continuity.data.local.entity.SyncChangelogEntity(
                    timestampEpochMs = now,
                    changeType = "USER_PIN",
                    tmdbId = tmdbId,
                    title = existing.title,
                    detailMessage = reason
                )
            )
        }
        onHomeWidgetRefreshRequested()
    }

    suspend fun clearUserPin(tmdbId: String) {
        userWatchStateDao.updateSortOverrideKey(tmdbId = tmdbId, overrideKey = null)
        val seedMatch = seedCatalogLoader.loadBundledSeed().firstOrNull { it.tmdbId == tmdbId }
        if (seedMatch != null) {
            mediaCatalogDao.pinCustomPlacement(
                tmdbId = tmdbId,
                newChronologicalKey = seedMatch.chronologicalSortKey,
                newNarrativeKey = seedMatch.narrativeMultiverseSortKey,
                pinReason = seedMatch.placementReasoning,
                updatedAtEpochMs = System.currentTimeMillis()
            )
            mediaCatalogDao.updatePlacementIfNotUserPinned(
                tmdbId = tmdbId,
                earthId = seedMatch.earthId,
                inUniverseYearStart = seedMatch.inUniverseYearStart,
                chronologicalSortKey = seedMatch.chronologicalSortKey,
                narrativeMultiverseSortKey = seedMatch.narrativeMultiverseSortKey,
                placementSource = PlacementSource.CURATED,
                placementReasoning = seedMatch.placementReasoning,
                isPlacementConfirmed = true,
                updatedAtEpochMs = System.currentTimeMillis()
            )
        }
        onHomeWidgetRefreshRequested()
    }

    private suspend fun refreshExistingFromMovieDetail(
        existing: MediaCatalogEntity,
        detail: TmdbMovieDetailDto,
        now: Long
    ): Boolean {
        val freshPoster = TmdbApiService.buildPosterUrl(detail.posterPath) ?: existing.posterUrl
        val freshBackdrop = TmdbApiService.buildBackdropUrl(detail.backdropPath) ?: existing.backdropUrl
        val freshRelease = detail.releaseDate?.takeIf { it.isNotBlank() } ?: existing.releaseDate
        val studio = if (existing.placementSource == PlacementSource.CURATED) {
            existing.productionStudio
        } else {
            detail.productionCompanies.joinToString(" / ") { it.name }.ifBlank { existing.productionStudio }
        }
        val freshRuntime = detail.runtime?.takeIf { it > 0 } ?: existing.runtimeMinutes
        val changed = freshPoster != existing.posterUrl ||
            freshBackdrop != existing.backdropUrl ||
            freshRelease != existing.releaseDate ||
            detail.title != existing.title ||
            freshRuntime != existing.runtimeMinutes

        if (!freshRelease.isNullOrBlank() && freshRelease != existing.releaseDate) {
            vaultAndLoreDao?.insertSyncChangelog(
                com.multiverse.continuity.data.local.entity.SyncChangelogEntity(
                    timestampEpochMs = now,
                    changeType = "RELEASE_SHIFT",
                    tmdbId = existing.tmdbId,
                    title = detail.title.ifBlank { existing.title },
                    detailMessage = "Release date shifted from ${existing.releaseDate ?: "TBA"} to $freshRelease."
                )
            )
        } else if (detail.title.isNotBlank() && detail.title != existing.title) {
            vaultAndLoreDao?.insertSyncChangelog(
                com.multiverse.continuity.data.local.entity.SyncChangelogEntity(
                    timestampEpochMs = now,
                    changeType = "TITLE_UPDATE",
                    tmdbId = existing.tmdbId,
                    title = detail.title,
                    detailMessage = "Official title updated from \"${existing.title}\" to \"${detail.title}\"."
                )
            )
        }

        mediaCatalogDao.updateDescriptiveMetadataOnly(
            tmdbId = existing.tmdbId,
            title = detail.title.ifBlank { existing.title },
            posterUrl = freshPoster,
            releaseDate = freshRelease,
            productionStudio = studio,
            overview = detail.overview.ifBlank { existing.overview },
            rawTmdbNumericId = detail.id,
            parentSeriesTmdbId = null,
            seasonNumber = null,
            collectionId = detail.belongsToCollection?.id ?: existing.collectionId,
            sagaName = existing.sagaName,
            runtimeMinutes = freshRuntime,
            totalEpisodes = 1,
            postCreditsCount = existing.postCreditsCount,
            postCreditsHint = existing.postCreditsHint,
            prerequisiteTmdbIdsJson = "[]",
            updatePrerequisites = false,
            isExpandedLegacyLayer = existing.isExpandedLegacyLayer,
            episodeRangeLabel = existing.episodeRangeLabel,
            crossoverHandoffNote = existing.crossoverHandoffNote,
            updatedAtEpochMs = now,
            backdropUrl = freshBackdrop
        )
        return changed
    }

    private suspend fun refreshExistingFromTvSeason(
        existing: MediaCatalogEntity,
        detail: TmdbTvDetailDto,
        season: TmdbSeasonSummaryDto,
        isSplitSeasonBlock: Boolean,
        now: Long
    ): Boolean {
        val freshPoster = TmdbApiService.buildPosterUrl(season.posterPath ?: detail.posterPath) ?: existing.posterUrl
        val freshBackdrop = TmdbApiService.buildBackdropUrl(detail.backdropPath) ?: existing.backdropUrl
        val freshAirDate = if (isSplitSeasonBlock && !existing.releaseDate.isNullOrBlank()) {
            existing.releaseDate
        } else {
            season.airDate?.takeIf { it.isNotBlank() }
                ?: detail.firstAirDate?.takeIf { it.isNotBlank() }
                ?: existing.releaseDate
        }
        val studio = if (existing.placementSource == PlacementSource.CURATED) {
            existing.productionStudio
        } else {
            detail.productionCompanies.joinToString(" / ") { it.name }.ifBlank { existing.productionStudio }
        }
        val freshEpisodes = if (isSplitSeasonBlock) {
            existing.totalEpisodes
        } else {
            season.episodeCount.takeIf { it > 0 } ?: existing.totalEpisodes
        }
        val changed = freshPoster != existing.posterUrl ||
            freshBackdrop != existing.backdropUrl ||
            freshAirDate != existing.releaseDate ||
            freshEpisodes != existing.totalEpisodes

        if (!isSplitSeasonBlock && !freshAirDate.isNullOrBlank() && freshAirDate != existing.releaseDate) {
            vaultAndLoreDao?.insertSyncChangelog(
                com.multiverse.continuity.data.local.entity.SyncChangelogEntity(
                    timestampEpochMs = now,
                    changeType = "RELEASE_SHIFT",
                    tmdbId = existing.tmdbId,
                    title = existing.title,
                    detailMessage = "Premiere date shifted from ${existing.releaseDate ?: "TBA"} to $freshAirDate."
                )
            )
        }

        mediaCatalogDao.updateDescriptiveMetadataOnly(
            tmdbId = existing.tmdbId,
            title = existing.title,
            posterUrl = freshPoster,
            releaseDate = freshAirDate,
            productionStudio = studio,
            overview = season.overview.ifBlank { detail.overview.ifBlank { existing.overview } },
            rawTmdbNumericId = detail.id,
            parentSeriesTmdbId = detail.id,
            seasonNumber = season.seasonNumber,
            collectionId = existing.collectionId,
            sagaName = existing.sagaName,
            runtimeMinutes = if (!isSplitSeasonBlock && freshEpisodes != existing.totalEpisodes) {
                freshEpisodes * 44
            } else {
                existing.runtimeMinutes
            },
            totalEpisodes = freshEpisodes,
            postCreditsCount = existing.postCreditsCount,
            postCreditsHint = existing.postCreditsHint,
            prerequisiteTmdbIdsJson = "[]",
            updatePrerequisites = false,
            isExpandedLegacyLayer = existing.isExpandedLegacyLayer,
            episodeRangeLabel = existing.episodeRangeLabel,
            crossoverHandoffNote = existing.crossoverHandoffNote,
            updatedAtEpochMs = now,
            backdropUrl = freshBackdrop
        )
        return changed
    }

    private fun isEligibleMarvelMovie(detail: TmdbMovieDetailDto): Boolean {
        val companyIds = detail.productionCompanies.map { it.id }.toSet()
        if (companyIds.intersect(TmdbApiService.TRACKED_MARVEL_COMPANY_IDS).isNotEmpty()) return true
        val companyText = detail.productionCompanies.joinToString(" ") { it.name }.lowercase()
        return companyText.contains("marvel") || companyText.contains("columbia") || companyText.contains("20th century")
    }

    private fun isEligibleMarvelTv(detail: TmdbTvDetailDto): Boolean {
        val companyIds = detail.productionCompanies.map { it.id }.toSet()
        if (companyIds.intersect(TmdbApiService.TRACKED_MARVEL_COMPANY_IDS).isNotEmpty()) return true
        val companyText = detail.productionCompanies.joinToString(" ") { it.name }.lowercase()
        return companyText.contains("marvel")
    }

    private fun TmdbMovieDetailDto.toDiscoveredCandidate(): DiscoveredTmdbCandidate {
        val inferredType = when {
            runtime != null && runtime in 1..25 -> MediaType.SHORT
            runtime != null && runtime in 26..65 &&
                (title.contains("special", ignoreCase = true) || overview.contains("special presentation", ignoreCase = true)) ->
                MediaType.SPECIAL
            else -> MediaType.MOVIE
        }
        val prefix = when (inferredType) {
            MediaType.SHORT -> "short"
            MediaType.SPECIAL -> "special"
            else -> "movie"
        }
        return DiscoveredTmdbCandidate(
            tmdbId = "$prefix:$id",
            rawTmdbNumericId = id,
            mediaType = inferredType,
            title = title,
            overview = overview,
            posterUrl = TmdbApiService.buildPosterUrl(posterPath),
            releaseDate = releaseDate?.takeIf { it.isNotBlank() },
            productionStudio = productionCompanies.joinToString(" / ") { it.name }.ifBlank { "Marvel Studios" },
            companyIds = productionCompanies.map { it.id },
            topCast = credits?.cast?.take(8)?.map {
                if (!it.character.isNullOrBlank()) "${it.name} (${it.character})" else it.name
            }.orEmpty(),
            collectionId = belongsToCollection?.id,
            collectionName = belongsToCollection?.name,
            backdropUrl = TmdbApiService.buildBackdropUrl(backdropPath)
        )
    }

    private fun TmdbTvDetailDto.toSeasonCandidate(
        season: TmdbSeasonSummaryDto,
        totalRegularSeasons: Int
    ): DiscoveredTmdbCandidate {
        val formattedTitle = if (totalRegularSeasons > 1 || season.seasonNumber > 1) {
            "$name (Season ${season.seasonNumber})"
        } else {
            name
        }
        return DiscoveredTmdbCandidate(
            tmdbId = "tv:$id:s${season.seasonNumber}",
            rawTmdbNumericId = id,
            mediaType = MediaType.TV,
            title = formattedTitle,
            overview = season.overview.ifBlank { overview },
            posterUrl = TmdbApiService.buildPosterUrl(season.posterPath ?: posterPath),
            releaseDate = (season.airDate ?: firstAirDate)?.takeIf { it.isNotBlank() },
            productionStudio = productionCompanies.joinToString(" / ") { it.name }.ifBlank { "Marvel Studios" },
            companyIds = productionCompanies.map { it.id },
            topCast = credits?.cast?.take(8)?.map {
                if (!it.character.isNullOrBlank()) "${it.name} (${it.character})" else it.name
            }.orEmpty(),
            parentSeriesTmdbId = id,
            parentSeriesTitle = name,
            seasonNumber = season.seasonNumber,
            backdropUrl = TmdbApiService.buildBackdropUrl(backdropPath)
        )
    }
}
