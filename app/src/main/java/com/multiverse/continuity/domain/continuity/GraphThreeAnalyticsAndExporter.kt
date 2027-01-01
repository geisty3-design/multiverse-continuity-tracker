package com.multiverse.continuity.domain.continuity

import com.multiverse.continuity.core.model.EarthId
import com.multiverse.continuity.core.model.MediaType
import com.multiverse.continuity.core.model.PlacementSource
import com.multiverse.continuity.data.local.entity.MediaCatalogEntity
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import com.multiverse.continuity.data.local.entity.UserWatchStateEntity

enum class ContinuitySpotlightThread(
    val label: String,
    val badgeEmoji: String,
    val description: String
) {
    WOLVERINE("Wolverine & Weapon X", "🐾", "Logan across Earth-10005, Yost-Verse, X-Men '97 & Deadpool & Wolverine"),
    SPIDER_MAN("Spider-Man Web", "🕷️", "Peter Parker & Miles Morales across 616, 96283, 120703, 1610B, 92131 & 26496"),
    DAREDEVIL("Daredevil & Street", "⚖️", "Matt Murdock, Kingpin, Punisher & Defenders into Echo, She-Hulk & Born Again"),
    LOKI_TVA("Loki & TVA Nexus", "⏳", "Loki, Kang/TVA, Sacred Timeline pruning, Alioth & Multiverse Tree"),
    DOCTOR_DOOM_F4("Doom & Fantastic Four", "🛡️", "Reed Richards, Victor Von Doom, Galactus & Battleworld path to Doomsday/Secret Wars"),
    DARKHOLD("Darkhold & Mystic", "📕", "Agatha, Scarlet Witch, Doctor Strange, AoS Darkhold, Ghost Rider & Witches' Road"),
    TESSERACT("Tesseract & Stones", "💎", "Space Stone & Infinity Stones from First Avenger & Captain Marvel through Endgame & Loki"),
    TEN_RINGS("Ten Rings & Bangle", "⭕", "Wenwu's Ten Rings & Kamala's Quantum Bands signaling across the cosmos")
}

data class KeystoneCentralityScore(
    val tmdbId: String,
    val transitiveDownstreamCount: Int,
    val crossEarthBridgeCount: Int,
    val compositeCentralityScore: Int,
    val rankOneBased: Int,
    val tierBadge: String
)

data class SvgExportNode(
    val tmdbId: String,
    val title: String,
    val earthId: EarthId,
    val year: Int,
    val worldX: Float,
    val worldY: Float,
    val isWatched: Boolean,
    val isUnlockedReady: Boolean,
    val isOnHighlightedPath: Boolean,
    val isKeystoneApex: Boolean,
    val keystoneDownstreamCount: Int,
    val isDimmedByFilter: Boolean
)

/**
 * Wave 17 (`v8.2.0`) — Continuity Graph 3.0 Engine:
 * 1. TVA Parallel Earth Swimlane X-Packing & Chronological Scrubber (`1942 → 2029`)
 * 2. Character & Relic Thread Isolation Spotlight
 * 3. Collapsible Infinity Saga Phase 1–3 Macro-Nodes
 * 4. Keystone Centrality Impact Ranking
 * 5. Print-Grade Standalone `.svg` Vector Wall-Chart Generator (`3840×2160` viewBox)
 */
object GraphThreeAnalyticsAndExporter {

    const val MIN_SCRUB_YEAR = 1942
    const val MAX_SCRUB_YEAR = 2029

    // =========================================================================
    // 1. Chronological Year Scrubber (1942 -> 2029)
    // =========================================================================

    fun isIlluminatedAtYear(entry: TimelineEntryRelation, scrubYear: Int): Boolean {
        val clamped = scrubYear.coerceIn(MIN_SCRUB_YEAR, MAX_SCRUB_YEAR)
        if (clamped >= MAX_SCRUB_YEAR) return true
        // Ancient prequels (e.g., Eyes of Wakanda / Eternals / Tales of Asgard < 1942) illuminate at 1942 start
        val effectiveYear = entry.catalog.inUniverseYearStart.coerceAtLeast(MIN_SCRUB_YEAR)
        return effectiveYear <= clamped
    }

    // =========================================================================
    // 2. Single Character / Relic Thread Isolation Spotlight
    // =========================================================================

    private val EXPLICIT_THREAD_IDS: Map<ContinuitySpotlightThread, Set<String>> = mapOf(
        ContinuitySpotlightThread.WOLVERINE to setOf(
            "movie:36657", "movie:36658", "movie:36668", "movie:2080", "movie:49538",
            "movie:76170", "movie:127585", "movie:246655", "movie:263115", "movie:383498",
            "movie:533535", "movie:14611", "tv:15447:s1", "tv:4574:s1", "tv:4574:s1:e27-57",
            "tv:4574:s1:e58-76", "tv:138502:s1", "tv:138502:s2", "tv:138502:s3",
            "movie:1003596", "movie:1003598"
        ),
        ContinuitySpotlightThread.SPIDER_MAN to setOf(
            "movie:557", "movie:558", "movie:559", "movie:1930", "movie:102382",
            "movie:271110", "movie:315635", "movie:299534", "movie:299536",
            "short:631132", "movie:429617", "movie:634649", "movie:969681",
            "movie:324857", "movie:569094", "tv:888:s1", "tv:888:s1:e17-18",
            "tv:888:s1:e19-52", "tv:888:s1:e53-65", "tv:1668:s1", "tv:3854:s1",
            "tv:3854:s2", "tv:138503:s1", "tv:138503:s2", "movie:1003596", "movie:1003598"
        ),
        ContinuitySpotlightThread.DAREDEVIL to setOf(
            "movie:9480", "movie:9947", "tv:61889:s1", "tv:61889:s2", "tv:61889:s3",
            "tv:62285:s1", "tv:67178:s1", "tv:67178:s2", "movie:634649", "tv:88329:s1",
            "tv:92783:s1", "tv:122226:s1", "tv:202555:s1", "tv:202555:s2", "tv:202555:s3",
            "movie:969681"
        ),
        ContinuitySpotlightThread.LOKI_TVA to setOf(
            "movie:10195", "movie:24428", "movie:76338", "movie:284053", "movie:299536",
            "movie:299534", "tv:84958:s1", "tv:84958:s2", "movie:640146", "movie:533535",
            "movie:1003596", "movie:1003598"
        ),
        ContinuitySpotlightThread.DOCTOR_DOOM_F4 to setOf(
            "movie:9738", "movie:1979", "movie:166424", "tv:4604:s1", "tv:3702:s1",
            "movie:453395", "movie:533535", "movie:986056", "movie:617126",
            "movie:1003596", "movie:1003598"
        ),
        ContinuitySpotlightThread.DARKHOLD to setOf(
            "tv:1403:s4", "tv:1403:s4:lmd", "tv:1403:s4:agents-of-hydra", "tv:67466:s3",
            "movie:284052", "tv:85271:s1", "movie:453395", "tv:138501:s1", "tv:226637:s1"
        ),
        ContinuitySpotlightThread.TESSERACT to setOf(
            "movie:1771", "tv:61550:s1", "movie:299537", "movie:24428", "movie:99861",
            "movie:118340", "movie:284052", "movie:284053", "movie:299536", "movie:299534",
            "tv:84958:s1", "tv:91363:s1"
        ),
        ContinuitySpotlightThread.TEN_RINGS to setOf(
            "movie:1726", "movie:68721", "short:253980", "movie:566525", "tv:92782:s1",
            "movie:609681", "tv:197189:s1", "movie:1003596"
        )
    )

    fun matchesSpotlightThread(
        entry: TimelineEntryRelation,
        thread: ContinuitySpotlightThread
    ): Boolean {
        val id = entry.catalog.tmdbId
        if (id.startsWith("macro:")) {
            // Macro-nodes illuminate for Infinity-era threads
            return thread in setOf(
                ContinuitySpotlightThread.SPIDER_MAN,
                ContinuitySpotlightThread.LOKI_TVA,
                ContinuitySpotlightThread.TESSERACT,
                ContinuitySpotlightThread.TEN_RINGS
            )
        }
        if (id in EXPLICIT_THREAD_IDS[thread].orEmpty()) return true
        val hay = "${entry.catalog.title} ${entry.catalog.overview} ${entry.catalog.placementReasoning}".lowercase()
        return when (thread) {
            ContinuitySpotlightThread.WOLVERINE ->
                hay.contains("wolverine") || hay.contains("logan") || hay.contains("weapon x")
            ContinuitySpotlightThread.SPIDER_MAN ->
                hay.contains("spider-man") || hay.contains("spider-verse") || hay.contains("peter parker")
            ContinuitySpotlightThread.DAREDEVIL ->
                hay.contains("daredevil") || hay.contains("kingpin") || hay.contains("matt murdock") || hay.contains("punisher")
            ContinuitySpotlightThread.LOKI_TVA ->
                hay.contains("loki") || hay.contains("tva") || hay.contains("time variance") || hay.contains("kang")
            ContinuitySpotlightThread.DOCTOR_DOOM_F4 ->
                hay.contains("fantastic four") || hay.contains("doom") || hay.contains("galactus") || hay.contains("battleworld")
            ContinuitySpotlightThread.DARKHOLD ->
                hay.contains("darkhold") || hay.contains("scarlet witch") || hay.contains("agatha") || hay.contains("sorcerer")
            ContinuitySpotlightThread.TESSERACT ->
                hay.contains("tesseract") || hay.contains("infinity stone") || hay.contains("infinity gauntlet")
            ContinuitySpotlightThread.TEN_RINGS ->
                hay.contains("ten rings") || hay.contains("wenwu") || hay.contains("bangle") || hay.contains("kamala")
        }
    }

    // =========================================================================
    // 3. Keystone Centrality Impact Badges
    // =========================================================================

    fun computeKeystoneCentralityScores(
        entries: List<TimelineEntryRelation>
    ): Map<String, KeystoneCentralityScore> {
        if (entries.isEmpty()) return emptyMap()
        val edges = ContinuityGraphAnalyzer.extractEdges(entries)
        val outgoing = HashMap<String, MutableList<GraphEdge>>()
        for (edge in edges) {
            outgoing.getOrPut(edge.fromTmdbId) { mutableListOf() }.add(edge)
        }

        data class RawScore(
            val id: String,
            val downstream: Int,
            val crossEarth: Int,
            val composite: Int
        )

        val rawList = entries.map { entry ->
            val startId = entry.catalog.tmdbId
            val visited = HashSet<String>()
            val queue = ArrayDeque<String>()
            var crossEarthHits = 0
            outgoing[startId]?.forEach { e ->
                if (visited.add(e.toTmdbId)) {
                    queue.add(e.toTmdbId)
                }
                if (e.isCrossEarthIncursion) crossEarthHits++
            }
            while (queue.isNotEmpty()) {
                val curr = queue.removeFirst()
                outgoing[curr]?.forEach { e ->
                    if (visited.add(e.toTmdbId)) {
                        queue.add(e.toTmdbId)
                    }
                }
            }
            val downstreamCount = visited.size
            val composite = downstreamCount * 3 + crossEarthHits * 5
            RawScore(startId, downstreamCount, crossEarthHits, composite)
        }.sortedWith(
            compareByDescending<RawScore> { it.composite }
                .thenByDescending { it.downstream }
                .thenBy { it.id }
        )

        return rawList.mapIndexed { idx, raw ->
            val rank = idx + 1
            val badge = when {
                raw.downstream >= 12 || (rank <= 5 && raw.downstream >= 5) -> "★ Apex Keystone #$rank"
                raw.downstream >= 5 -> "◆ Nexus Hub (${raw.downstream} downstream)"
                raw.downstream >= 2 -> "● Anchor (${raw.downstream} downstream)"
                else -> "Leaf / Culmination"
            }
            raw.id to KeystoneCentralityScore(
                tmdbId = raw.id,
                transitiveDownstreamCount = raw.downstream,
                crossEarthBridgeCount = raw.crossEarth,
                compositeCentralityScore = raw.composite,
                rankOneBased = rank,
                tierBadge = badge
            )
        }.toMap()
    }

    // =========================================================================
    // 4. Collapsible Phase & Saga Macro-Nodes (Phases 1-3 -> Super-Nodes)
    // =========================================================================

    fun applyInfinitySagaMacroCollapse(
        entries: List<TimelineEntryRelation>,
        protectedIds: Set<String> = emptySet()
    ): List<TimelineEntryRelation> {
        // Partition Earth-616 Infinity Saga movies/shorts into Phase 1 (<=2012), Phase 2 (2013-2015), Phase 3 (2016-2023)
        fun phaseBucket(entry: TimelineEntryRelation): Int? {
            val cat = entry.catalog
            if (cat.tmdbId in protectedIds) return null
            if (cat.earthId != EarthId.EARTH_616 || cat.sagaName != "Infinity Saga") return null
            if (cat.mediaType == MediaType.TV) return null
            val relYear = cat.releaseDate?.take(4)?.toIntOrNull() ?: cat.inUniverseYearStart
            return when {
                relYear <= 2012 -> 1
                relYear in 2013..2015 -> 2
                relYear in 2016..2019 -> 3
                else -> null
            }
        }

        val bucketed = HashMap<Int, MutableList<TimelineEntryRelation>>()
        val remaining = mutableListOf<TimelineEntryRelation>()
        for (entry in entries) {
            val b = phaseBucket(entry)
            if (b != null) {
                bucketed.getOrPut(b) { mutableListOf() }.add(entry)
            } else {
                remaining.add(entry)
            }
        }
        if (bucketed.isEmpty()) return entries

        val memberIdToMacroId = HashMap<String, String>()
        val macroEntries = listOf(1, 2, 3).mapNotNull { phase ->
            val members = bucketed[phase]?.takeIf { it.size >= 2 } ?: return@mapNotNull null
            val macroId = "macro:infinity_phase_$phase"
            members.forEach { memberIdToMacroId[it.catalog.tmdbId] = macroId }
            val allWatched = members.all { it.isWatched }
            val watchedCnt = members.count { it.isWatched }
            val minYear = members.minOf { it.catalog.inUniverseYearStart }
            val avgNarr = members.map { it.effectiveNarrativeSortKey }.average()
            val avgChrono = members.map { it.catalog.chronologicalSortKey }.average()
            val totalRuntime = members.sumOf { it.catalog.runtimeMinutes }
            val externalPrereqs = buildList {
                if (phase == 2 && bucketed[1]?.size?.let { it >= 2 } == true) add("macro:infinity_phase_1")
                if (phase == 3 && bucketed[2]?.size?.let { it >= 2 } == true) add("macro:infinity_phase_2")
                members.flatMap { it.catalog.prerequisiteTmdbIds }.forEach { pid ->
                    val mapped = memberIdToMacroId[pid] ?: pid
                    if (mapped != macroId) add(mapped)
                }
            }.distinct()

            TimelineEntryRelation(
                catalog = MediaCatalogEntity(
                    tmdbId = macroId,
                    mediaType = MediaType.MOVIE,
                    title = "📦 Infinity Saga Phase $phase ($watchedCnt/${members.size})",
                    posterUrl = null,
                    releaseDate = members.mapNotNull { it.catalog.releaseDate }.minOrNull(),
                    productionStudio = "Marvel Studios",
                    earthId = EarthId.EARTH_616,
                    inUniverseYearStart = minYear,
                    chronologicalSortKey = avgChrono,
                    narrativeMultiverseSortKey = avgNarr,
                    placementSource = PlacementSource.CURATED,
                    placementReasoning = "Collapsed Phase $phase macro-node (${members.size} films: ${members.take(4).joinToString { it.catalog.title }}…).",
                    overview = "Macro-node collapsing ${members.size} Phase $phase Infinity Saga chapters ($watchedCnt/${members.size} watched).",
                    sagaName = "Infinity Saga",
                    runtimeMinutes = totalRuntime,
                    totalEpisodes = members.size,
                    prerequisiteTmdbIds = externalPrereqs
                ),
                watchState = UserWatchStateEntity(
                    tmdbId = macroId,
                    isWatched = allWatched,
                    watchedEpisodesCount = watchedCnt
                )
            )
        }

        // Rewrite remaining entries' prerequisiteTmdbIds so edges point cleanly from macro-nodes!
        val rewrittenRemaining = remaining.map { entry ->
            val remappedPrereqs = entry.catalog.prerequisiteTmdbIds
                .map { pid -> memberIdToMacroId[pid] ?: pid }
                .distinct()
            if (remappedPrereqs == entry.catalog.prerequisiteTmdbIds) {
                entry
            } else {
                entry.copy(catalog = entry.catalog.copy(prerequisiteTmdbIds = remappedPrereqs))
            }
        }
        // Any bucket with only 1 item wasn't collapsed—put it back
        val uncollapsedSingles = listOf(1, 2, 3).flatMap { p ->
            val list = bucketed[p].orEmpty()
            if (list.size < 2) list else emptyList()
        }

        return (macroEntries + uncollapsedSingles + rewrittenRemaining)
            .sortedBy { it.effectiveNarrativeSortKey }
    }

    // =========================================================================
    // 5. TVA Parallel Earth Swimlane X-Axis Coordinate Packer
    // =========================================================================

    /**
     * Assigns compact TVA Parallel Earth Swimlane X coordinates ordered chronologically
     * (`inUniverseYearStart` + `chronologicalSortKey`) so parallel Earth tracks sit vertically
     * aligned across time and vertical cross-Earth incursion arrows jump cleanly across lanes!
     */
    fun computeTvaParallelSwimlaneXPositions(
        entries: List<TimelineEntryRelation>
    ): Map<String, Float> {
        if (entries.isEmpty()) return emptyMap()
        val chronoOrdered = entries.sortedWith(
            compareBy<TimelineEntryRelation> { it.catalog.inUniverseYearStart.coerceAtLeast(1940) }
                .thenBy { it.catalog.chronologicalSortKey }
                .thenBy { it.effectiveNarrativeSortKey }
        )
        // Group into chronological columns per Earth while keeping minimum 115f spacing within same Earth lane
        val lastXByEarth = HashMap<EarthId, Float>()
        val result = HashMap<String, Float>(entries.size)
        val total = chronoOrdered.size.coerceAtLeast(1)
        val targetSpan = (total * 72f).coerceIn(1100f, 6800f)

        chronoOrdered.forEachIndexed { idx, entry ->
            val idealX = 200f + (idx.toFloat() / total.toFloat()) * targetSpan
            val prevInLane = lastXByEarth[entry.catalog.earthId]
            val placedX = if (prevInLane != null && idealX - prevInLane < 118f) {
                prevInLane + 118f
            } else {
                idealX
            }
            lastXByEarth[entry.catalog.earthId] = placedX
            result[entry.catalog.tmdbId] = placedX
        }
        return result
    }

    // =========================================================================
    // 6. Print-Grade Standalone Vector `.svg` Wall-Chart Generator (3840x2160)
    // =========================================================================

    private fun escapeXml(raw: String): String = buildString(raw.length + 16) {
        for (ch in raw) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> append(ch)
            }
        }
    }

    fun earthHexColor(earth: EarthId): String = when (earth) {
        EarthId.EARTH_616 -> "#38BDF8"
        EarthId.EARTH_828 -> "#22D3EE"
        EarthId.EARTH_10005 -> "#FACC15"
        EarthId.EARTH_96283 -> "#F87171"
        EarthId.EARTH_120703 -> "#60A5FA"
        EarthId.EARTH_1610B -> "#FB7185"
        EarthId.SPIDER_VERSE -> "#E879F9"
        EarthId.EARTH_92131 -> "#F59E0B"
        EarthId.EARTH_8096 -> "#4ADE80"
        EarthId.EARTH_26496 -> "#818CF8"
        EarthId.TVA_VOID -> "#FB923C"
        EarthId.ALTERNATE -> "#A78BFA"
    }

    fun buildStandaloneSvgWallChart(
        clusterTitle: String,
        earths: List<EarthId>,
        nodes: List<SvgExportNode>,
        edges: List<GraphEdge>,
        highlightedPath: List<String>,
        scrubYear: Int? = null,
        spotlightLabel: String? = null
    ): String {
        val width = 3840
        val height = 2160
        val maxWorldX = (nodes.maxOfOrNull { it.worldX } ?: 1200f) + 180f
        val maxWorldY = (nodes.maxOfOrNull { it.worldY } ?: 600f) + 150f

        fun mapX(wx: Float): Float = 260f + ((wx / maxWorldX) * (width - 380f))
        fun mapY(wy: Float): Float = 260f + ((wy / maxWorldY) * (height - 400f))
        fun fmt(v: Float): String = String.format(java.util.Locale.US, "%.1f", v)

        val watchedCount = nodes.count { it.isWatched }
        val readyCount = nodes.count { it.isUnlockedReady }
        val incursionCount = edges.count { it.isCrossEarthIncursion }
        val nodeLookup = nodes.associateBy { it.tmdbId }
        val pathPairs = buildSet {
            highlightedPath.zipWithNext().forEach { (a, b) ->
                add(a to b)
                add(b to a)
            }
        }

        val subtitleParts = mutableListOf(
            "$watchedCount/${nodes.size} Watched",
            "$readyCount Ready Next",
            "$incursionCount Cross-Earth Incursions"
        )
        if (scrubYear != null && scrubYear < MAX_SCRUB_YEAR) {
            subtitleParts += "Chronology ≤ Year $scrubYear"
        }
        if (!spotlightLabel.isNullOrBlank()) {
            subtitleParts += "Spotlight: $spotlightLabel"
        }

        return buildString(32_768) {
            appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
            appendLine("""<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 $width $height" width="$width" height="$height">""")
            appendLine("""  <defs>""")
            appendLine("""    <linearGradient id="bgGrad" x1="0" y1="0" x2="1" y2="1">""")
            appendLine("""      <stop offset="0%" stop-color="#060913"/>""")
            appendLine("""      <stop offset="100%" stop-color="#0D1426"/>""")
            appendLine("""    </linearGradient>""")
            appendLine("""    <marker id="arrowAmber" markerWidth="8" markerHeight="8" refX="6" refY="3" orient="auto">""")
            appendLine("""      <path d="M0,0 L0,6 L7,3 z" fill="#FBBF24"/>""")
            appendLine("""    </marker>""")
            appendLine("""  </defs>""")
            appendLine("""  <rect width="$width" height="$height" fill="url(#bgGrad)"/>""")

            // Header
            appendLine(
                """  <text x="80" y="96" fill="#FBBF24" font-family="sans-serif" font-size="54" font-weight="bold">MULTIVERSE CONTINUITY GRAPH 3.0 • ${escapeXml(clusterTitle.uppercase())}</text>"""
            )
            appendLine(
                """  <text x="80" y="148" fill="#CBD5E1" font-family="sans-serif" font-size="30">${escapeXml(subtitleParts.joinToString("  •  "))}</text>"""
            )

            // Swimlanes
            earths.forEachIndexed { idx, earth ->
                val sy = mapY(95f + idx * 135f)
                val hex = earthHexColor(earth)
                appendLine(
                    """  <rect x="64" y="${fmt(sy - 46f)}" width="${width - 128}" height="92" rx="14" fill="$hex" fill-opacity="0.045"/>"""
                )
                appendLine(
                    """  <line x1="64" y1="${fmt(sy)}" x2="${width - 64}" y2="${fmt(sy)}" stroke="$hex" stroke-opacity="0.28" stroke-width="2.5"/>"""
                )
                appendLine(
                    """  <text x="80" y="${fmt(sy - 14f)}" fill="$hex" font-family="sans-serif" font-size="24" font-weight="bold">${escapeXml(earth.canonicalName)}</text>"""
                )
            }

            // Edges
            for (edge in edges) {
                val s = nodeLookup[edge.fromTmdbId] ?: continue
                val d = nodeLookup[edge.toTmdbId] ?: continue
                val sx = mapX(s.worldX)
                val sy = mapY(s.worldY)
                val dx = mapX(d.worldX)
                val dy = mapY(d.worldY)
                val midX = (sx + dx) / 2f
                val lift = if (edge.fromEarth == edge.toEarth) -48f else 0f
                val inPath = (edge.fromTmdbId to edge.toTmdbId) in pathPairs
                val dimmed = s.isDimmedByFilter || d.isDimmedByFilter
                val strokeHex = when {
                    inPath -> "#FBBF24"
                    edge.isCrossEarthIncursion -> "#FBBF24"
                    edge.edgeType == CausalEdgeType.RELIC_OR_STONE -> "#C084FC"
                    edge.edgeType == CausalEdgeType.POST_CREDITS_HOOK -> "#38BDF8"
                    else -> "#34D399"
                }
                val opacity = when {
                    dimmed -> "0.14"
                    inPath -> "0.96"
                    edge.isCrossEarthIncursion -> "0.75"
                    else -> "0.42"
                }
                val sw = if (inPath) "6.5" else if (edge.isCrossEarthIncursion) "3.8" else "2.2"
                val marker = if (inPath || edge.isCrossEarthIncursion) """ marker-end="url(#arrowAmber)"""" else ""
                appendLine(
                    """  <path d="M ${fmt(sx)} ${fmt(sy)} C ${fmt(midX)} ${fmt(sy + lift)}, ${fmt(midX)} ${fmt(dy + lift)}, ${fmt(dx)} ${fmt(dy)}" fill="none" stroke="$strokeHex" stroke-opacity="$opacity" stroke-width="$sw"$marker/>"""
                )
            }

            // Nodes
            for (node in nodes) {
                val cx = mapX(node.worldX)
                val cy = mapY(node.worldY)
                val hex = earthHexColor(node.earthId)
                val opacity = if (node.isDimmedByFilter) "0.20" else "1.0"
                val fill = when {
                    node.isWatched -> hex
                    node.isUnlockedReady -> "#0F2D2A"
                    else -> "#161D2E"
                }
                val stroke = when {
                    node.isOnHighlightedPath || node.isKeystoneApex -> "#FBBF24"
                    node.isUnlockedReady -> "#34D399"
                    else -> hex
                }
                val r = when {
                    node.isOnHighlightedPath || node.isKeystoneApex -> 19f
                    node.isUnlockedReady -> 16f
                    else -> 13f
                }
                if (node.isKeystoneApex && !node.isDimmedByFilter) {
                    appendLine(
                        """  <circle cx="${fmt(cx)}" cy="${fmt(cy)}" r="${fmt(r + 8f)}" fill="#FBBF24" fill-opacity="0.22"/>"""
                    )
                }
                appendLine(
                    """  <circle cx="${fmt(cx)}" cy="${fmt(cy)}" r="${fmt(r)}" fill="$fill" stroke="$stroke" stroke-width="3.6" opacity="$opacity"/>"""
                )
                val shortLabel = node.title.let { if (it.length > 22) it.take(21) + "…" else it }
                val prefix = if (node.isKeystoneApex) "★ " else ""
                appendLine(
                    """  <text x="${fmt(cx)}" y="${fmt(cy + r + 24f)}" text-anchor="middle" fill="#E2E8F0" font-family="sans-serif" font-size="18" opacity="$opacity">${escapeXml(prefix + shortLabel)}</text>"""
                )
            }

            // Legend Footer
            appendLine(
                """  <text x="80" y="${height - 48}" fill="#94A3B8" font-family="sans-serif" font-size="24">Legend:  ● Solid = Watched   ◎ Emerald = Ready Next   ★ Gold Crown = Apex Keystone Nexus   ━ Amber = Cross-Earth Incursion   ━ Violet = Relic   ━ Cyan = Stinger</text>"""
            )
            appendLine("""</svg>""")
        }
    }
}
