package com.rishi.habits

import androidx.compose.runtime.Composable
import com.rishi.habits.data.HabitRepository
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalDate

// Debug-only tools (app/src/debug) set `tools` at startup. Release never sets it: plain system clock.
object AdminHook {
    @Volatile
    var tools: AdminTools? = null

    fun today(): LocalDate = tools?.today() ?: LocalDate.now()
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
