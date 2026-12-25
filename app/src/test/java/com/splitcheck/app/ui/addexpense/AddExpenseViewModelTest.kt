package com.splitcheck.app.ui.addexpense

import com.splitcheck.app.domain.model.Category
import com.splitcheck.app.domain.model.Expense
import com.splitcheck.app.domain.model.Share
import com.splitcheck.app.domain.model.SplitError
import com.splitcheck.app.ui.ANNA
import com.splitcheck.app.ui.FakeExpenseRepository
import com.splitcheck.app.ui.FakeFriendRepository
import com.splitcheck.app.ui.FakeRatesRepository
import com.splitcheck.app.ui.FakeSettingsRepository
import com.splitcheck.app.ui.MainDispatcherRule
import com.splitcheck.app.ui.ME
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal

class AddExpenseViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val friends = FakeFriendRepository(ME, ANNA)
    private val expenses = FakeExpenseRepository()

    private fun viewModel(editingId: Long? = null) =
        AddExpenseViewModel(friends, expenses, FakeRatesRepository(), FakeSettingsRepository("KZT"), editingId)

    @Test
    fun addExpenseViewModelSavesExpense() = runTest {
        val vm = viewModel()
        testScheduler.advanceUntilIdle()

        vm.onTitleChange("Кофе")
        vm.onAmountChange("1000")
        vm.save()
        testScheduler.advanceUntilIdle()

        val saved = expenses.added.single()
        assertEquals("Кофе", saved.title)
        assertEquals(BigDecimal("1000.00"), saved.amount)
        assertEquals("KZT", saved.currency)
        assertEquals(ME.id, saved.payerId)
        assertEquals(listOf("500.00", "500.00"), saved.shares.map { it.amount.toPlainString() })
        assertTrue(vm.uiState.value.saved)
    }

    @Test
    fun emptyFormShowsErrorsAndSavesNothing() = runTest {
        val vm = viewModel()
        testScheduler.advanceUntilIdle()

        vm.save()
        testScheduler.advanceUntilIdle()

        val state = vm.uiState.value
        assertTrue(state.titleError)
        assertTrue(state.amountError)
        assertFalse(state.saved)
        assertTrue(expenses.added.isEmpty())
    }

    @Test
    fun wrongPercentagesGiveTypedError() = runTest {
        val vm = viewModel()
        testScheduler.advanceUntilIdle()

        vm.onTitleChange("Такси")
        vm.onAmountChange("1000")
        vm.onSplitModeChange(SplitMode.PERCENTAGE)
        vm.onCustomInputChange(ME.id, "50")
        vm.onCustomInputChange(ANNA.id, "40")
        vm.save()
        testScheduler.advanceUntilIdle()

        assertEquals(SplitError.PercentNot100, vm.uiState.value.splitError)
        assertTrue(vm.uiState.value.customError)
        assertTrue(expenses.added.isEmpty())

        vm.onCustomInputChange(ANNA.id, "50")
        assertNull(vm.uiState.value.splitError)
    }

    @Test
    fun tipIsAddedBeforeSplitting() = runTest {
        val vm = viewModel()
        testScheduler.advanceUntilIdle()

        vm.onAmountChange("1000")
        vm.onTipPercentChange("10")

        assertEquals(BigDecimal("1100.00"), vm.uiState.value.finalAmount)
        assertEquals(listOf("550.00", "550.00"), vm.uiState.value.preview.map { it.amount.toPlainString() })
    }

    @Test
    fun editingRestoresCustomSplit() = runTest {
        expenses.expenses.value = listOf(
            Expense(7, "Ужин", BigDecimal("1000.00"), "KZT", ANNA.id, 5L,
                listOf(Share(ME.id, BigDecimal("700.00")), Share(ANNA.id, BigDecimal("300.00"))), Category.CAFE),
        )
        val vm = viewModel(editingId = 7)
        testScheduler.advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(SplitMode.EXACT, state.splitMode)
        assertEquals("700.00", state.customInputs[ME.id])
        assertEquals(Category.CAFE, state.category)

        vm.save()
        testScheduler.advanceUntilIdle()

        val (id, updated) = expenses.updated.single()
        assertEquals(7L, id)
        assertEquals(listOf("700.00", "300.00"), updated.shares.map { it.amount.toPlainString() })
    }

    @Test
    fun editingEqualSplitStaysEqual() = runTest {
        expenses.expenses.value = listOf(
            Expense(8, "Обед", BigDecimal("100.01"), "KZT", ME.id, 5L,
                listOf(Share(ANNA.id, BigDecimal("50.01")), Share(ME.id, BigDecimal("50.00")))),
        )
        val vm = viewModel(editingId = 8)
        testScheduler.advanceUntilIdle()

        assertEquals(SplitMode.EQUAL, vm.uiState.value.splitMode)
    }
}
