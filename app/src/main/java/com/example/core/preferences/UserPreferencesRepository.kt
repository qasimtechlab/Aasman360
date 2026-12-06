package com.example.core.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.aasmanDataStore: DataStore<Preferences> by preferencesDataStore(name = "aasman360_settings")

enum class TempUnit { CELSIUS, FAHRENHEIT }
enum class DistanceUnit { METRIC, IMPERIAL }
enum class AppLanguage { ENGLISH, URDU }
enum class ThemeMode { DARK, LIGHT, SYSTEM }

data class UserLocation(
    val latitude: Double = 33.6844,
    val longitude: Double = 73.0479,
    val name: String = "Islamabad, PK",
    val isManual: Boolean = true
)

data class UserSettings(
    val onboardingCompleted: Boolean = false,
    val location: UserLocation = UserLocation(),
    val tempUnit: TempUnit = TempUnit.CELSIUS,
    val distanceUnit: DistanceUnit = DistanceUnit.METRIC,
    val timeFormat24h: Boolean = true,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val refreshIntervalMinutes: Int = 15,
    val issPassAlertsEnabled: Boolean = false,
    val simpleAiMode: Boolean = true
)

class UserPreferencesRepository(private val context: Context) {

    val settingsFlow: Flow<UserSettings> = context.aasmanDataStore.data.map { prefs ->
        UserSettings(
            onboardingCompleted = prefs[KEY_ONBOARDING_DONE] ?: false,
            location = UserLocation(
                latitude = prefs[KEY_LATITUDE] ?: 33.6844,
                longitude = prefs[KEY_LONGITUDE] ?: 73.0479,
                name = prefs[KEY_LOCATION_NAME] ?: "Islamabad, PK",
                isManual = prefs[KEY_LOCATION_MANUAL] ?: true
            ),
            tempUnit = runCatching {
                TempUnit.valueOf(prefs[KEY_TEMP_UNIT] ?: TempUnit.CELSIUS.name)
            }.getOrDefault(TempUnit.CELSIUS),
            distanceUnit = runCatching {
                DistanceUnit.valueOf(prefs[KEY_DISTANCE_UNIT] ?: DistanceUnit.METRIC.name)
            }.getOrDefault(DistanceUnit.METRIC),
            timeFormat24h = prefs[KEY_TIME_24H] ?: true,
            language = runCatching {
                AppLanguage.valueOf(prefs[KEY_LANGUAGE] ?: AppLanguage.ENGLISH.name)
            }.getOrDefault(AppLanguage.ENGLISH),
            themeMode = runCatching {
                ThemeMode.valueOf(prefs[KEY_THEME_MODE] ?: ThemeMode.DARK.name)
            }.getOrDefault(ThemeMode.DARK),
            refreshIntervalMinutes = prefs[KEY_REFRESH_INTERVAL] ?: 15,
            issPassAlertsEnabled = prefs[KEY_ISS_ALERTS] ?: false,
            simpleAiMode = prefs[KEY_SIMPLE_AI] ?: true
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.aasmanDataStore.edit { it[KEY_ONBOARDING_DONE] = completed }
    }

    suspend fun updateLocation(latitude: Double, longitude: Double, name: String, isManual: Boolean) {
        context.aasmanDataStore.edit {
            it[KEY_LATITUDE] = latitude
            it[KEY_LONGITUDE] = longitude
            it[KEY_LOCATION_NAME] = name
            it[KEY_LOCATION_MANUAL] = isManual
        }
    }

    suspend fun setTempUnit(unit: TempUnit) {
        context.aasmanDataStore.edit { it[KEY_TEMP_UNIT] = unit.name }
    }

    suspend fun setDistanceUnit(unit: DistanceUnit) {
        context.aasmanDataStore.edit { it[KEY_DISTANCE_UNIT] = unit.name }
    }

    suspend fun setTimeFormat24h(use24h: Boolean) {
        context.aasmanDataStore.edit { it[KEY_TIME_24H] = use24h }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.aasmanDataStore.edit { it[KEY_LANGUAGE] = language.name }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.aasmanDataStore.edit { it[KEY_THEME_MODE] = mode.name }
    }

    suspend fun setRefreshIntervalMinutes(minutes: Int) {
        context.aasmanDataStore.edit { it[KEY_REFRESH_INTERVAL] = minutes }
    }

    suspend fun setIssPassAlertsEnabled(enabled: Boolean) {
        context.aasmanDataStore.edit { it[KEY_ISS_ALERTS] = enabled }
    }

    suspend fun setSimpleAiMode(simple: Boolean) {
        context.aasmanDataStore.edit { it[KEY_SIMPLE_AI] = simple }
    }

    companion object {
        private val KEY_ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        private val KEY_LATITUDE = doublePreferencesKey("latitude")
        private val KEY_LONGITUDE = doublePreferencesKey("longitude")
        private val KEY_LOCATION_NAME = stringPreferencesKey("location_name")
        private val KEY_LOCATION_MANUAL = booleanPreferencesKey("location_manual")
        private val KEY_TEMP_UNIT = stringPreferencesKey("temp_unit")
        private val KEY_DISTANCE_UNIT = stringPreferencesKey("distance_unit")
        private val KEY_TIME_24H = booleanPreferencesKey("time_24h")
        private val KEY_LANGUAGE = stringPreferencesKey("language")
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_REFRESH_INTERVAL = intPreferencesKey("refresh_interval_min")
        private val KEY_ISS_ALERTS = booleanPreferencesKey("iss_alerts_enabled")
        private val KEY_SIMPLE_AI = booleanPreferencesKey("simple_ai_mode")
    }
}
