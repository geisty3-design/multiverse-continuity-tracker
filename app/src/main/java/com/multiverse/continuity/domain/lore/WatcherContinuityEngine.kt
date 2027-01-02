package com.multiverse.continuity.domain.lore

import android.content.Context
import com.multiverse.continuity.core.model.EarthId
import com.multiverse.continuity.data.local.entity.CustomWatchlistEntity
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import com.multiverse.continuity.data.remote.gemini.CreateInteractionRequestDto
import com.multiverse.continuity.data.remote.gemini.GeminiInteractionsApiService
import com.multiverse.continuity.data.remote.gemini.TextJsonSchemaResponseFormatDto
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID

data class WatcherReply(
    val title: String,
    val answerMarkdown: String,
    val isPoweredByGemini: Boolean,
    val spoilerShieldActive: Boolean,
    val citedTmdbIds: List<String> = emptyList(),
    val suggestedFollowUps: List<String> = emptyList()
)

enum class WatcherMoodVibe(val label: String, val keywords: List<String>) {
    ANY("Any Vibe", emptyList()),
    STREET_LEVEL(
        "Street-Level & Noir",
        listOf("daredevil", "punisher", "jessica", "luke cage", "iron fist", "defenders", "hawkeye", "echo", "spider-man", "hell's kitchen", "kingpin", "noir", "crime", "street")
    ),
    SPY_TACTICAL(
        "Spy & Tactical",
        listOf("winter soldier", "s.h.i.e.l.d.", "shield", "carter", "widow", "thunderbolts", "secret invasion", "falcon", "brave new world", "hydra", "spy", "espionage", "tactical")
    ),
    COSMIC(
        "Cosmic & Space",
        listOf("guardians", "thor", "marvels", "captain marvel", "eternals", "fantastic four", "galactus", "nova", "thanos", "cosmic", "space", "knowhere")
    ),
    MYSTIC_SUPERNATURAL(
        "Mystic & Supernatural",
        listOf("strange", "wanda", "agatha", "darkhold", "werewolf", "blade", "ghost rider", "moon knight", "shang-chi", "mystic", "magic", "witch", "supernatural", "horror")
    ),
    MULTIVERSE_MUTANTS(
        "Multiverse & Mutants",
        listOf("loki", "what if", "x-men", "deadpool", "wolverine", "spider-verse", "doomsday", "secret wars", "tva", "incursion", "mutant", "multiverse", "variant")
    )
}

data class TimeGapRefresherPrompt(
    val upcomingEntry: TimelineEntryRelation,
    val priorWatchedEntry: TimelineEntryRelation,
    val daysSinceWatched: Long,
    val connectionReason: String = "Direct Prerequisite"
)

data class MoodTimeParsedIntent(
    val mood: WatcherMoodVibe,
    val maxMinutesBudget: Int,
    val summaryLabel: String
)

data class MoodRecommendationItem(
    val entry: TimelineEntryRelation,
    val sessionMinutes: Int,
    val prereqsMet: Boolean,
    val matchReason: String
)

data class QuizMasteryRankProgress(
    val currentTitle: String,
    val nextTitle: String?,
    val currentScore: Int,
    val nextTargetScore: Int,
    val progressFraction: Float
)

@Serializable
private data class GeminiWatcherJsonDto(
    val headline: String,
    val continuityBriefing: String,
    val citedTmdbIds: List<String> = emptyList(),
    val followUpQuestions: List<String> = emptyList()
)

@Serializable
private data class GeminiQuizJsonDto(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val sourceTitle: String
)

@Serializable
private data class GeminiWatchlistJsonDto(
    val listTitle: String,
    val description: String,
    val tmdbIds: List<String>
)

/**
 * Wave 7 — "Ask The Watcher" 2.0 Continuity Intelligence Engine:
 * 1. Dedicated "Before You Press Play" 60-Second Spoiler-Free Primer Synthesizer
 * 2. Multi-Turn Conversational Q&A with Grounded Tappable Citations & Follow-Up Prompts
 * 3. Rewatch-Aware >180-Day Time-Gap Refresher Detection & Recaps (Prerequisites + Same-Series TV Blocks)
 * 4. Natural-Language + Chip Mood & Available-Time Recommender
 * 5. Hybrid Gemini AI + Deterministic 111-Codex Natural-Language Custom Watchlist Builder
 * 6. 6-Tier Quiz Mastery Progression & Spoiler-Guarded Dynamic Trivia Generator
 */
class WatcherContinuityEngine(
    private val geminiApi: GeminiInteractionsApiService,
    private val apiKeyProvider: suspend () -> String?,
    private val json: Json = Json { ignoreUnknownKeys = true },
    private val onDeviceNanoEnabledProvider: suspend () -> Boolean = { false },
    private val appContext: Context? = null
) {
    companion object {
        /**
         * Wave 7 #6: Unlockable Watcher Quiz Mastery Titles based on best streak & unique mastered questions.
         */
        fun computeQuizMasteryTitle(uniqueMasteredCount: Int, bestStreak: Int): String = when {
            uniqueMasteredCount >= 32 || bestStreak >= 20 -> "Living Tribunal of Continuity • All-Seeing Archivist"
            uniqueMasteredCount >= 20 || bestStreak >= 15 -> "Oathkeeper of Uatu • Fifth-Dimensional Archivist"
            uniqueMasteredCount >= 12 || bestStreak >= 10 -> "Guardian of the Multiverse"
            uniqueMasteredCount >= 6 || bestStreak >= 5 -> "TVA Senior Continuity Analyst"
            uniqueMasteredCount >= 2 || bestStreak >= 2 -> "Kamar-Taj Lore Apprentice"
            else -> "Sacred Timeline Initiate"
        }

        fun computeQuizMasteryProgress(uniqueMasteredCount: Int, bestStreak: Int): QuizMasteryRankProgress {
            val effectiveScore = maxOf(uniqueMasteredCount, bestStreak)
            val tiers = listOf(
                0 to "Sacred Timeline Initiate",
                2 to "Kamar-Taj Lore Apprentice",
                6 to "TVA Senior Continuity Analyst",
                12 to "Guardian of the Multiverse",
                20 to "Oathkeeper of Uatu • Fifth-Dimensional Archivist",
                32 to "Living Tribunal of Continuity • All-Seeing Archivist"
            )
            val currentTitle = computeQuizMasteryTitle(uniqueMasteredCount, bestStreak)
            val idx = tiers.indexOfLast { effectiveScore >= it.first }.coerceAtLeast(0)
            val currentFloor = tiers[idx].first
            val nextPair = tiers.getOrNull(idx + 1)
            return if (nextPair == null) {
                QuizMasteryRankProgress(
                    currentTitle = currentTitle,
                    nextTitle = null,
                    currentScore = effectiveScore,
                    nextTargetScore = currentFloor,
                    progressFraction = 1f
                )
            } else {
                val span = (nextPair.first - currentFloor).coerceAtLeast(1)
                val frac = ((effectiveScore - currentFloor).toFloat() / span.toFloat()).coerceIn(0f, 1f)
                QuizMasteryRankProgress(
                    currentTitle = currentTitle,
                    nextTitle = nextPair.second,
                    currentScore = effectiveScore,
                    nextTargetScore = nextPair.first,
                    progressFraction = frac
                )
            }
        }

        private fun mostRecentWatchLocalDate(entry: TimelineEntryRelation): LocalDate? {
            val ws = entry.watchState ?: return null
            val candidateDates = buildList {
                ws.watchedDate?.takeIf { it.length >= 10 }?.let { add(it.take(10)) }
                ws.rewatchHistoryDates.forEach { d ->
                    if (d.length >= 10) add(d.take(10))
                }
            }
            return candidateDates
                .mapNotNull { raw -> runCatching { LocalDate.parse(raw) }.getOrNull() }
                .maxOrNull()
        }

        private fun tvSeriesRootKey(tmdbId: String): String? {
            if (!tmdbId.startsWith("tv:")) return null
            val parts = tmdbId.split(":")
            return if (parts.size >= 2) "tv:${parts[1]}" else null
        }

        /**
         * Wave 7 #3: Detects unwatched projects whose direct prerequisite OR prior same-series TV season/block
         * was most recently watched (accounting for rewatches!) >= [minGapDays] ago.
         */
        fun detectTimeGapRefreshers(
            activeEntries: List<TimelineEntryRelation>,
            today: LocalDate = LocalDate.now(),
            minGapDays: Long = 180L
        ): List<TimeGapRefresherPrompt> {
            val ordered = activeEntries.sortedBy { it.effectiveNarrativeSortKey }
            val byId = ordered.associateBy { it.catalog.tmdbId }
            val prompts = mutableListOf<TimeGapRefresherPrompt>()
            val seenUpcomingIds = HashSet<String>()

            // 1) Direct prerequisite time gaps
            for (entry in ordered) {
                if (entry.isWatched) continue
                for (prereqId in entry.catalog.prerequisiteTmdbIds) {
                    val prereq = byId[prereqId] ?: continue
                    if (!prereq.isWatched) continue
                    val latestDate = mostRecentWatchLocalDate(prereq) ?: continue
                    val daysElapsed = ChronoUnit.DAYS.between(latestDate, today)
                    if (daysElapsed >= minGapDays) {
                        seenUpcomingIds += entry.catalog.tmdbId
                        prompts += TimeGapRefresherPrompt(
                            upcomingEntry = entry,
                            priorWatchedEntry = prereq,
                            daysSinceWatched = daysElapsed,
                            connectionReason = "Direct Prerequisite"
                        )
                        break
                    }
                }
                if (prompts.size >= 5) return prompts
            }

            // 2) Same-series TV season / split-episode block time gaps
            val watchedBySeriesRoot = ordered
                .filter { it.isWatched && tvSeriesRootKey(it.catalog.tmdbId) != null }
                .groupBy { tvSeriesRootKey(it.catalog.tmdbId)!! }

            for (entry in ordered) {
                if (entry.isWatched || entry.catalog.tmdbId in seenUpcomingIds) continue
                val root = tvSeriesRootKey(entry.catalog.tmdbId) ?: continue
                val priorSameSeries = watchedBySeriesRoot[root]
                    ?.lastOrNull { it.effectiveNarrativeSortKey < entry.effectiveNarrativeSortKey }
                    ?: continue
                val latestDate = mostRecentWatchLocalDate(priorSameSeries) ?: continue
                val daysElapsed = ChronoUnit.DAYS.between(latestDate, today)
                if (daysElapsed >= minGapDays) {
                    seenUpcomingIds += entry.catalog.tmdbId
                    prompts += TimeGapRefresherPrompt(
                        upcomingEntry = entry,
                        priorWatchedEntry = priorSameSeries,
                        daysSinceWatched = daysElapsed,
                        connectionReason = "Prior Season / Split Block"
                    )
                    if (prompts.size >= 5) break
                }
            }
            return prompts
        }

        /**
         * Wave 7 #4: Parses a natural-language mood + time sentence such as
         * "I have 90 minutes and want street-level espionage" or "45m mystic episode tonight".
         */
        fun parseMoodAndRuntimePrompt(prompt: String): MoodTimeParsedIntent {
            val q = prompt.trim().lowercase()
            var detectedMinutes = 0

            val hourMinMatch = Regex("""(\d+)\s*(?:hr|hrs|hour|hours)(?:\s*(\d+)\s*(?:m|min|mins|minutes))?""").find(q)
            val minOnlyMatch = Regex("""(\d+)\s*(?:m|min|mins|minute|minutes)\b""").find(q)
            when {
                hourMinMatch != null -> {
                    val hrs = hourMinMatch.groupValues[1].toIntOrNull() ?: 0
                    val extraMins = hourMinMatch.groupValues.getOrNull(2)?.toIntOrNull() ?: 0
                    detectedMinutes = (hrs * 60 + extraMins).coerceIn(20, 360)
                }
                minOnlyMatch != null -> {
                    detectedMinutes = (minOnlyMatch.groupValues[1].toIntOrNull() ?: 0).coerceIn(15, 360)
                }
                q.contains("quick") || q.contains("short") || q.contains("episode") -> {
                    detectedMinutes = 50
                }
                q.contains("movie night") || q.contains("feature") -> {
                    detectedMinutes = 160
                }
            }

            val bestMood = WatcherMoodVibe.entries
                .filter { it != WatcherMoodVibe.ANY }
                .map { vibe ->
                    val hits = vibe.keywords.count { kw -> q.contains(kw) }
                    vibe to hits
                }
                .maxByOrNull { it.second }
                ?.takeIf { it.second > 0 }
                ?.first
                ?: WatcherMoodVibe.ANY

            val timeText = if (detectedMinutes > 0) "≤${detectedMinutes}m" else "Any Runtime"
            return MoodTimeParsedIntent(
                mood = bestMood,
                maxMinutesBudget = detectedMinutes,
                summaryLabel = "${bestMood.label} • $timeText"
            )
        }

        fun recommendWithReasons(
            mood: WatcherMoodVibe,
            maxMinutesBudget: Int,
            activeEntries: List<TimelineEntryRelation>
        ): List<MoodRecommendationItem> {
            val watchedIds = activeEntries.filter { it.isWatched }.mapTo(HashSet()) { it.catalog.tmdbId }
            val unwatched = activeEntries
                .filter { !it.isWatched }
                .sortedBy { it.effectiveNarrativeSortKey }

            return unwatched.mapNotNull { entry ->
                val sessionMinutes = if (entry.isTvMultiEpisode) {
                    entry.nextUnwatchedEpisodeMeta?.second?.runtimeMinutes
                        ?: (entry.catalog.runtimeMinutes / entry.totalEpisodes.coerceAtLeast(1)).coerceIn(20, 60)
                } else {
                    entry.catalog.runtimeMinutes
                }
                if (maxMinutesBudget > 0 && sessionMinutes > maxMinutesBudget) {
                    return@mapNotNull null
                }

                val haystack = (
                    entry.catalog.title + " " +
                        entry.catalog.sagaName + " " +
                        entry.catalog.placementReasoning + " " +
                        entry.catalog.productionStudio
                    ).lowercase()

                val keywordHits = mood.keywords.count { haystack.contains(it) }
                val matchesMood = when (mood) {
                    WatcherMoodVibe.ANY -> true
                    WatcherMoodVibe.MULTIVERSE_MUTANTS ->
                        entry.catalog.earthId != EarthId.EARTH_616 || keywordHits > 0
                    else -> keywordHits > 0
                }
                if (!matchesMood) return@mapNotNull null

                val prereqsMet = entry.catalog.prerequisiteTmdbIds.all { it in watchedIds }
                val inProgressBoost = if (entry.effectiveWatchedEpisodes > 0) 55 else 0
                val score = (if (prereqsMet) 110 else 25) + inProgressBoost + (keywordHits * 12)

                val reason = buildString {
                    if (entry.effectiveWatchedEpisodes > 0) {
                        append("In Progress (Ep ${entry.effectiveWatchedEpisodes}/${entry.totalEpisodes}) • ~${sessionMinutes}m next ep")
                    } else if (entry.isTvMultiEpisode) {
                        append("Series Block • ~${sessionMinutes}m/ep")
                    } else {
                        append("${sessionMinutes}m Feature")
                    }
                    append(if (prereqsMet) " • ✓ All Prerequisites Met" else " • Has Unwatched Prereqs")
                }
                Triple(entry, score, MoodRecommendationItem(entry, sessionMinutes, prereqsMet, reason))
            }
                .sortedWith(
                    compareByDescending<Triple<TimelineEntryRelation, Int, MoodRecommendationItem>> { it.second }
                        .thenBy { it.first.effectiveNarrativeSortKey }
                )
                .take(8)
                .map { it.third }
        }

        /**
         * Wave 7 #4: Mood & Available-Time Recommender ranking unwatched continuity blocks.
         */
        fun recommendByMoodAndRuntime(
            mood: WatcherMoodVibe,
            maxMinutesBudget: Int,
            activeEntries: List<TimelineEntryRelation>
        ): List<TimelineEntryRelation> =
            recommendWithReasons(mood, maxMinutesBudget, activeEntries).map { it.entry }

        /**
         * Wave 7 #5: Deterministic Natural-Language Custom Watchlist Builder matching all 111 Codex entries,
         * 24 Actor Variants, 6 Thematic Tracks, 12 Retcons, Earth designations, and placement reasoning.
         */
        fun buildWatchlistFromNaturalPrompt(
            naturalPrompt: String,
            activeEntries: List<TimelineEntryRelation>,
            unwatchedOnly: Boolean = false
        ): CustomWatchlistEntity {
            val clean = naturalPrompt.trim()
            val qLower = clean.lowercase()
            val byId = activeEntries.associateBy { it.catalog.tmdbId }
            val collectedIds = linkedSetOf<String>()

            // 1. Check matching Codex Entries (111 entries)
            MultiverseCodexCatalog.CODEX_ENTRIES.forEach { codex ->
                if (qLower.contains(codex.name.lowercase()) ||
                    codex.searchKeywords.any { kw -> kw.length >= 3 && qLower.contains(kw) }
                ) {
                    codex.appearanceTmdbIds.filter { it in byId }.forEach { collectedIds += it }
                }
            }

            // 2. Check matching Actor Variant entries (24 actors)
            MultiverseCodexCatalog.ACTOR_VARIANT_DIRECTORY.forEach { actor ->
                if (qLower.contains(actor.actorName.lowercase())) {
                    actor.featuredTmdbIds.filter { it in byId }.forEach { collectedIds += it }
                }
            }

            // 3. Check matching Curated Thematic Tracks
            MultiverseCodexCatalog.CURATED_THEMATIC_TRACKS.forEach { track ->
                if (qLower.contains(track.title.lowercase())) {
                    track.tmdbIds.filter { it in byId }.forEach { collectedIds += it }
                }
            }

            // 4. Token search across catalog titles, Earths, studios & reasoning
            val stopWords = setOf(
                "every", "all", "the", "with", "about", "build", "make", "watchlist", "playlist",
                "episodes", "movies", "arc", "and", "for", "from", "only", "unwatched", "show", "me"
            )
            val tokens = qLower.split(Regex("""[^a-z0-9'-]+"""))
                .filter { it.length >= 3 && it !in stopWords }

            if (tokens.isNotEmpty()) {
                activeEntries.sortedBy { it.effectiveNarrativeSortKey }.forEach { entry ->
                    val hay = (
                        entry.catalog.title + " " +
                            entry.catalog.earthId.canonicalName + " " +
                            entry.catalog.sagaName + " " +
                            entry.catalog.productionStudio + " " +
                            entry.catalog.placementReasoning + " " +
                            entry.catalog.postCreditsHint
                        ).lowercase()
                    val requiredMatches = if (tokens.size >= 3) 2 else 1
                    if (tokens.count { tok -> hay.contains(tok) } >= requiredMatches) {
                        collectedIds += entry.catalog.tmdbId
                    }
                }
            }

            if (collectedIds.isEmpty()) {
                MultiverseCodexCatalog.CURATED_THEMATIC_TRACKS.first().tmdbIds
                    .filter { it in byId }
                    .forEach { collectedIds += it }
            }

            val orderedEntries = collectedIds
                .mapNotNull { byId[it] }
                .filter { !unwatchedOnly || !it.isWatched }
                .sortedBy { it.effectiveNarrativeSortKey }
                .take(36)

            val totalMins = orderedEntries.sumOf { it.remainingRuntimeMinutes.takeIf { m -> unwatchedOnly } ?: it.catalog.runtimeMinutes }
            val hrs = totalMins / 60
            val mins = totalMins % 60
            val prettyTitle = clean.replaceFirstChar { it.uppercase() }.take(46).ifBlank { "Road to Doomsday" }

            return CustomWatchlistEntity(
                listId = "watcher_${UUID.randomUUID()}",
                name = "Watcher Arc: $prettyTitle",
                description = "Assembled by The Watcher (${orderedEntries.size} blocks • ${hrs}h ${mins}m)",
                tmdbIds = orderedEntries.map { it.catalog.tmdbId },
                createdAtEpochMs = System.currentTimeMillis()
            )
        }
    }

    /**
     * Wave 7 #5: Hybrid Gemini AI + Offline Watchlist Assembler.
     */
    suspend fun buildSmartWatchlist(
        naturalPrompt: String,
        activeEntries: List<TimelineEntryRelation>,
        unwatchedOnly: Boolean = false
    ): CustomWatchlistEntity {
        val offlineFallback = buildWatchlistFromNaturalPrompt(naturalPrompt, activeEntries, unwatchedOnly)
        val apiKey = apiKeyProvider()?.trim()?.takeIf { it.isNotEmpty() } ?: return offlineFallback
        val byId = activeEntries.associateBy { it.catalog.tmdbId }

        return runCatching {
            val catalogIndex = activeEntries
                .filter { !unwatchedOnly || !it.isWatched }
                .sortedBy { it.effectiveNarrativeSortKey }
                .joinToString("\n") { e ->
                    "${e.catalog.tmdbId} | ${e.catalog.title} (${e.catalog.earthId.canonicalName}, ${e.catalog.inUniverseYearStart})"
                }

            val prompt = buildString {
                appendLine("You are Uatu The Watcher assembling an ordered Marvel Multiverse watchlist from the catalog below.")
                appendLine("USER REQUEST: ${naturalPrompt.trim()}")
                appendLine("Select between 4 and 28 exact tmdbIds from the catalog that best fulfill this continuity arc.")
                appendLine("CATALOG:")
                appendLine(catalogIndex)
            }

            val schema = buildJsonObject {
                put("type", "object")
                put(
                    "properties",
                    buildJsonObject {
                        put("listTitle", buildJsonObject { put("type", "string") })
                        put("description", buildJsonObject { put("type", "string") })
                        put(
                            "tmdbIds",
                            buildJsonObject {
                                put("type", "array")
                                put("items", buildJsonObject { put("type", "string") })
                            }
                        )
                    }
                )
                put(
                    "required",
                    buildJsonArray {
                        add(JsonPrimitive("listTitle"))
                        add(JsonPrimitive("description"))
                        add(JsonPrimitive("tmdbIds"))
                    }
                )
            }

            val resp = geminiApi.createInteraction(
                apiKey = apiKey,
                body = CreateInteractionRequestDto(
                    model = CreateInteractionRequestDto.DEFAULT_GEMINI_MODEL,
                    input = prompt,
                    store = false,
                    responseFormat = TextJsonSchemaResponseFormatDto(schema = schema)
                )
            )
            val raw = resp.extractOutputText() ?: return@runCatching offlineFallback
            val dto = json.decodeFromString<GeminiWatchlistJsonDto>(raw)
            val validOrdered = dto.tmdbIds
                .mapNotNull { byId[it] }
                .filter { !unwatchedOnly || !it.isWatched }
                .distinctBy { it.catalog.tmdbId }
                .sortedBy { it.effectiveNarrativeSortKey }
                .map { it.catalog.tmdbId }

            if (validOrdered.isEmpty()) return@runCatching offlineFallback
            CustomWatchlistEntity(
                listId = "watcher_${UUID.randomUUID()}",
                name = dto.listTitle.take(54).ifBlank { offlineFallback.name },
                description = "✨ Watcher AI • ${dto.description.take(90)} (${validOrdered.size} blocks)",
                tmdbIds = validOrdered,
                createdAtEpochMs = System.currentTimeMillis()
            )
        }.getOrDefault(offlineFallback)
    }

    /**
     * Wave 7 #1: Dedicated 60-Second "Before You Press Play" Spoiler-Free Primer Synthesizer.
     * Summarizes ONLY watched prerequisite threads, watched post-credits lead-ins, user notes,
     * and active Codex character arcs carrying into [targetEntry], never spoiling [targetEntry] itself!
     */
    suspend fun generateBeforeYouPressPlayPrimer(
        targetEntry: TimelineEntryRelation,
        activeEntries: List<TimelineEntryRelation>
    ): WatcherReply {
        val byId = activeEntries.associateBy { it.catalog.tmdbId }
        val directPrereqs = targetEntry.catalog.prerequisiteTmdbIds.mapNotNull { byId[it] }
        val watchedDirectPrereqs = directPrereqs.filter { it.isWatched }
        val unwatchedDirectPrereqs = directPrereqs.filter { !it.isWatched }

        // Also gather 2nd-hop watched prerequisites for deep context
        val transitiveWatchedPrereqs = watchedDirectPrereqs
            .flatMap { p -> p.catalog.prerequisiteTmdbIds.mapNotNull { byId[it] } }
            .filter { it.isWatched && it.catalog.tmdbId !in watchedDirectPrereqs.map { d -> d.catalog.tmdbId } }
            .distinctBy { it.catalog.tmdbId }
            .take(4)

        val relevantCodexArcs = MultiverseCodexCatalog.CODEX_ENTRIES.filter { codex ->
            targetEntry.catalog.tmdbId in codex.appearanceTmdbIds &&
                codex.appearanceTmdbIds.any { id -> id != targetEntry.catalog.tmdbId && byId[id]?.isWatched == true }
        }.take(3)

        val apiKey = apiKeyProvider()?.trim()?.takeIf { it.isNotEmpty() }
        if (apiKey != null) {
            val geminiPrimer = runCatching {
                val watchedContext = (watchedDirectPrereqs + transitiveWatchedPrereqs).joinToString("\n") { p ->
                    val stinger = p.catalog.postCreditsHint.takeIf { it.isNotBlank() }?.let { " | Post-Credits: $it" }.orEmpty()
                    val userNote = p.watchState?.continuityNotes?.takeIf { it.isNotBlank() }?.let { " | Viewer Note: $it" }.orEmpty()
                    "- [${p.catalog.tmdbId}] ${p.catalog.title} (${p.catalog.earthId.canonicalName}, Year ${p.catalog.inUniverseYearStart}): ${p.catalog.placementReasoning}$stinger$userNote"
                }.ifBlank { "No direct prerequisites watched yet." }

                val unwatchedWarn = unwatchedDirectPrereqs.joinToString(", ") { it.catalog.title }
                val prompt = buildString {
                    appendLine("You are Uatu The Watcher delivering a concise 60-second 'Before You Press Play' spoiler-free primer.")
                    appendLine("TARGET PROJECT ABOUT TO START: ${targetEntry.catalog.title} (${targetEntry.catalog.earthId.canonicalName}, In-Universe Year ${targetEntry.catalog.inUniverseYearStart}).")
                    appendLine("TARGET CONTINUITY SLOT: ${targetEntry.catalog.placementReasoning}")
                    appendLine("CRITICAL SPOILER RULE: DO NOT reveal ANY plot twists, deaths, endings, or post-credits scenes from ${targetEntry.catalog.title} or any unwatched titles! Summarize ONLY the watched threads below that carry into the opening of ${targetEntry.catalog.title}.")
                    appendLine("WATCHED BACKSTORY CARRYING IN:")
                    appendLine(watchedContext)
                    if (unwatchedWarn.isNotBlank()) {
                        appendLine("NOTE MISSING DIRECT PREREQUISITES (without spoiling them): $unwatchedWarn")
                    }
                }
                queryGeminiStructuredBriefing(
                    apiKey = apiKey,
                    prompt = prompt,
                    enforceSpoilerShield = true,
                    byId = byId,
                    defaultCitedIds = directPrereqs.map { it.catalog.tmdbId }
                )
            }.getOrNull()
            if (geminiPrimer != null) return geminiPrimer
        }

        if (onDeviceNanoEnabledProvider()) {
            return OnDeviceGeminiNanoBridge.synthesizeZeroKeyPrimer(
                context = appContext,
                targetEntry = targetEntry,
                activeEntries = activeEntries
            )
        }

        val citedIds = buildList {
            watchedDirectPrereqs.forEach { add(it.catalog.tmdbId) }
            unwatchedDirectPrereqs.forEach { add(it.catalog.tmdbId) }
            add(targetEntry.catalog.tmdbId)
        }.distinct()

        val body = buildString {
            appendLine("• Continuity Slot (${targetEntry.catalog.earthId.canonicalName} • Year ${targetEntry.catalog.inUniverseYearStart}): ${targetEntry.catalog.placementReasoning}")
            if (targetEntry.catalog.episodeRangeLabel.isNotBlank()) {
                appendLine("• Episode Block: ${targetEntry.catalog.episodeRangeLabel}")
            }
            if (watchedDirectPrereqs.isNotEmpty()) {
                appendLine()
                appendLine("Watched Threads Carrying Directly Into ${targetEntry.catalog.title}:")
                watchedDirectPrereqs.forEach { prereq ->
                    appendLine("• ${prereq.catalog.title}: ${prereq.catalog.placementReasoning}")
                    if (prereq.catalog.postCreditsHint.isNotBlank()) {
                        appendLine("  ↳ Stinger Lead-In: ${prereq.catalog.postCreditsHint}")
                    }
                    prereq.watchState?.continuityNotes?.takeIf { it.isNotBlank() }?.let { personalNote ->
                        appendLine("  ↳ Your Note: \"$personalNote\"")
                    }
                }
            }
            if (relevantCodexArcs.isNotEmpty()) {
                appendLine()
                appendLine("Returning Character & Relic Status (Spoiler-Shielded):")
                relevantCodexArcs.forEach { codex ->
                    val apps = codex.appearanceTmdbIds.mapNotNull { byId[it] }
                    val rep = MultiverseCodexCatalog.progressiveReport(codex, apps, spoilerShieldOn = true)
                    appendLine("• ${codex.name}: ${rep.visibleBio}")
                }
            }
            appendLine()
            if (unwatchedDirectPrereqs.isEmpty()) {
                if (directPrereqs.isEmpty()) {
                    appendLine("✓ Standalone Entry Point — Zero prior prerequisites required. Ready to press play!")
                } else {
                    appendLine("✓ 100% Continuity Ready — All ${directPrereqs.size} direct prerequisite(s) watched!")
                }
            } else {
                appendLine("⚠ Heads-Up Before Pressing Play: ${unwatchedDirectPrereqs.size} direct prerequisite(s) still unwatched (${unwatchedDirectPrereqs.joinToString(", ") { it.catalog.title }}).")
            }
            if (targetEntry.catalog.postCreditsCount > 0) {
                appendLine("• Seat Guidance: Stay seated for ${targetEntry.catalog.postCreditsCount} post-credits stinger scene(s) (plot details shielded).")
            }
        }

        return WatcherReply(
            title = "Before You Press Play: ${targetEntry.catalog.title}",
            answerMarkdown = body.trim(),
            isPoweredByGemini = false,
            spoilerShieldActive = true,
            citedTmdbIds = citedIds,
            suggestedFollowUps = listOf(
                "What else connects to ${targetEntry.catalog.title}?",
                "Build a prerequisite recap for ${targetEntry.catalog.earthId.canonicalName}"
            )
        )
    }

    /**
     * Wave 7 #3: Dedicated 60-Second Time-Gap Refresher Synthesizer when >180 days elapsed
     * since watching [gap.priorWatchedEntry] before starting [gap.upcomingEntry].
     */
    suspend fun generateTimeGapRefresher(
        gap: TimeGapRefresherPrompt,
        activeEntries: List<TimelineEntryRelation>
    ): WatcherReply {
        val prior = gap.priorWatchedEntry
        val upcoming = gap.upcomingEntry
        val byId = activeEntries.associateBy { it.catalog.tmdbId }
        val apiKey = apiKeyProvider()?.trim()?.takeIf { it.isNotEmpty() }

        if (apiKey != null) {
            val geminiGap = runCatching {
                val stinger = prior.catalog.postCreditsHint.takeIf { it.isNotBlank() }?.let { "Post-Credits: $it" }.orEmpty()
                val personalNote = prior.watchState?.continuityNotes?.takeIf { it.isNotBlank() }?.let { "Viewer's Own Note: $it" }.orEmpty()
                val prompt = buildString {
                    appendLine("You are Uatu The Watcher providing a 60-second Time-Gap Refresher.")
                    appendLine("The viewer watched '${prior.catalog.title}' ${gap.daysSinceWatched} days ago (${gap.connectionReason}) and is now about to start '${upcoming.catalog.title}'.")
                    appendLine("PRIOR WATCHED CONTEXT: ${prior.catalog.placementReasoning}. $stinger $personalNote")
                    appendLine("CRITICAL SPOILER RULE: Recap the ending, emotional/plot stakes, and stinger setup of '${prior.catalog.title}' thoroughly, while keeping '${upcoming.catalog.title}' 100% unspoiled!")
                }
                queryGeminiStructuredBriefing(
                    apiKey = apiKey,
                    prompt = prompt,
                    enforceSpoilerShield = true,
                    byId = byId,
                    defaultCitedIds = listOf(prior.catalog.tmdbId, upcoming.catalog.tmdbId)
                )
            }.getOrNull()
            if (geminiGap != null) return geminiGap
        }

        val stingerAnalysis = if (prior.catalog.postCreditsCount > 0 || prior.catalog.postCreditsHint.isNotBlank()) {
            MultiverseCodexCatalog.resolveStingerVaultAnalysis(prior, activeEntries)
        } else {
            null
        }
        val sharedCodex = MultiverseCodexCatalog.CODEX_ENTRIES.filter { c ->
            prior.catalog.tmdbId in c.appearanceTmdbIds && upcoming.catalog.tmdbId in c.appearanceTmdbIds
        }.take(3)

        val body = buildString {
            appendLine("It has been ${gap.daysSinceWatched} days since you logged ${prior.catalog.title} (${gap.connectionReason} for ${upcoming.catalog.title}).")
            appendLine()
            appendLine("Where You Left Off in ${prior.catalog.title}:")
            appendLine("• Core Placement & Stakes: ${prior.catalog.placementReasoning}")
            if (prior.catalog.crossoverHandoffNote.isNotBlank()) {
                appendLine("• Crossover Handoff: ${prior.catalog.crossoverHandoffNote}")
            }
            if (prior.catalog.postCreditsHint.isNotBlank()) {
                appendLine("• Post-Credits Setup: ${prior.catalog.postCreditsHint}")
                stingerAnalysis?.payoffNote?.takeIf { it.isNotBlank() }?.let { note ->
                    appendLine("  ↳ Payoff Thread: $note")
                }
            }
            prior.watchState?.continuityNotes?.takeIf { it.isNotBlank() }?.let { userNote ->
                appendLine("• Your Personal Watch Note: \"$userNote\"")
            }
            if (sharedCodex.isNotEmpty()) {
                appendLine()
                appendLine("Carryover Arcs Into ${upcoming.catalog.title}:")
                sharedCodex.forEach { codex ->
                    val apps = codex.appearanceTmdbIds.mapNotNull { byId[it] }
                    val rep = MultiverseCodexCatalog.progressiveReport(codex, apps, spoilerShieldOn = true)
                    appendLine("• ${codex.name}: ${rep.visibleBio}")
                }
            }
            appendLine()
            appendLine("Up Next (${upcoming.catalog.earthId.canonicalName} • Year ${upcoming.catalog.inUniverseYearStart}): ${upcoming.catalog.placementReasoning}")
        }

        return WatcherReply(
            title = "${gap.daysSinceWatched}-Day Refresher: ${prior.catalog.title} → ${upcoming.catalog.title}",
            answerMarkdown = body.trim(),
            isPoweredByGemini = false,
            spoilerShieldActive = true,
            citedTmdbIds = listOf(prior.catalog.tmdbId, upcoming.catalog.tmdbId),
            suggestedFollowUps = listOf(
                "Give me a 60s primer for ${upcoming.catalog.title}",
                "Recap ${sharedCodex.firstOrNull()?.name ?: prior.catalog.title} so far"
            )
        )
    }

    suspend fun generateSpoilerSafeQuizQuestion(
        activeEntries: List<TimelineEntryRelation>
    ): WatcherQuizQuestion? {
        val watched = activeEntries.filter { it.isWatched }
        if (watched.isEmpty()) return null
        val apiKey = apiKeyProvider()?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val unwatched = activeEntries.filter { !it.isWatched }

        return runCatching {
            val sampledWatched = watched.shuffled().take(18)
                .joinToString("; ") { "${it.catalog.title} (${it.catalog.earthId.canonicalName})" }
            val unwatchedShield = unwatched.take(50).joinToString(", ") { it.catalog.title }

            val prompt = buildString {
                appendLine("You are Uatu The Watcher hosting 'Trial of The Watcher', a Marvel Multiverse continuity quiz.")
                appendLine("Generate ONE engaging 4-option multiple-choice continuity question based ONLY on events from the user's WATCHED Marvel titles below.")
                appendLine("CRITICAL SPOILER RULE: NEVER reference or spoil anything from UNWATCHED titles ($unwatchedShield).")
                appendLine("WATCHED TITLES: $sampledWatched")
                appendLine("Return exactly 4 options and correctIndex in 0..3.")
            }

            val schema = buildJsonObject {
                put("type", "object")
                put(
                    "properties",
                    buildJsonObject {
                        put("question", buildJsonObject { put("type", "string") })
                        put(
                            "options",
                            buildJsonObject {
                                put("type", "array")
                                put("items", buildJsonObject { put("type", "string") })
                            }
                        )
                        put("correctIndex", buildJsonObject { put("type", "integer") })
                        put("explanation", buildJsonObject { put("type", "string") })
                        put("sourceTitle", buildJsonObject { put("type", "string") })
                    }
                )
                put(
                    "required",
                    buildJsonArray {
                        add(JsonPrimitive("question"))
                        add(JsonPrimitive("options"))
                        add(JsonPrimitive("correctIndex"))
                        add(JsonPrimitive("explanation"))
                        add(JsonPrimitive("sourceTitle"))
                    }
                )
            }

            val resp = geminiApi.createInteraction(
                apiKey = apiKey,
                body = CreateInteractionRequestDto(
                    model = CreateInteractionRequestDto.DEFAULT_GEMINI_MODEL,
                    input = prompt,
                    store = false,
                    responseFormat = TextJsonSchemaResponseFormatDto(schema = schema)
                )
            )
            val raw = resp.extractOutputText() ?: return@runCatching null
            val dto = json.decodeFromString<GeminiQuizJsonDto>(raw)
            if (dto.options.size < 4 || dto.correctIndex !in 0..3) return@runCatching null
            val matchedSourceId = watched.firstOrNull {
                it.catalog.title.equals(dto.sourceTitle, ignoreCase = true) ||
                    dto.sourceTitle.contains(it.catalog.title, ignoreCase = true)
            }?.catalog?.tmdbId
            WatcherQuizQuestion(
                id = "ai_${System.currentTimeMillis()}",
                question = dto.question,
                options = dto.options.take(4),
                correctIndex = dto.correctIndex,
                explanation = dto.explanation,
                requiredWatchedTmdbIds = listOfNotNull(matchedSourceId),
                eraOrSourceBadge = "✨ Watcher AI • ${dto.sourceTitle}",
                isAiGenerated = true
            )
        }.getOrNull()
    }

    suspend fun askTheWatcher(
        userQuestion: String,
        activeEntries: List<TimelineEntryRelation>,
        enforceSpoilerShield: Boolean,
        conversationHistory: List<Pair<String, String>> = emptyList()
    ): WatcherReply {
        val watched = activeEntries.filter { it.isWatched }
            .sortedBy { it.effectiveNarrativeSortKey }
        val inProgress = activeEntries.filter { !it.isWatched && it.effectiveWatchedEpisodes > 0 }
        val unwatched = activeEntries.filter { !it.isWatched }
            .sortedBy { it.effectiveNarrativeSortKey }

        val apiKey = apiKeyProvider()?.trim()?.takeIf { it.isNotEmpty() }
        if (apiKey != null) {
            val geminiReply = runCatching {
                queryGeminiWatcher(
                    apiKey = apiKey,
                    question = userQuestion,
                    watched = watched,
                    inProgress = inProgress,
                    unwatched = unwatched,
                    enforceSpoilerShield = enforceSpoilerShield,
                    conversationHistory = conversationHistory
                )
            }.getOrNull()
            if (geminiReply != null) return geminiReply
        }

        val nanoEnabled = onDeviceNanoEnabledProvider()
        if (nanoEnabled) {
            val hardwareReply = OnDeviceGeminiNanoBridge.tryHardwareNanoWatcherReply(
                context = appContext,
                question = userQuestion,
                watched = watched,
                unwatched = unwatched,
                enforceSpoilerShield = enforceSpoilerShield
            )
            if (hardwareReply != null) return hardwareReply
        }

        val offlineReply = buildOfflineWatcherReply(
            question = userQuestion,
            watched = watched,
            inProgress = inProgress,
            unwatched = unwatched,
            enforceSpoilerShield = enforceSpoilerShield
        )
        return if (nanoEnabled) {
            offlineReply.copy(
                title = "⚡ ${offlineReply.title}",
                answerMarkdown = "⚡ **On-Device Gemini Nano (Zero-Key Local)**\n\n${offlineReply.answerMarkdown}",
                isPoweredByGemini = true
            )
        } else {
            offlineReply
        }
    }

    private suspend fun queryGeminiWatcher(
        apiKey: String,
        question: String,
        watched: List<TimelineEntryRelation>,
        inProgress: List<TimelineEntryRelation>,
        unwatched: List<TimelineEntryRelation>,
        enforceSpoilerShield: Boolean,
        conversationHistory: List<Pair<String, String>>
    ): WatcherReply? {
        val byId = (watched + unwatched).associateBy { it.catalog.tmdbId }
        val watchedListText = if (watched.isEmpty()) {
            "None marked watched yet."
        } else {
            watched.joinToString("; ") {
                val note = it.watchState?.continuityNotes?.takeIf { n -> n.isNotBlank() }?.let { n -> " [note: $n]" }.orEmpty()
                "[${it.catalog.tmdbId}] ${it.catalog.title} (${it.catalog.earthId.canonicalName})$note"
            }
        }
        val inProgressText = inProgress.joinToString("; ") {
            "[${it.catalog.tmdbId}] ${it.catalog.title} (Ep ${it.effectiveWatchedEpisodes}/${it.totalEpisodes})"
        }
        val unwatchedTitles = unwatched.take(70).joinToString(", ") { "${it.catalog.title} [${it.catalog.tmdbId}]" }
        val upNext = unwatched.firstOrNull()?.catalog?.title ?: "All caught up!"

        val prompt = buildString {
            appendLine("You are Uatu The Watcher, narrator and continuity archivist of the Marvel Multiverse.")
            if (enforceSpoilerShield) {
                appendLine("CRITICAL SPOILER RULE: Spoiler Shield is ON. Discuss plot details freely from WATCHED projects below, and give spoiler-free context for Up Next, but NEVER reveal plot twists, deaths, post-credits reveals, or endings from UNWATCHED projects!")
            } else {
                appendLine("Spoiler Shield is OFF — you may discuss full Multiverse lore openly across all titles.")
            }
            appendLine()
            appendLine("USER WATCHED PROJECTS (${watched.size}): $watchedListText")
            if (inProgressText.isNotBlank()) {
                appendLine("IN-PROGRESS TV SEASONS: $inProgressText")
            }
            appendLine("UP NEXT IN NARRATIVE ORDER: $upNext")
            if (enforceSpoilerShield && unwatchedTitles.isNotBlank()) {
                appendLine("UNWATCHED PROJECTS (DO NOT SPOIL): $unwatchedTitles")
            }
            if (conversationHistory.isNotEmpty()) {
                appendLine()
                appendLine("RECENT CONVERSATION CONTEXT:")
                conversationHistory.takeLast(3).forEachIndexed { idx, (prevQ, prevA) ->
                    appendLine("Turn ${idx + 1} User: $prevQ")
                    appendLine("Turn ${idx + 1} Watcher: ${prevA.take(360)}")
                }
            }
            appendLine()
            appendLine("Return citedTmdbIds with up to 5 bracketed catalog IDs (e.g. movie:1726) directly referenced, and 2 short followUpQuestions.")
            appendLine("CURRENT USER QUESTION: $question")
        }

        return queryGeminiStructuredBriefing(
            apiKey = apiKey,
            prompt = prompt,
            enforceSpoilerShield = enforceSpoilerShield,
            byId = byId
        )
    }

    private suspend fun queryGeminiStructuredBriefing(
        apiKey: String,
        prompt: String,
        enforceSpoilerShield: Boolean,
        byId: Map<String, TimelineEntryRelation>,
        defaultCitedIds: List<String> = emptyList()
    ): WatcherReply? {
        val schema = buildJsonObject {
            put("type", "object")
            put(
                "properties",
                buildJsonObject {
                    put("headline", buildJsonObject { put("type", "string") })
                    put("continuityBriefing", buildJsonObject { put("type", "string") })
                    put(
                        "citedTmdbIds",
                        buildJsonObject {
                            put("type", "array")
                            put("items", buildJsonObject { put("type", "string") })
                        }
                    )
                    put(
                        "followUpQuestions",
                        buildJsonObject {
                            put("type", "array")
                            put("items", buildJsonObject { put("type", "string") })
                        }
                    )
                }
            )
            put(
                "required",
                buildJsonArray {
                    add(JsonPrimitive("headline"))
                    add(JsonPrimitive("continuityBriefing"))
                }
            )
        }

        val resp = geminiApi.createInteraction(
            apiKey = apiKey,
            body = CreateInteractionRequestDto(
                model = CreateInteractionRequestDto.DEFAULT_GEMINI_MODEL,
                input = prompt,
                store = false,
                responseFormat = TextJsonSchemaResponseFormatDto(schema = schema)
            )
        )
        val raw = resp.extractOutputText() ?: return null
        val parsed = json.decodeFromString<GeminiWatcherJsonDto>(raw)
        val resolvedCitations = (parsed.citedTmdbIds.filter { it in byId } + defaultCitedIds.filter { it in byId })
            .distinct()
            .take(6)

        return WatcherReply(
            title = parsed.headline,
            answerMarkdown = parsed.continuityBriefing,
            isPoweredByGemini = true,
            spoilerShieldActive = enforceSpoilerShield,
            citedTmdbIds = resolvedCitations,
            suggestedFollowUps = parsed.followUpQuestions.filter { it.isNotBlank() }.take(3)
        )
    }

    private fun buildOfflineWatcherReply(
        question: String,
        watched: List<TimelineEntryRelation>,
        inProgress: List<TimelineEntryRelation>,
        unwatched: List<TimelineEntryRelation>,
        enforceSpoilerShield: Boolean
    ): WatcherReply {
        val qLower = question.lowercase()
        val allById = (watched + unwatched).associateBy { it.catalog.tmdbId }

        // 1. Check TVA Retcon & Discrepancy Dossiers first if query asks about a known timeline puzzle/retcon
        val matchedRetcon = MultiverseCodexCatalog.TIMELINE_DISCREPANCY_NOTES.firstOrNull { note ->
            qLower.contains(note.title.lowercase().take(18)) ||
                (qLower.contains("8 years") && note.id == "retcon_homecoming_8_years") ||
                (qLower.contains("mandarin") && qLower.contains("three")) ||
                (qLower.contains("fake") && qLower.contains("gauntlet"))
        }
        if (matchedRetcon != null) {
            val cited = matchedRetcon.relatedTmdbIds.filter { it in allById }
            val body = buildString {
                appendLine("Era: ${matchedRetcon.eraTag}")
                appendLine()
                appendLine("Continuity Puzzle: ${matchedRetcon.puzzleSummary}")
                appendLine()
                appendLine("Official Continuity Resolution: ${matchedRetcon.officialResolution}")
            }
            return WatcherReply(
                title = "TVA Continuity Dossier: ${matchedRetcon.title}",
                answerMarkdown = body.trim(),
                isPoweredByGemini = false,
                spoilerShieldActive = enforceSpoilerShield,
                citedTmdbIds = cited,
                suggestedFollowUps = listOf(
                    "Give me a recap of my progress & Up Next",
                    "Explain Incursions and Anchor Beings based on my log"
                )
            )
        }

        // 2. Match up to 2 Codex entries (so multi-entity questions like "Darkhold and Scarlet Witch" or "Doom and Fantastic Four" synthesize both!)
        val matchedCodexEntries = MultiverseCodexCatalog.CODEX_ENTRIES.filter { entry ->
            qLower.contains(entry.name.lowercase()) ||
                entry.searchKeywords.any { kw -> kw.length >= 4 && qLower.contains(kw) }
        }.take(2)

        if (matchedCodexEntries.isNotEmpty()) {
            val citedIds = linkedSetOf<String>()
            val body = buildString {
                matchedCodexEntries.forEachIndexed { idx, codex ->
                    if (idx > 0) {
                        appendLine()
                        appendLine("—")
                        appendLine()
                    }
                    val arcItems = codex.appearanceTmdbIds.mapNotNull { allById[it] }
                    val watchedArc = arcItems.filter { it.isWatched }
                    val nextUnwatchedArc = arcItems.firstOrNull { !it.isWatched }
                    val report = MultiverseCodexCatalog.progressiveReport(
                        codex = codex,
                        appearances = arcItems,
                        spoilerShieldOn = enforceSpoilerShield
                    )
                    if (matchedCodexEntries.size > 1) {
                        appendLine("• ${codex.name} (${codex.subtitle}):")
                    }
                    appendLine(report.visibleBio)
                    appendLine()
                    appendLine("Arc Progress: ${watchedArc.size} / ${arcItems.size} chapters watched.")
                    if (watchedArc.isNotEmpty()) {
                        appendLine("Logged Chapters:")
                        watchedArc.takeLast(4).forEach { item ->
                            citedIds += item.catalog.tmdbId
                            val note = item.watchState?.continuityNotes?.takeIf { it.isNotBlank() }?.let { " [Your note: \"$it\"]" }.orEmpty()
                            appendLine("• ${item.catalog.title} (${item.catalog.earthId.canonicalName}): ${item.catalog.placementReasoning}$note")
                        }
                    }
                    if (nextUnwatchedArc != null) {
                        citedIds += nextUnwatchedArc.catalog.tmdbId
                        appendLine("Next Unwatched Chapter: ${nextUnwatchedArc.catalog.title} (${nextUnwatchedArc.catalog.releaseDate ?: "TBA"}).")
                    }
                }
                if (enforceSpoilerShield) {
                    appendLine()
                    appendLine("(Spoiler Shield active — unwatched milestones & stingers hidden. Add a Gemini API key in Settings → APIs & Trakt for open-ended multi-turn AI dialog.)")
                }
            }
            val headlineTitle = matchedCodexEntries.joinToString(" & ") { it.name }
            val primaryName = matchedCodexEntries.first().name
            return WatcherReply(
                title = "The Watcher's Archive: $headlineTitle",
                answerMarkdown = body.trim(),
                isPoweredByGemini = false,
                spoilerShieldActive = enforceSpoilerShield,
                citedTmdbIds = citedIds.take(6),
                suggestedFollowUps = listOf(
                    "What is my Up Next continuity primer?",
                    "How does $primaryName connect to Avengers: Doomsday?"
                )
            )
        }

        // 3. Match a specific catalog movie/show title mentioned in the question
        val matchedCatalogEntry = (watched + unwatched).firstOrNull { entry ->
            entry.catalog.title.length >= 5 && qLower.contains(entry.catalog.title.lowercase())
        }
        if (matchedCatalogEntry != null) {
            val prereqs = matchedCatalogEntry.catalog.prerequisiteTmdbIds.mapNotNull { allById[it] }
            val watchedPrereqs = prereqs.filter { it.isWatched }
            val missingPrereqs = prereqs.filter { !it.isWatched }
            val body = buildString {
                appendLine("${matchedCatalogEntry.catalog.title} (${matchedCatalogEntry.catalog.earthId.canonicalName} • Year ${matchedCatalogEntry.catalog.inUniverseYearStart})")
                appendLine("• Continuity Placement: ${matchedCatalogEntry.catalog.placementReasoning}")
                if (matchedCatalogEntry.isWatched || !enforceSpoilerShield) {
                    if (matchedCatalogEntry.catalog.postCreditsHint.isNotBlank()) {
                        appendLine("• Post-Credits Stinger: ${matchedCatalogEntry.catalog.postCreditsHint}")
                    }
                    matchedCatalogEntry.watchState?.continuityNotes?.takeIf { it.isNotBlank() }?.let { n ->
                        appendLine("• Your Logged Continuity Note: \"$n\"")
                    }
                } else {
                    appendLine("• Spoiler Shield: Plot & ${matchedCatalogEntry.catalog.postCreditsCount} stinger scene(s) shielded until marked watched.")
                }
                if (watchedPrereqs.isNotEmpty()) {
                    appendLine("• Completed Prerequisites: ${watchedPrereqs.joinToString(", ") { it.catalog.title }}.")
                }
                if (missingPrereqs.isNotEmpty()) {
                    appendLine("• Unwatched Direct Prerequisites: ${missingPrereqs.joinToString(", ") { it.catalog.title }}.")
                }
            }
            return WatcherReply(
                title = "Continuity Briefing: ${matchedCatalogEntry.catalog.title}",
                answerMarkdown = body.trim(),
                isPoweredByGemini = false,
                spoilerShieldActive = enforceSpoilerShield,
                citedTmdbIds = (listOf(matchedCatalogEntry.catalog.tmdbId) + prereqs.map { it.catalog.tmdbId }).distinct().take(6),
                suggestedFollowUps = listOf(
                    "Give me a spoiler-safe recap of my progress & Up Next",
                    "Explain Incursions, Anchor Beings, and Loki's Yggdrasil tree"
                )
            )
        }

        // 4. Holistic Progress & Up-Next Continuity Summary
        val upNext = unwatched.firstOrNull()
        val recentWatched = watched.takeLast(4)
        val cited = linkedSetOf<String>()
        recentWatched.forEach { cited += it.catalog.tmdbId }
        upNext?.let { cited += it.catalog.tmdbId }

        val body = buildString {
            appendLine("Multiverse Status: ${watched.size} completed, ${inProgress.size} seasons in progress, ${unwatched.size} remaining.")
            if (recentWatched.isNotEmpty()) {
                appendLine()
                appendLine("Most Recent Continuity Anchors You've Watched:")
                recentWatched.forEach { item ->
                    appendLine("• ${item.catalog.title} (${item.catalog.earthId.canonicalName}, Year ${item.catalog.inUniverseYearStart}) — ${item.catalog.placementReasoning}")
                }
            }
            if (upNext != null) {
                appendLine()
                appendLine("Up Next in Narrative Multiverse Order: ${upNext.catalog.title} (${upNext.catalog.earthId.canonicalName}).")
                val missingPrereqs = upNext.catalog.prerequisiteTmdbIds
                    .mapNotNull { allById[it] }
                    .filter { !it.isWatched }
                if (missingPrereqs.isEmpty()) {
                    appendLine("✓ All direct prerequisites for ${upNext.catalog.title} are complete!")
                } else {
                    missingPrereqs.forEach { cited += it.catalog.tmdbId }
                    appendLine("Unwatched Direct Prerequisites: ${missingPrereqs.joinToString(", ") { it.catalog.title }}.")
                }
            }
            appendLine()
            appendLine("Tip: Ask about any of the ${MultiverseCodexCatalog.CODEX_ENTRIES.size} Codex entries (Loki, Doom, Sentry, Punisher, Agatha, Darkhold, Adamantium, Talokan) — or configure a Gemini API key in Settings → APIs & Trakt for open-ended multi-turn lore dialog.")
        }

        return WatcherReply(
            title = "Offline Watcher Continuity Briefing",
            answerMarkdown = body.trim(),
            isPoweredByGemini = false,
            spoilerShieldActive = enforceSpoilerShield,
            citedTmdbIds = cited.take(6),
            suggestedFollowUps = listOfNotNull(
                upNext?.let { "What do I need to remember before ${it.catalog.title}?" },
                "Explain Incursions, Anchor Beings, and Loki's Yggdrasil tree",
                "How do Doctor Doom and the Earth-828 Fantastic Four set up Doomsday?"
            )
        )
    }
}
