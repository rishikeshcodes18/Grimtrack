package com.rishi.habits.data

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.rishi.habits.provider.HabitContract.Habits

// v2: sort_order for the Today list. Backfill = current order (created_at, then id), archived included.
// updated_at and synced are not touched (no user edit).
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        val t = Habits.TABLE
        val c = Habits.CREATED_AT
        val i = Habits.ID
        val s = Habits.SORT_ORDER
        db.execSQL("ALTER TABLE $t ADD COLUMN $s INTEGER NOT NULL DEFAULT 0")
        db.execSQL(
            "UPDATE $t SET $s = (SELECT COUNT(*) FROM $t h2 WHERE h2.$c < $t.$c OR (h2.$c = $t.$c AND h2.$i < $t.$i))"
        )
    }
}
