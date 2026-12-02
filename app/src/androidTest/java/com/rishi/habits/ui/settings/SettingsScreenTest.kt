package com.rishi.habits.ui.settings

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.isToggleable
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rishi.habits.data.AppSettings
import com.rishi.habits.data.ThemeMode
import com.rishi.habits.ui.theme.GrimTrackTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.DayOfWeek

@RunWith(AndroidJUnit4::class)
class SettingsScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private class Calls {
        var theme: ThemeMode? = null
        var weekStart: DayOfWeek? = null
        var rollover: Int? = null
        var haptics: Boolean? = null
        var back = 0
    }

    private fun show(settings: AppSettings = AppSettings(), calls: Calls = Calls(), version: String = "1.0") {
        compose.setContent {
            GrimTrackTheme {
                SettingsScreen(
                    settings = settings,
                    version = version,
                    onBack = { calls.back++ },
                    onTheme = { calls.theme = it },
                    onWeekStart = { calls.weekStart = it },
                    onRolloverHour = { calls.rollover = it },
                    onHaptics = { calls.haptics = it },
                )
            }
        }
    }

    @Test
    fun title_andGroupHeaders_shown() {
        show()
        compose.onNodeWithText("Settings").assertIsDisplayed()
        compose.onNodeWithText("Theme").assertIsDisplayed()
        compose.onNodeWithText("Week starts on").performScrollTo().assertIsDisplayed()
    }

    private fun inMenu(text: String) = hasText(text) and hasAnyAncestor(isPopup())

    @Test
    fun themeRow_showsLabelAndCurrentValue() {
        show(AppSettings(theme = ThemeMode.LIGHT))
        compose.onNodeWithText("Light").assertIsDisplayed()
        compose.onNode(hasContentDescription("Theme, Light")).assertIsDisplayed()
    }

    @Test
    fun themeDropdown_opens_listsAll_picksAndCloses() {
        val calls = Calls()
        show(calls = calls)
        compose.onNodeWithText("Theme").performClick()
        compose.onNode(inMenu("System")).assertIsDisplayed()
        compose.onNode(inMenu("Light")).assertIsDisplayed()
        compose.onNode(inMenu("System")).assertIsSelected()
        compose.onNode(inMenu("Dark")).performClick()
        assertEquals(ThemeMode.DARK, calls.theme)
        compose.onNode(inMenu("Dark")).assertDoesNotExist()
    }

    @Test
    fun weekStartDropdown_opens_listsAll_picksAndCloses() {
        val calls = Calls()
        show(calls = calls)
        compose.onNodeWithText("Week starts on").performScrollTo().performClick()
        compose.onNode(inMenu("Monday")).assertIsDisplayed()
        compose.onNode(inMenu("Sunday")).assertIsDisplayed()
        compose.onNode(inMenu("Sunday")).performClick()
        assertEquals(DayOfWeek.SUNDAY, calls.weekStart)
        compose.onNode(inMenu("Sunday")).assertDoesNotExist()
    }

    @Test
    fun rolloverDropdown_opens_listsAll_picksAndCloses() {
        val calls = Calls()
        show(calls = calls)
        compose.onNodeWithText("Day ends at").performScrollTo().performClick()
        listOf("Midnight", "1 am", "2 am", "3 am", "4 am").forEach { compose.onNode(inMenu(it)).assertIsDisplayed() }
        compose.onNode(inMenu("Midnight")).assertIsSelected()
        compose.onNode(inMenu("2 am")).performClick()
        assertEquals(2, calls.rollover)
        compose.onNode(inMenu("2 am")).assertDoesNotExist()
    }

    @Test
    fun haptics_switch_toggles() {
        val calls = Calls()
        show(calls = calls)
        compose.onNode(isToggleable()).performScrollTo().assertIsOn().performClick()
        assertEquals(false, calls.haptics)
    }

    @Test
    fun version_shown() {
        show(version = "1.0")
        compose.onNodeWithText("Version 1.0").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun back_callsOnBack() {
        val calls = Calls()
        show(calls = calls)
        compose.onNodeWithContentDescription("Back").performClick()
        assertEquals(1, calls.back)
    }
}
