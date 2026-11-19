package com.example

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ui.theme.HisaabAmoled
import com.example.ui.theme.HisaabColors
import com.example.ui.theme.HisaabDark
import com.example.ui.theme.HisaabLight
import com.example.ui.theme.WindowClass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

class DesignSystemContrastTest {

    private fun sRgbToLinear(c: Float): Double {
        val cv = c.toDouble()
        return if (cv <= 0.04045) {
            cv / 12.92
        } else {
            ((cv + 0.055) / 1.055).pow(2.4)
        }
    }

    private fun relativeLuminance(color: Color): Double {
        val r = sRgbToLinear(color.red)
        val g = sRgbToLinear(color.green)
        val b = sRgbToLinear(color.blue)
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    private fun contrastRatio(c1: Color, c2: Color): Double {
        val l1 = relativeLuminance(c1)
        val l2 = relativeLuminance(c2)
        val lighter = maxOf(l1, l2)
        val darker = minOf(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun assertContrast(
        name: String,
        fg: Color,
        bg: Color,
        minRatio: Double
    ) {
        val ratio = contrastRatio(fg, bg)
        assertTrue(
            "Contrast for $name ($ratio) should be >= $minRatio",
            ratio >= minRatio
        )
    }

    private fun verifyPalette(name: String, colors: HisaabColors) {
        // High contrast body text assertions (>= 4.5:1)
        assertContrast("$name: ink on canvas", colors.ink, colors.canvas, 4.5)
        assertContrast("$name: ink on surface", colors.ink, colors.surface, 4.5)
        assertContrast("$name: ink on surfaceRaised", colors.ink, colors.surfaceRaised, 4.5)
        assertContrast("$name: inkSecondary on canvas", colors.inkSecondary, colors.canvas, 4.5)
        assertContrast("$name: inkSecondary on surface", colors.inkSecondary, colors.surface, 4.5)
        assertContrast("$name: onPrimary on primary", colors.onPrimary, colors.primary, 4.5)
        assertContrast("$name: onAccent on accent", colors.onAccent, colors.accent, 4.5)
        assertContrast("$name: onHero on heroTop", colors.onHero, colors.heroTop, 4.5)
        assertContrast("$name: onHero on heroBottom", colors.onHero, colors.heroBottom, 4.5)

        // Accent / semantic indicator assertions (>= 3.0:1 for large/accent)
        assertContrast("$name: income on canvas", colors.income, colors.canvas, 3.0)
        assertContrast("$name: expense on canvas", colors.expense, colors.canvas, 3.0)
        assertContrast("$name: transfer on canvas", colors.transfer, colors.canvas, 3.0)
        assertContrast("$name: warning on canvas", colors.warning, colors.canvas, 3.0)
    }

    @Test
    fun testHisaabLightContrast() {
        verifyPalette("HisaabLight", HisaabLight)
    }

    @Test
    fun testHisaabDarkContrast() {
        verifyPalette("HisaabDark", HisaabDark)
    }

    @Test
    fun testHisaabAmoledContrast() {
        verifyPalette("HisaabAmoled", HisaabAmoled)
    }

    @Test
    fun testWindowClassBreakpoints() {
        assertEquals(WindowClass.Compact, WindowClass.fromWidth(0.dp))
        assertEquals(WindowClass.Compact, WindowClass.fromWidth(360.dp))
        assertEquals(WindowClass.Compact, WindowClass.fromWidth(599.dp))

        assertEquals(WindowClass.Medium, WindowClass.fromWidth(600.dp))
        assertEquals(WindowClass.Medium, WindowClass.fromWidth(700.dp))
        assertEquals(WindowClass.Medium, WindowClass.fromWidth(839.dp))

        assertEquals(WindowClass.Expanded, WindowClass.fromWidth(840.dp))
        assertEquals(WindowClass.Expanded, WindowClass.fromWidth(1024.dp))
        assertEquals(WindowClass.Expanded, WindowClass.fromWidth(1440.dp))
    }
}
