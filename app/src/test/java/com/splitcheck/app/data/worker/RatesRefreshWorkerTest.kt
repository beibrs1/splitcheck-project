package com.splitcheck.app.data.worker

import androidx.work.ListenableWorker.Result
import com.splitcheck.app.domain.model.RatesError
import org.junit.Assert.assertEquals
import org.junit.Test

class RatesRefreshWorkerTest {

    @Test
    fun successfulRefreshFinishesWork() {
        assertEquals(Result.success(), RatesRefreshWorker.resultFor(null))
    }

    @Test
    fun connectionProblemsAreRetried() {
        assertEquals(Result.retry(), RatesRefreshWorker.resultFor(RatesError.NoNetwork))
        assertEquals(Result.retry(), RatesRefreshWorker.resultFor(RatesError.Timeout))
        assertEquals(Result.retry(), RatesRefreshWorker.resultFor(RatesError.Server(503)))
    }

    @Test
    fun brokenDataIsNotRetried() {
        assertEquals(Result.failure(), RatesRefreshWorker.resultFor(RatesError.EmptyResponse))
        assertEquals(Result.failure(), RatesRefreshWorker.resultFor(RatesError.MissingCurrency("USD")))
    }
}
