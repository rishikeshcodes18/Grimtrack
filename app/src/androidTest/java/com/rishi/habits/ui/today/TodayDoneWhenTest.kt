package com.rishi.habits.ui.today

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rishi.habits.data.HabitDatabase
import com.rishi.habits.data.HabitEntity
import com.rishi.habits.data.HabitRepository
import com.rishi.habits.logic.FreqType
import com.rishi.habits.logic.HeatCell
import com.rishi.habits.logic.weekdayMask
import com.rishi.habits.ui.theme.GrimTrackTheme
import com.rishi.habits.ui.theme.HeatDueDark
import com.rishi.habits.ui.theme.HeatDueLight
import com.rishi.habits.ui.theme.LocalIsDarkTheme
import com.rishi.habits.ui.theme.HabitPalette
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.DayOfWeek.FRIDAY
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.WEDNESDAY
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.math.abs

// M3.1 "Done when": a 7-day streak shows 7; the month heatmap has the done cells and, for Gym, an X on every unscheduled day.
// Today = Wed 16 Dec 2026 (plan said Tue 15, but a Mon/Wed/Fri habit is not on Today on a Tuesday). Dec d = index d.
@RunWith(AndroidJUnit4::class)
class TodayDoneWhenTest {

    @get:Rule
    val compose = createComposeRule()

    private lateinit var db: HabitDatabase
    private val today = LocalDate.of(2026, 12, 16)
    private val offIndexes = setOf(1, 3, 5, 6, 8, 10, 12, 13, 15, 17, 19, 20, 22, 24, 26, 27, 29, 31)
    private val gymDone = setOf(2, 4, 7, 9, 11, 14)

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, HabitDatabase::class.java).build()
    }

    @After
    fun tearDown() = db.close()

    private fun habit(name: String, color: Int, freqType: FreqType, freqDays: Int) = HabitEntity(
        name = name, icon = "ic_walk", color = color, freqType = freqType.dbValue,
        freqDays = freqDays, reminderTime = null, createdAt = 0L, updatedAt = 0L,
    )

    private fun indexesOf(cells: List<HeatCell>, cell: HeatCell) = cells.indices.filter { cells[it] == cell }.toSet()

    @Test
    fun sevenDayStreak_showsSeven_monthHeatmapDoneAndXCells() {
        val created = LocalDate.of(2026, 12, 1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val repo = HabitRepository(db.habitDao()) { created }
        val gymColor = HabitPalette.colors[3]
        runBlocking {
            val walk = repo.addHabit(habit("Walk", HabitPalette.colors[0], FreqType.DAILY, 0))
            (10..16).forEach { repo.markDone(walk, LocalDate.of(2026, 12, it)) }
            val gym = repo.addHabit(habit("Gym", gymColor, FreqType.WEEKDAYS, weekdayMask(MONDAY, WEDNESDAY, FRIDAY)))
            gymDone.forEach { repo.markDone(gym, LocalDate.of(2026, 12, it)) }
        }
        val vm = TodayViewModel(repo, { ZoneOffset.UTC }) { today }
        var gymShade = Color.Unspecified
        var outline = Color.Unspecified
        var faint = Color.Unspecified
        compose.setContent {
            val state by vm.state.collectAsStateWithLifecycle()
            GrimTrackTheme {
                gymShade = HabitPalette.shade(gymColor)
                outline = MaterialTheme.colorScheme.outline
                faint = if (LocalIsDarkTheme.current) HeatDueDark else HeatDueLight
                TodayScreen(state, onToggle = {}, onAdd = {}, onOpenHabit = {})
            }
        }
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Gym").fetchSemanticsNodes().isNotEmpty() }

        // Rows share created_at, so find each row's position in the list.
        val names = vm.state.value.habits.map { it.habit.name }

        // UI: Walk badge.
        compose.onAllNodesWithTag("streak_badge")[names.indexOf("Walk")]
            .assertContentDescriptionEquals("Current streak 7 days")
        compose.onAllNodesWithText("7", useUnmergedTree = true).assertCountEquals(1)
        compose.onNodeWithText("Walk").assertTextEquals("Walk")

        // Ring: Walk live Dec 1..15 = 15 + today ticked = 16, done 7 -> 43%. Gym 6 of 6 scheduled days.
        compose.onAllNodesWithTag("completion_ring")[names.indexOf("Walk")]
            .assertContentDescriptionEquals("43 percent, 7 of 16 days")
        compose.onAllNodesWithTag("completion_ring")[names.indexOf("Gym")]
            .assertContentDescriptionEquals("100 percent, 6 of 6 days")
        compose.onAllNodesWithText("43%", useUnmergedTree = true).assertCountEquals(1)
        compose.onAllNodesWithText("7/16", useUnmergedTree = true).assertCountEquals(1)
        compose.onAllNodesWithText("100%", useUnmergedTree = true).assertCountEquals(1)
        compose.onAllNodesWithText("6/6", useUnmergedTree = true).assertCountEquals(1)

        // State: cells.
        val rows = vm.state.value.habits.associateBy { it.habit.name }
        val walkCells = rows.getValue("Walk").heatmap
        val gymCells = rows.getValue("Gym").heatmap
        assertEquals(35, gymCells.size)
        assertEquals((10..16).toSet(), indexesOf(walkCells, HeatCell.DONE))
        assertEquals(gymDone, indexesOf(gymCells, HeatCell.DONE))
        assertEquals(offIndexes, indexesOf(gymCells, HeatCell.OFF))
        assertEquals(setOf(18, 21, 23, 25, 28, 30), indexesOf(gymCells, HeatCell.FUTURE))

        // Pixels: Dec 2 cell = Gym shade, Dec 1 cell centre = X crossing in outline grey.
        val node = compose.onAllNodesWithTag("heatmap", useUnmergedTree = true)[names.indexOf("Gym")]
        val image = node.captureToImage().toPixelMap()
        val px = with(compose.density) { 1.dp.toPx() }
        val gridTop = image.height - (16 * (gymCells.size / 7) - 4) * px
        fun centre(index: Int): Color {
            val x = ((index % 7) * 16 + 6) * px
            val y = gridTop + ((index / 7) * 16 + 6) * px
            return image[x.toInt(), y.toInt()]
        }
        assertClose(gymShade, centre(2))
        assertClose(outline, centre(1))
        // Index 0 lies before the 1st: faint dot in the middle of the cell; its corner stays empty.
        assertClose(faint, centre(0))
        val corner = image[(1 * px).toInt(), (gridTop + 1 * px).toInt()]
        assertTrue("corner $corner is still the dot colour", abs(faint.red - corner.red) > 0.02f || abs(faint.green - corner.green) > 0.02f || abs(faint.blue - corner.blue) > 0.02f)
    }

    private fun assertClose(expected: Color, actual: Color) {
        val diff = maxOf(abs(expected.red - actual.red), abs(expected.green - actual.green), abs(expected.blue - actual.blue))
        assertTrue("expected $expected, got $actual", diff < 0.06f)
    }
}
