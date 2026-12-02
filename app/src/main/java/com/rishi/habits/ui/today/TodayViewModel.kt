package com.rishi.habits.ui.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.rishi.habits.data.AppSettings
import com.rishi.habits.data.HabitRepository
import com.rishi.habits.data.HabitEntity
import com.rishi.habits.data.TodayHabit
import com.rishi.habits.logic.Completion
import com.rishi.habits.logic.FreqType
import com.rishi.habits.logic.HeatCell
import com.rishi.habits.logic.StreakCalculator
import com.rishi.habits.logic.completion
import com.rishi.habits.logic.firstDayOf
import com.rishi.habits.logic.habitDay
import com.rishi.habits.logic.heatmap
import com.rishi.habits.logic.moved
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

// One Today row: current streak (days), the current month heatmap and all-time completion.
data class TodayRow(
    val habit: HabitEntity,
    val done: Boolean,
    val streak: Int = 0,
    val heatmap: List<HeatCell> = emptyList(),
    val completion: Completion = Completion(0, 0),
)

// loading: true until the first list arrives, so the empty text does not flash.
// selected: habit ids picked for delete. Selection mode = selected not empty.
data class TodayUiState(
    val date: LocalDate,
    val habits: List<TodayRow>,
    val loading: Boolean = false,
    val selected: Set<Long> = emptySet(),
) {
    val selecting: Boolean get() = selected.isNotEmpty()
}

class TodayViewModel(
    private val repository: HabitRepository,
    private val zone: () -> ZoneId = { ZoneId.systemDefault() },
    private val settings: StateFlow<AppSettings> = MutableStateFlow(AppSettings()),
    private val today: () -> LocalDate,
) : ViewModel() {

    private val date = MutableStateFlow(today())

    init {
        // A new rollover hour can change which day it is: show it at once.
        viewModelScope.launch {
            settings.map { it.rolloverHour }.distinctUntilChanged().collect { refreshDate() }
        }
    }

    private val selection = MutableStateFlow<Set<Long>>(emptySet())

    // Visible ids in the order just dropped, shown until Room emits it (no snap back for a frame).
    private val pendingOrder = MutableStateFlow<List<Long>?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val rows: Flow<TodayUiState> = combine(date, settings.map { it.weekStart to it.rolloverHour }.distinctUntilChanged(), ::Pair)
        .flatMapLatest { (day, config) ->
            repository.observeToday(day).map { list -> TodayUiState(day, list.map { toRow(it, day, config.first, config.second) }) }
        }
        .onEach { s ->
            val pending = pendingOrder.value
            val ids = s.habits.map { it.habit.id }
            // A habit that leaves Today loses its selection for good, so it is not selected on return.
            val picked = selection.value
            if (picked.any { it !in ids }) selection.value = picked.filter { it in ids }.toSet()
            // Done once Room shows that order, or the list changed under it (add, delete, new day).
            if (pending != null && (pending == ids || pending.toSet() != ids.toSet())) pendingOrder.value = null
        }

    val state: StateFlow<TodayUiState> = combine(rows, selection, pendingOrder) { s, picked, pending ->
        val ids = s.habits.map { it.habit.id }
        val habits = if (pending != null && pending.toSet() == ids.toSet()) {
            val byId = s.habits.associateBy { it.habit.id }
            pending.map { byId.getValue(it) }
        } else s.habits
        s.copy(habits = habits, selected = picked.filter { it in ids }.toSet())
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000, replayExpirationMillis = 0), TodayUiState(date.value, emptyList(), loading = true))

    // firstDay = created day in zone or earliest done, same rule as History.
    private fun toRow(item: TodayHabit, day: LocalDate, weekStart: DayOfWeek, rolloverHour: Int): TodayRow {
        val habit = item.habit
        val freqType = FreqType.fromDb(habit.freqType)
        val firstDay = firstDayOf(habit.createdAt, item.doneDates, zone(), rolloverHour)
        return TodayRow(
            habit = habit,
            done = item.done,
            streak = StreakCalculator.calculate(freqType, habit.freqDays, item.doneDates, day).current,
            heatmap = heatmap(freqType, habit.freqDays, item.doneDates, firstDay, day, weekStart),
            completion = completion(freqType, habit.freqDays, item.doneDates, firstDay, day),
        )
    }

    // Habit ids with a write in flight. Main thread only.
    private val pending = mutableSetOf<Long>()

    // One tap toggles: not done -> done, done -> undo.
    fun onToggle(habitId: Long) {
        if (state.value.selecting) return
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

    // Long-press: starts selection with this card; while selecting it toggles the card.
    fun onLongPress(habitId: Long) {
        if (state.value.habits.none { it.habit.id == habitId }) return
        toggleSelected(habitId)
    }

    // Tap on a card while selecting.
    fun onSelectToggle(habitId: Long) {
        if (state.value.selecting) toggleSelected(habitId)
    }

    private fun toggleSelected(habitId: Long) {
        val current = state.value.selected
        selection.value = if (habitId in current) current - habitId else current + habitId
    }

    fun clearSelection() {
        selection.value = emptySet()
    }

    private var deleting = false

    // One batched delete (logs cascade), then selection ends.
    fun deleteSelected() {
        val ids = state.value.selected
        if (ids.isEmpty() || deleting) return
        deleting = true
        viewModelScope.launch {
            try {
                repository.deleteHabits(ids)
                selection.value = emptySet()
            } finally {
                deleting = false
            }
        }
    }

    // Drop: the visible habits in their new order. Hidden habits keep their slots.
    fun onMove(visibleInNewOrder: List<Long>) {
        val current = state.value
        if (current.selecting) return
        val ids = current.habits.map { it.habit.id }
        if (visibleInNewOrder == ids || visibleInNewOrder.toSet() != ids.toSet()) return
        pendingOrder.value = visibleInNewOrder
        viewModelScope.launch {
            try {
                repository.saveOrder(visibleInNewOrder)
            } catch (e: CancellationException) {
                pendingOrder.value = null
                throw e
            } catch (e: Exception) {
                // Save failed: show the list as it was, do not crash.
                pendingOrder.value = null
            }
        }
    }

    // TalkBack move up / down. No-op at the edges.
    fun moveBy(habitId: Long, delta: Int) {
        val ids = state.value.habits.map { it.habit.id }
        val from = ids.indexOf(habitId)
        val to = from + delta
        if (from < 0 || to !in ids.indices) return
        onMove(ids.moved(from, to))
    }

    // Called on resume so a new day shows after midnight.
    fun refreshDate() {
        date.value = today()
    }

    class Factory(
        private val repository: HabitRepository,
        private val zone: () -> ZoneId = { ZoneId.systemDefault() },
        private val settings: StateFlow<AppSettings> = MutableStateFlow(AppSettings()),
        private val today: () -> LocalDate = {
            habitDay(Instant.now(), ZoneId.systemDefault(), settings.value.rolloverHour)
        },
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            TodayViewModel(repository, zone, settings, today) as T
    }
}
