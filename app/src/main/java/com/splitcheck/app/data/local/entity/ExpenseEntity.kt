package com.splitcheck.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.math.BigDecimal

@Entity(
    tableName = "expenses",
    foreignKeys = [
        ForeignKey(
            entity = FriendEntity::class,
            parentColumns = ["id"],
            childColumns = ["payer_id"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index("payer_id")],
)
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val amount: BigDecimal,
    val currency: String,
    @ColumnInfo(name = "payer_id") val payerId: Long,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(defaultValue = "OTHER") val category: String = "OTHER",
    @ColumnInfo(name = "is_settlement", defaultValue = "0") val isSettlement: Boolean = false,
)
