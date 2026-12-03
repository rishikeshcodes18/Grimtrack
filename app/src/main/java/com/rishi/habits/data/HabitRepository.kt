package com.rishi.habits.data

import com.rishi.habits.logic.FreqType
import com.rishi.habits.logic.Streak
import com.rishi.habits.logic.StreakCalculator
import com.rishi.habits.logic.isDueOn
import com.rishi.habits.logic.mergeOrder
import com.rishi.habits.logic.renumber
import com.rishi.habits.provider.HabitContract.Status
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import java.time.LocalDate

// Every write sets updated_at = clock() and synced = false.
class HabitRepository(
    private val dao: HabitDao,
    private val clock: () -> Long = System::currentTimeMillis,
) {

    fun observeActiveHabits(): Flow<List<HabitEntity>> = dao.observeActiveHabits()

    // Active habits due that day, or already done that day, with their done state and done days.
    // Two flows for the whole list, not one per habit.
    fun observeToday(date: LocalDate): Flow<List<TodayHabit>> =
        combine(dao.observeActiveHabits(), dao.observeDoneLogs()) { habits, logs ->
            val doneByHabit = logs.groupBy({ it.habitId }, { LocalDate.ofEpochDay(it.date) })
                .mapValues { it.value.toSet() }
            habits.mapNotNull { habit ->
                val doneDates = doneByHabit[habit.id].orEmpty()
                val done = date in doneDates
                if (done || isDueOn(FreqType.fromDb(habit.freqType), habit.freqDays, date)) {
                    TodayHabit(habit, done, doneDates)
                } else null
            }
        }

    // Active habits due that day and not done yet, in Today order. Used by the reminder.
    suspend fun pendingToday(date: LocalDate): List<HabitEntity> =
        observeToday(date).first().filterNot { it.done }.map { it.habit }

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
        return dao.insertHabit(habit.copy(createdAt = now, updatedAt = now, synced = false, sortOrder = dao.nextSortOrder()))
    }

    suspend fun updateHabit(habit: HabitEntity) =
        dao.updateHabit(habit.copy(updatedAt = clock(), synced = false))

    suspend fun deleteHabit(habit: HabitEntity) = dao.deleteHabit(habit)

    // One batched delete, logs cascade. Empty = no call.
    suspend fun deleteHabits(ids: Collection<Long>) {
        if (ids.isNotEmpty()) dao.deleteHabits(ids.toList())
    }

    // Visible habits take the slots they held; hidden (not due today, archived) keep theirs.
    // No change = no write.
    suspend fun saveOrder(visibleInNewOrder: List<Long>) {
        val all = dao.getAllHabitsOrdered()
        val order = mergeOrder(all.map { it.id }, visibleInNewOrder)
        val changes = renumber(all.associate { it.id to it.sortOrder }, order)
        if (changes.isEmpty()) return
        val now = clock()
        dao.updateHabits(
            all.filter { it.id in changes }
                .map { it.copy(sortOrder = changes.getValue(it.id), updatedAt = now, synced = false) }
        )
    }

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
