package com.rishi.habits.ui.history

import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

// Calendar header, like "December 2026".
fun formatMonthTitle(month: YearMonth, locale: Locale): String =
    month.format(DateTimeFormatter.ofPattern("MMMM yyyy", locale))
