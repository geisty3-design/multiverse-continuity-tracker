package com.multiverse.continuity.ui.graph

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlaylistAddCheck
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.multiverse.continuity.core.model.EarthId
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import com.multiverse.continuity.domain.continuity.ContinuityGraphAnalyzer
import com.multiverse.continuity.domain.continuity.GraphEdge
import com.multiverse.continuity.ui.theme.SacredAmber
import com.multiverse.continuity.ui.theme.YggdrasilEmerald
import com.multiverse.continuity.ui.theme.badgeColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.hypot

private enum class GraphFocusCluster(val label: String) {
    CONNECTED_NEXUS("Nexus & Crossovers"),
    DOOMSDAY_SECRET_WARS("Doomsday & Secret Wars"),
    SPIDER_VERSE_INCURSION("Spider-Man Incursions"),
    FOX_VOID_CONVERGENCE("Fox X-Men & TVA Void"),
    ALL_ENTRIES("Full Multiverse")
}

private data class PositionedNode(
    val entry: TimelineEntryRelation,
    val worldPos: Offset,
    val isUnlockedReady: Boolean
)

@Composable
fun MultiverseGraphScreen(
    activeEntries: List<TimelineEntryRelation>,
    onOpenWatchLog: (TimelineEntryRelation) -> Unit,
    onOpenInPrepPlanner: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var cluster by remember { mutableStateOf(GraphFocusCluster.CONNECTED_NEXUS) }
    var scale by remember { mutableFloatStateOf(0.85f) }
    var panOffset by remember { mutableStateOf(Offset(40f, 30f)) }
    var canvasSize by remember { mutableStateOf(IntSize(900, 700)) }
    var selectedNodeId by remember { mutableStateOf<String?>("movie:1003596") }
    var selectedEdge by remember { mutableStateOf<GraphEdge?>(null) }

    var showSearchBox by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showPathfinderBar by remember { mutableStateOf(false) }
    var pathStartId by remember { mutableStateOf<String?>("movie:1726") } // Iron Man
    var pathTargetId by remember { mutableStateOf<String?>("movie:1003596") } // Avengers: Doomsday
    var showLegend by remember { mutableStateOf(false) }

    val pulseTransition = rememberInfiniteTransition(label = "ready_node_pulse")
    val pulseMultiplier by pulseTransition.animateFloat(
        initialValue = 1.25f,
        targetValue = 1.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ready_ring_scale"
    )

    val watchedIdSet = remember(activeEntries) {
        activeEntries.filter { it.isWatched }.map { it.catalog.tmdbId }.toSet()
    }

    val visibleEntries = remember(activeEntries, cluster) {
        val sorted = activeEntries.sortedBy { it.effectiveNarrativeSortKey }
        val allEdges = ContinuityGraphAnalyzer.extractEdges(sorted)
        val connectedIds = (allEdges.map { it.fromTmdbId } + allEdges.map { it.toTmdbId }).toSet()

        when (cluster) {
            GraphFocusCluster.CONNECTED_NEXUS ->
                sorted.filter { it.catalog.tmdbId in connectedIds }
            GraphFocusCluster.DOOMSDAY_SECRET_WARS -> {
                val planIds = ContinuityGraphAnalyzer.computePrepPlan(
                    targetTmdbId = "movie:1003598",
                    allActiveEntries = sorted,
                    includeTransitiveChain = true,
                    unwatchedOnly = false,
                    dailyHoursBudget = 3f
                )?.orderedPrerequisites?.map { it.catalog.tmdbId }.orEmpty().toSet() +
                    setOf("movie:1003596", "movie:1003598")
                sorted.filter { it.catalog.tmdbId in planIds }
            }
            GraphFocusCluster.SPIDER_VERSE_INCURSION ->
                sorted.filter {
                    it.catalog.earthId in setOf(EarthId.EARTH_96283, EarthId.EARTH_120703, EarthId.SPIDER_VERSE) ||
                        it.catalog.sagaName == "Spider-Man & Sony Multiverse" ||
                        it.catalog.title.contains("Spider-Man", ignoreCase = true) ||
                        it.catalog.tmdbId == "movie:453395"
                }
            GraphFocusCluster.FOX_VOID_CONVERGENCE ->
                sorted.filter {
                    it.catalog.earthId in setOf(EarthId.EARTH_10005, EarthId.TVA_VOID) ||
                        it.catalog.tmdbId in setOf(
                            "movie:36647", "movie:36586", "movie:36648",
                            "movie:9480", "movie:9947", "movie:9738", "movie:1979",
                            "movie:1003596", "movie:1003598"
                        )
                }
            GraphFocusCluster.ALL_ENTRIES -> sorted
        }
    }

    val earthsPresent = remember(visibleEntries) {
        EarthId.entries.filter { e -> visibleEntries.any { it.catalog.earthId == e } }
            .ifEmpty { listOf(EarthId.EARTH_616) }
    }

    val positionedNodes = remember(visibleEntries, earthsPresent, watchedIdSet) {
        val rowMap = earthsPresent.withIndex().associate { it.value to it.index }
        visibleEntries.mapIndexed { idx, entry ->
            val row = rowMap[entry.catalog.earthId] ?: 0
            val x = 180f + (idx * 135f)
            val y = 95f + (row * 135f)
            PositionedNode(
                entry = entry,
                worldPos = Offset(x, y),
                isUnlockedReady = ContinuityGraphAnalyzer.isUnlockedAndReadyNext(entry, watchedIdSet)
            )
        }
    }

    val nodeById = remember(positionedNodes) {
        positionedNodes.associateBy { it.entry.catalog.tmdbId }
    }

    val edges = remember(visibleEntries) {
        ContinuityGraphAnalyzer.extractEdges(visibleEntries)
    }

    // Wave 3 #1: Highlighted A-to-B Shortest Continuity Path
    val shortestPathIds = remember(showPathfinderBar, pathStartId, pathTargetId, activeEntries) {
        if (!showPathfinderBar || pathStartId == null || pathTargetId == null) {
            emptyList()
        } else {
            ContinuityGraphAnalyzer.findShortestContinuityPath(
                startTmdbId = pathStartId!!,
                targetTmdbId = pathTargetId!!,
                entries = activeEntries
            )
        }
    }
    val shortestPathPairs = remember(shortestPathIds) {
        shortestPathIds.zipWithNext().toSet()
    }

    fun centerCameraOnNode(node: PositionedNode) {
        val targetScale = scale.coerceIn(0.75f, 1.25f)
        scale = targetScale
        panOffset = Offset(
            x = (canvasSize.width / 2f) - (node.worldPos.x * targetScale),
            y = (canvasSize.height / 2f) - (node.worldPos.y * targetScale)
        )
        selectedNodeId = node.entry.catalog.tmdbId
    }

    val selectedEntry = selectedNodeId?.let { nodeById[it]?.entry }
        ?: selectedNodeId?.let { id -> activeEntries.firstOrNull { it.catalog.tmdbId == id } }
    val textMeasurer = rememberTextMeasurer()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    imageVector = Icons.Default.Hub,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Multiverse Continuity Graph 2.0",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Pulsing rings = Ready Next • Tap nodes or arcs • A→B Pathfinder",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { showSearchBox = !showSearchBox }) {
                    Icon(Icons.Default.Search, contentDescription = "Find Node in Graph")
                }
                IconButton(onClick = { showPathfinderBar = !showPathfinderBar }) {
                    Icon(
                        Icons.Default.Route,
                        contentDescription = "Toggle A-to-B Pathfinder",
                        tint = if (showPathfinderBar) SacredAmber else MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(
                    onClick = {
                        scope.launch {
                            exportSubGraphPng(
                                context = context,
                                clusterTitle = cluster.label,
                                earths = earthsPresent,
                                nodes = positionedNodes,
                                edges = edges,
                                highlightedPath = shortestPathIds.toSet()
                            )
                        }
                    }
                ) {
                    Icon(Icons.Default.Share, contentDescription = "Export Sub-Graph PNG")
                }
                IconButton(
                    onClick = {
                        scale = 0.85f
                        panOffset = Offset(40f, 30f)
                        selectedEdge = null
                    }
                ) {
                    Icon(Icons.Default.CenterFocusStrong, contentDescription = "Reset Camera")
                }
            }
        }

        // Wave 3 #4: Graph Node Search & Smooth Camera Auto-Pan
        if (showSearchBox) {
            val matchingNodes = remember(searchQuery, positionedNodes) {
                if (searchQuery.isBlank()) emptyList()
                else positionedNodes.filter {
                    it.entry.catalog.title.contains(searchQuery.trim(), ignoreCase = true) ||
                        it.entry.catalog.earthId.canonicalName.contains(searchQuery.trim(), ignoreCase = true)
                }.take(6)
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { q ->
                        searchQuery = q
                        val exact = positionedNodes.firstOrNull {
                            it.entry.catalog.title.contains(q.trim(), ignoreCase = true)
                        }
                        if (q.trim().length >= 3 && exact != null) {
                            centerCameraOnNode(exact)
                        }
                    },
                    placeholder = { Text("Jump camera to node (e.g. Loki, Deadpool, Secret Wars)...") },
                    singleLine = true,
                    trailingIcon = {
                        IconButton(onClick = {
                            searchQuery = ""
                            showSearchBox = false
                        }) {
                            Icon(Icons.Default.Close, contentDescription = "Close Node Search")
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                if (matchingNodes.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        matchingNodes.forEach { match ->
                            AssistChip(
                                onClick = { centerCameraOnNode(match) },
                                label = {
                                    Text(
                                        match.entry.catalog.title,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }

        // Wave 3 #1: Shortest Continuity Path A-to-B Finder Bar
        if (showPathfinderBar) {
            val byIdAll = remember(activeEntries) { activeEntries.associateBy { it.catalog.tmdbId } }
            val startTitle = pathStartId?.let { byIdAll[it]?.catalog?.title } ?: "Pick Start"
            val targetTitle = pathTargetId?.let { byIdAll[it]?.catalog?.title } ?: "Pick Target"

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "A→B Causal Path: $startTitle → $targetTitle",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = SacredAmber,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (selectedNodeId != null) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(onClick = { pathStartId = selectedNodeId }) {
                                    Text("Set A", style = MaterialTheme.typography.labelSmall)
                                }
                                TextButton(onClick = { pathTargetId = selectedNodeId }) {
                                    Text("Set B", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                    Text(
                        text = if (shortestPathIds.size >= 2) {
                            "Chain (${shortestPathIds.size} steps): " +
                                shortestPathIds.mapNotNull { byIdAll[it]?.catalog?.title }.joinToString(" → ")
                        } else {
                            "Tap any node on the graph and press 'Set A' or 'Set B' to trace its shortest prerequisite link."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GraphFocusCluster.entries.forEach { mode ->
                FilterChip(
                    selected = cluster == mode,
                    onClick = {
                        cluster = mode
                        panOffset = Offset(40f, 30f)
                        selectedEdge = null
                    },
                    label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        // Interactive 2D Zoom/Pan Canvas + Corner Minimap + Collapsible Legend
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF070A12))
                .onSizeChanged { canvasSize = it }
                .semantics {
                    contentDescription = "Interactive Multiverse Continuity Graph showing ${positionedNodes.size} projects across ${earthsPresent.size} Earths"
                }
                .pointerInput(positionedNodes) {
                    detectTransformGestures { centroid, pan, zoom, _ ->
                        val oldScale = scale
                        val newScale = (scale * zoom).coerceIn(0.28f, 2.5f)
                        panOffset = (panOffset - centroid) * (newScale / oldScale) + centroid + pan
                        scale = newScale
                    }
                }
                .pointerInput(positionedNodes, edges, scale, panOffset) {
                    detectTapGestures { tapPos ->
                        val worldTap = Offset(
                            x = (tapPos.x - panOffset.x) / scale,
                            y = (tapPos.y - panOffset.y) / scale
                        )
                        val hitNode = positionedNodes.minByOrNull { node ->
                            hypot(node.worldPos.x - worldTap.x, node.worldPos.y - worldTap.y)
                        }
                        if (hitNode != null && hypot(hitNode.worldPos.x - worldTap.x, hitNode.worldPos.y - worldTap.y) <= 58f) {
                            selectedNodeId = hitNode.entry.catalog.tmdbId
                            selectedEdge = null
                        } else {
                            // Wave 3 #2: Check if user tapped near an edge midpoint for causal popover
                            val hitEdge = edges.minByOrNull { edge ->
                                val s = nodeById[edge.fromTmdbId]?.worldPos
                                val d = nodeById[edge.toTmdbId]?.worldPos
                                if (s == null || d == null) Float.MAX_VALUE
                                else {
                                    val midX = (s.x + d.x) / 2f
                                    val midY = ((s.y + d.y) / 2f) + (if (edge.fromEarth == edge.toEarth) -26f else 0f)
                                    hypot(midX - worldTap.x, midY - worldTap.y)
                                }
                            }
                            if (hitEdge != null) {
                                val s = nodeById[hitEdge.fromTmdbId]?.worldPos
                                val d = nodeById[hitEdge.toTmdbId]?.worldPos
                                if (s != null && d != null) {
                                    val midX = (s.x + d.x) / 2f
                                    val midY = ((s.y + d.y) / 2f) + (if (hitEdge.fromEarth == hitEdge.toEarth) -26f else 0f)
                                    if (hypot(midX - worldTap.x, midY - worldTap.y) <= 70f) {
                                        selectedEdge = hitEdge
                                    }
                                }
                            }
                        }
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                fun toScreen(world: Offset): Offset = Offset(
                    x = world.x * scale + panOffset.x,
                    y = world.y * scale + panOffset.y
                )

                // 1. Draw Earth horizontal swimlanes
                earthsPresent.forEachIndexed { rowIdx, earth ->
                    val worldY = 95f + (rowIdx * 135f)
                    val screenY = worldY * scale + panOffset.y
                    if (screenY in -80f..(size.height + 80f)) {
                        drawLine(
                            color = earth.badgeColor().copy(alpha = 0.16f),
                            start = Offset(0f, screenY),
                            end = Offset(size.width, screenY),
                            strokeWidth = 2f
                        )
                        val labelLayout = textMeasurer.measure(
                            text = earth.canonicalName,
                            style = TextStyle(
                                color = earth.badgeColor(),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        drawText(
                            textLayoutResult = labelLayout,
                            topLeft = Offset(10f, (screenY - 26f).coerceAtLeast(4f))
                        )
                    }
                }

                // 2. Draw Bezier Continuity, Highlighted A->B Path & Cross-Earth Incursion Arcs
                for (edge in edges) {
                    val src = nodeById[edge.fromTmdbId] ?: continue
                    val dst = nodeById[edge.toTmdbId] ?: continue
                    val p0 = toScreen(src.worldPos)
                    val p1 = toScreen(dst.worldPos)

                    if (maxOf(p0.x, p1.x) < -100f || minOf(p0.x, p1.x) > size.width + 100f) continue

                    val isPathEdge = (edge.fromTmdbId to edge.toTmdbId) in shortestPathPairs
                    val isPickedEdge = selectedEdge?.fromTmdbId == edge.fromTmdbId &&
                        selectedEdge?.toTmdbId == edge.toTmdbId
                    val isRelatedToSelected = selectedNodeId != null &&
                        (edge.fromTmdbId == selectedNodeId || edge.toTmdbId == selectedNodeId)

                    val arcColor = when {
                        isPickedEdge || isPathEdge -> SacredAmber
                        isRelatedToSelected && edge.isCrossEarthIncursion -> SacredAmber
                        isRelatedToSelected -> YggdrasilEmerald
                        edge.isCrossEarthIncursion -> SacredAmber.copy(alpha = 0.55f)
                        else -> Color(0xFF38BDF8).copy(alpha = 0.24f)
                    }

                    val strokeW = when {
                        isPickedEdge || isPathEdge -> 5.2f
                        isRelatedToSelected -> 3.8f
                        edge.isCrossEarthIncursion -> 2.4f
                        else -> 1.4f
                    }

                    val path = Path().apply {
                        moveTo(p0.x, p0.y)
                        val midX = (p0.x + p1.x) / 2f
                        val curveLift = if (edge.fromEarth == edge.toEarth) -34f * scale else 0f
                        cubicTo(
                            midX, p0.y + curveLift,
                            midX, p1.y + curveLift,
                            p1.x, p1.y
                        )
                    }
                    drawPath(
                        path = path,
                        color = arcColor,
                        style = Stroke(width = strokeW)
                    )
                }

                // 3. Draw Timeline Nodes (with Wave 3 #3 Pulsing Unlocked-Ready-Next Ring)
                val pathIdSet = shortestPathIds.toSet()
                for (node in positionedNodes) {
                    val center = toScreen(node.worldPos)
                    if (center.x !in -120f..(size.width + 120f) ||
                        center.y !in -120f..(size.height + 120f)
                    ) continue

                    val earthColor = node.entry.catalog.earthId.badgeColor()
                    val isSelected = node.entry.catalog.tmdbId == selectedNodeId
                    val isOnShortestPath = node.entry.catalog.tmdbId in pathIdSet
                    val radius = (if (isSelected || isOnShortestPath) 21f else 16f) * scale.coerceIn(0.6f, 1.35f)

                    if (node.isUnlockedReady) {
                        drawCircle(
                            color = YggdrasilEmerald.copy(alpha = 0.26f),
                            radius = radius * pulseMultiplier,
                            center = center
                        )
                    }

                    if (isSelected || isOnShortestPath) {
                        drawCircle(
                            color = SacredAmber.copy(alpha = 0.32f),
                            radius = radius * 1.6f,
                            center = center
                        )
                    }

                    drawCircle(
                        color = when {
                            node.entry.isWatched -> earthColor
                            node.isUnlockedReady -> Color(0xFF0F2D2A)
                            else -> Color(0xFF161D2E)
                        },
                        radius = radius,
                        center = center
                    )
                    drawCircle(
                        color = when {
                            isSelected || isOnShortestPath -> SacredAmber
                            node.isUnlockedReady -> YggdrasilEmerald
                            else -> earthColor
                        },
                        radius = radius,
                        center = center,
                        style = Stroke(width = if (isSelected || isOnShortestPath || node.isUnlockedReady) 3.5f else 2.2f)
                    )

                    if (scale >= 0.52f) {
                        val shortTitle = node.entry.catalog.title.let {
                            if (it.length > 20) it.take(19) + "…" else it
                        }
                        val titleLayout = textMeasurer.measure(
                            text = shortTitle,
                            style = TextStyle(
                                color = if (isSelected || isOnShortestPath) Color.White else Color(0xFFCBD5E1),
                                fontSize = (10f * scale.coerceIn(0.75f, 1.15f)).sp,
                                fontWeight = if (isSelected || node.isUnlockedReady) FontWeight.Bold else FontWeight.Normal
                            )
                        )
                        drawText(
                            textLayoutResult = titleLayout,
                            topLeft = Offset(
                                x = center.x - (titleLayout.size.width / 2f),
                                y = center.y + radius + 4f
                            )
                        )
                    }
                }
            }

            // Wave 3 #2: Tapped Causal Edge Popover Badge
            selectedEdge?.let { edge ->
                val fromTitle = nodeById[edge.fromTmdbId]?.entry?.catalog?.title ?: edge.fromTmdbId
                val toTitle = nodeById[edge.toTmdbId]?.entry?.catalog?.title ?: edge.toTmdbId
                Surface(
                    color = Color(0xEE141B2D),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column {
                            Text(
                                text = "${edge.edgeType.badgeLabel}: $fromTitle → $toTitle",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = SacredAmber
                            )
                            Text(
                                text = edge.reasonLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFE2E8F0)
                            )
                        }
                        IconButton(
                            onClick = { selectedEdge = null },
                            modifier = Modifier.size(22.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close Edge Info", tint = Color.White, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }

            // Wave 3 #6: Collapsible Top-Right Earth Color Legend
            Surface(
                color = Color(0xCC111726),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .clickable { showLegend = !showLegend }
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Info,
                            contentDescription = null,
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (showLegend) "Hide Legend" else "Legend",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFE2E8F0),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (showLegend) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(YggdrasilEmerald)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Ready Next (Prereqs Met)", fontSize = 10.sp, color = YggdrasilEmerald)
                        }
                        earthsPresent.forEach { earth ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(earth.badgeColor())
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(earth.canonicalName, fontSize = 10.sp, color = Color(0xFFCBD5E1))
                            }
                        }
                    }
                }
            }

            // Wave 3 #6: Corner Viewport Minimap
            if (positionedNodes.size > 3) {
                Canvas(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                        .width(126.dp)
                        .height(68.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xCC0D1322))
                ) {
                    val maxWorldX = (positionedNodes.maxOfOrNull { it.worldPos.x } ?: 1000f) + 180f
                    val maxWorldY = (positionedNodes.maxOfOrNull { it.worldPos.y } ?: 600f) + 120f

                    for (node in positionedNodes) {
                        val mx = (node.worldPos.x / maxWorldX) * size.width
                        val my = (node.worldPos.y / maxWorldY) * size.height
                        drawCircle(
                            color = if (node.entry.isWatched) {
                                node.entry.catalog.earthId.badgeColor()
                            } else {
                                Color(0xFF475569)
                            },
                            radius = 2.2f,
                            center = Offset(mx, my)
                        )
                    }

                    val viewLeftWorld = (-panOffset.x / scale).coerceAtLeast(0f)
                    val viewTopWorld = (-panOffset.y / scale).coerceAtLeast(0f)
                    val viewWWorld = (canvasSize.width / scale).coerceAtLeast(100f)
                    val viewHWorld = (canvasSize.height / scale).coerceAtLeast(100f)

                    val rx = ((viewLeftWorld / maxWorldX) * size.width).coerceIn(0f, size.width - 6f)
                    val ry = ((viewTopWorld / maxWorldY) * size.height).coerceIn(0f, size.height - 6f)
                    val rw = ((viewWWorld / maxWorldX) * size.width).coerceIn(8f, size.width - rx)
                    val rh = ((viewHWorld / maxWorldY) * size.height).coerceIn(8f, size.height - ry)

                    drawRect(
                        color = SacredAmber.copy(alpha = 0.85f),
                        topLeft = Offset(rx, ry),
                        size = Size(rw, rh),
                        style = Stroke(width = 1.5f)
                    )
                }
            }
        }

        // Bottom Selected Node Continuity Inspector Card
        selectedEntry?.let { entry ->
            val incomingEdges = remember(entry.catalog.tmdbId, edges) {
                edges.filter { it.toTmdbId == entry.catalog.tmdbId }
            }
            val incomingPrereqs = remember(entry.catalog.tmdbId, activeEntries) {
                val map = activeEntries.associateBy { it.catalog.tmdbId }
                entry.catalog.prerequisiteTmdbIds.mapNotNull { map[it] }
            }
            val outgoingDependents = remember(entry.catalog.tmdbId, activeEntries) {
                activeEntries.filter { entry.catalog.tmdbId in it.catalog.prerequisiteTmdbIds }
            }
            val isReadyNext = ContinuityGraphAnalyzer.isUnlockedAndReadyNext(entry, watchedIdSet)

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.catalog.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${entry.catalog.earthId.canonicalName} • ${entry.catalog.sagaName} • Year ${entry.catalog.inUniverseYearStart}",
                                style = MaterialTheme.typography.labelMedium,
                                color = entry.catalog.earthId.badgeColor()
                            )
                        }
                        Surface(
                            color = when {
                                entry.isWatched -> MaterialTheme.colorScheme.primaryContainer
                                isReadyNext -> Color(0xFF064E3B)
                                else -> MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = when {
                                    entry.isWatched -> "Watched"
                                    isReadyNext -> "Ready Next ★"
                                    else -> "Unwatched"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isReadyNext) YggdrasilEmerald else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if (incomingPrereqs.isNotEmpty()) {
                        val edgeTypeSummary = incomingEdges.map { it.edgeType.badgeLabel }.distinct().joinToString(" • ")
                        Text(
                            text = "Feeds in from (${incomingPrereqs.size}" +
                                (if (edgeTypeSummary.isNotBlank()) " • $edgeTypeSummary" else "") +
                                "): " + incomingPrereqs.joinToString(", ") { it.catalog.title },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (outgoingDependents.isNotEmpty()) {
                        Text(
                            text = "Unlocks next (${outgoingDependents.size}): " +
                                outgoingDependents.joinToString(", ") { it.catalog.title },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onOpenWatchLog(entry) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Watch Log & Unlocks")
                        }
                        if (incomingPrereqs.isNotEmpty()) {
                            Button(
                                onClick = { onOpenInPrepPlanner(entry.catalog.tmdbId) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.PlaylistAddCheck, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Prep Watchlist")
                            }
                        }
                    }
                }
            }
        } ?: Spacer(modifier = Modifier.height(2.dp))
    }
}

/**
 * Wave 3 #7: Exports the currently focused Continuity Sub-Graph as a clean 1600x1000 PNG image
 * and opens Android's native Share Sheet.
 */
private suspend fun exportSubGraphPng(
    context: Context,
    clusterTitle: String,
    earths: List<EarthId>,
    nodes: List<PositionedNode>,
    edges: List<GraphEdge>,
    highlightedPath: Set<String>
) = withContext(Dispatchers.IO) {
    val width = 1600
    val height = 1000
    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bmp)
    canvas.drawColor(0xFF070A12.toInt())

    val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFBBF24.toInt()
        textSize = 36f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF94A3B8.toInt()
        textSize = 22f
    }
    canvas.drawText("MULTIVERSE CONTINUITY GRAPH • ${clusterTitle.uppercase()}", 48f, 58f, headerPaint)
    canvas.drawText(
        "${nodes.count { it.entry.isWatched }}/${nodes.size} nodes watched • ${edges.count { it.isCrossEarthIncursion }} Cross-Earth Incursions",
        48f,
        92f,
        subPaint
    )

    val maxWorldX = (nodes.maxOfOrNull { it.worldPos.x } ?: 1200f) + 160f
    val maxWorldY = (nodes.maxOfOrNull { it.worldPos.y } ?: 600f) + 140f
    fun mapX(wx: Float): Float = 140f + ((wx / maxWorldX) * (width - 220f))
    fun mapY(wy: Float): Float = 135f + ((wy / maxWorldY) * (height - 200f))

    val lanePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = 2f }
    val laneLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 18f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    earths.forEachIndexed { idx, earth ->
        val sy = mapY(95f + idx * 135f)
        val c = earth.badgeColor().toArgb()
        lanePaint.color = (c and 0x00FFFFFF) or 0x33000000
        laneLabelPaint.color = c
        canvas.drawLine(40f, sy, width - 40f, sy, lanePaint)
        canvas.drawText(earth.canonicalName, 44f, sy - 10f, laneLabelPaint)
    }

    val nodeLookup = nodes.associateBy { it.entry.catalog.tmdbId }
    val edgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    for (edge in edges) {
        val s = nodeLookup[edge.fromTmdbId] ?: continue
        val d = nodeLookup[edge.toTmdbId] ?: continue
        val inPath = edge.fromTmdbId in highlightedPath && edge.toTmdbId in highlightedPath
        edgePaint.strokeWidth = if (inPath) 4.5f else if (edge.isCrossEarthIncursion) 2.6f else 1.6f
        edgePaint.color = when {
            inPath -> 0xFFFBBF24.toInt()
            edge.isCrossEarthIncursion -> 0x99FBBF24.toInt()
            else -> 0x5538BDF8
        }
        canvas.drawLine(mapX(s.worldPos.x), mapY(s.worldPos.y), mapX(d.worldPos.x), mapY(d.worldPos.y), edgePaint)
    }

    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }
    val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFE2E8F0.toInt()
        textSize = 14f
        textAlign = Paint.Align.CENTER
    }

    val labelStride = (nodes.size / 22).coerceAtLeast(1)
    nodes.forEachIndexed { idx, node ->
        val cx = mapX(node.worldPos.x)
        val cy = mapY(node.worldPos.y)
        val earthArgb = node.entry.catalog.earthId.badgeColor().toArgb()
        fillPaint.color = if (node.entry.isWatched) earthArgb else 0xFF161D2E.toInt()
        strokePaint.color = if (node.entry.catalog.tmdbId in highlightedPath) 0xFFFBBF24.toInt() else earthArgb
        val r = if (node.entry.catalog.tmdbId in highlightedPath) 13f else 9f
        canvas.drawCircle(cx, cy, r, fillPaint)
        canvas.drawCircle(cx, cy, r, strokePaint)
        if (idx % labelStride == 0 || node.entry.catalog.tmdbId in highlightedPath) {
            val short = node.entry.catalog.title.take(18)
            canvas.drawText(short, cx, cy + r + 16f, labelPaint)
        }
    }

    val dir = File(context.cacheDir, "updates").apply { mkdirs() }
    val file = File(dir, "multiverse_continuity_graph.png")
    FileOutputStream(file).use { out ->
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
    }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, "Marvel Multiverse Continuity Graph ($clusterTitle)")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    withContext(Dispatchers.Main) {
        context.startActivity(
            Intent.createChooser(shareIntent, "Share Multiverse Continuity Graph")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
