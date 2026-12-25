package com.splitcheck.app.data.repository

import com.splitcheck.app.data.local.dao.ExpenseDao
import com.splitcheck.app.data.local.entity.ExpenseEntity
import com.splitcheck.app.data.local.entity.ExpenseShareEntity
import com.splitcheck.app.domain.model.Expense
import com.splitcheck.app.domain.model.NewExpense
import com.splitcheck.app.domain.model.SplitError
import com.splitcheck.app.domain.model.SplitException
import com.splitcheck.app.domain.repository.ExpenseRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.math.BigDecimal

class ExpenseRepositoryImpl(
    private val expenseDao: ExpenseDao,
    private val clock: () -> Long = System::currentTimeMillis,
) : ExpenseRepository {

    override fun observeExpenses(): Flow<List<Expense>> =
        expenseDao.observeAllWithShares().map { expenses -> expenses.map { it.toDomain() } }

    override suspend fun getExpenseById(expenseId: Long): Expense? =
        expenseDao.getExpenseById(expenseId)?.toDomain()

    override suspend fun addExpense(expense: NewExpense): Long {
        requireSharesMatch(expense)

        return expenseDao.insertWithShares(
            ExpenseEntity(
                title = expense.title.trim(),
                amount = expense.amount,
                currency = expense.currency,
                payerId = expense.payerId,
                createdAt = expense.createdAt ?: clock(),
                category = expense.category.name,
                isSettlement = expense.isSettlement,
            ),
            expense.shares.map { ExpenseShareEntity(expenseId = 0, friendId = it.friendId, amount = it.amount) },
        )
    }

    override suspend fun updateExpense(expenseId: Long, expense: NewExpense) {
        requireSharesMatch(expense)

        val existing = expenseDao.getExpenseById(expenseId) ?: return
        expenseDao.updateWithShares(
            expenseId = expenseId,
            expense = ExpenseEntity(
                id = expenseId,
                title = expense.title.trim(),
                amount = expense.amount,
                currency = expense.currency,
                payerId = expense.payerId,
                createdAt = expense.createdAt ?: existing.expense.createdAt,
                category = expense.category.name,
                isSettlement = expense.isSettlement,
            ),
            shares = expense.shares.map { ExpenseShareEntity(expenseId = expenseId, friendId = it.friendId, amount = it.amount) },
        )
    }

    override suspend fun deleteExpense(expenseId: Long) = expenseDao.delete(expenseId)

    private fun requireSharesMatch(expense: NewExpense) {
        if (expense.shares.isEmpty()) throw SplitException(SplitError.NoParticipants)
        if (expense.amount.signum() <= 0) throw SplitException(SplitError.NonPositiveTotal)
        val sharesTotal = expense.shares.fold(BigDecimal.ZERO) { sum, share -> sum + share.amount }
        if (sharesTotal.compareTo(expense.amount) != 0) throw SplitException(SplitError.SharesNotEqualTotal)
    }
}
