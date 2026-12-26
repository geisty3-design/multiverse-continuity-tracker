package com.multiverse.continuity.ui.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.multiverse.continuity.core.model.EarthId
import com.multiverse.continuity.core.model.MarvelOrganization
import com.multiverse.continuity.core.model.MediaType
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import com.multiverse.continuity.ui.theme.badgeColor
import kotlinx.coroutines.launch
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private enum class StatsSubView(val label: String) {
    ANALYTICS("Analytics"),
    RANKINGS("Rankings"),
    DIARY("Diary")
}

private data class DiarySessionItem(
    val dateIso: String,
    val monthKey: String,
    val title: String,
    val episodeRangeLabel: String,
    val earthLabel: String,
    val isRewatch: Boolean,
    val personalRating: Float?,
    val tags: List<String>
)

private data class BreakdownRow(
    val title: String,
    val watched: Int,
    val total: Int,
    val hoursWatched: Int,
    val totalHours: Int,
    val accent: Color
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsDashboardScreen(
    activeEntries: List<TimelineEntryRelation>,
    includeExpandedLegacyLayer: Boolean,
    onToggleExpandedLegacyLayer: (Boolean) -> Unit,
    onQuickRateEntry: ((TimelineEntryRelation, Float) -> Unit)? = null
) {
    var activeSubView by rememberSaveable { mutableStateOf(StatsSubView.ANALYTICS) }
    var expandOrganizations by rememberSaveable { mutableStateOf(true) }
    var expandSagas by rememberSaveable { mutableStateOf(false) }
    var expandEarths by rememberSaveable { mutableStateOf(false) }
    var expandFormats by rememberSaveable { mutableStateOf(false) }
    var expandAchievements by rememberSaveable { mutableStateOf(false) }
    var expandUndatedDiary by rememberSaveable { mutableStateOf(false) }
    var expandUnratedQuickTier by rememberSaveable { mutableStateOf(true) }
    val expandedDiaryMonths = remember { mutableStateMapOf<String, Boolean>() }
    val expandedTiers = remember { mutableStateMapOf<String, Boolean>() }

    val totalCount = activeEntries.size
    val watchedCount = remember(activeEntries) { activeEntries.count { it.isWatched } }
    val completionFraction = if (totalCount == 0) 0f else watchedCount.toFloat() / totalCount.toFloat()

    val watchedMinutes = remember(activeEntries) { activeEntries.sumOf { it.watchedRuntimeMinutes } }
    val totalMinutes = remember(activeEntries) {
        activeEntries.sumOf { it.catalog.runtimeMinutes.coerceAtLeast(0) }
    }

    val totalTvEpisodesWatched = remember(activeEntries) {
        activeEntries.filter { it.catalog.mediaType == MediaType.TV }
            .sumOf { it.effectiveWatchedEpisodes }
    }
    val totalTvEpisodesAll = remember(activeEntries) {
        activeEntries.filter { it.catalog.mediaType == MediaType.TV }
            .sumOf { it.totalEpisodes }
    }

    val stingersChecked = remember(activeEntries) {
        activeEntries.count {
            it.watchState?.midCreditsWatched == true || it.watchState?.postCreditsWatched == true
        }
    }
    val titlesWithStingers = remember(activeEntries) {
        activeEntries.count { it.catalog.postCreditsCount > 0 }
    }

    val avgRating = remember(activeEntries) {
        val ratings = activeEntries.mapNotNull { it.watchState?.personalRating }
        if (ratings.isEmpty()) null else ratings.average().toFloat()
    }

    val totalRewatchesCount = remember(activeEntries) {
        activeEntries.sumOf { it.watchState?.rewatchCount ?: 0 }
    }

    val mostRewatchedEntries = remember(activeEntries) {
        activeEntries
            .filter { (it.watchState?.rewatchCount ?: 0) > 0 }
            .sortedByDescending { it.watchState?.rewatchCount ?: 0 }
            .take(5)
    }

    val diarySessionsByMonth = remember(activeEntries) {
        val sessions = mutableListOf<DiarySessionItem>()
        for (entry in activeEntries) {
            val ws = entry.watchState ?: continue
            val firstDate = ws.watchedDate?.trim()?.takeIf { it.length >= 7 }
            if (ws.isWatched && firstDate != null) {
                sessions += DiarySessionItem(
                    dateIso = firstDate,
                    monthKey = firstDate.take(7),
                    title = entry.catalog.title,
                    episodeRangeLabel = entry.catalog.episodeRangeLabel,
                    earthLabel = entry.catalog.earthId.canonicalName,
                    isRewatch = false,
                    personalRating = ws.personalRating,
                    tags = ws.watchedWithTags
                )
            }
            for (rwDateRaw in ws.rewatchHistoryDates) {
                val rwDate = rwDateRaw.trim().takeIf { it.length >= 7 } ?: continue
                sessions += DiarySessionItem(
                    dateIso = rwDate,
                    monthKey = rwDate.take(7),
                    title = entry.catalog.title,
                    episodeRangeLabel = entry.catalog.episodeRangeLabel,
                    earthLabel = entry.catalog.earthId.canonicalName,
                    isRewatch = true,
                    personalRating = ws.personalRating,
                    tags = ws.watchedWithTags
                )
            }
        }
        sessions
            .sortedByDescending { it.dateIso }
            .groupBy { it.monthKey }
            .entries
            .sortedByDescending { it.key }
    }

    val undatedWatchedEntries = remember(activeEntries) {
        activeEntries.filter {
            it.isWatched && it.watchState?.watchedDate.isNullOrBlank()
        }
    }

    val organizationRows = remember(activeEntries) {
        val grouped = activeEntries.groupBy { MarvelOrganization.fromCatalog(it.catalog) }
        MarvelOrganization.entries.sortedBy { it.sortRank }.mapNotNull { org ->
            val items = grouped[org] ?: return@mapNotNull null
            if (items.isEmpty()) return@mapNotNull null
            BreakdownRow(
                title = org.displayName,
                watched = items.count { it.isWatched },
                total = items.size,
                hoursWatched = items.sumOf { it.watchedRuntimeMinutes } / 60,
                totalHours = items.sumOf { it.catalog.runtimeMinutes } / 60,
                accent = org.badgeColor()
            )
        }
    }

    val sagaOrder = listOf(
        "Infinity Saga",
        "Multiverse Saga",
        "Defenders Saga",
        "Marvel Television (ABC/Hulu)",
        "Fox Mutant Saga",
        "Spider-Man & Sony Multiverse",
        "Legacy & Animated Classics"
    )
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary

    val sagaRows = remember(activeEntries, primaryColor, secondaryColor, tertiaryColor) {
        val grouped = activeEntries.groupBy { it.catalog.sagaName }
        sagaOrder.mapNotNull { saga ->
            val items = grouped[saga] ?: return@mapNotNull null
            BreakdownRow(
                title = saga,
                watched = items.count { it.isWatched },
                total = items.size,
                hoursWatched = items.sumOf { it.watchedRuntimeMinutes } / 60,
                totalHours = items.sumOf { it.catalog.runtimeMinutes } / 60,
                accent = when (saga) {
                    "Infinity Saga" -> Color(0xFF38BDF8)
                    "Multiverse Saga" -> primaryColor
                    "Defenders Saga" -> Color(0xFFF87171)
                    "Marvel Television (ABC/Hulu)" -> secondaryColor
                    "Fox Mutant Saga" -> Color(0xFFFACC15)
                    "Spider-Man & Sony Multiverse" -> Color(0xFFF472B6)
                    else -> tertiaryColor
                }
            )
        }
    }

    val earthRows = remember(activeEntries) {
        EarthId.entries.mapNotNull { earth ->
            val items = activeEntries.filter { it.catalog.earthId == earth }
            if (items.isEmpty()) return@mapNotNull null
            BreakdownRow(
                title = "${earth.canonicalName} • ${earth.subtitle}",
                watched = items.count { it.isWatched },
                total = items.size,
                hoursWatched = items.sumOf { it.watchedRuntimeMinutes } / 60,
                totalHours = items.sumOf { it.catalog.runtimeMinutes } / 60,
                accent = earth.badgeColor()
            )
        }
    }

    val formatRows = remember(activeEntries, primaryColor) {
        MediaType.entries.mapNotNull { type ->
            val items = activeEntries.filter { it.catalog.mediaType == type }
            if (items.isEmpty()) return@mapNotNull null
            BreakdownRow(
                title = type.displayLabel,
                watched = items.count { it.isWatched },
                total = items.size,
                hoursWatched = items.sumOf { it.watchedRuntimeMinutes } / 60,
                totalHours = items.sumOf { it.catalog.runtimeMinutes } / 60,
                accent = primaryColor
            )
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                StatsSubView.entries.forEachIndexed { index, sub ->
                    SegmentedButton(
                        selected = activeSubView == sub,
                        onClick = { activeSubView = sub },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = StatsSubView.entries.size
                        ),
                        icon = {
                            Icon(
                                imageVector = when (sub) {
                                    StatsSubView.ANALYTICS -> Icons.Default.Insights
                                    StatsSubView.RANKINGS -> Icons.Default.Star
                                    StatsSubView.DIARY -> Icons.Default.CalendarMonth
                                },
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    ) {
                        Text(sub.label, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        if (activeSubView == StatsSubView.ANALYTICS) {
        // Hero Radial Completion Ring & Totals
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Insights,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Multiverse Continuity Analytics",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(106.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val ringBg = MaterialTheme.colorScheme.surfaceContainerHigh
                            val ringFg = MaterialTheme.colorScheme.primary
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawArc(
                                    color = ringBg,
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(width = 24f, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = ringFg,
                                    startAngle = -90f,
                                    sweepAngle = 360f * completionFraction.coerceIn(0f, 1f),
                                    useCenter = false,
                                    style = Stroke(width = 24f, cap = StrokeCap.Round)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${(completionFraction * 100f).roundToInt()}%",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "$watchedCount/$totalCount",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Hours Watched: ${watchedMinutes / 60}h / ${totalMinutes / 60}h",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "TV Episodes: $totalTvEpisodesWatched / $totalTvEpisodesAll eps",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "Credits Stingers Checked: $stingersChecked / $titlesWithStingers",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                            Text(
                                text = if (avgRating != null) {
                                    "Average Personal Rating: ${"%.2f".format(avgRating)} ★"
                                } else {
                                    "Average Personal Rating: None logged yet"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    val context = LocalContext.current
                    val scope = rememberCoroutineScope()
                    val pctInt = (completionFraction * 100f).roundToInt()
                    val rankTitle = ProgressPosterGenerator.computeContinuityRank(pctInt)

                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Continuity Rank",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = rankTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Button(
                                onClick = {
                                    scope.launch {
                                        ProgressPosterGenerator.renderAndSharePoster(context, activeEntries)
                                    }
                                }
                            ) {
                                Text("Share Poster")
                            }
                        }
                    }

                    HorizontalDivider()

                    // Toggleable Complete Legacy & Sony Universe Layer
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Layers,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Complete Legacy & Sony Universe Layer",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Includes Venom trilogy, Morbius/Kraven, Ghost Rider, 2003 Hulk, Spectacular Spider-Man & EMH (+19 titles)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = includeExpandedLegacyLayer,
                            onCheckedChange = onToggleExpandedLegacyLayer
                        )
                    }
                }
            }
        }

        // Dedicated Collapsible Progress by Organization / Studio Division
        item {
            BreakdownCardSection(
                sectionTitle = "Progress by Organization",
                sectionSubtitle = "${organizationRows.size} Marvel studio & television divisions",
                rows = organizationRows,
                isExpanded = expandOrganizations,
                onToggleExpanded = { expandOrganizations = !expandOrganizations }
            )
        }

        item {
            BreakdownCardSection(
                sectionTitle = "Progress by Saga",
                sectionSubtitle = "${sagaRows.size} narrative eras",
                rows = sagaRows,
                isExpanded = expandSagas,
                onToggleExpanded = { expandSagas = !expandSagas }
            )
        }

        item {
            BreakdownCardSection(
                sectionTitle = "Progress by Multiverse Earth",
                sectionSubtitle = "${earthRows.size} designated realities",
                rows = earthRows,
                isExpanded = expandEarths,
                onToggleExpanded = { expandEarths = !expandEarths }
            )
        }

        item {
            BreakdownCardSection(
                sectionTitle = "Progress by Media Format",
                sectionSubtitle = "Films, Series, Special Presentations & One-Shots",
                rows = formatRows,
                isExpanded = expandFormats,
                onToggleExpanded = { expandFormats = !expandFormats }
            )
        }

        // Unlockable Multiverse Continuity Milestones & Achievements (Collapsible)
        item {
            val achievements = listOf(
                Triple(
                    "Infinity Saga Veteran",
                    "Complete all Earth-616 Infinity Saga films & shorts",
                    activeEntries.filter { it.catalog.sagaName == "Infinity Saga" }
                        .let { it.isNotEmpty() && it.all { e -> e.isWatched } }
                ),
                Triple(
                    "Defender of Hell's Kitchen",
                    "Watch 5+ seasons across Daredevil, Punisher, Defenders & Born Again",
                    activeEntries.count {
                        (it.catalog.sagaName == "Defenders Saga" || it.catalog.title.contains("Born Again")) && it.isWatched
                    } >= 5
                ),
                Triple(
                    "Level 7 Agent of S.H.I.E.L.D.",
                    "Complete Agent Carter & Agents of S.H.I.E.L.D. chapters",
                    activeEntries.count {
                        (it.catalog.title.contains("Agent Carter") || it.catalog.title.contains("S.H.I.E.L.D.")) && it.isWatched
                    } >= 5
                ),
                Triple(
                    "Earth-10005 Anchor Being",
                    "Watch 8+ Fox X-Men, Wolverine & Deadpool entries",
                    activeEntries.count { it.catalog.earthId == EarthId.EARTH_10005 && it.isWatched } >= 8
                ),
                Triple(
                    "Post-Credits Archivist",
                    "Check off 15+ mid/post-credits stinger scenes",
                    stingersChecked >= 15
                ),
                Triple(
                    "Doomsday Ready",
                    "Complete every direct prerequisite for Avengers: Doomsday",
                    activeEntries.firstOrNull { it.catalog.tmdbId == "movie:1003596" }
                        ?.catalog?.prerequisiteTmdbIds
                        ?.let { reqs ->
                            val map = activeEntries.associateBy { it.catalog.tmdbId }
                            reqs.isNotEmpty() && reqs.all { map[it]?.isWatched == true }
                        } == true
                )
            )
            val unlockedCount = achievements.count { it.third }

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expandAchievements = !expandAchievements }
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Achievement Milestones",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "$unlockedCount of ${achievements.size} continuity badges unlocked",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = if (expandAchievements) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (expandAchievements) "Collapse" else "Expand"
                        )
                    }

                    if (expandAchievements) {
                        HorizontalDivider()
                        achievements.forEach { (badgeName, desc, unlocked) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (unlocked) "★ $badgeName" else "☆ $badgeName",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (unlocked) {
                                            MaterialTheme.colorScheme.tertiary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                    Text(
                                        text = desc,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = if (unlocked) "UNLOCKED" else "LOCKED",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (unlocked) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
        } else if (activeSubView == StatsSubView.RANKINGS) {
            val ratedLeaderboard = activeEntries
                .filter { it.watchState?.personalRating != null }
                .sortedWith(
                    compareByDescending<TimelineEntryRelation> { it.watchState?.personalRating ?: 0f }
                        .thenBy { it.effectiveNarrativeSortKey }
                )
            val unratedWatched = activeEntries
                .filter { it.isWatched && it.watchState?.personalRating == null }
                .sortedBy { it.effectiveNarrativeSortKey }

            val rankById = ratedLeaderboard
                .mapIndexed { idx, rel -> rel.catalog.tmdbId to (idx + 1) }
                .toMap()

            item {
                val context = LocalContext.current
                val scope = rememberCoroutineScope()
                val topPick = ratedLeaderboard.firstOrNull()

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = Color(0xFFFBBF24)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "S–D Multiverse Tier List & Rankings",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Button(
                                onClick = {
                                    scope.launch {
                                        ProgressPosterGenerator.renderAndShareTierListPoster(
                                            context = context,
                                            activeEntries = activeEntries
                                        )
                                    }
                                }
                            ) {
                                Text("Share Tier Poster")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = "${ratedLeaderboard.size}",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "Ranked Titles",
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
                                        text = avgRating?.let { "${"%.2f".format(it)}★" } ?: "—",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFFBBF24)
                                    )
                                    Text(
                                        text = "Average Score",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        topPick?.let { crown ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "#1 MULTIVERSE PICK",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = "${crown.catalog.title} • ${"%.1f".format(crown.watchState?.personalRating ?: 0f)}★ (${crown.catalog.earthId.canonicalName})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }
                }
            }

            MultiverseTier.entries.forEach { tier ->
                item(key = "tier_card_${tier.code}") {
                    val tierItems = ratedLeaderboard.filter {
                        ProgressPosterGenerator.tierForRating(it.watchState?.personalRating ?: 0f) == tier
                    }
                    val defaultOpen = tierItems.isNotEmpty() && (tier == MultiverseTier.S || tier == MultiverseTier.A || tier == MultiverseTier.B)
                    val isOpen = expandedTiers[tier.code] ?: defaultOpen
                    val tierAccent = when (tier) {
                        MultiverseTier.S -> Color(0xFFFBBF24)
                        MultiverseTier.A -> Color(0xFFEF4444)
                        MultiverseTier.B -> Color(0xFF38BDF8)
                        MultiverseTier.C -> Color(0xFFF59E0B)
                        MultiverseTier.D -> Color(0xFFA855F7)
                    }

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedTiers[tier.code] = !isOpen }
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = tierAccent,
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = tier.code,
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color(0xFF111827)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "${tier.code} Tier • ${tierItems.size} title${if (tierItems.size == 1) "" else "s"}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = tier.subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = if (isOpen) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = if (isOpen) "Collapse" else "Expand"
                                )
                            }

                            if (isOpen) {
                                HorizontalDivider()
                                if (tierItems.isEmpty()) {
                                    Text(
                                        text = "No titles in ${tier.code} Tier yet.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    tierItems.forEach { entry ->
                                        val rankNum = rankById[entry.catalog.tmdbId] ?: 0
                                        val epSuffix = entry.catalog.episodeRangeLabel
                                            .takeIf { it.isNotBlank() }
                                            ?.let { " ($it)" }
                                            .orEmpty()
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "#$rankNum ${entry.catalog.title}$epSuffix",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${entry.catalog.earthId.canonicalName} • ${entry.catalog.inUniverseYearStart}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "${"%.1f".format(entry.watchState?.personalRating ?: 0f)}★",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = tierAccent
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (unratedWatched.isNotEmpty() && onQuickRateEntry != null) {
                item(key = "quick_tier_unrated") {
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
                                    .clickable { expandUnratedQuickTier = !expandUnratedQuickTier },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "1-Tap Quick-Tier (${unratedWatched.size} Unrated Watched)",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Tap S / A / B / C / D to drop watched projects straight into your Tier List",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = if (expandUnratedQuickTier) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = null
                                )
                            }

                            if (expandUnratedQuickTier) {
                                HorizontalDivider()
                                unratedWatched.take(20).forEach { entry ->
                                    val epSuffix = entry.catalog.episodeRangeLabel
                                        .takeIf { it.isNotBlank() }
                                        ?.let { " ($it)" }
                                        .orEmpty()
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${entry.catalog.title}$epSuffix",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            MultiverseTier.entries.forEach { t ->
                                                val chipColor = when (t) {
                                                    MultiverseTier.S -> Color(0xFFFBBF24)
                                                    MultiverseTier.A -> Color(0xFFEF4444)
                                                    MultiverseTier.B -> Color(0xFF38BDF8)
                                                    MultiverseTier.C -> Color(0xFFF59E0B)
                                                    MultiverseTier.D -> Color(0xFFA855F7)
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = chipColor.copy(alpha = 0.22f),
                                                    modifier = Modifier.clickable {
                                                        onQuickRateEntry(entry, t.representativeRating)
                                                    }
                                                ) {
                                                    Text(
                                                        text = t.code,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = chipColor,
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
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
        } else {
            // Chronological Watch Diary & Rewatch Summary Hero Card
            item {
                val totalDatedSessions = diarySessionsByMonth.sumOf { it.value.size }
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Chronological Watch Diary & Rewatches",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = "$totalDatedSessions",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "Dated Sessions",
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
                                        text = "↻ $totalRewatchesCount",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                    Text(
                                        text = "Rewatches",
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
                                        text = "${diarySessionsByMonth.size}",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Text(
                                        text = "Active Months",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        if (mostRewatchedEntries.isNotEmpty()) {
                            HorizontalDivider()
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Repeat,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Most Rewatched Favorites",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            mostRewatchedEntries.forEach { fav ->
                                val rw = fav.watchState?.rewatchCount ?: 0
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = fav.catalog.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "↻ ${rw}× rewatched",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (diarySessionsByMonth.isEmpty() && undatedWatchedEntries.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Your Viewing Diary Is Ready",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Check off any film or episode block—or tap '+1 Rewatch Today' inside any title's Watch Log sheet—to automatically build a month-by-month Marvel viewing diary.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            diarySessionsByMonth.forEachIndexed { index, (monthKey, monthItems) ->
                item(key = "diary_month_$monthKey") {
                    val isMonthExpanded = expandedDiaryMonths[monthKey] ?: (index < 2)
                    val friendlyMonth = formatMonthHeader(monthKey)
                    val monthRewatches = monthItems.count { it.isRewatch }

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedDiaryMonths[monthKey] = !isMonthExpanded }
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = friendlyMonth,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${monthItems.size} logged session${if (monthItems.size == 1) "" else "s"}" +
                                            if (monthRewatches > 0) " • $monthRewatches rewatch${if (monthRewatches == 1) "" else "es"}" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = if (isMonthExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = if (isMonthExpanded) "Collapse" else "Expand"
                                )
                            }

                            if (isMonthExpanded) {
                                HorizontalDivider()
                                monthItems.forEach { session ->
                                    val epSuffix = session.episodeRangeLabel
                                        .takeIf { it.isNotBlank() }
                                        ?.let { " ($it)" }
                                        .orEmpty()
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${session.title}$epSuffix",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val metaParts = buildList {
                                                add(session.dateIso)
                                                add(if (session.isRewatch) "↻ Rewatch" else "First Watch")
                                                add(session.earthLabel)
                                                if (session.tags.isNotEmpty()) {
                                                    add(session.tags.take(2).joinToString(", "))
                                                }
                                            }
                                            Text(
                                                text = metaParts.joinToString(" • "),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (session.isRewatch) {
                                                    MaterialTheme.colorScheme.tertiary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                }
                                            )
                                        }
                                        session.personalRating?.let { r ->
                                            Text(
                                                text = "${"%.1f".format(r)}★",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (undatedWatchedEntries.isNotEmpty()) {
                item(key = "diary_undated") {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandUndatedDiary = !expandUndatedDiary }
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Completed Without Specific Date",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${undatedWatchedEntries.size} watched continuity block${if (undatedWatchedEntries.size == 1) "" else "s"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = if (expandUndatedDiary) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = if (expandUndatedDiary) "Collapse" else "Expand"
                                )
                            }
                            if (expandUndatedDiary) {
                                HorizontalDivider()
                                undatedWatchedEntries.take(40).forEach { entry ->
                                    val epSuffix = entry.catalog.episodeRangeLabel
                                        .takeIf { it.isNotBlank() }
                                        ?.let { " ($it)" }
                                        .orEmpty()
                                    Text(
                                        text = "• ${entry.catalog.title}$epSuffix (${entry.catalog.earthId.canonicalName})",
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

private fun formatMonthHeader(monthKey: String): String {
    return runCatching {
        val ym = YearMonth.parse(monthKey)
        ym.format(DateTimeFormatter.ofPattern("MMMM yyyy"))
    }.getOrDefault(monthKey)
}

@Composable
private fun BreakdownCardSection(
    sectionTitle: String,
    sectionSubtitle: String,
    rows: List<BreakdownRow>,
    isExpanded: Boolean,
    onToggleExpanded: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggleExpanded)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = sectionTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = sectionSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (isExpanded) "Collapse" else "Expand"
                )
            }

            if (isExpanded) {
                HorizontalDivider()
                rows.forEach { row ->
                    val frac = if (row.total == 0) 0f else (row.watched.toFloat() / row.total.toFloat())
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = row.title,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${row.watched}/${row.total} (${row.hoursWatched}h/${row.totalHours}h)",
                                style = MaterialTheme.typography.labelSmall,
                                color = row.accent
                            )
                        }
                        LinearProgressIndicator(
                            progress = { frac.coerceIn(0f, 1f) },
                            color = row.accent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                        )
                    }
                }
            }
        }
    }
}
