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

/** Paleta del taller de añil: noche de índigo, algodón crudo y acento cempasúchil. */
object Workshop {
    val BgTop = Color(0xFF1F2A5C)
    val BgBottom = Color(0xFF131A3A)
    val Gold = Color(0xFFF0B43C)
    val Text = Color(0xFFF3ECDC)
    val Mist = Color(0xFFAAB3D6)
    val Surface = Color(0xFF1C2552)
    val Line = Color(0xFF2D3870)
    val Wood = Color(0xFF6B4423)
    val WoodLight = Color(0xFF8A5A30)
    val Cord = Color(0xFF5B3A1E)
    val CordLight = Color(0xFFC8955A)
    val background = Brush.verticalGradient(listOf(BgTop, BgBottom))
}

/** Tonos de la tela: algodón crudo y tres azules de añil (de una a tres inmersiones). */
object Indigo {
    val shades = listOf(Color(0xFFF1E9D8), Color(0xFF93B6DE), Color(0xFF4D72B9), Color(0xFF223A80))
    /** El tinte recién salido de la tina es verde amarillento (leucoíndigo) y se oxida a azul. */
    val Green = Color(0xFFB9C24C)
}

val Lexend = FontFamily(
    Font(R.font.lexend_400, FontWeight.Normal),
    Font(R.font.lexend_500, FontWeight.Medium),
    Font(R.font.lexend_600, FontWeight.SemiBold),
)

/** Tipografía de la marca del estudio (manual QS v1.1): solo en la ficha de Quintanilla Software. */
val Inter = FontFamily(
    Font(R.font.inter_500, FontWeight.Normal),
    Font(R.font.inter_500, FontWeight.Medium),
    Font(R.font.inter_700, FontWeight.SemiBold),
    Font(R.font.inter_700, FontWeight.Bold),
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
