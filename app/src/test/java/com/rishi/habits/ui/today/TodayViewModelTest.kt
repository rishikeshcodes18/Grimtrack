package com.rishi.habits.ui.today

import com.rishi.habits.data.FakeHabitDao
import com.rishi.habits.data.HabitEntity
import com.rishi.habits.data.HabitRepository
import com.rishi.habits.logic.Completion
import com.rishi.habits.logic.FreqType
import com.rishi.habits.logic.HeatCell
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
import java.time.ZoneOffset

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
    fun legacyPerWeekHabit_shownEveryDay() = runTest(dispatcher) {
        dao.insertHabit(habit("Swim").copy(freqType = "x_per_week", freqDays = 3))
        val vm = newViewModel()
        (0L..6L).forEach { day ->
            today = LocalDate.of(2026, 11, 30).plusDays(day)
            vm.refreshDate()
            advanceUntilIdle()
            assertEquals(listOf("Swim"), vm.state.value.habits.map { it.habit.name })
        }
    }

    // M3.1: streak badge and month heatmap per row. Zone UTC. Dec 2026 grid: Dec d = index d.

    private fun TestScope.newUtcViewModel() = TodayViewModel(repo, { ZoneOffset.UTC }) { today }.also { vm ->
        backgroundScope.launch { vm.state.collect {} }
    }

    private fun epochMillis(date: LocalDate) = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    private fun dec(day: Int) = LocalDate.of(2026, 12, day)

    @Test
    fun sevenSeededDays_rowStreakSeven_sevenDoneCells() = runTest(dispatcher) {
        today = dec(15)
        val id = repo.addHabit(habit("Walk"))
        (9..15).forEach { repo.markDone(id, dec(it)) }
        val vm = newUtcViewModel()
        advanceUntilIdle()
        val row = vm.state.value.habits.single()
        assertEquals(7, row.streak)
        (9..15).forEach { assertEquals("index $it", HeatCell.DONE, row.heatmap[it]) }
        assertEquals(7, row.heatmap.count { it == HeatCell.DONE })
    }

    @Test
    fun markDone_updatesStreakAndTodayCell() = runTest(dispatcher) {
        today = dec(15)
        val id = repo.addHabit(habit("Walk"))
        repo.markDone(id, dec(14))
        val vm = newUtcViewModel()
        advanceUntilIdle()
        assertEquals(HeatCell.DUE, vm.state.value.habits.single().heatmap[15])
        assertEquals(1, vm.state.value.habits.single().streak)
        vm.onToggle(id)
        advanceUntilIdle()
        assertEquals(HeatCell.DONE, vm.state.value.habits.single().heatmap[15])
        assertEquals(2, vm.state.value.habits.single().streak)
        vm.onToggle(id)
        advanceUntilIdle()
        assertEquals(HeatCell.DUE, vm.state.value.habits.single().heatmap[15])
        assertEquals(1, vm.state.value.habits.single().streak)
    }

    @Test
    fun createdLate_heatmapEmptyBeforeCreatedDay() = runTest(dispatcher) {
        today = dec(15)
        dao.insertHabit(habit("Walk").copy(createdAt = epochMillis(dec(10))))
        val vm = newUtcViewModel()
        advanceUntilIdle()
        val cells = vm.state.value.habits.single().heatmap
        (0..9).forEach { assertEquals("index $it", HeatCell.BEFORE, cells[it]) }
        assertEquals(HeatCell.DUE, cells[10])
    }

    @Test
    fun refreshDate_firstOfNextMonth_resetsGrid() = runTest(dispatcher) {
        today = dec(31)
        val id = repo.addHabit(habit("Walk"))
        repo.markDone(id, today)
        val vm = newUtcViewModel()
        advanceUntilIdle()
        assertEquals(HeatCell.DONE, vm.state.value.habits.single().heatmap[31])
        today = LocalDate.of(2027, 1, 1)
        vm.refreshDate()
        advanceUntilIdle()
        val cells = vm.state.value.habits.single().heatmap
        assertEquals(0, cells.count { it == HeatCell.DONE })
        assertEquals(HeatCell.DUE, cells[4])
    }

    // Fix 7: 23:30 UTC on Dec 1 is Dec 2 at +05:30, so Dec 1 is before the first day.
    @Test
    fun createdLateUtc_firstDayIsNextDateInZone() = runTest(dispatcher) {
        today = dec(3)
        dao.insertHabit(habit("Walk").copy(createdAt = lateDec1Utc))
        val vm = TodayViewModel(repo, { ZoneOffset.ofHoursMinutes(5, 30) }) { today }
        backgroundScope.launch { vm.state.collect {} }
        advanceUntilIdle()
        val cells = vm.state.value.habits.single().heatmap
        assertEquals(HeatCell.BEFORE, cells[1])
        assertEquals(HeatCell.DUE, cells[2])
    }

    // Fix 4: the zone is read on every mapping, not once.
    @Test
    fun zone_readEachTime() = runTest(dispatcher) {
        today = dec(3)
        var zone: java.time.ZoneId = ZoneOffset.UTC
        dao.insertHabit(habit("Walk").copy(createdAt = lateDec1Utc))
        val vm = TodayViewModel(repo, { zone }) { today }
        backgroundScope.launch { vm.state.collect {} }
        advanceUntilIdle()
        assertEquals(HeatCell.DUE, vm.state.value.habits.single().heatmap[1])
        zone = ZoneOffset.ofHoursMinutes(5, 30)
        today = dec(4)
        vm.refreshDate()
        advanceUntilIdle()
        assertEquals(HeatCell.BEFORE, vm.state.value.habits.single().heatmap[1])
    }

    private val lateDec1Utc = LocalDate.of(2026, 12, 1).atTime(23, 30).toInstant(ZoneOffset.UTC).toEpochMilli()

    @Test
    fun oneLogsFlowForAllRows() = runTest(dispatcher) {
        repo.addHabit(habit("Walk"))
        repo.addHabit(habit("Read"))
        repo.addHabit(habit("Swim"))
        val vm = newUtcViewModel()
        advanceUntilIdle()
        assertEquals(3, vm.state.value.habits.size)
        assertEquals(1, dao.observeDoneLogsCalls)
        assertEquals(0, dao.observeLogsForHabitCalls)
    }

    // Completion: all-time done/live since the first day (created Dec 1 UTC).
    private suspend fun addCreatedDec1(name: String = "Walk", freqType: FreqType = FreqType.DAILY, freqDays: Int = 0, created: LocalDate = dec(1)) =
        dao.insertHabit(habit(name, freqType = freqType, freqDays = freqDays).copy(createdAt = epochMillis(created)))

    @Test
    fun row_completion_fromLogs() = runTest(dispatcher) {
        today = dec(6)
        val id = addCreatedDec1()
        listOf(1, 2, 4).forEach { repo.markDone(id, dec(it)) }
        val vm = newUtcViewModel()
        advanceUntilIdle()
        assertEquals(Completion(3, 5), vm.state.value.habits.single().completion)
    }

    @Test
    fun toggleToday_completionUpOneOne_untickBack() = runTest(dispatcher) {
        today = dec(6)
        val id = addCreatedDec1()
        listOf(1, 2, 4).forEach { repo.markDone(id, dec(it)) }
        val vm = newUtcViewModel()
        advanceUntilIdle()
        vm.onToggle(id)
        advanceUntilIdle()
        assertEquals(Completion(4, 6), vm.state.value.habits.single().completion)
        vm.onToggle(id)
        advanceUntilIdle()
        assertEquals(Completion(3, 5), vm.state.value.habits.single().completion)
    }

    @Test
    fun legacyPerWeek_rowIsDaily_streakDaysCompletionDaily() = runTest(dispatcher) {
        today = dec(14)
        val id = dao.insertHabit(
            habit("Swim").copy(freqType = "x_per_week", freqDays = 3, createdAt = epochMillis(dec(13)))
        )
        repo.markDone(id, dec(13))
        repo.markDone(id, dec(14))
        val vm = newUtcViewModel()
        advanceUntilIdle()
        val row = vm.state.value.habits.single()
        assertEquals(2, row.streak)
        assertEquals(Completion(2, 2), row.completion)
        assertTrue(row.heatmap.none { it == HeatCell.OFF })
    }

    // ---- M3.2: selection, delete many, reorder ----

    private suspend fun TestScope.threeHabits(): Triple<TodayViewModel, List<Long>, FakeHabitDao> {
        val ids = listOf("A", "B", "C").map { repo.addHabit(habit(it)) }
        val vm = newViewModel()
        advanceUntilIdle()
        return Triple(vm, ids, dao)
    }

    private fun TodayViewModel.order() = state.value.habits.map { it.habit.id }

    @Test
    fun longPress_entersSelection_withThatCard() = runTest(dispatcher) {
        val (vm, ids) = threeHabits()
        assertFalse(vm.state.value.selecting)
        vm.onLongPress(ids[1])
        assertEquals(setOf(ids[1]), vm.state.value.selected)
        assertTrue(vm.state.value.selecting)
    }

    @Test
    fun selecting_tapTogglesCard_andLongPressToo() = runTest(dispatcher) {
        val (vm, ids) = threeHabits()
        vm.onLongPress(ids[0])
        vm.onSelectToggle(ids[1])
        assertEquals(setOf(ids[0], ids[1]), vm.state.value.selected)
        vm.onSelectToggle(ids[1])
        assertEquals(setOf(ids[0]), vm.state.value.selected)
        vm.onLongPress(ids[2])
        assertEquals(setOf(ids[0], ids[2]), vm.state.value.selected)
        vm.onLongPress(ids[2])
        assertEquals(setOf(ids[0]), vm.state.value.selected)
    }

    @Test
    fun notSelecting_selectToggle_isIgnored() = runTest(dispatcher) {
        val (vm, ids) = threeHabits()
        vm.onSelectToggle(ids[0])
        assertFalse(vm.state.value.selecting)
    }

    @Test
    fun deselectLast_endsSelection() = runTest(dispatcher) {
        val (vm, ids) = threeHabits()
        vm.onLongPress(ids[0])
        vm.onSelectToggle(ids[0])
        assertFalse(vm.state.value.selecting)
        assertTrue(vm.state.value.selected.isEmpty())
    }

    @Test
    fun clearSelection_endsSelection() = runTest(dispatcher) {
        val (vm, ids) = threeHabits()
        vm.onLongPress(ids[0])
        vm.onSelectToggle(ids[1])
        vm.clearSelection()
        assertFalse(vm.state.value.selecting)
    }

    @Test
    fun onToggle_ignoredWhileSelecting() = runTest(dispatcher) {
        val (vm, ids) = threeHabits()
        vm.onLongPress(ids[0])
        vm.onToggle(ids[1])
        advanceUntilIdle()
        assertTrue(dao.logs.value.isEmpty())
        assertEquals(0, dao.insertLogCalls)
    }

    @Test
    fun deleteSelected_oneBatchedCall_logsGone_selectionEnds() = runTest(dispatcher) {
        val (vm, ids) = threeHabits()
        ids.forEach { repo.markDone(it, today) }
        vm.onLongPress(ids[0])
        vm.onSelectToggle(ids[1])
        vm.deleteSelected()
        advanceUntilIdle()
        assertEquals(1, dao.deleteHabitsCalls)
        assertEquals(listOf(ids[2]), dao.habits.value.map { it.id })
        assertEquals(listOf(ids[2]), dao.logs.value.map { it.habitId })
        assertFalse(vm.state.value.selecting)
        assertEquals(listOf(ids[2]), vm.order())
    }

    @Test
    fun deleteSelected_doubleTap_oneCall() = runTest(dispatcher) {
        val (vm, ids) = threeHabits()
        dao.deleteHabitsGate = CompletableDeferred()
        vm.onLongPress(ids[0])
        vm.deleteSelected()
        vm.deleteSelected()
        dao.deleteHabitsGate!!.complete(Unit)
        advanceUntilIdle()
        assertEquals(1, dao.deleteHabitsCalls)
    }

    @Test
    fun deleteSelected_nothingSelected_noCall() = runTest(dispatcher) {
        val (vm) = threeHabits()
        vm.deleteSelected()
        advanceUntilIdle()
        assertEquals(0, dao.deleteHabitsCalls)
    }

    @Test
    fun selection_prunedWhenRowLeavesList() = runTest(dispatcher) {
        val (vm, ids) = threeHabits()
        vm.onLongPress(ids[0])
        vm.onSelectToggle(ids[1])
        repo.deleteHabit(repo.getHabit(ids[0])!!)
        advanceUntilIdle()
        assertEquals(setOf(ids[1]), vm.state.value.selected)
        repo.deleteHabit(repo.getHabit(ids[1])!!)
        advanceUntilIdle()
        assertFalse(vm.state.value.selecting)
    }

    @Test
    fun onMove_persistsSortOrder_updatedAtAndSyncedSet() = runTest(dispatcher) {
        val (vm, ids) = threeHabits()
        val (a, b, c) = ids
        vm.onMove(listOf(c, a, b))
        advanceUntilIdle()
        assertEquals(listOf(c, a, b), vm.order())
        val saved = dao.habits.value.associateBy { it.id }
        assertEquals(listOf(0, 1, 2), listOf(c, a, b).map { saved.getValue(it).sortOrder })
        assertTrue(listOf(a, b, c).all { saved.getValue(it).updatedAt == 1_000L && !saved.getValue(it).synced })
    }

    @Test
    fun onMove_hiddenHabitKeepsSlot() = runTest(dispatcher) {
        // today = Tue 1 Dec 2026: the Monday-only habit is not due, so it is hidden.
        val a = repo.addHabit(habit("A"))
        val hidden = repo.addHabit(habit("Mon", freqType = FreqType.WEEKDAYS, freqDays = weekdayMask(DayOfWeek.MONDAY)))
        val b = repo.addHabit(habit("B"))
        val vm = newViewModel()
        advanceUntilIdle()
        assertEquals(listOf(a, b), vm.order())
        vm.onMove(listOf(b, a))
        advanceUntilIdle()
        assertEquals(listOf(b, a), vm.order())
        assertEquals(listOf(b, hidden, a), dao.getAllHabitsOrdered().map { it.id })
    }

    @Test
    fun onMove_noFlickerBackToOldOrder() = runTest(dispatcher) {
        val (vm, ids) = threeHabits()
        val (a, b, c) = ids
        dao.updateHabitsGate = CompletableDeferred()
        vm.onMove(listOf(b, a, c))
        advanceUntilIdle()
        assertEquals(listOf(b, a, c), vm.order())
        dao.updateHabitsGate!!.complete(Unit)
        advanceUntilIdle()
        assertEquals(listOf(b, a, c), vm.order())
    }

    @Test
    fun onMove_ignoredWhileSelecting() = runTest(dispatcher) {
        val (vm, ids) = threeHabits()
        vm.onLongPress(ids[0])
        vm.onMove(listOf(ids[2], ids[1], ids[0]))
        vm.moveBy(ids[0], 1)
        advanceUntilIdle()
        assertEquals(0, dao.updateHabitsCalls)
        assertEquals(ids, vm.order())
    }

    @Test
    fun onMove_sameOrder_noWrite() = runTest(dispatcher) {
        val (vm, ids) = threeHabits()
        vm.onMove(ids)
        advanceUntilIdle()
        assertEquals(0, dao.updateHabitsCalls)
    }

    @Test
    fun moveBy_up_down_edgesNoOp() = runTest(dispatcher) {
        val (vm, ids) = threeHabits()
        val (a, b, c) = ids
        vm.moveBy(a, -1)
        vm.moveBy(c, 1)
        advanceUntilIdle()
        assertEquals(0, dao.updateHabitsCalls)
        vm.moveBy(b, -1)
        advanceUntilIdle()
        assertEquals(listOf(b, a, c), vm.order())
        vm.moveBy(b, 1)
        advanceUntilIdle()
        assertEquals(listOf(a, b, c), vm.order())
    }

    @Test
    fun addHabit_goesToBottom() = runTest(dispatcher) {
        val (vm, ids) = threeHabits()
        vm.onMove(listOf(ids[2], ids[1], ids[0]))
        advanceUntilIdle()
        val d = repo.addHabit(habit("D"))
        advanceUntilIdle()
        assertEquals(listOf(ids[2], ids[1], ids[0], d), vm.order())
    }

    @Test
    fun selection_leavesAndReturns_notSelectedAgain() = runTest(dispatcher) {
        val (vm, ids) = threeHabits()
        vm.onLongPress(ids[0])
        advanceUntilIdle()
        val habit = repo.getHabit(ids[0])!!
        repo.updateHabit(habit.copy(archived = true))
        advanceUntilIdle()
        assertFalse(vm.state.value.selecting)
        repo.updateHabit(repo.getHabit(ids[0])!!.copy(archived = false))
        advanceUntilIdle()
        assertTrue(ids[0] in vm.order())
        assertFalse(vm.state.value.selecting)
        assertTrue(vm.state.value.selected.isEmpty())
    }

    @Test
    fun onMove_saveFails_noCrash_orderKept() = runTest(dispatcher) {
        val (vm, ids) = threeHabits()
        dao.updateHabitsError = IllegalStateException("disk full")
        vm.onMove(listOf(ids[2], ids[1], ids[0]))
        advanceUntilIdle()
        assertEquals(ids, vm.order())
        // A later drop still works.
        dao.updateHabitsError = null
        vm.onMove(listOf(ids[1], ids[0], ids[2]))
        advanceUntilIdle()
        assertEquals(listOf(ids[1], ids[0], ids[2]), vm.order())
    }

    // M4 settings: week start and rollover.
    private val settings = com.rishi.habits.data.FakeSettingsRepository()

    private fun TestScope.settingsViewModel(zone: ZoneOffset = ZoneOffset.UTC) =
        TodayViewModel(repo, { zone }, settings.settings) { today }.also { vm ->
            backgroundScope.launch { vm.state.collect {} }
        }

    @Test
    fun weekStartSunday_heatmapLeadingShifts() = runTest(dispatcher) {
        repo.addHabit(habit("Walk"))
        val vm = settingsViewModel()
        advanceUntilIdle()
        // Dec 1 2026 is a Tuesday: Monday-first leading 1, Sunday-first leading 2.
        assertEquals(HeatCell.BEFORE, vm.state.value.habits.single().heatmap[0])
        assertEquals(HeatCell.DUE, vm.state.value.habits.single().heatmap[1])
        settings.update { it.copy(weekStart = DayOfWeek.SUNDAY) }
        advanceUntilIdle()
        val cells = vm.state.value.habits.single().heatmap
        assertEquals(listOf(HeatCell.BEFORE, HeatCell.BEFORE, HeatCell.DUE), cells.take(3))
    }

    @Test
    fun settingsChange_rowsRecomputeWithoutResume() = runTest(dispatcher) {
        repo.addHabit(habit("Walk"))
        val vm = settingsViewModel()
        advanceUntilIdle()
        val before = vm.state.value.habits.single().heatmap
        settings.update { it.copy(weekStart = DayOfWeek.SUNDAY) }
        advanceUntilIdle()
        assertFalse(before == vm.state.value.habits.single().heatmap)
    }

    @Test
    fun rolloverChange_refreshesDate() = runTest(dispatcher) {
        repo.addHabit(habit("Walk"))
        val vm = settingsViewModel()
        advanceUntilIdle()
        assertEquals(LocalDate.of(2026, 12, 1), vm.state.value.date)
        // At 00:30 a rollover of 1 makes it still yesterday.
        today = LocalDate.of(2026, 11, 30)
        settings.update { it.copy(rolloverHour = 1) }
        advanceUntilIdle()
        assertEquals(LocalDate.of(2026, 11, 30), vm.state.value.date)
    }

    @Test
    fun rollover1_createdAt0030_firstDayIsPreviousDay() = runTest(dispatcher) {
        // Created Dec 2 00:30 UTC; with rollover 1 that is habit day Dec 1 = today.
        val created = LocalDate.of(2026, 12, 2).atTime(0, 30).toInstant(ZoneOffset.UTC).toEpochMilli()
        val noRollover = HabitRepository(dao) { created }
        noRollover.addHabit(habit("Walk"))
        val vm = settingsViewModel()
        advanceUntilIdle()
        assertEquals(HeatCell.BEFORE, vm.state.value.habits.single().heatmap[1])
        settings.update { it.copy(rolloverHour = 1) }
        advanceUntilIdle()
        assertEquals(HeatCell.DUE, vm.state.value.habits.single().heatmap[1])
    }

    @Test
    fun rollover_markDoneWritesHabitDay() = runTest(dispatcher) {
        val id = repo.addHabit(habit("Walk"))
        today = LocalDate.of(2026, 11, 30)
        val vm = settingsViewModel()
        vm.onToggle(id)
        advanceUntilIdle()
        assertEquals(listOf(today.toEpochDay()), dao.logs.value.map { it.date })
    }
}
