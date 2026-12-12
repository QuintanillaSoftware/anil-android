package com.quintanillasoftware.anil.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private fun hh(i: Int, salt: Int): Float {
    var x = i * 374761393 + salt * 668265263
    x = (x xor (x ushr 13)) * 1274126177
    return ((x xor (x ushr 16)) and 0xFFFFFF) / 16777216f
}

private const val TAU = (2 * PI).toFloat()

/**
 * Fondo de "Acerca de": la tina de añil vista desde dentro, despacio y en voz baja.
 *  - Nubes de tinte que giran lentas en el agua índigo.
 *  - Franjas "arashi" (el amarrado en palo del shibori) que ondulan en diagonal.
 *  - Gotas de añil que caen y florecen en anillos de amarrado (kumo) y se apagan.
 *  - Dos hilos dorados que se tejen de lado a lado, con un brillo que los recorre.
 *  - Hojas de jiquilite que bajan girando: llegan verdes y se vuelven azules.
 *  - Abajo, la superficie de la tina con su flor cobriza y burbujas que suben.
 * Todo con poca opacidad para que el texto se lea siempre. Se mueve un poco con el
 * desplazamiento de la página (paralaje).
 */
@Composable
fun AboutBackdrop(modifier: Modifier, scroll: ScrollState) {
    val clock = rememberFrameClock()
    Canvas(modifier) {
        val t = (clock.value % 3_600_000L) / 1000f
        val par = scroll.value.toFloat()
        drawRect(Brush.verticalGradient(listOf(Color(0xFF1D2A62), Color(0xFF141C47), Color(0xFF0B1030))))
        inkClouds(t, par)
        arashi(t, par)
        blooms(t, par)
        goldThreads(t, par)
        leaves(t)
        vatSurface(t)
    }
}

private fun DrawScope.inkClouds(t: Float, par: Float) {
    val w = size.width; val h = size.height
    val cols = listOf(Color(0xFF3458F5), Color(0xFF223A80), Color(0xFF4D72B9), Color(0xFF2B2F8F), Color(0xFF1A4C9A))
    for (i in 0 until 5) {
        val sp = 0.025f + hh(i, 1) * 0.02f
        val cx = w * (0.2f + 0.6f * hh(i, 2)) + sin(t * sp * TAU + i) * w * 0.22f
        val cy = h * (0.12f + 0.76f * hh(i, 3)) + cos(t * sp * 0.8f * TAU + i * 2) * h * 0.1f - par * 0.08f
        val r = w * (0.45f + 0.3f * hh(i, 4)) * (1f + 0.08f * sin(t * 0.3f + i))
        drawCircle(Brush.radialGradient(listOf(cols[i].copy(alpha = 0.32f), Color.Transparent), Offset(cx, cy), r), r, Offset(cx, cy))
    }
}

/** Franjas diagonales del arashi: hilos de tela apretados en un palo y teñidos. */
private fun DrawScope.arashi(t: Float, par: Float) {
    val w = size.width; val h = size.height
    val gap = w / 7f
    val shift = (t * 6f - par * 0.12f) % gap
    val n = ((w + h) / gap).toInt() + 3
    for (k in -1 until n) {
        val base = k * gap + shift - h
        val p = Path()
        var y = 0f
        p.moveTo(base, 0f)
        while (y <= h) {
            val x = base + y + sin(y / 70f + t * 0.6f + k) * 7f
            p.lineTo(x, y)
            y += 16f
        }
        val a = 0.035f + 0.02f * sin(t * 0.4f + k * 0.9f)
        drawPath(p, Color.White.copy(alpha = a), style = Stroke(if (k % 3 == 0) 3f else 1.4f))
    }
}

/** Gotas de añil que florecen en anillos de amarrado y se apagan. */
private fun DrawScope.blooms(t: Float, par: Float) {
    val w = size.width; val h = size.height
    val period = 9f
    for (i in 0 until 4) {
        val ph = t / period + i * 0.25f
        val cycle = ph.toInt()
        val e = ph - cycle
        val seed = cycle * 7 + i
        val cx = w * (0.12f + 0.76f * hh(seed, 5))
        val cy = h * (0.1f + 0.75f * hh(seed, 6)) - par * 0.05f
        val maxR = w * (0.16f + 0.1f * hh(seed, 7))
        val grow = 1f - (1f - e) * (1f - e) * (1f - e)
        val fade = if (e < 0.15f) e / 0.15f else (1f - e) / 0.85f
        // La gota cae justo antes de florecer.
        if (e < 0.08f) drawCircle(Color(0xFF8FB2FF).copy(alpha = 0.5f), 5f, Offset(cx, cy - (0.08f - e) * 900f))
        drawCircle(Brush.radialGradient(listOf(Color(0xFF3458F5).copy(alpha = 0.22f * fade), Color.Transparent), Offset(cx, cy), maxR * grow + 1f), maxR * grow + 1f, Offset(cx, cy))
        for (ring in 1..4) {
            val r = maxR * grow * ring / 4f
            drawCircle(Color(0xFFDDE6FF).copy(alpha = 0.16f * fade * (1f - ring * 0.15f)), r, Offset(cx, cy), style = Stroke(1.3f))
        }
        // Rayos del kumo: la tela amarrada en pellizcos deja una estrella blanca.
        for (s in 0 until 12) {
            val a = s * TAU / 12 + hh(seed, 8)
            val r0 = maxR * grow * 0.25f; val r1 = maxR * grow * 0.95f
            drawLine(Color.White.copy(alpha = 0.1f * fade), Offset(cx + cos(a) * r0, cy + sin(a) * r0), Offset(cx + cos(a) * r1, cy + sin(a) * r1), 1.2f)
        }
    }
}

/** Dos hilos dorados que se tejen por la pantalla con un brillo que los recorre. */
private fun DrawScope.goldThreads(t: Float, par: Float) {
    val w = size.width; val h = size.height
    for (k in 0..1) {
        val y0 = h * (0.3f + 0.36f * k) - par * (0.18f + 0.1f * k)
        val amp = 18f + 10f * k
        val p = Path()
        var x = -10f
        fun yAt(x: Float) = y0 + sin(x / (110f + 40f * k) + t * (0.35f + 0.15f * k) + k * 2f) * amp
        p.moveTo(x, yAt(x))
        while (x <= w + 10f) { x += 12f; p.lineTo(x, yAt(x)) }
        drawPath(p, Workshop.Gold.copy(alpha = 0.16f), style = Stroke(2f, cap = StrokeCap.Round))
        // Puntadas: donde el hilo pasa por debajo de la tela se esconde.
        var sx = 0f
        while (sx < w) {
            drawLine(Color(0xFF141C47).copy(alpha = 0.55f), Offset(sx, yAt(sx)), Offset(sx + 8f, yAt(sx + 8f)), 3f)
            sx += 46f
        }
        val gx = ((t * (70f + 30f * k) + k * 300f) % (w + 240f)) - 120f
        for (j in 0 until 8) {
            val xx = gx - j * 9f
            drawCircle(Workshop.Gold.copy(alpha = 0.45f * (1f - j / 8f)), 2.6f - j * 0.2f, Offset(xx, yAt(xx)))
        }
    }
}

/** Hojas de jiquilite (compuestas, con hojuelas en pares) que bajan girando y se azulan. */
private fun DrawScope.leaves(t: Float) {
    val w = size.width; val h = size.height
    val green = Color(0xFF7FA84A)
    val blue = Color(0xFF6E8FE0)
    for (i in 0 until 6) {
        val period = 16f + 6f * hh(i, 9)
        val e = ((t / period) + hh(i, 10)) % 1f
        val cycle = ((t / period) + hh(i, 10)).toInt()
        val x = w * (0.08f + 0.84f * hh(i + cycle * 11, 11)) + sin(e * TAU * 1.5f + i) * 26f
        val y = -30f + e * (h * 0.86f)
        val col = lerp(green, blue, (e * 1.3f).coerceIn(0f, 1f)).copy(alpha = 0.55f * (1f - e * 0.6f))
        val ang = sin(e * TAU * 2 + i) * 40f + i * 30f
        val s = 0.8f + 0.4f * hh(i, 12)
        rotate(ang, Offset(x, y)) {
            drawLine(col, Offset(x, y - 16f * s), Offset(x, y + 16f * s), 1.4f)
            for (q in 0 until 4) {
                val yy = y - 12f * s + q * 8f * s
                for (sd in listOf(-1f, 1f)) {
                    drawOval(col, Offset(x + sd * 1.5f + (if (sd < 0) -7f * s else 0f), yy - 2.4f * s), Size(7f * s, 4.8f * s))
                }
            }
            drawOval(col, Offset(x - 2.4f * s, y + 14f * s), Size(4.8f * s, 6f * s))
        }
    }
}

/** La superficie de la tina abajo: ondas, la flor cobriza del añil y burbujas que suben. */
private fun DrawScope.vatSurface(t: Float) {
    val w = size.width; val h = size.height
    val top = h * 0.9f
    fun wave(x: Float, k: Int) = top + k * 9f + sin(x / 60f + t * (1.1f - k * 0.3f) + k) * 5f + sin(x / 23f - t * 1.7f) * 1.8f
    for (k in 0..1) {
        val p = Path()
        p.moveTo(0f, h); p.lineTo(0f, wave(0f, k))
        var x = 0f
        while (x <= w) { x += 10f; p.lineTo(x, wave(x, k)) }
        p.lineTo(w, h); p.close()
        drawPath(p, Brush.verticalGradient(listOf(Color(0xFF223A80).copy(alpha = 0.55f + 0.2f * k), Color(0xFF0A1030)), top, h))
    }
    for (i in 0 until 22) {
        val fx = (hh(i, 13) * w + t * (6f + 4f * hh(i, 14))) % (w + 20f) - 10f
        val r = 2.5f + 4f * hh(i, 15)
        val fy = wave(fx, 0) + 1f
        drawOval(
            Brush.radialGradient(listOf(Color(0xE6F0BE78), Color(0x99B06834), Color(0x00B06834)), Offset(fx, fy), r * 1.3f),
            Offset(fx - r, fy - r * 0.55f), Size(r * 2, r * 1.1f),
        )
    }
    for (i in 0 until 14) {
        val period = 5f + 4f * hh(i, 16)
        val e = ((t / period) + hh(i, 17)) % 1f
        val bx = w * hh(i, 18) + sin(e * TAU * 2 + i) * 5f
        val by = h - e * (h * 0.55f)
        drawCircle(Color(0xFFB8C8FF).copy(alpha = 0.22f * (1f - e)), 1.5f + 2.5f * hh(i, 19), Offset(bx, by), style = Stroke(1.2f))
    }
}
