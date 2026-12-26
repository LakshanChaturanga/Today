package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "today_prefs")

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val APP_RUNNING = booleanPreferencesKey("app_running")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val USE_CELSIUS = booleanPreferencesKey("use_celsius")
        val CLICK_SOUNDS = booleanPreferencesKey("click_sounds")
        val AUTO_DEPARTURE_ALERTS = booleanPreferencesKey("auto_departure_alerts")
        val DISASTER_ALARM_ENABLED = booleanPreferencesKey("disaster_alarm_enabled")
        val HOME_LAT = doublePreferencesKey("home_lat")
        val HOME_LON = doublePreferencesKey("home_lon")
        val HOME_NAME = stringPreferencesKey("home_name")
        val LAST_DEPARTURE_ALERT_MS = longPreferencesKey("last_departure_alert_ms")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            isAppRunning = prefs[Keys.APP_RUNNING] ?: true,
            darkMode = prefs[Keys.DARK_MODE] ?: true,
            useCelsius = prefs[Keys.USE_CELSIUS] ?: true,
            clickSoundsEnabled = prefs[Keys.CLICK_SOUNDS] ?: true,
            autoDepartureAlerts = prefs[Keys.AUTO_DEPARTURE_ALERTS] ?: true,
            disasterAlarmEnabled = prefs[Keys.DISASTER_ALARM_ENABLED] ?: true,
            homeLatitude = prefs[Keys.HOME_LAT],
            homeLongitude = prefs[Keys.HOME_LON],
            homeLocationName = prefs[Keys.HOME_NAME] ?: "Not Set",
            lastDepartureAlertEpochMs = prefs[Keys.LAST_DEPARTURE_ALERT_MS] ?: 0L
        )
    }

    suspend fun setAppRunning(running: Boolean) {
        context.dataStore.edit { it[Keys.APP_RUNNING] = running }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun setUseCelsius(useCelsius: Boolean) {
        context.dataStore.edit { it[Keys.USE_CELSIUS] = useCelsius }
    }

    suspend fun setClickSoundsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.CLICK_SOUNDS] = enabled }
    }

    suspend fun setAutoDepartureAlerts(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_DEPARTURE_ALERTS] = enabled }
    }

    suspend fun setDisasterAlarmEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DISASTER_ALARM_ENABLED] = enabled }
    }

    suspend fun setHomeLocation(lat: Double, lon: Double, label: String) {
        context.dataStore.edit {
            it[Keys.HOME_LAT] = lat
            it[Keys.HOME_LON] = lon
            it[Keys.HOME_NAME] = label
        }
    }

    suspend fun recordDepartureAlertSent(epochMs: Long) {
        context.dataStore.edit { it[Keys.LAST_DEPARTURE_ALERT_MS] = epochMs }
    }
}
