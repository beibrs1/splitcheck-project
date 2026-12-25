package com.splitcheck.app.domain

import com.splitcheck.app.domain.model.Category
import com.splitcheck.app.domain.model.Debt
import com.splitcheck.app.domain.model.Expense
import com.splitcheck.app.domain.model.Share
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class SpendingStatsTest {

    private val converter = CurrencyConverter(mapOf("USD" to BigDecimal.ONE, "KZT" to BigDecimal("500")))

    private fun expense(
        id: Long,
        amount: String,
        currency: String,
        category: Category,
        settlement: Boolean = false,
    ) = Expense(
        id = id,
        title = "t$id",
        amount = BigDecimal(amount),
        currency = currency,
        payerId = 1,
        createdAt = 0,
        shares = listOf(Share(1, BigDecimal(amount))),
        category = category,
        isSettlement = settlement,
    )

    @Test
    fun totalConvertsAndSkipsSettlements() {
        val expenses = listOf(
            expense(1, "10000", "KZT", Category.FOOD),
            expense(2, "10", "USD", Category.TRANSPORT),
            expense(3, "999", "KZT", Category.OTHER, settlement = true),
        )

        assertEquals(BigDecimal("15000.00"), SpendingStats.totalSpent(expenses, converter, "KZT"))
    }

    @Test
    fun byCategorySortedWithFractions() {
        val expenses = listOf(
            expense(1, "5000", "KZT", Category.FOOD),
            expense(2, "10", "USD", Category.TRANSPORT),
            expense(3, "10000", "KZT", Category.FOOD),
        )

        val stats = SpendingStats.byCategory(expenses, converter, "KZT")

        assertEquals(listOf(Category.FOOD, Category.TRANSPORT), stats.map { it.category })
        assertEquals(BigDecimal("15000.00"), stats[0].amount)
        assertEquals(0.75f, stats[0].fraction, 0.001f)
        assertEquals(0.25f, stats[1].fraction, 0.001f)
    }

    @Test
    fun emptyWhenNoSpending() {
        assertTrue(SpendingStats.byCategory(emptyList(), converter, "KZT").isEmpty())
    }

    @Test
    fun skipsUnknownCurrency() {
        val stats = SpendingStats.byCategory(listOf(expense(1, "5", "EUR", Category.FUN)), converter, "KZT")

        assertTrue(stats.isEmpty())
    }

    @Test
    fun settlementClosesDebt() {
        val debt = Debt(fromId = 2, toId = 1, amount = BigDecimal("3333.33"))
        val payment = Settlements.create(debt, "KZT", "Возврат долга")

        val expenses = listOf(
            Expense(1, "Пицца", BigDecimal("10000.00"), "KZT", 1, 0,
                SplitCalculator.split(BigDecimal("10000.00"), listOf(1L, 2L, 3L))),
            Expense(2, payment.title, payment.amount, payment.currency, payment.payerId, 1, payment.shares, isSettlement = true),
        )
        val summary = DebtCalculator.calculate(expenses, converter, "KZT")

        assertTrue(payment.isSettlement)
        assertTrue(summary.debts.none { it.fromId == 2L })
        assertEquals(BigDecimal("3333.33"), summary.balances[1])
    }
}
