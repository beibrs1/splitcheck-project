package com.splitcheck.app

import android.app.Application
import com.splitcheck.app.data.worker.RatesRefreshWorker
import com.splitcheck.app.di.AppContainer

class SplitCheckApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        RatesRefreshWorker.schedule(this)
    }
}
