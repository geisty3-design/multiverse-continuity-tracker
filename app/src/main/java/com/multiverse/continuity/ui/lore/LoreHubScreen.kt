package com.multiverse.continuity.ui.lore

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.MovieFilter
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.PlaylistAddCheck
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.multiverse.continuity.core.qr.QrCodeMatrixEncoder
import com.multiverse.continuity.core.qr.ScannableQrCodeCanvas
import com.multiverse.continuity.data.local.entity.CustomWatchlistEntity
import com.multiverse.continuity.data.local.entity.SavedWatcherThreadEntity
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import com.multiverse.continuity.data.preferences.SpoilerShieldLevel
import com.multiverse.continuity.data.repository.WatchStateBackupManager
import com.multiverse.continuity.domain.lore.ActorVariantEntry
import com.multiverse.continuity.domain.lore.CodexCategory
import com.multiverse.continuity.domain.lore.CodexEntry
import com.multiverse.continuity.domain.lore.CreatorCameoType
import com.multiverse.continuity.domain.lore.MicroChronologyCatalog
import com.multiverse.continuity.domain.lore.MultiverseCodexCatalog
import com.multiverse.continuity.domain.lore.QuizFocusCategory
import com.multiverse.continuity.domain.lore.StingerPayoffStatus
import com.multiverse.continuity.domain.lore.TrialOfTheWatcherCatalog
import com.multiverse.continuity.domain.lore.WatcherContinuityEngine
import com.multiverse.continuity.domain.lore.WatcherMoodVibe
import com.multiverse.continuity.domain.lore.WatcherQuizQuestion
import com.multiverse.continuity.domain.lore.WatcherReply
import com.multiverse.continuity.domain.lore.WorldBuildingAndCameoCatalog
import com.multiverse.continuity.ui.components.WatcherLiveVoiceSessionCard
import com.multiverse.continuity.ui.components.rememberWatcherSpeechNarrator
import com.multiverse.continuity.ui.theme.badgeColor
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.UUID
import kotlin.math.roundToInt

enum class LoreSectionTab(val label: String) {
    WATCHER_AI("Ask Watcher"),
    CODEX("Codex"),
    INTERCUTS("Vault & Guides")
}

data class LoreDeepJumpRequest(
    val requestId: Long = System.currentTimeMillis(),
    val targetSubTab: LoreSectionTab,
    val focusCodexId: String? = null,
    val searchQuerySeed: String? = null,
    val archiveSubViewName: String? = null,
    val focusRetconId: String? = null
)

private enum class WatcherSubMode(val label: String) {
    QA("Ask Q&A"),
    MOOD_TIME("Mood & Time"),
    LIST_BUILDER("AI List Builder"),
    QUIZ("Trial Quiz")
}

private enum class ArchiveSubView(val label: String) {
    STINGER_VAULT("Stinger Vault"),
    INTERCUTS("Scene Chronology"),
    RELIC_CUSTODY("Relic Custody"),
    CAMEO_CHECKLIST("Cameos & Stan Lee"),
    WORLD_EASTER_EGGS("World & Score"),
    ACTOR_VARIANTS("Actor Variants"),
    CHRONOLOGY_RETCONS("Years & Retcons")
}

private enum class CodexArcFilter(val label: String) {
    ALL("All Arcs"),
    IN_PROGRESS("In Progress"),
    COMPLETED("Completed"),
    UNSTARTED("Unstarted")
}

private enum class StingerVaultFilter(val label: String) {
    ALL("All"),
    UNVERIFIED("Unverified"),
    DOOMSDAY_THREADS("Doomsday Threads"),
    PAID_OFF("Paid Off")
}

private data class ChronologyEraBucket(
    val shortLabel: String,
    val titleLabel: String,
    val yearRange: IntRange,
    val anchorYear: Float
)

private val CHRONOLOGY_ERA_BUCKETS = listOf(
    ChronologyEraBucket("<'50", "Ancient – WWII (≤1949)", Int.MIN_VALUE..1949, 1945f),
    ChronologyEraBucket("'50–'89", "Cold War (1950–1989)", 1950..1989, 1973f),
    ChronologyEraBucket("1990s", "1990s Mutant & Kree Era", 1990..1999, 1995f),
    ChronologyEraBucket("'00–'11", "Legacy & Phase 1 (2000–2011)", 2000..2011, 2008f),
    ChronologyEraBucket("'12–'17", "Avengers & Defenders (2012–2017)", 2012..2017, 2016f),
    ChronologyEraBucket("'18–'23", "Snap & Blip Era (2018–2023)", 2018..2023, 2018f),
    ChronologyEraBucket("'24–'29", "Multiverse Climax (2024–2029)", 2024..2099, 2027f)
)

private val SUGGESTED_WATCHER_PROMPTS = listOf(
    "Give me a spoiler-safe recap of my progress & what I need for Up Next",
    "What have I watched so far involving the Darkhold and Scarlet Witch?",
    "Explain Incursions, Anchor Beings, and Loki's Yggdrasil tree based on my log",
    "Recap Wilson Fisk & Daredevil's street-level NYC arc from what I've seen",
    "How do Doctor Doom and the Earth-828 Fantastic Four set up Doomsday?"
)

@Composable
fun LoreHubScreen(
    activeEntries: List<TimelineEntryRelation>,
    customWatchlists: List<CustomWatchlistEntity>,
    watcherEngine: WatcherContinuityEngine,
    savedWatcherThreads: List<SavedWatcherThreadEntity> = emptyList(),
    completedQuizIds: Set<String> = emptySet(),
    bestAllTimeQuizStreak: Int = 0,
    spoilerShieldLevel: SpoilerShieldLevel = SpoilerShieldLevel.STRICT_FIRST_WATCH,
    spottedCreatorCameoIds: Set<String> = emptySet(),
    onToggleSpottedCreatorCameo: (String) -> Unit = {},
    initialSubTab: LoreSectionTab = LoreSectionTab.WATCHER_AI,
    deepJumpRequest: LoreDeepJumpRequest? = null,
    onConsumeDeepJump: () -> Unit = {},
    onOpenWatchLog: (TimelineEntryRelation) -> Unit,
    onToggleWatched: (String, Boolean) -> Unit,
    onVerifyStingers: (String, Boolean) -> Unit = { _, _ -> },
    onSaveCustomWatchlist: (CustomWatchlistEntity) -> Unit,
    onDeleteCustomWatchlist: (String) -> Unit,
    onSaveWatcherThread: (SavedWatcherThreadEntity) -> Unit = {},
    onDeleteWatcherThread: (String) -> Unit = {},
    onRecordQuizProgress: (String, Int) -> Unit = { _, _ -> },
    onJumpToPrepPlanner: (String) -> Unit,
    onNavigateToPlaylists: () -> Unit = {}
) {
    var selectedTab by rememberSaveable(initialSubTab) { mutableStateOf(initialSubTab) }

    LaunchedEffect(deepJumpRequest?.requestId) {
        val req = deepJumpRequest ?: return@LaunchedEffect
        selectedTab = req.targetSubTab
        if (req.targetSubTab == LoreSectionTab.WATCHER_AI) {
            onConsumeDeepJump()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            val tabs = LoreSectionTab.entries
            tabs.forEachIndexed { idx, tab ->
                SegmentedButton(
                    shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
                    selected = selectedTab == tab,
                    onClick = { selectedTab = tab },
                    icon = {},
                    label = {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }
        }

        when (selectedTab) {
            LoreSectionTab.WATCHER_AI -> WatcherAiSection(
                activeEntries = activeEntries,
                watcherEngine = watcherEngine,
                savedWatcherThreads = savedWatcherThreads,
                completedQuizIds = completedQuizIds,
                bestAllTimeQuizStreak = bestAllTimeQuizStreak,
                spoilerShieldLevel = spoilerShieldLevel,
                onOpenWatchLog = onOpenWatchLog,
                onSaveCustomWatchlist = { wl ->
                    onSaveCustomWatchlist(wl)
                    onNavigateToPlaylists()
                },
                onSaveWatcherThread = onSaveWatcherThread,
                onDeleteWatcherThread = onDeleteWatcherThread,
                onRecordQuizProgress = onRecordQuizProgress
            )

            LoreSectionTab.CODEX -> CodexSection(
                activeEntries = activeEntries,
                spoilerShieldLevel = spoilerShieldLevel,
                deepJumpRequest = deepJumpRequest?.takeIf { it.targetSubTab == LoreSectionTab.CODEX },
                onConsumeDeepJump = onConsumeDeepJump,
                onOpenWatchLog = onOpenWatchLog,
                onToggleWatched = onToggleWatched,
                onJumpToPrepPlanner = onJumpToPrepPlanner,
                onSaveCodexAsWatchlist = { codex ->
                    onSaveCustomWatchlist(
                        CustomWatchlistEntity(
                            listId = "codex_${codex.id}_${System.currentTimeMillis()}",
                            name = "${codex.name} Rewatch",
                            description = codex.subtitle,
                            tmdbIds = codex.appearanceTmdbIds,
                            createdAtEpochMs = System.currentTimeMillis()
                        )
                    )
                    onNavigateToPlaylists()
                }
            )

            LoreSectionTab.INTERCUTS -> MultiverseArchivesSection(
                activeEntries = activeEntries,
                spoilerShieldLevel = spoilerShieldLevel,
                spottedCreatorCameoIds = spottedCreatorCameoIds,
                onToggleSpottedCreatorCameo = onToggleSpottedCreatorCameo,
                deepJumpRequest = deepJumpRequest?.takeIf { it.targetSubTab == LoreSectionTab.INTERCUTS },
                onConsumeDeepJump = onConsumeDeepJump,
                onOpenWatchLog = onOpenWatchLog,
                onToggleWatched = onToggleWatched,
                onVerifyStingers = onVerifyStingers,
                onBuildCustomWatchlist = { wl ->
                    onSaveCustomWatchlist(wl)
                    onNavigateToPlaylists()
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WatcherAiSection(
    activeEntries: List<TimelineEntryRelation>,
    watcherEngine: WatcherContinuityEngine,
    savedWatcherThreads: List<SavedWatcherThreadEntity>,
    completedQuizIds: Set<String>,
    bestAllTimeQuizStreak: Int,
    spoilerShieldLevel: SpoilerShieldLevel,
    onOpenWatchLog: (TimelineEntryRelation) -> Unit,
    onSaveCustomWatchlist: (CustomWatchlistEntity) -> Unit,
    onSaveWatcherThread: (SavedWatcherThreadEntity) -> Unit,
    onDeleteWatcherThread: (String) -> Unit,
    onRecordQuizProgress: (String, Int) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val speechNarrator = rememberWatcherSpeechNarrator()
    var subMode by rememberSaveable { mutableStateOf(WatcherSubMode.QA) }
    var questionDraft by rememberSaveable { mutableStateOf("") }
    var enforceSpoilerShield by rememberSaveable(spoilerShieldLevel) {
        mutableStateOf(spoilerShieldLevel != SpoilerShieldLevel.REWATCHER_OPEN)
    }
    var isAsking by remember { mutableStateOf(false) }
    var history by remember { mutableStateOf<List<Pair<String, WatcherReply>>>(emptyList()) }
    var liveVoiceContinuousLoop by rememberSaveable { mutableStateOf(true) }
    var savedSearchQuery by rememberSaveable { mutableStateOf("") }
    var pinnedSavedOnly by rememberSaveable { mutableStateOf(false) }

    // Wave 7 #3: Multi-item Time-Gap Refresher carousel state
    var timeGapIndex by rememberSaveable { mutableIntStateOf(0) }
    var dismissedTimeGapBanner by rememberSaveable { mutableStateOf(false) }

    // Wave 7 #4: Mood & Available-Time Recommender state (Chip + Natural-Language Bar)
    var selectedMood by rememberSaveable { mutableStateOf(WatcherMoodVibe.ANY) }
    var maxTimeBudgetMinutes by rememberSaveable { mutableIntStateOf(120) }
    var moodNaturalQuery by rememberSaveable { mutableStateOf("") }

    // Wave 7 #5: Hybrid AI + Offline Natural-Language Watchlist Builder state
    var nlWatchlistPrompt by rememberSaveable { mutableStateOf("") }
    var nlUnwatchedOnly by rememberSaveable { mutableStateOf(false) }
    var isBuildingWatchlist by remember { mutableStateOf(false) }
    var previewBuiltWatchlist by remember { mutableStateOf<CustomWatchlistEntity?>(null) }

    val timeGapRefreshers = remember(activeEntries) {
        WatcherContinuityEngine.detectTimeGapRefreshers(activeEntries)
    }
    val byId = remember(activeEntries) { activeEntries.associateBy { it.catalog.tmdbId } }
    val upNextEntry = remember(activeEntries) {
        activeEntries
            .filter { !it.isWatched }
            .minByOrNull { it.effectiveNarrativeSortKey }
    }
    val recommendations = remember(selectedMood, maxTimeBudgetMinutes, activeEntries) {
        WatcherContinuityEngine.recommendWithReasons(
            mood = selectedMood,
            maxMinutesBudget = maxTimeBudgetMinutes,
            activeEntries = activeEntries
        )
    }
    val filteredSavedThreads = remember(savedWatcherThreads, savedSearchQuery, pinnedSavedOnly) {
        savedWatcherThreads.filter { thread ->
            val matchesPin = !pinnedSavedOnly || thread.isPinned
            val matchesQuery = savedSearchQuery.isBlank() ||
                thread.question.contains(savedSearchQuery, ignoreCase = true) ||
                thread.headline.contains(savedSearchQuery, ignoreCase = true) ||
                thread.answerMarkdown.contains(savedSearchQuery, ignoreCase = true)
            matchesPin && matchesQuery
        }
    }

    fun copyBriefingToClipboard(title: String, body: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("Watcher Briefing", "$title\n\n$body"))
    }

    fun submitPrompt(promptText: String) {
        val clean = promptText.trim()
        if (clean.isEmpty() || isAsking) return
        subMode = WatcherSubMode.QA
        isAsking = true
        val priorTurns = history.take(3).reversed().map { (q, r) -> q to r.answerMarkdown }
        scope.launch {
            val reply = watcherEngine.askTheWatcher(
                userQuestion = clean,
                activeEntries = activeEntries,
                enforceSpoilerShield = enforceSpoilerShield,
                conversationHistory = priorTurns
            )
            history = listOf(clean to reply) + history
            questionDraft = ""
            isAsking = false
        }
    }

    fun summonBeforeYouPressPlayPrimer(target: TimelineEntryRelation) {
        if (isAsking) return
        subMode = WatcherSubMode.QA
        isAsking = true
        scope.launch {
            val reply = watcherEngine.generateBeforeYouPressPlayPrimer(
                targetEntry = target,
                activeEntries = activeEntries
            )
            history = listOf("Before You Press Play: ${target.catalog.title}" to reply) + history
            isAsking = false
        }
    }

    fun summonTimeGapRecap(index: Int) {
        val gap = timeGapRefreshers.getOrNull(index) ?: return
        if (isAsking) return
        subMode = WatcherSubMode.QA
        isAsking = true
        scope.launch {
            val reply = watcherEngine.generateTimeGapRefresher(
                gap = gap,
                activeEntries = activeEntries
            )
            history = listOf("${gap.daysSinceWatched}d Refresher: ${gap.priorWatchedEntry.catalog.title}" to reply) + history
            isAsking = false
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WatcherSubMode.entries.forEach { mode ->
                    FilterChip(
                        selected = subMode == mode,
                        onClick = { subMode = mode },
                        label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }

        // Wave 7 #3: Automatic >180-Day Time-Gap Refresher Banner (Rewatch-Aware + Multi-Item Cycle)
        if (subMode == WatcherSubMode.QA && !dismissedTimeGapBanner && timeGapRefreshers.isNotEmpty()) {
            val safeIdx = timeGapIndex % timeGapRefreshers.size
            val gap = timeGapRefreshers[safeIdx]
            item(key = "time_gap_refresher_card") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    Icons.Default.History,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "Time-Gap Refresher • ${gap.daysSinceWatched}d since ${gap.priorWatchedEntry.catalog.title}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                    Text(
                                        text = "${gap.connectionReason} before starting ${gap.upcomingEntry.catalog.title}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                            }
                            IconButton(
                                onClick = { dismissedTimeGapBanner = true },
                                modifier = Modifier.size(26.dp)
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Dismiss refresher banner",
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (timeGapRefreshers.size > 1) {
                                TextButton(
                                    onClick = { timeGapIndex = (safeIdx + 1) % timeGapRefreshers.size },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                ) {
                                    Text(
                                        text = "Gap ${safeIdx + 1}/${timeGapRefreshers.size} • Next ↻",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            Button(
                                onClick = { summonTimeGapRecap(safeIdx) },
                                enabled = !isAsking,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Text("60s Season Recap →", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }

        when (subMode) {
            WatcherSubMode.QUIZ -> {
                item {
                    TrialOfTheWatcherQuizCard(
                        activeEntries = activeEntries,
                        watcherEngine = watcherEngine,
                        completedQuizIds = completedQuizIds,
                        persistedBestStreak = bestAllTimeQuizStreak,
                        onOpenWatchLog = onOpenWatchLog,
                        onRecordQuizProgress = onRecordQuizProgress
                    )
                }
            }

            WatcherSubMode.MOOD_TIME -> {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Mood & Available-Time Recommender",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Type what you're in the mood for or tap vibe + runtime chips to rank Ready-Next unwatched blocks.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = moodNaturalQuery,
                                    onValueChange = { text ->
                                        moodNaturalQuery = text
                                        if (text.isNotBlank()) {
                                            val parsed = WatcherContinuityEngine.parseMoodAndRuntimePrompt(text)
                                            selectedMood = parsed.mood
                                            maxTimeBudgetMinutes = parsed.maxMinutesBudget
                                        }
                                    },
                                    placeholder = { Text("e.g. I have 90 minutes and want street-level espionage") },
                                    singleLine = true,
                                    trailingIcon = {
                                        if (moodNaturalQuery.isNotEmpty()) {
                                            IconButton(onClick = { moodNaturalQuery = "" }) {
                                                Icon(Icons.Default.Close, contentDescription = "Clear")
                                            }
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                WatcherMoodVibe.entries.forEach { mood ->
                                    FilterChip(
                                        selected = selectedMood == mood,
                                        onClick = { selectedMood = mood },
                                        label = { Text(mood.label, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(45 to "≤45m Ep", 95 to "≤95m", 140 to "≤140m Film", 0 to "Any Time").forEach { (mins, lbl) ->
                                    FilterChip(
                                        selected = maxTimeBudgetMinutes == mins,
                                        onClick = { maxTimeBudgetMinutes = mins },
                                        label = { Text(lbl, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                        }
                    }
                }
                if (recommendations.isEmpty()) {
                    item {
                        Text(
                            text = "No unwatched blocks match that exact vibe + time budget. Try widening to 'Any Time' or 'Any Vibe'.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }
                items(recommendations, key = { "rec_${it.entry.catalog.tmdbId}" }) { recItem ->
                    val rec = recItem.entry
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenWatchLog(rec) }
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rec.catalog.title, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "${rec.catalog.earthId.canonicalName} • ${recItem.matchReason}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (recItem.prereqsMet) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
                                    )
                                }
                                TextButton(
                                    onClick = { summonBeforeYouPressPlayPrimer(rec) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text("60s Primer →", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                            }
                            Text(
                                text = rec.catalog.placementReasoning,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            WatcherSubMode.LIST_BUILDER -> {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Natural-Language Custom Watchlist Builder",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Describe any character, actor, relic, organization, or theme — The Watcher uses Gemini AI (or all 111 Codex entries offline) to assemble an ordered playlist.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = nlWatchlistPrompt,
                                onValueChange = { nlWatchlistPrompt = it },
                                label = { Text("Describe arc (e.g. Every Darkhold & Agatha appearance)") },
                                singleLine = true,
                                trailingIcon = {
                                    if (nlWatchlistPrompt.isNotEmpty()) {
                                        IconButton(onClick = { nlWatchlistPrompt = "" }) {
                                            Icon(Icons.Default.Close, contentDescription = "Clear")
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilterChip(
                                    selected = nlUnwatchedOnly,
                                    onClick = {
                                        nlUnwatchedOnly = !nlUnwatchedOnly
                                        if (nlWatchlistPrompt.isNotBlank()) {
                                            previewBuiltWatchlist = WatcherContinuityEngine.buildWatchlistFromNaturalPrompt(
                                                nlWatchlistPrompt,
                                                activeEntries,
                                                unwatchedOnly = nlUnwatchedOnly
                                            )
                                        }
                                    },
                                    label = { Text("Unwatched Blocks Only", style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf(
                                    "Every Darkhold & Agatha appearance",
                                    "All HYDRA & Winter Soldier blocks",
                                    "Punisher & Daredevil NYC arc",
                                    "Adamantium, Tiamut & Weapon X",
                                    "Doctor Doom & Fantastic Four"
                                ).forEach { sample ->
                                    AssistChip(
                                        onClick = {
                                            nlWatchlistPrompt = sample
                                            previewBuiltWatchlist = WatcherContinuityEngine.buildWatchlistFromNaturalPrompt(
                                                sample,
                                                activeEntries,
                                                unwatchedOnly = nlUnwatchedOnly
                                            )
                                        },
                                        label = { Text(sample, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                            Button(
                                onClick = {
                                    if (isBuildingWatchlist) return@Button
                                    isBuildingWatchlist = true
                                    scope.launch {
                                        previewBuiltWatchlist = watcherEngine.buildSmartWatchlist(
                                            naturalPrompt = nlWatchlistPrompt,
                                            activeEntries = activeEntries,
                                            unwatchedOnly = nlUnwatchedOnly
                                        )
                                        isBuildingWatchlist = false
                                    }
                                },
                                enabled = nlWatchlistPrompt.isNotBlank() && !isBuildingWatchlist,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (isBuildingWatchlist) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Assembling...")
                                } else {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Assemble Continuity Watchlist")
                                }
                            }

                            previewBuiltWatchlist?.let { built ->
                                HorizontalDivider()
                                Text(
                                    text = "${built.name} (${built.tmdbIds.size} blocks)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = built.description,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                built.tmdbIds.take(10).forEachIndexed { i, id ->
                                    val itemEntry = byId[id]
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${i + 1}. ${(if (itemEntry?.isWatched == true) "✓ " else "")}${itemEntry?.catalog?.title ?: id}",
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable(enabled = itemEntry != null) {
                                                    itemEntry?.let(onOpenWatchLog)
                                                }
                                        )
                                        if (built.tmdbIds.size > 1) {
                                            IconButton(
                                                onClick = {
                                                    previewBuiltWatchlist = built.copy(tmdbIds = built.tmdbIds - id)
                                                },
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Icon(Icons.Default.Close, contentDescription = "Remove from list", modifier = Modifier.size(14.dp))
                                            }
                                        }
                                    }
                                }
                                if (built.tmdbIds.size > 10) {
                                    Text(
                                        text = "+ ${built.tmdbIds.size - 10} more ordered blocks...",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Button(
                                    onClick = { onSaveCustomWatchlist(built) },
                                    enabled = built.tmdbIds.isNotEmpty(),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.PlaylistAdd, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Save & Open in Playlists")
                                }
                            }
                        }
                    }
                }
            }

            WatcherSubMode.QA -> {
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
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Ask The Watcher 3.0 (Live Voice & Multi-Turn Q&A)",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Grounded in your ${activeEntries.count { it.isWatched }} watched entries (Gemini Helium or ${MultiverseCodexCatalog.CODEX_ENTRIES.size}-entry offline archive)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            // Major Wave 15 (v8.0.0) #1: Hands-Free Voice-Interactive "Ask The Watcher Live" Mode
                            WatcherLiveVoiceSessionCard(
                                narrator = speechNarrator,
                                isWatcherBusy = isAsking,
                                latestReply = history.firstOrNull()?.second,
                                replyTurnToken = history.size,
                                continuousLoopEnabled = liveVoiceContinuousLoop,
                                onToggleContinuousLoop = { liveVoiceContinuousLoop = it },
                                onSpokenQuestionCaptured = { spokenQuestion ->
                                    submitPrompt(spokenQuestion)
                                }
                            )

                            // Wave 7 #1: 1-Tap "Before You Press Play" Primer for active Up Next block
                            upNextEntry?.let { next ->
                                OutlinedButton(
                                    onClick = { summonBeforeYouPressPlayPrimer(next) },
                                    enabled = !isAsking,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "60s Primer Before Up Next: ${next.catalog.title}",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Shield,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Spoiler Shield (protect unwatched titles)",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                                Switch(
                                    checked = enforceSpoilerShield,
                                    onCheckedChange = { enforceSpoilerShield = it }
                                )
                            }

                            if (history.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Active conversation context (${history.size} turn${if (history.size == 1) "" else "s"})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                    TextButton(
                                        onClick = { history = emptyList() },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                        modifier = Modifier.height(24.dp)
                                    ) {
                                        Text("Reset Thread", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = questionDraft,
                                    onValueChange = { questionDraft = it },
                                    placeholder = {
                                        Text(
                                            if (history.isEmpty()) {
                                                "Ask about any character, artifact, or nexus event..."
                                            } else {
                                                "Ask a follow-up question in this thread..."
                                            }
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { submitPrompt(questionDraft) },
                                    enabled = !isAsking && questionDraft.isNotBlank()
                                ) {
                                    if (isAsking) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Send,
                                            contentDescription = "Ask The Watcher",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                SUGGESTED_WATCHER_PROMPTS.forEach { prompt ->
                                    AssistChip(
                                        onClick = { submitPrompt(prompt) },
                                        label = {
                                            Text(
                                                text = prompt,
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Live Session Replies with Citations, Follow-Up Chips, Copy & Save/Pin to Room
                items(
                    items = history,
                    key = { (q, r) -> "live_${q}_${r.title}_${history.indexOf(q to r)}" }
                ) { (question, reply) ->
                    val existingSaved = savedWatcherThreads.firstOrNull {
                        it.question == question && it.headline == reply.title
                    }
                    val citedEntries = reply.citedTmdbIds.mapNotNull { byId[it] }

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
                                    text = "You asked: \"$question\"",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    val liveSpeechKey = "live_${question.hashCode()}_${reply.title.hashCode()}"
                                    val isSpeakingLive = speechNarrator.isSpeaking(liveSpeechKey)
                                    IconButton(
                                        onClick = {
                                            speechNarrator.toggleSpeak(
                                                key = liveSpeechKey,
                                                title = reply.title,
                                                markdownBody = reply.answerMarkdown
                                            )
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isSpeakingLive) Icons.Default.Stop else Icons.Default.VolumeUp,
                                            contentDescription = if (isSpeakingLive) "Stop Reading" else "Read Briefing Aloud",
                                            tint = if (isSpeakingLive) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { copyBriefingToClipboard(reply.title, reply.answerMarkdown) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ContentCopy,
                                            contentDescription = "Copy Briefing",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            if (existingSaved == null) {
                                                onSaveWatcherThread(
                                                    SavedWatcherThreadEntity(
                                                        threadId = "wt_${System.currentTimeMillis()}",
                                                        question = question,
                                                        headline = reply.title,
                                                        answerMarkdown = reply.answerMarkdown,
                                                        isPoweredByGemini = reply.isPoweredByGemini,
                                                        createdAtEpochMs = System.currentTimeMillis(),
                                                        isPinned = false
                                                    )
                                                )
                                            } else {
                                                onSaveWatcherThread(existingSaved.copy(isPinned = !existingSaved.isPinned))
                                            }
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (existingSaved != null) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                            contentDescription = "Save Watcher Thread Offline",
                                            tint = if (existingSaved?.isPinned == true) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = reply.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = if (reply.isPoweredByGemini) "✨ Gemini AI" else "📚 Offline Archive",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }

                            Text(
                                text = reply.answerMarkdown,
                                style = MaterialTheme.typography.bodySmall
                            )

                            if (citedEntries.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    citedEntries.forEach { cited ->
                                        AssistChip(
                                            onClick = { onOpenWatchLog(cited) },
                                            label = {
                                                Text(
                                                    text = (if (cited.isWatched) "✓ " else "") + cited.catalog.title,
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            }
                                        )
                                    }
                                }
                            }

                            if (reply.suggestedFollowUps.isNotEmpty()) {
                                HorizontalDivider()
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    reply.suggestedFollowUps.forEach { followUp ->
                                        AssistChip(
                                            onClick = { submitPrompt(followUp) },
                                            label = {
                                                Text(
                                                    text = "↳ $followUp",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Wave 7 #2: Persistent Saved Watcher Q&A Threads in Room (Pin, Search, Copy, TTS & Resume)
                if (savedWatcherThreads.isNotEmpty()) {
                    item(key = "saved_threads_header") {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Saved Watcher Briefings (${savedWatcherThreads.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                FilterChip(
                                    selected = pinnedSavedOnly,
                                    onClick = { pinnedSavedOnly = !pinnedSavedOnly },
                                    label = { Text("Pinned Only", style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                            if (savedWatcherThreads.size > 2) {
                                OutlinedTextField(
                                    value = savedSearchQuery,
                                    onValueChange = { savedSearchQuery = it },
                                    placeholder = { Text("Search saved briefings...") },
                                    singleLine = true,
                                    trailingIcon = {
                                        if (savedSearchQuery.isNotEmpty()) {
                                            IconButton(onClick = { savedSearchQuery = "" }) {
                                                Icon(Icons.Default.Close, contentDescription = "Clear")
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                    items(filteredSavedThreads, key = { "saved_${it.threadId}" }) { saved ->
                        val savedSpeechKey = "saved_${saved.threadId}"
                        val isSpeakingSaved = speechNarrator.isSpeaking(savedSpeechKey)
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = (if (saved.isPinned) "📌 " else "") + saved.headline,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            speechNarrator.toggleSpeak(
                                                key = savedSpeechKey,
                                                title = saved.headline,
                                                markdownBody = saved.answerMarkdown
                                            )
                                        },
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isSpeakingSaved) Icons.Default.Stop else Icons.Default.VolumeUp,
                                            contentDescription = if (isSpeakingSaved) "Stop Reading" else "Read Briefing Aloud",
                                            tint = if (isSpeakingSaved) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { copyBriefingToClipboard(saved.headline, saved.answerMarkdown) },
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.ContentCopy,
                                            contentDescription = "Copy Briefing",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onSaveWatcherThread(saved.copy(isPinned = !saved.isPinned)) },
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.PushPin,
                                            contentDescription = "Pin Thread",
                                            tint = if (saved.isPinned) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteWatcherThread(saved.threadId) },
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "Delete Thread",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "Q: ${saved.question}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = saved.answerMarkdown,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                TextButton(
                                    onClick = {
                                        val restored = WatcherReply(
                                            title = saved.headline,
                                            answerMarkdown = saved.answerMarkdown,
                                            isPoweredByGemini = saved.isPoweredByGemini,
                                            spoilerShieldActive = enforceSpoilerShield
                                        )
                                        history = listOf(saved.question to restored) + history
                                    },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                    modifier = Modifier.height(26.dp)
                                ) {
                                    Text("Continue Thread in Q&A →", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TrialOfTheWatcherQuizCard(
    activeEntries: List<TimelineEntryRelation>,
    watcherEngine: WatcherContinuityEngine,
    completedQuizIds: Set<String>,
    persistedBestStreak: Int,
    onOpenWatchLog: (TimelineEntryRelation) -> Unit,
    onRecordQuizProgress: (String, Int) -> Unit
) {
    val scope = rememberCoroutineScope()
    val byId = remember(activeEntries) { activeEntries.associateBy { it.catalog.tmdbId } }
    val watchedIds = remember(activeEntries) {
        activeEntries.filter { it.isWatched }.map { it.catalog.tmdbId }.toSet()
    }
    var selectedFocus by rememberSaveable { mutableStateOf(QuizFocusCategory.ALL) }
    var missedQuestionIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var drillMissedOnly by rememberSaveable { mutableStateOf(false) }

    // Wave 7 #6 & Wave 7+: Prioritize unmastered questions first, plus 1-tap Missed Review drill mode!
    val totalUnlockedCount = remember(watchedIds) {
        TrialOfTheWatcherCatalog.eligibleQuestions(watchedIds).size
    }
    val eligiblePool = remember(watchedIds, completedQuizIds, selectedFocus, drillMissedOnly, missedQuestionIds) {
        val raw = TrialOfTheWatcherCatalog.eligibleQuestions(
            watchedTmdbIds = watchedIds,
            focus = selectedFocus,
            completedIds = completedQuizIds
        )
        if (drillMissedOnly && missedQuestionIds.isNotEmpty()) {
            val missedSubset = TrialOfTheWatcherCatalog.QUESTIONS.filter { it.id in missedQuestionIds }
            missedSubset.ifEmpty { raw }
        } else {
            val unseen = raw.filter { it.id !in completedQuizIds }
            val seen = raw.filter { it.id in completedQuizIds }
            unseen + seen
        }
    }

    var questionCursor by rememberSaveable { mutableIntStateOf(0) }
    var selectedOptionIdx by rememberSaveable { mutableIntStateOf(-1) }
    var correctTotal by rememberSaveable { mutableIntStateOf(0) }
    var answeredTotal by rememberSaveable { mutableIntStateOf(0) }
    var currentStreak by rememberSaveable { mutableIntStateOf(0) }
    var localBestStreak by rememberSaveable(persistedBestStreak) { mutableIntStateOf(persistedBestStreak) }
    var customAiQuestion by remember { mutableStateOf<WatcherQuizQuestion?>(null) }
    var isSummoningAi by remember { mutableStateOf(false) }
    var aiStatusNote by remember { mutableStateOf<String?>(null) }

    val effectiveBest = maxOf(localBestStreak, persistedBestStreak)
    val masteryProgress = remember(completedQuizIds.size, effectiveBest) {
        WatcherContinuityEngine.computeQuizMasteryProgress(completedQuizIds.size, effectiveBest)
    }

    val activeQuestion = customAiQuestion
        ?: eligiblePool.getOrElse(questionCursor % eligiblePool.size.coerceAtLeast(1)) {
            TrialOfTheWatcherCatalog.QUESTIONS.first()
        }
    val isQuestionAlreadyMastered = activeQuestion.id in completedQuizIds
    val sourceEntries = remember(activeQuestion.id, byId) {
        activeQuestion.requiredWatchedTmdbIds.mapNotNull { byId[it] }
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Shield,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Trial of The Watcher • ${masteryProgress.currentTitle}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Mastered ${completedQuizIds.size}/$totalUnlockedCount unlocked (${TrialOfTheWatcherCatalog.QUESTIONS.size} total archive questions)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                LinearProgressIndicator(
                    progress = { masteryProgress.progressFraction },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = if (masteryProgress.nextTitle != null) {
                        "Next Rank (${masteryProgress.currentScore}/${masteryProgress.nextTargetScore}): ${masteryProgress.nextTitle}"
                    } else {
                        "Maximum Watcher Mastery Rank Achieved!"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (missedQuestionIds.isNotEmpty()) {
                    FilterChip(
                        selected = drillMissedOnly,
                        onClick = {
                            drillMissedOnly = !drillMissedOnly
                            customAiQuestion = null
                            selectedOptionIdx = -1
                            questionCursor = 0
                        },
                        label = {
                            Text(
                                text = "Missed Review (${missedQuestionIds.size})",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    )
                }
                QuizFocusCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = !drillMissedOnly && selectedFocus == cat,
                        onClick = {
                            drillMissedOnly = false
                            selectedFocus = cat
                            customAiQuestion = null
                            selectedOptionIdx = -1
                            questionCursor = 0
                        },
                        label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "$correctTotal / $answeredTotal",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text("Session", style = MaterialTheme.typography.labelSmall)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "$currentStreak",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFBBF24)
                        )
                        Text("Streak", style = MaterialTheme.typography.labelSmall)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "$effectiveBest",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                        Text("All-Time Best", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            HorizontalDivider()

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = activeQuestion.eraOrSourceBadge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                if (isQuestionAlreadyMastered) {
                    Text(
                        text = "✓ Mastered",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Text(
                text = activeQuestion.question,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )

            activeQuestion.options.forEachIndexed { idx, optText ->
                val isAnswered = selectedOptionIdx >= 0
                val isCorrectChoice = idx == activeQuestion.correctIndex
                val isSelectedChoice = idx == selectedOptionIdx

                val bgColor = when {
                    !isAnswered -> MaterialTheme.colorScheme.surfaceContainerHigh
                    isCorrectChoice -> Color(0xFF14532D)
                    isSelectedChoice -> Color(0xFF7F1D1D)
                    else -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.6f)
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = bgColor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !isAnswered) {
                            selectedOptionIdx = idx
                            answeredTotal++
                            if (idx == activeQuestion.correctIndex) {
                                correctTotal++
                                currentStreak++
                                if (currentStreak > localBestStreak) localBestStreak = currentStreak
                                onRecordQuizProgress(activeQuestion.id, currentStreak)
                                if (activeQuestion.id in missedQuestionIds) {
                                    val updated = missedQuestionIds - activeQuestion.id
                                    missedQuestionIds = updated
                                    if (updated.isEmpty()) drillMissedOnly = false
                                }
                            } else {
                                currentStreak = 0
                                if (!activeQuestion.id.startsWith("gemini_live_")) {
                                    missedQuestionIds = missedQuestionIds + activeQuestion.id
                                }
                            }
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${'A' + idx}. $optText",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isAnswered && isCorrectChoice) FontWeight.Bold else FontWeight.Normal,
                            color = if (isAnswered && (isCorrectChoice || isSelectedChoice)) {
                                Color.White
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.weight(1f)
                        )
                        if (isAnswered && isCorrectChoice) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF4ADE80),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            if (selectedOptionIdx >= 0) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (selectedOptionIdx == activeQuestion.correctIndex) {
                                "✓ Worthy of The Watcher!"
                            } else {
                                "Nexus Branch Diverged"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (selectedOptionIdx == activeQuestion.correctIndex) {
                                Color(0xFF4ADE80)
                            } else {
                                MaterialTheme.colorScheme.error
                            }
                        )
                        Text(
                            text = activeQuestion.explanation,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (sourceEntries.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                sourceEntries.forEach { src ->
                                    AssistChip(
                                        onClick = { onOpenWatchLog(src) },
                                        label = {
                                            Text(
                                                text = "Source → ${src.catalog.title}",
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            aiStatusNote?.let { note ->
                Text(
                    text = note,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        customAiQuestion = null
                        aiStatusNote = null
                        selectedOptionIdx = -1
                        questionCursor++
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Next Question →")
                }

                OutlinedButton(
                    onClick = {
                        if (isSummoningAi) return@OutlinedButton
                        scope.launch {
                            isSummoningAi = true
                            aiStatusNote = null
                            val generated = watcherEngine.generateSpoilerSafeQuizQuestion(activeEntries)
                            if (generated != null) {
                                selectedOptionIdx = -1
                                customAiQuestion = generated
                            } else {
                                customAiQuestion = null
                                selectedOptionIdx = -1
                                questionCursor++
                                aiStatusNote = if (watchedIds.isEmpty()) {
                                    "Mark at least 1 title watched to summon custom AI continuity questions."
                                } else {
                                    "Offline Archive Question served (add a Gemini API key in Settings → APIs & Trakt for infinite AI questions)."
                                }
                            }
                            isSummoningAi = false
                        }
                    },
                    enabled = !isSummoningAi,
                    modifier = Modifier.weight(1f)
                ) {
                    if (isSummoningAi) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Summoning...")
                    } else {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("AI Question")
                    }
                }
            }
        }
    }
}

@Composable
private fun CodexSection(
    activeEntries: List<TimelineEntryRelation>,
    spoilerShieldLevel: SpoilerShieldLevel = SpoilerShieldLevel.STRICT_FIRST_WATCH,
    deepJumpRequest: LoreDeepJumpRequest? = null,
    onConsumeDeepJump: () -> Unit = {},
    onOpenWatchLog: (TimelineEntryRelation) -> Unit,
    onToggleWatched: (String, Boolean) -> Unit,
    onJumpToPrepPlanner: (String) -> Unit,
    onSaveCodexAsWatchlist: (CodexEntry) -> Unit
) {
    var categoryFilter by rememberSaveable { mutableStateOf<CodexCategory?>(null) }
    var arcFilter by rememberSaveable { mutableStateOf(CodexArcFilter.ALL) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var expandedCodexId by rememberSaveable { mutableStateOf<String?>("tva_organization") }
    var expandOrgsCategory by rememberSaveable { mutableStateOf(true) }
    var expandCharsCategory by rememberSaveable { mutableStateOf(false) }
    var expandArtifactsCategory by rememberSaveable { mutableStateOf(false) }
    var expandLocationsCategory by rememberSaveable { mutableStateOf(false) }
    val byId = remember(activeEntries) { activeEntries.associateBy { it.catalog.tmdbId } }

    LaunchedEffect(deepJumpRequest?.requestId) {
        val req = deepJumpRequest ?: return@LaunchedEffect
        categoryFilter = null
        arcFilter = CodexArcFilter.ALL
        req.focusCodexId?.let { cid ->
            expandedCodexId = cid
            val targetEntry = MultiverseCodexCatalog.CODEX_ENTRIES.firstOrNull { it.id == cid }
            if (targetEntry != null) {
                searchQuery = targetEntry.name
                when (targetEntry.category) {
                    CodexCategory.ORGANIZATION_TEAM -> expandOrgsCategory = true
                    CodexCategory.CHARACTER_VARIANT -> expandCharsCategory = true
                    CodexCategory.COSMIC_ARTIFACT -> expandArtifactsCategory = true
                    CodexCategory.NEXUS_LOCATION -> expandLocationsCategory = true
                }
            }
        } ?: req.searchQuerySeed?.let { searchQuery = it }
        onConsumeDeepJump()
    }

    val groupedCodex = remember(categoryFilter, arcFilter, searchQuery, byId) {
        val q = searchQuery.trim().lowercase()
        CodexCategory.entries
            .filter { categoryFilter == null || it == categoryFilter }
            .associateWith { cat ->
                MultiverseCodexCatalog.CODEX_ENTRIES.filter { entry ->
                    val matchesCategory = entry.category == cat
                    val matchesSearch = q.isBlank() ||
                        entry.name.lowercase().contains(q) ||
                        entry.subtitle.lowercase().contains(q) ||
                        entry.loreSummary.lowercase().contains(q) ||
                        entry.searchKeywords.any { kw -> kw.contains(q) }
                    val apps = entry.appearanceTmdbIds.mapNotNull { byId[it] }
                    val watchedCount = apps.count { it.isWatched }
                    val matchesArc = when (arcFilter) {
                        CodexArcFilter.ALL -> true
                        CodexArcFilter.IN_PROGRESS -> watchedCount in 1 until apps.size
                        CodexArcFilter.COMPLETED -> apps.isNotEmpty() && watchedCount == apps.size
                        CodexArcFilter.UNSTARTED -> watchedCount == 0
                    }
                    matchesCategory && matchesSearch && matchesArc
                }
            }
            .filterValues { it.isNotEmpty() }
    }

    val totalMatchingCount = remember(groupedCodex) { groupedCodex.values.sumOf { it.size } }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search ${MultiverseCodexCatalog.CODEX_ENTRIES.size} heroes, teams, relics & realms...") },
                singleLine = true,
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear")
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = categoryFilter == null,
                        onClick = { categoryFilter = null },
                        label = { Text("All (${MultiverseCodexCatalog.CODEX_ENTRIES.size})") }
                    )
                    CodexCategory.entries.forEach { cat ->
                        val count = MultiverseCodexCatalog.CODEX_ENTRIES.count { it.category == cat }
                        FilterChip(
                            selected = categoryFilter == cat,
                            onClick = { categoryFilter = if (categoryFilter == cat) null else cat },
                            label = { Text("${cat.label} ($count)") }
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CodexArcFilter.entries.forEach { af ->
                        FilterChip(
                            selected = arcFilter == af,
                            onClick = { arcFilter = af },
                            label = { Text(af.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                    if (arcFilter != CodexArcFilter.ALL || searchQuery.isNotBlank() || categoryFilter != null) {
                        Text(
                            text = "$totalMatchingCount shown",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        groupedCodex.forEach { (cat, entries) ->
            val sectionExpanded = if (categoryFilter != null || arcFilter != CodexArcFilter.ALL || searchQuery.isNotBlank()) {
                true
            } else {
                when (cat) {
                    CodexCategory.ORGANIZATION_TEAM -> expandOrgsCategory
                    CodexCategory.CHARACTER_VARIANT -> expandCharsCategory
                    CodexCategory.COSMIC_ARTIFACT -> expandArtifactsCategory
                    CodexCategory.NEXUS_LOCATION -> expandLocationsCategory
                }
            }

            item(key = "codex_cat_${cat.name}") {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            when (cat) {
                                CodexCategory.ORGANIZATION_TEAM -> expandOrgsCategory = !expandOrgsCategory
                                CodexCategory.CHARACTER_VARIANT -> expandCharsCategory = !expandCharsCategory
                                CodexCategory.COSMIC_ARTIFACT -> expandArtifactsCategory = !expandArtifactsCategory
                                CodexCategory.NEXUS_LOCATION -> expandLocationsCategory = !expandLocationsCategory
                            }
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${cat.label} (${entries.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = cat.sectionSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (categoryFilter == null && arcFilter == CodexArcFilter.ALL && searchQuery.isBlank()) {
                            Icon(
                                imageVector = if (sectionExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (sectionExpanded) "Collapse section" else "Expand section",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            if (sectionExpanded) {
                items(
                    items = entries,
                    key = { it.id }
                ) { codex ->
                    CodexEntryCard(
                        codex = codex,
                        appearances = codex.appearanceTmdbIds.mapNotNull { byId[it] },
                        spoilerShieldLevel = spoilerShieldLevel,
                        isExpanded = expandedCodexId == codex.id,
                        onToggleExpand = {
                            expandedCodexId = if (expandedCodexId == codex.id) null else codex.id
                        },
                        onSaveAsWatchlist = { onSaveCodexAsWatchlist(codex) },
                        onJumpToPrepPlanner = onJumpToPrepPlanner,
                        onOpenWatchLog = onOpenWatchLog,
                        onToggleWatched = onToggleWatched
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CodexEntryCard(
    codex: CodexEntry,
    appearances: List<TimelineEntryRelation>,
    spoilerShieldLevel: SpoilerShieldLevel,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onSaveAsWatchlist: () -> Unit,
    onJumpToPrepPlanner: (String) -> Unit,
    onOpenWatchLog: (TimelineEntryRelation) -> Unit,
    onToggleWatched: (String, Boolean) -> Unit
) {
    var peekFullLore by rememberSaveable(codex.id) { mutableStateOf(false) }
    val watchedCount = appearances.count { it.isWatched }
    val totalCount = appearances.size.coerceAtLeast(1)
    val shieldActive = spoilerShieldLevel != SpoilerShieldLevel.REWATCHER_OPEN && !peekFullLore
    val report = remember(codex.id, appearances, shieldActive) {
        MultiverseCodexCatalog.progressiveReport(
            codex = codex,
            appearances = appearances,
            spoilerShieldOn = shieldActive
        )
    }
    val culminatingTarget = appearances.lastOrNull()

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggleExpand)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = codex.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = codex.subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "$watchedCount/${appearances.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.tertiary,
                        fontWeight = FontWeight.Bold
                    )
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null
                    )
                }
            }

            LinearProgressIndicator(
                progress = { (watchedCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = report.statusLine,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
                if (watchedCount < appearances.size && appearances.isNotEmpty()) {
                    TextButton(
                        onClick = { peekFullLore = !peekFullLore },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier.height(26.dp)
                    ) {
                        Icon(
                            imageVector = if (peekFullLore) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (peekFullLore) "Re-shield" else "Shield (${report.lockedChaptersCount} locked)",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }

            Text(
                text = report.visibleBio,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (isExpanded && report.unlockedChapters.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    report.unlockedChapters.forEach { ch ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "✓ ${ch.chapterTitle}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            if (isExpanded && appearances.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onSaveAsWatchlist,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.PlaylistAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Rewatch List (${appearances.size})",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (culminatingTarget != null && appearances.size >= 2) {
                        OutlinedButton(
                            onClick = { onJumpToPrepPlanner(culminatingTarget.catalog.tmdbId) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.MovieFilter, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Event Prep",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
                HorizontalDivider()
                appearances.forEach { entry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenWatchLog(entry) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.catalog.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "${entry.catalog.earthId.canonicalName} • Year ${entry.catalog.inUniverseYearStart}",
                                style = MaterialTheme.typography.labelSmall,
                                color = entry.catalog.earthId.badgeColor()
                            )
                        }
                        IconButton(
                            onClick = { onToggleWatched(entry.catalog.tmdbId, !entry.isWatched) }
                        ) {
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
        }
    }
}

/**
 * Wave 6 Vault & Guides Hub:
 * 1) Post-Credits Stinger Vault & Payoff Tracker 2.0 (with 1-tap Stinger Verification & Doomsday Thread tracking)
 * 2) Scene-Level Simultaneous Timestamp Intercuts (with 1-tap Playlist export)
 * 3) 24+ Multiverse Actor & Variant Crossover Directory (spoiler-shielded twist cameos + 1-tap Variant Playlist)
 * 4) Interactive Century Timeline Year Scrubber + Visual Era Density Histogram + 12 Collapsible TVA Retcon Dossiers
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MultiverseArchivesSection(
    activeEntries: List<TimelineEntryRelation>,
    spoilerShieldLevel: SpoilerShieldLevel = SpoilerShieldLevel.STRICT_FIRST_WATCH,
    spottedCreatorCameoIds: Set<String> = emptySet(),
    onToggleSpottedCreatorCameo: (String) -> Unit = {},
    deepJumpRequest: LoreDeepJumpRequest? = null,
    onConsumeDeepJump: () -> Unit = {},
    onOpenWatchLog: (TimelineEntryRelation) -> Unit,
    onToggleWatched: (String, Boolean) -> Unit,
    onVerifyStingers: (String, Boolean) -> Unit,
    onBuildCustomWatchlist: (CustomWatchlistEntity) -> Unit
) {
    var subView by rememberSaveable { mutableStateOf(ArchiveSubView.STINGER_VAULT) }
    var expandedGuideId by rememberSaveable { mutableStateOf<String?>("furys_big_week") }
    var showSingleFilmFlashbackMaps by rememberSaveable { mutableStateOf(false) }
    var expandedFlashbackFilmId by rememberSaveable { mutableStateOf<String?>("movie:299534") }

    // Relic Custody state
    var relicSearchQuery by rememberSaveable { mutableStateOf("") }
    var expandedRelicId by rememberSaveable { mutableStateOf<String?>("relic_space_stone_tesseract") }

    // Cameos & Stan Lee Checklist state
    var cameoFilterMode by rememberSaveable { mutableStateOf("ALL_CREATORS") }
    var cameoSearchQuery by rememberSaveable { mutableStateOf("") }
    var revealedVariantCameoIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    // World-Building & Musical Leitmotif state
    var showMusicalLeitmotifsSubTab by rememberSaveable { mutableStateOf(false) }
    var worldSearchQuery by rememberSaveable { mutableStateOf("") }
    var expandedWorldThreadId by rememberSaveable { mutableStateOf<String?>("wb_roxxon_corp") }

    // Stinger Vault state
    var stingerFilter by rememberSaveable { mutableStateOf(StingerVaultFilter.ALL) }
    var stingerSearchQuery by rememberSaveable { mutableStateOf("") }
    var revealedStingerIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    // Actor Variant state
    var actorSearchQuery by rememberSaveable { mutableStateOf("") }
    var revealedActorIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    // Chronology Scrubber & Retcons state
    var selectedYearAnchor by rememberSaveable { mutableFloatStateOf(2027f) }
    var ancientPre1940Mode by rememberSaveable { mutableStateOf(false) }
    var expandedRetconId by rememberSaveable { mutableStateOf<String?>("retcon_homecoming_8_years") }

    LaunchedEffect(deepJumpRequest?.requestId) {
        val req = deepJumpRequest ?: return@LaunchedEffect
        val targetArchive = req.archiveSubViewName?.let { raw ->
            runCatching { ArchiveSubView.valueOf(raw) }.getOrNull()
        }
        if (targetArchive != null) {
            subView = targetArchive
            when (targetArchive) {
                ArchiveSubView.STINGER_VAULT -> {
                    stingerFilter = StingerVaultFilter.ALL
                    stingerSearchQuery = req.searchQuerySeed.orEmpty()
                }
                ArchiveSubView.INTERCUTS -> {
                    val seed = req.searchQuerySeed.orEmpty()
                    if (seed.isNotBlank()) {
                        val matchFilm = MicroChronologyCatalog.SCENE_FLASHBACK_MAP.firstOrNull {
                            it.filmTitle.contains(seed, ignoreCase = true)
                        }
                        if (matchFilm != null) {
                            showSingleFilmFlashbackMaps = true
                            expandedFlashbackFilmId = matchFilm.tmdbId
                        }
                    }
                }
                ArchiveSubView.RELIC_CUSTODY -> {
                    relicSearchQuery = req.searchQuerySeed.orEmpty()
                    WorldBuildingAndCameoCatalog.RELIC_CUSTODY_TIMELINES.firstOrNull {
                        it.relicName.contains(relicSearchQuery, ignoreCase = true)
                    }?.let { expandedRelicId = it.id }
                }
                ArchiveSubView.CAMEO_CHECKLIST -> {
                    cameoSearchQuery = req.searchQuerySeed.orEmpty()
                }
                ArchiveSubView.WORLD_EASTER_EGGS -> {
                    val seed = req.searchQuerySeed.orEmpty()
                    worldSearchQuery = seed
                    val matchesMotifOnly = seed.isNotBlank() &&
                        WorldBuildingAndCameoCatalog.WORLD_BUILDING_INDEX.none {
                            it.organizationOrMotifName.contains(seed, ignoreCase = true)
                        } &&
                        WorldBuildingAndCameoCatalog.MUSICAL_LEITMOTIFS.any {
                            it.primaryMotifTitle.contains(seed, ignoreCase = true) ||
                                it.composer.contains(seed, ignoreCase = true)
                        }
                    showMusicalLeitmotifsSubTab = matchesMotifOnly
                }
                ArchiveSubView.ACTOR_VARIANTS -> {
                    actorSearchQuery = req.searchQuerySeed.orEmpty()
                }
                ArchiveSubView.CHRONOLOGY_RETCONS -> {
                    req.focusRetconId?.let { expandedRetconId = it }
                }
            }
        }
        onConsumeDeepJump()
    }

    val byId = remember(activeEntries) { activeEntries.associateBy { it.catalog.tmdbId } }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ArchiveSubView.entries.forEach { mode ->
                FilterChip(
                    selected = subView == mode,
                    onClick = { subView = mode },
                    label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        when (subView) {
            ArchiveSubView.STINGER_VAULT -> {
                val allStingerPairs = remember(activeEntries) {
                    activeEntries
                        .filter { it.catalog.postCreditsCount > 0 || it.catalog.postCreditsHint.isNotBlank() }
                        .sortedBy { it.effectiveNarrativeSortKey }
                        .map { entry ->
                            entry to MultiverseCodexCatalog.resolveStingerVaultAnalysis(entry, activeEntries)
                        }
                }
                val totalStingers = allStingerPairs.size
                val verifiedStingers = allStingerPairs.count { it.second.isFullyVerifiedByViewer }
                val doomsdayThreadCount = allStingerPairs.count {
                    it.second.status == StingerPayoffStatus.PENDING_DOOMSDAY_CLIMAX
                }

                val filteredStingers = remember(allStingerPairs, stingerFilter, stingerSearchQuery) {
                    val q = stingerSearchQuery.trim().lowercase()
                    allStingerPairs.filter { (entry, analysis) ->
                        val matchesFilter = when (stingerFilter) {
                            StingerVaultFilter.ALL -> true
                            StingerVaultFilter.UNVERIFIED -> !analysis.isFullyVerifiedByViewer
                            StingerVaultFilter.DOOMSDAY_THREADS ->
                                analysis.status == StingerPayoffStatus.PENDING_DOOMSDAY_CLIMAX ||
                                    analysis.status == StingerPayoffStatus.OPEN_FUTURE_THREAD
                            StingerVaultFilter.PAID_OFF -> analysis.status == StingerPayoffStatus.PAID_OFF
                        }
                        val matchesSearch = q.isBlank() ||
                            entry.catalog.title.lowercase().contains(q) ||
                            entry.catalog.postCreditsHint.lowercase().contains(q) ||
                            analysis.payoffNote.lowercase().contains(q)
                        matchesFilter && matchesSearch
                    }
                }

                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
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
                                        text = "Post-Credits Stinger Vault",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "$verifiedStingers / $totalStingers Verified",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = {
                                        (verifiedStingers.toFloat() / totalStingers.coerceAtLeast(1).toFloat())
                                            .coerceIn(0f, 1f)
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    text = "$doomsdayThreadCount stingers actively set up Avengers: Doomsday & Secret Wars. Tap ✓ Verify to log watched credits scenes.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = stingerSearchQuery,
                                onValueChange = { stingerSearchQuery = it },
                                placeholder = { Text("Search post-credits scenes, cameos, or payoffs...") },
                                singleLine = true,
                                trailingIcon = {
                                    if (stingerSearchQuery.isNotEmpty()) {
                                        IconButton(onClick = { stingerSearchQuery = "" }) {
                                            Icon(Icons.Default.Close, contentDescription = "Clear")
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StingerVaultFilter.entries.forEach { sf ->
                                    FilterChip(
                                        selected = stingerFilter == sf,
                                        onClick = { stingerFilter = sf },
                                        label = { Text(sf.label, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                        }
                    }

                    items(filteredStingers, key = { "stinger_${it.first.catalog.tmdbId}" }) { (item, analysis) ->
                        val unlocked = spoilerShieldLevel.shouldRevealTwistOrCameo(item.isWatched) ||
                            item.catalog.tmdbId in revealedStingerIds
                        val statusBadgeColor = when (analysis.status) {
                            StingerPayoffStatus.PAID_OFF -> MaterialTheme.colorScheme.primary
                            StingerPayoffStatus.PENDING_DOOMSDAY_CLIMAX -> MaterialTheme.colorScheme.tertiary
                            StingerPayoffStatus.OPEN_FUTURE_THREAD -> MaterialTheme.colorScheme.secondary
                            StingerPayoffStatus.EPILOGUE_COMEDY -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        val payoffEntries = analysis.payoffTmdbIds.mapNotNull { byId[it] }

                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            modifier = Modifier.fillMaxWidth()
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
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { onOpenWatchLog(item) }
                                    ) {
                                        Text(item.catalog.title, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = "${item.catalog.postCreditsCount.coerceAtLeast(1)} Scene(s) • ${item.catalog.earthId.canonicalName} • ${analysis.status.label}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = statusBadgeColor,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        FilterChip(
                                            selected = analysis.isFullyVerifiedByViewer,
                                            onClick = {
                                                onVerifyStingers(
                                                    item.catalog.tmdbId,
                                                    !analysis.isFullyVerifiedByViewer
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = if (analysis.isFullyVerifiedByViewer) "✓ Verified" else "Verify",
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            }
                                        )
                                        IconButton(
                                            onClick = {
                                                revealedStingerIds = if (item.catalog.tmdbId in revealedStingerIds) {
                                                    revealedStingerIds - item.catalog.tmdbId
                                                } else {
                                                    revealedStingerIds + item.catalog.tmdbId
                                                }
                                            }
                                        ) {
                                            Icon(
                                                imageVector = if (unlocked) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                                contentDescription = "Toggle Stinger Spoiler Shield",
                                                tint = MaterialTheme.colorScheme.tertiary
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = if (unlocked) {
                                        item.catalog.postCreditsHint.ifBlank {
                                            "${item.catalog.postCreditsCount} theatrical credits stinger scene(s)."
                                        }
                                    } else {
                                        "Spoiler Shield Active — Verify stinger, mark watched, or tap eye icon to peek scene & payoff notes."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (unlocked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                if (unlocked && analysis.payoffNote.isNotBlank()) {
                                    Text(
                                        text = "Continuity Impact: ${analysis.payoffNote}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }

                                if (unlocked && payoffEntries.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        payoffEntries.forEach { target ->
                                            AssistChip(
                                                onClick = { onOpenWatchLog(target) },
                                                label = {
                                                    Text(
                                                        text = "Payoff → " + (if (target.isWatched) "✓ " else "") + target.catalog.title,
                                                        style = MaterialTheme.typography.labelSmall
                                                    )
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

            ArchiveSubView.INTERCUTS -> {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = !showSingleFilmFlashbackMaps,
                                    onClick = { showSingleFilmFlashbackMaps = false },
                                    label = { Text("Multi-Film Intercuts (${MicroChronologyCatalog.GUIDES.size})", style = MaterialTheme.typography.labelSmall) }
                                )
                                FilterChip(
                                    selected = showSingleFilmFlashbackMaps,
                                    onClick = { showSingleFilmFlashbackMaps = true },
                                    label = { Text("Flashback & Time-Heist Maps (${MicroChronologyCatalog.SCENE_FLASHBACK_MAP.size})", style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                            Text(
                                text = if (!showSingleFilmFlashbackMaps) {
                                    "Scene-level simultaneous timestamp guides for overlapping Marvel films, One-Shots, and TV episodes."
                                } else {
                                    "Exact HH:MM:SS scene chronology maps for time-spanning films (Endgame Time Heist, Eternals 5000 BC–2024, Black Widow 1995/2016/2023, First Steps 1960–1968, and more)."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (!showSingleFilmFlashbackMaps) {
                        items(MicroChronologyCatalog.GUIDES, key = { it.id }) { guide ->
                            val isExpanded = expandedGuideId == guide.id
                            val involvedEntries = guide.involvedTmdbIds.mapNotNull { byId[it] }
                            val watchedCount = involvedEntries.count { it.isWatched }
                            val totalCount = involvedEntries.size.coerceAtLeast(1)

                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { expandedGuideId = if (isExpanded) null else guide.id }
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(guide.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            Text(guide.eraLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text("$watchedCount/${involvedEntries.size}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.tertiary, fontWeight = FontWeight.Bold)
                                            Icon(if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null)
                                        }
                                    }
                                    LinearProgressIndicator(
                                        progress = { (watchedCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Text(guide.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (isExpanded) {
                                        OutlinedButton(
                                            onClick = {
                                                onBuildCustomWatchlist(
                                                    CustomWatchlistEntity(
                                                        listId = "intercut_${guide.id}_${System.currentTimeMillis()}",
                                                        name = guide.title,
                                                        description = guide.eraLabel,
                                                        tmdbIds = guide.involvedTmdbIds.distinct(),
                                                        createdAtEpochMs = System.currentTimeMillis()
                                                    )
                                                )
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(Icons.Default.PlaylistAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Build Intercut Playlist (${guide.involvedTmdbIds.distinct().size} Blocks)")
                                        }
                                        HorizontalDivider()
                                        guide.steps.forEachIndexed { idx, step ->
                                            val entry = byId[step.tmdbId]
                                            Surface(
                                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable(enabled = entry != null) { entry?.let(onOpenWatchLog) }
                                            ) {
                                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Text(
                                                            text = "${idx + 1}. ${entry?.catalog?.title ?: step.tmdbId}",
                                                            style = MaterialTheme.typography.labelLarge,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (entry?.isWatched == true) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                                        )
                                                        Text(step.timestampCue, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                                                    }
                                                    Text(step.sceneNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        items(MicroChronologyCatalog.SCENE_FLASHBACK_MAP, key = { "flashback_${it.tmdbId}" }) { breakdown ->
                            val isExpanded = expandedFlashbackFilmId == breakdown.tmdbId
                            val hostEntry = byId[breakdown.tmdbId]
                            val hostWatched = hostEntry?.isWatched == true

                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { expandedFlashbackFilmId = if (isExpanded) null else breakdown.tmdbId }
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = (if (hostWatched) "✓ " else "") + breakdown.filmTitle,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = breakdown.primaryYearLabel,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Icon(
                                            imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                            contentDescription = null
                                        )
                                    }
                                    Text(
                                        text = breakdown.overviewNote,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (isExpanded) {
                                        HorizontalDivider()
                                        breakdown.segments.forEach { seg ->
                                            val segUnlocked = !seg.isTwistSpoiler ||
                                                spoilerShieldLevel.shouldRevealTwistOrCameo(hostWatched)
                                            Surface(
                                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable(enabled = hostEntry != null) { hostEntry?.let(onOpenWatchLog) }
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(10.dp),
                                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Text(
                                                            text = "${seg.inUniverseEraOrYear} • ${seg.locationLabel}",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.secondary,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        Text(
                                                            text = seg.timestampRange,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.primary
                                                        )
                                                    }
                                                    Text(
                                                        text = if (segUnlocked) {
                                                            seg.sceneDescription
                                                        } else {
                                                            "Spoiler Shield • Watch ${breakdown.filmTitle} (or switch to Rewatcher Open) to unlock twist scene detail."
                                                        },
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = if (segUnlocked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.tertiary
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

            ArchiveSubView.RELIC_CUSTODY -> {
                val filteredRelics = remember(relicSearchQuery) {
                    val q = relicSearchQuery.trim().lowercase()
                    if (q.isBlank()) {
                        WorldBuildingAndCameoCatalog.RELIC_CUSTODY_TIMELINES
                    } else {
                        WorldBuildingAndCameoCatalog.RELIC_CUSTODY_TIMELINES.filter { relic ->
                            relic.relicName.lowercase().contains(q) ||
                                relic.categoryTag.lowercase().contains(q) ||
                                relic.accentSubtitle.lowercase().contains(q) ||
                                relic.summary.lowercase().contains(q) ||
                                relic.steps.any { it.holderOrGuardian.lowercase().contains(q) }
                        }
                    }
                }

                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        OutlinedTextField(
                            value = relicSearchQuery,
                            onValueChange = { relicSearchQuery = it },
                            placeholder = { Text("Search Infinity Stones, Cap's Shield, Darkhold, Mjolnir, Ten Rings, TemPad...") },
                            singleLine = true,
                            trailingIcon = {
                                if (relicSearchQuery.isNotEmpty()) {
                                    IconButton(onClick = { relicSearchQuery = "" }) {
                                        Icon(Icons.Default.Close, contentDescription = "Clear")
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    items(filteredRelics, key = { it.id }) { relic ->
                        val isExpanded = expandedRelicId == relic.id
                        val involvedEntries = relic.involvedTmdbIds.mapNotNull { byId[it] }
                        val watchedCount = involvedEntries.count { it.isWatched }
                        val totalCount = involvedEntries.size.coerceAtLeast(1)

                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expandedRelicId = if (isExpanded) null else relic.id }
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
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(relic.relicName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(relic.categoryTag, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("$watchedCount/${involvedEntries.size}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.tertiary, fontWeight = FontWeight.Bold)
                                        Icon(if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null)
                                    }
                                }
                                LinearProgressIndicator(
                                    progress = { (watchedCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(relic.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (isExpanded) {
                                    OutlinedButton(
                                        onClick = {
                                            onBuildCustomWatchlist(
                                                CustomWatchlistEntity(
                                                    listId = "relic_${relic.id}_${System.currentTimeMillis()}",
                                                    name = "${relic.relicName} Custody Run",
                                                    description = relic.categoryTag,
                                                    tmdbIds = relic.involvedTmdbIds,
                                                    createdAtEpochMs = System.currentTimeMillis()
                                                )
                                            )
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.PlaylistAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Build Relic Custody Playlist (${relic.involvedTmdbIds.size} Titles)")
                                    }
                                    HorizontalDivider()
                                    relic.steps.forEach { step ->
                                        val stepEntry = byId[step.tmdbId]
                                        val stepWatched = stepEntry?.isWatched == true
                                        val stepUnlocked = !step.isTwistSpoiler ||
                                            spoilerShieldLevel.shouldRevealTwistOrCameo(stepWatched)
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable(enabled = stepEntry != null) { stepEntry?.let(onOpenWatchLog) }
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        text = "${step.stepNumber}. ${step.yearOrEraLabel} (${step.earthId.canonicalName})",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.secondary
                                                    )
                                                    Text(
                                                        text = (if (stepWatched) "✓ " else "") + (stepEntry?.catalog?.title ?: step.tmdbId),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (stepWatched) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                if (stepUnlocked) {
                                                    Text(
                                                        text = "Holder: ${step.holderOrGuardian}",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                    Text(
                                                        text = step.custodyTransitionNote,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                } else {
                                                    Text(
                                                        text = "Spoiler Shield • Watch ${stepEntry?.catalog?.title ?: "chapter"} to reveal custody twist.",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.tertiary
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

            ArchiveSubView.CAMEO_CHECKLIST -> {
                val allCreatorCameos = WorldBuildingAndCameoCatalog.STAN_LEE_AND_CREATOR_CAMEOS
                val spottedTotal = allCreatorCameos.count { it.id in spottedCreatorCameoIds }
                val filteredCreatorCameos = remember(cameoFilterMode, cameoSearchQuery, spottedCreatorCameoIds) {
                    val q = cameoSearchQuery.trim().lowercase()
                    allCreatorCameos.filter { cc ->
                        val matchesMode = when (cameoFilterMode) {
                            "STAN_LEE" -> cc.creatorType == CreatorCameoType.STAN_LEE
                            "COMIC_LEGENDS" -> cc.creatorType == CreatorCameoType.COMIC_LEGEND
                            "UNSPOTTED" -> cc.id !in spottedCreatorCameoIds
                            "VARIANT_RADAR" -> false
                            else -> true
                        }
                        val matchesSearch = q.isBlank() ||
                            cc.creatorName.lowercase().contains(q) ||
                            cc.projectLabel.lowercase().contains(q) ||
                            cc.roleOrQuoteDescription.lowercase().contains(q)
                        matchesMode && matchesSearch
                    }
                }
                val filteredVariantCameos = remember(cameoSearchQuery, byId, spoilerShieldLevel, revealedVariantCameoIds) {
                    val q = cameoSearchQuery.trim().lowercase()
                    WorldBuildingAndCameoCatalog.CAMEO_RADAR.filter { cameo ->
                        val hostEntry = byId[cameo.appearingInTmdbId]
                        val unlocked = spoilerShieldLevel.shouldRevealTwistOrCameo(hostEntry?.isWatched == true) ||
                            cameo.id in revealedVariantCameoIds
                        q.isBlank() ||
                            hostEntry?.catalog?.title?.lowercase()?.contains(q) == true ||
                            cameo.safeTeaserLabel.lowercase().contains(q) ||
                            cameo.originEarthId.canonicalName.lowercase().contains(q) ||
                            (unlocked && (
                                cameo.characterOrVariantName.lowercase().contains(q) ||
                                    cameo.portrayedBy.lowercase().contains(q) ||
                                    cameo.cameoContextNote.lowercase().contains(q)
                                ))
                    }
                }

                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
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
                                        text = "Stan Lee & Creator Cameo Checklist",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "$spottedTotal / ${allCreatorCameos.size} Spotted",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { (spottedTotal.toFloat() / allCreatorCameos.size.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    text = "Check off every Stan 'The Man' Lee cameo (2000–2019), comic-legend appearances (Brubaker, Starlin, Simonson, Claremont, Wein, Liefeld, DeConnick), and cross-Earth variant cameos.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = cameoSearchQuery,
                                onValueChange = { cameoSearchQuery = it },
                                placeholder = { Text("Search Stan Lee, Brubaker, Starlin, movie, quote, or variant cameo...") },
                                singleLine = true,
                                trailingIcon = {
                                    if (cameoSearchQuery.isNotEmpty()) {
                                        IconButton(onClick = { cameoSearchQuery = "" }) {
                                            Icon(Icons.Default.Close, contentDescription = "Clear")
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    "ALL_CREATORS" to "All Creators (${allCreatorCameos.size})",
                                    "STAN_LEE" to "Stan Lee",
                                    "COMIC_LEGENDS" to "Comic Legends",
                                    "UNSPOTTED" to "Unspotted (${allCreatorCameos.size - spottedTotal})",
                                    "VARIANT_RADAR" to "Variant Cameo Radar (${WorldBuildingAndCameoCatalog.CAMEO_RADAR.size})"
                                ).forEach { (key, label) ->
                                    FilterChip(
                                        selected = cameoFilterMode == key,
                                        onClick = { cameoFilterMode = key },
                                        label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                        }
                    }

                    if (cameoFilterMode != "VARIANT_RADAR") {
                        items(filteredCreatorCameos, key = { it.id }) { cc ->
                            val isSpotted = cc.id in spottedCreatorCameoIds
                            val hostEntry = byId[cc.tmdbId]
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable(enabled = hostEntry != null) { hostEntry?.let(onOpenWatchLog) }
                                        ) {
                                            Text(
                                                text = "${cc.creatorName} • ${cc.projectLabel} (${cc.releaseYear})",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "${cc.creatorType.badgeLabel} • Timestamp ${cc.timestampHint}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        FilterChip(
                                            selected = isSpotted,
                                            onClick = { onToggleSpottedCreatorCameo(cc.id) },
                                            leadingIcon = if (isSpotted) {
                                                { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                            } else null,
                                            label = {
                                                Text(
                                                    text = if (isSpotted) "Spotted ✓" else "Spot",
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            }
                                        )
                                    }
                                    Text(
                                        text = cc.roleOrQuoteDescription,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(filteredVariantCameos, key = { it.id }) { cameo ->
                            val hostEntry = byId[cameo.appearingInTmdbId]
                            val priorEntry = cameo.priorAppearanceTmdbId?.let { byId[it] }
                            val unlocked = spoilerShieldLevel.shouldRevealTwistOrCameo(hostEntry?.isWatched == true) ||
                                cameo.id in revealedVariantCameoIds

                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable(enabled = hostEntry != null) { hostEntry?.let(onOpenWatchLog) }
                                        ) {
                                            Text(
                                                text = if (unlocked) {
                                                    "${cameo.characterOrVariantName} (${cameo.portrayedBy})"
                                                } else {
                                                    "Spoiler Shield • ${cameo.safeTeaserLabel}"
                                                },
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (unlocked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.tertiary
                                            )
                                            Text(
                                                text = "In ${hostEntry?.catalog?.title ?: cameo.appearingInTmdbId} (${cameo.timestampHint}) • Origin ${cameo.originEarthId.canonicalName}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        if (!spoilerShieldLevel.shouldRevealTwistOrCameo(hostEntry?.isWatched == true)) {
                                            IconButton(
                                                onClick = {
                                                    revealedVariantCameoIds = if (cameo.id in revealedVariantCameoIds) {
                                                        revealedVariantCameoIds - cameo.id
                                                    } else {
                                                        revealedVariantCameoIds + cameo.id
                                                    }
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = if (unlocked) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                                    contentDescription = "Toggle Variant Cameo Shield",
                                                    tint = MaterialTheme.colorScheme.tertiary
                                                )
                                            }
                                        }
                                    }
                                    if (unlocked) {
                                        Text(
                                            text = cameo.cameoContextNote,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (priorEntry != null) {
                                            AssistChip(
                                                onClick = { onOpenWatchLog(priorEntry) },
                                                label = {
                                                    Text(
                                                        text = (if (priorEntry.isWatched) "✓ Last Seen: " else "→ Last Seen: ") + priorEntry.catalog.title,
                                                        style = MaterialTheme.typography.labelSmall
                                                    )
                                                }
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = "Watch ${hostEntry?.catalog?.title ?: "this title"} (or tap eye icon) to reveal variant identity and crossover lineage.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            ArchiveSubView.WORLD_EASTER_EGGS -> {
                val q = worldSearchQuery.trim().lowercase()
                val filteredThreads = remember(q) {
                    if (q.isBlank()) {
                        WorldBuildingAndCameoCatalog.WORLD_BUILDING_INDEX
                    } else {
                        WorldBuildingAndCameoCatalog.WORLD_BUILDING_INDEX.filter { wb ->
                            wb.organizationOrMotifName.lowercase().contains(q) ||
                                wb.categoryLabel.lowercase().contains(q) ||
                                wb.summary.lowercase().contains(q) ||
                                wb.easterEggHighlights.any { it.lowercase().contains(q) }
                        }
                    }
                }
                val filteredMotifs = remember(q, byId) {
                    if (q.isBlank()) {
                        WorldBuildingAndCameoCatalog.MUSICAL_LEITMOTIFS
                    } else {
                        WorldBuildingAndCameoCatalog.MUSICAL_LEITMOTIFS.filter { motif ->
                            val title = byId[motif.tmdbId]?.catalog?.title.orEmpty().lowercase()
                            title.contains(q) ||
                                motif.composer.lowercase().contains(q) ||
                                motif.primaryMotifTitle.lowercase().contains(q) ||
                                motif.callbackInsight.lowercase().contains(q)
                        }
                    }
                }

                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = !showMusicalLeitmotifsSubTab,
                                    onClick = { showMusicalLeitmotifsSubTab = false },
                                    label = { Text("Mega-Corps & Easter Eggs (${WorldBuildingAndCameoCatalog.WORLD_BUILDING_INDEX.size})", style = MaterialTheme.typography.labelSmall) }
                                )
                                FilterChip(
                                    selected = showMusicalLeitmotifsSubTab,
                                    onClick = { showMusicalLeitmotifsSubTab = true },
                                    label = { Text("Musical Leitmotifs (${WorldBuildingAndCameoCatalog.MUSICAL_LEITMOTIFS.size})", style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                            OutlinedTextField(
                                value = worldSearchQuery,
                                onValueChange = { worldSearchQuery = it },
                                placeholder = {
                                    Text(
                                        if (!showMusicalLeitmotifsSubTab) {
                                            "Search Roxxon, Damage Control, Hammer, Raft, Madripoor, Pym, WHIH..."
                                        } else {
                                            "Search Silvestri, Giacchino, Göransson, Natalie Holt, X-Men '97 theme..."
                                        }
                                    )
                                },
                                singleLine = true,
                                trailingIcon = {
                                    if (worldSearchQuery.isNotEmpty()) {
                                        IconButton(onClick = { worldSearchQuery = "" }) {
                                            Icon(Icons.Default.Close, contentDescription = "Clear")
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    if (!showMusicalLeitmotifsSubTab) {
                        items(filteredThreads, key = { it.id }) { wb ->
                            val isExpanded = expandedWorldThreadId == wb.id || q.isNotBlank()
                            val linkedEntries = wb.appearanceTmdbIds.mapNotNull { byId[it] }
                            val watchedCount = linkedEntries.count { it.isWatched }

                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        expandedWorldThreadId = if (expandedWorldThreadId == wb.id) null else wb.id
                                    }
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
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(wb.organizationOrMotifName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            Text("${wb.categoryLabel} • ${wb.crossStudioSpanLabel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text("$watchedCount/${linkedEntries.size}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.tertiary, fontWeight = FontWeight.Bold)
                                            Icon(if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, contentDescription = null)
                                        }
                                    }
                                    Text(wb.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (isExpanded) {
                                        HorizontalDivider()
                                        wb.easterEggHighlights.forEach { bullet ->
                                            Text(
                                                text = "• $bullet",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            linkedEntries.forEach { entry ->
                                                AssistChip(
                                                    onClick = { onOpenWatchLog(entry) },
                                                    label = {
                                                        Text(
                                                            (if (entry.isWatched) "✓ " else "") + entry.catalog.title,
                                                            style = MaterialTheme.typography.labelSmall
                                                        )
                                                    }
                                                )
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                onBuildCustomWatchlist(
                                                    CustomWatchlistEntity(
                                                        listId = "wb_${wb.id}_${System.currentTimeMillis()}",
                                                        name = "${wb.organizationOrMotifName} Thread",
                                                        description = wb.crossStudioSpanLabel,
                                                        tmdbIds = wb.appearanceTmdbIds,
                                                        createdAtEpochMs = System.currentTimeMillis()
                                                    )
                                                )
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(Icons.Default.PlaylistAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Build Easter-Egg Thread Playlist (${linkedEntries.size} Titles)")
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        items(filteredMotifs, key = { "motif_${it.tmdbId}" }) { motif ->
                            val hostEntry = byId[motif.tmdbId]
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = hostEntry != null) { hostEntry?.let(onOpenWatchLog) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = (if (hostEntry?.isWatched == true) "✓ " else "") + (hostEntry?.catalog?.title ?: motif.tmdbId),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "🎵 ${motif.primaryMotifTitle} • ${motif.composer}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = motif.callbackInsight,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            ArchiveSubView.ACTOR_VARIANTS -> {
                val filteredActors = remember(actorSearchQuery) {
                    val q = actorSearchQuery.trim().lowercase()
                    if (q.isBlank()) {
                        MultiverseCodexCatalog.ACTOR_VARIANT_DIRECTORY
                    } else {
                        MultiverseCodexCatalog.ACTOR_VARIANT_DIRECTORY.filter { actor ->
                            actor.actorName.lowercase().contains(q) ||
                                actor.rolesSummary.lowercase().contains(q) ||
                                actor.crossoverInsight.lowercase().contains(q)
                        }
                    }
                }

                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        OutlinedTextField(
                            value = actorSearchQuery,
                            onValueChange = { actorSearchQuery = it },
                            placeholder = { Text("Search ${MultiverseCodexCatalog.ACTOR_VARIANT_DIRECTORY.size} cross-Earth actors & dual Marvel roles...") },
                            singleLine = true,
                            trailingIcon = {
                                if (actorSearchQuery.isNotEmpty()) {
                                    IconButton(onClick = { actorSearchQuery = "" }) {
                                        Icon(Icons.Default.Close, contentDescription = "Clear")
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    items(filteredActors, key = { it.id }) { actor: ActorVariantEntry ->
                        val featuredEntries = actor.featuredTmdbIds.mapNotNull { byId[it] }
                        val watchedFeatured = featuredEntries.count { it.isWatched }
                        val gateEntry = actor.twistGateTmdbId?.let { byId[it] }
                        val twistShielded = gateEntry != null &&
                            !spoilerShieldLevel.shouldRevealTwistOrCameo(gateEntry.isWatched) &&
                            actor.id !in revealedActorIds

                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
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
                                        text = actor.actorName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "$watchedFeatured/${featuredEntries.size} seen",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.tertiary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (gateEntry != null && !spoilerShieldLevel.shouldRevealTwistOrCameo(gateEntry.isWatched)) {
                                            IconButton(
                                                onClick = {
                                                    revealedActorIds = if (actor.id in revealedActorIds) {
                                                        revealedActorIds - actor.id
                                                    } else {
                                                        revealedActorIds + actor.id
                                                    }
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = if (twistShielded) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                                    contentDescription = "Toggle Cameo Spoiler Shield",
                                                    tint = MaterialTheme.colorScheme.tertiary
                                                )
                                            }
                                        }
                                    }
                                }
                                Text(
                                    text = if (twistShielded) actor.spoilerSafeHook else actor.rolesSummary,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = if (twistShielded) {
                                        "Surprise Multiverse cameo shielded until ${gateEntry?.catalog?.title ?: "crossover"} is watched (tap eye icon to reveal)."
                                    } else {
                                        actor.crossoverInsight
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    featuredEntries.forEach { entry ->
                                        AssistChip(
                                            onClick = { onOpenWatchLog(entry) },
                                            label = {
                                                Text(
                                                    (if (entry.isWatched) "✓ " else "") + entry.catalog.title,
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            }
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        onBuildCustomWatchlist(
                                            CustomWatchlistEntity(
                                                listId = "actor_${actor.id}_${System.currentTimeMillis()}",
                                                name = "${actor.actorName} Multiverse Double-Feature",
                                                description = actor.spoilerSafeHook,
                                                tmdbIds = actor.featuredTmdbIds,
                                                createdAtEpochMs = System.currentTimeMillis()
                                            )
                                        )
                                    },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.PlaylistAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Build Variant Playlist (${featuredEntries.size} Titles)", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }

            ArchiveSubView.CHRONOLOGY_RETCONS -> {
                val targetYr = selectedYearAnchor.roundToInt()
                val bucketStats = remember(activeEntries) {
                    CHRONOLOGY_ERA_BUCKETS.map { bucket ->
                        val items = activeEntries.filter { it.catalog.inUniverseYearStart in bucket.yearRange }
                        Triple(bucket, items.size, items.count { it.isWatched })
                    }
                }
                val nearYearEntries = remember(activeEntries, targetYr, ancientPre1940Mode) {
                    activeEntries
                        .filter {
                            if (ancientPre1940Mode) {
                                it.catalog.inUniverseYearStart < 1940
                            } else {
                                kotlin.math.abs(it.catalog.inUniverseYearStart - targetYr) <= 1
                            }
                        }
                        .sortedBy { it.effectiveChronologicalSortKey }
                }
                val barTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                val barTotalColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.34f)
                val barWatchedColor = MaterialTheme.colorScheme.primary
                val barActiveColor = MaterialTheme.colorScheme.tertiary

                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    // Wave 6 #6: Interactive Century Timeline Year Scrubber + Visual Era Density Histogram
                    item {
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
                                    Text(
                                        text = if (ancientPre1940Mode) {
                                            "Ancient & Pre-WWII Origins (<1940)"
                                        } else {
                                            "Century Scrubber • Year $targetYr ± 1 yr"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${nearYearEntries.count { it.isWatched }}/${nearYearEntries.size} watched",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                // Visual Era Density Bar Chart (tap any column to jump directly to that historical era)
                                val maxBucketTotal = bucketStats.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    bucketStats.forEach { (bucket, totalInEra, watchedInEra) ->
                                        val isSelectedEra = if (ancientPre1940Mode) {
                                            bucket.shortLabel == "<'50"
                                        } else {
                                            targetYr in bucket.yearRange
                                        }
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .weight(1f)
                                                .semantics(mergeDescendants = true) {
                                                    this.contentDescription = "${bucket.shortLabel} era: $watchedInEra of $totalInEra chapters watched"
                                                }
                                                .clickable {
                                                    ancientPre1940Mode = false
                                                    selectedYearAnchor = bucket.anchorYear
                                                }
                                        ) {
                                            Text(
                                                text = totalInEra.toString(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isSelectedEra) barActiveColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontWeight = if (isSelectedEra) FontWeight.Bold else FontWeight.Normal
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(54.dp)
                                            ) {
                                                Canvas(modifier = Modifier.fillMaxSize()) {
                                                    val corner = CornerRadius(8f, 8f)
                                                    drawRoundRect(
                                                        color = barTrackColor,
                                                        size = size,
                                                        cornerRadius = corner
                                                    )
                                                    val totalRatio = (totalInEra.toFloat() / maxBucketTotal.toFloat()).coerceIn(0.08f, 1f)
                                                    val totalH = size.height * totalRatio
                                                    drawRoundRect(
                                                        color = if (isSelectedEra) barActiveColor.copy(alpha = 0.42f) else barTotalColor,
                                                        topLeft = Offset(0f, size.height - totalH),
                                                        size = Size(size.width, totalH),
                                                        cornerRadius = corner
                                                    )
                                                    if (watchedInEra > 0 && totalInEra > 0) {
                                                        val watchedH = totalH * (watchedInEra.toFloat() / totalInEra.toFloat()).coerceIn(0f, 1f)
                                                        drawRoundRect(
                                                            color = if (isSelectedEra) barActiveColor else barWatchedColor,
                                                            topLeft = Offset(0f, size.height - watchedH),
                                                            size = Size(size.width, watchedH),
                                                            cornerRadius = corner
                                                        )
                                                    }
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(3.dp))
                                            Text(
                                                text = bucket.shortLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                maxLines = 1,
                                                color = if (isSelectedEra) barActiveColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontWeight = if (isSelectedEra) FontWeight.Bold else FontWeight.Normal
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterChip(
                                        selected = ancientPre1940Mode,
                                        onClick = { ancientPre1940Mode = !ancientPre1940Mode },
                                        label = { Text("<1940 Origins", style = MaterialTheme.typography.labelSmall) }
                                    )
                                    Slider(
                                        value = selectedYearAnchor,
                                        onValueChange = {
                                            ancientPre1940Mode = false
                                            selectedYearAnchor = it
                                        },
                                        valueRange = 1942f..2029f,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                HorizontalDivider()

                                if (nearYearEntries.isEmpty()) {
                                    Text(
                                        text = "No catalog blocks set in Year $targetYr ± 1. Slide or tap an era column above.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    nearYearEntries.take(10).forEach { e ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { onOpenWatchLog(e) }
                                                .padding(vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "[${e.catalog.inUniverseYearStart}] ${e.catalog.title}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(
                                                    text = "${e.catalog.earthId.canonicalName} • ${e.catalog.productionStudio}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = e.catalog.earthId.badgeColor()
                                                )
                                            }
                                            IconButton(
                                                onClick = { onToggleWatched(e.catalog.tmdbId, !e.isWatched) },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (e.isWatched) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                                    contentDescription = "Toggle Watched",
                                                    tint = if (e.isWatched) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                    if (nearYearEntries.size > 10) {
                                        Text(
                                            text = "+ ${nearYearEntries.size - 10} more blocks in this window",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Wave 6 #7: 12 Curated TVA Timeline Discrepancy & Retcon Field Notes
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "TVA Continuity & Retcon Dossiers (${MultiverseCodexCatalog.TIMELINE_DISCREPANCY_NOTES.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Tap any dossier to inspect official chronology resolutions and jump to linked projects.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    items(MultiverseCodexCatalog.TIMELINE_DISCREPANCY_NOTES, key = { it.id }) { note ->
                        val isExpanded = expandedRetconId == note.id
                        val relatedEntries = note.relatedTmdbIds.mapNotNull { byId[it] }

                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    expandedRetconId = if (isExpanded) null else note.id
                                }
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(note.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(note.eraTag, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                                    }
                                    Icon(
                                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = null
                                    )
                                }
                                if (isExpanded) {
                                    HorizontalDivider()
                                    Text(
                                        text = "Continuity Puzzle: ${note.puzzleSummary}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "Official Resolution: ${note.officialResolution}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (relatedEntries.isNotEmpty()) {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            relatedEntries.forEach { entry ->
                                                AssistChip(
                                                    onClick = { onOpenWatchLog(entry) },
                                                    label = {
                                                        Text(
                                                            (if (entry.isWatched) "✓ " else "") + entry.catalog.title,
                                                            style = MaterialTheme.typography.labelSmall
                                                        )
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
    }
}

@Composable
fun ThematicTracksSection(
    activeEntries: List<TimelineEntryRelation>,
    customWatchlists: List<CustomWatchlistEntity>,
    onOpenWatchLog: (TimelineEntryRelation) -> Unit,
    onToggleWatched: (String, Boolean) -> Unit,
    onSaveCustomWatchlist: (CustomWatchlistEntity) -> Unit,
    onDeleteCustomWatchlist: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val byId = remember(activeEntries) { activeEntries.associateBy { it.catalog.tmdbId } }
    var expandedTrackId by rememberSaveable { mutableStateOf<String?>("track_road_to_doomsday") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showImportCodeDialog by remember { mutableStateOf(false) }
    var importCodeInput by remember { mutableStateOf("") }
    var importCodeError by remember { mutableStateOf<String?>(null) }
    var activeQrShareWatchlist by remember { mutableStateOf<CustomWatchlistEntity?>(null) }
    var qrCopiedNotice by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Marathon Tracks & Lists",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { showImportCodeDialog = true }) {
                        Text("Import Code")
                    }
                    Button(onClick = { showCreateDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("New")
                    }
                }
            }
        }

        if (customWatchlists.isNotEmpty()) {
            items(
                items = customWatchlists,
                key = { "custom_${it.listId}" }
            ) { custom ->
                val resolved = custom.tmdbIds.mapNotNull { byId[it] }
                TrackChecklistCard(
                    title = custom.name,
                    subtitle = custom.description.ifBlank { "Custom Watchlist (${resolved.size} titles)" },
                    entries = resolved,
                    isExpanded = expandedTrackId == custom.listId,
                    onToggleExpand = {
                        expandedTrackId = if (expandedTrackId == custom.listId) null else custom.listId
                    },
                    onShareCode = {
                        qrCopiedNotice = false
                        activeQrShareWatchlist = custom
                    },
                    onDelete = { onDeleteCustomWatchlist(custom.listId) },
                    onOpenWatchLog = onOpenWatchLog,
                    onToggleWatched = onToggleWatched
                )
            }
        }

        items(
            items = MultiverseCodexCatalog.CURATED_THEMATIC_TRACKS,
            key = { it.id }
        ) { track ->
            val resolved = track.tmdbIds.mapNotNull { byId[it] }
            TrackChecklistCard(
                title = track.title,
                subtitle = track.subtitle,
                entries = resolved,
                isExpanded = expandedTrackId == track.id,
                onToggleExpand = {
                    expandedTrackId = if (expandedTrackId == track.id) null else track.id
                },
                onShareCode = {
                    qrCopiedNotice = false
                    activeQrShareWatchlist = CustomWatchlistEntity(
                        listId = track.id,
                        name = track.title,
                        description = track.subtitle,
                        tmdbIds = track.tmdbIds,
                        createdAtEpochMs = System.currentTimeMillis()
                    )
                },
                onDelete = null,
                onOpenWatchLog = onOpenWatchLog,
                onToggleWatched = onToggleWatched
            )
        }
    }

    activeQrShareWatchlist?.let { shareList ->
        val shareCode = remember(shareList) {
            WatchStateBackupManager.encodeCustomWatchlistShareCode(shareList)
        }
        val deepLinkUrl = remember(shareCode) {
            WatchStateBackupManager.buildWatchlistDeepLink(shareCode)
        }
        AlertDialog(
            onDismissRequest = { activeQrShareWatchlist = null },
            title = {
                Text(
                    text = "Share Watchlist QR • ${shareList.name}",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ScannableQrCodeCanvas(
                        payload = deepLinkUrl,
                        modifier = Modifier.size(216.dp)
                    )
                    Text(
                        text = "${shareList.tmdbIds.size} ordered blocks • Point a friend's Camera or Google Lens to auto-import into Plan → Playlists.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (qrCopiedNotice) {
                        Text(
                            text = "✓ Copied Watchlist Share Code to clipboard!",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Multiverse Watchlist Code", shareCode))
                                qrCopiedNotice = true
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Copy Code", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            onClick = {
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "${shareList.name} (${shareList.tmdbIds.size} blocks)\nScan or paste in Multiverse Continuity Tracker:\n$shareCode"
                                    )
                                }
                                context.startActivity(Intent.createChooser(send, "Share Watchlist Code"))
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Send Text", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            QrCodeMatrixEncoder.shareQrCardPng(
                                context = context,
                                payload = deepLinkUrl,
                                title = shareList.name,
                                subtitle = "${shareList.tmdbIds.size} Marvel Blocks • ${shareList.description.ifBlank { "Custom Continuity Track" }}",
                                badgeText = "MULTIVERSE WATCHLIST QR",
                                fileNamePrefix = "watchlist_qr"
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
                TextButton(onClick = { activeQrShareWatchlist = null }) {
                    Text("Done")
                }
            }
        )
    }

    if (showCreateDialog) {
        CreateCustomWatchlistDialog(
            activeEntries = activeEntries,
            onDismiss = { showCreateDialog = false },
            onSave = { entity ->
                onSaveCustomWatchlist(entity)
                expandedTrackId = entity.listId
                showCreateDialog = false
            }
        )
    }

    if (showImportCodeDialog) {
        AlertDialog(
            onDismissRequest = { showImportCodeDialog = false },
            title = { Text("Import Watchlist Share Code", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = importCodeInput,
                        onValueChange = {
                            importCodeInput = it
                            importCodeError = null
                        },
                        label = { Text("Paste MWL2:... / MWL1:... or multiverse:// link") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    importCodeError?.let { err ->
                        Text(err, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        runCatching {
                            WatchStateBackupManager.decodeCustomWatchlistShareCode(importCodeInput)
                        }.fold(
                            onSuccess = { imported ->
                                onSaveCustomWatchlist(imported)
                                expandedTrackId = imported.listId
                                importCodeInput = ""
                                showImportCodeDialog = false
                            },
                            onFailure = { err ->
                                importCodeError = err.localizedMessage ?: "Invalid Watchlist share code"
                            }
                        )
                    },
                    enabled = importCodeInput.isNotBlank()
                ) {
                    Text("Import")
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportCodeDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun TrackChecklistCard(
    title: String,
    subtitle: String,
    entries: List<TimelineEntryRelation>,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onShareCode: (() -> Unit)?,
    onDelete: (() -> Unit)?,
    onOpenWatchLog: (TimelineEntryRelation) -> Unit,
    onToggleWatched: (String, Boolean) -> Unit
) {
    val watched = entries.count { it.isWatched }
    val remMins = entries.sumOf { it.remainingRuntimeMinutes }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggleExpand)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (onShareCode != null) {
                    IconButton(onClick = onShareCode) {
                        Icon(
                            Icons.Default.QrCode2,
                            contentDescription = "Share Watchlist QR & Code",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Delete Custom Watchlist",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "$watched / ${entries.size} Watched",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = if (remMins == 0) "Completed!" else "${remMins / 60}h ${remMins % 60}m left",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }

            LinearProgressIndicator(
                progress = {
                    if (entries.isEmpty()) 0f
                    else (watched.toFloat() / entries.size.toFloat()).coerceIn(0f, 1f)
                },
                modifier = Modifier.fillMaxWidth()
            )

            if (isExpanded) {
                HorizontalDivider()
                entries.forEachIndexed { idx, entry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenWatchLog(entry) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${idx + 1}. ${entry.catalog.title}",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { onToggleWatched(entry.catalog.tmdbId, !entry.isWatched) }
                        ) {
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
        }
    }
}

@Composable
private fun CreateCustomWatchlistDialog(
    activeEntries: List<TimelineEntryRelation>,
    onDismiss: () -> Unit,
    onSave: (CustomWatchlistEntity) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var filterQuery by remember { mutableStateOf("") }
    var selectedIds by remember { mutableStateOf(linkedSetOf<String>()) }

    val matching = remember(activeEntries, filterQuery) {
        activeEntries.sortedBy { it.effectiveNarrativeSortKey }.filter {
            filterQuery.isBlank() || it.catalog.title.contains(filterQuery.trim(), ignoreCase = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Custom Watchlist") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Watchlist Name") },
                    placeholder = { Text("Holiday Multiverse Rewatch") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = filterQuery,
                    onValueChange = { filterQuery = it },
                    label = { Text("Search Titles (${selectedIds.size} selected)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                ) {
                    items(
                        items = matching,
                        key = { it.catalog.tmdbId }
                    ) { entry ->
                        val checked = entry.catalog.tmdbId in selectedIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val copy = LinkedHashSet(selectedIds)
                                    if (checked) copy.remove(entry.catalog.tmdbId)
                                    else copy.add(entry.catalog.tmdbId)
                                    selectedIds = copy
                                }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    val copy = LinkedHashSet(selectedIds)
                                    if (isChecked) copy.add(entry.catalog.tmdbId)
                                    else copy.remove(entry.catalog.tmdbId)
                                    selectedIds = copy
                                }
                            )
                            Text(
                                text = entry.catalog.title,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        CustomWatchlistEntity(
                            listId = UUID.randomUUID().toString(),
                            name = name.trim(),
                            description = description.trim(),
                            tmdbIds = selectedIds.toList(),
                            createdAtEpochMs = System.currentTimeMillis()
                        )
                    )
                },
                enabled = name.isNotBlank() && selectedIds.isNotEmpty()
            ) {
                Text("Create (${selectedIds.size})")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun PremieresCountdownSection(
    activeEntries: List<TimelineEntryRelation>,
    ticketStubs: List<com.multiverse.continuity.domain.continuity.TicketStubMemory> = emptyList(),
    onDeleteTicketStub: (String) -> Unit = {},
    onOpenWatchLog: (TimelineEntryRelation) -> Unit,
    onJumpToPrepPlanner: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val today = remember { LocalDate.now() }
    val byId = remember(activeEntries) { activeEntries.associateBy { it.catalog.tmdbId } }

    var showTicketStubVault by rememberSaveable { mutableStateOf(false) }
    var radarFilter by rememberSaveable { mutableStateOf("ALL") }
    var expandedWeeklyDropIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    val allRadarItems = remember(activeEntries, today) {
        com.multiverse.continuity.domain.continuity.ReleaseRadarAndStubEngine.buildReleaseRadar(
            activeEntries = activeEntries,
            recentWindowDays = 90L,
            today = today
        )
    }

    val filteredRadarItems = remember(allRadarItems, radarFilter) {
        allRadarItems.filter { item ->
            when (radarFilter) {
                "MOVIES" -> item.entry.catalog.mediaType == com.multiverse.continuity.core.model.MediaType.MOVIE
                "SERIES" -> item.entry.catalog.mediaType == com.multiverse.continuity.core.model.MediaType.TV
                "NEEDS_PREP" -> item.readinessPercent < 100
                "AIRING_WEEKLY" -> item.weeklyDropSchedule?.isCurrentlyAiringWindow == true ||
                    (item.weeklyDropSchedule != null && (item.daysUntilRelease ?: 999L) <= 45L)
                else -> true
            }
        }
    }

    val shortDateFmt = remember { java.time.format.DateTimeFormatter.ofPattern("EEE MMM d") }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !showTicketStubVault,
                    onClick = { showTicketStubVault = false },
                    label = { Text("Release Radar (${allRadarItems.size})", style = MaterialTheme.typography.labelSmall) }
                )
                FilterChip(
                    selected = showTicketStubVault,
                    onClick = { showTicketStubVault = true },
                    label = { Text("🎟 Ticket Stub Vault (${ticketStubs.size})", style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        if (!showTicketStubVault) {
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
                        Text(
                            text = "Release Radar & Phase 6 Premiere Hub",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Live production-stage badges, full prerequisite chain readiness %, weekly Disney+ episode drop cadences, and Start Today Pace trackers.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                "ALL" to "All Radar",
                                "MOVIES" to "Movies",
                                "SERIES" to "Disney+ Series",
                                "NEEDS_PREP" to "Needs Prep",
                                "AIRING_WEEKLY" to "Weekly Drops"
                            ).forEach { (key, label) ->
                                FilterChip(
                                    selected = radarFilter == key,
                                    onClick = { radarFilter = key },
                                    label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                shareUpcomingPremieresIcs(
                                    context = context,
                                    premieres = filteredRadarItems.map { it.entry to it.releaseDate }
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.IosShare, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Export Release Radar Premieres (.ics)")
                        }
                    }
                }
            }

            items(
                items = filteredRadarItems,
                key = { "premiere_${it.entry.catalog.tmdbId}" }
            ) { radarItem ->
                val entry = radarItem.entry
                val releaseDate = radarItem.releaseDate
                val daysDelta = radarItem.daysUntilRelease
                val stage = radarItem.productionStage
                val dropSchedule = radarItem.weeklyDropSchedule
                val dropsExpanded = entry.catalog.tmdbId in expandedWeeklyDropIds

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenWatchLog(entry) }
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = (if (entry.isWatched) "✓ " else "") + entry.catalog.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${entry.catalog.earthId.canonicalName} • ${entry.catalog.releaseDate ?: "TBA"} • ${stage.badgeLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = entry.catalog.earthId.badgeColor(),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                val badgeText = when {
                                    daysDelta == null -> "TBA"
                                    daysDelta == 0L -> "TODAY!"
                                    daysDelta > 0L -> "In $daysDelta d"
                                    else -> "Out (${-daysDelta}d)"
                                }
                                Text(
                                    text = badgeText,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        // Full Prerequisite Readiness % Bar
                        if (radarItem.totalPrereqCount > 0) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Chain Readiness: ${radarItem.completedPrereqCount}/${radarItem.totalPrereqCount} Prereqs",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${radarItem.readinessPercent}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            LinearProgressIndicator(
                                progress = { (radarItem.readinessPercent / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // Live "Start Today Pace" Commitment Badge (Wave 3 #5)
                        if (!entry.isWatched) {
                            Surface(
                                color = if (radarItem.startTodayPace.isPremiereReady) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainer
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = radarItem.startTodayPace.badgeHeadline,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (radarItem.startTodayPace.isPremiereReady) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.tertiary
                                    },
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        // Weekly Episode Drop Tracker for Disney+ / TV Series (Wave 3 #3)
                        if (dropSchedule != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        expandedWeeklyDropIds = if (dropsExpanded) {
                                            expandedWeeklyDropIds - entry.catalog.tmdbId
                                        } else {
                                            expandedWeeklyDropIds + entry.catalog.tmdbId
                                        }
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
                                        Text(
                                            text = "📺 ${dropSchedule.statusBadgeLabel}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(
                                            imageVector = if (dropsExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                            contentDescription = "Expand Episode Drop Dates",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    if (dropsExpanded) {
                                        HorizontalDivider()
                                        dropSchedule.slots.forEach { slot ->
                                            val slotStatus = when {
                                                slot.isWatched -> "✓ Watched"
                                                slot.isAired -> "Aired & Ready"
                                                else -> "Airs ${slot.airDate.format(shortDateFmt)}"
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = "Episode ${slot.episodeNumber} • ${slot.airDate.format(shortDateFmt)}",
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                                Text(
                                                    text = slotStatus,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = when {
                                                        slot.isWatched -> MaterialTheme.colorScheme.primary
                                                        slot.isAired -> MaterialTheme.colorScheme.tertiary
                                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                    }
                                                )
                                            }
                                        }
                                        TextButton(
                                            onClick = { shareSeriesEpisodeDropsIcs(context, dropSchedule) },
                                            contentPadding = PaddingValues(0.dp)
                                        ) {
                                            Icon(Icons.Default.IosShare, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Export Episode Drops (.ics)", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (releaseDate != null) {
                                OutlinedButton(
                                    onClick = { launchGoogleCalendarEvent(context, entry, releaseDate) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.CalendarMonth, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Add Calendar")
                                }
                            }
                            if (entry.catalog.prerequisiteTmdbIds.isNotEmpty()) {
                                Button(
                                    onClick = { onJumpToPrepPlanner(entry.catalog.tmdbId) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.PlaylistAddCheck, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Prep Plan")
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Collectible Theatrical Ticket Stub & Venue Memory Vault (Wave 3 #4)
            if (ticketStubs.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "🎟 Your Theatrical Ticket Stub Vault is Empty",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Open any movie or event in your Timeline and tap 'Collectible Ticket Stub & Venue Memory' to stamp your IMAX 70mm, Dolby Cinema, Opening Night, or Home 4K OLED ticket stub and share it as a 1080p card!",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(
                    items = ticketStubs,
                    key = { "stub_${it.profileId}_${it.tmdbId}" }
                ) { stub ->
                    val linkedEntry = byId[stub.tmdbId]
                    val accentColor = Color(stub.resolvedTheme.accentHex)
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = Color(stub.resolvedTheme.bgStartHex)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = linkedEntry != null) { linkedEntry?.let(onOpenWatchLog) }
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
                                    text = "🎟 ADMIT ONE • ${stub.resolvedFormat.shortStamp} • ${stub.stubSerialCode}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accentColor,
                                    fontWeight = FontWeight.Bold
                                )
                                stub.starRatingSnapshot?.let { stars ->
                                    Text(
                                        text = "★ ${"%.1f".format(stars)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = accentColor,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Text(
                                text = stub.titleSnapshot,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = buildString {
                                    append(stub.screeningDateIso.ifBlank { "Screening Logged" })
                                    if (stub.venueOrTheater.isNotBlank()) append(" • ${stub.venueOrTheater}")
                                    if (stub.auditoriumOrSeat.isNotBlank()) append(" • ${stub.auditoriumOrSeat}")
                                    if (stub.companionsLabel.isNotBlank()) append(" • w/ ${stub.companionsLabel}")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFE2E8F0)
                            )
                            if (stub.memoryQuoteOrNote.isNotBlank()) {
                                Text(
                                    text = "“${stub.memoryQuoteOrNote}”",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = accentColor
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        scope.launch {
                                            com.multiverse.continuity.domain.continuity.ReleaseRadarAndStubEngine
                                                .renderAndShareTicketStubPng(context, stub)
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.IosShare, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Share 1080p Stub")
                                }
                                IconButton(onClick = { onDeleteTicketStub(stub.tmdbId) }) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Delete Ticket Stub",
                                        tint = MaterialTheme.colorScheme.error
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

private fun shareSeriesEpisodeDropsIcs(
    context: Context,
    schedule: com.multiverse.continuity.domain.continuity.WeeklySeriesDropSchedule
) {
    runCatching {
        val icsContent = com.multiverse.continuity.domain.continuity.ReleaseRadarAndStubEngine
            .buildSeriesEpisodeDropsIcs(schedule)
        val cacheDir = File(context.cacheDir, "updates").apply { mkdirs() }
        val icsFile = File(cacheDir, "marvel_drops_${schedule.tmdbId.replace(":", "_")}.ics")
        icsFile.writeText(icsContent, Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            icsFile
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/calendar"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "${schedule.seriesTitle} — Weekly Episode Drop Schedule (.ics)")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(shareIntent, "Export Weekly Episode Drops (.ics)")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

private fun launchGoogleCalendarEvent(
    context: Context,
    entry: TimelineEntryRelation,
    date: LocalDate
) {
    val startEpochMs = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    val intent = Intent(Intent.ACTION_INSERT).apply {
        data = CalendarContract.Events.CONTENT_URI
        putExtra(CalendarContract.Events.TITLE, "Marvel Premiere: ${entry.catalog.title}")
        putExtra(
            CalendarContract.Events.DESCRIPTION,
            "${entry.catalog.earthId.canonicalName} • ${entry.catalog.placementReasoning}"
        )
        putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startEpochMs)
        putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, true)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}

private fun shareUpcomingPremieresIcs(
    context: Context,
    premieres: List<Pair<TimelineEntryRelation, LocalDate?>>
) {
    val dated = premieres.filter { it.second != null }
    if (dated.isEmpty()) return

    val icsContent = buildString {
        appendLine("BEGIN:VCALENDAR")
        appendLine("VERSION:2.0")
        appendLine("PRODID:-//Multiverse Continuity Tracker//EN")
        appendLine("CALSCALE:GREGORIAN")
        for ((entry, date) in dated) {
            val d = date ?: continue
            val startStr = "%04d%02d%02d".format(d.year, d.monthValue, d.dayOfMonth)
            val nextD = d.plusDays(1)
            val endStr = "%04d%02d%02d".format(nextD.year, nextD.monthValue, nextD.dayOfMonth)
            appendLine("BEGIN:VEVENT")
            appendLine("UID:${entry.catalog.tmdbId}@multiverse.continuity")
            appendLine("DTSTART;VALUE=DATE:$startStr")
            appendLine("DTEND;VALUE=DATE:$endStr")
            appendLine("SUMMARY:Marvel Premiere: ${entry.catalog.title}")
            appendLine("DESCRIPTION:${entry.catalog.earthId.canonicalName} - ${entry.catalog.placementReasoning.replace("\n", " ")}")
            appendLine("END:VEVENT")
        }
        appendLine("END:VCALENDAR")
    }

    val cacheDir = File(context.cacheDir, "updates").apply { mkdirs() }
    val icsFile = File(cacheDir, "marvel_multiverse_premieres.ics")
    icsFile.writeText(icsContent, Charsets.UTF_8)

    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        icsFile
    )
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/calendar"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "Marvel Multiverse Upcoming Premieres (.ics)")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(
        Intent.createChooser(shareIntent, "Export Marvel Premieres (.ics)")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    )
}
