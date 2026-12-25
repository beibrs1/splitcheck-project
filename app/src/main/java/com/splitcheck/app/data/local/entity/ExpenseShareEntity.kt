package com.splitcheck.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import java.math.BigDecimal

@Entity(
    tableName = "expense_shares",
    primaryKeys = ["expense_id", "friend_id"],
    foreignKeys = [
        ForeignKey(
            entity = ExpenseEntity::class,
            parentColumns = ["id"],
            childColumns = ["expense_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = FriendEntity::class,
            parentColumns = ["id"],
            childColumns = ["friend_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index("friend_id")],
)
data class ExpenseShareEntity(
    @ColumnInfo(name = "expense_id") val expenseId: Long,
    @ColumnInfo(name = "friend_id") val friendId: Long,
    val amount: BigDecimal,
)
