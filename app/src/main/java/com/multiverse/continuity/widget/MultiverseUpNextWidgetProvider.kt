package com.multiverse.continuity.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.multiverse.continuity.MainActivity
import com.multiverse.continuity.MultiverseApplication
import com.multiverse.continuity.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Material You Home-Screen "Up Next" Continuity Widget:
 * Shows overall Multiverse completion %, the next unwatched project in Narrative Multiverse
 * order (respecting custom pinned order & Complete Legacy + SSU toggle), and a 1-tap
 * "✓ Watched" or "+1 Ep" button that updates Room directly from the home screen.
 */
class MultiverseUpNextWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                renderWidgetsInternal(context, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_ADVANCE_UP_NEXT -> {
                val tmdbId = intent.getStringExtra(EXTRA_TMDB_ID) ?: return
                val isEpisodeStep = intent.getBooleanExtra(EXTRA_IS_EPISODE_STEP, false)
                val pendingResult = goAsync()
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        val app = context.applicationContext as MultiverseApplication
                        app.container.repository.ensureSeedCatalogLoaded()
                        if (isEpisodeStep) {
                            app.container.repository.incrementWatchedEpisode(tmdbId)
                        } else {
                            app.container.repository.toggleWatched(tmdbId, watched = true)
                        }
                        val mgr = AppWidgetManager.getInstance(context)
                        val ids = mgr.getAppWidgetIds(
                            ComponentName(context, MultiverseUpNextWidgetProvider::class.java)
                        )
                        renderWidgetsInternal(context, mgr, ids)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            ACTION_REFRESH_WIDGETS -> {
                val pendingResult = goAsync()
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        val mgr = AppWidgetManager.getInstance(context)
                        val ids = mgr.getAppWidgetIds(
                            ComponentName(context, MultiverseUpNextWidgetProvider::class.java)
                        )
                        if (ids.isNotEmpty()) {
                            renderWidgetsInternal(context, mgr, ids)
                        }
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    companion object {
        const val ACTION_ADVANCE_UP_NEXT = "com.multiverse.continuity.ACTION_WIDGET_ADVANCE_UP_NEXT"
        const val ACTION_REFRESH_WIDGETS = "com.multiverse.continuity.ACTION_WIDGET_REFRESH"
        private const val EXTRA_TMDB_ID = "extra_tmdb_id"
        private const val EXTRA_IS_EPISODE_STEP = "extra_is_episode_step"

        fun refreshAllWidgets(context: Context) {
            val intent = Intent(context, MultiverseUpNextWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_WIDGETS
            }
            context.sendBroadcast(intent)
        }

        private suspend fun renderWidgetsInternal(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            if (appWidgetIds.isEmpty()) return
            val app = context.applicationContext as MultiverseApplication
            val settings = app.container.settingsDataStore.getSnapshot()
            val allEntries = app.container.database.mediaCatalogDao().getAllTimelineEntriesSnapshot()

            val activeEntries = (if (settings.includeExpandedLegacyLayer) {
                allEntries
            } else {
                allEntries.filter { !it.catalog.isExpandedLegacyLayer }
            }).sortedWith(
                compareBy({ it.effectiveNarrativeSortKey }, { it.catalog.releaseDate ?: "9999-12-31" })
            )

            val total = activeEntries.size
            val watched = activeEntries.count { it.isWatched }
            val pct = if (total == 0) 0 else ((watched * 100f) / total).roundToInt().coerceIn(0, 100)
            val upNext = activeEntries.firstOrNull { !it.isWatched }

            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openAppPending = PendingIntent.getActivity(
                context,
                1001,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            for (widgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_multiverse_up_next)
                views.setOnClickPendingIntent(R.id.widget_root, openAppPending)
                views.setTextViewText(R.id.widget_progress_badge, "$watched / $total • $pct%")
                views.setProgressBar(R.id.widget_progress_bar, 100, pct, false)

                if (upNext != null) {
                    views.setTextViewText(R.id.widget_up_next_title, upNext.catalog.title)
                    val meta = if (upNext.isTvMultiEpisode) {
                        "${upNext.catalog.earthId.canonicalName} • Ep ${upNext.effectiveWatchedEpisodes}/${upNext.totalEpisodes} • Year ${upNext.catalog.inUniverseYearStart}"
                    } else {
                        "${upNext.catalog.earthId.canonicalName} • ${upNext.catalog.sagaName} • ${upNext.catalog.runtimeMinutes}m"
                    }
                    views.setTextViewText(R.id.widget_up_next_meta, meta)
                    views.setViewVisibility(R.id.widget_action_button, View.VISIBLE)

                    val isEpisodeIncrement = upNext.isTvMultiEpisode
                    views.setTextViewText(
                        R.id.widget_action_button,
                        if (isEpisodeIncrement) "+1 Ep" else "✓ Watched"
                    )

                    val actionIntent = Intent(context, MultiverseUpNextWidgetProvider::class.java).apply {
                        action = ACTION_ADVANCE_UP_NEXT
                        putExtra(EXTRA_TMDB_ID, upNext.catalog.tmdbId)
                        putExtra(EXTRA_IS_EPISODE_STEP, isEpisodeIncrement)
                    }
                    val actionPending = PendingIntent.getBroadcast(
                        context,
                        widgetId + 2000,
                        actionIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(R.id.widget_action_button, actionPending)
                } else {
                    views.setTextViewText(R.id.widget_up_next_title, "Multiverse Complete!")
                    views.setTextViewText(
                        R.id.widget_up_next_meta,
                        "All $total tracked projects watched — ready for new TMDB announcements."
                    )
                    views.setViewVisibility(R.id.widget_action_button, View.GONE)
                }

                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }
    }
}
