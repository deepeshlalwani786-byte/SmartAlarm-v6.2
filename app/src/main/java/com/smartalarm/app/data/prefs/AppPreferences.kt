package com.smartalarm.app.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.smartalarm.app.data.model.ThemeMode
import com.smartalarm.app.data.model.ThemePalette
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "smartalarm_prefs")

data class UserSettings(
    val autoEnableOneTimeAlarm: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val themePalette: ThemePalette = ThemePalette.OCEAN_INDIGO,
    val hapticsEnabled: Boolean = true,
    val waterDailyGoalMl: Int = 2500,
    val waterCupSizeMl: Int = 250,
    val defaultSnoozeMinutes: Int = 10,
    val lastBackupAtMillis: Long = 0L
)

class AppPreferences(private val context: Context) {

    private object Keys {
        val AUTO_ENABLE_ONE_TIME = booleanPreferencesKey("auto_enable_one_time_alarm")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val THEME_PALETTE = stringPreferencesKey("theme_palette")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val WATER_DAILY_GOAL = intPreferencesKey("water_daily_goal_ml")
        val WATER_CUP_SIZE = intPreferencesKey("water_cup_size_ml")
        val DEFAULT_SNOOZE = intPreferencesKey("default_snooze_minutes")
        val LAST_BACKUP = longPreferencesKey("last_backup_at_millis")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            autoEnableOneTimeAlarm = prefs[Keys.AUTO_ENABLE_ONE_TIME] ?: true,
            themeMode = ThemeMode.fromName(prefs[Keys.THEME_MODE]),
            themePalette = ThemePalette.fromName(prefs[Keys.THEME_PALETTE]),
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            waterDailyGoalMl = prefs[Keys.WATER_DAILY_GOAL] ?: 2500,
            waterCupSizeMl = prefs[Keys.WATER_CUP_SIZE] ?: 250,
            defaultSnoozeMinutes = prefs[Keys.DEFAULT_SNOOZE] ?: 10,
            lastBackupAtMillis = prefs[Keys.LAST_BACKUP] ?: 0L
        )
    }

    suspend fun current(): UserSettings = settingsFlow.first()

    suspend fun setAutoEnableOneTime(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_ENABLE_ONE_TIME] = enabled }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setThemePalette(palette: ThemePalette) {
        context.dataStore.edit { it[Keys.THEME_PALETTE] = palette.name }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setWaterGoal(goalMl: Int, cupMl: Int) {
        context.dataStore.edit {
            it[Keys.WATER_DAILY_GOAL] = goalMl.coerceIn(500, 8000)
            it[Keys.WATER_CUP_SIZE] = cupMl.coerceIn(50, 1000)
        }
    }

    suspend fun setLastBackupTimestamp(timestampMillis: Long) {
        context.dataStore.edit { it[Keys.LAST_BACKUP] = timestampMillis }
    }

    suspend fun applyImportedSettings(settings: UserSettings) {
        context.dataStore.edit {
            it[Keys.AUTO_ENABLE_ONE_TIME] = settings.autoEnableOneTimeAlarm
            it[Keys.THEME_MODE] = settings.themeMode.name
            it[Keys.THEME_PALETTE] = settings.themePalette.name
            it[Keys.HAPTICS_ENABLED] = settings.hapticsEnabled
            it[Keys.WATER_DAILY_GOAL] = settings.waterDailyGoalMl
            it[Keys.WATER_CUP_SIZE] = settings.waterCupSizeMl
            it[Keys.DEFAULT_SNOOZE] = settings.defaultSnoozeMinutes
        }
    }
}
