package com.rishi.habits.reminder

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.rishi.habits.logic.ScheduledReminder
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

// Uses its own request code (and so its own stored time), so the app's real reminder is never touched.
@RunWith(AndroidJUnit4::class)
class ReminderSchedulerTest {

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val scheduler = ReminderScheduler(context, requestCode = TEST_CODE)
    private val zone = ZoneId.systemDefault()

    // A year ahead: the test alarm cannot fire.
    private val now = LocalDateTime.now().plusYears(1).atZone(zone).toInstant()

    @Before
    fun setUp() = scheduler.cancel()

    @After
    fun tearDown() {
        scheduler.cancel()
        context.deleteSharedPreferences("reminder_alarm_$TEST_CODE")
    }

    private val day = LocalDate.now().plusYears(1)
    private fun at(hour: Int, minute: Int, plusDays: Long = 0): Instant =
        day.plusDays(plusDays).atTime(hour, minute).atZone(zone).toInstant()

    @Test
    fun startInsideWindow_keepsTodaysAlarm() {
        scheduler.schedule(1200, at(19, 0), zone)
        assertEquals(at(20, 5), scheduler.ensure(on = true, minutes = 1200, now = at(20, 4), zone = zone))
        assertEquals(ScheduledReminder(at(20, 0), 1200), scheduler.scheduled())
        assertNotNull(scheduler.existing())
    }

    @Test
    fun startAfterFiredOrStaleAlarm_schedulesTheNextOne() {
        // Fired: the receiver has already set tomorrow.
        scheduler.schedule(1200, at(20, 1), zone)
        assertEquals(at(20, 0, 1), scheduler.ensure(true, 1200, at(20, 2), zone))
        // Stale: today's never arrived and is long gone.
        scheduler.schedule(1200, at(19, 0), zone)
        assertEquals(at(20, 0, 1), scheduler.ensure(true, 1200, at(22, 0), zone))
        assertEquals(ScheduledReminder(at(20, 0, 1), 1200), scheduler.scheduled())
    }

    @Test
    fun startWithoutAlarm_schedulesOne_offCancels() {
        assertEquals(at(20, 0), scheduler.ensure(true, 1200, at(19, 0), zone))
        assertNotNull(scheduler.existing())
        assertNull(scheduler.ensure(false, 1200, at(19, 0), zone))
        assertNull(scheduler.existing())
        assertNull(scheduler.scheduled())
    }

    @Test
    fun settingChange_replacesTheWaitingAlarm() {
        scheduler.schedule(1200, at(19, 0), zone)
        scheduler.apply(true, 21 * 60, at(20, 4), zone)
        assertEquals(ScheduledReminder(at(21, 0), 21 * 60), scheduler.scheduled())
    }

    @Test
    fun schedule_registersAlarm() {
        assertNull(scheduler.existing())
        scheduler.schedule(1200, now, zone)
        assertNotNull(scheduler.existing())
    }

    @Test
    fun cancel_removesIt() {
        scheduler.schedule(1200, now, zone)
        scheduler.cancel()
        assertNull(scheduler.existing())
    }

    @Test
    fun scheduleTwice_onePendingIntent() {
        scheduler.schedule(1200, now, zone)
        val first = scheduler.existing()
        scheduler.schedule(455, now, zone)
        assertEquals(first, scheduler.existing())
    }

    @Test
    fun apply_off_cancels_on_schedules() {
        scheduler.apply(on = true, minutes = 1200, now = now, zone = zone)
        assertNotNull(scheduler.existing())
        scheduler.apply(on = false, minutes = 1200, now = now, zone = zone)
        assertNull(scheduler.existing())
    }

    private companion object {
        const val TEST_CODE = 9001
    }
}
