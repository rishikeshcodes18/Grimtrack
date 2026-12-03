package com.rishi.habits.ui.settings

import com.rishi.habits.data.AppSettings
import com.rishi.habits.data.FakeSettingsRepository
import com.rishi.habits.data.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.time.DayOfWeek

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val repo = FakeSettingsRepository()
    private lateinit var vm: SettingsViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        vm = SettingsViewModel(repo)
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun state_isRepositorySettings() {
        assertEquals(AppSettings(), vm.state.value)
    }

    @Test
    fun setTheme_updatesRepository() {
        vm.setTheme(ThemeMode.DARK)
        assertEquals(ThemeMode.DARK, repo.settings.value.theme)
    }

    @Test
    fun setRollover_clampedTo0to4() {
        vm.setRolloverHour(9)
        assertEquals(4, repo.settings.value.rolloverHour)
        vm.setRolloverHour(-2)
        assertEquals(0, repo.settings.value.rolloverHour)
        vm.setRolloverHour(2)
        assertEquals(2, repo.settings.value.rolloverHour)
    }

    @Test
    fun setWeekStart_onlyMondayOrSunday() {
        vm.setWeekStart(DayOfWeek.SUNDAY)
        assertEquals(DayOfWeek.SUNDAY, repo.settings.value.weekStart)
        vm.setWeekStart(DayOfWeek.WEDNESDAY)
        assertEquals(DayOfWeek.SUNDAY, repo.settings.value.weekStart)
        vm.setWeekStart(DayOfWeek.MONDAY)
        assertEquals(DayOfWeek.MONDAY, repo.settings.value.weekStart)
    }

    @Test
    fun setHaptics_updatesRepository() {
        vm.setHaptics(false)
        assertEquals(false, repo.settings.value.haptics)
    }

    @Test
    fun setReminderOn_updatesRepository() {
        vm.setReminderOn(false)
        assertEquals(false, repo.settings.value.reminderOn)
        vm.setReminderOn(true)
        assertEquals(true, repo.settings.value.reminderOn)
    }

    @Test
    fun setReminderMinutes_clampedAndSnapped() {
        vm.setReminderMinutes(457)
        assertEquals(455, repo.settings.value.reminderMinutes)
        vm.setReminderMinutes(-10)
        assertEquals(0, repo.settings.value.reminderMinutes)
        vm.setReminderMinutes(5000)
        assertEquals(1435, repo.settings.value.reminderMinutes)
    }

    @Test
    fun setNotifAsked_updatesRepository() {
        vm.setNotifAsked()
        assertEquals(true, repo.settings.value.notifAsked)
    }

    @Test
    fun otherSettingsKeptWhenOneChanges() {
        vm.setTheme(ThemeMode.LIGHT)
        vm.setHaptics(false)
        assertEquals(AppSettings(theme = ThemeMode.LIGHT, haptics = false), repo.settings.value)
    }
}
