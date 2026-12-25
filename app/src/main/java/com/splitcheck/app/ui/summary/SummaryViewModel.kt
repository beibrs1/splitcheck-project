package com.splitcheck.app.ui.summary

import com.splitcheck.app.domain.ShareLabels
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.splitcheck.app.domain.Currencies
import com.splitcheck.app.domain.CurrencyConverter
import com.splitcheck.app.domain.DebtCalculator
import com.splitcheck.app.domain.Settlements
import com.splitcheck.app.domain.ShareTextBuilder
import com.splitcheck.app.domain.model.Debt
import com.splitcheck.app.domain.model.Expense
import com.splitcheck.app.domain.model.Friend
import com.splitcheck.app.domain.model.RatesSnapshot
import com.splitcheck.app.domain.model.RefreshState
import com.splitcheck.app.domain.repository.ExpenseRepository
import com.splitcheck.app.domain.repository.FriendRepository
import com.splitcheck.app.domain.repository.RatesRepository
import com.splitcheck.app.domain.repository.SettingsRepository
import com.splitcheck.app.ui.common.RatesStatus
import com.splitcheck.app.ui.common.formatDateTime
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.math.BigDecimal

data class DebtRow(
    val fromId: Long,
    val toId: Long,
    val fromName: String,
    val toName: String,
    val amount: BigDecimal,
    val involvesMe: Boolean,
    val iOwe: Boolean,
)

data class SummaryUiState(
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
    val hasExpenses: Boolean = false,
    val currency: String = "",
    val currencies: List<String> = emptyList(),
    val debts: List<DebtRow> = emptyList(),
    val myBalance: BigDecimal = BigDecimal.ZERO,
    val rates: RatesStatus = RatesStatus(),
    val missingCurrencies: Set<String> = emptySet(),
    val shareText: String = "",
    val paymentDetails: String = "",
    val rawDebtsCount: Int = 0,
    val optimizedDebtsCount: Int = 0,
    val manualRateCurrency: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class SummaryViewModel(
    private val friendRepository: FriendRepository,
    private val expenseRepository: ExpenseRepository,
    private val ratesRepository: RatesRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val reloadTrigger = MutableStateFlow(0)
    private var latestRates: Set<String> = emptySet()

    val uiState: StateFlow<SummaryUiState> = reloadTrigger
        .flatMapLatest {
            combine(
                friendRepository.observeFriends(),
                expenseRepository.observeExpenses(),
                ratesRepository.observeRates(),
                combine(ratesRepository.refreshState, settingsRepository.settlementCurrency, settingsRepository.paymentDetails, ::Triple),
            ) { friends, expenses, rates, (refresh, currency, paymentDetails) ->
                buildState(friends, expenses, rates, refresh, currency, paymentDetails)
            }.catch { emit(SummaryUiState(isLoading = false, loadFailed = true)) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SummaryUiState())

    fun selectCurrency(currency: String) = settingsRepository.setSettlementCurrency(currency)

    fun updatePaymentDetails(details: String) = settingsRepository.setPaymentDetails(details)

    fun setManualRate(rateText: String) = setManualRate(uiState.value.currency, rateText)

    fun setManualRate(currency: String, rateText: String) {
        val rate = rateText.trim().replace(',', '.').toBigDecimalOrNull()?.takeIf { it.signum() > 0 } ?: return
        viewModelScope.launch {
            if (BASE_CURRENCY !in latestRates) ratesRepository.setManualRate(BASE_CURRENCY, BigDecimal.ONE)
            ratesRepository.setManualRate(currency, rate)
        }
    }

    fun refreshRates() {
        viewModelScope.launch { ratesRepository.forceRefresh() }
    }

    fun retry() {
        reloadTrigger.value++
        refreshRates()
    }

    fun settle(row: DebtRow, title: String) {
        val currency = uiState.value.currency
        viewModelScope.launch {
            expenseRepository.addExpense(
                Settlements.create(Debt(row.fromId, row.toId, row.amount), currency, title),
            )
        }
    }

    fun shareText(labels: ShareLabels, meName: String): String {
        val state = uiState.value
        val names = buildMap {
            state.debts.forEach { row ->
                put(row.fromId, if (row.iOwe) meName else row.fromName)
                put(row.toId, if (row.involvesMe && !row.iOwe) meName else row.toName)
            }
        }
        return ShareTextBuilder.build(
            debts = state.debts.map { Debt(it.fromId, it.toId, it.amount) },
            namesById = names,
            currency = state.currency,
            ratesDate = state.rates.updatedAt?.let(::formatDateTime),
            paymentDetails = state.paymentDetails,
            rawDebtsCount = state.rawDebtsCount,
            labels = labels,
        )
    }

    private fun buildState(
        friends: List<Friend>,
        expenses: List<Expense>,
        rates: RatesSnapshot,
        refresh: RefreshState,
        currency: String,
        paymentDetails: String,
    ): SummaryUiState {
        latestRates = rates.perUsd.keys
        val summary = DebtCalculator.calculate(expenses, CurrencyConverter(rates.perUsd), currency)
        val names = friends.associate { it.id to it.name }
        val meId = friends.firstOrNull { it.isMe }?.id

        return SummaryUiState(
            isLoading = false,
            hasExpenses = expenses.isNotEmpty(),
            currency = currency,
            currencies = Currencies.available(rates.perUsd, currency),
            debts = summary.debts.map {
                DebtRow(
                    fromId = it.fromId,
                    toId = it.toId,
                    fromName = names[it.fromId].orEmpty(),
                    toName = names[it.toId].orEmpty(),
                    amount = it.amount,
                    involvesMe = it.fromId == meId || it.toId == meId,
                    iOwe = it.fromId == meId,
                )
            },
            myBalance = meId?.let { summary.balances[it] } ?: BigDecimal.ZERO,
            rates = RatesStatus.from(rates, refresh),
            missingCurrencies = summary.missingCurrencies,
            paymentDetails = paymentDetails,
            rawDebtsCount = summary.rawDebtsCount,
            optimizedDebtsCount = summary.debts.size,
            manualRateCurrency = if (summary.missingCurrencies.isEmpty()) null
            else (summary.missingCurrencies.sorted() + currency).firstOrNull { it !in rates.perUsd && it != BASE_CURRENCY },
            shareText = ShareTextBuilder.build(
                debts = summary.debts,
                namesById = names,
                currency = currency,
                ratesDate = rates.updatedAt?.let(::formatDateTime),
                paymentDetails = paymentDetails,
                rawDebtsCount = summary.rawDebtsCount,
            ),
        )
    }
}

private const val BASE_CURRENCY = "USD"
