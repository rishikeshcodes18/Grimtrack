package com.rishi.habits.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rishi.habits.provider.HabitContract.Status
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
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

    @Test
    fun observeHabitById_emitsHabitThenNullAfterDelete() = runTest {
        val id = dao.insertHabit(habit())
        val seen = withContext(Dispatchers.Default) {
            withTimeout(5_000) {
                dao.observeHabitById(id)
                    .onEach { if (it != null) dao.deleteHabit(it) }
                    .take(2)
                    .toList()
            }
        }
        assertEquals(listOf("Read", null), seen.map { it?.name })
    }

    @Test
    fun getLogsForHabit_returnsOnlyThatHabitsLogsInDateOrder() = runTest {
        val id = dao.insertHabit(habit())
        val other = dao.insertHabit(habit("Other"))
        dao.insertLog(log(id, 20_002L))
        dao.insertLog(log(other, 20_001L))
        dao.insertLog(log(id, 20_000L))
        assertEquals(listOf(20_000L, 20_002L), dao.getLogsForHabit(id).map { it.date })
    }

    @Test
    fun observeDoneLogs_allHabits_doneOnly_dateOrder() = runTest {
        val id = dao.insertHabit(habit())
        val other = dao.insertHabit(habit("Other"))
        dao.insertLog(log(id, 20_002L))
        dao.insertLog(log(other, 20_001L))
        dao.insertLog(log(id, 20_000L))
        dao.insertLog(log(other, 20_003L).copy(status = Status.SKIP))
        val logs = dao.observeDoneLogs().first()
        assertEquals(listOf(20_000L, 20_001L, 20_002L), logs.map { it.date })
        assertEquals(listOf(id, other, id), logs.map { it.habitId })
    }

    @Test
    fun observeActiveHabits_ordersBySortOrderThenId() = runTest {
        dao.insertHabit(habit("C").copy(sortOrder = 2))
        dao.insertHabit(habit("A").copy(sortOrder = 0))
        dao.insertHabit(habit("B1").copy(sortOrder = 1))
        dao.insertHabit(habit("B2").copy(sortOrder = 1))
        assertEquals(listOf("A", "B1", "B2", "C"), dao.observeActiveHabits().first().map { it.name })
    }

    @Test
    fun deleteHabits_removesAllGivenAndCascadesLogs_keepsOthers() = runTest {
        val a = dao.insertHabit(habit("A"))
        val b = dao.insertHabit(habit("B"))
        val c = dao.insertHabit(habit("C"))
        listOf(a, b, c).forEach { dao.insertLog(log(it, 20_000L)) }
        assertEquals(2, dao.deleteHabits(listOf(a, b)))
        assertEquals(listOf("C"), dao.getAllHabitsOrdered().map { it.name })
        assertEquals(0, dao.getLogsForHabit(a).size + dao.getLogsForHabit(b).size)
        assertEquals(1, dao.getLogsForHabit(c).size)
    }

    @Test
    fun nextSortOrder_emptyIsZero_elseMaxPlusOne() = runTest {
        assertEquals(0, dao.nextSortOrder())
        dao.insertHabit(habit("A").copy(sortOrder = 0))
        dao.insertHabit(habit("B", archived = true).copy(sortOrder = 6))
        assertEquals(7, dao.nextSortOrder())
    }
}
