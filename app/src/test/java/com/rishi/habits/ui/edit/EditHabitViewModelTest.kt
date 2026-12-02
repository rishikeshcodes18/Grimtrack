package com.rishi.habits.ui.edit

import com.rishi.habits.data.FakeHabitDao
import com.rishi.habits.data.HabitEntity
import com.rishi.habits.data.HabitRepository
import com.rishi.habits.logic.FreqType
import com.rishi.habits.logic.weekdayMask
import com.rishi.habits.ui.theme.HabitPalette
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.WEDNESDAY
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class EditHabitViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private lateinit var dao: FakeHabitDao
    private lateinit var repo: HabitRepository
    private var now = 1_000L
    private val day = LocalDate.of(2026, 12, 1)

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        dao = FakeHabitDao()
        repo = HabitRepository(dao) { now }
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private val gym = HabitEntity(
        name = "Gym",
        icon = "fitness_center",
        color = HabitPalette.colors[3],
        freqType = FreqType.WEEKDAYS.dbValue,
        freqDays = weekdayMask(MONDAY, WEDNESDAY),
        reminderTime = 480,
        createdAt = 0L,
        updatedAt = 0L,
    )

    @Test
    fun new_save_insertsHabitAndFinishes() = runTest(dispatcher) {
        val vm = EditHabitViewModel(repo, null)
        assertTrue(vm.state.value.isNew)
        vm.onNameChange("Read")
        vm.onIconSelect("code")
        vm.onColorSelect(HabitPalette.colors[5])
        vm.onFreqTypeSelect(FreqType.WEEKDAYS)
        vm.save("")
        advanceUntilIdle()
        val saved = dao.habits.value.single()
        assertEquals("Read", saved.name)
        assertEquals("code", saved.icon)
        assertEquals(HabitPalette.colors[5], saved.color)
        assertEquals("weekdays", saved.freqType)
        assertEquals(31, saved.freqDays)
        assertTrue(vm.state.value.finished)
    }

    @Test
    fun new_blankName_saveDoesNothing() = runTest(dispatcher) {
        val vm = EditHabitViewModel(repo, null)
        vm.onNameChange("  ")
        vm.save("")
        advanceUntilIdle()
        assertTrue(dao.habits.value.isEmpty())
        assertFalse(vm.state.value.finished)
    }

    @Test
    fun new_blankName_savesIconDefaultName() = runTest(dispatcher) {
        val vm = EditHabitViewModel(repo, null)
        vm.onIconSelect("fitness_center")
        vm.onNameChange("  ")
        vm.save("Gym")
        advanceUntilIdle()
        assertEquals("Gym", dao.habits.value.single().name)
        assertTrue(vm.state.value.finished)
    }

    @Test
    fun new_typedName_keptOverDefault() = runTest(dispatcher) {
        val vm = EditHabitViewModel(repo, null)
        vm.onNameChange("Swim")
        vm.save("Read")
        advanceUntilIdle()
        assertEquals("Swim", dao.habits.value.single().name)
    }

    @Test
    fun edit_blankName_savesIconDefaultName() = runTest(dispatcher) {
        val id = repo.addHabit(gym)
        val vm = EditHabitViewModel(repo, id)
        advanceUntilIdle()
        vm.onNameChange("")
        vm.save("Gym")
        advanceUntilIdle()
        assertEquals("Gym", repo.getHabit(id)!!.name)
    }

    @Test
    fun edit_loadsExistingValues()= runTest(dispatcher) {
        val id = repo.addHabit(gym)
        val vm = EditHabitViewModel(repo, id)
        advanceUntilIdle()
        val state = vm.state.value
        assertFalse(state.isNew)
        assertFalse(state.loading)
        assertEquals("Gym", state.form.name)
        assertEquals("fitness_center", state.form.icon)
        assertEquals(HabitPalette.colors[3], state.form.color)
        assertEquals(FreqType.WEEKDAYS, state.form.freqType)
        assertEquals(weekdayMask(MONDAY, WEDNESDAY), state.form.weekdayMask)
    }

    @Test
    fun legacyPerWeek_opensAsDaily_saveStoresDaily() = runTest(dispatcher) {
        val id = dao.insertHabit(gym.copy(freqType = "x_per_week", freqDays = 3))
        now = 7_000L
        val vm = EditHabitViewModel(repo, id)
        advanceUntilIdle()
        assertFalse(vm.state.value.loading)
        assertEquals(FreqType.DAILY, vm.state.value.form.freqType)
        vm.save("")
        advanceUntilIdle()
        val saved = repo.getHabit(id)!!
        assertEquals("daily", saved.freqType)
        assertEquals(0, saved.freqDays)
        assertEquals(7_000L, saved.updatedAt)
        assertFalse(saved.synced)
    }

    // Delete dialog names the stored habit, not the unsaved edit.
    @Test
    fun edit_storedName_unchangedByNameEdit() = runTest(dispatcher) {
        val id = repo.addHabit(gym)
        val vm = EditHabitViewModel(repo, id)
        advanceUntilIdle()
        vm.onNameChange("Swim")
        assertEquals("Swim", vm.state.value.form.name)
        assertEquals("Gym", vm.state.value.storedName)
    }

    @Test
    fun edit_save_updatesKeepsCreatedAtAndLogs() = runTest(dispatcher) {
        val id = repo.addHabit(gym)
        repo.markDone(id, day)
        val createdAt = repo.getHabit(id)!!.createdAt
        now = 5_000L
        val vm = EditHabitViewModel(repo, id)
        advanceUntilIdle()
        vm.onNameChange("Gym 2")
        vm.onDayToggle(WEDNESDAY)
        vm.save("")
        advanceUntilIdle()
        val saved = repo.getHabit(id)!!
        assertEquals("Gym 2", saved.name)
        assertEquals(weekdayMask(MONDAY), saved.freqDays)
        assertEquals(createdAt, saved.createdAt)
        assertEquals(5_000L, saved.updatedAt)
        assertFalse(saved.synced)
        assertEquals(480, saved.reminderTime)
        assertEquals(1, dao.logs.value.count { it.habitId == id })
        assertTrue(vm.state.value.finished)
    }

    @Test
    fun edit_delete_removesHabitAndItsLogs() = runTest(dispatcher) {
        val id = repo.addHabit(gym)
        repo.markDone(id, day)
        repo.markDone(id, day.minusDays(1))
        val vm = EditHabitViewModel(repo, id)
        advanceUntilIdle()
        vm.delete()
        advanceUntilIdle()
        assertNull(repo.getHabit(id))
        assertTrue(dao.logs.value.isEmpty())
        assertTrue(vm.state.value.finished)
    }

    @Test
    fun save_tappedTwiceWhileWriting_insertsOnce() = runTest(dispatcher) {
        val vm = EditHabitViewModel(repo, null)
        vm.onNameChange("Read")
        val gate = CompletableDeferred<Unit>()
        dao.insertHabitGate = gate
        vm.save("")
        vm.save("")
        gate.complete(Unit)
        advanceUntilIdle()
        assertEquals(1, dao.insertHabitCalls)
        assertEquals(1, dao.habits.value.size)
    }

    @Test
    fun edit_unknownId_finishes() = runTest(dispatcher) {
        val vm = EditHabitViewModel(repo, 999L)
        advanceUntilIdle()
        assertTrue(vm.state.value.finished)
    }
}
