package com.multiverse.continuity.ui.stats

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import com.multiverse.continuity.data.preferences.AppSettingsDataStore
import com.multiverse.continuity.data.preferences.AppSettingsSnapshot
import com.multiverse.continuity.domain.continuity.ReleaseRadarAndStubEngine
import com.multiverse.continuity.domain.lore.ComicChecklistAndZineEngine
import com.multiverse.continuity.ui.theme.SacredAmber
import com.multiverse.continuity.ui.theme.YggdrasilEmerald
import com.multiverse.continuity.ui.timeline.JournalEntryCardItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Wave 19 (`v8.4.0`) Hub Card inside `StatsDashboardScreen` (`Watch Diary` tab):
 * - Printable Personal Continuity Zine / Typeset PDF Book Exporter (`PdfDocument`)
 * - Global Hall of Bookmarked Scene Moments & Quotes Search
 * - Global `#Theme` Filtered Markdown Review Journal
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DiaryZineAndMomentsCard(
    activeEntries: List<TimelineEntryRelation>,
    activeProfileId: String,
    activeProfileName: String,
    onOpenWatchLog: ((TimelineEntryRelation) -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settingsStore = remember(context) { AppSettingsDataStore(context.applicationContext) }
    val liveSettings by settingsStore.settingsFlow.collectAsStateWithLifecycle(
        initialValue = AppSettingsSnapshot()
    )

    val byId = remember(activeEntries) { activeEntries.associateBy { it.catalog.tmdbId } }
    var momentQuery by remember { mutableStateOf("") }
    var selectedTheme by remember { mutableStateOf<String?>(null) }
    var exportStatus by remember { mutableStateOf<String?>(null) }

    val readComicCount = remember(liveSettings.readComicIssuesJson, activeProfileId) {
        ComicChecklistAndZineEngine.readIssuesForProfile(
            liveSettings.readComicIssuesJson,
            activeProfileId
        ).size
    }
    val commentaryCount = remember(liveSettings.watchedCommentaryIdsCsv, activeProfileId) {
        ComicChecklistAndZineEngine.watchedCommentaryCountForProfile(
            liveSettings.watchedCommentaryIdsCsv,
            activeProfileId
        )
    }
    val allThemes = remember(liveSettings.reviewJournalEntriesJson, activeProfileId) {
        ComicChecklistAndZineEngine.allThemesForProfile(
            liveSettings.reviewJournalEntriesJson,
            activeProfileId
        )
    }
    val filteredJournals = remember(liveSettings.reviewJournalEntriesJson, activeProfileId, selectedTheme) {
        ComicChecklistAndZineEngine.journalEntriesForProfile(
            rawJson = liveSettings.reviewJournalEntriesJson,
            profileId = activeProfileId,
            themeFilter = selectedTheme
        )
    }
    val filteredMoments = remember(liveSettings.bookmarkedMomentsJson, activeProfileId, momentQuery) {
        ComicChecklistAndZineEngine.momentsForProfile(
            rawJson = liveSettings.bookmarkedMomentsJson,
            profileId = activeProfileId,
            searchQuery = momentQuery
        )
    }
    val allMomentsTotal = remember(liveSettings.bookmarkedMomentsJson, activeProfileId) {
        ComicChecklistAndZineEngine.momentsForProfile(
            rawJson = liveSettings.bookmarkedMomentsJson,
            profileId = activeProfileId
        ).size
    }
    val profileTicketStubs = remember(liveSettings.ticketStubMemoriesJson, activeProfileId) {
        ReleaseRadarAndStubEngine.ticketStubsForProfile(
            liveSettings.ticketStubMemoriesJson,
            activeProfileId
        )
    }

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
                    imageVector = Icons.Default.MenuBook,
                    contentDescription = null,
                    tint = SacredAmber
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "Personal Continuity Zine, Journals & Hall of Moments",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "$readComicCount Comic Issues Read • $commentaryCount Commentaries • $allMomentsTotal Moments",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Button(
                onClick = {
                    scope.launch {
                        val pages = sharePersonalContinuityZinePdf(
                            context = context,
                            profileName = activeProfileName,
                            activeEntries = activeEntries,
                            liveSettings = liveSettings,
                            activeProfileId = activeProfileId,
                            ticketStubsCountList = profileTicketStubs
                        )
                        exportStatus = "Generated $pages-page typeset Personal Continuity Zine PDF!"
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("📖 Export Printable Continuity Zine Book (.pdf)")
            }

            exportStatus?.let { status ->
                Text(
                    text = status,
                    style = MaterialTheme.typography.labelSmall,
                    color = YggdrasilEmerald
                )
            }

            // Hall of Bookmarked Scene Moments
            if (allMomentsTotal > 0) {
                HorizontalDivider()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Bookmark,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Hall of Moments ($allMomentsTotal timestamped scenes & quotes)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                OutlinedTextField(
                    value = momentQuery,
                    onValueChange = { momentQuery = it },
                    placeholder = { Text("Search timestamps, quotes, or titles...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                filteredMoments.take(6).forEach { m ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = onOpenWatchLog != null && m.tmdbId in byId) {
                                byId[m.tmdbId]?.let { onOpenWatchLog?.invoke(it) }
                            }
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "[${m.timestampLabel}] ${m.titleSnapshot}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = SacredAmber
                            )
                            Text(
                                text = "\"${m.quoteOrSceneNote}\"",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }

            // Global #Theme Review Journal Explorer
            if (filteredJournals.isNotEmpty() || selectedTheme != null) {
                HorizontalDivider()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.EditNote,
                        contentDescription = null,
                        tint = YggdrasilEmerald,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Critical Review Journal (${filteredJournals.size})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (allThemes.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FilterChip(
                            selected = selectedTheme == null,
                            onClick = { selectedTheme = null },
                            label = { Text("All Themes", style = MaterialTheme.typography.labelSmall) }
                        )
                        allThemes.forEach { tag ->
                            val isSel = selectedTheme.equals(tag, ignoreCase = true)
                            FilterChip(
                                selected = isSel,
                                onClick = { selectedTheme = if (isSel) null else tag },
                                label = { Text(tag, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
                filteredJournals.take(6).forEach { j ->
                    JournalEntryCardItem(
                        entry = j,
                        showTitleHeader = true,
                        onSelectTheme = { tag ->
                            selectedTheme = if (selectedTheme.equals(tag, ignoreCase = true)) null else tag
                        }
                    )
                }
            }
        }
    }
}

private suspend fun sharePersonalContinuityZinePdf(
    context: Context,
    profileName: String,
    activeEntries: List<TimelineEntryRelation>,
    liveSettings: AppSettingsSnapshot,
    activeProfileId: String,
    ticketStubsCountList: List<com.multiverse.continuity.domain.continuity.TicketStubMemory>
): Int = withContext(Dispatchers.IO) {
    val dir = File(context.cacheDir, "updates").apply { mkdirs() }
    val file = File(dir, "multiverse_personal_continuity_zine.pdf")
    val journals = ComicChecklistAndZineEngine.journalEntriesForProfile(
        rawJson = liveSettings.reviewJournalEntriesJson,
        profileId = activeProfileId
    )
    val moments = ComicChecklistAndZineEngine.momentsForProfile(
        rawJson = liveSettings.bookmarkedMomentsJson,
        profileId = activeProfileId
    )
    val readIssuesCount = ComicChecklistAndZineEngine.readIssuesForProfile(
        rawJson = liveSettings.readComicIssuesJson,
        profileId = activeProfileId
    ).size
    val commentaryCount = ComicChecklistAndZineEngine.watchedCommentaryCountForProfile(
        csv = liveSettings.watchedCommentaryIdsCsv,
        profileId = activeProfileId
    )

    val pageCount = ComicChecklistAndZineEngine.exportPersonalContinuityZinePdf(
        outputFile = file,
        profileName = profileName,
        activeEntries = activeEntries,
        journalEntries = journals,
        moments = moments,
        readComicIssuesCount = readIssuesCount,
        watchedCommentaryCount = commentaryCount,
        ticketStubs = ticketStubsCountList
    )
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(
            Intent.EXTRA_TEXT,
            "My Marvel Multiverse Personal Continuity Zine ($profileName • $pageCount pages)"
        )
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    withContext(Dispatchers.Main) {
        context.startActivity(
            Intent.createChooser(shareIntent, "Export Personal Continuity Zine (.pdf)")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
    pageCount
}
