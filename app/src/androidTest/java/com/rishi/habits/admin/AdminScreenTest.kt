package com.rishi.habits.admin

import android.content.Context
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.assertIsDisplayed
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rishi.habits.data.HabitEntity
import com.rishi.habits.logic.CalendarDay
import com.rishi.habits.logic.FreqType
import com.rishi.habits.logic.Streak
import com.rishi.habits.logic.calendarDays
import com.rishi.habits.ui.history.HistoryScreen
import com.rishi.habits.ui.history.HistoryUiState
import com.rishi.habits.ui.theme.GrimTrackTheme
import com.rishi.habits.ui.today.TodayScreen
import com.rishi.habits.ui.today.TodayUiState
import com.rishi.habits.ui.today.formatTodayTitle
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

// Compose rule only, no Room, never the real "admin" prefs file.
@RunWith(AndroidJUnit4::class)
class AdminScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val today = LocalDate.of(2026, 12, 1)
    private val december = YearMonth.of(2026, 12)

    @After
    fun clean() {
        context.getSharedPreferences("admin_test", Context.MODE_PRIVATE).edit().clear().commit()
    }

    private fun historyState() = HistoryUiState(
        habit = HabitEntity(
            id = 1, name = "Walk", icon = "directions_walk", color = 0, freqType = FreqType.DAILY.dbValue,
            freqDays = 0, reminderTime = null, createdAt = 0L, updatedAt = 0L,
        ),
        streak = Streak(0, 0),
        month = december,
        days = calendarDays(december, setOf(today), FreqType.DAILY, 0, LocalDate.of(2026, 10, 1), today),
        canGoBack = true,
        canGoForward = false,
    )

    private fun dayName(date: LocalDate) = date.format(DateTimeFormatter.ofPattern("d MMMM", Locale.getDefault()))

    private fun todayTitle() = formatTodayTitle(today, Locale.getDefault())

    @Test
    fun today_noHook_noNoteNoLongPress() {
        compose.setContent {
            GrimTrackTheme { TodayScreen(TodayUiState(today, emptyList()), {}, {}, {}) }
        }
        compose.onAllNodesWithText("Test date", substring = true).assertCountEquals(0)
        compose.onNodeWithText(todayTitle()).assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnLongClick))
    }

    @Test
    fun today_hook_longPressTitle_callsIt_noteShown() {
        var called = 0
        compose.setContent {
            GrimTrackTheme {
                TodayScreen(
                    TodayUiState(today, emptyList()), {}, {}, {},
                    onTitleLongPress = { called++ },
                    titleNote = "Test date: 1 Dec",
                )
            }
        }
        compose.onNodeWithText("Test date: 1 Dec").assertIsDisplayed()
        compose.onNodeWithText(todayTitle()).performTouchInput { longClick() }
        assertEquals(1, called)
    }

    @Test
    fun history_noHook_cellsHaveNoClickAction() {
        compose.setContent {
            GrimTrackTheme { HistoryScreen(historyState(), false, {}, {}, {}, {}) }
        }
        compose.onNodeWithContentDescription(dayName(LocalDate.of(2026, 12, 5))).assertHasNoClickAction()
    }

    @Test
    fun history_hook_tapCell_passesDateAndDone() {
        val taps = mutableListOf<CalendarDay>()
        compose.setContent {
            GrimTrackTheme { HistoryScreen(historyState(), false, {}, {}, {}, {}, onDayClick = { taps += it }) }
        }
        val cell = compose.onNodeWithContentDescription(dayName(LocalDate.of(2026, 12, 5)))
        cell.assertHasClickAction()
        cell.performClick()
        assertEquals(1, taps.size)
        assertEquals(LocalDate.of(2026, 12, 5), taps[0].date)
        assertEquals(false, taps[0].done)
    }

    @Test
    fun dateDialog_plusMinusReset_updatesLabelAndCallsOnChanged() {
        val prefs = context.getSharedPreferences("admin_test", Context.MODE_PRIVATE)
        val tools = DebugAdminTools(prefs)
        var changed = 0
        compose.setContent {
            GrimTrackTheme { tools.DateDialog(onChanged = { changed++ }, onDismiss = {}) }
        }
        // Real date read once; a midnight rollover mid-test could flake (rare, debug tool).
        val real = LocalDate.now()
        compose.onNodeWithText("+1 day").performClick()
        assertEquals(1, changed)
        assertEquals("Test date: " + real.plusDays(1).format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())), tools.testDateLabel.value)
        assertEquals(real.plusDays(1), tools.today())
        compose.onNodeWithText("-1 day").performClick()
        assertNull(tools.testDateLabel.value)
        compose.onNodeWithText("-1 day").performClick()
        compose.onNodeWithText("Reset to real date").performClick()
        assertNull(tools.testDateLabel.value)
        assertEquals(real, tools.today())
        assertEquals(4, changed)
    }
}
