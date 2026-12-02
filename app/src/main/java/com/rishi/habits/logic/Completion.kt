package com.rishi.habits.logic

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

// All-time done vs live counts. percent is floored, 0 when live = 0.
data class Completion(val done: Int, val live: Int) {
    val percent: Int get() = if (live == 0) 0 else done * 100 / live
}

// First day a habit counts: created day in the zone or the earliest done day. Shared by Today, History, repository.
fun firstDayOf(createdAtMillis: Long, doneDates: Collection<LocalDate>, zone: ZoneId): LocalDate =
    (doneDates + Instant.ofEpochMilli(createdAtMillis).atZone(zone).toLocalDate()).min()

// Created after Monday: the first week is partial. It adds nothing to the streak and no shortfall to the %.
fun isPartialFirstWeek(firstDay: LocalDate): Boolean = firstDay.dayOfWeek != DayOfWeek.MONDAY

fun completion(
    freqType: FreqType,
    freqDays: Int,
    doneDates: Set<LocalDate>,
    firstDay: LocalDate,
    today: LocalDate,
): Completion {
    var done = 0
    var live = 0
    when (freqType) {
        FreqType.DAILY, FreqType.WEEKDAYS -> {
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
        }
        FreqType.X_PER_WEEK -> {
            val counted = doneDates.filter { !it.isBefore(firstDay) && !it.isAfter(today) }
            val byWeek = counted.groupingBy { weekStart(it) }.eachCount()
            val firstWeek = weekStart(firstDay)
            val thisWeek = weekStart(today)
            var week = firstWeek
            while (!week.isAfter(thisWeek)) {
                val n = byWeek[week] ?: 0
                done += n
                live += if (week == thisWeek) n else {
                    maxOf(n, if (week == firstWeek && isPartialFirstWeek(firstDay)) 0 else freqDays)
                }
                week = week.plusWeeks(1)
            }
        }
    }
    return Completion(done, live)
}

private fun weekStart(date: LocalDate): LocalDate =
    date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
