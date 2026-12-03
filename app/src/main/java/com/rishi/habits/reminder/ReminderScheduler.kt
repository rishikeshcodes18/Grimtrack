package com.rishi.habits.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.rishi.habits.data.AppSettings
import com.rishi.habits.logic.ScheduledReminder
import com.rishi.habits.logic.alarmTimeOnStart
import com.rishi.habits.logic.nextReminder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectIndexed
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.ZoneId

private const val REMINDER_REQUEST = 1
private const val WINDOW_MS = 10 * 60 * 1000L
private const val STATE_AT = "at"
private const val STATE_MINUTES = "minutes"

// The first value is only the process start; every later one is a real change of the reminder setting.
suspend fun Flow<AppSettings>.followReminder(onStart: (Boolean, Int) -> Unit, onChange: (Boolean, Int) -> Unit) {
    map { it.reminderOn to it.reminderMinutes }.distinctUntilChanged().collectIndexed { index, (on, minutes) ->
        if (index == 0) onStart(on, minutes) else onChange(on, minutes)
    }
}

// One alarm for the whole app, set again after each fire. Inexact window, so no exact-alarm permission.
// requestCode: tests use their own, so they never touch the real alarm or its stored time.
// Synchronized: a process start and the receiver can set the alarm at the same moment.
class ReminderScheduler(
    private val context: Context,
    private val requestCode: Int = REMINDER_REQUEST,
) {
    private val alarms = context.getSystemService(AlarmManager::class.java)

    // Not a setting: what the alarm was last set to. Android cannot be asked.
    private val state = context.getSharedPreferences("reminder_alarm_$requestCode", Context.MODE_PRIVATE)

    // A real change (setting, clock, zone): replaces the alarm.
    @Synchronized
    fun apply(on: Boolean, minutes: Int, now: Instant = Instant.now(), zone: ZoneId = ZoneId.systemDefault()) {
        if (on) schedule(minutes, now, zone) else cancel()
    }

    // Process start, boot, app update: always sets an alarm when on, without losing a reminder that is still due.
    // Returns the time set, null when off.
    @Synchronized
    fun ensure(on: Boolean, minutes: Int, now: Instant = Instant.now(), zone: ZoneId = ZoneId.systemDefault()): Instant? {
        if (!on) {
            cancel()
            return null
        }
        val at = alarmTimeOnStart(scheduled(), now, zone, minutes)
        // A retry keeps the stored time, so its grace period does not start again.
        if (at == nextReminder(now, zone, minutes)) schedule(minutes, now, zone) else setAlarm(at)
        return at
    }

    // Sets the next reminder. Replaces an earlier alarm.
    @Synchronized
    fun schedule(minutes: Int, now: Instant = Instant.now(), zone: ZoneId = ZoneId.systemDefault()) {
        val at = nextReminder(now, zone, minutes)
        setAlarm(at)
        state.edit().putLong(STATE_AT, at.toEpochMilli()).putInt(STATE_MINUTES, minutes).apply()
    }

    fun scheduled(): ScheduledReminder? =
        if (!state.contains(STATE_AT)) null
        else ScheduledReminder(Instant.ofEpochMilli(state.getLong(STATE_AT, 0)), state.getInt(STATE_MINUTES, 0))

    @Synchronized
    fun cancel() {
        state.edit().clear().apply()
        existing()?.let {
            alarms.cancel(it)
            it.cancel()
        }
    }

    private fun setAlarm(at: Instant) {
        alarms.setWindow(AlarmManager.RTC_WAKEUP, at.toEpochMilli(), WINDOW_MS, pendingIntent(PendingIntent.FLAG_UPDATE_CURRENT)!!)
    }

    // Null when nothing was scheduled.
    fun existing(): PendingIntent? = pendingIntent(PendingIntent.FLAG_NO_CREATE)

    private fun pendingIntent(flag: Int): PendingIntent? = PendingIntent.getBroadcast(
        context, requestCode, Intent(context, ReminderReceiver::class.java), flag or PendingIntent.FLAG_IMMUTABLE,
    )
}
