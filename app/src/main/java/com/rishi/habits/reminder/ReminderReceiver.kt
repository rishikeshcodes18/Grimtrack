package com.rishi.habits.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.rishi.habits.GrimTrackApp
import com.rishi.habits.logic.habitDay
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId

// A failure is reported instead of crashing the app. Cancellation passes through.
suspend fun reportingFailure(report: (Exception) -> Unit, block: suspend () -> Unit) {
    try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        report(e)
    }
}

// The alarm fired. Sets the next one first, so a failure later does not break the chain.
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val container = (context.applicationContext as GrimTrackApp).container
        val settings = container.settings.settings.value
        if (!settings.reminderOn) return // Switched off just as it fired.
        container.reminderScheduler.schedule(settings.reminderMinutes)
        val result = goAsync()
        container.scope.launch {
            try {
                reportingFailure({ Log.w("GrimTrackReminder", "reminder failed", it) }) {
                    val day = habitDay(Instant.now(), ZoneId.systemDefault(), settings.rolloverHour)
                    val names = container.repository.pendingToday(day).map { it.name }
                    Log.i("GrimTrackReminder", "fired, ${names.size} pending")
                    container.reminderNotifier.post(names)
                }
            } finally {
                result.finish()
            }
        }
    }
}
