package com.multiverse.continuity.domain.continuity

import com.multiverse.continuity.core.model.EarthId
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.ceil

enum class CausalEdgeType(val badgeLabel: String) {
    CROSS_EARTH_INCURSION("Cross-Earth Incursion"),
    RELIC_OR_STONE("Relic / Infinity Stone"),
    POST_CREDITS_HOOK("Post-Credits Lead-In"),
    CHARACTER_CARRYOVER("Character & Arc Carryover")
}

data class PrepPlanResult(
    val targetEntry: TimelineEntryRelation,
    val orderedPrerequisites: List<TimelineEntryRelation>,
    val visibleChecklist: List<TimelineEntryRelation>,
    val completedPrerequisiteCount: Int,
    val totalPrerequisiteCount: Int,
    val remainingRuntimeMinutes: Int,
    val totalChainRuntimeMinutes: Int,
    val estimatedDaysToFinish: Int,
    val projectedFinishDate: LocalDate,
    val daysBeforeRelease: Long?
)

data class GraphEdge(
    val fromTmdbId: String,
    val toTmdbId: String,
    val fromEarth: EarthId,
    val toEarth: EarthId,
    val edgeType: CausalEdgeType = CausalEdgeType.CHARACTER_CARRYOVER,
    val reasonLabel: String = ""
) {
    val isCrossEarthIncursion: Boolean
        get() = fromEarth != toEarth || edgeType == CausalEdgeType.CROSS_EARTH_INCURSION
}

object ContinuityGraphAnalyzer {

    val FEATURED_MILESTONE_IDS = listOf(
        "movie:1003596", // Avengers: Doomsday
        "movie:1003598", // Avengers: Secret Wars
        "movie:533535",  // Deadpool & Wolverine
        "movie:634649",  // Spider-Man: No Way Home
        "tv:202555:s1",  // Daredevil: Born Again (Season 1)
        "movie:986056",  // Thunderbolts*
        "movie:453395",  // Doctor Strange in the Multiverse of Madness
        "tv:62285:s1",   // The Defenders
        "movie:299534"   // Avengers: Endgame
    )

    private val RELIC_KEYWORDS = listOf(
        "tesseract", "aether", "orb", "scepter", "mind stone", "time stone", "soul stone",
        "infinity", "darkhold", "ten rings", "bangle", "quantum", "tempad", "adamantium"
    )

    /**
     * Classifies why [parent] feeds into [child] for Wave 3 #2 Typed Causal Edge Labels.
     */
    fun classifyEdgeReason(
        parent: TimelineEntryRelation,
        child: TimelineEntryRelation
    ): Pair<CausalEdgeType, String> {
        if (parent.catalog.earthId != child.catalog.earthId) {
            return CausalEdgeType.CROSS_EARTH_INCURSION to
                "${parent.catalog.earthId.canonicalName} crosses into ${child.catalog.earthId.canonicalName}"
        }
        val combinedNotes = (
            parent.catalog.postCreditsHint + " " +
                child.catalog.placementReasoning + " " +
                parent.catalog.crossoverHandoffNote
            ).lowercase()

        if (RELIC_KEYWORDS.any { combinedNotes.contains(it) }) {
            return CausalEdgeType.RELIC_OR_STONE to
                "Shared Multiverse Relic / Cosmic Artifact thread (${parent.catalog.title} → ${child.catalog.title})"
        }
        if (parent.catalog.postCreditsHint.isNotBlank() &&
            parent.catalog.postCreditsHint.contains(child.catalog.title.substringBefore(":"), ignoreCase = true)
        ) {
            return CausalEdgeType.POST_CREDITS_HOOK to
                "Direct post-credits stinger lead-in from ${parent.catalog.title}"
        }
        return CausalEdgeType.CHARACTER_CARRYOVER to
            "Direct character & continuity arc carryover into ${child.catalog.title}"
    }

    /**
     * Wave 3 #3: True when an unwatched project has explicit prerequisites and 100% of them are watched.
     */
    fun isUnlockedAndReadyNext(
        entry: TimelineEntryRelation,
        watchedIds: Set<String>
    ): Boolean {
        if (entry.isWatched) return false
        val prereqs = entry.catalog.prerequisiteTmdbIds
        return prereqs.isNotEmpty() && prereqs.all { it in watchedIds }
    }

    /**
     * Wave 3 #1: Shortest Continuity Path A-to-B Finder using BFS over causal prerequisite edges.
     * Searches forward directed path `startTmdbId -> ... -> targetTmdbId` first; if [startTmdbId]
     * is downstream of [targetTmdbId], checks reverse directed path and returns it ordered chronologically.
     */
    fun findShortestContinuityPath(
        startTmdbId: String,
        targetTmdbId: String,
        entries: List<TimelineEntryRelation>
    ): List<String> {
        if (startTmdbId.isBlank() || targetTmdbId.isBlank()) return emptyList()
        if (startTmdbId == targetTmdbId) return listOf(startTmdbId)

        val validIds = entries.map { it.catalog.tmdbId }.toSet()
        if (startTmdbId !in validIds || targetTmdbId !in validIds) return emptyList()

        val forwardAdj = mutableMapOf<String, MutableList<String>>()
        for (entry in entries) {
            val childId = entry.catalog.tmdbId
            for (parentId in entry.catalog.prerequisiteTmdbIds) {
                if (parentId in validIds) {
                    forwardAdj.getOrPut(parentId) { mutableListOf() }.add(childId)
                }
            }
        }

        fun bfsDirected(from: String, to: String): List<String> {
            val parentTrack = mutableMapOf<String, String?>()
            val queue = ArrayDeque<String>()
            parentTrack[from] = null
            queue.add(from)
            while (queue.isNotEmpty()) {
                val curr = queue.removeFirst()
                if (curr == to) {
                    val path = mutableListOf<String>()
                    var cursor: String? = to
                    while (cursor != null) {
                        path.add(cursor)
                        cursor = parentTrack[cursor]
                    }
                    return path.asReversed()
                }
                for (next in forwardAdj[curr].orEmpty()) {
                    if (next !in parentTrack) {
                        parentTrack[next] = curr
                        queue.add(next)
                    }
                }
            }
            return emptyList()
        }

        val forwardPath = bfsDirected(startTmdbId, targetTmdbId)
        if (forwardPath.isNotEmpty()) return forwardPath

        val reversePath = bfsDirected(targetTmdbId, startTmdbId)
        if (reversePath.isNotEmpty()) return reversePath

        return emptyList()
    }

    /**
     * Computes either direct prerequisites (`includeTransitiveChain = false`) or the full
     * transitive prerequisite closure (`includeTransitiveChain = true`) for [targetTmdbId],
     * ordered in Narrative Multiverse watch sequence.
     */
    fun computePrepPlan(
        targetTmdbId: String,
        allActiveEntries: List<TimelineEntryRelation>,
        includeTransitiveChain: Boolean,
        unwatchedOnly: Boolean,
        dailyHoursBudget: Float,
        today: LocalDate = LocalDate.now()
    ): PrepPlanResult? {
        val byId = allActiveEntries.associateBy { it.catalog.tmdbId }
        val target = byId[targetTmdbId] ?: return null

        val visited = linkedSetOf<String>()
        val queue = ArrayDeque<String>()

        target.catalog.prerequisiteTmdbIds.forEach { pid ->
            if (pid in byId && visited.add(pid)) {
                queue.add(pid)
            }
        }

        if (includeTransitiveChain) {
            while (queue.isNotEmpty()) {
                val currentId = queue.removeFirst()
                val node = byId[currentId] ?: continue
                for (parentId in node.catalog.prerequisiteTmdbIds) {
                    if (parentId != targetTmdbId && parentId in byId && visited.add(parentId)) {
                        queue.add(parentId)
                    }
                }
            }
        }

        val orderedAllPrereqs = visited
            .mapNotNull { byId[it] }
            .sortedBy { it.effectiveNarrativeSortKey }

        val visible = if (unwatchedOnly) {
            orderedAllPrereqs.filter { !it.isWatched }
        } else {
            orderedAllPrereqs
        }

        val remainingMinutes = orderedAllPrereqs.sumOf { it.remainingRuntimeMinutes }
        val totalMinutes = orderedAllPrereqs.sumOf { it.catalog.runtimeMinutes.coerceAtLeast(0) }
        val safeMinutesPerDay = (dailyHoursBudget.coerceAtLeast(0.5f) * 60f)
        val estDays = if (remainingMinutes == 0) {
            0
        } else {
            ceil(remainingMinutes / safeMinutesPerDay).toInt().coerceAtLeast(1)
        }
        val finishDate = today.plusDays(estDays.toLong())

        val releaseLocalDate = target.catalog.releaseDate
            ?.takeIf { it.length >= 10 }
            ?.let { raw -> runCatching { LocalDate.parse(raw.take(10)) }.getOrNull() }

        val daysMargin = releaseLocalDate?.let { ChronoUnit.DAYS.between(finishDate, it) }

        return PrepPlanResult(
            targetEntry = target,
            orderedPrerequisites = orderedAllPrereqs,
            visibleChecklist = visible,
            completedPrerequisiteCount = orderedAllPrereqs.count { it.isWatched },
            totalPrerequisiteCount = orderedAllPrereqs.size,
            remainingRuntimeMinutes = remainingMinutes,
            totalChainRuntimeMinutes = totalMinutes,
            estimatedDaysToFinish = estDays,
            projectedFinishDate = finishDate,
            daysBeforeRelease = daysMargin
        )
    }

    fun extractEdges(entries: List<TimelineEntryRelation>): List<GraphEdge> {
        val byId = entries.associateBy { it.catalog.tmdbId }
        val edges = mutableListOf<GraphEdge>()
        for (entry in entries) {
            for (prereqId in entry.catalog.prerequisiteTmdbIds) {
                val parent = byId[prereqId] ?: continue
                val (type, reason) = classifyEdgeReason(parent, entry)
                edges.add(
                    GraphEdge(
                        fromTmdbId = parent.catalog.tmdbId,
                        toTmdbId = entry.catalog.tmdbId,
                        fromEarth = parent.catalog.earthId,
                        toEarth = entry.catalog.earthId,
                        edgeType = type,
                        reasonLabel = reason
                    )
                )
            }
        }
        return edges
    }
}
