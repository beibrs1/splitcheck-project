package com.splitcheck.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.splitcheck.app.data.local.entity.FriendEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FriendDao {
    @Query("SELECT * FROM friends ORDER BY is_me DESC, name COLLATE NOCASE")
    fun observeAll(): Flow<List<FriendEntity>>

    @Query("SELECT * FROM friends WHERE is_me = 1 LIMIT 1")
    suspend fun getMe(): FriendEntity?

    @Insert
    suspend fun insert(friend: FriendEntity): Long

    @Query("DELETE FROM friends WHERE id = :friendId AND is_me = 0")
    suspend fun delete(friendId: Long): Int

    @Query(
        """
        SELECT
            (SELECT COUNT(*) FROM expenses WHERE payer_id = :friendId) +
            (SELECT COUNT(*) FROM expense_shares WHERE friend_id = :friendId)
        """,
    )
    suspend fun countUsages(friendId: Long): Int
}
