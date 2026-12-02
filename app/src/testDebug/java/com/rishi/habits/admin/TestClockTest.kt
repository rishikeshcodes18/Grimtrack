package com.rishi.habits.admin

import com.rishi.habits.data.FakeHabitDao
import com.rishi.habits.data.HabitEntity
import com.rishi.habits.data.HabitRepository
import com.rishi.habits.logic.firstDayOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.util.Locale

class TestClockTest {

    private val real = LocalDate.of(2026, 12, 2)
    private var stored: Long? = null
    private var zone: ZoneId = ZoneOffset.UTC
    private var realNow: Instant = Instant.parse("2026-12-02T10:00:00Z")

    private fun clock(initial: Long? = stored) = TestClock(
        load = { initial },
        save = { stored = it },
        realToday = { real },
        realNow = { realNow },
        zone = { zone },
    )

    @Test
    fun noOverride_realTodayAndRealNow() {
        val c = clock()
        assertNull(c.override)
        assertEquals(real, c.today())
        assertEquals(realNow.toEpochMilli(), c.nowMillis())
    }

    @Test
    fun set_savesEpochDay_newInstanceLoadsIt() {
        val day = LocalDate.of(2026, 12, 5)
        clock().set(day)
        assertEquals(day.toEpochDay(), stored)
        val restarted = clock(stored)
        assertEquals(day, restarted.today())
    }

    @Test
    fun plusDays_minusOne_plusOne_fromRealAndFromOverride() {
        val c = clock()
        c.plusDays(1)
        assertEquals(real.plusDays(1), c.today())
        c.plusDays(1)
        assertEquals(real.plusDays(2), c.today())
        c.plusDays(-3)
        assertEquals(real.minusDays(1), c.today())
    }

    @Test
    fun setRealDate_clearsOverride() {
        val c = clock()
        c.set(real.plusDays(3))
        c.set(real)
        assertNull(c.override)
        assertNull(stored)
        c.plusDays(1)
        c.plusDays(-1)
        assertNull(c.override)
    }

    @Test
    fun reset_savesNull() {
        val c = clock()
        c.set(real.plusDays(3))
        c.reset()
        assertNull(c.override)
        assertNull(stored)
        assertEquals(real, c.today())
    }

    @Test
    fun nowMillis_isTestDateAtRealTimeOfDay_inZone() {
        zone = ZoneOffset.ofHoursMinutes(5, 30)
        // 23:30 local on 2 Dec = 18:00 UTC.
        realNow = Instant.parse("2026-12-02T18:00:00Z")
        val c = clock()
        val day = LocalDate.of(2026, 12, 9)
        c.set(day)
        val at = ZonedDateTime.ofInstant(Instant.ofEpochMilli(c.nowMillis()), zone)
        assertEquals(day, at.toLocalDate())
        assertEquals(23, at.hour)
        assertEquals(30, at.minute)
    }

    @Test
    fun addHabit_createdAtFirstDayIsTestDate() = runTest {
        zone = ZoneOffset.ofHoursMinutes(5, 30)
        realNow = Instant.parse("2026-12-02T18:00:00Z")
        val c = clock()
        val day = LocalDate.of(2026, 12, 9)
        c.set(day)
        val dao = FakeHabitDao()
        val repo = HabitRepository(dao, c::nowMillis)
        val id = repo.addHabit(
            HabitEntity(
                name = "Walk", icon = "ic_walk", color = 0, freqType = "daily", freqDays = 0,
                reminderTime = null, archived = false, createdAt = 0L, updatedAt = 0L,
            )
        )
        val saved = dao.habits.value.single { it.id == id }
        assertEquals(day, firstDayOf(saved.createdAt, emptyList(), zone))
        assertEquals(c.nowMillis(), saved.updatedAt)
    }

    @Test
    fun label_testDate5Dec() {
        assertEquals("Test date: 5 Dec", testDateLabel(LocalDate.of(2026, 12, 5), Locale.UK))
    }

    @Test
    fun pickerMillis_utcMidnight_isThatDate() {
        val millis = LocalDate.of(2026, 12, 5).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        assertEquals(LocalDate.of(2026, 12, 5), pickerMillisToDate(millis))
    }

    @Test
    fun canToggle_pastAndToday_yes_future_no() {
        val today = LocalDate.of(2026, 12, 5)
        assertTrue(canToggle(today.minusDays(3), today))
        assertTrue(canToggle(today, today))
        assertFalse(canToggle(today.plusDays(1), today))
    }
}
