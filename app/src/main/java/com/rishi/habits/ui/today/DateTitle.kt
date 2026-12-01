package com.rishi.habits.ui.today

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

// Today title, like "Tue 1 Dec".
fun formatTodayTitle(date: LocalDate, locale: Locale): String =
    date.format(DateTimeFormatter.ofPattern("EEE d MMM", locale))
