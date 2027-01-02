package com.multiverse.continuity.ui.timeline

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.multiverse.continuity.ui.theme.agslCosmicLoomAccent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MovieFilter
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PauseCircleOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.PlusOne
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.multiverse.continuity.core.model.ContentAdvisoryCatalog
import com.multiverse.continuity.core.model.EarthId
import com.multiverse.continuity.core.model.FractionalSortCalculator
import com.multiverse.continuity.core.model.MarvelOrganization
import com.multiverse.continuity.core.model.McuHistoricalEra
import com.multiverse.continuity.core.model.MediaType
import com.multiverse.continuity.core.model.PlacementSource
import com.multiverse.continuity.core.model.TimelineViewMode
import com.multiverse.continuity.data.local.entity.CustomWatchlistEntity
import com.multiverse.continuity.data.local.entity.MediaCatalogEntity
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import com.multiverse.continuity.domain.continuity.AlternateCutAndBranchEngine
import com.multiverse.continuity.domain.continuity.EpisodeKeywordMatch
import com.multiverse.continuity.domain.continuity.MultiverseBranchLayer
import com.multiverse.continuity.domain.continuity.SmartQueueAndSearchEngine
import com.multiverse.continuity.domain.continuity.SnoozedQueueRule
import com.multiverse.continuity.domain.continuity.TimelineQuickViewPreset
import com.multiverse.continuity.domain.continuity.WholeSeriesProgressSummary
import com.multiverse.continuity.ui.components.MultiversePosterThumbnail
import com.multiverse.continuity.ui.components.StreamerDeepLinker
import com.multiverse.continuity.ui.theme.badgeColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.roundToInt

private data class PendingBatchCatchUp(
    val sectionTitle: String,
    val unwatchedTmdbIds: List<String>
)

private val PRIMARY_STATUS_FILTERS = listOf(
    QuickFilterMode.ALL,
    QuickFilterMode.UNWATCHED,
    QuickFilterMode.IN_PROGRESS,
    QuickFilterMode.WATCHED
)

private val SPECIAL_DRAWER_FILTERS = listOf(
    QuickFilterMode.EPISODE_SPLITS,
    QuickFilterMode.OWNED_MEDIA,
    QuickFilterMode.SNOOZED,
    QuickFilterMode.AUTO_PLACED,
    QuickFilterMode.PINNED
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun TimelineScreen(
    state: TimelineUiState,
    showSearchBar: Boolean,
    customWatchlists: List<CustomWatchlistEntity> = emptyList(),
    onSelectViewMode: (TimelineViewMode) -> Unit,
    onSelectFilterMode: (QuickFilterMode) -> Unit,
    onSelectOwnedFormatSubFilter: (OwnedFormatSubFilter) -> Unit = {},
    onToggleSectionedByOrganization: (Boolean) -> Unit,
    onSelectOrganization: (MarvelOrganization?) -> Unit,
    onSelectEra: (McuHistoricalEra?) -> Unit,
    onSelectEarth: (EarthId?) -> Unit = {},
    onApplyQuickViewPreset: (TimelineQuickViewPreset) -> Unit = {},
    onSaveQuickViewPreset: (String) -> Unit = {},
    onDeleteQuickViewPreset: (String) -> Unit = {},
    onAddSnoozeRule: (SnoozedQueueRule) -> Unit = {},
    onRemoveSnoozeRule: (String) -> Unit = {},
    onClearAllSnoozeRules: () -> Unit = {},
    onToggleOnDeckPin: (String) -> Unit = {},
    onMoveOnDeckItem: (String, Int) -> Unit = { _, _ -> },
    onPinBatchToOnDeck: (List<String>) -> Unit = {},
    onApplyMultiSelectBatch: (
        tmdbIds: List<String>,
        summaryLabel: String,
        markWatched: Boolean?,
        watchedDateOverride: String?,
        addWatchedWithTags: List<String>,
        addOwnedFormats: List<String>,
        targetWatchlistId: String?,
        newWatchlistName: String?
    ) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onSearchQueryChange: (String) -> Unit,
    onToggleExpandedLegacyLayer: (Boolean) -> Unit,
    onToggleMultiverseBranch: (MultiverseBranchLayer, Boolean) -> Unit = { _, _ -> },
    onResetMultiverseBranches: () -> Unit = {},
    onToggleKidSafeFamilyMode: (Boolean) -> Unit = {},
    onPersistExpandedOrganizations: (Set<MarvelOrganization>) -> Unit = {},
    onBatchMarkWatched: (List<String>, String) -> Unit = { _, _ -> },
    onCreateCustomEntry: (MediaCatalogEntity) -> Unit = {},
    onPullToRefresh: () -> Unit,
    onDismissBanner: () -> Unit,
    onOpenWatchLog: (TimelineEntryRelation) -> Unit,
    onOpenWatchLogWithEpisode: (TimelineEntryRelation, Int?) -> Unit = { entry, _ -> onOpenWatchLog(entry) },
    onOpenOmniSearch: (() -> Unit)? = null,
    onToggleWatched: (String, Boolean) -> Unit,
    onIncrementEpisode: (String) -> Unit,
    onConfirmAutoPlacement: (String) -> Unit,
    onCommitReorder: (Int, Int) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val orgListState = rememberLazyListState()
    val earthListState = rememberLazyListState()
    val flatListState = rememberLazyListState()

    var showFiltersSheet by remember { mutableStateOf(false) }
    var showQuickViewsStrip by remember { mutableStateOf(false) }
    var expandCurrentlyWatchingShelf by remember { mutableStateOf(true) }
    var expandOnDeckShelf by remember { mutableStateOf(true) }
    var pendingBatchCatchUp by remember { mutableStateOf<PendingBatchCatchUp?>(null) }
    var showCustomEntryCreator by remember { mutableStateOf(false) }
    var showUpNextSnoozeDialog by remember { mutableStateOf(false) }
    var isMultiSelectMode by remember { mutableStateOf(false) }
    var selectedBatchIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showMultiSelectBatchSheet by remember { mutableStateOf(false) }
    var showChronologyCutWorkshop by remember { mutableStateOf(false) }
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

    LaunchedEffect(state.selectedOrganization, state.selectedEra, state.selectedEarth, state.searchQuery, state.filterMode) {
        if (state.selectedOrganization != null) {
            expandedOrgs[state.selectedOrganization] = true
        } else if (
            state.searchQuery.isNotBlank() ||
            state.selectedEra != null ||
            state.selectedEarth != null ||
            state.filterMode in SPECIAL_DRAWER_FILTERS ||
            state.filterMode == QuickFilterMode.IN_PROGRESS
        ) {
            MarvelOrganization.entries.forEach { expandedOrgs[it] = true }
            EarthId.entries.forEach { expandedEarths[it] = true }
        }
    }

    val isEarthMode = state.viewMode == TimelineViewMode.BY_EARTH
    val isSectionedMode = !isEarthMode && state.sectionedByOrganization

    val anyOrgExpanded = state.groupedByOrganization.keys.any { expandedOrgs[it] == true }
    val anyEarthExpanded = state.groupedByEarth.keys.any { expandedEarths[it] == true }

    val spotlightUpNext = remember(
        state.upNextEntry,
        state.filterMode,
        state.searchQuery,
        state.selectedOrganization,
        state.selectedEra,
        state.selectedEarth
    ) {
        val isCleanDefaultFeed = (state.filterMode == QuickFilterMode.ALL || state.filterMode == QuickFilterMode.UNWATCHED) &&
            state.searchQuery.isBlank() &&
            state.selectedOrganization == null &&
            state.selectedEra == null &&
            state.selectedEarth == null
        if (isCleanDefaultFeed) state.upNextEntry else null
    }

    val visibleOnDeckEntries = remember(state.onDeckEntries, state.searchQuery) {
        if (state.searchQuery.isBlank()) state.onDeckEntries else emptyList()
    }

    val activeShelfSeries = remember(state.currentlyWatchingEntries, spotlightUpNext?.catalog?.tmdbId) {
        state.currentlyWatchingEntries.filter { it.catalog.tmdbId != spotlightUpNext?.catalog?.tmdbId }
    }

    val topHeaderItemCount = (if (spotlightUpNext != null) 1 else 0) +
        (if (visibleOnDeckEntries.isNotEmpty()) 1 else 0) +
        (if (activeShelfSeries.isNotEmpty()) 1 else 0)

    val activeDrawerFilterCount = remember(
        state.selectedOrganization,
        state.selectedEra,
        state.selectedEarth,
        state.filterMode,
        state.kidSafeFamilyMode,
        state.includeExpandedLegacyLayer,
        state.disabledMultiverseBranches,
        state.activeChronologyCutPack
    ) {
        var count = 0
        if (state.selectedOrganization != null) count++
        if (state.selectedEra != null) count++
        if (state.selectedEarth != null) count++
        if (state.filterMode in SPECIAL_DRAWER_FILTERS) count++
        if (state.kidSafeFamilyMode) count++
        if (!state.includeExpandedLegacyLayer) count++
        count += state.disabledMultiverseBranches.size
        if (state.activeChronologyCutPack != null) count++
        count
    }

    fun handleCardActivate(entry: TimelineEntryRelation, matchedEpisodeNum: Int?) {
        if (isMultiSelectMode) {
            val id = entry.catalog.tmdbId
            selectedBatchIds = if (id in selectedBatchIds) selectedBatchIds - id else selectedBatchIds + id
            if (selectedBatchIds.isEmpty()) isMultiSelectMode = false
        } else {
            onOpenWatchLogWithEpisode(entry, matchedEpisodeNum)
        }
    }

    fun handleCardLongPressSelect(entry: TimelineEntryRelation) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        isMultiSelectMode = true
        selectedBatchIds = selectedBatchIds + entry.catalog.tmdbId
    }

    fun jumpToUpNext() {
        val upNext = state.upNextEntry ?: return
        val targetId = upNext.catalog.tmdbId
        coroutineScope.launch {
            when {
                isEarthMode -> {
                    val targetEarth = upNext.catalog.earthId
                    expandedEarths[targetEarth] = true
                    delay(60)
                    var lazyIndex = topHeaderItemCount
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
                    var lazyIndex = topHeaderItemCount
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
                        flatListState.animateScrollToItem(idx + topHeaderItemCount)
                    }
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Calm, Focused 2-Row Timeline Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Row 1: Primary Sort Order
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
                        placeholder = { Text("Filter titles, episode names (\"Turn, Turn, Turn\"), notes...") },
                        singleLine = true,
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (onOpenOmniSearch != null) {
                                    TextButton(
                                        onClick = onOpenOmniSearch,
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                    ) {
                                        Text("All Tabs ↗", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                if (state.searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { onSearchQueryChange("") }) {
                                        Icon(Icons.Default.Close, contentDescription = "Clear Search")
                                    }
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Row 2: Filters + Quick Views Pill + 4 Clean Status Pills + Multi-Select & Expand/Collapse Icons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = activeDrawerFilterCount > 0 || showFiltersSheet,
                            onClick = { showFiltersSheet = true },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = if (activeDrawerFilterCount > 0) {
                                        "Filters ($activeDrawerFilterCount)"
                                    } else {
                                        "Filters"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        )

                        FilterChip(
                            selected = showQuickViewsStrip || state.activeQuickViewPresetId != null,
                            onClick = { showQuickViewsStrip = !showQuickViewsStrip },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Bookmarks,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                            },
                            label = {
                                val activePreset = state.quickViewPresets.firstOrNull { it.id == state.activeQuickViewPresetId }
                                Text(
                                    text = activePreset?.name ?: "Quick Views",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (activePreset != null) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        )

                        PRIMARY_STATUS_FILTERS.forEach { statusFilter ->
                            FilterChip(
                                selected = state.filterMode == statusFilter,
                                onClick = { onSelectFilterMode(statusFilter) },
                                label = {
                                    Text(
                                        text = statusFilter.label,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                isMultiSelectMode = !isMultiSelectMode
                                if (!isMultiSelectMode) selectedBatchIds = emptySet()
                            },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Checklist,
                                contentDescription = if (isMultiSelectMode) "Exit Multi-Select" else "Multi-Select Batch Mode",
                                tint = if (isMultiSelectMode) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        if ((isSectionedMode && state.groupedByOrganization.size > 1) ||
                            (isEarthMode && state.groupedByEarth.size > 1)
                        ) {
                            val anyOpen = if (isEarthMode) anyEarthExpanded else anyOrgExpanded
                            IconButton(
                                onClick = {
                                    if (isEarthMode) {
                                        val next = !anyEarthExpanded
                                        EarthId.entries.forEach { expandedEarths[it] = next }
                                    } else {
                                        val next = !anyOrgExpanded
                                        MarvelOrganization.entries.forEach { expandedOrgs[it] = next }
                                        persistCurrentOpenOrgs()
                                    }
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = if (anyOpen) Icons.Default.UnfoldLess else Icons.Default.UnfoldMore,
                                    contentDescription = if (anyOpen) "Collapse All Sections" else "Expand All Sections",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }

                // Wave 11 #2: Collapsible 1-Tap Quick View Presets Strip (Only visible when toggled open)
                if (showQuickViewsStrip) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        state.quickViewPresets.forEach { preset ->
                            val isSelected = state.activeQuickViewPresetId == preset.id
                            FilterChip(
                                selected = isSelected,
                                onClick = { onApplyQuickViewPreset(preset) },
                                label = {
                                    Text(
                                        text = preset.name,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            )
                        }
                        AssistChip(
                            onClick = { showFiltersSheet = true },
                            leadingIcon = {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                            },
                            label = { Text("Save / Edit", style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                // Dismissible Active-Filter Summary Strip (Only visible when secondary filters are active!)
                if (activeDrawerFilterCount > 0 || state.activeSnoozeRules.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        state.activeChronologyCutPack?.let { pack ->
                            InputChip(
                                selected = true,
                                onClick = { showChronologyCutWorkshop = true },
                                label = {
                                    Text(
                                        text = "${pack.badgeEmoji} ${pack.title} (.mctpack)",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            )
                        }
                        state.selectedOrganization?.let { org ->
                            InputChip(
                                selected = true,
                                onClick = { onSelectOrganization(null) },
                                label = { Text("${org.shortBadge} ✕", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                        state.selectedEra?.let { era ->
                            InputChip(
                                selected = true,
                                onClick = { onSelectEra(null) },
                                label = { Text("${era.shortChipLabel} ✕", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                        state.selectedEarth?.let { earth ->
                            InputChip(
                                selected = true,
                                onClick = { onSelectEarth(null) },
                                label = { Text("${earth.canonicalName} ✕", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                        if (state.filterMode in SPECIAL_DRAWER_FILTERS) {
                            InputChip(
                                selected = true,
                                onClick = { onSelectFilterMode(QuickFilterMode.ALL) },
                                label = { Text("${state.filterMode.label} ✕", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                        if (state.kidSafeFamilyMode) {
                            val hiddenNote = if (state.hiddenMatureCount > 0) " (${state.hiddenMatureCount} hidden)" else ""
                            InputChip(
                                selected = true,
                                onClick = { onToggleKidSafeFamilyMode(false) },
                                label = { Text("Family ≤PG-13$hiddenNote ✕", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                        if (!state.includeExpandedLegacyLayer) {
                            InputChip(
                                selected = true,
                                onClick = { onToggleExpandedLegacyLayer(true) },
                                label = { Text("Core MCU Only ✕", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                        if (state.activeSnoozeRules.isNotEmpty()) {
                            InputChip(
                                selected = state.filterMode == QuickFilterMode.SNOOZED,
                                onClick = { showFiltersSheet = true },
                                label = {
                                    Text(
                                        text = "⏸ ${state.activeSnoozeRules.size} Snoozed (${state.snoozedTmdbIds.size})",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            )
                        }
                    }
                }

                // Wave 10 #1: Secondary Collector Shelf Sub-Filter Strip (Only shown when Owned Disc/4K filter is active)
                if (state.filterMode == QuickFilterMode.OWNED_MEDIA) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OwnedFormatSubFilter.entries.forEach { sub ->
                            FilterChip(
                                selected = state.ownedFormatSubFilter == sub,
                                onClick = { onSelectOwnedFormatSubFilter(sub) },
                                label = { Text(sub.label, style = MaterialTheme.typography.labelSmall) }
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

                // Series II Wave 4 #7: Compact dismissible "On This Day in Your Multiverse" Watch Anniversary pill
                var dismissedAnniversaryBanner by rememberSaveable { mutableStateOf(false) }
                val leadAnniversary = state.watchAnniversaries.firstOrNull()
                if (leadAnniversary != null && !dismissedAnniversaryBanner && state.searchQuery.isBlank()) {
                    val starTag = leadAnniversary.personalRating?.let { " • ${"%.1f".format(it)}★" }.orEmpty()
                    val extraCount = if (state.watchAnniversaries.size > 1) {
                        " (+${state.watchAnniversaries.size - 1} more)"
                    } else {
                        ""
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.78f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenWatchLog(leadAnniversary.entry) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "🎉 ${leadAnniversary.milestoneLabel}: ${leadAnniversary.entry.catalog.title}$starTag$extraCount",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { dismissedAnniversaryBanner = true },
                                modifier = Modifier.size(22.dp)
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Dismiss Anniversary Banner",
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(15.dp)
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
                        spotlightUpNext = spotlightUpNext,
                        onDeckEntries = visibleOnDeckEntries,
                        expandOnDeck = expandOnDeckShelf,
                        onToggleOnDeckExpand = { expandOnDeckShelf = !expandOnDeckShelf },
                        onMoveOnDeckItem = onMoveOnDeckItem,
                        onUnpinOnDeckItem = onToggleOnDeckPin,
                        currentlyWatching = activeShelfSeries,
                        expandCurrentlyWatching = expandCurrentlyWatchingShelf,
                        onToggleCurrentlyWatching = { expandCurrentlyWatchingShelf = !expandCurrentlyWatchingShelf },
                        groupedEntries = state.groupedByEarth,
                        expandedEarths = expandedEarths,
                        swipeEnabled = state.swipeActionsEnabled && !isMultiSelectMode,
                        isMultiSelectMode = isMultiSelectMode,
                        selectedBatchIds = selectedBatchIds,
                        snoozedTmdbIds = state.snoozedTmdbIds,
                        wholeSeriesProgressBySeriesId = state.wholeSeriesProgressBySeriesId,
                        episodeMatchesByBlockId = state.episodeMatchesByBlockId,
                        onJumpToUpNextInList = ::jumpToUpNext,
                        onRequestSnoozeUpNext = { showUpNextSnoozeDialog = true },
                        onRequestBatchCatchUp = { title, ids ->
                            pendingBatchCatchUp = PendingBatchCatchUp(title, ids)
                        },
                        onToggleEarthExpanded = { earth ->
                            expandedEarths[earth] = !(expandedEarths[earth] ?: false)
                        },
                        onCardClick = ::handleCardActivate,
                        onCardLongClick = ::handleCardLongPressSelect,
                        onToggleWatched = onToggleWatched,
                        onIncrementEpisode = onIncrementEpisode,
                        onConfirmAutoPlacement = onConfirmAutoPlacement
                    )

                    isSectionedMode -> ByOrganizationSectionedList(
                        listState = orgListState,
                        spotlightUpNext = spotlightUpNext,
                        onDeckEntries = visibleOnDeckEntries,
                        expandOnDeck = expandOnDeckShelf,
                        onToggleOnDeckExpand = { expandOnDeckShelf = !expandOnDeckShelf },
                        onMoveOnDeckItem = onMoveOnDeckItem,
                        onUnpinOnDeckItem = onToggleOnDeckPin,
                        currentlyWatching = activeShelfSeries,
                        expandCurrentlyWatching = expandCurrentlyWatchingShelf,
                        onToggleCurrentlyWatching = { expandCurrentlyWatchingShelf = !expandCurrentlyWatchingShelf },
                        groupedByOrganization = state.groupedByOrganization,
                        expandedOrgs = expandedOrgs,
                        swipeEnabled = state.swipeActionsEnabled && !isMultiSelectMode,
                        isMultiSelectMode = isMultiSelectMode,
                        selectedBatchIds = selectedBatchIds,
                        snoozedTmdbIds = state.snoozedTmdbIds,
                        wholeSeriesProgressBySeriesId = state.wholeSeriesProgressBySeriesId,
                        episodeMatchesByBlockId = state.episodeMatchesByBlockId,
                        onJumpToUpNextInList = ::jumpToUpNext,
                        onRequestSnoozeUpNext = { showUpNextSnoozeDialog = true },
                        onToggleOrgExpanded = { org ->
                            expandedOrgs[org] = !(expandedOrgs[org] ?: false)
                            persistCurrentOpenOrgs()
                        },
                        onRequestBatchCatchUp = { title, ids ->
                            pendingBatchCatchUp = PendingBatchCatchUp(title, ids)
                        },
                        onCardClick = ::handleCardActivate,
                        onCardLongClick = ::handleCardLongPressSelect,
                        onToggleWatched = onToggleWatched,
                        onIncrementEpisode = onIncrementEpisode,
                        onConfirmAutoPlacement = onConfirmAutoPlacement
                    )

                    else -> ReorderableTimelineLazyList(
                        listState = flatListState,
                        spotlightUpNext = spotlightUpNext,
                        onDeckEntries = visibleOnDeckEntries,
                        expandOnDeck = expandOnDeckShelf,
                        onToggleOnDeckExpand = { expandOnDeckShelf = !expandOnDeckShelf },
                        onMoveOnDeckItem = onMoveOnDeckItem,
                        onUnpinOnDeckItem = onToggleOnDeckPin,
                        currentlyWatching = activeShelfSeries,
                        expandCurrentlyWatching = expandCurrentlyWatchingShelf,
                        onToggleCurrentlyWatching = { expandCurrentlyWatchingShelf = !expandCurrentlyWatchingShelf },
                        entries = state.orderedEntries,
                        isDragEnabled = state.isDragReorderSupported && !isMultiSelectMode,
                        swipeEnabled = state.swipeActionsEnabled && !state.isDragReorderSupported && !isMultiSelectMode,
                        isMultiSelectMode = isMultiSelectMode,
                        selectedBatchIds = selectedBatchIds,
                        snoozedTmdbIds = state.snoozedTmdbIds,
                        wholeSeriesProgressBySeriesId = state.wholeSeriesProgressBySeriesId,
                        episodeMatchesByBlockId = state.episodeMatchesByBlockId,
                        onJumpToUpNextInList = ::jumpToUpNext,
                        onRequestSnoozeUpNext = { showUpNextSnoozeDialog = true },
                        onCommitReorder = onCommitReorder,
                        onCardClick = ::handleCardActivate,
                        onCardLongClick = ::handleCardLongPressSelect,
                        onToggleWatched = onToggleWatched,
                        onIncrementEpisode = onIncrementEpisode,
                        onConfirmAutoPlacement = onConfirmAutoPlacement
                    )
                }
            }
        }

        // Wave 11 #5: Floating Multi-Select Batch Action Bar
        if (isMultiSelectMode) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                tonalElevation = 8.dp,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp)
                    .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(18.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                isMultiSelectMode = false
                                selectedBatchIds = emptySet()
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Cancel Multi-Select", modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${selectedBatchIds.size} selected",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(
                            onClick = {
                                val allVisible = state.orderedEntries.map { it.catalog.tmdbId }.toSet()
                                selectedBatchIds = if (selectedBatchIds.containsAll(allVisible)) {
                                    emptySet()
                                } else {
                                    selectedBatchIds + allVisible
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                        ) {
                            Text("All (${state.orderedEntries.size})", style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilledTonalButton(
                            onClick = {
                                val ids = selectedBatchIds.toList()
                                onApplyMultiSelectBatch(
                                    ids,
                                    "Marked watched",
                                    true,
                                    null,
                                    emptyList(),
                                    emptyList(),
                                    null,
                                    null
                                )
                                isMultiSelectMode = false
                                selectedBatchIds = emptySet()
                            },
                            enabled = selectedBatchIds.isNotEmpty(),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Watched", style = MaterialTheme.typography.labelMedium)
                        }
                        Button(
                            onClick = { showMultiSelectBatchSheet = true },
                            enabled = selectedBatchIds.isNotEmpty(),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text("Actions…", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        } else {
            // Show floating "Up Next" jump FAB only after scrolling down past the top spotlight card
            val activeScrollIndex = when {
                isEarthMode -> earthListState.firstVisibleItemIndex
                isSectionedMode -> orgListState.firstVisibleItemIndex
                else -> flatListState.firstVisibleItemIndex
            }
            val showFloatingJumpFab = state.upNextEntry != null && (spotlightUpNext == null || activeScrollIndex >= 2)
            if (showFloatingJumpFab) {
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
        }
    }

    // Categorized "Filters & View" Sheet with Quick Views, Earth Filter, and Active Snoozes
    if (showFiltersSheet) {
        TimelineFiltersBottomSheet(
            state = state,
            isEarthMode = isEarthMode,
            onDismiss = { showFiltersSheet = false },
            onToggleSectionedByOrganization = onToggleSectionedByOrganization,
            onSelectFilterMode = onSelectFilterMode,
            onSelectOrganization = onSelectOrganization,
            onSelectEra = onSelectEra,
            onSelectEarth = onSelectEarth,
            onApplyQuickViewPreset = onApplyQuickViewPreset,
            onSaveQuickViewPreset = onSaveQuickViewPreset,
            onDeleteQuickViewPreset = onDeleteQuickViewPreset,
            onRemoveSnoozeRule = onRemoveSnoozeRule,
            onClearAllSnoozeRules = onClearAllSnoozeRules,
            onToggleKidSafeFamilyMode = onToggleKidSafeFamilyMode,
            onToggleExpandedLegacyLayer = onToggleExpandedLegacyLayer,
            onToggleMultiverseBranch = onToggleMultiverseBranch,
            onResetAllFilters = {
                onSelectOrganization(null)
                onSelectEra(null)
                onSelectEarth(null)
                onSelectFilterMode(QuickFilterMode.ALL)
                onSelectOwnedFormatSubFilter(OwnedFormatSubFilter.ALL_OWNED)
                if (state.kidSafeFamilyMode) onToggleKidSafeFamilyMode(false)
                if (!state.includeExpandedLegacyLayer) onToggleExpandedLegacyLayer(true)
                if (state.disabledMultiverseBranches.isNotEmpty()) onResetMultiverseBranches()
            },
            onOpenCustomEntryCreator = {
                showFiltersSheet = false
                showCustomEntryCreator = true
            },
            onOpenChronologyWorkshop = {
                showFiltersSheet = false
                showChronologyCutWorkshop = true
            }
        )
    }

    if (showChronologyCutWorkshop) {
        ChronologyCutWorkshopSheet(
            currentVisibleOrderedEntries = state.orderedEntries,
            onDismiss = { showChronologyCutWorkshop = false }
        )
    }

    if (showMultiSelectBatchSheet && selectedBatchIds.isNotEmpty()) {
        MultiSelectBatchActionSheet(
            selectedIds = selectedBatchIds.toList(),
            customWatchlists = customWatchlists,
            onDismiss = { showMultiSelectBatchSheet = false },
            onPinToOnDeck = { ids ->
                onPinBatchToOnDeck(ids)
                showMultiSelectBatchSheet = false
                isMultiSelectMode = false
                selectedBatchIds = emptySet()
            },
            onApplyBatch = { summary, watched, dateOverride, tags, formats, wlId, newWlName ->
                onApplyMultiSelectBatch(
                    selectedBatchIds.toList(),
                    summary,
                    watched,
                    dateOverride,
                    tags,
                    formats,
                    wlId,
                    newWlName
                )
                showMultiSelectBatchSheet = false
                isMultiSelectMode = false
                selectedBatchIds = emptySet()
            }
        )
    }

    if (showUpNextSnoozeDialog && state.upNextEntry != null) {
        val upEntry = state.upNextEntry
        val entryOrg = MarvelOrganization.fromCatalog(upEntry.catalog)
        val seriesRule = SmartQueueAndSearchEngine.buildSeriesSnoozeRule(upEntry.catalog, 30)
        AlertDialog(
            onDismissRequest = { showUpNextSnoozeDialog = false },
            title = { Text("Snooze \"${upEntry.catalog.title}\"?", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Temporarily defer this block, whole series, or studio branch. Your Up Next card, Home Widgets, and Pixel Watch 4 advance immediately without marking anything watched.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FilledTonalButton(
                        onClick = {
                            onAddSnoozeRule(SmartQueueAndSearchEngine.buildEntrySnoozeRule(upEntry.catalog, 30))
                            showUpNextSnoozeDialog = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Snooze This Block (30 Days)")
                    }
                    if (seriesRule != null) {
                        FilledTonalButton(
                            onClick = {
                                onAddSnoozeRule(seriesRule)
                                showUpNextSnoozeDialog = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Snooze ${seriesRule.displayLabel}")
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            onAddSnoozeRule(SmartQueueAndSearchEngine.buildOrganizationSnoozeRule(entryOrg, 30))
                            showUpNextSnoozeDialog = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Defer ${entryOrg.shortBadge} Branch (30 Days)")
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showUpNextSnoozeDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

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

    if (showCustomEntryCreator) {
        CustomCatalogEntryDialog(
            activeEntries = state.activeEntries,
            defaultSortKey = (state.upNextEntry?.effectiveNarrativeSortKey ?: 100.0) - 0.1,
            onDismiss = { showCustomEntryCreator = false },
            onConfirm = { customEntity ->
                onCreateCustomEntry(customEntity)
                showCustomEntryCreator = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun TimelineFiltersBottomSheet(
    state: TimelineUiState,
    isEarthMode: Boolean,
    onDismiss: () -> Unit,
    onToggleSectionedByOrganization: (Boolean) -> Unit,
    onSelectFilterMode: (QuickFilterMode) -> Unit,
    onSelectOrganization: (MarvelOrganization?) -> Unit,
    onSelectEra: (McuHistoricalEra?) -> Unit,
    onSelectEarth: (EarthId?) -> Unit = {},
    onApplyQuickViewPreset: (TimelineQuickViewPreset) -> Unit = {},
    onSaveQuickViewPreset: (String) -> Unit = {},
    onDeleteQuickViewPreset: (String) -> Unit = {},
    onRemoveSnoozeRule: (String) -> Unit = {},
    onClearAllSnoozeRules: () -> Unit = {},
    onToggleKidSafeFamilyMode: (Boolean) -> Unit,
    onToggleExpandedLegacyLayer: (Boolean) -> Unit,
    onToggleMultiverseBranch: (MultiverseBranchLayer, Boolean) -> Unit = { _, _ -> },
    onOpenCustomEntryCreator: () -> Unit,
    onOpenChronologyWorkshop: () -> Unit = {},
    onResetAllFilters: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var newPresetName by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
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
                    text = "Timeline Filters & Quick Views",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = onResetAllFilters) {
                    Text("Reset All")
                }
            }

            // Wave 11 #2: Saved Filter & View Presets ("Quick Views")
            Text(
                text = "1-Tap Quick View Presets",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                state.quickViewPresets.forEach { preset ->
                    val isSelected = state.activeQuickViewPresetId == preset.id
                    if (preset.isBuiltIn) {
                        FilterChip(
                            selected = isSelected,
                            onClick = { onApplyQuickViewPreset(preset) },
                            label = { Text(preset.name, style = MaterialTheme.typography.labelSmall) }
                        )
                    } else {
                        InputChip(
                            selected = isSelected,
                            onClick = { onApplyQuickViewPreset(preset) },
                            label = { Text(preset.name, style = MaterialTheme.typography.labelSmall) },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Delete preset ${preset.name}",
                                    modifier = Modifier
                                        .size(15.dp)
                                        .clickable { onDeleteQuickViewPreset(preset.id) }
                                )
                            }
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = newPresetName,
                    onValueChange = { newPresetName = it },
                    placeholder = { Text("Save active view as preset...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                FilledTonalButton(
                    onClick = {
                        onSaveQuickViewPreset(newPresetName)
                        newPresetName = ""
                    },
                    enabled = newPresetName.isNotBlank()
                ) {
                    Text("Save")
                }
            }

            // Wave 11 #3: Active Snoozed Queue Rules Management (shown whenever snoozes exist)
            if (state.activeSnoozeRules.isNotEmpty()) {
                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Active Queue Snoozes (${state.activeSnoozeRules.size})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                    TextButton(onClick = onClearAllSnoozeRules) {
                        Text("Resume All")
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    state.activeSnoozeRules.forEach { rule ->
                        InputChip(
                            selected = true,
                            onClick = { onRemoveSnoozeRule(rule.ruleKey) },
                            label = {
                                Text("⏸ ${rule.displayLabel} • Resume ✕", style = MaterialTheme.typography.labelSmall)
                            }
                        )
                    }
                }
            }

            if (!isEarthMode) {
                HorizontalDivider()
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Group by Marvel Studio / Division",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (state.sectionedByOrganization) {
                                    "Collapsible Bento sections for MCU, ABC, Netflix, Fox & Sony"
                                } else {
                                    "Single continuous interleaved watch stream (supports drag-pinning)"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = state.sectionedByOrganization,
                            onCheckedChange = onToggleSectionedByOrganization
                        )
                    }
                }
            }

            HorizontalDivider()

            Text(
                text = "Marvel Studio / Division",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = state.selectedOrganization == null,
                    onClick = { onSelectOrganization(null) },
                    label = { Text("All Studios (${state.totalCatalogCount})") }
                )
                state.organizationSummaries.forEach { summary ->
                    val org = summary.organization
                    val accent = org.badgeColor()
                    val isSelected = state.selectedOrganization == org
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectOrganization(if (isSelected) null else org) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accent.copy(alpha = 0.22f),
                            selectedLabelColor = accent
                        ),
                        label = {
                            Text(
                                text = "${org.shortBadge} (${summary.watchedCount}/${summary.totalCount})",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    )
                }
            }

            HorizontalDivider()

            Text(
                text = "Reality / Multiverse Earth",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = state.selectedEarth == null,
                    onClick = { onSelectEarth(null) },
                    label = { Text("All Realities") }
                )
                EarthId.entries.forEach { earth ->
                    val isSelected = state.selectedEarth == earth
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectEarth(if (isSelected) null else earth) },
                        label = { Text(earth.canonicalName, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            HorizontalDivider()

            Text(
                text = "Historical In-Universe Era",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = state.selectedEra == null,
                    onClick = { onSelectEra(null) },
                    label = { Text("All Eras") }
                )
                McuHistoricalEra.entries.forEach { era ->
                    val isSelected = state.selectedEra == era
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectEra(if (isSelected) null else era) },
                        label = { Text(era.shortChipLabel, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            HorizontalDivider()

            Text(
                text = "Special Continuity Views",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SPECIAL_DRAWER_FILTERS.forEach { filter ->
                    val isSelected = state.filterMode == filter
                    val text = when {
                        filter == QuickFilterMode.AUTO_PLACED && state.unconfirmedAutoPlacedCount > 0 ->
                            "${filter.label} (${state.unconfirmedAutoPlacedCount})"
                        filter == QuickFilterMode.SNOOZED && state.snoozedTmdbIds.isNotEmpty() ->
                            "${filter.label} (${state.snoozedTmdbIds.size})"
                        else -> filter.label
                    }
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            onSelectFilterMode(if (isSelected) QuickFilterMode.ALL else filter)
                        },
                        label = { Text(text, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            HorizontalDivider()

            Text(
                text = "Catalog Scope & Family Safety",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Kid-Safe Family Mode (≤ PG-13)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text("Hides R and TV-MA entries (Deadpool, Punisher, Blade, Logan)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = state.kidSafeFamilyMode, onCheckedChange = onToggleKidSafeFamilyMode)
                    }
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Include Expanded Legacy & SSU", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text("Master switch for expanded legacy, Sony SSU & animated layers", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = state.includeExpandedLegacyLayer, onCheckedChange = onToggleExpandedLegacyLayer)
                    }
                    HorizontalDivider()
                    Text(
                        text = "Granular 6-Branch Multiverse Matrix",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    MultiverseBranchLayer.entries.forEach { branch ->
                        val branchEnabled = branch !in state.disabledMultiverseBranches &&
                            (branch == MultiverseBranchLayer.CORE_MCU || state.includeExpandedLegacyLayer)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = branch.title,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = branch.description,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = branchEnabled,
                                onCheckedChange = { next -> onToggleMultiverseBranch(branch, next) }
                            )
                        }
                    }
                }
            }

            FilledTonalButton(
                onClick = onOpenChronologyWorkshop,
                modifier = Modifier.fillMaxWidth()
            ) {
                val cutLabel = state.activeChronologyCutPack?.let {
                    "${it.badgeEmoji} Active Cut: ${it.title} (.mctpack)"
                } ?: "🎞️ Chronology Cut Workshop (.mctpack Overlays)"
                Text(cutLabel)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenCustomEntryCreator,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Custom Entry")
                }
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Done")
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

/**
 * Wave 11 #5: Multi-Select Batch Action Modal Sheet — batch-apply watched status & dates,
 * watchedWithTags, physical/digital ownedFormats, custom watchlists, or On Deck priority pins.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun MultiSelectBatchActionSheet(
    selectedIds: List<String>,
    customWatchlists: List<CustomWatchlistEntity>,
    onDismiss: () -> Unit,
    onPinToOnDeck: (List<String>) -> Unit,
    onApplyBatch: (
        summaryLabel: String,
        markWatched: Boolean?,
        watchedDateOverride: String?,
        addWatchedWithTags: List<String>,
        addOwnedFormats: List<String>,
        targetWatchlistId: String?,
        newWatchlistName: String?
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var watchStatusChoice by remember { mutableIntStateOf(0) } // 0 = No Change, 1 = Watched, 2 = Unwatched
    var watchedDateDraft by remember { mutableStateOf(LocalDate.now().toString()) }
    var useCustomDate by remember { mutableStateOf(false) }
    var chosenTags by remember { mutableStateOf<Set<String>>(emptySet()) }
    var chosenFormats by remember { mutableStateOf<Set<String>>(emptySet()) }
    var chosenWatchlistId by remember { mutableStateOf<String?>(null) }
    var newWatchlistDraft by remember { mutableStateOf("") }

    val tagOptions = listOf("Opening Night", "IMAX", "Disney+", "Solo", "With Friends", "Family", "Rewatch")
    val formatOptions = listOf("4K UHD", "Steelbook", "Blu-ray", "DVD", "Digital", "Disney+")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Batch Actions (${selectedIds.size} Selected)",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val labels = listOf("Keep Status", "Mark Watched", "Unwatched")
                labels.forEachIndexed { idx, label ->
                    SegmentedButton(
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = labels.size),
                        selected = watchStatusChoice == idx,
                        onClick = { watchStatusChoice = idx },
                        icon = {},
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            if (watchStatusChoice == 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Checkbox(checked = useCustomDate, onCheckedChange = { useCustomDate = it })
                    OutlinedTextField(
                        value = watchedDateDraft,
                        onValueChange = {
                            watchedDateDraft = it
                            useCustomDate = true
                        },
                        label = { Text("Watched Date (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            HorizontalDivider()
            Text("Add Physical / Digital Ownership Tags", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                formatOptions.forEach { fmt ->
                    val sel = fmt in chosenFormats
                    FilterChip(
                        selected = sel,
                        onClick = { chosenFormats = if (sel) chosenFormats - fmt else chosenFormats + fmt },
                        label = { Text(fmt, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            HorizontalDivider()
            Text("Add Co-Watcher / Venue Tags", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                tagOptions.forEach { tag ->
                    val sel = tag in chosenTags
                    FilterChip(
                        selected = sel,
                        onClick = { chosenTags = if (sel) chosenTags - tag else chosenTags + tag },
                        label = { Text(tag, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            HorizontalDivider()
            Text("Add to Custom Watchlist", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            if (customWatchlists.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    customWatchlists.forEach { wl ->
                        val sel = chosenWatchlistId == wl.listId
                        FilterChip(
                            selected = sel,
                            onClick = { chosenWatchlistId = if (sel) null else wl.listId },
                            label = { Text(wl.name, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
            OutlinedTextField(
                value = newWatchlistDraft,
                onValueChange = {
                    newWatchlistDraft = it
                    if (it.isNotBlank()) chosenWatchlistId = null
                },
                placeholder = { Text("Or create new watchlist name...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onPinToOnDeck(selectedIds.take(5)) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.PushPin, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Pin On Deck")
                }
                Button(
                    onClick = {
                        val markWatched = when (watchStatusChoice) {
                            1 -> true
                            2 -> false
                            else -> null
                        }
                        val dateOverride = if (watchStatusChoice == 1 && useCustomDate) watchedDateDraft else null
                        val summaryParts = buildList {
                            if (markWatched == true) add("Marked watched")
                            if (markWatched == false) add("Marked unwatched")
                            if (chosenFormats.isNotEmpty()) add("Tagged ${chosenFormats.joinToString("/")}")
                            if (chosenTags.isNotEmpty()) add("Added ${chosenTags.size} tag(s)")
                            if (chosenWatchlistId != null || newWatchlistDraft.isNotBlank()) add("Saved to watchlist")
                        }
                        val summary = summaryParts.joinToString(" • ").ifBlank { "Applied batch update" }
                        onApplyBatch(
                            summary,
                            markWatched,
                            dateOverride,
                            chosenTags.toList(),
                            chosenFormats.toList(),
                            chosenWatchlistId,
                            newWatchlistDraft.takeIf { it.isNotBlank() }
                        )
                    },
                    enabled = watchStatusChoice != 0 || chosenTags.isNotEmpty() || chosenFormats.isNotEmpty() ||
                        chosenWatchlistId != null || newWatchlistDraft.isNotBlank(),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Apply Batch")
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

/**
 * Hero Spotlight Card pinned at the top of the Timeline so your exact next watch step is
 * front-and-center the moment you open the app.
 */
@Composable
private fun UpNextSpotlightCard(
    entry: TimelineEntryRelation,
    onOpenDetails: () -> Unit,
    onQuickAdvance: () -> Unit,
    onJumpInTimeline: () -> Unit,
    onRequestSnooze: () -> Unit = {}
) {
    val context = LocalContext.current
    val nextEpMeta = entry.nextUnwatchedEpisodeMeta
    val canStepEp = entry.isTvMultiEpisode && (entry.effectiveWatchedEpisodes + 1) < entry.totalEpisodes
    val streamer = remember(entry.catalog.tmdbId) { StreamerDeepLinker.resolvePrimaryTarget(entry.catalog) }
    val liveSettingsFlow = remember(context) {
        (context.applicationContext as? com.multiverse.continuity.MultiverseApplication)
            ?.container?.settingsDataStore?.settingsFlow
    }
    val liveSettings = liveSettingsFlow?.collectAsStateWithLifecycle(initialValue = null)?.value

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.5.dp,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onOpenDetails)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .agslCosmicLoomAccent(
                    enabled = liveSettings?.agslCosmicShadersEnabled ?: true,
                    pureAmoledBlack = liveSettings?.pureAmoledBlack ?: false,
                    primaryAccent = MaterialTheme.colorScheme.primary,
                    secondaryAccent = MaterialTheme.colorScheme.tertiary
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "UP NEXT IN CONTINUITY",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Snooze ⏸",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.clickable(onClick = onRequestSnooze)
                    )
                    Text(
                        text = "Locate ↓",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.clickable(onClick = onJumpInTimeline)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MultiversePosterThumbnail(
                    catalog = entry.catalog,
                    modifier = Modifier
                        .width(62.dp)
                        .height(92.dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = entry.catalog.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append(entry.catalog.earthId.canonicalName)
                            append(" • Year ${entry.catalog.inUniverseYearStart}")
                            append(" • ${entry.remainingRuntimeMinutes}m left")
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (entry.isTvMultiEpisode) {
                        val sub = if (nextEpMeta != null) {
                            "Ep ${nextEpMeta.first}/${entry.totalEpisodes}: ${nextEpMeta.second.title}"
                        } else {
                            val prefix = entry.catalog.episodeRangeLabel.takeIf { it.isNotBlank() }?.let { "$it • " }.orEmpty()
                            "${prefix}Ep ${entry.effectiveWatchedEpisodes}/${entry.totalEpisodes}"
                        }
                        Text(
                            text = sub,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else if (entry.catalog.postCreditsCount > 0) {
                        Text(
                            text = "${entry.catalog.postCreditsCount} Post-Credits Stinger${if (entry.catalog.postCreditsCount == 1) "" else "s"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onQuickAdvance,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (canStepEp) Icons.Default.PlusOne else Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (canStepEp) "Log Ep ${entry.effectiveWatchedEpisodes + 1}" else "Mark Watched")
                }
                FilledTonalButton(
                    onClick = { StreamerDeepLinker.launchForCatalog(context, entry.catalog) },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(streamer.label)
                }
            }
        }
    }
}

/**
 * Wave 11 #4: Pinned "On Deck" Priority Mini-Queue (up to 5 titles alongside your main Up Next pointer).
 * Only rendered when the user has pinned at least 1 title On Deck — zero visual clutter when empty.
 */
@Composable
private fun OnDeckPriorityShelfCard(
    entries: List<TimelineEntryRelation>,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onOpenEntry: (TimelineEntryRelation) -> Unit,
    onQuickAdvance: (TimelineEntryRelation) -> Unit,
    onMoveItem: (String, Int) -> Unit,
    onUnpinItem: (String) -> Unit
) {
    if (entries.isEmpty()) return

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f),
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
                        imageVector = Icons.Default.PushPin,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "On Deck Priority Queue (${entries.size}/5)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Collapse On Deck" else "Expand On Deck"
                )
            }

            if (expanded) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    entries.forEachIndexed { idx, item ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .width(268.dp)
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
                                        .width(42.dp)
                                        .height(62.dp)
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = "#${idx + 1} • ${item.catalog.title}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${item.catalog.earthId.canonicalName} • ${item.remainingRuntimeMinutes}m left",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        if (idx > 0) {
                                            Text(
                                                text = "← Earlier",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.clickable {
                                                    onMoveItem(item.catalog.tmdbId, -1)
                                                }
                                            )
                                        }
                                        if (idx < entries.lastIndex) {
                                            Text(
                                                text = "Later →",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.clickable {
                                                    onMoveItem(item.catalog.tmdbId, 1)
                                                }
                                            )
                                        }
                                    }
                                }
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    IconButton(
                                        onClick = { onQuickAdvance(item) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (item.isTvMultiEpisode && !item.isWatched) {
                                                Icons.Default.AddCircleOutline
                                            } else if (item.isWatched) {
                                                Icons.Default.CheckCircle
                                            } else {
                                                Icons.Default.RadioButtonUnchecked
                                            },
                                            contentDescription = "Advance On Deck item",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onUnpinItem(item.catalog.tmdbId) },
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = "Unpin from On Deck",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(15.dp)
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
private fun CurrentlyWatchingShelfCard(
    entries: List<TimelineEntryRelation>,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onOpenEntry: (TimelineEntryRelation) -> Unit,
    onIncrementEpisode: (String) -> Unit
) {
    if (entries.isEmpty()) return
    val context = LocalContext.current

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f),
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
                        text = "In-Progress Series (${entries.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand"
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

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .width(268.dp)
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
                                        .width(42.dp)
                                        .height(62.dp)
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
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${item.effectiveWatchedEpisodes}/${item.totalEpisodes} • $remLabel",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                        maxLines = 1
                                    )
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
                                            contentDescription = "+1 Episode",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { StreamerDeepLinker.launchForCatalog(context, item.catalog) },
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.OpenInNew,
                                            contentDescription = "Open Streamer",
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
    spotlightUpNext: TimelineEntryRelation?,
    onDeckEntries: List<TimelineEntryRelation>,
    expandOnDeck: Boolean,
    onToggleOnDeckExpand: () -> Unit,
    onMoveOnDeckItem: (String, Int) -> Unit,
    onUnpinOnDeckItem: (String) -> Unit,
    currentlyWatching: List<TimelineEntryRelation>,
    expandCurrentlyWatching: Boolean,
    onToggleCurrentlyWatching: () -> Unit,
    groupedByOrganization: Map<MarvelOrganization, List<TimelineEntryRelation>>,
    expandedOrgs: Map<MarvelOrganization, Boolean>,
    swipeEnabled: Boolean,
    isMultiSelectMode: Boolean,
    selectedBatchIds: Set<String>,
    snoozedTmdbIds: Set<String>,
    wholeSeriesProgressBySeriesId: Map<Int, WholeSeriesProgressSummary>,
    episodeMatchesByBlockId: Map<String, EpisodeKeywordMatch>,
    onJumpToUpNextInList: () -> Unit,
    onRequestSnoozeUpNext: () -> Unit,
    onToggleOrgExpanded: (MarvelOrganization) -> Unit,
    onRequestBatchCatchUp: (String, List<String>) -> Unit,
    onCardClick: (TimelineEntryRelation, Int?) -> Unit,
    onCardLongClick: (TimelineEntryRelation) -> Unit,
    onToggleWatched: (String, Boolean) -> Unit,
    onIncrementEpisode: (String) -> Unit,
    onConfirmAutoPlacement: (String) -> Unit
) {
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 86.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (spotlightUpNext != null) {
            item(key = "up_next_org_spotlight") {
                UpNextSpotlightCard(
                    entry = spotlightUpNext,
                    onOpenDetails = { onCardClick(spotlightUpNext, null) },
                    onQuickAdvance = {
                        if (spotlightUpNext.isTvMultiEpisode && (spotlightUpNext.effectiveWatchedEpisodes + 1) < spotlightUpNext.totalEpisodes) {
                            onIncrementEpisode(spotlightUpNext.catalog.tmdbId)
                        } else {
                            onToggleWatched(spotlightUpNext.catalog.tmdbId, true)
                        }
                    },
                    onJumpInTimeline = onJumpToUpNextInList,
                    onRequestSnooze = onRequestSnoozeUpNext
                )
            }
        }

        if (onDeckEntries.isNotEmpty()) {
            item(key = "on_deck_org_shelf") {
                OnDeckPriorityShelfCard(
                    entries = onDeckEntries,
                    expanded = expandOnDeck,
                    onToggleExpand = onToggleOnDeckExpand,
                    onOpenEntry = { onCardClick(it, null) },
                    onQuickAdvance = { item ->
                        if (item.isTvMultiEpisode && !item.isWatched) {
                            onIncrementEpisode(item.catalog.tmdbId)
                        } else {
                            onToggleWatched(item.catalog.tmdbId, !item.isWatched)
                        }
                    },
                    onMoveItem = onMoveOnDeckItem,
                    onUnpinItem = onUnpinOnDeckItem
                )
            }
        }

        if (currentlyWatching.isNotEmpty()) {
            item(key = "currently_watching_shelf") {
                CurrentlyWatchingShelfCard(
                    entries = currentlyWatching,
                    expanded = expandCurrentlyWatching,
                    onToggleExpand = onToggleCurrentlyWatching,
                    onOpenEntry = { onCardClick(it, null) },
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
                    val matchedEp = episodeMatchesByBlockId[entry.catalog.tmdbId]
                    val seriesSummary = SmartQueueAndSearchEngine.extractSeriesTmdbId(entry.catalog)
                        ?.let { wholeSeriesProgressBySeriesId[it] }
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
                        onSwipeOpenSheet = { onCardClick(entry, matchedEp?.episodeNumber) }
                    ) {
                        TimelineEntryCard(
                            positionNumber = idx + 1,
                            entry = entry,
                            showOrganizationBadge = false,
                            isDragEnabled = false,
                            isHighlightedDropTarget = false,
                            isMultiSelectMode = isMultiSelectMode,
                            isSelectedForBatch = entry.catalog.tmdbId in selectedBatchIds,
                            isSnoozed = entry.catalog.tmdbId in snoozedTmdbIds,
                            wholeSeriesSummary = seriesSummary,
                            matchedEpisode = matchedEp,
                            onCardClick = { onCardClick(entry, matchedEp?.episodeNumber) },
                            onCardLongClick = { onCardLongClick(entry) },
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
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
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
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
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
                                text = "$watchedCount/$totalCount",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = accentColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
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
    spotlightUpNext: TimelineEntryRelation?,
    onDeckEntries: List<TimelineEntryRelation>,
    expandOnDeck: Boolean,
    onToggleOnDeckExpand: () -> Unit,
    onMoveOnDeckItem: (String, Int) -> Unit,
    onUnpinOnDeckItem: (String) -> Unit,
    currentlyWatching: List<TimelineEntryRelation>,
    expandCurrentlyWatching: Boolean,
    onToggleCurrentlyWatching: () -> Unit,
    entries: List<TimelineEntryRelation>,
    isDragEnabled: Boolean,
    swipeEnabled: Boolean,
    isMultiSelectMode: Boolean,
    selectedBatchIds: Set<String>,
    snoozedTmdbIds: Set<String>,
    wholeSeriesProgressBySeriesId: Map<Int, WholeSeriesProgressSummary>,
    episodeMatchesByBlockId: Map<String, EpisodeKeywordMatch>,
    onJumpToUpNextInList: () -> Unit,
    onRequestSnoozeUpNext: () -> Unit,
    onCommitReorder: (fromIndex: Int, toIndex: Int) -> Unit,
    onCardClick: (TimelineEntryRelation, Int?) -> Unit,
    onCardLongClick: (TimelineEntryRelation) -> Unit,
    onToggleWatched: (String, Boolean) -> Unit,
    onIncrementEpisode: (String) -> Unit,
    onConfirmAutoPlacement: (String) -> Unit
) {
    var draggedIndex by remember { mutableIntStateOf(-1) }
    var targetIndex by remember { mutableIntStateOf(-1) }
    var draggedOffsetY by remember { mutableFloatStateOf(0f) }
    val shelfOffset = (if (spotlightUpNext != null) 1 else 0) +
        (if (onDeckEntries.isNotEmpty()) 1 else 0) +
        (if (currentlyWatching.isNotEmpty()) 1 else 0)

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 86.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (spotlightUpNext != null) {
            item(key = "up_next_flat_spotlight") {
                UpNextSpotlightCard(
                    entry = spotlightUpNext,
                    onOpenDetails = { onCardClick(spotlightUpNext, null) },
                    onQuickAdvance = {
                        if (spotlightUpNext.isTvMultiEpisode && (spotlightUpNext.effectiveWatchedEpisodes + 1) < spotlightUpNext.totalEpisodes) {
                            onIncrementEpisode(spotlightUpNext.catalog.tmdbId)
                        } else {
                            onToggleWatched(spotlightUpNext.catalog.tmdbId, true)
                        }
                    },
                    onJumpInTimeline = onJumpToUpNextInList,
                    onRequestSnooze = onRequestSnoozeUpNext
                )
            }
        }

        if (onDeckEntries.isNotEmpty()) {
            item(key = "on_deck_flat_shelf") {
                OnDeckPriorityShelfCard(
                    entries = onDeckEntries,
                    expanded = expandOnDeck,
                    onToggleExpand = onToggleOnDeckExpand,
                    onOpenEntry = { onCardClick(it, null) },
                    onQuickAdvance = { item ->
                        if (item.isTvMultiEpisode && !item.isWatched) {
                            onIncrementEpisode(item.catalog.tmdbId)
                        } else {
                            onToggleWatched(item.catalog.tmdbId, !item.isWatched)
                        }
                    },
                    onMoveItem = onMoveOnDeckItem,
                    onUnpinItem = onUnpinOnDeckItem
                )
            }
        }

        if (currentlyWatching.isNotEmpty()) {
            item(key = "currently_watching_flat_shelf") {
                CurrentlyWatchingShelfCard(
                    entries = currentlyWatching,
                    expanded = expandCurrentlyWatching,
                    onToggleExpand = onToggleCurrentlyWatching,
                    onOpenEntry = { onCardClick(it, null) },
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
            val matchedEp = episodeMatchesByBlockId[entry.catalog.tmdbId]
            val seriesSummary = SmartQueueAndSearchEngine.extractSeriesTmdbId(entry.catalog)
                ?.let { wholeSeriesProgressBySeriesId[it] }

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
                        onSwipeOpenSheet = { onCardClick(entry, matchedEp?.episodeNumber) }
                    ) {
                        TimelineEntryCard(
                            positionNumber = index + 1,
                            entry = entry,
                            showOrganizationBadge = true,
                            isDragEnabled = isDragEnabled,
                            isHighlightedDropTarget = isDropTarget,
                            isMultiSelectMode = isMultiSelectMode,
                            isSelectedForBatch = entry.catalog.tmdbId in selectedBatchIds,
                            isSnoozed = entry.catalog.tmdbId in snoozedTmdbIds,
                            wholeSeriesSummary = seriesSummary,
                            matchedEpisode = matchedEp,
                            onCardClick = { onCardClick(entry, matchedEp?.episodeNumber) },
                            onCardLongClick = if (!isDragEnabled) {
                                { onCardLongClick(entry) }
                            } else null,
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
    spotlightUpNext: TimelineEntryRelation?,
    onDeckEntries: List<TimelineEntryRelation>,
    expandOnDeck: Boolean,
    onToggleOnDeckExpand: () -> Unit,
    onMoveOnDeckItem: (String, Int) -> Unit,
    onUnpinOnDeckItem: (String) -> Unit,
    currentlyWatching: List<TimelineEntryRelation>,
    expandCurrentlyWatching: Boolean,
    onToggleCurrentlyWatching: () -> Unit,
    groupedEntries: Map<EarthId, List<TimelineEntryRelation>>,
    expandedEarths: Map<EarthId, Boolean>,
    swipeEnabled: Boolean,
    isMultiSelectMode: Boolean,
    selectedBatchIds: Set<String>,
    snoozedTmdbIds: Set<String>,
    wholeSeriesProgressBySeriesId: Map<Int, WholeSeriesProgressSummary>,
    episodeMatchesByBlockId: Map<String, EpisodeKeywordMatch>,
    onJumpToUpNextInList: () -> Unit,
    onRequestSnoozeUpNext: () -> Unit,
    onToggleEarthExpanded: (EarthId) -> Unit,
    onRequestBatchCatchUp: (String, List<String>) -> Unit,
    onCardClick: (TimelineEntryRelation, Int?) -> Unit,
    onCardLongClick: (TimelineEntryRelation) -> Unit,
    onToggleWatched: (String, Boolean) -> Unit,
    onIncrementEpisode: (String) -> Unit,
    onConfirmAutoPlacement: (String) -> Unit
) {
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 86.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (spotlightUpNext != null) {
            item(key = "up_next_earth_spotlight") {
                UpNextSpotlightCard(
                    entry = spotlightUpNext,
                    onOpenDetails = { onCardClick(spotlightUpNext, null) },
                    onQuickAdvance = {
                        if (spotlightUpNext.isTvMultiEpisode && (spotlightUpNext.effectiveWatchedEpisodes + 1) < spotlightUpNext.totalEpisodes) {
                            onIncrementEpisode(spotlightUpNext.catalog.tmdbId)
                        } else {
                            onToggleWatched(spotlightUpNext.catalog.tmdbId, true)
                        }
                    },
                    onJumpInTimeline = onJumpToUpNextInList,
                    onRequestSnooze = onRequestSnoozeUpNext
                )
            }
        }

        if (onDeckEntries.isNotEmpty()) {
            item(key = "on_deck_earth_shelf") {
                OnDeckPriorityShelfCard(
                    entries = onDeckEntries,
                    expanded = expandOnDeck,
                    onToggleExpand = onToggleOnDeckExpand,
                    onOpenEntry = { onCardClick(it, null) },
                    onQuickAdvance = { item ->
                        if (item.isTvMultiEpisode && !item.isWatched) {
                            onIncrementEpisode(item.catalog.tmdbId)
                        } else {
                            onToggleWatched(item.catalog.tmdbId, !item.isWatched)
                        }
                    },
                    onMoveItem = onMoveOnDeckItem,
                    onUnpinItem = onUnpinOnDeckItem
                )
            }
        }

        if (currentlyWatching.isNotEmpty()) {
            item(key = "currently_watching_earth_shelf") {
                CurrentlyWatchingShelfCard(
                    entries = currentlyWatching,
                    expanded = expandCurrentlyWatching,
                    onToggleExpand = onToggleCurrentlyWatching,
                    onOpenEntry = { onCardClick(it, null) },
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
                    val matchedEp = episodeMatchesByBlockId[entry.catalog.tmdbId]
                    val seriesSummary = SmartQueueAndSearchEngine.extractSeriesTmdbId(entry.catalog)
                        ?.let { wholeSeriesProgressBySeriesId[it] }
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
                        onSwipeOpenSheet = { onCardClick(entry, matchedEp?.episodeNumber) }
                    ) {
                        TimelineEntryCard(
                            positionNumber = null,
                            entry = entry,
                            showOrganizationBadge = true,
                            isDragEnabled = false,
                            isHighlightedDropTarget = false,
                            isMultiSelectMode = isMultiSelectMode,
                            isSelectedForBatch = entry.catalog.tmdbId in selectedBatchIds,
                            isSnoozed = entry.catalog.tmdbId in snoozedTmdbIds,
                            wholeSeriesSummary = seriesSummary,
                            matchedEpisode = matchedEp,
                            onCardClick = { onCardClick(entry, matchedEp?.episodeNumber) },
                            onCardLongClick = { onCardLongClick(entry) },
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
        confirmValueChange = { target ->
            when (target) {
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
            val dir = dismissState.dismissDirection
            val bgColor = when (dir) {
                SwipeToDismissBoxValue.StartToEnd -> MaterialTheme.colorScheme.primaryContainer
                SwipeToDismissBoxValue.EndToStart -> MaterialTheme.colorScheme.secondaryContainer
                SwipeToDismissBoxValue.Settled -> Color.Transparent
            }
            val align = when (dir) {
                SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
                else -> Alignment.CenterEnd
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(bgColor)
                    .padding(horizontal = 18.dp),
                contentAlignment = align
            ) {
                when (dir) {
                    SwipeToDismissBoxValue.StartToEnd -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (entry.isTvMultiEpisode && !entry.isWatched) {
                                    Icons.Default.AddCircleOutline
                                } else {
                                    Icons.Default.CheckCircle
                                },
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

/**
 * Clean, Scannable Timeline Card — preserves calm 3-line hierarchy while surfacing:
 * - Unified Whole-Series Progress Pill on multi-block split series (`Series 88/136 eps`)
 * - Deep Episode Keyword Match highlight pill (`🎯 S1E17 • "Turn, Turn, Turn"`)
 * - Multi-Select Batch Mode selection & long-press activation
 * - Snoozed status indicator (`⏸ Snoozed`)
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun TimelineEntryCard(
    positionNumber: Int?,
    entry: TimelineEntryRelation,
    showOrganizationBadge: Boolean,
    isDragEnabled: Boolean,
    isHighlightedDropTarget: Boolean,
    isMultiSelectMode: Boolean = false,
    isSelectedForBatch: Boolean = false,
    isSnoozed: Boolean = false,
    wholeSeriesSummary: WholeSeriesProgressSummary? = null,
    matchedEpisode: EpisodeKeywordMatch? = null,
    onCardClick: () -> Unit,
    onCardLongClick: (() -> Unit)? = null,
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
    val contentRating = remember(entry.catalog.tmdbId, entry.catalog.contentRating) {
        ContentAdvisoryCatalog.ratingFor(entry.catalog)
    }

    val borderMod = when {
        isSelectedForBatch || isHighlightedDropTarget ->
            Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp))
        matchedEpisode != null ->
            Modifier.border(1.5.dp, MaterialTheme.colorScheme.secondary, RoundedCornerShape(16.dp))
        entry.showNewAutoPlacedBadge ->
            Modifier.border(1.5.dp, MaterialTheme.colorScheme.tertiary, RoundedCornerShape(16.dp))
        else -> Modifier
    }

    val clickMod = if (onCardLongClick != null) {
        Modifier.combinedClickable(
            onClick = onCardClick,
            onLongClick = onCardLongClick
        )
    } else {
        Modifier.clickable(onClick = onCardClick)
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = when {
                isSelectedForBatch -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
                entry.isWatched -> MaterialTheme.colorScheme.surfaceContainerLow
                else -> MaterialTheme.colorScheme.surfaceContainer
            }
        ),
        modifier = modifier
            .fillMaxWidth()
            .then(borderMod)
            .then(clickMod)
            .semantics {
                val ownedDesc = entry.watchState?.ownedFormats
                    ?.takeIf { it.isNotEmpty() }
                    ?.let { ", Owned on ${it.joinToString()}" }
                    .orEmpty()
                val wholeDesc = wholeSeriesSummary?.takeIf { it.isMultiBlockSplit }
                    ?.let { ", ${it.compactBadgeLabel}" }
                    .orEmpty()
                contentDescription = "${entry.catalog.title}, ${entry.catalog.earthId.canonicalName}, " +
                    "Year ${entry.catalog.inUniverseYearStart}, " +
                    (if (entry.isWatched) "Watched" else "Unwatched") +
                    ", Rated $contentRating$wholeDesc$ownedDesc"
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
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "New • ${entry.catalog.placementSource.badgeLabel}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        TextButton(
                            onClick = onConfirmAutoPlacement,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                        ) {
                            Text("Confirm", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isMultiSelectMode) {
                    Checkbox(
                        checked = isSelectedForBatch,
                        onCheckedChange = { onCardClick() }
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }

                MultiversePosterThumbnail(
                    catalog = entry.catalog,
                    modifier = Modifier
                        .width(58.dp)
                        .height(86.dp)
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Line 1: Calm, single-line continuity eyebrow
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val eyebrow = buildString {
                            if (positionNumber != null) append("#$positionNumber • ")
                            if (showOrganizationBadge) append("${org.shortBadge} • ")
                            append(entry.catalog.earthId.canonicalName)
                            append(" • ${entry.catalog.inUniverseYearStart}")
                        }
                        Text(
                            text = eyebrow,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = earthAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isSnoozed) {
                            Text(
                                text = "⏸ Snoozed",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (entry.isUserPinned || entry.catalog.isCustomUserEntry) {
                            Icon(
                                imageVector = Icons.Default.PushPin,
                                contentDescription = if (entry.catalog.isCustomUserEntry) "Custom Continuity Entry" else "User Pinned",
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }

                    // Line 2: Primary Title
                    Text(
                        text = entry.catalog.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (entry.isWatched) {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f)
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    // Line 3: Concise format, runtime/episodes, whole-series split progress, rating & stingers
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (entry.isTvMultiEpisode) {
                            val epBadge = buildString {
                                if (entry.catalog.episodeRangeLabel.isNotBlank()) {
                                    append("${entry.catalog.episodeRangeLabel} • ")
                                }
                                append("${entry.effectiveWatchedEpisodes}/${entry.totalEpisodes} eps")
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = epBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }

                            // Wave 11 #7: Unified Whole-Series Progress Pill on multi-part split series
                            if (wholeSeriesSummary != null && wholeSeriesSummary.isMultiBlockSplit) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = wholeSeriesSummary.compactBadgeLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        } else {
                            val filmMeta = buildString {
                                append(entry.catalog.mediaType.displayLabel)
                                append(" • ${entry.catalog.runtimeMinutes}m")
                                append(" • $contentRating")
                            }
                            Text(
                                text = filmMeta,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (!entry.isTvMultiEpisode && entry.catalog.postCreditsCount > 0) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.MovieFilter,
                                    contentDescription = "${entry.catalog.postCreditsCount} post-credits scenes",
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "${entry.catalog.postCreditsCount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }

                        entry.watchState?.personalRating?.let { rating ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Star,
                                    contentDescription = null,
                                    modifier = Modifier.size(13.dp),
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = "%.1f".format(rating),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }

                        val ownedList = entry.watchState?.ownedFormats.orEmpty()
                        if (ownedList.isNotEmpty()) {
                            val primaryFormatBadge = when {
                                ownedList.any { it.equals("Steelbook", ignoreCase = true) } -> "Steelbook"
                                ownedList.any { it.equals("4K UHD", ignoreCase = true) } -> "4K"
                                ownedList.any { it.equals("Blu-ray", ignoreCase = true) } -> "Blu-ray"
                                ownedList.any { it.equals("DVD", ignoreCase = true) } -> "DVD"
                                else -> ownedList.first()
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Album,
                                    contentDescription = "Owned on $primaryFormatBadge",
                                    modifier = Modifier.size(13.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(
                                    text = primaryFormatBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    // Wave 11 #6: Deep Episode Keyword Match Highlight Pill (tapping card auto-scrolls to that episode!)
                    if (matchedEpisode != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "🎯 ${matchedEpisode.matchReasonLabel} • Tap to jump →",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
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
                        Text(
                            text = "⚡ ${entry.catalog.crossoverHandoffNote}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Right column: Watched toggle, +1 Episode button, & Drag-to-reposition handle
                if (!isMultiSelectMode) {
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
                                    .padding(4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DragHandle,
                                    contentDescription = "Long-press and drag to reposition",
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
}

private data class CustomWebisodePreset(
    val shortChip: String,
    val title: String,
    val mediaType: MediaType,
    val earthId: EarthId,
    val year: Int,
    val runtimeMinutes: Int,
    val totalEpisodes: Int,
    val anchorBeforeOrAfterTmdbId: String,
    val placeBeforeAnchor: Boolean,
    val reasoning: String
)

private val CANON_WEBISODE_PRESETS = listOf(
    CustomWebisodePreset(
        shortChip = "WHIH Newsfront S1",
        title = "WHIH Newsfront: Season 1 (Scott Lang Viral Reports)",
        mediaType = MediaType.SHORT,
        earthId = EarthId.EARTH_616,
        year = 2015,
        runtimeMinutes = 14,
        totalEpisodes = 5,
        anchorBeforeOrAfterTmdbId = "movie:102899", // Ant-Man
        placeBeforeAnchor = true,
        reasoning = "Christine Everhart's 5-part WHIH Newsfront broadcast covering Sokovia cleanup & Scott Lang's VistaCorp release directly before Ant-Man."
    ),
    CustomWebisodePreset(
        shortChip = "WHIH Newsfront S2",
        title = "WHIH Newsfront: Season 2 (Avengers Impact & Sokovia Accords)",
        mediaType = MediaType.SHORT,
        earthId = EarthId.EARTH_616,
        year = 2016,
        runtimeMinutes = 16,
        totalEpisodes = 5,
        anchorBeforeOrAfterTmdbId = "movie:271110", // Civil War
        placeBeforeAnchor = true,
        reasoning = "Christine Everhart & Will Adams debate collateral damage and Lagos breaking news leading straight into Captain America: Civil War."
    ),
    CustomWebisodePreset(
        shortChip = "TheDailyBugle.net",
        title = "TheDailyBugle.net Viral Webisodes (J. Jonah Jameson)",
        mediaType = MediaType.SHORT,
        earthId = EarthId.EARTH_616,
        year = 2024,
        runtimeMinutes = 18,
        totalEpisodes = 19,
        anchorBeforeOrAfterTmdbId = "movie:634649", // No Way Home
        placeBeforeAnchor = true,
        reasoning = "J. Jonah Jameson & Betty Brant's Daily Bugle broadcasts bridging Far From Home's Mysterio framing into Spider-Man: No Way Home."
    ),
    CustomWebisodePreset(
        shortChip = "Peter's To-Do List",
        title = "Peter's To-Do List (Spider-Man Short Film)",
        mediaType = MediaType.SHORT,
        earthId = EarthId.EARTH_616,
        year = 2024,
        runtimeMinutes = 4,
        totalEpisodes = 1,
        anchorBeforeOrAfterTmdbId = "movie:429617", // Far From Home
        placeBeforeAnchor = true,
        reasoning = "Extended pre-trip short where Peter Parker gets his passport, sells vintage Star Wars toys, and takes down the Manfredi crime family."
    ),
    CustomWebisodePreset(
        shortChip = "Team Thor / Darryl",
        title = "Team Thor Pt. 1–2 & Team Darryl (Mockumentary Shorts)",
        mediaType = MediaType.SHORT,
        earthId = EarthId.ALTERNATE,
        year = 2016,
        runtimeMinutes = 12,
        totalEpisodes = 3,
        anchorBeforeOrAfterTmdbId = "movie:284053", // Thor: Ragnarok
        placeBeforeAnchor = true,
        reasoning = "Taika Waititi's comedic mockumentary shorts following Thor & Grandmaster rooming with Darryl Jacobson in Australia."
    ),
    CustomWebisodePreset(
        shortChip = "Deadpool: No Good Deed",
        title = "Deadpool: No Good Deed (Theatrical Short)",
        mediaType = MediaType.SHORT,
        earthId = EarthId.EARTH_10005,
        year = 2017,
        runtimeMinutes = 4,
        totalEpisodes = 1,
        anchorBeforeOrAfterTmdbId = "movie:383498", // Deadpool 2
        placeBeforeAnchor = true,
        reasoning = "Wade Wilson attempts to change into his suit inside a phone booth before Deadpool 2."
    )
)

@Composable
private fun CustomCatalogEntryDialog(
    activeEntries: List<TimelineEntryRelation>,
    defaultSortKey: Double,
    onDismiss: () -> Unit,
    onConfirm: (MediaCatalogEntity) -> Unit
) {
    val orderedCatalog = remember(activeEntries) {
        activeEntries.sortedBy { it.effectiveNarrativeSortKey }
    }
    var title by remember { mutableStateOf("") }
    var selectedEarth by remember { mutableStateOf(EarthId.EARTH_616) }
    var selectedType by remember { mutableStateOf(MediaType.SHORT) }
    var yearInput by remember { mutableStateOf("2016") }
    var runtimeInput by remember { mutableStateOf("15") }
    var episodesInput by remember { mutableStateOf("1") }
    var sortKeyInput by remember { mutableStateOf(String.format("%.2f", defaultSortKey)) }
    var anchorSearchQuery by remember { mutableStateOf("") }
    var selectedAnchorSummary by remember { mutableStateOf<String?>(null) }
    var reasoning by remember { mutableStateOf("Custom continuity entry (Fan-Edit / Webisode / Bonus Short)") }

    fun applyAnchorPlacement(anchorEntry: TimelineEntryRelation, placeBefore: Boolean) {
        val idx = orderedCatalog.indexOfFirst { it.catalog.tmdbId == anchorEntry.catalog.tmdbId }
        val computedKey = if (idx >= 0) {
            if (placeBefore) {
                val prevKey = orderedCatalog.getOrNull(idx - 1)?.effectiveNarrativeSortKey
                FractionalSortCalculator.between(prevKey, anchorEntry.effectiveNarrativeSortKey)
            } else {
                val nextKey = orderedCatalog.getOrNull(idx + 1)?.effectiveNarrativeSortKey
                FractionalSortCalculator.between(anchorEntry.effectiveNarrativeSortKey, nextKey)
            }
        } else {
            defaultSortKey
        }
        sortKeyInput = String.format("%.4f", computedKey)
        selectedAnchorSummary = if (placeBefore) {
            "Slotted right BEFORE ${anchorEntry.catalog.title} (${String.format("%.4f", computedKey)})"
        } else {
            "Slotted right AFTER ${anchorEntry.catalog.title} (${String.format("%.4f", computedKey)})"
        }
    }

    val matchingAnchors = remember(anchorSearchQuery, orderedCatalog) {
        val q = anchorSearchQuery.trim()
        if (q.length < 2) emptyList()
        else orderedCatalog.filter { it.catalog.title.contains(q, ignoreCase = true) }.take(4)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Custom Fan-Edit & Webisode Creator", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Tap a 1-tap Marvel Webisode preset or create your own fan-edit/chronological cut. Custom entries use fractional sort keys and survive all future syncs.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = "1-Tap Webisode & Short Templates:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CANON_WEBISODE_PRESETS.forEach { preset ->
                        AssistChip(
                            onClick = {
                                title = preset.title
                                selectedType = preset.mediaType
                                selectedEarth = preset.earthId
                                yearInput = preset.year.toString()
                                runtimeInput = preset.runtimeMinutes.toString()
                                episodesInput = preset.totalEpisodes.toString()
                                reasoning = preset.reasoning
                                orderedCatalog.firstOrNull { it.catalog.tmdbId == preset.anchorBeforeOrAfterTmdbId }
                                    ?.let { anchor ->
                                        applyAnchorPlacement(anchor, placeBefore = preset.placeBeforeAnchor)
                                    }
                            },
                            label = { Text(preset.shortChip, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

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

                // Neighbor Anchor Picker (auto-computes exact FractionalSortCalculator midpoint!)
                OutlinedTextField(
                    value = anchorSearchQuery,
                    onValueChange = { anchorSearchQuery = it },
                    label = { Text("Slot Right After Existing Title (Search)") },
                    placeholder = { Text("Type e.g. Ant-Man, Civil War, Endgame...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                matchingAnchors.forEach { anchor ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                yearInput = anchor.catalog.inUniverseYearStart.toString()
                                selectedEarth = anchor.catalog.earthId
                                applyAnchorPlacement(anchor, placeBefore = false)
                                anchorSearchQuery = ""
                            }
                    ) {
                        Text(
                            text = "↳ Place right after: ${anchor.catalog.title} (${anchor.catalog.inUniverseYearStart})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }
                selectedAnchorSummary?.let { summary ->
                    Text(
                        text = "✓ $summary",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = yearInput,
                        onValueChange = { yearInput = it },
                        label = { Text("Year") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = runtimeInput,
                        onValueChange = { runtimeInput = it },
                        label = { Text("Mins") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    if (selectedType == MediaType.TV || (episodesInput.toIntOrNull() ?: 1) > 1) {
                        OutlinedTextField(
                            value = episodesInput,
                            onValueChange = { episodesInput = it },
                            label = { Text("Eps") },
                            singleLine = true,
                            modifier = Modifier.weight(0.8f)
                        )
                    }
                    OutlinedTextField(
                        value = sortKeyInput,
                        onValueChange = { sortKeyInput = it },
                        label = { Text("Sort Key") },
                        singleLine = true,
                        modifier = Modifier.weight(1.1f)
                    )
                }
                OutlinedTextField(
                    value = reasoning,
                    onValueChange = { reasoning = it },
                    label = { Text("Continuity Placement Note") },
                    maxLines = 3,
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
                        val eps = episodesInput.toIntOrNull()?.coerceAtLeast(1) ?: 1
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
                                totalEpisodes = eps,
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
