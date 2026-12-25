package com.splitcheck.app.data.worker

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.ListenableWorker
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.splitcheck.app.SplitCheckApp
import com.splitcheck.app.domain.model.RatesError
import java.util.concurrent.TimeUnit

class RatesRefreshWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val repository = (applicationContext as SplitCheckApp).container.ratesRepository
        return resultFor(repository.refresh())
    }

    companion object {
        private const val PERIODIC_WORK_NAME = "rates-refresh"
        private const val RECONNECT_WORK_NAME = "rates-refresh-on-reconnect"

        private val needsNetwork = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        fun resultFor(error: RatesError?): ListenableWorker.Result = when (error) {
            null -> ListenableWorker.Result.success()
            RatesError.Timeout, RatesError.NoNetwork, is RatesError.Server -> ListenableWorker.Result.retry()
            RatesError.EmptyResponse, is RatesError.MissingCurrency -> ListenableWorker.Result.failure()
        }

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<RatesRefreshWorker>(6, TimeUnit.HOURS)
                .setConstraints(needsNetwork)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(PERIODIC_WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }

        fun refreshWhenOnline(context: Context) {
            val request = OneTimeWorkRequestBuilder<RatesRefreshWorker>()
                .setConstraints(needsNetwork)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(context)
                .enqueueUniqueWork(RECONNECT_WORK_NAME, ExistingWorkPolicy.KEEP, request)
        }
    }
}
