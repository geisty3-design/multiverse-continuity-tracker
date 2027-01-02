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
import java.util.UUID

data class WatchPremiereItem(
    val tmdbId: String = "",
    val title: String,
    val date: String,
    val daysRemaining: Long,
    val earth: String = "Earth-616",
    val prereqReadyPct: Int = 100,
    val mediaBadge: String = "FILM"
)

data class WatchQueueItem(
    val tmdbId: String,
    val title: String,
    val earth: String = "Earth-616",
    val year: Int? = null,
    val isTv: Boolean = false,
    val watchedEps: Int = 0,
    val totalEps: Int = 1,
    val epRange: String = "",
    val runtimeMin: Int = 120,
    val stingers: Int = 0
) {
    val canAdvanceEpisode: Boolean
        get() = isTv && totalEps > 1 && (watchedEps + 1) < totalEps

    val stingerGuidanceCompact: String
        get() = when {
            isTv -> if (epRange.isNotBlank()) epRange else "Ep $watchedEps/$totalEps"
            stingers <= 0 -> "${runtimeMin}m • 0 Stingers"
            stingers == 1 -> "${runtimeMin}m • 1 Stinger"
            else -> "${runtimeMin}m • $stingers Stingers"
        }
}

data class OfflineWristMutation(
    val id: String = UUID.randomUUID().toString().take(8),
    val type: String, // "advance_episode", "mark_watched", "rate_title", "undo_watch"
    val tmdbId: String,
    val title: String = "",
    val rating: Float = 0f,
    val stingersVerified: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis()
)

data class PendingWristRateTarget(
    val tmdbId: String,
    val title: String,
    val stingerCount: Int = 0
)

data class WatchMultiverseSnapshot(
    val watchedCount: Int = 0,
    val totalCount: Int = 199,
    val streakDays: Int = 0,
    val profileBadge: String = "616",
    val profileName: String = "Primary Canon",
    val cutPackTitle: String = "",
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
    val offlineQueue: List<WatchQueueItem> = emptyList(),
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
    const val PATH_FLUSH_OFFLINE_JOURNAL = "/multiverse/flush_offline_journal"

    private const val PREFS_NAME = "multiverse_watch_store"
    private const val KEY_JSON = "snapshot_json"
    private const val KEY_HAPTIC_ENABLED = "theater_haptic_enabled"
    private const val KEY_PENDING_RATE_JSON = "pending_rate_json"
    private const val KEY_OFFLINE_JOURNAL_JSON = "offline_journal_json"

    private val bgScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _snapshot = MutableStateFlow(WatchMultiverseSnapshot())
    val snapshot: StateFlow<WatchMultiverseSnapshot> = _snapshot.asStateFlow()

    private val _hapticEnabled = MutableStateFlow(true)
    val hapticEnabled: StateFlow<Boolean> = _hapticEnabled.asStateFlow()

    private val _pendingRateTarget = MutableStateFlow<PendingWristRateTarget?>(null)
    val pendingRateTarget: StateFlow<PendingWristRateTarget?> = _pendingRateTarget.asStateFlow()

    private val _offlineJournal = MutableStateFlow<List<OfflineWristMutation>>(emptyList())
    val offlineJournal: StateFlow<List<OfflineWristMutation>> = _offlineJournal.asStateFlow()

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
            prefs.getString(KEY_OFFLINE_JOURNAL_JSON, null)?.let { rawJournal ->
                _offlineJournal.value = parseOfflineJournalJson(rawJournal)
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

    private fun persistLocalSnapshot(context: Context, snap: WatchMultiverseSnapshot) {
        _snapshot.value = snap
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_JSON, serializeSnapshotJson(snap))
            .apply()
    }

    private fun appendOfflineMutation(context: Context, mutation: OfflineWristMutation) {
        val updated = (_offlineJournal.value + mutation).takeLast(80)
        _offlineJournal.value = updated
        saveOfflineJournal(context, updated)
    }

    private fun saveOfflineJournal(context: Context, entries: List<OfflineWristMutation>) {
        val editor = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
        if (entries.isEmpty()) {
            editor.remove(KEY_OFFLINE_JOURNAL_JSON)
        } else {
            val arr = JSONArray()
            entries.forEach { entry ->
                arr.put(
                    JSONObject().apply {
                        put("id", entry.id)
                        put("type", entry.type)
                        put("tmdbId", entry.tmdbId)
                        put("title", entry.title)
                        put("rating", entry.rating.toDouble())
                        put("stingersVerified", entry.stingersVerified)
                        put("createdAtMs", entry.createdAtMs)
                    }
                )
            }
            editor.putString(KEY_OFFLINE_JOURNAL_JSON, arr.toString())
        }
        editor.apply()
    }

    fun parseOfflineJournalJson(raw: String): List<OfflineWristMutation> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val type = obj.optString("type")
                    val id = obj.optString("tmdbId")
                    if (type.isNotBlank() && id.isNotBlank()) {
                        add(
                            OfflineWristMutation(
                                id = obj.optString("id", UUID.randomUUID().toString().take(8)),
                                type = type,
                                tmdbId = id,
                                title = obj.optString("title", ""),
                                rating = obj.optDouble("rating", 0.0).toFloat(),
                                stingersVerified = obj.optBoolean("stingersVerified", false),
                                createdAtMs = obj.optLong("createdAtMs", 0L)
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    /**
     * Replays any un-flushed offline wrist mutations onto a newly received phone snapshot so
     * phone-free progress is never lost before `PATH_FLUSH_OFFLINE_JOURNAL` completes.
     */
    fun replayJournalOnSnapshot(
        base: WatchMultiverseSnapshot,
        mutations: List<OfflineWristMutation>
    ): WatchMultiverseSnapshot {
        var cur = base
        for (m in mutations) {
            when (m.type) {
                "advance_episode" -> cur = applyOptimisticStep(cur, m.tmdbId, forceEpisodeStep = true)
                "mark_watched" -> cur = applyOptimisticStep(cur, m.tmdbId, forceEpisodeStep = false)
                "undo_watch" -> {
                    cur = cur.copy(
                        watchedCount = (cur.watchedCount - 1).coerceAtLeast(0),
                        updatedAtEpochMs = System.currentTimeMillis()
                    )
                }
            }
        }
        return cur
    }

    private fun applyOptimisticStep(
        current: WatchMultiverseSnapshot,
        targetTmdbId: String,
        forceEpisodeStep: Boolean? = null
    ): WatchMultiverseSnapshot {
        val queueIdx = current.offlineQueue.indexOfFirst { it.tmdbId == targetTmdbId }
        val targetQueueItem = current.offlineQueue.getOrNull(queueIdx)
        val isTargetUpNext = current.upNextId == targetTmdbId

        val stepEpisode = forceEpisodeStep ?: when {
            targetQueueItem != null -> targetQueueItem.canAdvanceEpisode
            isTargetUpNext -> current.canAdvanceEpisode
            else -> false
        }

        if (stepEpisode) {
            val updatedQueue = if (queueIdx >= 0 && targetQueueItem != null) {
                current.offlineQueue.toMutableList().apply {
                    this[queueIdx] = targetQueueItem.copy(watchedEps = targetQueueItem.watchedEps + 1)
                }
            } else {
                current.offlineQueue
            }
            return current.copy(
                upNextWatchedEps = if (isTargetUpNext) current.upNextWatchedEps + 1 else current.upNextWatchedEps,
                offlineQueue = updatedQueue,
                updatedAtEpochMs = System.currentTimeMillis()
            )
        } else {
            val remainingQueue = current.offlineQueue.filterNot { it.tmdbId == targetTmdbId }
            val nextHead = remainingQueue.firstOrNull()
            return if (isTargetUpNext || current.upNextId.isBlank()) {
                if (nextHead != null) {
                    current.copy(
                        watchedCount = (current.watchedCount + 1).coerceAtMost(current.totalCount),
                        upNextId = nextHead.tmdbId,
                        upNextTitle = nextHead.title,
                        upNextEarth = nextHead.earth,
                        upNextYear = nextHead.year,
                        upNextIsTv = nextHead.isTv,
                        upNextWatchedEps = nextHead.watchedEps,
                        upNextTotalEps = nextHead.totalEps,
                        upNextEpRange = nextHead.epRange,
                        upNextRuntimeMin = nextHead.runtimeMin,
                        upNextStingers = nextHead.stingers,
                        offlineQueue = remainingQueue,
                        updatedAtEpochMs = System.currentTimeMillis()
                    )
                } else {
                    current.copy(
                        watchedCount = (current.watchedCount + 1).coerceAtMost(current.totalCount),
                        upNextId = "",
                        upNextTitle = "Offline Queue Complete • Sync Phone",
                        offlineQueue = emptyList(),
                        updatedAtEpochMs = System.currentTimeMillis()
                    )
                }
            } else {
                current.copy(
                    watchedCount = (current.watchedCount + 1).coerceAtMost(current.totalCount),
                    offlineQueue = remainingQueue,
                    updatedAtEpochMs = System.currentTimeMillis()
                )
            }
        }
    }

    fun applyIncomingJson(context: Context, rawJson: String) {
        ensureLoaded(context)
        val parsedRaw = parseSnapshotJson(rawJson) ?: return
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
        val pending = _offlineJournal.value
        val effective = if (pending.isNotEmpty()) {
            bgScope.launch { flushOfflineJournalToPhone(context.applicationContext) }
            replayJournalOnSnapshot(parsedRaw, pending)
        } else {
            parsedRaw
        }
        persistLocalSnapshot(context, effective)
        loaded = true
        scheduleOrCancelTheaterHaptic(context.applicationContext, effective)
        refreshComplications(context)
        refreshTiles(context)
    }

    /**
     * Major Wave 20 (#2): Replays any phone-free queued wrist episodes, watch logs, or star ratings
     * back to the Phone's Room database whenever connectivity resumes.
     */
    suspend fun flushOfflineJournalToPhone(context: Context): Boolean {
        ensureLoaded(context)
        val pending = _offlineJournal.value
        if (pending.isEmpty()) return true

        val actionsJson = JSONArray()
        pending.forEach { entry ->
            actionsJson.put(
                JSONObject().apply {
                    put("id", entry.id)
                    put("type", entry.type)
                    put("tmdbId", entry.tmdbId)
                    put("rating", entry.rating.toDouble())
                    put("stingersVerified", entry.stingersVerified)
                }
            )
        }
        val payload = JSONObject().apply {
            put("actions", actionsJson)
        }.toString().toByteArray(Charsets.UTF_8)

        val delivered = sendPayloadToPhone(context, PATH_FLUSH_OFFLINE_JOURNAL, payload)
        if (delivered) {
            _offlineJournal.value = emptyList()
            saveOfflineJournal(context, emptyList())
        }
        return delivered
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
            // First replay any queued offline wrist actions so Phone Room reflects offline progress!
            val journalFlushed = flushOfflineJournalToPhone(appCtx)

            if (journalFlushed) {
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
            }

            val nodes = Wearable.getNodeClient(appCtx).connectedNodes.await()
            if (nodes.isEmpty()) return@runCatching false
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
        return advanceQueueItemAndNotifyPhone(
            context = context,
            targetTmdbId = current.upNextId,
            targetTitle = current.upNextTitle,
            targetStingers = current.upNextStingers,
            stepEpisode = current.canAdvanceEpisode
        )
    }

    /**
     * Major Wave 20 (#2): Advances `Up Next` OR any chapter in the 15-item Standalone Queue.
     * Immediately promotes the next cached chapter on the wrist and queues a write-back journal entry if phone-free!
     */
    suspend fun advanceQueueItemAndNotifyPhone(
        context: Context,
        targetTmdbId: String,
        targetTitle: String,
        targetStingers: Int,
        stepEpisode: Boolean
    ): Boolean {
        ensureLoaded(context)
        if (targetTmdbId.isBlank()) return false

        if (!stepEpisode) {
            setPendingRateTarget(
                context,
                PendingWristRateTarget(
                    tmdbId = targetTmdbId,
                    title = targetTitle,
                    stingerCount = targetStingers
                )
            )
        }

        val optimistic = applyOptimisticStep(_snapshot.value, targetTmdbId, forceEpisodeStep = stepEpisode)
        persistLocalSnapshot(context, optimistic)
        refreshComplications(context)
        refreshTiles(context)

        flushOfflineJournalToPhone(context)

        val payload = JSONObject().apply {
            put("tmdbId", targetTmdbId)
            put("isEpisodeStep", stepEpisode)
        }.toString().toByteArray(Charsets.UTF_8)

        val delivered = sendPayloadToPhone(context, PATH_ADVANCE_UP_NEXT, payload)
        if (!delivered) {
            appendOfflineMutation(
                context,
                OfflineWristMutation(
                    type = if (stepEpisode) "advance_episode" else "mark_watched",
                    tmdbId = targetTmdbId,
                    title = targetTitle
                )
            )
        }
        return delivered
    }

    /**
     * Wave 5 #3 + Wave 20 #2: Sends a 1-tap wrist personal star rating (`0.5..5.0★`) and optional stinger verification
     * back to Room, or queues it in the standalone offline journal when phone-free.
     */
    suspend fun sendQuickRatingToPhone(
        context: Context,
        tmdbId: String,
        ratingFiveStar: Float,
        stingersVerified: Boolean = false
    ): Boolean {
        ensureLoaded(context)
        if (tmdbId.isBlank()) return false
        val rateTitle = _pendingRateTarget.value?.title.orEmpty()
        setPendingRateTarget(context, null)
        flushOfflineJournalToPhone(context)

        val payload = JSONObject().apply {
            put("tmdbId", tmdbId)
            put("rating", ratingFiveStar.toDouble())
            put("stingersVerified", stingersVerified)
        }.toString().toByteArray(Charsets.UTF_8)

        val delivered = sendPayloadToPhone(context, PATH_RATE_TITLE, payload)
        if (!delivered) {
            appendOfflineMutation(
                context,
                OfflineWristMutation(
                    type = "rate_title",
                    tmdbId = tmdbId,
                    title = rateTitle,
                    rating = ratingFiveStar,
                    stingersVerified = stingersVerified
                )
            )
        }
        return delivered
    }

    suspend fun sendUndoWatchToPhone(context: Context, tmdbId: String): Boolean {
        ensureLoaded(context)
        if (tmdbId.isBlank()) return false
        setPendingRateTarget(context, null)
        val cur = _snapshot.value
        persistLocalSnapshot(
            context,
            cur.copy(
                watchedCount = (cur.watchedCount - 1).coerceAtLeast(0),
                updatedAtEpochMs = System.currentTimeMillis()
            )
        )
        flushOfflineJournalToPhone(context)

        val payload = JSONObject().apply {
            put("tmdbId", tmdbId)
        }.toString().toByteArray(Charsets.UTF_8)

        val delivered = sendPayloadToPhone(context, PATH_UNDO_WATCH, payload)
        if (!delivered) {
            appendOfflineMutation(
                context,
                OfflineWristMutation(
                    type = "undo_watch",
                    tmdbId = tmdbId
                )
            )
        }
        return delivered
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
                persistLocalSnapshot(context, updated)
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
                persistLocalSnapshot(context, cleared)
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
        val delivered = sendPayloadToPhone(context, PATH_THEATER_CONTROL, payload)
        if (!delivered && action == "complete" && current.theaterId.isNotBlank()) {
            appendOfflineMutation(
                context,
                OfflineWristMutation(
                    type = "mark_watched",
                    tmdbId = current.theaterId,
                    title = current.theaterTitle
                )
            )
        }
        return delivered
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

    fun serializeSnapshotJson(snap: WatchMultiverseSnapshot): String {
        val premieresArr = JSONArray()
        snap.premieres.forEach { p ->
            premieresArr.put(
                JSONObject().apply {
                    put("tmdbId", p.tmdbId)
                    put("title", p.title)
                    put("date", p.date)
                    put("days", p.daysRemaining)
                    put("earth", p.earth)
                    put("readyPct", p.prereqReadyPct)
                    put("mediaBadge", p.mediaBadge)
                }
            )
        }
        val queueArr = JSONArray()
        snap.offlineQueue.forEach { q ->
            queueArr.put(
                JSONObject().apply {
                    put("tmdbId", q.tmdbId)
                    put("title", q.title)
                    put("earth", q.earth)
                    q.year?.let { put("year", it) }
                    put("isTv", q.isTv)
                    put("watchedEps", q.watchedEps)
                    put("totalEps", q.totalEps)
                    put("epRange", q.epRange)
                    put("runtimeMin", q.runtimeMin)
                    put("stingers", q.stingers)
                }
            )
        }
        return JSONObject().apply {
            put("watchedCount", snap.watchedCount)
            put("totalCount", snap.totalCount)
            put("streakDays", snap.streakDays)
            put("profileBadge", snap.profileBadge)
            put("profileName", snap.profileName)
            put("cutPackTitle", snap.cutPackTitle)
            put("updatedAt", snap.updatedAtEpochMs)
            put("upNextId", snap.upNextId)
            put("upNextTitle", snap.upNextTitle)
            put("upNextEarth", snap.upNextEarth)
            snap.upNextYear?.let { put("upNextYear", it) }
            put("upNextIsTv", snap.upNextIsTv)
            put("upNextWatchedEps", snap.upNextWatchedEps)
            put("upNextTotalEps", snap.upNextTotalEps)
            put("upNextEpRange", snap.upNextEpRange)
            put("upNextRuntimeMin", snap.upNextRuntimeMin)
            put("upNextStingers", snap.upNextStingers)
            put("theaterId", snap.theaterId)
            put("theaterTitle", snap.theaterTitle)
            put("theaterEndMs", snap.theaterEndMs)
            put("theaterStingers", snap.theaterStingers)
            put("theaterTrailerOffsetMin", snap.theaterTrailerOffsetMin)
            put("theaterFinishClock", snap.theaterFinishClock)
            put("premieres", premieresArr)
            put("offlineQueue", queueArr)
        }.toString()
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
            val queueArr: JSONArray? = obj.optJSONArray("offlineQueue")
            val offlineQueue = buildList {
                if (queueArr != null) {
                    for (i in 0 until queueArr.length()) {
                        val q = queueArr.optJSONObject(i) ?: continue
                        val id = q.optString("tmdbId")
                        val title = q.optString("title")
                        if (id.isNotBlank() && title.isNotBlank()) {
                            val qYear = if (q.has("year") && !q.isNull("year")) q.optInt("year") else null
                            add(
                                WatchQueueItem(
                                    tmdbId = id,
                                    title = title,
                                    earth = q.optString("earth", "Earth-616"),
                                    year = qYear,
                                    isTv = q.optBoolean("isTv", false),
                                    watchedEps = q.optInt("watchedEps", 0),
                                    totalEps = q.optInt("totalEps", 1).coerceAtLeast(1),
                                    epRange = q.optString("epRange", ""),
                                    runtimeMin = q.optInt("runtimeMin", 120).coerceAtLeast(10),
                                    stingers = q.optInt("stingers", 0)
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
                totalCount = obj.optInt("totalCount", 199).coerceAtLeast(1),
                streakDays = obj.optInt("streakDays", 0).coerceAtLeast(0),
                profileBadge = obj.optString("profileBadge", "616").ifBlank { "616" },
                profileName = obj.optString("profileName", "Primary Canon"),
                cutPackTitle = obj.optString("cutPackTitle", ""),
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
                offlineQueue = offlineQueue,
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
