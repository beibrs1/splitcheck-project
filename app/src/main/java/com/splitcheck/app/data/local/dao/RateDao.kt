package com.splitcheck.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.splitcheck.app.data.local.entity.RateEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RateDao {
    @Query("SELECT * FROM rates ORDER BY currency")
    fun observeAll(): Flow<List<RateEntity>>

    @Query("SELECT COUNT(*) FROM rates")
    suspend fun count(): Int

    @Upsert
    suspend fun upsertAll(rates: List<RateEntity>)

    @Query("DELETE FROM rates")
    suspend fun clear()

    @Transaction
    suspend fun replaceAll(rates: List<RateEntity>) {
        clear()
        upsertAll(rates)
    }
}
