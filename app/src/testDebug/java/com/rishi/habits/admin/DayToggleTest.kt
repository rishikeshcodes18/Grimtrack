package com.rishi.habits.admin

import com.rishi.habits.data.FakeHabitDao
import com.rishi.habits.data.HabitEntity
import com.rishi.habits.data.HabitRepository
import com.rishi.habits.logic.FreqType
import com.rishi.habits.logic.StreakCalculator
import com.rishi.habits.logic.completion
import com.rishi.habits.logic.firstDayOf
import com.rishi.habits.logic.weekdayMask
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class DayToggleTest {

    private val today = LocalDate.of(2026, 12, 11) // Fri
    private val dao = FakeHabitDao()
    private val repo = HabitRepository(dao) { 5_000L }
    private val toggle = DayToggle(repo) { today }

    private suspend fun addHabit(freqType: FreqType = FreqType.DAILY, freqDays: Int = 0): Long =
        repo.addHabit(
            HabitEntity(
                name = "Walk", icon = "ic_walk", color = 0, freqType = freqType.dbValue, freqDays = freqDays,
                reminderTime = null, archived = false, createdAt = 0L, updatedAt = 0L,
            )
        )

    @Test
    fun past_notDone_marksDone_updatedAtFromClock_syncedFalse() = runTest {
        val id = addHabit()
        val day = today.minusDays(3)
        assertTrue(toggle.toggle(id, day, done = false))
        val log = dao.logs.value.single()
        assertEquals(day.toEpochDay(), log.date)
        assertEquals(5_000L, log.updatedAt)
        assertFalse(log.synced)
    }

    @Test
    fun past_done_undoes() = runTest {
        val id = addHabit()
        val day = today.minusDays(3)
        repo.markDone(id, day)
        assertTrue(toggle.toggle(id, day, done = true))
        assertTrue(dao.logs.value.isEmpty())
    }

    @Test
    fun today_toggles() = runTest {
        val id = addHabit()
        assertTrue(toggle.toggle(id, today, done = false))
        assertEquals(1, dao.logs.value.size)
        assertTrue(toggle.toggle(id, today, done = true))
        assertTrue(dao.logs.value.isEmpty())
    }

    @Test
    fun future_noWrite_returnsFalse() = runTest {
        val id = addHabit()
        assertFalse(toggle.toggle(id, today.plusDays(1), done = false))
        assertEquals(0, dao.insertLogCalls)
        assertTrue(dao.logs.value.isEmpty())
    }

    @Test
    fun xDay_someDaysHabit_storesLog_percentAndStreakUnchanged() = runTest {
        val mask = weekdayMask(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)
        val id = addHabit(FreqType.WEEKDAYS, mask)
        val scheduled = setOf(LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 9), LocalDate.of(2026, 12, 11))
        scheduled.forEach { repo.markDone(id, it) }
        val firstDay = LocalDate.of(2026, 12, 7)
        val before = completion(FreqType.WEEKDAYS, mask, scheduled, firstDay, today) to
            StreakCalculator.calculate(FreqType.WEEKDAYS, mask, scheduled, today, firstDay)

        val tuesday = LocalDate.of(2026, 12, 8)
        assertTrue(toggle.toggle(id, tuesday, done = false))
        assertEquals(1, dao.logs.value.count { it.date == tuesday.toEpochDay() })

        val withX = scheduled + tuesday
        val after = completion(FreqType.WEEKDAYS, mask, withX, firstDay, today) to
            StreakCalculator.calculate(FreqType.WEEKDAYS, mask, withX, today, firstDay)
        assertEquals(before, after)
    }

    @Test
    fun doubleTap_inFlight_oneWrite() = runTest(UnconfinedTestDispatcher()) {
        val id = addHabit()
        val gate = CompletableDeferred<Unit>()
        dao.insertLogGate = gate
        val day = today.minusDays(1)
        val first = launch { toggle.toggle(id, day, done = false) }
        val second = toggle.toggle(id, day, done = false)
        assertFalse(second)
        gate.complete(Unit)
        first.join()
        assertEquals(1, dao.insertLogCalls)
    }

    @Test
    fun beforeCreatedDay_allowed_movesFirstDay() = runTest {
        val id = addHabit()
        val zone = ZoneOffset.UTC
        val created = dao.habits.value.single().createdAt
        val createdDay = firstDayOf(created, emptyList(), zone)
        val earlier = createdDay.minusDays(10)
        assertTrue(toggle.toggle(id, earlier, done = false))
        val firstDay = firstDayOf(created, listOf(earlier), zone)
        assertEquals(earlier, firstDay)
    }
}
