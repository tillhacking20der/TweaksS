package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.model.AppPreferencesState
import com.example.core.model.GamingProfileType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.lqsDataStore: DataStore<Preferences> by preferencesDataStore(name = "lqs_settings")

class PreferencesStore(private val dataStore: DataStore<Preferences>) {

    constructor(context: Context) : this(context.lqsDataStore)

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_code")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val ANIMATIONS = booleanPreferencesKey("animations_enabled")
        val MONITOR_INTERVAL = longPreferencesKey("monitor_interval_ms")
        val NOTIFICATIONS = booleanPreferencesKey("notifications_enabled")
        val GAMING_PROFILE = stringPreferencesKey("active_gaming_profile")
        val CUSTOM_PROFILE_NOTE = stringPreferencesKey("custom_profile_note")
        val LAST_SCAN_MS = longPreferencesKey("last_scan_ms")
        val UPDATE_ENDPOINT = stringPreferencesKey("update_endpoint_url")
    }

    val stateFlow: Flow<AppPreferencesState> = dataStore.data.map { prefs ->
        AppPreferencesState(
            languageCode = prefs[Keys.LANGUAGE] ?: "de",
            darkMode = prefs[Keys.DARK_MODE] ?: true,
            animationsEnabled = prefs[Keys.ANIMATIONS] ?: true,
            monitorIntervalMs = prefs[Keys.MONITOR_INTERVAL] ?: 3000L,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS] ?: false,
            activeGamingProfile = GamingProfileType.fromId(prefs[Keys.GAMING_PROFILE] ?: "balanced"),
            customProfileNote = prefs[Keys.CUSTOM_PROFILE_NOTE] ?: "",
            lastScanTimestampMs = prefs[Keys.LAST_SCAN_MS] ?: 0L,
            updateEndpointUrl = prefs[Keys.UPDATE_ENDPOINT] ?: ""
        )
    }

    suspend fun setLanguage(code: String) {
        dataStore.edit { it[Keys.LANGUAGE] = if (code == "en") "en" else "de" }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        dataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun setAnimationsEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.ANIMATIONS] = enabled }
    }

    suspend fun setMonitorInterval(intervalMs: Long) {
        dataStore.edit { it[Keys.MONITOR_INTERVAL] = intervalMs.coerceIn(1000L, 15000L) }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.NOTIFICATIONS] = enabled }
    }

    suspend fun setActiveGamingProfile(profile: GamingProfileType) {
        dataStore.edit { it[Keys.GAMING_PROFILE] = profile.id }
    }

    suspend fun setCustomProfileNote(note: String) {
        dataStore.edit { it[Keys.CUSTOM_PROFILE_NOTE] = note.take(180) }
    }

    suspend fun setLastScanTimestamp(ms: Long) {
        dataStore.edit { it[Keys.LAST_SCAN_MS] = ms }
    }

    suspend fun setUpdateEndpointUrl(url: String) {
        dataStore.edit { it[Keys.UPDATE_ENDPOINT] = url.trim() }
    }

    suspend fun applyBackupPreferences(
        languageCode: String,
        darkMode: Boolean,
        animationsEnabled: Boolean,
        monitorIntervalMs: Long,
        notificationsEnabled: Boolean,
        activeGamingProfile: String,
        customProfileNote: String
    ) {
        dataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = if (languageCode == "en") "en" else "de"
            prefs[Keys.DARK_MODE] = darkMode
            prefs[Keys.ANIMATIONS] = animationsEnabled
            prefs[Keys.MONITOR_INTERVAL] = monitorIntervalMs.coerceIn(1000L, 15000L)
            prefs[Keys.NOTIFICATIONS] = notificationsEnabled
            prefs[Keys.GAMING_PROFILE] = GamingProfileType.fromId(activeGamingProfile).id
            prefs[Keys.CUSTOM_PROFILE_NOTE] = customProfileNote.take(180)
        }
    }

    suspend fun resetDefaults() {
        dataStore.edit { it.clear() }
    }
}
