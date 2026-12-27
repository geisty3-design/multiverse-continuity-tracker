package com.multiverse.continuity.ui.prep

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.PlaylistAddCheck
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.multiverse.continuity.data.local.entity.CustomWatchlistEntity
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import com.multiverse.continuity.data.repository.CoWatchComparisonReport
import com.multiverse.continuity.data.repository.WatchPartyTimeBudget
import com.multiverse.continuity.data.repository.WatchStateBackupManager
import com.multiverse.continuity.domain.continuity.BingePaceCalculator
import com.multiverse.continuity.domain.continuity.ContinuityGraphAnalyzer
import com.multiverse.continuity.ui.lore.PremieresCountdownSection
import com.multiverse.continuity.ui.lore.ThematicTracksSection
import com.multiverse.continuity.ui.theme.badgeColor
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

enum class PlanHubSection(val label: String) {
    EVENT_PREP("Event Prep"),
    PLAYLISTS("Playlists"),
    PREMIERES("Premieres"),
    WATCH_PARTY("Watch Party")
}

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

/**
 * Unified "Plan" Destination consolidating everything related to deciding what to watch next:
 * 1. Event Prep (Prerequisite Checklist & Weekly Marvel Night Calendar Scheduler)
 * 2. Playlists (Curated Thematic Tracks, Custom Watchlists & MWL1 Share Codes)
 * 3. Premieres (Upcoming Marvel Theatrical & Disney+ Premiere Countdown Radar)
 * 4. Watch Party (Tonight's Solo/Group Time-Budget Picker & Living-Room Co-Watch Pairing Matcher)
 */
@Composable
fun PrepPlannerScreen(
    activeEntries: List<TimelineEntryRelation>,
    initialTargetTmdbId: String?,
    requestedSection: PlanHubSection? = null,
    onConsumeRequestedSection: () -> Unit = {},
    customWatchlists: List<CustomWatchlistEntity> = emptyList(),
    onSaveCustomWatchlist: (CustomWatchlistEntity) -> Unit = {},
    onDeleteCustomWatchlist: (String) -> Unit = {},
    myCoWatchPairingCode: String? = null,
    coWatchReport: CoWatchComparisonReport? = null,
    onGenerateCoWatchCode: () -> Unit = {},
    onComparePartnerCode: (String) -> Unit = {},
    onComparePartnerJsonUri: (Uri) -> Unit = {},
    onClearCoWatchReport: () -> Unit = {},
    onSelectEntryForSheet: (TimelineEntryRelation) -> Unit,
    onToggleWatched: (String, Boolean) -> Unit,
    onIncrementEpisode: (String) -> Unit
) {
    var selectedSection by rememberSaveable { mutableStateOf(PlanHubSection.EVENT_PREP) }
    var selectedTargetId by rememberSaveable {
        mutableStateOf(initialTargetTmdbId ?: "movie:1003596")
    }

    LaunchedEffect(initialTargetTmdbId) {
        if (!initialTargetTmdbId.isNullOrBlank()) {
            selectedTargetId = initialTargetTmdbId
            selectedSection = PlanHubSection.EVENT_PREP
        }
    }

    LaunchedEffect(requestedSection) {
        if (requestedSection != null) {
            selectedSection = requestedSection
            onConsumeRequestedSection()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            val tabs = PlanHubSection.entries
            tabs.forEachIndexed { idx, tab ->
                SegmentedButton(
                    shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
                    selected = selectedSection == tab,
                    onClick = { selectedSection = tab },
                    icon = {},
                    label = {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }
        }

        when (selectedSection) {
            PlanHubSection.EVENT_PREP -> EventPrepChecklistSubScreen(
                activeEntries = activeEntries,
                selectedTargetId = selectedTargetId,
                onSelectTargetId = { selectedTargetId = it },
                onSelectEntryForSheet = onSelectEntryForSheet,
                onToggleWatched = onToggleWatched,
                onIncrementEpisode = onIncrementEpisode
            )

            PlanHubSection.PLAYLISTS -> ThematicTracksSection(
                activeEntries = activeEntries,
                customWatchlists = customWatchlists,
                onOpenWatchLog = onSelectEntryForSheet,
                onToggleWatched = onToggleWatched,
                onSaveCustomWatchlist = onSaveCustomWatchlist,
                onDeleteCustomWatchlist = onDeleteCustomWatchlist
            )

            PlanHubSection.PREMIERES -> PremieresCountdownSection(
                activeEntries = activeEntries,
                onOpenWatchLog = onSelectEntryForSheet,
                onJumpToPrepPlanner = { targetId ->
                    selectedTargetId = targetId
                    selectedSection = PlanHubSection.EVENT_PREP
                }
            )

            PlanHubSection.WATCH_PARTY -> WatchPartyAndCoWatchSubScreen(
                activeEntries = activeEntries,
                myCoWatchPairingCode = myCoWatchPairingCode,
                coWatchReport = coWatchReport,
                onGenerateCoWatchCode = onGenerateCoWatchCode,
                onComparePartnerCode = onComparePartnerCode,
                onComparePartnerJsonUri = onComparePartnerJsonUri,
                onClearCoWatchReport = onClearCoWatchReport,
                onOpenEntryDetails = onSelectEntryForSheet
            )
        }
    }
}

@Composable
private fun EventPrepChecklistSubScreen(
    activeEntries: List<TimelineEntryRelation>,
    selectedTargetId: String,
    onSelectTargetId: (String) -> Unit,
    onSelectEntryForSheet: (TimelineEntryRelation) -> Unit,
    onToggleWatched: (String, Boolean) -> Unit,
    onIncrementEpisode: (String) -> Unit
) {
    val context = LocalContext.current
    val eligibleTargets = remember(activeEntries) {
        activeEntries.filter { it.catalog.prerequisiteTmdbIds.isNotEmpty() }
            .sortedByDescending { it.effectiveNarrativeSortKey }
    }

    LaunchedEffect(eligibleTargets, selectedTargetId) {
        if (eligibleTargets.isNotEmpty() && eligibleTargets.none { it.catalog.tmdbId == selectedTargetId }) {
            onSelectTargetId(eligibleTargets.first().catalog.tmdbId)
        }
    }

    var includeTransitiveChain by rememberSaveable { mutableStateOf(true) }
    var unwatchedOnly by rememberSaveable { mutableStateOf(true) }
    var hoursPerDay by rememberSaveable { mutableFloatStateOf(2.5f) }
    var targetDropdownExpanded by remember { mutableStateOf(false) }
    // Default collapsed so the actual Prerequisite Watchlist is immediately visible without clutter!
    var expandSchedulerCard by rememberSaveable { mutableStateOf(false) }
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
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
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
                            text = "Event Prerequisite Checklist",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val featured = ContinuityGraphAnalyzer.FEATURED_MILESTONE_IDS
                            .mapNotNull { fid -> activeEntries.firstOrNull { it.catalog.tmdbId == fid } }
                        featured.forEach { milestone ->
                            FilterChip(
                                selected = selectedTargetId == milestone.catalog.tmdbId,
                                onClick = { onSelectTargetId(milestone.catalog.tmdbId) },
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

                    Box(modifier = Modifier.fillMaxWidth()) {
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
                        DropdownMenu(
                            expanded = targetDropdownExpanded,
                            onDismissRequest = { targetDropdownExpanded = false }
                        ) {
                            eligibleTargets.forEach { item ->
                                DropdownMenuItem(
                                    text = {
                                        Text("${item.catalog.title} (${item.catalog.earthId.canonicalName})")
                                    },
                                    onClick = {
                                        onSelectTargetId(item.catalog.tmdbId)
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
                            label = { Text("Direct Only", style = MaterialTheme.typography.labelSmall) }
                        )
                        FilterChip(
                            selected = includeTransitiveChain,
                            onClick = { includeTransitiveChain = true },
                            label = { Text("Full Chain", style = MaterialTheme.typography.labelSmall) }
                        )
                        FilterChip(
                            selected = unwatchedOnly,
                            onClick = { unwatchedOnly = !unwatchedOnly },
                            label = { Text("Unwatched", style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }
        }

        prepPlan?.let { plan ->
            val unwatchedItems = plan.orderedPrerequisites.filter { !it.isWatched }
            val deadlinePace = BingePaceCalculator.computeDeadlinePace(
                remainingMinutes = plan.remainingRuntimeMinutes,
                unwatchedChecklist = unwatchedItems,
                targetReleaseDateIso = plan.targetEntry.catalog.releaseDate,
                fallbackHorizonDays = fallbackHorizonDays
            )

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
                                    "Remaining: ${remHours}h ${remMins}m • ~${plan.estimatedDaysToFinish} days at ${"%.1f".format(hoursPerDay)}h/day"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        // Collapsible Pace Slider & Weekly Calendar Scheduler inside one tidy expandable row
                        if (unwatchedItems.isNotEmpty()) {
                            HorizontalDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { expandSchedulerCard = !expandSchedulerCard },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(
                                        imageVector = Icons.Default.CalendarMonth,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Pace Slider & Weekly Calendar Scheduler",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Icon(
                                    imageVector = if (expandSchedulerCard) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = if (expandSchedulerCard) "Collapse" else "Expand"
                                )
                            }

                            if (expandSchedulerCard) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Daily Pace: ${"%.1f".format(hoursPerDay)} hrs/day",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                    if (deadlinePace.requiredMinutesPerDay > 0) {
                                        AssistChip(
                                            onClick = {
                                                val exactHrs = (deadlinePace.requiredMinutesPerDay / 60f).coerceIn(0.5f, 8.0f)
                                                hoursPerDay = ((exactHrs * 2f).roundToInt() / 2f).coerceIn(0.5f, 8.0f)
                                            },
                                            label = { Text("Match Deadline", style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                                Slider(
                                    value = hoursPerDay,
                                    onValueChange = { raw -> hoursPerDay = (raw * 2f).roundToInt() / 2f },
                                    valueRange = 0.5f..8.0f,
                                    steps = 14
                                )

                                if (!deadlinePace.usingPremiereReleaseDate) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                                        Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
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
                                        Icon(Icons.Default.IosShare, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Export .ics", maxLines = 1)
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
                            text = "Every prerequisite in this continuity chain is watched! Toggle 'Unwatched' off above to review completed steps.",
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

/**
 * Tonight's Watch-Party Picker (works immediately solo OR jointly when paired with a friend/family member)
 * + Living-Room MCT1 Pairing Code Matcher (moved out of Settings into Plan -> Watch Party!).
 */
@Composable
private fun WatchPartyAndCoWatchSubScreen(
    activeEntries: List<TimelineEntryRelation>,
    myCoWatchPairingCode: String?,
    coWatchReport: CoWatchComparisonReport?,
    onGenerateCoWatchCode: () -> Unit,
    onComparePartnerCode: (String) -> Unit,
    onComparePartnerJsonUri: (Uri) -> Unit,
    onClearCoWatchReport: () -> Unit,
    onOpenEntryDetails: (TimelineEntryRelation) -> Unit
) {
    val context = LocalContext.current
    var partyBudget by remember { mutableStateOf(WatchPartyTimeBudget.ANY) }
    var partySpinSeed by remember { mutableIntStateOf(0) }
    var partnerCodeInput by remember { mutableStateOf("") }

    val coWatchSafLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onComparePartnerJsonUri(uri)
    }

    val soloUnwatchedQueue = remember(activeEntries) {
        activeEntries
            .filter { !it.isWatched }
            .sortedBy { it.effectiveNarrativeSortKey }
    }

    val activeCandidatePool = coWatchReport?.upNextTogetherQueue?.takeIf { it.isNotEmpty() } ?: soloUnwatchedQueue
    val pickedTonight = remember(activeCandidatePool, partyBudget, partySpinSeed) {
        WatchStateBackupManager.pickWatchPartyCandidate(
            togetherQueue = activeCandidatePool,
            budget = partyBudget,
            seedOffset = partySpinSeed
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Card 1: Instant Tonight's Watch-Party Picker (Solo or Co-Watch!)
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
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Tonight's Watch-Party Picker",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (coWatchReport != null) {
                                    "Picking from ${coWatchReport.upNextTogetherQueue.size} joint unwatched titles"
                                } else {
                                    "Picking from your next unwatched continuity queue (pair below for 2+ viewers)"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FilledTonalButton(onClick = { partySpinSeed += 1 }) {
                            Icon(Icons.Default.Casino, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Spin")
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        WatchPartyTimeBudget.entries.forEach { b ->
                            FilterChip(
                                selected = partyBudget == b,
                                onClick = {
                                    partyBudget = b
                                    partySpinSeed = 0
                                },
                                label = { Text(b.label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    pickedTonight?.let { winner ->
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenEntryDetails(winner) }
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "🍿 Tonight's Pick: ${winner.catalog.title}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "${winner.catalog.earthId.canonicalName} • ${winner.remainingRuntimeMinutes}m • ${winner.catalog.sagaName} • Tap for Details",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
            }
        }

        // Card 2: Living-Room Co-Watch Pairing Matcher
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
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Group,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Co-Watch Pairing Matcher",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Compare watched Marvel logs with a partner or friend via a compact MCT1 code or JSON backup to find what neither of you has seen yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onGenerateCoWatchCode,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.QrCode2, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("My Pairing Code")
                        }
                        OutlinedButton(
                            onClick = {
                                coWatchSafLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Group, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Compare JSON")
                        }
                    }

                    myCoWatchPairingCode?.let { myCode ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                PairingMatrixBadge(code = myCode)
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Your Co-Watch Code",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = myCode,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        AssistChip(
                                            onClick = {
                                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                cm.setPrimaryClip(ClipData.newPlainText("Multiverse Co-Watch Code", myCode))
                                            },
                                            leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp)) },
                                            label = { Text("Copy") }
                                        )
                                        AssistChip(
                                            onClick = {
                                                val send = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_TEXT, myCode)
                                                }
                                                context.startActivity(Intent.createChooser(send, "Share Co-Watch Code"))
                                            },
                                            leadingIcon = { Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(14.dp)) },
                                            label = { Text("Send") }
                                        )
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
                            value = partnerCodeInput,
                            onValueChange = { partnerCodeInput = it },
                            label = { Text("Paste Partner MCT1:... Code") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { onComparePartnerCode(partnerCodeInput) },
                            enabled = partnerCodeInput.isNotBlank()
                        ) {
                            Text("Match")
                        }
                    }

                    coWatchReport?.let { report ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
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
                                    Column {
                                        Text(
                                            text = "${report.compatibilityPercent}% Continuity Overlap",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "Both: ${report.bothWatchedCount} • Only You: ${report.onlyYouWatchedCount} • Partner: ${report.onlyPartnerWatchedCount} • Together Next: ${report.neitherWatchedCount}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    TextButton(onClick = onClearCoWatchReport) {
                                        Text("Clear")
                                    }
                                }

                                if (report.upNextTogetherQueue.isNotEmpty()) {
                                    HorizontalDivider()
                                    Text(
                                        text = "Up Next Together Queue:",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    report.upNextTogetherQueue.take(5).forEachIndexed { idx, item ->
                                        val epSuffix = item.catalog.episodeRangeLabel
                                            .takeIf { it.isNotBlank() }
                                            ?.let { " ($it)" }
                                            .orEmpty()
                                        Text(
                                            text = "${idx + 1}. ${item.catalog.title}$epSuffix • ${item.catalog.earthId.canonicalName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.clickable { onOpenEntryDetails(item) }
                                        )
                                    }
                                }

                                if (report.partnerCatchUpForDoomsday.isNotEmpty()) {
                                    HorizontalDivider()
                                    Text(
                                        text = "Avengers: Doomsday Joint Catch-Up (${report.partnerCatchUpForDoomsday.size} left)",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    report.partnerCatchUpForDoomsday.take(5).forEach { item ->
                                        val whoNeeds = if (!item.isWatched) "Wait for Watch-Party" else "Partner Needs Catch-Up"
                                        Text(
                                            text = "• ${item.catalog.title} ($whoNeeds)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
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
private fun PairingMatrixBadge(code: String) {
    Canvas(
        modifier = Modifier
            .size(72.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White)
            .padding(6.dp)
    ) {
        val grid = 13
        val cell = size.width / grid
        fun drawFinder(startCol: Int, startRow: Int) {
            for (r in 0..3) {
                for (c in 0..3) {
                    val border = r == 0 || r == 3 || c == 0 || c == 3 || (r in 1..2 && c in 1..2)
                    if (border) {
                        drawRect(
                            color = Color(0xFF0F172A),
                            topLeft = Offset((startCol + c) * cell, (startRow + r) * cell),
                            size = Size(cell * 0.92f, cell * 0.92f)
                        )
                    }
                }
            }
        }
        drawFinder(0, 0)
        drawFinder(grid - 4, 0)
        drawFinder(0, grid - 4)

        val bytes = code.encodeToByteArray()
        for (r in 0 until grid) {
            for (c in 0 until grid) {
                val inCorner = (r < 4 && c < 4) || (r < 4 && c >= grid - 4) || (r >= grid - 4 && c < 4)
                if (!inCorner) {
                    val bitIdx = (r * grid + c) % (bytes.size * 8).coerceAtLeast(1)
                    val b = bytes.getOrElse(bitIdx / 8) { 0 }.toInt()
                    val on = ((b shr (bitIdx % 8)) and 1) == 1
                    if (on) {
                        drawRect(
                            color = Color(0xFF0F172A),
                            topLeft = Offset(c * cell, r * cell),
                            size = Size(cell * 0.88f, cell * 0.88f)
                        )
                    }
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
                        text = "Step $stepNumber • ${entry.catalog.earthId.canonicalName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = earthColor,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (entry.isWatched) {
                            "• Done ✓"
                        } else if (remHours > 0) {
                            "• ${remHours}h ${remMins}m left"
                        } else {
                            "• ${remMins}m left"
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
                } else {
                    Text(
                        text = entry.catalog.placementReasoning,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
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
