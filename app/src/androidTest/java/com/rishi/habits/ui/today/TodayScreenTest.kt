package com.rishi.habits.ui.today

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rishi.habits.data.HabitEntity
import com.rishi.habits.data.TodayHabit
import com.rishi.habits.logic.FreqType
import com.rishi.habits.ui.theme.GrimTrackTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.util.Locale

@RunWith(AndroidJUnit4::class)
class TodayScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val date = LocalDate.of(2026, 12, 1)

    private fun row(id: Long, name: String, done: Boolean) = TodayHabit(
        HabitEntity(
            id = id,
            name = name,
            icon = "ic_walk",
            color = 0,
            freqType = FreqType.DAILY.dbValue,
            freqDays = 0,
            reminderTime = null,
            createdAt = 0L,
            updatedAt = 0L,
        ),
        done,
    )

    private fun show(
        habits: List<TodayHabit>,
        loading: Boolean = false,
        onAdd: () -> Unit = {},
        onOpenHabit: (Long) -> Unit = {},
        onToggle: (Long) -> Unit = {},
    ) {
        compose.setContent {
            GrimTrackTheme { TodayScreen(TodayUiState(date, habits, loading), onToggle, onAdd, onOpenHabit) }
        }
    }

    @Test
    fun showsDateTitleAndHabitNames() {
        show(listOf(row(1, "Walk 30 min", false), row(2, "Stretch", true)))
        compose.onNodeWithText(formatTodayTitle(date, Locale.getDefault())).assertIsDisplayed()
        compose.onNodeWithText("Walk 30 min").assertIsDisplayed()
        compose.onNodeWithText("Stretch").assertIsDisplayed()
    }

    @Test
    fun tapDoneToggle_callsOnToggleWithHabitId() {
        var tapped: Long? = null
        show(listOf(row(1, "Walk 30 min", false), row(7, "Stretch", false)), onToggle = { tapped = it })
        compose.onNodeWithContentDescription("Mark done: Stretch").performClick()
        assertEquals(7L, tapped)
    }

    @Test
    fun doneHabit_toggleHasUndoContentDescription() {
        show(listOf(row(1, "Stretch", true)))
        compose.onNodeWithContentDescription("Undo done: Stretch").assertIsDisplayed()
    }

    @Test
    fun emptyList_showsNoHabitsYet() {
        show(emptyList())
        compose.onNodeWithText("No habits yet").assertIsDisplayed()
    }

    @Test
    fun dateTitle_isHeading() {
        show(emptyList())
        compose.onNode(isHeading()).assertTextEquals(formatTodayTitle(date, Locale.getDefault()))
    }

    @Test
    fun loading_doesNotShowNoHabitsYet() {
        show(emptyList(), loading = true)
        compose.onNodeWithText("No habits yet").assertDoesNotExist()
    }

    @Test
    fun addButton_callsOnAdd() {
        var adds = 0
        show(listOf(row(1, "Walk 30 min", false)), onAdd = { adds++ })
        compose.onNodeWithContentDescription("Add habit").performClick()
        assertEquals(1, adds)
    }

    @Test
    fun tapRowName_callsOnOpenHabitWithId_toggleStillOnlyToggles() {
        var opened: Long? = null
        var toggled: Long? = null
        show(listOf(row(1, "Walk 30 min", false), row(7, "Stretch", false)),
            onOpenHabit = { opened = it }, onToggle = { toggled = it })
        compose.onNodeWithText("Stretch").performClick()
        assertEquals(7L, opened)
        assertEquals(null, toggled)
        opened = null
        compose.onNodeWithContentDescription("Mark done: Walk 30 min").performClick()
        assertEquals(1L, toggled)
        assertEquals(null, opened)
    }

    @Test
    fun emptyList_showsAddHabitButton() {
        var adds = 0
        show(emptyList(), onAdd = { adds++ })
        compose.onNodeWithText("Add habit").assertIsDisplayed().performClick()
        assertEquals(1, adds)
    }
}
