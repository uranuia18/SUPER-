package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppLanguage
import com.example.data.model.CefrLevel
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "deutschwerk_prefs")

class ThemePreferences(private val context: Context) {
    private val themeModeKey = stringPreferencesKey("theme_mode")
    private val lastLevelKey = stringPreferencesKey("last_level")
    private val appLanguageKey = stringPreferencesKey("app_language")
    private val dailyGoalTargetKey = intPreferencesKey("daily_goal_target")
    private val reminderEnabledKey = booleanPreferencesKey("reminder_enabled")
    private val reminderHourKey = intPreferencesKey("reminder_hour")
    private val reminderMinuteKey = intPreferencesKey("reminder_minute")

    val themeMode: Flow<ThemeMode> = context.dataStore.data.map { prefs ->
        when (prefs[themeModeKey]) {
            ThemeMode.LIGHT.name -> ThemeMode.LIGHT
            ThemeMode.DARK.name -> ThemeMode.DARK
            else -> ThemeMode.SYSTEM
        }
    }

    val lastSelectedLevel: Flow<CefrLevel> = context.dataStore.data.map { prefs ->
        CefrLevel.fromCode(prefs[lastLevelKey] ?: CefrLevel.A1.code)
    }

    val appLanguage: Flow<AppLanguage> = context.dataStore.data.map { prefs ->
        AppLanguage.fromCode(prefs[appLanguageKey])
    }

    val dailyGoalTarget: Flow<Int> = context.dataStore.data.map { prefs ->
        (prefs[dailyGoalTargetKey] ?: 5).coerceIn(1, 50)
    }

    val reminderEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[reminderEnabledKey] ?: false
    }

    val reminderHour: Flow<Int> = context.dataStore.data.map { prefs ->
        (prefs[reminderHourKey] ?: 19).coerceIn(0, 23)
    }

    val reminderMinute: Flow<Int> = context.dataStore.data.map { prefs ->
        (prefs[reminderMinuteKey] ?: 0).coerceIn(0, 59)
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[themeModeKey] = mode.name }
    }

    suspend fun setLastSelectedLevel(level: CefrLevel) {
        context.dataStore.edit { it[lastLevelKey] = level.code }
    }

    suspend fun setAppLanguage(language: AppLanguage) {
        context.dataStore.edit { it[appLanguageKey] = language.code }
    }

    suspend fun setDailyGoalTarget(target: Int) {
        context.dataStore.edit { it[dailyGoalTargetKey] = target.coerceIn(1, 50) }
    }

    suspend fun setReminder(enabled: Boolean, hour: Int, minute: Int = 0) {
        context.dataStore.edit {
            it[reminderEnabledKey] = enabled
            it[reminderHourKey] = hour.coerceIn(0, 23)
            it[reminderMinuteKey] = minute.coerceIn(0, 59)
        }
    }
}
