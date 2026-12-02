package com.rishi.habits.data

import java.time.DayOfWeek

enum class ThemeMode { SYSTEM, LIGHT, DARK }

// rolloverHour 0..4: the habit day ends at that hour (0 = midnight). weekStart: Monday or Sunday.
data class AppSettings(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val weekStart: DayOfWeek = DayOfWeek.MONDAY,
    val rolloverHour: Int = 0,
    val haptics: Boolean = true,
)
