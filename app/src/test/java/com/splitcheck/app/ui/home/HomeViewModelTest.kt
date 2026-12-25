package com.splitcheck.app.ui.home

import com.splitcheck.app.domain.model.Category
import com.splitcheck.app.domain.model.Expense
import com.splitcheck.app.domain.model.Share
import com.splitcheck.app.ui.ANNA
import com.splitcheck.app.ui.FakeExpenseRepository
import com.splitcheck.app.ui.FakeFriendRepository
import com.splitcheck.app.ui.FakeRatesRepository
import com.splitcheck.app.ui.FakeSettingsRepository
import com.splitcheck.app.ui.MainDispatcherRule
import com.splitcheck.app.ui.ME
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal

class HomeViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val lunch = Expense(1, "Обед", BigDecimal("1000"), "KZT", ME.id, 42L,
        listOf(Share(ME.id, BigDecimal("500")), Share(ANNA.id, BigDecimal("500"))), Category.FOOD)
    private val taxi = Expense(2, "Такси", BigDecimal("10"), "USD", ANNA.id, 43L,
        listOf(Share(ME.id, BigDecimal("5")), Share(ANNA.id, BigDecimal("5"))), Category.TRANSPORT)

    private val expenses = FakeExpenseRepository(lunch)
    private val rates = FakeRatesRepository()
    private val settings = FakeSettingsRepository("KZT")

    private fun TestScope.startViewModel(): HomeViewModel {
        val vm = HomeViewModel(FakeFriendRepository(ME, ANNA), expenses, rates, settings)
        backgroundScope.launch { vm.uiState.collect {} }
        testScheduler.advanceUntilIdle()
        return vm
    }

    @Test
    fun homeViewModelLoadsStateSuccessfully() = runTest {
        val state = startViewModel().uiState.value

        assertEquals(BigDecimal("500.00"), state.myBalance)
        assertEquals(BigDecimal("1000.00"), state.totalSpent)
        assertEquals(1, state.friendsCount)
        assertEquals(1, rates.refreshCalls)
    }

    @Test
    fun deleteThenUndoRestoresWholeExpense() = runTest {
        val vm = startViewModel()

        vm.deleteExpense(lunch.id)
        testScheduler.advanceUntilIdle()
        assertTrue(expenses.expenses.value.isEmpty())
        assertEquals("Обед", vm.deletedTitle.value)

        vm.deletedMessageShown()
        vm.undoDelete()
        vm.undoDelete()
        testScheduler.advanceUntilIdle()

        val restored = expenses.added.single()
        assertEquals(lunch.shares, restored.shares)
        assertEquals(Category.FOOD, restored.category)
        assertEquals(42L, restored.createdAt)
        assertNull(vm.deletedTitle.value)
    }

    @Test
    fun failedDeleteDoesNotOfferUndo() = runTest {
        val vm = startViewModel()
        expenses.failDelete = true

        vm.deleteExpense(lunch.id)
        testScheduler.advanceUntilIdle()

        assertNull(vm.deletedTitle.value)
        assertEquals(1, expenses.expenses.value.size)
    }

    @Test
    fun searchAndCategoryFilterExpenses() = runTest {
        expenses.expenses.value = listOf(lunch, taxi)
        val vm = startViewModel()

        vm.onSearchQueryChange("такс")
        testScheduler.advanceUntilIdle()
        assertEquals(listOf("Такси"), vm.uiState.value.days.flatMap { it.items }.map { it.title })

        vm.onSearchQueryChange("")
        vm.onCategorySelect(Category.FOOD)
        testScheduler.advanceUntilIdle()
        assertEquals(listOf("Обед"), vm.uiState.value.days.flatMap { it.items }.map { it.title })
    }

    @Test
    fun changingCurrencyRecalculatesBalance() = runTest {
        val vm = startViewModel()

        settings.setSettlementCurrency("USD")
        testScheduler.advanceUntilIdle()

        assertEquals("USD", vm.uiState.value.currency)
        assertEquals(BigDecimal("1.00"), vm.uiState.value.myBalance)
    }

    @Test
    fun retryButtonForcesRatesRefresh() = runTest {
        val vm = startViewModel()

        vm.refreshRates()
        testScheduler.advanceUntilIdle()

        assertEquals(1, rates.forceRefreshCalls)
    }
}
