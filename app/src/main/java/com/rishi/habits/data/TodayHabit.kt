package com.rishi.habits.data

import java.time.LocalDate

// One row on the Today screen. doneDates: every done day of this habit.
data class TodayHabit(val habit: HabitEntity, val done: Boolean, val doneDates: Set<LocalDate> = emptySet())
