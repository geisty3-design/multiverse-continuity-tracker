package com.multiverse.continuity.ui.timeline

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.multiverse.continuity.core.model.ContentAdvisoryCatalog
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import com.multiverse.continuity.data.local.entity.UserWatchStateEntity
import com.multiverse.continuity.data.repository.OfflineEpisodeCatalog
import com.multiverse.continuity.ui.components.DisneyPlusPosterCard
import com.multiverse.continuity.ui.components.MultiversePosterThumbnail
import com.multiverse.continuity.ui.components.StreamerDeepLinker
import com.multiverse.continuity.ui.theme.DisneyPlusBgTop
import com.multiverse.continuity.ui.theme.DisneyPlusCyan
import com.multiverse.continuity.ui.theme.DisneyPlusGlassBorder
import com.multiverse.continuity.ui.theme.DisneyPlusIceWhite
import com.multiverse.continuity.ui.theme.DisneyPlusSlate
import com.multiverse.continuity.ui.theme.DisneyPlusSubhead
import java.time.LocalDate

/**
 * Clean, spacious Disney+-inspired Title & Episode Detail Modal Sheet:
 * - Poster + Title + Content Rating / Year / Earth / Runtime
 * - Spoiler-safe Continuity Placement & Post-Credits Stinger line
 * - Primary white Mark Watched / Next Episode pill + Streamer launch button
 * - Spacious 1-tap Episode Checklist for TV series & split crossover blocks
 * - Direct "Watch Before This" prerequisite strip
 * - Subtle personal star rating & short note + quiet link to open advanced collector tools if desired
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DisneyPlusTitleDetailSheet(
    entry: TimelineEntryRelation,
    allActiveEntries: List<TimelineEntryRelation>,
    onDismiss: () -> Unit,
    onToggleWatched: (String, Boolean) -> Unit,
    onToggleSpecificEpisode: (String, Int) -> Unit,
    onSaveQuickRatingAndNote: (UserWatchStateEntity) -> Unit,
    onJumpToAnotherEntry: (TimelineEntryRelation) -> Unit,
    onOpenAdvancedToolsSheet: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val liveEntry = remember(allActiveEntries, entry.catalog.tmdbId) {
        allActiveEntries.firstOrNull { it.catalog.tmdbId == entry.catalog.tmdbId } ?: entry
    }

    val contentRating = remember(liveEntry.catalog.tmdbId) {
        ContentAdvisoryCatalog.ratingFor(liveEntry.catalog)
    }
    val streamerTarget = remember(liveEntry.catalog.tmdbId) {
        StreamerDeepLinker.resolvePrimaryTarget(liveEntry.catalog)
    }
    val directPrerequisites = remember(allActiveEntries, liveEntry.catalog.prerequisiteTmdbIds) {
        val byId = allActiveEntries.associateBy { it.catalog.tmdbId }
        liveEntry.catalog.prerequisiteTmdbIds.mapNotNull { byId[it] }
    }

    var currentRating by remember(liveEntry.catalog.tmdbId, liveEntry.watchState?.personalRating) {
        mutableFloatStateOf(liveEntry.watchState?.personalRating ?: 0f)
    }
    var noteDraft by remember(liveEntry.catalog.tmdbId, liveEntry.watchState?.continuityNotes) {
        mutableStateOf(liveEntry.watchState?.continuityNotes.orEmpty())
    }
    var showNoteInput by remember(liveEntry.catalog.tmdbId) {
        mutableStateOf(!liveEntry.watchState?.continuityNotes.isNullOrBlank())
    }
    var expandedSynopsisEp by remember { mutableStateOf<Int?>(null) }

    fun persistRatingOrNote(newRating: Float?, newNote: String) {
        val existing = liveEntry.watchState
        val updated = (existing ?: UserWatchStateEntity(
            tmdbId = liveEntry.catalog.tmdbId,
            isWatched = liveEntry.isWatched,
            watchedDate = if (liveEntry.isWatched) LocalDate.now().toString() else null
        )).copy(
            personalRating = newRating?.takeIf { it > 0f },
            continuityNotes = newNote.trim()
        )
        onSaveQuickRatingAndNote(updated)
    }

    val nextEpMeta = liveEntry.nextUnwatchedEpisodeMeta

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DisneyPlusBgTop
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Header: Poster + Title + Streaming Metadata Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.Top
            ) {
                MultiversePosterThumbnail(
                    catalog = liveEntry.catalog,
                    cornerRadius = 12.dp,
                    modifier = Modifier
                        .width(86.dp)
                        .height(129.dp)
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = liveEntry.catalog.title,
                        fontSize = 19.sp,
                        lineHeight = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = DisneyPlusIceWhite
                    )

                    // Metadata Row: Rating Badge • Year • Earth • Duration
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color.White.copy(alpha = 0.12f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = contentRating,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = DisneyPlusIceWhite
                            )
                        }

                        val metaText = buildString {
                            append(liveEntry.catalog.inUniverseYearStart)
                            append(" • ")
                            append(liveEntry.catalog.earthId.canonicalName)
                            append(" • ")
                            if (liveEntry.isTvMultiEpisode) {
                                append("${liveEntry.effectiveWatchedEpisodes}/${liveEntry.totalEpisodes} Eps")
                            } else {
                                val h = liveEntry.catalog.runtimeMinutes / 60
                                val m = liveEntry.catalog.runtimeMinutes % 60
                                append(if (h > 0) "${h}h ${m}m" else "${m}m")
                            }
                        }
                        Text(
                            text = metaText,
                            fontSize = 12.5.sp,
                            color = DisneyPlusSlate,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Spoiler-Safe Credits Stinger Line (for Movies / Specials)
                    if (!liveEntry.isTvMultiEpisode) {
                        val stingers = liveEntry.catalog.postCreditsCount
                        Text(
                            text = when {
                                stingers <= 0 -> "0 post-credits scenes"
                                stingers == 1 -> "Stay seated: 1 post-credits scene"
                                else -> "Stay seated: $stingers post-credits scenes"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (stingers > 0) DisneyPlusCyan else DisneyPlusSlate
                        )
                    } else if (liveEntry.catalog.episodeRangeLabel.isNotBlank()) {
                        Text(
                            text = "Interleaved Block: ${liveEntry.catalog.episodeRangeLabel}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = DisneyPlusCyan
                        )
                    }
                }
            }

            // 2. Clean Primary Action Bar (Mark Watched / Next Ep + Open on Disney+/Streamer)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = {
                        if (liveEntry.isTvMultiEpisode && !liveEntry.isWatched && nextEpMeta != null) {
                            onToggleSpecificEpisode(liveEntry.catalog.tmdbId, nextEpMeta.first)
                        } else {
                            onToggleWatched(liveEntry.catalog.tmdbId, !liveEntry.isWatched)
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (liveEntry.isWatched) DisneyPlusCyan else DisneyPlusIceWhite,
                        contentColor = Color(0xFF0E111D)
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    modifier = Modifier.weight(1.25f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when {
                            liveEntry.isWatched -> "Watched"
                            liveEntry.isTvMultiEpisode && nextEpMeta != null ->
                                "Check E${nextEpMeta.first}"
                            else -> "Mark Watched"
                        },
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White.copy(alpha = 0.09f),
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, DisneyPlusGlassBorder, RoundedCornerShape(10.dp))
                        .clickable {
                            StreamerDeepLinker.launchForCatalog(context, liveEntry.catalog)
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = DisneyPlusIceWhite,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = streamerTarget.label,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = DisneyPlusIceWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 3. Continuity Placement Reasoning (Clean Editorial Description)
            Text(
                text = liveEntry.catalog.placementReasoning,
                fontSize = 13.5.sp,
                lineHeight = 19.sp,
                color = DisneyPlusSubhead
            )

            // 4. Clean 5-Star Rating & Personal Note Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    (1..5).forEach { star ->
                        val filled = currentRating >= star.toFloat() - 0.25f
                        Icon(
                            imageVector = if (filled) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = "Rate $star stars",
                            tint = if (filled) DisneyPlusCyan else DisneyPlusSlate,
                            modifier = Modifier
                                .size(24.dp)
                                .clickable {
                                    val next = if (currentRating == star.toFloat()) 0f else star.toFloat()
                                    currentRating = next
                                    persistRatingOrNote(next, noteDraft)
                                }
                        )
                    }
                    if (currentRating > 0f) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${"%.0f".format(currentRating)}/5",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = DisneyPlusSubhead
                        )
                    }
                }

                TextButton(onClick = { showNoteInput = !showNoteInput }) {
                    Text(
                        text = if (noteDraft.isNotBlank()) "Edit Note" else "+ Personal Note",
                        fontSize = 12.5.sp,
                        color = DisneyPlusSlate
                    )
                }
            }

            if (showNoteInput) {
                OutlinedTextField(
                    value = noteDraft,
                    onValueChange = {
                        noteDraft = it
                        persistRatingOrNote(currentRating, it)
                    },
                    placeholder = { Text("Add a personal watch note...") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // 5. Spacious Disney+ Episode List (for TV Series & Split Crossover Blocks)
            if (liveEntry.isTvMultiEpisode) {
                HorizontalDivider(color = DisneyPlusGlassBorder)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Episodes",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = DisneyPlusIceWhite
                    )
                    if (!liveEntry.isWatched) {
                        Text(
                            text = "Mark All Watched",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = DisneyPlusCyan,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onToggleWatched(liveEntry.catalog.tmdbId, true) }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                    }
                }

                val epBoundsList = remember(liveEntry.catalog.tmdbId) { liveEntry.episodeBounds.toList() }
                val checkedSet = liveEntry.effectiveCheckedEpisodeSet
                val seriesId = remember(liveEntry.catalog.tmdbId) {
                    liveEntry.catalog.parentSeriesTmdbId
                        ?: liveEntry.catalog.tmdbId.split(":").getOrNull(1)?.toIntOrNull()
                        ?: 0
                }
                val seasonNum = remember(liveEntry.catalog.tmdbId) {
                    liveEntry.catalog.seasonNumber
                        ?: liveEntry.catalog.tmdbId.split(":").getOrNull(2)?.removePrefix("s")?.toIntOrNull()
                        ?: 1
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    epBoundsList.forEach { epNum ->
                        val meta = remember(seriesId, seasonNum, epNum) {
                            OfflineEpisodeCatalog.resolveEpisode(seriesId, seasonNum, epNum, null)
                        }
                        val isChecked = epNum in checkedSet
                        val isCurrentNext = epNum == liveEntry.nextUnwatchedEpisodeNumber
                        val showSynopsis = expandedSynopsisEp == epNum

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isCurrentNext) Color(0xFF192638) else Color.White.copy(alpha = 0.04f)
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isCurrentNext) DisneyPlusCyan.copy(alpha = 0.35f) else Color.Transparent,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    expandedSynopsisEp = if (showSynopsis) null else epNum
                                }
                                .padding(horizontal = 14.dp, vertical = 11.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "$epNum. ${meta.title}",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = DisneyPlusIceWhite
                                    )
                                    val sub = buildString {
                                        meta.runtimeMinutes?.let { append("${it}m") }
                                        if (isCurrentNext) {
                                            if (isNotEmpty()) append(" • ")
                                            append("Up Next")
                                        }
                                    }
                                    if (sub.isNotEmpty()) {
                                        Text(
                                            text = sub,
                                            fontSize = 11.5.sp,
                                            color = if (isCurrentNext) DisneyPlusCyan else DisneyPlusSlate
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(if (isChecked) DisneyPlusCyan else Color.Transparent)
                                        .border(
                                            width = 1.5.dp,
                                            color = if (isChecked || isCurrentNext) DisneyPlusCyan else Color(0xFF475569),
                                            shape = CircleShape
                                        )
                                        .clickable {
                                            onToggleSpecificEpisode(liveEntry.catalog.tmdbId, epNum)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isChecked) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Watched",
                                            tint = Color(0xFF06202A),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }

                            if (showSynopsis && meta.synopsis.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = meta.synopsis,
                                    fontSize = 12.5.sp,
                                    lineHeight = 17.sp,
                                    color = DisneyPlusSlate
                                )
                            }
                        }
                    }
                }
            }

            // 6. Direct Prerequisites ("Watch Before This")
            if (directPrerequisites.isNotEmpty()) {
                HorizontalDivider(color = DisneyPlusGlassBorder)
                Text(
                    text = "Watch Before This",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = DisneyPlusIceWhite
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    directPrerequisites.forEach { prereq ->
                        DisneyPlusPosterCard(
                            entry = prereq,
                            onClick = { onJumpToAnotherEntry(prereq) },
                            modifier = Modifier
                                .width(92.dp)
                                .height(138.dp)
                        )
                    }
                }
            }

            // 7. Quiet Single Link to Advanced Tools (Theater Timer, Watcher AI Primer, Collector Logs)
            HorizontalDivider(color = DisneyPlusGlassBorder)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "More Continuity & Collector Tools ▸",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = DisneyPlusSlate,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenAdvancedToolsSheet)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    }
}
