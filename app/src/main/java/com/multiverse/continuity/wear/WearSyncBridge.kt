package com.multiverse.continuity.wear

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import com.google.android.gms.wearable.WearableListenerService
import com.multiverse.continuity.MainActivity
import com.multiverse.continuity.MultiverseApplication
import com.multiverse.continuity.R
import com.multiverse.continuity.core.model.MediaType
import com.multiverse.continuity.data.local.entity.TimelineEntryRelation
import com.multiverse.continuity.data.local.entity.UserWatchStateEntity
import com.multiverse.continuity.domain.continuity.ContinuityGraphAnalyzer
import com.multiverse.continuity.widget.MultiverseUpNextWidgetProvider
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
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

data class TheaterStingerSession(
    val tmdbId: String,
    val title: String,
    val startedAtEpochMs: Long,
    val endAtEpochMs: Long,
    val postCreditsCount: Int,
    val trailerOffsetMinutes: Int = 0
) {
    val spoilerFreeSeatGuidance: String
        get() = when {
            postCreditsCount <= 0 -> "0 Post-Credits Scenes • Safe to leave when credits roll"
            postCreditsCount == 1 -> "Stay Seated: 1 Mid/Post-Credits Stinger"
            postCreditsCount == 2 -> "Stay Seated: 1 Mid-Credits + 1 End Post-Credits Stinger"
            else -> "Stay Seated: $postCreditsCount Credits Stingers"
        }

    val compactLockScreenGuidance: String
        get() = when {
            postCreditsCount <= 0 -> "0 Stingers • Safe to leave"
            postCreditsCount == 1 -> "Stay Seated • 1 Credits Stinger"
            postCreditsCount == 2 -> "Stay Seated • Mid + End Stingers"
            else -> "Stay Seated • $postCreditsCount Stingers"
        }

    fun formattedFinishClock(): String {
        val fmt = DateTimeFormatter.ofPattern("h:mm a").withZone(ZoneId.systemDefault())
        return fmt.format(Instant.ofEpochMilli(endAtEpochMs))
    }

    fun totalDurationMinutes(): Int =
        (((endAtEpochMs - startedAtEpochMs).coerceAtLeast(60_000L)) / 60_000L).toInt()

    fun elapsedMinutes(nowMs: Long = System.currentTimeMillis()): Int =
        (((nowMs - startedAtEpochMs).coerceAtLeast(0L)) / 60_000L).toInt()
            .coerceAtMost(totalDurationMinutes())

    fun remainingMinutes(nowMs: Long = System.currentTimeMillis()): Int =
        (((endAtEpochMs - nowMs).coerceAtLeast(0L)) / 60_000L).toInt()
}

object WearSyncBridge {
    const val PATH_WATCH_SNAPSHOT = "/multiverse/watch_snapshot"
    const val PATH_ADVANCE_UP_NEXT = "/multiverse/advance_up_next"
    const val PATH_RATE_TITLE = "/multiverse/rate_title"
    const val PATH_UNDO_WATCH = "/multiverse/undo_watch"
    const val PATH_THEATER_CONTROL = "/multiverse/theater_control"
    const val PATH_OPEN_PREP_ON_PHONE = "/multiverse/open_prep_on_phone"
    const val PATH_REQUEST_SYNC = "/multiverse/request_sync"
    const val PATH_FLUSH_OFFLINE_JOURNAL = "/multiverse/flush_offline_journal"

    const val ACTION_THEATER_EXTEND_5M = "com.multiverse.continuity.ACTION_THEATER_EXTEND_5M"
    const val ACTION_THEATER_COMPLETE = "com.multiverse.continuity.ACTION_THEATER_COMPLETE"
    const val ACTION_THEATER_STOP = "com.multiverse.continuity.ACTION_THEATER_STOP"

    private const val THEATER_CHANNEL_ID = "multiverse_theater_mode"
    private const val THEATER_NOTIFICATION_ID = 8804
    private const val THEATER_PREFS = "multiverse_theater_session_store"
    private const val KEY_ACTIVE_THEATER_JSON = "active_theater_json"

    private val _theaterSession = MutableStateFlow<TheaterStingerSession?>(null)
    val theaterSessionFlow: StateFlow<TheaterStingerSession?> = _theaterSession.asStateFlow()

    @Volatile
    private var sessionLoaded = false

    fun ensureSessionLoaded(context: Context) {
        if (sessionLoaded) return
        synchronized(this) {
            if (sessionLoaded) return
            val raw = context.applicationContext
                .getSharedPreferences(THEATER_PREFS, Context.MODE_PRIVATE)
                .getString(KEY_ACTIVE_THEATER_JSON, null)
            if (!raw.isNullOrBlank()) {
                runCatching {
                    val obj = JSONObject(raw)
                    val endMs = obj.optLong("endMs", 0L)
                    // Keep active if session ended less than 45 minutes ago
                    if (endMs > System.currentTimeMillis() - 2_700_000L) {
                        _theaterSession.value = TheaterStingerSession(
                            tmdbId = obj.optString("tmdbId", ""),
                            title = obj.optString("title", ""),
                            startedAtEpochMs = obj.optLong("startMs", System.currentTimeMillis()),
                            endAtEpochMs = endMs,
                            postCreditsCount = obj.optInt("stingers", 0),
                            trailerOffsetMinutes = obj.optInt("trailerOffset", 0)
                        )
                    }
                }
            }
            sessionLoaded = true
        }
    }

    private fun persistTheaterSession(context: Context, session: TheaterStingerSession?) {
        val editor = context.applicationContext
            .getSharedPreferences(THEATER_PREFS, Context.MODE_PRIVATE)
            .edit()
        if (session == null) {
            editor.remove(KEY_ACTIVE_THEATER_JSON)
        } else {
            val raw = JSONObject().apply {
                put("tmdbId", session.tmdbId)
                put("title", session.title)
                put("startMs", session.startedAtEpochMs)
                put("endMs", session.endAtEpochMs)
                put("stingers", session.postCreditsCount)
                put("trailerOffset", session.trailerOffsetMinutes)
            }.toString()
            editor.putString(KEY_ACTIVE_THEATER_JSON, raw)
        }
        editor.apply()
    }

    /**
     * Pure helper mirroring Pixel Watch 4's stinger haptic waveform timings so unit tests can
     * validate dark-theater pulse counts without Android framework dependencies.
     */
    fun computeStingerHapticTimings(stingerCount: Int): LongArray {
        val clamped = stingerCount.coerceIn(0, 5)
        if (clamped == 0) return longArrayOf(0L, 65L, 95L, 65L)
        return LongArray(clamped * 2) { idx ->
            when {
                idx == 0 -> 0L
                idx % 2 == 1 -> 280L
                else -> 240L
            }
        }
    }

    fun computeViewingStreakDays(
        activeEntries: List<TimelineEntryRelation>,
        today: LocalDate = LocalDate.now()
    ): Int {
        val watchedDates = activeEntries.flatMap { e ->
            val list = mutableListOf<LocalDate>()
            e.watchState?.watchedDate?.take(10)?.let { d ->
                runCatching { LocalDate.parse(d) }.getOrNull()?.let { list += it }
            }
            e.watchState?.rewatchHistoryDates?.forEach { d ->
                runCatching { LocalDate.parse(d.take(10)) }.getOrNull()?.let { list += it }
            }
            list
        }.toSet()

        var streak = 0
        var cursor = if (today in watchedDates) today else today.minusDays(1)
        while (cursor in watchedDates) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    fun startTheaterSession(
        context: Context,
        tmdbId: String,
        title: String,
        runtimeMinutes: Int,
        postCreditsCount: Int,
        trailerOffsetMinutes: Int = 0,
        scope: CoroutineScope
    ) {
        ensureSessionLoaded(context)
        val now = System.currentTimeMillis()
        val totalMinutes = runtimeMinutes.coerceAtLeast(15) + trailerOffsetMinutes.coerceIn(0, 60)
        val session = TheaterStingerSession(
            tmdbId = tmdbId,
            title = title,
            startedAtEpochMs = now,
            endAtEpochMs = now + totalMinutes * 60_000L,
            postCreditsCount = postCreditsCount.coerceAtLeast(0),
            trailerOffsetMinutes = trailerOffsetMinutes.coerceIn(0, 60)
        )
        _theaterSession.value = session
        persistTheaterSession(context, session)
        postSilentTheaterOngoingNotification(context.applicationContext, session)
        MultiverseUpNextWidgetProvider.refreshAllWidgets(context.applicationContext)
        scope.launch(Dispatchers.IO) {
            pushSnapshotToWatch(context.applicationContext)
        }
    }

    fun extendTheaterSessionByMinutes(
        context: Context,
        extraMinutes: Int = 5,
        scope: CoroutineScope
    ) {
        ensureSessionLoaded(context)
        val current = _theaterSession.value ?: return
        val updated = current.copy(
            endAtEpochMs = current.endAtEpochMs + (extraMinutes.coerceIn(1, 30) * 60_000L),
            trailerOffsetMinutes = current.trailerOffsetMinutes + extraMinutes.coerceIn(1, 30)
        )
        _theaterSession.value = updated
        persistTheaterSession(context, updated)
        postSilentTheaterOngoingNotification(context.applicationContext, updated)
        MultiverseUpNextWidgetProvider.refreshAllWidgets(context.applicationContext)
        scope.launch(Dispatchers.IO) {
            pushSnapshotToWatch(context.applicationContext)
        }
    }

    fun completeTheaterSessionAndMarkWatched(context: Context, scope: CoroutineScope) {
        ensureSessionLoaded(context)
        val current = _theaterSession.value
        _theaterSession.value = null
        persistTheaterSession(context, null)
        cancelTheaterOngoingNotification(context.applicationContext)
        scope.launch(Dispatchers.IO) {
            val app = context.applicationContext as MultiverseApplication
            if (current != null && current.tmdbId.isNotBlank()) {
                app.container.repository.ensureSeedCatalogLoaded()
                val existing = app.container.database.userWatchStateDao().getById(current.tmdbId)
                val updated = (existing ?: UserWatchStateEntity(
                    tmdbId = current.tmdbId,
                    isWatched = true,
                    watchedDate = LocalDate.now().toString()
                )).copy(
                    isWatched = true,
                    watchedDate = existing?.watchedDate?.ifBlank { LocalDate.now().toString() }
                        ?: LocalDate.now().toString(),
                    midCreditsWatched = current.postCreditsCount >= 1 || (existing?.midCreditsWatched == true),
                    postCreditsWatched = current.postCreditsCount >= 2 || (existing?.postCreditsWatched == true)
                )
                app.container.repository.saveUserWatchState(updated)
            }
            MultiverseUpNextWidgetProvider.refreshAllWidgets(context.applicationContext)
            pushSnapshotToWatch(context.applicationContext)
        }
    }

    fun clearTheaterSession(context: Context, scope: CoroutineScope) {
        ensureSessionLoaded(context)
        _theaterSession.value = null
        persistTheaterSession(context, null)
        cancelTheaterOngoingNotification(context.applicationContext)
        MultiverseUpNextWidgetProvider.refreshAllWidgets(context.applicationContext)
        scope.launch(Dispatchers.IO) {
            pushSnapshotToWatch(context.applicationContext)
        }
    }

    /**
     * Wave 5 #5: Silent Ongoing Lock-Screen Chronometer Pill showing live remaining runtime,
     * spoiler-free stinger count, and direct +5m Trailers / Done & Log / Stop actions.
     */
    fun postSilentTheaterOngoingNotification(context: Context, session: TheaterStingerSession) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                return
            }
            val nm = context.getSystemService(NotificationManager::class.java)
            if (nm != null && nm.getNotificationChannel(THEATER_CHANNEL_ID) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(
                        THEATER_CHANNEL_ID,
                        "In-Theater Stinger Companion",
                        NotificationManager.IMPORTANCE_LOW
                    ).apply {
                        description = "Silent lock-screen chronometer pill and post-credits stinger guidance"
                        setShowBadge(false)
                    }
                )
            }
            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPending = PendingIntent.getActivity(
                context,
                8805,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val extendPending = PendingIntent.getBroadcast(
                context,
                8806,
                Intent(context, TheaterNotificationActionReceiver::class.java).apply {
                    action = ACTION_THEATER_EXTEND_5M
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val completePending = PendingIntent.getBroadcast(
                context,
                8807,
                Intent(context, TheaterNotificationActionReceiver::class.java).apply {
                    action = ACTION_THEATER_COMPLETE
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val stopPending = PendingIntent.getBroadcast(
                context,
                8808,
                Intent(context, TheaterNotificationActionReceiver::class.java).apply {
                    action = ACTION_THEATER_STOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val trailerSuffix = if (session.trailerOffsetMinutes > 0) {
                " (+${session.trailerOffsetMinutes}m trailers)"
            } else {
                ""
            }
            val expandedDetails = "${session.spoilerFreeSeatGuidance}\n" +
                "Credits roll ~${session.formattedFinishClock()}$trailerSuffix • Pixel Watch 4 silent 2m wrist haptic armed."

            val notification = NotificationCompat.Builder(context, THEATER_CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher_round)
                .setSubText(session.compactLockScreenGuidance)
                .setContentTitle("${session.title} • ~${session.formattedFinishClock()}")
                .setContentText(session.spoilerFreeSeatGuidance)
                .setStyle(NotificationCompat.BigTextStyle().bigText(expandedDetails))
                .setWhen(session.endAtEpochMs)
                .setShowWhen(true)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
                .setProgress(session.totalDurationMinutes(), session.elapsedMinutes(), false)
                .setCategory(NotificationCompat.CATEGORY_PROGRESS)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setSilent(true)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setContentIntent(openPending)
                .addAction(0, "+5m Trailers", extendPending)
                .addAction(0, "✓ Done & Log", completePending)
                .addAction(0, "Stop", stopPending)
                .build()
            NotificationManagerCompat.from(context).notify(THEATER_NOTIFICATION_ID, notification)
        }
    }

    private fun cancelTheaterOngoingNotification(context: Context) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(THEATER_NOTIFICATION_ID)
        }
    }

    suspend fun pushSnapshotToWatch(context: Context) {
        runCatching {
            ensureSessionLoaded(context)
            val app = context.applicationContext as MultiverseApplication
            val settings = app.container.settingsDataStore.getSnapshot()
            val all = app.container.database.mediaCatalogDao().getAllTimelineEntriesSnapshot()
            val baseActive = all
                .filter {
                    com.multiverse.continuity.domain.continuity.AlternateCutAndBranchEngine.isEntryEnabledByBranchMatrix(
                        catalog = it.catalog,
                        includeExpandedLegacyLayer = settings.includeExpandedLegacyLayer,
                        disabledBranchesCsv = settings.disabledMultiverseBranchesCsv
                    )
                }
                .filter { !settings.kidSafeFamilyMode || !com.multiverse.continuity.core.model.ContentAdvisoryCatalog.isMatureRestricted(it.catalog) }
                .sortedWith(
                    compareBy({ it.effectiveNarrativeSortKey }, { it.catalog.releaseDate ?: "9999-12-31" })
                )

            val activeCutPack = com.multiverse.continuity.domain.continuity.ChronologyCutWorkshopEngine.findPackById(
                packId = settings.activeChronologyCutPackId,
                customPacksJson = settings.customChronologyPacksJson
            )
            val active = com.multiverse.continuity.domain.continuity.ChronologyCutWorkshopEngine.applyPackOverlay(
                entries = baseActive,
                pack = activeCutPack
            )

            val snoozeRules = com.multiverse.continuity.domain.continuity.SmartQueueAndSearchEngine
                .parseActiveSnoozeRules(settings.snoozedQueueRulesJson)

            val watched = active.count { it.isWatched }
            val total = active.size
            val upNext = com.multiverse.continuity.domain.continuity.SmartQueueAndSearchEngine
                .resolveEffectiveUpNext(active, snoozeRules)
            val today = LocalDate.now()
            val streakDays = computeViewingStreakDays(active, today)

            // Major Wave 20 (#2): Pack 15-item standalone offline saga queue (unsnoozed unwatched first)
            val unsnoozedUnwatched = active.filter { entry ->
                !entry.isWatched && !com.multiverse.continuity.domain.continuity.SmartQueueAndSearchEngine.isEntrySnoozed(entry, snoozeRules)
            }
            val snoozedUnwatched = if (unsnoozedUnwatched.size < 15) {
                active.filter { entry ->
                    !entry.isWatched && com.multiverse.continuity.domain.continuity.SmartQueueAndSearchEngine.isEntrySnoozed(entry, snoozeRules)
                }
            } else {
                emptyList()
            }
            val offlineQueueJson = JSONArray()
            (unsnoozedUnwatched + snoozedUnwatched).distinctBy { it.catalog.tmdbId }.take(15).forEach { entry ->
                offlineQueueJson.put(
                    JSONObject().apply {
                        put("tmdbId", entry.catalog.tmdbId)
                        put("title", entry.catalog.title)
                        put("earth", entry.catalog.earthId.canonicalName)
                        entry.catalog.inUniverseYearStart?.let { put("year", it) }
                        put("isTv", entry.isTvMultiEpisode)
                        put("watchedEps", entry.effectiveWatchedEpisodes)
                        put("totalEps", entry.totalEpisodes)
                        put("epRange", entry.catalog.episodeRangeLabel)
                        put("runtimeMin", entry.catalog.runtimeMinutes)
                        put("stingers", entry.catalog.postCreditsCount)
                    }
                )
            }

            val premieresJson = JSONArray()
            active.mapNotNull { entry ->
                val raw = entry.catalog.releaseDate?.takeIf { it.length >= 10 } ?: return@mapNotNull null
                val d = runCatching { LocalDate.parse(raw.take(10)) }.getOrNull() ?: return@mapNotNull null
                val days = ChronoUnit.DAYS.between(today, d)
                if (days >= 0) entry to days else null
            }.sortedBy { it.second }.take(5).forEach { (entry, days) ->
                val plan = ContinuityGraphAnalyzer.computePrepPlan(
                    targetTmdbId = entry.catalog.tmdbId,
                    allActiveEntries = active,
                    includeTransitiveChain = true,
                    unwatchedOnly = false,
                    dailyHoursBudget = 2f,
                    today = today
                )
                val readyPct = if (plan == null || plan.totalPrerequisiteCount <= 0) {
                    100
                } else {
                    ((plan.completedPrerequisiteCount * 100f) / plan.totalPrerequisiteCount)
                        .roundToInt()
                        .coerceIn(0, 100)
                }
                premieresJson.put(
                    JSONObject().apply {
                        put("tmdbId", entry.catalog.tmdbId)
                        put("title", entry.catalog.title)
                        put("date", entry.catalog.releaseDate ?: "")
                        put("days", days)
                        put("earth", entry.catalog.earthId.canonicalName)
                        put("readyPct", readyPct)
                        put("mediaBadge", if (entry.catalog.mediaType == MediaType.TV) "TV" else "FILM")
                    }
                )
            }

            val activeTheater = _theaterSession.value

            val payload = JSONObject().apply {
                put("watchedCount", watched)
                put("totalCount", total)
                put("streakDays", streakDays)
                put("profileBadge", settings.activeViewerProfileBadge)
                put("profileName", settings.activeViewerProfileName)
                put("cutPackTitle", activeCutPack?.title ?: "")
                put("theaterHapticsEnabled", settings.watchTheaterHapticsEnabled)
                put("updatedAt", System.currentTimeMillis())
                if (upNext != null) {
                    put("upNextId", upNext.catalog.tmdbId)
                    put("upNextTitle", upNext.catalog.title)
                    put("upNextEarth", upNext.catalog.earthId.canonicalName)
                    put("upNextYear", upNext.catalog.inUniverseYearStart)
                    put("upNextIsTv", upNext.isTvMultiEpisode)
                    put("upNextWatchedEps", upNext.effectiveWatchedEpisodes)
                    put("upNextTotalEps", upNext.totalEpisodes)
                    put("upNextEpRange", upNext.catalog.episodeRangeLabel)
                    put("upNextRuntimeMin", upNext.catalog.runtimeMinutes)
                    put("upNextStingers", upNext.catalog.postCreditsCount)
                }
                if (activeTheater != null) {
                    put("theaterId", activeTheater.tmdbId)
                    put("theaterTitle", activeTheater.title)
                    put("theaterEndMs", activeTheater.endAtEpochMs)
                    put("theaterStingers", activeTheater.postCreditsCount)
                    put("theaterTrailerOffsetMin", activeTheater.trailerOffsetMinutes)
                    put("theaterFinishClock", activeTheater.formattedFinishClock())
                }
                put("premieres", premieresJson)
                put("offlineQueue", offlineQueueJson)
            }.toString()

            val req = PutDataMapRequest.create(PATH_WATCH_SNAPSHOT).apply {
                dataMap.putString("json", payload)
                dataMap.putLong("ts", System.currentTimeMillis())
            }.asPutDataRequest().setUrgent()

            Wearable.getDataClient(context).putDataItem(req).await()
        }
    }
}

/**
 * Handles direct Lock-Screen / Notification-Shade actions on the silent ongoing Theater Mode pill.
 */
class TheaterNotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val scope = (context.applicationContext as? MultiverseApplication)?.container?.let {
            CoroutineScope(SupervisorJob() + Dispatchers.IO)
        } ?: CoroutineScope(SupervisorJob() + Dispatchers.IO)

        when (intent.action) {
            WearSyncBridge.ACTION_THEATER_EXTEND_5M -> {
                WearSyncBridge.extendTheaterSessionByMinutes(context.applicationContext, 5, scope)
            }
            WearSyncBridge.ACTION_THEATER_COMPLETE -> {
                WearSyncBridge.completeTheaterSessionAndMarkWatched(context.applicationContext, scope)
            }
            WearSyncBridge.ACTION_THEATER_STOP -> {
                WearSyncBridge.clearTheaterSession(context.applicationContext, scope)
            }
        }
    }
}

/**
 * Receives commands from the paired Pixel Watch 4 companion app
 * (`✓ Watched`, `+1 Ep`, `★ Rate`, `↩ Undo`, `🎬 Theater Timer`, `Prep Jump`, `Flush Offline Journal`, or `Sync`).
 */
class PhoneWearListenerService : WearableListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onMessageReceived(event: MessageEvent) {
        super.onMessageReceived(event)
        val app = applicationContext as MultiverseApplication
        when (event.path) {
            WearSyncBridge.PATH_ADVANCE_UP_NEXT -> {
                val body = String(event.data, Charsets.UTF_8)
                scope.launch {
                    val obj = runCatching { JSONObject(body) }.getOrNull()
                    val tmdbId = obj?.optString("tmdbId").orEmpty()
                    val isEpisodeStep = obj?.optBoolean("isEpisodeStep", false) == true
                    if (tmdbId.isNotBlank()) {
                        app.container.repository.ensureSeedCatalogLoaded()
                        if (isEpisodeStep) {
                            app.container.repository.incrementWatchedEpisode(tmdbId)
                        } else {
                            app.container.repository.toggleWatched(tmdbId, watched = true)
                        }
                    }
                    MultiverseUpNextWidgetProvider.refreshAllWidgets(applicationContext)
                    WearSyncBridge.pushSnapshotToWatch(applicationContext)
                }
            }

            WearSyncBridge.PATH_RATE_TITLE -> {
                val body = String(event.data, Charsets.UTF_8)
                scope.launch {
                    val obj = runCatching { JSONObject(body) }.getOrNull()
                    val tmdbId = obj?.optString("tmdbId").orEmpty()
                    val rating = obj?.optDouble("rating", 4.5)?.toFloat()?.coerceIn(0.5f, 5.0f) ?: 4.5f
                    val stingersVerified = obj?.optBoolean("stingersVerified", false) == true
                    if (tmdbId.isNotBlank()) {
                        val existing = app.container.database.userWatchStateDao().getById(tmdbId)
                        val catalog = app.container.database.mediaCatalogDao().getById(tmdbId)
                        val stingers = catalog?.postCreditsCount ?: 0
                        val updated = (existing ?: UserWatchStateEntity(
                            tmdbId = tmdbId,
                            isWatched = true,
                            watchedDate = LocalDate.now().toString()
                        )).copy(
                            isWatched = true,
                            personalRating = rating,
                            midCreditsWatched = (stingersVerified && stingers >= 1) || (existing?.midCreditsWatched == true),
                            postCreditsWatched = (stingersVerified && stingers >= 2) || (existing?.postCreditsWatched == true)
                        )
                        app.container.repository.saveUserWatchState(updated)
                        MultiverseUpNextWidgetProvider.refreshAllWidgets(applicationContext)
                        WearSyncBridge.pushSnapshotToWatch(applicationContext)
                    }
                }
            }

            WearSyncBridge.PATH_UNDO_WATCH -> {
                val body = String(event.data, Charsets.UTF_8)
                scope.launch {
                    val tmdbId = runCatching { JSONObject(body).optString("tmdbId") }.getOrNull().orEmpty()
                    if (tmdbId.isNotBlank()) {
                        app.container.repository.toggleWatched(tmdbId, watched = false)
                        MultiverseUpNextWidgetProvider.refreshAllWidgets(applicationContext)
                        WearSyncBridge.pushSnapshotToWatch(applicationContext)
                    }
                }
            }

            WearSyncBridge.PATH_FLUSH_OFFLINE_JOURNAL -> {
                val body = String(event.data, Charsets.UTF_8)
                scope.launch {
                    val obj = runCatching { JSONObject(body) }.getOrNull()
                    val actions = obj?.optJSONArray("actions")
                    if (actions != null && actions.length() > 0) {
                        app.container.repository.ensureSeedCatalogLoaded()
                        for (i in 0 until actions.length()) {
                            val act = actions.optJSONObject(i) ?: continue
                            val type = act.optString("type")
                            val tmdbId = act.optString("tmdbId")
                            if (tmdbId.isBlank()) continue
                            when (type) {
                                "advance_episode" -> {
                                    app.container.repository.incrementWatchedEpisode(tmdbId)
                                }
                                "mark_watched" -> {
                                    app.container.repository.toggleWatched(tmdbId, watched = true)
                                }
                                "undo_watch" -> {
                                    app.container.repository.toggleWatched(tmdbId, watched = false)
                                }
                                "rate_title" -> {
                                    val rating = act.optDouble("rating", 4.5).toFloat().coerceIn(0.5f, 5.0f)
                                    val stingersVerified = act.optBoolean("stingersVerified", false)
                                    val existing = app.container.database.userWatchStateDao().getById(tmdbId)
                                    val catalog = app.container.database.mediaCatalogDao().getById(tmdbId)
                                    val stingers = catalog?.postCreditsCount ?: 0
                                    val updated = (existing ?: UserWatchStateEntity(
                                        tmdbId = tmdbId,
                                        isWatched = true,
                                        watchedDate = LocalDate.now().toString()
                                    )).copy(
                                        isWatched = true,
                                        personalRating = rating,
                                        midCreditsWatched = (stingersVerified && stingers >= 1) || (existing?.midCreditsWatched == true),
                                        postCreditsWatched = (stingersVerified && stingers >= 2) || (existing?.postCreditsWatched == true)
                                    )
                                    app.container.repository.saveUserWatchState(updated)
                                }
                            }
                        }
                        MultiverseUpNextWidgetProvider.refreshAllWidgets(applicationContext)
                        WearSyncBridge.pushSnapshotToWatch(applicationContext)
                    }
                }
            }

            WearSyncBridge.PATH_THEATER_CONTROL -> {
                val body = String(event.data, Charsets.UTF_8)
                scope.launch {
                    val obj = runCatching { JSONObject(body) }.getOrNull()
                    val action = obj?.optString("action").orEmpty()
                    val tmdbId = obj?.optString("tmdbId").orEmpty()
                    val trailerOffset = obj?.optInt("trailerOffsetMin", 0) ?: 0
                    when (action) {
                        "start" -> {
                            app.container.repository.ensureSeedCatalogLoaded()
                            val catalog = app.container.database.mediaCatalogDao().getById(tmdbId)
                            if (catalog != null) {
                                WearSyncBridge.startTheaterSession(
                                    context = applicationContext,
                                    tmdbId = catalog.tmdbId,
                                    title = catalog.title,
                                    runtimeMinutes = catalog.runtimeMinutes,
                                    postCreditsCount = catalog.postCreditsCount,
                                    trailerOffsetMinutes = trailerOffset,
                                    scope = scope
                                )
                            }
                        }
                        "extend_5m" -> WearSyncBridge.extendTheaterSessionByMinutes(applicationContext, 5, scope)
                        "complete" -> WearSyncBridge.completeTheaterSessionAndMarkWatched(applicationContext, scope)
                        "stop" -> WearSyncBridge.clearTheaterSession(applicationContext, scope)
                    }
                }
            }

            WearSyncBridge.PATH_OPEN_PREP_ON_PHONE -> {
                val body = String(event.data, Charsets.UTF_8)
                val tmdbId = runCatching { JSONObject(body).optString("tmdbId") }.getOrNull().orEmpty()
                if (tmdbId.isNotBlank()) {
                    runCatching {
                        val openIntent = Intent(applicationContext, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                            putExtra("shortcut_tab", "PREP")
                            putExtra("shortcut_prep_target_id", tmdbId)
                        }
                        applicationContext.startActivity(openIntent)
                    }
                }
            }

            WearSyncBridge.PATH_REQUEST_SYNC -> {
                scope.launch {
                    app.container.repository.ensureSeedCatalogLoaded()
                    WearSyncBridge.pushSnapshotToWatch(applicationContext)
                }
            }
        }
    }
}
