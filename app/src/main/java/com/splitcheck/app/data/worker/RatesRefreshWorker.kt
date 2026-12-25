package com.splitcheck.app.data.worker

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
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
        return when (repository.refresh()) {
            null -> Result.success()
            RatesError.Timeout, RatesError.NoNetwork, is RatesError.Server -> Result.retry()
            RatesError.EmptyResponse, is RatesError.MissingCurrency -> Result.failure()
        }
    }

    companion object {
        private const val WORK_NAME = "rates-refresh"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<RatesRefreshWorker>(6, TimeUnit.HOURS)
                .setConstraints(
                    Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build(),
                )
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 1, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}
