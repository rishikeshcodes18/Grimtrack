package com.rishi.habits.logic

import java.time.LocalDate
import java.time.YearMonth

// OFF = unscheduled day of a Some days habit (drawn as X). EMPTY = nothing drawn.
enum class HeatCell { DONE, DUE, FUTURE, OFF, EMPTY }

// Today's whole month, Mon-first, 28/35/42 cells. firstDay = created day or earliest done.
fun heatmap(
    freqType: FreqType,
    freqDays: Int,
    doneDates: Set<LocalDate>,
    firstDay: LocalDate,
    today: LocalDate,
): List<HeatCell> = monthGrid(YearMonth.from(today)).map { date ->
    when {
        date == null -> HeatCell.EMPTY
        date in doneDates -> HeatCell.DONE
        date.isBefore(firstDay) -> HeatCell.EMPTY
        freqType == FreqType.WEEKDAYS && !isDueOn(freqType, freqDays, date) -> HeatCell.OFF
        date.isAfter(today) -> HeatCell.FUTURE
        else -> HeatCell.DUE
    }
}
