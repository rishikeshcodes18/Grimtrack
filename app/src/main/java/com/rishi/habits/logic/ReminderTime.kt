package com.rishi.habits.logic

import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

const val REMINDER_STEP_MINUTES = 5
const val LAST_REMINDER_MINUTES = 24 * 60 - REMINDER_STEP_MINUTES

// Minutes after midnight, clamped to the day and rounded down to a 5-minute step.
fun snapMinutes(minutes: Int): Int =
    minutes.coerceIn(0, LAST_REMINDER_MINUTES) / REMINDER_STEP_MINUTES * REMINDER_STEP_MINUTES

// Next time the wall clock in this zone shows the reminder time, strictly after now.
// A time skipped by DST moves forward; a time that happens twice uses the first one.
fun nextReminder(now: Instant, zone: ZoneId, minutes: Int): Instant {
    val time = LocalTime.of(minutes / 60, minutes % 60)
    val today = now.atZone(zone).toLocalDate()
    val todays = ZonedDateTime.of(today, time, zone).toInstant()
    return if (todays.isAfter(now)) todays else ZonedDateTime.of(today.plusDays(1), time, zone).toInstant()
}

// The alarm that was last set, and the reminder time it was set for.
data class ScheduledReminder(val at: Instant, val minutes: Int)

// An alarm this long overdue is stale. Longer than the 10-minute window, for alarms the phone holds back.
private val reminderGrace = Duration.ofHours(1)
private val retryDelay = Duration.ofMinutes(1)

// When to set the alarm on a process start, boot or app update. A reminder that is due but not delivered yet
// (the receiver stores the next one as soon as it fires) is set again shortly, so it is not lost even if the
// phone dropped the alarm. Otherwise: the next one.
fun alarmTimeOnStart(scheduled: ScheduledReminder?, now: Instant, zone: ZoneId, minutes: Int): Instant {
    val due = scheduled != null && scheduled.minutes == minutes &&
        !now.isBefore(scheduled.at) && now.isBefore(scheduled.at + reminderGrace)
    return if (due) now + retryDelay else nextReminder(now, zone, minutes)
}
