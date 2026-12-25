package com.splitcheck.app.data.repository

import com.splitcheck.app.data.local.dao.RateDao
import com.splitcheck.app.data.local.entity.RateEntity
import com.splitcheck.app.data.remote.InMemoryRatesUpdateSchedule
import com.splitcheck.app.data.remote.RatesApi
import com.splitcheck.app.domain.model.RatesError
import com.splitcheck.app.domain.model.RefreshState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal
import java.util.concurrent.TimeUnit

class RatesRepositoryTest {

    private lateinit var server: MockWebServer
    private lateinit var dao: FakeRateDao
    private lateinit var schedule: InMemoryRatesUpdateSchedule
    private lateinit var repository: RatesRepositoryImpl
    private var now = 42L
    private val pauses = mutableListOf<Long>()
    private var connectionProblems = 0

    @Before
    fun setUp() {
        server = MockWebServer().apply { start() }
        dao = FakeRateDao()
        schedule = InMemoryRatesUpdateSchedule()
        val client = OkHttpClient.Builder()
            .readTimeout(500, TimeUnit.MILLISECONDS)
            .callTimeout(2, TimeUnit.SECONDS)
            .build()
        repository = RatesRepositoryImpl(
            api = RatesApi.create(server.url("/").toString(), client),
            rateDao = dao,
            clock = { now },
            schedule = schedule,
            pause = { pauses += it },
            onConnectionProblem = { connectionProblems++ },
        )
    }

    @After
    fun tearDown() {
        runCatching { server.shutdown() }
    }

    @Test
    fun successSavesRatesWithServerDate() = runTest {
        server.enqueue(json(SUCCESS_BODY))

        val error = repository.refresh()

        assertNull(error)
        val snapshot = repository.observeRates().first()
        assertEquals(BigDecimal("0.8571"), snapshot.perUsd["EUR"])
        assertEquals(BigDecimal("78.95"), snapshot.perUsd["RUB"])
        assertEquals(1_797_984_151_000L, snapshot.updatedAt)
        assertEquals(RefreshState.Idle, repository.refreshState.value)
        assertEquals("/v6/latest/USD", server.takeRequest().path)
    }

    @Test
    fun serverErrorIsReportedAfterTwoRetries() = runTest {
        repeat(3) { server.enqueue(MockResponse().setResponseCode(503)) }

        assertEquals(RatesError.Server(503), repository.refresh())
        assertEquals(RefreshState.Failed(RatesError.Server(503)), repository.refreshState.value)
        assertEquals(3, server.requestCount)
        assertEquals(listOf(1_000L, 3_000L), pauses)
    }

    @Test
    fun errorResultInBodyIsServerError() = runTest {
        server.enqueue(json("""{"result":"error","error-type":"unsupported-code"}"""))

        assertEquals(RatesError.Server(null), repository.refresh())
        assertEquals(1, server.requestCount)
    }

    @Test
    fun emptyBodyIsReported() = runTest {
        server.enqueue(MockResponse().setResponseCode(200).setBody(""))

        assertEquals(RatesError.EmptyResponse, repository.refresh())
    }

    @Test
    fun noContentIsEmptyResponse() = runTest {
        server.enqueue(MockResponse().setResponseCode(204))

        assertEquals(RatesError.EmptyResponse, repository.refresh())
    }

    @Test
    fun emptyRatesAreReported() = runTest {
        server.enqueue(json("""{"result":"success","rates":{}}"""))

        assertEquals(RatesError.EmptyResponse, repository.refresh())
    }

    @Test
    fun missingBaseCurrencyIsReported() = runTest {
        server.enqueue(json("""{"result":"success","rates":{"EUR":0.85}}"""))

        assertEquals(RatesError.MissingCurrency("USD"), repository.refresh())
    }

    @Test
    fun timeoutIsReportedAfterRetries() = runTest {
        repeat(3) { server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE)) }

        assertEquals(RatesError.Timeout, repository.refresh())
        assertEquals(3, server.requestCount)
        assertEquals(1, connectionProblems)
    }

    @Test
    fun noServerMeansNoNetwork() = runTest {
        server.shutdown()

        assertEquals(RatesError.NoNetwork, repository.refresh())
        assertTrue(pauses.isEmpty())
        assertEquals(1, connectionProblems)
    }

    @Test
    fun failedRefreshKeepsCachedRates() = runTest {
        server.enqueue(json(SUCCESS_BODY))
        repository.refresh()
        repeat(3) { server.enqueue(MockResponse().setResponseCode(500)) }

        val error = repository.refresh()

        assertEquals(RatesError.Server(500), error)
        val snapshot = repository.observeRates().first()
        assertEquals(BigDecimal("78.95"), snapshot.perUsd["RUB"])
        assertEquals(1_797_984_151_000L, snapshot.updatedAt)
    }

    @Test
    fun firstLaunchOfflineHasEmptyCache() = runTest {
        server.shutdown()

        repository.refresh()

        assertTrue(repository.observeRates().first().isEmpty)
    }

    @Test
    fun missingServerDateFallsBackToClock() = runTest {
        server.enqueue(json("""{"result":"success","rates":{"USD":1,"EUR":0.9}}"""))

        repository.refresh()

        assertEquals(42L, repository.observeRates().first().updatedAt)
    }

    @Test
    fun freshCacheSkipsNetwork() = runTest {
        server.enqueue(json(SCHEDULED_BODY))
        repository.refresh()

        assertNull(repository.refresh())
        assertEquals(1, server.requestCount)
        assertEquals(1_798_070_551_000L, schedule.nextUpdateAt)
        assertEquals(RefreshState.Idle, repository.refreshState.value)
    }

    @Test
    fun forceRefreshIgnoresFreshCache() = runTest {
        server.enqueue(json(SCHEDULED_BODY))
        server.enqueue(json(SCHEDULED_BODY))
        repository.refresh()

        assertNull(repository.forceRefresh())
        assertEquals(2, server.requestCount)
    }

    @Test
    fun staleCacheGoesToNetwork() = runTest {
        server.enqueue(json(SCHEDULED_BODY))
        server.enqueue(json(SCHEDULED_BODY))
        repository.refresh()
        now = 1_798_070_551_000L

        repository.refresh()

        assertEquals(2, server.requestCount)
    }

    @Test
    fun scheduleWithoutCacheStillLoads() = runTest {
        schedule.nextUpdateAt = Long.MAX_VALUE
        server.enqueue(json(SUCCESS_BODY))

        assertNull(repository.refresh())
        assertEquals(1, server.requestCount)
    }

    @Test
    fun serverRecoversAfterOneRetry() = runTest {
        server.enqueue(MockResponse().setResponseCode(503))
        server.enqueue(json(SUCCESS_BODY))

        assertNull(repository.refresh())
        assertEquals(listOf(1_000L), pauses)
        assertEquals(BigDecimal("0.8571"), repository.observeRates().first().perUsd["EUR"])
    }

    @Test
    fun tooManyRequestsWaitsForRetryAfter() = runTest {
        server.enqueue(MockResponse().setResponseCode(429).setHeader("Retry-After", "2"))
        server.enqueue(json(SUCCESS_BODY))

        assertNull(repository.refresh())
        assertEquals(listOf(2_000L), pauses)
    }

    @Test
    fun longRetryAfterIsCapped() = runTest {
        server.enqueue(MockResponse().setResponseCode(503).setHeader("Retry-After", "3600"))
        server.enqueue(json(SUCCESS_BODY))

        repository.refresh()

        assertEquals(listOf(RatesRepositoryImpl.MAX_RETRY_AFTER_MS), pauses)
    }

    @Test
    fun brokenResponseIsNotRetried() = runTest {
        server.enqueue(MockResponse().setResponseCode(200).setBody("{not json"))

        assertEquals(RatesError.EmptyResponse, repository.refresh())
        assertEquals(1, server.requestCount)
        assertTrue(pauses.isEmpty())
        assertEquals(0, connectionProblems)
    }

    @Test
    fun junkRatesAreFiltered() = runTest {
        server.enqueue(
            json(
                """{"result":"success","base_code":"USD","rates":
                {"USD":1,"KZT":470.5,"EUR":0,"RUB":-5,"GBP":"abc","JPY":null,"kgs":89,"CNY":"7.1"}}""",
            ),
        )

        assertNull(repository.refresh())
        assertEquals(setOf("USD", "KZT"), repository.observeRates().first().perUsd.keys)
    }

    @Test
    fun onlyJunkRatesMeanEmptyResponse() = runTest {
        server.enqueue(json("""{"result":"success","rates":{"USD":0,"EUR":"x"}}"""))

        assertEquals(RatesError.EmptyResponse, repository.refresh())
    }

    @Test
    fun wrongBaseCodeIsRejectedAndCacheKept() = runTest {
        server.enqueue(json(SUCCESS_BODY))
        repository.refresh()
        server.enqueue(json("""{"result":"success","base_code":"EUR","rates":{"USD":1.17,"EUR":1}}"""))

        assertEquals(RatesError.MissingCurrency("USD"), repository.forceRefresh())
        assertEquals(BigDecimal("0.8571"), repository.observeRates().first().perUsd["EUR"])
    }

    private fun json(body: String) = MockResponse()
        .setResponseCode(200)
        .setHeader("Content-Type", "application/json")
        .setBody(body)

    private class FakeRateDao : RateDao {
        private val rates = MutableStateFlow<List<RateEntity>>(emptyList())

        override fun observeAll(): Flow<List<RateEntity>> = rates
        override suspend fun count(): Int = rates.value.size
        override suspend fun upsertAll(rates: List<RateEntity>) {
            val byCode = this.rates.value.associateBy { it.currency }.toMutableMap()
            rates.forEach { byCode[it.currency] = it }
            this.rates.value = byCode.values.sortedBy { it.currency }
        }
        override suspend fun clear() {
            rates.value = emptyList()
        }
    }

    private companion object {
        const val SUCCESS_BODY = """
            {
              "result": "success",
              "provider": "https://www.exchangerate-api.com",
              "time_last_update_unix": 1797984151,
              "base_code": "USD",
              "rates": { "USD": 1, "EUR": 0.8571, "RUB": 78.95 }
            }
        """

        const val SCHEDULED_BODY = """
            {
              "result": "success",
              "time_last_update_unix": 1797984151,
              "time_next_update_unix": 1798070551,
              "base_code": "USD",
              "rates": { "USD": 1, "EUR": 0.8571, "KZT": 470.5 }
            }
        """
    }
}
