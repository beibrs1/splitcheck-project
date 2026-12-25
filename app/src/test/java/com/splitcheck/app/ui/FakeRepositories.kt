package com.splitcheck.app.ui

import com.splitcheck.app.domain.model.Expense
import com.splitcheck.app.domain.model.Friend
import com.splitcheck.app.domain.model.NewExpense
import com.splitcheck.app.domain.model.RatesError
import com.splitcheck.app.domain.model.RatesSnapshot
import com.splitcheck.app.domain.model.RefreshState
import com.splitcheck.app.domain.model.SplitError
import com.splitcheck.app.domain.model.SplitException
import com.splitcheck.app.domain.repository.DeleteFriendResult
import com.splitcheck.app.domain.repository.ExpenseRepository
import com.splitcheck.app.domain.repository.FriendRepository
import com.splitcheck.app.domain.repository.RatesRepository
import com.splitcheck.app.domain.repository.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import java.math.BigDecimal

@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(val dispatcher: TestDispatcher = StandardTestDispatcher()) : TestWatcher() {
    override fun starting(description: Description) = Dispatchers.setMain(dispatcher)
    override fun finished(description: Description) = Dispatchers.resetMain()
}

val ME = Friend(1, "Я", isMe = true)
val ANNA = Friend(2, "Анна", isMe = false)
val BORIS = Friend(3, "Борис", isMe = false)

class FakeFriendRepository(vararg initial: Friend) : FriendRepository {
    val friends = MutableStateFlow(initial.toList())
    val inUse = mutableSetOf<Long>()
    var failAdd = false

    override fun observeFriends(): Flow<List<Friend>> = friends

    override suspend fun addFriend(name: String): Long {
        if (failAdd) error("db is broken")
        val id = (friends.value.maxOfOrNull { it.id } ?: 0) + 1
        friends.update { it + Friend(id, name, isMe = false) }
        return id
    }

    override suspend fun deleteFriend(friendId: Long): DeleteFriendResult {
        if (friendId in inUse) return DeleteFriendResult.InUse
        friends.update { list -> list.filterNot { it.id == friendId } }
        return DeleteFriendResult.Deleted
    }
}

class FakeExpenseRepository(vararg initial: Expense) : ExpenseRepository {
    val expenses = MutableStateFlow(initial.toList())
    val added = mutableListOf<NewExpense>()
    val updated = mutableListOf<Pair<Long, NewExpense>>()
    var failDelete = false

    override fun observeExpenses(): Flow<List<Expense>> = expenses

    override suspend fun getExpenseById(expenseId: Long): Expense? = expenses.value.firstOrNull { it.id == expenseId }

    override suspend fun addExpense(expense: NewExpense): Long {
        val sum = expense.shares.fold(BigDecimal.ZERO) { acc, share -> acc + share.amount }
        if (sum.compareTo(expense.amount) != 0) throw SplitException(SplitError.SharesNotEqualTotal)
        added += expense
        val id = (expenses.value.maxOfOrNull { it.id } ?: 0) + 1
        expenses.update { it + expense.toExpense(id) }
        return id
    }

    override suspend fun updateExpense(expenseId: Long, expense: NewExpense) {
        updated += expenseId to expense
        expenses.update { list -> list.map { if (it.id == expenseId) expense.toExpense(expenseId) else it } }
    }

    override suspend fun deleteExpense(expenseId: Long) {
        if (failDelete) error("db is broken")
        expenses.update { list -> list.filterNot { it.id == expenseId } }
    }

    private fun NewExpense.toExpense(id: Long) = Expense(
        id = id,
        title = title,
        amount = amount,
        currency = currency,
        payerId = payerId,
        createdAt = createdAt ?: 0,
        shares = shares,
        category = category,
        isSettlement = isSettlement,
    )
}

class FakeRatesRepository(perUsd: Map<String, BigDecimal> = DEFAULT_RATES) : RatesRepository {
    val rates = MutableStateFlow(RatesSnapshot(perUsd, 1_000L))
    override val refreshState = MutableStateFlow<RefreshState>(RefreshState.Idle)
    var refreshCalls = 0
    var forceRefreshCalls = 0
    val manualRates = mutableMapOf<String, BigDecimal>()

    override fun observeRates(): Flow<RatesSnapshot> = rates
    override suspend fun refresh(): RatesError? { refreshCalls++; return null }
    override suspend fun forceRefresh(): RatesError? { forceRefreshCalls++; return null }
    override suspend fun setManualRate(currency: String, ratePerUsd: BigDecimal) { manualRates[currency] = ratePerUsd }

    companion object {
        val DEFAULT_RATES = mapOf("USD" to BigDecimal.ONE, "KZT" to BigDecimal("500"), "EUR" to BigDecimal("0.5"))
    }
}

class FakeSettingsRepository(currency: String = "KZT") : SettingsRepository {
    override val settlementCurrency = MutableStateFlow(currency)
    override fun setSettlementCurrency(currency: String) { settlementCurrency.value = currency }
    override val paymentDetails = MutableStateFlow("")
    override fun setPaymentDetails(details: String) { paymentDetails.value = details }
    override val appLanguage = MutableStateFlow("")
    override fun setAppLanguage(tag: String) { appLanguage.value = tag }
    override val themeMode = MutableStateFlow("light")
    override fun setThemeMode(mode: String) { themeMode.value = mode }
}
