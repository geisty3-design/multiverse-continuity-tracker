package com.multiverse.continuity.watch

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlusOne
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.roundToInt

private val WatchMarvelColors = darkColorScheme(
    primary = Color(0xFFFF5449),
    onPrimary = Color(0xFF410002),
    primaryContainer = Color(0xFF93000A),
    onPrimaryContainer = Color(0xFFFFDAD6),
    secondary = Color(0xFFFFB951),
    tertiary = Color(0xFF7AD0FF),
    background = Color.Black,
    surface = Color(0xFF141318),
    surfaceContainer = Color(0xFF1E1C24),
    onSurface = Color(0xFFE7E1E8),
    onSurfaceVariant = Color(0xFFCAC4CF)
)

class WatchMainActivity : ComponentActivity() {
    private var pendingTileAction by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WatchStateStore.ensureLoaded(applicationContext)
        pendingTileAction = intent?.getStringExtra("quickTileAction")
        setContent {
            MaterialTheme(colorScheme = WatchMarvelColors) {
                WatchCompanionApp(
                    quickTileAction = pendingTileAction,
                    onConsumeTileAction = { pendingTileAction = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        pendingTileAction = intent.getStringExtra("quickTileAction")
    }
}

@Composable
private fun WatchCompanionApp(
    quickTileAction: String?,
    onConsumeTileAction: () -> Unit
) {
    val context = LocalContext.current
    val snapshot by WatchStateStore.snapshot.collectAsStateWithLifecycle()
    val hapticEnabled by WatchStateStore.hapticEnabled.collectAsStateWithLifecycle()
    val pendingRateTarget by WatchStateStore.pendingRateTarget.collectAsStateWithLifecycle()
    val offlineJournal by WatchStateStore.offlineJournal.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    var statusBanner by remember { mutableStateOf<String?>(null) }
    var isBusy by remember { mutableStateOf(false) }
    var isUpdatingApk by remember { mutableStateOf(false) }
    var showOfflineQueue by remember { mutableStateOf(false) }
    var availableWatchRelease by remember { mutableStateOf<WatchReleaseCheck?>(null) }
    var stingersVerifiedToggle by remember(pendingRateTarget?.tmdbId) {
        mutableStateOf((pendingRateTarget?.stingerCount ?: 0) > 0)
    }
    var nowTickMs by remember { mutableStateOf(System.currentTimeMillis()) }

    LaunchedEffect(snapshot.hasActiveTheaterSession) {
        while (snapshot.hasActiveTheaterSession) {
            nowTickMs = System.currentTimeMillis()
            delay(15_000L)
        }
    }

    LaunchedEffect(Unit) {
        WatchStateStore.requestPhoneSync(context)
        availableWatchRelease = WatchWifiOtaUpdater.checkLatestWatchRelease()
    }

    LaunchedEffect(quickTileAction) {
        if (!quickTileAction.isNullOrBlank()) {
            when {
                quickTileAction == "advance" -> {
                    val delivered = WatchStateStore.advanceUpNextAndNotifyPhone(context)
                    statusBanner = if (delivered) "Tile: Synced to Phone" else "Tile: Queued Offline • Next Ready"
                }
                quickTileAction == "sync" -> {
                    val ok = WatchStateStore.requestPhoneSync(context)
                    statusBanner = if (ok) "Tile: Journal Flushed & Synced" else "Phone offline (${offlineJournal.size} queued)"
                }
                quickTileAction == "theater_extend" -> {
                    val ok = WatchStateStore.sendTheaterControlToPhone(context, "extend_5m")
                    statusBanner = if (ok) "+5m Trailer Buffer Added" else "+5m Saved on Wrist"
                }
                quickTileAction == "theater_complete" -> {
                    val ok = WatchStateStore.sendTheaterControlToPhone(
                        context = context,
                        action = "complete",
                        tmdbId = snapshot.theaterId
                    )
                    statusBanner = if (ok) "Logged & Theater Mode Closed" else "Logged Offline on Wrist"
                }
                quickTileAction.startsWith("open_prep:") -> {
                    val tmdbId = quickTileAction.removePrefix("open_prep:")
                    val ok = WatchStateStore.sendOpenPrepOnPhone(context, tmdbId)
                    statusBanner = if (ok) "Opened Prep Checklist on Phone" else "Phone offline"
                }
            }
            onConsumeTileAction()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Outer Pixel Watch 4 radial Multiverse completion arc
        val sweepAngle = (snapshot.progressPercent / 100f * 360f).coerceIn(0f, 360f)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(3.dp)
        ) {
            val stroke = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
            drawArc(
                color = Color(0xFF26232D),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = stroke
            )
            drawArc(
                color = if (snapshot.hasActiveTheaterSession) Color(0xFFFFB951) else Color(0xFFE23636),
                startAngle = -90f,
                sweepAngle = sweepAngle,
                useCenter = false,
                style = stroke
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                val profileHeader = buildString {
                    append("[${snapshot.profileBadge}] MULTIVERSE")
                    if (snapshot.streakDays > 0) append(" • 🔥${snapshot.streakDays}D")
                }
                Text(
                    text = profileHeader,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.1.sp,
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${snapshot.progressPercent.roundToInt()}% • ${snapshot.watchedCount}/${snapshot.totalCount}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (snapshot.cutPackTitle.isNotBlank()) {
                    Text(
                        text = "🎞️ ${snapshot.cutPackTitle}",
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.tertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (offlineJournal.isNotEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = Color(0xFF283C36),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                scope.launch {
                                    val flushed = WatchStateStore.requestPhoneSync(context)
                                    statusBanner = if (flushed) {
                                        "Replayed offline logs to Phone!"
                                    } else {
                                        "${offlineJournal.size} logs safe in wrist journal"
                                    }
                                }
                            }
                    ) {
                        Text(
                            text = "📝 ${offlineJournal.size} Queued Offline • Tap to Replay",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF5EEAD4),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Automatic Gold OTA Update Pill when a newer Watch release is detected on GitHub
            val watchRel = availableWatchRelease
            if (watchRel != null && watchRel.isNewer && watchRel.downloadUrl.isNotBlank()) {
                item {
                    Button(
                        onClick = {
                            if (isUpdatingApk) return@Button
                            scope.launch {
                                isUpdatingApk = true
                                statusBanner = "Downloading ${watchRel.tagName}..."
                                statusBanner = WatchWifiOtaUpdater.downloadAndInstallWatchApk(
                                    context = context,
                                    tag = watchRel.tagName,
                                    downloadUrl = watchRel.downloadUrl
                                )
                                isUpdatingApk = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFFFB951),
                            contentColor = Color(0xFF281800)
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.SystemUpdate,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isUpdatingApk) "Updating..." else "Update ${watchRel.tagName}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            // Wave 5 #1: Active In-Theater Dark-Auditorium Wrist Stinger Companion Card
            if (snapshot.hasActiveTheaterSession) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF3A1A08),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val remMin = (((snapshot.theaterEndMs - nowTickMs).coerceAtLeast(0L)) / 60_000L).toInt()
                            val offsetLabel = if (snapshot.theaterTrailerOffsetMin > 0) {
                                " (+${snapshot.theaterTrailerOffsetMin}m trl)"
                            } else {
                                ""
                            }
                            Text(
                                text = "IN-THEATER • ~${snapshot.theaterFinishClock}$offsetLabel",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = snapshot.theaterTitle,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (remMin > 2) {
                                    "${remMin}m left • ${snapshot.theaterStingerGuidance}"
                                } else if (remMin in 1..2) {
                                    "Credits in ~${remMin}m • ${snapshot.theaterStingerGuidance}"
                                } else {
                                    "Credits Rolling • ${snapshot.theaterStingerGuidance}"
                                },
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFFFDEA8),
                                textAlign = TextAlign.Center
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Button(
                                    onClick = {
                                        scope.launch {
                                            val ok = WatchStateStore.sendTheaterControlToPhone(context, "extend_5m")
                                            statusBanner = if (ok) "+5m Trailers Synced" else "+5m Applied Locally"
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5A2B11)),
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 3.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("+5m", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFFDEA8))
                                }
                                Button(
                                    onClick = {
                                        scope.launch {
                                            val ok = WatchStateStore.sendTheaterControlToPhone(
                                                context = context,
                                                action = "complete",
                                                tmdbId = snapshot.theaterId
                                            )
                                            statusBanner = if (ok) "Movie Logged!" else "Saved on Wrist"
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE23636)),
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 3.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("✓ Done", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        WatchStateStore.setTheaterHapticEnabled(context, !hapticEnabled)
                                        statusBanner = if (!hapticEnabled) "2m Credits Haptic Armed" else "Wrist Haptic Muted"
                                    },
                                    contentPadding = PaddingValues(horizontal = 3.dp, vertical = 2.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = if (hapticEnabled) "Haptic ON" else "Muted",
                                        fontSize = 8.5.sp,
                                        color = if (hapticEnabled) Color(0xFF7AD0FF) else Color(0xFFCAC4CF)
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        WatchStateStore.triggerTestStingerHaptic(context, snapshot.theaterStingers)
                                        statusBanner = "Pulsed ${snapshot.theaterStingers}x for Stingers"
                                    },
                                    contentPadding = PaddingValues(horizontal = 3.dp, vertical = 2.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Test Pulse", fontSize = 8.5.sp, color = Color(0xFFFFDEA8))
                                }
                            }
                        }
                    }
                }
            }

            // Wave 5 #3: Post-Watch 1-Tap Wrist Star Rating + Stinger Verification + Undo Prompt
            pendingRateTarget?.let { target ->
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF1F273B),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "QUICK RATE • ${target.title}",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            if (target.stingerCount > 0) {
                                Surface(
                                    shape = RoundedCornerShape(99.dp),
                                    color = if (stingersVerifiedToggle) Color(0xFF28483E) else Color(0xFF2A3142),
                                    modifier = Modifier.clickable { stingersVerifiedToggle = !stingersVerifiedToggle }
                                ) {
                                    Text(
                                        text = if (stingersVerifiedToggle) {
                                            "✓ Saw ${target.stingerCount} Stinger${if (target.stingerCount == 1) "" else "s"}"
                                        } else {
                                            "○ Mark ${target.stingerCount} Stinger${if (target.stingerCount == 1) "" else "s"} Seen"
                                        },
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (stingersVerifiedToggle) Color(0xFF5EEAD4) else Color(0xFFCAC4CF),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            listOf(
                                listOf(3.0f, 3.5f, 4.0f),
                                listOf(4.5f, 5.0f, 2.5f)
                            ).forEach { rowStars ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    rowStars.forEach { stars ->
                                        Button(
                                            onClick = {
                                                val verifyStingers = target.stingerCount > 0 && stingersVerifiedToggle
                                                scope.launch {
                                                    val ok = WatchStateStore.sendQuickRatingToPhone(
                                                        context = context,
                                                        tmdbId = target.tmdbId,
                                                        ratingFiveStar = stars,
                                                        stingersVerified = verifyStingers
                                                    )
                                                    statusBanner = if (ok) {
                                                        "Rated ${"%.1f".format(stars)}★!"
                                                    } else {
                                                        "Rated ${"%.1f".format(stars)}★ (Queued Offline)"
                                                    }
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (stars >= 4.5f) Color(0xFF394A73) else Color(0xFF2A3550)
                                            ),
                                            contentPadding = PaddingValues(horizontal = 2.dp, vertical = 3.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = "${"%.1f".format(stars)}★",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFFFFDEA8)
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            val ok = WatchStateStore.sendUndoWatchToPhone(context, target.tmdbId)
                                            statusBanner = if (ok) "Undid Watch on Phone" else "Undo Queued Offline"
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("↩ Undo", fontSize = 8.5.sp, color = Color(0xFFFFB4AB))
                                }
                                OutlinedButton(
                                    onClick = { WatchStateStore.setPendingRateTarget(context, null) },
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Skip", fontSize = 8.5.sp, color = Color(0xFFCAC4CF))
                                }
                            }
                        }
                    }
                }
            }

            // Up Next Card
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val badgeLine = buildString {
                            append(snapshot.upNextEarth)
                            snapshot.upNextYear?.let { append(" • $it") }
                        }
                        Text(
                            text = "UP NEXT • $badgeLine",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.tertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = snapshot.upNextTitle,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (snapshot.upNextEpRange.isNotBlank()) {
                            Text(
                                text = snapshot.upNextEpRange,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                        if (snapshot.upNextIsTv && snapshot.upNextTotalEps > 1) {
                            Text(
                                text = "Episode ${snapshot.upNextWatchedEps} / ${snapshot.upNextTotalEps}",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        } else if (snapshot.upNextStingers > 0) {
                            Text(
                                text = "${snapshot.upNextRuntimeMin}m • ${snapshot.upNextStingers} Stinger${if (snapshot.upNextStingers == 1) "" else "s"}",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }

                        if (snapshot.upNextId.isNotBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Button(
                                onClick = {
                                    if (isBusy) return@Button
                                    scope.launch {
                                        isBusy = true
                                        val delivered = WatchStateStore.advanceUpNextAndNotifyPhone(context)
                                        statusBanner = if (delivered) {
                                            "Synced to Phone"
                                        } else {
                                            "Logged Offline • Next Promoted!"
                                        }
                                        isBusy = false
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = if (snapshot.canAdvanceEpisode) {
                                        Icons.Default.PlusOne
                                    } else {
                                        Icons.Default.Check
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (snapshot.canAdvanceEpisode) {
                                        "+1 Ep (${snapshot.upNextWatchedEps + 1}/${snapshot.upNextTotalEps})"
                                    } else {
                                        "Mark Watched"
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            // Wave 5 #1: Start Dark-Theater Stinger Timer directly from Pixel Watch 4
                            if (!snapshot.upNextIsTv && !snapshot.hasActiveTheaterSession) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            scope.launch {
                                                val ok = WatchStateStore.sendTheaterControlToPhone(
                                                    context = context,
                                                    action = "start",
                                                    tmdbId = snapshot.upNextId,
                                                    trailerOffsetMin = 0
                                                )
                                                statusBanner = if (ok) "Theater Timer Armed" else "Phone offline"
                                            }
                                        },
                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("🎬 Start Now", fontSize = 8.5.sp, color = Color(0xFFFFDEA8))
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            scope.launch {
                                                val ok = WatchStateStore.sendTheaterControlToPhone(
                                                    context = context,
                                                    action = "start",
                                                    tmdbId = snapshot.upNextId,
                                                    trailerOffsetMin = 18
                                                )
                                                statusBanner = if (ok) "Theater +18m Trailers Armed" else "Phone offline"
                                            }
                                        },
                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("🎬 +18m Trl", fontSize = 8.5.sp, color = Color(0xFFFFDEA8))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            statusBanner?.let { msg ->
                item {
                    Text(
                        text = msg,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.tertiary,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Quick Sync Button
            item {
                OutlinedButton(
                    onClick = {
                        if (isBusy) return@OutlinedButton
                        scope.launch {
                            isBusy = true
                            val ok = WatchStateStore.requestPhoneSync(context)
                            statusBanner = if (ok) {
                                "Offline journal flushed & synced"
                            } else {
                                "Phone offline • ${snapshot.offlineQueue.size} items cached"
                            }
                            isBusy = false
                        }
                    },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Sync,
                        contentDescription = null,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (offlineJournal.isNotEmpty()) {
                            "Replay ${offlineJournal.size} & Sync"
                        } else {
                            "Sync with Phone"
                        },
                        fontSize = 11.sp
                    )
                }
            }

            // Major Wave 20 (#2): 15-Item True Standalone Pixel Watch 4 Offline Queue Deck
            if (snapshot.offlineQueue.isNotEmpty()) {
                item {
                    OutlinedButton(
                        onClick = { showOfflineQueue = !showOfflineQueue },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (showOfflineQueue) {
                                "▾ Hide Standalone Queue (${snapshot.offlineQueue.size})"
                            } else {
                                "▸ Standalone Queue (${snapshot.offlineQueue.size} Cached)"
                            },
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
                if (showOfflineQueue) {
                    items(snapshot.offlineQueue, key = { "oq_${it.tmdbId}" }) { qItem ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF1A1822),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = qItem.title,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${qItem.earth} • ${qItem.stingerGuidanceCompact}",
                                        fontSize = 8.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Button(
                                    onClick = {
                                        if (isBusy) return@Button
                                        scope.launch {
                                            isBusy = true
                                            val ok = WatchStateStore.advanceQueueItemAndNotifyPhone(
                                                context = context,
                                                targetTmdbId = qItem.tmdbId,
                                                targetTitle = qItem.title,
                                                targetStingers = qItem.stingers,
                                                stepEpisode = qItem.canAdvanceEpisode
                                            )
                                            statusBanner = if (ok) {
                                                "Logged ${qItem.title}!"
                                            } else {
                                                "Logged ${qItem.title} Offline!"
                                            }
                                            isBusy = false
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF394A73)
                                    ),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = if (qItem.canAdvanceEpisode) {
                                            "+1 (${qItem.watchedEps + 1}/${qItem.totalEps})"
                                        } else {
                                            "✓ Log"
                                        },
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFFFDEA8)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Upcoming Premieres Countdown & Prep Readiness Section
            if (snapshot.premieres.isNotEmpty()) {
                item {
                    Text(
                        text = "PREMIERE RADAR (TAP FOR PHONE PREP)",
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                items(snapshot.premieres, key = { "${it.tmdbId}_${it.title}_${it.date}" }) { item ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF17161D),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (item.tmdbId.isNotBlank()) {
                                    scope.launch {
                                        val ok = WatchStateStore.sendOpenPrepOnPhone(context, item.tmdbId)
                                        statusBanner = if (ok) {
                                            "Opened ${item.title} Prep on Phone"
                                        } else {
                                            "Phone offline"
                                        }
                                    }
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${item.date} • Prep ${item.prereqReadyPct}%",
                                    fontSize = 9.sp,
                                    color = if (item.prereqReadyPct >= 100) Color(0xFF5EEAD4) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (item.daysRemaining == 0L) "TODAY" else "${item.daysRemaining}d",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }

            // Direct Watch Wi-Fi GitHub OTA Self-Updater
            item {
                OutlinedButton(
                    onClick = {
                        if (isUpdatingApk) return@OutlinedButton
                        scope.launch {
                            isUpdatingApk = true
                            statusBanner = "Checking GitHub Watch OTA..."
                            val check = WatchWifiOtaUpdater.checkLatestWatchRelease()
                            availableWatchRelease = check
                            statusBanner = when {
                                check == null -> "Unable to reach GitHub"
                                check.downloadUrl.isBlank() -> "No Watch APK on ${check.tagName}"
                                check.isNewer -> WatchWifiOtaUpdater.downloadAndInstallWatchApk(
                                    context = context,
                                    tag = check.tagName,
                                    downloadUrl = check.downloadUrl
                                )
                                else -> "Up to date (v${BuildConfig.VERSION_NAME})"
                            }
                            isUpdatingApk = false
                        }
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isUpdatingApk) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(12.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.SystemUpdate,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Check Watch OTA (v${BuildConfig.VERSION_NAME})", fontSize = 10.sp)
                }
            }
        }
    }
}

private data class WatchReleaseCheck(
    val tagName: String,
    val downloadUrl: String,
    val isNewer: Boolean
)

private object WatchWifiOtaUpdater {
    private const val RELEASES_API =
        "https://api.github.com/repos/geisty3-design/multiverse-continuity-tracker/releases/latest"
    private const val TARGET_ASSET = "Watch-MultiverseContinuityTracker-PixelWatch4.apk"

    suspend fun checkLatestWatchRelease(): WatchReleaseCheck? = withContext(Dispatchers.IO) {
        runCatching {
            val conn = (URL(RELEASES_API).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "MultiverseWatch/${BuildConfig.VERSION_NAME}")
            }
            if (conn.responseCode !in 200..299) return@runCatching null
            val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
            val tag = json.optString("tag_name", "")
            val remoteVer = tag.removePrefix("v").removePrefix("V").trim()
            val assets = json.optJSONArray("assets")
            var downloadUrl = ""
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val a = assets.optJSONObject(i) ?: continue
                    val name = a.optString("name", "")
                    if (name.equals(TARGET_ASSET, ignoreCase = true) ||
                        (name.startsWith("Watch-", ignoreCase = true) && name.endsWith(".apk", ignoreCase = true))
                    ) {
                        downloadUrl = a.optString("browser_download_url", "")
                        break
                    }
                }
            }
            WatchReleaseCheck(
                tagName = tag,
                downloadUrl = downloadUrl,
                isNewer = isVersionNewer(remoteVer, BuildConfig.VERSION_NAME)
            )
        }.getOrNull()
    }

    private fun isVersionNewer(remote: String, current: String): Boolean {
        val rParts = remote.split(".", "-").mapNotNull { it.toIntOrNull() }
        val cParts = current.removePrefix("v").split(".", "-").mapNotNull { it.toIntOrNull() }
        val maxLen = maxOf(rParts.size, cParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val c = cParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }

    suspend fun downloadAndInstallWatchApk(
        context: Context,
        tag: String,
        downloadUrl: String
    ): String = withContext(Dispatchers.IO) {
        runCatching {
            val outDir = File(context.cacheDir, "watch_ota").apply { mkdirs() }
            val outFile = File(outDir, TARGET_ASSET)
            val dlConn = (URL(downloadUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 20_000
                readTimeout = 30_000
            }
            dlConn.inputStream.use { input ->
                FileOutputStream(outFile).use { out ->
                    input.copyTo(out)
                }
            }

            withContext(Dispatchers.Main) {
                if (!context.packageManager.canRequestPackageInstalls()) {
                    val permIntent = Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:${context.packageName}")
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(permIntent)
                    "Allow unknown apps, then tap Update again"
                } else {
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.watch.fileprovider",
                        outFile
                    )
                    val installIntent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(uri, "application/vnd.android.package-archive")
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(installIntent)
                    "Installing Watch $tag..."
                }
            }
        }.getOrElse { err ->
            "OTA error: ${err.localizedMessage ?: "offline"}"
        }
    }
}
