package com.rishi.habits.logic

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.SATURDAY
import java.time.DayOfWeek.SUNDAY

class WeekDaysTest {

    @Test
    fun monday_isMonToSun() {
        assertEquals(DayOfWeek.entries.toList(), weekDays(MONDAY))
    }

    @Test
    fun sunday_isSunToSat() {
        assertEquals(SUNDAY, weekDays(SUNDAY).first())
        assertEquals(SATURDAY, weekDays(SUNDAY).last())
        assertEquals(7, weekDays(SUNDAY).toSet().size)
    }
}
