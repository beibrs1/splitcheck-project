package com.splitcheck.app.ui.friends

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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal

class FriendsViewModelTest {

    @Test
    fun friendsViewModelAddsAndLoadsFriends() = runTest {
        val friendsFlow = MutableStateFlow(listOf(Friend(1, "Я", true), Friend(2, "Анна", false)))
        val friendRepo = object : FriendRepository {
            override fun observeFriends(): Flow<List<Friend>> = friendsFlow
            override suspend fun addFriend(name: String): Long {
                friendsFlow.value = friendsFlow.value + Friend(3, name, false)
                return 3L
            }
            override suspend fun deleteFriend(friendId: Long): DeleteFriendResult = DeleteFriendResult.Deleted
        }
        val expenseRepo = object : ExpenseRepository {
            override fun observeExpenses(): Flow<List<Expense>> = MutableStateFlow(emptyList())
            override suspend fun getExpenseById(expenseId: Long) = null
            override suspend fun addExpense(expense: NewExpense) = 1L
            override suspend fun updateExpense(expenseId: Long, expense: NewExpense) {}
            override suspend fun deleteExpense(expenseId: Long) {}
        }
        val ratesRepo = object : RatesRepository {
            override val refreshState = MutableStateFlow(RefreshState.Idle)
            override fun observeRates(): Flow<RatesSnapshot> = MutableStateFlow(RatesSnapshot(emptyMap(), null))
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

        val viewModel = FriendsViewModel(friendRepo, expenseRepo, ratesRepo, settingsRepo)
        var state = viewModel.uiState.first { !it.isLoading }
        assertEquals(2, state.friends.size)

        viewModel.onNameChange("Борис")
        viewModel.addFriend()

        state = viewModel.uiState.first { it.friends.size == 3 }
        assertEquals("Борис", state.friends[2].friend.name)
    }
}
