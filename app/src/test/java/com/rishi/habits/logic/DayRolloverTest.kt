package com.rishi.habits.logic

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class DayRolloverTest {

    private val utc = ZoneId.of("UTC")

    private fun at(y: Int, m: Int, d: Int, h: Int, min: Int, zone: ZoneId = utc) =
        LocalDate.of(y, m, d).atTime(h, min).atZone(zone).toInstant()

    @Test
    fun rollover0_0030_isSameDay() {
        assertEquals(LocalDate.of(2026, 12, 2), habitDay(at(2026, 12, 2, 0, 30), utc, 0))
    }

    @Test
    fun rollover1_0030_isYesterday() {
        assertEquals(LocalDate.of(2026, 12, 1), habitDay(at(2026, 12, 2, 0, 30), utc, 1))
    }

    @Test
    fun rollover1_0100_isToday() {
        assertEquals(LocalDate.of(2026, 12, 2), habitDay(at(2026, 12, 2, 1, 0), utc, 1))
    }

    @Test
    fun rollover2_acrossMonthAndYearEnd() {
        assertEquals(LocalDate.of(2026, 12, 31), habitDay(at(2027, 1, 1, 1, 30), utc, 2))
    }

    @Test
    fun dstSpringForward_zoneWithGap_noCrash() {
        // Europe/Berlin 2026-03-29: 02:00 -> 03:00. 03:30 local minus 4h lands on the 28th.
        val berlin = ZoneId.of("Europe/Berlin")
        assertEquals(LocalDate.of(2026, 3, 28), habitDay(at(2026, 3, 29, 3, 30, berlin), berlin, 4))
        assertEquals(LocalDate.of(2026, 3, 29), habitDay(at(2026, 3, 29, 4, 30, berlin), berlin, 4))
    }
}
