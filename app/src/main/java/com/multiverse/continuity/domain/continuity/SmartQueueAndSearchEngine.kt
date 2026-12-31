package com.multiverse.continuity.domain.continuity

import com.multiverse.continuity.core.model.ContentAdvisoryCatalog
import com.multiverse.continuity.core.model.EarthId
import com.multiverse.continuity.core.model.MarvelOrganization
import com.multiverse.continuity.core.model.McuHistoricalEra
import com.multiverse.continuity.core.model.MediaType
import com.multiverse.continuity.core.model.TimelineViewMode
import com.multiverse.continuity.data.local.entity.MediaCatalogEntity
import com.multiverse.continuity.data.local.entity.SavedWatcherThreadEntity
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import com.multiverse.continuity.data.repository.MultiverseRepository
import com.multiverse.continuity.data.repository.OfflineEpisodeCatalog
import com.multiverse.continuity.domain.lore.MultiverseCodexCatalog
import com.multiverse.continuity.ui.stats.MultiverseAnalyticsCalculator
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

enum class SnoozeTargetType {
    ENTRY,
    SERIES,
    ORGANIZATION
}

@Serializable
data class SnoozedQueueRule(
    val ruleKey: String,
    val targetType: SnoozeTargetType,
    val targetValue: String,
    val displayLabel: String,
    val expiresAtEpochMs: Long = Long.MAX_VALUE
) {
    fun isActive(nowEpochMs: Long = System.currentTimeMillis()): Boolean =
        expiresAtEpochMs > nowEpochMs
}

@Serializable
data class TimelineQuickViewPreset(
    val id: String,
    val name: String,
    val viewModeName: String = TimelineViewMode.NARRATIVE_MULTIVERSE.name,
    val filterModeName: String = "ALL",
    val ownedSubFilterName: String = "ALL_OWNED",
    val organizationName: String? = null,
    val eraName: String? = null,
    val earthIdName: String? = null,
    val kidSafeOnly: Boolean? = null,
    val coreMcuOnly: Boolean? = null,
    val isBuiltIn: Boolean = false
) {
    val resolvedViewMode: TimelineViewMode
        get() = runCatching { TimelineViewMode.valueOf(viewModeName) }
            .getOrDefault(TimelineViewMode.NARRATIVE_MULTIVERSE)

    val resolvedOrganization: MarvelOrganization?
        get() = organizationName?.let { raw ->
            runCatching { MarvelOrganization.valueOf(raw) }.getOrNull()
        }

    val resolvedEra: McuHistoricalEra?
        get() = eraName?.let { raw ->
            runCatching { McuHistoricalEra.valueOf(raw) }.getOrNull()
        }

    val resolvedEarthFilter: EarthId?
        get() = earthIdName?.let { raw ->
            runCatching { EarthId.valueOf(raw) }.getOrNull()
        }
}

data class WholeSeriesProgressSummary(
    val seriesTmdbId: Int,
    val seriesName: String,
    val watchedEpisodesTotal: Int,
    val totalEpisodesAcrossBlocks: Int,
    val completedBlocks: Int,
    val totalBlocks: Int,
    val orderedBlockTmdbIds: List<String>
) {
    val isMultiBlockSplit: Boolean
        get() = totalBlocks >= 2

    val compactBadgeLabel: String
        get() = "Series $watchedEpisodesTotal/$totalEpisodesAcrossBlocks eps"

    val progressFraction: Float
        get() = if (totalEpisodesAcrossBlocks <= 0) 0f
        else (watchedEpisodesTotal.toFloat() / totalEpisodesAcrossBlocks.toFloat()).coerceIn(0f, 1f)
}

data class EpisodeKeywordMatch(
    val blockTmdbId: String,
    val blockTitle: String,
    val seriesTmdbId: Int,
    val seasonNumber: Int,
    val episodeNumber: Int,
    val episodeTitle: String,
    val matchReasonLabel: String,
    val isEpisodeWatched: Boolean,
    val earthId: EarthId
) {
    val codeLabel: String
        get() = "S${seasonNumber}E$episodeNumber"
}

enum class OmniSearchCategory(val label: String) {
    ALL("All"),
    PROJECTS("Projects"),
    EPISODES("Episodes"),
    CODEX("Codex"),
    STINGERS("Stingers"),
    PEOPLE("Cast & Creators"),
    WATCHER_RETCONS("Watcher & Retcons")
}

data class OmniSearchResultItem(
    val id: String,
    val category: OmniSearchCategory,
    val title: String,
    val subtitle: String,
    val badge: String,
    val relevanceScore: Int,
    val accentEarthId: EarthId? = null,
    val targetTmdbId: String? = null,
    val targetEpisodeNumber: Int? = null,
    val targetCodexId: String? = null,
    val targetActorId: String? = null,
    val targetRetconId: String? = null,
    val targetWatcherThreadId: String? = null,
    val targetCreatorName: String? = null,
    val openStingerVault: Boolean = false
)

/**
 * Wave 11 (Series II Wave 1 • v7.1.0) Unified Intelligence Engine:
 * 1. Cross-Tab Omni-Search across Projects, 1,000+ Episodes & Notes, 111 Codex Entries, Stingers,
 *    24 Actor Variants, 28 Creators, 12 TVA Retcons, and Saved Watcher Briefings.
 * 2. 1-Tap Saved Filter & View Presets ("Quick Views") with built-in & custom JSON persistence.
 * 3. Smart "Snooze Series / Defer Branch" queue router shared across Timeline, Home Widgets,
 *    Quick Settings Tile, and Pixel Watch 4.
 * 4. Pinned "On Deck" Priority Mini-Queue resolver (up to 5 active titles).
 * 5. Deep Episode Keyword Search returning exact episode numbers for auto-scroll in WatchLogBottomSheet.
 * 6. Whole-Series Progress aggregator across interleaved TV split blocks (AoS, Daredevil, X-Men: TAS, etc.).
 */
object SmartQueueAndSearchEngine {

    private val jsonCodec = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    val BUILT_IN_QUICK_VIEWS: List<TimelineQuickViewPreset> = listOf(
        TimelineQuickViewPreset(
            id = "builtin_mcu_unwatched",
            name = "Core MCU Unwatched",
            viewModeName = TimelineViewMode.NARRATIVE_MULTIVERSE.name,
            filterModeName = "UNWATCHED",
            organizationName = MarvelOrganization.MARVEL_STUDIOS.name,
            coreMcuOnly = true,
            isBuiltIn = true
        ),
        TimelineQuickViewPreset(
            id = "builtin_interleaved_splits",
            name = "Episode Splits & Crossovers",
            viewModeName = TimelineViewMode.NARRATIVE_MULTIVERSE.name,
            filterModeName = "EPISODE_SPLITS",
            isBuiltIn = true
        ),
        TimelineQuickViewPreset(
            id = "builtin_earth_10005_mutants",
            name = "Earth-10005 Mutants",
            viewModeName = TimelineViewMode.STRICT_CHRONOLOGICAL.name,
            filterModeName = "ALL",
            earthIdName = EarthId.EARTH_10005.name,
            isBuiltIn = true
        ),
        TimelineQuickViewPreset(
            id = "builtin_4k_disc_vault",
            name = "Owned 4K & Steelbooks",
            viewModeName = TimelineViewMode.RELEASE_ORDER.name,
            filterModeName = "OWNED_MEDIA",
            ownedSubFilterName = "ALL_OWNED",
            isBuiltIn = true
        ),
        TimelineQuickViewPreset(
            id = "builtin_defenders_street",
            name = "Defenders NYC Saga",
            viewModeName = TimelineViewMode.NARRATIVE_MULTIVERSE.name,
            filterModeName = "ALL",
            organizationName = MarvelOrganization.NETFLIX_DEFENDERS.name,
            isBuiltIn = true
        )
    )

    fun decodeCustomQuickViewPresets(rawJson: String): List<TimelineQuickViewPreset> {
        if (rawJson.isBlank()) return emptyList()
        return runCatching {
            jsonCodec.decodeFromString<List<TimelineQuickViewPreset>>(rawJson)
        }.getOrDefault(emptyList())
    }

    fun encodeCustomQuickViewPresets(presets: List<TimelineQuickViewPreset>): String {
        val customOnly = presets.filter { !it.isBuiltIn }
        if (customOnly.isEmpty()) return ""
        return runCatching { jsonCodec.encodeToString(customOnly) }.getOrDefault("")
    }

    fun mergeQuickViewPresets(customJson: String): List<TimelineQuickViewPreset> {
        val custom = decodeCustomQuickViewPresets(customJson)
        return BUILT_IN_QUICK_VIEWS + custom
    }

    fun extractSeriesTmdbId(catalog: MediaCatalogEntity): Int? {
        if (catalog.mediaType != MediaType.TV) return null
        catalog.parentSeriesTmdbId?.takeIf { it > 0 }?.let { return it }
        catalog.rawTmdbNumericId?.takeIf { it > 0 }?.let { return it }
        val parts = catalog.tmdbId.split(":")
        if (parts.size >= 2 && parts[0].equals("tv", ignoreCase = true)) {
            return parts[1].toIntOrNull()
        }
        return null
    }

    fun extractSeasonNumber(catalog: MediaCatalogEntity): Int {
        catalog.seasonNumber?.takeIf { it > 0 }?.let { return it }
        val parts = catalog.tmdbId.split(":")
        return parts.getOrNull(2)?.removePrefix("s")?.toIntOrNull() ?: 1
    }

    fun parseActiveSnoozeRules(
        rawJson: String,
        nowEpochMs: Long = System.currentTimeMillis()
    ): List<SnoozedQueueRule> {
        if (rawJson.isBlank()) return emptyList()
        val parsed = runCatching {
            jsonCodec.decodeFromString<List<SnoozedQueueRule>>(rawJson)
        }.getOrDefault(emptyList())
        return parsed.filter { it.isActive(nowEpochMs) }.distinctBy { it.ruleKey }
    }

    fun encodeSnoozeRules(rules: List<SnoozedQueueRule>): String {
        if (rules.isEmpty()) return ""
        return runCatching {
            jsonCodec.encodeToString(rules.distinctBy { it.ruleKey })
        }.getOrDefault("")
    }

    fun buildEntrySnoozeRule(
        catalog: MediaCatalogEntity,
        durationDays: Int?,
        nowEpochMs: Long = System.currentTimeMillis()
    ): SnoozedQueueRule {
        val expires = durationDays?.let { nowEpochMs + it.toLong() * 86_400_000L } ?: Long.MAX_VALUE
        val suffix = durationDays?.let { "${it}d" } ?: "Paused"
        return SnoozedQueueRule(
            ruleKey = "entry:${catalog.tmdbId}",
            targetType = SnoozeTargetType.ENTRY,
            targetValue = catalog.tmdbId,
            displayLabel = "${catalog.title} ($suffix)",
            expiresAtEpochMs = expires
        )
    }

    fun buildSeriesSnoozeRule(
        catalog: MediaCatalogEntity,
        durationDays: Int?,
        nowEpochMs: Long = System.currentTimeMillis()
    ): SnoozedQueueRule? {
        val seriesId = extractSeriesTmdbId(catalog) ?: return null
        val seriesName = OfflineEpisodeCatalog.seriesTitleFor(seriesId)
            ?: catalog.title.substringBefore(" Season").substringBefore(" (Eps").trim()
        val expires = durationDays?.let { nowEpochMs + it.toLong() * 86_400_000L } ?: Long.MAX_VALUE
        val suffix = durationDays?.let { "${it}d" } ?: "Paused"
        return SnoozedQueueRule(
            ruleKey = "series:$seriesId",
            targetType = SnoozeTargetType.SERIES,
            targetValue = seriesId.toString(),
            displayLabel = "$seriesName Series ($suffix)",
            expiresAtEpochMs = expires
        )
    }

    fun buildOrganizationSnoozeRule(
        organization: MarvelOrganization,
        durationDays: Int?,
        nowEpochMs: Long = System.currentTimeMillis()
    ): SnoozedQueueRule {
        val expires = durationDays?.let { nowEpochMs + it.toLong() * 86_400_000L } ?: Long.MAX_VALUE
        val suffix = durationDays?.let { "${it}d" } ?: "Paused"
        return SnoozedQueueRule(
            ruleKey = "org:${organization.name}",
            targetType = SnoozeTargetType.ORGANIZATION,
            targetValue = organization.name,
            displayLabel = "${organization.shortBadge} Branch ($suffix)",
            expiresAtEpochMs = expires
        )
    }

    fun isEntrySnoozed(
        entry: TimelineEntryRelation,
        activeRules: List<SnoozedQueueRule>
    ): Boolean {
        if (activeRules.isEmpty()) return false
        val orgName = MarvelOrganization.fromCatalog(entry.catalog).name
        val seriesIdStr = extractSeriesTmdbId(entry.catalog)?.toString()
        return activeRules.any { rule ->
            when (rule.targetType) {
                SnoozeTargetType.ENTRY -> rule.targetValue == entry.catalog.tmdbId
                SnoozeTargetType.SERIES -> seriesIdStr != null && rule.targetValue == seriesIdStr
                SnoozeTargetType.ORGANIZATION -> rule.targetValue == orgName
            }
        }
    }

    /**
     * Resolves the active viewer's next unwatched project in Narrative Multiverse continuity order,
     * skipping any entry, series, or studio branch with an active snooze rule (falling back to the
     * first unwatched entry only if 100% of remaining unwatched items are currently snoozed).
     */
    fun resolveEffectiveUpNext(
        narrativeOrderedEntries: List<TimelineEntryRelation>,
        activeSnoozeRules: List<SnoozedQueueRule>
    ): TimelineEntryRelation? {
        val unwatched = narrativeOrderedEntries.filter { !it.isWatched }
        if (unwatched.isEmpty()) return null
        if (activeSnoozeRules.isEmpty()) return unwatched.first()
        return unwatched.firstOrNull { !isEntrySnoozed(it, activeSnoozeRules) }
            ?: unwatched.first()
    }

    /**
     * Resolves the user's Pinned "On Deck" Priority Mini-Queue (up to 5 active entries in pinned order).
     */
    fun resolveOnDeckEntries(
        activeEntries: List<TimelineEntryRelation>,
        onDeckTmdbIds: List<String>
    ): List<TimelineEntryRelation> {
        if (onDeckTmdbIds.isEmpty()) return emptyList()
        val byId = activeEntries.associateBy { it.catalog.tmdbId }
        return onDeckTmdbIds
            .distinct()
            .mapNotNull { byId[it] }
            .take(5)
    }

    /**
     * Wave 11 #7: Computes aggregate whole-series episode progress across all interleaved split blocks
     * sharing the same parent TMDB TV series ID (e.g., Agents of S.H.I.E.L.D. 136 eps across 16 blocks).
     */
    fun computeWholeSeriesProgress(
        activeEntries: List<TimelineEntryRelation>
    ): Map<Int, WholeSeriesProgressSummary> {
        val tvBySeries = LinkedHashMap<Int, MutableList<TimelineEntryRelation>>()
        for (entry in activeEntries) {
            val seriesId = extractSeriesTmdbId(entry.catalog) ?: continue
            tvBySeries.getOrPut(seriesId) { mutableListOf() }.add(entry)
        }

        val result = LinkedHashMap<Int, WholeSeriesProgressSummary>(tvBySeries.size)
        for ((seriesId, blocks) in tvBySeries) {
            val sortedBlocks = blocks.sortedWith(
                compareBy<TimelineEntryRelation> { it.effectiveNarrativeSortKey }
                    .thenBy { it.catalog.releaseDate ?: "9999-12-31" }
            )
            val fallbackName = sortedBlocks.first().catalog.title
                .substringBefore(" Season")
                .substringBefore(" (Eps")
                .substringBefore(" S1")
                .trim()
            val seriesName = OfflineEpisodeCatalog.seriesTitleFor(seriesId) ?: fallbackName
            val watchedTotal = sortedBlocks.sumOf { it.effectiveWatchedEpisodes }
            val epsTotal = sortedBlocks.sumOf { it.totalEpisodes.coerceAtLeast(1) }
            val doneBlocks = sortedBlocks.count { it.isWatched }

            result[seriesId] = WholeSeriesProgressSummary(
                seriesTmdbId = seriesId,
                seriesName = seriesName,
                watchedEpisodesTotal = watchedTotal.coerceAtMost(epsTotal),
                totalEpisodesAcrossBlocks = epsTotal,
                completedBlocks = doneBlocks,
                totalBlocks = sortedBlocks.size,
                orderedBlockTmdbIds = sortedBlocks.map { it.catalog.tmdbId }
            )
        }
        return result
    }

    private fun decodeEpisodeNotesMap(rawJson: String?): Map<Int, String> {
        if (rawJson.isNullOrBlank() || rawJson == "{}") return emptyMap()
        return runCatching {
            val rawMap = jsonCodec.decodeFromString<Map<String, String>>(rawJson)
            rawMap.mapNotNull { (k, v) ->
                val ep = k.toIntOrNull()
                if (ep != null && v.isNotBlank()) ep to v else null
            }.toMap()
        }.getOrDefault(emptyMap())
    }

    /**
     * Wave 11 #6: Finds the best-matching episode inside a TV catalog block for [rawQuery],
     * checking episode title, landmark crossover title, personal episode notes, and episode synopsis.
     */
    fun findMatchingEpisodeInBlock(
        entry: TimelineEntryRelation,
        rawQuery: String
    ): EpisodeKeywordMatch? {
        val q = rawQuery.trim()
        if (q.length < 2 || entry.catalog.mediaType != MediaType.TV) return null
        val seriesId = extractSeriesTmdbId(entry.catalog) ?: return null
        val seasonNum = extractSeasonNumber(entry.catalog)
        val bounds = MultiverseRepository.parseEpisodeBounds(entry.catalog)
        val checkedSet = entry.watchState?.checkedEpisodeNumbers?.toSet().orEmpty()
        val watchedCount = entry.effectiveWatchedEpisodes
        val notesByEp = decodeEpisodeNotesMap(entry.watchState?.episodeNotesJson)

        var bestMatch: Pair<Int, EpisodeKeywordMatch>? = null

        bounds.forEachIndexed { indexInBlock, epNum ->
            val landmark = MultiverseRepository.landmarkEpisodeTitle(seriesId, seasonNum, epNum)
            val meta = OfflineEpisodeCatalog.resolveEpisode(
                seriesId = seriesId,
                seasonNum = seasonNum,
                epNum = epNum,
                landmarkFallback = landmark
            )
            val canonicalTitle = OfflineEpisodeCatalog.resolveEpisode(
                seriesId = seriesId,
                seasonNum = seasonNum,
                epNum = epNum,
                landmarkFallback = null
            ).title
            val code = "S${seasonNum}E$epNum"
            val altCode = "Ep $epNum"
            val epWatched = entry.isWatched || epNum in checkedSet || indexInBlock < watchedCount
            val userNote = notesByEp[epNum].orEmpty()

            val scoreAndReason: Pair<Int, String>? = when {
                canonicalTitle.equals(q, ignoreCase = true) || meta.title.equals(q, ignoreCase = true) ->
                    100 to "$code • \"${meta.title}\""
                code.equals(q, ignoreCase = true) || altCode.equals(q, ignoreCase = true) ->
                    96 to "$code • \"${meta.title}\""
                canonicalTitle.contains(q, ignoreCase = true) || meta.title.contains(q, ignoreCase = true) ->
                    90 to "$code • \"${meta.title}\""
                userNote.isNotBlank() && userNote.contains(q, ignoreCase = true) ->
                    85 to "$code Note • \"$userNote\""
                meta.synopsis.contains(q, ignoreCase = true) -> {
                    val safeReason = if (epWatched) {
                        "$code • ${meta.title}: ${meta.synopsis.take(68)}…"
                    } else {
                        "$code • \"${canonicalTitle}\" (Spoiler-shielded synopsis match)"
                    }
                    75 to safeReason
                }
                else -> null
            }

            if (scoreAndReason != null) {
                val candidate = EpisodeKeywordMatch(
                    blockTmdbId = entry.catalog.tmdbId,
                    blockTitle = entry.catalog.title,
                    seriesTmdbId = seriesId,
                    seasonNumber = seasonNum,
                    episodeNumber = epNum,
                    episodeTitle = meta.title,
                    matchReasonLabel = scoreAndReason.second,
                    isEpisodeWatched = epWatched,
                    earthId = entry.catalog.earthId
                )
                if (bestMatch == null || scoreAndReason.first > bestMatch!!.first) {
                    bestMatch = scoreAndReason.first to candidate
                }
            }
        }
        return bestMatch?.second
    }

    /**
     * Searches all individual episodes across all active TV blocks, returning up to [limit] ranked hits.
     */
    fun searchEpisodesAcrossCatalog(
        activeEntries: List<TimelineEntryRelation>,
        rawQuery: String,
        limit: Int = 25
    ): List<EpisodeKeywordMatch> {
        val q = rawQuery.trim()
        if (q.length < 2) return emptyList()
        val hits = mutableListOf<Pair<Int, EpisodeKeywordMatch>>()

        for (entry in activeEntries) {
            if (entry.catalog.mediaType != MediaType.TV) continue
            val seriesId = extractSeriesTmdbId(entry.catalog) ?: continue
            val seasonNum = extractSeasonNumber(entry.catalog)
            val bounds = MultiverseRepository.parseEpisodeBounds(entry.catalog)
            val checkedSet = entry.watchState?.checkedEpisodeNumbers?.toSet().orEmpty()
            val watchedCount = entry.effectiveWatchedEpisodes
            val notesByEp = decodeEpisodeNotesMap(entry.watchState?.episodeNotesJson)

            bounds.forEachIndexed { indexInBlock, epNum ->
                val landmark = MultiverseRepository.landmarkEpisodeTitle(seriesId, seasonNum, epNum)
                val meta = OfflineEpisodeCatalog.resolveEpisode(seriesId, seasonNum, epNum, landmark)
                val canonicalTitle = OfflineEpisodeCatalog.resolveEpisode(seriesId, seasonNum, epNum, null).title
                val code = "S${seasonNum}E$epNum"
                val epWatched = entry.isWatched || epNum in checkedSet || indexInBlock < watchedCount
                val userNote = notesByEp[epNum].orEmpty()

                val scoreAndReason: Pair<Int, String>? = when {
                    canonicalTitle.equals(q, ignoreCase = true) || meta.title.equals(q, ignoreCase = true) ->
                        100 to "${entry.catalog.title} ($code)"
                    code.equals(q, ignoreCase = true) ->
                        95 to "${entry.catalog.title} ($code)"
                    canonicalTitle.contains(q, ignoreCase = true) || meta.title.contains(q, ignoreCase = true) ->
                        88 to "${entry.catalog.title} ($code)"
                    userNote.isNotBlank() && userNote.contains(q, ignoreCase = true) ->
                        84 to "${entry.catalog.title} ($code) • Note: $userNote"
                    meta.synopsis.contains(q, ignoreCase = true) -> {
                        val sub = if (epWatched) {
                            "${entry.catalog.title} ($code) • ${meta.synopsis.take(64)}…"
                        } else {
                            "${entry.catalog.title} ($code) • Spoiler-shielded synopsis match"
                        }
                        74 to sub
                    }
                    else -> null
                }

                if (scoreAndReason != null) {
                    hits += scoreAndReason.first to EpisodeKeywordMatch(
                        blockTmdbId = entry.catalog.tmdbId,
                        blockTitle = entry.catalog.title,
                        seriesTmdbId = seriesId,
                        seasonNumber = seasonNum,
                        episodeNumber = epNum,
                        episodeTitle = meta.title,
                        matchReasonLabel = scoreAndReason.second,
                        isEpisodeWatched = epWatched,
                        earthId = entry.catalog.earthId
                    )
                }
            }
        }

        return hits
            .sortedWith(
                compareByDescending<Pair<Int, EpisodeKeywordMatch>> { it.first }
                    .thenBy { it.second.seriesTmdbId }
                    .thenBy { it.second.seasonNumber }
                    .thenBy { it.second.episodeNumber }
            )
            .take(limit)
            .map { it.second }
    }

    /**
     * Wave 11 #1: Universal Cross-Tab Omni-Search across Timeline Projects, Individual Episodes,
     * 111 Codex Entries, Stinger Vault, 24 Actor Variants, 28 Directors/Showrunners/Composers,
     * 12 TVA Retcons, and Saved Watcher Briefings — 100% spoiler-guarded by active watched state.
     */
    fun executeOmniSearch(
        rawQuery: String,
        activeEntries: List<TimelineEntryRelation>,
        savedWatcherThreads: List<SavedWatcherThreadEntity> = emptyList(),
        categoryFilter: OmniSearchCategory = OmniSearchCategory.ALL,
        limitPerCategory: Int = 14
    ): List<OmniSearchResultItem> {
        val q = rawQuery.trim()
        if (q.isBlank()) return emptyList()
        val watchedIds = activeEntries.filter { it.isWatched }.mapTo(HashSet()) { it.catalog.tmdbId }
        val results = mutableListOf<OmniSearchResultItem>()

        // 1. Timeline Projects (Movies, TV Blocks, Specials, Shorts, Comic Pointers, Personal Notes)
        if (categoryFilter == OmniSearchCategory.ALL || categoryFilter == OmniSearchCategory.PROJECTS) {
            val projectHits = activeEntries.mapNotNull { entry ->
                val org = MarvelOrganization.fromCatalog(entry.catalog)
                val comic = ContentAdvisoryCatalog.comicSourcePointerFor(entry.catalog)
                val notes = entry.watchState?.continuityNotes.orEmpty()
                val formats = entry.watchState?.ownedFormats.orEmpty()
                val tags = entry.watchState?.watchedWithTags.orEmpty()

                val score = when {
                    entry.catalog.title.equals(q, ignoreCase = true) -> 105
                    entry.catalog.title.startsWith(q, ignoreCase = true) -> 98
                    entry.catalog.title.contains(q, ignoreCase = true) -> 90
                    notes.contains(q, ignoreCase = true) -> 85
                    comic.storylineTitle.contains(q, ignoreCase = true) ||
                        comic.creators.contains(q, ignoreCase = true) -> 80
                    entry.catalog.earthId.canonicalName.contains(q, ignoreCase = true) ||
                        entry.catalog.sagaName.contains(q, ignoreCase = true) ||
                        org.displayName.contains(q, ignoreCase = true) -> 76
                    formats.any { it.contains(q, ignoreCase = true) } ||
                        tags.any { it.contains(q, ignoreCase = true) } -> 74
                    entry.isWatched && entry.catalog.overview.contains(q, ignoreCase = true) -> 70
                    else -> 0
                }
                if (score <= 0) return@mapNotNull null

                val statusBadge = when {
                    entry.isWatched -> "✓ Watched"
                    entry.effectiveWatchedEpisodes > 0 -> "Ep ${entry.effectiveWatchedEpisodes}/${entry.totalEpisodes}"
                    else -> "${entry.catalog.earthId.canonicalName} • ${entry.catalog.inUniverseYearStart}"
                }
                val sub = buildString {
                    append("${org.shortBadge} • ${entry.catalog.mediaType.displayLabel}")
                    if (entry.catalog.episodeRangeLabel.isNotBlank()) {
                        append(" • ${entry.catalog.episodeRangeLabel}")
                    }
                    if (comic.storylineTitle.contains(q, ignoreCase = true)) {
                        append(" • Comic: ${comic.storylineTitle}")
                    } else if (notes.contains(q, ignoreCase = true)) {
                        append(" • Note: ${notes.take(45)}")
                    }
                }
                OmniSearchResultItem(
                    id = "proj:${entry.catalog.tmdbId}",
                    category = OmniSearchCategory.PROJECTS,
                    title = entry.catalog.title,
                    subtitle = sub,
                    badge = statusBadge,
                    relevanceScore = score,
                    accentEarthId = entry.catalog.earthId,
                    targetTmdbId = entry.catalog.tmdbId
                )
            }.sortedByDescending { it.relevanceScore }.take(limitPerCategory)
            results += projectHits
        }

        // 2. Individual TV Episodes & Episode Notes (auto-scrolls directly into WatchLogBottomSheet)
        if (categoryFilter == OmniSearchCategory.ALL || categoryFilter == OmniSearchCategory.EPISODES) {
            val epMatches = searchEpisodesAcrossCatalog(activeEntries, q, limit = limitPerCategory)
            results += epMatches.map { hit ->
                OmniSearchResultItem(
                    id = "ep:${hit.blockTmdbId}:${hit.episodeNumber}",
                    category = OmniSearchCategory.EPISODES,
                    title = "${hit.codeLabel} • ${hit.episodeTitle}",
                    subtitle = hit.matchReasonLabel,
                    badge = if (hit.isEpisodeWatched) "✓ Ep Seen" else "Jump to Ep",
                    relevanceScore = if (hit.episodeTitle.contains(q, ignoreCase = true)) 93 else 79,
                    accentEarthId = hit.earthId,
                    targetTmdbId = hit.blockTmdbId,
                    targetEpisodeNumber = hit.episodeNumber
                )
            }
        }

        // 3. 111 Lore Codex Entries (Heroes, Villains, Teams, Relics, Nexus Locations)
        if (categoryFilter == OmniSearchCategory.ALL || categoryFilter == OmniSearchCategory.CODEX) {
            val byId = activeEntries.associateBy { it.catalog.tmdbId }
            val codexHits = MultiverseCodexCatalog.CODEX_ENTRIES.mapNotNull { codex ->
                val score = when {
                    codex.name.equals(q, ignoreCase = true) -> 102
                    codex.name.contains(q, ignoreCase = true) -> 92
                    codex.searchKeywords.any { it.equals(q, ignoreCase = true) } -> 87
                    codex.subtitle.contains(q, ignoreCase = true) ||
                        codex.searchKeywords.any { it.contains(q, ignoreCase = true) } -> 81
                    codex.spoilerSafePremise.contains(q, ignoreCase = true) -> 75
                    else -> 0
                }
                if (score <= 0) return@mapNotNull null

                val appearances = codex.appearanceTmdbIds.mapNotNull { byId[it] }
                val report = MultiverseCodexCatalog.progressiveReport(
                    codex = codex,
                    appearances = appearances,
                    spoilerShieldOn = true
                )
                OmniSearchResultItem(
                    id = "codex:${codex.id}",
                    category = OmniSearchCategory.CODEX,
                    title = codex.name,
                    subtitle = "${codex.category.label} • ${report.statusLine}",
                    badge = "Codex",
                    relevanceScore = score,
                    targetCodexId = codex.id
                )
            }.sortedByDescending { it.relevanceScore }.take(limitPerCategory)
            results += codexHits
        }

        // 4. Post-Credits Stinger Vault (Strictly spoiler-guarded until parent movie/show is watched!)
        if (categoryFilter == OmniSearchCategory.ALL || categoryFilter == OmniSearchCategory.STINGERS) {
            val stingerHits = activeEntries
                .filter { it.catalog.postCreditsCount > 0 }
                .mapNotNull { entry ->
                    val analysis = MultiverseCodexCatalog.resolveStingerVaultAnalysis(entry, activeEntries)
                    val matchesWatchedText = entry.isWatched && (
                        entry.catalog.postCreditsHint.contains(q, ignoreCase = true) ||
                            analysis.payoffNote.contains(q, ignoreCase = true)
                        )
                    val matchesSafeTitleOrStatus = entry.catalog.title.contains(q, ignoreCase = true) ||
                        analysis.status.label.contains(q, ignoreCase = true) ||
                        q.equals("stinger", ignoreCase = true) ||
                        q.equals("post-credits", ignoreCase = true)

                    if (!matchesWatchedText && !matchesSafeTitleOrStatus) return@mapNotNull null

                    val safeSubtitle = if (entry.isWatched) {
                        "${entry.catalog.postCreditsCount} scene(s) • ${analysis.status.label}: ${analysis.payoffNote.take(68)}"
                    } else {
                        "${entry.catalog.postCreditsCount} scene(s) • ${analysis.status.label} (Spoiler-shielded until watched)"
                    }
                    OmniSearchResultItem(
                        id = "stinger:${entry.catalog.tmdbId}",
                        category = OmniSearchCategory.STINGERS,
                        title = "${entry.catalog.title} — Credits Stinger",
                        subtitle = safeSubtitle,
                        badge = if (analysis.isFullyVerifiedByViewer) "✓ Verified" else "${entry.catalog.postCreditsCount} Stinger(s)",
                        relevanceScore = if (matchesWatchedText) 84 else 73,
                        accentEarthId = entry.catalog.earthId,
                        targetTmdbId = entry.catalog.tmdbId,
                        openStingerVault = true
                    )
                }.sortedByDescending { it.relevanceScore }.take(limitPerCategory)
            results += stingerHits
        }

        // 5. Multiverse Actor Variants & Directors / Showrunners / Composers
        if (categoryFilter == OmniSearchCategory.ALL || categoryFilter == OmniSearchCategory.PEOPLE) {
            val actorHits = MultiverseCodexCatalog.ACTOR_VARIANT_DIRECTORY.mapNotNull { actor ->
                val gateUnlocked = actor.twistGateTmdbId == null || actor.twistGateTmdbId in watchedIds
                val visibleRoles = if (gateUnlocked) actor.rolesSummary else actor.spoilerSafeHook
                val matches = actor.actorName.contains(q, ignoreCase = true) ||
                    visibleRoles.contains(q, ignoreCase = true) ||
                    (gateUnlocked && actor.crossoverInsight.contains(q, ignoreCase = true))
                if (!matches) return@mapNotNull null

                OmniSearchResultItem(
                    id = "actor:${actor.id}",
                    category = OmniSearchCategory.PEOPLE,
                    title = actor.actorName,
                    subtitle = "Variant Cast • $visibleRoles",
                    badge = "Actor Variant",
                    relevanceScore = if (actor.actorName.contains(q, ignoreCase = true)) 91 else 78,
                    targetActorId = actor.id
                )
            }

            val creatorHits = MultiverseAnalyticsCalculator.computeCreatorAffinity(activeEntries)
                .mapNotNull { creator ->
                    val matches = creator.creatorName.contains(q, ignoreCase = true) ||
                        creator.roleSubtitle.contains(q, ignoreCase = true)
                    if (!matches) return@mapNotNull null
                    val ratingStr = creator.averageRating?.let { " • ★ %.2f".format(it) }.orEmpty()
                    OmniSearchResultItem(
                        id = "creator:${creator.creatorName}",
                        category = OmniSearchCategory.PEOPLE,
                        title = creator.creatorName,
                        subtitle = "${creator.watchedCount}/${creator.totalCount} watched$ratingStr • ${creator.roleSubtitle}",
                        badge = creator.category.label.trimEnd('s'),
                        relevanceScore = if (creator.creatorName.contains(q, ignoreCase = true)) 89 else 76,
                        targetCreatorName = creator.creatorName,
                        targetTmdbId = creator.creditTmdbIds.firstOrNull()
                    )
                }

            results += (actorHits + creatorHits)
                .sortedByDescending { it.relevanceScore }
                .take(limitPerCategory)
        }

        // 6. Saved Watcher AI Briefings & TVA Retcon / Continuity Dossiers
        if (categoryFilter == OmniSearchCategory.ALL || categoryFilter == OmniSearchCategory.WATCHER_RETCONS) {
            val watcherHits = savedWatcherThreads.mapNotNull { thread ->
                val matches = thread.headline.contains(q, ignoreCase = true) ||
                    thread.question.contains(q, ignoreCase = true) ||
                    thread.answerMarkdown.contains(q, ignoreCase = true)
                if (!matches) return@mapNotNull null
                OmniSearchResultItem(
                    id = "watcher:${thread.threadId}",
                    category = OmniSearchCategory.WATCHER_RETCONS,
                    title = thread.headline.ifBlank { thread.question },
                    subtitle = "Saved Watcher Briefing • Q: ${thread.question.take(64)}",
                    badge = if (thread.isPinned) "📌 Pinned AI" else "Watcher AI",
                    relevanceScore = if (thread.headline.contains(q, ignoreCase = true)) 86 else 77,
                    targetWatcherThreadId = thread.threadId
                )
            }

            val retconHits = MultiverseCodexCatalog.TIMELINE_DISCREPANCY_NOTES.mapNotNull { note ->
                val matches = note.title.contains(q, ignoreCase = true) ||
                    note.puzzleSummary.contains(q, ignoreCase = true) ||
                    note.eraTag.contains(q, ignoreCase = true)
                if (!matches) return@mapNotNull null
                OmniSearchResultItem(
                    id = "retcon:${note.id}",
                    category = OmniSearchCategory.WATCHER_RETCONS,
                    title = note.title,
                    subtitle = "TVA Retcon Dossier (${note.eraTag}) • ${note.puzzleSummary.take(68)}…",
                    badge = "Retcon Note",
                    relevanceScore = if (note.title.contains(q, ignoreCase = true)) 83 else 74,
                    targetRetconId = note.id,
                    targetTmdbId = note.relatedTmdbIds.firstOrNull()
                )
            }

            results += (watcherHits + retconHits)
                .sortedByDescending { it.relevanceScore }
                .take(limitPerCategory)
        }

        return results.sortedByDescending { it.relevanceScore }
    }
}
