package com.splitcheck.app.ui.friends

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.splitcheck.app.domain.CurrencyConverter
import com.splitcheck.app.domain.DebtCalculator
import com.splitcheck.app.domain.model.Friend
import com.splitcheck.app.domain.repository.DeleteFriendResult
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

enum class FriendsMessage { InUse, SaveFailed }

data class FriendRow(val friend: Friend, val balance: BigDecimal)

data class FriendsUiState(
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
    val friends: List<FriendRow> = emptyList(),
    val currency: String = "",
    val newName: String = "",
    val nameError: Boolean = false,
    val message: FriendsMessage? = null,
)

class FriendsViewModel(
    private val friendRepository: FriendRepository,
    private val expenseRepository: ExpenseRepository,
    private val ratesRepository: RatesRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(FriendsUiState())
    val uiState: StateFlow<FriendsUiState> = _uiState.asStateFlow()
    private var loadJob: Job? = null

    init {
        load()
    }

    fun retry() = load()

    fun onNameChange(name: String) = _uiState.update { it.copy(newName = name, nameError = false) }

    fun addFriend() {
        val name = _uiState.value.newName.trim()
        if (name.isEmpty()) {
            _uiState.update { it.copy(nameError = true) }
            return
        }
        viewModelScope.launch {
            runCatching { friendRepository.addFriend(name) }
                .onSuccess { _uiState.update { it.copy(newName = "") } }
                .onFailure { _uiState.update { it.copy(message = FriendsMessage.SaveFailed) } }
        }
    }

    fun deleteFriend(friendId: Long) {
        viewModelScope.launch {
            when (runCatching { friendRepository.deleteFriend(friendId) }.getOrNull()) {
                DeleteFriendResult.Deleted -> Unit
                DeleteFriendResult.InUse -> _uiState.update { it.copy(message = FriendsMessage.InUse) }
                null -> _uiState.update { it.copy(message = FriendsMessage.SaveFailed) }
            }
        }
    }

    fun messageShown() = _uiState.update { it.copy(message = null) }

    private fun load() {
        loadJob?.cancel()
        _uiState.update { it.copy(isLoading = true, loadFailed = false) }
        loadJob = viewModelScope.launch {
            combine(
                friendRepository.observeFriends(),
                expenseRepository.observeExpenses(),
                ratesRepository.observeRates(),
                settingsRepository.settlementCurrency,
            ) { friends, expenses, rates, currency ->
                val balances = DebtCalculator.calculate(expenses, CurrencyConverter(rates.perUsd), currency).balances
                currency to friends.map { FriendRow(it, balances[it.id] ?: BigDecimal.ZERO) }
            }
                .catch { _uiState.update { it.copy(isLoading = false, loadFailed = true) } }
                .collect { (currency, rows) ->
                    _uiState.update { it.copy(isLoading = false, loadFailed = false, friends = rows, currency = currency) }
                }
        }
    }
}
