package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import com.example.BuildConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "netroute_settings")

data class EnginePreferences(
    val routerEnabled: Boolean = false,
    val showSystemApps: Boolean = false,
    val onlyInternetApps: Boolean = true,
    val logBlockedConnections: Boolean = true,
    val autoReconfigureOnSwitch: Boolean = true,
    val debugLoggingEnabled: Boolean = BuildConfig.DEBUG
)

class SettingsPreferences(private val context: Context) {

    private object Keys {
        val ROUTER_ENABLED = booleanPreferencesKey("router_enabled")
        val SHOW_SYSTEM_APPS = booleanPreferencesKey("show_system_apps")
        val ONLY_INTERNET_APPS = booleanPreferencesKey("only_internet_apps")
        val LOG_BLOCKED_CONNECTIONS = booleanPreferencesKey("log_blocked_connections")
        val AUTO_RECONFIGURE_ON_SWITCH = booleanPreferencesKey("auto_reconfigure_on_switch")
        val DEBUG_LOGGING_ENABLED = booleanPreferencesKey("debug_logging_enabled")
    }

    val preferencesFlow: Flow<EnginePreferences> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { prefs ->
            EnginePreferences(
                routerEnabled = prefs[Keys.ROUTER_ENABLED] ?: false,
                showSystemApps = prefs[Keys.SHOW_SYSTEM_APPS] ?: false,
                onlyInternetApps = prefs[Keys.ONLY_INTERNET_APPS] ?: true,
                logBlockedConnections = prefs[Keys.LOG_BLOCKED_CONNECTIONS] ?: true,
                autoReconfigureOnSwitch = prefs[Keys.AUTO_RECONFIGURE_ON_SWITCH] ?: true,
                debugLoggingEnabled = prefs[Keys.DEBUG_LOGGING_ENABLED] ?: BuildConfig.DEBUG
            )
        }

    suspend fun setRouterEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ROUTER_ENABLED] = enabled }
    }

    suspend fun setShowSystemApps(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_SYSTEM_APPS] = show }
    }

    suspend fun setOnlyInternetApps(onlyInternet: Boolean) {
        context.dataStore.edit { it[Keys.ONLY_INTERNET_APPS] = onlyInternet }
    }

    suspend fun setLogBlockedConnections(enabled: Boolean) {
        context.dataStore.edit { it[Keys.LOG_BLOCKED_CONNECTIONS] = enabled }
    }

    suspend fun setAutoReconfigureOnSwitch(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_RECONFIGURE_ON_SWITCH] = enabled }
    }

    suspend fun setDebugLoggingEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DEBUG_LOGGING_ENABLED] = enabled }
    }
}
