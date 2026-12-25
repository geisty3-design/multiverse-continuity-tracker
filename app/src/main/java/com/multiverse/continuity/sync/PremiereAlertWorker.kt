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
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.concurrent.TimeUnit

/**
 * Daily WorkManager check for upcoming Marvel premieres (7 days out & Premiere Day),
 * alerting the user if they still have unwatched direct prerequisites.
 */
class PremiereAlertWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as MultiverseApplication
        val settings = app.container.settingsDataStore.getSnapshot()
        if (!settings.premiereAlertsEnabled) return Result.success()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return Result.success()
        }

        ensureNotificationChannel(applicationContext)

        val entries = app.container.database.mediaCatalogDao().getAllTimelineEntriesSnapshot()
        val byId = entries.associateBy { it.catalog.tmdbId }
        val today = LocalDate.now()

        for (entry in entries) {
            if (entry.isWatched) continue
            val rawDate = entry.catalog.releaseDate?.takeIf { it.length >= 10 } ?: continue
            val releaseDate = runCatching { LocalDate.parse(rawDate.take(10)) }.getOrNull() ?: continue
            val daysUntil = ChronoUnit.DAYS.between(today, releaseDate)

            if (daysUntil == 7L || daysUntil == 0L) {
                val unwatchedPrereqs = entry.catalog.prerequisiteTmdbIds
                    .mapNotNull { byId[it] }
                    .count { !it.isWatched }

                val title = if (daysUntil == 0L) {
                    "Premiere Today: ${entry.catalog.title}"
                } else {
                    "7 Days Until ${entry.catalog.title}"
                }
                val body = if (unwatchedPrereqs > 0) {
                    "You have $unwatchedPrereqs unwatched prerequisite(s) on ${entry.catalog.earthId.canonicalName} — open Prep Planner!"
                } else {
                    "You're 100% caught up on all prerequisites for ${entry.catalog.title} (${entry.catalog.earthId.canonicalName})!"
                }
                postPremiereNotification(
                    context = applicationContext,
                    notificationId = entry.catalog.tmdbId.hashCode(),
                    title = title,
                    message = body
                )
            }
        }
        return Result.success()
    }

    companion object {
        private const val CHANNEL_ID = "multiverse_premiere_alerts"
        private const val WORK_NAME = "multiverse_daily_premiere_check"

        fun scheduleDailyPremiereAlerts(context: Context) {
            val request = PeriodicWorkRequestBuilder<PremiereAlertWorker>(24, TimeUnit.HOURS)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        private fun ensureNotificationChannel(context: Context) {
            val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Marvel Premiere & Readiness Alerts",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Alerts 7 days before and on release day for upcoming Marvel multiverse premieres."
            }
            mgr.createNotificationChannel(channel)
        }

        private fun postPremiereNotification(
            context: Context,
            notificationId: Int,
            title: String,
            message: String
        ) {
            val tapIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("shortcut_tab", "PREP")
            }
            val pending = PendingIntent.getActivity(
                context,
                notificationId,
                tapIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher_round)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                .setContentIntent(pending)
                .setAutoCancel(true)
                .build()

            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                NotificationManagerCompat.from(context).notify(notificationId, notification)
            }
        }
    }
}
