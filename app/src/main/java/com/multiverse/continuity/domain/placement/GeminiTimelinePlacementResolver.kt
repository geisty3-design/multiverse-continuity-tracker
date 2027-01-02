package com.multiverse.continuity.domain.placement

import android.content.Context
import com.multiverse.continuity.core.model.EarthId
import com.multiverse.continuity.core.model.PlacementSource
import com.multiverse.continuity.data.remote.gemini.CreateInteractionRequestDto
import com.multiverse.continuity.data.remote.gemini.GeminiInteractionsApiService
import com.multiverse.continuity.data.remote.gemini.GeminiStructuredPlacementOutputDto
import com.multiverse.continuity.data.remote.gemini.TextJsonSchemaResponseFormatDto
import com.multiverse.continuity.domain.lore.OnDeviceGeminiNanoBridge
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Queries Gemini (`gemini-helium`) with structured JSON Schema output — or On-Device Gemini Nano (Zero-Key Local AI)
 * when enabled without a cloud key — to infer Earth designation, in-universe year, and fractional sort keys.
 */
class GeminiTimelinePlacementResolver(
    private val geminiApi: GeminiInteractionsApiService,
    private val apiKeyProvider: suspend () -> String?,
    private val json: Json = Json { ignoreUnknownKeys = true },
    private val onDeviceNanoEnabledProvider: suspend () -> Boolean = { false },
    private val appContext: Context? = null
) {
    suspend fun tryResolveWithGemini(
        candidate: DiscoveredTmdbCandidate,
        anchors: List<TimelineAnchorSummary>
    ): ResolvedTimelinePlacement? {
        val apiKey = apiKeyProvider()?.trim()?.takeIf { it.isNotEmpty() }
        if (apiKey == null) {
            if (onDeviceNanoEnabledProvider()) {
                return OnDeviceGeminiNanoBridge.resolveZeroKeyPlacement(
                    context = appContext,
                    candidate = candidate,
                    anchors = anchors
                )
            }
            return null
        }

        val prompt = buildPlacementPrompt(candidate, anchors)
        val request = CreateInteractionRequestDto(
            model = CreateInteractionRequestDto.DEFAULT_GEMINI_MODEL,
            input = prompt,
            store = false,
            responseFormat = TextJsonSchemaResponseFormatDto(
                schema = placementJsonSchema()
            )
        )

        return runCatching {
            val response = geminiApi.createInteraction(apiKey = apiKey, body = request)
            val rawJson = response.extractOutputText() ?: return null
            val parsed = json.decodeFromString<GeminiStructuredPlacementOutputDto>(rawJson)

            ResolvedTimelinePlacement(
                earthId = EarthId.fromCanonicalOrName(parsed.earthId),
                inUniverseYearStart = parsed.inUniverseYearStart.coerceIn(1900, 2100),
                chronologicalSortKey = parsed.chronologicalSortKey,
                narrativeMultiverseSortKey = parsed.narrativeMultiverseSortKey,
                placementSource = PlacementSource.AUTO_GEMINI,
                placementReasoning = parsed.placementReasoning.ifBlank {
                    "Placed via Gemini continuity analysis of TMDB synopsis, cast, and anchors."
                }
            )
        }.getOrNull()
    }

    private fun buildPlacementPrompt(
        candidate: DiscoveredTmdbCandidate,
        anchors: List<TimelineAnchorSummary>
    ): String {
        val compactAnchors = selectRepresentativeAnchors(anchors, candidate)
            .joinToString(separator = "\n") { anchor ->
                "- ${anchor.title} [${anchor.tmdbId}] | earth=${anchor.earthId.canonicalName} | " +
                    "year=${anchor.inUniverseYearStart} | chronoKey=${anchor.chronologicalSortKey} | " +
                    "narrativeKey=${anchor.narrativeMultiverseSortKey}"
            }

        return buildString {
            appendLine("You are the Marvel Multiverse Continuity Engine.")
            appendLine("Place the newly discovered TMDB project onto two timelines using fractional Double sort keys (e.g. 84.5 between 84.0 and 85.0):")
            appendLine("1. chronologicalSortKey: strict in-universe year order.")
            appendLine("2. narrativeMultiverseSortKey: narrative watch order where legacy multiverse Earths slot right before their incursion/crossover (e.g., Raimi/Webb before No Way Home; Fox X-Men/Blade/2000s F4 before Deadpool & Wolverine / Avengers: Doomsday).")
            appendLine()
            appendLine("NEW PROJECT METADATA:")
            appendLine("Title: ${candidate.title}")
            appendLine("Media Type: ${candidate.mediaType.name}")
            appendLine("Release Date: ${candidate.releaseDate ?: "TBA"}")
            appendLine("Production Studio: ${candidate.productionStudio}")
            candidate.collectionName?.let { appendLine("Collection: $it (id=${candidate.collectionId})") }
            candidate.parentSeriesTitle?.let {
                appendLine("Parent Series: $it (id=${candidate.parentSeriesTmdbId}, season=${candidate.seasonNumber})")
            }
            if (candidate.topCast.isNotEmpty()) {
                appendLine("Top Cast: ${candidate.topCast.take(8).joinToString(", ")}")
            }
            appendLine("Overview: ${candidate.overview.ifBlank { "No synopsis published yet." }}")
            appendLine()
            appendLine("CURRENT TIMELINE ANCHORS:")
            appendLine(compactAnchors)
            appendLine()
            appendLine("Return strict JSON matching the schema. Explain concisely in placementReasoning why this Earth, year, and fractional position were chosen.")
        }
    }

    private fun selectRepresentativeAnchors(
        anchors: List<TimelineAnchorSummary>,
        candidate: DiscoveredTmdbCandidate
    ): List<TimelineAnchorSummary> {
        if (anchors.size <= 45) return anchors.sortedBy { it.narrativeMultiverseSortKey }
        val sorted = anchors.sortedBy { it.narrativeMultiverseSortKey }
        val related = sorted.filter {
            (candidate.collectionId != null && it.collectionId == candidate.collectionId) ||
                (candidate.parentSeriesTmdbId != null && it.parentSeriesTmdbId == candidate.parentSeriesTmdbId)
        }
        val sampledStride = sorted.filterIndexed { index, _ -> index % 3 == 0 }
        val recentPhase6 = sorted.takeLast(18)
        return (related + sampledStride + recentPhase6)
            .distinctBy { it.tmdbId }
            .sortedBy { it.narrativeMultiverseSortKey }
    }

    private fun placementJsonSchema() = buildJsonObject {
        put("type", "object")
        put(
            "properties",
            buildJsonObject {
                put(
                    "earthId",
                    buildJsonObject {
                        put("type", "string")
                        put(
                            "enum",
                            buildJsonArray {
                                EarthId.entries.forEach { add(JsonPrimitive(it.canonicalName)) }
                            }
                        )
                        put("description", "Designated Marvel multiverse reality.")
                    }
                )
                put(
                    "inUniverseYearStart",
                    buildJsonObject {
                        put("type", "integer")
                        put("description", "Estimated starting in-universe year (e.g., 1943, 1995, 2028).")
                    }
                )
                put(
                    "chronologicalSortKey",
                    buildJsonObject {
                        put("type", "number")
                        put("description", "Fractional Double key placing this entry in strict chronological order between surrounding anchors.")
                    }
                )
                put(
                    "narrativeMultiverseSortKey",
                    buildJsonObject {
                        put("type", "number")
                        put("description", "Fractional Double key placing this entry in narrative multiverse order between surrounding anchors.")
                    }
                )
                put(
                    "placementReasoning",
                    buildJsonObject {
                        put("type", "string")
                        put("description", "Concise 1-2 sentence explanation of why it sits at this timeline position.")
                    }
                )
            }
        )
        put(
            "required",
            buildJsonArray {
                add(JsonPrimitive("earthId"))
                add(JsonPrimitive("inUniverseYearStart"))
                add(JsonPrimitive("chronologicalSortKey"))
                add(JsonPrimitive("narrativeMultiverseSortKey"))
                add(JsonPrimitive("placementReasoning"))
            }
        )
    }
}
