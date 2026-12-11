package com.a7.sports

import androidx.compose.ui.graphics.toArgb
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Item 39: the theme is checked by arithmetic instead of by eye. Every accent is measured against the surface it
 * is drawn on, in both themes, and must reach the WCAG ratio for body text (4.5:1).
 */
class ContrastTest {

    private val lightBackground = 0xFFEFF3FA.toInt()
    private val white = 0xFFFFFFFF.toInt()
    private val darkBackground = 0xFF060A14.toInt()
    private val darkSurface = 0xFF0F1830.toInt()

    @Test
    fun lightAccentsAreReadableOnTheLightBackground() {
        Look.names.forEach { name ->
            val c = Look.light(name).toArgb()
            val onBg = contrastRatio(c, lightBackground)
            val onCard = contrastRatio(c, white)
            assertTrue("$name on the light background is only $onBg", onBg >= 4.5)
            assertTrue("$name on a white card is only $onCard", onCard >= 4.5)
        }
    }

    @Test
    fun darkAccentsAreReadableOnTheDarkBackground() {
        Look.names.forEach { name ->
            val c = Look.dark(name).toArgb()
            assertTrue("$name on the dark background is only ${contrastRatio(c, darkBackground)}",
                contrastRatio(c, darkBackground) >= 4.5)
            assertTrue("$name on a dark card is only ${contrastRatio(c, darkSurface)}",
                contrastRatio(c, darkSurface) >= 4.5)
        }
    }

    @Test
    fun bodyTextIsReadableInBothThemes() {
        assertTrue(contrastRatio(0xFFEAF1FF.toInt(), darkBackground) >= 4.5)
        assertTrue(contrastRatio(0xFFB4C2DC.toInt(), darkSurface) >= 4.5)
        assertTrue(contrastRatio(0xFF0B1220.toInt(), lightBackground) >= 4.5)
        assertTrue(contrastRatio(0xFF0B1220.toInt(), white) >= 4.5)
    }
}
