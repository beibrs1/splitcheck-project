package com.splitcheck.app.data.local

import android.content.Context
import androidx.core.content.edit
import com.splitcheck.app.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import com.splitcheck.app.domain.Currencies
import kotlinx.coroutines.flow.asStateFlow

class SettingsStore(context: Context) : SettingsRepository {
    private val prefs = context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val _settlementCurrency = MutableStateFlow(
        prefs.getString(KEY_CURRENCY, null) ?: Currencies.MAIN,
    )
    override val settlementCurrency: StateFlow<String> = _settlementCurrency.asStateFlow()

    private val _paymentDetails = MutableStateFlow(
        prefs.getString(KEY_PAYMENT_DETAILS, "") ?: "",
    )
    override val paymentDetails: StateFlow<String> = _paymentDetails.asStateFlow()

    private val _appLanguage = MutableStateFlow(
        prefs.getString(KEY_LANGUAGE, "") ?: "",
    )
    override val appLanguage: StateFlow<String> = _appLanguage.asStateFlow()

    private val _themeMode = MutableStateFlow(
        prefs.getString(KEY_THEME_MODE, "light") ?: "light",
    )
    override val themeMode: StateFlow<String> = _themeMode.asStateFlow()

    override fun setSettlementCurrency(currency: String) {
        prefs.edit { putString(KEY_CURRENCY, currency) }
        _settlementCurrency.value = currency
    }

    override fun setPaymentDetails(details: String) {
        val trimmed = details.trim()
        prefs.edit { putString(KEY_PAYMENT_DETAILS, trimmed) }
        _paymentDetails.value = trimmed
    }

    override fun setAppLanguage(tag: String) {
        val normalized = tag.trim()
        prefs.edit { putString(KEY_LANGUAGE, normalized) }
        _appLanguage.value = normalized
    }

    override fun setThemeMode(mode: String) {
        val normalized = mode.trim().lowercase()
        prefs.edit { putString(KEY_THEME_MODE, normalized) }
        _themeMode.value = normalized
    }

    private companion object {
        const val KEY_CURRENCY = "settlement_currency"
        const val KEY_PAYMENT_DETAILS = "payment_details"
        const val KEY_LANGUAGE = "app_language"
        const val KEY_THEME_MODE = "theme_mode"
    }
}
