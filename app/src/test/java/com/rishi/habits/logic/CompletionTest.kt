package com.rishi.habits.logic

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.DayOfWeek.FRIDAY
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.WEDNESDAY
import java.time.LocalDate
import java.time.ZoneId

// Dec 2026: Tue 1 Dec. Weeks start Mon 30 Nov, 7, 14, 21.
class CompletionTest {

    private fun d(day: Int) = LocalDate.of(2026, 12, day)
    private fun days(vararg n: Int) = n.map { d(it) }.toSet()
    private val monWedFri = weekdayMask(MONDAY, WEDNESDAY, FRIDAY)

    private fun daily(first: LocalDate, today: LocalDate, done: Set<LocalDate>) =
        completion(FreqType.DAILY, 0, done, first, today)

    private fun someDays(first: LocalDate, today: LocalDate, done: Set<LocalDate>) =
        completion(FreqType.WEEKDAYS, monWedFri, done, first, today)

    private fun perWeek(first: LocalDate, today: LocalDate, done: Set<LocalDate>, target: Int = 3) =
        completion(FreqType.X_PER_WEEK, target, done, first, today)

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

    // X per week

    @Test
    fun perWeek_currentWeek_eachTickAddsOneOne() {
        assertEquals(Completion(2, 2), perWeek(d(7), d(10), days(7, 8)))
        assertEquals(Completion(0, 0), perWeek(d(7), d(10), emptySet()))
    }

    @Test
    fun perWeek_finishedWeekMet_doneOverDone() {
        assertEquals(Completion(3, 3), perWeek(d(7), d(14), days(7, 9, 11)))
    }

    @Test
    fun perWeek_extraTicksCount_fiveOfFive() {
        assertEquals(Completion(5, 5), perWeek(d(7), d(14), days(7, 8, 9, 10, 11)))
    }

    @Test
    fun perWeek_finishedWeekShort_addsShortfall() {
        val c = perWeek(d(7), d(14), days(7))
        assertEquals(Completion(1, 3), c)
        assertEquals(33, c.percent)
    }

    @Test
    fun perWeek_shortWeekThenMetWeek() {
        val c = perWeek(d(7), d(21), days(7, 14, 15, 16))
        assertEquals(Completion(4, 6), c)
        assertEquals(66, c.percent)
    }

    @Test
    fun perWeek_createdSunday_oneTick_isOneOne() {
        assertEquals(Completion(1, 1), perWeek(d(13), d(14), days(13)))
    }

    @Test
    fun perWeek_createdSunday_noTick_isZeroZero_percentZero() {
        val c = perWeek(d(13), d(14), emptySet())
        assertEquals(Completion(0, 0), c)
        assertEquals(0, c.percent)
    }

    @Test
    fun perWeek_createdWednesday_oneTick_countsOneOne_noShortfall() {
        assertEquals(Completion(1, 1), perWeek(d(9), d(14), days(10)))
        assertEquals(Completion(4, 4), perWeek(d(9), d(14), days(9, 10, 11, 12)))
    }

    @Test
    fun perWeek_createdWednesday_noTick_noShortfall() {
        val c = perWeek(d(9), d(14), emptySet())
        assertEquals(Completion(0, 0), c)
        assertEquals(0, c.percent)
    }

    @Test
    fun perWeek_createdWednesday_secondWeekNotExempt() {
        assertEquals(Completion(2, 4), perWeek(d(9), d(21), days(10, 14)))
    }

    @Test
    fun perWeek_createdMonday_normalRule() {
        assertEquals(Completion(1, 3), perWeek(d(7), d(14), days(7)))
    }

    @Test
    fun perWeek_createdMidWeek_stillCurrentWeek_onlyTicks() {
        assertEquals(Completion(1, 1), perWeek(d(9), d(11), days(9)))
    }

    // Edge cases

    @Test
    fun perWeek_targetSeven_createdMondayFullWeek_createdSundayPartial() {
        assertEquals(Completion(1, 7), perWeek(d(7), d(14), days(7), target = 7))
        assertEquals(Completion(0, 0), perWeek(d(13), d(14), emptySet(), target = 7))
        assertEquals(Completion(1, 1), perWeek(d(13), d(14), days(13), target = 7))
    }

    @Test
    fun perWeek_doneDatesAfterToday_ignored() {
        assertEquals(Completion(1, 1), perWeek(d(7), d(10), days(7, 12, 20)))
        // Finished week is not helped by a future tick either.
        assertEquals(Completion(1, 3), perWeek(d(7), d(14), days(7, 20)))
    }

    @Test
    fun perWeek_weekStraddlingNovToDec_groupsMonToSun() {
        val nov30 = LocalDate.of(2026, 11, 30)
        // Mon 30 Nov and Sun 6 Dec are one week: done 2, short of 3.
        assertEquals(Completion(2, 3), completion(FreqType.X_PER_WEEK, 3, setOf(nov30, d(6)), nov30, d(7)))
        // Created Sat 28 Nov: that week needs 0; Nov 28 counts, the Dec week (2 of 3) adds shortfall.
        val nov28 = LocalDate.of(2026, 11, 28)
        assertEquals(Completion(3, 4), completion(FreqType.X_PER_WEEK, 3, setOf(nov28, d(1), d(2)), nov28, d(7)))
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
        // Different week: first week is after this week.
        assertEquals(Completion(0, 0), perWeek(d(10), d(6), days(5)))
        // Same week: firstDay Wed 9, today Mon 7.
        assertEquals(Completion(0, 0), perWeek(d(9), d(7), days(7)))
    }
}
