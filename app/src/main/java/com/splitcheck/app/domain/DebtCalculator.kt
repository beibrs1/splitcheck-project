package com.splitcheck.app.domain

import com.splitcheck.app.domain.model.Debt
import com.splitcheck.app.domain.model.DebtSummary
import com.splitcheck.app.domain.model.Expense
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Кім кімге қанша қарыз екенін есептейді.
 *
 * Әр адамның балансы = ол төлеген сома минус оның үлесі.
 * Оң баланс — оған ақша қайтарылуы керек, теріс баланс — ол қарыз.
 */
object DebtCalculator {

    /**
     * Барлық шығынды бір валютаға (targetCurrency) айналдырып, баланстар мен аударымдарды қайтарады.
     * Бағамы жоқ валютадағы шығын есептен шығарылады және missingCurrencies тізіміне жазылады.
     * Есеп айырысу (isSettlement) балансты өзгертеді, бірақ жаңа қарыз ретінде саналмайды.
     */
    fun calculate(
        expenses: List<Expense>,
        converter: CurrencyConverter,
        targetCurrency: String,
    ): DebtSummary {
        val exactBalances = mutableMapOf<Long, BigDecimal>()
        val rawDebts = mutableListOf<Debt>()
        val missingCurrencies = mutableSetOf<String>()

        for (expense in expenses) {
            if (!converter.canConvert(expense.currency, targetCurrency)) {
                missingCurrencies += expense.currency
                continue
            }
            val paid = converter.convert(expense.amount, expense.currency, targetCurrency)!!
            exactBalances.merge(expense.payerId, paid, BigDecimal::add)
            for (share in expense.shares) {
                val owed = converter.convert(share.amount, expense.currency, targetCurrency)!!
                exactBalances.merge(share.friendId, owed.negate(), BigDecimal::add)
                if (!expense.isSettlement && share.friendId != expense.payerId && owed.signum() > 0) {
                    rawDebts += Debt(share.friendId, expense.payerId, owed.setScale(SplitCalculator.SCALE, RoundingMode.HALF_UP))
                }
            }
        }

        val balances = roundKeepingZeroSum(exactBalances)
        val settledDebts = settle(balances)
        val rawTotal = rawDebts.fold(BigDecimal.ZERO) { s, d -> s + d.amount }

        return DebtSummary(
            balances = balances,
            debts = settledDebts,
            rawDebtsCount = rawDebts.size,
            rawDebtsTotal = rawTotal,
            missingCurrencies = missingCurrencies,
        )
    }

    /** Баланстарды тиынға дейін дөңгелектейді. Қосындысы нөлден ауытқыса, айырмашылық ең үлкен балансқа қосылады. */
    fun roundKeepingZeroSum(exact: Map<Long, BigDecimal>): Map<Long, BigDecimal> {
        val rounded = exact.mapValues { it.value.setScale(SplitCalculator.SCALE, RoundingMode.HALF_UP) }
            .toMutableMap()
        val residual = rounded.values.fold(BigDecimal.ZERO, BigDecimal::add)
        if (residual.signum() != 0) {
            val largest = rounded.maxBy { it.value.abs() }.key
            rounded[largest] = rounded.getValue(largest) - residual
        }
        return rounded
    }

    /**
     * Аударым санын азайту (ашкөз әдіс): ең көп қарыз адам ең көп алуы керек адамға төлейді.
     * Біреудің балансы нөлге жеткенде келесі адамға көшеміз. N адамға ең көбі N-1 аударым шығады.
     */
    fun settle(balances: Map<Long, BigDecimal>): List<Debt> {
        val debtors = balances.filter { it.value.signum() < 0 }
            .map { Account(it.key, it.value.negate()) }
            .sortedWith(compareByDescending<Account> { it.amount }.thenBy { it.friendId })
        val creditors = balances.filter { it.value.signum() > 0 }
            .map { Account(it.key, it.value) }
            .sortedWith(compareByDescending<Account> { it.amount }.thenBy { it.friendId })

        val debts = mutableListOf<Debt>()
        var d = 0
        var c = 0
        while (d < debtors.size && c < creditors.size) {
            val debtor = debtors[d]
            val creditor = creditors[c]
            val payment = debtor.amount.min(creditor.amount)
            debts += Debt(debtor.friendId, creditor.friendId, payment)
            debtor.amount -= payment
            creditor.amount -= payment
            if (debtor.amount.signum() == 0) d++
            if (creditor.amount.signum() == 0) c++
        }
        return debts
    }

    private class Account(val friendId: Long, var amount: BigDecimal)
}
