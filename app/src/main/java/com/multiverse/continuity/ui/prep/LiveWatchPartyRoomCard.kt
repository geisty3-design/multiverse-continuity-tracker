package com.multiverse.continuity.ui.prep

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.multiverse.continuity.core.qr.ScannableQrCodeCanvas
import com.multiverse.continuity.data.local.entity.MediaCatalogEntity
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import com.multiverse.continuity.data.preferences.AppSettingsDataStore
import com.multiverse.continuity.data.preferences.AppSettingsSnapshot
import com.multiverse.continuity.domain.continuity.BingoBoardState
import com.multiverse.continuity.domain.continuity.GroupRatingConsensus
import com.multiverse.continuity.domain.continuity.WatchPartyAndBingoEngine
import com.multiverse.continuity.domain.continuity.WatchPartyRoomSession
import com.multiverse.continuity.ui.theme.SacredAmber
import com.multiverse.continuity.ui.theme.YggdrasilEmerald
import com.multiverse.continuity.wear.WearSyncBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.math.roundToInt

private enum class WatchPartyRoomSubTab(val label: String) {
    ROOM_VOTES("Votes & Reveal"),
    BINGO("5×5 Bingo"),
    TRIVIA_TIMER("Trivia & Bell"),
    TASTE_MATCH("Taste %")
}

/**
 * Wave 18 (`v8.3.0`): Live Local Watch-Party Room, Simultaneous Rating Reveal,
 * Era-Aware `5×5` Marvel Trope Bingo, Intermission Wrist Bell, Couch Trivia Duel,
 * Linked Co-Watcher Taste-Match `%` Analytics, and `1080×1920` Story Recap Poster.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LiveWatchPartyRoomCard(
    activeEntries: List<TimelineEntryRelation>,
    activeProfileName: String,
    defaultFeature: MediaCatalogEntity?,
    secondFeatureCandidate: MediaCatalogEntity? = null
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val settingsStore = remember(context) { AppSettingsDataStore(context.applicationContext) }
    val liveSettings by settingsStore.settingsFlow.collectAsStateWithLifecycle(
        initialValue = AppSettingsSnapshot()
    )

    val persistedRoom = remember(liveSettings.activeWatchPartyRoomJson) {
        WatchPartyAndBingoEngine.decodeSessionJson(liveSettings.activeWatchPartyRoomJson)
    }

    var subTab by remember { mutableStateOf(WatchPartyRoomSubTab.ROOM_VOTES) }
    var joinCodeInput by remember { mutableStateOf("") }
    var guestNameInput by remember { mutableStateOf("") }
    var activeVoterId by remember { mutableStateOf("host") }
    var draftVoteStars by remember { mutableFloatStateOf(4.5f) }
    var showRoomQr by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    // Trivia state
    var triviaIndex by remember { mutableIntStateOf(0) }
    var selectedOptionIdx by remember { mutableStateOf<Int?>(null) }

    // Live intermission countdown ticker
    var nowEpochMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(persistedRoom?.intermissionEndEpochMs) {
        val targetEnd = persistedRoom?.intermissionEndEpochMs ?: return@LaunchedEffect
        var firedAlert = false
        while (true) {
            val current = System.currentTimeMillis()
            nowEpochMs = current
            if (!firedAlert && current >= targetEnd) {
                firedAlert = true
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                statusBanner = "🔔 Intermission complete! Starting ${persistedRoom.secondFeatureTitle ?: "Feature #2"}!"
            }
            if (current > targetEnd + 5_000L) break
            delay(1_000L)
        }
    }

    fun persistSession(next: WatchPartyRoomSession?) {
        scope.launch {
            settingsStore.setActiveWatchPartyRoomJson(
                next?.let { WatchPartyAndBingoEngine.encodeSessionJson(it) }.orEmpty()
            )
        }
    }

    val watchedIds = remember(activeEntries) {
        activeEntries.filter { it.isWatched }.map { it.catalog.tmdbId }
    }

    val tasteMatches = remember(activeEntries, persistedRoom) {
        WatchPartyAndBingoEngine.computeCoWatcherTasteMatchAnalytics(activeEntries, persistedRoom)
    }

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
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Default.Group,
                        contentDescription = null,
                        tint = SacredAmber
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Live Local Watch-Party Room",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = persistedRoom?.let {
                                "Room ${it.roomCode} • ${it.featuredTitle} • ${it.participants.size} on couch"
                            } ?: "Zero-Account QR Room • Blind Rating Reveal • 5×5 Trope Bingo",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (persistedRoom != null) {
                    TextButton(onClick = { persistSession(null) }) {
                        Text("End Room", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            statusBanner?.let { msg ->
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            if (persistedRoom == null) {
                val hostFeature = defaultFeature ?: activeEntries.firstOrNull()?.catalog
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            if (hostFeature != null) {
                                val created = WatchPartyAndBingoEngine.createNewRoom(
                                    hostName = activeProfileName,
                                    featured = hostFeature,
                                    hostWatchedIds = watchedIds,
                                    secondFeature = secondFeatureCandidate
                                )
                                persistSession(created)
                                statusBanner = "Hosted Room ${created.roomCode} for ${created.featuredTitle}!"
                            }
                        },
                        enabled = hostFeature != null,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "🍿 Host Room (${hostFeature?.title?.take(18) ?: "Pick Title"})",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = joinCodeInput,
                        onValueChange = { joinCodeInput = it },
                        placeholder = { Text("Paste MWP1: Watch-Party QR code...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    FilledTonalButton(
                        onClick = {
                            val decoded = WatchPartyAndBingoEngine.decodeWatchPartyInviteCode(joinCodeInput)
                            if (decoded != null) {
                                val joined = WatchPartyAndBingoEngine.addGuestParticipant(
                                    session = decoded,
                                    guestName = activeProfileName,
                                    guestWatchedIds = watchedIds
                                )
                                persistSession(joined)
                                joinCodeInput = ""
                                statusBanner = "Joined Room ${joined.roomCode} (${joined.featuredTitle})!"
                            } else {
                                statusBanner = "Invalid MWP1: Watch-Party code."
                            }
                        },
                        enabled = joinCodeInput.isNotBlank()
                    ) {
                        Text("Join")
                    }
                }

                if (tasteMatches.isNotEmpty()) {
                    HorizontalDivider()
                    Text(
                        text = "Linked Co-Watcher Taste-Match % (${tasteMatches.size})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    tasteMatches.take(3).forEach { tm ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "👥 ${tm.partnerLabel} (${tm.sharedTitlesCount} logged together)",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                text = "${tm.tasteMatchPercent}% Match",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = YggdrasilEmerald
                            )
                        }
                    }
                }
            } else {
                val room = persistedRoom
                val featuredCatalog = remember(room.featuredTmdbId, activeEntries) {
                    activeEntries.firstOrNull { it.catalog.tmdbId == room.featuredTmdbId }?.catalog
                }
                val consensus = remember(room) {
                    WatchPartyAndBingoEngine.computeGroupRatingConsensus(room)
                }
                val bingoBoard = remember(featuredCatalog, room.bingoSeed, room.markedBingoIndices) {
                    WatchPartyAndBingoEngine.buildBingoBoard(
                        catalog = featuredCatalog,
                        seed = room.bingoSeed,
                        markedIndices = room.markedBingoIndices
                    )
                }
                val inviteCode = remember(room) {
                    WatchPartyAndBingoEngine.encodeWatchPartyInviteCode(room)
                }

                // QR & Share Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AssistChip(
                        onClick = { showRoomQr = !showRoomQr },
                        leadingIcon = {
                            Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(15.dp))
                        },
                        label = { Text(if (showRoomQr) "Hide Room QR" else "Room QR (${room.roomCode})") }
                    )
                    AssistChip(
                        onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("Watch Party Code", inviteCode))
                            statusBanner = "Copied MWP1: room sync token!"
                        },
                        leadingIcon = {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                        },
                        label = { Text("Copy MWP1") }
                    )
                    AssistChip(
                        onClick = {
                            scope.launch {
                                shareMovieNightRecapPoster(
                                    context = context,
                                    session = room,
                                    consensus = consensus,
                                    bingoBoard = bingoBoard
                                )
                            }
                        },
                        leadingIcon = {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(14.dp))
                        },
                        label = { Text("1080×1920 Recap Story") }
                    )
                }

                if (showRoomQr) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ScannableQrCodeCanvas(
                                payload = inviteCode,
                                modifier = Modifier.size(104.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Scan to Sync Room ${room.roomCode}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Syncs featured title, Bingo card seed (#${room.bingoSeed}), and spoiler-safe couch trivia!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    WatchPartyRoomSubTab.entries.forEachIndexed { idx, tab ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = WatchPartyRoomSubTab.entries.size),
                            selected = subTab == tab,
                            onClick = { subTab = tab },
                            icon = {},
                            label = {
                                Text(tab.label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            }
                        )
                    }
                }

                when (subTab) {
                    WatchPartyRoomSubTab.ROOM_VOTES -> {
                        // Add couch guest quick input
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = guestNameInput,
                                onValueChange = { guestNameInput = it },
                                placeholder = { Text("Add couch co-watcher (e.g. Alex, Sam)...") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            FilledTonalButton(
                                onClick = {
                                    val updated = WatchPartyAndBingoEngine.addGuestParticipant(
                                        session = room,
                                        guestName = guestNameInput
                                    )
                                    persistSession(updated)
                                    guestNameInput = ""
                                },
                                enabled = guestNameInput.isNotBlank()
                            ) {
                                Text("+ Guest")
                            }
                        }

                        // Voter Selector & Blind Vote Lock-In
                        Text(
                            text = "1. Select Voter & Lock Secret Rating (0.5★ – 5.0★):",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            room.participants.forEach { p ->
                                val isSel = activeVoterId == p.participantId
                                val badge = when {
                                    p.lockedBlindRating == null -> "○"
                                    room.ratingsRevealed -> String.format(Locale.US, "%.1f★", p.lockedBlindRating)
                                    else -> "🔒"
                                }
                                FilterChip(
                                    selected = isSel,
                                    onClick = {
                                        activeVoterId = p.participantId
                                        p.lockedBlindRating?.let { draftVoteStars = it }
                                    },
                                    label = {
                                        Text("${p.displayName} $badge", style = MaterialTheme.typography.labelSmall)
                                    }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Slider(
                                value = draftVoteStars,
                                onValueChange = {
                                    draftVoteStars = ((it * 2f).roundToInt() / 2f).coerceIn(0.5f, 5.0f)
                                },
                                valueRange = 0.5f..5.0f,
                                steps = 8,
                                modifier = Modifier.weight(1f)
                            )
                            FilledTonalButton(
                                onClick = {
                                    val locked = WatchPartyAndBingoEngine.lockParticipantBlindVote(
                                        session = room,
                                        participantId = activeVoterId,
                                        stars = draftVoteStars
                                    )
                                    persistSession(locked)
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    statusBanner = "🔒 Locked blind vote for ${room.participants.firstOrNull { it.participantId == activeVoterId }?.displayName ?: "voter"}!"
                                }
                            ) {
                                Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (room.ratingsRevealed) {
                                        String.format(Locale.US, "Save %.1f★", draftVoteStars)
                                    } else {
                                        "Lock Blind"
                                    }
                                )
                            }
                        }

                        // Simultaneous Reveal Button & Consensus Card
                        val lockedCount = room.participants.count { it.lockedBlindRating != null }
                        Button(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                persistSession(room.copy(ratingsRevealed = !room.ratingsRevealed))
                            },
                            enabled = lockedCount > 0,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (room.ratingsRevealed) {
                                    "Hide Votes Again (Re-Lock)"
                                } else {
                                    "✨ Simultaneous Rating Reveal ($lockedCount/${room.participants.size} Locked)"
                                }
                            )
                        }

                        if (room.ratingsRevealed && consensus.totalVoters > 0) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "${String.format(Locale.US, "%.2f", consensus.averageStars)} ★ Group Consensus • ${consensus.consensusAwardTitle}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    room.participants.filter { it.lockedBlindRating != null }.forEach { p ->
                                        Text(
                                            text = "• ${p.displayName}: ${String.format(Locale.US, "%.1f ★", p.lockedBlindRating)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }
                        }
                    }

                    WatchPartyRoomSubTab.BINGO -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "🎯 ${bingoBoard.archetype.displayLabel}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = SacredAmber
                                )
                                Text(
                                    text = if (bingoBoard.hasBingo) {
                                        "🏆 BINGO! (${bingoBoard.winningLines.size} winning line${if (bingoBoard.winningLines.size == 1) "" else "s"})!"
                                    } else {
                                        "Tap squares as tropes & Easter eggs happen (${bingoBoard.squares.count { it.isMarked }}/25)"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (bingoBoard.hasBingo) YggdrasilEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(
                                onClick = {
                                    persistSession(
                                        room.copy(
                                            bingoSeed = room.bingoSeed + 1,
                                            markedBingoIndices = listOf(12),
                                            bingoWinnerName = null
                                        )
                                    )
                                }
                            ) {
                                Icon(Icons.Default.Casino, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("New Card", style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        // 5x5 Interactive Bingo Grid
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            for (row in 0..4) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    for (col in 0..4) {
                                        val sq = bingoBoard.squares[row * 5 + col]
                                        val inWinLine = bingoBoard.winningLines.any { sq.index in it }
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(62.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(
                                                    when {
                                                        inWinLine -> YggdrasilEmerald.copy(alpha = 0.28f)
                                                        sq.isMarked -> MaterialTheme.colorScheme.primaryContainer
                                                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                                    }
                                                )
                                                .border(
                                                    width = if (inWinLine) 1.8.dp else 1.dp,
                                                    color = when {
                                                        inWinLine -> YggdrasilEmerald
                                                        sq.isMarked -> MaterialTheme.colorScheme.primary
                                                        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                                    },
                                                    shape = RoundedCornerShape(8.dp)
                                                )
                                                .clickable(enabled = !sq.isFreeCenter) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    persistSession(WatchPartyAndBingoEngine.toggleBingoSquare(room, sq.index))
                                                }
                                                .padding(3.dp)
                                        ) {
                                            Text(
                                                text = sq.text,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (sq.isMarked) FontWeight.Bold else FontWeight.Normal,
                                                textAlign = TextAlign.Center,
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    WatchPartyRoomSubTab.TRIVIA_TIMER -> {
                        // 1. Double-Feature Intermission Timer & Pixel Watch 4 Wrist Bell
                        val remSeconds = room.intermissionEndEpochMs?.let { ((it - nowEpochMs) / 1000L).coerceAtLeast(0L) }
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
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Default.NotificationsActive,
                                            contentDescription = null,
                                            tint = SacredAmber,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Double-Feature Intermission & Wrist Bell",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    if (remSeconds != null && remSeconds > 0L) {
                                        Text(
                                            text = WatchPartyAndBingoEngine.formatIntermissionCountdown(remSeconds),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = SacredAmber
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(5, 10, 15).forEach { mins ->
                                        FilledTonalButton(
                                            onClick = {
                                                val endEpoch = System.currentTimeMillis() + mins * 60_000L
                                                persistSession(
                                                    room.copy(
                                                        intermissionDurationMinutes = mins,
                                                        intermissionEndEpochMs = endEpoch
                                                    )
                                                )
                                                // Sync countdown bell to Pixel Watch 4 via WearSyncBridge!
                                                WearSyncBridge.startTheaterSession(
                                                    context = context,
                                                    scope = scope,
                                                    tmdbId = room.secondFeatureTmdbId ?: room.featuredTmdbId,
                                                    title = "Intermission → ${room.secondFeatureTitle ?: room.featuredTitle}",
                                                    runtimeMinutes = mins,
                                                    postCreditsCount = 1,
                                                    postCreditsHint = "Intermission ending — return to living room for Feature #2!"
                                                )
                                                statusBanner = "⏱️ Started ${mins}m intermission countdown + Pixel Watch 4 wrist bell!"
                                            },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("${mins}m Bell", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    if (remSeconds != null) {
                                        OutlinedButton(
                                            onClick = {
                                                persistSession(room.copy(intermissionEndEpochMs = null))
                                                WearSyncBridge.clearTheaterSession(context, scope)
                                            },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text("Clear", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }

                        // 2. Multiplayer Couch "Trial of The Watcher" Trivia Duel
                        val commonIds = remember(room, activeEntries) {
                            WatchPartyAndBingoEngine.computeCommonWatchedIntersection(room, activeEntries)
                        }
                        val questions = remember(activeEntries, commonIds, room.bingoSeed) {
                            WatchPartyAndBingoEngine.generateSpoilerSafeRoomTrivia(
                                allEntries = activeEntries,
                                commonWatchedIds = commonIds,
                                roomSeed = room.bingoSeed,
                                questionCount = 10
                            )
                        }
                        val currentQ = questions.getOrNull(triviaIndex.coerceIn(0, (questions.size - 1).coerceAtLeast(0)))
                        if (currentQ != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "👁️ Couch Trivia Duel (Q${triviaIndex + 1}/${questions.size} • Spoiler-Safe across ${commonIds.size} shared watched titles)",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = currentQ.prompt,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    currentQ.options.forEachIndexed { optIdx, optText ->
                                        val isChosen = selectedOptionIdx == optIdx
                                        val isCorrect = optIdx == currentQ.correctIndex
                                        val revealed = selectedOptionIdx != null
                                        OutlinedButton(
                                            onClick = {
                                                if (selectedOptionIdx == null) {
                                                    selectedOptionIdx = optIdx
                                                    if (isCorrect) {
                                                        val updatedPlayers = room.participants.map { p ->
                                                            if (p.participantId == activeVoterId) {
                                                                p.copy(triviaScore = p.triviaScore + 100)
                                                            } else p
                                                        }
                                                        persistSession(room.copy(participants = updatedPlayers))
                                                    }
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            val prefix = when {
                                                !revealed -> ""
                                                isCorrect -> "✓ "
                                                isChosen -> "✗ "
                                                else -> ""
                                            }
                                            Text(prefix + optText, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                    if (selectedOptionIdx != null) {
                                        Text(
                                            text = currentQ.explanation,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = YggdrasilEmerald
                                        )
                                        FilledTonalButton(
                                            onClick = {
                                                selectedOptionIdx = null
                                                triviaIndex = (triviaIndex + 1) % questions.size
                                            },
                                            modifier = Modifier.align(Alignment.End)
                                        ) {
                                            Text("Next Question →")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    WatchPartyRoomSubTab.TASTE_MATCH -> {
                        Text(
                            text = "Linked Co-Watcher Profiles & Taste-Match %",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        if (tasteMatches.isEmpty()) {
                            Text(
                                text = "Tag co-watchers in your Watch Logs (e.g. Family, With Friends, or custom partner names) or add couch guests to see your historical rating agreement %!",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            tasteMatches.forEach { tm ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "👥 ${tm.partnerLabel}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            val favSuffix = tm.topSharedFavoriteTitle?.let { " • Top: $it" }.orEmpty()
                                            Text(
                                                text = "${tm.sharedTitlesCount} titles together$favSuffix",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = "${tm.tasteMatchPercent}% Match",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = YggdrasilEmerald
                                            )
                                            tm.averageJointRating?.let { avg ->
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        Icons.Default.Star,
                                                        contentDescription = null,
                                                        tint = SacredAmber,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Text(
                                                        text = String.format(Locale.US, " %.2f avg", avg),
                                                        style = MaterialTheme.typography.labelSmall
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
}

private suspend fun shareMovieNightRecapPoster(
    context: Context,
    session: WatchPartyRoomSession,
    consensus: GroupRatingConsensus,
    bingoBoard: BingoBoardState
) = withContext(Dispatchers.IO) {
    val bmp = WatchPartyAndBingoEngine.renderMovieNightRecapPosterBitmap(
        session = session,
        consensus = consensus,
        bingoBoard = bingoBoard
    )
    val dir = File(context.cacheDir, "updates").apply { mkdirs() }
    val file = File(dir, "multiverse_movie_night_recap.png")
    FileOutputStream(file).use { out ->
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
    }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(
            Intent.EXTRA_TEXT,
            "Marvel Multiverse Movie Night Recap (${session.featuredTitle} • Room ${session.roomCode})"
        )
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    withContext(Dispatchers.Main) {
        context.startActivity(
            Intent.createChooser(intent, "Share 1080×1920 Movie Night Recap Story")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
