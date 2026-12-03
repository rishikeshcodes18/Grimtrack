package com.rishi.habits.ui.settings

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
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
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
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
        var reminderOn: Boolean? = null
        var minutes: Int? = null
        var notifications = 0
        var batteryHelp = 0
        var back = 0
    }

    private fun show(
        settings: AppSettings = AppSettings(),
        calls: Calls = Calls(),
        version: String = "1.0",
        notificationsOn: Boolean = true,
        is24Hour: Boolean = true,
    ) {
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
                    notificationsOn = notificationsOn,
                    onReminderOn = { calls.reminderOn = it },
                    onReminderMinutes = { calls.minutes = it },
                    onNotifications = { calls.notifications++ },
                    onBatteryHelp = { calls.batteryHelp++ },
                    is24Hour = is24Hour,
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
        compose.onNode(isToggleable() and hasText("Haptics")).performScrollTo().assertIsOn().performClick()
        assertEquals(false, calls.haptics)
    }

    private fun reminderSwitch() = compose.onNode(isToggleable() and hasText("Daily reminder"))

    @Test
    fun reminderSwitch_toggles() {
        val calls = Calls()
        show(calls = calls)
        reminderSwitch().performScrollTo().assertIsOn().performClick()
        assertEquals(false, calls.reminderOn)
    }

    @Test
    fun switchOn_showsTimeAndBothPickers() {
        show()
        compose.onNodeWithText("20:00").performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("Hour").performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("Minute").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun switchOff_hidesPickers() {
        show(AppSettings(reminderOn = false))
        compose.onNodeWithText("20:00").assertDoesNotExist()
        compose.onNodeWithContentDescription("Hour").assertDoesNotExist()
        compose.onNodeWithContentDescription("Minute").assertDoesNotExist()
        compose.onNodeWithText("Notifications").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun timeLabel_follows24hFlag() {
        show(AppSettings(reminderMinutes = 20 * 60 + 5), is24Hour = false)
        compose.onNodeWithText("8:05 pm").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("20:05").assertDoesNotExist()
    }

    @Test
    fun timeLabel_12h_midnightIs12am() {
        show(AppSettings(reminderMinutes = 0), is24Hour = false)
        compose.onNodeWithText("12:00 am").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun hourStrip_keepsMinutes_minuteStrip_keepsHour() {
        val calls = Calls()
        show(AppSettings(reminderMinutes = 20 * 60 + 35), calls = calls)
        compose.onNodeWithContentDescription("Hour").performScrollTo()
            .performSemanticsAction(SemanticsActions.SetProgress) { it(7f) }
        assertEquals(7 * 60 + 35, calls.minutes)
        compose.onNodeWithContentDescription("Minute").performScrollTo()
            .performSemanticsAction(SemanticsActions.SetProgress) { it(2f) }
        assertEquals(20 * 60 + 10, calls.minutes)
    }

    @Test
    fun notificationsRow_off_showsOff_andCallsCallback() {
        val calls = Calls()
        show(calls = calls, notificationsOn = false)
        compose.onNodeWithText("Off").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Notifications").performScrollTo().performClick()
        assertEquals(1, calls.notifications)
    }

    @Test
    fun notificationsRow_on_showsOn() {
        show()
        compose.onNodeWithText("On").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun batteryRow_showsTip_andCallsCallback() {
        val calls = Calls()
        show(calls = calls)
        compose.onNodeWithText("App info > Battery > Allow background activity").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Reminders not arriving?").performScrollTo().performClick()
        assertEquals(1, calls.batteryHelp)
    }

    @Test
    fun batteryRow_isTwoLines_atDefaultFontScale() {
        compose.setContent {
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density, fontScale = 1f)) {
                GrimTrackTheme { SettingsScreen(AppSettings(), "1.0", {}, {}, {}, {}, {}, Modifier.width(360.dp)) }
            }
        }
        // A third line would make the row taller than its 72dp minimum.
        compose.onNodeWithText("Reminders not arriving?").performScrollTo().assertHeightIsEqualTo(72.dp)
    }

    private fun speaks(text: String) = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, text)

    @Test
    fun strips_speakTheUnit() {
        show(AppSettings(reminderMinutes = 20 * 60 + 5))
        compose.onNodeWithContentDescription("Hour").assert(speaks("20 hours"))
        compose.onNodeWithContentDescription("Minute").assert(speaks("5 minutes"))
    }

    @Test
    fun strips_speakSingular() {
        show(AppSettings(reminderMinutes = 60))
        compose.onNodeWithContentDescription("Hour").assert(speaks("1 hour"))
        compose.onNodeWithContentDescription("Minute").assert(speaks("0 minutes"))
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
