package com.rishi.habits.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class FreqTypeTest {

    // 2026-11-30 is a Monday
    private val monday = LocalDate.of(2026, 11, 30)

    @Test
    fun weekdayMask_monWedFri_isScheduledOnlyThoseDays() {
        val mask = weekdayMask(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)
        assertEquals(1 or 4 or 16, mask)
        val scheduled = (0L..6L).map { isScheduled(mask, monday.plusDays(it)) }
        assertEquals(listOf(true, false, true, false, true, false, false), scheduled)
    }

    @Test
    fun weekdayMask_zero_isNeverScheduled() {
        (0L..6L).forEach { assertFalse(isScheduled(0, monday.plusDays(it))) }
    }

    @Test
    fun fromDb_mapsContractValues() {
        assertEquals(FreqType.DAILY, FreqType.fromDb("daily"))
        assertEquals(FreqType.WEEKDAYS, FreqType.fromDb("weekdays"))
        assertEquals(FreqType.X_PER_WEEK, FreqType.fromDb("x_per_week"))
        assertTrue(FreqType.entries.all { FreqType.fromDb(it.dbValue) == it })
    }

    @Test
    fun fromDb_unknownValue_throwsIllegalState() {
        val e = assertThrows(IllegalStateException::class.java) { FreqType.fromDb("monthly") }
        assertTrue(e.message!!.contains("Unknown freq_type"))
    }

    @Test
    fun isDueOn_daily_everyDay() {
        (0L..6L).forEach { assertTrue(isDueOn(FreqType.DAILY, 0, monday.plusDays(it))) }
    }

    @Test
    fun isDueOn_weekdaysMonWed_onlyMonAndWed() {
        val mask = weekdayMask(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY)
        val due = (0L..6L).map { isDueOn(FreqType.WEEKDAYS, mask, monday.plusDays(it)) }
        assertEquals(listOf(true, false, true, false, false, false, false), due)
    }

    @Test
    fun isDueOn_xPerWeek_everyDay() {
        (0L..6L).forEach { assertTrue(isDueOn(FreqType.X_PER_WEEK, 3, monday.plusDays(it))) }
    }
}
