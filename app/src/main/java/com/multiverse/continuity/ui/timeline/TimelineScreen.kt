package com.multiverse.continuity.ui.timeline

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MovieFilter
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.multiverse.continuity.core.model.ContentAdvisoryCatalog
import com.multiverse.continuity.core.model.EarthId
import com.multiverse.continuity.core.model.MarvelOrganization
import com.multiverse.continuity.core.model.McuHistoricalEra
import com.multiverse.continuity.core.model.MediaType
import com.multiverse.continuity.core.model.PlacementSource
import com.multiverse.continuity.core.model.TimelineViewMode
import com.multiverse.continuity.data.local.entity.MediaCatalogEntity
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import com.multiverse.continuity.ui.components.MultiversePosterThumbnail
import com.multiverse.continuity.ui.theme.badgeColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private data class PendingBatchCatchUp(
    val sectionTitle: String,
    val unwatchedTmdbIds: List<String>
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun TimelineScreen(
    state: TimelineUiState,
    showSearchBar: Boolean,
    onSelectViewMode: (TimelineViewMode) -> Unit,
    onSelectFilterMode: (QuickFilterMode) -> Unit,
    onToggleSectionedByOrganization: (Boolean) -> Unit,
    onSelectOrganization: (MarvelOrganization?) -> Unit,
    onSelectEra: (McuHistoricalEra?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleExpandedLegacyLayer: (Boolean) -> Unit,
    onToggleKidSafeFamilyMode: (Boolean) -> Unit = {},
    onPersistExpandedOrganizations: (Set<MarvelOrganization>) -> Unit = {},
    onBatchMarkWatched: (List<String>, String) -> Unit = { _, _ -> },
    onCreateCustomEntry: (MediaCatalogEntity) -> Unit = {},
    onPullToRefresh: () -> Unit,
    onDismissBanner: () -> Unit,
    onOpenWatchLog: (TimelineEntryRelation) -> Unit,
    onToggleWatched: (String, Boolean) -> Unit,
    onIncrementEpisode: (String) -> Unit,
    onConfirmAutoPlacement: (String) -> Unit,
    onCommitReorder: (Int, Int) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val orgListState = rememberLazyListState()
    val earthListState = rememberLazyListState()
    val flatListState = rememberLazyListState()

    var showEraStripManual by remember { mutableStateOf(false) }
    var expandCurrentlyWatchingShelf by remember { mutableStateOf(true) }
    var pendingBatchCatchUp by remember { mutableStateOf<PendingBatchCatchUp?>(null) }
    var showCustomEntryCreator by remember { mutableStateOf(false) }
    var didHydrateSavedOrgs by remember { mutableStateOf(false) }

    val expandedOrgs = remember {
        mutableStateMapOf<MarvelOrganization, Boolean>().apply {
            MarvelOrganization.entries.forEach { org ->
                put(org, org == state.upNextOrganization)
            }
        }
    }
    val expandedEarths = remember {
        mutableStateMapOf<EarthId, Boolean>().apply {
            EarthId.entries.forEach { earth ->
                put(earth, earth == EarthId.EARTH_616)
            }
        }
    }

    // Hydrate persisted open Organization sections from DataStore once on initial load
    LaunchedEffect(state.savedExpandedOrgsCsv) {
        if (!didHydrateSavedOrgs && state.savedExpandedOrgsCsv.isNotBlank()) {
            val savedNames = state.savedExpandedOrgsCsv.split(",").map { it.trim() }.toSet()
            MarvelOrganization.entries.forEach { org ->
                expandedOrgs[org] = org.name in savedNames
            }
            didHydrateSavedOrgs = true
        }
    }

    fun persistCurrentOpenOrgs() {
        val openSet = expandedOrgs.filterValues { it }.keys
        onPersistExpandedOrganizations(openSet)
    }

    // Auto-expand when user explicitly selects a single organization, Era, Episode Splits filter, or enters a search query
    LaunchedEffect(state.selectedOrganization, state.selectedEra, state.searchQuery, state.filterMode) {
        if (state.selectedOrganization != null) {
            expandedOrgs[state.selectedOrganization] = true
        } else if (
            state.searchQuery.isNotBlank() ||
            state.selectedEra != null ||
            state.filterMode == QuickFilterMode.EPISODE_SPLITS ||
            state.filterMode == QuickFilterMode.IN_PROGRESS ||
            state.filterMode == QuickFilterMode.OWNED_MEDIA
        ) {
            MarvelOrganization.entries.forEach { expandedOrgs[it] = true }
            EarthId.entries.forEach { expandedEarths[it] = true }
        }
    }

    val isEarthMode = state.viewMode == TimelineViewMode.BY_EARTH
    val isSectionedMode = !isEarthMode && state.sectionedByOrganization

    val anyOrgExpanded = state.groupedByOrganization.keys.any { expandedOrgs[it] == true }
    val anyEarthExpanded = state.groupedByEarth.keys.any { expandedEarths[it] == true }

    fun jumpToUpNext() {
        val upNext = state.upNextEntry ?: return
        val targetId = upNext.catalog.tmdbId
        coroutineScope.launch {
            when {
                isEarthMode -> {
                    val targetEarth = upNext.catalog.earthId
                    expandedEarths[targetEarth] = true
                    delay(60)
                    var lazyIndex = if (state.currentlyWatchingEntries.isNotEmpty()) 1 else 0
                    for ((earth, items) in state.groupedByEarth) {
                        val pos = items.indexOfFirst { it.catalog.tmdbId == targetId }
                        if (earth == targetEarth && pos >= 0) {
                            lazyIndex += 1 + pos
                            break
                        }
                        lazyIndex += 1 + if (expandedEarths[earth] == true) items.size else 0
                    }
                    earthListState.animateScrollToItem(lazyIndex.coerceAtLeast(0))
                }

                isSectionedMode -> {
                    val targetOrg = MarvelOrganization.fromCatalog(upNext.catalog)
                    expandedOrgs[targetOrg] = true
                    persistCurrentOpenOrgs()
                    delay(60)
                    var lazyIndex = if (state.currentlyWatchingEntries.isNotEmpty()) 1 else 0
                    for ((org, items) in state.groupedByOrganization) {
                        val pos = items.indexOfFirst { it.catalog.tmdbId == targetId }
                        if (org == targetOrg && pos >= 0) {
                            lazyIndex += 1 + pos
                            break
                        }
                        lazyIndex += 1 + if (expandedOrgs[org] == true) items.size else 0
                    }
                    orgListState.animateScrollToItem(lazyIndex.coerceAtLeast(0))
                }

                else -> {
                    val idx = state.orderedEntries.indexOfFirst { it.catalog.tmdbId == targetId }
                    if (idx >= 0) {
                        val offset = if (state.currentlyWatchingEntries.isNotEmpty()) 1 else 0
                        flatListState.animateScrollToItem(idx + offset)
                    }
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 1. Top Segmented View Switcher
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    val modes = TimelineViewMode.entries
                    modes.forEachIndexed { index, mode ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = modes.size
                            ),
                            onClick = { onSelectViewMode(mode) },
                            selected = state.viewMode == mode,
                            icon = {},
                            label = {
                                Text(
                                    text = mode.shortLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }

                if (showSearchBar) {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = { Text("Filter by title, episode block, organization, Saga, 4K UHD, or Earth...") },
                        singleLine = true,
                        trailingIcon = {
                            if (state.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchQueryChange("") }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear Search")
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // 2. Organization Quick-Jump & Isolation Strip
                if (state.organizationSummaries.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = state.selectedOrganization == null,
                            onClick = { onSelectOrganization(null) },
                            label = {
                                Text(
                                    text = "All Orgs (${state.totalCatalogCount})",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        )
                        state.organizationSummaries.forEach { summary ->
                            val org = summary.organization
                            val accent = org.badgeColor()
                            val isSelected = state.selectedOrganization == org
                            FilterChip(
                                selected = isSelected,
                                onClick = { onSelectOrganization(org) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = accent.copy(alpha = 0.22f),
                                    selectedLabelColor = accent
                                ),
                                label = {
                                    Text(
                                        text = "${org.shortBadge} (${summary.watchedCount}/${summary.totalCount})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            )
                        }
                    }
                }

                // 3. Layout & Filter Controls Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!isEarthMode) {
                        FilterChip(
                            selected = state.sectionedByOrganization,
                            onClick = { onToggleSectionedByOrganization(!state.sectionedByOrganization) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.ViewAgenda,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = if (state.sectionedByOrganization) {
                                        "Org Sections: ON"
                                    } else {
                                        "Interleaved Order"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        )
                    }

                    if (isSectionedMode && state.groupedByOrganization.size > 1) {
                        AssistChip(
                            onClick = {
                                val nextState = !anyOrgExpanded
                                MarvelOrganization.entries.forEach { expandedOrgs[it] = nextState }
                                persistCurrentOpenOrgs()
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (anyOrgExpanded) Icons.Default.UnfoldLess else Icons.Default.UnfoldMore,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = if (anyOrgExpanded) "Collapse All" else "Expand All",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        )
                    } else if (isEarthMode && state.groupedByEarth.size > 1) {
                        AssistChip(
                            onClick = {
                                val nextState = !anyEarthExpanded
                                EarthId.entries.forEach { expandedEarths[it] = nextState }
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (anyEarthExpanded) Icons.Default.UnfoldLess else Icons.Default.UnfoldMore,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = if (anyEarthExpanded) "Collapse All" else "Expand All",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        )
                    }

                    FilterChip(
                        selected = showEraStripManual || state.selectedEra != null || state.viewMode == TimelineViewMode.STRICT_CHRONOLOGICAL,
                        onClick = {
                            if (state.selectedEra != null) {
                                onSelectEra(null)
                            } else {
                                showEraStripManual = !showEraStripManual
                            }
                        },
                        label = {
                            Text(
                                text = state.selectedEra?.shortChipLabel ?: "Eras",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    )

                    QuickFilterMode.entries.forEach { filter ->
                        FilterChip(
                            selected = state.filterMode == filter,
                            onClick = { onSelectFilterMode(filter) },
                            label = {
                                val text = if (filter == QuickFilterMode.AUTO_PLACED && state.unconfirmedAutoPlacedCount > 0) {
                                    "${filter.label} (${state.unconfirmedAutoPlacedCount})"
                                } else {
                                    filter.label
                                }
                                Text(text, style = MaterialTheme.typography.labelSmall)
                            }
                        )
                    }

                    // Wave 8 #3: Kid-Safe Family Mode toggle hiding R & TV-MA entries
                    FilterChip(
                        selected = state.kidSafeFamilyMode,
                        onClick = { onToggleKidSafeFamilyMode(!state.kidSafeFamilyMode) },
                        leadingIcon = {
                            Icon(
                                Icons.Default.ChildCare,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        },
                        label = {
                            Text(
                                text = if (state.kidSafeFamilyMode) "Family ≤PG-13: ON" else "Family Filter",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    )

                    FilterChip(
                        selected = state.includeExpandedLegacyLayer,
                        onClick = { onToggleExpandedLegacyLayer(!state.includeExpandedLegacyLayer) },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Layers,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        },
                        label = {
                            Text(
                                text = if (state.includeExpandedLegacyLayer) "Legacy + SSU: ON" else "Core Only",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    )

                    // Wave 10 #6: Custom Fan-Edit / Web-Series Entry Creator
                    AssistChip(
                        onClick = { showCustomEntryCreator = true },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Add,
                                contentDescription = "Add Custom Fan-Edit or Web-Series",
                                modifier = Modifier.size(15.dp)
                            )
                        },
                        label = {
                            Text("Custom Entry", style = MaterialTheme.typography.labelSmall)
                        }
                    )
                }

                // 4. Collapsible Historical Era Jump Bar
                if (showEraStripManual || state.selectedEra != null || state.viewMode == TimelineViewMode.STRICT_CHRONOLOGICAL) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = state.selectedEra == null,
                            onClick = { onSelectEra(null) },
                            label = { Text("All Eras", style = MaterialTheme.typography.labelSmall) }
                        )
                        McuHistoricalEra.entries.forEach { era ->
                            FilterChip(
                                selected = state.selectedEra == era,
                                onClick = { onSelectEra(era) },
                                label = {
                                    Text(
                                        text = era.shortChipLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (state.selectedEra == era) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            )
                        }
                    }
                }

                state.statusBannerMessage?.let { banner ->
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = banner,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = onDismissBanner,
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Dismiss",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            PullToRefreshBox(
                isRefreshing = state.isRefreshing,
                onRefresh = onPullToRefresh,
                modifier = Modifier.fillMaxSize()
            ) {
                when {
                    isEarthMode -> ByEarthGroupedList(
                        listState = earthListState,
                        currentlyWatching = state.currentlyWatchingEntries,
                        expandCurrentlyWatching = expandCurrentlyWatchingShelf,
                        onToggleCurrentlyWatching = { expandCurrentlyWatchingShelf = !expandCurrentlyWatchingShelf },
                        groupedEntries = state.groupedByEarth,
                        expandedEarths = expandedEarths,
                        swipeEnabled = state.swipeActionsEnabled,
                        onToggleEarthExpanded = { earth ->
                            expandedEarths[earth] = !(expandedEarths[earth] ?: false)
                        },
                        onRequestBatchCatchUp = { title, ids ->
                            pendingBatchCatchUp = PendingBatchCatchUp(title, ids)
                        },
                        onCardClick = onOpenWatchLog,
                        onToggleWatched = onToggleWatched,
                        onIncrementEpisode = onIncrementEpisode,
                        onConfirmAutoPlacement = onConfirmAutoPlacement
                    )

                    isSectionedMode -> ByOrganizationSectionedList(
                        listState = orgListState,
                        currentlyWatching = state.currentlyWatchingEntries,
                        expandCurrentlyWatching = expandCurrentlyWatchingShelf,
                        onToggleCurrentlyWatching = { expandCurrentlyWatchingShelf = !expandCurrentlyWatchingShelf },
                        groupedByOrganization = state.groupedByOrganization,
                        expandedOrgs = expandedOrgs,
                        swipeEnabled = state.swipeActionsEnabled,
                        onToggleOrgExpanded = { org ->
                            expandedOrgs[org] = !(expandedOrgs[org] ?: false)
                            persistCurrentOpenOrgs()
                        },
                        onRequestBatchCatchUp = { title, ids ->
                            pendingBatchCatchUp = PendingBatchCatchUp(title, ids)
                        },
                        onCardClick = onOpenWatchLog,
                        onToggleWatched = onToggleWatched,
                        onIncrementEpisode = onIncrementEpisode,
                        onConfirmAutoPlacement = onConfirmAutoPlacement
                    )

                    else -> ReorderableTimelineLazyList(
                        listState = flatListState,
                        currentlyWatching = state.currentlyWatchingEntries,
                        expandCurrentlyWatching = expandCurrentlyWatchingShelf,
                        onToggleCurrentlyWatching = { expandCurrentlyWatchingShelf = !expandCurrentlyWatchingShelf },
                        entries = state.orderedEntries,
                        isDragEnabled = state.isDragReorderSupported,
                        swipeEnabled = state.swipeActionsEnabled && !state.isDragReorderSupported,
                        onCommitReorder = onCommitReorder,
                        onCardClick = onOpenWatchLog,
                        onToggleWatched = onToggleWatched,
                        onIncrementEpisode = onIncrementEpisode,
                        onConfirmAutoPlacement = onConfirmAutoPlacement
                    )
                }
            }
        }

        // Wave 1 #1: 1-Tap "Jump to Up Next" Floating Action Pill
        state.upNextEntry?.let { upNext ->
            ExtendedFloatingActionButton(
                onClick = { jumpToUpNext() },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                icon = {
                    Icon(
                        imageVector = Icons.Default.ArrowDownward,
                        contentDescription = "Jump to Up Next"
                    )
                },
                text = {
                    Text(
                        text = "Up Next: ${upNext.catalog.title}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 14.dp)
            )
        }
    }

    // Wave 1 #2: Batch Mark-Watched Confirmation Dialog
    pendingBatchCatchUp?.let { batch ->
        AlertDialog(
            onDismissRequest = { pendingBatchCatchUp = null },
            title = {
                Text(
                    text = "Mark ${batch.unwatchedTmdbIds.size} Blocks Watched?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "This marks all ${batch.unwatchedTmdbIds.size} remaining unwatched blocks in \"${batch.sectionTitle}\" as watched today. Existing ratings, tags, and continuity notes are preserved, and you can undo immediately."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onBatchMarkWatched(batch.unwatchedTmdbIds, batch.sectionTitle)
                        pendingBatchCatchUp = null
                    }
                ) {
                    Text("Mark All Watched")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingBatchCatchUp = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Wave 10 #6: Custom Fan-Edit / Web-Series Entry Creator Dialog
    if (showCustomEntryCreator) {
        CustomCatalogEntryDialog(
            defaultSortKey = (state.upNextEntry?.effectiveNarrativeSortKey ?: 100.0) - 0.1,
            onDismiss = { showCustomEntryCreator = false },
            onConfirm = { customEntity ->
                onCreateCustomEntry(customEntity)
                showCustomEntryCreator = false
            }
        )
    }
}

/**
 * Wave 2 #1, #4, #6 & #7: Collapsible "Currently Watching" Active Shelf surfacing in-progress TV
 * blocks with exact next episode title, per-episode remaining minutes, crossover tie-in callout,
 * 1-tap native streamer launch, and 1-tap `+1 Ep` logging.
 */
@Composable
private fun CurrentlyWatchingShelfCard(
    entries: List<TimelineEntryRelation>,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onOpenEntry: (TimelineEntryRelation) -> Unit,
    onIncrementEpisode: (String) -> Unit
) {
    if (entries.isEmpty()) return
    val context = androidx.compose.ui.platform.LocalContext.current

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f),
                RoundedCornerShape(16.dp)
            )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.PlayCircleOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Currently Watching (${entries.size} Active Series)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Collapse Currently Watching" else "Expand Currently Watching",
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }

            if (expanded) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    entries.forEach { item ->
                        val nextMeta = item.nextUnwatchedEpisodeMeta
                        val remMins = item.remainingRuntimeMinutes
                        val remLabel = if (remMins >= 60) {
                            "${remMins / 60}h ${remMins % 60}m left"
                        } else {
                            "${remMins}m left"
                        }
                        val isNextCrossover = nextMeta?.second?.pacingTag ==
                            com.multiverse.continuity.data.repository.EpisodePacingTag.CROSSOVER_TIE_IN

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .width(278.dp)
                                .clickable { onOpenEntry(item) }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                MultiversePosterThumbnail(
                                    catalog = item.catalog,
                                    modifier = Modifier
                                        .width(44.dp)
                                        .height(66.dp)
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = item.catalog.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (nextMeta != null) {
                                            "Next: Ep ${nextMeta.first} • ${nextMeta.second.title}"
                                        } else {
                                            "Ep ${item.effectiveWatchedEpisodes}/${item.totalEpisodes}"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "${item.effectiveWatchedEpisodes}/${item.totalEpisodes} • $remLabel",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary,
                                            maxLines = 1
                                        )
                                        if (isNextCrossover) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                                shape = RoundedCornerShape(4.dp)
                                            ) {
                                                Text(
                                                    text = "⚡ Crossover",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                    LinearProgressIndicator(
                                        progress = { item.episodeProgressFraction },
                                        color = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(4.dp)
                                    )
                                }
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    IconButton(
                                        onClick = { onIncrementEpisode(item.catalog.tmdbId) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.AddCircleOutline,
                                            contentDescription = "+1 Episode for ${item.catalog.title}",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            com.multiverse.continuity.ui.components.StreamerDeepLinker
                                                .launchForCatalog(context, item.catalog)
                                        },
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.OpenInNew,
                                            contentDescription = "Open ${item.catalog.title} in Streamer",
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ByOrganizationSectionedList(
    listState: LazyListState,
    currentlyWatching: List<TimelineEntryRelation>,
    expandCurrentlyWatching: Boolean,
    onToggleCurrentlyWatching: () -> Unit,
    groupedByOrganization: Map<MarvelOrganization, List<TimelineEntryRelation>>,
    expandedOrgs: Map<MarvelOrganization, Boolean>,
    swipeEnabled: Boolean,
    onToggleOrgExpanded: (MarvelOrganization) -> Unit,
    onRequestBatchCatchUp: (String, List<String>) -> Unit,
    onCardClick: (TimelineEntryRelation) -> Unit,
    onToggleWatched: (String, Boolean) -> Unit,
    onIncrementEpisode: (String) -> Unit,
    onConfirmAutoPlacement: (String) -> Unit
) {
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 82.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (currentlyWatching.isNotEmpty()) {
            item(key = "currently_watching_shelf") {
                CurrentlyWatchingShelfCard(
                    entries = currentlyWatching,
                    expanded = expandCurrentlyWatching,
                    onToggleExpand = onToggleCurrentlyWatching,
                    onOpenEntry = onCardClick,
                    onIncrementEpisode = onIncrementEpisode
                )
            }
        }

        groupedByOrganization.forEach { (org, orgItems) ->
            val isExpanded = expandedOrgs[org] ?: false
            val watchedCount = orgItems.count { it.isWatched }
            val totalCount = orgItems.size
            val unwatchedIds = orgItems.filter { !it.isWatched }.map { it.catalog.tmdbId }
            val accent = org.badgeColor()

            item(key = "org_section_${org.name}") {
                CollapsibleSectionHeaderCard(
                    title = org.displayName,
                    subtitle = org.subtitle,
                    watchedCount = watchedCount,
                    totalCount = totalCount,
                    accentColor = accent,
                    isExpanded = isExpanded,
                    onBatchMarkSection = if (unwatchedIds.isNotEmpty()) {
                        { onRequestBatchCatchUp(org.displayName, unwatchedIds) }
                    } else null,
                    onClick = { onToggleOrgExpanded(org) }
                )
            }

            if (isExpanded) {
                itemsIndexed(
                    items = orgItems,
                    key = { _, entry -> "org_item_${entry.catalog.tmdbId}" }
                ) { idx, entry ->
                    SwipeableTimelineEntryWrapper(
                        enabled = swipeEnabled,
                        entry = entry,
                        onSwipeQuickProgress = {
                            if (entry.isTvMultiEpisode && !entry.isWatched) {
                                onIncrementEpisode(entry.catalog.tmdbId)
                            } else {
                                onToggleWatched(entry.catalog.tmdbId, !entry.isWatched)
                            }
                        },
                        onSwipeOpenSheet = { onCardClick(entry) }
                    ) {
                        TimelineEntryCard(
                            positionNumber = idx + 1,
                            entry = entry,
                            showOrganizationBadge = false,
                            isDragEnabled = false,
                            isHighlightedDropTarget = false,
                            onCardClick = { onCardClick(entry) },
                            onToggleWatched = { onToggleWatched(entry.catalog.tmdbId, !entry.isWatched) },
                            onIncrementEpisode = { onIncrementEpisode(entry.catalog.tmdbId) },
                            onConfirmAutoPlacement = { onConfirmAutoPlacement(entry.catalog.tmdbId) },
                            onStepMoveUp = null,
                            onStepMoveDown = null,
                            dragHandleModifier = Modifier,
                            modifier = Modifier.padding(start = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CollapsibleSectionHeaderCard(
    title: String,
    subtitle: String,
    watchedCount: Int,
    totalCount: Int,
    accentColor: Color,
    isExpanded: Boolean,
    onBatchMarkSection: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    val progress = if (totalCount == 0) 0f else (watchedCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f)
    val pct = (progress * 100f).roundToInt()

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isExpanded) {
                MaterialTheme.colorScheme.surfaceContainerHigh
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (isExpanded) 1.5.dp else 1.dp,
                color = accentColor.copy(alpha = if (isExpanded) 0.55f else 0.25f),
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = "$title section, $watchedCount of $totalCount watched, $pct percent complete"
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .background(accentColor)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = accentColor
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (onBatchMarkSection != null && isExpanded) {
                            IconButton(
                                onClick = onBatchMarkSection,
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DoneAll,
                                    contentDescription = "Mark entire $title section watched",
                                    tint = accentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Surface(
                            color = accentColor.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "$watchedCount/$totalCount • $pct%",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = accentColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (isExpanded) "Collapse section" else "Expand section",
                            tint = accentColor
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = { progress },
                    color = accentColor,
                    trackColor = accentColor.copy(alpha = 0.15f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                )
            }
        }
    }
}

@Composable
private fun ReorderableTimelineLazyList(
    listState: LazyListState,
    currentlyWatching: List<TimelineEntryRelation>,
    expandCurrentlyWatching: Boolean,
    onToggleCurrentlyWatching: () -> Unit,
    entries: List<TimelineEntryRelation>,
    isDragEnabled: Boolean,
    swipeEnabled: Boolean,
    onCommitReorder: (fromIndex: Int, toIndex: Int) -> Unit,
    onCardClick: (TimelineEntryRelation) -> Unit,
    onToggleWatched: (String, Boolean) -> Unit,
    onIncrementEpisode: (String) -> Unit,
    onConfirmAutoPlacement: (String) -> Unit
) {
    var draggedIndex by remember { mutableIntStateOf(-1) }
    var targetIndex by remember { mutableIntStateOf(-1) }
    var draggedOffsetY by remember { mutableFloatStateOf(0f) }
    val shelfOffset = if (currentlyWatching.isNotEmpty()) 1 else 0

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 82.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (currentlyWatching.isNotEmpty()) {
            item(key = "currently_watching_flat_shelf") {
                CurrentlyWatchingShelfCard(
                    entries = currentlyWatching,
                    expanded = expandCurrentlyWatching,
                    onToggleExpand = onToggleCurrentlyWatching,
                    onOpenEntry = onCardClick,
                    onIncrementEpisode = onIncrementEpisode
                )
            }
        }

        itemsIndexed(
            items = entries,
            key = { _, item -> item.catalog.tmdbId }
        ) { index, entry ->
            val isBeingDragged = index == draggedIndex
            val isDropTarget = draggedIndex != -1 && index == targetIndex && index != draggedIndex
            val currentOrg = MarvelOrganization.fromCatalog(entry.catalog)
            val prevOrg = entries.getOrNull(index - 1)?.let { MarvelOrganization.fromCatalog(it.catalog) }
            val showOrgTransitionDivider = !isDragEnabled && currentOrg != prevOrg

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (showOrgTransitionDivider) {
                    val orgColor = currentOrg.badgeColor()
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = if (index > 0) 6.dp else 0.dp, start = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(orgColor)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = currentOrg.displayName.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = orgColor
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .zIndex(if (isBeingDragged) 10f else 0f)
                        .graphicsLayer {
                            translationY = if (isBeingDragged) draggedOffsetY else 0f
                            scaleX = if (isBeingDragged) 1.02f else 1f
                            scaleY = if (isBeingDragged) 1.02f else 1f
                        }
                ) {
                    SwipeableTimelineEntryWrapper(
                        enabled = swipeEnabled,
                        entry = entry,
                        onSwipeQuickProgress = {
                            if (entry.isTvMultiEpisode && !entry.isWatched) {
                                onIncrementEpisode(entry.catalog.tmdbId)
                            } else {
                                onToggleWatched(entry.catalog.tmdbId, !entry.isWatched)
                            }
                        },
                        onSwipeOpenSheet = { onCardClick(entry) }
                    ) {
                        TimelineEntryCard(
                            positionNumber = index + 1,
                            entry = entry,
                            showOrganizationBadge = true,
                            isDragEnabled = isDragEnabled,
                            isHighlightedDropTarget = isDropTarget,
                            onCardClick = { onCardClick(entry) },
                            onToggleWatched = { onToggleWatched(entry.catalog.tmdbId, !entry.isWatched) },
                            onIncrementEpisode = { onIncrementEpisode(entry.catalog.tmdbId) },
                            onConfirmAutoPlacement = { onConfirmAutoPlacement(entry.catalog.tmdbId) },
                            onStepMoveUp = if (isDragEnabled && index > 0) {
                                { onCommitReorder(index, index - 1) }
                            } else null,
                            onStepMoveDown = if (isDragEnabled && index < entries.lastIndex) {
                                { onCommitReorder(index, index + 1) }
                            } else null,
                            dragHandleModifier = if (isDragEnabled) {
                                Modifier.pointerInput(entries.size, index, shelfOffset) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = {
                                            draggedIndex = index
                                            targetIndex = index
                                            draggedOffsetY = 0f
                                        },
                                        onDragCancel = {
                                            draggedIndex = -1
                                            targetIndex = -1
                                            draggedOffsetY = 0f
                                        },
                                        onDragEnd = {
                                            val from = draggedIndex
                                            val to = targetIndex
                                            draggedIndex = -1
                                            targetIndex = -1
                                            draggedOffsetY = 0f
                                            if (from != -1 && to != -1 && from != to) {
                                                onCommitReorder(from, to)
                                            }
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            draggedOffsetY += dragAmount.y
                                            val visibleItems = listState.layoutInfo.visibleItemsInfo
                                            val currentInfo = visibleItems.firstOrNull {
                                                it.index == draggedIndex + shelfOffset
                                            }
                                            if (currentInfo != null) {
                                                val draggedCenterY = currentInfo.offset +
                                                    (currentInfo.size / 2f) + draggedOffsetY
                                                val hovered = visibleItems.firstOrNull { candidate ->
                                                    candidate.index >= shelfOffset &&
                                                        draggedCenterY >= candidate.offset &&
                                                        draggedCenterY <= (candidate.offset + candidate.size)
                                                }
                                                if (hovered != null) {
                                                    targetIndex = (hovered.index - shelfOffset)
                                                        .coerceIn(0, entries.lastIndex)
                                                }
                                            }
                                        }
                                    )
                                }
                            } else Modifier
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ByEarthGroupedList(
    listState: LazyListState,
    currentlyWatching: List<TimelineEntryRelation>,
    expandCurrentlyWatching: Boolean,
    onToggleCurrentlyWatching: () -> Unit,
    groupedEntries: Map<EarthId, List<TimelineEntryRelation>>,
    expandedEarths: Map<EarthId, Boolean>,
    swipeEnabled: Boolean,
    onToggleEarthExpanded: (EarthId) -> Unit,
    onRequestBatchCatchUp: (String, List<String>) -> Unit,
    onCardClick: (TimelineEntryRelation) -> Unit,
    onToggleWatched: (String, Boolean) -> Unit,
    onIncrementEpisode: (String) -> Unit,
    onConfirmAutoPlacement: (String) -> Unit
) {
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 82.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (currentlyWatching.isNotEmpty()) {
            item(key = "currently_watching_earth_shelf") {
                CurrentlyWatchingShelfCard(
                    entries = currentlyWatching,
                    expanded = expandCurrentlyWatching,
                    onToggleExpand = onToggleCurrentlyWatching,
                    onOpenEntry = onCardClick,
                    onIncrementEpisode = onIncrementEpisode
                )
            }
        }

        groupedEntries.forEach { (earth, earthItems) ->
            val isExpanded = expandedEarths[earth] ?: false
            val watchedCount = earthItems.count { it.isWatched }
            val unwatchedIds = earthItems.filter { !it.isWatched }.map { it.catalog.tmdbId }

            item(key = "header_${earth.name}") {
                CollapsibleSectionHeaderCard(
                    title = earth.canonicalName,
                    subtitle = earth.subtitle,
                    watchedCount = watchedCount,
                    totalCount = earthItems.size,
                    accentColor = earth.badgeColor(),
                    isExpanded = isExpanded,
                    onBatchMarkSection = if (unwatchedIds.isNotEmpty()) {
                        { onRequestBatchCatchUp(earth.canonicalName, unwatchedIds) }
                    } else null,
                    onClick = { onToggleEarthExpanded(earth) }
                )
            }

            if (isExpanded) {
                items(
                    items = earthItems,
                    key = { "earth_item_${it.catalog.tmdbId}" }
                ) { entry ->
                    SwipeableTimelineEntryWrapper(
                        enabled = swipeEnabled,
                        entry = entry,
                        onSwipeQuickProgress = {
                            if (entry.isTvMultiEpisode && !entry.isWatched) {
                                onIncrementEpisode(entry.catalog.tmdbId)
                            } else {
                                onToggleWatched(entry.catalog.tmdbId, !entry.isWatched)
                            }
                        },
                        onSwipeOpenSheet = { onCardClick(entry) }
                    ) {
                        TimelineEntryCard(
                            positionNumber = null,
                            entry = entry,
                            showOrganizationBadge = true,
                            isDragEnabled = false,
                            isHighlightedDropTarget = false,
                            onCardClick = { onCardClick(entry) },
                            onToggleWatched = { onToggleWatched(entry.catalog.tmdbId, !entry.isWatched) },
                            onIncrementEpisode = { onIncrementEpisode(entry.catalog.tmdbId) },
                            onConfirmAutoPlacement = { onConfirmAutoPlacement(entry.catalog.tmdbId) },
                            onStepMoveUp = null,
                            onStepMoveDown = null,
                            dragHandleModifier = Modifier,
                            modifier = Modifier.padding(start = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Wave 1 #6: Non-destructive quick-swipe wrapper:
 * - Swipe Right (StartToEnd): Haptic `+1 Ep` (on active multi-episode TV) or toggle `✓ Watched`
 * - Swipe Left (EndToStart): Haptic open WatchLogBottomSheet
 * Always returns `false` from `confirmValueChange` so the card snaps cleanly back into place.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableTimelineEntryWrapper(
    enabled: Boolean,
    entry: TimelineEntryRelation,
    onSwipeQuickProgress: () -> Unit,
    onSwipeOpenSheet: () -> Unit,
    content: @Composable () -> Unit
) {
    if (!enabled) {
        content()
        return
    }
    val haptic = LocalHapticFeedback.current
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { targetValue ->
            when (targetValue) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSwipeQuickProgress()
                    false
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSwipeOpenSheet()
                    false
                }
                SwipeToDismissBoxValue.Settled -> false
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        backgroundContent = {
            val direction = dismissState.dismissDirection
            val bgColor = when (direction) {
                SwipeToDismissBoxValue.StartToEnd -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                SwipeToDismissBoxValue.EndToStart -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                SwipeToDismissBoxValue.Settled -> Color.Transparent
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(bgColor)
                    .padding(horizontal = 20.dp),
                contentAlignment = when (direction) {
                    SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
                    else -> Alignment.CenterEnd
                }
            ) {
                when (direction) {
                    SwipeToDismissBoxValue.StartToEnd -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (entry.isTvMultiEpisode && !entry.isWatched) "+1 Episode" else if (entry.isWatched) "Unmark" else "Mark Watched",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    SwipeToDismissBoxValue.EndToStart -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Log & Details",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Default.EditNote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                    SwipeToDismissBoxValue.Settled -> Unit
                }
            }
        }
    ) {
        content()
    }
}

@Composable
private fun TimelineEntryCard(
    positionNumber: Int?,
    entry: TimelineEntryRelation,
    showOrganizationBadge: Boolean,
    isDragEnabled: Boolean,
    isHighlightedDropTarget: Boolean,
    onCardClick: () -> Unit,
    onToggleWatched: () -> Unit,
    onIncrementEpisode: () -> Unit,
    onConfirmAutoPlacement: () -> Unit,
    onStepMoveUp: (() -> Unit)?,
    onStepMoveDown: (() -> Unit)?,
    dragHandleModifier: Modifier,
    modifier: Modifier = Modifier
) {
    val earthAccent = entry.catalog.earthId.badgeColor()
    val org = MarvelOrganization.fromCatalog(entry.catalog)
    val orgAccent = org.badgeColor()
    val contentRating = remember(entry.catalog.tmdbId, entry.catalog.contentRating) {
        ContentAdvisoryCatalog.ratingFor(entry.catalog)
    }

    val borderMod = if (isHighlightedDropTarget) {
        Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp))
    } else if (entry.showNewAutoPlacedBadge) {
        Modifier.border(1.5.dp, MaterialTheme.colorScheme.tertiary, RoundedCornerShape(16.dp))
    } else {
        Modifier
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        modifier = modifier
            .fillMaxWidth()
            .then(borderMod)
            .clickable(onClick = onCardClick)
            .semantics {
                contentDescription = "${entry.catalog.title}, ${entry.catalog.earthId.canonicalName}, " +
                    (if (entry.isWatched) "Watched" else "Unwatched") +
                    ", Rated $contentRating"
            }
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            if (entry.showNewAutoPlacedBadge) {
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "New / ${entry.catalog.placementSource.badgeLabel}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                            TextButton(onClick = onConfirmAutoPlacement) {
                                Text("Confirm", fontWeight = FontWeight.Bold)
                            }
                        }
                        Text(
                            text = entry.catalog.placementReasoning,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                // Wave 1 #4: Stylized Offline Marvel Multiverse Emblem Poster Thumbnail
                MultiversePosterThumbnail(
                    catalog = entry.catalog,
                    modifier = Modifier
                        .width(64.dp)
                        .height(94.dp)
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (positionNumber != null) {
                            Text(
                                text = "#$positionNumber",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (showOrganizationBadge) {
                            Surface(
                                color = orgAccent.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = org.shortBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = orgAccent,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Surface(
                            color = earthAccent.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = entry.catalog.earthId.canonicalName,
                                style = MaterialTheme.typography.labelSmall,
                                color = earthAccent,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "${entry.catalog.inUniverseYearStart}",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = contentRating,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (contentRating == "R" || contentRating == "TV-MA") {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                        if (entry.isUserPinned) {
                            Icon(
                                imageVector = Icons.Default.PushPin,
                                contentDescription = "User Pinned",
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    Text(
                        text = entry.catalog.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (entry.catalog.episodeRangeLabel.isNotBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = entry.catalog.episodeRangeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        } else {
                            Text(
                                text = "${entry.catalog.mediaType.displayLabel} • ${entry.catalog.releaseDate?.take(4) ?: "TBA"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (entry.isTvMultiEpisode) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "Watched ${entry.effectiveWatchedEpisodes}/${entry.totalEpisodes}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        } else {
                            Text(
                                text = "${entry.catalog.runtimeMinutes}m",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (entry.catalog.postCreditsCount > 0) {
                            val checkedBoth = entry.watchState?.midCreditsWatched == true &&
                                (entry.catalog.postCreditsCount == 1 || entry.watchState?.postCreditsWatched == true)
                            Surface(
                                color = if (checkedBoth) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MovieFilter,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = "${entry.catalog.postCreditsCount}",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                        }
                    }

                    if (entry.isTvMultiEpisode && entry.effectiveWatchedEpisodes in 1 until entry.totalEpisodes) {
                        LinearProgressIndicator(
                            progress = { entry.episodeProgressFraction },
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                        )
                    }

                    if (entry.catalog.crossoverHandoffNote.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = entry.catalog.crossoverHandoffNote,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary,
                                fontWeight = FontWeight.Medium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                    } else if (!entry.showNewAutoPlacedBadge) {
                        Text(
                            text = entry.catalog.placementReasoning,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    entry.watchState?.let { ws ->
                        val hasMeta = ws.personalRating != null ||
                            ws.watchedWithTags.isNotEmpty() ||
                            ws.rewatchCount > 0 ||
                            ws.ownedFormats.isNotEmpty() ||
                            ws.starredEpisodeNumbers.isNotEmpty()
                        if (hasMeta) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ws.personalRating?.let { rating ->
                                    AssistChip(
                                        onClick = onCardClick,
                                        label = { Text("${"%.1f".format(rating)}★") },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Default.Star,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp),
                                                tint = MaterialTheme.colorScheme.tertiary
                                            )
                                        },
                                        colors = AssistChipDefaults.assistChipColors()
                                    )
                                }
                                if (ws.rewatchCount > 0) {
                                    Text(
                                        text = "↻ ${ws.rewatchCount}×",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                }
                                if (ws.ownedFormats.isNotEmpty()) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Album,
                                                contentDescription = null,
                                                modifier = Modifier.size(11.dp),
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text(
                                                text = ws.ownedFormats.first(),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                }
                                if (ws.watchedWithTags.isNotEmpty()) {
                                    Text(
                                        text = ws.watchedWithTags.take(2).joinToString(" • "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Right column: Watched toggle, +1 Episode button, & Drag-to-reposition handle
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(onClick = onToggleWatched) {
                        Icon(
                            imageVector = if (entry.isWatched) {
                                Icons.Default.CheckCircle
                            } else {
                                Icons.Default.RadioButtonUnchecked
                            },
                            contentDescription = if (entry.isWatched) "Watched" else "Mark Watched",
                            tint = if (entry.isWatched) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }

                    if (entry.isTvMultiEpisode && !entry.isWatched) {
                        IconButton(
                            onClick = onIncrementEpisode,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddCircleOutline,
                                contentDescription = "+1 Episode",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    if (isDragEnabled) {
                        Box(
                            modifier = dragHandleModifier
                                .clip(RoundedCornerShape(8.dp))
                                .padding(6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.DragHandle,
                                contentDescription = "Long-press and drag to reposition (sets USER_PINNED)",
                                tint = Color.White.copy(alpha = 0.65f)
                            )
                        }
                        Row {
                            if (onStepMoveUp != null) {
                                IconButton(
                                    onClick = onStepMoveUp,
                                    modifier = Modifier.size(22.dp)
                                ) {
                                    Icon(
                                        Icons.Default.KeyboardArrowUp,
                                        contentDescription = "Pin One Slot Earlier",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            if (onStepMoveDown != null) {
                                IconButton(
                                    onClick = onStepMoveDown,
                                    modifier = Modifier.size(22.dp)
                                ) {
                                    Icon(
                                        Icons.Default.KeyboardArrowDown,
                                        contentDescription = "Pin One Slot Later",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Wave 10 #6: Power-user Custom Fan-Edit / Web-Series Entry Creator (`isCustomUserEntry = true`,
 * `placementSource = USER_PINNED`) so custom entries survive all future seed & TMDB syncs.
 */
@Composable
private fun CustomCatalogEntryDialog(
    defaultSortKey: Double,
    onDismiss: () -> Unit,
    onConfirm: (MediaCatalogEntity) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var selectedEarth by remember { mutableStateOf(EarthId.EARTH_616) }
    var selectedType by remember { mutableStateOf(MediaType.SHORT) }
    var yearInput by remember { mutableStateOf("2016") }
    var runtimeInput by remember { mutableStateOf("15") }
    var sortKeyInput by remember { mutableStateOf(String.format("%.2f", defaultSortKey)) }
    var reasoning by remember { mutableStateOf("Custom continuity entry (Fan-Edit / Webisode / Bonus Short)") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Add Custom Continuity Entry", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Add webisodes (e.g., WHIH Newsfront, DailyTheBugle.net) or custom fan-cuts. Pinned custom entries are protected from all future catalog syncs.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    placeholder = { Text("WHIH Newsfront: Season 1") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MediaType.entries.forEach { mt ->
                        FilterChip(
                            selected = selectedType == mt,
                            onClick = { selectedType = mt },
                            label = { Text(mt.displayLabel, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    EarthId.entries.forEach { earth ->
                        FilterChip(
                            selected = selectedEarth == earth,
                            onClick = { selectedEarth = earth },
                            label = { Text(earth.canonicalName, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = yearInput,
                        onValueChange = { yearInput = it },
                        label = { Text("In-Univ Year") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = runtimeInput,
                        onValueChange = { runtimeInput = it },
                        label = { Text("Runtime (m)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = sortKeyInput,
                        onValueChange = { sortKeyInput = it },
                        label = { Text("Sort Key") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = reasoning,
                    onValueChange = { reasoning = it },
                    label = { Text("Continuity Placement Note") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    if (cleanTitle.isNotEmpty()) {
                        val yr = yearInput.toIntOrNull() ?: 2026
                        val rt = runtimeInput.toIntOrNull()?.coerceAtLeast(1) ?: 15
                        val sk = sortKeyInput.toDoubleOrNull() ?: defaultSortKey
                        onConfirm(
                            MediaCatalogEntity(
                                tmdbId = "custom:${System.currentTimeMillis()}",
                                mediaType = selectedType,
                                title = cleanTitle,
                                posterUrl = null,
                                releaseDate = "$yr-01-01",
                                productionStudio = "Custom Continuity Entry",
                                earthId = selectedEarth,
                                inUniverseYearStart = yr,
                                chronologicalSortKey = sk,
                                narrativeMultiverseSortKey = sk,
                                placementSource = PlacementSource.USER_PINNED,
                                placementReasoning = reasoning.trim().ifBlank { "Custom user continuity entry" },
                                isPlacementConfirmed = true,
                                sagaName = "Custom Continuity",
                                runtimeMinutes = rt,
                                isCustomUserEntry = true
                            )
                        )
                    }
                },
                enabled = title.isNotBlank()
            ) {
                Text("Insert Entry")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
