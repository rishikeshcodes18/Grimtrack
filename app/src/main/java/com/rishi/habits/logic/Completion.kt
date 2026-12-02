package com.rishi.habits.logic

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

// All-time done vs live counts. percent is floored, 0 when live = 0.
data class Completion(val done: Int, val live: Int) {
    val percent: Int get() = if (live == 0) 0 else done * 100 / live
}

// First day a habit counts: created day in the zone or the earliest done day. Shared by Today, History, repository.
fun firstDayOf(
    createdAtMillis: Long,
    doneDates: Collection<LocalDate>,
    zone: ZoneId,
    rolloverHour: Int = 0,
): LocalDate = (doneDates + habitDay(Instant.ofEpochMilli(createdAtMillis), zone, rolloverHour)).min()

fun completion(
    freqType: FreqType,
    freqDays: Int,
    doneDates: Set<LocalDate>,
    firstDay: LocalDate,
    today: LocalDate,
): Completion {
    var done = 0
    var live = 0
    var day = firstDay
    while (!day.isAfter(today)) {
        if (isDueOn(freqType, freqDays, day)) {
            val isDone = day in doneDates
            if (day.isBefore(today)) {
                live++
                if (isDone) done++
            } else if (isDone) {
                live++
                done++
            }
        }
        day = day.plusDays(1)
    }
    return Completion(done, live)
}
