package com.example.core.database

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.wargaPrefsStore by preferencesDataStore(name = "warga_digital_prefs")

data class LocalUserPreferences(
    val loggedInResidentId: String = "",
    val darkMode: Boolean? = null,
    val themeAccent: String = "green",
    val pushNotificationsEnabled: Boolean = true,
    val fcmToken: String = "",
    val lastSyncTimestamp: Long = 0L,
    val splashUnlocked: Boolean = false,
    val adminPasswordHashOverride: String = "",
    val backendProvider: String = "AUTO",
    val backendProxyUrl: String = ""
)

class UserPreferencesDataStore(private val context: Context) {
    private object Keys {
        val LOGGED_IN_RESIDENT_ID = stringPreferencesKey("logged_in_resident_id")
        val DARK_MODE = stringPreferencesKey("dark_mode_setting")
        val THEME_ACCENT = stringPreferencesKey("theme_accent")
        val PUSH_NOTIFICATIONS_ENABLED = booleanPreferencesKey("push_notifications_enabled")
        val FCM_TOKEN = stringPreferencesKey("fcm_token")
        val LAST_SYNC_TIMESTAMP = longPreferencesKey("last_sync_timestamp")
        val ADMIN_PASSWORD_HASH_OVERRIDE = stringPreferencesKey("admin_password_hash_override")
        val BACKEND_PROVIDER = stringPreferencesKey("backend_provider")
        val BACKEND_PROXY_URL = stringPreferencesKey("backend_proxy_url")
    }

    val preferences: Flow<LocalUserPreferences> = context.wargaPrefsStore.data.map { prefs ->
        val darkMode = when (prefs[Keys.DARK_MODE]) {
            "dark" -> true
            "light" -> false
            else -> null
        }
        LocalUserPreferences(
            loggedInResidentId = prefs[Keys.LOGGED_IN_RESIDENT_ID].orEmpty(),
            darkMode = darkMode,
            themeAccent = prefs[Keys.THEME_ACCENT] ?: "green",
            pushNotificationsEnabled = prefs[Keys.PUSH_NOTIFICATIONS_ENABLED] ?: true,
            fcmToken = prefs[Keys.FCM_TOKEN].orEmpty(),
            lastSyncTimestamp = prefs[Keys.LAST_SYNC_TIMESTAMP] ?: 0L,
            adminPasswordHashOverride = prefs[Keys.ADMIN_PASSWORD_HASH_OVERRIDE].orEmpty(),
            backendProvider = prefs[Keys.BACKEND_PROVIDER] ?: "AUTO",
            backendProxyUrl = prefs[Keys.BACKEND_PROXY_URL].orEmpty()
        )
    }

    suspend fun setLoggedInResidentId(residentId: String) {
        context.wargaPrefsStore.edit { it[Keys.LOGGED_IN_RESIDENT_ID] = residentId }
    }

    suspend fun setDarkMode(enabled: Boolean?) {
        context.wargaPrefsStore.edit {
            it[Keys.DARK_MODE] = when (enabled) {
                true -> "dark"
                false -> "light"
                null -> "system"
            }
        }
    }

    suspend fun setThemeAccent(accent: String) {
        context.wargaPrefsStore.edit { it[Keys.THEME_ACCENT] = accent }
    }

    suspend fun setPushNotificationsEnabled(enabled: Boolean) {
        context.wargaPrefsStore.edit { it[Keys.PUSH_NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setFcmToken(token: String) {
        context.wargaPrefsStore.edit { it[Keys.FCM_TOKEN] = token }
    }

    suspend fun setLastSyncTimestamp(timestamp: Long) {
        context.wargaPrefsStore.edit { it[Keys.LAST_SYNC_TIMESTAMP] = timestamp }
    }

    suspend fun setAdminPasswordHashOverride(hash: String) {
        context.wargaPrefsStore.edit { it[Keys.ADMIN_PASSWORD_HASH_OVERRIDE] = hash }
    }

    suspend fun setBackendProvider(provider: String) {
        context.wargaPrefsStore.edit { it[Keys.BACKEND_PROVIDER] = provider }
    }

    suspend fun setBackendProxyUrl(url: String) {
        context.wargaPrefsStore.edit { it[Keys.BACKEND_PROXY_URL] = url }
    }
}
