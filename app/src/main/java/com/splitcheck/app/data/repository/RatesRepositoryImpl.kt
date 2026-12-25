package com.splitcheck.app.data.repository

import com.splitcheck.app.data.local.dao.RateDao
import com.splitcheck.app.data.local.entity.RateEntity
import com.splitcheck.app.data.remote.RatesApi
import com.splitcheck.app.data.remote.RatesResponseDto
import com.splitcheck.app.domain.model.RatesError
import com.splitcheck.app.domain.model.RatesSnapshot
import com.splitcheck.app.domain.model.RefreshState
import com.splitcheck.app.domain.repository.RatesRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerializationException
import java.io.IOException
import java.io.InterruptedIOException
import java.math.BigDecimal

class RatesRepositoryImpl(
    private val api: RatesApi,
    private val rateDao: RateDao,
    private val clock: () -> Long = System::currentTimeMillis,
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

    override suspend fun refresh(): RatesError? = mutex.withLock {
        _refreshState.value = RefreshState.Refreshing
        val error = loadAndCache()
        _refreshState.value = if (error == null) RefreshState.Idle else RefreshState.Failed(error)
        error
    }

    override suspend fun setManualRate(currency: String, ratePerUsd: BigDecimal) {
        if (ratePerUsd.signum() <= 0) return
        rateDao.upsertAll(listOf(RateEntity(currency, ratePerUsd, clock())))
    }

    private suspend fun loadAndCache(): RatesError? {
        val response = try {
            api.latestUsd()
        } catch (e: CancellationException) {
            throw e
        } catch (e: InterruptedIOException) {
            return RatesError.Timeout
        } catch (e: IOException) {
            return RatesError.NoNetwork
        } catch (e: SerializationException) {
            return RatesError.EmptyResponse
        } catch (e: Exception) {
            return RatesError.Server(null)
        }

        if (!response.isSuccessful) return RatesError.Server(response.code())
        val body = response.body() ?: return RatesError.EmptyResponse
        if (body.result != null && body.result != "success") return RatesError.Server(null)

        val rates = parseRates(body)
        if (rates.isEmpty()) return RatesError.EmptyResponse
        if (BASE_CURRENCY !in rates) return RatesError.MissingCurrency(BASE_CURRENCY)

        val updatedAt = body.updatedAtUnix?.times(1000) ?: clock()
        rateDao.replaceAll(rates.map { (code, perUsd) -> RateEntity(code, perUsd, updatedAt) })
        return null
    }

    private fun parseRates(body: RatesResponseDto): Map<String, BigDecimal> =
        body.rates.orEmpty()
            .mapNotNull { (code, value) ->
                val rate = value.content.toBigDecimalOrNull()
                if (rate == null || rate.signum() <= 0) null else code to rate
            }
            .toMap()

    companion object {
        const val BASE_CURRENCY = "USD"
    }
}
