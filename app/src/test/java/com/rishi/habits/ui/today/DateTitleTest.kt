package com.rishi.habits.ui.today

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.util.Locale

class DateTitleTest {

    @Test
    fun formatTodayTitle_tuesday1Dec2026_isTue1Dec() {
        assertEquals("Tue 1 Dec", formatTodayTitle(LocalDate.of(2026, 12, 1), Locale.UK))
    }

    @Test
    fun formatTodayTitle_singleDigitDay_noLeadingZero() {
        assertEquals("Wed 2 Dec", formatTodayTitle(LocalDate.of(2026, 12, 2), Locale.UK))
    }
}
