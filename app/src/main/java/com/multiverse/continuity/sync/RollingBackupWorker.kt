package com.multiverse.continuity.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.multiverse.continuity.MultiverseApplication
import java.util.concurrent.TimeUnit

/**
 * Wave 4 #2: Weekly WorkManager rolling backup keeping the last 5 local JSON snapshots and
 * mirroring into the user's authorized SAF / Google Drive folder when configured.
 */
class RollingBackupWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as MultiverseApplication
        app.container.backupManager.writeRollingBackupSnapshot()
        return Result.success()
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "multiverse_weekly_rolling_backup"

        fun scheduleWeeklyRollingBackup(context: Context) {
            val request = PeriodicWorkRequestBuilder<RollingBackupWorker>(7, TimeUnit.DAYS)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
