package com.rishi.habits

import androidx.compose.runtime.Composable
import com.rishi.habits.data.HabitRepository
import kotlinx.coroutines.flow.StateFlow
import com.rishi.habits.logic.habitDay
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

// Debug-only tools (app/src/debug) set `tools` at startup. Release never sets it: plain system clock.
object AdminHook {
    @Volatile
    var tools: AdminTools? = null

    // Set by AppContainer from Settings: the habit day ends at this hour. A debug test date wins over it.
    @Volatile
    var rolloverHour: () -> Int = { 0 }

    fun today(): LocalDate = tools?.today() ?: habitDay(Instant.now(), ZoneId.systemDefault(), rolloverHour())
    fun nowMillis(): Long = tools?.nowMillis() ?: System.currentTimeMillis()
}

// Implemented only in app/src/debug.
interface AdminTools {
    fun today(): LocalDate
    fun nowMillis(): Long
    val testDateLabel: StateFlow<String?>
    @Composable
    fun DateDialog(onChanged: () -> Unit, onDismiss: () -> Unit)
    fun toggleDay(repository: HabitRepository, habitId: Long, date: LocalDate, done: Boolean)
}
