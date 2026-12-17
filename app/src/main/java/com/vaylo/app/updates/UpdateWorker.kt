package com.vaylo.app.updates

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.CancellationException
import java.util.concurrent.TimeUnit

class UpdateWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result {
        if (applicationContext.packageName != GITHUB_PACKAGE) return Result.success()
        return try {
            GithubUpdateDownload(applicationContext).download()
            Result.success()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            Result.retry()
        }
    }
}

internal fun scheduleUpdates(context: Context) {
    if (context.packageName != GITHUB_PACKAGE) return
    val download = PeriodicWorkRequestBuilder<UpdateWorker>(6, TimeUnit.HOURS)
        .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED)
            .setRequiresStorageNotLow(true).build())
        .build()
    WorkManager.getInstance(context)
        .enqueueUniquePeriodicWork("github-updates", ExistingPeriodicWorkPolicy.KEEP, download)
}
