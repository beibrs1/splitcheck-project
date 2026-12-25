package com.splitcheck.app.data.repository

import com.splitcheck.app.data.local.dao.RateDao
import com.splitcheck.app.data.local.entity.RateEntity
import com.splitcheck.app.data.remote.InMemoryRatesUpdateSchedule
import com.splitcheck.app.data.remote.RatesApi
import com.splitcheck.app.data.remote.RatesResponseDto
import com.splitcheck.app.data.remote.RatesUpdateSchedule
import com.splitcheck.app.domain.model.RatesError
import com.splitcheck.app.domain.model.RatesSnapshot
import com.splitcheck.app.domain.model.RefreshState
import com.splitcheck.app.domain.repository.RatesRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerializationException
import retrofit2.Response
import java.io.IOException
import java.io.InterruptedIOException
import java.math.BigDecimal

class RatesRepositoryImpl(
    private val api: RatesApi,
    private val rateDao: RateDao,
    private val clock: () -> Long = System::currentTimeMillis,
    private val schedule: RatesUpdateSchedule = InMemoryRatesUpdateSchedule(),
    private val pause: suspend (Long) -> Unit = { delay(it) },
    private val onConnectionProblem: () -> Unit = {},
) : RatesRepository {

    private val mutex = Mutex()
    private val _refreshState = MutableStateFlow<RefreshState>(RefreshState.Idle)
    override val refreshState: StateFlow<RefreshState> = _refreshState.asStateFlow()

    override fun observeRates(): Flow<RatesSnapshot> = rateDao.observeAll().map { rates ->
        RatesSnapshot(
            perUsd = rates.associate { it.currency to it.perUsd },
            updatedAt = rates.maxOfOrNull { it.updatedAt },
        )
    }

    override suspend fun refresh(): RatesError? = refresh(force = false)

    override suspend fun forceRefresh(): RatesError? = refresh(force = true)

    private suspend fun refresh(force: Boolean): RatesError? = mutex.withLock {
        if (!force && isCacheFresh()) return@withLock null

        _refreshState.value = RefreshState.Refreshing
        val error = loadWithRetries()
        _refreshState.value = if (error == null) RefreshState.Idle else RefreshState.Failed(error)
        if (error == RatesError.NoNetwork || error == RatesError.Timeout) onConnectionProblem()
        error
    }

    override suspend fun setManualRate(currency: String, ratePerUsd: BigDecimal) {
        if (ratePerUsd.signum() <= 0) return
        rateDao.upsertAll(listOf(RateEntity(currency, ratePerUsd, clock())))
    }

    private suspend fun isCacheFresh(): Boolean {
        val nextUpdateAt = schedule.nextUpdateAt ?: return false
        return clock() < nextUpdateAt && rateDao.count() > 0
    }

    private suspend fun loadWithRetries(): RatesError? {
        var attempt = 0
        while (true) {
            val outcome = loadAndCache()
            val error = outcome.error ?: return null
            if (!error.isTemporary() || attempt >= RETRY_DELAYS_MS.size) return error
            pause(outcome.retryAfterMs ?: RETRY_DELAYS_MS[attempt])
            attempt++
        }
    }

    private suspend fun loadAndCache(): Outcome {
        val response = try {
            api.latestUsd()
        } catch (e: CancellationException) {
            throw e
        } catch (e: InterruptedIOException) {
            return Outcome(RatesError.Timeout)
        } catch (e: IOException) {
            return Outcome(RatesError.NoNetwork)
        } catch (e: SerializationException) {
            return Outcome(RatesError.EmptyResponse)
        } catch (e: Exception) {
            return Outcome(RatesError.Server(null))
        }

        if (!response.isSuccessful) return Outcome(RatesError.Server(response.code()), response.retryAfterMs())
        val body = response.body() ?: return Outcome(RatesError.EmptyResponse)
        if (body.result != null && body.result != "success") return Outcome(RatesError.Server(null))
        if (body.baseCode != null && body.baseCode != BASE_CURRENCY) {
            return Outcome(RatesError.MissingCurrency(BASE_CURRENCY))
        }

        val rates = parseRates(body)
        if (rates.isEmpty()) return Outcome(RatesError.EmptyResponse)
        if (BASE_CURRENCY !in rates) return Outcome(RatesError.MissingCurrency(BASE_CURRENCY))

        val updatedAt = body.updatedAtUnix?.times(1000) ?: clock()
        rateDao.replaceAll(rates.map { (code, perUsd) -> RateEntity(code, perUsd, updatedAt) })
        schedule.nextUpdateAt = body.nextUpdateAtUnix?.times(1000)
        return Outcome(null)
    }

    private fun parseRates(body: RatesResponseDto): Map<String, BigDecimal> =
        body.rates.orEmpty()
            .mapNotNull { (code, value) ->
                val rate = if (value.isString) null else value.content.toBigDecimalOrNull()
                if (!CURRENCY_CODE.matches(code) || rate == null || rate.signum() <= 0) null else code to rate
            }
            .toMap()

    private fun RatesError.isTemporary(): Boolean = when (this) {
        RatesError.Timeout -> true
        is RatesError.Server -> code == 429 || (code != null && code in 500..599)
        else -> false
    }

    private fun Response<*>.retryAfterMs(): Long? =
        headers()["Retry-After"]?.trim()?.toLongOrNull()
            ?.takeIf { it >= 0 }
            ?.let { minOf(it * 1000, MAX_RETRY_AFTER_MS) }

    private class Outcome(val error: RatesError?, val retryAfterMs: Long? = null)

    companion object {
        const val BASE_CURRENCY = "USD"
        val RETRY_DELAYS_MS = listOf(1_000L, 3_000L)
        const val MAX_RETRY_AFTER_MS = 10_000L
        private val CURRENCY_CODE = Regex("[A-Z]{3}")
    }
}
