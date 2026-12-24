package com.multiverse.continuity.ui.timeline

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
    onResetPin: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val existing = entry.watchState

    var isWatched by remember(entry.catalog.tmdbId) {
        mutableStateOf(existing?.isWatched ?: false)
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
                text = "${entry.catalog.earthId.canonicalName} • In-Universe ${entry.catalog.inUniverseYearStart} • ${entry.catalog.mediaType.displayLabel}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = entry.catalog.placementReasoning,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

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
                        if (checked && watchedDate.isBlank()) {
                            watchedDate = LocalDate.now().toString()
                        }
                    }
                )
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
                    placeholder = { Text("2026-12-24") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                AssistChip(
                    onClick = {
                        watchedDate = LocalDate.now().toString()
                        isWatched = true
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
                        onSave(
                            UserWatchStateEntity(
                                tmdbId = entry.catalog.tmdbId,
                                isWatched = isWatched,
                                watchedDate = watchedDate.trim().takeIf { it.isNotEmpty() },
                                watchedWithTags = selectedTags.toList(),
                                personalRating = if (hasRating) ratingValue else null,
                                continuityNotes = continuityNotes.trim(),
                                customSortOverrideKey = existing?.customSortOverrideKey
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
