package com.multiverse.continuity.domain.lore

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

data class WatcherReply(
    val title: String,
    val answerMarkdown: String,
    val isPoweredByGemini: Boolean,
    val spoilerShieldActive: Boolean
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
 * "Ask The Watcher" Spoiler-Safe AI Continuity Assistant & Trial of The Watcher Quiz Generator:
 * Uses `gemini-helium` over `POST /v1/interactions` grounded strictly in the user's Room
 * watched vs. unwatched state so it never spoils unwatched projects (unless spoilerShield is
 * explicitly disabled), with deterministic offline fallbacks when offline or without an API key.
 */
class WatcherContinuityEngine(
    private val geminiApi: GeminiInteractionsApiService,
    private val apiKeyProvider: suspend () -> String?,
    private val json: Json = Json { ignoreUnknownKeys = true }
) {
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

            val body = buildString {
                appendLine(matchedCodex.loreSummary)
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
            appendLine("Tip: Ask about Loki, Doom, Wolverine, Daredevil, Spider-Man, the Darkhold, Infinity Stones, or Incursions — or enter a Gemini API key in Settings for open-ended spoiler-guarded lore Q&A!")
        }

        return WatcherReply(
            title = "Offline Watcher Continuity Briefing",
            answerMarkdown = body.trim(),
            isPoweredByGemini = false,
            spoilerShieldActive = enforceSpoilerShield
        )
    }
}
