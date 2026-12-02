package com.rishi.habits.logic

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek.FRIDAY
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.WEDNESDAY
import java.time.LocalDate
import java.time.ZoneId

// Dec 2026: Tue 1 Dec.
class CompletionTest {

    private fun d(day: Int) = LocalDate.of(2026, 12, day)
    private fun days(vararg n: Int) = n.map { d(it) }.toSet()
    private val monWedFri = weekdayMask(MONDAY, WEDNESDAY, FRIDAY)

    private fun daily(first: LocalDate, today: LocalDate, done: Set<LocalDate>) =
        completion(FreqType.DAILY, 0, done, first, today)

    private fun someDays(first: LocalDate, today: LocalDate, done: Set<LocalDate>) =
        completion(FreqType.WEEKDAYS, monWedFri, done, first, today)

    // Daily / some days

    @Test
    fun daily_liveThroughYesterday_todayUnticked_notCounted() {
        val c = daily(d(1), d(6), days(1, 2, 4))
        assertEquals(Completion(3, 5), c)
        assertEquals(60, c.percent)
    }

    @Test
    fun daily_todayTicked_addsOneDoneOneLive() {
        val c = daily(d(1), d(6), days(1, 2, 4, 6))
        assertEquals(Completion(4, 6), c)
        assertEquals(66, c.percent)
    }

    @Test
    fun daily_createdToday_unticked_isZeroZero_percentZero() {
        val c = daily(d(6), d(6), emptySet())
        assertEquals(Completion(0, 0), c)
        assertEquals(0, c.percent)
    }

    @Test
    fun live_zero_percentIsZero() {
        assertEquals(0, Completion(0, 0).percent)
    }

    @Test
    fun daily_createdToday_ticked_isOneOne() {
        val c = daily(d(6), d(6), days(6))
        assertEquals(Completion(1, 1), c)
        assertEquals(100, c.percent)
    }

    @Test
    fun daily_allTime_noMonthlyReset() {
        val nov = (20..30).map { LocalDate.of(2026, 11, it) }.toSet()
        assertEquals(Completion(11, 12), daily(LocalDate.of(2026, 11, 20), d(2), nov))
    }

    @Test
    fun someDays_onlyScheduledDaysLive() {
        // Mon 7 .. Mon 14 unticked: live 7, 9, 11.
        assertEquals(Completion(2, 3), someDays(d(7), d(14), days(7, 9)))
    }

    @Test
    fun someDays_tickOnXDay_ignored_neverAbove100() {
        assertEquals(Completion(2, 3), someDays(d(7), d(14), days(7, 8, 9, 10)))
        val all = someDays(d(7), d(14), days(7, 8, 9, 10, 11, 12, 13))
        assertEquals(Completion(3, 3), all)
        assertEquals(100, all.percent)
    }

    @Test
    fun someDays_todayScheduledTicked_counts() {
        assertEquals(Completion(3, 4), someDays(d(7), d(14), days(7, 9, 14)))
    }

    @Test
    fun someDays_todayUnscheduledTicked_ignored() {
        assertEquals(Completion(4, 4), someDays(d(7), d(15), days(7, 9, 11, 14, 15)))
    }

    @Test
    fun firstDayOf_earlierLogThanCreatedAt_winsOverCreated() {
        val utc = ZoneId.of("UTC")
        val created = d(5).atStartOfDay(utc).toInstant().toEpochMilli()
        assertEquals(d(2), firstDayOf(created, setOf(d(2), d(4)), utc))
        assertEquals(d(5), firstDayOf(created, setOf(d(6)), utc))
        assertEquals(d(5), firstDayOf(created, emptySet(), utc))
    }

    @Test
    fun firstDayOf_usesZoneForCreatedDay() {
        val created = d(1).atTime(23, 30).atZone(ZoneId.of("UTC")).toInstant().toEpochMilli()
        assertEquals(d(2), firstDayOf(created, emptySet(), ZoneId.of("Asia/Kolkata")))
    }

    @Test
    fun createdAfterToday_afterZoneChange_isZeroZero() {
        assertEquals(Completion(0, 0), daily(d(10), d(6), days(5)))
        assertEquals(Completion(0, 0), someDays(d(10), d(6), days(5)))
    }

    @Test
    fun firstDayOf_createdAt0030_rollover1_isPreviousDay() {
        val utc = ZoneId.of("UTC")
        val created = d(5).atTime(0, 30).atZone(utc).toInstant().toEpochMilli()
        assertEquals(d(4), firstDayOf(created, emptySet(), utc, rolloverHour = 1))
    }

    @Test
    fun firstDayOf_rollover0_unchanged() {
        val utc = ZoneId.of("UTC")
        val created = d(5).atTime(0, 30).atZone(utc).toInstant().toEpochMilli()
        assertEquals(d(5), firstDayOf(created, emptySet(), utc, rolloverHour = 0))
        assertEquals(d(5), firstDayOf(created, emptySet(), utc))
    }
}
