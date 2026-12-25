package com.multiverse.continuity.ui.graph

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.PlaylistAddCheck
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.multiverse.continuity.core.model.EarthId
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import com.multiverse.continuity.domain.continuity.ContinuityGraphAnalyzer
import com.multiverse.continuity.ui.theme.SacredAmber
import com.multiverse.continuity.ui.theme.YggdrasilEmerald
import com.multiverse.continuity.ui.theme.badgeColor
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
    val worldPos: Offset
)

@Composable
fun MultiverseGraphScreen(
    activeEntries: List<TimelineEntryRelation>,
    onOpenWatchLog: (TimelineEntryRelation) -> Unit,
    onOpenInPrepPlanner: (String) -> Unit
) {
    var cluster by remember { mutableStateOf(GraphFocusCluster.CONNECTED_NEXUS) }
    var scale by remember { mutableFloatStateOf(0.85f) }
    var panOffset by remember { mutableStateOf(Offset(40f, 30f)) }
    var selectedNodeId by remember { mutableStateOf<String?>("movie:1003596") }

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

    val positionedNodes = remember(visibleEntries, earthsPresent) {
        val rowMap = earthsPresent.withIndex().associate { it.value to it.index }
        visibleEntries.mapIndexed { idx, entry ->
            val row = rowMap[entry.catalog.earthId] ?: 0
            val x = 180f + (idx * 135f)
            val y = 95f + (row * 135f)
            PositionedNode(entry = entry, worldPos = Offset(x, y))
        }
    }

    val nodeById = remember(positionedNodes) {
        positionedNodes.associateBy { it.entry.catalog.tmdbId }
    }

    val edges = remember(visibleEntries) {
        ContinuityGraphAnalyzer.extractEdges(visibleEntries)
    }

    val selectedEntry = selectedNodeId?.let { nodeById[it]?.entry }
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Hub,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Multiverse Incursion & Continuity Graph",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Pinch to zoom • Drag to pan • Tap any node • Gold arcs = Cross-Earth Incursions",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            TextButton(
                onClick = {
                    scale = 0.85f
                    panOffset = Offset(40f, 30f)
                }
            ) {
                Icon(Icons.Default.CenterFocusStrong, contentDescription = "Reset Camera")
                Spacer(modifier = Modifier.width(4.dp))
                Text("Reset")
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
                    },
                    label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        // Interactive 2D Zoom/Pan Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF070A12))
                .pointerInput(positionedNodes) {
                    detectTransformGestures { centroid, pan, zoom, _ ->
                        val oldScale = scale
                        val newScale = (scale * zoom).coerceIn(0.30f, 2.4f)
                        panOffset = (panOffset - centroid) * (newScale / oldScale) + centroid + pan
                        scale = newScale
                    }
                }
                .pointerInput(positionedNodes, scale, panOffset) {
                    detectTapGestures { tapPos ->
                        val worldTap = Offset(
                            x = (tapPos.x - panOffset.x) / scale,
                            y = (tapPos.y - panOffset.y) / scale
                        )
                        val hit = positionedNodes.minByOrNull { node ->
                            hypot(node.worldPos.x - worldTap.x, node.worldPos.y - worldTap.y)
                        }
                        if (hit != null && hypot(hit.worldPos.x - worldTap.x, hit.worldPos.y - worldTap.y) <= 64f) {
                            selectedNodeId = hit.entry.catalog.tmdbId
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

                // 2. Draw Bezier Continuity & Cross-Earth Incursion Arcs
                for (edge in edges) {
                    val src = nodeById[edge.fromTmdbId] ?: continue
                    val dst = nodeById[edge.toTmdbId] ?: continue
                    val p0 = toScreen(src.worldPos)
                    val p1 = toScreen(dst.worldPos)

                    if (maxOf(p0.x, p1.x) < -100f || minOf(p0.x, p1.x) > size.width + 100f) continue

                    val isRelatedToSelected = selectedNodeId != null &&
                        (edge.fromTmdbId == selectedNodeId || edge.toTmdbId == selectedNodeId)

                    val arcColor = when {
                        isRelatedToSelected && edge.isCrossEarthIncursion -> SacredAmber
                        isRelatedToSelected -> YggdrasilEmerald
                        edge.isCrossEarthIncursion -> SacredAmber.copy(alpha = 0.55f)
                        else -> Color(0xFF38BDF8).copy(alpha = 0.25f)
                    }

                    val strokeW = when {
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

                // 3. Draw Timeline Nodes
                for (node in positionedNodes) {
                    val center = toScreen(node.worldPos)
                    if (center.x !in -120f..(size.width + 120f) ||
                        center.y !in -120f..(size.height + 120f)
                    ) continue

                    val earthColor = node.entry.catalog.earthId.badgeColor()
                    val isSelected = node.entry.catalog.tmdbId == selectedNodeId
                    val radius = (if (isSelected) 22f else 16f) * scale.coerceIn(0.6f, 1.35f)

                    if (isSelected) {
                        drawCircle(
                            color = SacredAmber.copy(alpha = 0.30f),
                            radius = radius * 1.65f,
                            center = center
                        )
                    }

                    drawCircle(
                        color = if (node.entry.isWatched) earthColor else Color(0xFF161D2E),
                        radius = radius,
                        center = center
                    )
                    drawCircle(
                        color = if (isSelected) SacredAmber else earthColor,
                        radius = radius,
                        center = center,
                        style = Stroke(width = if (isSelected) 3.5f else 2.2f)
                    )

                    if (scale >= 0.52f) {
                        val shortTitle = node.entry.catalog.title.let {
                            if (it.length > 20) it.take(19) + "…" else it
                        }
                        val titleLayout = textMeasurer.measure(
                            text = shortTitle,
                            style = TextStyle(
                                color = if (isSelected) Color.White else Color(0xFFCBD5E1),
                                fontSize = (10f * scale.coerceIn(0.75f, 1.15f)).sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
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
        }

        // Bottom Selected Node Continuity Inspector Card
        selectedEntry?.let { entry ->
            val incomingPrereqs = remember(entry.catalog.tmdbId, activeEntries) {
                val map = activeEntries.associateBy { it.catalog.tmdbId }
                entry.catalog.prerequisiteTmdbIds.mapNotNull { map[it] }
            }
            val outgoingDependents = remember(entry.catalog.tmdbId, activeEntries) {
                activeEntries.filter { entry.catalog.tmdbId in it.catalog.prerequisiteTmdbIds }
            }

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
                            color = if (entry.isWatched) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = if (entry.isWatched) "Watched" else "Unwatched",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if (incomingPrereqs.isNotEmpty()) {
                        Text(
                            text = "Feeds in from (${incomingPrereqs.size}): " +
                                incomingPrereqs.joinToString(", ") { it.catalog.title },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (outgoingDependents.isNotEmpty()) {
                        Text(
                            text = "Leads into (${outgoingDependents.size}): " +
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
                            Text("Watch Log & Stingers")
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
