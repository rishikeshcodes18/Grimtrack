package com.rishi.habits.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// ui.md: sizes 12/14/16/22-28/32-40, weights 400/500, letter spacing 0, tnum on figures. Roboto for now.
private fun style(size: Int, line: Int, weight: FontWeight, tnum: Boolean = false) = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = 0.sp,
    fontFeatureSettings = if (tnum) "tnum" else null,
)

val Typography = Typography(
    displayLarge = style(40, 48, FontWeight.Medium, tnum = true),
    displayMedium = style(36, 44, FontWeight.Medium, tnum = true),
    displaySmall = style(32, 40, FontWeight.Medium, tnum = true),
    headlineLarge = style(28, 36, FontWeight.Medium),
    headlineMedium = style(26, 34, FontWeight.Medium),
    headlineSmall = style(24, 32, FontWeight.Medium),
    titleLarge = style(22, 28, FontWeight.Medium),
    titleMedium = style(16, 24, FontWeight.Medium),
    titleSmall = style(14, 20, FontWeight.Medium),
    bodyLarge = style(16, 24, FontWeight.Normal),
    bodyMedium = style(14, 20, FontWeight.Normal),
    bodySmall = style(12, 16, FontWeight.Normal),
    labelLarge = style(14, 20, FontWeight.Medium),
    labelMedium = style(12, 16, FontWeight.Medium),
    labelSmall = style(12, 16, FontWeight.Medium),
)
