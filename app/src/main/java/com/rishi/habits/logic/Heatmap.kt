package com.rishi.habits.logic

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

// OFF = unscheduled day of a Some days habit (drawn as X). BEFORE = before the 1st or the habit's first day (small dot).
// EMPTY = after the month's last day, nothing drawn.
enum class HeatCell { DONE, DUE, FUTURE, OFF, BEFORE, EMPTY }

// Today's whole month, weeks start on weekStart, 28/35/42 cells. firstDay = created day or earliest done.
fun heatmap(
    freqType: FreqType,
    freqDays: Int,
    doneDates: Set<LocalDate>,
    firstDay: LocalDate,
    today: LocalDate,
    weekStart: DayOfWeek = DayOfWeek.MONDAY,
): List<HeatCell> {
    val grid = monthGrid(YearMonth.from(today), weekStart)
    val leading = grid.indexOfFirst { it != null }
    return grid.mapIndexed { index, date ->
        when {
            date == null -> if (index < leading) HeatCell.BEFORE else HeatCell.EMPTY
            date in doneDates -> HeatCell.DONE
            date.isBefore(firstDay) -> HeatCell.BEFORE
            !isDueOn(freqType, freqDays, date) -> HeatCell.OFF
            date.isAfter(today) -> HeatCell.FUTURE
            else -> HeatCell.DUE
        }
    }
}
