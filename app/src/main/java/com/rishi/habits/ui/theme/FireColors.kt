package com.rishi.habits.ui.theme

import androidx.compose.ui.graphics.Color

// Streak fire (owner approved, M3): palette orange outer, yellow inner, same for every habit.
// outer is also the streak figure colour. Contrast pinned in HabitPaletteContrastTest.
object FireColors {
    fun outer(dark: Boolean): Color = HabitPalette.resolve(HabitPalette.colors[0], dark)
    fun inner(dark: Boolean): Color = HabitPalette.resolve(HabitPalette.colors[1], dark)
}
