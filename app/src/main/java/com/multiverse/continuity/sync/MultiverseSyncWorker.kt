package com.multiverse.continuity.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.multiverse.continuity.MultiverseApplication
import kotlinx.coroutines.flow.Flow
import java.util.concurrent.TimeUnit

class MultiverseSyncWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val app = applicationContext as MultiverseApplication
        val outcome = app.container.repository.runFullSync()
        return outcome.fold(
            onSuccess = { report ->
                PremiereAlertWorker.postDateShiftOrDiscoveryBulletinIfEnabled(
                    context = applicationContext,
                    report = report
                )
                Result.success()
            },
            onFailure = {
                if (runAttemptCount < 3) Result.retry() else Result.failure()
            }
        )
    }
}

object SyncScheduler {
    const val PERIODIC_SYNC_WORK_NAME = "multiverse_periodic_catalog_sync"
    const val IMMEDIATE_SYNC_WORK_NAME = "multiverse_immediate_catalog_sync"

    fun schedulePeriodicBackgroundSync(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val periodicRequest = PeriodicWorkRequestBuilder<MultiverseSyncWorker>(
            12, TimeUnit.HOURS
        )
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.MINUTES)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            PERIODIC_SYNC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            periodicRequest
        )
    }

    fun enqueueImmediateSync(context: Context) {
        val oneTimeRequest = OneTimeWorkRequestBuilder<MultiverseSyncWorker>()
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            IMMEDIATE_SYNC_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            oneTimeRequest
        )
    }

    fun observeImmediateSync(context: Context): Flow<List<WorkInfo>> =
        WorkManager.getInstance(context).getWorkInfosForUniqueWorkFlow(IMMEDIATE_SYNC_WORK_NAME)
}
