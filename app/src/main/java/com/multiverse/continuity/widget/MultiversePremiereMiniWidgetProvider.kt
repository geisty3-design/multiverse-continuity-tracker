package com.multiverse.continuity.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.multiverse.continuity.MainActivity
import com.multiverse.continuity.MultiverseApplication
import com.multiverse.continuity.R
import com.multiverse.continuity.domain.continuity.ContinuityGraphAnalyzer
import com.multiverse.continuity.wear.WearSyncBridge
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

/**
 * Wave 5 #4: Compact 2x2 Home-Screen Premiere Countdown, Prerequisite Readiness & Streak Widget
 * (with automatic In-Theater Stinger Mode live override while watching a movie in theaters).
 */
class MultiversePremiereMiniWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                renderMiniWidgets(context, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == MultiverseUpNextWidgetProvider.ACTION_REFRESH_WIDGETS) {
            val pendingResult = goAsync()
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    val mgr = AppWidgetManager.getInstance(context)
                    val ids = mgr.getAppWidgetIds(
                        ComponentName(context, MultiversePremiereMiniWidgetProvider::class.java)
                    )
                    if (ids.isNotEmpty()) {
                        renderMiniWidgets(context, mgr, ids)
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    companion object {
        private suspend fun renderMiniWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            if (appWidgetIds.isEmpty()) return
            WearSyncBridge.ensureSessionLoaded(context)
            val app = context.applicationContext as MultiverseApplication
            val settings = app.container.settingsDataStore.getSnapshot()
            val allEntries = app.container.database.mediaCatalogDao().getAllTimelineEntriesSnapshot()
            val active = if (settings.includeExpandedLegacyLayer) {
                allEntries
            } else {
                allEntries.filter { !it.catalog.isExpandedLegacyLayer }
            }

            val total = active.size
            val watched = active.count { it.isWatched }
            val pct = if (total == 0) 0 else ((watched * 100f) / total).roundToInt().coerceIn(0, 100)

            val today = LocalDate.now()
            val streak = WearSyncBridge.computeViewingStreakDays(active, today)
            val theaterSession = WearSyncBridge.theaterSessionFlow.value

            val nextPremiere = active.mapNotNull { entry ->
                val raw = entry.catalog.releaseDate?.takeIf { it.length >= 10 } ?: return@mapNotNull null
                val d = runCatching { LocalDate.parse(raw.take(10)) }.getOrNull() ?: return@mapNotNull null
                val days = ChronoUnit.DAYS.between(today, d)
                if (days >= 0) entry to days else null
            }.minByOrNull { it.second }

            val prepReadyPct = nextPremiere?.let { (entry, _) ->
                val plan = ContinuityGraphAnalyzer.computePrepPlan(
                    targetTmdbId = entry.catalog.tmdbId,
                    allActiveEntries = active,
                    includeTransitiveChain = true,
                    unwatchedOnly = false,
                    dailyHoursBudget = 2f,
                    today = today
                )
                if (plan == null || plan.totalPrerequisiteCount <= 0) {
                    100
                } else {
                    ((plan.completedPrerequisiteCount * 100f) / plan.totalPrerequisiteCount)
                        .roundToInt()
                        .coerceIn(0, 100)
                }
            } ?: pct

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                if (theaterSession != null) {
                    putExtra("shortcut_tab", "TIMELINE")
                } else {
                    putExtra("shortcut_tab", "PREP")
                    nextPremiere?.first?.catalog?.tmdbId?.let {
                        putExtra("shortcut_prep_target_id", it)
                    }
                }
            }
            val openPending = PendingIntent.getActivity(
                context,
                1905,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            for (id in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_multiverse_premiere_mini)
                views.setOnClickPendingIntent(R.id.mini_widget_root, openPending)

                if (theaterSession != null && theaterSession.endAtEpochMs > System.currentTimeMillis() - 1_800_000L) {
                    views.setTextViewText(R.id.mini_widget_pct, "IN-THEATER • ~${theaterSession.formattedFinishClock()}")
                    views.setTextViewText(
                        R.id.mini_widget_premiere_days,
                        "${theaterSession.postCreditsCount} Stinger${if (theaterSession.postCreditsCount == 1) "" else "s"}"
                    )
                    views.setTextViewText(R.id.mini_widget_premiere_title, theaterSession.title)
                    val progressPct = ((theaterSession.elapsedMinutes() * 100f) /
                        theaterSession.totalDurationMinutes().coerceAtLeast(1)).roundToInt().coerceIn(0, 100)
                    views.setProgressBar(R.id.mini_widget_prep_bar, 100, progressPct, false)
                    views.setTextViewText(R.id.mini_widget_prep_caption, theaterSession.compactLockScreenGuidance)
                } else {
                    val badge = if (streak > 0) {
                        "[${settings.activeViewerProfileBadge}] $pct% • 🔥${streak}d"
                    } else {
                        "[${settings.activeViewerProfileBadge}] $pct% • $watched/$total"
                    }
                    views.setTextViewText(R.id.mini_widget_pct, badge)

                    if (nextPremiere != null) {
                        val (entry, days) = nextPremiere
                        views.setTextViewText(
                            R.id.mini_widget_premiere_days,
                            if (days == 0L) "TODAY!" else "T-${days}d"
                        )
                        views.setTextViewText(R.id.mini_widget_premiere_title, entry.catalog.title)
                        views.setProgressBar(R.id.mini_widget_prep_bar, 100, prepReadyPct, false)
                        views.setTextViewText(
                            R.id.mini_widget_prep_caption,
                            if (prepReadyPct >= 100) "100% Prep Ready ✓" else "Prep $prepReadyPct% Ready →"
                        )
                    } else {
                        views.setTextViewText(R.id.mini_widget_premiere_days, "$pct%")
                        views.setTextViewText(R.id.mini_widget_premiere_title, "Multiverse Synced")
                        views.setProgressBar(R.id.mini_widget_prep_bar, 100, pct, false)
                        views.setTextViewText(R.id.mini_widget_prep_caption, "$watched / $total Watched")
                    }
                }
                appWidgetManager.updateAppWidget(id, views)
            }
        }
    }
}
