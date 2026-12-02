package com.rishi.habits.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.runBlocking
import java.time.DayOfWeek

// Key names in one place.
object SettingsKeys {
    const val THEME = "theme"
    const val WEEK_START = "week_start"
    const val ROLLOVER_HOUR = "rollover_hour"
    const val HAPTICS = "haptics"
}

// One blocking read at start (small file) so the first frame has the right theme and day, then a live state.
class DataStoreSettingsRepository(
    private val store: DataStore<Preferences>,
    scope: CoroutineScope,
) : SettingsRepository {

    private val theme = stringPreferencesKey(SettingsKeys.THEME)
    private val weekStart = stringPreferencesKey(SettingsKeys.WEEK_START)
    private val rollover = intPreferencesKey(SettingsKeys.ROLLOVER_HOUR)
    private val haptics = booleanPreferencesKey(SettingsKeys.HAPTICS)

    override val settings: StateFlow<AppSettings> = store.data.map { it.toSettings() }
        .stateIn(scope, SharingStarted.Eagerly, runBlocking { store.data.first().toSettings() })

    override suspend fun update(transform: (AppSettings) -> AppSettings) {
        store.edit { prefs ->
            val next = transform(prefs.toSettings())
            prefs[theme] = next.theme.name
            prefs[weekStart] = next.weekStart.name
            prefs[rollover] = next.rolloverHour
            prefs[haptics] = next.haptics
        }
    }

    // Unknown or out-of-range stored values fall back to the defaults.
    private fun Preferences.toSettings(): AppSettings {
        val defaults = AppSettings()
        return AppSettings(
            theme = ThemeMode.entries.firstOrNull { it.name == this[theme] } ?: defaults.theme,
            weekStart = listOf(DayOfWeek.MONDAY, DayOfWeek.SUNDAY).firstOrNull { it.name == this[weekStart] }
                ?: defaults.weekStart,
            rolloverHour = (this[rollover] ?: defaults.rolloverHour).coerceIn(0, 4),
            haptics = this[haptics] ?: defaults.haptics,
        )
    }
}
