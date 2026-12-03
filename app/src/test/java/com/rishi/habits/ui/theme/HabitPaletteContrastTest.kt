package com.rishi.habits.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow
import kotlin.math.sqrt

// WCAG 2.x: each habit colour's themed shade vs the surfaces of that theme.
class HabitPaletteContrastTest {

    private fun channel(c: Int): Double {
        val s = c / 255.0
        return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
    }

    private fun luminance(argb: Int): Double =
        0.2126 * channel(argb shr 16 and 0xFF) +
            0.7152 * channel(argb shr 8 and 0xFF) +
            0.0722 * channel(argb and 0xFF)

    private fun contrast(a: Int, b: Int): Double {
        val (hi, lo) = listOf(luminance(a), luminance(b)).sortedDescending()
        return (hi + 0.05) / (lo + 0.05)
    }

    @Test
    fun contrastFormula_matchesWcagReference() {
        assertEquals(21.0, contrast(Color.Black.toArgb(), Color.White.toArgb()), 0.01)
        assertEquals(1.0, contrast(0xFF777777.toInt(), 0xFF777777.toInt()), 0.0001)
    }

    private val darkSurfaces = mapOf("dark background" to DarkBackground, "dark card" to DarkCard, "dark raised" to DarkRaised)
    private val lightSurfaces = mapOf("light background" to LightBackground, "light card" to LightCard, "light raised" to LightRaised)

    private fun shades(dark: Boolean): List<Int> = HabitPalette.colors.map { HabitPalette.resolve(it, dark).toArgb() }

    private fun belowMin(dark: Boolean, fills: Map<String, Color>, min: Double): List<String> {
        val results = shades(dark).flatMap { shade ->
            fills.map { (name, fill) -> Triple(shade, name, contrast(shade, fill.toArgb())) }
        }
        results.forEach { (c, n, r) -> println("#%06X on %s: %.2f".format(c and 0xFFFFFF, n, r)) }
        return results.filter { it.third < min }.map { (c, n, r) -> "#%06X on %s: %.2f".format(c and 0xFFFFFF, n, r) }
    }

    // Icons and done marks: non-text >= 3:1 on every surface of their own theme.
    @Test
    fun darkShades_atLeast3to1_onDarkSurfaces() {
        val failures = belowMin(dark = true, darkSurfaces, 3.0)
        assertTrue("Below 3:1: $failures", failures.isEmpty())
    }

    @Test
    fun lightShades_atLeast3to1_onLightSurfaces() {
        val failures = belowMin(dark = false, lightSurfaces, 3.0)
        assertTrue("Below 3:1: $failures", failures.isEmpty())
    }

    // Selected day letters are text (labelLarge): WCAG text >= 4.5:1 on the day fill (surfaceVariant).
    @Test
    fun darkShades_atLeast4_5to1_onDarkSelectedDayFill() {
        val failures = belowMin(dark = true, mapOf("dark surfaceVariant" to DarkRaised), 4.5)
        assertTrue("Below 4.5:1: $failures", failures.isEmpty())
    }

    @Test
    fun lightShades_atLeast4_5to1_onLightSelectedDayFill() {
        val failures = belowMin(dark = false, mapOf("light surfaceVariant" to LightRaised), 4.5)
        assertTrue("Below 4.5:1: $failures", failures.isEmpty())
    }

    @Test
    fun everyStoredId_resolvesToOwnShade_inBothThemes() {
        listOf(true, false).forEach { dark ->
            val resolved = shades(dark)
            assertEquals(HabitPalette.colors.size, resolved.size)
            // Shade differs per theme, so the ID itself is not drawn.
            assertTrue(resolved.indices.all { resolved[it] != shades(!dark)[it] })
        }
    }

    @Test
    fun unknownOrZeroId_fallsBackToDefaultShade() {
        listOf(true, false).forEach { dark ->
            val default = HabitPalette.resolve(HabitPalette.default, dark)
            assertEquals(default, HabitPalette.resolve(0, dark))
            assertEquals(default, HabitPalette.resolve(0xFF123456.toInt(), dark))
        }
    }

    // Within one theme: all different and clearly apart (RGB distance).
    @Test
    fun shadesWithinTheme_areDistinct() {
        listOf(true, false).forEach { dark ->
            val s = shades(dark)
            assertEquals(s.size, s.toSet().size)
            for (i in s.indices) for (j in i + 1 until s.size) {
                val d = sqrt(
                    ((s[i] shr 16 and 0xFF) - (s[j] shr 16 and 0xFF)).toDouble().pow(2) +
                        ((s[i] shr 8 and 0xFF) - (s[j] shr 8 and 0xFF)).toDouble().pow(2) +
                        ((s[i] and 0xFF) - (s[j] and 0xFF)).toDouble().pow(2),
                )
                assertTrue("Shades $i and $j too close (dark=$dark): $d", d >= 60.0)
            }
        }
    }

    // Dark onPrimary (Theme.kt: DarkBackground) drawn on the dark accent: text >= 4.5:1.
    @Test
    fun darkOnPrimary_atLeast4_5to1_onDarkAccent() {
        assertEquals(0xFFFF7A00.toInt(), DarkAccent.toArgb())
        val r = contrast(DarkBackground.toArgb(), DarkAccent.toArgb())
        println("onPrimary #141415 on accent #FF7A00: %.2f".format(r))
        assertTrue("onPrimary on dark accent: $r", r >= 4.5)
    }

    @Test
    fun shades_matchOwnerPalette() {
        val dark = listOf(0xFFFF7A00, 0xFFFFF01F, 0xFF0FFF50, 0xFF00E5FF, 0xFFFF5252, 0xFFFF2BD6).map { it.toInt() }
        val light = listOf(0xFFC2410C, 0xFF876400, 0xFF15803D, 0xFF007A92, 0xFFC40C2E, 0xFFC4006B).map { it.toInt() }
        assertEquals(dark, shades(dark = true))
        assertEquals(light, shades(dark = false))
    }

    @Test
    fun palette_hasSixToEightOpaqueDistinctLabelledColors() {
        assertTrue(HabitPalette.colors.size in 6..8)
        assertEquals(HabitPalette.colors.size, HabitPalette.colors.toSet().size)
        assertTrue(HabitPalette.colors.all { it ushr 24 == 0xFF })
        assertEquals(HabitPalette.colors.size, HabitPalette.labels.size)
    }

    // M3 streak fire: fixed palette orange (outer) and yellow (inner) per theme.
    @Test
    fun fireColors_arePaletteOrangeAndYellowShades() {
        assertEquals(0xFFFF7A00.toInt(), FireColors.outer(dark = true).toArgb())
        assertEquals(0xFFFFF01F.toInt(), FireColors.inner(dark = true).toArgb())
        assertEquals(0xFFC2410C.toInt(), FireColors.outer(dark = false).toArgb())
        assertEquals(0xFF876400.toInt(), FireColors.inner(dark = false).toArgb())
    }

    private fun fireBelow(dark: Boolean, fills: Map<String, Color>, layers: List<Color>, min: Double): List<String> =
        layers.flatMap { layer ->
            fills.map { (name, fill) -> Triple(layer.toArgb(), name, contrast(layer.toArgb(), fill.toArgb())) }
        }.filter { it.third < min }
            .map { (c, n, r) -> "#%06X on %s (dark=$dark): %.2f".format(c and 0xFFFFFF, n, r) }

    // Non-text graphic: >= 3:1 on every surface of its theme.
    @Test
    fun fireColors_atLeast3to1_onAllSurfaces() {
        val failures =
            fireBelow(true, darkSurfaces, listOf(FireColors.outer(true), FireColors.inner(true)), 3.0) +
                fireBelow(false, lightSurfaces, listOf(FireColors.outer(false), FireColors.inner(false)), 3.0)
        assertTrue("Below 3:1: $failures", failures.isEmpty())
    }

    // Streak figure is large text in FireColors.outer: >= 3:1 on background and card.
    @Test
    fun streakNumber_atLeast3to1_onBackgroundAndCard() {
        val failures =
            fireBelow(true, mapOf("dark background" to DarkBackground, "dark card" to DarkCard), listOf(FireColors.outer(true)), 3.0) +
                fireBelow(false, mapOf("light background" to LightBackground, "light card" to LightCard), listOf(FireColors.outer(false)), 3.0)
        assertTrue("Below 3:1: $failures", failures.isEmpty())
    }

    // History today marker: outline border on raised fill, inside the card. Non-text >= 3:1 on both.
    @Test
    fun todayMarkerBorder_atLeast3to1_onRaisedAndCard() {
        val failures =
            fireBelow(true, mapOf("dark raised" to DarkRaised, "dark card" to DarkCard), listOf(DarkTextMuted), 3.0) +
                fireBelow(false, mapOf("light raised" to LightRaised, "light card" to LightCard), listOf(LightTextMuted), 3.0)
        assertTrue("Below 3:1: $failures", failures.isEmpty())
    }

    // Today heatmap (M3.1): due-not-done grey is faint on purpose, but must be visible on the card.
    @Test
    fun heatDueGrey_visibleOnCard() {
        val failures =
            fireBelow(true, mapOf("dark card" to DarkCard), listOf(HeatDueDark), 1.4) +
                fireBelow(false, mapOf("light card" to LightCard), listOf(HeatDueLight), 1.4)
        assertTrue("Below 1.4:1: $failures", failures.isEmpty())
    }

    // Done cells carry the meaning: >= 3:1 on the card and on the due grey next to them.
    @Test
    fun heatDone_everyShade_atLeast3to1_onCardAndDueGrey() {
        val darkShades = HabitPalette.colors.map { HabitPalette.resolve(it, true) }
        val lightShades = HabitPalette.colors.map { HabitPalette.resolve(it, false) }
        val failures =
            fireBelow(true, mapOf("dark card" to DarkCard, "dark due grey" to HeatDueDark), darkShades, 3.0) +
                fireBelow(false, mapOf("light card" to LightCard, "light due grey" to HeatDueLight), lightShades, 3.0)
        assertTrue("Below 3:1: $failures", failures.isEmpty())
    }

    // Today badge figure is small text (14sp): >= 4.5:1 on the card, live and muted.
    @Test
    fun streakBadgeFigure_atLeast4_5to1_onCard() {
        val failures =
            fireBelow(true, mapOf("dark card" to DarkCard), listOf(FireColors.outer(true), DarkTextMuted), 4.5) +
                fireBelow(false, mapOf("light card" to LightCard), listOf(FireColors.outer(false), LightTextMuted), 4.5)
        assertTrue("Below 4.5:1: $failures", failures.isEmpty())
    }

    // Ring percent is 16sp text in onSurface: >= 4.5:1 on the card.
    @Test
    fun completionPercent_onSurface_atLeast4_5to1_onCard() {
        val dark = contrast(DarkText.toArgb(), DarkCard.toArgb())
        val light = contrast(LightText.toArgb(), LightCard.toArgb())
        assertTrue("dark $dark, light $light", dark >= 4.5 && light >= 4.5)
    }

    // Reminder ruler (M5) sits on the background: centre number in the accent, others and major ticks muted.
    @Test
    fun rulerCentre_accent_atLeast4_5to1_onBackground() {
        val dark = contrast(DarkAccent.toArgb(), DarkBackground.toArgb())
        val light = contrast(LightAccent.toArgb(), LightBackground.toArgb())
        println("ruler accent on background: dark %.2f, light %.2f".format(dark, light))
        assertTrue("dark $dark, light $light", dark >= 4.5 && light >= 4.5)
    }

    @Test
    fun rulerOthers_muted_atLeast4_5to1_onBackground() {
        val dark = contrast(DarkTextMuted.toArgb(), DarkBackground.toArgb())
        val light = contrast(LightTextMuted.toArgb(), LightBackground.toArgb())
        println("ruler muted on background: dark %.2f, light %.2f".format(dark, light))
        assertTrue("dark $dark, light $light", dark >= 4.5 && light >= 4.5)
    }

    // Selection tick (accent, 24dp icon) on the raised surface: >= 3:1.
    @Test
    fun selectionTick_accent_atLeast3to1_onRaised() {
        val dark = contrast(DarkAccent.toArgb(), DarkRaised.toArgb())
        val light = contrast(LightAccent.toArgb(), LightRaised.toArgb())
        assertTrue("dark $dark, light $light", dark >= 3.0 && light >= 3.0)
    }
}
