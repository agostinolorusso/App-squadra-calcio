package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "fcm_theme_prefs")

class ThemePreferences(private val context: Context) {
    private val darkModeKey = booleanPreferencesKey("dark_mode")
    private val accentIdKey = stringPreferencesKey("accent_preset_id")
    private val guestModeKey = booleanPreferencesKey("guest_mode")
    private val soundEnabledKey = booleanPreferencesKey("sound_enabled")
    private val hapticsEnabledKey = booleanPreferencesKey("haptics_enabled")

    val darkModeFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[darkModeKey] ?: true
    }

    val accentIdFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[accentIdKey] ?: "emerald"
    }

    val guestModeFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[guestModeKey] ?: false
    }

    val soundEnabledFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[soundEnabledKey] ?: true
    }

    val hapticsEnabledFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[hapticsEnabledKey] ?: true
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[darkModeKey] = enabled }
    }

    suspend fun setAccentId(accentId: String) {
        context.dataStore.edit { prefs -> prefs[accentIdKey] = accentId }
    }

    suspend fun setGuestMode(enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[guestModeKey] = enabled }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[soundEnabledKey] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[hapticsEnabledKey] = enabled }
    }
}
