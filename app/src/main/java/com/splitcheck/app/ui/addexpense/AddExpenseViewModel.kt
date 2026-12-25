package com.splitcheck.app.ui.addexpense

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.splitcheck.app.domain.Currencies
import com.splitcheck.app.domain.MoneyParser
import com.splitcheck.app.domain.SplitCalculator
import com.splitcheck.app.domain.model.Category
import com.splitcheck.app.domain.model.Friend
import com.splitcheck.app.domain.model.NewExpense
import com.splitcheck.app.domain.model.Share
import com.splitcheck.app.domain.model.SplitError
import com.splitcheck.app.domain.model.SplitException
import com.splitcheck.app.domain.repository.ExpenseRepository
import com.splitcheck.app.domain.repository.FriendRepository
import com.splitcheck.app.domain.repository.RatesRepository
import com.splitcheck.app.domain.repository.SettingsRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode

enum class SplitMode { EQUAL, EXACT, PERCENTAGE, PARTS }

data class AddExpenseUiState(
    val editingExpenseId: Long? = null,
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
    val friends: List<Friend> = emptyList(),
    val currencies: List<String> = emptyList(),
    val title: String = "",
    val amountText: String = "",
    val tipPercentText: String = "0",
    val finalAmount: BigDecimal? = null,
    val currency: String = "",
    val category: Category = Category.FOOD,
    val payerId: Long? = null,
    val participantIds: Set<Long> = emptySet(),
    val splitMode: SplitMode = SplitMode.EQUAL,
    val customInputs: Map<Long, String> = emptyMap(),
    val titleError: Boolean = false,
    val amountError: Boolean = false,
    val participantsError: Boolean = false,
    val customError: Boolean = false,
    val splitError: SplitError? = null,
    val preview: List<Share> = emptyList(),
    val isSaving: Boolean = false,
    val saveFailed: Boolean = false,
    val saved: Boolean = false,
)

class AddExpenseViewModel(
    private val friendRepository: FriendRepository,
    private val expenseRepository: ExpenseRepository,
    private val ratesRepository: RatesRepository,
    settingsRepository: SettingsRepository,
    private val editingExpenseId: Long? = null,
) : ViewModel() {

    private val defaultCurrency = settingsRepository.settlementCurrency.value
    private val _uiState = MutableStateFlow(AddExpenseUiState(editingExpenseId = editingExpenseId, currency = defaultCurrency))
    val uiState: StateFlow<AddExpenseUiState> = _uiState.asStateFlow()
    private var loadJob: Job? = null

    init {
        load()
    }

    fun retry() = load()

    fun onTitleChange(title: String) = _uiState.update { it.copy(title = title, titleError = false) }

    fun onAmountChange(text: String) = updateForm { it.copy(amountText = text, amountError = false, splitError = null) }

    fun onTipPercentChange(percentText: String) = updateForm { it.copy(tipPercentText = percentText) }

    fun onSplitModeChange(mode: SplitMode) = updateForm { it.copy(splitMode = mode, customError = false, splitError = null) }

    fun onCustomInputChange(friendId: Long, value: String) = updateForm { state ->
        val updated = state.customInputs.toMutableMap()
        updated[friendId] = value
        state.copy(customInputs = updated, customError = false, splitError = null)
    }

    fun onCurrencyChange(currency: String) = _uiState.update { it.copy(currency = currency) }

    fun onCategoryChange(category: Category) = _uiState.update { it.copy(category = category) }

    fun onPayerChange(friendId: Long) = _uiState.update { it.copy(payerId = friendId) }

    fun onParticipantToggle(friendId: Long) = updateForm { state ->
        val ids = if (friendId in state.participantIds) state.participantIds - friendId else state.participantIds + friendId
        state.copy(participantIds = ids, participantsError = false, splitError = null)
    }

    fun save() {
        val state = _uiState.value
        val baseAmount = MoneyParser.parse(state.amountText)
        val tipPct = state.tipPercentText.replace(',', '.').toBigDecimalOrNull() ?: BigDecimal.ZERO
        val finalAmount = baseAmount?.let { SplitCalculator.calculateTotalWithTip(it, tipPct) }
        val participants = orderedParticipants(state)

        var splitError: SplitError? = null
        val shares = try {
            calculateShares(state, finalAmount, participants)
        } catch (e: SplitException) {
            splitError = e.error
            null
        }

        val errors = state.copy(
            splitError = splitError.takeIf { baseAmount != null && participants.isNotEmpty() },
            titleError = state.title.isBlank(),
            amountError = baseAmount == null,
            participantsError = participants.isEmpty(),
            customError = shares == null && baseAmount != null && participants.isNotEmpty(),
        )
        if (errors.titleError || errors.amountError || errors.participantsError || errors.customError || state.payerId == null || shares == null || finalAmount == null) {
            _uiState.value = errors
            return
        }

        _uiState.update { it.copy(isSaving = true, saveFailed = false) }
        viewModelScope.launch {
            val newExpense = NewExpense(
                title = state.title,
                amount = finalAmount,
                currency = state.currency,
                payerId = state.payerId,
                shares = shares,
                category = state.category,
            )
            val result = runCatching {
                if (editingExpenseId != null) {
                    expenseRepository.updateExpense(editingExpenseId, newExpense)
                } else {
                    expenseRepository.addExpense(newExpense)
                }
            }
            _uiState.update {
                it.copy(
                    isSaving = false,
                    saved = result.isSuccess,
                    saveFailed = result.isFailure,
                    splitError = (result.exceptionOrNull() as? SplitException)?.error,
                )
            }
        }
    }

    private fun load() {
        loadJob?.cancel()
        _uiState.update { it.copy(isLoading = true, loadFailed = false) }
        loadJob = viewModelScope.launch {
            combine(friendRepository.observeFriends(), ratesRepository.observeRates()) { friends, rates ->
                friends to Currencies.available(rates.perUsd, defaultCurrency)
            }
                .catch { _uiState.update { it.copy(isLoading = false, loadFailed = true) } }
                .collect { (friends, currencies) ->
                    val existing = editingExpenseId?.let { expenseRepository.getExpenseById(it) }
                    updateForm { state ->
                        val firstLoad = state.friends.isEmpty()
                        if (existing != null && firstLoad) {
                            state.copy(
                                isLoading = false,
                                loadFailed = false,
                                friends = friends,
                                currencies = currencies,
                                title = existing.title,
                                amountText = existing.amount.toPlainString(),
                                currency = existing.currency,
                                category = existing.category,
                                payerId = existing.payerId,
                                participantIds = existing.shares.map { it.friendId }.toSet(),
                                splitMode = if (isEqualSplit(existing.amount, existing.shares)) SplitMode.EQUAL else SplitMode.EXACT,
                                customInputs = existing.shares.associate { it.friendId to it.amount.toPlainString() },
                            )
                        } else {
                            state.copy(
                                isLoading = false,
                                loadFailed = false,
                                friends = friends,
                                currencies = currencies,
                                payerId = state.payerId ?: friends.firstOrNull { it.isMe }?.id,
                                participantIds = if (firstLoad) friends.map { it.id }.toSet() else state.participantIds,
                            )
                        }
                    }
                }
        }
    }

    private fun updateForm(transform: (AddExpenseUiState) -> AddExpenseUiState) = _uiState.update { state ->
        val next = transform(state)
        val baseAmount = MoneyParser.parse(next.amountText)
        val tipPct = next.tipPercentText.replace(',', '.').toBigDecimalOrNull() ?: BigDecimal.ZERO
        val finalAmount = baseAmount?.let { SplitCalculator.calculateTotalWithTip(it, tipPct) }
        val participants = orderedParticipants(next)
        val shares = try {
            calculateShares(next, finalAmount, participants)
        } catch (e: SplitException) {
            emptyList()
        }
        next.copy(
            finalAmount = finalAmount,
            preview = shares,
        )
    }

    private fun calculateShares(
        state: AddExpenseUiState,
        finalAmount: BigDecimal?,
        participants: List<Long>,
    ): List<Share> {
        if (finalAmount == null || participants.isEmpty()) return emptyList()
        return when (state.splitMode) {
            SplitMode.EQUAL -> SplitCalculator.split(finalAmount, participants)
            SplitMode.EXACT -> {
                val map = participants.associateWith { friendId ->
                    state.customInputs[friendId]?.replace(',', '.')?.toBigDecimalOrNull() ?: BigDecimal.ZERO
                }
                SplitCalculator.splitExact(finalAmount, map)
            }
            SplitMode.PERCENTAGE -> {
                val map = participants.associateWith { friendId ->
                    state.customInputs[friendId]?.replace(',', '.')?.toBigDecimalOrNull() ?: BigDecimal.ZERO
                }
                SplitCalculator.splitPercentage(finalAmount, map)
            }
            SplitMode.PARTS -> {
                val map = participants.associateWith { friendId ->
                    state.customInputs[friendId]?.replace(',', '.')?.toBigDecimalOrNull() ?: BigDecimal.ONE
                }
                SplitCalculator.splitParts(finalAmount, map)
            }
        }
    }

    private fun isEqualSplit(amount: BigDecimal, shares: List<Share>): Boolean {
        val equal = runCatching { SplitCalculator.split(amount, shares.map { it.friendId }) }.getOrNull() ?: return false
        fun List<Share>.amounts() = map { it.amount.setScale(SplitCalculator.SCALE, RoundingMode.HALF_UP) }.sorted()
        return equal.amounts() == shares.amounts()
    }

    private fun orderedParticipants(state: AddExpenseUiState): List<Long> =
        state.friends.map { it.id }.filter { it in state.participantIds }
}
