package com.splitcheck.app.domain

import kotlin.random.Random
import com.splitcheck.app.domain.model.Share
import com.splitcheck.app.domain.model.Debt
import com.splitcheck.app.domain.model.Expense
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class DebtCalculatorTest {

    private val me = 1L
    private val anna = 2L
    private val boris = 3L
    private val rates = CurrencyConverter(
        mapOf("USD" to BigDecimal.ONE, "EUR" to BigDecimal("0.5"), "RUB" to BigDecimal("100")),
    )

    @Test
    fun noExpensesNoDebts() {
        val summary = DebtCalculator.calculate(emptyList(), rates, "RUB")

        assertTrue(summary.debts.isEmpty())
        assertTrue(summary.balances.isEmpty())
    }

    @Test
    fun payerIsOwedByOthers() {
        val pizza = expense(payer = me, amount = "300", currency = "RUB", participants = listOf(me, anna, boris))

        val summary = DebtCalculator.calculate(listOf(pizza), rates, "RUB")

        assertEquals(BigDecimal("200.00"), summary.balances[me])
        assertEquals(
            listOf(Debt(anna, me, BigDecimal("100.00")), Debt(boris, me, BigDecimal("100.00"))),
            summary.debts,
        )
    }

    @Test
    fun mutualDebtsAreNetted() {
        val taxi = expense(payer = me, amount = "100", currency = "RUB", participants = listOf(me, anna))
        val coffee = expense(payer = anna, amount = "60", currency = "RUB", participants = listOf(me, anna))

        val summary = DebtCalculator.calculate(listOf(taxi, coffee), rates, "RUB")

        assertEquals(listOf(Debt(anna, me, BigDecimal("20.00"))), summary.debts)
    }

    @Test
    fun rawDebtsCountIsTracked() {
        val taxi = expense(payer = me, amount = "100", currency = "RUB", participants = listOf(me, anna))
        val coffee = expense(payer = anna, amount = "60", currency = "RUB", participants = listOf(me, anna))
        val summary = DebtCalculator.calculate(listOf(taxi, coffee), rates, "RUB")
        assertTrue(summary.rawDebtsCount >= summary.debts.size)
    }

    @Test
    fun expensesInDifferentCurrenciesAreConverted() {
        val hotel = expense(payer = anna, amount = "10", currency = "EUR", participants = listOf(me, anna))

        val summary = DebtCalculator.calculate(listOf(hotel), rates, "RUB")

        assertEquals(listOf(Debt(me, anna, BigDecimal("1000.00"))), summary.debts)
    }

    @Test
    fun changingTargetCurrencyRecalculatesDebts() {
        val hotel = expense(payer = anna, amount = "10", currency = "EUR", participants = listOf(me, anna))

        val inUsd = DebtCalculator.calculate(listOf(hotel), rates, "USD")

        assertEquals(listOf(Debt(me, anna, BigDecimal("10.00"))), inUsd.debts)
    }

    @Test
    fun newRatesChangeDebts() {
        val hotel = expense(payer = anna, amount = "10", currency = "EUR", participants = listOf(me, anna))
        val newRates = CurrencyConverter(mapOf("USD" to BigDecimal.ONE, "EUR" to BigDecimal("0.5"), "RUB" to BigDecimal("90")))

        val summary = DebtCalculator.calculate(listOf(hotel), newRates, "RUB")

        assertEquals(listOf(Debt(me, anna, BigDecimal("900.00"))), summary.debts)
    }

    @Test
    fun expenseWithUnknownCurrencyIsSkippedAndReported() {
        val known = expense(payer = me, amount = "100", currency = "RUB", participants = listOf(me, anna))
        val unknown = expense(payer = anna, amount = "50", currency = "GBP", participants = listOf(me, anna))

        val summary = DebtCalculator.calculate(listOf(known, unknown), rates, "RUB")

        assertEquals(setOf("GBP"), summary.missingCurrencies)
        assertEquals(listOf(Debt(anna, me, BigDecimal("50.00"))), summary.debts)
    }

    @Test
    fun roundedBalancesAlwaysSumToZero() {
        val odd = CurrencyConverter(mapOf("USD" to BigDecimal.ONE, "AAA" to BigDecimal("3")))
        val expenses = listOf(
            expense(payer = me, amount = "1.00", currency = "USD", participants = listOf(me, anna, boris)),
            expense(payer = anna, amount = "0.10", currency = "USD", participants = listOf(me, anna, boris)),
            expense(payer = boris, amount = "1.00", currency = "AAA", participants = listOf(me, anna, boris)),
        )

        val summary = DebtCalculator.calculate(expenses, odd, "AAA")
        val sum = summary.balances.values.fold(BigDecimal.ZERO, BigDecimal::add)

        assertEquals(0, sum.signum())
        val paid = summary.debts.fold(BigDecimal.ZERO) { acc, debt -> acc + debt.amount }
        val owed = summary.balances.values.filter { it.signum() > 0 }.fold(BigDecimal.ZERO, BigDecimal::add)
        assertEquals(owed, paid)
    }

    @Test
    fun settleUsesAtMostNMinusOnePayments() {
        val balances = mapOf(1L to BigDecimal("30.00"), 2L to BigDecimal("-10.00"), 3L to BigDecimal("-20.00"), 4L to BigDecimal("0.00"))

        val debts = DebtCalculator.settle(balances)

        assertEquals(listOf(Debt(3, 1, BigDecimal("20.00")), Debt(2, 1, BigDecimal("10.00"))), debts)
    }

    private fun expense(payer: Long, amount: String, currency: String, participants: List<Long>): Expense {
        val total = BigDecimal(amount)
        return Expense(
            id = 0,
            title = "test",
            amount = total,
            currency = currency,
            payerId = payer,
            createdAt = 0,
            shares = SplitCalculator.split(total, participants),
        )
    }

    @Test
    fun settlementClearsBalanceAndIsNotCountedAsDebt() {
        val dinner = expense(payer = me, amount = "100.00", currency = "USD", participants = listOf(me, anna))
        val payback = Expense(
            id = 0, title = "payback", amount = BigDecimal("50.00"), currency = "USD", payerId = anna, createdAt = 0,
            shares = listOf(Share(me, BigDecimal("50.00"))), isSettlement = true,
        )

        val summary = DebtCalculator.calculate(listOf(dinner, payback), rates, "USD")

        assertTrue(summary.debts.isEmpty())
        assertEquals(0, summary.balances.getValue(me).signum())
        assertEquals(1, summary.rawDebtsCount)
    }

    @Test
    fun randomGroupsSettleCorrectly() {
        val random = Random(7)
        repeat(300) {
            val people = (1L..random.nextLong(2, 8)).toList()
            val expenses = List(random.nextInt(1, 10)) {
                val participants = people.shuffled(random).take(random.nextInt(1, people.size + 1))
                expense(
                    payer = people.random(random),
                    amount = BigDecimal(random.nextLong(1, 1_000_000)).movePointLeft(2).toPlainString(),
                    currency = listOf("USD", "EUR", "RUB").random(random),
                    participants = participants,
                )
            }

            val summary = DebtCalculator.calculate(expenses, rates, "EUR")

            assertEquals(0, summary.balances.values.fold(BigDecimal.ZERO, BigDecimal::add).signum())
            assertTrue(summary.debts.size <= people.size - 1)
            assertTrue(summary.debts.all { it.fromId != it.toId && it.amount.signum() > 0 })
            assertEquals(summary, DebtCalculator.calculate(expenses, rates, "EUR"))
            val credit = summary.balances.values.filter { it.signum() > 0 }.fold(BigDecimal.ZERO, BigDecimal::add)
            assertEquals(0, credit.compareTo(summary.debts.fold(BigDecimal.ZERO) { acc, d -> acc + d.amount }))
        }
    }

    @Test
    fun unknownCurrencyDoesNotBreakOtherDebts() {
        val known = expense(payer = me, amount = "10.00", currency = "USD", participants = listOf(me, anna))
        val unknown = expense(payer = anna, amount = "99.00", currency = "XYZ", participants = listOf(me, anna))

        val summary = DebtCalculator.calculate(listOf(known, unknown), rates, "USD")

        assertEquals(listOf(Debt(anna, me, BigDecimal("5.00"))), summary.debts)
        assertEquals(setOf("XYZ"), summary.missingCurrencies)
    }

    @Test
    fun settleWithBalancedGroupGivesNoTransfers() {
        val debts = DebtCalculator.settle(mapOf(me to BigDecimal("0.00"), anna to BigDecimal("0.00")))

        assertTrue(debts.isEmpty())
    }

    @Test
    fun expenseOnlyForPayerCreatesNoDebt() {
        val summary = DebtCalculator.calculate(listOf(expense(me, "500", "RUB", listOf(me))), rates, "RUB")

        assertTrue(summary.debts.isEmpty())
        assertEquals(0, summary.rawDebtsCount)
    }
}
