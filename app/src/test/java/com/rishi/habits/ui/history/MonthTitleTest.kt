package com.rishi.habits.ui.history

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.YearMonth
import java.util.Locale

class MonthTitleTest {

    @Test
    fun formatMonthTitle_english() {
        assertEquals("December 2026", formatMonthTitle(YearMonth.of(2026, 12), Locale.UK))
    }

    @Test
    fun formatMonthShort_sentenceCase() {
        assertEquals("Dec 2026", formatMonthShort(YearMonth.of(2026, 12), Locale.UK))
    }
}
