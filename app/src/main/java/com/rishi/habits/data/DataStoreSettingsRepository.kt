package com.rishi.habits.data

import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.rishi.habits.logic.snapMinutes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.runBlocking
import java.io.File
import java.io.IOException
import java.time.DayOfWeek

// Key names in one place.
object SettingsKeys {
    const val THEME = "theme"
    const val WEEK_START = "week_start"
    const val ROLLOVER_HOUR = "rollover_hour"
    const val HAPTICS = "haptics"
    const val REMINDER_ON = "reminder_on"
    const val REMINDER_MINUTES = "reminder_minutes"
    const val NOTIF_ASKED = "notif_asked"
}

// A corrupt settings file is replaced by defaults instead of crashing.
fun settingsDataStore(scope: CoroutineScope, produceFile: () -> File): DataStore<Preferences> =
    PreferenceDataStoreFactory.create(
        corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
        scope = scope,
        produceFile = produceFile,
    )

// One blocking read at start (small file) so the first frame has the right theme and day, then a live state.
class DataStoreSettingsRepository(
    private val store: DataStore<Preferences>,
    scope: CoroutineScope,
) : SettingsRepository {

    private val theme = stringPreferencesKey(SettingsKeys.THEME)
    private val weekStart = stringPreferencesKey(SettingsKeys.WEEK_START)
    private val rollover = intPreferencesKey(SettingsKeys.ROLLOVER_HOUR)
    private val haptics = booleanPreferencesKey(SettingsKeys.HAPTICS)
    private val reminderOn = booleanPreferencesKey(SettingsKeys.REMINDER_ON)
    private val reminderMinutes = intPreferencesKey(SettingsKeys.REMINDER_MINUTES)
    private val notifAsked = booleanPreferencesKey(SettingsKeys.NOTIF_ASKED)

    // Read errors (IOException) give defaults; anything else is rethrown.
    private val data = store.data.catch { if (it is IOException) emit(emptyPreferences()) else throw it }

    override val settings: StateFlow<AppSettings> = data.map { it.toSettings() }
        .stateIn(scope, SharingStarted.Eagerly, runBlocking { data.first().toSettings() })

    override suspend fun update(transform: (AppSettings) -> AppSettings) {
        store.edit { prefs ->
            val next = transform(prefs.toSettings())
            prefs[theme] = next.theme.name
            prefs[weekStart] = next.weekStart.name
            prefs[rollover] = next.rolloverHour
            prefs[haptics] = next.haptics
            prefs[reminderOn] = next.reminderOn
            prefs[reminderMinutes] = next.reminderMinutes
            prefs[notifAsked] = next.notifAsked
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
            reminderOn = this[reminderOn] ?: defaults.reminderOn,
            reminderMinutes = this[reminderMinutes]?.takeIf { it in 0 until 24 * 60 }?.let(::snapMinutes)
                ?: defaults.reminderMinutes,
            notifAsked = this[notifAsked] ?: defaults.notifAsked,
        )
    }
}
