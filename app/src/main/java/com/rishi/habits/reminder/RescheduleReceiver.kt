package com.rishi.habits.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.rishi.habits.GrimTrackApp

private val RESCHEDULE_ACTIONS = setOf(
    Intent.ACTION_BOOT_COMPLETED,
    Intent.ACTION_MY_PACKAGE_REPLACED,
    Intent.ACTION_TIME_CHANGED, // android.intent.action.TIME_SET
    Intent.ACTION_TIMEZONE_CHANGED,
)

// A clock or zone change moves the reminder. After boot or update a reminder that is still due is kept.
fun replacesAlarm(action: String): Boolean =
    action == Intent.ACTION_TIME_CHANGED || action == Intent.ACTION_TIMEZONE_CHANGED

// Alarms are lost on reboot and update, and move wrongly when the clock or zone changes.
class RescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action?.takeIf { it in RESCHEDULE_ACTIONS } ?: return
        val container = (context.applicationContext as GrimTrackApp).container
        val settings = container.settings.settings.value
        val scheduler = container.reminderScheduler
        if (replacesAlarm(action)) scheduler.apply(settings.reminderOn, settings.reminderMinutes)
        else scheduler.ensure(settings.reminderOn, settings.reminderMinutes)
    }
}
