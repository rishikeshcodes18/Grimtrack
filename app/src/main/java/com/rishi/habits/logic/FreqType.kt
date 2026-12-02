package com.rishi.habits.logic

import com.rishi.habits.provider.HabitContract
import java.time.DayOfWeek
import java.time.LocalDate

enum class FreqType(val dbValue: String) {
    DAILY(HabitContract.FreqTypes.DAILY),
    WEEKDAYS(HabitContract.FreqTypes.WEEKDAYS);

    companion object {
        // x_per_week was removed in M3.4: old rows read as daily. Other unknown values still fail.
        fun fromDb(value: String): FreqType =
            if (value == HabitContract.FreqTypes.X_PER_WEEK) DAILY
            else entries.firstOrNull { it.dbValue == value } ?: error("Unknown freq_type: $value")
    }
}

// Bit for a weekday: Mon=1, Tue=2, Wed=4 ... Sun=64.
fun dayBit(day: DayOfWeek): Int = 1 shl (day.value - 1)

fun weekdayMask(vararg days: DayOfWeek): Int = days.fold(0) { mask, day -> mask or dayBit(day) }

fun isScheduled(mask: Int, date: LocalDate): Boolean = mask and dayBit(date.dayOfWeek) != 0

// Shown on Today that day.
fun isDueOn(freqType: FreqType, freqDays: Int, date: LocalDate): Boolean = when (freqType) {
    FreqType.DAILY -> true
    FreqType.WEEKDAYS -> isScheduled(freqDays, date)
}
