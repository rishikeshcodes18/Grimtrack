package com.rishi.habits.ui.today

import com.rishi.habits.data.FakeHabitDao
import com.rishi.habits.data.HabitEntity
import com.rishi.habits.data.HabitRepository
import com.rishi.habits.logic.FreqType
import com.rishi.habits.logic.weekdayMask
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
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
import java.time.DayOfWeek
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class TodayViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private lateinit var dao: FakeHabitDao
    private lateinit var repo: HabitRepository
    private var today = LocalDate.of(2026, 12, 1)

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        dao = FakeHabitDao()
        repo = HabitRepository(dao) { 1_000L }
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    // Collects state like the screen does, so WhileSubscribed keeps it live.
    private fun TestScope.newViewModel() = TodayViewModel(repo) { today }.also { vm ->
        backgroundScope.launch { vm.state.collect {} }
    }

    private fun habit(
        name: String,
        archived: Boolean = false,
        freqType: FreqType = FreqType.DAILY,
        freqDays: Int = 0,
    ) = HabitEntity(
        name = name,
        icon = "ic_walk",
        color = 0,
        freqType = freqType.dbValue,
        freqDays = freqDays,
        reminderTime = null,
        archived = archived,
        createdAt = 0L,
        updatedAt = 0L,
    )

    @Test
    fun initialState_listsActiveHabitsNotDone() = runTest(dispatcher) {
        repo.addHabit(habit("Walk"))
        repo.addHabit(habit("Read"))
        val vm = newViewModel()
        advanceUntilIdle()
        val state = vm.state.value
        assertEquals(today, state.date)
        assertEquals(listOf("Walk", "Read"), state.habits.map { it.habit.name })
        assertTrue(state.habits.none { it.done })
    }

    @Test
    fun onToggle_notDone_marksDoneForToday() = runTest(dispatcher) {
        val id = repo.addHabit(habit("Walk"))
        val vm = newViewModel()
        vm.onToggle(id)
        advanceUntilIdle()
        assertEquals(listOf(today.toEpochDay()), dao.logs.value.filter { it.habitId == id }.map { it.date })
        assertTrue(vm.state.value.habits.single().done)
    }

    @Test
    fun onToggle_done_undoes() = runTest(dispatcher) {
        val id = repo.addHabit(habit("Walk"))
        val vm = newViewModel()
        vm.onToggle(id)
        advanceUntilIdle()
        vm.onToggle(id)
        advanceUntilIdle()
        assertTrue(dao.logs.value.isEmpty())
        assertFalse(vm.state.value.habits.single().done)
    }

    @Test
    fun archivedHabit_notListed() = runTest(dispatcher) {
        repo.addHabit(habit("Walk"))
        repo.addHabit(habit("Old", archived = true))
        val vm = newViewModel()
        advanceUntilIdle()
        assertEquals(listOf("Walk"), vm.state.value.habits.map { it.habit.name })
    }

    @Test
    fun doneYesterday_notDoneToday() = runTest(dispatcher) {
        val id = repo.addHabit(habit("Walk"))
        repo.markDone(id, today.minusDays(1))
        val vm = newViewModel()
        advanceUntilIdle()
        assertFalse(vm.state.value.habits.single().done)
    }

    @Test
    fun refreshDate_nextDay_resetsDoneState() = runTest(dispatcher) {
        val id = repo.addHabit(habit("Walk"))
        val vm = newViewModel()
        vm.onToggle(id)
        advanceUntilIdle()
        assertTrue(vm.state.value.habits.single().done)
        today = today.plusDays(1)
        vm.refreshDate()
        advanceUntilIdle()
        assertEquals(LocalDate.of(2026, 12, 2), vm.state.value.date)
        assertFalse(vm.state.value.habits.single().done)
    }

    @Test
    fun onToggle_afterMidnightWithoutResume_noWriteAndDateRefreshed() = runTest(dispatcher) {
        val id = repo.addHabit(habit("Walk"))
        val vm = newViewModel()
        advanceUntilIdle()
        today = today.plusDays(1)
        vm.onToggle(id)
        advanceUntilIdle()
        assertTrue(dao.logs.value.isEmpty())
        assertEquals(LocalDate.of(2026, 12, 2), vm.state.value.date)
    }

    @Test
    fun onToggle_secondTapWhileWriteInFlight_ignored() = runTest(dispatcher) {
        val id = repo.addHabit(habit("Walk"))
        val vm = newViewModel()
        advanceUntilIdle()
        val gate = CompletableDeferred<Unit>()
        dao.insertLogGate = gate
        vm.onToggle(id)
        vm.onToggle(id)
        gate.complete(Unit)
        advanceUntilIdle()
        assertEquals(1, dao.insertLogCalls)
        assertTrue(vm.state.value.habits.single().done)
        vm.onToggle(id)
        advanceUntilIdle()
        assertFalse(vm.state.value.habits.single().done)
    }

    @Test
    fun beforeFirstEmission_stateIsLoading() = runTest(dispatcher) {
        repo.addHabit(habit("Walk"))
        // Queued dispatcher: collection has not run yet, like Room before its first emission.
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val vm = newViewModel()
        assertTrue(vm.state.value.loading)
        advanceUntilIdle()
        assertFalse(vm.state.value.loading)
        assertEquals(listOf("Walk"), vm.state.value.habits.map { it.habit.name })
    }

    // After the 5s stop timeout the last list is dropped, so a deleted habit does not flash on return.
    @Test
    fun afterStopTimeout_cachedListDropped() = runTest(dispatcher) {
        repo.addHabit(habit("Walk"))
        val vm = TodayViewModel(repo) { today }
        val job = backgroundScope.launch { vm.state.collect {} }
        advanceUntilIdle()
        assertEquals(listOf("Walk"), vm.state.value.habits.map { it.habit.name })
        job.cancel()
        advanceTimeBy(5_001)
        assertTrue(vm.state.value.loading)
        assertTrue(vm.state.value.habits.isEmpty())
    }

    // today = Tue 1 Dec 2026.
    private val monWed = weekdayMask(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY)

    @Test
    fun weekdayHabit_notScheduledToday_hidden() = runTest(dispatcher) {
        repo.addHabit(habit("Gym", freqType = FreqType.WEEKDAYS, freqDays = monWed))
        repo.addHabit(habit("Walk"))
        val vm = newViewModel()
        advanceUntilIdle()
        assertEquals(listOf("Walk"), vm.state.value.habits.map { it.habit.name })
    }

    @Test
    fun weekdayHabit_scheduledToday_shown() = runTest(dispatcher) {
        repo.addHabit(habit("Gym", freqType = FreqType.WEEKDAYS, freqDays = weekdayMask(DayOfWeek.TUESDAY)))
        val vm = newViewModel()
        advanceUntilIdle()
        assertEquals(listOf("Gym"), vm.state.value.habits.map { it.habit.name })
    }

    @Test
    fun refreshDate_toScheduledDay_showsWeekdayHabit() = runTest(dispatcher) {
        repo.addHabit(habit("Gym", freqType = FreqType.WEEKDAYS, freqDays = monWed))
        val vm = newViewModel()
        advanceUntilIdle()
        assertTrue(vm.state.value.habits.isEmpty())
        today = today.plusDays(1)
        vm.refreshDate()
        advanceUntilIdle()
        assertEquals(listOf("Gym"), vm.state.value.habits.map { it.habit.name })
    }

    @Test
    fun weekdayHabit_doneTodayButUnscheduled_stillShown() = runTest(dispatcher) {
        val id = repo.addHabit(habit("Gym", freqType = FreqType.WEEKDAYS, freqDays = monWed))
        repo.markDone(id, today)
        val vm = newViewModel()
        advanceUntilIdle()
        assertTrue(vm.state.value.habits.single().done)
    }

    @Test
    fun xPerWeekHabit_shownEveryDay() = runTest(dispatcher) {
        repo.addHabit(habit("Swim", freqType = FreqType.X_PER_WEEK, freqDays = 3))
        val vm = newViewModel()
        (0L..6L).forEach { day ->
            today = LocalDate.of(2026, 11, 30).plusDays(day)
            vm.refreshDate()
            advanceUntilIdle()
            assertEquals(listOf("Swim"), vm.state.value.habits.map { it.habit.name })
        }
    }
}
