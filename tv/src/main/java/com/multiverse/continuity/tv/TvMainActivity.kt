package com.multiverse.continuity.tv

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.ByteArrayInputStream
import java.net.URLEncoder
import java.util.Base64
import java.util.zip.GZIPInputStream
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import kotlin.math.roundToInt

@Serializable
data class TvSeedEnvelope(
    val schemaVersion: Int = 4,
    val items: List<TvCatalogItem> = emptyList()
)

@Serializable
data class TvCatalogItem(
    val tmdbId: String,
    val mediaType: String = "MOVIE",
    val title: String,
    val releaseDate: String? = null,
    val productionStudio: String = "",
    val earthId: String = "Earth-616",
    val inUniverseYearStart: Int = 2008,
    val narrativeMultiverseSortKey: Double = 0.0,
    val placementReasoning: String = "",
    val sagaName: String = "Multiverse Saga",
    val runtimeMinutes: Int = 120,
    val totalEpisodes: Int = 1,
    val episodeRangeLabel: String = "",
    val postCreditsCount: Int = 0,
    val prerequisiteTmdbIds: List<String> = emptyList(),
    val isExpandedLegacyLayer: Boolean = false
)

@Serializable
private data class TvEncryptedEnvelope(
    val magic: String = "MCTENC1",
    val iterations: Int = 120_000,
    val saltB64: String,
    val ivB64: String,
    val ciphertextB64: String,
    val exportedAtEpochMs: Long
)

class TvMainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val catalog = loadBundledTvCatalog()
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Color(0xFF5EEAD4),
                    secondary = Color(0xFFFBBF24),
                    tertiary = Color(0xFFFB923C),
                    background = Color(0xFF060913),
                    surface = Color(0xFF101727)
                )
            ) {
                MultiverseLivingRoomTvScreen(catalog = catalog)
            }
        }
    }

    private fun loadBundledTvCatalog(): List<TvCatalogItem> {
        return runCatching {
            val raw = assets.open("multiverse_seed.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
            val json = Json { ignoreUnknownKeys = true }
            json.decodeFromString<TvSeedEnvelope>(raw).items
                .sortedWith(compareBy({ it.narrativeMultiverseSortKey }, { it.releaseDate ?: "9999-12-31" }))
        }.getOrDefault(emptyList())
    }
}

@Composable
private fun MultiverseLivingRoomTvScreen(catalog: List<TvCatalogItem>) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("multiverse_tv_watch_vault", Context.MODE_PRIVATE) }

    var mutationTick by remember { mutableIntStateOf(0) }
    var includeLegacy by remember { mutableStateOf(prefs.getBoolean("include_legacy", true)) }
    var showEncryptedSyncDialog by remember { mutableStateOf(false) }
    var syncStatusMessage by remember { mutableStateOf<String?>(null) }

    val watchedMap: Map<String, Int> = remember(mutationTick, catalog) {
        buildMap {
            for (item in catalog) {
                val epWatched = prefs.getInt("ep_${item.tmdbId}", 0)
                if (epWatched > 0) put(item.tmdbId, epWatched)
            }
        }
    }

    fun isWatched(item: TvCatalogItem): Boolean =
        (watchedMap[item.tmdbId] ?: 0) >= item.totalEpisodes.coerceAtLeast(1)

    val activeItems = remember(catalog, includeLegacy) {
        catalog.filter { includeLegacy || !it.isExpandedLegacyLayer }
    }

    val watchedIdSet = remember(activeItems, watchedMap) {
        activeItems.filter { isWatched(it) }.map { it.tmdbId }.toSet()
    }

    val upNext = remember(activeItems, watchedMap) {
        activeItems.firstOrNull { !isWatched(it) }
    }

    var spotlightItem by remember(upNext) { mutableStateOf(upNext ?: activeItems.firstOrNull()) }

    val readyQueue = remember(activeItems, watchedIdSet) {
        activeItems.filter { item ->
            item.tmdbId !in watchedIdSet &&
                (item.prerequisiteTmdbIds.isEmpty() || item.prerequisiteTmdbIds.all { it in watchedIdSet })
        }.take(24)
    }

    val roadToDoomsday = remember(activeItems) {
        val byId = activeItems.associateBy { it.tmdbId }
        val visited = linkedSetOf<String>()
        fun walk(id: String) {
            val node = byId[id] ?: return
            for (pid in node.prerequisiteTmdbIds) {
                if (visited.add(pid)) walk(pid)
            }
        }
        walk("movie:1003596")
        walk("movie:1003598")
        activeItems.filter { it.tmdbId in visited || it.tmdbId in setOf("movie:1003596", "movie:1003598") }
    }

    val coreMcuItems = remember(activeItems) {
        activeItems.filter { !it.isExpandedLegacyLayer }.take(40)
    }
    val mutantsAndSpiderItems = remember(activeItems) {
        activeItems.filter {
            it.earthId.contains("10005") || it.earthId.contains("96283") ||
                it.earthId.contains("120703") || it.earthId.contains("1610") ||
                it.earthId.contains("828") || it.earthId.contains("92131") ||
                it.earthId.contains("8096") || it.earthId.contains("26496") ||
                it.earthId.contains("Spider", ignoreCase = true)
        }
    }

    val totalCount = activeItems.size
    val watchedCount = activeItems.count { isWatched(it) }
    val completionPct = if (totalCount == 0) 0 else ((watchedCount * 100f) / totalCount).roundToInt()

    fun advanceWatchState(item: TvCatalogItem, completeWholeBlock: Boolean) {
        val totalEps = item.totalEpisodes.coerceAtLeast(1)
        val cur = prefs.getInt("ep_${item.tmdbId}", 0)
        val nextVal = when {
            cur >= totalEps -> 0
            completeWholeBlock -> totalEps
            else -> (cur + 1).coerceAtMost(totalEps)
        }
        prefs.edit().putInt("ep_${item.tmdbId}", nextVal).apply()
        mutationTick++
    }

    fun launchLivingRoomStreamer(item: TvCatalogItem, trailerOnly: Boolean) {
        val encoded = URLEncoder.encode("${item.title} Marvel", "UTF-8")
        val studioLower = item.productionStudio.lowercase()
        val url = when {
            trailerOnly -> "https://www.youtube.com/results?search_query=$encoded+official+trailer"
            studioLower.contains("sony") || studioLower.contains("columbia") ->
                "https://www.disneyplus.com/search?q=$encoded"
            else -> "https://www.disneyplus.com/search?q=$encoded"
        }
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0B1325), Color(0xFF060913))
                )
            ),
        contentPadding = PaddingValues(horizontal = 36.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // 1. Living-Room Top Header Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "MULTIVERSE CONTINUITY TRACKER • GOOGLE TV (v8.0)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF5EEAD4)
                    )
                    Text(
                        text = "$watchedCount / $totalCount Watched ($completionPct%) • D-Pad Living-Room Edition • Spoiler-Safe Stingers",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFCBD5E1)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TvFocusableButton(
                        label = if (includeLegacy) "Full Multiverse (184+)" else "Core MCU Only",
                        onClick = {
                            includeLegacy = !includeLegacy
                            prefs.edit().putBoolean("include_legacy", includeLegacy).apply()
                        }
                    )
                    TvFocusableButton(
                        label = "Encrypted Phone Sync",
                        onClick = { showEncryptedSyncDialog = true }
                    )
                }
            }
        }

        syncStatusMessage?.let { msg ->
            item {
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFFBBF24),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // 2. 10-Foot Hero Spotlight Banner
        spotlightItem?.let { hero ->
            item {
                val curEp = watchedMap[hero.tmdbId] ?: 0
                val totalEps = hero.totalEpisodes.coerceAtLeast(1)
                val heroWatched = curEp >= totalEps
                val stingerGuidance = when {
                    hero.postCreditsCount <= 0 -> "No Post-Credits Stingers — safe to exit when credits roll"
                    hero.postCreditsCount == 1 -> "Stay Seated: 1 Post-Credits Scene (Spoiler-Safe Alert)"
                    else -> "Stay Seated: ${hero.postCreditsCount} Post-Credits Scenes (Mid + End Credits)"
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFF131C31))
                        .border(2.dp, Color(0xFF5EEAD4).copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                        .padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (hero.tmdbId == upNext?.tmdbId) "TONIGHT'S UP NEXT SPOTLIGHT" else "FOCUSED CONTINUITY BLOCK",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFBBF24)
                    )
                    Text(
                        text = hero.title,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Text(
                        text = buildString {
                            append("${hero.earthId} • ${hero.sagaName} • In-Universe ${hero.inUniverseYearStart} • ${hero.runtimeMinutes}m")
                            if (hero.episodeRangeLabel.isNotBlank()) append(" • ${hero.episodeRangeLabel}")
                            if (totalEps > 1) append(" • Progress: $curEp/$totalEps eps")
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF93C5FD)
                    )
                    Surface(
                        color = Color(0xFF1E293B),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "🎬 $stingerGuidance",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFFFDE68A),
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    if (hero.placementReasoning.isNotBlank()) {
                        Text(
                            text = hero.placementReasoning,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFCBD5E1),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (totalEps > 1 && !heroWatched) {
                            TvFocusableButton(
                                label = "+1 Episode (${curEp + 1}/$totalEps)",
                                primary = true,
                                onClick = { advanceWatchState(hero, completeWholeBlock = false) }
                            )
                        }
                        TvFocusableButton(
                            label = if (heroWatched) "✓ Watched (Reset)" else "✓ Complete Block",
                            primary = totalEps <= 1 || heroWatched,
                            onClick = { advanceWatchState(hero, completeWholeBlock = true) }
                        )
                        TvFocusableButton(
                            label = "▶ Open on Disney+ / Streamer",
                            onClick = { launchLivingRoomStreamer(hero, trailerOnly = false) }
                        )
                        TvFocusableButton(
                            label = "▶ Official YouTube Trailer",
                            onClick = { launchLivingRoomStreamer(hero, trailerOnly = true) }
                        )
                    }
                }
            }
        }

        // 3. Living-Room Horizontal D-Pad Rails
        item {
            TvContinuityRail(
                title = "Unlocked & Ready Next Queue (${readyQueue.size})",
                items = readyQueue,
                watchedMap = watchedMap,
                onFocusItem = { spotlightItem = it },
                onSelectItem = { advanceWatchState(it, completeWholeBlock = it.totalEpisodes <= 1) }
            )
        }

        item {
            val doomsdayDone = roadToDoomsday.count { isWatched(it) }
            TvContinuityRail(
                title = "Road to Avengers: Doomsday & Secret Wars ($doomsdayDone / ${roadToDoomsday.size})",
                items = roadToDoomsday,
                watchedMap = watchedMap,
                onFocusItem = { spotlightItem = it },
                onSelectItem = { advanceWatchState(it, completeWholeBlock = it.totalEpisodes <= 1) }
            )
        }

        item {
            TvContinuityRail(
                title = "Sacred Timeline & Multiverse Saga Anchors",
                items = coreMcuItems,
                watchedMap = watchedMap,
                onFocusItem = { spotlightItem = it },
                onSelectItem = { advanceWatchState(it, completeWholeBlock = it.totalEpisodes <= 1) }
            )
        }

        if (mutantsAndSpiderItems.isNotEmpty()) {
            item {
                TvContinuityRail(
                    title = "Legacy Mutants (Earth-10005) & Spider-Verse Incursions",
                    items = mutantsAndSpiderItems,
                    watchedMap = watchedMap,
                    onFocusItem = { spotlightItem = it },
                    onSelectItem = { advanceWatchState(it, completeWholeBlock = it.totalEpisodes <= 1) }
                )
            }
        }
    }

    if (showEncryptedSyncDialog) {
        var packetInput by remember { mutableStateOf("") }
        var passphraseInput by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showEncryptedSyncDialog = false },
            title = { Text("AES-256-GCM Encrypted Multi-Device Delta Sync") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Paste an MCTENC1: encrypted delta packet generated in Settings → Backup & Sync on your Android Phone or Tablet.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = passphraseInput,
                        onValueChange = { passphraseInput = it },
                        label = { Text("Vault Encryption Passphrase") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = packetInput,
                        onValueChange = { packetInput = it },
                        label = { Text("MCTENC1: Encrypted Packet") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val res = importEncryptedPacketIntoTvPrefs(
                            rawPacket = packetInput,
                            passphrase = passphraseInput,
                            catalog = catalog,
                            prefs = prefs
                        )
                        res.fold(
                            onSuccess = { applied ->
                                mutationTick++
                                syncStatusMessage = "Decrypted & synced $applied watch logs onto Google TV!"
                                showEncryptedSyncDialog = false
                            },
                            onFailure = { err ->
                                syncStatusMessage = "Decrypt failed: ${err.localizedMessage}"
                            }
                        )
                    }
                ) {
                    Text("Decrypt & Sync TV")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEncryptedSyncDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun TvFocusableButton(
    label: String,
    primary: Boolean = false,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val borderMod = if (focused) {
        Modifier.border(2.5.dp, Color(0xFFFBBF24), RoundedCornerShape(12.dp))
    } else {
        Modifier
    }
    if (primary) {
        Button(
            onClick = onClick,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (focused) Color(0xFF2DD4BF) else Color(0xFF0D9488),
                contentColor = Color(0xFF042F2E)
            ),
            modifier = borderMod.onFocusChanged { focused = it.isFocused }
        ) {
            Text(label, fontWeight = FontWeight.Bold)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            shape = RoundedCornerShape(12.dp),
            modifier = borderMod.onFocusChanged { focused = it.isFocused }
        ) {
            Text(label, color = if (focused) Color(0xFFFBBF24) else Color(0xFFE2E8F0))
        }
    }
}

@Composable
private fun TvContinuityRail(
    title: String,
    items: List<TvCatalogItem>,
    watchedMap: Map<String, Int>,
    onFocusItem: (TvCatalogItem) -> Unit,
    onSelectItem: (TvCatalogItem) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFF8FAFC)
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            items(items, key = { it.tmdbId }) { item ->
                var isFocused by remember { mutableStateOf(false) }
                val totalEps = item.totalEpisodes.coerceAtLeast(1)
                val curEp = watchedMap[item.tmdbId] ?: 0
                val watched = curEp >= totalEps

                Box(
                    modifier = Modifier
                        .width(240.dp)
                        .height(126.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            when {
                                isFocused -> Color(0xFF1E293B)
                                watched -> Color(0xFF0F2926)
                                else -> Color(0xFF111827)
                            }
                        )
                        .border(
                            width = if (isFocused) 3.dp else 1.dp,
                            color = when {
                                isFocused -> Color(0xFFFBBF24)
                                watched -> Color(0xFF34D399)
                                else -> Color(0xFF334155)
                            },
                            shape = RoundedCornerShape(14.dp)
                        )
                        .onFocusChanged { state ->
                            isFocused = state.isFocused
                            if (state.isFocused) onFocusItem(item)
                        }
                        .focusable()
                        .clickable {
                            onFocusItem(item)
                            onSelectItem(item)
                        }
                        .padding(14.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "${if (watched) "✓ " else ""}${item.title}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${item.earthId} • ${item.inUniverseYearStart}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF5EEAD4)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (totalEps > 1) "$curEp/$totalEps eps" else "${item.runtimeMinutes}m",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFCBD5E1)
                            )
                            if (item.postCreditsCount > 0) {
                                Text(
                                    text = "${item.postCreditsCount} stinger${if (item.postCreditsCount == 1) "" else "s"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFFDE68A),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun importEncryptedPacketIntoTvPrefs(
    rawPacket: String,
    passphrase: String,
    catalog: List<TvCatalogItem>,
    prefs: android.content.SharedPreferences
): Result<Int> = runCatching {
    val cleanPass = passphrase.trim()
    require(cleanPass.isNotEmpty()) { "Passphrase required." }
    val trimmed = rawPacket.trim()
    val prefix = "MCTENC1:"
    val envelopeJson = if (trimmed.startsWith(prefix, ignoreCase = true)) {
        val part = trimmed.substring(prefix.length).trim()
        val bytes = runCatching { Base64.getUrlDecoder().decode(part) }
            .getOrElse { Base64.getDecoder().decode(part) }
        String(bytes, Charsets.UTF_8)
    } else {
        trimmed
    }

    val codec = Json { ignoreUnknownKeys = true }
    val env = codec.decodeFromString<TvEncryptedEnvelope>(envelopeJson)
    val salt = Base64.getDecoder().decode(env.saltB64)
    val iv = Base64.getDecoder().decode(env.ivB64)
    val ciphertext = Base64.getDecoder().decode(env.ciphertextB64)

    val spec = PBEKeySpec(cleanPass.toCharArray(), salt, env.iterations.coerceIn(10_000, 600_000), 256)
    val keyBytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    spec.clearPassword()

    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
    cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(128, iv))
    cipher.updateAAD("${env.magic}|${env.exportedAtEpochMs}".toByteArray(Charsets.UTF_8))
    val plainGzip = cipher.doFinal(ciphertext)
    val decompressed = String(
        GZIPInputStream(ByteArrayInputStream(plainGzip)).use { it.readBytes() },
        Charsets.UTF_8
    )

    val root = codec.parseToJsonElement(decompressed).jsonObject
    val statesArr = root["deltaWatchStates"]?.jsonArray ?: return@runCatching 0
    val catalogById = catalog.associateBy { it.tmdbId }
    val editor = prefs.edit()
    var count = 0

    for (elem in statesArr) {
        val obj = elem.jsonObject
        val id = obj["tmdbId"]?.jsonPrimitive?.content ?: continue
        val isWatched = obj["isWatched"]?.jsonPrimitive?.content?.toBooleanStrictOrNull() ?: false
        val epCount = obj["watchedEpisodesCount"]?.jsonPrimitive?.content?.toIntOrNull() ?: 0
        val totalEps = catalogById[id]?.totalEpisodes?.coerceAtLeast(1) ?: 1
        val targetVal = if (isWatched) totalEps else epCount
        if (targetVal > 0) {
            val cur = prefs.getInt("ep_$id", 0)
            editor.putInt("ep_$id", maxOf(cur, targetVal))
            count++
        }
    }
    editor.apply()
    count
}
