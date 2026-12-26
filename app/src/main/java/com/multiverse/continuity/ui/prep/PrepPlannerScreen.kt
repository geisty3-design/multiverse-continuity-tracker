package com.multiverse.continuity.ui.prep

import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.PlaylistAddCheck
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import com.multiverse.continuity.domain.continuity.BingePaceCalculator
import com.multiverse.continuity.domain.continuity.ContinuityGraphAnalyzer
import com.multiverse.continuity.ui.theme.badgeColor
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

private val MARVEL_NIGHT_DAYS = listOf(
    DayOfWeek.FRIDAY to "Fri",
    DayOfWeek.SATURDAY to "Sat",
    DayOfWeek.SUNDAY to "Sun",
    DayOfWeek.WEDNESDAY to "Wed",
    DayOfWeek.THURSDAY to "Thu"
)

private val FALLBACK_HORIZONS = listOf(
    30L to "30 Days",
    60L to "60 Days",
    90L to "90 Days",
    180L to "6 Months"
)

@Composable
fun PrepPlannerScreen(
    activeEntries: List<TimelineEntryRelation>,
    initialTargetTmdbId: String?,
    onSelectEntryForSheet: (TimelineEntryRelation) -> Unit,
    onToggleWatched: (String, Boolean) -> Unit,
    onIncrementEpisode: (String) -> Unit
) {
    val context = LocalContext.current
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
    var expandSchedulerCard by rememberSaveable { mutableStateOf(true) }
    var selectedNightDayName by rememberSaveable { mutableStateOf(DayOfWeek.FRIDAY.name) }
    var fallbackHorizonDays by rememberSaveable { mutableLongStateOf(60L) }

    val preferredDay = remember(selectedNightDayName) {
        runCatching { DayOfWeek.valueOf(selectedNightDayName) }.getOrDefault(DayOfWeek.FRIDAY)
    }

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

                    androidx.compose.foundation.layout.Box(modifier = Modifier.fillMaxWidth()) {
                        val currentTitle = activeEntries
                            .firstOrNull { it.catalog.tmdbId == selectedTargetId }
                            ?.catalog?.title ?: "Select Target Project"

                        OutlinedButton(
                            onClick = { targetDropdownExpanded = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Target: $currentTitle",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        androidx.compose.material3.DropdownMenu(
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
            val unwatchedItems = remember(plan) {
                plan.orderedChecklist.filter { !it.isWatched }
            }
            val deadlinePace = remember(plan, fallbackHorizonDays) {
                BingePaceCalculator.computeDeadlinePace(
                    remainingMinutes = plan.remainingRuntimeMinutes,
                    unwatchedChecklist = unwatchedItems,
                    targetReleaseDateIso = plan.targetEntry.catalog.releaseDate,
                    fallbackHorizonDays = fallbackHorizonDays
                )
            }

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
                                    "Premiere date: ${plan.targetEntry.catalog.releaseDate} • Pick a custom binge horizon below."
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
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Daily Marathon Pace: ${"%.1f".format(hoursPerDay)} hrs/day",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (deadlinePace.requiredMinutesPerDay > 0) {
                                    AssistChip(
                                        onClick = {
                                            val exactHrs = (deadlinePace.requiredMinutesPerDay / 60f).coerceIn(0.5f, 8.0f)
                                            hoursPerDay = ((exactHrs * 2f).roundToInt() / 2f).coerceIn(0.5f, 8.0f)
                                        },
                                        label = {
                                            Text(
                                                text = "Match Deadline Pace",
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                    )
                                }
                            }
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

            // Collapsible Premiere Deadline Binge Pace Calculator & Weekly Marvel Night Calendar Scheduler
            if (unwatchedItems.isNotEmpty()) {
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
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { expandSchedulerCard = !expandSchedulerCard },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CalendarMonth,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "Binge Pace & Weekly Marvel Night Scheduler",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (deadlinePace.usingPremiereReleaseDate) {
                                                "Target Eve: ${deadlinePace.deadlineDate} (${deadlinePace.daysUntilDeadline}d left)"
                                            } else {
                                                "Custom Goal: ${deadlinePace.deadlineDate} (${deadlinePace.daysUntilDeadline}d window)"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = if (expandSchedulerCard) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = if (expandSchedulerCard) "Collapse" else "Expand"
                                )
                            }

                            if (expandSchedulerCard) {
                                if (!deadlinePace.usingPremiereReleaseDate) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        FALLBACK_HORIZONS.forEach { (days, label) ->
                                            FilterChip(
                                                selected = fallbackHorizonDays == days,
                                                onClick = { fallbackHorizonDays = days },
                                                label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text(
                                                text = "${"%.1f".format(deadlinePace.requiredHoursPerWeek)}h/wk",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = "Weekly Pace",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text(
                                                text = "${deadlinePace.requiredMinutesPerDay}m/day",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.tertiary
                                            )
                                            Text(
                                                text = "Daily Pace",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text(
                                                text = "${deadlinePace.weeklyMarvelNightsNeeded} nights",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                            Text(
                                                text = "~2.5h Sessions",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                HorizontalDivider()

                                Text(
                                    text = "Preferred Weekly Marvel Night (7:30 PM):",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    MARVEL_NIGHT_DAYS.forEach { (dow, shortLabel) ->
                                        FilterChip(
                                            selected = preferredDay == dow,
                                            onClick = { selectedNightDayName = dow.name },
                                            label = { Text(shortLabel) }
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            launchWeeklyMarvelNightGoogleCalendar(
                                                context = context,
                                                targetTitle = plan.targetEntry.catalog.title,
                                                unwatchedChecklist = unwatchedItems,
                                                preferredDay = preferredDay,
                                                nightsCount = deadlinePace.weeklyMarvelNightsNeeded.coerceIn(1, 26)
                                            )
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            Icons.Default.CalendarMonth,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Google Calendar", maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            shareWeeklyMarvelNightIcs(
                                                context = context,
                                                targetTitle = plan.targetEntry.catalog.title,
                                                unwatchedChecklist = unwatchedItems,
                                                preferredDay = preferredDay
                                            )
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            Icons.Default.IosShare,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Schedule .ics", maxLines = 1)
                                    }
                                }
                            }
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

private fun launchWeeklyMarvelNightGoogleCalendar(
    context: Context,
    targetTitle: String,
    unwatchedChecklist: List<TimelineEntryRelation>,
    preferredDay: DayOfWeek,
    nightsCount: Int
) {
    runCatching {
        val nextNightDate = LocalDate.now().with(TemporalAdjusters.nextOrSame(preferredDay))
        val zone = ZoneId.systemDefault()
        val startMillis = nextNightDate.atTime(19, 30).atZone(zone).toInstant().toEpochMilli()
        val endMillis = nextNightDate.atTime(22, 0).atZone(zone).toInstant().toEpochMilli()

        val upNextPreview = unwatchedChecklist.take(8).joinToString("\n") { item ->
            val ep = item.catalog.episodeRangeLabel.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
            "• ${item.catalog.title}$ep (${item.catalog.earthId.canonicalName})"
        }
        val byDayCode = preferredDay.name.take(2)
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, "Marvel Continuity Night — Road to $targetTitle")
            putExtra(
                CalendarContract.Events.DESCRIPTION,
                "Weekly Marvel Continuity Rewatch Queue:\n$upNextPreview"
            )
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMillis)
            putExtra(CalendarContract.Events.RRULE, "FREQ=WEEKLY;BYDAY=$byDayCode;COUNT=$nightsCount")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}

private fun shareWeeklyMarvelNightIcs(
    context: Context,
    targetTitle: String,
    unwatchedChecklist: List<TimelineEntryRelation>,
    preferredDay: DayOfWeek
) {
    runCatching {
        val icsBody = BingePaceCalculator.buildWeeklyMarvelNightIcs(
            targetTitle = targetTitle,
            unwatchedChecklist = unwatchedChecklist,
            preferredDayOfWeek = preferredDay
        )
        val dir = File(context.cacheDir, "cloud_vault").apply { mkdirs() }
        val file = File(dir, "marvel_continuity_nights.ics")
        file.writeText(icsBody, Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/calendar"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Marvel Continuity Weekly Schedule ($targetTitle)")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(shareIntent, "Export Weekly Marvel Night Schedule (.ics)")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
