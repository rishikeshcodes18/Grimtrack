package com.rishi.habits.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.rishi.habits.R

// key is stored in habits.icon (Material Symbols name). label: TalkBack. defaultName: used when the name is blank.
data class HabitIcon(
    val key: String,
    @param:DrawableRes val drawable: Int,
    @param:StringRes val label: Int,
    @param:StringRes val defaultName: Int,
)

object HabitIcons {
    val all: List<HabitIcon> = listOf(
        HabitIcon("menu_book", R.drawable.ic_menu_book, R.string.icon_menu_book, R.string.habit_default_menu_book),
        HabitIcon("directions_walk", R.drawable.ic_directions_walk, R.string.icon_directions_walk, R.string.habit_default_directions_walk),
        HabitIcon("fitness_center", R.drawable.ic_fitness_center, R.string.icon_fitness_center, R.string.habit_default_fitness_center),
        HabitIcon("self_improvement", R.drawable.ic_self_improvement, R.string.icon_self_improvement, R.string.habit_default_self_improvement),
        HabitIcon("water_drop", R.drawable.ic_water_drop, R.string.icon_water_drop, R.string.habit_default_water_drop),
        HabitIcon("bedtime", R.drawable.ic_bedtime, R.string.icon_bedtime, R.string.habit_default_bedtime),
        HabitIcon("school", R.drawable.ic_school, R.string.icon_school, R.string.habit_default_school),
        HabitIcon("code", R.drawable.ic_code, R.string.icon_code, R.string.habit_default_code),
        HabitIcon("music_note", R.drawable.ic_music_note, R.string.icon_music_note, R.string.habit_default_music_note),
        HabitIcon("restaurant", R.drawable.ic_restaurant, R.string.icon_restaurant, R.string.habit_default_restaurant),
        HabitIcon("edit_note", R.drawable.ic_edit_note, R.string.icon_edit_note, R.string.habit_default_edit_note),
        HabitIcon("check_circle", R.drawable.ic_check_circle, R.string.icon_check_circle, R.string.habit_default_check_circle),
    )

    // Unknown or "" -> null (empty icon box).
    fun forKey(key: String): HabitIcon? = all.firstOrNull { it.key == key }
}
