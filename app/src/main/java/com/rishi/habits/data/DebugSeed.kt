package com.rishi.habits.data

import com.rishi.habits.logic.FreqType

// Debug builds only: test data until the Add screen exists (M2). Remove then.
suspend fun seedIfEmpty(repository: HabitRepository) {
    // Count all habits, so an all-archived DB is not reseeded.
    if (repository.countHabits() > 0) return
    listOf("Read 20 pages", "Walk 30 min", "Stretch").forEach { name ->
        repository.addHabit(
            HabitEntity(
                name = name,
                icon = "",
                color = 0,
                freqType = FreqType.DAILY.dbValue,
                freqDays = 0,
                reminderTime = null,
                createdAt = 0L,
                updatedAt = 0L,
            )
        )
    }
}
