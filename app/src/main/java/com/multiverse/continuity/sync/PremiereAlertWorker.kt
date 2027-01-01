package com.multiverse.continuity.sync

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
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.multiverse.continuity.MainActivity
import com.multiverse.continuity.MultiverseApplication
import com.multiverse.continuity.R
import com.multiverse.continuity.core.model.ContentAdvisoryCatalog
import com.multiverse.continuity.data.repository.SyncExecutionReport
import com.multiverse.continuity.domain.continuity.ContinuityGraphAnalyzer
import com.multiverse.continuity.domain.continuity.ReleaseRadarAndStubEngine
import com.multiverse.continuity.domain.continuity.SmartQueueAndSearchEngine
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

/**
 * Daily WorkManager check for:
 * 1. Upcoming Marvel premieres (14d, 7d, 3d & Premiere Day) + Weekly Disney+ Episode Drops
 * 2. Weekly Marathon Night Reminders on the user's chosen day of week
 * 3. TMDB Date-Shift & Discovery Bulletins (invoked by [MultiverseSyncWorker])
 * All channels automatically honor Overnight Quiet Hours (`setSilent(true)` during the quiet window).
 */
class PremiereAlertWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as MultiverseApplication
        val settings = app.container.settingsDataStore.getSnapshot()
        if (!settings.premiereAlertsEnabled && !settings.weeklyMarathonRemindersEnabled) {
            return Result.success()
        }
        if (!hasPostNotificationPermission(applicationContext)) {
            return Result.success()
        }

        ensureNotificationChannels(applicationContext)

        val allEntries = app.container.database.mediaCatalogDao().getAllTimelineEntriesSnapshot()
        val activeEntries = allEntries
            .filter { settings.includeExpandedLegacyLayer || !it.catalog.isExpandedLegacyLayer }
            .filter { !settings.kidSafeFamilyMode || !ContentAdvisoryCatalog.isMatureRestricted(it.catalog) }
            .sortedWith(
                compareBy({ it.effectiveNarrativeSortKey }, { it.catalog.releaseDate ?: "9999-12-31" })
            )
        val today = LocalDate.now()
        val isQuietHourNow = settings.isWithinQuietHours(LocalTime.now().hour)

        // 1. Premiere Countdown (14d, 7d, 3d, 0d) & Today's Weekly Disney+ Episode Drop Alerts
        if (settings.premiereAlertsEnabled) {
            for (entry in activeEntries) {
                if (entry.isWatched) continue

                val dropSchedule = ReleaseRadarAndStubEngine.computeWeeklyEpisodeDrops(entry, today)
                val todayDropSlot = dropSchedule?.slots?.firstOrNull { it.airDate == today && !it.isWatched }

                val rawDate = entry.catalog.releaseDate?.takeIf { it.length >= 10 }
                val releaseDate = rawDate?.let { runCatching { LocalDate.parse(it.take(10)) }.getOrNull() }
                val daysUntil = releaseDate?.let { ChronoUnit.DAYS.between(today, it) }

                if (daysUntil != null && daysUntil in PREMIERE_ALERT_MILESTONES_DAYS) {
                    val prepPlan = ContinuityGraphAnalyzer.computePrepPlan(
                        targetTmdbId = entry.catalog.tmdbId,
                        allActiveEntries = activeEntries,
                        includeTransitiveChain = true,
                        unwatchedOnly = false,
                        dailyHoursBudget = 2.0f,
                        today = today
                    )
                    val totalPrereqs = prepPlan?.totalPrerequisiteCount ?: 0
                    val donePrereqs = prepPlan?.completedPrerequisiteCount ?: 0
                    val unwatchedPrereqs = (totalPrereqs - donePrereqs).coerceAtLeast(0)
                    val readyPct = if (totalPrereqs <= 0) {
                        100
                    } else {
                        ((donePrereqs * 100f) / totalPrereqs.toFloat()).roundToInt().coerceIn(0, 100)
                    }

                    val title = if (daysUntil == 0L) {
                        "Premiere Today: ${entry.catalog.title}"
                    } else {
                        "$daysUntil Days Until ${entry.catalog.title} ($readyPct% Ready)"
                    }
                    val body = if (unwatchedPrereqs > 0) {
                        "$unwatchedPrereqs prerequisite(s) left across ${entry.catalog.earthId.canonicalName} — open Release Radar & Prep Planner!"
                    } else {
                        "You're 100% caught up on all prerequisites for ${entry.catalog.title} (${entry.catalog.earthId.canonicalName})!"
                    }
                    postChannelNotification(
                        context = applicationContext,
                        channelId = CHANNEL_PREMIERE_ALERTS,
                        notificationId = entry.catalog.tmdbId.hashCode(),
                        title = title,
                        message = body,
                        shortcutTab = "PREP",
                        shortcutPrepTargetId = entry.catalog.tmdbId,
                        silent = isQuietHourNow
                    )
                } else if (todayDropSlot != null && (daysUntil == null || daysUntil < 0L)) {
                    postChannelNotification(
                        context = applicationContext,
                        channelId = CHANNEL_PREMIERE_ALERTS,
                        notificationId = "${entry.catalog.tmdbId}_ep_${todayDropSlot.episodeNumber}".hashCode(),
                        title = "New Episode Today: ${entry.catalog.title}",
                        message = "Episode ${todayDropSlot.episodeNumber} of ${dropSchedule.totalEpisodes} drops today on ${entry.catalog.earthId.canonicalName}!",
                        shortcutTab = "PREP",
                        silent = isQuietHourNow
                    )
                }
            }
        }

        // 2. Weekly Marathon Night Reminder
        if (settings.weeklyMarathonRemindersEnabled &&
            today.dayOfWeek.name.equals(settings.preferredMarathonDayName, ignoreCase = true)
        ) {
            val snoozeRules = SmartQueueAndSearchEngine.parseActiveSnoozeRules(settings.snoozedQueueRulesJson)
            val upNext = SmartQueueAndSearchEngine.resolveEffectiveUpNext(activeEntries, snoozeRules)
            if (upNext != null) {
                val progressDetail = if (upNext.isTvMultiEpisode) {
                    "Ep ${(upNext.effectiveWatchedEpisodes + 1).coerceAtMost(upNext.totalEpisodes)} of ${upNext.totalEpisodes} • ${upNext.remainingRuntimeMinutes}m left"
                } else {
                    "${upNext.catalog.runtimeMinutes}m • ${upNext.catalog.postCreditsCount} Credits Stinger(s)"
                }
                postChannelNotification(
                    context = applicationContext,
                    channelId = CHANNEL_WEEKLY_MARATHON,
                    notificationId = MARATHON_NOTIFICATION_ID,
                    title = "Marvel Marathon Night: ${upNext.catalog.title}",
                    message = "Up Next on ${upNext.catalog.earthId.canonicalName} ($progressDetail).",
                    shortcutTab = "TIMELINE",
                    silent = isQuietHourNow
                )
            }
        }

        return Result.success()
    }

    companion object {
        const val CHANNEL_PREMIERE_ALERTS = "multiverse_premiere_alerts"
        const val CHANNEL_DATE_SHIFT_BULLETINS = "multiverse_date_shift_bulletins"
        const val CHANNEL_WEEKLY_MARATHON = "multiverse_weekly_marathon"

        private const val WORK_NAME = "multiverse_daily_premiere_check"
        private const val MARATHON_NOTIFICATION_ID = 8901
        private const val DATE_SHIFT_NOTIFICATION_ID = 8902
        private val PREMIERE_ALERT_MILESTONES_DAYS = setOf(14L, 7L, 3L, 0L)

        fun scheduleDailyPremiereAlerts(context: Context) {
            ensureNotificationChannels(context)
            val request = PeriodicWorkRequestBuilder<PremiereAlertWorker>(24, TimeUnit.HOURS)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        suspend fun postDateShiftOrDiscoveryBulletinIfEnabled(
            context: Context,
            report: SyncExecutionReport
        ) {
            if (report.newItemsDiscovered <= 0 && report.existingItemsRefreshed <= 0) return
            val app = context.applicationContext as? MultiverseApplication ?: return
            val settings = app.container.settingsDataStore.getSnapshot()
            if (!settings.tmdbDateShiftAlertsEnabled) return
            if (!hasPostNotificationPermission(context)) return

            ensureNotificationChannels(context)
            val isQuiet = settings.isWithinQuietHours(LocalTime.now().hour)
            val headline = when {
                report.newItemsDiscovered > 0 ->
                    "Marvel Continuity Discovery (+${report.newItemsDiscovered} New)"
                else ->
                    "Marvel Release Radar Metadata Refreshed"
            }
            postChannelNotification(
                context = context,
                channelId = CHANNEL_DATE_SHIFT_BULLETINS,
                notificationId = DATE_SHIFT_NOTIFICATION_ID,
                title = headline,
                message = report.summaryMessage,
                shortcutTab = "PREP",
                silent = isQuiet
            )
        }

        private fun hasPostNotificationPermission(context: Context): Boolean {
            return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
        }

        fun ensureNotificationChannels(context: Context) {
            val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val premiereChannel = NotificationChannel(
                CHANNEL_PREMIERE_ALERTS,
                "Marvel Premiere & Weekly Drop Alerts",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Alerts 14d, 7d, 3d, and Premiere Day for upcoming Marvel releases plus weekly episode drops."
            }
            val dateShiftChannel = NotificationChannel(
                CHANNEL_DATE_SHIFT_BULLETINS,
                "TMDB Date-Shift & Discovery Bulletins",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Background sync bulletins when Marvel release dates shift or new titles are discovered."
            }
            val marathonChannel = NotificationChannel(
                CHANNEL_WEEKLY_MARATHON,
                "Weekly Marathon Night Reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Evening reminder on your chosen weekly Marvel marathon night."
            }
            mgr.createNotificationChannels(
                listOf(premiereChannel, dateShiftChannel, marathonChannel)
            )
        }

        private fun postChannelNotification(
            context: Context,
            channelId: String,
            notificationId: Int,
            title: String,
            message: String,
            shortcutTab: String = "PREP",
            shortcutPrepTargetId: String? = null,
            silent: Boolean = false
        ) {
            val tapIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("shortcut_tab", shortcutTab)
                if (!shortcutPrepTargetId.isNullOrBlank()) {
                    putExtra("shortcut_prep_target_id", shortcutPrepTargetId)
                }
            }
            val pending = PendingIntent.getActivity(
                context,
                notificationId,
                tapIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notification = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.mipmap.ic_launcher_round)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                .setContentIntent(pending)
                .setSilent(silent)
                .setAutoCancel(true)
                .build()

            if (hasPostNotificationPermission(context)) {
                NotificationManagerCompat.from(context).notify(notificationId, notification)
            }
        }
    }
}
