package com.rishi.habits.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rishi.habits.logic.FreqType
import com.rishi.habits.logic.Streak
import com.rishi.habits.logic.weekdayMask
import com.rishi.habits.provider.HabitContract.Status
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.WEDNESDAY
import java.time.LocalDate
import java.time.ZoneId

@RunWith(AndroidJUnit4::class)
class HabitRepositoryTest {

    private lateinit var db: HabitDatabase
    private lateinit var repo: HabitRepository
    private var now = 1_000L
    private val today = LocalDate.of(2026, 12, 2)

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, HabitDatabase::class.java).build()
        repo = HabitRepository(db.habitDao()) { now }
    }

    @After
    fun tearDown() = db.close()

    private fun newHabit() = HabitEntity(
        name = "Walk",
        icon = "ic_walk",
        color = 0xFF000000.toInt(),
        freqType = FreqType.DAILY.dbValue,
        freqDays = 0,
        reminderTime = null,
        createdAt = 0L,
        updatedAt = 0L,
        synced = true,
    )

    @Test
    fun addHabit_setsCreatedAtUpdatedAtAndSyncedFalse() = runTest {
        val id = repo.addHabit(newHabit())
        val saved = db.habitDao().getHabitById(id)!!
        assertEquals(1_000L, saved.createdAt)
        assertEquals(1_000L, saved.updatedAt)
        assertFalse(saved.synced)
    }

    @Test
    fun updateHabit_setsNewUpdatedAtAndSyncedFalse() = runTest {
        val id = repo.addHabit(newHabit())
        db.habitDao().updateHabit(db.habitDao().getHabitById(id)!!.copy(synced = true))
        now = 5_000L
        repo.updateHabit(db.habitDao().getHabitById(id)!!.copy(name = "Run"))
        val saved = db.habitDao().getHabitById(id)!!
        assertEquals("Run", saved.name)
        assertEquals(1_000L, saved.createdAt)
        assertEquals(5_000L, saved.updatedAt)
        assertFalse(saved.synced)
    }

    @Test
    fun markDone_writesDoneLogWithUpdatedAtAndSyncedFalse() = runTest {
        val id = repo.addHabit(newHabit())
        now = 7_000L
        repo.markDone(id, today)
        val log = db.habitDao().observeLogsForHabit(id).first().single()
        assertEquals(today.toEpochDay(), log.date)
        assertEquals(Status.DONE, log.status)
        assertEquals(7_000L, log.updatedAt)
        assertFalse(log.synced)
    }

    @Test
    fun markDoneThenUndo_noLogLeft() = runTest {
        val id = repo.addHabit(newHabit())
        repo.markDone(id, today)
        repo.undoDone(id, today)
        assertTrue(db.habitDao().observeLogsForHabit(id).first().isEmpty())
    }

    @Test
    fun streakFor_sevenSeededDays_returnsSeven() = runTest {
        val id = repo.addHabit(newHabit())
        (0L..6L).forEach { repo.markDone(id, today.minusDays(it)) }
        assertEquals(Streak(7, 7), repo.streakFor(id, today))
    }

    @Test
    fun streakFor_unknownHabit_returnsZero() = runTest {
        assertEquals(Streak(0, 0), repo.streakFor(999L, today))
    }

    @Test
    fun streakFor_skipLog_notCountedAsDone() = runTest {
        val id = repo.addHabit(newHabit())
        repo.markDone(id, today.minusDays(2))
        db.habitDao().insertLog(
            HabitLogEntity(habitId = id, date = today.minusDays(1).toEpochDay(), status = Status.SKIP, updatedAt = now)
        )
        repo.markDone(id, today)
        assertEquals(Streak(1, 1), repo.streakFor(id, today))
    }

    // Created Sun 13 Dec (UTC): partial first week, ignored for the streak even with a tick,
    // like Today and History (firstDay = created day).
    @Test
    fun streakFor_perWeekCreatedMidWeek_partialFirstWeekIgnored() = runTest {
        val utc = ZoneId.of("UTC")
        val sunday = LocalDate.of(2026, 12, 13)
        now = sunday.atTime(10, 0).atZone(utc).toInstant().toEpochMilli()
        val id = repo.addHabit(newHabit().copy(freqType = FreqType.X_PER_WEEK.dbValue, freqDays = 3))
        repo.markDone(id, sunday)
        assertEquals(Streak(0, 0), repo.streakFor(id, LocalDate.of(2026, 12, 14), utc))
    }

    @Test
    fun observeToday_doneHabitFlaggedOthersNot() = runTest {
        val walk = repo.addHabit(newHabit())
        val read = repo.addHabit(newHabit().copy(name = "Read"))
        repo.markDone(walk, today)
        repo.markDone(read, today.minusDays(1))
        val list = repo.observeToday(today).first()
        assertEquals(listOf(walk to true, read to false), list.map { it.habit.id to it.done })
    }

    @Test
    fun observeToday_emitsAgainAfterUndo() = runTest {
        val id = repo.addHabit(newHabit())
        repo.markDone(id, today)
        val seen = mutableListOf<Boolean>()
        // One collector: undo after the first (done) emission, then wait for the not-done one.
        withContext(Dispatchers.Default) {
            withTimeout(5_000) {
                repo.observeToday(today)
                    .map { it.single().done }
                    .distinctUntilChanged()
                    .onEach { done -> seen += done; if (done) repo.undoDone(id, today) }
                    .first { done -> !done }
            }
        }
        assertEquals(listOf(true, false), seen)
    }

    @Test
    fun observeToday_weekdayHabit_onlyOnScheduledDays() = runTest {
        val gym = repo.addHabit(
            newHabit().copy(name = "Gym", freqType = FreqType.WEEKDAYS.dbValue, freqDays = weekdayMask(MONDAY, WEDNESDAY))
        )
        val monday = LocalDate.of(2026, 11, 30)
        assertEquals(listOf(gym), repo.observeToday(monday).first().map { it.habit.id })
        assertTrue(repo.observeToday(monday.plusDays(1)).first().isEmpty())
    }

    @Test
    fun deleteHabit_removesHabitAndItsLogs() = runTest {
        val id = repo.addHabit(newHabit())
        (0L..2L).forEach { repo.markDone(id, today.minusDays(it)) }
        assertEquals(3, db.habitDao().observeLogsForHabit(id).first().size)
        repo.deleteHabit(repo.getHabit(id)!!)
        assertNull(repo.getHabit(id))
        assertTrue(db.habitDao().observeLogsForHabit(id).first().isEmpty())
    }

    @Test
    fun getHabit_returnsStoredHabit_nullForUnknown() = runTest {
        val id = repo.addHabit(newHabit())
        assertEquals("Walk", repo.getHabit(id)?.name)
        assertNull(repo.getHabit(999L))
    }

    @Test
    fun observeHistory_doneDatesOnly_skipExcluded() = runTest {
        val id = repo.addHabit(newHabit())
        repo.markDone(id, today.minusDays(2))
        db.habitDao().insertLog(
            HabitLogEntity(habitId = id, date = today.minusDays(1).toEpochDay(), status = Status.SKIP, updatedAt = now)
        )
        repo.markDone(id, today)
        val history = repo.observeHistory(id).first()!!
        assertEquals("Walk", history.habit.name)
        assertEquals(setOf(today.minusDays(2), today), history.doneDates)
    }

    @Test
    fun observeHistory_nullAfterDelete() = runTest {
        val id = repo.addHabit(newHabit())
        repo.markDone(id, today)
        assertEquals(id, repo.observeHistory(id).first()?.habit?.id)
        repo.deleteHabit(repo.getHabit(id)!!)
        assertNull(repo.observeHistory(id).first())
    }

    @Test
    fun observeToday_doneDatesPerHabit_skipAndOtherHabitsExcluded() = runTest {
        val walk = repo.addHabit(newHabit())
        val read = repo.addHabit(newHabit().copy(name = "Read"))
        repo.markDone(walk, today.minusDays(3))
        repo.markDone(walk, today)
        repo.markDone(read, today.minusDays(1))
        db.habitDao().insertLog(
            HabitLogEntity(habitId = walk, date = today.minusDays(2).toEpochDay(), status = Status.SKIP, updatedAt = now)
        )
        val rows = repo.observeToday(today).first().associateBy { it.habit.id }
        assertEquals(setOf(today.minusDays(3), today), rows.getValue(walk).doneDates)
        assertEquals(setOf(today.minusDays(1)), rows.getValue(read).doneDates)
    }

    @Test
    fun addHabit_sortOrderMaxPlusOne() = runTest {
        val a = repo.addHabit(newHabit())
        val b = repo.addHabit(newHabit().copy(name = "Read"))
        assertEquals(0, repo.getHabit(a)!!.sortOrder)
        assertEquals(1, repo.getHabit(b)!!.sortOrder)
    }

    @Test
    fun deleteHabits_logsGone() = runTest {
        val a = repo.addHabit(newHabit())
        val b = repo.addHabit(newHabit().copy(name = "Read"))
        val c = repo.addHabit(newHabit().copy(name = "Run"))
        listOf(a, b, c).forEach { repo.markDone(it, today) }
        repo.deleteHabits(listOf(a, b))
        assertNull(repo.getHabit(a))
        assertNull(repo.getHabit(b))
        assertTrue(db.habitDao().getLogsForHabit(a).isEmpty())
        assertTrue(db.habitDao().getLogsForHabit(b).isEmpty())
        assertEquals(1, db.habitDao().getLogsForHabit(c).size)
    }

    @Test
    fun saveOrder_setsOrderUpdatedAtSynced_onlyChangedRows() = runTest {
        val a = repo.addHabit(newHabit())
        val b = repo.addHabit(newHabit().copy(name = "Read"))
        val c = repo.addHabit(newHabit().copy(name = "Run"))
        // Mark all synced so a changed row shows synced = false afterwards.
        db.habitDao().getAllHabitsOrdered().forEach { db.habitDao().updateHabit(it.copy(synced = true)) }
        now = 9_000L
        repo.saveOrder(listOf(a, c, b))
        assertEquals(listOf(a, c, b), db.habitDao().getAllHabitsOrdered().map { it.id })
        val byId = db.habitDao().getAllHabitsOrdered().associateBy { it.id }
        assertEquals(listOf(0, 1, 2), listOf(a, c, b).map { byId.getValue(it).sortOrder })
        assertEquals(9_000L, byId.getValue(b).updatedAt)
        assertEquals(9_000L, byId.getValue(c).updatedAt)
        assertFalse(byId.getValue(b).synced)
        assertFalse(byId.getValue(c).synced)
        assertEquals(1_000L, byId.getValue(a).updatedAt)
        assertTrue(byId.getValue(a).synced)
    }

    @Test
    fun saveOrder_archivedKeepsSlot() = runTest {
        val a = repo.addHabit(newHabit())
        val old = repo.addHabit(newHabit().copy(name = "Old", archived = true))
        val c = repo.addHabit(newHabit().copy(name = "Run"))
        repo.saveOrder(listOf(c, a))
        assertEquals(listOf(c, old, a), db.habitDao().getAllHabitsOrdered().map { it.id })
    }

    @Test
    fun updateHabit_keepsSortOrder() = runTest {
        repo.addHabit(newHabit())
        val b = repo.addHabit(newHabit().copy(name = "Read"))
        repo.updateHabit(repo.getHabit(b)!!.copy(name = "Reading"))
        assertEquals(1, repo.getHabit(b)!!.sortOrder)
    }
}
