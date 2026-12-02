package com.rishi.habits.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf

// Neutral surfaces: no tint, one accent (primary).
private val DarkColorScheme = darkColorScheme(
    primary = DarkAccent,
    onPrimary = DarkBackground,
    secondary = DarkTextSecondary,
    onSecondary = DarkBackground,
    tertiary = DarkTextSecondary,
    onTertiary = DarkBackground,
    background = DarkBackground,
    onBackground = DarkText,
    surface = DarkCard,
    onSurface = DarkText,
    surfaceVariant = DarkRaised,
    onSurfaceVariant = DarkTextSecondary,
    surfaceTint = DarkCard,
    surfaceContainerLowest = DarkDeepest,
    surfaceContainerLow = DarkCard,
    surfaceContainer = DarkCard,
    surfaceContainerHigh = DarkRaised,
    surfaceContainerHighest = DarkRaised,
    outline = DarkTextMuted,
    outlineVariant = DarkHairline,
    error = DarkError,
    onError = DarkBackground,
)

private val LightColorScheme = lightColorScheme(
    primary = LightAccent,
    onPrimary = LightCard,
    secondary = LightTextSecondary,
    onSecondary = LightCard,
    tertiary = LightTextSecondary,
    onTertiary = LightCard,
    background = LightBackground,
    onBackground = LightText,
    surface = LightCard,
    onSurface = LightText,
    surfaceVariant = LightRaised,
    onSurfaceVariant = LightTextSecondary,
    surfaceTint = LightCard,
    surfaceContainerLowest = LightCard,
    surfaceContainerLow = LightBackground,
    surfaceContainer = LightBackground,
    surfaceContainerHigh = LightRaised,
    surfaceContainerHighest = LightRaised,
    outline = LightTextMuted,
    outlineVariant = LightHairline,
    error = LightError,
    onError = LightCard,
)

// True inside a dark GrimTrackTheme.
val LocalIsDarkTheme = staticCompositionLocalOf { false }

// Haptics setting: false = no vibration from the UI.
val LocalHaptics = staticCompositionLocalOf { true }

@Composable
fun GrimTrackTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalIsDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
            typography = Typography,
            content = content
        )
    }
}
