package com.splitcheck.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.math.BigDecimal

@Entity(tableName = "rates")
data class RateEntity(
    @PrimaryKey val currency: String,
    @ColumnInfo(name = "per_usd") val perUsd: BigDecimal,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)
