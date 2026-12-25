package com.splitcheck.app.data.repository

import com.splitcheck.app.data.local.dao.FriendDao
import com.splitcheck.app.data.local.entity.FriendEntity
import com.splitcheck.app.domain.model.Friend
import com.splitcheck.app.domain.repository.DeleteFriendResult
import com.splitcheck.app.domain.repository.FriendRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class FriendRepositoryImpl(private val friendDao: FriendDao) : FriendRepository {

    override fun observeFriends(): Flow<List<Friend>> =
        friendDao.observeAll().map { friends -> friends.map { it.toDomain() } }

    override suspend fun addFriend(name: String): Long =
        friendDao.insert(FriendEntity(name = name.trim()))

    override suspend fun deleteFriend(friendId: Long): DeleteFriendResult {
        if (friendDao.countUsages(friendId) > 0) return DeleteFriendResult.InUse
        friendDao.delete(friendId)
        return DeleteFriendResult.Deleted
    }
}
