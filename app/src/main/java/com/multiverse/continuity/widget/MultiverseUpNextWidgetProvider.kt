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
import com.multiverse.continuity.wear.WearSyncBridge
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

/**
 * Interactive Pixel Home-Screen "Up Next" Continuity Widget (v5.0):
 * - Displays Multiverse completion %, exact episode-block progress (`S1 • Eps 8–16 • Ep 2/9`),
 *   and the next upcoming Marvel premiere countdown strip (tappable to jump into Prep Planner).
 * - Provides dual 1-tap quick actions right on the home screen (`+1 Ep` AND `✓ Block` for TV,
 *   or `✓ Watched` AND `Watcher` shortcut for films), syncing both Room and the paired Pixel Watch 4.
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
            } catch (_: Throwable) {
                // Prevent background widget refresh errors from crashing the process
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
                        WearSyncBridge.pushSnapshotToWatch(context.applicationContext)
                        val mgr = AppWidgetManager.getInstance(context)
                        val ids = mgr.getAppWidgetIds(
                            ComponentName(context, MultiverseUpNextWidgetProvider::class.java)
                        )
                        renderWidgetsInternal(context, mgr, ids)
                    } catch (_: Throwable) {
                        // Safe no-op on transient background errors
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
                    } catch (_: Throwable) {
                        // Safe no-op on transient background errors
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

            val miniIntent = Intent(context, MultiversePremiereMiniWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_WIDGETS
            }
            context.sendBroadcast(miniIntent)

            val deckIntent = Intent(context, MultiverseInteractiveDeckWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_WIDGETS
            }
            context.sendBroadcast(deckIntent)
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

            val activeEntries = allEntries
                .filter { settings.includeExpandedLegacyLayer || !it.catalog.isExpandedLegacyLayer }
                .filter { !settings.kidSafeFamilyMode || !com.multiverse.continuity.core.model.ContentAdvisoryCatalog.isMatureRestricted(it.catalog) }
                .sortedWith(
                    compareBy({ it.effectiveNarrativeSortKey }, { it.catalog.releaseDate ?: "9999-12-31" })
                )

            val activeSnoozeRules = com.multiverse.continuity.domain.continuity.SmartQueueAndSearchEngine
                .parseActiveSnoozeRules(settings.snoozedQueueRulesJson)

            val total = activeEntries.size
            val watched = activeEntries.count { it.isWatched }
            val pct = if (total == 0) 0 else ((watched * 100f) / total).roundToInt().coerceIn(0, 100)
            val upNext = com.multiverse.continuity.domain.continuity.SmartQueueAndSearchEngine
                .resolveEffectiveUpNext(activeEntries, activeSnoozeRules)

            val today = LocalDate.now()
            val nextPremiere = activeEntries.mapNotNull { entry ->
                val raw = entry.catalog.releaseDate?.takeIf { it.length >= 10 } ?: return@mapNotNull null
                val d = runCatching { LocalDate.parse(raw.take(10)) }.getOrNull() ?: return@mapNotNull null
                val days = ChronoUnit.DAYS.between(today, d)
                if (days >= 0) entry to days else null
            }.minByOrNull { it.second }

            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openAppPending = PendingIntent.getActivity(
                context,
                1001,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val openPrepIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("shortcut_tab", "PREP")
            }
            val openPrepPending = PendingIntent.getActivity(
                context,
                1002,
                openPrepIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val openWatcherIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("shortcut_tab", "LORE")
            }
            val openWatcherPending = PendingIntent.getActivity(
                context,
                1003,
                openWatcherIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            for (widgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_multiverse_up_next)
                views.setOnClickPendingIntent(R.id.widget_root, openAppPending)
                views.setTextViewText(R.id.widget_progress_badge, "$watched / $total • $pct%")
                views.setProgressBar(R.id.widget_progress_bar, 100, pct, false)

                val premiereText = if (nextPremiere != null) {
                    val (premEntry, daysOut) = nextPremiere
                    val whenStr = if (daysOut == 0L) "TODAY!" else "in ${daysOut}d"
                    "Next Premiere: ${premEntry.catalog.title} $whenStr • Prep →"
                } else {
                    "Prep Planner & Weekly Marvel Night Scheduler →"
                }
                views.setTextViewText(R.id.widget_premiere_strip, premiereText)
                views.setOnClickPendingIntent(R.id.widget_premiere_strip, openPrepPending)

                if (upNext != null) {
                    views.setTextViewText(R.id.widget_up_next_title, upNext.catalog.title)
                    val meta = if (upNext.isTvMultiEpisode) {
                        val rangePrefix = upNext.catalog.episodeRangeLabel
                            .takeIf { it.isNotBlank() }
                            ?.let { "$it • " }
                            .orEmpty()
                        "${rangePrefix}Ep ${upNext.effectiveWatchedEpisodes}/${upNext.totalEpisodes} • ${upNext.catalog.earthId.canonicalName}"
                    } else {
                        val stingerNote = if (upNext.catalog.postCreditsCount > 0) {
                            " • ${upNext.catalog.postCreditsCount} stinger${if (upNext.catalog.postCreditsCount == 1) "" else "s"}"
                        } else {
                            ""
                        }
                        "${upNext.catalog.earthId.canonicalName} • ${upNext.catalog.runtimeMinutes}m$stingerNote"
                    }
                    views.setTextViewText(R.id.widget_up_next_meta, meta)
                    views.setViewVisibility(R.id.widget_action_button, View.VISIBLE)
                    views.setViewVisibility(R.id.widget_secondary_button, View.VISIBLE)

                    val canStepEp = upNext.isTvMultiEpisode && (upNext.effectiveWatchedEpisodes + 1) < upNext.totalEpisodes
                    views.setTextViewText(
                        R.id.widget_action_button,
                        if (canStepEp) "+1 Ep" else "✓ Watched"
                    )

                    val primaryIntent = Intent(context, MultiverseUpNextWidgetProvider::class.java).apply {
                        action = ACTION_ADVANCE_UP_NEXT
                        putExtra(EXTRA_TMDB_ID, upNext.catalog.tmdbId)
                        putExtra(EXTRA_IS_EPISODE_STEP, canStepEp)
                    }
                    val primaryPending = PendingIntent.getBroadcast(
                        context,
                        widgetId + 2000,
                        primaryIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(R.id.widget_action_button, primaryPending)

                    if (canStepEp) {
                        // Secondary 1-tap button completes the entire episode block directly
                        views.setTextViewText(R.id.widget_secondary_button, "✓ Block")
                        val finishBlockIntent = Intent(context, MultiverseUpNextWidgetProvider::class.java).apply {
                            action = ACTION_ADVANCE_UP_NEXT
                            putExtra(EXTRA_TMDB_ID, upNext.catalog.tmdbId)
                            putExtra(EXTRA_IS_EPISODE_STEP, false)
                        }
                        val finishBlockPending = PendingIntent.getBroadcast(
                            context,
                            widgetId + 4000,
                            finishBlockIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        views.setOnClickPendingIntent(R.id.widget_secondary_button, finishBlockPending)
                    } else {
                        // Secondary 1-tap button opens The Watcher / Spoiler-Safe Quiz directly
                        views.setTextViewText(R.id.widget_secondary_button, "Watcher")
                        views.setOnClickPendingIntent(R.id.widget_secondary_button, openWatcherPending)
                    }
                } else {
                    views.setTextViewText(R.id.widget_up_next_title, "Multiverse Complete!")
                    views.setTextViewText(
                        R.id.widget_up_next_meta,
                        "All $total tracked blocks watched — ready for new TMDB announcements."
                    )
                    views.setViewVisibility(R.id.widget_action_button, View.GONE)
                    views.setViewVisibility(R.id.widget_secondary_button, View.VISIBLE)
                    views.setTextViewText(R.id.widget_secondary_button, "Watcher")
                    views.setOnClickPendingIntent(R.id.widget_secondary_button, openWatcherPending)
                }

                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }
    }
}
