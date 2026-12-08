package com.quintanillasoftware.anil.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.quintanillasoftware.anil.R

/** Paleta del taller: noche de añil con acento dorado. */
object Workshop {
    val BgTop = Color(0xFF1A2A6C)
    val BgBottom = Color(0xFF0B1233)
    val Gold = Color(0xFFE9B949)
    val Text = Color(0xFFF4F7FC)
    val Mist = Color(0xFFC9D0F0)
    val Glass = Color(0xFFDDE4FF)
    val Surface = Color(0xFF1F2A5C)
    val background = Brush.verticalGradient(listOf(BgTop, BgBottom))
}

/**
 * Los 8 tintes naturales del MVP. El color es una aproximación del tono que da
 * cada tinte; el dibujo (patrón) permite distinguirlos sin ver colores.
 */
enum class Pattern { NONE, DOTS, DIAGONAL, HORIZONTAL, CROSS, RINGS, VERTICAL, CHECKS }

data class Dye(val color: Color, val pattern: Pattern, val nameRes: Int)

val Dyes = listOf(
    Dye(Color(0xFF3F51C7), Pattern.NONE, R.string.dye_0),       // añil
    Dye(Color(0xFFC2185B), Pattern.DOTS, R.string.dye_1),       // cochinilla
    Dye(Color(0xFFF57C00), Pattern.DIAGONAL, R.string.dye_2),   // achiote
    Dye(Color(0xFF8D5A3B), Pattern.HORIZONTAL, R.string.dye_3), // nogal
    Dye(Color(0xFF7B3FA0), Pattern.CROSS, R.string.dye_4),      // palo de Campeche
    Dye(Color(0xFFF2D13A), Pattern.RINGS, R.string.dye_5),      // cúrcuma
    Dye(Color(0xFFD84535), Pattern.VERTICAL, R.string.dye_6),   // granza
    Dye(Color(0xFF3E9B5A), Pattern.CHECKS, R.string.dye_7),     // verde (gualda + añil)
)

val Lexend = FontFamily(
    Font(R.font.lexend_400, FontWeight.Normal),
    Font(R.font.lexend_500, FontWeight.Medium),
    Font(R.font.lexend_600, FontWeight.SemiBold),
)

@Composable
fun AnilTheme(content: @Composable () -> Unit) {
    val base = TextStyle(fontFamily = Lexend, color = Workshop.Text)
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Workshop.Gold,
            onPrimary = Workshop.BgBottom,
            background = Workshop.BgBottom,
            surface = Workshop.Surface,
            onSurface = Workshop.Text,
        ),
        typography = Typography(
            headlineLarge = base.copy(fontSize = 40.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 2.sp),
            titleLarge = base.copy(fontSize = 24.sp, fontWeight = FontWeight.SemiBold),
            titleMedium = base.copy(fontSize = 19.sp, fontWeight = FontWeight.Medium),
            bodyLarge = base.copy(fontSize = 18.sp),
            bodyMedium = base.copy(fontSize = 16.sp),
            labelLarge = base.copy(fontSize = 17.sp, fontWeight = FontWeight.Medium),
        ),
        content = content,
    )
}
