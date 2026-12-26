package com.multiverse.continuity.wear

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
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
import com.multiverse.continuity.data.local.entity.UserWatchStateEntity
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

data class TheaterStingerSession(
    val tmdbId: String,
    val title: String,
    val startedAtEpochMs: Long,
    val endAtEpochMs: Long,
    val postCreditsCount: Int
) {
    val spoilerFreeSeatGuidance: String
        get() = when {
            postCreditsCount <= 0 -> "0 Post-Credits Scenes • Safe to leave when credits roll"
            postCreditsCount == 1 -> "Stay Seated: 1 Mid/Post-Credits Stinger"
            postCreditsCount == 2 -> "Stay Seated: 1 Mid-Credits + 1 End Post-Credits Stinger"
            else -> "Stay Seated: $postCreditsCount Credits Stingers"
        }

    fun formattedFinishClock(): String {
        val fmt = DateTimeFormatter.ofPattern("h:mm a").withZone(ZoneId.systemDefault())
        return fmt.format(Instant.ofEpochMilli(endAtEpochMs))
    }

    fun remainingMinutes(nowMs: Long = System.currentTimeMillis()): Int =
        (((endAtEpochMs - nowMs).coerceAtLeast(0L)) / 60_000L).toInt()
}

object WearSyncBridge {
    const val PATH_WATCH_SNAPSHOT = "/multiverse/watch_snapshot"
    const val PATH_ADVANCE_UP_NEXT = "/multiverse/advance_up_next"
    const val PATH_RATE_TITLE = "/multiverse/rate_title"
    const val PATH_REQUEST_SYNC = "/multiverse/request_sync"

    private const val THEATER_CHANNEL_ID = "multiverse_theater_mode"
    private const val THEATER_NOTIFICATION_ID = 8804

    private val _theaterSession = MutableStateFlow<TheaterStingerSession?>(null)
    val theaterSessionFlow: StateFlow<TheaterStingerSession?> = _theaterSession.asStateFlow()

    fun startTheaterSession(
        context: Context,
        tmdbId: String,
        title: String,
        runtimeMinutes: Int,
        postCreditsCount: Int,
        scope: CoroutineScope
    ) {
        val now = System.currentTimeMillis()
        val durationMs = runtimeMinutes.coerceAtLeast(15) * 60_000L
        val session = TheaterStingerSession(
            tmdbId = tmdbId,
            title = title,
            startedAtEpochMs = now,
            endAtEpochMs = now + durationMs,
            postCreditsCount = postCreditsCount.coerceAtLeast(0)
        )
        _theaterSession.value = session
        postSilentTheaterOngoingNotification(context.applicationContext, session)
        scope.launch(Dispatchers.IO) {
            pushSnapshotToWatch(context.applicationContext)
        }
    }

    fun clearTheaterSession(context: Context, scope: CoroutineScope) {
        _theaterSession.value = null
        cancelTheaterOngoingNotification(context.applicationContext)
        scope.launch(Dispatchers.IO) {
            pushSnapshotToWatch(context.applicationContext)
        }
    }

    /**
     * Wave 5 #5: Silent, low-importance Lock-Screen Ongoing Notification showing theatrical
     * finish clock & spoiler-free post-credits stinger guidance.
     */
    private fun postSilentTheaterOngoingNotification(context: Context, session: TheaterStingerSession) {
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
                        description = "Silent lock-screen stinger count and finish clock during movies"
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
            val notification = NotificationCompat.Builder(context, THEATER_CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher_round)
                .setContentTitle("${session.title} • Credits ~${session.formattedFinishClock()}")
                .setContentText(session.spoilerFreeSeatGuidance)
                .setOngoing(true)
                .setSilent(true)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setContentIntent(openPending)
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
            val app = context.applicationContext as MultiverseApplication
            val settings = app.container.settingsDataStore.getSnapshot()
            val all = app.container.database.mediaCatalogDao().getAllTimelineEntriesSnapshot()
            val active = (if (settings.includeExpandedLegacyLayer) all else all.filter { !it.catalog.isExpandedLegacyLayer })
                .sortedWith(
                    compareBy({ it.effectiveNarrativeSortKey }, { it.catalog.releaseDate ?: "9999-12-31" })
                )

            val watched = active.count { it.isWatched }
            val total = active.size
            val upNext = active.firstOrNull { !it.isWatched }
            val today = LocalDate.now()

            val premieresJson = JSONArray()
            active.mapNotNull { entry ->
                val raw = entry.catalog.releaseDate?.takeIf { it.length >= 10 } ?: return@mapNotNull null
                val d = runCatching { LocalDate.parse(raw.take(10)) }.getOrNull() ?: return@mapNotNull null
                val days = ChronoUnit.DAYS.between(today, d)
                if (days >= 0) Triple(entry.catalog.title, entry.catalog.releaseDate, days) else null
            }.sortedBy { it.third }.take(5).forEach { (title, dateStr, days) ->
                premieresJson.put(
                    JSONObject().apply {
                        put("title", title)
                        put("date", dateStr)
                        put("days", days)
                    }
                )
            }

            val activeTheater = _theaterSession.value

            val payload = JSONObject().apply {
                put("watchedCount", watched)
                put("totalCount", total)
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
                    put("upNextStingers", upNext.catalog.postCreditsCount)
                }
                if (activeTheater != null) {
                    put("theaterTitle", activeTheater.title)
                    put("theaterEndMs", activeTheater.endAtEpochMs)
                    put("theaterStingers", activeTheater.postCreditsCount)
                    put("theaterFinishClock", activeTheater.formattedFinishClock())
                }
                put("premieres", premieresJson)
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
 * Receives commands from the paired Pixel Watch 4 companion app (`✓ Watched`, `+1 Ep`, `★ Rate`, or `Sync`).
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
                    WearSyncBridge.pushSnapshotToWatch(applicationContext)
                }
            }

            WearSyncBridge.PATH_RATE_TITLE -> {
                val body = String(event.data, Charsets.UTF_8)
                scope.launch {
                    val obj = runCatching { JSONObject(body) }.getOrNull()
                    val tmdbId = obj?.optString("tmdbId").orEmpty()
                    val rating = obj?.optDouble("rating", 4.5)?.toFloat()?.coerceIn(0.5f, 5.0f) ?: 4.5f
                    if (tmdbId.isNotBlank()) {
                        val existing = app.container.database.userWatchStateDao().getById(tmdbId)
                        val updated = (existing ?: UserWatchStateEntity(
                            tmdbId = tmdbId,
                            isWatched = true,
                            watchedDate = LocalDate.now().toString()
                        )).copy(
                            isWatched = true,
                            personalRating = rating
                        )
                        app.container.repository.saveUserWatchState(updated)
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
