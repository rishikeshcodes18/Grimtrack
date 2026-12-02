package com.rishi.habits.ui.today

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.down
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.moveBy
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.up
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rishi.habits.data.HabitDatabase
import com.rishi.habits.data.HabitEntity
import com.rishi.habits.data.HabitRepository
import com.rishi.habits.logic.FreqType
import com.rishi.habits.ui.theme.GrimTrackTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.ZoneOffset

// M3.2 "Done when": drag a habit, recreate, the order stays; select two, delete, they and their logs are gone.
@RunWith(AndroidJUnit4::class)
class TodaySelectReorderDoneWhenTest {

    @get:Rule
    val compose = createComposeRule()

    private lateinit var db: HabitDatabase
    private lateinit var repo: HabitRepository
    private val today = LocalDate.of(2026, 12, 16)

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, HabitDatabase::class.java).build()
        repo = HabitRepository(db.habitDao()) { 5_000L }
    }

    @After
    fun tearDown() = db.close()

    private fun habit(name: String) = HabitEntity(
        name = name, icon = "ic_walk", color = 0, freqType = FreqType.DAILY.dbValue,
        freqDays = 0, reminderTime = null, createdAt = 0L, updatedAt = 0L,
    )

    private fun newViewModel() = TodayViewModel(repo, { ZoneOffset.UTC }) { today }

    private fun show(vm: TodayViewModel) {
        compose.setContent {
            val state by vm.state.collectAsStateWithLifecycle()
            GrimTrackTheme {
                TodayScreen(
                    state, onToggle = vm::onToggle, onAdd = {}, onOpenHabit = {},
                    onLongPress = vm::onLongPress, onSelectToggle = vm::onSelectToggle,
                    onClearSelection = vm::clearSelection, onDeleteSelected = vm::deleteSelected,
                    onMove = vm::onMove, onMoveBy = vm::moveBy,
                )
            }
        }
        compose.waitUntil(5_000) { compose.onAllNodesWithText("A").fetchSemanticsNodes().isNotEmpty() }
    }

    private fun orderOf(vm: TodayViewModel): List<String> = runBlocking {
        withTimeout(5_000) { vm.state.first { !it.loading && it.habits.isNotEmpty() } }.habits.map { it.habit.name }
    }

    @Test
    fun dragThenRecreate_orderKept() {
        runBlocking { listOf("A", "B", "C").forEach { repo.addHabit(habit(it)) } }
        val vm = newViewModel()
        show(vm)
        // Drag C up past B and A (2.2 card heights is a bit over two slots).
        val height = compose.onNodeWithText("C").getBoundsInRoot().let { it.bottom - it.top }
        val total = with(compose.density) { height.toPx() } * -2.2f
        compose.onNodeWithText("C").performTouchInput { down(center) }
        compose.mainClock.advanceTimeBy(android.view.ViewConfiguration.getLongPressTimeout().toLong() + 100)
        compose.onNodeWithText("C").performTouchInput { repeat(20) { moveBy(Offset(0f, total / 20)) } }
        compose.waitForIdle()
        compose.onNodeWithText("C").performTouchInput { up() }
        compose.waitForIdle()
        compose.waitUntil(5_000) { orderOf(vm) == listOf("C", "A", "B") }

        // Same DB, fresh view model = app reopened.
        assertEquals(listOf("C", "A", "B"), orderOf(newViewModel()))
        val rows = runBlocking { db.habitDao().getAllHabitsOrdered() }
        assertEquals(listOf("C", "A", "B"), rows.map { it.name })
        assertEquals(listOf(0, 1, 2), rows.map { it.sortOrder })
        assertTrue(rows.none { it.synced })
    }

    @Test
    fun selectTwoDelete_habitsAndLogsGone_selectionEnds() {
        val ids = runBlocking { listOf("A", "B", "C").map { repo.addHabit(habit(it)) } }
        runBlocking { ids.forEach { repo.markDone(it, today.minusDays(1)) } }
        val vm = newViewModel()
        show(vm)
        compose.onNodeWithText("A").performTouchInput { longClick() }
        compose.waitForIdle()
        compose.onNodeWithText("1 selected").assertIsDisplayed()
        compose.onNodeWithText("B").performClick()
        compose.onNodeWithText("2 selected").assertIsDisplayed()
        compose.onNodeWithContentDescription("Delete selected").performClick()
        compose.onNodeWithText("Delete 2 habits?").assertIsDisplayed()
        compose.onNodeWithText("Delete").performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithText("A").fetchSemanticsNodes().isEmpty() }

        compose.onNodeWithText("C").assertIsDisplayed()
        assertEquals(0, compose.onAllNodesWithText("B").fetchSemanticsNodes().size)
        assertEquals(0, compose.onAllNodesWithText("2 selected").fetchSemanticsNodes().size)
        assertFalse(vm.state.value.selecting)
        val dao = db.habitDao()
        runBlocking {
            assertEquals(listOf("C"), dao.getAllHabitsOrdered().map { it.name })
            assertEquals(0, dao.getLogsForHabit(ids[0]).size + dao.getLogsForHabit(ids[1]).size)
            assertEquals(1, dao.getLogsForHabit(ids[2]).size)
        }
    }
}
