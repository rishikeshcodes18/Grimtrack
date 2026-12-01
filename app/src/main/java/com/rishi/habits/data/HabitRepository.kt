package com.rishi.habits.data

import com.rishi.habits.logic.FreqType
import com.rishi.habits.logic.Streak
import com.rishi.habits.logic.StreakCalculator
import com.rishi.habits.logic.isDueOn
import com.rishi.habits.provider.HabitContract.Status
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate

// Every write sets updated_at = clock() and synced = false.
class HabitRepository(
    private val dao: HabitDao,
    private val clock: () -> Long = System::currentTimeMillis,
) {

    fun observeActiveHabits(): Flow<List<HabitEntity>> = dao.observeActiveHabits()

    // Active habits due that day, or already done that day, with their done state.
    fun observeToday(date: LocalDate): Flow<List<TodayHabit>> =
        combine(dao.observeActiveHabits(), dao.observeDoneLogsForDate(date.toEpochDay())) { habits, logs ->
            val doneIds = logs.map { it.habitId }.toSet()
            habits
                .filter { it.id in doneIds || isDueOn(FreqType.fromDb(it.freqType), it.freqDays, date) }
                .map { TodayHabit(it, it.id in doneIds) }
        }

    // Null when the habit does not exist (unknown id or deleted).
    fun observeHistory(habitId: Long): Flow<HabitHistory?> =
        combine(dao.observeHabitById(habitId), dao.observeLogsForHabit(habitId)) { habit, logs ->
            habit?.let {
                HabitHistory(
                    it,
                    logs.filter { log -> log.status == Status.DONE }.map { log -> LocalDate.ofEpochDay(log.date) }.toSet(),
                )
            }
        }

    suspend fun getHabit(id: Long): HabitEntity? = dao.getHabitById(id)

    suspend fun addHabit(habit: HabitEntity): Long {
        val now = clock()
        return dao.insertHabit(habit.copy(createdAt = now, updatedAt = now, synced = false))
    }

    suspend fun updateHabit(habit: HabitEntity) =
        dao.updateHabit(habit.copy(updatedAt = clock(), synced = false))

    suspend fun deleteHabit(habit: HabitEntity) = dao.deleteHabit(habit)

    suspend fun markDone(habitId: Long, date: LocalDate) {
        dao.insertLog(
            HabitLogEntity(habitId = habitId, date = date.toEpochDay(), updatedAt = clock(), synced = false)
        )
    }

    suspend fun undoDone(habitId: Long, date: LocalDate) = dao.deleteLog(habitId, date.toEpochDay())

    suspend fun streakFor(habitId: Long, today: LocalDate): Streak {
        val habit = dao.getHabitById(habitId) ?: return Streak(0, 0)
        val doneDates = dao.getLogsForHabit(habitId)
            .filter { it.status == Status.DONE }
            .map { LocalDate.ofEpochDay(it.date) }
        return StreakCalculator.calculate(FreqType.fromDb(habit.freqType), habit.freqDays, doneDates, today)
    }
}
