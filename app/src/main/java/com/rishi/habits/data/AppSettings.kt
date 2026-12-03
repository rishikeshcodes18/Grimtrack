package com.rishi.habits.data

import java.time.DayOfWeek

enum class ThemeMode { SYSTEM, LIGHT, DARK }

// rolloverHour 0..4: the habit day ends at that hour (0 = midnight). weekStart: Monday or Sunday.
// reminderMinutes: minutes after midnight in 5-min steps. notifAsked: the permission was asked once.
data class AppSettings(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val weekStart: DayOfWeek = DayOfWeek.MONDAY,
    val rolloverHour: Int = 0,
    val haptics: Boolean = true,
    val reminderOn: Boolean = true,
    val reminderMinutes: Int = 20 * 60,
    val notifAsked: Boolean = false,
)
