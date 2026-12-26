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
 * Wave 4 #2 & #5: Weekly WorkManager rolling backup keeping the last 5 local JSON snapshots,
 * mirroring into the user's authorized SAF / Google Drive folder when configured, and pushing
 * to the user's optional Private GitHub Gist for two-device Phone <-> Tablet sync.
 */
class RollingBackupWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as MultiverseApplication
        val backupMgr = app.container.backupManager
        val settings = app.container.settingsDataStore.getSnapshot()

        val localAndFolderOutcome = backupMgr.writeRollingBackupSnapshot()
        if (settings.githubGistToken.isNotBlank() && settings.githubGistId.isNotBlank()) {
            backupMgr.pushVaultToPrivateGist(
                githubToken = settings.githubGistToken,
                existingGistId = settings.githubGistId
            )
        }
        return if (localAndFolderOutcome.isSuccess) Result.success() else Result.retry()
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
