package com.rishi.habits.data

import java.time.LocalDate

// A habit with the dates it was done (DONE logs only).
data class HabitHistory(val habit: HabitEntity, val doneDates: Set<LocalDate>)
