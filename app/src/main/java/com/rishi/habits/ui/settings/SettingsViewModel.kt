package com.rishi.habits.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.rishi.habits.data.AppSettings
import com.rishi.habits.data.SettingsRepository
import com.rishi.habits.data.ThemeMode
import com.rishi.habits.logic.snapMinutes
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.time.DayOfWeek

class SettingsViewModel(private val repository: SettingsRepository) : ViewModel() {

    val state: StateFlow<AppSettings> = repository.settings

    fun setTheme(theme: ThemeMode) = change { it.copy(theme = theme) }

    // Only Monday or Sunday.
    fun setWeekStart(day: DayOfWeek) {
        if (day == DayOfWeek.MONDAY || day == DayOfWeek.SUNDAY) change { it.copy(weekStart = day) }
    }

    fun setRolloverHour(hour: Int) = change { it.copy(rolloverHour = hour.coerceIn(0, 4)) }

    fun setHaptics(on: Boolean) = change { it.copy(haptics = on) }

    fun setReminderOn(on: Boolean) = change { it.copy(reminderOn = on) }

    fun setReminderMinutes(minutes: Int) = change { it.copy(reminderMinutes = snapMinutes(minutes)) }

    // The permission dialog was asked for once.
    fun setNotifAsked() = change { it.copy(notifAsked = true) }

    private fun change(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch { repository.update(transform) }
    }

    class Factory(private val repository: SettingsRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = SettingsViewModel(repository) as T
    }
}
