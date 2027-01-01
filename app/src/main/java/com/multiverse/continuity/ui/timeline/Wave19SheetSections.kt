package com.multiverse.continuity.ui.timeline

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.multiverse.continuity.core.model.ComicSourcePointer
import com.multiverse.continuity.data.local.entity.MediaCatalogEntity
import com.multiverse.continuity.data.preferences.AppSettingsDataStore
import com.multiverse.continuity.data.preferences.AppSettingsSnapshot
import com.multiverse.continuity.data.preferences.SpoilerShieldLevel
import com.multiverse.continuity.domain.lore.ComicChecklistAndZineEngine
import com.multiverse.continuity.domain.lore.ReviewJournalEntry
import com.multiverse.continuity.ui.theme.SacredAmber
import com.multiverse.continuity.ui.theme.YggdrasilEmerald
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Wave 19 (`v8.4.0`) sections inside `WatchLogBottomSheet`:
 * - `Wave19JournalMomentsCommentarySection`: Audio Commentary toggle, Timestamp Scene Bookmarker & Markdown Review Journal (`>!Spoiler!<` + `#Theme`).
 * - `Wave19ComicChecklistAndAdaptationSection`: Trackable Comic Issue Checklist & "Page to Screen" Adaptation Fidelity Dossier.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Wave19JournalMomentsCommentarySection(
    catalog: MediaCatalogEntity,
    activeProfileId: String,
    currentRatingSnapshot: Float?,
    liveSettings: AppSettingsSnapshot,
    settingsStore: AppSettingsDataStore
) {
    val scope = rememberCoroutineScope()
    val commentary = remember(catalog.tmdbId) {
        ComicChecklistAndZineEngine.commentaryTrackFor(catalog)
    }
    val commentaryWatched = remember(liveSettings.watchedCommentaryIdsCsv, activeProfileId, catalog.tmdbId) {
        ComicChecklistAndZineEngine.isCommentaryWatched(
            csv = liveSettings.watchedCommentaryIdsCsv,
            profileId = activeProfileId,
            tmdbId = catalog.tmdbId
        )
    }
    val projectMoments = remember(liveSettings.bookmarkedMomentsJson, activeProfileId, catalog.tmdbId) {
        ComicChecklistAndZineEngine.momentsForProfile(
            rawJson = liveSettings.bookmarkedMomentsJson,
            profileId = activeProfileId,
            tmdbIdFilter = catalog.tmdbId
        )
    }
    val projectJournals = remember(liveSettings.reviewJournalEntriesJson, activeProfileId, catalog.tmdbId) {
        ComicChecklistAndZineEngine.journalEntriesForProfile(
            rawJson = liveSettings.reviewJournalEntriesJson,
            profileId = activeProfileId,
            tmdbIdFilter = catalog.tmdbId
        )
    }

    var expandMomentsAndJournal by remember(catalog.tmdbId) {
        mutableStateOf(projectMoments.isNotEmpty() || projectJournals.isNotEmpty())
    }
    var timestampDraft by remember(catalog.tmdbId) { mutableStateOf("") }
    var momentNoteDraft by remember(catalog.tmdbId) { mutableStateOf("") }
    var journalDraft by remember(catalog.tmdbId) { mutableStateOf("") }

    // 1. Official Director's Audio Commentary Directory & Collector Toggle
    if (commentary != null) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(12.dp),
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Default.Album,
                            contentDescription = null,
                            tint = SacredAmber,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(
                                text = "Director's Audio Commentary Track",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = commentary.releaseEdition,
                                style = MaterialTheme.typography.labelSmall,
                                color = SacredAmber
                            )
                        }
                    }
                    Switch(
                        checked = commentaryWatched,
                        onCheckedChange = {
                            scope.launch {
                                val nextCsv = ComicChecklistAndZineEngine.toggleCommentaryWatchedCsv(
                                    existingCsv = liveSettings.watchedCommentaryIdsCsv,
                                    profileId = activeProfileId,
                                    tmdbId = catalog.tmdbId
                                )
                                settingsStore.setWatchedCommentaryIdsCsv(nextCsv)
                            }
                        }
                    )
                }
                Text(
                    text = "🎧 ${commentary.speakers}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = commentary.keyTopics,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    // 2. Scene Timestamp Bookmarker & Rich Markdown Review Journal (`>!Spoiler!<` + `#Theme`)
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expandMomentsAndJournal = !expandMomentsAndJournal },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Bookmark,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Scene Moments (${projectMoments.size}) & Review Journal (${projectJournals.size})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = if (expandMomentsAndJournal) "Hide" else "Open",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (expandMomentsAndJournal) {
                // Favorite Scene Timestamp & Quote Bookmarker
                Text(
                    text = "⏱️ Bookmark Favorite Scene / Quote",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = timestampDraft,
                        onValueChange = { timestampDraft = it },
                        placeholder = { Text("01:44:12") },
                        singleLine = true,
                        modifier = Modifier.width(104.dp)
                    )
                    OutlinedTextField(
                        value = momentNoteDraft,
                        onValueChange = { momentNoteDraft = it },
                        placeholder = { Text("Scene or quote (e.g. Cap catches Mjolnir)...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            if (momentNoteDraft.isNotBlank()) {
                                scope.launch {
                                    val next = ComicChecklistAndZineEngine.encodeAddedSceneMoment(
                                        existingJson = liveSettings.bookmarkedMomentsJson,
                                        profileId = activeProfileId,
                                        tmdbId = catalog.tmdbId,
                                        titleSnapshot = catalog.title,
                                        rawTimestamp = timestampDraft.ifBlank { "00:00" },
                                        quoteOrSceneNote = momentNoteDraft
                                    )
                                    settingsStore.setBookmarkedMomentsJson(next)
                                    timestampDraft = ""
                                    momentNoteDraft = ""
                                }
                            }
                        }
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Bookmark Moment")
                    }
                }

                projectMoments.forEach { m ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "[${m.timestampLabel}] ${m.quoteOrSceneNote}",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        val next = ComicChecklistAndZineEngine.encodeDeletedSceneMoment(
                                            liveSettings.bookmarkedMomentsJson,
                                            m.momentId
                                        )
                                        settingsStore.setBookmarkedMomentsJson(next)
                                    }
                                },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete Moment", modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }

                HorizontalDivider()

                // Rich Markdown Review Journal (`>!Spoiler!<` & `#Theme` Filtering)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Default.EditNote,
                        contentDescription = null,
                        tint = YggdrasilEmerald,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = "Dated Review Journal (use >!spoiler!< & #Theme tags)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = YggdrasilEmerald
                    )
                }
                OutlinedTextField(
                    value = journalDraft,
                    onValueChange = { journalDraft = it },
                    placeholder = {
                        Text("Write review... Wrap twists in >!spoiler!< and tag #Multiverse #PracticalEffects")
                    },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("#Incursion", "#StreetLevel", "#PeakScore", ">!Spoiler!<").forEach { quickToken ->
                            TextButton(
                                onClick = {
                                    journalDraft = if (journalDraft.isBlank()) quickToken else "$journalDraft $quickToken"
                                },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                            ) {
                                Text(quickToken, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    FilledTonalButton(
                        onClick = {
                            if (journalDraft.isNotBlank()) {
                                scope.launch {
                                    val next = ComicChecklistAndZineEngine.encodeAddedJournalEntry(
                                        existingJson = liveSettings.reviewJournalEntriesJson,
                                        profileId = activeProfileId,
                                        tmdbId = catalog.tmdbId,
                                        titleSnapshot = catalog.title,
                                        markdownBody = journalDraft,
                                        starRatingSnapshot = currentRatingSnapshot
                                    )
                                    settingsStore.setReviewJournalEntriesJson(next)
                                    journalDraft = ""
                                }
                            }
                        },
                        enabled = journalDraft.isNotBlank()
                    ) {
                        Text("Log Review")
                    }
                }

                projectJournals.forEach { entry ->
                    JournalEntryCardItem(
                        entry = entry,
                        onDelete = {
                            scope.launch {
                                val next = ComicChecklistAndZineEngine.encodeDeletedJournalEntry(
                                    liveSettings.reviewJournalEntriesJson,
                                    entry.entryId
                                )
                                settingsStore.setReviewJournalEntriesJson(next)
                            }
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JournalEntryCardItem(
    entry: ReviewJournalEntry,
    showTitleHeader: Boolean = false,
    onSelectTheme: ((String) -> Unit)? = null,
    onDelete: (() -> Unit)? = null
) {
    val segments = remember(entry.markdownBody) {
        ComicChecklistAndZineEngine.parseSpoilerSegments(entry.markdownBody)
    }
    var revealSpoilers by remember(entry.entryId) { mutableStateOf(false) }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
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
                val starStr = entry.starRatingSnapshot?.let { String.format(Locale.US, " • %.1f★", it) }.orEmpty()
                val header = if (showTitleHeader) {
                    "${entry.titleSnapshot} • ${entry.loggedDateIso}$starStr"
                } else {
                    "${entry.loggedDateIso}$starStr"
                }
                Text(
                    text = header,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                if (segments.any { it.isSpoiler }) {
                    TextButton(
                        onClick = { revealSpoilers = !revealSpoilers },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                    ) {
                        Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (revealSpoilers) "Hide Spoiler" else "Reveal Spoiler", style = MaterialTheme.typography.labelSmall)
                    }
                }
                if (onDelete != null) {
                    IconButton(onClick = onDelete, modifier = Modifier.size(22.dp)) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete Review", modifier = Modifier.size(14.dp))
                    }
                }
            }

            val rendered = buildString {
                for (seg in segments) {
                    if (seg.isSpoiler && !revealSpoilers) {
                        append(" [SPOILER SHIELDED — TAP REVEAL] ")
                    } else {
                        append(seg.text)
                    }
                }
            }
            Text(
                text = rendered.trim(),
                style = MaterialTheme.typography.bodySmall
            )

            if (entry.extractedThemes.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    entry.extractedThemes.forEach { tag ->
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(6.dp),
                            modifier = if (onSelectTheme != null) {
                                Modifier.clickable { onSelectTheme(tag) }
                            } else Modifier
                        ) {
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Wave19ComicChecklistAndAdaptationSection(
    catalog: MediaCatalogEntity,
    isEntryWatched: Boolean,
    comicPointer: ComicSourcePointer,
    spoilerShieldLevel: SpoilerShieldLevel,
    activeProfileId: String,
    liveSettings: AppSettingsSnapshot,
    settingsStore: AppSettingsDataStore
) {
    val scope = rememberCoroutineScope()
    val issues = remember(catalog.tmdbId, comicPointer) {
        ComicChecklistAndZineEngine.parseTrackableComicIssues(catalog.tmdbId, comicPointer)
    }
    val readSet = remember(liveSettings.readComicIssuesJson, activeProfileId) {
        ComicChecklistAndZineEngine.readIssuesForProfile(liveSettings.readComicIssuesJson, activeProfileId)
    }
    val readCountHere = issues.count { it.issueKey in readSet }

    val dossier = remember(catalog.tmdbId, comicPointer) {
        ComicChecklistAndZineEngine.adaptationDossierFor(catalog, comicPointer)
    }
    val autoRevealDossier = !dossier.containsLateArcSpoilers ||
        spoilerShieldLevel.shouldRevealTwistOrCameo(isEntryWatched)
    var manualRevealDossier by remember(catalog.tmdbId) { mutableStateOf(false) }
    var expandDossier by remember(catalog.tmdbId) { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HorizontalDivider()
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "📚 Source-Run Issue Checklist",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.secondary
            )
            Text(
                text = "$readCountHere / ${issues.size} Read",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (readCountHere == issues.size) YggdrasilEmerald else MaterialTheme.colorScheme.primary
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            issues.forEach { issue ->
                val isRead = issue.issueKey in readSet
                FilterChip(
                    selected = isRead,
                    onClick = {
                        scope.launch {
                            val next = ComicChecklistAndZineEngine.encodeToggledComicIssue(
                                existingJson = liveSettings.readComicIssuesJson,
                                profileId = activeProfileId,
                                issueKey = issue.issueKey
                            )
                            settingsStore.setReadComicIssuesJson(next)
                        }
                    },
                    leadingIcon = if (isRead) {
                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(13.dp)) }
                    } else null,
                    label = {
                        Text(issue.displayLabel, style = MaterialTheme.typography.labelSmall)
                    }
                )
            }
        }

        // Wave 19 #2: "Page to Screen" Adaptation Fidelity & Divergence Dossier
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    1.dp,
                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f),
                    RoundedCornerShape(10.dp)
                )
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { expandDossier = !expandDossier },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Default.CompareArrows,
                            contentDescription = null,
                            tint = SacredAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(
                                text = "Page-to-Screen Adaptation Dossier",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${dossier.fidelityPercent}% Comic Fidelity • ${dossier.verdictBadge}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SacredAmber
                            )
                        }
                    }
                    Text(
                        text = if (expandDossier) "Hide" else "Compare",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                if (expandDossier) {
                    if (!autoRevealDossier && !manualRevealDossier) {
                        Button(
                            onClick = { manualRevealDossier = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("🛡️ Reveal Adaptation Divergences (Spoiler Guard)")
                        }
                    } else {
                        Text(
                            text = "✓ Faithful to Marvel Comics:",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = YggdrasilEmerald
                        )
                        dossier.faithfulElements.forEach { f ->
                            Text(
                                text = "• $f",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Text(
                            text = "⚡ Screen Continuity Divergences:",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = SacredAmber
                        )
                        dossier.screenDivergences.forEach { d ->
                            Text(
                                text = "• $d",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }
    }
}
