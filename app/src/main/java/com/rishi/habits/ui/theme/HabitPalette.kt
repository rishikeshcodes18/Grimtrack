package com.rishi.habits.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import com.rishi.habits.R

// Per-habit colours (owner approved, M2). `colors` are stable IDs stored in habits.color;
// they are never drawn. Each ID maps to a dark and a light shade of the same hue.
// Shades: >= 4.5:1 on surfaceVariant and >= 3:1 on background, card, raised (HabitPaletteContrastTest).
// Six, so each swatch gets a 48dp cell.
object HabitPalette {
    // IDs are historical values (old ember..violet hues), kept so stored habits do not change.
    val colors: List<Int> = listOf(
        0xFFD2602A, // orange
        0xFFB7791F, // yellow
        0xFF2E9A57, // green
        0xFF14918A, // cyan
        0xFF3A7BEA, // red
        0xFF9B5DE5, // pink
    ).map { it.toInt() }

    // Same order as colors. Lighter in dark theme, darker in light theme.
    private val darkShades: List<Color> = listOf(
        Color(0xFFFF7A00), // orange
        Color(0xFFFFF01F), // yellow
        Color(0xFF0FFF50), // green
        Color(0xFF00E5FF), // cyan
        Color(0xFFFF5252), // red
        Color(0xFFFF2BD6), // pink
    )
    private val lightShades: List<Color> = listOf(
        Color(0xFFC2410C), // orange
        Color(0xFF876400), // yellow
        Color(0xFF15803D), // green
        Color(0xFF007A92), // cyan
        Color(0xFFC40C2E), // red
        Color(0xFFC4006B), // pink
    )

    // Content descriptions, same order as colors.
    val labels: List<Int> = listOf(
        R.string.color_orange,
        R.string.color_yellow,
        R.string.color_green,
        R.string.color_cyan,
        R.string.color_red,
        R.string.color_pink,
    )

    val default: Int = colors.first()

    // Old or unknown values (e.g. 0) fall back to the default.
    fun resolve(color: Int): Int = if (color in colors) color else default

    // Stored ID -> shade for the theme. Unknown IDs get the default's shade.
    fun resolve(color: Int, dark: Boolean): Color =
        (if (dark) darkShades else lightShades)[colors.indexOf(resolve(color))]

    // Shade for the current GrimTrackTheme.
    @Composable
    @ReadOnlyComposable
    fun shade(color: Int): Color = resolve(color, LocalIsDarkTheme.current)
}
