package com.rishi.habits.ui.edit

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.rishi.habits.logic.FreqType
import com.rishi.habits.ui.components.HabitIcons
import com.rishi.habits.ui.theme.GrimTrackTheme
import com.rishi.habits.ui.theme.HabitPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

@RunWith(AndroidJUnit4::class)
class EditHabitScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private fun show(
        form: HabitForm,
        isNew: Boolean = true,
        onIconSelect: (String) -> Unit = {},
        onColorSelect: (Int) -> Unit = {},
        onDayToggle: (DayOfWeek) -> Unit = {},
        onDelete: () -> Unit = {},
        onSave: (String) -> Unit = {},
        weekStart: DayOfWeek = DayOfWeek.MONDAY,
    ) {
        compose.setContent {
            GrimTrackTheme {
                EditHabitScreen(
                    state = EditHabitUiState(form = form, isNew = isNew, loading = false, storedName = form.name),
                    onBack = {},
                    onNameChange = {},
                    onIconSelect = onIconSelect,
                    onColorSelect = onColorSelect,
                    onFreqTypeSelect = {},
                    onDayToggle = onDayToggle,
                    onSave = onSave,
                    onDelete = onDelete,
                    weekStart = weekStart,
                )
            }
        }
    }

    // Blank name saves the icon's default name.
    @Test
    fun newHabit_blankName_saveEnabled_passesDefaultName() {
        var saved: String? = null
        show(HabitForm(name = "", icon = "fitness_center"), onSave = { saved = it })
        compose.onNodeWithText("Save").performScrollTo().assertIsEnabled().performClick()
        assertEquals("Gym", saved)
    }

    @Test
    fun blankName_placeholderIsIconDefault_changesWithIcon() {
        var form by mutableStateOf(HabitForm(name = ""))
        compose.setContent {
            GrimTrackTheme {
                EditHabitScreen(
                    state = EditHabitUiState(form = form, isNew = true, loading = false),
                    onBack = {}, onNameChange = { form = form.copy(name = it) },
                    onIconSelect = { form = form.copy(icon = it) }, onColorSelect = {}, onFreqTypeSelect = {},
                    onDayToggle = {}, onSave = {}, onDelete = {},
                )
            }
        }
        compose.onNodeWithText("Read").assertExists()
        compose.onNodeWithContentDescription("Gym").performScrollTo().performClick()
        compose.onNodeWithText("Read").assertDoesNotExist()
        compose.onNodeWithText("Gym").assertExists()
        form = form.copy(name = "Swim")
        compose.onNodeWithText("Gym").assertDoesNotExist()
        form = form.copy(name = "")
        compose.onNodeWithText("Gym").assertExists()
    }

    @Test
    fun everyIcon_defaultNameNotBlank() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        HabitIcons.all.forEach { assertTrue(it.key, context.getString(it.defaultName).isNotBlank()) }
    }

    @Test
    fun validName_saveEnabled() {
        show(HabitForm(name = "Read"))
        compose.onNodeWithText("Save").performScrollTo().assertIsEnabled()
    }

    @Test
    fun someDays_showsSevenDayToggles_tapCallsOnDayToggle() {
        var toggled: DayOfWeek? = null
        show(HabitForm(name = "Gym").withFreqType(FreqType.WEEKDAYS), onDayToggle = { toggled = it })
        DayOfWeek.entries.forEach {
            compose.onNodeWithContentDescription(it.getDisplayName(TextStyle.FULL, Locale.getDefault()))
                .performScrollTo()
        }
        compose.onNodeWithContentDescription(DayOfWeek.WEDNESDAY.getDisplayName(TextStyle.FULL, Locale.getDefault()))
            .performScrollTo().performClick()
        assertEquals(DayOfWeek.WEDNESDAY, toggled)
    }

    @Test
    fun frequencyPicker_onlyEveryDayAndSomeDays() {
        show(HabitForm(name = "Read"))
        compose.onNodeWithText("Every day").performScrollTo().assertExists()
        compose.onNodeWithText("Some days").assertExists()
        compose.onNodeWithText("Per week").assertDoesNotExist()
    }

    @Test
    fun tapIcon_callsOnIconSelectWithKey() {
        var picked: String? = null
        show(HabitForm(name = "Read"), onIconSelect = { picked = it })
        compose.onNodeWithContentDescription("Code").performScrollTo().performClick()
        assertEquals("code", picked)
    }

    @Test
    fun tapColor_callsOnColorSelectWithColor() {
        var picked: Int? = null
        show(HabitForm(name = "Read"), onColorSelect = { picked = it })
        compose.onNodeWithContentDescription("Red").performScrollTo().performClick()
        assertEquals(HabitPalette.colors[4], picked)
    }

    @Test
    fun newHabit_noDeleteButton() {
        show(HabitForm(name = "Read"), isNew = true)
        compose.onNodeWithText("Delete habit").assertDoesNotExist()
    }

    @Test
    fun editHabit_deleteAsksConfirm_thenCallsOnDelete() {
        var deletes = 0
        show(HabitForm(name = "Gym"), isNew = false, onDelete = { deletes++ })
        compose.onNodeWithText("Delete habit").performScrollTo().performClick()
        compose.onNodeWithText("Deletes Gym and all its history").assertExists()
        compose.onNodeWithText("Cancel").performClick()
        assertEquals(0, deletes)
        compose.onNodeWithText("Deletes Gym and all its history").assertDoesNotExist()
        compose.onNodeWithText("Delete habit").performScrollTo().performClick()
        compose.onNodeWithText("Delete").performClick()
        assertEquals(1, deletes)
    }

    @Test
    fun dayToggles_sundayFirst_whenWeekStartSunday() {
        show(HabitForm(name = "Gym").withFreqType(FreqType.WEEKDAYS), weekStart = DayOfWeek.SUNDAY)
        val locale = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation()
            .targetContext.resources.configuration.locales[0]
        fun left(day: DayOfWeek) = compose
            .onNodeWithContentDescription(day.getDisplayName(TextStyle.FULL, locale))
            .fetchSemanticsNode().boundsInRoot.left
        assertTrue(left(DayOfWeek.SUNDAY) < left(DayOfWeek.MONDAY))
        assertTrue(left(DayOfWeek.SATURDAY) > left(DayOfWeek.FRIDAY))
        assertTrue(left(DayOfWeek.SATURDAY) > left(DayOfWeek.MONDAY))
    }
}
