package com.multiverse.continuity.ui.timeline

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.core.content.ContextCompat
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MovieFilter
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAddCheck
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Theaters
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.multiverse.continuity.core.model.ContentAdvisoryCatalog
import com.multiverse.continuity.data.local.entity.EpisodeDetailEntity
import com.multiverse.continuity.data.local.entity.MediaCatalogEntity
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import com.multiverse.continuity.data.local.entity.UserWatchStateEntity
import com.multiverse.continuity.data.repository.EpisodePacingTag
import com.multiverse.continuity.data.repository.MultiverseRepository
import com.multiverse.continuity.data.repository.OfflineEpisodeCatalog
import com.multiverse.continuity.domain.lore.WatcherContinuityEngine
import com.multiverse.continuity.ui.components.StreamerDeepLinker
import com.multiverse.continuity.wear.WearSyncBridge
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private enum class EpisodeChecklistFilter(val label: String) {
    ALL("All"),
    ESSENTIAL_CANON("Core & Crossovers"),
    STARRED("★ Starred"),
    WITH_NOTES("📝 Notes")
}

private val PRESET_WATCH_TAGS = listOf(
    "Opening Night",
    "IMAX",
    "Disney+",
    "Solo",
    "With Friends",
    "Family",
    "Rewatch"
)

private val OWNED_FORMAT_OPTIONS = listOf(
    "4K UHD",
    "Steelbook",
    "Blu-ray",
    "Digital",
    "Disney+"
)

private val episodeNotesJsonCodec = Json { ignoreUnknownKeys = true }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WatchLogBottomSheet(
    entry: TimelineEntryRelation,
    activeEntries: List<TimelineEntryRelation> = emptyList(),
    watcherEngine: WatcherContinuityEngine? = null,
    onDismiss: () -> Unit,
    onSave: (UserWatchStateEntity) -> Unit,
    onResetPin: (String) -> Unit,
    onSelectAnotherEntry: ((TimelineEntryRelation) -> Unit)? = null,
    onMarkEverythingPriorWatched: ((String) -> Unit)? = null,
    onJumpToPrepPlanner: ((String) -> Unit)? = null,
    loadStreamingProviders: (suspend (MediaCatalogEntity) -> List<String>)? = null,
    loadBlockEpisodes: (suspend (MediaCatalogEntity) -> List<EpisodeDetailEntity>)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val existing = entry.watchState
    val totalEps = entry.totalEpisodes
    val episodeBounds = remember(entry.catalog.tmdbId, totalEps) {
        MultiverseRepository.parseEpisodeBounds(entry.catalog).toList()
    }

    val contentRating = remember(entry.catalog.tmdbId, entry.catalog.contentRating) {
        ContentAdvisoryCatalog.ratingFor(entry.catalog)
    }
    val comicInspiration = remember(entry.catalog.tmdbId) {
        ContentAdvisoryCatalog.comicSourceInspiration(entry.catalog)
    }
    val unlockImpact = remember(entry.catalog.tmdbId, activeEntries) {
        com.multiverse.continuity.domain.continuity.ContinuityGraphAnalyzer
            .computeDownstreamUnlockImpact(entry.catalog.tmdbId, activeEntries)
    }

    var streamingProviders by remember(entry.catalog.tmdbId) { mutableStateOf<List<String>>(emptyList()) }
    var blockEpisodes by remember(entry.catalog.tmdbId) { mutableStateOf<List<EpisodeDetailEntity>>(emptyList()) }
    var expandEpisodeChecklist by remember(entry.catalog.tmdbId) {
        mutableStateOf(entry.catalog.episodeRangeLabel.isNotBlank() || totalEps <= 12)
    }
    var showConfirmPriorCatchUp by remember(entry.catalog.tmdbId) { mutableStateOf(false) }

    // Wave 7 #1: 60-Second Spoiler-Free Primer before starting an unwatched project
    var primerLoading by remember(entry.catalog.tmdbId) { mutableStateOf(false) }
    var primerMarkdown by remember(entry.catalog.tmdbId) { mutableStateOf<String?>(null) }

    val activeTheaterSession by WearSyncBridge.theaterSessionFlow.collectAsStateWithLifecycle()
    val isThisInTheater = activeTheaterSession?.tmdbId == entry.catalog.tmdbId

    var isWatched by remember(entry.catalog.tmdbId) {
        mutableStateOf(existing?.isWatched ?: false)
    }
    var watchedEpisodes by remember(entry.catalog.tmdbId) {
        mutableIntStateOf(entry.effectiveWatchedEpisodes)
    }
    var checkedEpisodes by remember(entry.catalog.tmdbId) {
        val initialSet = when {
            existing?.checkedEpisodeNumbers?.isNotEmpty() == true ->
                existing.checkedEpisodeNumbers.filter { it in episodeBounds }.toSet()
            entry.effectiveWatchedEpisodes > 0 ->
                episodeBounds.take(entry.effectiveWatchedEpisodes).toSet()
            else -> emptySet()
        }
        mutableStateOf(initialSet)
    }
    var starredEpisodes by remember(entry.catalog.tmdbId) {
        mutableStateOf(existing?.starredEpisodeNumbers?.toSet() ?: emptySet())
    }
    var episodeNotesMap by remember(entry.catalog.tmdbId) {
        val parsed = runCatching {
            val raw = existing?.episodeNotesJson.orEmpty()
            if (raw.isBlank() || raw == "{}") emptyMap<String, String>()
            else episodeNotesJsonCodec.decodeFromString<Map<String, String>>(raw)
        }.getOrDefault(emptyMap())
        mutableStateOf(parsed)
    }
    var editingNoteEpisodeNum by remember(entry.catalog.tmdbId) { mutableStateOf<Int?>(null) }
    var revealedEpisodeSynopses by remember(entry.catalog.tmdbId) { mutableStateOf<Set<Int>>(emptySet()) }
    var episodeFilter by remember(entry.catalog.tmdbId) { mutableStateOf(EpisodeChecklistFilter.ALL) }

    val crossoverHandoffTarget = remember(entry.catalog.tmdbId, entry.catalog.crossoverHandoffNote, activeEntries) {
        if (entry.catalog.crossoverHandoffNote.isBlank() || activeEntries.isEmpty()) {
            null
        } else {
            val sorted = activeEntries.sortedWith(
                compareBy<TimelineEntryRelation> { it.effectiveNarrativeSortKey }
                    .thenBy { it.catalog.releaseDate ?: "9999-12-31" }
            )
            val idx = sorted.indexOfFirst { it.catalog.tmdbId == entry.catalog.tmdbId }
            if (idx >= 0) sorted.getOrNull(idx + 1) else null
        }
    }

    var ownedFormats by remember(entry.catalog.tmdbId) {
        mutableStateOf(existing?.ownedFormats?.toSet() ?: emptySet())
    }
    var rewatchCount by remember(entry.catalog.tmdbId) {
        mutableIntStateOf(existing?.rewatchCount ?: 0)
    }
    var rewatchDates by remember(entry.catalog.tmdbId) {
        mutableStateOf(existing?.rewatchHistoryDates ?: emptyList())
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

    fun buildCurrentWatchStateEntity(forceComplete: Boolean = false): UserWatchStateEntity {
        val finalWatched = forceComplete || isWatched || watchedEpisodes >= totalEps
        val finalEps = if (finalWatched) totalEps else watchedEpisodes.coerceIn(0, totalEps)
        val finalCheckedList = if (finalWatched) {
            episodeBounds
        } else {
            checkedEpisodes.sorted()
        }
        val cleanNotesJson = if (episodeNotesMap.isEmpty()) {
            "{}"
        } else {
            episodeNotesJsonCodec.encodeToString(episodeNotesMap)
        }
        val resolvedDate = watchedDate.trim().takeIf { it.isNotEmpty() }
            ?: if (finalWatched) LocalDate.now().toString() else null
        return UserWatchStateEntity(
            tmdbId = entry.catalog.tmdbId,
            isWatched = finalWatched,
            watchedDate = resolvedDate,
            watchedWithTags = selectedTags.toList(),
            personalRating = if (hasRating) ratingValue else null,
            continuityNotes = continuityNotes.trim(),
            customSortOverrideKey = existing?.customSortOverrideKey,
            watchedEpisodesCount = finalEps,
            midCreditsWatched = midCreditsWatched,
            postCreditsWatched = postCreditsWatched,
            checkedEpisodeNumbers = finalCheckedList,
            rewatchCount = rewatchCount.coerceAtLeast(0),
            rewatchHistoryDates = rewatchDates,
            starredEpisodeNumbers = starredEpisodes.sorted(),
            episodeNotesJson = cleanNotesJson,
            ownedFormats = ownedFormats.toList()
        )
    }

    LaunchedEffect(entry.catalog.tmdbId, loadStreamingProviders, loadBlockEpisodes) {
        if (loadStreamingProviders != null) {
            streamingProviders = loadStreamingProviders(entry.catalog)
        }
        if (entry.isTvMultiEpisode && loadBlockEpisodes != null) {
            blockEpisodes = loadBlockEpisodes(entry.catalog)
        }
    }

    fun launchExternalUrl(url: String) {
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }
    }

    val primaryStreamerTarget = remember(entry.catalog.tmdbId, streamingProviders) {
        StreamerDeepLinker.resolvePrimaryTarget(entry.catalog, streamingProviders)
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
                text = "${entry.catalog.earthId.canonicalName} • ${entry.catalog.sagaName} • Year ${entry.catalog.inUniverseYearStart} • ${entry.catalog.runtimeMinutes}m • Rated $contentRating",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )

            // Wave 2 #7 & Wave 10 #4: Streaming Provider Badges + 1-Tap Native App Deep-Linker & Official Trailer
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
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
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                AssistChip(
                    onClick = {
                        StreamerDeepLinker.launchForCatalog(context, entry.catalog, streamingProviders)
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Default.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                    },
                    label = {
                        Text(
                            text = "Open in ${primaryStreamerTarget.label}",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                )
                AssistChip(
                    onClick = { launchExternalUrl(ContentAdvisoryCatalog.officialTrailerUrl(entry.catalog)) },
                    leadingIcon = {
                        Icon(
                            Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    label = {
                        Text("Official Trailer", style = MaterialTheme.typography.labelSmall)
                    }
                )
            }

            if (entry.catalog.episodeRangeLabel.isNotBlank() || entry.catalog.crossoverHandoffNote.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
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
                        if (crossoverHandoffTarget != null && onSelectAnotherEntry != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilledTonalButton(
                                    onClick = {
                                        onSave(buildCurrentWatchStateEntity(forceComplete = true))
                                        onSelectAnotherEntry(crossoverHandoffTarget)
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        Icons.Default.CompareArrows,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Complete & Switch → ${crossoverHandoffTarget.catalog.title}",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Text(
                text = entry.catalog.placementReasoning,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Wave 7 #1: "Before You Press Play" 60-Second Spoiler-Free Primer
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
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Before You Press Play (Spoiler-Free Primer)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (primerLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            TextButton(
                                onClick = {
                                    if (primerMarkdown != null) {
                                        primerMarkdown = null
                                    } else {
                                        scope.launch {
                                            primerLoading = true
                                            val watchedPrereqs = activeEntries.filter {
                                                it.catalog.tmdbId in entry.catalog.prerequisiteTmdbIds && it.isWatched
                                            }
                                            val unwatchedPrereqs = activeEntries.filter {
                                                it.catalog.tmdbId in entry.catalog.prerequisiteTmdbIds && !it.isWatched
                                            }
                                            primerMarkdown = if (watcherEngine != null) {
                                                watcherEngine.askTheWatcher(
                                                    userQuestion = "Give me a concise 60-second 'Before You Press Play' spoiler-free continuity primer right before I start watching ${entry.catalog.title} (${entry.catalog.earthId.canonicalName}). Summarize ONLY watched prerequisite threads I should remember without spoiling ${entry.catalog.title} itself.",
                                                    activeEntries = activeEntries,
                                                    enforceSpoilerShield = true
                                                ).answerMarkdown
                                            } else {
                                                buildString {
                                                    appendLine("• Continuity Slot: ${entry.catalog.placementReasoning}")
                                                    if (watchedPrereqs.isNotEmpty()) {
                                                        appendLine("• Completed Threads Carrying In: ${watchedPrereqs.joinToString(", ") { it.catalog.title }}.")
                                                    }
                                                    if (unwatchedPrereqs.isNotEmpty()) {
                                                        appendLine("• Heads-Up: ${unwatchedPrereqs.size} direct prerequisite(s) still unwatched (${unwatchedPrereqs.joinToString(", ") { it.catalog.title }}).")
                                                    }
                                                }.trim()
                                            }
                                            primerLoading = false
                                        }
                                    }
                                }
                            ) {
                                Text(if (primerMarkdown != null) "Hide" else "60s Recap")
                            }
                        }
                    }
                    primerMarkdown?.let { primer ->
                        Text(
                            text = primer,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Wave 10 #2: Curated Marvel Comics Source-Arc Reading Pointer
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MenuBook,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Inspired By Marvel Comics",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = comicInspiration,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // In-Theater / Spoiler-Free Stinger Timer Card (Phone Lock-Screen Chronometer + Pixel Watch 4 2m Haptic)
            if (!entry.isTvMultiEpisode) {
                var selectedTrailerOffsetMin by remember(entry.catalog.tmdbId) { mutableIntStateOf(0) }
                val stingerCount = entry.catalog.postCreditsCount
                val launchTheaterTimer = {
                    WearSyncBridge.startTheaterSession(
                        context = context,
                        tmdbId = entry.catalog.tmdbId,
                        title = entry.catalog.title,
                        runtimeMinutes = entry.catalog.runtimeMinutes,
                        postCreditsCount = stingerCount,
                        trailerOffsetMinutes = selectedTrailerOffsetMin,
                        scope = scope
                    )
                }
                val notifPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) {
                    launchTheaterTimer()
                }
                val projectedFinish = remember(entry.catalog.runtimeMinutes, selectedTrailerOffsetMin) {
                    val totalMin = entry.catalog.runtimeMinutes.coerceAtLeast(15) + selectedTrailerOffsetMin
                    val endMs = System.currentTimeMillis() + totalMin * 60_000L
                    DateTimeFormatter.ofPattern("h:mm a")
                        .withZone(ZoneId.systemDefault())
                        .format(Instant.ofEpochMilli(endMs))
                }
                val spoilerFreeAlert = when {
                    stingerCount <= 0 -> "0 Post-Credits Scenes — Safe to leave when credits roll"
                    stingerCount == 1 -> "Stay Seated: 1 Credits Stinger Scene (No Spoilers)"
                    stingerCount == 2 -> "Stay Seated: 1 Mid-Credits + 1 End Post-Credits Scene"
                    else -> "Stay Seated: $stingerCount Credits Stinger Scenes"
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Theaters,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "In-Theater Lock-Screen & Watch Stinger Companion",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = if (isThisInTheater && activeTheaterSession != null) {
                                val trl = activeTheaterSession!!.trailerOffsetMinutes
                                val trlSuffix = if (trl > 0) " • +${trl}m trailers" else ""
                                "Live Chronometer Active • Ends ~${activeTheaterSession!!.formattedFinishClock()} (${activeTheaterSession!!.remainingMinutes()}m left$trlSuffix)"
                            } else {
                                val trlNote = if (selectedTrailerOffsetMin > 0) " + ${selectedTrailerOffsetMin}m trailers" else ""
                                "If started now (${entry.catalog.runtimeMinutes}m$trlNote) • Credits finish ~$projectedFinish"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "$spoilerFreeAlert • Pixel Watch 4 silent 2m wrist pulse armed",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                        if (!isThisInTheater) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(
                                    0 to "Direct (+0m)",
                                    18 to "Trailers (+18m)",
                                    24 to "IMAX (+24m)"
                                ).forEach { (offsetMin, label) ->
                                    FilterChip(
                                        selected = selectedTrailerOffsetMin == offsetMin,
                                        onClick = { selectedTrailerOffsetMin = offsetMin },
                                        label = {
                                            Text(label, style = MaterialTheme.typography.labelSmall)
                                        }
                                    )
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (isThisInTheater) {
                                Button(
                                    onClick = {
                                        WearSyncBridge.completeTheaterSessionAndMarkWatched(context, scope)
                                        isWatched = true
                                        watchedEpisodes = totalEps
                                        if (stingerCount >= 1) midCreditsWatched = true
                                        if (stingerCount >= 2) postCreditsWatched = true
                                        if (watchedDate.isBlank()) {
                                            watchedDate = LocalDate.now().toString()
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Done & Watched")
                                }
                                OutlinedButton(
                                    onClick = { WearSyncBridge.extendTheaterSessionByMinutes(context, 5, scope) }
                                ) {
                                    Text("+5m")
                                }
                                OutlinedButton(
                                    onClick = { WearSyncBridge.clearTheaterSession(context, scope) }
                                ) {
                                    Text("Stop")
                                }
                            } else {
                                FilledTonalButton(
                                    onClick = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                            ContextCompat.checkSelfPermission(
                                                context,
                                                Manifest.permission.POST_NOTIFICATIONS
                                            ) != PackageManager.PERMISSION_GRANTED
                                        ) {
                                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            launchTheaterTimer()
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        Icons.Default.Theaters,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Start Lock-Screen & Pixel Watch 4 Stinger Timer")
                                }
                            }
                        }
                    }
                }
            }

            // Prerequisites & Wave 3 #5 "What Did Finishing This Unlock?" Downstream Payoffs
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

            if (unlockImpact.totalDirectDependents > 0 || unlockImpact.transitiveMilestonePayoffs.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.LockOpen,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (entry.isWatched) {
                                    "What Finishing This Unlocked (${unlockImpact.totalDirectDependents} Direct)"
                                } else {
                                    "Finishing This Unlocks (${unlockImpact.totalDirectDependents} Direct)"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (unlockImpact.newlyUnlockedOrImmediate.isNotEmpty()) {
                            Text(
                                text = "★ 100% Ready Next Once Watched:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                unlockImpact.newlyUnlockedOrImmediate.forEach { downstream ->
                                    AssistChip(
                                        onClick = { onSelectAnotherEntry?.invoke(downstream) },
                                        label = {
                                            Text(
                                                text = (if (downstream.isWatched) "✓ " else "★ ") + downstream.catalog.title,
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                    )
                                }
                            }
                        }
                        if (unlockImpact.partiallyAdvanced.isNotEmpty()) {
                            Text(
                                text = "Advances Multi-Prerequisite Crossovers:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                unlockImpact.partiallyAdvanced.forEach { (downstream, progressLabel) ->
                                    AssistChip(
                                        onClick = { onSelectAnotherEntry?.invoke(downstream) },
                                        label = {
                                            Text(
                                                text = "→ ${downstream.catalog.title} ($progressLabel)",
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                    )
                                }
                            }
                        }
                        if (unlockImpact.transitiveMilestonePayoffs.isNotEmpty()) {
                            Text(
                                text = "Feeds Into Multiverse Milestones:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary,
                                fontWeight = FontWeight.SemiBold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                unlockImpact.transitiveMilestonePayoffs.take(4).forEach { milestone ->
                                    AssistChip(
                                        onClick = { onSelectAnotherEntry?.invoke(milestone) },
                                        label = {
                                            Text(
                                                text = "⇢ ${milestone.catalog.title}",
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

            // Wave 1 #2: 1-Tap "Mark Everything Prior Watched" Onboarding Catch-Up Action
            if (onMarkEverythingPriorWatched != null) {
                OutlinedButton(
                    onClick = { showConfirmPriorCatchUp = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Catch Up: Mark Everything Prior to This Watched")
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
                        checkedEpisodes = if (checked) episodeBounds.toSet() else emptySet()
                        if (checked && watchedDate.isBlank()) {
                            watchedDate = LocalDate.now().toString()
                        }
                    }
                )
            }

            // Rewatch Counter & Viewing Diary Logger
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(12.dp),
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Repeat,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text(
                                    text = "Rewatch Counter: ${rewatchCount}×",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                if (rewatchDates.isNotEmpty()) {
                                    Text(
                                        text = "Last rewatched: ${rewatchDates.last()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (rewatchCount > 0) {
                                TextButton(
                                    onClick = {
                                        rewatchCount = (rewatchCount - 1).coerceAtLeast(0)
                                        if (rewatchDates.isNotEmpty()) {
                                            rewatchDates = rewatchDates.dropLast(1)
                                        }
                                    }
                                ) {
                                    Text("Undo")
                                }
                            }
                            FilledTonalButton(
                                onClick = {
                                    val today = LocalDate.now().toString()
                                    if (!isWatched) {
                                        isWatched = true
                                        watchedEpisodes = totalEps
                                        checkedEpisodes = episodeBounds.toSet()
                                        if (watchedDate.isBlank()) watchedDate = today
                                    } else {
                                        rewatchCount += 1
                                        rewatchDates = rewatchDates + today
                                        selectedTags = selectedTags + "Rewatch"
                                    }
                                }
                            ) {
                                Text(if (isWatched) "+1 Rewatch Today" else "Mark Watched")
                            }
                        }
                    }
                }
            }

            // Wave 2: Episode-Level TV Season Progress Tracker + Per-Episode Stars, Notes, Pacing Tags & Spoiler Guard
            if (entry.isTvMultiEpisode) {
                val seriesId = entry.catalog.parentSeriesTmdbId
                    ?: entry.catalog.tmdbId.split(":").getOrNull(1)?.toIntOrNull()
                    ?: 0
                val seasonNum = entry.catalog.seasonNumber
                    ?: entry.catalog.tmdbId.split(":").getOrNull(2)?.removePrefix("s")?.toIntOrNull()
                    ?: 1

                val displayEpisodes = remember(blockEpisodes, episodeBounds, seriesId, seasonNum) {
                    if (blockEpisodes.isNotEmpty()) {
                        blockEpisodes
                    } else {
                        episodeBounds.map { epNum ->
                            val offline = OfflineEpisodeCatalog.resolveEpisode(seriesId, seasonNum, epNum, null)
                            EpisodeDetailEntity(
                                episodeKey = "${entry.catalog.tmdbId}:ep$epNum",
                                seriesTmdbId = seriesId,
                                seasonNumber = seasonNum,
                                episodeNumber = epNum,
                                title = offline.title,
                                airDate = entry.catalog.releaseDate,
                                runtimeMinutes = offline.runtimeMinutes
                                    ?: (entry.catalog.runtimeMinutes / totalEps).coerceAtLeast(20),
                                overview = offline.synopsis
                            )
                        }
                    }
                }

                val offlineMetaByEp = remember(displayEpisodes, seriesId, seasonNum) {
                    displayEpisodes.associate { ep ->
                        ep.episodeNumber to OfflineEpisodeCatalog.resolveEpisode(
                            seriesId = seriesId,
                            seasonNum = seasonNum,
                            epNum = ep.episodeNumber,
                            landmarkFallback = null
                        )
                    }
                }

                // Wave 2 #6: Runtime-accurate remaining minutes across unchecked episodes
                val remainingEpisodeMinutes = displayEpisodes
                    .filter { it.episodeNumber !in checkedEpisodes }
                    .sumOf { it.runtimeMinutes }

                val standaloneEpisodes = displayEpisodes.filter {
                    offlineMetaByEp[it.episodeNumber]?.pacingTag == EpisodePacingTag.STANDALONE_CASE
                }
                val essentialEpisodes = displayEpisodes.filter {
                    offlineMetaByEp[it.episodeNumber]?.pacingTag != EpisodePacingTag.STANDALONE_CASE
                }
                val standaloneSavedMinutes = standaloneEpisodes.sumOf { it.runtimeMinutes }

                val visibleEpisodes = displayEpisodes.filter { ep ->
                    when (episodeFilter) {
                        EpisodeChecklistFilter.ALL -> true
                        EpisodeChecklistFilter.ESSENTIAL_CANON ->
                            offlineMetaByEp[ep.episodeNumber]?.pacingTag != EpisodePacingTag.STANDALONE_CASE
                        EpisodeChecklistFilter.STARRED -> ep.episodeNumber in starredEpisodes
                        EpisodeChecklistFilter.WITH_NOTES ->
                            !episodeNotesMap[ep.episodeNumber.toString()].isNullOrBlank()
                    }
                }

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
                            Column {
                                Text(
                                    text = "Episode Progress: $watchedEpisodes / $totalEps",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (remainingEpisodeMinutes > 0) {
                                        "Remaining runtime: ${remainingEpisodeMinutes / 60}h ${remainingEpisodeMinutes % 60}m"
                                    } else {
                                        "Block complete!"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilledTonalIconButton(
                                    onClick = {
                                        val next = (watchedEpisodes - 1).coerceAtLeast(0)
                                        watchedEpisodes = next
                                        checkedEpisodes = episodeBounds.take(next).toSet()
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
                                        checkedEpisodes = episodeBounds.take(next).toSet()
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

                        // Wave 2 #5: Prominent Crossover Handoff Banner when all episodes in a split block are checked
                        if (watchedEpisodes >= totalEps && crossoverHandoffTarget != null && onSelectAnotherEntry != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Crossover Handoff Ready!",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Text(
                                            text = "Next in continuity: ${crossoverHandoffTarget.catalog.title}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                    TextButton(
                                        onClick = {
                                            onSave(buildCurrentWatchStateEntity(forceComplete = true))
                                            onSelectAnotherEntry(crossoverHandoffTarget)
                                        }
                                    ) {
                                        Text("Save & Switch →", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expandEpisodeChecklist = !expandEpisodeChecklist }
                                .padding(top = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Individual Episode Checklist (${checkedEpisodes.size}/${episodeBounds.size})" +
                                    (if (starredEpisodes.isNotEmpty()) " • ★ ${starredEpisodes.size}" else "") +
                                    (if (episodeNotesMap.isNotEmpty()) " • 📝 ${episodeNotesMap.size}" else ""),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Icon(
                                imageVector = if (expandEpisodeChecklist) {
                                    Icons.Default.ExpandLess
                                } else {
                                    Icons.Default.ExpandMore
                                },
                                contentDescription = "Toggle Episode List",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        if (expandEpisodeChecklist) {
                            HorizontalDivider()

                            // Wave 2 #2, #3 & #4: Episode Checklist Filter Chips + Peek/Shield All Synopses
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                EpisodeChecklistFilter.entries.forEach { mode ->
                                    val countBadge = when (mode) {
                                        EpisodeChecklistFilter.ALL -> "${displayEpisodes.size}"
                                        EpisodeChecklistFilter.ESSENTIAL_CANON -> "${essentialEpisodes.size}"
                                        EpisodeChecklistFilter.STARRED -> "${starredEpisodes.size}"
                                        EpisodeChecklistFilter.WITH_NOTES -> "${episodeNotesMap.size}"
                                    }
                                    FilterChip(
                                        selected = episodeFilter == mode,
                                        onClick = { episodeFilter = mode },
                                        label = {
                                            Text(
                                                text = "${mode.label} ($countBadge)",
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                    )
                                }
                                val allSynopsesOpen = displayEpisodes.all {
                                    it.episodeNumber in checkedEpisodes || it.episodeNumber in revealedEpisodeSynopses
                                }
                                AssistChip(
                                    onClick = {
                                        revealedEpisodeSynopses = if (allSynopsesOpen) {
                                            emptySet()
                                        } else {
                                            displayEpisodes.map { it.episodeNumber }.toSet()
                                        }
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (allSynopsesOpen) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = if (allSynopsesOpen) "Shield Unwatched" else "Peek Synopses",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                )
                            }

                            // Wave 2 #4: Essential Canon Fast-Track Time-Saver Bar for 13–22 episode blocks
                            if (standaloneEpisodes.isNotEmpty() && standaloneSavedMinutes > 0) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Canon Fast-Track: ${essentialEpisodes.size} core/crossover eps (skips ${standaloneEpisodes.size} standalone • saves ${standaloneSavedMinutes / 60}h ${standaloneSavedMinutes % 60}m)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(
                                            onClick = {
                                                val essentialNums = essentialEpisodes.map { it.episodeNumber }.toSet()
                                                checkedEpisodes = checkedEpisodes + essentialNums
                                                watchedEpisodes = checkedEpisodes.size.coerceIn(0, totalEps)
                                                isWatched = watchedEpisodes >= totalEps
                                                if (isWatched && watchedDate.isBlank()) {
                                                    watchedDate = LocalDate.now().toString()
                                                }
                                            }
                                        ) {
                                            Text("Check Core", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }

                            if (visibleEpisodes.isEmpty()) {
                                Text(
                                    text = "No episodes match this filter yet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                            }

                            visibleEpisodes.forEach { ep ->
                                val epChecked = ep.episodeNumber in checkedEpisodes
                                val isStarred = ep.episodeNumber in starredEpisodes
                                val epNote = episodeNotesMap[ep.episodeNumber.toString()].orEmpty()
                                val offlineMeta = offlineMetaByEp[ep.episodeNumber]
                                    ?: OfflineEpisodeCatalog.resolveEpisode(
                                        seriesId = seriesId,
                                        seasonNum = seasonNum,
                                        epNum = ep.episodeNumber,
                                        landmarkFallback = null
                                    )
                                val synopsisVisible = epChecked || ep.episodeNumber in revealedEpisodeSynopses

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = epChecked,
                                            onCheckedChange = { wantChecked ->
                                                val updated = if (wantChecked) {
                                                    checkedEpisodes + ep.episodeNumber
                                                } else {
                                                    checkedEpisodes - ep.episodeNumber
                                                }
                                                checkedEpisodes = updated
                                                watchedEpisodes = updated.size.coerceIn(0, totalEps)
                                                isWatched = watchedEpisodes >= totalEps
                                                if (isWatched && watchedDate.isBlank()) {
                                                    watchedDate = LocalDate.now().toString()
                                                }
                                            }
                                        )
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable {
                                                    val updated = if (epChecked) {
                                                        checkedEpisodes - ep.episodeNumber
                                                    } else {
                                                        checkedEpisodes + ep.episodeNumber
                                                    }
                                                    checkedEpisodes = updated
                                                    watchedEpisodes = updated.size.coerceIn(0, totalEps)
                                                    isWatched = watchedEpisodes >= totalEps
                                                    if (isWatched && watchedDate.isBlank()) {
                                                        watchedDate = LocalDate.now().toString()
                                                    }
                                                }
                                        ) {
                                            Text(
                                                text = "Ep ${ep.episodeNumber} • ${ep.title}",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = if (epChecked) FontWeight.SemiBold else FontWeight.Normal,
                                                color = if (epChecked) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                }
                                            )
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                val subMeta = listOfNotNull(
                                                    ep.airDate?.takeIf { it.isNotBlank() },
                                                    "${ep.runtimeMinutes}m"
                                                ).joinToString(" • ")
                                                if (subMeta.isNotBlank()) {
                                                    Text(
                                                        text = subMeta,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                // Wave 2 #4: Essential Canon vs. Crossover vs. Case-of-the-Week Pacing Tag
                                                if (offlineMeta.pacingTag != EpisodePacingTag.CORE_CANON || totalEps >= 13) {
                                                    Surface(
                                                        color = when (offlineMeta.pacingTag) {
                                                            EpisodePacingTag.CROSSOVER_TIE_IN ->
                                                                MaterialTheme.colorScheme.tertiaryContainer
                                                            EpisodePacingTag.STANDALONE_CASE ->
                                                                MaterialTheme.colorScheme.surface
                                                            EpisodePacingTag.CORE_CANON ->
                                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                                        },
                                                        shape = RoundedCornerShape(4.dp)
                                                    ) {
                                                        Text(
                                                            text = offlineMeta.pacingTag.badgeLabel,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        // Wave 2 #2: Episode Favorite Star & Mini-Note actions
                                        IconButton(
                                            onClick = {
                                                starredEpisodes = if (isStarred) {
                                                    starredEpisodes - ep.episodeNumber
                                                } else {
                                                    starredEpisodes + ep.episodeNumber
                                                }
                                            },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isStarred) Icons.Default.Star else Icons.Default.StarBorder,
                                                contentDescription = "Favorite Episode ${ep.episodeNumber}",
                                                tint = if (isStarred) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                editingNoteEpisodeNum = if (editingNoteEpisodeNum == ep.episodeNumber) {
                                                    null
                                                } else {
                                                    ep.episodeNumber
                                                }
                                            },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.EditNote,
                                                contentDescription = "Note for Episode ${ep.episodeNumber}",
                                                tint = if (epNote.isNotBlank()) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                    }

                                    // Wave 2 #3: Spoiler-Guarded Per-Episode Synopses
                                    if (ep.overview.isNotBlank()) {
                                        Text(
                                            text = if (synopsisVisible) {
                                                ep.overview
                                            } else {
                                                "Spoiler Shield • Tap to peek Ep ${ep.episodeNumber} synopsis"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (synopsisVisible) {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            } else {
                                                MaterialTheme.colorScheme.tertiary
                                            },
                                            modifier = Modifier
                                                .padding(start = 42.dp)
                                                .clickable {
                                                    revealedEpisodeSynopses = if (ep.episodeNumber in revealedEpisodeSynopses) {
                                                        revealedEpisodeSynopses - ep.episodeNumber
                                                    } else {
                                                        revealedEpisodeSynopses + ep.episodeNumber
                                                    }
                                                }
                                        )
                                    }

                                    if (editingNoteEpisodeNum == ep.episodeNumber || epNote.isNotBlank()) {
                                        if (editingNoteEpisodeNum == ep.episodeNumber) {
                                            OutlinedTextField(
                                                value = epNote,
                                                onValueChange = { updatedText ->
                                                    val next = episodeNotesMap.toMutableMap()
                                                    if (updatedText.isBlank()) next.remove(ep.episodeNumber.toString())
                                                    else next[ep.episodeNumber.toString()] = updatedText
                                                    episodeNotesMap = next
                                                },
                                                label = { Text("Ep ${ep.episodeNumber} Continuity Note") },
                                                singleLine = true,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(start = 36.dp)
                                            )
                                        } else {
                                            Text(
                                                text = "📝 $epNote",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier
                                                    .padding(start = 42.dp)
                                                    .clickable { editingNoteEpisodeNum = ep.episodeNumber }
                                            )
                                        }
                                    }
                                }
                            }
                        }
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

            // Wave 10 #1: Physical Media & Library Ownership Collector Tags
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Album,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Owned Physical / Library Formats",
                        style = MaterialTheme.typography.titleSmall
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    OWNED_FORMAT_OPTIONS.forEach { fmt ->
                        val selected = fmt in ownedFormats
                        FilterChip(
                            selected = selected,
                            onClick = {
                                ownedFormats = if (selected) ownedFormats - fmt else ownedFormats + fmt
                            },
                            label = { Text(fmt) },
                            leadingIcon = if (selected) {
                                { Icon(Icons.Default.Check, contentDescription = null) }
                            } else null
                        )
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
                    label = { Text("First Watched Date (YYYY-MM-DD)") },
                    placeholder = { Text("2026-12-25") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                AssistChip(
                    onClick = {
                        watchedDate = LocalDate.now().toString()
                        isWatched = true
                        watchedEpisodes = totalEps
                        checkedEpisodes = episodeBounds.toSet()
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
                        onSave(buildCurrentWatchStateEntity())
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

    if (showConfirmPriorCatchUp && onMarkEverythingPriorWatched != null) {
        AlertDialog(
            onDismissRequest = { showConfirmPriorCatchUp = false },
            title = { Text("Mark Everything Prior Watched?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Marks every unwatched Marvel entry placed before \"${entry.catalog.title}\" in Narrative Multiverse order as watched. Existing ratings and notes are untouched, and you can undo right away."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmPriorCatchUp = false
                        onMarkEverythingPriorWatched(entry.catalog.tmdbId)
                        onDismiss()
                    }
                ) {
                    Text("Mark Prior Watched")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmPriorCatchUp = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
