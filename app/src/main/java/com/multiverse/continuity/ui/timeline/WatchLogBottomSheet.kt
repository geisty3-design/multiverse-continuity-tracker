package com.multiverse.continuity.ui.timeline

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MovieFilter
import androidx.compose.material.icons.filled.PlaylistAddCheck
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Theaters
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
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
import com.multiverse.continuity.data.local.entity.EpisodeDetailEntity
import com.multiverse.continuity.data.local.entity.MediaCatalogEntity
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import com.multiverse.continuity.data.local.entity.UserWatchStateEntity
import com.multiverse.continuity.data.repository.MultiverseRepository
import com.multiverse.continuity.wear.WearSyncBridge
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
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
    onResetPin: (String) -> Unit,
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

    var streamingProviders by remember(entry.catalog.tmdbId) { mutableStateOf<List<String>>(emptyList()) }
    var blockEpisodes by remember(entry.catalog.tmdbId) { mutableStateOf<List<EpisodeDetailEntity>>(emptyList()) }
    var expandEpisodeChecklist by remember(entry.catalog.tmdbId) {
        mutableStateOf(entry.catalog.episodeRangeLabel.isNotBlank() || totalEps <= 12)
    }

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

    LaunchedEffect(entry.catalog.tmdbId, loadStreamingProviders, loadBlockEpisodes) {
        if (loadStreamingProviders != null) {
            streamingProviders = loadStreamingProviders(entry.catalog)
        }
        if (entry.isTvMultiEpisode && loadBlockEpisodes != null) {
            blockEpisodes = loadBlockEpisodes(entry.catalog)
        }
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
                text = "${entry.catalog.earthId.canonicalName} • ${entry.catalog.sagaName} • Year ${entry.catalog.inUniverseYearStart} • ${entry.catalog.runtimeMinutes}m",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )
            if (streamingProviders.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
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
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            if (entry.catalog.episodeRangeLabel.isNotBlank() || entry.catalog.crossoverHandoffNote.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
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
                    }
                }
            }

            Text(
                text = entry.catalog.placementReasoning,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // In-Theater / Spoiler-Free Stinger Timer Card (Phone + Pixel Watch 4 Sync)
            if (!entry.isTvMultiEpisode) {
                val projectedFinish = remember(entry.catalog.runtimeMinutes) {
                    val endMs = System.currentTimeMillis() + entry.catalog.runtimeMinutes.coerceAtLeast(15) * 60_000L
                    DateTimeFormatter.ofPattern("h:mm a")
                        .withZone(ZoneId.systemDefault())
                        .format(Instant.ofEpochMilli(endMs))
                }
                val stingerCount = entry.catalog.postCreditsCount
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
                                text = "In-Theater & Watch Stinger Companion",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = if (isThisInTheater && activeTheaterSession != null) {
                                "Active Session • Ends ~${activeTheaterSession!!.formattedFinishClock()} (${activeTheaterSession!!.remainingMinutes()}m left)"
                            } else {
                                "If started now (${entry.catalog.runtimeMinutes}m) • Credits finish ~$projectedFinish"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = spoilerFreeAlert,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (isThisInTheater) {
                                Button(
                                    onClick = {
                                        WearSyncBridge.clearTheaterSession(context, scope)
                                        isWatched = true
                                        watchedEpisodes = totalEps
                                        if (watchedDate.isBlank()) {
                                            watchedDate = LocalDate.now().toString()
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Finish & Mark Watched")
                                }
                                OutlinedButton(
                                    onClick = { WearSyncBridge.clearTheaterSession(context, scope) }
                                ) {
                                    Text("Stop")
                                }
                            } else {
                                FilledTonalButton(
                                    onClick = {
                                        WearSyncBridge.startTheaterSession(
                                            context = context,
                                            tmdbId = entry.catalog.tmdbId,
                                            title = entry.catalog.title,
                                            runtimeMinutes = entry.catalog.runtimeMinutes,
                                            postCreditsCount = stingerCount,
                                            scope = scope
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        Icons.Default.Theaters,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Start Theater Timer (Syncs to Pixel Watch 4)")
                                }
                            }
                        }
                    }
                }
            }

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

            // Episode-Level TV Season Progress Tracker + Per-Episode Interactive Checklist
            if (entry.isTvMultiEpisode) {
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
                            Text(
                                text = "Episode Progress: $watchedEpisodes / $totalEps",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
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

                        // Individual Per-Episode Checklist Header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expandEpisodeChecklist = !expandEpisodeChecklist }
                                .padding(top = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Individual Episode Checklist (${checkedEpisodes.size}/${episodeBounds.size})",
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
                            val displayEpisodes = if (blockEpisodes.isNotEmpty()) {
                                blockEpisodes
                            } else {
                                episodeBounds.map { epNum ->
                                    EpisodeDetailEntity(
                                        episodeKey = "${entry.catalog.tmdbId}:ep$epNum",
                                        seriesTmdbId = entry.catalog.parentSeriesTmdbId ?: 0,
                                        seasonNumber = entry.catalog.seasonNumber ?: 1,
                                        episodeNumber = epNum,
                                        title = "Episode $epNum",
                                        airDate = entry.catalog.releaseDate,
                                        runtimeMinutes = (entry.catalog.runtimeMinutes / totalEps).coerceAtLeast(20)
                                    )
                                }
                            }

                            displayEpisodes.forEach { ep ->
                                val epChecked = ep.episodeNumber in checkedEpisodes
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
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
                                        .padding(vertical = 2.dp),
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
                                    Column(modifier = Modifier.weight(1f)) {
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
                        val finalWatched = isWatched || watchedEpisodes >= totalEps
                        val finalEps = if (finalWatched) totalEps else watchedEpisodes.coerceIn(0, totalEps)
                        val finalCheckedList = if (finalWatched) {
                            episodeBounds
                        } else {
                            checkedEpisodes.sorted()
                        }
                        onSave(
                            UserWatchStateEntity(
                                tmdbId = entry.catalog.tmdbId,
                                isWatched = finalWatched,
                                watchedDate = watchedDate.trim().takeIf { it.isNotEmpty() },
                                watchedWithTags = selectedTags.toList(),
                                personalRating = if (hasRating) ratingValue else null,
                                continuityNotes = continuityNotes.trim(),
                                customSortOverrideKey = existing?.customSortOverrideKey,
                                watchedEpisodesCount = finalEps,
                                midCreditsWatched = midCreditsWatched,
                                postCreditsWatched = postCreditsWatched,
                                checkedEpisodeNumbers = finalCheckedList,
                                rewatchCount = rewatchCount.coerceAtLeast(0),
                                rewatchHistoryDates = rewatchDates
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
