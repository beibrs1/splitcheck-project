package com.splitcheck.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.splitcheck.app.domain.CurrencyConverter
import com.splitcheck.app.domain.DebtCalculator
import com.splitcheck.app.domain.SpendingStats
import com.splitcheck.app.domain.model.Category
import com.splitcheck.app.domain.model.CategorySpending
import com.splitcheck.app.domain.model.Expense
import com.splitcheck.app.domain.model.Friend
import com.splitcheck.app.domain.model.RatesSnapshot
import com.splitcheck.app.domain.model.RefreshState
import com.splitcheck.app.domain.model.toNewExpense
import com.splitcheck.app.domain.repository.ExpenseRepository
import com.splitcheck.app.domain.repository.FriendRepository
import com.splitcheck.app.domain.repository.RatesRepository
import com.splitcheck.app.domain.repository.SettingsRepository
import com.splitcheck.app.ui.common.RatesStatus
import com.splitcheck.app.ui.common.startOfDay
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.math.BigDecimal

data class ShareRow(val name: String, val amount: BigDecimal)

data class ExpenseRow(
    val id: Long,
    val title: String,
    val amount: BigDecimal,
    val currency: String,
    val convertedAmount: BigDecimal?,
    val payerName: String,
    val receiverName: String,
    val category: Category,
    val isSettlement: Boolean,
    val shares: List<ShareRow>,
)

data class DayGroup(val dayStart: Long, val items: List<ExpenseRow>)

data class HomeUiState(
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
    val currency: String = "",
    val myBalance: BigDecimal = BigDecimal.ZERO,
    val totalSpent: BigDecimal = BigDecimal.ZERO,
    val friendsCount: Int = 0,
    val friends: List<Friend> = emptyList(),
    val stats: List<CategorySpending> = emptyList(),
    val days: List<DayGroup> = emptyList(),
    val rates: RatesStatus = RatesStatus(),
    val missingCurrencies: Set<String> = emptySet(),
    val searchQuery: String = "",
    val selectedCategory: Category? = null,
    val selectedFriendId: Long? = null,
)

private data class FilterParams(
    val query: String,
    val category: Category?,
    val friendId: Long?,
)

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    private val friendRepository: FriendRepository,
    private val expenseRepository: ExpenseRepository,
    private val ratesRepository: RatesRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val reloadTrigger = MutableStateFlow(0)
    private val _searchQuery = MutableStateFlow("")
    private val _selectedCategory = MutableStateFlow<Category?>(null)
    private val _selectedFriendId = MutableStateFlow<Long?>(null)

    private var latestExpenses: List<Expense> = emptyList()
    private var lastDeleted: Expense? = null

    private val _deletedTitle = MutableStateFlow<String?>(null)
    val deletedTitle: StateFlow<String?> = _deletedTitle.asStateFlow()

    private val filterParams = combine(_searchQuery, _selectedCategory, _selectedFriendId) { q, c, f ->
        FilterParams(q, c, f)
    }

    val uiState: StateFlow<HomeUiState> = reloadTrigger
        .flatMapLatest {
            combine(
                friendRepository.observeFriends(),
                expenseRepository.observeExpenses(),
                ratesRepository.observeRates(),
                combine(ratesRepository.refreshState, settingsRepository.settlementCurrency, filterParams, ::Triple),
            ) { friends, expenses, rates, (refresh, currency, filter) ->
                buildState(friends, expenses, rates, refresh, currency, filter)
            }.catch { emit(HomeUiState(isLoading = false, loadFailed = true)) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    init {
        viewModelScope.launch { ratesRepository.refresh() }
    }

    val currentLanguage: StateFlow<String> = settingsRepository.appLanguage

    fun setLanguage(tag: String) {
        settingsRepository.setAppLanguage(tag)
    }

    val currentTheme: StateFlow<String> = settingsRepository.themeMode

    fun setTheme(mode: String) {
        settingsRepository.setThemeMode(mode)
    }

    fun onSearchQueryChange(query: String) { _searchQuery.value = query }
    fun onCategorySelect(category: Category?) { _selectedCategory.value = category }
    fun onFriendSelect(friendId: Long?) { _selectedFriendId.value = friendId }

    fun refreshRates() {
        viewModelScope.launch { ratesRepository.forceRefresh() }
    }

    fun retry() {
        reloadTrigger.value++
        refreshRates()
    }

    fun deleteExpense(expenseId: Long) {
        val expense = latestExpenses.firstOrNull { it.id == expenseId } ?: return
        viewModelScope.launch {
            runCatching { expenseRepository.deleteExpense(expenseId) }.onSuccess {
                lastDeleted = expense
                _deletedTitle.value = expense.title
            }
        }
    }

    fun undoDelete() {
        val expense = lastDeleted ?: return
        lastDeleted = null
        viewModelScope.launch { runCatching { expenseRepository.addExpense(expense.toNewExpense()) } }
    }

    fun deletedMessageShown() {
        _deletedTitle.value = null
    }

    private fun buildState(
        friends: List<Friend>,
        expenses: List<Expense>,
        rates: RatesSnapshot,
        refresh: RefreshState,
        currency: String,
        filter: FilterParams,
    ): HomeUiState {
        latestExpenses = expenses
        val converter = CurrencyConverter(rates.perUsd)
        val summary = DebtCalculator.calculate(expenses, converter, currency)
        val me = friends.firstOrNull { it.isMe }
        val names = friends.associate { it.id to it.name }

        val filteredExpenses = expenses.filter { expense ->
            val matchesQuery = filter.query.isBlank() ||
                expense.title.contains(filter.query, ignoreCase = true) ||
                names[expense.payerId]?.contains(filter.query, ignoreCase = true) == true
            val matchesCategory = filter.category == null || expense.category == filter.category
            val matchesFriend = filter.friendId == null ||
                expense.payerId == filter.friendId ||
                expense.shares.any { it.friendId == filter.friendId }
            matchesQuery && matchesCategory && matchesFriend
        }

        val rows = filteredExpenses.map { expense ->
            ExpenseRow(
                id = expense.id,
                title = expense.title,
                amount = expense.amount,
                currency = expense.currency,
                convertedAmount = if (expense.currency == currency) null else converter.convert(expense.amount, expense.currency, currency),
                payerName = names[expense.payerId].orEmpty(),
                receiverName = expense.shares.firstOrNull()?.let { names[it.friendId] }.orEmpty(),
                category = expense.category,
                isSettlement = expense.isSettlement,
                shares = expense.shares.map { ShareRow(names[it.friendId].orEmpty(), it.amount) },
            )
        }
        val days = filteredExpenses.zip(rows)
            .groupBy { (expense, _) -> startOfDay(expense.createdAt) }
            .map { (day, pairs) -> DayGroup(day, pairs.map { it.second }) }

        return HomeUiState(
            isLoading = false,
            currency = currency,
            myBalance = me?.let { summary.balances[it.id] } ?: BigDecimal.ZERO,
            totalSpent = SpendingStats.totalSpent(expenses, converter, currency),
            friendsCount = friends.count { !it.isMe },
            friends = friends,
            stats = SpendingStats.byCategory(expenses, converter, currency),
            days = days,
            rates = RatesStatus.from(rates, refresh),
            missingCurrencies = summary.missingCurrencies,
            searchQuery = filter.query,
            selectedCategory = filter.category,
            selectedFriendId = filter.friendId,
        )
    }
}
