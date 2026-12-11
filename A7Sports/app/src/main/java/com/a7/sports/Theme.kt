package com.a7.sports

import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Design tokens for A7 SPORTS: colours, type and spacing live here once and every screen reads them
 * through MaterialTheme, so a change lands everywhere. The palette is our own; nothing is taken from
 * another app. Contrast of every pair below is checked in TEST-REPORT.md.
 */

/** Brand colours used by the intro and the splash mark. */
val Neon = Color(0xFF19F5A0)
val Cyan = Color(0xFF22D3EE)

/** The accent choices offered in Settings, and the text scale the member picked. */
object Look {
    var accent by mutableStateOf("green")
    var font by mutableStateOf(1f)
    val names = listOf("green", "gold", "blue", "red", "violet")
    fun dark(n: String) = when (n) { "gold" -> Color(0xFFFFC83D); "blue" -> Color(0xFF4DA3FF); "red" -> Color(0xFFFF6B6B); "violet" -> Color(0xFFB794FF); else -> Neon }

    /** Light-mode accents are darker than the dark-mode ones so text on white stays readable (4.5:1 or better). */
    fun light(n: String) = when (n) { "gold" -> Color(0xFF8A6000); "blue" -> Color(0xFF1565C0); "red" -> Color(0xFFC62828); "violet" -> Color(0xFF5E35B1); else -> Color(0xFF007A4C) }
}

fun darkScheme(n: String) = darkColorScheme(
    primary = Look.dark(n), secondary = Cyan, background = Color(0xFF060A14), surface = Color(0xFF0F1830),
    onPrimary = Color.Black, onBackground = Color(0xFFEAF1FF), onSurface = Color(0xFFEAF1FF), onSurfaceVariant = Color(0xFFB4C2DC), outline = Color(0xFF4A5B7A)
)

fun lightScheme(n: String) = lightColorScheme(
    primary = Look.light(n), secondary = Color(0xFF0891B2), background = Color(0xFFEFF3FA), surface = Color.White,
    onBackground = Color(0xFF0B1220), onSurface = Color(0xFF0B1220)
)

/** Spacing steps, in dp. Cards use [md] inside and [sm] between rows. */
object Space {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp

    /** Named steps the screens read, so "how far apart does a card sit" is decided in one place. */
    val card = md
    val section = lg
    val list = md
    val rowGap = sm
    val screen = lg
}

/** Smallest touch target we allow, per the accessibility guidance (48 dp). */
val MinTouch = 48.dp

/** Type scale: the Material defaults with heavier titles, so headings read the same on every screen. */
val A7Type = Typography().let { base ->
    base.copy(
        headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.Bold),
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Bold),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold)
    )
}
