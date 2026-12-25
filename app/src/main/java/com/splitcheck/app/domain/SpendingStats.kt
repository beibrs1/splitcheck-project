package com.splitcheck.app.domain

import com.splitcheck.app.domain.model.CategorySpending
import com.splitcheck.app.domain.model.Debt
import com.splitcheck.app.domain.model.Expense
import com.splitcheck.app.domain.model.NewExpense
import com.splitcheck.app.domain.model.Share
import java.math.BigDecimal
import java.math.RoundingMode

object SpendingStats {

    fun totalSpent(expenses: List<Expense>, converter: CurrencyConverter, currency: String): BigDecimal =
        expenses.asSequence()
            .filterNot { it.isSettlement }
            .mapNotNull { converter.convert(it.amount, it.currency, currency) }
            .fold(BigDecimal.ZERO, BigDecimal::add)
            .setScale(SplitCalculator.SCALE, RoundingMode.HALF_UP)

    fun byCategory(expenses: List<Expense>, converter: CurrencyConverter, currency: String): List<CategorySpending> {
        val totals = expenses.asSequence()
            .filterNot { it.isSettlement }
            .mapNotNull { expense ->
                converter.convert(expense.amount, expense.currency, currency)?.let { expense.category to it }
            }
            .groupBy({ it.first }, { it.second })
            .mapValues { (_, amounts) -> amounts.fold(BigDecimal.ZERO, BigDecimal::add) }

        val total = totals.values.fold(BigDecimal.ZERO, BigDecimal::add)
        if (total.signum() == 0) return emptyList()

        return totals
            .map { (category, amount) ->
                CategorySpending(
                    category = category,
                    amount = amount.setScale(SplitCalculator.SCALE, RoundingMode.HALF_UP),
                    fraction = amount.divide(total, 4, RoundingMode.HALF_UP).toFloat(),
                )
            }
            .sortedByDescending { it.amount }
    }
}

object Settlements {
    fun create(debt: Debt, currency: String, title: String): NewExpense = NewExpense(
        title = title,
        amount = debt.amount,
        currency = currency,
        payerId = debt.fromId,
        shares = listOf(Share(debt.toId, debt.amount)),
        isSettlement = true,
    )
}
