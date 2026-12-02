package com.rishi.habits.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.rishi.habits.data.AppSettings
import com.rishi.habits.data.HabitEntity
import com.rishi.habits.data.HabitRepository
import com.rishi.habits.logic.CalendarDay
import com.rishi.habits.logic.FreqType
import com.rishi.habits.logic.Streak
import com.rishi.habits.logic.StreakCalculator
import com.rishi.habits.logic.calendarDays
import com.rishi.habits.logic.firstDayOf
import com.rishi.habits.logic.habitDay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

// gone: habit deleted or unknown id, the screen closes.
data class HistoryUiState(
    val habit: HabitEntity?,
    val streak: Streak,
    val month: YearMonth,
    val days: List<CalendarDay?>,
    val canGoBack: Boolean,
    val canGoForward: Boolean,
    val loading: Boolean = false,
    val gone: Boolean = false,
    val weekStart: java.time.DayOfWeek = java.time.DayOfWeek.MONDAY,
)

class HistoryViewModel(
    repository: HabitRepository,
    habitId: Long,
    private val today: () -> LocalDate,
    private val zone: ZoneId,
    settings: StateFlow<AppSettings> = MutableStateFlow(AppSettings()),
) : ViewModel() {

    // null = not navigated yet: follow today's month.
    private val month = MutableStateFlow<YearMonth?>(null)

    val state: StateFlow<HistoryUiState> = combine(repository.observeHistory(habitId), month, settings) { history, wanted, config ->
        val day = today()
        val thisMonth = YearMonth.from(day)
        if (history == null) {
            return@combine HistoryUiState(null, Streak(0, 0), thisMonth, emptyList(), false, false, gone = true)
        }
        val habit = history.habit
        val freqType = FreqType.fromDb(habit.freqType)
        val firstDay = firstDayOf(habit.createdAt, history.doneDates, zone, config.rolloverHour)
        val firstMonth = minOf(YearMonth.from(firstDay), thisMonth)
        val shown = (wanted ?: thisMonth).coerceIn(firstMonth, thisMonth)
        HistoryUiState(
            habit = habit,
            streak = StreakCalculator.calculate(freqType, habit.freqDays, history.doneDates, day),
            month = shown,
            days = calendarDays(shown, history.doneDates, freqType, habit.freqDays, firstDay, day, config.weekStart),
            canGoBack = shown > firstMonth,
            canGoForward = shown < thisMonth,
            weekStart = config.weekStart,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        HistoryUiState(null, Streak(0, 0), YearMonth.from(today()), emptyList(), false, false, loading = true),
    )

    fun previousMonth() {
        val current = state.value
        if (current.canGoBack) month.value = current.month.minusMonths(1)
    }

    fun nextMonth() {
        val current = state.value
        if (current.canGoForward) month.value = current.month.plusMonths(1)
    }

    class Factory(
        private val repository: HabitRepository,
        private val habitId: Long,
        private val zone: ZoneId = ZoneId.systemDefault(),
        private val settings: StateFlow<AppSettings> = MutableStateFlow(AppSettings()),
        private val today: () -> LocalDate = { habitDay(Instant.now(), zone, settings.value.rolloverHour) },
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            HistoryViewModel(repository, habitId, today, zone, settings) as T
    }
}
