package com.multiverse.continuity.ui.prep

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlaylistAddCheck
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import com.multiverse.continuity.domain.continuity.ContinuityGraphAnalyzer
import com.multiverse.continuity.ui.theme.badgeColor
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrepPlannerScreen(
    activeEntries: List<TimelineEntryRelation>,
    initialTargetTmdbId: String?,
    onSelectEntryForSheet: (TimelineEntryRelation) -> Unit,
    onToggleWatched: (String, Boolean) -> Unit,
    onIncrementEpisode: (String) -> Unit
) {
    val eligibleTargets = remember(activeEntries) {
        activeEntries.filter { it.catalog.prerequisiteTmdbIds.isNotEmpty() }
            .sortedByDescending { it.effectiveNarrativeSortKey }
    }

    var selectedTargetId by rememberSaveable {
        mutableStateOf(initialTargetTmdbId ?: "movie:1003596")
    }

    LaunchedEffect(initialTargetTmdbId) {
        if (!initialTargetTmdbId.isNullOrBlank()) {
            selectedTargetId = initialTargetTmdbId
        }
    }

    LaunchedEffect(eligibleTargets) {
        if (eligibleTargets.isNotEmpty() && eligibleTargets.none { it.catalog.tmdbId == selectedTargetId }) {
            selectedTargetId = eligibleTargets.first().catalog.tmdbId
        }
    }

    var includeTransitiveChain by rememberSaveable { mutableStateOf(true) }
    var unwatchedOnly by rememberSaveable { mutableStateOf(true) }
    var hoursPerDay by rememberSaveable { mutableFloatStateOf(2.5f) }
    var targetDropdownExpanded by remember { mutableStateOf(false) }

    val prepPlan = remember(
        activeEntries,
        selectedTargetId,
        includeTransitiveChain,
        unwatchedOnly,
        hoursPerDay
    ) {
        ContinuityGraphAnalyzer.computePrepPlan(
            targetTmdbId = selectedTargetId,
            allActiveEntries = activeEntries,
            includeTransitiveChain = includeTransitiveChain,
            unwatchedOnly = unwatchedOnly,
            dailyHoursBudget = hoursPerDay
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.PlaylistAddCheck,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Prep Watchlist & Marathon Planner",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = "Quick-Pick Crossover Event:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val featured = ContinuityGraphAnalyzer.FEATURED_MILESTONE_IDS
                            .mapNotNull { fid -> activeEntries.firstOrNull { it.catalog.tmdbId == fid } }
                        featured.forEach { milestone ->
                            FilterChip(
                                selected = selectedTargetId == milestone.catalog.tmdbId,
                                onClick = { selectedTargetId = milestone.catalog.tmdbId },
                                label = {
                                    Text(
                                        text = milestone.catalog.title,
                                        maxLines = 1,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            )
                        }
                    }

                    ExposedDropdownMenuBox(
                        expanded = targetDropdownExpanded,
                        onExpandedChange = { targetDropdownExpanded = it }
                    ) {
                        val currentTitle = activeEntries
                            .firstOrNull { it.catalog.tmdbId == selectedTargetId }
                            ?.catalog?.title ?: "Select Target Project"

                        OutlinedTextField(
                            value = currentTitle,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Or Choose Any Project With Prerequisites") },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = targetDropdownExpanded)
                            },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = targetDropdownExpanded,
                            onDismissRequest = { targetDropdownExpanded = false }
                        ) {
                            eligibleTargets.forEach { item ->
                                DropdownMenuItem(
                                    text = {
                                        Text("${item.catalog.title} (${item.catalog.earthId.canonicalName})")
                                    },
                                    onClick = {
                                        selectedTargetId = item.catalog.tmdbId
                                        targetDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = !includeTransitiveChain,
                            onClick = { includeTransitiveChain = false },
                            label = { Text("Direct Essentials") }
                        )
                        FilterChip(
                            selected = includeTransitiveChain,
                            onClick = { includeTransitiveChain = true },
                            label = { Text("Full Story Chain") }
                        )
                        FilterChip(
                            selected = unwatchedOnly,
                            onClick = { unwatchedOnly = !unwatchedOnly },
                            label = { Text("Unwatched Only") }
                        )
                    }
                }
            }
        }

        prepPlan?.let { plan ->
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Readiness: ${plan.completedPrerequisiteCount} / ${plan.totalPrerequisiteCount} Complete",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            val pct = if (plan.totalPrerequisiteCount == 0) 100
                            else ((plan.completedPrerequisiteCount * 100f) / plan.totalPrerequisiteCount).roundToInt()
                            Text(
                                text = "$pct%",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        LinearProgressIndicator(
                            progress = {
                                if (plan.totalPrerequisiteCount == 0) 1f
                                else (plan.completedPrerequisiteCount.toFloat() / plan.totalPrerequisiteCount.toFloat())
                                    .coerceIn(0f, 1f)
                            },
                            modifier = Modifier.fillMaxWidth()
                        )

                        val remHours = plan.remainingRuntimeMinutes / 60
                        val remMins = plan.remainingRuntimeMinutes % 60

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (plan.remainingRuntimeMinutes == 0) {
                                    "You are 100% caught up for ${plan.targetEntry.catalog.title}!"
                                } else {
                                    "Remaining: ${remHours}h ${remMins}m • ~${plan.estimatedDaysToFinish} days (finishes ${plan.projectedFinishDate})"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        plan.daysBeforeRelease?.let { margin ->
                            if (plan.remainingRuntimeMinutes > 0 && margin >= -365) {
                                val releaseNote = if (margin >= 0) {
                                    "On pace to finish $margin days before premiere (${plan.targetEntry.catalog.releaseDate})!"
                                } else {
                                    "Premiere was ${plan.targetEntry.catalog.releaseDate} (${-margin} days past target pace)."
                                }
                                Text(
                                    text = releaseNote,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (margin >= 0) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }

                        Column {
                            Text(
                                text = "Daily Marathon Pace: ${"%.1f".format(hoursPerDay)} hrs/day",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Slider(
                                value = hoursPerDay,
                                onValueChange = { raw ->
                                    hoursPerDay = (raw * 2f).roundToInt() / 2f
                                },
                                valueRange = 0.5f..8.0f,
                                steps = 14
                            )
                        }
                    }
                }
            }

            if (plan.visibleChecklist.isEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Every prerequisite in this continuity chain is watched! Toggle 'Unwatched Only' off to review completed entries.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                itemsIndexed(
                    items = plan.visibleChecklist,
                    key = { _, item -> "prep_${item.catalog.tmdbId}" }
                ) { idx, entry ->
                    PrepChecklistItemCard(
                        stepNumber = idx + 1,
                        entry = entry,
                        onClick = { onSelectEntryForSheet(entry) },
                        onToggleWatched = { onToggleWatched(entry.catalog.tmdbId, !entry.isWatched) },
                        onIncrementEpisode = { onIncrementEpisode(entry.catalog.tmdbId) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PrepChecklistItemCard(
    stepNumber: Int,
    entry: TimelineEntryRelation,
    onClick: () -> Unit,
    onToggleWatched: () -> Unit,
    onIncrementEpisode: () -> Unit
) {
    val earthColor = entry.catalog.earthId.badgeColor()
    val remHours = entry.remainingRuntimeMinutes / 60
    val remMins = entry.remainingRuntimeMinutes % 60

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Step $stepNumber",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        color = earthColor.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = entry.catalog.earthId.canonicalName,
                            style = MaterialTheme.typography.labelSmall,
                            color = earthColor,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = if (entry.isWatched) {
                            "Done"
                        } else if (remHours > 0) {
                            "${remHours}h ${remMins}m left"
                        } else {
                            "${remMins}m left"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }

                Text(
                    text = entry.catalog.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (entry.isTvMultiEpisode) {
                    Text(
                        text = "Episodes: ${entry.effectiveWatchedEpisodes} / ${entry.totalEpisodes}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                Text(
                    text = entry.catalog.placementReasoning,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (entry.isTvMultiEpisode && !entry.isWatched) {
                IconButton(onClick = onIncrementEpisode) {
                    Icon(
                        imageVector = Icons.Default.AddCircleOutline,
                        contentDescription = "+1 Episode",
                        tint = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            IconButton(onClick = onToggleWatched) {
                Icon(
                    imageVector = if (entry.isWatched) {
                        Icons.Default.CheckCircle
                    } else {
                        Icons.Default.RadioButtonUnchecked
                    },
                    contentDescription = "Toggle Watched",
                    tint = if (entry.isWatched) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }
    }
}
