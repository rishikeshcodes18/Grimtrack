package com.rishi.habits.logic

import com.rishi.habits.logic.HeatCell.BEFORE
import com.rishi.habits.logic.HeatCell.DONE
import com.rishi.habits.logic.HeatCell.DUE
import com.rishi.habits.logic.HeatCell.EMPTY
import com.rishi.habits.logic.HeatCell.FUTURE
import com.rishi.habits.logic.HeatCell.OFF
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek.FRIDAY
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.SUNDAY
import java.time.DayOfWeek.WEDNESDAY
import java.time.LocalDate

class HeatmapTest {

    // Dec 2026: Dec 1 = Tue, 35 cells, index 0 blank, Dec d = index d, 32..34 blank.
    private val longAgo = LocalDate.of(2026, 1, 1)
    private val dec15 = LocalDate.of(2026, 12, 15)
    private val monWedFri = weekdayMask(MONDAY, WEDNESDAY, FRIDAY)
    private val offIndexes = listOf(1, 3, 5, 6, 8, 10, 12, 13, 15, 17, 19, 20, 22, 24, 26, 27, 29, 31)

    private fun dec(day: Int) = LocalDate.of(2026, 12, day)

    private fun daily(done: Set<LocalDate> = emptySet(), firstDay: LocalDate = longAgo, today: LocalDate = dec15) =
        heatmap(FreqType.DAILY, 0, done, firstDay, today)

    private fun someDays(done: Set<LocalDate> = emptySet(), firstDay: LocalDate = longAgo, today: LocalDate = dec15) =
        heatmap(FreqType.WEEKDAYS, monWedFri, done, firstDay, today)

    @Test
    fun decemberGrid_35cells_mondayFirst_dotBeforeFirst_blankAfterLast() {
        val cells = daily(today = dec(1))
        assertEquals(35, cells.size)
        assertEquals(BEFORE, cells[0])
        (32..34).forEach { assertEquals("index $it", EMPTY, cells[it]) }
        assertEquals(DUE, cells[1])
    }

    @Test
    fun dots_onlyBeforeFirstOfMonthOrFirstDay_neverAfterMonthEnd() {
        val cells = daily(firstDay = dec(10))
        assertEquals(10, cells.count { it == BEFORE })
        assertEquals(3, cells.count { it == EMPTY })
        assertTrue(cells.take(10).all { it == BEFORE })
        assertTrue(cells.takeLast(3).all { it == EMPTY })
    }

    @Test
    fun sixWeekMonth_42cells() {
        val aug1 = LocalDate.of(2026, 8, 1)
        val cells = heatmap(FreqType.DAILY, 0, setOf(aug1), longAgo, LocalDate.of(2026, 8, 10))
        assertEquals(42, cells.size)
        assertEquals(DONE, cells[5])
        (0..4).forEach { assertEquals("index $it", BEFORE, cells[it]) }
        // Aug 31 2026 = Mon, first cell of the 6th row; rest of that row blank.
        assertEquals(FUTURE, cells[35])
        (36..41).forEach { assertEquals("index $it", EMPTY, cells[it]) }
    }

    @Test
    fun fourWeekMonth_28cells() {
        val feb1 = LocalDate.of(2027, 2, 1)
        val cells = heatmap(FreqType.DAILY, 0, setOf(feb1), longAgo, LocalDate.of(2027, 2, 10))
        assertEquals(28, cells.size)
        assertEquals(DONE, cells[0])
        // Feb 28 2027 = Sun, the last cell; no blanks at all.
        assertEquals(FUTURE, cells[27])
        assertTrue(EMPTY !in cells)
    }

    @Test
    fun daily_pastNotDoneDue_todayDue_futureFuture() {
        val cells = daily()
        (1..15).forEach { assertEquals("index $it", DUE, cells[it]) }
        (16..31).forEach { assertEquals("index $it", FUTURE, cells[it]) }
    }

    @Test
    fun doneDays_areDone() {
        val cells = daily((9..15).map { dec(it) }.toSet())
        (9..15).forEach { assertEquals("index $it", DONE, cells[it]) }
        assertEquals(7, cells.count { it == DONE })
    }

    @Test
    fun someDays_everyUnscheduledDayIsOff_includingFuture() {
        val cells = someDays()
        offIndexes.forEach { assertEquals("index $it", OFF, cells[it]) }
        assertEquals(18, cells.count { it == OFF })
        listOf(16, 18, 21).forEach { assertEquals("index $it", FUTURE, cells[it]) }
        listOf(2, 4).forEach { assertEquals("index $it", DUE, cells[it]) }
    }

    @Test
    fun someDays_doneOnUnscheduledDay_showsDone() {
        val cells = someDays(setOf(dec(8)))
        assertEquals(DONE, cells[8])
    }

    @Test
    fun beforeFirstDay_empty_evenIfUnscheduled() {
        val cells = someDays(firstDay = dec(10))
        (1..9).forEach { assertEquals("index $it", BEFORE, cells[it]) }
        assertEquals(OFF, cells[10])
        assertEquals(DUE, cells[11])
    }

    @Test
    fun firstOfMonth_previousMonthNotShown() {
        val cells = daily(setOf(dec(31)), today = LocalDate.of(2027, 1, 1))
        assertTrue(DONE !in cells)
        assertEquals(DUE, cells[4])
    }

    @Test
    fun sundayStart_offAndBeforeCellsShiftWithGrid() {
        // Dec 2026 Sunday-first: Dec 1 (Tue) = index 2. Two leading cells are BEFORE.
        val cells = heatmap(FreqType.DAILY, 0, setOf(dec(1)), longAgo, dec15, SUNDAY)
        assertEquals(listOf(BEFORE, BEFORE), cells.take(2))
        assertEquals(DONE, cells[2])
        assertEquals(DUE, cells[3])
        val someDays = heatmap(FreqType.WEEKDAYS, monWedFri, emptySet(), longAgo, dec15, SUNDAY)
        // Sun Dec 6 = index 7 is OFF, Mon Dec 7 = index 8 is DUE.
        assertEquals(OFF, someDays[7])
        assertEquals(DUE, someDays[8])
    }
}
