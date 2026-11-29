package com.example.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "strangr_device_prefs")

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

data class LocalDevicePrefs(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val tourDismissed: Boolean = false
)

class DevicePreferencesRepository(context: Context) {
    private val appContext = context.applicationContext

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val TOUR_DISMISSED = booleanPreferencesKey("tour_dismissed")
    }

    val prefsFlow: Flow<LocalDevicePrefs> = appContext.dataStore.data.map { prefs ->
        val rawTheme = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
        val mode = ThemeMode.entries.firstOrNull { it.name == rawTheme } ?: ThemeMode.SYSTEM
        LocalDevicePrefs(
            themeMode = mode,
            tourDismissed = prefs[Keys.TOUR_DISMISSED] ?: false
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        appContext.dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setTourDismissed(dismissed: Boolean) {
        appContext.dataStore.edit { prefs ->
            prefs[Keys.TOUR_DISMISSED] = dismissed
        }
    }
}
