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
    val tmdbId: String = "",
    val title: String,
    val date: String,
    val daysRemaining: Long,
    val earth: String = "Earth-616",
    val prereqReadyPct: Int = 100,
    val mediaBadge: String = "FILM"
)

data class PendingWristRateTarget(
    val tmdbId: String,
    val title: String,
    val stingerCount: Int = 0
)

data class WatchMultiverseSnapshot(
    val watchedCount: Int = 0,
    val totalCount: Int = 184,
    val streakDays: Int = 0,
    val profileBadge: String = "616",
    val profileName: String = "Primary Canon",
    val updatedAtEpochMs: Long = 0L,
    val upNextId: String = "",
    val upNextTitle: String = "Open Phone App to Sync",
    val upNextEarth: String = "Earth-616",
    val upNextYear: Int? = null,
    val upNextIsTv: Boolean = false,
    val upNextWatchedEps: Int = 0,
    val upNextTotalEps: Int = 1,
    val upNextEpRange: String = "",
    val upNextRuntimeMin: Int = 120,
    val upNextStingers: Int = 0,
    val theaterId: String = "",
    val theaterTitle: String = "",
    val theaterEndMs: Long = 0L,
    val theaterStingers: Int = 0,
    val theaterTrailerOffsetMin: Int = 0,
    val theaterFinishClock: String = "",
    val premieres: List<WatchPremiereItem> = emptyList(),
    val hasSyncedOnce: Boolean = false
) {
    val progressPercent: Float
        get() = if (totalCount <= 0) 0f else (watchedCount.toFloat() / totalCount.toFloat() * 100f).coerceIn(0f, 100f)

    val canAdvanceEpisode: Boolean
        get() = upNextIsTv && upNextTotalEps > 1 && (upNextWatchedEps + 1) < upNextTotalEps

    val hasActiveTheaterSession: Boolean
        get() = theaterTitle.isNotBlank() && theaterEndMs > (System.currentTimeMillis() - 1_800_000L)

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
    const val PATH_UNDO_WATCH = "/multiverse/undo_watch"
    const val PATH_THEATER_CONTROL = "/multiverse/theater_control"
    const val PATH_OPEN_PREP_ON_PHONE = "/multiverse/open_prep_on_phone"
    const val PATH_REQUEST_SYNC = "/multiverse/request_sync"

    private const val PREFS_NAME = "multiverse_watch_store"
    private const val KEY_JSON = "snapshot_json"
    private const val KEY_HAPTIC_ENABLED = "theater_haptic_enabled"
    private const val KEY_PENDING_RATE_JSON = "pending_rate_json"

    private val _snapshot = MutableStateFlow(WatchMultiverseSnapshot())
    val snapshot: StateFlow<WatchMultiverseSnapshot> = _snapshot.asStateFlow()

    private val _hapticEnabled = MutableStateFlow(true)
    val hapticEnabled: StateFlow<Boolean> = _hapticEnabled.asStateFlow()

    private val _pendingRateTarget = MutableStateFlow<PendingWristRateTarget?>(null)
    val pendingRateTarget: StateFlow<PendingWristRateTarget?> = _pendingRateTarget.asStateFlow()

    @Volatile
    private var loaded = false

    fun ensureLoaded(context: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            _hapticEnabled.value = prefs.getBoolean(KEY_HAPTIC_ENABLED, true)
            prefs.getString(KEY_PENDING_RATE_JSON, null)?.let { rawRate ->
                runCatching {
                    val obj = JSONObject(rawRate)
                    val id = obj.optString("tmdbId", "")
                    val title = obj.optString("title", "")
                    if (id.isNotBlank() && title.isNotBlank()) {
                        _pendingRateTarget.value = PendingWristRateTarget(
                            tmdbId = id,
                            title = title,
                            stingerCount = obj.optInt("stingers", 0)
                        )
                    }
                }
            }
            val raw = prefs.getString(KEY_JSON, null)
            if (!raw.isNullOrBlank()) {
                parseSnapshotJson(raw)?.let { _snapshot.value = it }
            }
            loaded = true
        }
    }

    fun setPendingRateTarget(context: Context, target: PendingWristRateTarget?) {
        _pendingRateTarget.value = target
        val editor = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
        if (target == null) {
            editor.remove(KEY_PENDING_RATE_JSON)
        } else {
            val raw = JSONObject().apply {
                put("tmdbId", target.tmdbId)
                put("title", target.title)
                put("stingers", target.stingerCount)
            }.toString()
            editor.putString(KEY_PENDING_RATE_JSON, raw)
        }
        editor.apply()
    }

    fun setTheaterHapticEnabled(context: Context, enabled: Boolean) {
        _hapticEnabled.value = enabled
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_HAPTIC_ENABLED, enabled)
            .apply()
        scheduleOrCancelTheaterHaptic(context.applicationContext, _snapshot.value)
    }

    fun applyIncomingJson(context: Context, rawJson: String) {
        ensureLoaded(context)
        val parsed = parseSnapshotJson(rawJson) ?: return
        runCatching {
            val obj = JSONObject(rawJson)
            if (obj.has("theaterHapticsEnabled")) {
                val remoteHapticPref = obj.optBoolean("theaterHapticsEnabled", true)
                _hapticEnabled.value = remoteHapticPref
                context.applicationContext
                    .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putBoolean(KEY_HAPTIC_ENABLED, remoteHapticPref)
                    .apply()
            }
        }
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
     * Wave 5 #1: Pure waveform generator for dark-theater wrist stinger alerts.
     * - 0 stingers: subtle double micro-tap (65ms + 65ms) = "0 stingers, safe to leave".
     * - 1..5 stingers: N distinct crisp 280ms pulses separated by 240ms pauses so you can
     *   count exact post-credits scenes in a dark auditorium without lighting the watch face.
     */
    fun buildStingerHapticWaveform(stingerCount: Int): Pair<LongArray, IntArray> {
        val clamped = stingerCount.coerceIn(0, 5)
        if (clamped == 0) {
            return longArrayOf(0L, 65L, 95L, 65L) to intArrayOf(0, 115, 0, 115)
        }
        val timings = LongArray(clamped * 2) { idx ->
            when {
                idx == 0 -> 0L
                idx % 2 == 1 -> 280L
                else -> 240L
            }
        }
        val amplitudes = IntArray(clamped * 2) { idx ->
            if (idx % 2 == 1) 240 else 0
        }
        return timings to amplitudes
    }

    fun triggerTestStingerHaptic(context: Context, stingerCount: Int) {
        runCatching {
            val vibrator = context.getSystemService(Vibrator::class.java) ?: return
            val (timings, amplitudes) = buildStingerHapticWaveform(stingerCount)
            val effect = if (vibrator.hasAmplitudeControl()) {
                VibrationEffect.createWaveform(timings, amplitudes, -1)
            } else {
                VibrationEffect.createWaveform(timings, -1)
            }
            vibrator.vibrate(effect)
        }
    }

    /**
     * Wave 5 #1: Schedules a silent dark-theater wrist haptic alert 2 minutes before credits roll.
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
            if (_hapticEnabled.value && snap.theaterTitle.isNotBlank() && triggerAtMs > System.currentTimeMillis()) {
                alarmMgr.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pending)
            } else {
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
        if (!stepEpisode) {
            setPendingRateTarget(
                context,
                PendingWristRateTarget(
                    tmdbId = current.upNextId,
                    title = current.upNextTitle,
                    stingerCount = current.upNextStingers
                )
            )
        }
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

        return sendPayloadToPhone(context, PATH_ADVANCE_UP_NEXT, payload)
    }

    /**
     * Wave 5 #3: Sends a 1-tap wrist personal star rating (`0.5..5.0★`) and optional stinger verification back to Room.
     */
    suspend fun sendQuickRatingToPhone(
        context: Context,
        tmdbId: String,
        ratingFiveStar: Float,
        stingersVerified: Boolean = false
    ): Boolean {
        if (tmdbId.isBlank()) return false
        setPendingRateTarget(context, null)
        val payload = JSONObject().apply {
            put("tmdbId", tmdbId)
            put("rating", ratingFiveStar.toDouble())
            put("stingersVerified", stingersVerified)
        }.toString().toByteArray(Charsets.UTF_8)
        return sendPayloadToPhone(context, PATH_RATE_TITLE, payload)
    }

    suspend fun sendUndoWatchToPhone(context: Context, tmdbId: String): Boolean {
        if (tmdbId.isBlank()) return false
        setPendingRateTarget(context, null)
        val payload = JSONObject().apply {
            put("tmdbId", tmdbId)
        }.toString().toByteArray(Charsets.UTF_8)
        return sendPayloadToPhone(context, PATH_UNDO_WATCH, payload)
    }

    /**
     * Wave 5 #1: Controls Theater Stinger Mode directly from Pixel Watch 4 (`start`, `extend_5m`, `complete`, `stop`).
     */
    suspend fun sendTheaterControlToPhone(
        context: Context,
        action: String,
        tmdbId: String = "",
        trailerOffsetMin: Int = 0
    ): Boolean {
        ensureLoaded(context)
        val current = _snapshot.value
        when (action) {
            "extend_5m" -> if (current.hasActiveTheaterSession) {
                val updated = current.copy(theaterEndMs = current.theaterEndMs + 300_000L)
                _snapshot.value = updated
                scheduleOrCancelTheaterHaptic(context.applicationContext, updated)
                refreshTiles(context)
                refreshComplications(context)
            }
            "stop", "complete" -> {
                if (action == "complete" && current.theaterId.isNotBlank()) {
                    setPendingRateTarget(
                        context,
                        PendingWristRateTarget(
                            tmdbId = current.theaterId,
                            title = current.theaterTitle,
                            stingerCount = current.theaterStingers
                        )
                    )
                }
                val cleared = current.copy(theaterId = "", theaterTitle = "", theaterEndMs = 0L)
                _snapshot.value = cleared
                scheduleOrCancelTheaterHaptic(context.applicationContext, cleared)
                refreshTiles(context)
                refreshComplications(context)
            }
        }

        val payload = JSONObject().apply {
            put("action", action)
            put("tmdbId", tmdbId)
            put("trailerOffsetMin", trailerOffsetMin)
        }.toString().toByteArray(Charsets.UTF_8)
        return sendPayloadToPhone(context, PATH_THEATER_CONTROL, payload)
    }

    suspend fun sendOpenPrepOnPhone(context: Context, tmdbId: String): Boolean {
        if (tmdbId.isBlank()) return false
        val payload = JSONObject().apply {
            put("tmdbId", tmdbId)
        }.toString().toByteArray(Charsets.UTF_8)
        return sendPayloadToPhone(context, PATH_OPEN_PREP_ON_PHONE, payload)
    }

    private suspend fun sendPayloadToPhone(
        context: Context,
        path: String,
        payload: ByteArray
    ): Boolean {
        return runCatching {
            val appCtx = context.applicationContext
            val nodes = Wearable.getNodeClient(appCtx).connectedNodes.await()
            if (nodes.isEmpty()) return@runCatching false
            val msgClient = Wearable.getMessageClient(appCtx)
            for (node in nodes) {
                msgClient.sendMessage(node.id, path, payload).await()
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
                                    tmdbId = p.optString("tmdbId", ""),
                                    title = title,
                                    date = p.optString("date", ""),
                                    daysRemaining = p.optLong("days", 0L),
                                    earth = p.optString("earth", "Earth-616"),
                                    prereqReadyPct = p.optInt("readyPct", 100).coerceIn(0, 100),
                                    mediaBadge = p.optString("mediaBadge", "FILM")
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
                streakDays = obj.optInt("streakDays", 0).coerceAtLeast(0),
                profileBadge = obj.optString("profileBadge", "616").ifBlank { "616" },
                profileName = obj.optString("profileName", "Primary Canon"),
                updatedAtEpochMs = obj.optLong("updatedAt", System.currentTimeMillis()),
                upNextId = obj.optString("upNextId", ""),
                upNextTitle = obj.optString("upNextTitle", "All Caught Up!"),
                upNextEarth = obj.optString("upNextEarth", "Earth-616"),
                upNextYear = yearVal,
                upNextIsTv = obj.optBoolean("upNextIsTv", false),
                upNextWatchedEps = obj.optInt("upNextWatchedEps", 0),
                upNextTotalEps = obj.optInt("upNextTotalEps", 1).coerceAtLeast(1),
                upNextEpRange = obj.optString("upNextEpRange", ""),
                upNextRuntimeMin = obj.optInt("upNextRuntimeMin", 120).coerceAtLeast(15),
                upNextStingers = obj.optInt("upNextStingers", 0),
                theaterId = obj.optString("theaterId", ""),
                theaterTitle = obj.optString("theaterTitle", ""),
                theaterEndMs = obj.optLong("theaterEndMs", 0L),
                theaterStingers = obj.optInt("theaterStingers", 0),
                theaterTrailerOffsetMin = obj.optInt("theaterTrailerOffsetMin", 0),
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
 * - 0 stingers: subtle double micro-tap (65ms + 65ms)
 * - 1..5 stingers: N distinct 280ms pulses separated by 240ms pauses
 */
class WatchTheaterHapticReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val stingers = intent.getIntExtra("stingers", 0).coerceIn(0, 5)
        WatchStateStore.triggerTestStingerHaptic(context, stingers)
    }
}
