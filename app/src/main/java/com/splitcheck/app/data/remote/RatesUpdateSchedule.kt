package com.splitcheck.app.data.remote

import android.content.Context

interface RatesUpdateSchedule {
    var nextUpdateAt: Long?
}

class InMemoryRatesUpdateSchedule(override var nextUpdateAt: Long? = null) : RatesUpdateSchedule

class PrefsRatesUpdateSchedule(context: Context) : RatesUpdateSchedule {
    private val prefs = context.getSharedPreferences("rates_schedule", Context.MODE_PRIVATE)

    override var nextUpdateAt: Long?
        get() = prefs.getLong(KEY_NEXT_UPDATE, 0L).takeIf { it > 0L }
        set(value) {
            prefs.edit().apply {
                if (value == null) remove(KEY_NEXT_UPDATE) else putLong(KEY_NEXT_UPDATE, value)
            }.apply()
        }

    private companion object {
        const val KEY_NEXT_UPDATE = "next_update_at"
    }
}
