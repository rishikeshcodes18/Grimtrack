package com.rishi.habits

import android.content.Context
import com.rishi.habits.data.HabitDatabase
import androidx.datastore.preferences.preferencesDataStoreFile
import com.rishi.habits.data.DataStoreSettingsRepository
import com.rishi.habits.data.HabitRepository
import com.rishi.habits.data.SettingsRepository
import com.rishi.habits.data.settingsDataStore
import com.rishi.habits.reminder.ReminderNotifier
import com.rishi.habits.reminder.ReminderScheduler
import com.rishi.habits.reminder.followReminder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

// Manual DI: one database and repository for the app.
class AppContainer(context: Context) {
    val database: HabitDatabase = HabitDatabase.getInstance(context)
    val repository: HabitRepository = HabitRepository(database.habitDao())

    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // DataStore settings. The first value is read at once (see DataStoreSettingsRepository).
    val settings: SettingsRepository = DataStoreSettingsRepository(
        settingsDataStore(scope) { context.preferencesDataStoreFile("settings") },
        scope,
    )

    val reminderScheduler = ReminderScheduler(context)
    val reminderNotifier = ReminderNotifier(context)

    // The one place that follows the reminder setting: runs on every app start and on every change.
    init {
        scope.launch {
            settings.settings.followReminder(
                onStart = { on, minutes -> reminderScheduler.ensure(on, minutes) },
                onChange = { on, minutes -> reminderScheduler.apply(on, minutes) },
            )
        }
    }
}
