package com.rishi.habits.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.rishi.habits.data.HabitRepository
import com.rishi.habits.data.TodayHabit
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

// loading: true until the first list arrives, so the empty text does not flash.
data class TodayUiState(val date: LocalDate, val habits: List<TodayHabit>, val loading: Boolean = false)

class TodayViewModel(
    private val repository: HabitRepository,
    private val today: () -> LocalDate,
) : ViewModel() {

    private val date = MutableStateFlow(today())

    @OptIn(ExperimentalCoroutinesApi::class)
    val state: StateFlow<TodayUiState> = date
        .flatMapLatest { day -> repository.observeToday(day).map { TodayUiState(day, it) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000, replayExpirationMillis = 0), TodayUiState(date.value, emptyList(), loading = true))

    // Habit ids with a write in flight. Main thread only.
    private val pending = mutableSetOf<Long>()

    // One tap toggles: not done -> done, done -> undo.
    fun onToggle(habitId: Long) {
        // Past midnight with no resume: show the new day, ignore the tap.
        if (today() != date.value) {
            refreshDate()
            return
        }
        val current = state.value
        val row = current.habits.firstOrNull { it.habit.id == habitId } ?: return
        if (!pending.add(habitId)) return
        viewModelScope.launch {
            try {
                if (row.done) repository.undoDone(habitId, current.date)
                else repository.markDone(habitId, current.date)
            } finally {
                pending.remove(habitId)
            }
        }
    }

    // Called on resume so a new day shows after midnight.
    fun refreshDate() {
        date.value = today()
    }

    class Factory(
        private val repository: HabitRepository,
        private val today: () -> LocalDate = LocalDate::now,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            TodayViewModel(repository, today) as T
    }
}
