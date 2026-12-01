package com.rishi.habits.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HabitDaoTest {

    private lateinit var db: HabitDatabase
    private lateinit var dao: HabitDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, HabitDatabase::class.java).build()
        dao = db.habitDao()
    }

    @After
    fun tearDown() = db.close()

    private fun habit(name: String = "Read", archived: Boolean = false) = HabitEntity(
        name = name,
        icon = "ic_book",
        color = 0xFF336699.toInt(),
        freqType = "weekdays",
        freqDays = 21,
        targetCount = 1,
        reminderTime = 8 * 60 + 30,
        archived = archived,
        createdAt = 1_000L,
        updatedAt = 2_000L,
        synced = false,
    )

    private fun log(habitId: Long, date: Long) =
        HabitLogEntity(habitId = habitId, date = date, updatedAt = 3_000L, synced = false)

    @Test
    fun insertHabit_thenGetById_returnsSameFields() = runTest {
        val id = dao.insertHabit(habit())
        assertEquals(habit().copy(id = id), dao.getHabitById(id))
    }

    @Test
    fun observeActiveHabits_excludesArchived() = runTest {
        dao.insertHabit(habit("Active"))
        dao.insertHabit(habit("Old", archived = true))
        assertEquals(listOf("Active"), dao.observeActiveHabits().first().map { it.name })
    }

    @Test
    fun insertLog_sameHabitAndDateTwice_keepsOneRow() = runTest {
        val id = dao.insertHabit(habit())
        dao.insertLog(log(id, 20_000L))
        dao.insertLog(log(id, 20_000L))
        assertEquals(1, dao.observeLogsForHabit(id).first().size)
    }

    @Test
    fun deleteLog_byHabitAndDate_removesIt() = runTest {
        val id = dao.insertHabit(habit())
        dao.insertLog(log(id, 20_000L))
        dao.insertLog(log(id, 20_001L))
        dao.deleteLog(id, 20_000L)
        assertEquals(listOf(20_001L), dao.observeLogsForHabit(id).first().map { it.date })
    }

    @Test
    fun deleteHabit_alsoDeletesItsLogs() = runTest {
        val id = dao.insertHabit(habit())
        dao.insertLog(log(id, 20_000L))
        dao.deleteHabit(dao.getHabitById(id)!!)
        assertNull(dao.getHabitById(id))
        assertEquals(0, dao.observeLogsForHabit(id).first().size)
    }

    @Test
    fun observeDoneLogsForDate_returnsOnlyThatDate() = runTest {
        val id = dao.insertHabit(habit())
        dao.insertLog(log(id, 20_000L))
        dao.insertLog(log(id, 20_001L))
        assertEquals(listOf(20_000L), dao.observeDoneLogsForDate(20_000L).first().map { it.date })
    }
}
