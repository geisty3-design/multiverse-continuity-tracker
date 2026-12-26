package com.multiverse.continuity.ui.lore

import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.PlaylistAddCheck
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Shield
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.multiverse.continuity.data.local.entity.CustomWatchlistEntity
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import com.multiverse.continuity.domain.lore.CodexCategory
import com.multiverse.continuity.domain.lore.CodexEntry
import com.multiverse.continuity.domain.lore.MultiverseCodexCatalog
import com.multiverse.continuity.domain.lore.TrialOfTheWatcherCatalog
import com.multiverse.continuity.domain.lore.WatcherContinuityEngine
import com.multiverse.continuity.domain.lore.WatcherQuizQuestion
import com.multiverse.continuity.domain.lore.WatcherReply
import com.multiverse.continuity.ui.theme.badgeColor
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.UUID

enum class LoreSectionTab(val label: String) {
    WATCHER_AI("Watcher"),
    CODEX("Codex"),
    INTERCUTS("Intercuts"),
    TRACKS("Tracks"),
    PREMIERES("Premieres")
}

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
    initialSubTab: LoreSectionTab = LoreSectionTab.WATCHER_AI,
    onOpenWatchLog: (TimelineEntryRelation) -> Unit,
    onToggleWatched: (String, Boolean) -> Unit,
    onSaveCustomWatchlist: (CustomWatchlistEntity) -> Unit,
    onDeleteCustomWatchlist: (String) -> Unit,
    onJumpToPrepPlanner: (String) -> Unit
) {
    var selectedTab by rememberSaveable(initialSubTab) { mutableStateOf(initialSubTab) }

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
                            style = MaterialTheme.typography.labelSmall,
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
                watcherEngine = watcherEngine
            )

            LoreSectionTab.CODEX -> CodexSection(
                activeEntries = activeEntries,
                onOpenWatchLog = onOpenWatchLog,
                onToggleWatched = onToggleWatched
            )

            LoreSectionTab.INTERCUTS -> MicroChronologyIntercutsSection(
                activeEntries = activeEntries,
                onOpenWatchLog = onOpenWatchLog
            )

            LoreSectionTab.TRACKS -> ThematicTracksSection(
                activeEntries = activeEntries,
                customWatchlists = customWatchlists,
                onOpenWatchLog = onOpenWatchLog,
                onToggleWatched = onToggleWatched,
                onSaveCustomWatchlist = onSaveCustomWatchlist,
                onDeleteCustomWatchlist = onDeleteCustomWatchlist
            )

            LoreSectionTab.PREMIERES -> PremieresCountdownSection(
                activeEntries = activeEntries,
                onOpenWatchLog = onOpenWatchLog,
                onJumpToPrepPlanner = onJumpToPrepPlanner
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WatcherAiSection(
    activeEntries: List<TimelineEntryRelation>,
    watcherEngine: WatcherContinuityEngine
) {
    val scope = rememberCoroutineScope()
    var showQuizMode by rememberSaveable { mutableStateOf(false) }
    var questionDraft by rememberSaveable { mutableStateOf("") }
    var enforceSpoilerShield by rememberSaveable { mutableStateOf(true) }
    var isAsking by remember { mutableStateOf(false) }
    var history by remember { mutableStateOf<List<Pair<String, WatcherReply>>>(emptyList()) }

    fun submitPrompt(promptText: String) {
        val clean = promptText.trim()
        if (clean.isEmpty() || isAsking) return
        isAsking = true
        scope.launch {
            val reply = watcherEngine.askTheWatcher(
                userQuestion = clean,
                activeEntries = activeEntries,
                enforceSpoilerShield = enforceSpoilerShield
            )
            history = listOf(clean to reply) + history
            questionDraft = ""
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
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = !showQuizMode,
                    onClick = { showQuizMode = false },
                    label = { Text("Ask The Watcher (Q&A)") },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = showQuizMode,
                    onClick = { showQuizMode = true },
                    label = { Text("Trial of The Watcher (Quiz)") },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (showQuizMode) {
            item {
                TrialOfTheWatcherQuizCard(
                    activeEntries = activeEntries,
                    watcherEngine = watcherEngine
                )
            }
        } else {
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
                                    text = "Ask The Watcher (Continuity Q&A)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Grounded in your ${activeEntries.count { it.isWatched }} watched Room entries (works with Gemini or offline archive)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = questionDraft,
                                onValueChange = { questionDraft = it },
                                placeholder = { Text("Ask about any character, artifact, or nexus event...") },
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

                        Text(
                            text = "One-Tap Continuity Prompts:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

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

            items(
                items = history,
                key = { (q, r) -> "${q}_${r.title}_${history.indexOf(q to r)}" }
            ) { (question, reply) ->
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
                        Text(
                            text = "You asked: \"$question\"",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = reply.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = if (reply.isPoweredByGemini) "Gemini AI" else "Offline Archive",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = reply.answerMarkdown,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrialOfTheWatcherQuizCard(
    activeEntries: List<TimelineEntryRelation>,
    watcherEngine: WatcherContinuityEngine
) {
    val scope = rememberCoroutineScope()
    val watchedIds = remember(activeEntries) {
        activeEntries.filter { it.isWatched }.map { it.catalog.tmdbId }.toSet()
    }
    val eligiblePool = remember(watchedIds) {
        TrialOfTheWatcherCatalog.eligibleQuestions(watchedIds)
    }

    var questionCursor by rememberSaveable { mutableIntStateOf(0) }
    var selectedOptionIdx by rememberSaveable { mutableIntStateOf(-1) }
    var correctTotal by rememberSaveable { mutableIntStateOf(0) }
    var answeredTotal by rememberSaveable { mutableIntStateOf(0) }
    var currentStreak by rememberSaveable { mutableIntStateOf(0) }
    var bestStreak by rememberSaveable { mutableIntStateOf(0) }
    var customAiQuestion by remember { mutableStateOf<WatcherQuizQuestion?>(null) }
    var isSummoningAi by remember { mutableStateOf(false) }
    var aiStatusNote by remember { mutableStateOf<String?>(null) }

    val activeQuestion = customAiQuestion
        ?: eligiblePool.getOrElse(questionCursor % eligiblePool.size.coerceAtLeast(1)) {
            TrialOfTheWatcherCatalog.QUESTIONS.first()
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Trial of The Watcher",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "100% Spoiler-Safe • ${eligiblePool.size} unlocked from ${watchedIds.size} watched blocks",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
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
                        Text("Score", style = MaterialTheme.typography.labelSmall)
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
                            text = "$bestStreak",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                        Text("Best Streak", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            HorizontalDivider()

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
                                if (currentStreak > bestStreak) bestStreak = currentStreak
                            } else {
                                currentStreak = 0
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
                        verticalArrangement = Arrangement.spacedBy(4.dp)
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
                                    "Offline Archive Question served (add a Gemini API key in Settings for infinite AI questions)."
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
    onOpenWatchLog: (TimelineEntryRelation) -> Unit,
    onToggleWatched: (String, Boolean) -> Unit
) {
    var categoryFilter by rememberSaveable { mutableStateOf<CodexCategory?>(null) }
    var expandedCodexId by rememberSaveable { mutableStateOf<String?>("tva_organization") }
    var expandOrgsCategory by rememberSaveable { mutableStateOf(true) }
    var expandCharsCategory by rememberSaveable { mutableStateOf(false) }
    var expandArtifactsCategory by rememberSaveable { mutableStateOf(false) }
    val byId = remember(activeEntries) { activeEntries.associateBy { it.catalog.tmdbId } }

    val groupedCodex = remember(categoryFilter) {
        CodexCategory.entries
            .filter { categoryFilter == null || it == categoryFilter }
            .associateWith { cat ->
                MultiverseCodexCatalog.CODEX_ENTRIES.filter { it.category == cat }
            }
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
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
                FilterChip(
                    selected = categoryFilter == null,
                    onClick = { categoryFilter = null },
                    label = { Text("All Sections (${MultiverseCodexCatalog.CODEX_ENTRIES.size})") }
                )
                CodexCategory.entries.forEach { cat ->
                    val count = MultiverseCodexCatalog.CODEX_ENTRIES.count { it.category == cat }
                    FilterChip(
                        selected = categoryFilter == cat,
                        onClick = { categoryFilter = cat },
                        label = { Text("${cat.label} ($count)") }
                    )
                }
            }
        }

        groupedCodex.forEach { (cat, entries) ->
            val sectionExpanded = if (categoryFilter != null) {
                true
            } else {
                when (cat) {
                    CodexCategory.ORGANIZATION_TEAM -> expandOrgsCategory
                    CodexCategory.CHARACTER_VARIANT -> expandCharsCategory
                    CodexCategory.COSMIC_ARTIFACT -> expandArtifactsCategory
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
                        if (categoryFilter == null) {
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
                        isExpanded = expandedCodexId == codex.id,
                        onToggleExpand = {
                            expandedCodexId = if (expandedCodexId == codex.id) null else codex.id
                        },
                        onOpenWatchLog = onOpenWatchLog,
                        onToggleWatched = onToggleWatched
                    )
                }
            }
        }
    }
}

@Composable
private fun CodexEntryCard(
    codex: CodexEntry,
    appearances: List<TimelineEntryRelation>,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onOpenWatchLog: (TimelineEntryRelation) -> Unit,
    onToggleWatched: (String, Boolean) -> Unit
) {
    val watchedCount = appearances.count { it.isWatched }
    val totalCount = appearances.size.coerceAtLeast(1)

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

            Text(
                text = codex.loreSummary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (isExpanded && appearances.isNotEmpty()) {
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

@Composable
private fun ThematicTracksSection(
    activeEntries: List<TimelineEntryRelation>,
    customWatchlists: List<CustomWatchlistEntity>,
    onOpenWatchLog: (TimelineEntryRelation) -> Unit,
    onToggleWatched: (String, Boolean) -> Unit,
    onSaveCustomWatchlist: (CustomWatchlistEntity) -> Unit,
    onDeleteCustomWatchlist: (String) -> Unit
) {
    val byId = remember(activeEntries) { activeEntries.associateBy { it.catalog.tmdbId } }
    var expandedTrackId by rememberSaveable { mutableStateOf<String?>("track_road_to_doomsday") }
    var showCreateDialog by remember { mutableStateOf(false) }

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
                    text = "Custom & Thematic Marathon Tracks",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Button(onClick = { showCreateDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New List")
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
                onDelete = null,
                onOpenWatchLog = onOpenWatchLog,
                onToggleWatched = onToggleWatched
            )
        }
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
}

@Composable
private fun TrackChecklistCard(
    title: String,
    subtitle: String,
    entries: List<TimelineEntryRelation>,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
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
private fun PremieresCountdownSection(
    activeEntries: List<TimelineEntryRelation>,
    onOpenWatchLog: (TimelineEntryRelation) -> Unit,
    onJumpToPrepPlanner: (String) -> Unit
) {
    val context = LocalContext.current
    val today = remember { LocalDate.now() }
    val byId = remember(activeEntries) { activeEntries.associateBy { it.catalog.tmdbId } }

    // Show all upcoming premieres (>= 60 days ago through future + TBA)
    val premiereItems = remember(activeEntries, today) {
        activeEntries.mapNotNull { entry ->
            val raw = entry.catalog.releaseDate
            if (raw.isNullOrBlank() || raw.length < 10) {
                entry to (null as LocalDate?)
            } else {
                val parsed = runCatching { LocalDate.parse(raw.take(10)) }.getOrNull()
                if (parsed != null && ChronoUnit.DAYS.between(today, parsed) >= -45L) {
                    entry to parsed
                } else {
                    null
                }
            }
        }.sortedWith(
            compareBy<Pair<TimelineEntryRelation, LocalDate?>> { it.second == null }
                .thenBy { it.second ?: LocalDate.of(2099, 12, 31) }
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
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
                    Text(
                        text = "Upcoming Marvel Premieres & Calendar Sync",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Daily WorkManager alerts notify you 7 days before and on Premiere Day if you still have unwatched prerequisites. Export all upcoming premieres to Google Calendar or .ics anytime.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = { shareUpcomingPremieresIcs(context, premiereItems) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.IosShare, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Export Upcoming Premieres (.ics Calendar)")
                    }
                }
            }
        }

        items(
            items = premiereItems,
            key = { (entry, _) -> "premiere_${entry.catalog.tmdbId}" }
        ) { (entry, releaseDate) ->
            val daysDelta = releaseDate?.let { ChronoUnit.DAYS.between(today, it) }
            val unwatchedPrereqs = entry.catalog.prerequisiteTmdbIds
                .mapNotNull { byId[it] }
                .count { !it.isWatched }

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
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.catalog.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${entry.catalog.earthId.canonicalName} • ${entry.catalog.releaseDate ?: "TBA"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = entry.catalog.earthId.badgeColor()
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            val badgeText = when {
                                daysDelta == null -> "TBA"
                                daysDelta == 0L -> "TODAY!"
                                daysDelta > 0L -> "In $daysDelta days"
                                else -> "Out Now (${-daysDelta}d ago)"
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

                    Text(
                        text = if (unwatchedPrereqs == 0) {
                            "Readiness: 100% caught up on all direct prerequisites!"
                        } else {
                            "Readiness: $unwatchedPrereqs direct prerequisite(s) still unwatched."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (unwatchedPrereqs == 0) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.tertiary
                        }
                    )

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
                                Text("Prep List")
                            }
                        }
                    }
                }
            }
        }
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

@Composable
private fun MicroChronologyIntercutsSection(
    activeEntries: List<TimelineEntryRelation>,
    onOpenWatchLog: (TimelineEntryRelation) -> Unit
) {
    var expandedGuideId by rememberSaveable { mutableStateOf<String?>("furys_big_week") }
    val byId = remember(activeEntries) { activeEntries.associateBy { it.catalog.tmdbId } }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text(
                text = "Scene-level simultaneous timestamp guides for overlapping Marvel films, One-Shots, and TV episodes.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        items(
            items = com.multiverse.continuity.domain.lore.MicroChronologyCatalog.GUIDES,
            key = { it.id }
        ) { guide ->
            val isExpanded = expandedGuideId == guide.id
            val involvedEntries = guide.involvedTmdbIds.mapNotNull { byId[it] }
            val watchedCount = involvedEntries.count { it.isWatched }
            val totalCount = involvedEntries.size.coerceAtLeast(1)

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        expandedGuideId = if (isExpanded) null else guide.id
                    }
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
                                text = guide.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = guide.eraLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "$watchedCount/${involvedEntries.size}",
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

                    Text(
                        text = guide.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (isExpanded) {
                        HorizontalDivider()
                        guide.steps.forEach { step ->
                            val linkedEntry = byId[step.tmdbId]
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = linkedEntry != null) {
                                        if (linkedEntry != null) onOpenWatchLog(linkedEntry)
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
                                            text = "${step.stepNumber}. ${step.projectLabel}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = if (linkedEntry?.isWatched == true) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                        Surface(
                                            color = MaterialTheme.colorScheme.tertiaryContainer,
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = step.timestampCue,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = step.sceneNote,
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
    }
}
