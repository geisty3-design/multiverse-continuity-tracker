package com.multiverse.continuity.domain.lore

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
    val spoilerShieldActive: Boolean
)

enum class WatcherMoodVibe(val label: String, val keywords: List<String>) {
    ANY("Any Vibe", emptyList()),
    STREET_LEVEL("Street-Level & Noir", listOf("daredevil", "punisher", "jessica", "luke cage", "hawkeye", "echo", "spider-man", "hell's kitchen", "kingpin")),
    SPY_TACTICAL("Spy & Tactical", listOf("winter soldier", "s.h.i.e.l.d.", "carter", "widow", "thunderbolts", "secret invasion", "falcon", "brave new world", "hydra")),
    COSMIC("Cosmic & Space", listOf("guardians", "thor", "marvels", "captain marvel", "eternals", "fantastic four", "galactus", "nova", "thanos")),
    MYSTIC_SUPERNATURAL("Mystic & Supernatural", listOf("strange", "wanda", "agatha", "darkhold", "werewolf", "blade", "ghost rider", "moon knight", "shang-chi")),
    MULTIVERSE_MUTANTS("Multiverse & Mutants", listOf("loki", "what if", "x-men", "deadpool", "wolverine", "spider-verse", "doomsday", "secret wars", "tva", "incursion"))
}

data class TimeGapRefresherPrompt(
    val upcomingEntry: TimelineEntryRelation,
    val priorWatchedEntry: TimelineEntryRelation,
    val daysSinceWatched: Long
)

@Serializable
private data class GeminiWatcherJsonDto(
    val headline: String,
    val continuityBriefing: String
)

@Serializable
private data class GeminiQuizJsonDto(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val sourceTitle: String
)

/**
 * "Ask The Watcher" Spoiler-Safe AI Continuity Assistant, Mood/Runtime Recommender,
 * Natural-Language Watchlist Builder, Time-Gap Refresher & Trial of The Watcher Quiz Engine.
 */
class WatcherContinuityEngine(
    private val geminiApi: GeminiInteractionsApiService,
    private val apiKeyProvider: suspend () -> String?,
    private val json: Json = Json { ignoreUnknownKeys = true }
) {
    companion object {
        /**
         * Wave 7 #6: Unlockable Watcher Quiz Mastery Titles based on best streak & unique mastered questions.
         */
        fun computeQuizMasteryTitle(uniqueMasteredCount: Int, bestStreak: Int): String = when {
            uniqueMasteredCount >= 20 || bestStreak >= 15 -> "Oathkeeper of Uatu • Fifth-Dimensional Archivist"
            uniqueMasteredCount >= 12 || bestStreak >= 10 -> "Guardian of the Multiverse"
            uniqueMasteredCount >= 6 || bestStreak >= 5 -> "TVA Senior Continuity Analyst"
            uniqueMasteredCount >= 2 || bestStreak >= 2 -> "Kamar-Taj Lore Apprentice"
            else -> "Sacred Timeline Initiate"
        }

        /**
         * Wave 7 #3: Detects unwatched projects whose direct prerequisite was watched >180 days ago.
         */
        fun detectTimeGapRefreshers(
            activeEntries: List<TimelineEntryRelation>,
            today: LocalDate = LocalDate.now(),
            minGapDays: Long = 180L
        ): List<TimeGapRefresherPrompt> {
            val byId = activeEntries.associateBy { it.catalog.tmdbId }
            val prompts = mutableListOf<TimeGapRefresherPrompt>()

            for (entry in activeEntries.sortedBy { it.effectiveNarrativeSortKey }) {
                if (entry.isWatched) continue
                for (prereqId in entry.catalog.prerequisiteTmdbIds) {
                    val prereq = byId[prereqId] ?: continue
                    if (!prereq.isWatched) continue
                    val rawDate = prereq.watchState?.watchedDate?.takeIf { it.length >= 10 } ?: continue
                    val parsed = runCatching { LocalDate.parse(rawDate.take(10)) }.getOrNull() ?: continue
                    val daysElapsed = ChronoUnit.DAYS.between(parsed, today)
                    if (daysElapsed >= minGapDays) {
                        prompts += TimeGapRefresherPrompt(
                            upcomingEntry = entry,
                            priorWatchedEntry = prereq,
                            daysSinceWatched = daysElapsed
                        )
                        break
                    }
                }
                if (prompts.size >= 3) break
            }
            return prompts
        }

        /**
         * Wave 7 #4: Mood & Available-Time Recommender ranking unwatched continuity blocks.
         */
        fun recommendByMoodAndRuntime(
            mood: WatcherMoodVibe,
            maxMinutesBudget: Int,
            activeEntries: List<TimelineEntryRelation>
        ): List<TimelineEntryRelation> {
            val watchedIds = activeEntries.filter { it.isWatched }.map { it.catalog.tmdbId }.toSet()
            val unwatched = activeEntries
                .filter { !it.isWatched }
                .sortedBy { it.effectiveNarrativeSortKey }

            return unwatched.mapNotNull { entry ->
                val sessionMinutes = if (entry.isTvMultiEpisode) {
                    (entry.catalog.runtimeMinutes / entry.totalEpisodes.coerceAtLeast(1)).coerceIn(20, 60)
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

                val matchesMood = when (mood) {
                    WatcherMoodVibe.ANY -> true
                    WatcherMoodVibe.MULTIVERSE_MUTANTS ->
                        entry.catalog.earthId != EarthId.EARTH_616 || mood.keywords.any { haystack.contains(it) }
                    else -> mood.keywords.any { haystack.contains(it) }
                }
                if (!matchesMood) return@mapNotNull null

                val prereqsMet = entry.catalog.prerequisiteTmdbIds.all { it in watchedIds }
                val score = (if (prereqsMet) 100 else 25) + (if (entry.effectiveWatchedEpisodes > 0) 50 else 0)
                entry to score
            }
                .sortedWith(compareByDescending<Pair<TimelineEntryRelation, Int>> { it.second }.thenBy { it.first.effectiveNarrativeSortKey })
                .take(6)
                .map { it.first }
        }

        /**
         * Wave 7 #5: Natural-Language Custom Watchlist Builder matching Codex arcs, keywords,
         * Earth designations, and narrative placement reasoning.
         */
        fun buildWatchlistFromNaturalPrompt(
            naturalPrompt: String,
            activeEntries: List<TimelineEntryRelation>
        ): CustomWatchlistEntity {
            val clean = naturalPrompt.trim()
            val qLower = clean.lowercase()
            val byId = activeEntries.associateBy { it.catalog.tmdbId }
            val collectedIds = linkedSetOf<String>()

            // 1. Check matching Codex Entries first for curated precision
            MultiverseCodexCatalog.CODEX_ENTRIES.forEach { codex ->
                if (qLower.contains(codex.name.lowercase()) ||
                    codex.searchKeywords.any { kw -> kw.length >= 4 && qLower.contains(kw) }
                ) {
                    codex.appearanceTmdbIds.filter { it in byId }.forEach { collectedIds += it }
                }
            }

            // 2. Token search across catalog titles, Earths, studios & reasoning
            val stopWords = setOf("every", "all", "the", "with", "about", "build", "make", "watchlist", "episodes", "movies", "arc", "and", "for", "from")
            val tokens = qLower.split(Regex("""[^a-z0-9'-]+"""))
                .filter { it.length >= 3 && it !in stopWords }

            if (tokens.isNotEmpty()) {
                activeEntries.sortedBy { it.effectiveNarrativeSortKey }.forEach { entry ->
                    val hay = (
                        entry.catalog.title + " " +
                            entry.catalog.earthId.canonicalName + " " +
                            entry.catalog.sagaName + " " +
                            entry.catalog.placementReasoning + " " +
                            entry.catalog.postCreditsHint
                        ).lowercase()
                    if (tokens.any { tok -> hay.contains(tok) }) {
                        collectedIds += entry.catalog.tmdbId
                    }
                }
            }

            if (collectedIds.isEmpty()) {
                // Fallback to Road to Doomsday core unwatched chain
                MultiverseCodexCatalog.CURATED_THEMATIC_TRACKS.first().tmdbIds
                    .filter { it in byId }
                    .forEach { collectedIds += it }
            }

            val orderedIds = collectedIds
                .mapNotNull { byId[it] }
                .sortedBy { it.effectiveNarrativeSortKey }
                .map { it.catalog.tmdbId }
                .take(32)

            val prettyTitle = clean.replaceFirstChar { it.uppercase() }.take(46)
            return CustomWatchlistEntity(
                listId = "watcher_${UUID.randomUUID()}",
                name = "Watcher Arc: $prettyTitle",
                description = "Assembled by The Watcher (${orderedIds.size} continuity blocks)",
                tmdbIds = orderedIds,
                createdAtEpochMs = System.currentTimeMillis()
            )
        }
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
            WatcherQuizQuestion(
                id = "ai_${System.currentTimeMillis()}",
                question = dto.question,
                options = dto.options.take(4),
                correctIndex = dto.correctIndex,
                explanation = dto.explanation,
                requiredWatchedTmdbIds = emptyList(),
                eraOrSourceBadge = "✨ Watcher AI • ${dto.sourceTitle}",
                isAiGenerated = true
            )
        }.getOrNull()
    }

    suspend fun askTheWatcher(
        userQuestion: String,
        activeEntries: List<TimelineEntryRelation>,
        enforceSpoilerShield: Boolean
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
                    enforceSpoilerShield = enforceSpoilerShield
                )
            }.getOrNull()
            if (geminiReply != null) return geminiReply
        }

        return buildOfflineWatcherReply(
            question = userQuestion,
            watched = watched,
            inProgress = inProgress,
            unwatched = unwatched,
            enforceSpoilerShield = enforceSpoilerShield
        )
    }

    private suspend fun queryGeminiWatcher(
        apiKey: String,
        question: String,
        watched: List<TimelineEntryRelation>,
        inProgress: List<TimelineEntryRelation>,
        unwatched: List<TimelineEntryRelation>,
        enforceSpoilerShield: Boolean
    ): WatcherReply? {
        val watchedListText = if (watched.isEmpty()) {
            "None marked watched yet."
        } else {
            watched.joinToString("; ") {
                val note = it.watchState?.continuityNotes?.takeIf { n -> n.isNotBlank() }?.let { n -> " [note: $n]" }.orEmpty()
                "${it.catalog.title} (${it.catalog.earthId.canonicalName})$note"
            }
        }
        val inProgressText = inProgress.joinToString("; ") {
            "${it.catalog.title} (Ep ${it.effectiveWatchedEpisodes}/${it.totalEpisodes})"
        }
        val unwatchedTitles = unwatched.take(65).joinToString(", ") { it.catalog.title }
        val upNext = unwatched.firstOrNull()?.catalog?.title ?: "All caught up!"

        val prompt = buildString {
            appendLine("You are Uatu The Watcher, narrator and continuity archivist of the Marvel Multiverse.")
            if (enforceSpoilerShield) {
                appendLine("CRITICAL SPOILER RULE: The user has Spoiler Shield ON. You may freely discuss and synthesize plot details from the user's WATCHED list below, and give spoiler-free context for what they should pay attention to next, but NEVER reveal plot twists, deaths, post-credits reveals, or endings from titles in their UNWATCHED list!")
            } else {
                appendLine("The user turned Spoiler Shield OFF — you may discuss full Multiverse lore openly across all titles.")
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
            appendLine()
            appendLine("USER QUESTION: $question")
        }

        val schema = buildJsonObject {
            put("type", "object")
            put(
                "properties",
                buildJsonObject {
                    put("headline", buildJsonObject { put("type", "string") })
                    put("continuityBriefing", buildJsonObject { put("type", "string") })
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
        return WatcherReply(
            title = parsed.headline,
            answerMarkdown = parsed.continuityBriefing,
            isPoweredByGemini = true,
            spoilerShieldActive = enforceSpoilerShield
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
        val matchedCodex = MultiverseCodexCatalog.CODEX_ENTRIES.firstOrNull { entry ->
            qLower.contains(entry.name.lowercase()) ||
                entry.searchKeywords.any { kw -> qLower.contains(kw) }
        }

        if (matchedCodex != null) {
            val allById = (watched + unwatched).associateBy { it.catalog.tmdbId }
            val arcItems = matchedCodex.appearanceTmdbIds.mapNotNull { allById[it] }
            val watchedArc = arcItems.filter { it.isWatched }
            val nextUnwatchedArc = arcItems.firstOrNull { !it.isWatched }

            val report = MultiverseCodexCatalog.progressiveReport(
                codex = matchedCodex,
                appearances = arcItems,
                spoilerShieldOn = enforceSpoilerShield
            )
            val body = buildString {
                appendLine(report.visibleBio)
                appendLine()
                appendLine("Your Arc Progress: ${watchedArc.size} / ${arcItems.size} chapters watched.")
                if (watchedArc.isNotEmpty()) {
                    appendLine("Completed Chapters:")
                    watchedArc.takeLast(5).forEach { item ->
                        appendLine("• ${item.catalog.title} (${item.catalog.earthId.canonicalName}): ${item.catalog.placementReasoning}")
                    }
                }
                if (nextUnwatchedArc != null) {
                    appendLine()
                    appendLine("Next Unwatched Chapter for ${matchedCodex.name}: ${nextUnwatchedArc.catalog.title} (${nextUnwatchedArc.catalog.releaseDate ?: "TBA"}).")
                    if (enforceSpoilerShield) {
                        appendLine("(Spoiler Shield active — future stingers hidden. Add a Gemini API key in Settings for conversational Q&A!)")
                    }
                }
            }
            return WatcherReply(
                title = "The Watcher's Archive: ${matchedCodex.name}",
                answerMarkdown = body.trim(),
                isPoweredByGemini = false,
                spoilerShieldActive = enforceSpoilerShield
            )
        }

        val upNext = unwatched.firstOrNull()
        val recentWatched = watched.takeLast(4)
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
                val byId = (watched + unwatched).associateBy { it.catalog.tmdbId }
                val missingPrereqs = upNext.catalog.prerequisiteTmdbIds
                    .mapNotNull { byId[it] }
                    .filter { !it.isWatched }
                if (missingPrereqs.isEmpty()) {
                    appendLine("All direct prerequisites for ${upNext.catalog.title} are complete!")
                } else {
                    appendLine("Unwatched Direct Prerequisites: ${missingPrereqs.joinToString(", ") { it.catalog.title }}.")
                }
            }
            appendLine()
            appendLine("Tip: Ask about any of the 76+ Codex entries (Loki, Doom, Sentry, Punisher, Moon Knight, Darkhold, Madripoor, Talokan) — or enter a Gemini API key in Settings for open-ended spoiler-guarded lore Q&A!")
        }

        return WatcherReply(
            title = "Offline Watcher Continuity Briefing",
            answerMarkdown = body.trim(),
            isPoweredByGemini = false,
            spoilerShieldActive = enforceSpoilerShield
        )
    }
}
