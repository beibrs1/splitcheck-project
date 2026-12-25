package com.splitcheck.app.ui.home

import com.splitcheck.app.domain.model.Category
import com.splitcheck.app.domain.model.Expense
import com.splitcheck.app.domain.model.Friend
import com.splitcheck.app.domain.model.NewExpense
import com.splitcheck.app.domain.model.RatesSnapshot
import com.splitcheck.app.domain.model.RefreshState
import com.splitcheck.app.domain.model.Share
import com.splitcheck.app.domain.repository.DeleteFriendResult
import com.splitcheck.app.domain.repository.ExpenseRepository
import com.splitcheck.app.domain.repository.FriendRepository
import com.splitcheck.app.domain.repository.RatesRepository
import com.splitcheck.app.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

class HomeViewModelTest {

    @Test
    fun homeViewModelLoadsStateSuccessfully() = runTest {
        val friendsFlow = MutableStateFlow(listOf(Friend(1, "Я", true), Friend(2, "Анна", false)))
        val expensesFlow = MutableStateFlow(listOf(
            Expense(1, "Обед", BigDecimal("1000"), "KZT", 1, 0, listOf(Share(1, BigDecimal("500")), Share(2, BigDecimal("500"))), Category.FOOD)
        ))
        val ratesFlow = MutableStateFlow(RatesSnapshot(mapOf("KZT" to BigDecimal.ONE), 1000L))
        val refreshState = MutableStateFlow<RefreshState>(RefreshState.Idle)
        val currencyFlow = MutableStateFlow("KZT")

        val friendRepo = object : FriendRepository {
            override fun observeFriends(): Flow<List<Friend>> = friendsFlow
            override suspend fun addFriend(name: String): Long = 2L
            override suspend fun deleteFriend(friendId: Long) = DeleteFriendResult.Deleted
        }
        val expenseRepo = object : ExpenseRepository {
            override fun observeExpenses(): Flow<List<Expense>> = expensesFlow
            override suspend fun getExpenseById(expenseId: Long): Expense? = null
            override suspend fun addExpense(expense: NewExpense): Long = 1L
            override suspend fun updateExpense(expenseId: Long, expense: NewExpense) {}
            override suspend fun deleteExpense(expenseId: Long) {}
        }
        val ratesRepo = object : RatesRepository {
            override val refreshState = refreshState
            override fun observeRates(): Flow<RatesSnapshot> = ratesFlow
            override suspend fun refresh() = null
            override suspend fun setManualRate(currency: String, ratePerUsd: BigDecimal) {}
        }
        val settingsRepo = object : SettingsRepository {
            override val settlementCurrency = currencyFlow
            override fun setSettlementCurrency(currency: String) {}
            override val paymentDetails = MutableStateFlow("")
            override fun setPaymentDetails(details: String) {}
            override val appLanguage = MutableStateFlow("")
            override fun setAppLanguage(tag: String) {}
            override val themeMode = MutableStateFlow("light")
            override fun setThemeMode(mode: String) {}
        }

        val viewModel = HomeViewModel(friendRepo, expenseRepo, ratesRepo, settingsRepo)
        val state = viewModel.uiState.first { !it.isLoading }

        assertEquals(BigDecimal("500.00"), state.myBalance)
        assertEquals(BigDecimal("1000.00"), state.totalSpent)
        assertEquals(1, state.friendsCount)
    }
}
