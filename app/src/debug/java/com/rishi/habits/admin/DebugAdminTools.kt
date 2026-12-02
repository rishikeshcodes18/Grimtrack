package com.rishi.habits.admin

import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import com.rishi.habits.AdminTools
import com.rishi.habits.data.HabitRepository
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Locale

// Debug admin tools: a test date saved in prefs, and day toggles on History.
class DebugAdminTools(private val prefs: SharedPreferences) : AdminTools {

    private val clock = TestClock(
        load = { if (prefs.contains(KEY)) prefs.getLong(KEY, 0L) else null },
        save = { value ->
            prefs.edit().apply { if (value == null) remove(KEY) else putLong(KEY, value) }.apply()
        },
    )
    private val scope = MainScope()
    private var toggle: DayToggle? = null
    private var toggleRepository: HabitRepository? = null

    private val _label = MutableStateFlow(labelOf(clock.override))
    override val testDateLabel: StateFlow<String?> = _label

    private val _current = MutableStateFlow(clock.today())
    val current: StateFlow<LocalDate> = _current

    override fun today(): LocalDate = clock.today()
    override fun nowMillis(): Long = clock.nowMillis()

    fun plusDays(n: Long) = change { clock.plusDays(n) }
    fun set(date: LocalDate) = change { clock.set(date) }
    fun reset() = change { clock.reset() }

    private fun change(action: () -> Unit) {
        action()
        _label.value = labelOf(clock.override)
        _current.value = clock.today()
    }

    private fun labelOf(date: LocalDate?): String? = date?.let { testDateLabel(it, Locale.getDefault()) }

    @Composable
    override fun DateDialog(onChanged: () -> Unit, onDismiss: () -> Unit) =
        AdminDateDialog(this, onChanged, onDismiss)

    override fun toggleDay(repository: HabitRepository, habitId: Long, date: LocalDate, done: Boolean) {
        if (toggleRepository !== repository) {
            toggleRepository = repository
            toggle = DayToggle(repository, clock::today)
        }
        val t = toggle ?: return
        scope.launch { t.toggle(habitId, date, done) }
    }

    private companion object {
        const val KEY = "test_date_epoch_day"
    }
}
