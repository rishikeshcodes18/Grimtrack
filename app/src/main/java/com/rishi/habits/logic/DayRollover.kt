package com.rishi.habits.logic

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

// The habit day: the calendar day shifted back by the rollover hour (1 = day ends at 1 am).
// Wall-clock arithmetic, so a DST change does not move the boundary.
fun habitDay(now: Instant, zone: ZoneId, rolloverHour: Int): LocalDate =
    now.atZone(zone).toLocalDateTime().minusHours(rolloverHour.toLong()).toLocalDate()
