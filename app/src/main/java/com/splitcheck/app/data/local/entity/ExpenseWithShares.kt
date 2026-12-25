package com.splitcheck.app.data.local.entity

import androidx.room.Embedded
import androidx.room.Relation

data class ExpenseWithShares(
    @Embedded val expense: ExpenseEntity,
    @Relation(parentColumn = "id", entityColumn = "expense_id")
    val shares: List<ExpenseShareEntity>,
)
