package com.multiverse.continuity.wear

import android.content.Context
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import com.google.android.gms.wearable.WearableListenerService
import com.multiverse.continuity.MultiverseApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.temporal.ChronoUnit

object WearSyncBridge {
    const val PATH_WATCH_SNAPSHOT = "/multiverse/watch_snapshot"
    const val PATH_ADVANCE_UP_NEXT = "/multiverse/advance_up_next"
    const val PATH_REQUEST_SYNC = "/multiverse/request_sync"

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
 * Receives commands from the paired Pixel Watch 4 companion app (`✓ Watched` / `+1 Ep` or `Sync`).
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

            WearSyncBridge.PATH_REQUEST_SYNC -> {
                scope.launch {
                    app.container.repository.ensureSeedCatalogLoaded()
                    WearSyncBridge.pushSnapshotToWatch(applicationContext)
                }
            }
        }
    }
}
