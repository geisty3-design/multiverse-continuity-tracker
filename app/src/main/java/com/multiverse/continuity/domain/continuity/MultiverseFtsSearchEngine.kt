package com.multiverse.continuity.domain.continuity

import com.multiverse.continuity.core.model.MediaType
import com.multiverse.continuity.data.local.entity.EpisodeDetailEntity
import com.multiverse.continuity.data.local.entity.MultiverseSearchFtsEntity
import com.multiverse.continuity.data.local.entity.SavedWatcherThreadEntity
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import com.multiverse.continuity.data.preferences.SpoilerShieldLevel
import com.multiverse.continuity.data.repository.MultiverseRepository
import com.multiverse.continuity.data.repository.OfflineEpisodeCatalog
import com.multiverse.continuity.domain.lore.MultiverseCodexCatalog
import com.multiverse.continuity.domain.lore.WorldBuildingAndCameoCatalog
import kotlinx.serialization.json.Json
import kotlin.math.min

data class FtsQueryExecutionTelemetry(
    val results: List<OmniSearchResultItem>,
    val indexedDocumentCount: Int,
    val elapsedMicros: Long,
    val normalizedFtsMatchExpression: String
) {
    val elapsedMillisFormatted: String
        get() {
            val ms = elapsedMicros / 1000.0
            return if (ms < 1.0) "<1 ms" else "%.1f ms".format(ms)
        }
}

/**
 * Major Wave 15 (`v8.0.0`) #7:
 * Sub-Millisecond (`<5ms`) Full-Text Search Corpus Builder, SQLite FTS4/FTS5 `MATCH` Expression
 * Sanitizer, and In-Memory BM25-Weighted Inverted Prefix Index mirroring Room's `multiverse_search_fts`.
 *
 * Indexes:
 * - All 184+ `MediaCatalogEntity` titles, overviews, placement reasonings, handoff notes, and personal reviews
 * - 1,500+ offline TV episode titles & landmark synopses + cached TMDB `EpisodeDetailEntity` overviews + episode notes
 * - All 111 `MultiverseCodexCatalog` entries (spoiler-shield-aware progressive bios & search keywords)
 * - Relic Chain-of-Custody, Stan Lee & Multiverse Cameos, Mega-Corp Easter Eggs, Musical Leitmotifs, and Watcher Threads
 */
object MultiverseFtsSearchEngine {

    private val jsonCodec = Json {
        ignoreUnknownKeys = true
    }

    private val TOKEN_SPLIT_REGEX = Regex("""[^a-z0-9']+""")

    fun tokenize(text: String): List<String> =
        text.lowercase()
            .split(TOKEN_SPLIT_REGEX)
            .map { it.trim('\'') }
            .filter { it.length >= 2 }

    /**
     * Converts arbitrary user text into a safe SQLite FTS `MATCH` prefix query (e.g. `"turn, turn"` -> `"turn* turn*"`),
     * stripping reserved FTS operators (`NEAR`, `OR`, `AND`, `NOT`, quotes, colons, parens, hyphens)
     * so user input can never trigger a SQLite FTS syntax error.
     */
    fun buildSafeFtsMatchExpression(rawQuery: String): String {
        val reserved = setOf("and", "or", "not", "near")
        val tokens = tokenize(rawQuery)
            .filter { it !in reserved }
            .distinct()
            .take(8)
        if (tokens.isEmpty()) return ""
        return tokens.joinToString(" ") { "$it*" }
    }

    /**
     * Builds the complete Room v7 `multiverse_search_fts` document corpus from current active entries,
     * cached TMDB episode details, Codex entries, World-Building catalogs, and Saved Watcher briefings.
     */
    fun buildUnifiedFtsCorpus(
        entries: List<TimelineEntryRelation>,
        cachedEpisodes: List<EpisodeDetailEntity> = emptyList(),
        savedWatcherThreads: List<SavedWatcherThreadEntity> = emptyList(),
        spoilerShieldLevel: SpoilerShieldLevel = SpoilerShieldLevel.STRICT_FIRST_WATCH
    ): List<MultiverseSearchFtsEntity> {
        val docs = ArrayList<MultiverseSearchFtsEntity>(2200)
        val watchedSet = entries.filter { it.isWatched }.map { it.catalog.tmdbId }.toSet()
        val cachedEpMap = cachedEpisodes.associateBy { "${it.seriesTmdbId}:${it.seasonNumber}:${it.episodeNumber}" }

        // 1. Projects (Catalog + Personal Review Notes + Stinger Hints)
        for (entry in entries) {
            val cat = entry.catalog
            val ws = entry.watchState
            val personalNotes = ws?.continuityNotes?.trim().orEmpty()
            val revealTwist = spoilerShieldLevel.shouldRevealTwistOrCameo(entry.isWatched)
            val stingerBody = if (revealTwist) cat.postCreditsHint else ""

            docs += MultiverseSearchFtsEntity(
                docKey = "project:${cat.tmdbId}",
                category = OmniSearchCategory.PROJECTS.name,
                targetId = cat.tmdbId,
                title = cat.title,
                subtitle = listOfNotNull(
                    cat.episodeRangeLabel.takeIf { it.isNotBlank() },
                    cat.earthId.canonicalName,
                    "${cat.inUniverseYearStart}",
                    cat.sagaName
                ).joinToString(" • "),
                bodyText = listOf(
                    cat.overview,
                    cat.placementReasoning,
                    cat.crossoverHandoffNote,
                    cat.productionStudio,
                    stingerBody,
                    personalNotes,
                    ws?.watchedWithTags?.joinToString(" ").orEmpty()
                ).filter { it.isNotBlank() }.joinToString(" "),
                earthName = cat.earthId.name
            )

            // 2. All Offline + Cached TV Episodes & Personal Episode Notes
            if (cat.mediaType == MediaType.TV) {
                val seriesId = SmartQueueAndSearchEngine.extractSeriesTmdbId(cat) ?: 0
                val seasonNum = SmartQueueAndSearchEngine.extractSeasonNumber(cat)
                val bounds = MultiverseRepository.parseEpisodeBounds(cat)
                val checkedSet = ws?.checkedEpisodeNumbers.orEmpty().toSet()
                val epNotes: Map<String, String> = runCatching {
                    val raw = ws?.episodeNotesJson.orEmpty()
                    if (raw.isBlank() || raw == "{}") emptyMap()
                    else jsonCodec.decodeFromString<Map<String, String>>(raw)
                }.getOrDefault(emptyMap())

                for (epNum in bounds) {
                    val offlineEp = OfflineEpisodeCatalog.resolveEpisode(
                        seriesId = seriesId,
                        seasonNum = seasonNum,
                        epNum = epNum,
                        landmarkFallback = null
                    )
                    val cachedEp = cachedEpMap["$seriesId:$seasonNum:$epNum"]
                    val epTitle = cachedEp?.title?.takeIf { it.isNotBlank() } ?: offlineEp.title
                    val isEpWatched = entry.isWatched || epNum in checkedSet ||
                        (epNum - bounds.first) < entry.effectiveWatchedEpisodes
                    val revealEpSynopsis = spoilerShieldLevel.shouldRevealEpisodeSynopsis(isEpWatched)
                    val synopsis = if (revealEpSynopsis) {
                        listOfNotNull(
                            cachedEp?.overview?.takeIf { it.isNotBlank() },
                            offlineEp.synopsis.takeIf { it.isNotBlank() }
                        ).joinToString(" ")
                    } else {
                        ""
                    }
                    val myEpNote = epNotes[epNum.toString()]?.trim().orEmpty()

                    docs += MultiverseSearchFtsEntity(
                        docKey = "ep:${cat.tmdbId}:$epNum",
                        category = OmniSearchCategory.EPISODES.name,
                        targetId = "${cat.tmdbId}|$epNum",
                        title = "S${seasonNum}E$epNum • $epTitle",
                        subtitle = "${cat.title} • ${cat.earthId.canonicalName}",
                        bodyText = listOf(synopsis, myEpNote, cat.title).filter { it.isNotBlank() }.joinToString(" "),
                        earthName = cat.earthId.name
                    )
                }
            }
        }

        // 3. 111 Multiverse Codex Entries (Spoiler-Shielded Progressive Bios)
        for (codex in MultiverseCodexCatalog.CODEX_ENTRIES) {
            val unlockedMilestones = codex.milestones.filter { m ->
                spoilerShieldLevel == SpoilerShieldLevel.REWATCHER_OPEN || m.unlockAfterTmdbId in watchedSet
            }
            docs += MultiverseSearchFtsEntity(
                docKey = "codex:${codex.id}",
                category = OmniSearchCategory.CODEX.name,
                targetId = codex.id,
                title = codex.name,
                subtitle = "${codex.category.label} • ${codex.subtitle}",
                bodyText = buildList {
                    add(codex.spoilerSafePremise)
                    if (spoilerShieldLevel == SpoilerShieldLevel.REWATCHER_OPEN) {
                        add(codex.loreSummary)
                    }
                    addAll(codex.searchKeywords)
                    unlockedMilestones.forEach { m ->
                        add(m.chapterTitle)
                        add(m.chapterSummary)
                    }
                }.joinToString(" "),
                earthName = ""
            )
        }

        // 4. Relic Custody, Stan Lee & Creator Cameos, Mega-Corps, Leitmotifs & Saved Watcher Threads
        for (relic in WorldBuildingAndCameoCatalog.RELIC_CUSTODY_TIMELINES) {
            docs += MultiverseSearchFtsEntity(
                docKey = "relic:${relic.id}",
                category = OmniSearchCategory.WATCHER_RETCONS.name,
                targetId = "RELIC_CUSTODY|${relic.id}",
                title = relic.relicName,
                subtitle = "Relic Chain-of-Custody • ${relic.categoryTag}",
                bodyText = "${relic.summary} ${relic.steps.take(2).joinToString(" ") { it.holderOrGuardian }}",
                earthName = ""
            )
        }

        for (cameo in WorldBuildingAndCameoCatalog.STAN_LEE_AND_CREATOR_CAMEOS) {
            docs += MultiverseSearchFtsEntity(
                docKey = "creator_cameo:${cameo.id}",
                category = OmniSearchCategory.PEOPLE.name,
                targetId = "CAMEO_CHECKLIST|${cameo.tmdbId}",
                title = "${cameo.creatorName} Cameo (${cameo.projectLabel})",
                subtitle = "${cameo.creatorType.badgeLabel} • ${cameo.timestampHint}",
                bodyText = cameo.roleOrQuoteDescription,
                earthName = ""
            )
        }

        for (wb in WorldBuildingAndCameoCatalog.WORLD_BUILDING_INDEX) {
            docs += MultiverseSearchFtsEntity(
                docKey = "world:${wb.id}",
                category = OmniSearchCategory.WATCHER_RETCONS.name,
                targetId = "WORLD_EASTER_EGGS|${wb.id}",
                title = wb.organizationOrMotifName,
                subtitle = "${wb.categoryLabel} • ${wb.crossStudioSpanLabel}",
                bodyText = "${wb.summary} ${wb.easterEggHighlights.joinToString(" ")}",
                earthName = ""
            )
        }

        for (thread in savedWatcherThreads) {
            docs += MultiverseSearchFtsEntity(
                docKey = "watcher:${thread.threadId}",
                category = OmniSearchCategory.WATCHER_RETCONS.name,
                targetId = "WATCHER|${thread.threadId}",
                title = thread.headline.ifBlank { thread.question },
                subtitle = "Saved Watcher Briefing",
                bodyText = "${thread.question} ${thread.answerMarkdown}",
                earthName = ""
            )
        }

        return docs
    }

    /**
     * Sub-millisecond (`<5ms`) pre-tokenized inverted prefix index built over [MultiverseSearchFtsEntity].
     * Avoids main-thread disk I/O during rapid keystroke typing while ranking exact & prefix FTS hits
     * with field weights (`title = 8x`, `subtitle = 3x`, `bodyText = 1x`).
     */
    class CompiledFtsMemoryIndex internal constructor(
        val documents: List<MultiverseSearchFtsEntity>,
        private val invertedTokenToDocIds: Map<String, IntArray>,
        private val sortedVocabulary: List<String>,
        private val docTitleLower: Array<String>,
        private val docSubtitleLower: Array<String>,
        private val docBodyLower: Array<String>
    ) {
        fun searchIds(
            rawQuery: String,
            categoryFilter: OmniSearchCategory = OmniSearchCategory.ALL,
            limit: Int = 40
        ): Pair<List<MultiverseSearchFtsEntity>, Long> {
            val startNanos = System.nanoTime()
            val queryTokens = tokenize(rawQuery).distinct().take(6)
            if (queryTokens.isEmpty()) {
                return emptyList<MultiverseSearchFtsEntity>() to ((System.nanoTime() - startNanos) / 1000L)
            }

            val docScores = IntArray(documents.size)
            val docMatchedTokenCount = IntArray(documents.size)

            for (qToken in queryTokens) {
                val matchedForThisToken = BooleanArray(documents.size)

                // Binary search first vocabulary entry >= qToken for O(log V + K) prefix lookup
                var lo = 0
                var hi = sortedVocabulary.size
                while (lo < hi) {
                    val mid = (lo + hi) ushr 1
                    if (sortedVocabulary[mid] < qToken) lo = mid + 1 else hi = mid
                }

                var idx = lo
                while (idx < sortedVocabulary.size && sortedVocabulary[idx].startsWith(qToken)) {
                    val vocabWord = sortedVocabulary[idx]
                    val exactBonus = if (vocabWord == qToken) 2 else 1
                    val postings = invertedTokenToDocIds[vocabWord] ?: IntArray(0)
                    for (docIdx in postings) {
                        if (!matchedForThisToken[docIdx]) {
                            matchedForThisToken[docIdx] = true
                            docMatchedTokenCount[docIdx] += 1
                        }
                        var weight = exactBonus
                        if (docTitleLower[docIdx].contains(qToken)) weight += 10 * exactBonus
                        else if (docSubtitleLower[docIdx].contains(qToken)) weight += 4 * exactBonus
                        docScores[docIdx] += weight
                    }
                    idx++
                }
            }

            val requiredTokenMatches = queryTokens.size
            val cleanPhrase = rawQuery.trim().lowercase()
            val hits = ArrayList<Pair<Int, Int>>()
            for (docIdx in documents.indices) {
                if (docMatchedTokenCount[docIdx] < requiredTokenMatches) continue
                val doc = documents[docIdx]
                if (categoryFilter != OmniSearchCategory.ALL && doc.category != categoryFilter.name) {
                    continue
                }
                var finalScore = docScores[docIdx]
                if (docTitleLower[docIdx].contains(cleanPhrase)) finalScore += 35
                else if (docBodyLower[docIdx].contains(cleanPhrase)) finalScore += 12
                hits += docIdx to finalScore
            }

            hits.sortByDescending { it.second }
            val topDocs = hits.take(limit).map { documents[it.first] }
            val elapsedMicros = (System.nanoTime() - startNanos) / 1000L
            return topDocs to elapsedMicros
        }
    }

    fun compileMemoryIndex(corpus: List<MultiverseSearchFtsEntity>): CompiledFtsMemoryIndex {
        val postingsBuilder = HashMap<String, MutableList<Int>>(4096)
        val titleLower = Array(corpus.size) { "" }
        val subtitleLower = Array(corpus.size) { "" }
        val bodyLower = Array(corpus.size) { "" }

        for (i in corpus.indices) {
            val d = corpus[i]
            titleLower[i] = d.title.lowercase()
            subtitleLower[i] = d.subtitle.lowercase()
            bodyLower[i] = d.bodyText.lowercase()

            val uniqueTokens = HashSet<String>()
            uniqueTokens.addAll(tokenize(d.title))
            uniqueTokens.addAll(tokenize(d.subtitle))
            uniqueTokens.addAll(tokenize(d.bodyText))

            for (tok in uniqueTokens) {
                postingsBuilder.getOrPut(tok) { ArrayList(4) }.add(i)
            }
        }

        val intArrayMap = HashMap<String, IntArray>(postingsBuilder.size)
        for ((k, v) in postingsBuilder) {
            intArrayMap[k] = v.toIntArray()
        }
        val sortedVocab = intArrayMap.keys.sorted()
        return CompiledFtsMemoryIndex(
            documents = corpus,
            invertedTokenToDocIds = intArrayMap,
            sortedVocabulary = sortedVocab,
            docTitleLower = titleLower,
            docSubtitleLower = subtitleLower,
            docBodyLower = bodyLower
        )
    }

    /**
     * Executes FTS-accelerated Omni-Search merging sub-millisecond inverted FTS hits (catching deep
     * episode synopses, personal episode notes, and full overviews) with rich OmniSearch navigation targets.
     */
    fun executeFtsAcceleratedOmniSearch(
        rawQuery: String,
        compiledIndex: CompiledFtsMemoryIndex,
        activeEntries: List<TimelineEntryRelation>,
        savedWatcherThreads: List<SavedWatcherThreadEntity>,
        spoilerShieldLevel: SpoilerShieldLevel = SpoilerShieldLevel.STRICT_FIRST_WATCH,
        categoryFilter: OmniSearchCategory = OmniSearchCategory.ALL,
        limitPerCategory: Int = 12
    ): FtsQueryExecutionTelemetry {
        val startNanos = System.nanoTime()
        val ftsExpr = buildSafeFtsMatchExpression(rawQuery)
        if (ftsExpr.isBlank()) {
            return FtsQueryExecutionTelemetry(
                results = emptyList(),
                indexedDocumentCount = compiledIndex.documents.size,
                elapsedMicros = (System.nanoTime() - startNanos) / 1000L,
                normalizedFtsMatchExpression = ""
            )
        }

        // 1. Primary rich navigation results from SmartQueueAndSearchEngine
        val richResults = SmartQueueAndSearchEngine.executeOmniSearch(
            rawQuery = rawQuery,
            activeEntries = activeEntries,
            savedWatcherThreads = savedWatcherThreads,
            spoilerShieldLevel = spoilerShieldLevel,
            categoryFilter = categoryFilter,
            limitPerCategory = limitPerCategory
        )

        // 2. Deep FTS synopsis & multi-token matches from Room FTS corpus
        val (ftsDocs, _) = compiledIndex.searchIds(
            rawQuery = rawQuery,
            categoryFilter = categoryFilter,
            limit = min(40, limitPerCategory * 4)
        )

        val existingKeys = HashSet<String>()
        richResults.forEach { item ->
            item.targetTmdbId?.let { tid ->
                if (item.targetEpisodeNumber != null) {
                    existingKeys += "ep:$tid:${item.targetEpisodeNumber}"
                } else {
                    existingKeys += "project:$tid"
                }
            }
            item.targetCodexId?.let { existingKeys += "codex:$it" }
            item.targetWatcherThreadId?.let { existingKeys += "watcher:$it" }
        }

        val entryById = activeEntries.associateBy { it.catalog.tmdbId }
        val extraFtsItems = mutableListOf<OmniSearchResultItem>()

        for ((rankIdx, doc) in ftsDocs.withIndex()) {
            if (doc.docKey in existingKeys) continue
            val cat = runCatching { OmniSearchCategory.valueOf(doc.category) }
                .getOrDefault(OmniSearchCategory.PROJECTS)
            val score = (88 - rankIdx).coerceAtLeast(30)

            when {
                doc.docKey.startsWith("ep:") -> {
                    val parts = doc.targetId.split("|")
                    val tmdbId = parts.getOrNull(0) ?: continue
                    val epNum = parts.getOrNull(1)?.toIntOrNull() ?: continue
                    val parent = entryById[tmdbId]
                    extraFtsItems += OmniSearchResultItem(
                        id = "fts_${doc.docKey}",
                        category = OmniSearchCategory.EPISODES,
                        title = doc.title,
                        subtitle = doc.subtitle,
                        badge = "FTS Synopsis",
                        relevanceScore = score,
                        accentEarthId = parent?.catalog?.earthId,
                        targetTmdbId = tmdbId,
                        targetEpisodeNumber = epNum
                    )
                }

                doc.docKey.startsWith("project:") -> {
                    val parent = entryById[doc.targetId]
                    extraFtsItems += OmniSearchResultItem(
                        id = "fts_${doc.docKey}",
                        category = OmniSearchCategory.PROJECTS,
                        title = doc.title,
                        subtitle = doc.subtitle,
                        badge = "FTS Match",
                        relevanceScore = score,
                        accentEarthId = parent?.catalog?.earthId,
                        targetTmdbId = doc.targetId
                    )
                }

                doc.docKey.startsWith("codex:") -> {
                    extraFtsItems += OmniSearchResultItem(
                        id = "fts_${doc.docKey}",
                        category = OmniSearchCategory.CODEX,
                        title = doc.title,
                        subtitle = doc.subtitle,
                        badge = "FTS Codex",
                        relevanceScore = score,
                        targetCodexId = doc.targetId
                    )
                }

                doc.docKey.startsWith("relic:") -> {
                    extraFtsItems += OmniSearchResultItem(
                        id = "fts_${doc.docKey}",
                        category = OmniSearchCategory.WATCHER_RETCONS,
                        title = doc.title,
                        subtitle = doc.subtitle,
                        badge = "FTS Relic",
                        relevanceScore = score,
                        targetArchiveSubView = "RELIC_CUSTODY"
                    )
                }

                doc.docKey.startsWith("watcher:") -> {
                    val threadId = doc.targetId.substringAfter("WATCHER|")
                    extraFtsItems += OmniSearchResultItem(
                        id = "fts_${doc.docKey}",
                        category = OmniSearchCategory.WATCHER_RETCONS,
                        title = doc.title,
                        subtitle = doc.subtitle,
                        badge = "FTS AI Thread",
                        relevanceScore = score,
                        targetWatcherThreadId = threadId
                    )
                }
            }
        }

        val combined = (richResults + extraFtsItems)
            .distinctBy { it.id }
            .sortedByDescending { it.relevanceScore }

        val elapsedMicros = (System.nanoTime() - startNanos) / 1000L
        return FtsQueryExecutionTelemetry(
            results = combined,
            indexedDocumentCount = compiledIndex.documents.size,
            elapsedMicros = elapsedMicros,
            normalizedFtsMatchExpression = ftsExpr
        )
    }
}
