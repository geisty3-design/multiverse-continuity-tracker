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
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlaylistAddCheck
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.rememberCoroutineScope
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
import com.multiverse.continuity.core.model.ContentAdvisoryCatalog
import com.multiverse.continuity.core.qr.QrCodeMatrixEncoder
import com.multiverse.continuity.core.qr.ScannableQrCodeCanvas
import com.multiverse.continuity.data.local.entity.CustomWatchlistEntity
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import com.multiverse.continuity.data.repository.CoWatchComparisonReport
import com.multiverse.continuity.data.repository.WatchPartyTimeBudget
import com.multiverse.continuity.data.repository.WatchStateBackupManager
import com.multiverse.continuity.domain.continuity.BingePaceCalculator
import com.multiverse.continuity.domain.continuity.ContinuityGraphAnalyzer
import com.multiverse.continuity.domain.continuity.ScheduledMarvelNight
import com.multiverse.continuity.domain.continuity.TicketStubMemory
import com.multiverse.continuity.domain.lore.WatcherMoodVibe
import com.multiverse.continuity.ui.components.StreamerDeepLinker
import com.multiverse.continuity.ui.lore.PremieresCountdownSection
import com.multiverse.continuity.ui.lore.ThematicTracksSection
import com.multiverse.continuity.ui.theme.badgeColor
import kotlinx.coroutines.launch
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

enum class PlanHubSection(val label: String) {
    EVENT_PREP("Event Prep"),
    PLAYLISTS("Playlists"),
    PREMIERES("Release Radar"),
    WATCH_PARTY("Watch Party")
}

private val MARVEL_NIGHT_DAYS = listOf(
    DayOfWeek.MONDAY to "Mon",
    DayOfWeek.TUESDAY to "Tue",
    DayOfWeek.WEDNESDAY to "Wed",
    DayOfWeek.THURSDAY to "Thu",
    DayOfWeek.FRIDAY to "Fri",
    DayOfWeek.SATURDAY to "Sat",
    DayOfWeek.SUNDAY to "Sun"
)

private val MARATHON_START_HOURS = listOf(
    19 to "7:00 PM",
    20 to "8:00 PM",
    21 to "9:00 PM"
)

private val MARATHON_SESSION_CAP_MINS = listOf(
    90 to "90m (2 Eps)",
    150 to "2.5h (1 Film)",
    210 to "3.5h (Binge)"
)

private val FALLBACK_HORIZONS = listOf(
    30L to "30 Days",
    60L to "60 Days",
    90L to "90 Days",
    180L to "6 Months"
)

/**
 * Unified "Plan" Destination consolidating everything related to deciding what to watch next:
 * 1. Event Prep (Prerequisite Checklist, Live "Start Today Pace" & Multi-Day Episode-Aware Marathon Calendar Sync)
 * 2. Playlists (Curated Thematic Tracks, Custom Watchlists & MWL1/MWL2 Share Codes)
 * 3. Release Radar (Phase 6 Premiere Hub, Production-Stage Badges, Weekly Episode Drop Tracker & Ticket Stub Vault)
 * 4. Watch Party (Tonight's Solo/Group Time-Budget Picker & Living-Room Co-Watch Pairing Matcher)
 */
@Composable
fun PrepPlannerScreen(
    activeEntries: List<TimelineEntryRelation>,
    initialTargetTmdbId: String?,
    requestedSection: PlanHubSection? = null,
    onConsumeRequestedSection: () -> Unit = {},
    kidSafeFamilyMode: Boolean = false,
    activeProfileName: String = "Primary Canon",
    ticketStubs: List<TicketStubMemory> = emptyList(),
    onDeleteTicketStub: (String) -> Unit = {},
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
                ticketStubs = ticketStubs,
                onDeleteTicketStub = onDeleteTicketStub,
                onOpenWatchLog = onSelectEntryForSheet,
                onJumpToPrepPlanner = { targetId ->
                    selectedTargetId = targetId
                    selectedSection = PlanHubSection.EVENT_PREP
                }
            )

            PlanHubSection.WATCH_PARTY -> WatchPartyAndCoWatchSubScreen(
                activeEntries = activeEntries,
                initialFamilySafe = kidSafeFamilyMode,
                activeProfileName = activeProfileName,
                myCoWatchPairingCode = myCoWatchPairingCode,
                coWatchReport = coWatchReport,
                onGenerateCoWatchCode = onGenerateCoWatchCode,
                onComparePartnerCode = onComparePartnerCode,
                onComparePartnerJsonUri = onComparePartnerJsonUri,
                onClearCoWatchReport = onClearCoWatchReport,
                onOpenEntryDetails = onSelectEntryForSheet,
                onSaveJointWatchlist = { wl ->
                    onSaveCustomWatchlist(wl)
                    selectedSection = PlanHubSection.PLAYLISTS
                }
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
    var selectedDaysCsv by rememberSaveable { mutableStateOf("FRIDAY") }
    var selectedStartHour by rememberSaveable { mutableIntStateOf(20) }
    var selectedSessionCapMins by rememberSaveable { mutableIntStateOf(150) }
    var fallbackHorizonDays by rememberSaveable { mutableLongStateOf(60L) }

    val selectedDaysSet = remember(selectedDaysCsv) {
        selectedDaysCsv.split(",")
            .mapNotNull { raw -> runCatching { DayOfWeek.valueOf(raw.trim()) }.getOrNull() }
            .toSet()
            .ifEmpty { setOf(DayOfWeek.FRIDAY) }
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

    val shortNightFmt = remember { DateTimeFormatter.ofPattern("EEE MMM d") }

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
                fallbackHorizonDays = fallbackHorizonDays,
                sessionMinutes = selectedSessionCapMins
            )
            val startTodayPace = BingePaceCalculator.computeStartTodayPace(
                unwatchedPrerequisites = unwatchedItems,
                targetReleaseDateIso = plan.targetEntry.catalog.releaseDate,
                fallbackHorizonDays = fallbackHorizonDays
            )
            val plannedSessions = BingePaceCalculator.planMultiDayMarathonSchedule(
                unwatchedChecklist = unwatchedItems,
                preferredDaysOfWeek = selectedDaysSet,
                sessionMinutes = selectedSessionCapMins,
                maxSessions = 40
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

                        // Series II Wave 3 #5: Live "Start Today Pace" Tentpole Commitment Banner
                        Surface(
                            color = if (startTodayPace.isPremiereReady) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = startTodayPace.badgeHeadline,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (startTodayPace.isPremiereReady) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.tertiary
                                },
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }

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
                                    "Remaining: ${remHours}h ${remMins}m • ${plannedSessions.size} scheduled sessions"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        // Multi-Day Episode-Aware Marathon Calendar Sync (Wave 3 #1)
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
                                        text = "Marathon Calendar Scheduler & .ics Export (${plannedSessions.size} Nights)",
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
                                Text(
                                    text = "Choose Viewing Days (Multi-Select):",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    MARVEL_NIGHT_DAYS.forEach { (dow, shortLabel) ->
                                        val isSelected = dow in selectedDaysSet
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = {
                                                val next = if (isSelected && selectedDaysSet.size > 1) {
                                                    selectedDaysSet - dow
                                                } else {
                                                    selectedDaysSet + dow
                                                }
                                                selectedDaysCsv = next.joinToString(",") { it.name }
                                            },
                                            label = { Text(shortLabel, style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    MARATHON_SESSION_CAP_MINS.forEach { (mins, label) ->
                                        FilterChip(
                                            selected = selectedSessionCapMins == mins,
                                            onClick = { selectedSessionCapMins = mins },
                                            label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                    MARATHON_START_HOURS.forEach { (hr, label) ->
                                        FilterChip(
                                            selected = selectedStartHour == hr,
                                            onClick = { selectedStartHour = hr },
                                            label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }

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

                                // Preview upcoming scheduled sessions with 1-tap single-event Google Calendar insert!
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    plannedSessions.take(5).forEach { night ->
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceContainer,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "Night #${night.nightNumber} • ${night.date.format(shortNightFmt)} (${night.totalMinutes}m)",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                    Text(
                                                        text = night.titlesSummary,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                TextButton(
                                                    onClick = {
                                                        launchSingleScheduledNightCalendar(
                                                            context = context,
                                                            targetTitle = plan.targetEntry.catalog.title,
                                                            night = night,
                                                            startHour24 = selectedStartHour
                                                        )
                                                    }
                                                ) {
                                                    Text("+ Cal", style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                        }
                                    }
                                    if (plannedSessions.size > 5) {
                                        Text(
                                            text = "+ ${plannedSessions.size - 5} additional scheduled sessions included in .ics / recurring export (finishes ${plannedSessions.last().date.format(shortNightFmt)}).",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            launchMultiDayMarathonGoogleCalendar(
                                                context = context,
                                                targetTitle = plan.targetEntry.catalog.title,
                                                plannedSessions = plannedSessions,
                                                preferredDays = selectedDaysSet,
                                                startHour24 = selectedStartHour,
                                                sessionMinutes = selectedSessionCapMins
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
                                            shareMultiDayMarathonIcs(
                                                context = context,
                                                targetTitle = plan.targetEntry.catalog.title,
                                                unwatchedChecklist = unwatchedItems,
                                                preferredDays = selectedDaysSet,
                                                startHour24 = selectedStartHour,
                                                sessionMinutes = selectedSessionCapMins
                                            )
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.IosShare, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Export All (.ics)", maxLines = 1)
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
 * Wave 8 #1, #2 & #3:
 * - Tonight's Watch-Party Picker 2.0 (Time Budget + Vibe + Family-Safe ≤PG-13 + Streamer Launch + Runner-Ups)
 * - Instant Living-Room Scannable ISO QR Code Co-Watch Pairing (`multiverse://cowatch?code=MCT2:...`)
 */
@Composable
private fun WatchPartyAndCoWatchSubScreen(
    activeEntries: List<TimelineEntryRelation>,
    initialFamilySafe: Boolean,
    activeProfileName: String,
    myCoWatchPairingCode: String?,
    coWatchReport: CoWatchComparisonReport?,
    onGenerateCoWatchCode: () -> Unit,
    onComparePartnerCode: (String) -> Unit,
    onComparePartnerJsonUri: (Uri) -> Unit,
    onClearCoWatchReport: () -> Unit,
    onOpenEntryDetails: (TimelineEntryRelation) -> Unit,
    onSaveJointWatchlist: (CustomWatchlistEntity) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var partyBudget by rememberSaveable { mutableStateOf(WatchPartyTimeBudget.ANY) }
    var partyVibe by rememberSaveable { mutableStateOf(WatcherMoodVibe.ANY) }
    var familySafeOnly by rememberSaveable(initialFamilySafe) { mutableStateOf(initialFamilySafe) }
    var partySpinSeed by rememberSaveable { mutableIntStateOf(0) }
    var partnerCodeInput by remember { mutableStateOf("") }
    var showFullScreenQrModal by remember { mutableStateOf(false) }
    var copiedNotice by remember { mutableStateOf(false) }

    // Auto-prepare the live Co-Watch QR code when entering Watch Party so it's immediately scannable
    LaunchedEffect(myCoWatchPairingCode) {
        if (myCoWatchPairingCode == null) {
            onGenerateCoWatchCode()
        }
    }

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
    val filteredCandidates = remember(activeCandidatePool, partyBudget, partyVibe, familySafeOnly) {
        WatchStateBackupManager.filterWatchPartyCandidates(
            togetherQueue = activeCandidatePool,
            budget = partyBudget,
            vibe = partyVibe,
            familySafeOnly = familySafeOnly
        )
    }
    val pickedIndex = if (filteredCandidates.isEmpty()) 0 else (kotlin.math.abs(partySpinSeed) % filteredCandidates.size)
    val pickedTonight = filteredCandidates.getOrNull(pickedIndex)
    val runnerUps = remember(filteredCandidates, pickedIndex) {
        if (filteredCandidates.size <= 1) {
            emptyList()
        } else {
            (1..minOf(2, filteredCandidates.size - 1)).map { offset ->
                filteredCandidates[(pickedIndex + offset) % filteredCandidates.size]
            }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Card 1: Tonight's Watch-Party Picker 2.0 (Solo or Co-Watch!)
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
                                    "${filteredCandidates.size} matching from ${coWatchReport.upNextTogetherQueue.size} joint unwatched titles"
                                } else {
                                    "${filteredCandidates.size} matching in your next unwatched queue (scan QR below for 2+ viewers)"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FilledTonalButton(
                            onClick = { partySpinSeed += 1 },
                            enabled = filteredCandidates.size > 1
                        ) {
                            Icon(Icons.Default.Casino, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Spin")
                        }
                    }

                    // Row 1: Time Budget + Family-Safe Guardrail
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = familySafeOnly,
                            onClick = {
                                familySafeOnly = !familySafeOnly
                                partySpinSeed = 0
                            },
                            leadingIcon = {
                                Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(14.dp))
                            },
                            label = {
                                Text(
                                    text = "Family ≤PG-13",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (familySafeOnly) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        )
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

                    // Row 2: Mood / Vibe Chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        WatcherMoodVibe.entries.forEach { vibe ->
                            FilterChip(
                                selected = partyVibe == vibe,
                                onClick = {
                                    partyVibe = vibe
                                    partySpinSeed = 0
                                },
                                label = { Text(vibe.label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    if (pickedTonight != null) {
                        val rating = ContentAdvisoryCatalog.ratingFor(pickedTonight.catalog)
                        val isMature = ContentAdvisoryCatalog.isMatureRestricted(pickedTonight.catalog)
                        val streamerTarget = remember(pickedTonight.catalog.tmdbId) {
                            StreamerDeepLinker.resolvePrimaryTarget(pickedTonight.catalog, emptyList())
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenEntryDetails(pickedTonight) }
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "🍿 Tonight's Pick (${pickedIndex + 1}/${filteredCandidates.size})",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (isMature) Color(0xFF7F1D1D) else MaterialTheme.colorScheme.surface.copy(alpha = 0.25f)
                                    ) {
                                        Text(
                                            text = rating,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isMature) Color(0xFFFECACA) else MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = pickedTonight.catalog.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "${pickedTonight.catalog.earthId.canonicalName} • ${pickedTonight.remainingRuntimeMinutes}m • ${pickedTonight.catalog.sagaName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            StreamerDeepLinker.launchForCatalog(context, pickedTonight.catalog, emptyList())
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(streamerTarget.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    OutlinedButton(
                                        onClick = { onOpenEntryDetails(pickedTonight) }
                                    ) {
                                        Text("Details")
                                    }
                                }
                            }
                        }

                        if (runnerUps.isNotEmpty()) {
                            Text(
                                text = "Runner-Up Alternatives:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            runnerUps.forEach { alt ->
                                val altRating = ContentAdvisoryCatalog.ratingFor(alt.catalog)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenEntryDetails(alt) }
                                        .padding(vertical = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "↳ ${alt.catalog.title}",
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${alt.remainingRuntimeMinutes}m • $altRating",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                    } else {
                        Text(
                            text = if (familySafeOnly) {
                                "No unwatched ≤PG-13 titles left in this queue!"
                            } else {
                                "All titles in this queue are watched!"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Wave 18 (v8.3.0): Live Local Watch-Party Room, Blind Rating Reveal, 5x5 Trope Bingo & Recap Poster
        item {
            LiveWatchPartyRoomCard(
                activeEntries = activeEntries,
                activeProfileName = activeProfileName,
                defaultFeature = pickedTonight?.catalog ?: activeEntries.firstOrNull { !it.isWatched }?.catalog,
                secondFeatureCandidate = runnerUps.firstOrNull()?.catalog
            )
        }

        // Card 2: Living-Room Scannable QR Co-Watch Pairing Matcher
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = Icons.Default.QrCode2,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Living-Room QR Co-Watch Pairing",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        TextButton(onClick = onGenerateCoWatchCode) {
                            Text("Refresh QR", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Text(
                        text = "Have your friend or partner point their native Android Camera or Google Lens at your QR code below — it opens Multiverse Continuity Tracker straight into Watch Party and matches both watch logs automatically!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    myCoWatchPairingCode?.let { myCode ->
                        val deepLinkUrl = remember(myCode) {
                            WatchStateBackupManager.buildCoWatchDeepLink(myCode)
                        }
                        val watchedTotal = remember(activeEntries) { activeEntries.count { it.isWatched } }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                ScannableQrCodeCanvas(
                                    payload = deepLinkUrl,
                                    modifier = Modifier
                                        .size(106.dp)
                                        .clickable { showFullScreenQrModal = true }
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "$activeProfileName ($watchedTotal watched)",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = { showFullScreenQrModal = true },
                                            modifier = Modifier.size(26.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.OpenInFull,
                                                contentDescription = "Enlarge QR Code",
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (copiedNotice) "✓ Copied $myCode" else "Tap QR for full-screen living-room scan",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (copiedNotice) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        AssistChip(
                                            onClick = { showFullScreenQrModal = true },
                                            leadingIcon = { Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(14.dp)) },
                                            label = { Text("Big QR", style = MaterialTheme.typography.labelSmall) }
                                        )
                                        AssistChip(
                                            onClick = {
                                                scope.launch {
                                                    QrCodeMatrixEncoder.shareQrCardPng(
                                                        context = context,
                                                        payload = deepLinkUrl,
                                                        title = "$activeProfileName's Co-Watch QR",
                                                        subtitle = "$watchedTotal Marvel Blocks Watched • Scan to Match Continuity",
                                                        badgeText = "MULTIVERSE CO-WATCH PAIRING",
                                                        fileNamePrefix = "cowatch_qr"
                                                    )
                                                }
                                            },
                                            leadingIcon = { Icon(Icons.Default.IosShare, contentDescription = null, modifier = Modifier.size(14.dp)) },
                                            label = { Text("QR Card", style = MaterialTheme.typography.labelSmall) }
                                        )
                                        AssistChip(
                                            onClick = {
                                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                cm.setPrimaryClip(ClipData.newPlainText("Multiverse Co-Watch Code", myCode))
                                                copiedNotice = true
                                            },
                                            leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp)) },
                                            label = { Text("Copy", style = MaterialTheme.typography.labelSmall) }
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
                            label = { Text("Paste Partner MCT2/MCT1 Code or Link") },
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

                    OutlinedButton(
                        onClick = {
                            coWatchSafLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Group, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Or Compare Partner Backup JSON File")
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
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Up Next Together Queue:",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        TextButton(
                                            onClick = {
                                                onSaveJointWatchlist(
                                                    CustomWatchlistEntity(
                                                        listId = "cowatch_${System.currentTimeMillis()}",
                                                        name = "Co-Watch Together (${report.compatibilityPercent}% Match)",
                                                        description = "Joint unwatched queue (${report.upNextTogetherQueue.take(20).size} blocks)",
                                                        tmdbIds = report.upNextTogetherQueue.take(20).map { it.catalog.tmdbId },
                                                        createdAtEpochMs = System.currentTimeMillis()
                                                    )
                                                )
                                            },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                        ) {
                                            Icon(Icons.Default.PlaylistAddCheck, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Save to Playlists", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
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

    if (showFullScreenQrModal && myCoWatchPairingCode != null) {
        val myCode = myCoWatchPairingCode
        val deepLinkUrl = remember(myCode) {
            WatchStateBackupManager.buildCoWatchDeepLink(myCode)
        }
        val watchedTotal = remember(activeEntries) { activeEntries.count { it.isWatched } }
        AlertDialog(
            onDismissRequest = { showFullScreenQrModal = false },
            title = {
                Text(
                    text = "Scan for Instant Co-Watch Match",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ScannableQrCodeCanvas(
                        payload = deepLinkUrl,
                        quietZoneModules = 4,
                        modifier = Modifier.size(248.dp)
                    )
                    Text(
                        text = "$activeProfileName • $watchedTotal watched Marvel blocks",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Point your partner's phone Camera or Google Lens at this screen to automatically launch Watch Party and find what to watch together tonight.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = myCode,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            QrCodeMatrixEncoder.shareQrCardPng(
                                context = context,
                                payload = deepLinkUrl,
                                title = "$activeProfileName's Co-Watch QR",
                                subtitle = "$watchedTotal Marvel Blocks Watched • Scan to Match Continuity",
                                badgeText = "MULTIVERSE CO-WATCH PAIRING",
                                fileNamePrefix = "cowatch_qr"
                            )
                        }
                    }
                ) {
                    Icon(Icons.Default.IosShare, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share QR Image")
                }
            },
            dismissButton = {
                TextButton(onClick = { showFullScreenQrModal = false }) {
                    Text("Done")
                }
            }
        )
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

private fun launchSingleScheduledNightCalendar(
    context: Context,
    targetTitle: String,
    night: ScheduledMarvelNight,
    startHour24: Int
) {
    runCatching {
        val zone = ZoneId.systemDefault()
        val startZdt = night.date.atTime(startHour24.coerceIn(0, 23), 0).atZone(zone)
        val startMillis = startZdt.toInstant().toEpochMilli()
        val endMillis = startZdt.plusMinutes(night.totalMinutes.toLong()).toInstant().toEpochMilli()

        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(
                CalendarContract.Events.TITLE,
                "Marvel Continuity Night #${night.nightNumber}: ${night.titlesSummary}"
            )
            putExtra(
                CalendarContract.Events.DESCRIPTION,
                "Road to $targetTitle — Watch: ${night.titlesSummary} (~${night.totalMinutes}m)."
            )
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMillis)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}

private fun launchMultiDayMarathonGoogleCalendar(
    context: Context,
    targetTitle: String,
    plannedSessions: List<ScheduledMarvelNight>,
    preferredDays: Set<DayOfWeek>,
    startHour24: Int,
    sessionMinutes: Int
) {
    runCatching {
        val firstSession = plannedSessions.firstOrNull()
        val firstDate = firstSession?.date ?: LocalDate.now()
        val zone = ZoneId.systemDefault()
        val startZdt = firstDate.atTime(startHour24.coerceIn(0, 23), 0).atZone(zone)
        val startMillis = startZdt.toInstant().toEpochMilli()
        val endMillis = startZdt.plusMinutes(
            (firstSession?.totalMinutes ?: sessionMinutes).toLong()
        ).toInstant().toEpochMilli()

        val previewLines = plannedSessions.take(10).joinToString("\n") { s ->
            "• Night #${s.nightNumber} (${s.date}): ${s.titlesSummary} (~${s.totalMinutes}m)"
        }
        val byDayCsv = MARVEL_NIGHT_DAYS
            .map { it.first }
            .filter { it in preferredDays }
            .ifEmpty { listOf(DayOfWeek.FRIDAY) }
            .joinToString(",") { it.name.take(2) }
        val count = plannedSessions.size.coerceIn(1, 52)

        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, "Marvel Continuity Marathon — Road to $targetTitle")
            putExtra(
                CalendarContract.Events.DESCRIPTION,
                "Episode-Aware Multiverse Continuity Schedule:\n$previewLines"
            )
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMillis)
            putExtra(CalendarContract.Events.RRULE, "FREQ=WEEKLY;BYDAY=$byDayCsv;COUNT=$count")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}

private fun shareMultiDayMarathonIcs(
    context: Context,
    targetTitle: String,
    unwatchedChecklist: List<TimelineEntryRelation>,
    preferredDays: Set<DayOfWeek>,
    startHour24: Int,
    sessionMinutes: Int
) {
    runCatching {
        val icsBody = BingePaceCalculator.buildMultiDayMarathonIcs(
            targetTitle = targetTitle,
            unwatchedChecklist = unwatchedChecklist,
            preferredDaysOfWeek = preferredDays,
            startHour24 = startHour24,
            startMinute = 0,
            sessionMinutes = sessionMinutes
        )
        val dir = File(context.cacheDir, "cloud_vault").apply { mkdirs() }
        val file = File(dir, "marvel_continuity_marathon_schedule.ics")
        file.writeText(icsBody, Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/calendar"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Marvel Continuity Marathon Schedule ($targetTitle)")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(shareIntent, "Export Marathon Schedule (.ics)")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

