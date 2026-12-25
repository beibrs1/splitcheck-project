package com.splitcheck.app.di

import android.content.Context
import com.splitcheck.app.data.local.AppDatabase
import com.splitcheck.app.data.local.SettingsStore
import com.splitcheck.app.data.remote.RatesApi
import com.splitcheck.app.data.repository.ExpenseRepositoryImpl
import com.splitcheck.app.data.repository.FriendRepositoryImpl
import com.splitcheck.app.data.repository.RatesRepositoryImpl
import com.splitcheck.app.domain.repository.ExpenseRepository
import com.splitcheck.app.domain.repository.FriendRepository
import com.splitcheck.app.domain.repository.RatesRepository
import com.splitcheck.app.domain.repository.SettingsRepository

class AppContainer(context: Context) {
    private val database = AppDatabase.build(context)

    val friendRepository: FriendRepository = FriendRepositoryImpl(database.friendDao())
    val expenseRepository: ExpenseRepository = ExpenseRepositoryImpl(database.expenseDao())
    val ratesRepository: RatesRepository = RatesRepositoryImpl(RatesApi.create(), database.rateDao())
    val settingsRepository: SettingsRepository = SettingsStore(context)
}
