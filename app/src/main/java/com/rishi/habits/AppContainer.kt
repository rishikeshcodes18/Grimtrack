package com.rishi.habits

import android.content.Context
import com.rishi.habits.data.HabitDatabase
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.preferencesDataStoreFile
import com.rishi.habits.data.DataStoreSettingsRepository
import com.rishi.habits.data.HabitRepository
import com.rishi.habits.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

// Manual DI: one database and repository for the app.
class AppContainer(context: Context) {
    val database: HabitDatabase = HabitDatabase.getInstance(context)
    val repository: HabitRepository = HabitRepository(database.habitDao())

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // DataStore settings. The first value is read at once (see DataStoreSettingsRepository).
    val settings: SettingsRepository = DataStoreSettingsRepository(
        PreferenceDataStoreFactory.create(scope = scope) { context.preferencesDataStoreFile("settings") },
        scope,
    )
}
