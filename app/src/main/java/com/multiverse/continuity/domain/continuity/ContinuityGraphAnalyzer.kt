package com.multiverse.continuity.domain.continuity

import com.multiverse.continuity.core.model.EarthId
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.ceil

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
    val toEarth: EarthId
) {
    val isCrossEarthIncursion: Boolean
        get() = fromEarth != toEarth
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
                edges.add(
                    GraphEdge(
                        fromTmdbId = parent.catalog.tmdbId,
                        toTmdbId = entry.catalog.tmdbId,
                        fromEarth = parent.catalog.earthId,
                        toEarth = entry.catalog.earthId
                    )
                )
            }
        }
        return edges
    }
}
