package com.rishi.habits.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.rishi.habits.provider.HabitContract.Habits
import com.rishi.habits.provider.HabitContract.Logs
import com.rishi.habits.provider.HabitContract.Status
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitDao {

    @Insert
    suspend fun insertHabit(habit: HabitEntity): Long

    @Update
    suspend fun updateHabit(habit: HabitEntity)

    @Delete
    suspend fun deleteHabit(habit: HabitEntity)

    @Query("SELECT * FROM ${Habits.TABLE} WHERE ${Habits.ID} = :id")
    suspend fun getHabitById(id: Long): HabitEntity?

    @Query("SELECT * FROM ${Habits.TABLE} WHERE ${Habits.ID} = :id")
    fun observeHabitById(id: Long): Flow<HabitEntity?>

    @Query("SELECT * FROM ${Habits.TABLE} WHERE ${Habits.ARCHIVED} = 0 ORDER BY ${Habits.CREATED_AT}")
    fun observeActiveHabits(): Flow<List<HabitEntity>>

    // Ignore keeps the first log when the same day is marked twice.
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertLog(log: HabitLogEntity): Long

    @Query("DELETE FROM ${Logs.TABLE} WHERE ${Logs.HABIT_ID} = :habitId AND ${Logs.DATE} = :date")
    suspend fun deleteLog(habitId: Long, date: Long)

    @Query("SELECT * FROM ${Logs.TABLE} WHERE ${Logs.HABIT_ID} = :habitId ORDER BY ${Logs.DATE}")
    fun observeLogsForHabit(habitId: Long): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM ${Logs.TABLE} WHERE ${Logs.HABIT_ID} = :habitId ORDER BY ${Logs.DATE}")
    suspend fun getLogsForHabit(habitId: Long): List<HabitLogEntity>

    @Query("SELECT * FROM ${Logs.TABLE} WHERE ${Logs.DATE} = :date AND ${Logs.STATUS} = '${Status.DONE}'")
    fun observeDoneLogsForDate(date: Long): Flow<List<HabitLogEntity>>

    // All done logs of every habit, one flow for the whole Today list.
    @Query("SELECT * FROM ${Logs.TABLE} WHERE ${Logs.STATUS} = '${Status.DONE}' ORDER BY ${Logs.DATE}")
    fun observeDoneLogs(): Flow<List<HabitLogEntity>>
}
