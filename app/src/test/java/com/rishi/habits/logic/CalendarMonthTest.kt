package com.rishi.habits.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.SUNDAY
import java.time.DayOfWeek.WEDNESDAY
import java.time.LocalDate
import java.time.YearMonth

class CalendarMonthTest {

    // Tue 1 Dec 2026
    private val today = LocalDate.of(2026, 12, 1)
    private val december = YearMonth.of(2026, 12)

    private fun days(
        month: YearMonth = december,
        done: Set<LocalDate> = emptySet(),
        freqType: FreqType = FreqType.DAILY,
        freqDays: Int = 0,
        firstDay: LocalDate = LocalDate.of(2026, 10, 1),
    ) = calendarDays(month, done, freqType, freqDays, firstDay, today)

    @Test
    fun monthGrid_dec2026_oneLeadingBlankThen31Days() {
        val grid = monthGrid(december)
        assertNull(grid[0])
        assertEquals(today, grid[1])
        assertEquals(31, grid.count { it != null })
        assertEquals(0, grid.size % 7)
    }

    @Test
    fun monthGrid_feb2027_startsMonday_exactlyFourWeeks() {
        val grid = monthGrid(YearMonth.of(2027, 2))
        assertEquals(28, grid.size)
        assertTrue(grid.none { it == null })
        assertEquals(LocalDate.of(2027, 2, 1), grid[0])
    }

    @Test
    fun monthGrid_trailingBlanksCompleteLastWeek() {
        val grid = monthGrid(december)
        assertEquals(35, grid.size)
        assertEquals(listOf(null, null, null), grid.takeLast(3))
        assertEquals(LocalDate.of(2026, 12, 31), grid[31])
    }

    @Test
    fun calendarDays_doneAndTodayFlags() {
        val done = setOf(LocalDate.of(2026, 11, 30), today)
        val list = days(month = YearMonth.of(2026, 11), done = done).filterNotNull() +
            days(done = done).filterNotNull()
        assertEquals(done, list.filter { it.done }.map { it.date }.toSet())
        assertEquals(listOf(today), list.filter { it.isToday }.map { it.date })
    }

    @Test
    fun calendarDays_futureAndBeforeFirstDay_notInRange() {
        val firstDay = LocalDate.of(2026, 11, 10)
        val nov = days(month = YearMonth.of(2026, 11), firstDay = firstDay).filterNotNull().associateBy { it.date }
        assertFalse(nov.getValue(LocalDate.of(2026, 11, 9)).inRange)
        assertTrue(nov.getValue(firstDay).inRange)
        assertTrue(nov.getValue(LocalDate.of(2026, 11, 30)).inRange)
        val dec = days(firstDay = firstDay).filterNotNull().associateBy { it.date }
        assertTrue(dec.getValue(today).inRange)
        assertFalse(dec.getValue(LocalDate.of(2026, 12, 2)).inRange)
    }

    @Test
    fun calendarDays_weekdaysHabit_unscheduledDayFlagged() {
        val list = days(
            month = YearMonth.of(2026, 11),
            freqType = FreqType.WEEKDAYS,
            freqDays = weekdayMask(MONDAY, WEDNESDAY),
        ).filterNotNull().associateBy { it.date }
        assertTrue(list.getValue(LocalDate.of(2026, 11, 30)).scheduled)
        assertFalse(list.getValue(LocalDate.of(2026, 11, 24)).scheduled)
    }

    @Test
    fun sundayStart_dec2026_leadingTwo() {
        val grid = monthGrid(december, SUNDAY)
        assertNull(grid[0])
        assertNull(grid[1])
        assertEquals(LocalDate.of(2026, 12, 1), grid[2])
        assertEquals(0, grid.size % 7)
    }

    @Test
    fun sundayStart_monthStartingSunday_noLeading() {
        // 1 Nov 2026 is a Sunday.
        val grid = monthGrid(YearMonth.of(2026, 11), SUNDAY)
        assertEquals(LocalDate.of(2026, 11, 1), grid[0])
    }

    @Test
    fun mondayStart_monthStartingSunday_sixLeading() {
        val grid = monthGrid(YearMonth.of(2026, 11))
        assertEquals(6, grid.indexOfFirst { it != null })
    }

    @Test
    fun sundayStart_sizesStayMultipleOfSeven() {
        for (m in 1..12) {
            val size = monthGrid(YearMonth.of(2026, m), SUNDAY).size
            assertTrue(size == 28 || size == 35 || size == 42)
        }
    }

    @Test
    fun calendarDays_sundayStart_sameShiftAsGrid() {
        val days = calendarDays(december, emptySet(), FreqType.DAILY, 0, LocalDate.of(2026, 10, 1), today, SUNDAY)
        assertNull(days[1])
        assertEquals(LocalDate.of(2026, 12, 1), days[2]?.date)
    }
}
