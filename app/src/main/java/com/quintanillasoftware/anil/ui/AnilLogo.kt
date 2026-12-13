package com.quintanillasoftware.anil.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.quintanillasoftware.anil.R
import kotlin.math.PI
import kotlin.math.sin

/**
 * El nombre del juego con el logo «Michi del taller»: las letras salen teñidas
 * hasta la mitad (arriba crudo, abajo añil, con el borde del tinte ondeando) y
 * la tilde de la ñ son las dos orejitas del michi.
 */
@Composable
fun AnilWordmark(
    fontSize: TextUnit = 56.sp,
    modifier: Modifier = Modifier,
    top: Color = Color(0xFFFFF6E6),
    bottom: Color = Color(0xFF8FB2DE),
    ear: Color = Color(0xFFFFF6E6),
    earInside: Color = Color(0xFFFF7A6B),
    shadow: Boolean = true,
    animate: Boolean = true,
) {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val style = TextStyle(
        fontFamily = Lexend, fontWeight = FontWeight.SemiBold, fontSize = fontSize,
        shadow = if (shadow) Shadow(Color(0x66000000), Offset(0f, 4f), 10f) else null,
    )
    val plain = style.copy(shadow = null)
    val layout = remember(fontSize, shadow) { measurer.measure("Anil", style) }
    val layoutPlain = remember(fontSize) { measurer.measure("Anil", plain) }
    val wave by rememberInfiniteTransition(label = "tinte").animateFloat(
        0f, 1f, infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart), label = "ola",
    )
    val px = with(density) { fontSize.toPx() }
    val pad = px * 0.16f
    val wPx = layout.size.width + px * 0.1f
    val hPx = layout.size.height + pad
    val name = stringResource(R.string.app_name)
    Canvas(
        modifier.size(with(density) { wPx.toDp() }, with(density) { hPx.toDp() })
            .semantics { contentDescription = name },
    ) {
        translate(top = pad) {
            val base = layout.firstBaseline
            drawText(layout, color = top)
            // Borde del tinte: una ola suave a 38 % de la altura de la letra.
            val level = base - px * 0.38f
            val amp = px * 0.045f
            val phase = if (animate) wave else 0f
            val dye = Path().apply {
                moveTo(0f, level)
                val steps = 24
                for (i in 1..steps) {
                    val x = size.width * i / steps
                    val y = level + amp * sin((x / px * 2.2f + phase * 2f * PI.toFloat()).toDouble()).toFloat()
                    lineTo(x, y)
                }
                lineTo(size.width, size.height); lineTo(0f, size.height); close()
            }
            clipPath(dye) { drawText(layoutPlain, color = bottom) }
            // La tilde: las orejitas del michi, que se mueven de vez en cuando.
            val n = layout.getBoundingBox(1)
            val cx = n.center.x
            val ty = base - px * 0.62f
            val s = px / 120f
            val twitch = if (animate && wave in 0.80f..0.86f) sin((wave - 0.80f) / 0.06f * PI.toFloat()) * 4f * s else 0f
            fun drawEar(dir: Float, lift: Float) {
                val baseOut = cx + dir * 25 * s
                val baseIn = cx + dir * 5 * s
                val tip = Offset(cx + dir * 19 * s, ty - 22 * s - lift)
                drawPath(Path().apply {
                    moveTo(baseOut, ty + 4 * s); lineTo(tip.x, tip.y); lineTo(baseIn, ty - 2 * s); close()
                }, ear)
                drawPath(Path().apply {
                    moveTo(cx + dir * 20.5f * s, ty - 1 * s); lineTo(tip.x - dir * 0.5f * s, tip.y + 8 * s); lineTo(cx + dir * 11 * s, ty - 3 * s); close()
                }, earInside)
            }
            drawEar(-1f, 0f)
            drawEar(1f, twitch)
        }
    }
}
