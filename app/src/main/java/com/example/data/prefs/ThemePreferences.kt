package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.themeDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ufera_theme_prefs"
)

class ThemePreferences(private val context: Context) {

    companion object {
        private val KEY_DARK_MODE = booleanPreferencesKey("theme_dark_mode")
        private val KEY_THEME_NAME = stringPreferencesKey("theme_name")
    }

    val isDarkModeFlow: Flow<Boolean> = context.themeDataStore.data.map { prefs ->
        prefs[KEY_DARK_MODE] ?: false
    }

    val isDarkMode: Flow<Boolean>
        get() = isDarkModeFlow

    val themeNameFlow: Flow<String> = context.themeDataStore.data.map { prefs ->
        prefs[KEY_THEME_NAME] ?: "default"
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.themeDataStore.edit { prefs ->
            prefs[KEY_DARK_MODE] = enabled
        }
    }

    suspend fun setThemeName(name: String) {
        context.themeDataStore.edit { prefs ->
            prefs[KEY_THEME_NAME] = name
        }
    }
}
