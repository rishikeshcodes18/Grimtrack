package com.rishi.habits.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.rishi.habits.provider.HabitContract.Habits

// Times are epoch millis. reminderTime is minutes after midnight.
@Entity(tableName = Habits.TABLE)
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = Habits.ID) val id: Long = 0,
    @ColumnInfo(name = Habits.NAME) val name: String,
    @ColumnInfo(name = Habits.ICON) val icon: String,
    @ColumnInfo(name = Habits.COLOR) val color: Int,
    @ColumnInfo(name = Habits.FREQ_TYPE) val freqType: String,
    @ColumnInfo(name = Habits.FREQ_DAYS) val freqDays: Int,
    @ColumnInfo(name = Habits.TARGET_COUNT) val targetCount: Int = 1,
    @ColumnInfo(name = Habits.REMINDER_TIME) val reminderTime: Int?,
    @ColumnInfo(name = Habits.ARCHIVED) val archived: Boolean = false,
    @ColumnInfo(name = Habits.CREATED_AT) val createdAt: Long,
    @ColumnInfo(name = Habits.UPDATED_AT) val updatedAt: Long,
    @ColumnInfo(name = Habits.SYNCED) val synced: Boolean = false,
    // Today list order. defaultValue must match MIGRATION_1_2.
    @ColumnInfo(name = Habits.SORT_ORDER, defaultValue = "0") val sortOrder: Int = 0,
)
