package com.rishi.habits.ui.history

import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rishi.habits.data.HabitDatabase
import com.rishi.habits.data.HabitEntity
import com.rishi.habits.data.HabitRepository
import com.rishi.habits.logic.FreqType
import com.rishi.habits.ui.theme.GrimTrackTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.ZoneOffset

// M3 "Done when": a 7-day streak seeded through the real stack shows as 7 on screen.
@RunWith(AndroidJUnit4::class)
class HistoryDoneWhenTest {

    @get:Rule
    val compose = createComposeRule()

    private lateinit var db: HabitDatabase
    private val today = LocalDate.of(2026, 12, 1)

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, HabitDatabase::class.java).build()
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun sevenSeededDays_showsSevenOnScreen() {
        val created = LocalDate.of(2026, 11, 1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val repo = HabitRepository(db.habitDao()) { created }
        val id = runBlocking {
            val id = repo.addHabit(
                HabitEntity(
                    name = "Walk", icon = "directions_walk", color = 0, freqType = FreqType.DAILY.dbValue,
                    freqDays = 0, reminderTime = null, createdAt = 0L, updatedAt = 0L,
                )
            )
            (0L..6L).forEach { repo.markDone(id, today.minusDays(it)) }
            id
        }
        val vm = HistoryViewModel(repo, id, { today }, ZoneOffset.UTC)

        // Animated path: the infinite flicker runs, so the clock is advanced by hand.
        compose.mainClock.autoAdvance = false
        compose.setContent {
            val state by vm.state.collectAsState()
            GrimTrackTheme { HistoryScreen(state, animationsOn = true, onBack = {}, onEdit = {}, onPreviousMonth = {}, onNextMonth = {}) }
        }
        // Room loads off the clock: step frames until the figure appears.
        val deadline = System.currentTimeMillis() + 5_000
        while (compose.onAllNodesWithTag("streak_current").fetchSemanticsNodes().isEmpty()) {
            assertTrue("streak_current did not appear", System.currentTimeMillis() < deadline)
            compose.mainClock.advanceTimeByFrame()
            Thread.sleep(16)
        }
        compose.onNodeWithTag("streak_current").assertTextEquals("7")
    }
}
