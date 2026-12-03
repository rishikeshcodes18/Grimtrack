package com.rishi.habits.data

import com.rishi.habits.logic.FreqType
import com.rishi.habits.logic.habitDay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class ReminderPendingTest {

    private val dao = FakeHabitDao()
    private val repo = HabitRepository(dao)
    private val thursday = LocalDate.of(2026, 12, 3)

    private suspend fun add(name: String, freqType: FreqType = FreqType.DAILY, freqDays: Int = 0, archived: Boolean = false) =
        repo.addHabit(
            HabitEntity(
                name = name, icon = "menu_book", color = 0, freqType = freqType.dbValue, freqDays = freqDays,
                targetCount = 1, reminderTime = null, archived = archived, createdAt = 0, updatedAt = 0,
            ),
        )

    private suspend fun pendingNames(day: LocalDate = thursday) = repo.pendingToday(day).map { it.name }

    @Test
    fun noHabits_empty() = runBlocking {
        assertEquals(emptyList<String>(), pendingNames())
    }

    @Test
    fun allDone_empty() = runBlocking {
        repo.markDone(add("Read"), thursday)
        repo.markDone(add("Walk"), thursday)
        assertEquals(emptyList<String>(), pendingNames())
    }

    @Test
    fun oneOfThreeDone_returnsOtherTwoInOrder() = runBlocking {
        add("Read")
        val walk = add("Walk")
        add("Gym")
        repo.markDone(walk, thursday)
        assertEquals(listOf("Read", "Gym"), pendingNames())
    }

    @Test
    fun weekdayHabitNotDueToday_excluded() = runBlocking {
        val mondayOnly = 1 shl (DayOfWeek.MONDAY.value - 1)
        add("Gym", FreqType.WEEKDAYS, mondayOnly)
        add("Read")
        assertEquals(listOf("Read"), pendingNames())
    }

    @Test
    fun archived_excluded() = runBlocking {
        add("Old", archived = true)
        assertEquals(emptyList<String>(), pendingNames())
    }

    // "Day ends at 1 am": a 00:30 reminder asks about the day that has not ended yet.
    @Test
    fun rollover1_at0030_checksYesterday() = runBlocking {
        val zone = ZoneId.of("Asia/Kolkata")
        val now = LocalDateTime.of(2026, 12, 4, 0, 30).atZone(zone).toInstant()
        val day = habitDay(now, zone, 1)
        assertEquals(thursday, day)
        repo.markDone(add("Read"), thursday)
        add("Walk")
        assertEquals(listOf("Walk"), pendingNames(day))
    }
}
