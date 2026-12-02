package com.rishi.habits.ui.history

import com.rishi.habits.data.FakeHabitDao
import com.rishi.habits.data.HabitEntity
import com.rishi.habits.data.HabitLogEntity
import com.rishi.habits.data.HabitRepository
import com.rishi.habits.logic.FreqType
import com.rishi.habits.logic.Streak
import com.rishi.habits.provider.HabitContract.Status
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private lateinit var dao: FakeHabitDao
    private lateinit var repo: HabitRepository
    private val today = LocalDate.of(2026, 12, 1)
    private val december = YearMonth.of(2026, 12)

    // Repository clock: createdAt of new habits.
    private var now = millis(LocalDate.of(2026, 11, 1))

    private fun millis(date: LocalDate) = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        dao = FakeHabitDao()
        repo = HabitRepository(dao) { now }
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.newViewModel(
        habitId: Long,
        clock: () -> LocalDate = { today },
        zone: ZoneId = ZoneOffset.UTC,
    ) = HistoryViewModel(repo, habitId, clock, zone).also { vm ->
            backgroundScope.launch { vm.state.collect {} }
        }

    private suspend fun addHabit(freqType: FreqType = FreqType.DAILY, freqDays: Int = 0) = repo.addHabit(
        HabitEntity(
            name = "Walk",
            icon = "ic_walk",
            color = 0,
            freqType = freqType.dbValue,
            freqDays = freqDays,
            reminderTime = null,
            createdAt = 0L,
            updatedAt = 0L,
        )
    )

    @Test
    fun sevenSeededDays_streakSevenBestSeven() = runTest(dispatcher) {
        val id = addHabit()
        (0L..6L).forEach { repo.markDone(id, today.minusDays(it)) }
        val vm = newViewModel(id)
        advanceUntilIdle()
        val state = vm.state.value
        assertFalse(state.loading)
        assertEquals("Walk", state.habit?.name)
        assertEquals(Streak(7, 7), state.streak)
    }

    @Test
    fun brokenStreak_keepsBest() = runTest(dispatcher) {
        val id = addHabit()
        (8L..12L).forEach { repo.markDone(id, today.minusDays(it)) }
        (0L..1L).forEach { repo.markDone(id, today.minusDays(it)) }
        val vm = newViewModel(id)
        advanceUntilIdle()
        assertEquals(Streak(2, 5), vm.state.value.streak)
    }

    @Test
    fun markDoneElsewhere_updatesStreak() = runTest(dispatcher) {
        val id = addHabit()
        repo.markDone(id, today.minusDays(1))
        val vm = newViewModel(id)
        advanceUntilIdle()
        assertEquals(1, vm.state.value.streak.current)
        repo.markDone(id, today)
        advanceUntilIdle()
        assertEquals(2, vm.state.value.streak.current)
        assertTrue(vm.state.value.days.filterNotNull().single { it.date == today }.done)
    }

    @Test
    fun perWeekHabit_streakUnitIsWeeks() = runTest(dispatcher) {
        val perWeek = addHabit(FreqType.X_PER_WEEK, 2)
        val daily = addHabit()
        val weeksVm = newViewModel(perWeek)
        val daysVm = newViewModel(daily)
        advanceUntilIdle()
        assertTrue(weeksVm.state.value.streakInWeeks)
        assertFalse(daysVm.state.value.streakInWeeks)
    }

    @Test
    fun startsOnTodaysMonth_nextDisabled() = runTest(dispatcher) {
        val vm = newViewModel(addHabit())
        advanceUntilIdle()
        val state = vm.state.value
        assertEquals(december, state.month)
        assertFalse(state.canGoForward)
        assertTrue(state.canGoBack)
        assertEquals(35, state.days.size)
        vm.nextMonth()
        assertEquals(december, vm.state.value.month)
    }

    @Test
    fun previousMonth_stopsAtFirstDayMonth() = runTest(dispatcher) {
        now = millis(LocalDate.of(2026, 10, 15))
        val vm = newViewModel(addHabit())
        advanceUntilIdle()
        vm.previousMonth()
        assertEquals(YearMonth.of(2026, 11), vm.state.value.month)
        assertTrue(vm.state.value.canGoForward)
        vm.previousMonth()
        assertEquals(YearMonth.of(2026, 10), vm.state.value.month)
        assertFalse(vm.state.value.canGoBack)
        vm.previousMonth()
        assertEquals(YearMonth.of(2026, 10), vm.state.value.month)
        vm.nextMonth()
        assertEquals(YearMonth.of(2026, 11), vm.state.value.month)
    }

    @Test
    fun doneLogBeforeCreatedAt_extendsRange() = runTest(dispatcher) {
        val id = addHabit()
        repo.markDone(id, LocalDate.of(2026, 9, 20))
        val vm = newViewModel(id)
        advanceUntilIdle()
        repeat(5) { vm.previousMonth() }
        val state = vm.state.value
        assertEquals(YearMonth.of(2026, 9), state.month)
        assertFalse(state.canGoBack)
        val days = state.days.filterNotNull().associateBy { it.date }
        assertTrue(days.getValue(LocalDate.of(2026, 9, 20)).inRange)
        assertFalse(days.getValue(LocalDate.of(2026, 9, 19)).inRange)
    }

    @Test
    fun skipLog_notShownAsDone() = runTest(dispatcher) {
        val id = addHabit()
        dao.insertLog(HabitLogEntity(habitId = id, date = today.toEpochDay(), status = Status.SKIP, updatedAt = 0L))
        val vm = newViewModel(id)
        advanceUntilIdle()
        assertTrue(vm.state.value.days.filterNotNull().none { it.done })
        assertEquals(Streak(0, 0), vm.state.value.streak)
    }

    @Test
    fun habitDeleted_gone() = runTest(dispatcher) {
        val id = addHabit()
        val vm = newViewModel(id)
        advanceUntilIdle()
        assertFalse(vm.state.value.gone)
        repo.deleteHabit(repo.getHabit(id)!!)
        advanceUntilIdle()
        assertTrue(vm.state.value.gone)
    }

    @Test
    fun unknownId_gone() = runTest(dispatcher) {
        val vm = newViewModel(999L)
        advanceUntilIdle()
        assertTrue(vm.state.value.gone)
        assertFalse(vm.state.value.loading)
    }

    @Test
    fun notNavigated_monthFollowsClockAcrossMonthBoundary() = runTest(dispatcher) {
        var clock = LocalDate.of(2026, 11, 30)
        val id = addHabit()
        val vm = newViewModel(id, clock = { clock })
        advanceUntilIdle()
        assertEquals(YearMonth.of(2026, 11), vm.state.value.month)
        clock = today
        repo.markDone(id, today)
        advanceUntilIdle()
        assertEquals(december, vm.state.value.month)
        assertFalse(vm.state.value.canGoForward)
    }

    @Test
    fun navigated_keepsChosenMonthWhenClockMoves() = runTest(dispatcher) {
        now = millis(LocalDate.of(2026, 10, 1))
        var clock = LocalDate.of(2026, 11, 30)
        val id = addHabit()
        val vm = newViewModel(id, clock = { clock })
        advanceUntilIdle()
        vm.previousMonth()
        clock = today
        repo.markDone(id, today)
        advanceUntilIdle()
        assertEquals(YearMonth.of(2026, 10), vm.state.value.month)
    }

    @Test
    fun createdLateUtc_firstDayIsNextDateInZone() = runTest(dispatcher) {
        // 1 Nov 23:30 UTC = 2 Nov 05:00 at +05:30.
        now = LocalDate.of(2026, 11, 1).atTime(23, 30).toInstant(ZoneOffset.UTC).toEpochMilli()
        val vm = newViewModel(addHabit(), zone = ZoneOffset.ofHoursMinutes(5, 30))
        advanceUntilIdle()
        vm.previousMonth()
        val state = vm.state.value
        assertEquals(YearMonth.of(2026, 11), state.month)
        assertFalse(state.canGoBack)
        val days = state.days.filterNotNull().associateBy { it.date }
        assertFalse(days.getValue(LocalDate.of(2026, 11, 1)).inRange)
        assertTrue(days.getValue(LocalDate.of(2026, 11, 2)).inRange)
    }

    // Same first-week rule as Today: created Sun 13 Dec, partial week adds nothing.
    @Test
    fun perWeek_createdSunday_streakMatchesToday() = runTest(dispatcher) {
        now = millis(LocalDate.of(2026, 12, 13))
        val id = addHabit(FreqType.X_PER_WEEK, 3)
        repo.markDone(id, LocalDate.of(2026, 12, 13))
        val vm = newViewModel(id, clock = { LocalDate.of(2026, 12, 14) })
        advanceUntilIdle()
        assertEquals(0, vm.state.value.streak.current)
    }
}
