package com.splitcheck.app.ui.summary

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
)

@OptIn(ExperimentalCoroutinesApi::class)
class SummaryViewModel(
    private val friendRepository: FriendRepository,
    private val expenseRepository: ExpenseRepository,
    private val ratesRepository: RatesRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val reloadTrigger = MutableStateFlow(0)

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

    fun setManualRate(rateText: String) {
        val rate = rateText.replace(',', '.').toBigDecimalOrNull() ?: return
        viewModelScope.launch {
            ratesRepository.setManualRate(uiState.value.currency, rate)
        }
    }

    fun refreshRates() {
        viewModelScope.launch { ratesRepository.refresh() }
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

    private fun buildState(
        friends: List<Friend>,
        expenses: List<Expense>,
        rates: RatesSnapshot,
        refresh: RefreshState,
        currency: String,
        paymentDetails: String,
    ): SummaryUiState {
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
