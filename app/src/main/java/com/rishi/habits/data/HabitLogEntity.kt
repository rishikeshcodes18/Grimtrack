package com.rishi.habits.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.rishi.habits.provider.HabitContract.Habits
import com.rishi.habits.provider.HabitContract.Logs
import com.rishi.habits.provider.HabitContract.Status

// date is epoch day. One row per habit per day.
@Entity(
    tableName = Logs.TABLE,
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = [Habits.ID],
            childColumns = [Logs.HABIT_ID],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = [Logs.HABIT_ID]),
        Index(value = [Logs.HABIT_ID, Logs.DATE], unique = true),
    ],
)
data class HabitLogEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = Logs.ID) val id: Long = 0,
    @ColumnInfo(name = Logs.HABIT_ID) val habitId: Long,
    @ColumnInfo(name = Logs.DATE) val date: Long,
    @ColumnInfo(name = Logs.COUNT) val count: Int = 1,
    @ColumnInfo(name = Logs.STATUS) val status: String = Status.DONE,
    @ColumnInfo(name = Logs.NOTE) val note: String? = null,
    @ColumnInfo(name = Logs.UPDATED_AT) val updatedAt: Long,
    @ColumnInfo(name = Logs.SYNCED) val synced: Boolean = false,
)
