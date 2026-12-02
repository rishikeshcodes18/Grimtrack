package com.rishi.habits.logic

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

// One calendar cell. inRange = firstDay..today. scheduled = due that day.
data class CalendarDay(
    val date: LocalDate,
    val done: Boolean,
    val isToday: Boolean,
    val inRange: Boolean,
    val scheduled: Boolean,
)

// Weeks start on weekStart (Monday by default). null = blank cell before day 1 or after the last day.
fun monthGrid(month: YearMonth, weekStart: DayOfWeek = DayOfWeek.MONDAY): List<LocalDate?> {
    val leading = (month.atDay(1).dayOfWeek.value - weekStart.value + 7) % 7
    val days = (1..month.lengthOfMonth()).map { month.atDay(it) }
    val trailing = (7 - (leading + days.size) % 7) % 7
    return List(leading) { null } + days + List(trailing) { null }
}

fun calendarDays(
    month: YearMonth,
    doneDates: Set<LocalDate>,
    freqType: FreqType,
    freqDays: Int,
    firstDay: LocalDate,
    today: LocalDate,
    weekStart: DayOfWeek = DayOfWeek.MONDAY,
): List<CalendarDay?> = monthGrid(month, weekStart).map { date ->
    date?.let {
        CalendarDay(
            date = it,
            done = it in doneDates,
            isToday = it == today,
            inRange = !it.isBefore(firstDay) && !it.isAfter(today),
            scheduled = isDueOn(freqType, freqDays, it),
        )
    }
}
