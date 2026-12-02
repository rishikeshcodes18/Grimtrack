package com.rishi.habits.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

// Hand-written (no room-testing library): build a v1 file DB from 1.json, open it with Room v2.
@RunWith(AndroidJUnit4::class)
class HabitMigrationTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val name = "migration-test.db"
    private var db: HabitDatabase? = null

    @Before
    fun setUp() {
        context.deleteDatabase(name)
    }

    @After
    fun tearDown() {
        db?.close()
        context.deleteDatabase(name)
    }

    private fun createV1(rows: Boolean) {
        val v1 = SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(name), null)
        v1.execSQL("CREATE TABLE IF NOT EXISTS `habits` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `icon` TEXT NOT NULL, `color` INTEGER NOT NULL, `freq_type` TEXT NOT NULL, `freq_days` INTEGER NOT NULL, `target_count` INTEGER NOT NULL, `reminder_time` INTEGER, `archived` INTEGER NOT NULL, `created_at` INTEGER NOT NULL, `updated_at` INTEGER NOT NULL, `synced` INTEGER NOT NULL)")
        v1.execSQL("CREATE TABLE IF NOT EXISTS `habit_logs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `habit_id` INTEGER NOT NULL, `date` INTEGER NOT NULL, `count` INTEGER NOT NULL, `status` TEXT NOT NULL, `note` TEXT, `updated_at` INTEGER NOT NULL, `synced` INTEGER NOT NULL, FOREIGN KEY(`habit_id`) REFERENCES `habits`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )")
        v1.execSQL("CREATE INDEX IF NOT EXISTS `index_habit_logs_habit_id` ON `habit_logs` (`habit_id`)")
        v1.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_habit_logs_habit_id_date` ON `habit_logs` (`habit_id`, `date`)")
        v1.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
        v1.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '4df9185e51e6a6606a975a710ee7677c')")
        if (rows) {
            // id, name, archived, created_at: ids 1..4 with created_at 300, 100, 200, 100 (tie).
            listOf(Triple(1, "A", 300), Triple(2, "B", 100), Triple(3, "C", 200), Triple(4, "D", 100)).forEach { (id, n, created) ->
                val archived = if (id == 3) 1 else 0
                v1.execSQL("INSERT INTO habits VALUES($id, '$n', 'ic', 0, 'daily', 0, 1, NULL, $archived, $created, 5, 1)")
            }
            v1.execSQL("INSERT INTO habit_logs VALUES(1, 1, 100, 1, 'done', NULL, 5, 1)")
            v1.execSQL("INSERT INTO habit_logs VALUES(2, 2, 100, 1, 'done', NULL, 5, 1)")
            v1.execSQL("INSERT INTO habit_logs VALUES(3, 2, 101, 1, 'done', NULL, 5, 1)")
        }
        v1.version = 1
        v1.close()
    }

    private fun openV2(): HabitDatabase =
        Room.databaseBuilder(context, HabitDatabase::class.java, name)
            .addMigrations(MIGRATION_1_2)
            .build().also { db = it }

    private fun allHabits(d: HabitDatabase) = runBlocking { d.habitDao().getAllHabitsOrdered() }

    @Test
    fun migrate1To2_keepsHabitsAndLogs() {
        createV1(rows = true)
        val d = openV2()
        val habits = allHabits(d).sortedBy { it.id }
        assertEquals(listOf("A", "B", "C", "D"), habits.map { it.name })
        assertEquals(listOf(false, false, true, false), habits.map { it.archived })
        assertEquals(listOf(5L, 5L, 5L, 5L), habits.map { it.updatedAt })
        runBlocking {
            assertEquals(1, d.habitDao().getLogsForHabit(1).size)
            assertEquals(2, d.habitDao().getLogsForHabit(2).size)
        }
    }

    @Test
    fun migrate1To2_backfillsByCreatedAtThenId() {
        createV1(rows = true)
        val habits = allHabits(openV2()).sortedBy { it.sortOrder }
        // created_at: B 100, D 100 (higher id), C 200 (archived), A 300.
        assertEquals(listOf("B", "D", "C", "A"), habits.map { it.name })
        assertEquals(listOf(0, 1, 2, 3), habits.map { it.sortOrder })
    }

    @Test
    fun migrate1To2_emptyDb_opens() {
        createV1(rows = false)
        assertEquals(0, allHabits(openV2()).size)
    }

    @Test
    fun afterMigration_newHabitAtBottom() {
        createV1(rows = true)
        val d = openV2()
        val repo = HabitRepository(d.habitDao()) { 1_000L }
        val id = runBlocking {
            repo.addHabit(
                HabitEntity(name = "E", icon = "ic", color = 0, freqType = "daily", freqDays = 0, reminderTime = null, createdAt = 0, updatedAt = 0)
            )
        }
        assertEquals(4, allHabits(d).first { it.id == id }.sortOrder)
    }
}
