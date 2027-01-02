package com.multiverse.continuity.ui.timeline

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.multiverse.continuity.core.model.EarthId
import com.multiverse.continuity.core.model.MarvelOrganization
import com.multiverse.continuity.core.model.MediaType
import com.multiverse.continuity.core.model.TimelineViewMode
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import com.multiverse.continuity.data.repository.EpisodePacingTag
import com.multiverse.continuity.data.repository.OfflineEpisodeCatalog
import com.multiverse.continuity.ui.components.DisneyPlusEpisodeStillThumbnail
import com.multiverse.continuity.ui.components.MultiversePosterThumbnail
import com.multiverse.continuity.ui.theme.DisneyPlusActiveSpineCard
import com.multiverse.continuity.ui.theme.DisneyPlusBgDeep
import com.multiverse.continuity.ui.theme.DisneyPlusBgTop
import com.multiverse.continuity.ui.theme.DisneyPlusCyan
import com.multiverse.continuity.ui.theme.DisneyPlusGlassBorder
import com.multiverse.continuity.ui.theme.DisneyPlusIceWhite
import com.multiverse.continuity.ui.theme.DisneyPlusSlate
import com.multiverse.continuity.ui.theme.DisneyPlusSubhead
import kotlinx.coroutines.launch

/**
 * Disney+-style Continuity Timeline Spine Screen:
 * - Clean 4-pill top view switcher: Multiverse Order, In-Universe Year, Release, By Earth
 * - Continuous left Continuity Spine with cyan checkmarks on watched nodes & glowing beacon on Current Up Next
 * - Spacious 2:3 poster rows showing how interleaved TV episodes split cleanly around movies
 * - Inline expandable Disney+ episode rows right inside active/tapped TV blocks for 1-tap episode check-off
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DisneyPlusTimelineSpineScreen(
    state: TimelineUiState,
    onSelectViewMode: (TimelineViewMode) -> Unit,
    onSelectFilterMode: (QuickFilterMode) -> Unit,
    onSelectOrganization: (MarvelOrganization?) -> Unit,
    onToggleKidSafeMode: (Boolean) -> Unit,
    onToggleIncludeLegacyLayer: (Boolean) -> Unit,
    onPullToRefresh: () -> Unit,
    onOpenEntryDetail: (TimelineEntryRelation, Int?) -> Unit,
    onToggleWatched: (String, Boolean) -> Unit,
    onIncrementEpisode: (String) -> Unit,
    onToggleSpecificEpisode: (String, Int) -> Unit,
    onConfirmAutoPlacement: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    var showMinimalFilterSheet by remember { mutableStateOf(false) }
    var showChronologyCutWorkshop by remember { mutableStateOf(false) }
    var hasAutoScrolledOnce by rememberSaveable { mutableStateOf(false) }

    // Tracks which multi-episode TV blocks have their inline episode drawer expanded
    val expandedEpisodeBlocks = remember { mutableStateMapOf<String, Boolean>() }
    // Tracks collapsible Earth groups in BY_EARTH view mode
    val collapsedEarths = remember { mutableStateMapOf<EarthId, Boolean>() }

    val upNextId = state.upNextEntry?.catalog?.tmdbId

    // Auto-expand the active Up Next TV block and glide near the user's current timeline spot once on initial load
    LaunchedEffect(upNextId, state.orderedEntries.size) {
        if (!upNextId.isNullOrBlank()) {
            if (expandedEpisodeBlocks[upNextId] == null) {
                expandedEpisodeBlocks[upNextId] = true
            }
            if (!hasAutoScrolledOnce && state.orderedEntries.isNotEmpty() && state.viewMode != TimelineViewMode.BY_EARTH) {
                val idx = state.orderedEntries.indexOfFirst { it.catalog.tmdbId == upNextId }
                if (idx > 2) {
                    // Leave 1-2 watched items visible right above Current for continuity context!
                    listState.scrollToItem((idx - 1).coerceAtLeast(0))
                }
                hasAutoScrolledOnce = true
            }
        }
    }

    val activeFilterCount = remember(
        state.filterMode,
        state.selectedOrganization,
        state.kidSafeFamilyMode,
        state.activeChronologyCutPack
    ) {
        var c = 0
        if (state.filterMode != QuickFilterMode.ALL) c++
        if (state.selectedOrganization != null) c++
        if (state.kidSafeFamilyMode) c++
        if (state.activeChronologyCutPack != null) c++
        c
    }

    val spineSubLabel = remember(
        state.viewMode,
        state.watchedCount,
        state.totalCatalogCount,
        state.activeChronologyCutPack,
        state.selectedOrganization
    ) {
        buildString {
            state.activeChronologyCutPack?.let {
                append("${it.title}  •  ")
            } ?: state.selectedOrganization?.let {
                append("${it.shortBadge}  •  ")
            } ?: append(
                when (state.viewMode) {
                    TimelineViewMode.NARRATIVE_MULTIVERSE -> "Sacred & Multiverse Spine  •  "
                    TimelineViewMode.STRICT_CHRONOLOGICAL -> "In-Universe Chronology  •  "
                    TimelineViewMode.RELEASE_ORDER -> "Theatrical & Streaming Release  •  "
                    TimelineViewMode.BY_EARTH -> "Grouped by Reality  •  "
                }
            )
            append("${state.watchedCount} of ${state.totalCatalogCount} Watched")
        }
    }

    fun jumpToCurrentSpot() {
        val target = upNextId ?: return
        if (state.viewMode == TimelineViewMode.BY_EARTH) return
        val idx = state.orderedEntries.indexOfFirst { it.catalog.tmdbId == target }
        if (idx >= 0) {
            scope.launch {
                listState.animateScrollToItem((idx - 1).coerceAtLeast(0))
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(DisneyPlusBgTop, DisneyPlusBgDeep)
                )
            )
    ) {
        // 1. Sleek Disney+ Top View-Mode Pill Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val pillSpecs = listOf(
                    TimelineViewMode.NARRATIVE_MULTIVERSE to "Multiverse Order",
                    TimelineViewMode.STRICT_CHRONOLOGICAL to "In-Universe Year",
                    TimelineViewMode.RELEASE_ORDER to "Release",
                    TimelineViewMode.BY_EARTH to "By Earth"
                )
                pillSpecs.forEach { (mode, label) ->
                    val selected = state.viewMode == mode
                    val pillShape = RoundedCornerShape(99.dp)
                    Box(
                        modifier = Modifier
                            .clip(pillShape)
                            .background(
                                if (selected) DisneyPlusIceWhite else Color.White.copy(alpha = 0.06f)
                            )
                            .border(
                                width = 1.dp,
                                color = if (selected) DisneyPlusIceWhite else Color.White.copy(alpha = 0.14f),
                                shape = pillShape
                            )
                            .clickable { onSelectViewMode(mode) }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF0891B2))
                                )
                            }
                            Text(
                                text = label,
                                fontSize = 12.5.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) Color(0xFF0E111D) else DisneyPlusSubhead,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Quiet single Refine/Filter button
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(
                        if (activeFilterCount > 0) DisneyPlusCyan.copy(alpha = 0.20f)
                        else Color.White.copy(alpha = 0.07f)
                    )
                    .border(
                        width = 1.dp,
                        color = if (activeFilterCount > 0) DisneyPlusCyan else DisneyPlusGlassBorder,
                        shape = CircleShape
                    )
                    .clickable { showMinimalFilterSheet = true },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Tune,
                    contentDescription = "Timeline Options",
                    tint = if (activeFilterCount > 0) DisneyPlusCyan else DisneyPlusSubhead,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        // 2. Calm Continuity Header + 1-Tap Jump to Current
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "TIMELINE CONTINUITY",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.2.sp,
                    color = DisneyPlusSubhead
                )
                Text(
                    text = spineSubLabel,
                    fontSize = 12.sp,
                    color = DisneyPlusSlate,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (upNextId != null && state.viewMode != TimelineViewMode.BY_EARTH) {
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = DisneyPlusCyan.copy(alpha = 0.14f),
                    modifier = Modifier
                        .border(1.dp, DisneyPlusCyan.copy(alpha = 0.35f), RoundedCornerShape(99.dp))
                        .clickable { jumpToCurrentSpot() }
                ) {
                    Text(
                        text = "Current Spot",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = DisneyPlusCyan,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // 3. Continuity Spine List
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = onPullToRefresh,
            modifier = Modifier.fillMaxSize()
        ) {
            if (state.viewMode == TimelineViewMode.BY_EARTH) {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    state.groupedByEarth.forEach { (earth, earthItems) ->
                        val isCollapsed = collapsedEarths[earth] == true
                        item(key = "earth_hdr_${earth.name}") {
                            DisneyPlusEarthGroupHeader(
                                earth = earth,
                                watchedCount = earthItems.count { it.isWatched },
                                totalCount = earthItems.size,
                                isExpanded = !isCollapsed,
                                onToggle = { collapsedEarths[earth] = !isCollapsed }
                            )
                        }
                        if (!isCollapsed) {
                            itemsIndexed(
                                items = earthItems,
                                key = { _, e -> "earth_${earth.name}_${e.catalog.tmdbId}" }
                            ) { idx, entry ->
                                val isCurrent = entry.catalog.tmdbId == upNextId
                                val prevWatched = idx > 0 && earthItems[idx - 1].isWatched
                                val isEpExpanded = expandedEpisodeBlocks[entry.catalog.tmdbId] == true
                                DisneyPlusSpineTimelineRow(
                                    entry = entry,
                                    isCurrentUpNext = isCurrent,
                                    isFirstInSpine = idx == 0,
                                    isLastInSpine = idx == earthItems.lastIndex,
                                    previousNodeWatched = prevWatched,
                                    isEpisodeDrawerExpanded = isEpExpanded,
                                    episodeStillUrlsByKey = state.episodeStillUrlsByKey,
                                    onToggleEpisodeDrawer = {
                                        expandedEpisodeBlocks[entry.catalog.tmdbId] = !isEpExpanded
                                    },
                                    onOpenDetails = { focusEp -> onOpenEntryDetail(entry, focusEp) },
                                    onPrimaryCheckAction = {
                                        if (entry.isWatched) {
                                            onToggleWatched(entry.catalog.tmdbId, false)
                                        } else if (entry.isTvMultiEpisode && (entry.effectiveWatchedEpisodes + 1) < entry.totalEpisodes) {
                                            onIncrementEpisode(entry.catalog.tmdbId)
                                        } else {
                                            onToggleWatched(entry.catalog.tmdbId, true)
                                        }
                                    },
                                    onToggleSpecificEpisode = { epNum ->
                                        onToggleSpecificEpisode(entry.catalog.tmdbId, epNum)
                                    },
                                    onMarkWholeBlockWatched = {
                                        onToggleWatched(entry.catalog.tmdbId, true)
                                    },
                                    onConfirmAutoPlaced = {
                                        onConfirmAutoPlacement(entry.catalog.tmdbId)
                                    }
                                )
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(start = 12.dp, end = 14.dp, top = 6.dp, bottom = 36.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(
                        items = state.orderedEntries,
                        key = { _, e -> e.catalog.tmdbId }
                    ) { idx, entry ->
                        val isCurrent = entry.catalog.tmdbId == upNextId
                        val prevWatched = idx > 0 && state.orderedEntries[idx - 1].isWatched
                        val isEpExpanded = expandedEpisodeBlocks[entry.catalog.tmdbId] == true
                        DisneyPlusSpineTimelineRow(
                            entry = entry,
                            isCurrentUpNext = isCurrent,
                            isFirstInSpine = idx == 0,
                            isLastInSpine = idx == state.orderedEntries.lastIndex,
                            previousNodeWatched = prevWatched,
                            isEpisodeDrawerExpanded = isEpExpanded,
                            episodeStillUrlsByKey = state.episodeStillUrlsByKey,
                            onToggleEpisodeDrawer = {
                                expandedEpisodeBlocks[entry.catalog.tmdbId] = !isEpExpanded
                            },
                            onOpenDetails = { focusEp -> onOpenEntryDetail(entry, focusEp) },
                            onPrimaryCheckAction = {
                                if (entry.isWatched) {
                                    onToggleWatched(entry.catalog.tmdbId, false)
                                } else if (entry.isTvMultiEpisode && (entry.effectiveWatchedEpisodes + 1) < entry.totalEpisodes) {
                                    onIncrementEpisode(entry.catalog.tmdbId)
                                } else {
                                    onToggleWatched(entry.catalog.tmdbId, true)
                                }
                            },
                            onToggleSpecificEpisode = { epNum ->
                                onToggleSpecificEpisode(entry.catalog.tmdbId, epNum)
                            },
                            onMarkWholeBlockWatched = {
                                onToggleWatched(entry.catalog.tmdbId, true)
                            },
                            onConfirmAutoPlaced = {
                                onConfirmAutoPlacement(entry.catalog.tmdbId)
                            }
                        )
                    }
                }
            }
        }
    }

    // Minimalist Refine Sheet (kept cleanly out of sight until user taps the small Tune button)
    if (showMinimalFilterSheet) {
        ModalBottomSheet(
            onDismissRequest = { showMinimalFilterSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Color(0xFF151926)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Timeline View Options",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = DisneyPlusIceWhite
                    )
                    if (activeFilterCount > 0) {
                        TextButton(
                            onClick = {
                                onSelectFilterMode(QuickFilterMode.ALL)
                                onSelectOrganization(null)
                                if (state.kidSafeFamilyMode) onToggleKidSafeMode(false)
                            }
                        ) {
                            Text("Reset", color = DisneyPlusCyan)
                        }
                    }
                }

                Text("Show Status", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = DisneyPlusSlate)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        QuickFilterMode.ALL to "All Chapters",
                        QuickFilterMode.UNWATCHED to "Unwatched",
                        QuickFilterMode.IN_PROGRESS to "In Progress",
                        QuickFilterMode.WATCHED to "Watched",
                        QuickFilterMode.EPISODE_SPLITS to "Episode Crossovers"
                    ).forEach { (mode, label) ->
                        FilterChip(
                            selected = state.filterMode == mode,
                            onClick = { onSelectFilterMode(mode) },
                            label = { Text(label) }
                        )
                    }
                }

                Text("Filter by Studio / Organization", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = DisneyPlusSlate)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = state.selectedOrganization == null,
                        onClick = { onSelectOrganization(null) },
                        label = { Text("All Studios") }
                    )
                    MarvelOrganization.entries.forEach { org ->
                        FilterChip(
                            selected = state.selectedOrganization == org,
                            onClick = { onSelectOrganization(org) },
                            label = { Text(org.shortBadge) }
                        )
                    }
                }

                HorizontalDivider(color = DisneyPlusGlassBorder)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Include Legacy Multiverse Films & TV", fontWeight = FontWeight.SemiBold, color = DisneyPlusIceWhite)
                        Text("Fox X-Men, Raimi/Webb Spider-Man, Blade & 90s Animated", fontSize = 12.sp, color = DisneyPlusSlate)
                    }
                    Switch(
                        checked = state.includeExpandedLegacyLayer,
                        onCheckedChange = onToggleIncludeLegacyLayer
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Family Mode (PG-13 & Under)", fontWeight = FontWeight.SemiBold, color = DisneyPlusIceWhite)
                        Text("Hides R and TV-MA titles", fontSize = 12.sp, color = DisneyPlusSlate)
                    }
                    Switch(
                        checked = state.kidSafeFamilyMode,
                        onCheckedChange = onToggleKidSafeMode
                    )
                }

                OutlinedButton(
                    onClick = {
                        showMinimalFilterSheet = false
                        showChronologyCutWorkshop = true
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val activePack = state.activeChronologyCutPack
                    Text(
                        text = if (activePack != null) {
                            "Active Cut: ${activePack.title} (Change)"
                        } else {
                            "Alternate Viewing Cuts (.mctpack)"
                        },
                        color = DisneyPlusIceWhite
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }

    if (showChronologyCutWorkshop) {
        ChronologyCutWorkshopSheet(
            currentVisibleOrderedEntries = state.orderedEntries,
            onDismiss = { showChronologyCutWorkshop = false }
        )
    }
}

@Composable
private fun DisneyPlusEarthGroupHeader(
    earth: EarthId,
    watchedCount: Int,
    totalCount: Int,
    isExpanded: Boolean,
    onToggle: () -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clip(shape)
            .background(Color(0xFF1A1F30))
            .border(1.dp, DisneyPlusGlassBorder, shape)
            .clickable(onClick = onToggle)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = earth.canonicalName,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = DisneyPlusIceWhite
            )
            Text(
                text = earth.subtitle,
                fontSize = 12.sp,
                color = DisneyPlusSlate,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "$watchedCount/$totalCount",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = DisneyPlusCyan
            )
            Icon(
                imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null,
                tint = DisneyPlusSubhead
            )
        }
    }
}

@Composable
private fun DisneyPlusSpineTimelineRow(
    entry: TimelineEntryRelation,
    isCurrentUpNext: Boolean,
    isFirstInSpine: Boolean,
    isLastInSpine: Boolean,
    previousNodeWatched: Boolean,
    isEpisodeDrawerExpanded: Boolean,
    episodeStillUrlsByKey: Map<String, String>,
    onToggleEpisodeDrawer: () -> Unit,
    onOpenDetails: (Int?) -> Unit,
    onPrimaryCheckAction: () -> Unit,
    onToggleSpecificEpisode: (Int) -> Unit,
    onMarkWholeBlockWatched: () -> Unit,
    onConfirmAutoPlaced: () -> Unit
) {
    val cleanMainTitle = remember(entry.catalog.title) {
        entry.catalog.title
            .substringBefore(" (Eps")
            .substringBefore(" (Ep ")
            .replace(Regex("""\s+Season\s+\d+$""", RegexOption.IGNORE_CASE), "")
            .trim()
    }

    val nextEpMeta = entry.nextUnwatchedEpisodeMeta
    val episodeSubLine = remember(
        entry.catalog.tmdbId,
        entry.isTvMultiEpisode,
        entry.catalog.episodeRangeLabel,
        entry.catalog.seasonNumber,
        entry.effectiveWatchedEpisodes,
        entry.isWatched,
        nextEpMeta?.first
    ) {
        if (entry.catalog.mediaType != MediaType.TV && entry.catalog.episodeRangeLabel.isBlank()) {
            null
        } else {
            val sNum = entry.catalog.seasonNumber ?: 1
            when {
                isCurrentUpNext && nextEpMeta != null ->
                    "S$sNum • E${nextEpMeta.first}: ${nextEpMeta.second.title}"
                entry.catalog.episodeRangeLabel.isNotBlank() -> {
                    val rawRange = entry.catalog.episodeRangeLabel
                    if (rawRange.startsWith("S", ignoreCase = true)) {
                        rawRange.replace("Eps", "Episodes").replace("•", ",")
                    } else {
                        "Season $sNum, $rawRange"
                    }
                }
                entry.isTvMultiEpisode ->
                    "Season $sNum • ${entry.totalEpisodes} Episodes"
                else -> null
            }
        }
    }

    val calmMetadataLine = remember(
        entry.catalog.tmdbId,
        entry.isWatched,
        entry.effectiveWatchedEpisodes,
        isCurrentUpNext
    ) {
        val parts = mutableListOf<String>()
        parts += entry.catalog.inUniverseYearStart.toString()
        parts += entry.catalog.earthId.canonicalName
        if (entry.isTvMultiEpisode) {
            if (isCurrentUpNext && nextEpMeta?.second?.runtimeMinutes != null) {
                parts += "${nextEpMeta.second.runtimeMinutes}m"
                parts += "Current Episode"
            } else if (!entry.isWatched && entry.effectiveWatchedEpisodes > 0) {
                parts += "${entry.effectiveWatchedEpisodes}/${entry.totalEpisodes} Episodes"
            } else {
                parts += "${entry.totalEpisodes} Episodes"
            }
        } else {
            val h = entry.catalog.runtimeMinutes / 60
            val m = entry.catalog.runtimeMinutes % 60
            parts += if (h > 0) "${h}h ${m}m" else "${m}m"
            parts += when (entry.catalog.mediaType) {
                MediaType.MOVIE -> "Movie"
                MediaType.SPECIAL -> "Special"
                MediaType.SHORT -> "One-Shot"
                MediaType.TV -> "Series"
            }
        }
        parts.joinToString(" • ")
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        // Left Continuous Continuity Spine Rail
        Canvas(
            modifier = Modifier
                .width(28.dp)
                .matchParentSize()
        ) {
            val centerX = size.width / 2f
            val nodeY = 56.dp.toPx().coerceAtMost(size.height / 2f)
            val dashedEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)

            // Upper connector line
            if (!isFirstInSpine) {
                val topSolid = previousNodeWatched || entry.isWatched || isCurrentUpNext
                drawLine(
                    color = if (topSolid) DisneyPlusCyan.copy(alpha = 0.72f) else Color(0xFF333B52),
                    start = Offset(centerX, 0f),
                    end = Offset(centerX, (nodeY - 12.dp.toPx()).coerceAtLeast(0f)),
                    strokeWidth = 2.dp.toPx(),
                    pathEffect = if (topSolid) null else dashedEffect
                )
            }

            // Lower connector line
            if (!isLastInSpine) {
                val bottomSolid = entry.isWatched
                drawLine(
                    color = if (bottomSolid) DisneyPlusCyan.copy(alpha = 0.72f) else Color(0xFF333B52),
                    start = Offset(centerX, (nodeY + 12.dp.toPx()).coerceAtMost(size.height)),
                    end = Offset(centerX, size.height),
                    strokeWidth = 2.dp.toPx(),
                    pathEffect = if (bottomSolid) null else dashedEffect
                )
            }

            // Spine Node Indicator
            when {
                isCurrentUpNext -> {
                    drawCircle(
                        color = DisneyPlusCyan.copy(alpha = 0.22f),
                        radius = 11.dp.toPx(),
                        center = Offset(centerX, nodeY)
                    )
                    drawCircle(
                        color = DisneyPlusCyan,
                        radius = 9.dp.toPx(),
                        center = Offset(centerX, nodeY),
                        style = Stroke(width = 1.8.dp.toPx())
                    )
                    drawCircle(
                        color = DisneyPlusCyan,
                        radius = 4.5.dp.toPx(),
                        center = Offset(centerX, nodeY)
                    )
                }
                entry.isWatched -> {
                    drawCircle(
                        color = DisneyPlusCyan,
                        radius = 8.dp.toPx(),
                        center = Offset(centerX, nodeY)
                    )
                }
                else -> {
                    drawCircle(
                        color = Color(0xFF475569),
                        radius = 4.5.dp.toPx(),
                        center = Offset(centerX, nodeY)
                    )
                }
            }
        }

        // Checkmark icon centered on watched spine dot
        if (entry.isWatched && !isCurrentUpNext) {
            Box(
                modifier = Modifier
                    .padding(top = 48.dp)
                    .width(28.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = Color(0xFF06202A),
                    modifier = Modifier.size(11.dp)
                )
            }
        }

        // Right Content Column (either softly highlighted Current Glass Card or clean airy row)
        val cardShape = RoundedCornerShape(16.dp)
        val highlightCard = isCurrentUpNext || (entry.isTvMultiEpisode && isEpisodeDrawerExpanded)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 32.dp, top = 6.dp, bottom = 6.dp)
                .then(
                    if (highlightCard) {
                        Modifier
                            .clip(cardShape)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        DisneyPlusActiveSpineCard,
                                        Color(0xFF141928)
                                    )
                                )
                            )
                            .border(
                                width = 1.dp,
                                color = if (isCurrentUpNext) DisneyPlusCyan.copy(alpha = 0.36f) else DisneyPlusGlassBorder,
                                shape = cardShape
                            )
                    } else {
                        Modifier
                    }
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (entry.isTvMultiEpisode) {
                            onToggleEpisodeDrawer()
                        } else {
                            onOpenDetails(null)
                        }
                    }
                    .padding(
                        horizontal = if (highlightCard) 12.dp else 4.dp,
                        vertical = if (highlightCard) 12.dp else 6.dp
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Crisp 2:3 Poster Thumbnail (tapping poster always opens Title & Episode Detail Sheet)
                MultiversePosterThumbnail(
                    catalog = entry.catalog,
                    cornerRadius = 9.dp,
                    modifier = Modifier
                        .width(62.dp)
                        .height(93.dp)
                        .clickable { onOpenDetails(null) }
                )

                Spacer(modifier = Modifier.width(14.dp))

                // Clean 3-line Disney+ Typography
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = cleanMainTitle,
                        fontSize = 16.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = DisneyPlusIceWhite,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (episodeSubLine != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = episodeSubLine,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isCurrentUpNext) Color(0xFFBAE6FD) else DisneyPlusSubhead,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (entry.isTvMultiEpisode) {
                                Icon(
                                    imageVector = if (isEpisodeDrawerExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = "Expand episodes",
                                    tint = DisneyPlusSlate,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = calmMetadataLine,
                        fontSize = 12.sp,
                        color = DisneyPlusSlate,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (entry.isWatched && !isCurrentUpNext) {
                        Box(
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "WATCHED",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp,
                                color = DisneyPlusSlate
                            )
                        }
                    } else if (entry.showNewAutoPlacedBadge) {
                        Text(
                            text = "New Auto-Placed • Tap to confirm",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = DisneyPlusCyan,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .clickable { onConfirmAutoPlaced() }
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                // Single Clean Right-Hand Circular Check / Current Button
                when {
                    entry.isWatched -> {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(DisneyPlusCyan)
                                .clickable(onClick = onPrimaryCheckAction),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Watched (tap to undo)",
                                tint = Color(0xFF06202A),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    isCurrentUpNext -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(DisneyPlusCyan.copy(alpha = 0.16f))
                                    .border(1.8.dp, DisneyPlusCyan, CircleShape)
                                    .clickable(onClick = onPrimaryCheckAction),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (entry.isTvMultiEpisode) Icons.Default.PlayArrow else Icons.Default.Check,
                                    contentDescription = "Mark Current Watched",
                                    tint = DisneyPlusIceWhite,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Text(
                                text = if (entry.isTvMultiEpisode) "NEXT EP" else "LOG",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.5.sp,
                                color = DisneyPlusSubhead
                            )
                        }
                    }
                    else -> {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, Color(0xFF475569), CircleShape)
                                .clickable(onClick = onPrimaryCheckAction),
                            contentAlignment = Alignment.Center
                        ) {
                            if (entry.isTvMultiEpisode && entry.effectiveWatchedEpisodes > 0) {
                                Text(
                                    text = "${entry.effectiveWatchedEpisodes}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DisneyPlusCyan
                                )
                            }
                        }
                    }
                }
            }

            // Inline Expandable Episode Sub-Spine (Exact Match to Mockup #1!)
            if (entry.isTvMultiEpisode) {
                AnimatedVisibility(
                    visible = isEpisodeDrawerExpanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    InlineEpisodeSubSpineList(
                        entry = entry,
                        episodeStillUrlsByKey = episodeStillUrlsByKey,
                        onToggleEpisode = onToggleSpecificEpisode,
                        onOpenFullDetail = { ep -> onOpenDetails(ep) },
                        onMarkAllWatched = onMarkWholeBlockWatched
                    )
                }
            }
        }
    }
}

@Composable
private fun InlineEpisodeSubSpineList(
    entry: TimelineEntryRelation,
    episodeStillUrlsByKey: Map<String, String>,
    onToggleEpisode: (Int) -> Unit,
    onOpenFullDetail: (Int?) -> Unit,
    onMarkAllWatched: () -> Unit
) {
    val episodeNumbers = remember(entry.catalog.tmdbId) { entry.episodeBounds.toList() }
    val checkedSet = entry.effectiveCheckedEpisodeSet
    val nextEpNum = entry.nextUnwatchedEpisodeNumber
    val seriesId = remember(entry.catalog.tmdbId) {
        entry.catalog.parentSeriesTmdbId
            ?: entry.catalog.tmdbId.split(":").getOrNull(1)?.toIntOrNull()
            ?: 0
    }
    val seasonNum = remember(entry.catalog.tmdbId) {
        entry.catalog.seasonNumber
            ?: entry.catalog.tmdbId.split(":").getOrNull(2)?.removePrefix("s")?.toIntOrNull()
            ?: 1
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF101522))
            .padding(start = 20.dp, end = 12.dp, top = 4.dp, bottom = 10.dp)
    ) {
        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
        Spacer(modifier = Modifier.height(6.dp))

        episodeNumbers.forEachIndexed { idx, epNum ->
            val meta = remember(seriesId, seasonNum, epNum) {
                OfflineEpisodeCatalog.resolveEpisode(seriesId, seasonNum, epNum, null)
            }
            val isEpChecked = epNum in checkedSet
            val isNextEp = epNum == nextEpNum
            val epKey = "tv:$seriesId:s$seasonNum:e$epNum"
            val persistedStill = episodeStillUrlsByKey[epKey]

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleEpisode(epNum) }
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Sub-branch L-connector & dot
                Canvas(
                    modifier = Modifier
                        .width(22.dp)
                        .height(50.dp)
                ) {
                    val trunkX = 4.dp.toPx()
                    val dotX = 16.dp.toPx()
                    val midY = size.height / 2f
                    val lineCol = if (isEpChecked || isNextEp) DisneyPlusCyan.copy(alpha = 0.6f) else Color(0xFF394259)

                    drawLine(
                        color = lineCol,
                        start = Offset(trunkX, 0f),
                        end = Offset(trunkX, if (idx == episodeNumbers.lastIndex) midY else size.height),
                        strokeWidth = 1.5.dp.toPx()
                    )
                    drawLine(
                        color = lineCol,
                        start = Offset(trunkX, midY),
                        end = Offset(dotX - 4.dp.toPx(), midY),
                        strokeWidth = 1.5.dp.toPx()
                    )
                    drawCircle(
                        color = when {
                            isEpChecked || isNextEp -> DisneyPlusCyan
                            else -> Color(0xFF525D78)
                        },
                        radius = if (isNextEp) 3.6.dp.toPx() else 2.6.dp.toPx(),
                        center = Offset(dotX, midY)
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                // Disney+ 16:9 Rounded Episode Still Photograph
                DisneyPlusEpisodeStillThumbnail(
                    catalog = entry.catalog,
                    episodeNumber = epNum,
                    isWatched = isEpChecked,
                    isCurrentNextEp = isNextEp,
                    persistedStillUrl = persistedStill,
                    cornerRadius = 7.dp,
                    modifier = Modifier
                        .width(88.dp)
                        .height(50.dp)
                        .clickable { onOpenFullDetail(epNum) }
                )

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$epNum. ${meta.title}",
                        fontSize = 13.5.sp,
                        fontWeight = if (isNextEp) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (isEpChecked) DisneyPlusSubhead.copy(alpha = 0.78f) else DisneyPlusIceWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val epSubtitle = buildString {
                        meta.runtimeMinutes?.let { append("${it}m") }
                        val statusTag = when {
                            isNextEp -> "Current Episode"
                            isEpChecked -> "Watched"
                            meta.pacingTag == EpisodePacingTag.CROSSOVER_TIE_IN -> "Crossover Tie-In"
                            else -> null
                        }
                        if (statusTag != null) {
                            if (isNotEmpty()) append(" • ")
                            append(statusTag)
                        }
                    }
                    if (epSubtitle.isNotEmpty()) {
                        Text(
                            text = epSubtitle,
                            fontSize = 11.5.sp,
                            color = if (isNextEp) DisneyPlusCyan else DisneyPlusSlate,
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // 1-Tap Circular Episode Check
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(if (isEpChecked) DisneyPlusCyan else Color.Transparent)
                        .border(
                            width = 1.4.dp,
                            color = when {
                                isEpChecked -> DisneyPlusCyan
                                isNextEp -> DisneyPlusCyan
                                else -> Color(0xFF475569)
                            },
                            shape = CircleShape
                        )
                        .clickable { onToggleEpisode(epNum) },
                    contentAlignment = Alignment.Center
                ) {
                    if (isEpChecked) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Episode watched",
                            tint = Color(0xFF06202A),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            if (idx < episodeNumbers.lastIndex) {
                HorizontalDivider(
                    color = Color.White.copy(alpha = 0.05f),
                    modifier = Modifier.padding(start = 32.dp)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Episode Guide & Notes ▸",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = DisneyPlusSlate,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { onOpenFullDetail(nextEpNum) }
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            )
            if (!entry.isWatched) {
                Text(
                    text = "✓ Mark Block Done",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = DisneyPlusCyan,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onMarkAllWatched)
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                )
            }
        }
    }
}
