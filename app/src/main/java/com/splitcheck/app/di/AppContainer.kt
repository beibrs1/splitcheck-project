package com.splitcheck.app.di

import android.content.Context
import android.content.pm.ApplicationInfo
import com.splitcheck.app.data.local.AppDatabase
import com.splitcheck.app.data.local.SettingsStore
import com.splitcheck.app.data.remote.PrefsRatesUpdateSchedule
import com.splitcheck.app.data.remote.RatesApi
import com.splitcheck.app.data.repository.ExpenseRepositoryImpl
import com.splitcheck.app.data.repository.FriendRepositoryImpl
import com.splitcheck.app.data.repository.RatesRepositoryImpl
import com.splitcheck.app.data.worker.RatesRefreshWorker
import com.splitcheck.app.domain.repository.ExpenseRepository
import com.splitcheck.app.domain.repository.FriendRepository
import com.splitcheck.app.domain.repository.RatesRepository
import com.splitcheck.app.domain.repository.SettingsRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val database = AppDatabase.build(context)
    private val isDebuggable = appContext.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0

    val friendRepository: FriendRepository = FriendRepositoryImpl(database.friendDao())
    val expenseRepository: ExpenseRepository = ExpenseRepositoryImpl(database.expenseDao())
    val ratesRepository: RatesRepository = RatesRepositoryImpl(
        api = RatesApi.create(client = RatesApi.defaultClient(debugLogging = isDebuggable)),
        rateDao = database.rateDao(),
        schedule = PrefsRatesUpdateSchedule(appContext),
        onConnectionProblem = { RatesRefreshWorker.refreshWhenOnline(appContext) },
    )
    val settingsRepository: SettingsRepository = SettingsStore(context)
}
