package com.splitcheck.app.ui.addexpense

import com.splitcheck.app.domain.model.Expense
import com.splitcheck.app.domain.model.Friend
import com.splitcheck.app.domain.model.NewExpense
import com.splitcheck.app.domain.model.RatesSnapshot
import com.splitcheck.app.domain.model.RefreshState
import com.splitcheck.app.domain.repository.DeleteFriendResult
import com.splitcheck.app.domain.repository.ExpenseRepository
import com.splitcheck.app.domain.repository.FriendRepository
import com.splitcheck.app.domain.repository.RatesRepository
import com.splitcheck.app.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before

@OptIn(ExperimentalCoroutinesApi::class)
class AddExpenseViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun addExpenseViewModelSavesExpense() = runTest {
        val friendsFlow = MutableStateFlow(listOf(Friend(1, "Я", true), Friend(2, "Анна", false)))
        var savedExpense: NewExpense? = null

        val friendRepo = object : FriendRepository {
            override fun observeFriends(): Flow<List<Friend>> = friendsFlow
            override suspend fun addFriend(name: String) = 3L
            override suspend fun deleteFriend(friendId: Long) = DeleteFriendResult.Deleted
        }
        val expenseRepo = object : ExpenseRepository {
            override fun observeExpenses(): Flow<List<Expense>> = MutableStateFlow(emptyList())
            override suspend fun getExpenseById(expenseId: Long) = null
            override suspend fun addExpense(expense: NewExpense): Long {
                savedExpense = expense
                return 1L
            }
            override suspend fun updateExpense(expenseId: Long, expense: NewExpense) {}
            override suspend fun deleteExpense(expenseId: Long) {}
        }
        val ratesRepo = object : RatesRepository {
            override val refreshState = MutableStateFlow(RefreshState.Idle)
            override fun observeRates(): Flow<RatesSnapshot> = MutableStateFlow(RatesSnapshot(mapOf("KZT" to BigDecimal.ONE), 1000L))
            override suspend fun refresh() = null
            override suspend fun setManualRate(currency: String, ratePerUsd: BigDecimal) {}
        }
        val settingsRepo = object : SettingsRepository {
            override val settlementCurrency = MutableStateFlow("KZT")
            override fun setSettlementCurrency(currency: String) {}
            override val paymentDetails = MutableStateFlow("")
            override fun setPaymentDetails(details: String) {}
            override val appLanguage = MutableStateFlow("")
            override fun setAppLanguage(tag: String) {}
            override val themeMode = MutableStateFlow("light")
            override fun setThemeMode(mode: String) {}
        }

        val viewModel = AddExpenseViewModel(friendRepo, expenseRepo, ratesRepo, settingsRepo)
        testScheduler.advanceUntilIdle()

        viewModel.onTitleChange("Кофе")
        viewModel.onAmountChange("1000")
        viewModel.save()
        testScheduler.advanceUntilIdle()

        val saved = savedExpense
        assertTrue(saved != null)
        assertEquals("Кофе", saved?.title)
        assertEquals(BigDecimal("1000.00"), saved?.amount)
    }
}
