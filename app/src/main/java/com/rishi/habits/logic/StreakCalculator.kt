package com.rishi.habits.logic

import java.time.LocalDate

data class Streak(val current: Int, val best: Int)

object StreakCalculator {

    /**
     * daily: unit is a day. weekdays: unit is a scheduled day (freqDays = bitmask).
     * The unit holding today never breaks the streak while it is not met yet.
     */
    fun calculate(
        freqType: FreqType,
        freqDays: Int,
        doneDates: Collection<LocalDate>,
        today: LocalDate,
    ): Streak {
        val done = doneDates.filter { !it.isAfter(today) }.toSet()
        if (done.isEmpty()) return Streak(0, 0)
        val first = done.min()
        return when (freqType) {
            FreqType.DAILY -> countRuns(daysBetween(first, today), today) { it in done }
            FreqType.WEEKDAYS -> countRuns(
                daysBetween(first, today).filter { isScheduled(freqDays, it) },
                today,
            ) { it in done }
        }
    }

    // Units in date order. An unmet currentUnit (today) does not reset the run.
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
}
