package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dutyDataStore by preferencesDataStore(name = "duty_prefs")

object ThemePreferences {
    private val KEY_DARK_THEME = booleanPreferencesKey("dark_theme_enabled")

    fun observeDarkTheme(context: Context): Flow<Boolean> =
        context.dutyDataStore.data.map { prefs -> prefs[KEY_DARK_THEME] ?: true }

    suspend fun setDarkTheme(context: Context, enabled: Boolean) {
        context.dutyDataStore.edit { prefs -> prefs[KEY_DARK_THEME] = enabled }
    }
}
