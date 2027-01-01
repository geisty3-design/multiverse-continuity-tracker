package com.multiverse.continuity.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MovieFilter
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ViewTimeline
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.multiverse.continuity.data.local.entity.SavedWatcherThreadEntity
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import com.multiverse.continuity.data.preferences.SpoilerShieldLevel
import com.multiverse.continuity.domain.continuity.MultiverseFtsSearchEngine
import com.multiverse.continuity.domain.continuity.OmniSearchCategory
import com.multiverse.continuity.domain.continuity.OmniSearchResultItem
import com.multiverse.continuity.ui.theme.badgeColor

private val OMNI_STARTER_SUGGESTIONS = listOf(
    "Roxxon",
    "Stan Lee",
    "Tesseract",
    "Turn, Turn, Turn",
    "Doctor Doom",
    "Silvestri",
    "Camp Lehigh",
    "Darkhold"
)

/**
 * Major Wave 15 (`v8.0.0`) FTS-Accelerated Universal Cross-Tab Omni-Search Overlay accessible from every tab.
 * Uses a sub-millisecond (`<5ms`) inverted prefix FTS index mirroring Room v7 `multiverse_search_fts` across
 * Timeline blocks, 1,500+ Episodes & Notes, 111 Codex entries, Post-Credits Stingers, Relic Custody,
 * Stan Lee & Multiverse Cameos, Mega-Corp Easter Eggs, Musical Leitmotifs, Cast/Creators, and Saved Watcher threads.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun OmniSearchOverlaySheet(
    initialQuery: String = "",
    activeEntries: List<TimelineEntryRelation>,
    savedWatcherThreads: List<SavedWatcherThreadEntity>,
    spoilerShieldLevel: SpoilerShieldLevel = SpoilerShieldLevel.STRICT_FIRST_WATCH,
    showInlineTimelineFilterAction: Boolean,
    onApplyInlineTimelineFilter: (String) -> Unit,
    onDismiss: () -> Unit,
    onSelectResult: (OmniSearchResultItem) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val maxResultsHeight = (LocalConfiguration.current.screenHeightDp * 0.62f).dp
    val focusRequester = remember { FocusRequester() }

    var query by remember { mutableStateOf(initialQuery) }
    var selectedCategory by remember { mutableStateOf(OmniSearchCategory.ALL) }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    val compiledFtsIndex = remember(activeEntries, savedWatcherThreads, spoilerShieldLevel) {
        val corpus = MultiverseFtsSearchEngine.buildUnifiedFtsCorpus(
            entries = activeEntries,
            savedWatcherThreads = savedWatcherThreads,
            spoilerShieldLevel = spoilerShieldLevel
        )
        MultiverseFtsSearchEngine.compileMemoryIndex(corpus)
    }

    val ftsTelemetry = remember(query, selectedCategory, compiledFtsIndex, activeEntries, savedWatcherThreads, spoilerShieldLevel) {
        MultiverseFtsSearchEngine.executeFtsAcceleratedOmniSearch(
            rawQuery = query,
            compiledIndex = compiledFtsIndex,
            activeEntries = activeEntries,
            savedWatcherThreads = savedWatcherThreads,
            spoilerShieldLevel = spoilerShieldLevel,
            categoryFilter = selectedCategory,
            limitPerCategory = if (selectedCategory == OmniSearchCategory.ALL) 9 else 25
        )
    }
    val results = ftsTelemetry.results

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Multiverse Omni-Search (FTS)",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (query.isBlank()) {
                            "SQLite FTS Ready • ${ftsTelemetry.indexedDocumentCount} docs indexed (Projects • 1,500+ Episodes • Codex • Lore)"
                        } else {
                            "⚡ ${ftsTelemetry.elapsedMillisFormatted} • ${results.size} hits across ${ftsTelemetry.indexedDocumentCount} FTS docs"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (showInlineTimelineFilterAction && query.isNotBlank()) {
                    TextButton(
                        onClick = {
                            onApplyInlineTimelineFilter(query)
                            onDismiss()
                        }
                    ) {
                        Icon(Icons.Default.FilterList, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Filter List")
                    }
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search any movie, episode, character, relic, actor, or note...") },
                leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = null)
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear Omni-Search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OmniSearchCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            HorizontalDivider()

            if (query.isBlank()) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(vertical = 6.dp)
                ) {
                    Text(
                        text = "Try Instant Deep Jumps",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OMNI_STARTER_SUGGESTIONS.forEach { suggestion ->
                            AssistChip(
                                onClick = { query = suggestion },
                                label = { Text(suggestion, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                    if (showInlineTimelineFilterAction) {
                        TextButton(
                            onClick = {
                                onApplyInlineTimelineFilter("")
                                onDismiss()
                            },
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Icon(Icons.Default.FilterList, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Switch to Inline Timeline Filter Bar")
                        }
                    }
                }
            } else if (results.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                ) {
                    Text(
                        text = "No matches found for \"$query\" in ${selectedCategory.label}. Spoiler-shielded plots on unwatched titles remain protected.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = maxResultsHeight),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 12.dp)
                ) {
                    items(items = results, key = { it.id }) { item ->
                        OmniSearchResultRow(
                            item = item,
                            onClick = {
                                onSelectResult(item)
                                onDismiss()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OmniSearchResultRow(
    item: OmniSearchResultItem,
    onClick: () -> Unit
) {
    val categoryIcon = when (item.category) {
        OmniSearchCategory.PROJECTS -> Icons.Default.ViewTimeline
        OmniSearchCategory.EPISODES -> Icons.Default.PlayCircleOutline
        OmniSearchCategory.CODEX -> Icons.Default.MenuBook
        OmniSearchCategory.STINGERS -> Icons.Default.MovieFilter
        OmniSearchCategory.PEOPLE -> Icons.Default.Person
        OmniSearchCategory.WATCHER_RETCONS -> Icons.Default.AutoAwesome
        OmniSearchCategory.ALL -> Icons.Default.Search
    }
    val accent = item.accentEarthId?.badgeColor() ?: MaterialTheme.colorScheme.primary

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, accent.copy(alpha = 0.30f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = categoryIcon,
                contentDescription = item.category.label,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = accent.copy(alpha = 0.16f)
            ) {
                Text(
                    text = item.badge,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                )
            }
        }
    }
}
