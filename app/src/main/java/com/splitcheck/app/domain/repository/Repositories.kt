package com.splitcheck.app.domain.repository

import com.splitcheck.app.domain.model.Expense
import com.splitcheck.app.domain.model.Friend
import com.splitcheck.app.domain.model.NewExpense
import com.splitcheck.app.domain.model.RatesError
import com.splitcheck.app.domain.model.RatesSnapshot
import com.splitcheck.app.domain.model.RefreshState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import java.math.BigDecimal

interface FriendRepository {
    fun observeFriends(): Flow<List<Friend>>
    suspend fun addFriend(name: String): Long
    suspend fun deleteFriend(friendId: Long): DeleteFriendResult
}

enum class DeleteFriendResult { Deleted, InUse }

interface ExpenseRepository {
    fun observeExpenses(): Flow<List<Expense>>
    suspend fun getExpenseById(expenseId: Long): Expense?
    suspend fun addExpense(expense: NewExpense): Long
    suspend fun updateExpense(expenseId: Long, expense: NewExpense)
    suspend fun deleteExpense(expenseId: Long)
}

interface RatesRepository {
    val refreshState: StateFlow<RefreshState>
    fun observeRates(): Flow<RatesSnapshot>
    suspend fun refresh(): RatesError?
    suspend fun forceRefresh(): RatesError? = refresh()
    suspend fun setManualRate(currency: String, ratePerUsd: BigDecimal)
}

interface SettingsRepository {
    val settlementCurrency: StateFlow<String>
    fun setSettlementCurrency(currency: String)
    val paymentDetails: StateFlow<String>
    fun setPaymentDetails(details: String)
    val appLanguage: StateFlow<String>
    fun setAppLanguage(tag: String)
    val themeMode: StateFlow<String>
    fun setThemeMode(mode: String)
}
