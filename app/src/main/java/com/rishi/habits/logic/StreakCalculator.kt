package com.rishi.habits.logic

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

data class Streak(val current: Int, val best: Int)

object StreakCalculator {

    /**
     * daily: unit is a day. weekdays: unit is a scheduled day (freqDays = bitmask).
     * x_per_week: unit is a Monday-start week with at least freqDays done days.
     * firstDay (optional): x_per_week partial first week (created after Monday) is skipped, never breaks.
     * The unit holding today never breaks the streak while it is not met yet.
     */
    fun calculate(
        freqType: FreqType,
        freqDays: Int,
        doneDates: Collection<LocalDate>,
        today: LocalDate,
        firstDay: LocalDate? = null,
    ): Streak {
        if (freqType == FreqType.X_PER_WEEK) {
            require(freqDays in 1..7) { "freqDays must be 1..7, was $freqDays" }
        }
        val done = doneDates.filter { !it.isAfter(today) }.toSet()
        if (done.isEmpty()) return Streak(0, 0)
        val first = done.min()
        return when (freqType) {
            FreqType.DAILY -> countRuns(daysBetween(first, today), today) { it in done }
            FreqType.WEEKDAYS -> countRuns(
                daysBetween(first, today).filter { isScheduled(freqDays, it) },
                today,
            ) { it in done }
            FreqType.X_PER_WEEK -> {
                val doneByWeek = done.groupingBy { weekStart(it) }.eachCount()
                val partialWeek = firstDay?.takeIf { isPartialFirstWeek(it) }?.let { weekStart(it) }
                val weeks = generateSequence(weekStart(first)) { it.plusWeeks(1) }
                    .takeWhile { !it.isAfter(today) }.filter { it != partialWeek }.toList()
                countRuns(weeks, weekStart(today)) { (doneByWeek[it] ?: 0) >= freqDays }
            }
        }
    }

    // Units in date order. An unmet currentUnit (today or this week) does not reset the run.
    private fun countRuns(
        units: List<LocalDate>,
        currentUnit: LocalDate,
        met: (LocalDate) -> Boolean,
    ): Streak {
        var run = 0
        var best = 0
        units.forEach { unit ->
            when {
                met(unit) -> run++
                unit != currentUnit -> run = 0
            }
            best = maxOf(best, run)
        }
        return Streak(run, best)
    }

    private fun daysBetween(from: LocalDate, to: LocalDate): List<LocalDate> =
        generateSequence(from) { it.plusDays(1) }.takeWhile { !it.isAfter(to) }.toList()

    private fun weekStart(date: LocalDate): LocalDate =
        date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
}
