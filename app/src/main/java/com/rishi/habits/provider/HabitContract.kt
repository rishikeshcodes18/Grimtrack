package com.rishi.habits.provider

// Table and column names in one place. Shared later with the ContentProvider (M5).
object HabitContract {
    const val AUTHORITY = "com.rishi.habits.provider"

    object Habits {
        const val TABLE = "habits"
        const val ID = "id"
        const val NAME = "name"
        const val ICON = "icon"
        const val COLOR = "color"
        const val FREQ_TYPE = "freq_type"
        const val FREQ_DAYS = "freq_days"
        const val TARGET_COUNT = "target_count"
        const val REMINDER_TIME = "reminder_time"
        const val ARCHIVED = "archived"
        const val SORT_ORDER = "sort_order"
        const val CREATED_AT = "created_at"
        const val UPDATED_AT = "updated_at"
        const val SYNCED = "synced"
    }

    object Logs {
        const val TABLE = "habit_logs"
        const val ID = "id"
        const val HABIT_ID = "habit_id"
        const val DATE = "date"
        const val COUNT = "count"
        const val STATUS = "status"
        const val NOTE = "note"
        const val UPDATED_AT = "updated_at"
        const val SYNCED = "synced"
    }

    object FreqTypes {
        const val DAILY = "daily"
        const val WEEKDAYS = "weekdays"
        const val X_PER_WEEK = "x_per_week"
    }

    object Status {
        const val DONE = "done"
        const val SKIP = "skip"
    }
}
