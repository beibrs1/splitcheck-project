package com.splitcheck.app.data.repository

import com.splitcheck.app.data.local.dao.RateDao
import com.splitcheck.app.data.local.entity.RateEntity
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
    private lateinit var repository: RatesRepositoryImpl

    @Before
    fun setUp() {
        server = MockWebServer().apply { start() }
        dao = FakeRateDao()
        val client = OkHttpClient.Builder()
            .readTimeout(500, TimeUnit.MILLISECONDS)
            .callTimeout(2, TimeUnit.SECONDS)
            .build()
        repository = RatesRepositoryImpl(
            api = RatesApi.create(server.url("/").toString(), client),
            rateDao = dao,
            clock = { 42L },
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
    fun serverErrorIsReported() = runTest {
        server.enqueue(MockResponse().setResponseCode(503))

        assertEquals(RatesError.Server(503), repository.refresh())
        assertEquals(RefreshState.Failed(RatesError.Server(503)), repository.refreshState.value)
    }

    @Test
    fun errorResultInBodyIsServerError() = runTest {
        server.enqueue(json("""{"result":"error","error-type":"unsupported-code"}"""))

        assertEquals(RatesError.Server(null), repository.refresh())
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
    fun timeoutIsReported() = runTest {
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE))

        assertEquals(RatesError.Timeout, repository.refresh())
    }

    @Test
    fun noServerMeansNoNetwork() = runTest {
        server.shutdown()

        assertEquals(RatesError.NoNetwork, repository.refresh())
    }

    @Test
    fun failedRefreshKeepsCachedRates() = runTest {
        server.enqueue(json(SUCCESS_BODY))
        repository.refresh()
        server.enqueue(MockResponse().setResponseCode(500))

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
    }
}
