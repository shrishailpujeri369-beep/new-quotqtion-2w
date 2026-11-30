package com.example.data.remote

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.SvanamApplication

/**
 * WorkManager periodic worker responsible for checking the remote GitHub JSON catalogue
 * every 15 days and applying validated updates safely in a Room transaction.
 */
class CatalogueUpdateWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? SvanamApplication
            ?: return Result.failure(workDataOf(KEY_ERROR to "Application context unavailable"))

        val syncManager = customSyncManagerForTest ?: app.syncManager
        val outcome = syncManager.syncCatalogue(isInitialSetup = false, forceDownloadIfSameVersion = false)

        return when (outcome) {
            is CatalogueSyncOutcome.Updated -> Result.success(
                workDataOf(
                    KEY_STATUS to "updated",
                    KEY_VERSION to outcome.appliedVersion
                )
            )
            is CatalogueSyncOutcome.AlreadyUpToDate -> Result.success(
                workDataOf(
                    KEY_STATUS to "up_to_date",
                    KEY_VERSION to outcome.localVersion
                )
            )
            is CatalogueSyncOutcome.NoInternet -> Result.retry()
            is CatalogueSyncOutcome.Failed -> {
                if (outcome.retryable && runAttemptCount < 4) {
                    Result.retry()
                } else {
                    Result.failure(workDataOf(KEY_ERROR to outcome.userMessage))
                }
            }
        }
    }

    companion object {
        const val KEY_STATUS = "sync_status"
        const val KEY_VERSION = "catalogue_version"
        const val KEY_ERROR = "sync_error"

        @Volatile
        internal var customSyncManagerForTest: CatalogueSyncManager? = null
    }
}
