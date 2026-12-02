package com.rishi.habits

import androidx.compose.runtime.Composable
import com.rishi.habits.data.FakeHabitDao
import com.rishi.habits.data.HabitRepository
import com.rishi.habits.logic.habitDay
import com.rishi.habits.ui.history.HistoryViewModel
import com.rishi.habits.ui.today.TodayViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class AdminHookTest {

    private val testDay = LocalDate.of(2026, 12, 5)

    private class FakeTools(val day: LocalDate, val millis: Long) : AdminTools {
        override fun today() = day
        override fun nowMillis() = millis
        override val testDateLabel: StateFlow<String?> = MutableStateFlow(null)
        @Composable
        override fun DateDialog(onChanged: () -> Unit, onDismiss: () -> Unit) {}
        override fun toggleDay(repository: HabitRepository, habitId: Long, date: LocalDate, done: Boolean) {}
    }

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() {
        AdminHook.tools = null
        AdminHook.rolloverHour = { 0 }
        Dispatchers.resetMain()
    }

    @Test
    fun noTools_todayIsSystemDate() {
        val before = LocalDate.now()
        val value = AdminHook.today()
        val after = LocalDate.now()
        assertTrue(value == before || value == after)
    }

    @Test
    fun today_noTools_usesRollover() {
        AdminHook.rolloverHour = { 4 }
        val zone = ZoneId.systemDefault()
        val before = habitDay(Instant.now(), zone, 4)
        val value = AdminHook.today()
        val after = habitDay(Instant.now(), zone, 4)
        assertTrue(value == before || value == after)
    }

    @Test
    fun today_testDateSet_ignoresRollover() {
        AdminHook.rolloverHour = { 4 }
        AdminHook.tools = FakeTools(testDay, 42L)
        assertEquals(testDay, AdminHook.today())
    }

    @Test
    fun noTools_nowMillisIsSystemTime() {
        val before = System.currentTimeMillis()
        val value = AdminHook.nowMillis()
        val after = System.currentTimeMillis()
        assertTrue(value in before..after)
    }

    @Test
    fun toolsSet_todayAndNowFollowTools() {
        AdminHook.tools = FakeTools(testDay, 42L)
        assertEquals(testDay, AdminHook.today())
        assertEquals(42L, AdminHook.nowMillis())
    }

    @Test
    fun todayFactoryDefault_followsHook() = runTest {
        AdminHook.tools = FakeTools(testDay, 42L)
        val repo = HabitRepository(FakeHabitDao())
        val vm = TodayViewModel.Factory(repo).create(TodayViewModel::class.java)
        backgroundScope.launch { vm.state.collect {} }
        assertEquals(testDay, vm.state.value.date)
    }

    @Test
    fun historyFactoryDefault_followsHook() = runTest {
        AdminHook.tools = FakeTools(testDay, 42L)
        val dao = FakeHabitDao()
        val repo = HabitRepository(dao) { 1_000L }
        val id = repo.addHabit(
            com.rishi.habits.data.HabitEntity(
                name = "Walk", icon = "ic_walk", color = 0, freqType = "daily", freqDays = 0,
                reminderTime = null, archived = false, createdAt = 0L, updatedAt = 0L,
            )
        )
        val vm = HistoryViewModel.Factory(repo, id).create(HistoryViewModel::class.java)
        backgroundScope.launch { vm.state.collect {} }
        val state = vm.state.first { it.habit != null }
        assertEquals(YearMonth.of(2026, 12), state.month)
        assertTrue(state.days.filterNotNull().single { it.isToday }.date == testDay)
    }
}
