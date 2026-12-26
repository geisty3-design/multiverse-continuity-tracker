package com.multiverse.continuity.watch

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.wear.tiles.TileService
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceUpdateRequester
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.Wearable
import com.google.android.gms.wearable.WearableListenerService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

data class WatchPremiereItem(
    val title: String,
    val date: String,
    val daysRemaining: Long
)

data class WatchMultiverseSnapshot(
    val watchedCount: Int = 0,
    val totalCount: Int = 184,
    val updatedAtEpochMs: Long = 0L,
    val upNextId: String = "",
    val upNextTitle: String = "Open Phone App to Sync",
    val upNextEarth: String = "Earth-616",
    val upNextYear: Int? = null,
    val upNextIsTv: Boolean = false,
    val upNextWatchedEps: Int = 0,
    val upNextTotalEps: Int = 1,
    val upNextEpRange: String = "",
    val upNextStingers: Int = 0,
    val theaterTitle: String = "",
    val theaterEndMs: Long = 0L,
    val theaterStingers: Int = 0,
    val theaterFinishClock: String = "",
    val premieres: List<WatchPremiereItem> = emptyList(),
    val hasSyncedOnce: Boolean = false
) {
    val progressPercent: Float
        get() = if (totalCount <= 0) 0f else (watchedCount.toFloat() / totalCount.toFloat() * 100f).coerceIn(0f, 100f)

    val canAdvanceEpisode: Boolean
        get() = upNextIsTv && upNextTotalEps > 1 && (upNextWatchedEps + 1) < upNextTotalEps

    val hasActiveTheaterSession: Boolean
        get() = theaterTitle.isNotBlank() && theaterEndMs > (System.currentTimeMillis() - 3_600_000L)

    val theaterStingerGuidance: String
        get() = when {
            theaterStingers <= 0 -> "0 Stingers • Safe to leave"
            theaterStingers == 1 -> "Stay Seated: 1 Credits Stinger"
            theaterStingers == 2 -> "Stay Seated: Mid + End Stingers"
            else -> "Stay Seated: $theaterStingers Stingers"
        }
}

object WatchStateStore {
    const val PATH_WATCH_SNAPSHOT = "/multiverse/watch_snapshot"
    const val PATH_ADVANCE_UP_NEXT = "/multiverse/advance_up_next"
    const val PATH_RATE_TITLE = "/multiverse/rate_title"
    const val PATH_REQUEST_SYNC = "/multiverse/request_sync"

    private const val PREFS_NAME = "multiverse_watch_store"
    private const val KEY_JSON = "snapshot_json"

    private val _snapshot = MutableStateFlow(WatchMultiverseSnapshot())
    val snapshot: StateFlow<WatchMultiverseSnapshot> = _snapshot.asStateFlow()

    @Volatile
    private var loaded = false

    fun ensureLoaded(context: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            val raw = context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_JSON, null)
            if (!raw.isNullOrBlank()) {
                parseSnapshotJson(raw)?.let { _snapshot.value = it }
            }
            loaded = true
        }
    }

    fun applyIncomingJson(context: Context, rawJson: String) {
        val parsed = parseSnapshotJson(rawJson) ?: return
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_JSON, rawJson)
            .apply()
        _snapshot.value = parsed
        loaded = true
        scheduleOrCancelTheaterHaptic(context.applicationContext, parsed)
        refreshComplications(context)
        refreshTiles(context)
    }

    /**
     * Wave 5 #1: Schedules a silent dark-theater wrist haptic alert 2 minutes before credits roll.
     * Vibrates 1 distinct pulse per post-credits stinger (or a gentle short tap if 0 stingers).
     */
    private fun scheduleOrCancelTheaterHaptic(context: Context, snap: WatchMultiverseSnapshot) {
        runCatching {
            val alarmMgr = context.getSystemService(AlarmManager::class.java) ?: return
            val intent = Intent(context, WatchTheaterHapticReceiver::class.java).apply {
                putExtra("stingers", snap.theaterStingers)
                putExtra("title", snap.theaterTitle)
            }
            val pending = PendingIntent.getBroadcast(
                context,
                7701,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val triggerAtMs = snap.theaterEndMs - 120_000L
            if (snap.theaterTitle.isNotBlank() && triggerAtMs > System.currentTimeMillis()) {
                alarmMgr.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pending)
            } else if (snap.theaterTitle.isBlank()) {
                alarmMgr.cancel(pending)
            }
        }
    }

    fun refreshComplications(context: Context) {
        runCatching {
            ComplicationDataSourceUpdateRequester.create(
                context.applicationContext,
                ComponentName(context.applicationContext, MultiverseWatchComplicationService::class.java)
            ).requestUpdateAll()
        }
    }

    fun refreshTiles(context: Context) {
        runCatching {
            val updater = TileService.getUpdater(context.applicationContext)
            updater.requestUpdate(MultiverseWatchTileService::class.java)
            updater.requestUpdate(MultiversePremiereTileService::class.java)
        }
    }

    suspend fun requestPhoneSync(context: Context): Boolean {
        return runCatching {
            val appCtx = context.applicationContext
            val dataItems = Wearable.getDataClient(appCtx).getDataItems().await()
            try {
                for (item in dataItems) {
                    if (item.uri.path == PATH_WATCH_SNAPSHOT) {
                        val json = DataMapItem.fromDataItem(item).dataMap.getString("json")
                        if (!json.isNullOrBlank()) {
                            applyIncomingJson(appCtx, json)
                        }
                    }
                }
            } finally {
                dataItems.release()
            }

            val nodes = Wearable.getNodeClient(appCtx).connectedNodes.await()
            if (nodes.isEmpty()) return@runCatching _snapshot.value.hasSyncedOnce
            val msgClient = Wearable.getMessageClient(appCtx)
            for (node in nodes) {
                msgClient.sendMessage(node.id, PATH_REQUEST_SYNC, ByteArray(0)).await()
            }
            true
        }.getOrDefault(false)
    }

    suspend fun advanceUpNextAndNotifyPhone(context: Context): Boolean {
        ensureLoaded(context)
        val current = _snapshot.value
        if (current.upNextId.isBlank()) return requestPhoneSync(context)

        val stepEpisode = current.canAdvanceEpisode
        val optimistic = if (stepEpisode) {
            current.copy(
                upNextWatchedEps = current.upNextWatchedEps + 1,
                updatedAtEpochMs = System.currentTimeMillis()
            )
        } else {
            current.copy(
                watchedCount = (current.watchedCount + 1).coerceAtMost(current.totalCount),
                upNextTitle = "Syncing next title...",
                updatedAtEpochMs = System.currentTimeMillis()
            )
        }
        _snapshot.value = optimistic
        refreshComplications(context)
        refreshTiles(context)

        val payload = JSONObject().apply {
            put("tmdbId", current.upNextId)
            put("isEpisodeStep", stepEpisode)
        }.toString().toByteArray(Charsets.UTF_8)

        return runCatching {
            val appCtx = context.applicationContext
            val nodes = Wearable.getNodeClient(appCtx).connectedNodes.await()
            if (nodes.isEmpty()) return@runCatching false
            val msgClient = Wearable.getMessageClient(appCtx)
            for (node in nodes) {
                msgClient.sendMessage(node.id, PATH_ADVANCE_UP_NEXT, payload).await()
            }
            true
        }.getOrDefault(false)
    }

    /**
     * Wave 5 #3: Sends a 1-tap wrist personal star rating (`0.5..5.0★`) back to Room on the paired phone.
     */
    suspend fun sendQuickRatingToPhone(context: Context, tmdbId: String, ratingFiveStar: Float): Boolean {
        if (tmdbId.isBlank()) return false
        val payload = JSONObject().apply {
            put("tmdbId", tmdbId)
            put("rating", ratingFiveStar.toDouble())
        }.toString().toByteArray(Charsets.UTF_8)

        return runCatching {
            val appCtx = context.applicationContext
            val nodes = Wearable.getNodeClient(appCtx).connectedNodes.await()
            if (nodes.isEmpty()) return@runCatching false
            val msgClient = Wearable.getMessageClient(appCtx)
            for (node in nodes) {
                msgClient.sendMessage(node.id, PATH_RATE_TITLE, payload).await()
            }
            true
        }.getOrDefault(false)
    }

    fun parseSnapshotJson(rawJson: String): WatchMultiverseSnapshot? {
        return runCatching {
            val obj = JSONObject(rawJson)
            val premieresArr: JSONArray? = obj.optJSONArray("premieres")
            val premieres = buildList {
                if (premieresArr != null) {
                    for (i in 0 until premieresArr.length()) {
                        val p = premieresArr.optJSONObject(i) ?: continue
                        val title = p.optString("title")
                        if (title.isNotBlank()) {
                            add(
                                WatchPremiereItem(
                                    title = title,
                                    date = p.optString("date", ""),
                                    daysRemaining = p.optLong("days", 0L)
                                )
                            )
                        }
                    }
                }
            }
            val yearVal = if (obj.has("upNextYear") && !obj.isNull("upNextYear")) {
                obj.optInt("upNextYear")
            } else {
                null
            }
            WatchMultiverseSnapshot(
                watchedCount = obj.optInt("watchedCount", 0),
                totalCount = obj.optInt("totalCount", 184).coerceAtLeast(1),
                updatedAtEpochMs = obj.optLong("updatedAt", System.currentTimeMillis()),
                upNextId = obj.optString("upNextId", ""),
                upNextTitle = obj.optString("upNextTitle", "All Caught Up!"),
                upNextEarth = obj.optString("upNextEarth", "Earth-616"),
                upNextYear = yearVal,
                upNextIsTv = obj.optBoolean("upNextIsTv", false),
                upNextWatchedEps = obj.optInt("upNextWatchedEps", 0),
                upNextTotalEps = obj.optInt("upNextTotalEps", 1).coerceAtLeast(1),
                upNextEpRange = obj.optString("upNextEpRange", ""),
                upNextStingers = obj.optInt("upNextStingers", 0),
                theaterTitle = obj.optString("theaterTitle", ""),
                theaterEndMs = obj.optLong("theaterEndMs", 0L),
                theaterStingers = obj.optInt("theaterStingers", 0),
                theaterFinishClock = obj.optString("theaterFinishClock", ""),
                premieres = premieres,
                hasSyncedOnce = true
            )
        }.getOrNull()
    }
}

class WatchWearListenerService : WearableListenerService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onDataChanged(dataEvents: com.google.android.gms.wearable.DataEventBuffer) {
        val payloads = mutableListOf<String>()
        for (event in dataEvents) {
            if (event.type == DataEvent.TYPE_CHANGED && event.dataItem.uri.path == WatchStateStore.PATH_WATCH_SNAPSHOT) {
                val json = DataMapItem.fromDataItem(event.dataItem).dataMap.getString("json")
                if (!json.isNullOrBlank()) {
                    payloads += json
                }
            }
        }
        val appCtx = applicationContext
        scope.launch {
            payloads.forEach { json ->
                WatchStateStore.applyIncomingJson(appCtx, json)
            }
        }
    }
}

/**
 * Fires a silent wrist haptic pulse 2 minutes before theatrical credits roll:
 * - 0 stingers: 1 gentle 80ms tap
 * - 1 stinger: 1 distinct 280ms pulse
 * - 2+ stingers: N distinct 260ms pulses separated by 220ms pauses
 */
class WatchTheaterHapticReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        runCatching {
            val stingers = intent.getIntExtra("stingers", 0).coerceIn(0, 5)
            val vibrator = context.getSystemService(Vibrator::class.java) ?: return
            val timings = if (stingers <= 0) {
                longArrayOf(0L, 80L)
            } else {
                LongArray(stingers * 2) { idx ->
                    if (idx == 0) 0L else if (idx % 2 == 1) 260L else 220L
                }
            }
            vibrator.vibrate(VibrationEffect.createWaveform(timings, -1))
        }
    }
}
