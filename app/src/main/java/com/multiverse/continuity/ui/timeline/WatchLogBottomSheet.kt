package com.multiverse.continuity.ui.timeline

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MovieFilter
import androidx.compose.material.icons.filled.PlaylistAddCheck
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import com.multiverse.continuity.data.local.entity.UserWatchStateEntity
import java.time.LocalDate
import kotlin.math.roundToInt

private val PRESET_WATCH_TAGS = listOf(
    "Opening Night",
    "IMAX",
    "Disney+",
    "Solo",
    "With Friends",
    "Family",
    "Rewatch"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WatchLogBottomSheet(
    entry: TimelineEntryRelation,
    onDismiss: () -> Unit,
    onSave: (UserWatchStateEntity) -> Unit,
    onResetPin: (String) -> Unit,
    onJumpToPrepPlanner: ((String) -> Unit)? = null,
    loadStreamingProviders: (suspend (com.multiverse.continuity.data.local.entity.MediaCatalogEntity) -> List<String>)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val existing = entry.watchState
    val totalEps = entry.totalEpisodes
    var streamingProviders by remember(entry.catalog.tmdbId) { mutableStateOf<List<String>>(emptyList()) }

    androidx.compose.runtime.LaunchedEffect(entry.catalog.tmdbId, loadStreamingProviders) {
        if (loadStreamingProviders != null) {
            streamingProviders = loadStreamingProviders(entry.catalog)
        }
    }

    var isWatched by remember(entry.catalog.tmdbId) {
        mutableStateOf(existing?.isWatched ?: false)
    }
    var watchedEpisodes by remember(entry.catalog.tmdbId) {
        mutableIntStateOf(entry.effectiveWatchedEpisodes)
    }
    var midCreditsWatched by remember(entry.catalog.tmdbId) {
        mutableStateOf(existing?.midCreditsWatched ?: false)
    }
    var postCreditsWatched by remember(entry.catalog.tmdbId) {
        mutableStateOf(existing?.postCreditsWatched ?: false)
    }
    var revealPostCreditsHint by remember(entry.catalog.tmdbId) {
        mutableStateOf(existing?.isWatched == true)
    }
    var watchedDate by remember(entry.catalog.tmdbId) {
        mutableStateOf(existing?.watchedDate.orEmpty())
    }
    var selectedTags by remember(entry.catalog.tmdbId) {
        mutableStateOf(existing?.watchedWithTags?.toSet() ?: emptySet())
    }
    var customTagDraft by remember(entry.catalog.tmdbId) { mutableStateOf("") }
    var hasRating by remember(entry.catalog.tmdbId) {
        mutableStateOf(existing?.personalRating != null)
    }
    var ratingValue by remember(entry.catalog.tmdbId) {
        mutableFloatStateOf(existing?.personalRating ?: 4.0f)
    }
    var continuityNotes by remember(entry.catalog.tmdbId) {
        mutableStateOf(existing?.continuityNotes.orEmpty())
    }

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
            Text(
                text = entry.catalog.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${entry.catalog.earthId.canonicalName} • ${entry.catalog.sagaName} • Year ${entry.catalog.inUniverseYearStart} • ${entry.catalog.runtimeMinutes}m",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )
            if (streamingProviders.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    streamingProviders.forEach { provider ->
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "▶ $provider",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
            if (entry.catalog.episodeRangeLabel.isNotBlank() || entry.catalog.crossoverHandoffNote.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = buildString {
                                append("Interleaved Episode Block")
                                if (entry.catalog.episodeRangeLabel.isNotBlank()) {
                                    append(" • ${entry.catalog.episodeRangeLabel}")
                                }
                                append(" (${entry.totalEpisodes} ep${if (entry.totalEpisodes == 1) "" else "s"})")
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        if (entry.catalog.crossoverHandoffNote.isNotBlank()) {
                            Text(
                                text = entry.catalog.crossoverHandoffNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }
            }
            Text(
                text = entry.catalog.placementReasoning,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (entry.catalog.prerequisiteTmdbIds.isNotEmpty() && onJumpToPrepPlanner != null) {
                OutlinedButton(
                    onClick = {
                        val targetId = entry.catalog.tmdbId
                        onDismiss()
                        onJumpToPrepPlanner(targetId)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.PlaylistAddCheck, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("View Prep Watchlist (${entry.catalog.prerequisiteTmdbIds.size} Direct Prerequisites)")
                }
            }

            if (entry.isUserPinned) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.PushPin,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Custom Pinned Order (${String.format("%.2f", entry.effectiveNarrativeSortKey)})",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                    TextButton(onClick = {
                        onResetPin(entry.catalog.tmdbId)
                        onDismiss()
                    }) {
                        Icon(Icons.Default.RestartAlt, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reset Pin")
                    }
                }
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Watched Status",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Stored in UserWatchStateEntity (never overwritten by sync)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = isWatched,
                    onCheckedChange = { checked ->
                        isWatched = checked
                        watchedEpisodes = if (checked) totalEps else 0
                        if (checked && watchedDate.isBlank()) {
                            watchedDate = LocalDate.now().toString()
                        }
                    }
                )
            }

            // Episode-Level TV Season Progress Tracker
            if (entry.isTvMultiEpisode) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Episode Progress: $watchedEpisodes / $totalEps",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilledTonalIconButton(
                                    onClick = {
                                        val next = (watchedEpisodes - 1).coerceAtLeast(0)
                                        watchedEpisodes = next
                                        isWatched = next >= totalEps
                                    },
                                    enabled = watchedEpisodes > 0
                                ) {
                                    Icon(Icons.Default.Remove, contentDescription = "-1 Episode")
                                }
                                FilledTonalIconButton(
                                    onClick = {
                                        val next = (watchedEpisodes + 1).coerceAtMost(totalEps)
                                        watchedEpisodes = next
                                        if (next >= totalEps) {
                                            isWatched = true
                                            if (watchedDate.isBlank()) {
                                                watchedDate = LocalDate.now().toString()
                                            }
                                        }
                                    },
                                    enabled = watchedEpisodes < totalEps
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "+1 Episode")
                                }
                            }
                        }

                        LinearProgressIndicator(
                            progress = {
                                (watchedEpisodes.toFloat() / totalEps.toFloat()).coerceIn(0f, 1f)
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Mid-Credits & Post-Credits Stinger Checklists + Spoiler-Guarded Continuity Hint
            if (entry.catalog.postCreditsCount > 0 || entry.catalog.postCreditsHint.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.MovieFilter,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Credits Stinger Checklist (${entry.catalog.postCreditsCount} Scene${if (entry.catalog.postCreditsCount == 1) "" else "s"})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable { midCreditsWatched = !midCreditsWatched }
                            ) {
                                Checkbox(
                                    checked = midCreditsWatched,
                                    onCheckedChange = { midCreditsWatched = it }
                                )
                                Text(
                                    text = if (entry.catalog.postCreditsCount == 1) "Credits Stinger" else "Mid-Credits",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }

                            if (entry.catalog.postCreditsCount >= 2) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.clickable { postCreditsWatched = !postCreditsWatched }
                                ) {
                                    Checkbox(
                                        checked = postCreditsWatched,
                                        onCheckedChange = { postCreditsWatched = it }
                                    )
                                    Text(
                                        text = if (entry.catalog.postCreditsCount > 2) {
                                            "Post-Credits (+${entry.catalog.postCreditsCount - 1})"
                                        } else {
                                            "End Post-Credits"
                                        },
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }

                        if (entry.catalog.postCreditsHint.isNotBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { revealPostCreditsHint = !revealPostCreditsHint }
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (revealPostCreditsHint) {
                                            entry.catalog.postCreditsHint
                                        } else {
                                            "Spoiler Shield Active — Tap to reveal post-credits multiverse hook"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (revealPostCreditsHint) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.tertiary
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        imageVector = if (revealPostCreditsHint) {
                                            Icons.Default.VisibilityOff
                                        } else {
                                            Icons.Default.Visibility
                                        },
                                        contentDescription = "Toggle Spoiler Shield",
                                        tint = MaterialTheme.colorScheme.tertiary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = watchedDate,
                    onValueChange = { watchedDate = it },
                    label = { Text("Watched Date (YYYY-MM-DD)") },
                    placeholder = { Text("2026-12-25") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                AssistChip(
                    onClick = {
                        watchedDate = LocalDate.now().toString()
                        isWatched = true
                        watchedEpisodes = totalEps
                    },
                    label = { Text("Today") }
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (hasRating) {
                                "Personal Rating: ${"%.1f".format(ratingValue)} / 5.0"
                            } else {
                                "Personal Rating: Unrated"
                            },
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                    TextButton(onClick = { hasRating = !hasRating }) {
                        Text(if (hasRating) "Clear" else "Add Rating")
                    }
                }
                if (hasRating) {
                    Slider(
                        value = ratingValue,
                        onValueChange = { raw ->
                            ratingValue = (raw * 2f).roundToInt() / 2f
                        },
                        valueRange = 0.5f..5.0f,
                        steps = 8
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Watched With / Viewing Context Tags",
                    style = MaterialTheme.typography.titleSmall
                )
                val allAvailableTags = (PRESET_WATCH_TAGS + selectedTags).distinct()
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    allAvailableTags.forEach { tag ->
                        val selected = tag in selectedTags
                        FilterChip(
                            selected = selected,
                            onClick = {
                                selectedTags = if (selected) selectedTags - tag else selectedTags + tag
                            },
                            label = { Text(tag) },
                            leadingIcon = if (selected) {
                                { Icon(Icons.Default.Check, contentDescription = null) }
                            } else null
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = customTagDraft,
                        onValueChange = { customTagDraft = it },
                        label = { Text("Add custom tag (e.g. Alex, Marathon)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            val clean = customTagDraft.trim()
                            if (clean.isNotEmpty()) {
                                selectedTags = selectedTags + clean
                                customTagDraft = ""
                            }
                        }
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add Tag")
                    }
                }
            }

            OutlinedTextField(
                value = continuityNotes,
                onValueChange = { continuityNotes = it },
                label = { Text("Personal Continuity & Incursion Notes") },
                placeholder = {
                    Text("Track post-credits hooks, Anchor Beings, variant sightings, or rewatch thoughts...")
                },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        val finalEps = if (isWatched) totalEps else watchedEpisodes.coerceIn(0, totalEps)
                        onSave(
                            UserWatchStateEntity(
                                tmdbId = entry.catalog.tmdbId,
                                isWatched = isWatched || finalEps >= totalEps,
                                watchedDate = watchedDate.trim().takeIf { it.isNotEmpty() },
                                watchedWithTags = selectedTags.toList(),
                                personalRating = if (hasRating) ratingValue else null,
                                continuityNotes = continuityNotes.trim(),
                                customSortOverrideKey = existing?.customSortOverrideKey,
                                watchedEpisodesCount = finalEps,
                                midCreditsWatched = midCreditsWatched,
                                postCreditsWatched = postCreditsWatched
                            )
                        )
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Save Watch Log")
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
