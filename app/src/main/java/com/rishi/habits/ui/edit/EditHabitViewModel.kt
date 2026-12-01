package com.rishi.habits.ui.edit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.rishi.habits.data.HabitEntity
import com.rishi.habits.data.HabitRepository
import com.rishi.habits.logic.FreqType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.DayOfWeek

// finished: the write is done (or the habit is gone), the screen goes back.
// storedName: the saved name, for the delete dialog.
data class EditHabitUiState(
    val form: HabitForm = HabitForm(),
    val isNew: Boolean,
    val loading: Boolean,
    val finished: Boolean = false,
    val storedName: String = "",
)

// habitId null = new habit.
class EditHabitViewModel(
    private val repository: HabitRepository,
    private val habitId: Long?,
) : ViewModel() {

    private val _state = MutableStateFlow(EditHabitUiState(isNew = habitId == null, loading = habitId != null))
    val state: StateFlow<EditHabitUiState> = _state.asStateFlow()

    private var loaded: HabitEntity? = null

    // A save or delete in flight. Main thread only.
    private var writing = false

    init {
        if (habitId != null) viewModelScope.launch {
            val habit = repository.getHabit(habitId)
            loaded = habit
            _state.update {
                if (habit == null) it.copy(finished = true)
                else it.copy(form = HabitForm.fromEntity(habit), loading = false, storedName = habit.name)
            }
        }
    }

    fun onNameChange(name: String) = updateForm { copy(name = name) }
    fun onIconSelect(key: String) = updateForm { copy(icon = key) }
    fun onColorSelect(color: Int) = updateForm { copy(color = color) }
    fun onFreqTypeSelect(type: FreqType) = updateForm { withFreqType(type) }
    fun onDayToggle(day: DayOfWeek) = updateForm { toggleDay(day) }
    fun onPerWeekChange(count: Int) = updateForm { withPerWeek(count) }

    // defaultName: the selected icon's default name, resolved by the screen.
    fun save(defaultName: String) {
        val form = _state.value.form
        if (!form.isValid(defaultName)) return
        write {
            val existing = loaded
            if (existing == null) repository.addHabit(form.toEntity(defaultName))
            else repository.updateHabit(form.applyTo(existing, defaultName))
        }
    }

    // Logs go with it (FK cascade).
    fun delete() {
        val existing = loaded ?: return
        write { repository.deleteHabit(existing) }
    }

    private fun updateForm(change: HabitForm.() -> HabitForm) = _state.update { it.copy(form = it.form.change()) }

    private fun write(block: suspend () -> Unit) {
        val current = _state.value
        if (writing || current.loading || current.finished) return
        writing = true
        viewModelScope.launch {
            try {
                block()
                _state.update { it.copy(finished = true) }
            } finally {
                writing = false
            }
        }
    }

    class Factory(
        private val repository: HabitRepository,
        private val habitId: Long?,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            EditHabitViewModel(repository, habitId) as T
    }
}
