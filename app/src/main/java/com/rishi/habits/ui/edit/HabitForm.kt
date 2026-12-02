package com.rishi.habits.ui.edit

import com.rishi.habits.data.HabitEntity
import com.rishi.habits.logic.FreqType
import com.rishi.habits.logic.dayBit
import com.rishi.habits.ui.theme.HabitPalette
import java.time.DayOfWeek

// Edit form state. Keeps the mask while the type changes; saves only the selected type.
data class HabitForm(
    val name: String = "",
    val icon: String = DEFAULT_ICON,
    val color: Int = HabitPalette.default,
    val freqType: FreqType = FreqType.DAILY,
    val weekdayMask: Int = 0,
) {
    // defaultName: the icon's default name, saved when the name is blank.
    fun isValid(defaultName: String = ""): Boolean =
        savedName(defaultName).isNotEmpty() && when (freqType) {
            FreqType.DAILY -> true
            FreqType.WEEKDAYS -> weekdayMask != 0
        }

    private fun savedName(defaultName: String): String = name.trim().ifEmpty { defaultName.trim() }

    private val freqDays: Int
        get() = when (freqType) {
            FreqType.DAILY -> 0
            FreqType.WEEKDAYS -> weekdayMask
        }

    fun withFreqType(type: FreqType): HabitForm = copy(
        freqType = type,
        weekdayMask = if (type == FreqType.WEEKDAYS && weekdayMask == 0) MON_TO_FRI else weekdayMask,
    )

    fun toggleDay(day: DayOfWeek): HabitForm = copy(weekdayMask = weekdayMask xor dayBit(day))

    // createdAt and updatedAt are set by the repository.
    fun toEntity(defaultName: String = ""): HabitEntity = HabitEntity(
        name = savedName(defaultName),
        icon = icon,
        color = color,
        freqType = freqType.dbValue,
        freqDays = freqDays,
        reminderTime = null,
        createdAt = 0L,
        updatedAt = 0L,
    )

    // Keeps id, createdAt, reminderTime, archived.
    fun applyTo(existing: HabitEntity, defaultName: String = ""): HabitEntity = existing.copy(
        name = savedName(defaultName),
        icon = icon,
        color = color,
        freqType = freqType.dbValue,
        freqDays = freqDays,
    )

    companion object {
        const val DEFAULT_ICON = "menu_book"
        const val MON_TO_FRI = 31

        fun fromEntity(entity: HabitEntity): HabitForm {
            val type = FreqType.fromDb(entity.freqType)
            return HabitForm(
                name = entity.name,
                icon = entity.icon,
                // Kept as stored (may be 0); drawing falls back to the default.
                color = entity.color,
                freqType = type,
                weekdayMask = if (type == FreqType.WEEKDAYS) entity.freqDays else 0,
            )
        }
    }
}
