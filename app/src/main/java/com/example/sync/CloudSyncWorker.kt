package com.example.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.RuteKuApplication
import kotlinx.coroutines.flow.first

class CloudSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? RuteKuApplication ?: return Result.success()
        val container = app.container
        val prefs = container.preferencesDataStore.preferencesFlow.first()
        if (!prefs.autoCloudSyncEnabled) {
            return Result.success()
        }
        if (container.firestoreTripDataSource.currentUserIdOrNull() == null) {
            return Result.success()
        }

        val syncResult = container.tripRepository.syncWithCloud()
        return if (syncResult.isSuccess) Result.success() else Result.retry()
    }

    companion object {
        private const val UNIQUE_SYNC_WORK = "ruteku_cloud_auto_sync"

        fun enqueue(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = OneTimeWorkRequestBuilder<CloudSyncWorker>()
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context.applicationContext)
                .enqueueUniqueWork(UNIQUE_SYNC_WORK, ExistingWorkPolicy.REPLACE, request)
        }
    }
}
