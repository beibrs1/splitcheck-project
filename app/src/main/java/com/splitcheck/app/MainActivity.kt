package com.splitcheck.app

import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.Color
import android.os.Bundle
import android.view.ContextThemeWrapper
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.splitcheck.app.ui.navigation.AppNavHost
import com.splitcheck.app.ui.theme.SplitCheckTheme
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        val settingsRepository = (application as SplitCheckApp).container.settingsRepository
        setContent {
            val appLanguage by settingsRepository.appLanguage.collectAsStateWithLifecycle()
            val themeMode by settingsRepository.themeMode.collectAsStateWithLifecycle(initialValue = "light")
            val darkTheme = when (themeMode) {
                "dark" -> true
                "system" -> isSystemInDarkTheme()
                else -> false
            }
            val locale = remember(appLanguage) {
                val systemLocale = Resources.getSystem().configuration.locales[0]
                (if (appLanguage.isBlank()) systemLocale else Locale.forLanguageTag(appLanguage))
                    .also(Locale::setDefault)
            }
            val localizedContext = remember(locale) {
                val config = Configuration(resources.configuration).apply {
                    setLocale(locale)
                    setLayoutDirection(locale)
                }
                ContextThemeWrapper(this@MainActivity, theme).apply { applyOverrideConfiguration(config) }
            }
            val localizedConfig = remember(locale) {
                Configuration(resources.configuration).apply { setLocale(locale) }
            }
            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalConfiguration provides localizedConfig,
            ) {
                SplitCheckTheme(darkTheme = darkTheme) {
                    AppNavHost()
                }
            }
        }
    }
}
