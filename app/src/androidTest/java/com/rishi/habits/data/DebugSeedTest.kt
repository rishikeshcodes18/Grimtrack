package com.rishi.habits.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rishi.habits.logic.FreqType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DebugSeedTest {

    private lateinit var db: HabitDatabase
    private lateinit var repo: HabitRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, HabitDatabase::class.java).build()
        repo = HabitRepository(db.habitDao())
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun seedIfEmpty_emptyDb_insertsThreeDailyHabits() = runTest {
        seedIfEmpty(repo)
        val habits = repo.observeActiveHabits().first()
        assertEquals(setOf("Read 20 pages", "Walk 30 min", "Stretch"), habits.map { it.name }.toSet())
        assertTrue(habits.all { it.freqType == FreqType.DAILY.dbValue })
    }

    @Test
    fun seedIfEmpty_runTwice_stillThree() = runTest {
        seedIfEmpty(repo)
        seedIfEmpty(repo)
        assertEquals(3, repo.observeActiveHabits().first().size)
    }

    @Test
    fun seedIfEmpty_onlyArchivedHabits_doesNotSeed() = runTest {
        repo.addHabit(
            HabitEntity(
                name = "Old",
                icon = "",
                color = 0,
                freqType = FreqType.DAILY.dbValue,
                freqDays = 0,
                reminderTime = null,
                archived = true,
                createdAt = 0L,
                updatedAt = 0L,
            )
        )
        seedIfEmpty(repo)
        assertTrue(repo.observeActiveHabits().first().isEmpty())
    }
}
