package com.rishi.habits

import android.content.Context
import com.rishi.habits.data.HabitDatabase
import com.rishi.habits.data.HabitRepository

// Manual DI: one database and repository for the app.
class AppContainer(context: Context) {
    val database: HabitDatabase = HabitDatabase.getInstance(context)
    val repository: HabitRepository = HabitRepository(database.habitDao(), AdminHook::nowMillis)
}
