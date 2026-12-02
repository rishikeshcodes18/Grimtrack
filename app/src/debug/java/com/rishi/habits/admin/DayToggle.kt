package com.rishi.habits.admin

import com.rishi.habits.data.HabitRepository
import java.time.LocalDate

// Marks or unmarks one habit day through the repository (updated_at from the clock, synced = 0).
// No schedule check, so a day a habit is not scheduled on stores a log too. Future days are refused.
class DayToggle(private val repository: HabitRepository, private val today: () -> LocalDate) {
    private val inFlight = HashSet<Pair<Long, LocalDate>>()

    suspend fun toggle(habitId: Long, date: LocalDate, done: Boolean): Boolean {
        if (!canToggle(date, today())) return false
        val key = habitId to date
        if (!inFlight.add(key)) return false
        try {
            if (done) repository.undoDone(habitId, date) else repository.markDone(habitId, date)
        } finally {
            inFlight.remove(key)
        }
        return true
    }
}
