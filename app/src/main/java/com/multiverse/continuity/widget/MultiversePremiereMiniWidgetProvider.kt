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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

/**
 * Wave 5 #4: Compact 2x2 Home-Screen Premiere Countdown & Continuity Streak Widget.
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
            val app = context.applicationContext as MultiverseApplication
            val settings = app.container.settingsDataStore.getSnapshot()
            val allEntries = app.container.database.mediaCatalogDao().getAllTimelineEntriesSnapshot()
            val active = if (settings.includeExpandedLegacyLayer) allEntries else allEntries.filter { !it.catalog.isExpandedLegacyLayer }

            val total = active.size
            val watched = active.count { it.isWatched }
            val pct = if (total == 0) 0 else ((watched * 100f) / total).roundToInt().coerceIn(0, 100)

            val today = LocalDate.now()
            val watchedDates = active.flatMap { e ->
                val list = mutableListOf<LocalDate>()
                e.watchState?.watchedDate?.take(10)?.let { d -> runCatching { LocalDate.parse(d) }.getOrNull()?.let { list += it } }
                e.watchState?.rewatchHistoryDates?.forEach { d -> runCatching { LocalDate.parse(d.take(10)) }.getOrNull()?.let { list += it } }
                list
            }.toSet()

            var streak = 0
            var cursor = if (today in watchedDates) today else today.minusDays(1)
            while (cursor in watchedDates) {
                streak++
                cursor = cursor.minusDays(1)
            }

            val nextPremiere = active.mapNotNull { entry ->
                val raw = entry.catalog.releaseDate?.takeIf { it.length >= 10 } ?: return@mapNotNull null
                val d = runCatching { LocalDate.parse(raw.take(10)) }.getOrNull() ?: return@mapNotNull null
                val days = ChronoUnit.DAYS.between(today, d)
                if (days >= 0) entry to days else null
            }.minByOrNull { it.second }

            val openPrepIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("shortcut_tab", "PREP")
            }
            val openPrepPending = PendingIntent.getActivity(
                context,
                1905,
                openPrepIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            for (id in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_multiverse_premiere_mini)
                views.setOnClickPendingIntent(R.id.mini_widget_root, openPrepPending)
                val badge = if (streak > 0) "$pct% • 🔥${streak}d" else "$pct% • $watched/$total"
                views.setTextViewText(R.id.mini_widget_pct, badge)

                if (nextPremiere != null) {
                    val (entry, days) = nextPremiere
                    views.setTextViewText(
                        R.id.mini_widget_premiere_days,
                        if (days == 0L) "TODAY!" else "T-${days}d"
                    )
                    views.setTextViewText(R.id.mini_widget_premiere_title, entry.catalog.title)
                } else {
                    views.setTextViewText(R.id.mini_widget_premiere_days, "$pct%")
                    views.setTextViewText(R.id.mini_widget_premiere_title, "Multiverse Synced")
                }
                appWidgetManager.updateAppWidget(id, views)
            }
        }
    }
}
