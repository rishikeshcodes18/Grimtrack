package com.rishi.habits.logic

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

class ReminderTimeTest {

    private val kolkata = ZoneId.of("Asia/Kolkata")
    private val london = ZoneId.of("Europe/London")
    private val eightPm = 1200

    private fun at(zone: ZoneId, text: String): Instant = LocalDateTime.parse(text).atZone(zone).toInstant()

    private fun next(zone: ZoneId, now: String, minutes: Int = eightPm) = nextReminder(at(zone, now), zone, minutes)

    @Test
    fun beforeTime_firesToday() {
        assertEquals(at(kolkata, "2026-12-03T20:00"), next(kolkata, "2026-12-03T19:00"))
    }

    @Test
    fun exactlyAtTime_firesTomorrow() {
        assertEquals(at(kolkata, "2026-12-04T20:00"), next(kolkata, "2026-12-03T20:00"))
    }

    @Test
    fun afterTime_firesTomorrow() {
        assertEquals(at(kolkata, "2026-12-04T20:00"), next(kolkata, "2026-12-03T20:00:01"))
    }

    @Test
    fun acrossYearEnd() {
        assertEquals(at(kolkata, "2027-01-01T20:00"), next(kolkata, "2026-12-31T21:00"))
    }

    @Test
    fun dstGap_shiftsForward() {
        // 29 Mar 2026: 01:00 -> 02:00 in London, so 01:30 does not exist; 02:30 BST = 01:30 UTC.
        assertEquals(Instant.parse("2026-03-29T01:30:00Z"), next(london, "2026-03-29T00:10", 90))
    }

    @Test
    fun dstOverlap_earlierOffset() {
        // 25 Oct 2026: 01:30 happens twice; the first one is BST (UTC+1).
        val first = LocalDateTime.parse("2026-10-25T01:30").toInstant(ZoneOffset.ofHours(1))
        assertEquals(first, next(london, "2026-10-25T00:10", 90))
    }

    @Test
    fun dstDay_eightPm_isWallClock() {
        assertEquals(Instant.parse("2026-03-29T19:00:00Z"), next(london, "2026-03-29T00:10"))
        assertEquals(Instant.parse("2026-10-25T20:00:00Z"), next(london, "2026-10-25T00:10"))
    }

    @Test
    fun zoneChange_sameInstant_newWallClock() {
        val now = Instant.parse("2026-12-03T10:00:00Z")
        assertEquals(at(kolkata, "2026-12-03T20:00"), nextReminder(now, kolkata, eightPm))
        assertEquals(at(london, "2026-12-03T20:00"), nextReminder(now, london, eightPm))
    }

    @Test
    fun snapMinutes_roundsDownTo5_andClamps() {
        assertEquals(1200, snapMinutes(1203))
        assertEquals(1200, snapMinutes(1200))
        assertEquals(0, snapMinutes(-5))
        assertEquals(1435, snapMinutes(1500))
        assertEquals(1435, snapMinutes(1439))
    }

    // Process start, boot, update. 20:00 was set for today.
    private fun on(day: Int, hour: Int, minute: Int): Instant =
        LocalDateTime.of(2026, 12, day, hour, minute).atZone(kolkata).toInstant()

    private val today get() = ScheduledReminder(on(3, 20, 0), eightPm)

    private fun onStart(scheduled: ScheduledReminder?, now: Instant, minutes: Int = eightPm) =
        alarmTimeOnStart(scheduled, now, kolkata, minutes)

    @Test
    fun startInsideWindow_keepsTodaysReminder() {
        for (now in listOf(on(3, 20, 0), on(3, 20, 4), on(3, 20, 59))) {
            assertEquals(now.plusSeconds(60), onStart(today, now))
        }
    }

    @Test
    fun startBeforeTime_setsSameTime() {
        assertEquals(today.at, onStart(today, on(3, 19, 0)))
    }

    @Test
    fun startAfterFiredAlarm_setsTheNextOne() {
        // The receiver already stored tomorrow.
        val fired = ScheduledReminder(on(4, 20, 0), eightPm)
        assertEquals(fired.at, onStart(fired, on(3, 20, 4)))
    }

    @Test
    fun startAfterStaleAlarm_setsTheNextOne() {
        assertEquals(on(4, 20, 0), onStart(today, on(3, 21, 0)))
        assertEquals(on(9, 20, 0), onStart(today, on(8, 22, 0)))
    }

    @Test
    fun startWithNothingStored_setsTheNextOne() {
        assertEquals(on(4, 20, 0), onStart(null, on(3, 20, 4)))
    }

    @Test
    fun startWithAnotherTimeStored_setsTheNextOne() {
        assertEquals(on(3, 21, 0), onStart(today, on(3, 20, 4), 21 * 60))
    }
}
