package com.splitcheck.app.data.repository

import com.splitcheck.app.data.local.entity.ExpenseWithShares
import com.splitcheck.app.data.local.entity.FriendEntity
import com.splitcheck.app.domain.model.Category
import com.splitcheck.app.domain.model.Expense
import com.splitcheck.app.domain.model.Friend
import com.splitcheck.app.domain.model.Share

fun FriendEntity.toDomain() = Friend(id = id, name = name, isMe = isMe)

fun ExpenseWithShares.toDomain() = Expense(
    id = expense.id,
    title = expense.title,
    amount = expense.amount,
    currency = expense.currency,
    payerId = expense.payerId,
    createdAt = expense.createdAt,
    shares = shares.map { Share(friendId = it.friendId, amount = it.amount) },
    category = Category.entries.firstOrNull { it.name == expense.category } ?: Category.OTHER,
    isSettlement = expense.isSettlement,
)
