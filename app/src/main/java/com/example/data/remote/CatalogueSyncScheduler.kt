package com.example.data.remote

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequest
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.data.local.entity.DealerSettingsEntity
import java.util.concurrent.TimeUnit

/**
 * Schedules a single unique 15-day WorkManager periodic task with CONNECTED network constraint
 * and determines whether an app-startup catch-up check is due (>= 15 days since last successful check).
 */
object CatalogueSyncScheduler {

    fun buildPeriodicRequest(): PeriodicWorkRequest {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        return PeriodicWorkRequestBuilder<CatalogueUpdateWorker>(
            CatalogueFeedConfig.SYNC_INTERVAL_DAYS,
            TimeUnit.DAYS
        )
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.MINUTES)
            .addTag(CatalogueFeedConfig.UNIQUE_PERIODIC_WORK_NAME)
            .build()
    }

    fun ensurePeriodicSyncScheduled(context: Context) {
        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
            CatalogueFeedConfig.UNIQUE_PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            buildPeriodicRequest()
        )
    }

    fun isStartupUpdateCheckDue(
        settings: DealerSettingsEntity,
        nowMillis: Long = System.currentTimeMillis(),
        isInternetAvailable: Boolean
    ): Boolean {
        if (!settings.initialCatalogueDownloaded || !isInternetAvailable) return false
        val referenceCheckMillis = settings.lastSuccessfulUpdateMillis
            ?: settings.lastCatalogueCheckMillis
            ?: return true
        // Wait until >= 15 days after last successful update (or check if previously successful)
        val lastCheck = settings.lastCatalogueCheckMillis ?: referenceCheckMillis
        val hadErrorOnLastCheck = settings.lastCatalogueErrorMessage.isNotBlank()
        val elapsedSinceLastSuccessfulCheck = if (hadErrorOnLastCheck) {
            nowMillis - (settings.lastSuccessfulUpdateMillis ?: 0L)
        } else {
            nowMillis - lastCheck
        }
        return elapsedSinceLastSuccessfulCheck >= CatalogueFeedConfig.FIFTEEN_DAYS_MILLIS
    }
}
