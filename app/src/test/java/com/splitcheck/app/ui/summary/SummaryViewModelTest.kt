package com.splitcheck.app.ui.summary

import com.splitcheck.app.domain.ShareLabels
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
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal

class SummaryViewModelTest {

    @get:Rule
    val mainRule = MainDispatcherRule()

    private val expenses = FakeExpenseRepository(
        Expense(1, "Ужин", BigDecimal("1000"), "KZT", ME.id, 0,
            listOf(Share(ME.id, BigDecimal("500")), Share(ANNA.id, BigDecimal("500")))),
    )
    private val rates = FakeRatesRepository()
    private val settings = FakeSettingsRepository("KZT").apply { setPaymentDetails("Kaspi 1234") }

    private fun TestScope.startViewModel(): SummaryViewModel {
        val vm = SummaryViewModel(FakeFriendRepository(ME, ANNA), expenses, rates, settings)
        backgroundScope.launch { vm.uiState.collect {} }
        testScheduler.advanceUntilIdle()
        return vm
    }

    @Test
    fun summaryShowsWhoOwesWhom() = runTest {
        val state = startViewModel().uiState.value

        val debt = state.debts.single()
        assertEquals("Анна", debt.fromName)
        assertEquals(BigDecimal("500.00"), debt.amount)
        assertTrue(debt.involvesMe)
        assertEquals(BigDecimal("500.00"), state.myBalance)
        assertEquals("Kaspi 1234", state.paymentDetails)
    }

    @Test
    fun settleUpClearsTheDebt() = runTest {
        val vm = startViewModel()

        vm.settle(vm.uiState.value.debts.single(), "Возврат")
        testScheduler.advanceUntilIdle()

        assertTrue(expenses.added.single().isSettlement)
        assertTrue(vm.uiState.value.debts.isEmpty())
        assertEquals(0, vm.uiState.value.myBalance.signum())
    }

    @Test
    fun switchingCurrencyConvertsDebts() = runTest {
        val vm = startViewModel()

        vm.selectCurrency("USD")
        testScheduler.advanceUntilIdle()

        assertEquals("USD", vm.uiState.value.currency)
        assertEquals(BigDecimal("1.00"), vm.uiState.value.debts.single().amount)
    }

    @Test
    fun manualRateAcceptsCommaAndIgnoresGarbage() = runTest {
        val vm = startViewModel()

        vm.setManualRate("abc")
        vm.setManualRate("480,5")
        testScheduler.advanceUntilIdle()

        assertEquals(mapOf("KZT" to BigDecimal("480.5")), rates.manualRates)
    }

    @Test
    fun missingRateIsReportedAndShareTextUsesLocalizedMe() = runTest {
        expenses.expenses.value = expenses.expenses.value + Expense(2, "Сувенир", BigDecimal("5"), "GBP", ANNA.id, 0,
            listOf(Share(ME.id, BigDecimal("5"))))
        val vm = startViewModel()

        assertEquals(setOf("GBP"), vm.uiState.value.missingCurrencies)
        val text = vm.shareText(ShareLabels(header = "Who → whom"), meName = "Me")
        assertTrue(text, text.contains("Анна → Me"))
        assertTrue(text, text.contains("Who → whom"))
    }

    @Test
    fun manualRateIsOfferedForMissingCurrency() = runTest {
        expenses.expenses.value = expenses.expenses.value + Expense(3, "Чай", BigDecimal("4"), "GBP", ANNA.id, 0,
            listOf(Share(ME.id, BigDecimal("4"))))
        val vm = startViewModel()

        assertEquals("GBP", vm.uiState.value.manualRateCurrency)

        vm.setManualRate("GBP", " 0,8 ")
        vm.setManualRate("GBP", "-1")
        testScheduler.advanceUntilIdle()

        assertEquals(mapOf("GBP" to BigDecimal("0.8")), rates.manualRates)
    }
}
