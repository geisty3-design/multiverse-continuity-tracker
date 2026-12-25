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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MovieFilter
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.multiverse.continuity.core.model.EarthId
import com.multiverse.continuity.core.model.TimelineViewMode
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import com.multiverse.continuity.ui.theme.badgeColor

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun TimelineScreen(
    state: TimelineUiState,
    showSearchBar: Boolean,
    onSelectViewMode: (TimelineViewMode) -> Unit,
    onSelectFilterMode: (QuickFilterMode) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleExpandedLegacyLayer: (Boolean) -> Unit,
    onPullToRefresh: () -> Unit,
    onDismissBanner: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onOpenWatchLog: (TimelineEntryRelation) -> Unit,
    onToggleWatched: (String, Boolean) -> Unit,
    onIncrementEpisode: (String) -> Unit,
    onConfirmAutoPlacement: (String) -> Unit,
    onCommitReorder: (Int, Int) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top Segmented View Switcher:
            // "Narrative Multiverse", "Strict In-Universe Year", "Release Order", and "By Earth"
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

            Text(
                text = "${state.viewMode.fullTitle}: ${state.viewMode.description}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (showSearchBar) {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Filter by title, Saga, Earth, studio, tag, or notes...") },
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

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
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
            }

            state.availableAppUpdateTag?.let { newTag ->
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "App update $newTag is available on GitHub Releases",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onNavigateToSettings) {
                            Text("Update", fontWeight = FontWeight.Bold)
                        }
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
            if (state.viewMode == TimelineViewMode.BY_EARTH) {
                ByEarthGroupedList(
                    groupedEntries = state.groupedByEarth,
                    onCardClick = onOpenWatchLog,
                    onToggleWatched = onToggleWatched,
                    onIncrementEpisode = onIncrementEpisode,
                    onConfirmAutoPlacement = onConfirmAutoPlacement
                )
            } else {
                ReorderableTimelineLazyList(
                    entries = state.orderedEntries,
                    isDragEnabled = state.isDragReorderSupported,
                    onCommitReorder = onCommitReorder,
                    onCardClick = onOpenWatchLog,
                    onToggleWatched = onToggleWatched,
                    onIncrementEpisode = onIncrementEpisode,
                    onConfirmAutoPlacement = onConfirmAutoPlacement
                )
            }
        }
    }
}

@Composable
private fun ReorderableTimelineLazyList(
    entries: List<TimelineEntryRelation>,
    isDragEnabled: Boolean,
    onCommitReorder: (fromIndex: Int, toIndex: Int) -> Unit,
    onCardClick: (TimelineEntryRelation) -> Unit,
    onToggleWatched: (String, Boolean) -> Unit,
    onIncrementEpisode: (String) -> Unit,
    onConfirmAutoPlacement: (String) -> Unit
) {
    val listState: LazyListState = rememberLazyListState()
    var draggedIndex by remember { mutableIntStateOf(-1) }
    var targetIndex by remember { mutableIntStateOf(-1) }
    var draggedOffsetY by remember { mutableFloatStateOf(0f) }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        itemsIndexed(
            items = entries,
            key = { _, item -> item.catalog.tmdbId }
        ) { index, entry ->
            val isBeingDragged = index == draggedIndex
            val isDropTarget = draggedIndex != -1 && index == targetIndex && index != draggedIndex

            Box(
                modifier = Modifier
                    .zIndex(if (isBeingDragged) 10f else 0f)
                    .graphicsLayer {
                        translationY = if (isBeingDragged) draggedOffsetY else 0f
                        scaleX = if (isBeingDragged) 1.02f else 1f
                        scaleY = if (isBeingDragged) 1.02f else 1f
                    }
            ) {
                TimelineEntryCard(
                    positionNumber = index + 1,
                    entry = entry,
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
                        Modifier.pointerInput(entries.size, index) {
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
                                    val currentInfo = visibleItems.firstOrNull { it.index == draggedIndex }
                                    if (currentInfo != null) {
                                        val draggedCenterY = currentInfo.offset +
                                            (currentInfo.size / 2f) + draggedOffsetY
                                        val hovered = visibleItems.firstOrNull { candidate ->
                                            draggedCenterY >= candidate.offset &&
                                                draggedCenterY <= (candidate.offset + candidate.size)
                                        }
                                        if (hovered != null) {
                                            targetIndex = hovered.index.coerceIn(0, entries.lastIndex)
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ByEarthGroupedList(
    groupedEntries: Map<EarthId, List<TimelineEntryRelation>>,
    onCardClick: (TimelineEntryRelation) -> Unit,
    onToggleWatched: (String, Boolean) -> Unit,
    onIncrementEpisode: (String) -> Unit,
    onConfirmAutoPlacement: (String) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        groupedEntries.forEach { (earth, earthItems) ->
            stickyHeader(key = "header_${earth.name}") {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = earth.canonicalName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = earth.badgeColor()
                            )
                            Text(
                                text = earth.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${earthItems.count { it.isWatched }}/${earthItems.size}",
                            style = MaterialTheme.typography.labelLarge,
                            color = earth.badgeColor()
                        )
                    }
                }
            }

            items(
                items = earthItems,
                key = { it.catalog.tmdbId }
            ) { entry ->
                TimelineEntryCard(
                    positionNumber = null,
                    entry = entry,
                    isDragEnabled = false,
                    isHighlightedDropTarget = false,
                    onCardClick = { onCardClick(entry) },
                    onToggleWatched = { onToggleWatched(entry.catalog.tmdbId, !entry.isWatched) },
                    onIncrementEpisode = { onIncrementEpisode(entry.catalog.tmdbId) },
                    onConfirmAutoPlacement = { onConfirmAutoPlacement(entry.catalog.tmdbId) },
                    onStepMoveUp = null,
                    onStepMoveDown = null,
                    dragHandleModifier = Modifier
                )
            }
        }
    }
}

@Composable
private fun TimelineEntryCard(
    positionNumber: Int?,
    entry: TimelineEntryRelation,
    isDragEnabled: Boolean,
    isHighlightedDropTarget: Boolean,
    onCardClick: () -> Unit,
    onToggleWatched: () -> Unit,
    onIncrementEpisode: () -> Unit,
    onConfirmAutoPlacement: () -> Unit,
    onStepMoveUp: (() -> Unit)?,
    onStepMoveDown: (() -> Unit)?,
    dragHandleModifier: Modifier
) {
    val earthAccent = entry.catalog.earthId.badgeColor()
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
        modifier = Modifier
            .fillMaxWidth()
            .then(borderMod)
            .clickable(onClick = onCardClick)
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
                Box(
                    modifier = Modifier
                        .width(68.dp)
                        .height(100.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center
                ) {
                    if (!entry.catalog.posterUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = entry.catalog.posterUrl,
                            contentDescription = entry.catalog.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(
                            text = entry.catalog.earthId.canonicalName.replace("Earth-", "E-"),
                            style = MaterialTheme.typography.labelMedium,
                            color = earthAccent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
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
                        Surface(
                            color = earthAccent.copy(alpha = 0.18f),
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
                                text = "Year ${entry.catalog.inUniverseYearStart}",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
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

                    Text(
                        text = "${entry.catalog.mediaType.displayLabel} • ${entry.catalog.releaseDate ?: "TBA"} • ${entry.catalog.sagaName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    // Episode-level progress bar or Post-Credits Stinger pill
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (entry.isTvMultiEpisode) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "Ep ${entry.effectiveWatchedEpisodes}/${entry.totalEpisodes}",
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
                                        text = "${entry.catalog.postCreditsCount} Stinger${if (entry.catalog.postCreditsCount == 1) "" else "s"}",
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

                    if (!entry.showNewAutoPlacedBadge) {
                        Text(
                            text = entry.catalog.placementReasoning,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    entry.watchState?.let { ws ->
                        if (ws.personalRating != null || ws.watchedWithTags.isNotEmpty() || ws.continuityNotes.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(top = 2.dp)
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
                                if (ws.watchedWithTags.isNotEmpty()) {
                                    Text(
                                        text = ws.watchedWithTags.take(2).joinToString(" • "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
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
