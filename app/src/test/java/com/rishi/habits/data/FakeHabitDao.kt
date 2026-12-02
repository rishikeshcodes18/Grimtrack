package com.rishi.habits.data

import com.rishi.habits.provider.HabitContract.Status
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

// In-memory HabitDao for JVM tests. Mirrors the Room queries and constraints.
class FakeHabitDao : HabitDao {

    val habits = MutableStateFlow<List<HabitEntity>>(emptyList())
    val logs = MutableStateFlow<List<HabitLogEntity>>(emptyList())
    private var nextHabitId = 1L
    private var nextLogId = 1L

    // Tests: count insert calls; set a gate to hold the write in flight.
    var insertLogCalls = 0
    var insertLogGate: CompletableDeferred<Unit>? = null
    var insertHabitCalls = 0
    var insertHabitGate: CompletableDeferred<Unit>? = null
    // Tests: count log flows opened (Today must not open one per habit).
    var observeDoneLogsCalls = 0
    var observeLogsForHabitCalls = 0
    // Tests: count batch writes; set a gate to hold updateHabits in flight.
    var deleteHabitsCalls = 0
    var updateHabitsCalls = 0
    var updateHabitsGate: CompletableDeferred<Unit>? = null
    var deleteHabitsGate: CompletableDeferred<Unit>? = null
    // Tests: make updateHabits fail.
    var updateHabitsError: Throwable? = null

    private val order = compareBy<HabitEntity>({ it.sortOrder }, { it.id })

    override suspend fun insertHabit(habit: HabitEntity): Long {
        insertHabitCalls++
        insertHabitGate?.await()
        val id = nextHabitId++
        habits.value += habit.copy(id = id)
        return id
    }

    override suspend fun updateHabit(habit: HabitEntity) {
        habits.value = habits.value.map { if (it.id == habit.id) habit else it }
    }

    override suspend fun deleteHabit(habit: HabitEntity) {
        habits.value = habits.value.filterNot { it.id == habit.id }
        logs.value = logs.value.filterNot { it.habitId == habit.id }
    }

    override suspend fun getAllHabitsOrdered(): List<HabitEntity> = habits.value.sortedWith(order)

    override suspend fun nextSortOrder(): Int = (habits.value.maxOfOrNull { it.sortOrder } ?: -1) + 1

    override suspend fun deleteHabits(ids: List<Long>): Int {
        deleteHabitsCalls++
        deleteHabitsGate?.await()
        val before = habits.value.size
        habits.value = habits.value.filterNot { it.id in ids }
        logs.value = logs.value.filterNot { it.habitId in ids }
        return before - habits.value.size
    }

    override suspend fun updateHabits(habits: List<HabitEntity>) {
        updateHabitsCalls++
        updateHabitsGate?.await()
        updateHabitsError?.let { throw it }
        val byId = habits.associateBy { it.id }
        this.habits.value = this.habits.value.map { byId[it.id] ?: it }
    }

    override suspend fun getHabitById(id: Long): HabitEntity? = habits.value.firstOrNull { it.id == id }

    override fun observeHabitById(id: Long): Flow<HabitEntity?> =
        habits.map { list -> list.firstOrNull { it.id == id } }

    override fun observeActiveHabits(): Flow<List<HabitEntity>> =
        habits.map { list -> list.filterNot { it.archived }.sortedWith(order) }

    override suspend fun insertLog(log: HabitLogEntity): Long {
        insertLogCalls++
        insertLogGate?.await()
        if (logs.value.any { it.habitId == log.habitId && it.date == log.date }) return -1
        val id = nextLogId++
        logs.value += log.copy(id = id)
        return id
    }

    override suspend fun deleteLog(habitId: Long, date: Long) {
        logs.value = logs.value.filterNot { it.habitId == habitId && it.date == date }
    }

    override fun observeLogsForHabit(habitId: Long): Flow<List<HabitLogEntity>> {
        observeLogsForHabitCalls++
        return logs.map { list -> list.filter { it.habitId == habitId }.sortedBy { it.date } }
    }

    override suspend fun getLogsForHabit(habitId: Long): List<HabitLogEntity> =
        logs.value.filter { it.habitId == habitId }.sortedBy { it.date }

    override fun observeDoneLogsForDate(date: Long): Flow<List<HabitLogEntity>> =
        logs.map { list -> list.filter { it.date == date && it.status == Status.DONE } }

    override fun observeDoneLogs(): Flow<List<HabitLogEntity>> {
        observeDoneLogsCalls++
        return logs.map { list -> list.filter { it.status == Status.DONE }.sortedBy { it.date } }
    }
}
