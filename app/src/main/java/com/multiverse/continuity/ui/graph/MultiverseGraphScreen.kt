package com.multiverse.continuity.ui.graph

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PlaylistAddCheck
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.graphics.PathEffect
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
import com.multiverse.continuity.data.local.entity.CustomWatchlistEntity
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import com.multiverse.continuity.domain.continuity.CausalEdgeType
import com.multiverse.continuity.domain.continuity.ContinuityGraphAnalyzer
import com.multiverse.continuity.domain.continuity.GraphEdge
import com.multiverse.continuity.domain.continuity.NexusSkipRiskSeverity
import com.multiverse.continuity.ui.theme.SacredAmber
import com.multiverse.continuity.ui.theme.YggdrasilEmerald
import com.multiverse.continuity.ui.theme.badgeColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private enum class GraphFocusCluster(val label: String) {
    CONNECTED_NEXUS("Nexus & Crossovers"),
    DOOMSDAY_SECRET_WARS("Doomsday & Secret Wars"),
    SPIDER_VERSE_INCURSION("Spider-Man Incursions"),
    FOX_VOID_CONVERGENCE("Fox X-Men & TVA Void"),
    ALL_ENTRIES("Full Multiverse")
}

private enum class EndpointPickerRole {
    START_A,
    TARGET_B
}

private data class PositionedNode(
    val entry: TimelineEntryRelation,
    val worldPos: Offset,
    val isUnlockedReady: Boolean,
    val unmetPrereqCount: Int
)

private data class PresetContinuityRoute(
    val label: String,
    val startId: String,
    val targetId: String
)

private val FAMOUS_CONTINUITY_ROUTES = listOf(
    PresetContinuityRoute("Iron Man → Doomsday", "movie:1726", "movie:1003596"),
    PresetContinuityRoute("Loki S1 → Secret Wars", "tv:84958:s1", "movie:1003598"),
    PresetContinuityRoute("Daredevil S1 → Born Again", "tv:61889:s1", "tv:202555:s1"),
    PresetContinuityRoute("Spider-Man '02 → No Way Home", "movie:557", "movie:634649"),
    PresetContinuityRoute("X-Men '00 → Deadpool & Wolverine", "movie:36657", "movie:533535"),
    PresetContinuityRoute("DP&W ↔ Fantastic Four Bridge", "movie:533535", "movie:617126")
)

private val RelicViolet = Color(0xFFC084FC)
private val StingerCyan = Color(0xFF38BDF8)

private fun CausalEdgeType.arcTint(): Color = when (this) {
    CausalEdgeType.CROSS_EARTH_INCURSION -> SacredAmber
    CausalEdgeType.RELIC_OR_STONE -> RelicViolet
    CausalEdgeType.POST_CREDITS_HOOK -> StingerCyan
    CausalEdgeType.CHARACTER_CARRYOVER -> YggdrasilEmerald
}

private fun evaluateCubicBezier(p0: Offset, c1: Offset, c2: Offset, p1: Offset, t: Float): Offset {
    val u = 1f - t
    val tt = t * t
    val uu = u * u
    val uuu = uu * u
    val ttt = tt * t
    return Offset(
        x = uuu * p0.x + 3f * uu * t * c1.x + 3f * u * tt * c2.x + ttt * p1.x,
        y = uuu * p0.y + 3f * uu * t * c1.y + 3f * u * tt * c2.y + ttt * p1.y
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MultiverseGraphScreen(
    activeEntries: List<TimelineEntryRelation>,
    onOpenWatchLog: (TimelineEntryRelation) -> Unit,
    onOpenInPrepPlanner: (String) -> Unit,
    onSaveCustomWatchlist: ((CustomWatchlistEntity) -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var cluster by remember { mutableStateOf(GraphFocusCluster.CONNECTED_NEXUS) }
    var edgeTypeFilter by remember { mutableStateOf<CausalEdgeType?>(null) }
    var scale by remember { mutableFloatStateOf(0.85f) }
    var panOffset by remember { mutableStateOf(Offset(40f, 30f)) }
    var canvasSize by remember { mutableStateOf(IntSize(900, 700)) }
    var selectedNodeId by remember { mutableStateOf<String?>("movie:1003596") }
    var selectedEdge by remember { mutableStateOf<GraphEdge?>(null) }
    var cameraJob by remember { mutableStateOf<Job?>(null) }

    var showSearchBox by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showReadyNextStrip by remember { mutableStateOf(false) }
    var showPathfinderBar by remember { mutableStateOf(false) }
    var showSkipSimulator by remember { mutableStateOf(false) }
    var simulatedSkippedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var pathStartId by remember { mutableStateOf<String?>("movie:1726") } // Iron Man
    var pathTargetId by remember { mutableStateOf<String?>("movie:1003596") } // Avengers: Doomsday
    var endpointPickerRole by remember { mutableStateOf<EndpointPickerRole?>(null) }
    var pathSavedBanner by remember { mutableStateOf<String?>(null) }
    var showLegend by remember { mutableStateOf(false) }

    val pulseTransition = rememberInfiniteTransition(label = "ready_node_pulse")
    val pulseMultiplier by pulseTransition.animateFloat(
        initialValue = 1.25f,
        targetValue = 1.88f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1150),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ready_ring_scale"
    )

    val byIdAll = remember(activeEntries) { activeEntries.associateBy { it.catalog.tmdbId } }
    val watchedIdSet = remember(activeEntries) {
        activeEntries.filter { it.isWatched }.map { it.catalog.tmdbId }.toSet()
    }
    val readyNextAll = remember(activeEntries) {
        ContinuityGraphAnalyzer.computeUnlockedReadyNextEntries(activeEntries)
    }

    val skipSimulationReport = remember(showSkipSimulator, simulatedSkippedIds, activeEntries) {
        if (!showSkipSimulator || simulatedSkippedIds.isEmpty()) {
            null
        } else {
            ContinuityGraphAnalyzer.simulateSkipNexusImpact(
                skippedTmdbIds = simulatedSkippedIds,
                entries = activeEntries
            )
        }
    }

    // Wave 3 #1: Shortest Directed Causal Chain + Multiverse Convergence Nexus Bridge
    val pathResult = remember(showPathfinderBar, pathStartId, pathTargetId, activeEntries) {
        if (!showPathfinderBar || pathStartId == null || pathTargetId == null) {
            null
        } else {
            ContinuityGraphAnalyzer.traceContinuityPath(
                startTmdbId = pathStartId!!,
                targetTmdbId = pathTargetId!!,
                entries = activeEntries,
                allowConvergenceBridge = true
            )
        }
    }
    val shortestPathIds = pathResult?.nodeIds.orEmpty()
    val shortestPathUndirectedPairs = remember(shortestPathIds) {
        buildSet {
            shortestPathIds.zipWithNext().forEach { (a, b) ->
                add(a to b)
                add(b to a)
            }
        }
    }

    val visibleEntries = remember(activeEntries, cluster, shortestPathIds) {
        val sorted = activeEntries.sortedBy { it.effectiveNarrativeSortKey }
        val allEdges = ContinuityGraphAnalyzer.extractEdges(sorted)
        val connectedIds = (allEdges.map { it.fromTmdbId } + allEdges.map { it.toTmdbId }).toSet()
        val pathSet = shortestPathIds.toSet()

        val base = when (cluster) {
            GraphFocusCluster.CONNECTED_NEXUS ->
                sorted.filter { it.catalog.tmdbId in connectedIds || it.catalog.tmdbId in pathSet }
            GraphFocusCluster.DOOMSDAY_SECRET_WARS -> {
                val planIds = ContinuityGraphAnalyzer.computePrepPlan(
                    targetTmdbId = "movie:1003598",
                    allActiveEntries = sorted,
                    includeTransitiveChain = true,
                    unwatchedOnly = false,
                    dailyHoursBudget = 3f
                )?.orderedPrerequisites?.map { it.catalog.tmdbId }.orEmpty().toSet() +
                    setOf("movie:1003596", "movie:1003598") + pathSet
                sorted.filter { it.catalog.tmdbId in planIds }
            }
            GraphFocusCluster.SPIDER_VERSE_INCURSION ->
                sorted.filter {
                    it.catalog.tmdbId in pathSet ||
                        it.catalog.earthId in setOf(EarthId.EARTH_96283, EarthId.EARTH_120703, EarthId.SPIDER_VERSE) ||
                        it.catalog.sagaName == "Spider-Man & Sony Multiverse" ||
                        it.catalog.title.contains("Spider-Man", ignoreCase = true) ||
                        it.catalog.tmdbId == "movie:453395"
                }
            GraphFocusCluster.FOX_VOID_CONVERGENCE ->
                sorted.filter {
                    it.catalog.tmdbId in pathSet ||
                        it.catalog.earthId in setOf(EarthId.EARTH_10005, EarthId.TVA_VOID) ||
                        it.catalog.tmdbId in setOf(
                            "movie:36647", "movie:36586", "movie:36648",
                            "movie:9480", "movie:9947", "movie:9738", "movie:1979",
                            "movie:1003596", "movie:1003598"
                        )
                }
            GraphFocusCluster.ALL_ENTRIES -> sorted
        }
        base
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
                isUnlockedReady = ContinuityGraphAnalyzer.isUnlockedAndReadyNext(entry, watchedIdSet),
                unmetPrereqCount = ContinuityGraphAnalyzer.unmetPrerequisiteCount(entry, watchedIdSet)
            )
        }
    }

    val nodeById = remember(positionedNodes) {
        positionedNodes.associateBy { it.entry.catalog.tmdbId }
    }

    val allClusterEdges = remember(visibleEntries) {
        ContinuityGraphAnalyzer.extractEdges(visibleEntries)
    }
    val edges = remember(allClusterEdges, edgeTypeFilter, shortestPathUndirectedPairs) {
        if (edgeTypeFilter == null) {
            allClusterEdges
        } else {
            allClusterEdges.filter {
                it.edgeType == edgeTypeFilter || (it.fromTmdbId to it.toTmdbId) in shortestPathUndirectedPairs
            }
        }
    }

    // Wave 3 #4: Smooth animated camera auto-pan & zoom
    fun smoothAnimateCamera(targetWorld: Offset, desiredScale: Float = scale.coerceIn(0.82f, 1.22f)) {
        cameraJob?.cancel()
        val startScale = scale
        val startPan = panOffset
        val endScale = desiredScale.coerceIn(0.32f, 2.2f)
        val endPan = Offset(
            x = (canvasSize.width / 2f) - (targetWorld.x * endScale),
            y = (canvasSize.height / 2f) - (targetWorld.y * endScale)
        )
        cameraJob = scope.launch {
            val anim = Animatable(0f)
            anim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
            ) {
                val p = value
                scale = startScale + (endScale - startScale) * p
                panOffset = Offset(
                    x = startPan.x + (endPan.x - startPan.x) * p,
                    y = startPan.y + (endPan.y - startPan.y) * p
                )
            }
        }
    }

    fun focusAndPanToEntryId(tmdbId: String) {
        selectedNodeId = tmdbId
        selectedEdge = null
        val existingNode = nodeById[tmdbId]
        if (existingNode != null) {
            smoothAnimateCamera(existingNode.worldPos)
        } else if (tmdbId in byIdAll) {
            cluster = GraphFocusCluster.ALL_ENTRIES
            scope.launch {
                delay(40)
                val allSorted = activeEntries.sortedBy { it.effectiveNarrativeSortKey }
                val earthsAll = EarthId.entries.filter { e -> allSorted.any { it.catalog.earthId == e } }
                val idx = allSorted.indexOfFirst { it.catalog.tmdbId == tmdbId }
                val entry = byIdAll[tmdbId]
                if (idx >= 0 && entry != null) {
                    val row = earthsAll.indexOf(entry.catalog.earthId).coerceAtLeast(0)
                    smoothAnimateCamera(Offset(180f + idx * 135f, 95f + row * 135f), 0.92f)
                }
            }
        }
    }

    fun fitNodesInCamera(ids: List<String>) {
        val pts = ids.mapNotNull { nodeById[it]?.worldPos }
        if (pts.isEmpty()) return
        if (pts.size == 1) {
            smoothAnimateCamera(pts.first(), 1.0f)
            return
        }
        val minX = pts.minOf { it.x } - 130f
        val maxX = pts.maxOf { it.x } + 130f
        val minY = pts.minOf { it.y } - 110f
        val maxY = pts.maxOf { it.y } + 130f
        val spanX = (maxX - minX).coerceAtLeast(240f)
        val spanY = (maxY - minY).coerceAtLeast(200f)
        val fitScale = minOf(
            canvasSize.width.toFloat() / spanX,
            canvasSize.height.toFloat() / spanY
        ).coerceIn(0.32f, 1.15f)
        val centerWorld = Offset((minX + maxX) / 2f, (minY + maxY) / 2f)
        smoothAnimateCamera(centerWorld, fitScale)
    }

    val selectedEntry = selectedNodeId?.let { nodeById[it]?.entry ?: byIdAll[it] }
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
                        text = "${readyNextAll.size} Ready Next • ${edges.size} Causal Links • Tap arcs or minimap",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { showSearchBox = !showSearchBox }) {
                    Icon(
                        Icons.Default.Search,
                        contentDescription = "Search & Pan to Any Node",
                        tint = if (showSearchBox) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(onClick = { showReadyNextStrip = !showReadyNextStrip }) {
                    Icon(
                        Icons.Default.AutoAwesome,
                        contentDescription = "Jump to Ready Next Unlocked Nodes",
                        tint = if (showReadyNextStrip) YggdrasilEmerald else MaterialTheme.colorScheme.onSurface
                    )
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
                        showSkipSimulator = !showSkipSimulator
                        if (showSkipSimulator && simulatedSkippedIds.isEmpty() && selectedNodeId != null) {
                            val candidate = byIdAll[selectedNodeId]
                            if (candidate != null && candidate.catalog.tmdbId !in setOf("movie:1003596", "movie:1003598")) {
                                simulatedSkippedIds = setOf(candidate.catalog.tmdbId)
                            }
                        }
                    }
                ) {
                    Icon(
                        Icons.Default.ContentCut,
                        contentDescription = "Toggle What If I Skip This? Nexus Simulator",
                        tint = if (showSkipSimulator) Color(0xFFF43F5E) else MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(
                    onClick = {
                        scope.launch {
                            val pathBanner = if (showPathfinderBar && shortestPathIds.size >= 2) {
                                shortestPathIds.mapNotNull { byIdAll[it]?.catalog?.title }.joinToString(" → ")
                            } else {
                                null
                            }
                            exportSubGraphPng(
                                context = context,
                                clusterTitle = cluster.label,
                                earths = earthsPresent,
                                nodes = positionedNodes,
                                edges = edges,
                                highlightedPath = shortestPathIds,
                                pathSubtitle = pathBanner
                            )
                        }
                    }
                ) {
                    Icon(Icons.Default.Share, contentDescription = "Export High-Res Sub-Graph PNG")
                }
                IconButton(
                    onClick = {
                        cameraJob?.cancel()
                        scale = 0.85f
                        panOffset = Offset(40f, 30f)
                        selectedEdge = null
                    }
                ) {
                    Icon(Icons.Default.CenterFocusStrong, contentDescription = "Reset Camera")
                }
            }
        }

        // Wave 3 #3: Pulsing "Ready Next" Quick-Jump Carousel
        if (showReadyNextStrip) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (readyNextAll.isEmpty()) {
                            "Unlocked & Ready Next: Watch a prerequisite starter film/series to unlock downstream nodes!"
                        } else {
                            "★ Unlocked & Ready Next (${readyNextAll.size} projects with 100% prerequisites met — tap to auto-pan):"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = YggdrasilEmerald,
                        fontWeight = FontWeight.Bold
                    )
                    if (readyNextAll.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            readyNextAll.forEach { readyItem ->
                                AssistChip(
                                    onClick = { focusAndPanToEntryId(readyItem.catalog.tmdbId) },
                                    label = {
                                        Text(
                                            text = "★ ${readyItem.catalog.title}",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Wave 3 #4: Cross-Cluster Graph Node Search & Smooth Animated Camera Auto-Pan
        if (showSearchBox) {
            val matchingEntries = remember(searchQuery, activeEntries) {
                if (searchQuery.isBlank()) emptyList()
                else {
                    val q = searchQuery.trim()
                    activeEntries.filter {
                        it.catalog.title.contains(q, ignoreCase = true) ||
                            it.catalog.earthId.canonicalName.contains(q, ignoreCase = true) ||
                            it.catalog.sagaName.contains(q, ignoreCase = true)
                    }.take(8)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { q ->
                        searchQuery = q
                        val firstVisibleMatch = positionedNodes.firstOrNull {
                            it.entry.catalog.title.contains(q.trim(), ignoreCase = true)
                        }
                        if (q.trim().length >= 3 && firstVisibleMatch != null) {
                            selectedNodeId = firstVisibleMatch.entry.catalog.tmdbId
                            smoothAnimateCamera(firstVisibleMatch.worldPos)
                        }
                    },
                    placeholder = { Text("Search any title across all Earths to smoothly pan camera...") },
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
                if (matchingEntries.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        matchingEntries.forEach { match ->
                            AssistChip(
                                onClick = { focusAndPanToEntryId(match.catalog.tmdbId) },
                                label = {
                                    Text(
                                        text = "${match.catalog.title} (${match.catalog.earthId.canonicalName})",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }

        // Wave 3 #1: Shortest Continuity Path & Convergence Nexus Finder Bar
        if (showPathfinderBar) {
            val startTitle = pathStartId?.let { byIdAll[it]?.catalog?.title } ?: "Select Start (A)"
            val targetTitle = pathTargetId?.let { byIdAll[it]?.catalog?.title } ?: "Select Target (B)"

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
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AssistChip(
                            onClick = { endpointPickerRole = EndpointPickerRole.START_A },
                            label = {
                                Text(
                                    text = "A: $startTitle",
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                val tmp = pathStartId
                                pathStartId = pathTargetId
                                pathTargetId = tmp
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Default.SwapHoriz, contentDescription = "Swap Start and Target")
                        }
                        AssistChip(
                            onClick = { endpointPickerRole = EndpointPickerRole.TARGET_B },
                            label = {
                                Text(
                                    text = "B: $targetTitle",
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Famous 1-Tap Multiverse Preset Routes
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FAMOUS_CONTINUITY_ROUTES.forEach { preset ->
                            FilterChip(
                                selected = pathStartId == preset.startId && pathTargetId == preset.targetId,
                                onClick = {
                                    pathStartId = preset.startId
                                    pathTargetId = preset.targetId
                                    pathSavedBanner = null
                                },
                                label = { Text(preset.label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    if (pathResult != null && shortestPathIds.size >= 2) {
                        val nexusTitle = pathResult.convergenceNexusId?.let { byIdAll[it]?.catalog?.title }
                        val remH = pathResult.remainingRuntimeMinutes / 60
                        val remM = pathResult.remainingRuntimeMinutes % 60
                        Text(
                            text = buildString {
                                if (pathResult.isDirectedCausalChain) {
                                    append("Directed Causal Chain (${shortestPathIds.size} steps)")
                                } else {
                                    append("Multiverse Convergence Bridge (${shortestPathIds.size} steps")
                                    if (nexusTitle != null) append(" • Converges at $nexusTitle")
                                    append(")")
                                }
                                append(" • ${pathResult.unwatchedCount} unwatched (${remH}h ${remM}m left)")
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = SacredAmber,
                            fontWeight = FontWeight.Bold
                        )

                        // Step-by-step interactive hop chips
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            shortestPathIds.forEachIndexed { idx, hopId ->
                                val hopEntry = byIdAll[hopId]
                                AssistChip(
                                    onClick = { focusAndPanToEntryId(hopId) },
                                    label = {
                                        Text(
                                            text = "${idx + 1}. ${if (hopEntry?.isWatched == true) "✓ " else ""}${hopEntry?.catalog?.title ?: hopId}",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (selectedNodeId != null) {
                                    TextButton(onClick = { pathStartId = selectedNodeId }) {
                                        Text("Use Selected as A", style = MaterialTheme.typography.labelSmall)
                                    }
                                    TextButton(onClick = { pathTargetId = selectedNodeId }) {
                                        Text("Use Selected as B", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                TextButton(onClick = { fitNodesInCamera(shortestPathIds) }) {
                                    Text("Fit Path", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            if (onSaveCustomWatchlist != null) {
                                TextButton(
                                    onClick = {
                                        val orderedForWatch = shortestPathIds
                                            .mapNotNull { byIdAll[it] }
                                            .sortedBy { it.effectiveNarrativeSortKey }
                                            .map { it.catalog.tmdbId }
                                            .distinct()
                                        val wl = CustomWatchlistEntity(
                                            listId = "graph_path_${UUID.randomUUID()}",
                                            name = "Path: $startTitle → $targetTitle",
                                            description = "Generated from Continuity Graph 2.0 (${orderedForWatch.size} blocks)",
                                            tmdbIds = orderedForWatch,
                                            createdAtEpochMs = System.currentTimeMillis()
                                        )
                                        onSaveCustomWatchlist(wl)
                                        pathSavedBanner = "Saved \"${wl.name}\" to Plan → Playlists!"
                                    }
                                ) {
                                    Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Save Watchlist", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                        pathSavedBanner?.let { msg ->
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.labelSmall,
                                color = YggdrasilEmerald,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    } else {
                        Text(
                            text = "Pick any Start (A) & Target (B) above (or tap a preset route) to trace their causal chain or shared Multiverse convergence nexus.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Major Wave 15 (v8.0.0) #3: Interactive "Nexus Branch / What If I Skip This?" Incursion Simulator
        if (showSkipSimulator) {
            val presetSkipCandidates = listOf(
                "tv:84958:s2" to "Loki S2",
                "movie:533535" to "Deadpool & Wolverine",
                "movie:986056" to "Thunderbolts*",
                "movie:617126" to "Fantastic Four: First Steps",
                "tv:138501:s1" to "Agatha All Along",
                "tv:92749:s1" to "Moon Knight"
            )
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFFF43F5E).copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "✂ Nexus \"What If I Skip This?\" Incursion Simulator",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFB7185)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (simulatedSkippedIds.isNotEmpty()) {
                                TextButton(onClick = { simulatedSkippedIds = emptySet() }) {
                                    Text("Reset", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            IconButton(
                                onClick = { showSkipSimulator = false },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Close Skip Simulator", modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presetSkipCandidates.forEach { (tid, label) ->
                            if (tid in byIdAll) {
                                val active = tid in simulatedSkippedIds
                                FilterChip(
                                    selected = active,
                                    onClick = {
                                        simulatedSkippedIds = if (active) {
                                            simulatedSkippedIds - tid
                                        } else {
                                            simulatedSkippedIds + tid
                                        }
                                        focusAndPanToEntryId(tid)
                                    },
                                    label = { Text("Skip $label?", style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }

                    val report = skipSimulationReport
                    if (report == null) {
                        Text(
                            text = "Tap a preset above or select any graph node below and tap \"✂ Simulate Skip\" to preview exact broken downstream setups before Avengers: Doomsday & Secret Wars.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        val savedH = report.runtimeSavedMinutes / 60
                        val savedM = report.runtimeSavedMinutes % 60
                        val sevColor = when (report.severity) {
                            NexusSkipRiskSeverity.SAFE_SIDE_QUEST -> YggdrasilEmerald
                            NexusSkipRiskSeverity.MODERATE_LORE_GAP -> StingerCyan
                            NexusSkipRiskSeverity.MAJOR_SAGA_BLIND_SPOT -> SacredAmber
                            NexusSkipRiskSeverity.CRITICAL_INCURSION_ANCHOR -> Color(0xFFFB7185)
                        }
                        Text(
                            text = "${report.severity.badgeLabel} • Saves ${savedH}h ${savedM}m • ${report.directBrokenSetups.size} direct broken setup${if (report.directBrokenSetups.size == 1) "" else "s"} (${report.transitiveImpactedIds.size} downstream nodes)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = sevColor
                        )
                        Text(
                            text = buildString {
                                append(report.severity.summaryHeadline)
                                if (report.doomsdayImpacted) append(" • ⚠ Impacts Avengers: Doomsday")
                                if (report.secretWarsImpacted) append(" • ⚠ Impacts Avengers: Secret Wars")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val tentpoleNotes = (report.doomsdayMissingReasons + report.secretWarsMissingReasons).distinct().take(2)
                        tentpoleNotes.forEach { reason ->
                            Text(
                                text = "• $reason",
                                style = MaterialTheme.typography.labelSmall,
                                color = SacredAmber
                            )
                        }
                        if (report.directBrokenSetups.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                report.directBrokenSetups.take(8).forEach { broken ->
                                    AssistChip(
                                        onClick = { focusAndPanToEntryId(broken.downstreamEntry.catalog.tmdbId) },
                                        label = {
                                            Text(
                                                text = "⚠ ${broken.downstreamEntry.catalog.title} (${broken.edgeType.shortTag})",
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Clean Focus Cluster Row (+ optional expandable Arc Type filter)
        var showArcTypeFilters by remember { mutableStateOf(false) }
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
                        cameraJob?.cancel()
                        cluster = mode
                        panOffset = Offset(40f, 30f)
                        selectedEdge = null
                    },
                    label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) }
                )
            }
            FilterChip(
                selected = showArcTypeFilters || edgeTypeFilter != null,
                onClick = {
                    if (edgeTypeFilter != null && !showArcTypeFilters) {
                        edgeTypeFilter = null
                    } else {
                        showArcTypeFilters = !showArcTypeFilters
                    }
                },
                label = {
                    Text(
                        text = edgeTypeFilter?.let { "Arc: ${it.shortTag}" } ?: "Filter Arcs",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            )
        }

        if (showArcTypeFilters) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = edgeTypeFilter == null,
                    onClick = { edgeTypeFilter = null },
                    label = { Text("All Arcs", style = MaterialTheme.typography.labelSmall) }
                )
                CausalEdgeType.entries.forEach { cType ->
                    FilterChip(
                        selected = edgeTypeFilter == cType,
                        onClick = {
                            edgeTypeFilter = if (edgeTypeFilter == cType) null else cType
                        },
                        label = { Text(cType.shortTag, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }

        // Interactive 2D Zoom/Pan Canvas + Tap-to-Pan Corner Minimap + Collapsible Legend
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF070A12))
                .onSizeChanged { canvasSize = it }
                .semantics {
                    val selectedTitle = selectedNodeId?.let { id -> nodeById[id]?.entry?.catalog?.title }
                    val selectedSuffix = selectedTitle?.let { ", selected node $it" }.orEmpty()
                    val pathSuffix = if (shortestPathIds.size >= 2) ", active path ${shortestPathIds.size} chapters" else ""
                    contentDescription = "Interactive Multiverse Continuity Graph showing ${positionedNodes.size} projects across ${earthsPresent.size} Earths and ${readyNextAll.size} Ready Next unlocked nodes$selectedSuffix$pathSuffix"
                }
                .pointerInput(positionedNodes) {
                    detectTransformGestures { centroid, pan, zoom, _ ->
                        cameraJob?.cancel()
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
                        if (hitNode != null && hypot(hitNode.worldPos.x - worldTap.x, hitNode.worldPos.y - worldTap.y) <= 52f) {
                            selectedNodeId = hitNode.entry.catalog.tmdbId
                            selectedEdge = null
                        } else {
                            // Wave 3 #2: 14-sample Cubic Bezier Curve Hit-Testing so tapping ANYWHERE along an arc opens its causal popover!
                            var bestEdge: GraphEdge? = null
                            var bestScreenDist = Float.MAX_VALUE
                            for (edge in edges) {
                                val s = nodeById[edge.fromTmdbId]?.worldPos ?: continue
                                val d = nodeById[edge.toTmdbId]?.worldPos ?: continue
                                val p0 = Offset(s.x * scale + panOffset.x, s.y * scale + panOffset.y)
                                val p1 = Offset(d.x * scale + panOffset.x, d.y * scale + panOffset.y)
                                val midX = (p0.x + p1.x) / 2f
                                val curveLift = if (edge.fromEarth == edge.toEarth) -34f * scale else 0f
                                val c1 = Offset(midX, p0.y + curveLift)
                                val c2 = Offset(midX, p1.y + curveLift)
                                for (step in 1..13) {
                                    val t = step / 14f
                                    val pt = evaluateCubicBezier(p0, c1, c2, p1, t)
                                    val dist = hypot(pt.x - tapPos.x, pt.y - tapPos.y)
                                    if (dist < bestScreenDist) {
                                        bestScreenDist = dist
                                        bestEdge = edge
                                    }
                                }
                            }
                            selectedEdge = if (bestEdge != null && bestScreenDist <= 34f) bestEdge else null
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

                // 2. Draw Bezier Continuity, Directional Arrowheads, Midpoint Type Glyphs & Highlighted A->B Path
                for (edge in edges) {
                    val src = nodeById[edge.fromTmdbId] ?: continue
                    val dst = nodeById[edge.toTmdbId] ?: continue
                    val p0 = toScreen(src.worldPos)
                    val p1 = toScreen(dst.worldPos)

                    if (maxOf(p0.x, p1.x) < -100f || minOf(p0.x, p1.x) > size.width + 100f) continue

                    val isFracturedSkipEdge = showSkipSimulator &&
                        skipSimulationReport?.fracturedEdgePairs?.contains(edge.fromTmdbId to edge.toTmdbId) == true
                    val isPathEdge = (edge.fromTmdbId to edge.toTmdbId) in shortestPathUndirectedPairs
                    val isPickedEdge = selectedEdge?.fromTmdbId == edge.fromTmdbId &&
                        selectedEdge?.toTmdbId == edge.toTmdbId
                    val isRelatedToSelected = selectedNodeId != null &&
                        (edge.fromTmdbId == selectedNodeId || edge.toTmdbId == selectedNodeId)

                    val baseTypeColor = edge.edgeType.arcTint()
                    val arcColor = when {
                        isFracturedSkipEdge -> Color(0xFFF43F5E)
                        isPickedEdge || isPathEdge -> SacredAmber
                        isRelatedToSelected -> baseTypeColor
                        edgeTypeFilter != null -> baseTypeColor.copy(alpha = 0.8f)
                        edge.isCrossEarthIncursion -> SacredAmber.copy(alpha = 0.55f)
                        edge.edgeType == CausalEdgeType.RELIC_OR_STONE -> RelicViolet.copy(alpha = 0.42f)
                        edge.edgeType == CausalEdgeType.POST_CREDITS_HOOK -> StingerCyan.copy(alpha = 0.38f)
                        else -> YggdrasilEmerald.copy(alpha = 0.25f)
                    }

                    val strokeW = when {
                        isFracturedSkipEdge -> 4.6f
                        isPickedEdge || isPathEdge -> 5.4f
                        isRelatedToSelected || edgeTypeFilter != null -> 3.8f
                        edge.isCrossEarthIncursion -> 2.4f
                        else -> 1.5f
                    }

                    val midX = (p0.x + p1.x) / 2f
                    val curveLift = if (edge.fromEarth == edge.toEarth) -34f * scale else 0f
                    val c1 = Offset(midX, p0.y + curveLift)
                    val c2 = Offset(midX, p1.y + curveLift)

                    val path = Path().apply {
                        moveTo(p0.x, p0.y)
                        cubicTo(c1.x, c1.y, c2.x, c2.y, p1.x, p1.y)
                    }
                    drawPath(
                        path = path,
                        color = arcColor,
                        style = Stroke(
                            width = strokeW,
                            pathEffect = if (isFracturedSkipEdge) {
                                PathEffect.dashPathEffect(floatArrayOf(14f, 8f), 0f)
                            } else {
                                null
                            }
                        )
                    )

                    // Midpoint tappable causal type dot & directional arrowhead on active/zoomed edges
                    if (isFracturedSkipEdge || isPickedEdge || isPathEdge || isRelatedToSelected || scale >= 0.72f) {
                        val midPt = evaluateCubicBezier(p0, c1, c2, p1, 0.5f)
                        drawCircle(
                            color = when {
                                isFracturedSkipEdge -> Color(0xFFFB7185)
                                isPickedEdge -> SacredAmber
                                else -> baseTypeColor.copy(alpha = 0.88f)
                            },
                            radius = if (isFracturedSkipEdge || isPickedEdge || isPathEdge) 5.2f else 3.4f,
                            center = midPt
                        )
                        val nearEnd = evaluateCubicBezier(p0, c1, c2, p1, 0.82f)
                        val nearPrev = evaluateCubicBezier(p0, c1, c2, p1, 0.74f)
                        val angle = atan2(nearEnd.y - nearPrev.y, nearEnd.x - nearPrev.x)
                        val wing = 7.5f * scale.coerceIn(0.65f, 1.2f)
                        val leftWing = Offset(
                            x = nearEnd.x - wing * cos(angle - 0.5f),
                            y = nearEnd.y - wing * sin(angle - 0.5f)
                        )
                        val rightWing = Offset(
                            x = nearEnd.x - wing * cos(angle + 0.5f),
                            y = nearEnd.y - wing * sin(angle + 0.5f)
                        )
                        drawLine(arcColor, nearEnd, leftWing, strokeWidth = strokeW.coerceAtLeast(2f))
                        drawLine(arcColor, nearEnd, rightWing, strokeWidth = strokeW.coerceAtLeast(2f))
                    }
                }

                // 3. Draw Timeline Nodes (with Wave 3 #3 Pulsing Ready-Next Ring, Blocker Badges & Wave 15 Skip Halos)
                val pathIdSet = shortestPathIds.toSet()
                val convergenceNexusId = pathResult?.convergenceNexusId
                val impactedBySkipSet = skipSimulationReport?.transitiveImpactedIds.orEmpty()
                for (node in positionedNodes) {
                    val center = toScreen(node.worldPos)
                    if (center.x !in -120f..(size.width + 120f) ||
                        center.y !in -120f..(size.height + 120f)
                    ) continue

                    val earthColor = node.entry.catalog.earthId.badgeColor()
                    val isSelected = node.entry.catalog.tmdbId == selectedNodeId
                    val isOnShortestPath = node.entry.catalog.tmdbId in pathIdSet
                    val isConvergenceNexus = node.entry.catalog.tmdbId == convergenceNexusId
                    val isSimulatedSkipped = showSkipSimulator && node.entry.catalog.tmdbId in simulatedSkippedIds
                    val isDownstreamFractured = showSkipSimulator && node.entry.catalog.tmdbId in impactedBySkipSet
                    val radius = (if (isSelected || isOnShortestPath || isSimulatedSkipped) 21f else 16f) * scale.coerceIn(0.6f, 1.35f)

                    if (isSimulatedSkipped) {
                        drawCircle(
                            color = Color(0xFFF43F5E).copy(alpha = 0.36f),
                            radius = radius * pulseMultiplier,
                            center = center
                        )
                    } else if (node.isUnlockedReady) {
                        drawCircle(
                            color = YggdrasilEmerald.copy(alpha = 0.28f),
                            radius = radius * pulseMultiplier,
                            center = center
                        )
                    }

                    if (isSelected || isOnShortestPath || isDownstreamFractured) {
                        drawCircle(
                            color = when {
                                isDownstreamFractured -> Color(0xFFF43F5E)
                                isConvergenceNexus -> RelicViolet
                                else -> SacredAmber
                            }.copy(alpha = 0.32f),
                            radius = radius * 1.65f,
                            center = center
                        )
                    }

                    drawCircle(
                        color = when {
                            isSimulatedSkipped -> Color(0xFF4C0519)
                            node.entry.isWatched -> earthColor
                            node.isUnlockedReady -> Color(0xFF0F2D2A)
                            else -> Color(0xFF161D2E)
                        },
                        radius = radius,
                        center = center
                    )
                    drawCircle(
                        color = when {
                            isSimulatedSkipped -> Color(0xFFFB7185)
                            isDownstreamFractured -> SacredAmber
                            isConvergenceNexus -> RelicViolet
                            isSelected || isOnShortestPath -> SacredAmber
                            node.isUnlockedReady -> YggdrasilEmerald
                            else -> earthColor
                        },
                        radius = radius,
                        center = center,
                        style = Stroke(
                            width = if (isSimulatedSkipped || isSelected || isOnShortestPath || node.isUnlockedReady) 3.6f else 2.2f,
                            pathEffect = if (isSimulatedSkipped) PathEffect.dashPathEffect(floatArrayOf(8f, 5f), 0f) else null
                        )
                    )

                    // Wave 3 #3: Unmet prerequisite blocker count pill on zoomed-in locked nodes
                    if (!node.entry.isWatched && !node.isUnlockedReady && node.unmetPrereqCount > 0 && scale >= 0.7f) {
                        val badgeLayout = textMeasurer.measure(
                            text = "-${node.unmetPrereqCount}",
                            style = TextStyle(
                                color = Color(0xFF94A3B8),
                                fontSize = (9f * scale.coerceIn(0.75f, 1.1f)).sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        drawText(
                            textLayoutResult = badgeLayout,
                            topLeft = Offset(
                                x = center.x - badgeLayout.size.width / 2f,
                                y = center.y - badgeLayout.size.height / 2f
                            )
                        )
                    }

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

            // Wave 3 #2: Tapped Causal Edge Popover Badge with 1-Tap Endpoint Jumps
            selectedEdge?.let { edge ->
                val fromTitle = nodeById[edge.fromTmdbId]?.entry?.catalog?.title ?: edge.fromTmdbId
                val toTitle = nodeById[edge.toTmdbId]?.entry?.catalog?.title ?: edge.toTmdbId
                Surface(
                    color = Color(0xF212192B),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .border(1.dp, edge.edgeType.arcTint().copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "${edge.edgeType.badgeLabel}: $fromTitle → $toTitle",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = edge.edgeType.arcTint(),
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            IconButton(
                                onClick = { selectedEdge = null },
                                modifier = Modifier.size(20.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Close Edge Info", tint = Color.White, modifier = Modifier.size(14.dp))
                            }
                        }
                        Text(
                            text = edge.reasonLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFE2E8F0)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Jump to $fromTitle",
                                style = MaterialTheme.typography.labelSmall,
                                color = SacredAmber,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable { focusAndPanToEntryId(edge.fromTmdbId) }
                            )
                            Text("•", style = MaterialTheme.typography.labelSmall, color = Color(0xFF64748B))
                            Text(
                                text = "Jump to $toTitle",
                                style = MaterialTheme.typography.labelSmall,
                                color = YggdrasilEmerald,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable { focusAndPanToEntryId(edge.toTmdbId) }
                            )
                        }
                    }
                }
            }

            // Wave 3 #6: Collapsible Top-Right Earth & Causal Edge Color Legend
            Surface(
                color = Color(0xD9111726),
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
                            Text("Pulsing = Ready Next", fontSize = 10.sp, color = YggdrasilEmerald)
                        }
                        CausalEdgeType.entries.forEach { cType ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .width(12.dp)
                                        .height(3.dp)
                                        .background(cType.arcTint())
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(cType.badgeLabel, fontSize = 10.sp, color = cType.arcTint())
                            }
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

            // Wave 3 #6: Interactive Tap-to-Pan Corner Viewport Minimap
            if (positionedNodes.size > 3) {
                val maxWorldX = (positionedNodes.maxOfOrNull { it.worldPos.x } ?: 1000f) + 180f
                val maxWorldY = (positionedNodes.maxOfOrNull { it.worldPos.y } ?: 600f) + 120f
                val pathIdSet = shortestPathIds.toSet()

                Canvas(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                        .width(136.dp)
                        .height(74.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xD90D1322))
                        .border(1.dp, Color(0x4438BDF8), RoundedCornerShape(8.dp))
                        .semantics {
                            contentDescription = "Continuity graph viewport minimap, tap to pan camera across ${positionedNodes.size} projects"
                        }
                        .pointerInput(maxWorldX, maxWorldY) {
                            detectTapGestures { miniTap ->
                                val targetWX = (miniTap.x / size.width.coerceAtLeast(1)) * maxWorldX
                                val targetWY = (miniTap.y / size.height.coerceAtLeast(1)) * maxWorldY
                                smoothAnimateCamera(Offset(targetWX, targetWY), scale)
                            }
                        }
                ) {
                    // Draw highlighted A->B path segments inside minimap
                    shortestPathIds.zipWithNext().forEach { (a, b) ->
                        val na = nodeById[a]
                        val nb = nodeById[b]
                        if (na != null && nb != null) {
                            drawLine(
                                color = SacredAmber,
                                start = Offset((na.worldPos.x / maxWorldX) * size.width, (na.worldPos.y / maxWorldY) * size.height),
                                end = Offset((nb.worldPos.x / maxWorldX) * size.width, (nb.worldPos.y / maxWorldY) * size.height),
                                strokeWidth = 2f
                            )
                        }
                    }

                    for (node in positionedNodes) {
                        val mx = (node.worldPos.x / maxWorldX) * size.width
                        val my = (node.worldPos.y / maxWorldY) * size.height
                        val dotColor = when {
                            node.entry.catalog.tmdbId in pathIdSet -> SacredAmber
                            node.isUnlockedReady -> YggdrasilEmerald
                            node.entry.isWatched -> node.entry.catalog.earthId.badgeColor()
                            else -> Color(0xFF475569)
                        }
                        drawCircle(
                            color = dotColor,
                            radius = if (node.isUnlockedReady || node.entry.catalog.tmdbId in pathIdSet) 3.0f else 2.2f,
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
                        color = SacredAmber.copy(alpha = 0.88f),
                        topLeft = Offset(rx, ry),
                        size = Size(rw, rh),
                        style = Stroke(width = 1.6f)
                    )
                }
            }
        }

        // Wave 3 #5: Bottom Selected Node Continuity & Downstream Unlock Impact Card
        selectedEntry?.let { entry ->
            val incomingEdges = remember(entry.catalog.tmdbId, allClusterEdges) {
                allClusterEdges.filter { it.toTmdbId == entry.catalog.tmdbId }
            }
            val incomingPrereqs = remember(entry.catalog.tmdbId, activeEntries) {
                entry.catalog.prerequisiteTmdbIds.mapNotNull { byIdAll[it] }
            }
            val unlockImpact = remember(entry.catalog.tmdbId, activeEntries) {
                ContinuityGraphAnalyzer.computeDownstreamUnlockImpact(entry.catalog.tmdbId, activeEntries)
            }
            val isReadyNext = ContinuityGraphAnalyzer.isUnlockedAndReadyNext(entry, watchedIdSet)
            val unmetCount = ContinuityGraphAnalyzer.unmetPrerequisiteCount(entry, watchedIdSet)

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
                                    entry.isWatched -> "Watched ✓"
                                    isReadyNext -> "Ready Next ★"
                                    unmetCount > 0 -> "Needs $unmetCount Prereq${if (unmetCount == 1) "" else "s"}"
                                    else -> "Starter Entry"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isReadyNext) YggdrasilEmerald else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if (incomingPrereqs.isNotEmpty()) {
                        val edgeTypeSummary = incomingEdges.map { it.edgeType.shortTag }.distinct().joinToString(" • ")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Prereqs" + (if (edgeTypeSummary.isNotBlank()) " ($edgeTypeSummary):" else ":"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold
                            )
                            incomingPrereqs.forEach { pre ->
                                AssistChip(
                                    onClick = { focusAndPanToEntryId(pre.catalog.tmdbId) },
                                    label = {
                                        Text(
                                            text = (if (pre.isWatched) "✓ " else "○ ") + pre.catalog.title,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                )
                            }
                        }
                    }

                    if (unlockImpact.totalDirectDependents > 0 || unlockImpact.transitiveMilestonePayoffs.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Default.LockOpen,
                                contentDescription = null,
                                tint = YggdrasilEmerald,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (entry.isWatched) "Unlocked:" else "Finishing Unlocks:",
                                style = MaterialTheme.typography.labelSmall,
                                color = YggdrasilEmerald,
                                fontWeight = FontWeight.Bold
                            )
                            unlockImpact.newlyUnlockedOrImmediate.forEach { dep ->
                                AssistChip(
                                    onClick = { focusAndPanToEntryId(dep.catalog.tmdbId) },
                                    label = {
                                        Text(
                                            text = "★ ${dep.catalog.title}",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                )
                            }
                            unlockImpact.partiallyAdvanced.forEach { (dep, progress) ->
                                AssistChip(
                                    onClick = { focusAndPanToEntryId(dep.catalog.tmdbId) },
                                    label = {
                                        Text(
                                            text = "${dep.catalog.title} ($progress)",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                )
                            }
                            unlockImpact.transitiveMilestonePayoffs.take(3).forEach { ms ->
                                AssistChip(
                                    onClick = { focusAndPanToEntryId(ms.catalog.tmdbId) },
                                    label = {
                                        Text(
                                            text = "⇢ ${ms.catalog.title}",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                )
                            }
                        }
                    }

                    val isEntrySkipped = entry.catalog.tmdbId in simulatedSkippedIds
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onOpenWatchLog(entry) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Watch Log")
                        }
                        OutlinedButton(
                            onClick = {
                                showSkipSimulator = true
                                simulatedSkippedIds = if (isEntrySkipped) {
                                    simulatedSkippedIds - entry.catalog.tmdbId
                                } else {
                                    simulatedSkippedIds + entry.catalog.tmdbId
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isEntrySkipped) "✓ Restore" else "✂ What If Skip?")
                        }
                        if (incomingPrereqs.isNotEmpty()) {
                            Button(
                                onClick = { onOpenInPrepPlanner(entry.catalog.tmdbId) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Prep Plan")
                            }
                        }
                    }
                }
            }
        } ?: Spacer(modifier = Modifier.height(2.dp))
    }

    // Searchable Modal Dialog for Selecting Pathfinder Start (A) or Target (B)
    endpointPickerRole?.let { role ->
        PathEndpointPickerDialog(
            title = if (role == EndpointPickerRole.START_A) "Choose Start Project (A)" else "Choose Target Project (B)",
            entries = activeEntries,
            onDismiss = { endpointPickerRole = null },
            onSelect = { pickedId ->
                if (role == EndpointPickerRole.START_A) {
                    pathStartId = pickedId
                } else {
                    pathTargetId = pickedId
                }
                pathSavedBanner = null
                endpointPickerRole = null
            }
        )
    }
}

@Composable
private fun PathEndpointPickerDialog(
    title: String,
    entries: List<TimelineEntryRelation>,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(entries, query) {
        val sorted = entries.sortedBy { it.effectiveNarrativeSortKey }
        if (query.isBlank()) sorted
        else {
            val q = query.trim()
            sorted.filter {
                it.catalog.title.contains(q, ignoreCase = true) ||
                    it.catalog.earthId.canonicalName.contains(q, ignoreCase = true) ||
                    it.catalog.sagaName.contains(q, ignoreCase = true)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Filter Marvel films, series, or Earths...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(filtered, key = { it.catalog.tmdbId }) { item ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(item.catalog.tmdbId) }
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                Text(
                                    text = (if (item.isWatched) "✓ " else "") + item.catalog.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${item.catalog.earthId.canonicalName} • ${item.catalog.sagaName} • ${item.catalog.inUniverseYearStart}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

/**
 * Wave 3 #7: Exports the focused Continuity Sub-Graph as a high-res 2000x1250 Bezier PNG poster
 * complete with Ready-Next emerald rings, A->B Shortest Continuity Path banner, directional
 * arrowheads, and a Causal Edge & Earth Legend footer.
 */
private suspend fun exportSubGraphPng(
    context: Context,
    clusterTitle: String,
    earths: List<EarthId>,
    nodes: List<PositionedNode>,
    edges: List<GraphEdge>,
    highlightedPath: List<String>,
    pathSubtitle: String?
) = withContext(Dispatchers.IO) {
    val width = 2000
    val height = 1250
    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bmp)
    canvas.drawColor(0xFF070A12.toInt())

    val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFBBF24.toInt()
        textSize = 42f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFCBD5E1.toInt()
        textSize = 24f
    }
    val pathBannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF34D399.toInt()
        textSize = 21f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    canvas.drawText("MULTIVERSE CONTINUITY GRAPH 2.0 • ${clusterTitle.uppercase()}", 56f, 64f, headerPaint)
    val readyCount = nodes.count { it.isUnlockedReady }
    canvas.drawText(
        "${nodes.count { it.entry.isWatched }}/${nodes.size} Watched • $readyCount Ready Next • ${edges.count { it.isCrossEarthIncursion }} Cross-Earth Incursions",
        56f,
        102f,
        subPaint
    )
    if (!pathSubtitle.isNullOrBlank()) {
        val clipped = if (pathSubtitle.length > 108) pathSubtitle.take(105) + "..." else pathSubtitle
        canvas.drawText("A→B PATH: $clipped", 56f, 134f, pathBannerPaint)
    }

    val maxWorldX = (nodes.maxOfOrNull { it.worldPos.x } ?: 1200f) + 160f
    val maxWorldY = (nodes.maxOfOrNull { it.worldPos.y } ?: 600f) + 140f
    fun mapX(wx: Float): Float = 160f + ((wx / maxWorldX) * (width - 240f))
    fun mapY(wy: Float): Float = 175f + ((wy / maxWorldY) * (height - 275f))

    val lanePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = 2f }
    val laneLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 20f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    earths.forEachIndexed { idx, earth ->
        val sy = mapY(95f + idx * 135f)
        val c = earth.badgeColor().toArgb()
        lanePaint.color = (c and 0x00FFFFFF) or 0x33000000
        laneLabelPaint.color = c
        canvas.drawLine(48f, sy, width - 48f, sy, lanePaint)
        canvas.drawText(earth.canonicalName, 54f, sy - 12f, laneLabelPaint)
    }

    val pathIdSet = highlightedPath.toSet()
    val pathPairs = buildSet {
        highlightedPath.zipWithNext().forEach { (a, b) ->
            add(a to b)
            add(b to a)
        }
    }

    val nodeLookup = nodes.associateBy { it.entry.catalog.tmdbId }
    val edgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    val bezierPath = android.graphics.Path()

    for (edge in edges) {
        val s = nodeLookup[edge.fromTmdbId] ?: continue
        val d = nodeLookup[edge.toTmdbId] ?: continue
        val inPath = (edge.fromTmdbId to edge.toTmdbId) in pathPairs
        edgePaint.strokeWidth = if (inPath) 5.5f else if (edge.isCrossEarthIncursion) 3.0f else 1.8f
        edgePaint.color = when {
            inPath -> 0xFFFBBF24.toInt()
            edge.isCrossEarthIncursion -> 0xBBFBBF24.toInt()
            edge.edgeType == CausalEdgeType.RELIC_OR_STONE -> 0x88C084FC.toInt()
            edge.edgeType == CausalEdgeType.POST_CREDITS_HOOK -> 0x8838BDF8.toInt()
            else -> 0x5534D399
        }
        val sx = mapX(s.worldPos.x)
        val sy = mapY(s.worldPos.y)
        val dx = mapX(d.worldPos.x)
        val dy = mapY(d.worldPos.y)
        val midX = (sx + dx) / 2f
        val lift = if (edge.fromEarth == edge.toEarth) -32f else 0f

        bezierPath.reset()
        bezierPath.moveTo(sx, sy)
        bezierPath.cubicTo(midX, sy + lift, midX, dy + lift, dx, dy)
        canvas.drawPath(bezierPath, edgePaint)
    }

    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3.4f
    }
    val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFE2E8F0.toInt()
        textSize = 15f
        textAlign = Paint.Align.CENTER
    }

    val labelStride = (nodes.size / 26).coerceAtLeast(1)
    nodes.forEachIndexed { idx, node ->
        val cx = mapX(node.worldPos.x)
        val cy = mapY(node.worldPos.y)
        val earthArgb = node.entry.catalog.earthId.badgeColor().toArgb()
        val inPath = node.entry.catalog.tmdbId in pathIdSet

        if (node.isUnlockedReady) {
            haloPaint.color = 0x4434D399
            canvas.drawCircle(cx, cy, 20f, haloPaint)
        } else if (inPath) {
            haloPaint.color = 0x55FBBF24
            canvas.drawCircle(cx, cy, 22f, haloPaint)
        }

        fillPaint.color = when {
            node.entry.isWatched -> earthArgb
            node.isUnlockedReady -> 0xFF0F2D2A.toInt()
            else -> 0xFF161D2E.toInt()
        }
        strokePaint.color = when {
            inPath -> 0xFFFBBF24.toInt()
            node.isUnlockedReady -> 0xFF34D399.toInt()
            else -> earthArgb
        }
        val r = if (inPath) 14f else if (node.isUnlockedReady) 12f else 9.5f
        canvas.drawCircle(cx, cy, r, fillPaint)
        canvas.drawCircle(cx, cy, r, strokePaint)
        if (idx % labelStride == 0 || inPath || node.isUnlockedReady) {
            val short = node.entry.catalog.title.let { if (it.length > 20) it.take(19) + "…" else it }
            canvas.drawText(short, cx, cy + r + 18f, labelPaint)
        }
    }

    // Legend Footer Bar
    val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF94A3B8.toInt()
        textSize = 18f
    }
    canvas.drawText(
        "Legend:  ● Solid = Watched   ◎ Emerald Halo = Ready Next   ━ Amber = Incursion / A→B Path   ━ Violet = Relic/Stone   ━ Cyan = Post-Credits Hook",
        56f,
        height - 34f,
        footerPaint
    )

    val dir = File(context.cacheDir, "updates").apply { mkdirs() }
    val file = File(dir, "multiverse_continuity_graph.png")
    FileOutputStream(file).use { out ->
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
    }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, "Marvel Multiverse Continuity Graph 2.0 ($clusterTitle)")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    withContext(Dispatchers.Main) {
        context.startActivity(
            Intent.createChooser(shareIntent, "Share Multiverse Continuity Graph")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
