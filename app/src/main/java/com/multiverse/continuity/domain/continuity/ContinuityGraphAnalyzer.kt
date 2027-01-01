package com.multiverse.continuity.domain.continuity

import com.multiverse.continuity.core.model.EarthId
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.ceil

enum class CausalEdgeType(val badgeLabel: String, val shortTag: String) {
    CROSS_EARTH_INCURSION("Cross-Earth Incursion", "Incursion"),
    RELIC_OR_STONE("Relic / Infinity Stone", "Relic/Stone"),
    POST_CREDITS_HOOK("Post-Credits Lead-In", "Stinger Hook"),
    CHARACTER_CARRYOVER("Character & Arc Carryover", "Arc Carryover")
}

data class ContinuityPathResult(
    val nodeIds: List<String>,
    val isDirectedCausalChain: Boolean,
    val convergenceNexusId: String? = null,
    val totalRuntimeMinutes: Int = 0,
    val remainingRuntimeMinutes: Int = 0,
    val unwatchedCount: Int = 0
)

data class DownstreamUnlockImpact(
    val newlyUnlockedOrImmediate: List<TimelineEntryRelation>,
    val partiallyAdvanced: List<Pair<TimelineEntryRelation, String>>,
    val transitiveMilestonePayoffs: List<TimelineEntryRelation>
) {
    val totalDirectDependents: Int
        get() = newlyUnlockedOrImmediate.size + partiallyAdvanced.size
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

    private val NAMED_RELIC_PATTERNS: List<Pair<String, String>> = listOf(
        "darkhold" to "Darkhold / Scarlet Witch prophecy",
        "tesseract" to "Tesseract (Space Stone)",
        "space stone" to "Space Stone",
        "scepter" to "Loki's Scepter (Mind Stone)",
        "mind stone" to "Mind Stone",
        "aether" to "Aether (Reality Stone)",
        "reality stone" to "Reality Stone",
        "time stone" to "Eye of Agamotto (Time Stone)",
        "agamotto" to "Eye of Agamotto (Time Stone)",
        "orb" to "Power Stone Orb",
        "soul stone" to "Vormir Soul Stone",
        "infinity" to "Infinity Stones convergence",
        "ten rings" to "Xu Wenwu's Ten Rings beacon",
        "bangle" to "Kamala Khan's Quantum Bangles",
        "tempad" to "TVA TemPad & Temporal Loom",
        "temporal loom" to "TVA Temporal Loom & Yggdrasil",
        "adamantium" to "Celestial Tiamut Adamantium emergence",
        "vibranium" to "Wakandan / Talokanil Vibranium geopolitics",
        "quantum" to "Quantum Realm bridge",
        "symbiote" to "Multiversal Venom Symbiote trace"
    )

    /**
     * Wave 3 #2: Classifies why [parent] feeds into [child] with specific named relic, stinger,
     * and cross-Earth incursion context.
     */
    fun classifyEdgeReason(
        parent: TimelineEntryRelation,
        child: TimelineEntryRelation
    ): Pair<CausalEdgeType, String> {
        if (parent.catalog.earthId != child.catalog.earthId) {
            val detail = when {
                parent.catalog.earthId == EarthId.EARTH_96283 || parent.catalog.earthId == EarthId.EARTH_120703 ->
                    "${parent.catalog.earthId.canonicalName} Spider-Verse rift crosses into ${child.catalog.title} (${child.catalog.earthId.canonicalName})"
                parent.catalog.earthId == EarthId.EARTH_10005 ->
                    "Earth-10005 Fox Mutant anchor timeline collides with ${child.catalog.title} (${child.catalog.earthId.canonicalName})"
                parent.catalog.earthId == EarthId.TVA_VOID || child.catalog.earthId == EarthId.TVA_VOID ->
                    "TVA / Void temporal intervention links ${parent.catalog.title} into ${child.catalog.title}"
                else ->
                    "${parent.catalog.earthId.canonicalName} crosses into ${child.catalog.earthId.canonicalName} (${parent.catalog.title} → ${child.catalog.title})"
            }
            return CausalEdgeType.CROSS_EARTH_INCURSION to detail
        }

        val combinedNotes = (
            parent.catalog.postCreditsHint + " " +
                child.catalog.placementReasoning + " " +
                parent.catalog.crossoverHandoffNote
            ).lowercase()

        val matchedRelic = NAMED_RELIC_PATTERNS.firstOrNull { (kw, _) -> combinedNotes.contains(kw) }
        if (matchedRelic != null) {
            return CausalEdgeType.RELIC_OR_STONE to
                "${matchedRelic.second} carries from ${parent.catalog.title} into ${child.catalog.title}"
        }

        val childStem = child.catalog.title.substringBefore(":").substringBefore(" (").trim()
        if (parent.catalog.postCreditsHint.isNotBlank() &&
            (
                (childStem.length >= 4 && parent.catalog.postCreditsHint.contains(childStem, ignoreCase = true)) ||
                    parent.catalog.postCreditsCount > 0 && combinedNotes.contains("post-credits")
                )
        ) {
            return CausalEdgeType.POST_CREDITS_HOOK to
                "Post-credits stinger in ${parent.catalog.title} sets up ${child.catalog.title}"
        }

        if (parent.catalog.crossoverHandoffNote.isNotBlank()) {
            return CausalEdgeType.CHARACTER_CARRYOVER to
                parent.catalog.crossoverHandoffNote
        }

        return CausalEdgeType.CHARACTER_CARRYOVER to
            "Direct character & continuity arc carryover from ${parent.catalog.title} into ${child.catalog.title}"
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
     * Wave 3 #3: Count of remaining unwatched direct prerequisites blocking [entry].
     */
    fun unmetPrerequisiteCount(
        entry: TimelineEntryRelation,
        watchedIds: Set<String>
    ): Int {
        if (entry.isWatched) return 0
        return entry.catalog.prerequisiteTmdbIds.count { it !in watchedIds }
    }

    /**
     * Wave 3 #3: Returns all unwatched projects whose explicit prerequisites are 100% satisfied,
     * ordered by Narrative Multiverse watch priority.
     */
    fun computeUnlockedReadyNextEntries(
        entries: List<TimelineEntryRelation>
    ): List<TimelineEntryRelation> {
        val watchedIds = entries.filter { it.isWatched }.map { it.catalog.tmdbId }.toSet()
        return entries
            .filter { isUnlockedAndReadyNext(it, watchedIds) }
            .sortedBy { it.effectiveNarrativeSortKey }
    }

    /**
     * Wave 3 #5: Computes what finishing [tmdbId] directly unlocks right now vs. partially advances,
     * plus major downstream Multiverse milestone films/series it transitively feeds into.
     */
    fun computeDownstreamUnlockImpact(
        tmdbId: String,
        entries: List<TimelineEntryRelation>
    ): DownstreamUnlockImpact {
        val byId = entries.associateBy { it.catalog.tmdbId }
        val watchedWithThis = entries.filter { it.isWatched }.map { it.catalog.tmdbId }.toSet() + tmdbId

        val directDependents = entries
            .filter { tmdbId in it.catalog.prerequisiteTmdbIds }
            .sortedBy { it.effectiveNarrativeSortKey }

        val immediate = mutableListOf<TimelineEntryRelation>()
        val partial = mutableListOf<Pair<TimelineEntryRelation, String>>()

        for (dep in directDependents) {
            val validPrereqs = dep.catalog.prerequisiteTmdbIds.filter { it in byId }
            val metCount = validPrereqs.count { it in watchedWithThis }
            val totalReq = validPrereqs.size.coerceAtLeast(1)
            if (metCount >= totalReq) {
                immediate += dep
            } else {
                partial += dep to "$metCount/$totalReq prereqs met"
            }
        }

        // Build forward adjacency to discover transitive milestone payoffs beyond direct dependents
        val forwardAdj = mutableMapOf<String, MutableList<String>>()
        for (item in entries) {
            for (pid in item.catalog.prerequisiteTmdbIds) {
                if (pid in byId) {
                    forwardAdj.getOrPut(pid) { mutableListOf() }.add(item.catalog.tmdbId)
                }
            }
        }
        val directIdSet = directDependents.map { it.catalog.tmdbId }.toSet()
        val milestoneSet = FEATURED_MILESTONE_IDS.toSet()
        val visited = mutableSetOf(tmdbId)
        val queue = ArrayDeque<String>()
        queue.add(tmdbId)
        val transitiveMilestones = mutableListOf<TimelineEntryRelation>()

        while (queue.isNotEmpty()) {
            val curr = queue.removeFirst()
            for (next in forwardAdj[curr].orEmpty()) {
                if (visited.add(next)) {
                    queue.add(next)
                    if (next in milestoneSet && next !in directIdSet) {
                        byId[next]?.let { transitiveMilestones += it }
                    }
                }
            }
        }

        return DownstreamUnlockImpact(
            newlyUnlockedOrImmediate = immediate,
            partiallyAdvanced = partial,
            transitiveMilestonePayoffs = transitiveMilestones.sortedBy { it.effectiveNarrativeSortKey }
        )
    }

    /**
     * Wave 3 #1: Shortest Continuity Path A-to-B Finder using BFS over causal prerequisite edges.
     * Searches forward directed path `startTmdbId -> ... -> targetTmdbId` first; if [startTmdbId]
     * is downstream of [targetTmdbId], checks reverse directed path.
     */
    fun findShortestContinuityPath(
        startTmdbId: String,
        targetTmdbId: String,
        entries: List<TimelineEntryRelation>
    ): List<String> = traceContinuityPath(
        startTmdbId = startTmdbId,
        targetTmdbId = targetTmdbId,
        entries = entries,
        allowConvergenceBridge = false
    ).nodeIds

    /**
     * Wave 3 #1 Enhanced: Traces the shortest directed causal chain between [startTmdbId] and
     * [targetTmdbId], and when [allowConvergenceBridge] is true and A/B are parallel branches
     * (e.g., *Spider-Man (2002)* and *The Amazing Spider-Man* converging at *No Way Home*, or
     * *Deadpool & Wolverine* and *The Fantastic Four: First Steps* converging at *Avengers: Doomsday*),
     * discovers their shortest shared Multiverse Convergence Nexus bridge!
     */
    fun traceContinuityPath(
        startTmdbId: String,
        targetTmdbId: String,
        entries: List<TimelineEntryRelation>,
        allowConvergenceBridge: Boolean = true
    ): ContinuityPathResult {
        val byId = entries.associateBy { it.catalog.tmdbId }
        if (startTmdbId.isBlank() || targetTmdbId.isBlank() || startTmdbId !in byId || targetTmdbId !in byId) {
            return ContinuityPathResult(emptyList(), isDirectedCausalChain = true)
        }
        if (startTmdbId == targetTmdbId) {
            val single = byId.getValue(startTmdbId)
            return ContinuityPathResult(
                nodeIds = listOf(startTmdbId),
                isDirectedCausalChain = true,
                totalRuntimeMinutes = single.catalog.runtimeMinutes,
                remainingRuntimeMinutes = single.remainingRuntimeMinutes,
                unwatchedCount = if (single.isWatched) 0 else 1
            )
        }

        val forwardAdj = mutableMapOf<String, MutableList<String>>()
        val undirectedAdj = mutableMapOf<String, MutableList<String>>()
        for (entry in entries) {
            val childId = entry.catalog.tmdbId
            for (parentId in entry.catalog.prerequisiteTmdbIds) {
                if (parentId in byId) {
                    forwardAdj.getOrPut(parentId) { mutableListOf() }.add(childId)
                    undirectedAdj.getOrPut(parentId) { mutableListOf() }.add(childId)
                    undirectedAdj.getOrPut(childId) { mutableListOf() }.add(parentId)
                }
            }
        }

        fun bfs(from: String, to: String, adj: Map<String, List<String>>): List<String> {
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
                for (next in adj[curr].orEmpty()) {
                    if (next !in parentTrack) {
                        parentTrack[next] = curr
                        queue.add(next)
                    }
                }
            }
            return emptyList()
        }

        fun buildSummary(ids: List<String>, directed: Boolean, nexusId: String? = null): ContinuityPathResult {
            val resolved = ids.mapNotNull { byId[it] }
            return ContinuityPathResult(
                nodeIds = ids,
                isDirectedCausalChain = directed,
                convergenceNexusId = nexusId,
                totalRuntimeMinutes = resolved.sumOf { it.catalog.runtimeMinutes.coerceAtLeast(0) },
                remainingRuntimeMinutes = resolved.sumOf { it.remainingRuntimeMinutes },
                unwatchedCount = resolved.count { !it.isWatched }
            )
        }

        val forwardPath = bfs(startTmdbId, targetTmdbId, forwardAdj)
        if (forwardPath.isNotEmpty()) return buildSummary(forwardPath, directed = true)

        val reversePath = bfs(targetTmdbId, startTmdbId, forwardAdj)
        if (reversePath.isNotEmpty()) return buildSummary(reversePath, directed = true)

        if (!allowConvergenceBridge) {
            return ContinuityPathResult(emptyList(), isDirectedCausalChain = true)
        }

        // Check for lowest-hop shared downstream Convergence Nexus (A -> ... -> Nexus <- ... <- B)
        fun downstreamDistances(origin: String): Map<String, Pair<Int, String?>> {
            val dist = mutableMapOf<String, Pair<Int, String?>>()
            val q = ArrayDeque<String>()
            dist[origin] = 0 to null
            q.add(origin)
            while (q.isNotEmpty()) {
                val curr = q.removeFirst()
                val d = dist.getValue(curr).first
                for (next in forwardAdj[curr].orEmpty()) {
                    if (next !in dist) {
                        dist[next] = (d + 1) to curr
                        q.add(next)
                    }
                }
            }
            return dist
        }

        val distA = downstreamDistances(startTmdbId)
        val distB = downstreamDistances(targetTmdbId)
        val sharedNexuses = distA.keys.intersect(distB.keys)
        if (sharedNexuses.isNotEmpty()) {
            val bestNexus = sharedNexuses.minByOrNull {
                distA.getValue(it).first + distB.getValue(it).first
            }!!
            val armA = bfs(startTmdbId, bestNexus, forwardAdj)
            val armB = bfs(targetTmdbId, bestNexus, forwardAdj)
            val combined = armA + armB.dropLast(1).asReversed()
            return buildSummary(combined, directed = false, nexusId = bestNexus)
        }

        val fallbackBridge = bfs(startTmdbId, targetTmdbId, undirectedAdj)
        if (fallbackBridge.isNotEmpty()) {
            val peak = fallbackBridge.mapNotNull { byId[it] }
                .maxByOrNull { it.effectiveNarrativeSortKey }
                ?.catalog?.tmdbId
            return buildSummary(fallbackBridge, directed = false, nexusId = peak)
        }

        return ContinuityPathResult(emptyList(), isDirectedCausalChain = false)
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

    /**
     * Major Wave 15 (`v8.0.0`) #3:
     * Interactive "Nexus Branch / What If I Skip This?" Incursion Simulator.
     * Simulates pruning/skipping [skippedTmdbIds] and computes exact direct broken hand-offs,
     * transitive downstream fractures, runtime saved, and missing setups before *Avengers: Doomsday*
     * (`movie:1003596`) & *Avengers: Secret Wars* (`movie:1003598`).
     */
    fun simulateSkipNexusImpact(
        skippedTmdbIds: Set<String>,
        entries: List<TimelineEntryRelation>
    ): NexusSkipSimulationReport {
        val byId = entries.associateBy { it.catalog.tmdbId }
        val skippedEntries = skippedTmdbIds.mapNotNull { byId[it] }
            .sortedBy { it.effectiveNarrativeSortKey }

        if (skippedEntries.isEmpty()) {
            return NexusSkipSimulationReport(
                skippedEntries = emptyList(),
                runtimeSavedMinutes = 0,
                severity = NexusSkipRiskSeverity.SAFE_SIDE_QUEST,
                directBrokenSetups = emptyList(),
                transitiveImpactedIds = emptySet(),
                fracturedEdgePairs = emptySet(),
                doomsdayImpacted = false,
                secretWarsImpacted = false,
                doomsdayMissingReasons = emptyList(),
                secretWarsMissingReasons = emptyList()
            )
        }

        val forwardAdj = mutableMapOf<String, MutableList<String>>()
        for (item in entries) {
            for (pid in item.catalog.prerequisiteTmdbIds) {
                if (pid in byId) {
                    forwardAdj.getOrPut(pid) { mutableListOf() }.add(item.catalog.tmdbId)
                }
            }
        }

        val directSetups = mutableListOf<MissingDownstreamSetup>()
        val fracturedEdges = linkedSetOf<Pair<String, String>>()
        val transitiveImpacted = linkedSetOf<String>()
        // Maps each impacted node -> first skipped root ancestor that fractured into it
        val rootCauseByNode = mutableMapOf<String, TimelineEntryRelation>()

        val queue = ArrayDeque<String>()
        for (skipEntry in skippedEntries) {
            val sid = skipEntry.catalog.tmdbId
            rootCauseByNode[sid] = skipEntry
            queue.add(sid)

            for (childId in forwardAdj[sid].orEmpty()) {
                val child = byId[childId] ?: continue
                val (edgeType, reason) = classifyEdgeReason(skipEntry, child)
                directSetups += MissingDownstreamSetup(
                    downstreamEntry = child,
                    viaSkippedEntry = skipEntry,
                    edgeType = edgeType,
                    missingContextReason = reason,
                    isDirectEdge = true
                )
            }
        }

        while (queue.isNotEmpty()) {
            val curr = queue.removeFirst()
            val rootSkipped = rootCauseByNode[curr] ?: skippedEntries.first()
            for (next in forwardAdj[curr].orEmpty()) {
                fracturedEdges += (curr to next)
                if (next !in skippedTmdbIds && transitiveImpacted.add(next)) {
                    rootCauseByNode[next] = rootSkipped
                    queue.add(next)
                }
            }
        }

        val doomsdayId = "movie:1003596"
        val secretWarsId = "movie:1003598"
        val doomsdayHit = doomsdayId in transitiveImpacted
        val secretWarsHit = secretWarsId in transitiveImpacted

        fun collectTentpoleReasons(tentpoleId: String): List<String> {
            val tentpole = byId[tentpoleId] ?: return emptyList()
            val reasons = mutableListOf<String>()
            // Direct skipped prerequisites of the tentpole
            for (pid in tentpole.catalog.prerequisiteTmdbIds) {
                if (pid in skippedTmdbIds) {
                    val parent = byId[pid] ?: continue
                    reasons += classifyEdgeReason(parent, tentpole).second
                } else if (pid in transitiveImpacted) {
                    val intermediate = byId[pid] ?: continue
                    val rootSkip = rootCauseByNode[pid]
                    if (rootSkip != null) {
                        reasons += "Skipping ${rootSkip.catalog.title} leaves ${intermediate.catalog.title} ungrounded before ${tentpole.catalog.title}"
                    }
                }
            }
            return reasons.distinct().take(4)
        }

        val doomsdayReasons = if (doomsdayHit) collectTentpoleReasons(doomsdayId) else emptyList()
        val secretWarsReasons = if (secretWarsHit) collectTentpoleReasons(secretWarsId) else emptyList()

        val hasCrossEarthBreak = directSetups.any { it.edgeType == CausalEdgeType.CROSS_EARTH_INCURSION }
        val severity = when {
            doomsdayHit || secretWarsHit -> NexusSkipRiskSeverity.CRITICAL_INCURSION_ANCHOR
            directSetups.size >= 2 || hasCrossEarthBreak || transitiveImpacted.size >= 3 ->
                NexusSkipRiskSeverity.MAJOR_SAGA_BLIND_SPOT
            directSetups.isNotEmpty() -> NexusSkipRiskSeverity.MODERATE_LORE_GAP
            else -> NexusSkipRiskSeverity.SAFE_SIDE_QUEST
        }

        val runtimeSaved = skippedEntries.sumOf { entry ->
            entry.remainingRuntimeMinutes.takeIf { it > 0 } ?: entry.catalog.runtimeMinutes.coerceAtLeast(30)
        }

        return NexusSkipSimulationReport(
            skippedEntries = skippedEntries,
            runtimeSavedMinutes = runtimeSaved,
            severity = severity,
            directBrokenSetups = directSetups.sortedBy { it.downstreamEntry.effectiveNarrativeSortKey },
            transitiveImpactedIds = transitiveImpacted,
            fracturedEdgePairs = fracturedEdges,
            doomsdayImpacted = doomsdayHit,
            secretWarsImpacted = secretWarsHit,
            doomsdayMissingReasons = doomsdayReasons,
            secretWarsMissingReasons = secretWarsReasons
        )
    }
}

enum class NexusSkipRiskSeverity(val badgeLabel: String, val summaryHeadline: String) {
    SAFE_SIDE_QUEST(
        badgeLabel = "Safe Side-Quest",
        summaryHeadline = "Self-contained branch — zero missing setups for Doomsday or Secret Wars."
    ),
    MODERATE_LORE_GAP(
        badgeLabel = "Minor Lore Gap",
        summaryHeadline = "Skips character or relic callbacks in 1–2 follow-ups without breaking tentpoles."
    ),
    MAJOR_SAGA_BLIND_SPOT(
        badgeLabel = "Major Saga Blind Spot",
        summaryHeadline = "Breaks cross-Earth or multi-project continuity threads downstream."
    ),
    CRITICAL_INCURSION_ANCHOR(
        badgeLabel = "Critical Incursion Anchor",
        summaryHeadline = "Feeds Avengers: Doomsday / Secret Wars — skipping leaves major plot blind spots!"
    )
}

data class MissingDownstreamSetup(
    val downstreamEntry: TimelineEntryRelation,
    val viaSkippedEntry: TimelineEntryRelation,
    val edgeType: CausalEdgeType,
    val missingContextReason: String,
    val isDirectEdge: Boolean
)

data class NexusSkipSimulationReport(
    val skippedEntries: List<TimelineEntryRelation>,
    val runtimeSavedMinutes: Int,
    val severity: NexusSkipRiskSeverity,
    val directBrokenSetups: List<MissingDownstreamSetup>,
    val transitiveImpactedIds: Set<String>,
    val fracturedEdgePairs: Set<Pair<String, String>>,
    val doomsdayImpacted: Boolean,
    val secretWarsImpacted: Boolean,
    val doomsdayMissingReasons: List<String>,
    val secretWarsMissingReasons: List<String>
)

