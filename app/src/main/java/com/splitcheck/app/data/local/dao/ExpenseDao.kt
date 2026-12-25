package com.splitcheck.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.splitcheck.app.data.local.entity.ExpenseEntity
import com.splitcheck.app.data.local.entity.ExpenseShareEntity
import com.splitcheck.app.data.local.entity.ExpenseWithShares
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseDao {
    @Transaction
    @Query("SELECT * FROM expenses ORDER BY created_at DESC, id DESC")
    fun observeAllWithShares(): Flow<List<ExpenseWithShares>>

    @Transaction
    @Query("SELECT * FROM expenses WHERE id = :expenseId LIMIT 1")
    suspend fun getExpenseById(expenseId: Long): ExpenseWithShares?

    @Insert
    suspend fun insertExpense(expense: ExpenseEntity): Long

    @Update
    suspend fun updateExpense(expense: ExpenseEntity)

    @Insert
    suspend fun insertShares(shares: List<ExpenseShareEntity>)

    @Query("DELETE FROM expense_shares WHERE expense_id = :expenseId")
    suspend fun deleteSharesForExpense(expenseId: Long)

    @Transaction
    suspend fun insertWithShares(expense: ExpenseEntity, shares: List<ExpenseShareEntity>): Long {
        val expenseId = insertExpense(expense)
        insertShares(shares.map { it.copy(expenseId = expenseId) })
        return expenseId
    }

    @Transaction
    suspend fun updateWithShares(expenseId: Long, expense: ExpenseEntity, shares: List<ExpenseShareEntity>) {
        updateExpense(expense.copy(id = expenseId))
        deleteSharesForExpense(expenseId)
        insertShares(shares.map { it.copy(expenseId = expenseId) })
    }

    @Query("DELETE FROM expenses WHERE id = :expenseId")
    suspend fun delete(expenseId: Long)
}
