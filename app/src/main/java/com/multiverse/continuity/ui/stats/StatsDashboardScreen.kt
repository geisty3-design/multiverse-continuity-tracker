package com.multiverse.continuity.ui.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.multiverse.continuity.core.model.EarthId
import com.multiverse.continuity.core.model.MarvelOrganization
import com.multiverse.continuity.core.model.MediaType
import com.multiverse.continuity.data.local.entity.SyncChangelogEntity
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import com.multiverse.continuity.domain.continuity.CriticAndRankingEngine
import com.multiverse.continuity.domain.continuity.EloMatchOutcome
import com.multiverse.continuity.domain.continuity.MultiverseAnniversaryItem
import com.multiverse.continuity.domain.continuity.TierStudioScope
import com.multiverse.continuity.ui.theme.SacredAmber
import com.multiverse.continuity.ui.theme.YggdrasilEmerald
import com.multiverse.continuity.ui.theme.badgeColor
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private enum class StatsSubView(val label: String) {
    ANALYTICS("Overview"),
    RANKINGS("Rankings"),
    DIARY("Watch Diary")
}

private enum class AchievementVaultFilter(val label: String) {
    ALL("All (25)"),
    EARNED("Earned"),
    CLOSEST_NEXT("Closest Next"),
    GOLD("Gold ★")
}

private enum class ChangelogTypeFilter(val label: String) {
    ALL("All"),
    RELEASE_SHIFTS("Date Shifts"),
    DISCOVERIES("New Discoveries"),
    PINS_CUSTOM("Pins & Custom")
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
    syncChangelogs: List<SyncChangelogEntity> = emptyList(),
    activeProfileId: String = "default",
    activeProfileName: String = "Primary Canon",
    activeProfileBadge: String = "616",
    eloRankingsJson: String = "",
    tierOverridesJson: String = "",
    fourPillarRatingsJson: String = "",
    watchAnniversaries: List<MultiverseAnniversaryItem> = emptyList(),
    onToggleExpandedLegacyLayer: (Boolean) -> Unit,
    onOpenWatchLog: ((TimelineEntryRelation) -> Unit)? = null,
    onOpenWatchLogWithEpisode: ((TimelineEntryRelation, Int?) -> Unit)? = null,
    onVerifyStinger: ((String, Boolean) -> Unit)? = null,
    onQuickRateEntry: ((TimelineEntryRelation, Float) -> Unit)? = null,
    onRecordEloMatch: ((TimelineEntryRelation, TimelineEntryRelation, EloMatchOutcome) -> Unit)? = null,
    onResetEloRankings: (() -> Unit)? = null,
    onSetStudioTierOverride: ((String, String?) -> Unit)? = null,
    onClearStudioTierOverrides: (() -> Unit)? = null,
    onExportLetterboxdCsv: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val byId = remember(activeEntries) { activeEntries.associateBy { it.catalog.tmdbId } }
    var activeSubView by rememberSaveable { mutableStateOf(StatsSubView.ANALYTICS) }
    var expandOrganizations by rememberSaveable { mutableStateOf(false) }
    var expandSagas by rememberSaveable { mutableStateOf(false) }
    var expandEarths by rememberSaveable { mutableStateOf(false) }
    var expandFormats by rememberSaveable { mutableStateOf(false) }
    var expandCollectorShelf by rememberSaveable { mutableStateOf(false) }
    var expandTagLeaderboards by rememberSaveable { mutableStateOf(false) }
    var expandAchievements by rememberSaveable { mutableStateOf(false) }
    var achievementFilter by rememberSaveable { mutableStateOf(AchievementVaultFilter.ALL) }
    var expandPaceSimulator by rememberSaveable { mutableStateOf(false) }
    var simulatedWeeklyHours by rememberSaveable { mutableFloatStateOf(5.0f) }
    var expandCreators by rememberSaveable { mutableStateOf(false) }
    var creatorRoleFilter by rememberSaveable { mutableStateOf(CreatorRoleCategory.ALL) }
    var expandedCreatorName by rememberSaveable { mutableStateOf<String?>(null) }
    var sparklineByPhaseEra by rememberSaveable { mutableStateOf(false) }
    var selectedSparklineLabel by rememberSaveable { mutableStateOf<String?>(null) }
    var expandStingerMatrix by rememberSaveable { mutableStateOf(false) }
    var expandSyncChangelog by rememberSaveable { mutableStateOf(false) }
    var changelogFilter by rememberSaveable { mutableStateOf(ChangelogTypeFilter.ALL) }
    var selectedHeatmapIdx by rememberSaveable { mutableIntStateOf(-1) }
    var expandUndatedDiary by rememberSaveable { mutableStateOf(false) }
    var expandUnratedQuickTier by rememberSaveable { mutableStateOf(false) }
    var showWrappedYearPicker by remember { mutableStateOf(false) }
    var expandedCoWatchTag by rememberSaveable { mutableStateOf<String?>(null) }
    val expandedDiaryMonths = remember { mutableStateMapOf<String, Boolean>() }
    val expandedTiers = remember { mutableStateMapOf<String, Boolean>() }

    // Series II Wave 4 (v7.4.0): Elo Face-Off, Visual Tier Studio, Hot Takes, 4-Pillars & Episode Hall of Fame
    var studioScope by rememberSaveable { mutableStateOf(TierStudioScope.ALL_WATCHED) }
    var seedTiersFromElo by rememberSaveable { mutableStateOf(false) }
    var expandEloFaceOff by rememberSaveable { mutableStateOf(true) }
    var expandEloLeaderboard by rememberSaveable { mutableStateOf(false) }
    var expandHotTakes by rememberSaveable { mutableStateOf(false) }
    var expandEpisodeHallOfFame by rememberSaveable { mutableStateOf(false) }
    var editingTierOverrideEntryId by rememberSaveable { mutableStateOf<String?>(null) }
    var faceOffRoundCounter by rememberSaveable { mutableIntStateOf(0) }
    var lastFaceOffPairKey by rememberSaveable { mutableStateOf<String?>(null) }

    val eloMap = remember(eloRankingsJson, activeProfileId) {
        CriticAndRankingEngine.eloRecordsForProfile(eloRankingsJson, activeProfileId)
    }
    val totalEloDuelsPlayed = remember(eloMap) {
        eloMap.values.sumOf { it.matchesPlayed } / 2
    }
    val eloLeaderboard = remember(activeEntries, eloRankingsJson, activeProfileId, studioScope) {
        CriticAndRankingEngine.buildEloLeaderboard(
            activeEntries = activeEntries,
            rawEloJson = eloRankingsJson,
            profileId = activeProfileId,
            scope = studioScope
        )
    }
    val faceOffCandidates = remember(activeEntries, studioScope) {
        val scoped = CriticAndRankingEngine.filterByStudioScope(activeEntries, studioScope)
        val watchedPool = scoped.filter { it.isWatched || it.watchState?.personalRating != null }
        if (watchedPool.size >= 2) watchedPool else scoped
    }
    val currentFaceOffPair = remember(faceOffCandidates, eloMap, faceOffRoundCounter) {
        CriticAndRankingEngine.pickNextFaceOffPair(
            candidates = faceOffCandidates,
            eloByTmdbId = eloMap,
            lastPairKey = lastFaceOffPairKey,
            randomSeed = System.nanoTime() + faceOffRoundCounter
        )
    }
    val studioTierBuckets = remember(
        activeEntries,
        tierOverridesJson,
        eloRankingsJson,
        activeProfileId,
        studioScope,
        seedTiersFromElo
    ) {
        CriticAndRankingEngine.buildStudioTierBuckets(
            activeEntries = activeEntries,
            rawTierOverridesJson = tierOverridesJson,
            rawEloJson = eloRankingsJson,
            profileId = activeProfileId,
            scope = studioScope,
            seedFromElo = seedTiersFromElo
        )
    }
    val tierOverridesMap = remember(tierOverridesJson, activeProfileId) {
        CriticAndRankingEngine.tierOverridesForProfile(tierOverridesJson, activeProfileId)
    }
    val hotTakesReport = remember(activeEntries) {
        CriticAndRankingEngine.computeHotTakes(activeEntries)
    }
    val fourPillarAverages = remember(fourPillarRatingsJson, activeProfileId) {
        CriticAndRankingEngine.computeFourPillarProfileAverages(fourPillarRatingsJson, activeProfileId)
    }
    val episodeHallOfFame = remember(activeEntries) {
        CriticAndRankingEngine.buildTopEpisodesHallOfFame(activeEntries)
    }

    val totalCount = activeEntries.size
    val watchedCount = remember(activeEntries) { activeEntries.count { it.isWatched } }
    val completionFraction = if (totalCount == 0) 0f else watchedCount.toFloat() / totalCount.toFloat()
    val pctInt = (completionFraction * 100f).roundToInt()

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
    val unverifiedWatchedStingersList = remember(activeEntries) {
        MultiverseAnalyticsCalculator.findWatchedWithUnverifiedStingers(activeEntries)
    }
    val watchedWithUnverifiedStingers = unverifiedWatchedStingersList.size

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

    // Wave 8, Wave 9 & Wave 10 Analytics Computations
    val velocityReport = remember(activeEntries) {
        MultiverseAnalyticsCalculator.computeVelocityForecast(activeEntries)
    }
    val creatorAffinities = remember(activeEntries, creatorRoleFilter) {
        MultiverseAnalyticsCalculator.computeCreatorAffinity(activeEntries, creatorRoleFilter)
    }
    val tagLeaderboards = remember(activeEntries) {
        MultiverseAnalyticsCalculator.computeWatchTagLeaderboards(activeEntries)
    }
    val sagaSparkline = remember(activeEntries) {
        MultiverseAnalyticsCalculator.computeSagaRatingSparkline(activeEntries)
    }
    val phaseEraSparkline = remember(activeEntries) {
        MultiverseAnalyticsCalculator.computePhaseEraRatingSparkline(activeEntries)
    }
    val heatmapSummary = remember(activeEntries) {
        MultiverseAnalyticsCalculator.computeDailyRuntimeHeatmap(activeEntries)
    }
    val stingerSagaMatrix = remember(activeEntries) {
        MultiverseAnalyticsCalculator.computeSagaStingerCompletionMatrix(activeEntries)
    }
    val tieredAchievements = remember(activeEntries) {
        MultiverseAnalyticsCalculator.computeTieredAchievements(activeEntries)
    }
    val closestNextMedal = remember(tieredAchievements) {
        MultiverseAnalyticsCalculator.findClosestNextAchievement(tieredAchievements)
    }
    val collectorSummary = remember(activeEntries) {
        MultiverseAnalyticsCalculator.computeCollectorLibrarySummary(activeEntries)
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

        if (watchAnniversaries.isNotEmpty()) {
            item(key = "on_this_day_anniversary_card") {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "🎉 On This Day in Your Multiverse (${watchAnniversaries.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        watchAnniversaries.take(4).forEach { ann ->
                            val starSuffix = ann.personalRating?.let { " • ${"%.1f".format(it)}★" }.orEmpty()
                            val rwTag = if (ann.isRewatch) " (Rewatch)" else ""
                            val venueTag = ann.venueSnapshot?.takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = onOpenWatchLog != null) {
                                        onOpenWatchLog?.invoke(ann.entry)
                                    }
                                    .padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${ann.milestoneLabel}$rwTag: ${ann.entry.catalog.title}$starSuffix",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                    Text(
                                        text = "Logged ${ann.historicalDateIso} • ${ann.entry.catalog.earthId.canonicalName}$venueTag",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.82f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (activeSubView == StatsSubView.ANALYTICS) {
            // 1. Hero Radial Completion Ring, Rank & Shareable Posters (Progress, Wrapped Story & Spoiler-Boundary)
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
                                modifier = Modifier
                                    .size(106.dp)
                                    .semantics(mergeDescendants = true) {
                                        contentDescription = "Multiverse completion ring: $pctInt percent complete, $watchedCount of $totalCount blocks watched, ${watchedMinutes / 60} hours logged"
                                    },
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
                                        text = "$pctInt%",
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
                        val rankTitle = ProgressPosterGenerator.computeContinuityRank(pctInt)

                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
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
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            scope.launch {
                                                ProgressPosterGenerator.renderAndSharePoster(context, activeEntries)
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Progress Poster")
                                    }
                                    OutlinedButton(
                                        onClick = { showWrappedYearPicker = true }
                                    ) {
                                        Text("Marvel Wrapped Story")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            scope.launch {
                                                ProgressPosterGenerator.renderAndShareSpoilerBoundaryCard(
                                                    context = context,
                                                    activeEntries = activeEntries,
                                                    profileName = activeProfileName,
                                                    profileBadge = activeProfileBadge
                                                )
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Spoiler Boundary")
                                    }
                                }
                            }
                        }

                        HorizontalDivider()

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
                                        text = "Includes Venom trilogy, Morbius/Kraven, Ghost Rider, 2003 Hulk, Spectacular Spider-Man & EMH",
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

            // 2. Wave 9 #1: 30-Day Viewing Velocity, Premiere-Deadline Pace Check & Interactive Pace Simulator
            item {
                val simulatedFullProjection = remember(velocityReport.remainingMinutes, simulatedWeeklyHours) {
                    MultiverseAnalyticsCalculator.projectCompletionForWeeklyHours(
                        remainingMinutes = velocityReport.remainingMinutes,
                        weeklyHoursTarget = simulatedWeeklyHours
                    )
                }
                val simulatedDoomsdayProjection = remember(velocityReport.doomsdayPrereqMinutesLeft, simulatedWeeklyHours) {
                    MultiverseAnalyticsCalculator.projectCompletionForWeeklyHours(
                        remainingMinutes = velocityReport.doomsdayPrereqMinutesLeft,
                        weeklyHoursTarget = simulatedWeeklyHours
                    )
                }

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth()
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
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    Icons.Default.AutoGraph,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "30-Day Velocity & Premiere Pace Forecast",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            TextButton(
                                onClick = { expandPaceSimulator = !expandPaceSimulator },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                            ) {
                                Text(
                                    text = if (expandPaceSimulator) "Hide Sim" else "Pace Sim",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = "${velocityReport.blocksLast30Days} blocks",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "${velocityReport.activeDaysLast30} active days",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = "${"%.1f".format(velocityReport.weeklyHoursPace)} h/wk",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Text("Recent Pace", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = "${velocityReport.remainingMinutes / 60}h left",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                    Text("Remaining", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }

                        Text(
                            text = when {
                                velocityReport.remainingMinutes <= 0 ->
                                    "🎉 100% Caught Up! Every active Marvel Multiverse entry is complete."
                                velocityReport.projectedCompletionDate != null ->
                                    "Projected 100% Completion Date at current pace: ${velocityReport.projectedCompletionDate} (~${velocityReport.estimatedDaysRemaining} days)"
                                else ->
                                    "Log a watched date or open Pace Sim above to model your target 100% completion date."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // Premiere-Deadline Readiness Check (Doomsday & Secret Wars)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(8.dp)) {
                                    Text(
                                        text = "Avengers: Doomsday",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    val doomsdayText = when {
                                        velocityReport.doomsdayPrereqMinutesLeft <= 0 -> "✓ 100% Prereqs Ready"
                                        velocityReport.isOnTrackForDoomsday ->
                                            "✓ On Track (${velocityReport.doomsdayPrereqMinutesLeft / 60}h left)"
                                        else ->
                                            "${velocityReport.doomsdayPrereqMinutesLeft / 60}h left (need ${"%.1f".format(velocityReport.doomsdayRequiredWeeklyHours)}h/wk)"
                                    }
                                    Text(
                                        text = doomsdayText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (velocityReport.doomsdayPrereqMinutesLeft <= 0 || velocityReport.isOnTrackForDoomsday) {
                                            YggdrasilEmerald
                                        } else {
                                            SacredAmber
                                        }
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(8.dp)) {
                                    Text(
                                        text = "Avengers: Secret Wars",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    val swText = when {
                                        velocityReport.secretWarsPrereqMinutesLeft <= 0 -> "✓ 100% Prereqs Ready"
                                        velocityReport.isOnTrackForSecretWars ->
                                            "✓ On Track (${velocityReport.secretWarsPrereqMinutesLeft / 60}h left)"
                                        else ->
                                            "${velocityReport.secretWarsPrereqMinutesLeft / 60}h left (need ${"%.1f".format(velocityReport.secretWarsRequiredWeeklyHours)}h/wk)"
                                    }
                                    Text(
                                        text = swText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (velocityReport.secretWarsPrereqMinutesLeft <= 0 || velocityReport.isOnTrackForSecretWars) {
                                            YggdrasilEmerald
                                        } else {
                                            SacredAmber
                                        }
                                    )
                                }
                            }
                        }

                        if (expandPaceSimulator && velocityReport.remainingMinutes > 0) {
                            HorizontalDivider()
                            Text(
                                text = "What-If Marathon Pace Simulator: ${"%.1f".format(simulatedWeeklyHours)} hours / week",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Slider(
                                value = simulatedWeeklyHours,
                                onValueChange = { simulatedWeeklyHours = it },
                                valueRange = 1.5f..20f,
                                modifier = Modifier.fillMaxWidth()
                            )
                            simulatedFullProjection?.let { (days, targetDate) ->
                                Text(
                                    text = "• 100% Full Multiverse Finish: $targetDate (~$days days)",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            if (velocityReport.doomsdayPrereqMinutesLeft > 0) {
                                simulatedDoomsdayProjection?.let { (dDays, dDate) ->
                                    Text(
                                        text = "• Doomsday Prerequisites Finish: $dDate (~$dDays days)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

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

            // Wave 10 #1: Physical & Digital Collector Shelf Vault (4K UHD, Steelbook, Blu-ray, DVD, Digital & Disc Wishlist)
            item(key = "collector_shelf_vault") {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expandCollectorShelf = !expandCollectorShelf },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    imageVector = Icons.Default.Layers,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "Physical & Digital Collector Shelf",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${collectorSummary.physicalDiscTitles} physical discs • ${collectorSummary.totalOwnedTitles} total owned (${collectorSummary.fourKUhdCount} 4K • ${collectorSummary.steelbookCount} Steelbooks)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Icon(
                                imageVector = if (expandCollectorShelf) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (expandCollectorShelf) "Collapse Collector Shelf" else "Expand Collector Shelf"
                            )
                        }

                        if (expandCollectorShelf) {
                            HorizontalDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    "4K UHD" to collectorSummary.fourKUhdCount,
                                    "Steelbook" to collectorSummary.steelbookCount,
                                    "Blu-ray" to collectorSummary.bluRayCount,
                                    "DVD" to collectorSummary.dvdCount,
                                    "Digital" to collectorSummary.digitalVodCount
                                ).forEach { (fmtName, count) ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        ) {
                                            Text(
                                                text = "$count",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = fmtName,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }

                            if (collectorSummary.watchedMoviesMissingPhysicalDisc.isNotEmpty()) {
                                HorizontalDivider()
                                Text(
                                    text = "Disc Collector Wishlist (${collectorSummary.watchedMoviesMissingPhysicalDisc.size} Watched Films Not Owned on Disc)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = SacredAmber
                                )
                                collectorSummary.watchedMoviesMissingPhysicalDisc.take(8).forEach { movie ->
                                    val ratingLabel = movie.watchState?.personalRating
                                        ?.let { "${"%.1f".format(it)}★" }
                                        ?: "Watched"
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(enabled = onOpenWatchLog != null) {
                                                onOpenWatchLog?.invoke(movie)
                                            }
                                            .padding(vertical = 2.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "• ${movie.catalog.title}",
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = ratingLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = SacredAmber
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Wave 8 #5: Interactive Co-Watcher & Context Tag Leaderboards with Per-Tag Title Drill-Down
            if (tagLeaderboards.isNotEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { expandTagLeaderboards = !expandTagLeaderboards },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Default.Group, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text("Co-Watcher & Viewing Context Leaderboards", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text("${tagLeaderboards.size} active tags • Tap any tag to inspect shared titles", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Icon(if (expandTagLeaderboards) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null)
                            }
                            if (expandTagLeaderboards) {
                                HorizontalDivider()
                                tagLeaderboards.forEach { row ->
                                    val isTagOpen = expandedCoWatchTag == row.tag
                                    val matchingEntries = remember(activeEntries, row.tag) {
                                        activeEntries
                                            .filter { entry ->
                                                entry.isWatched &&
                                                    entry.watchState?.watchedWithTags?.any {
                                                        it.trim().equals(row.tag, ignoreCase = true)
                                                    } == true
                                            }
                                            .sortedWith(
                                                compareByDescending<TimelineEntryRelation> {
                                                    it.watchState?.personalRating ?: -1f
                                                }.thenBy { it.effectiveNarrativeSortKey }
                                            )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isTagOpen) MaterialTheme.colorScheme.surfaceContainerHigh else Color.Transparent,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                expandedCoWatchTag = if (isTagOpen) null else row.tag
                                            }
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = (if (isTagOpen) "▾ " else "▸ ") + "🏷️ ${row.tag}",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(
                                                    text = "${row.sessionCount} titles • ${row.hoursShared}h" +
                                                        (row.averageRating?.let { " • ${"%.1f".format(it)}★" } ?: ""),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            if (isTagOpen && matchingEntries.isNotEmpty()) {
                                                HorizontalDivider()
                                                matchingEntries.forEach { taggedEntry ->
                                                    val scoreLabel = taggedEntry.watchState?.personalRating
                                                        ?.let { "${"%.1f".format(it)}★ • " }
                                                        .orEmpty()
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clickable(enabled = onOpenWatchLog != null) {
                                                                onOpenWatchLog?.invoke(taggedEntry)
                                                            }
                                                            .padding(vertical = 2.dp),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = "• ${taggedEntry.catalog.title}",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        Text(
                                                            text = "$scoreLabel${taggedEntry.catalog.earthId.canonicalName}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.secondary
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
            }

            // Wave 9 #5: Expanded 25-Medal Tiered Achievement Vault 2.0 (Closest Next Spotlight + Tier Filters)
            item {
                val earnedAnyTier = tieredAchievements.count { it.tier != MedalTier.NONE }
                val goldCount = tieredAchievements.count { it.tier == MedalTier.GOLD }
                val displayedAchievements = remember(tieredAchievements, achievementFilter) {
                    when (achievementFilter) {
                        AchievementVaultFilter.ALL -> tieredAchievements
                        AchievementVaultFilter.EARNED -> tieredAchievements.filter { it.tier != MedalTier.NONE }
                        AchievementVaultFilter.CLOSEST_NEXT -> tieredAchievements
                            .filter { it.tier != MedalTier.GOLD }
                            .sortedByDescending { it.nextTierProgressFraction }
                            .take(8)
                        AchievementVaultFilter.GOLD -> tieredAchievements.filter { it.tier == MedalTier.GOLD }
                    }
                }

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expandAchievements = !expandAchievements },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "25-Medal Tiered Achievement Vault",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "$earnedAnyTier / ${tieredAchievements.size} medals earned ($goldCount Gold ★)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = if (expandAchievements) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (expandAchievements) "Collapse" else "Expand"
                            )
                        }

                        closestNextMedal?.let { nextUp ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { expandAchievements = !expandAchievements }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Closest Next Medal → ${nextUp.title}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "${nextUp.remainingToNextTier} more needed for ${nextUp.nextTierLabel} (${nextUp.currentValue}/${nextUp.nextTarget})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "${(nextUp.nextTierProgressFraction * 100).roundToInt()}%",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = SacredAmber
                                    )
                                }
                            }
                        }

                        if (expandAchievements) {
                            HorizontalDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AchievementVaultFilter.entries.forEach { f ->
                                    FilterChip(
                                        selected = achievementFilter == f,
                                        onClick = { achievementFilter = f },
                                        label = { Text(f.label, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                            if (displayedAchievements.isEmpty()) {
                                Text(
                                    text = "No medals in this filter yet — keep watching to unlock Bronze, Silver & Gold tiers!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            displayedAchievements.forEach { ach ->
                                val medalColor = Color(ach.tier.badgeHexRgb)
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${if (ach.tier == MedalTier.NONE) "☆" else "★"} ${ach.title}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (ach.tier == MedalTier.NONE) MaterialTheme.colorScheme.onSurfaceVariant else medalColor
                                            )
                                            Text(
                                                text = "${ach.description} (${ach.currentValue}/${ach.nextTarget} → ${ach.nextTierLabel})",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = medalColor.copy(alpha = 0.2f)
                                        ) {
                                            Text(
                                                text = ach.tier.label.uppercase(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = medalColor,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    LinearProgressIndicator(
                                        progress = { ach.progressFraction },
                                        color = medalColor,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(4.dp)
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

            val rankById = if (seedTiersFromElo || totalEloDuelsPlayed > 0) {
                eloLeaderboard.associate { it.entry.catalog.tmdbId to it.rank }
            } else {
                ratedLeaderboard.mapIndexed { idx, rel -> rel.catalog.tmdbId to (idx + 1) }.toMap()
            }

            // 1. Visual Tier Studio Header, Scope Filter, 4-Pillar Tendencies & Letterboxd Export
            item(key = "tier_studio_header") {
                val studioRankedEntries = MultiverseTier.entries.flatMap { studioTierBuckets[it].orEmpty() }
                val topPick = eloLeaderboard.firstOrNull()?.entry ?: ratedLeaderboard.firstOrNull()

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
                                    text = "Visual Tier Studio & Elo Rankings",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Button(
                                onClick = {
                                    scope.launch {
                                        ProgressPosterGenerator.renderAndShareTierListPoster(
                                            context = context,
                                            activeEntries = activeEntries,
                                            tierBucketsOverride = studioTierBuckets,
                                            scopeSubtitle = studioScope.label
                                        )
                                    }
                                }
                            ) {
                                Text("Share 1080p Tier")
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            TierStudioScope.entries.forEach { scopeOpt ->
                                FilterChip(
                                    selected = studioScope == scopeOpt,
                                    onClick = { studioScope = scopeOpt },
                                    label = { Text(scopeOpt.label, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = !seedTiersFromElo,
                                onClick = { seedTiersFromElo = false },
                                label = { Text("Seed Tiers by ★ Stars", style = MaterialTheme.typography.labelSmall) }
                            )
                            FilterChip(
                                selected = seedTiersFromElo,
                                onClick = { seedTiersFromElo = true },
                                label = { Text("Seed Tiers by Elo ($totalEloDuelsPlayed Duels)", style = MaterialTheme.typography.labelSmall) }
                            )
                            if (tierOverridesMap.isNotEmpty() && onClearStudioTierOverrides != null) {
                                AssistChip(
                                    onClick = onClearStudioTierOverrides,
                                    label = {
                                        Text(
                                            "Reset Custom Tier Pins (${tierOverridesMap.size})",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                )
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
                                        text = "${studioRankedEntries.size}",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "${studioScope.label} Ranked",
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

                        fourPillarAverages?.let { pillars ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = "4-Pillar Critic Signature (${pillars.ratedProjectsCount} broken down • Top: ${pillars.strongestPillarLabel})",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Text(
                                        text = "Story ${"%.1f".format(pillars.avgStory)}★ • Craft ${"%.1f".format(pillars.avgActionCraft)}★ • Cast/Villain ${"%.1f".format(pillars.avgCastVillain)}★ • Continuity ${"%.1f".format(pillars.avgMultiverseImpact)}★",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        topPick?.let { crown ->
                            val crownElo = eloMap[crown.catalog.tmdbId]?.eloScore
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = "#1 MULTIVERSE PICK (${studioScope.label.uppercase()})",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    val ratingDetail = buildList {
                                        crown.watchState?.personalRating?.let { add("${"%.1f".format(it)}★") }
                                        crownElo?.let { add("${it.roundToInt()} Elo") }
                                        add(crown.catalog.earthId.canonicalName)
                                    }.joinToString(" • ")
                                    Text(
                                        text = "${crown.catalog.title} • $ratingDetail",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }

                        if (onExportLetterboxdCsv != null) {
                            OutlinedButton(
                                onClick = onExportLetterboxdCsv,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Export Watched Films to Letterboxd (.csv)")
                            }
                        }
                    }
                }
            }

            // 2. Series II Wave 4 #1: "Marvel Face-Off" Pairwise Elo Ranking Engine
            if (onRecordEloMatch != null) {
                item(key = "marvel_face_off_elo_card") {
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
                                    .clickable { expandEloFaceOff = !expandEloFaceOff },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "⚔️ Marvel Face-Off Pairwise Elo Ranker",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "$totalEloDuelsPlayed head-to-head duel${if (totalEloDuelsPlayed == 1) "" else "s"} • Tap your favorite in each 1v1 matchup",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = if (expandEloFaceOff) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = "Toggle Marvel Face-Off"
                                )
                            }

                            if (expandEloFaceOff) {
                                HorizontalDivider()
                                val pair = currentFaceOffPair
                                if (pair == null) {
                                    Text(
                                        text = "Need at least 2 projects in ${studioScope.label} to deal a Face-Off duel.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    val (leftEntry, rightEntry) = pair
                                    val leftElo = (eloMap[leftEntry.catalog.tmdbId]?.eloScore
                                        ?: CriticAndRankingEngine.baseInitialElo(leftEntry.watchState?.personalRating)).roundToInt()
                                    val rightElo = (eloMap[rightEntry.catalog.tmdbId]?.eloScore
                                        ?: CriticAndRankingEngine.baseInitialElo(rightEntry.watchState?.personalRating)).roundToInt()

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable {
                                                    lastFaceOffPairKey = "${leftEntry.catalog.tmdbId}|${rightEntry.catalog.tmdbId}"
                                                    onRecordEloMatch(leftEntry, rightEntry, EloMatchOutcome.LEFT_WINS)
                                                    faceOffRoundCounter++
                                                }
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = "TAP TO CROWN",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    text = leftEntry.catalog.title,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${leftEntry.catalog.earthId.canonicalName} • ${leftEntry.catalog.inUniverseYearStart}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                val lStars = leftEntry.watchState?.personalRating?.let { " • ${"%.1f".format(it)}★" }.orEmpty()
                                                Text(
                                                    text = "$leftElo Elo$lStars",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = SacredAmber
                                                )
                                            }
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable {
                                                    lastFaceOffPairKey = "${leftEntry.catalog.tmdbId}|${rightEntry.catalog.tmdbId}"
                                                    onRecordEloMatch(leftEntry, rightEntry, EloMatchOutcome.RIGHT_WINS)
                                                    faceOffRoundCounter++
                                                }
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = "TAP TO CROWN",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = MaterialTheme.colorScheme.secondary
                                                )
                                                Text(
                                                    text = rightEntry.catalog.title,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${rightEntry.catalog.earthId.canonicalName} • ${rightEntry.catalog.inUniverseYearStart}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                val rStars = rightEntry.watchState?.personalRating?.let { " • ${"%.1f".format(it)}★" }.orEmpty()
                                                Text(
                                                    text = "$rightElo Elo$rStars",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = SacredAmber
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        TextButton(
                                            onClick = {
                                                lastFaceOffPairKey = "${leftEntry.catalog.tmdbId}|${rightEntry.catalog.tmdbId}"
                                                onRecordEloMatch(leftEntry, rightEntry, EloMatchOutcome.TIE)
                                                faceOffRoundCounter++
                                            }
                                        ) {
                                            Text("Too Close (Tie)", style = MaterialTheme.typography.labelSmall)
                                        }
                                        TextButton(
                                            onClick = {
                                                lastFaceOffPairKey = "${leftEntry.catalog.tmdbId}|${rightEntry.catalog.tmdbId}"
                                                faceOffRoundCounter++
                                            }
                                        ) {
                                            Text("Skip Matchup", style = MaterialTheme.typography.labelSmall)
                                        }
                                        TextButton(
                                            onClick = { expandEloLeaderboard = !expandEloLeaderboard }
                                        ) {
                                            Text(
                                                if (expandEloLeaderboard) "Hide #1–#${eloLeaderboard.size}" else "Elo Table (${eloLeaderboard.size})",
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                    }
                                }

                                if (expandEloLeaderboard && eloLeaderboard.isNotEmpty()) {
                                    HorizontalDivider()
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Live Elo Leaderboard (${studioScope.label})",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (totalEloDuelsPlayed > 0 && onResetEloRankings != null) {
                                            TextButton(onClick = onResetEloRankings) {
                                                Text("Reset Elo", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                    eloLeaderboard.take(25).forEach { ranked ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable(enabled = onOpenWatchLog != null) {
                                                    onOpenWatchLog?.invoke(ranked.entry)
                                                }
                                                .padding(vertical = 3.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "#${ranked.rank} ${ranked.entry.catalog.title}",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = if (ranked.rank <= 3) FontWeight.Bold else FontWeight.Normal,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "${ranked.effectiveElo.roundToInt()} Elo (${ranked.wins}W-${ranked.losses}L)",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = SacredAmber
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Series II Wave 4 #4: "Hot Takes" Personal vs. Global Consensus Outlier Analytics
            if (hotTakesReport.totalCompared > 0) {
                item(key = "hot_takes_consensus_card") {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { expandHotTakes = !expandHotTakes },
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "🔥 Hot Takes vs. Global Consensus",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = hotTakesReport.criticPersonaLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Icon(
                                    imageVector = if (expandHotTakes) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = "Toggle Hot Takes"
                                )
                            }

                            if (expandHotTakes) {
                                HorizontalDivider()
                                Text(
                                    text = "Your Avg: ${"%.2f".format(hotTakesReport.averagePersonal)}★ vs. Global Baseline: ${"%.2f".format(hotTakesReport.averageConsensus)}★ (${hotTakesReport.totalCompared} compared)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                if (hotTakesReport.underratedGems.isNotEmpty()) {
                                    Text(
                                        text = "💎 Your Underrated Gems (Higher Than Consensus)",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = YggdrasilEmerald
                                    )
                                    hotTakesReport.underratedGems.forEach { gem ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable(enabled = onOpenWatchLog != null) {
                                                    onOpenWatchLog?.invoke(gem.entry)
                                                }
                                                .padding(vertical = 2.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = gem.entry.catalog.title,
                                                style = MaterialTheme.typography.bodySmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = "You ${"%.1f".format(gem.personalRating)}★ vs ${"%.1f".format(gem.globalConsensusRating)}★ (+${"%.1f".format(gem.delta)})",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = YggdrasilEmerald
                                            )
                                        }
                                    }
                                }

                                if (hotTakesReport.toughCriticPicks.isNotEmpty()) {
                                    Text(
                                        text = "⚖️ Your Tough-Critic Outliers (Lower Than Consensus)",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                    hotTakesReport.toughCriticPicks.forEach { tough ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable(enabled = onOpenWatchLog != null) {
                                                    onOpenWatchLog?.invoke(tough.entry)
                                                }
                                                .padding(vertical = 2.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = tough.entry.catalog.title,
                                                style = MaterialTheme.typography.bodySmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = "You ${"%.1f".format(tough.personalRating)}★ vs ${"%.1f".format(tough.globalConsensusRating)}★ (${"%.1f".format(tough.delta)})",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.tertiary
                                            )
                                        }
                                    }
                                }

                                if (hotTakesReport.underratedGems.isEmpty() && hotTakesReport.toughCriticPicks.isEmpty()) {
                                    Text(
                                        text = "Your ratings track within ±0.4★ of global fan consensus across every rated project so far!",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Series II Wave 4 #6: Top Individual TV Episodes Hall of Fame
            item(key = "top_tv_episodes_hall_of_fame") {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expandEpisodeHallOfFame = !expandEpisodeHallOfFame },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "🏆 Top TV Episodes Hall of Fame (${episodeHallOfFame.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (episodeHallOfFame.isEmpty()) {
                                        "Star ★ or note individual episodes in any TV checklist to induct them"
                                    } else {
                                        "Unified cross-series leaderboard of your starred & noted episodes"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = if (expandEpisodeHallOfFame) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = "Toggle Episodes Hall of Fame"
                            )
                        }

                        if (expandEpisodeHallOfFame) {
                            HorizontalDivider()
                            if (episodeHallOfFame.isEmpty()) {
                                Text(
                                    text = "Open any Disney+, ABC, Netflix, or Animated series sheet and tap ★ on standout episodes (like \"Turn, Turn, Turn\" or \"Glorious Purpose\") to build your Hall of Fame.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                episodeHallOfFame.take(25).forEachIndexed { idx, epItem ->
                                    val parentEntry = byId[epItem.tmdbId]
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(enabled = parentEntry != null) {
                                                parentEntry?.let { target ->
                                                    if (onOpenWatchLogWithEpisode != null) {
                                                        onOpenWatchLogWithEpisode(target, epItem.episodeNumber)
                                                    } else {
                                                        onOpenWatchLog?.invoke(target)
                                                    }
                                                }
                                            }
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "#${idx + 1} ${if (epItem.isStarred) "★ " else ""}Ep ${epItem.episodeNumber}: ${epItem.episodeTitle}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Text(
                                                    text = "${epItem.runtimeMinutes}m",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Text(
                                                text = "${epItem.seriesTitle} • ${epItem.earthName}" +
                                                    (epItem.seriesRating?.let { " • Series ${"%.1f".format(it)}★" } ?: ""),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                            if (epItem.personalNote.isNotBlank()) {
                                                Text(
                                                    text = "📝 ${epItem.personalNote}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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

            // Wave 9 #3: Interactive Saga & Phase/Era Rating Sparkline Chart 2.0
            if (sagaSparkline.size >= 2 || phaseEraSparkline.size >= 2) {
                item(key = "saga_rating_sparkline") {
                    val activeSparkline = if (sparklineByPhaseEra && phaseEraSparkline.size >= 2) {
                        phaseEraSparkline
                    } else {
                        sagaSparkline
                    }
                    val inspectedPoint = activeSparkline.firstOrNull { it.shortLabel == selectedSparklineLabel }
                        ?: activeSparkline.maxByOrNull { it.averageRating }

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoGraph,
                                        contentDescription = null,
                                        tint = YggdrasilEmerald
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "Saga & Era Rating Sparkline",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Tap any era node below to inspect average score & #1 chapter",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            if (phaseEraSparkline.size >= 2 && sagaSparkline.size >= 2) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = !sparklineByPhaseEra,
                                        onClick = {
                                            sparklineByPhaseEra = false
                                            selectedSparklineLabel = null
                                        },
                                        label = { Text("By Saga (${sagaSparkline.size})") }
                                    )
                                    FilterChip(
                                        selected = sparklineByPhaseEra,
                                        onClick = {
                                            sparklineByPhaseEra = true
                                            selectedSparklineLabel = null
                                        },
                                        label = { Text("By Phase & Era (${phaseEraSparkline.size})") }
                                    )
                                }
                            }

                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(100.dp)
                                    .semantics {
                                        contentDescription = "Average rating sparkline across ${activeSparkline.size} Marvel eras"
                                    }
                            ) {
                                val padX = 16f
                                val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                                val stepX = usableW / (activeSparkline.size - 1).coerceAtLeast(1)

                                // 3★, 4★, 5★ subtle horizontal reference guides
                                listOf(3f, 4f, 5f).forEach { starGuide ->
                                    val normGuide = ((starGuide - 1f) / 4f).coerceIn(0f, 1f)
                                    val guideY = size.height - 14f - (normGuide * (size.height - 28f))
                                    drawLine(
                                        color = Color(0xFF334155).copy(alpha = 0.55f),
                                        start = Offset(0f, guideY),
                                        end = Offset(size.width, guideY),
                                        strokeWidth = 1.5f
                                    )
                                }

                                val path = Path()
                                val pts = activeSparkline.mapIndexed { idx, pt ->
                                    val x = padX + idx * stepX
                                    val normY = ((pt.averageRating - 1f) / 4f).coerceIn(0f, 1f)
                                    val y = size.height - 14f - (normY * (size.height - 28f))
                                    Offset(x, y)
                                }
                                pts.forEachIndexed { idx, p ->
                                    if (idx == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
                                }
                                drawPath(
                                    path = path,
                                    color = YggdrasilEmerald,
                                    style = Stroke(width = 5f, cap = StrokeCap.Round)
                                )
                                pts.forEachIndexed { idx, p ->
                                    val pt = activeSparkline[idx]
                                    val isSelected = inspectedPoint?.shortLabel == pt.shortLabel
                                    if (isSelected) {
                                        drawCircle(
                                            color = SacredAmber.copy(alpha = 0.30f),
                                            radius = 14f,
                                            center = p
                                        )
                                    }
                                    drawCircle(
                                        color = if (isSelected) SacredAmber else Color(0xFF38BDF8),
                                        radius = if (isSelected) 8.5f else 6.5f,
                                        center = p
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                activeSparkline.forEach { pt ->
                                    val isSelected = inspectedPoint?.shortLabel == pt.shortLabel
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHigh
                                        },
                                        modifier = Modifier.clickable {
                                            selectedSparklineLabel = pt.shortLabel
                                        }
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = pt.shortLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "${"%.2f".format(pt.averageRating)}★",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = SacredAmber,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }

                            inspectedPoint?.let { pt ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "${pt.fullName} • ${"%.2f".format(pt.averageRating)}★ avg (${pt.ratedCount} rated)",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        pt.topRatedTitle?.let { crownTitle ->
                                            val ratingTag = pt.topRating?.let { " (${"%.1f".format(it)}★)" }.orEmpty()
                                            Text(
                                                text = "Era Standout: $crownTitle$ratingTag",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Wave 9 #2: Director, Showrunner & Composer Affinity Rankings 2.0
            item(key = "creator_affinity_card") {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expandCreators = !expandCreators },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    imageVector = if (creatorRoleFilter == CreatorRoleCategory.COMPOSERS) {
                                        Icons.Default.MusicNote
                                    } else {
                                        Icons.Default.MovieCreation
                                    },
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "Director, Showrunner & Composer Affinity",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${creatorAffinities.size} Marvel creators ranked by your ★ scores & watched chapters",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Icon(
                                imageVector = if (expandCreators) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null
                            )
                        }

                        if (expandCreators) {
                            HorizontalDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CreatorRoleCategory.entries.forEach { roleCat ->
                                    FilterChip(
                                        selected = creatorRoleFilter == roleCat,
                                        onClick = {
                                            creatorRoleFilter = roleCat
                                            expandedCreatorName = null
                                        },
                                        label = { Text(roleCat.label) }
                                    )
                                }
                            }

                            creatorAffinities.take(14).forEachIndexed { idx, row ->
                                val isRowExpanded = expandedCreatorName == row.creatorName
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            expandedCreatorName = if (isRowExpanded) null else row.creatorName
                                        }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "#${idx + 1} ${row.creatorName}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = row.roleSubtitle,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = (row.averageRating?.let { "${"%.2f".format(it)}★ • " } ?: "") +
                                                    "${row.watchedCount}/${row.totalCount}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.tertiary
                                            )
                                        }

                                        if (isRowExpanded) {
                                            HorizontalDivider()
                                            val credits = row.creditTmdbIds.mapNotNull { byId[it] }
                                            credits.forEach { credit ->
                                                val epSuffix = credit.catalog.episodeRangeLabel
                                                    .takeIf { it.isNotBlank() }
                                                    ?.let { " ($it)" }
                                                    .orEmpty()
                                                val ratingLabel = credit.watchState?.personalRating
                                                    ?.let { "${"%.1f".format(it)}★" }
                                                    ?: if (credit.isWatched) "Watched" else "Unwatched"
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable(enabled = onOpenWatchLog != null) {
                                                            onOpenWatchLog?.invoke(credit)
                                                        }
                                                        .padding(vertical = 2.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "${if (credit.isWatched) "✓" else "○"} ${credit.catalog.title}$epSuffix",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (credit.isWatched) {
                                                            MaterialTheme.colorScheme.onSurface
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurfaceVariant
                                                        },
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Text(
                                                        text = ratingLabel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = if (credit.watchState?.personalRating != null) {
                                                            SacredAmber
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurfaceVariant
                                                        }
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

            // 5. Interactive S–D Visual Tier Studio Buckets (with 1-Tap Custom Tier Reassignment)
            MultiverseTier.entries.forEach { tier ->
                item(key = "tier_card_${tier.code}") {
                    val tierItems = studioTierBuckets[tier].orEmpty()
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
                                            text = tier.subtitle + (if (onSetStudioTierOverride != null) " • Tap title to move tier" else ""),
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
                                        text = "No titles in ${tier.code} Tier for ${studioScope.label} yet.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    tierItems.forEach { entry ->
                                        val rankNum = rankById[entry.catalog.tmdbId]
                                        val epSuffix = entry.catalog.episodeRangeLabel
                                            .takeIf { it.isNotBlank() }
                                            ?.let { " ($it)" }
                                            .orEmpty()
                                        val isPinnedOverride = tierOverridesMap.containsKey(entry.catalog.tmdbId)
                                        val isEditingThis = editingTierOverrideEntryId == entry.catalog.tmdbId
                                        val entryElo = eloMap[entry.catalog.tmdbId]?.eloScore?.roundToInt()

                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    editingTierOverrideEntryId = if (isEditingThis) null else entry.catalog.tmdbId
                                                }
                                                .padding(vertical = 2.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    val rankPrefix = rankNum?.let { "#$it " }.orEmpty()
                                                    Text(
                                                        text = "$rankPrefix${entry.catalog.title}$epSuffix" + (if (isPinnedOverride) " 📌" else ""),
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = "${entry.catalog.earthId.canonicalName} • ${entry.catalog.inUniverseYearStart}" +
                                                            (entryElo?.let { " • $it Elo" } ?: ""),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text(
                                                    text = entry.watchState?.personalRating?.let { "${"%.1f".format(it)}★" } ?: tier.code,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = tierAccent
                                                )
                                            }

                                            if (isEditingThis && onSetStudioTierOverride != null) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .horizontalScroll(rememberScrollState()),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    MultiverseTier.entries.forEach { targetTier ->
                                                        FilterChip(
                                                            selected = tier == targetTier,
                                                            onClick = {
                                                                onSetStudioTierOverride(entry.catalog.tmdbId, targetTier.code)
                                                                editingTierOverrideEntryId = null
                                                            },
                                                            label = {
                                                                Text("Move → ${targetTier.code}", style = MaterialTheme.typography.labelSmall)
                                                            }
                                                        )
                                                    }
                                                    if (isPinnedOverride) {
                                                        AssistChip(
                                                            onClick = {
                                                                onSetStudioTierOverride(entry.catalog.tmdbId, null)
                                                                editingTierOverrideEntryId = null
                                                            },
                                                            label = { Text("Auto", style = MaterialTheme.typography.labelSmall) }
                                                        )
                                                    }
                                                    if (onOpenWatchLog != null) {
                                                        AssistChip(
                                                            onClick = {
                                                                editingTierOverrideEntryId = null
                                                                onOpenWatchLog(entry)
                                                            },
                                                            label = { Text("Open Sheet", style = MaterialTheme.typography.labelSmall) }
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
            // Wave 19 (v8.4.0): Printable Continuity Zine PDF Book, Hall of Moments & #Theme Review Journal
            item {
                DiaryZineAndMomentsCard(
                    activeEntries = activeEntries,
                    activeProfileId = activeProfileId,
                    activeProfileName = activeProfileName,
                    onOpenWatchLog = onOpenWatchLog
                )
            }

            // Chronological Watch Diary, 12-Week Activity Heatmap & TMDB Sync Changelog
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
                                text = "Chronological Watch Diary & Heatmap",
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
                                        text = "$watchedWithUnverifiedStingers",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Text(
                                        text = "Unchecked Stingers",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // Wave 9 #6a: Interactive 12-Week Runtime & Viewing Activity Heatmap 2.0
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            val total84Hours = heatmapSummary.totalMinutesLast84 / 60
                            val rem84Mins = heatmapSummary.totalMinutesLast84 % 60
                            Text(
                                text = "Trailing 12-Week Runtime Heatmap • ${heatmapSummary.activeDaysLast84} active days • ${total84Hours}h ${rem84Mins}m • ${heatmapSummary.longestActiveDayStreak}d best streak",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(84.dp)
                                    .pointerInput(heatmapSummary) {
                                        detectTapGestures { offset ->
                                            val cols = 12
                                            val rows = 7
                                            val colW = size.width.toFloat() / cols
                                            val rowH = size.height.toFloat() / rows
                                            val col = (offset.x / colW).toInt().coerceIn(0, cols - 1)
                                            val row = (offset.y / rowH).toInt().coerceIn(0, rows - 1)
                                            val tappedIdx = col * rows + row
                                            if (tappedIdx in heatmapSummary.cells.indices) {
                                                selectedHeatmapIdx = if (selectedHeatmapIdx == tappedIdx) -1 else tappedIdx
                                            }
                                        }
                                    }
                                    .semantics {
                                        contentDescription = "Interactive 12-week Marvel runtime heatmap, tap any day cell to inspect"
                                    }
                            ) {
                                val cols = 12
                                val rows = 7
                                val gap = 4f
                                val cellW = (size.width - gap * (cols - 1)) / cols
                                val cellH = (size.height - gap * (rows - 1)) / rows
                                heatmapSummary.cells.forEachIndexed { i, cell ->
                                    val c = i / rows
                                    val r = i % rows
                                    val mins = cell.minutesWatched
                                    val fill = when {
                                        mins >= 240 -> SacredAmber
                                        mins >= 120 -> YggdrasilEmerald
                                        mins >= 45 -> YggdrasilEmerald.copy(alpha = 0.65f)
                                        mins > 0 -> YggdrasilEmerald.copy(alpha = 0.35f)
                                        else -> Color(0xFF1F283D)
                                    }
                                    val topLeft = Offset(c * (cellW + gap), r * (cellH + gap))
                                    val cellSize = Size(cellW, cellH)
                                    drawRoundRect(
                                        color = fill,
                                        topLeft = topLeft,
                                        size = cellSize,
                                        cornerRadius = CornerRadius(4f, 4f)
                                    )
                                    if (i == selectedHeatmapIdx) {
                                        drawRoundRect(
                                            color = Color.White,
                                            topLeft = topLeft,
                                            size = cellSize,
                                            cornerRadius = CornerRadius(4f, 4f),
                                            style = Stroke(width = 2.5f)
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Tap any square to inspect • Gold = 4h+ Marathon Day",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                heatmapSummary.busiestDayDate?.let { peakDate ->
                                    Text(
                                        text = "Peak: $peakDate (${heatmapSummary.busiestDayMinutes / 60}h ${heatmapSummary.busiestDayMinutes % 60}m)",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = SacredAmber
                                    )
                                }
                            }

                            if (selectedHeatmapIdx in heatmapSummary.cells.indices) {
                                val cell = heatmapSummary.cells[selectedHeatmapIdx]
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "${cell.date} • ${cell.minutesWatched} min (${cell.sessionCount} session${if (cell.sessionCount == 1) "" else "s"})",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (cell.minutesWatched >= 240) SacredAmber else MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = if (cell.titles.isEmpty()) {
                                                "No logged watch sessions on this day."
                                            } else {
                                                cell.titles.joinToString(" • ")
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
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

            // Wave 9 #6b: Post-Credits Stinger Completion Heatmap Matrix & 1-Tap Audit
            item(key = "stinger_heatmap_audit_card") {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expandStingerMatrix = !expandStingerMatrix },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = if (watchedWithUnverifiedStingers == 0) YggdrasilEmerald else SacredAmber
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "Post-Credits Stinger Heatmap & 1-Tap Audit",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "$stingersChecked/$titlesWithStingers stinger chapters verified • $watchedWithUnverifiedStingers watched unchecked",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Icon(
                                imageVector = if (expandStingerMatrix) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null
                            )
                        }

                        if (expandStingerMatrix) {
                            HorizontalDivider()
                            stingerSagaMatrix.forEach { row ->
                                val barColor = when {
                                    row.watchedStingerTitles == 0 -> MaterialTheme.colorScheme.outline
                                    row.unverifiedWatchedCount == 0 -> YggdrasilEmerald
                                    else -> SacredAmber
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = row.sagaName,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "${row.verifiedStingerTitles}/${row.watchedStingerTitles} watched (${row.totalStingerTitles} total)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = barColor,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { row.verifiedOfWatchedFraction },
                                        color = barColor,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                    )
                                }
                            }

                            if (unverifiedWatchedStingersList.isNotEmpty()) {
                                HorizontalDivider()
                                Text(
                                    text = "Watched Chapters With Unchecked Stingers (${unverifiedWatchedStingersList.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = SacredAmber
                                )
                                unverifiedWatchedStingersList.take(12).forEach { entry ->
                                    val stingerCnt = entry.catalog.postCreditsCount
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable(enabled = onOpenWatchLog != null) {
                                                    onOpenWatchLog?.invoke(entry)
                                                }
                                        ) {
                                            Text(
                                                text = entry.catalog.title,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "$stingerCnt post-credits scene${if (stingerCnt == 1) "" else "s"} • ${entry.catalog.sagaName}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (onVerifyStinger != null) {
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = YggdrasilEmerald.copy(alpha = 0.20f),
                                                modifier = Modifier.clickable {
                                                    onVerifyStinger(entry.catalog.tmdbId, true)
                                                }
                                            ) {
                                                Text(
                                                    text = "✓ Verify",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = YggdrasilEmerald,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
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

            // Wave 9 #4: Release Radar & Catalog Sync Changelog 2.0
            item(key = "sync_changelog_card") {
                val filteredChangelogs = when (changelogFilter) {
                    ChangelogTypeFilter.ALL -> syncChangelogs
                    ChangelogTypeFilter.RELEASE_SHIFTS -> syncChangelogs.filter {
                        it.changeType == "RELEASE_SHIFT" || it.changeType == "TITLE_UPDATE"
                    }
                    ChangelogTypeFilter.DISCOVERIES -> syncChangelogs.filter {
                        it.changeType == "NEW_DISCOVERY"
                    }
                    ChangelogTypeFilter.PINS_CUSTOM -> syncChangelogs.filter {
                        it.changeType == "USER_PIN" || it.changeType == "CUSTOM_ENTRY"
                    }
                }
                val todayIso = LocalDate.now().toString()
                val upcomingPremieres = activeEntries
                    .filter { (it.catalog.releaseDate ?: "") >= todayIso }
                    .sortedBy { it.catalog.releaseDate.orEmpty() }
                    .take(5)

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expandSyncChangelog = !expandSyncChangelog },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "Release Radar & Catalog Sync Changelog",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${syncChangelogs.size} logged date shifts, TMDB discoveries & custom pins",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Icon(
                                imageVector = if (expandSyncChangelog) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null
                            )
                        }
                        if (expandSyncChangelog) {
                            HorizontalDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ChangelogTypeFilter.entries.forEach { cf ->
                                    FilterChip(
                                        selected = changelogFilter == cf,
                                        onClick = { changelogFilter = cf },
                                        label = { Text(cf.label) }
                                    )
                                }
                            }

                            if (filteredChangelogs.isEmpty()) {
                                Text(
                                    text = "No entries in '${changelogFilter.label}' yet. Whenever TMDB shifts a premiere date, renames an announced project, discovers a new Marvel movie/season, or you pin a custom placement, it is logged automatically here.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                val fmt = DateTimeFormatter.ofPattern("MMM d, yyyy").withZone(ZoneId.systemDefault())
                                filteredChangelogs.take(25).forEach { log ->
                                    val badgeColor = when (log.changeType) {
                                        "RELEASE_SHIFT" -> SacredAmber
                                        "NEW_DISCOVERY" -> YggdrasilEmerald
                                        "TITLE_UPDATE" -> Color(0xFF38BDF8)
                                        "USER_PIN" -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.tertiary
                                    }
                                    val matchedEntry = byId[log.tmdbId]
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(enabled = matchedEntry != null && onOpenWatchLog != null) {
                                                matchedEntry?.let { onOpenWatchLog?.invoke(it) }
                                            }
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = log.title,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.weight(1f),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = badgeColor.copy(alpha = 0.20f)
                                                ) {
                                                    Text(
                                                        text = log.changeType.replace('_', ' '),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = badgeColor,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = "${fmt.format(Instant.ofEpochMilli(log.timestampEpochMs))} • ${log.detailMessage}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }

                            if (upcomingPremieres.isNotEmpty()) {
                                HorizontalDivider()
                                Text(
                                    text = "Tracked Upcoming Multiverse Slate",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                upcomingPremieres.forEach { upcoming ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(enabled = onOpenWatchLog != null) {
                                                onOpenWatchLog?.invoke(upcoming)
                                            },
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = upcoming.catalog.title,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = upcoming.catalog.releaseDate ?: "TBA",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = SacredAmber
                                        )
                                    }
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

    if (showWrappedYearPicker) {
        val currentYear = remember { LocalDate.now().year }
        val availableYears = remember(activeEntries, currentYear) {
            val years = mutableSetOf(currentYear, currentYear - 1)
            for (entry in activeEntries) {
                val ws = entry.watchState ?: continue
                ws.watchedDate?.take(4)?.toIntOrNull()?.let(years::add)
                ws.rewatchHistoryDates.forEach { rw ->
                    rw.take(4)?.toIntOrNull()?.let(years::add)
                }
            }
            years.sortedDescending().take(5)
        }

        AlertDialog(
            onDismissRequest = { showWrappedYearPicker = false },
            title = {
                Text("Marvel Multiverse Wrapped Story", fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Choose a viewing year or generate an All-Time 1080×1920 Story Poster for [$activeProfileBadge] $activeProfileName:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            showWrappedYearPicker = false
                            scope.launch {
                                ProgressPosterGenerator.renderAndShareMarvelWrappedStory(
                                    context = context,
                                    activeEntries = activeEntries,
                                    yearFilter = null,
                                    profileName = activeProfileName,
                                    profileBadge = activeProfileBadge
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("All-Time Multiverse Wrapped ($watchedCount watched)")
                    }
                    availableYears.forEach { yr ->
                        val yrPrefix = yr.toString()
                        val yrCount = activeEntries.count { e ->
                            e.watchState?.watchedDate?.startsWith(yrPrefix) == true ||
                                e.watchState?.rewatchHistoryDates?.any { it.startsWith(yrPrefix) } == true
                        }
                        OutlinedButton(
                            onClick = {
                                showWrappedYearPicker = false
                                scope.launch {
                                    ProgressPosterGenerator.renderAndShareMarvelWrappedStory(
                                        context = context,
                                        activeEntries = activeEntries,
                                        yearFilter = yr,
                                        profileName = activeProfileName,
                                        profileBadge = activeProfileBadge
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("$yr Year in Continuity" + if (yrCount > 0) " ($yrCount logged)" else "")
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showWrappedYearPicker = false }) {
                    Text("Cancel")
                }
            }
        )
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
