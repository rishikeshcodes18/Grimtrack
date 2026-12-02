package com.rishi.habits.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek.FRIDAY
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.WEDNESDAY
import java.time.LocalDate

class StreakCalculatorTest {

    // Wednesday. Monday of this week is 2026-11-30.
    private val today = LocalDate.of(2026, 12, 2)
    private val monday = LocalDate.of(2026, 11, 30)
    private val monWedFri = weekdayMask(MONDAY, WEDNESDAY, FRIDAY)

    private fun daysBack(vararg n: Long) = n.map { today.minusDays(it) }.toSet()
    private fun daily(done: Set<LocalDate>) = StreakCalculator.calculate(FreqType.DAILY, 0, done, today)
    private fun weekdays(done: Set<LocalDate>) =
        StreakCalculator.calculate(FreqType.WEEKDAYS, monWedFri, done, today)
    private fun perWeek(x: Int, done: Set<LocalDate>) =
        StreakCalculator.calculate(FreqType.X_PER_WEEK, x, done, today)

    @Test
    fun noLogs_currentAndBestZero() {
        assertEquals(Streak(0, 0), daily(emptySet()))
        assertEquals(Streak(0, 0), weekdays(emptySet()))
        assertEquals(Streak(0, 0), perWeek(3, emptySet()))
    }

    @Test
    fun daily_sevenDaysEndingToday_currentSeven() {
        assertEquals(Streak(7, 7), daily(daysBack(0, 1, 2, 3, 4, 5, 6)))
    }

    @Test
    fun daily_todayNotDoneYet_keepsStreakFromYesterday() {
        assertEquals(Streak(3, 3), daily(daysBack(1, 2, 3)))
    }

    @Test
    fun daily_missedYesterdayAndToday_currentZero() {
        assertEquals(Streak(0, 3), daily(daysBack(2, 3, 4)))
    }

    @Test
    fun daily_gap_bestKeepsLongerOldRun() {
        assertEquals(Streak(2, 5), daily(daysBack(0, 1, 3, 4, 5, 6, 7)))
    }

    @Test
    fun daily_duplicateDates_countedOnce() {
        val done = listOf(today, today, today.minusDays(1), LocalDate.of(2026, 12, 1))
        assertEquals(Streak(2, 2), StreakCalculator.calculate(FreqType.DAILY, 0, done, today))
    }

    @Test
    fun daily_futureDates_ignored() {
        assertEquals(Streak(2, 2), daily(daysBack(0, 1) + setOf(today.plusDays(1), today.plusDays(2))))
    }

    @Test
    fun weekdays_unscheduledDaysDoNotBreak() {
        // Fri two weeks ago, Mon/Wed/Fri last week, Mon and Wed (today) this week = 6
        val done = setOf(
            monday.minusDays(10), // Fri two weeks ago
            monday.minusDays(7), monday.minusDays(5), monday.minusDays(3),
            monday, today,
        )
        assertEquals(Streak(6, 6), weekdays(done))
    }

    @Test
    fun weekdays_missedScheduledDay_breaksCurrent() {
        // Last Friday missed
        val done = setOf(monday.minusDays(7), monday.minusDays(5), monday, today)
        assertEquals(Streak(2, 2), weekdays(done))
    }

    @Test
    fun weekdays_doneOnUnscheduledDay_ignored() {
        // Tuesday done, Monday missed: Tuesday does not save it
        val done = setOf(monday.minusDays(3), monday.plusDays(1))
        assertEquals(Streak(0, 1), weekdays(done))
    }

    @Test
    fun weekdays_todayUnscheduled_keepsStreak() {
        val tuesday = monday.plusDays(1)
        val done = setOf(monday.minusDays(5), monday.minusDays(3), monday)
        assertEquals(
            Streak(3, 3),
            StreakCalculator.calculate(FreqType.WEEKDAYS, monWedFri, done, tuesday),
        )
    }

    @Test
    fun weekdays_todayUnscheduled_missedLastScheduledDay_breaksCurrent() {
        val tuesday = monday.plusDays(1)
        val done = setOf(monday.minusDays(5), monday.minusDays(3))
        assertEquals(
            Streak(0, 2),
            StreakCalculator.calculate(FreqType.WEEKDAYS, monWedFri, done, tuesday),
        )
    }

    @Test
    fun weekdays_todayScheduledNotDoneYet_keepsStreak() {
        // Last Fri and Mon done, today (Wed, scheduled) not done yet
        val done = setOf(monday.minusDays(3), monday)
        assertEquals(Streak(2, 2), weekdays(done))
    }

    @Test
    fun xPerWeek_freqDaysOutOfRange_throws() {
        assertThrows(IllegalArgumentException::class.java) { perWeek(0, setOf(today)) }
        assertThrows(IllegalArgumentException::class.java) { perWeek(8, setOf(today)) }
    }

    @Test
    fun xPerWeek_freqDaysOutOfRange_noLogs_throws() {
        assertThrows(IllegalArgumentException::class.java) { perWeek(0, emptySet()) }
    }

    @Test
    fun xPerWeek_threeWeeksMeetingTarget_currentThree() {
        val done = setOf(
            monday.minusDays(14), monday.minusDays(13),
            monday.minusDays(7), monday.minusDays(1),
            monday, monday.plusDays(1),
        )
        assertEquals(Streak(3, 3), perWeek(2, done))
    }

    @Test
    fun xPerWeek_currentWeekNotMetYet_doesNotBreak() {
        val done = setOf(
            monday.minusDays(14), monday.minusDays(13),
            monday.minusDays(7), monday.minusDays(1),
            monday,
        )
        assertEquals(Streak(2, 2), perWeek(2, done))
    }

    @Test
    fun xPerWeek_pastWeekBelowTarget_breaksCurrent() {
        // Two weeks ago met, last week only one, this week met
        val done = setOf(
            monday.minusDays(14), monday.minusDays(13),
            monday.minusDays(7),
            monday, today,
        )
        assertEquals(Streak(1, 1), perWeek(2, done))
    }

    @Test
    fun xPerWeek_acrossYearBoundary_countsBothWeeks() {
        // Weeks start Mon 2026-12-28 and Mon 2027-01-04
        val done = setOf(
            LocalDate.of(2026, 12, 28), LocalDate.of(2027, 1, 1),
            LocalDate.of(2027, 1, 4), LocalDate.of(2027, 1, 5),
        )
        val streak = StreakCalculator.calculate(FreqType.X_PER_WEEK, 2, done, LocalDate.of(2027, 1, 6))
        assertEquals(Streak(2, 2), streak)
    }

    @Test
    fun best_neverLessThanCurrent() {
        val cases = listOf(
            daily(daysBack(0, 1, 2)),
            daily(daysBack(0, 2, 3, 4, 5)),
            weekdays(setOf(monday, today)),
            perWeek(1, setOf(today, monday.minusDays(7))),
        )
        cases.forEach { assertTrue("$it", it.best >= it.current) }
    }

    // First-week rule: a habit created after Monday has a partial first week. It adds nothing
    // and never breaks the streak, even with ticks. A habit created on Monday has a full first week.
    private fun d(day: Int) = LocalDate.of(2026, 12, day)
    private fun days(vararg n: Int) = n.map { d(it) }.toSet()
    private fun perWeekFrom(now: LocalDate, done: Set<LocalDate>, firstDay: LocalDate?) =
        StreakCalculator.calculate(FreqType.X_PER_WEEK, 3, done, now, firstDay)

    @Test
    fun perWeek_createdSunday_oneTick_partialWeekAddsNothing() {
        assertEquals(Streak(0, 0), perWeekFrom(d(14), days(13), d(13)))
        // No firstDay (old callers): normal rule, one tick of 3 is a short week.
        assertEquals(0, perWeekFrom(d(14), days(13), null).current)
    }

    @Test
    fun perWeek_createdWednesday_partialWeekWithThreeTicks_addsNothing() {
        assertEquals(Streak(0, 0), perWeekFrom(d(14), days(9, 10, 11), d(9)))
    }

    @Test
    fun perWeek_createdWednesday_partialWeekTicks_thenMetWeek_isOne() {
        assertEquals(Streak(1, 1), perWeekFrom(d(21), days(10, 14, 15, 16), d(9)))
    }

    @Test
    fun perWeek_createdWednesday_noTickFirstWeek_notAdded_notBroken() {
        assertEquals(Streak(1, 1), perWeekFrom(d(21), days(14, 15, 16), d(9)))
    }

    @Test
    fun perWeek_createdWednesday_shortPartialWeek_neverBreaks() {
        // Second week met, third week met: partial week with 1 tick does not stop the run.
        assertEquals(Streak(2, 2), perWeekFrom(d(28), days(10, 14, 15, 16, 21, 22, 23), d(9)))
    }

    @Test
    fun perWeek_createdMonday_fullFirstWeek_metAddsOne() {
        assertEquals(Streak(1, 1), perWeekFrom(d(14), days(7, 8, 9), d(7)))
    }

    @Test
    fun perWeek_createdMonday_shortFirstWeek_breaks() {
        assertEquals(Streak(1, 1), perWeekFrom(d(21), days(7, 14, 15, 16), d(7)))
    }

    @Test
    fun perWeek_secondWeekShort_breaks() {
        // Partial week ignored, then a short full week breaks: nothing ever counted.
        assertEquals(Streak(0, 0), perWeekFrom(d(21), days(10, 14), d(9)))
    }

    @Test
    fun perWeek_currentWeekIsPartialFirstWeek_isZero() {
        assertEquals(Streak(0, 0), perWeekFrom(d(11), days(9, 10, 11), d(9)))
    }

    @Test
    fun daily_firstDayIgnored() {
        val done = days(1, 2, 3)
        assertEquals(
            StreakCalculator.calculate(FreqType.DAILY, 0, done, d(4)),
            StreakCalculator.calculate(FreqType.DAILY, 0, done, d(4), d(1)),
        )
    }
}
