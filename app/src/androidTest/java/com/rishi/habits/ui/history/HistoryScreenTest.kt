package com.rishi.habits.ui.history

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rishi.habits.data.HabitEntity
import com.rishi.habits.logic.FreqType
import com.rishi.habits.logic.Streak
import com.rishi.habits.logic.calendarDays
import com.rishi.habits.ui.theme.GrimTrackTheme
import com.rishi.habits.ui.theme.HabitPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

@RunWith(AndroidJUnit4::class)
class HistoryScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val today = LocalDate.of(2026, 12, 1)
    private val december = YearMonth.of(2026, 12)

    private fun state(
        streak: Streak = Streak(7, 12),
        freqType: FreqType = FreqType.DAILY,
        canGoBack: Boolean = true,
        canGoForward: Boolean = false,
        done: Set<LocalDate> = setOf(today),
    ) = HistoryUiState(
        habit = HabitEntity(
            id = 1, name = "Walk", icon = "directions_walk", color = 0, freqType = freqType.dbValue,
            freqDays = if (freqType == FreqType.X_PER_WEEK) 3 else 0, reminderTime = null, createdAt = 0L, updatedAt = 0L,
        ),
        streak = streak,
        month = december,
        days = calendarDays(december, done, freqType, 0, LocalDate.of(2026, 10, 1), today),
        canGoBack = canGoBack,
        canGoForward = canGoForward,
    )

    private fun show(
        state: HistoryUiState = state(),
        animationsOn: Boolean = false,
        onBack: () -> Unit = {},
        onEdit: () -> Unit = {},
        onPreviousMonth: () -> Unit = {},
        onNextMonth: () -> Unit = {},
    ) {
        compose.setContent {
            GrimTrackTheme { HistoryScreen(state, animationsOn, onBack, onEdit, onPreviousMonth, onNextMonth) }
        }
    }

    private fun dayName(date: LocalDate) = date.format(DateTimeFormatter.ofPattern("d MMMM", Locale.getDefault()))

    @Test
    fun showsCurrentAndBest() {
        show()
        compose.onNodeWithTag("streak_current").assertTextEquals("7")
        compose.onNodeWithTag("streak_best").assertTextEquals("best 12")
        compose.onNodeWithText("Current streak").assertExists()
        compose.onNodeWithText("days").assertExists()
    }

    @Test
    fun perWeek_showsWeeksUnit() {
        show(state(freqType = FreqType.X_PER_WEEK))
        compose.onNodeWithText("weeks").assertExists()
        compose.onNodeWithText("days").assertDoesNotExist()
    }

    @Test
    fun fireIcon_shownAboveNumber() {
        show()
        val fire = compose.onNodeWithTag("streak_fire").fetchSemanticsNode().boundsInRoot
        val figure = compose.onNodeWithTag("streak_current").fetchSemanticsNode().boundsInRoot
        assertTrue("fire $fire, figure $figure", fire.top < figure.top)
    }

    @Test
    fun animatedFire_doesNotHang() {
        compose.mainClock.autoAdvance = false
        show(animationsOn = true)
        compose.mainClock.advanceTimeBy(600)
        compose.onNodeWithTag("streak_current").assertTextEquals("7")
        compose.onNodeWithTag("streak_fire").assertExists()
    }

    @Test
    fun doneDay_hasDoneDescription() {
        show()
        compose.onNodeWithContentDescription("${dayName(today)}, today, done").assertExists()
        val notDone = LocalDate.of(2026, 12, 2)
        compose.onNodeWithContentDescription(dayName(notDone)).assertExists()
        compose.onNodeWithContentDescription("${dayName(notDone)}, done").assertDoesNotExist()
    }

    @Test
    fun todayNotDone_saysToday() {
        show(state(done = emptySet()))
        compose.onNodeWithContentDescription("${dayName(today)}, today").assertExists()
        compose.onNodeWithContentDescription("${dayName(today)}, today, done").assertDoesNotExist()
        compose.onNodeWithContentDescription(dayName(LocalDate.of(2026, 12, 2))).assertExists()
    }

    // Streak 0: figure "0", fire shown in neutral grey and not animated even with animations on.
    @Test
    fun zeroStreak_fireMutedAndStatic() {
        compose.mainClock.autoAdvance = false
        show(state(streak = Streak(0, 4)), animationsOn = true)
        compose.onNodeWithTag("streak_current").assertTextEquals("0")
        compose.onNodeWithTag("streak_best").assertTextEquals("best 4")
        val first = compose.onNodeWithTag("streak_fire").captureToImage().toPixelMap()
        val firstPixels = IntArray(first.width * first.height) { first[it % first.width, it / first.width].toArgb() }
        val colourful = firstPixels.count { argb ->
            val r = argb shr 16 and 0xFF
            val g = argb shr 8 and 0xFF
            val b = argb and 0xFF
            maxOf(r, g, b) - minOf(r, g, b) > 24
        }
        assertEquals("non-grey pixels in fire", 0, colourful)
        compose.mainClock.advanceTimeBy(600)
        val second = compose.onNodeWithTag("streak_fire").captureToImage().toPixelMap()
        val secondPixels = IntArray(second.width * second.height) { second[it % second.width, it / second.width].toArgb() }
        assertTrue("fire changed between frames", firstPixels.contentEquals(secondPixels))
    }

    @Test
    fun prevDisabledAtFirstMonth_nextCallsOnNextMonth() {
        var next = 0
        var previous = 0
        show(state(canGoBack = false, canGoForward = true), onNextMonth = { next++ }, onPreviousMonth = { previous++ })
        compose.onNodeWithContentDescription("Previous month").assertIsNotEnabled().performClick()
        compose.onNodeWithContentDescription("Next month").assertIsEnabled().performClick()
        assertEquals(0, previous)
        assertEquals(1, next)
    }

    @Test
    fun editButton_callsOnEdit_backCallsOnBack() {
        var edits = 0
        var backs = 0
        show(onEdit = { edits++ }, onBack = { backs++ })
        compose.onNodeWithContentDescription("Edit habit").performClick()
        compose.onNodeWithContentDescription("Back").performClick()
        assertEquals(1, edits)
        assertEquals(1, backs)
    }

    // Done day: tick in the habit colour sits below the day number, so no pixel row holds both.
    @Test
    fun doneDay_tickBelowNumber() {
        var shade = Color.Unspecified
        var number = Color.Unspecified
        compose.setContent {
            GrimTrackTheme {
                shade = HabitPalette.shade(0)
                number = MaterialTheme.colorScheme.onSurface
                HistoryScreen(state(), false, {}, {}, {}, {})
            }
        }
        val image = compose.onNodeWithContentDescription("${dayName(today)}, today, done").captureToImage().toPixelMap()
        fun close(a: Color, b: Color) =
            maxOf(abs(a.red - b.red), abs(a.green - b.green), abs(a.blue - b.blue)) < 0.06f
        val tickRows = (0 until image.height).filter { y -> (0 until image.width).any { close(image[it, y], shade) } }
        val numberRows = (0 until image.height).filter { y -> (0 until image.width).any { close(image[it, y], number) } }
        assertTrue("no tick", tickRows.isNotEmpty())
        assertTrue("no number", numberRows.isNotEmpty())
        assertTrue("number rows $numberRows, tick rows $tickRows", numberRows.max() < tickRows.min())
    }
}
