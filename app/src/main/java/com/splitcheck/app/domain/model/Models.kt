package com.splitcheck.app.domain.model

import java.math.BigDecimal

data class Friend(
    val id: Long,
    val name: String,
    val isMe: Boolean,
)

data class Share(
    val friendId: Long,
    val amount: BigDecimal,
)

enum class Category { FOOD, CAFE, TRANSPORT, HOME, SHOPPING, FUN, TRAVEL, OTHER }

data class Expense(
    val id: Long,
    val title: String,
    val amount: BigDecimal,
    val currency: String,
    val payerId: Long,
    val createdAt: Long,
    val shares: List<Share>,
    val category: Category = Category.OTHER,
    val isSettlement: Boolean = false,
)

data class NewExpense(
    val title: String,
    val amount: BigDecimal,
    val currency: String,
    val payerId: Long,
    val shares: List<Share>,
    val category: Category = Category.OTHER,
    val isSettlement: Boolean = false,
    val createdAt: Long? = null,
)

fun Expense.toNewExpense() = NewExpense(
    title = title,
    amount = amount,
    currency = currency,
    payerId = payerId,
    shares = shares,
    category = category,
    isSettlement = isSettlement,
    createdAt = createdAt,
)

data class RatesSnapshot(
    val perUsd: Map<String, BigDecimal>,
    val updatedAt: Long?,
) {
    val isEmpty: Boolean get() = perUsd.isEmpty()

    companion object {
        val EMPTY = RatesSnapshot(emptyMap(), null)
    }
}

data class Debt(
    val fromId: Long,
    val toId: Long,
    val amount: BigDecimal,
)

data class DebtSummary(
    val balances: Map<Long, BigDecimal>,
    val debts: List<Debt>,
    val rawDebtsCount: Int = debts.size,
    val rawDebtsTotal: BigDecimal = debts.fold(BigDecimal.ZERO) { s, d -> s + d.amount },
    val missingCurrencies: Set<String> = emptySet(),
)

data class CategorySpending(
    val category: Category,
    val amount: BigDecimal,
    val fraction: Float,
)
