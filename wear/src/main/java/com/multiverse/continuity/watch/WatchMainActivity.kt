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
    val scope = rememberCoroutineScope()

    var statusBanner by remember { mutableStateOf<String?>(null) }
    var isBusy by remember { mutableStateOf(false) }
    var isUpdatingApk by remember { mutableStateOf(false) }
    var availableWatchRelease by remember { mutableStateOf<WatchReleaseCheck?>(null) }
    var pendingRateTarget by remember { mutableStateOf<Pair<String, String>?>(null) }

    LaunchedEffect(Unit) {
        WatchStateStore.requestPhoneSync(context)
        availableWatchRelease = WatchWifiOtaUpdater.checkLatestWatchRelease()
    }

    LaunchedEffect(quickTileAction) {
        if (!quickTileAction.isNullOrBlank()) {
            when (quickTileAction) {
                "advance" -> {
                    val finishedBlock = !snapshot.canAdvanceEpisode && snapshot.upNextId.isNotBlank()
                    val finishedTarget = snapshot.upNextId to snapshot.upNextTitle
                    val delivered = WatchStateStore.advanceUpNextAndNotifyPhone(context)
                    if (finishedBlock) pendingRateTarget = finishedTarget
                    statusBanner = if (delivered) "Tile: Synced to Phone" else "Tile: Saved locally"
                }
                "sync" -> {
                    val ok = WatchStateStore.requestPhoneSync(context)
                    statusBanner = if (ok) "Tile: Sync requested" else "Phone offline"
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
                color = Color(0xFFE23636),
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
                Text(
                    text = "MULTIVERSE",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.4.sp,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = "${snapshot.progressPercent.roundToInt()}% • ${snapshot.watchedCount}/${snapshot.totalCount}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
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

            // Active In-Theater Stinger Alert Card (synced live from phone WatchLogBottomSheet)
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
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            val remMin = (((snapshot.theaterEndMs - System.currentTimeMillis()).coerceAtLeast(0L)) / 60_000L).toInt()
                            Text(
                                text = "IN-THEATER • ~${snapshot.theaterFinishClock}",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.secondary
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
                                text = if (remMin > 0) {
                                    "${remMin}m left • ${snapshot.theaterStingerGuidance} • Wrist Haptic ON"
                                } else {
                                    "Credits Rolling • ${snapshot.theaterStingerGuidance}"
                                },
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFFFDEA8),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            // Wave 5 #3: Post-Watch 1-Tap Wrist Star Rating Prompt (3.5★–5.0★)
            pendingRateTarget?.let { (ratedId, ratedTitle) ->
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
                                text = "QUICK RATE • $ratedTitle",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                listOf(3.5f, 4.0f, 4.5f, 5.0f).forEach { stars ->
                                    Button(
                                        onClick = {
                                            pendingRateTarget = null
                                            scope.launch {
                                                val ok = WatchStateStore.sendQuickRatingToPhone(context, ratedId, stars)
                                                statusBanner = if (ok) "Rated ${"%.1f".format(stars)}★!" else "Phone offline"
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFF2D3956)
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
                                text = "${snapshot.upNextStingers} Credits Stinger${if (snapshot.upNextStingers == 1) "" else "s"}",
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
                                        val finishedFullBlock = !snapshot.canAdvanceEpisode
                                        val targetPair = snapshot.upNextId to snapshot.upNextTitle
                                        val delivered = WatchStateStore.advanceUpNextAndNotifyPhone(context)
                                        if (finishedFullBlock) {
                                            pendingRateTarget = targetPair
                                        }
                                        statusBanner = if (delivered) {
                                            "Synced to Phone"
                                        } else {
                                            "Saved locally (phone offline)"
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
                            statusBanner = if (ok) "Sync requested from phone" else "Phone not connected"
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
                    Text("Sync with Phone", fontSize = 11.sp)
                }
            }

            // Upcoming Premieres Countdown Section
            if (snapshot.premieres.isNotEmpty()) {
                item {
                    Text(
                        text = "UPCOMING PREMIERES",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                items(snapshot.premieres, key = { "${it.title}_${it.date}" }) { item ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF17161D),
                        modifier = Modifier.fillMaxWidth()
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
                                    text = item.date,
                                    fontSize = 9.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
