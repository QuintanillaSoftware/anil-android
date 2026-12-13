package com.quintanillasoftware.anil.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import com.quintanillasoftware.anil.audio.Sfx
import com.quintanillasoftware.anil.audio.SoundPlayer
import com.quintanillasoftware.anil.nowMs
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Un toque del jugador sobre la tina: onda, burbujas y espuma. */
private class VatTap(val p: Offset, val at: Long)

private fun hv(i: Int, salt: Int): Float {
    var x = i * 374761393 + salt * 668265263
    x = (x xor (x ushr 13)) * 1274126177
    return ((x xor (x ushr 16)) and 0xFFFFFF) / 16777216f
}

private fun smooth(t: Float): Float { val c = t.coerceIn(0f, 1f); return c * c * (3 - 2 * c) }

/**
 * La mitad de abajo de la portada es la tina de añil vista por dentro.
 *
 * Al abrir la portada el añil SUBE como un refresco servido: burbujas que
 * suben en hilera, una corona de espuma cobriza (la "flor" del añil) que se
 * infla y luego se asienta. Después la tina respira: el nivel sube y baja,
 * cada tanto fermenta (una ráfaga de burbujas y la flor se esponja), nubes de
 * tinte giran despacio, hojas de jiquilite caen soltando su azul, y una tira
 * de manta baja, se hunde, sale verde y se vuelve azul en el aire.
 * Si tocas el líquido, hace onda y suelta burbujas.
 */
@Composable
fun HomeVat(modifier: Modifier) {
    // v0.7.0: con "Reducir movimiento" la tina se mueve más despacio.
    val clock = rememberSceneClock()
    val t0 = remember { clock.value }
    val taps = remember { mutableStateListOf<VatTap>() }
    Canvas(
        modifier.pointerInput(Unit) {
            detectTapGestures { p ->
                val now = clock.value
                taps.removeAll { now - it.at > 2500 }
                if (taps.size < 6) taps += VatTap(p, now)
                SoundPlayer.play(Sfx.SPLASH)
            }
        },
    ) { drawHomeVat(clock.value, t0, taps) }
}

private fun DrawScope.drawHomeVat(now: Long, t0: Long, taps: List<VatTap>) {
    val w = size.width
    val h = size.height
    val t = (now - t0) / 1000f
    val dp = density

    // Interior de la tina: duelas de madera oscura.
    drawRect(Brush.verticalGradient(listOf(Color(0xFF2B1A0F), Color(0xFF1A0F08))))
    val staves = 9
    for (k in 0 until staves) {
        val x = w * k / staves
        drawRect(if (k % 2 == 0) Color(0x14FFFFFF) else Color(0x10000000), Offset(x, 0f), Size(w / staves, h))
        drawLine(Color(0x33000000), Offset(x, 0f), Offset(x, h), 2f)
    }

    // Nivel del añil: sube al abrir (como refresco servido), luego respira y fermenta.
    val pour = smooth(t / 2.4f)
    val cycle = 11f
    val ph = (t % cycle) / cycle
    // Fermentación: un pulso al final de cada ciclo.
    val ferment = if (ph > 0.78f) sin((ph - 0.78f) / 0.22f * PI.toFloat()) else 0f
    val rest = h * 0.10f
    val level = h - (h - rest) * pour + sin(t * 0.9f) * 5f * dp - ferment * 10f * dp
    val surfaceY = level

    fun waveY(x: Float): Float =
        surfaceY + sin(x / w * 2f * PI.toFloat() * 1.5f + t * 1.6f) * 4f * dp +
            sin(x / w * 2f * PI.toFloat() * 3.3f - t * 2.3f) * 2.2f * dp +
            taps.sumOf { tp ->
                val e = (now - tp.at) / 1000f
                if (e > 2.2f) 0.0 else {
                    val d = kotlin.math.abs(x - tp.p.x)
                    val front = e * 220f * dp
                    val k = (1 - e / 2.2f)
                    (sin((d - front) / (16f * dp)) * 7f * dp * k * kotlin.math.exp(-((d - front) / (60f * dp)).let { it * it })).toDouble()
                }
            }.toFloat()

    // Cuerpo del líquido.
    val liquid = Path().apply {
        moveTo(0f, h)
        var x = 0f
        val step = w / 48f
        lineTo(0f, waveY(0f))
        while (x <= w) { lineTo(x, waveY(x)); x += step }
        lineTo(w, waveY(w)); lineTo(w, h); close()
    }
    drawPath(liquid, Brush.verticalGradient(listOf(Color(0xFF2E47A8), Color(0xFF1C2A6E), Color(0xFF0B1235)), surfaceY, h))

    // Nubes de tinte que giran despacio dentro del líquido (recortadas al líquido).
    clipPath(liquid) {
        for (k in 0 until 6) {
            val cx = w * (0.5f + 0.42f * sin(t * (0.07f + k * 0.013f) + k * 1.7f))
            val cy = surfaceY + (h - surfaceY) * (0.5f + 0.4f * cos(t * (0.05f + k * 0.011f) + k))
            val r = w * (0.25f + 0.08f * (k % 3))
            val col = listOf(Color(0x334D72B9), Color(0x2A6A4FB0), Color(0x2293B6DE), Color(0x30223A80))[k % 4]
            drawCircle(Brush.radialGradient(listOf(col, Color.Transparent), Offset(cx, cy), r), r, Offset(cx, cy))
        }
        // Rayos de luz que entran por la superficie.
        for (k in 0 until 4) {
            val x = w * (0.15f + 0.24f * k) + sin(t * 0.4f + k) * 20f * dp
            val ray = Path().apply {
                moveTo(x - 14f * dp, surfaceY); lineTo(x + 14f * dp, surfaceY)
                lineTo(x + 60f * dp, h); lineTo(x + 10f * dp, h); close()
            }
            drawPath(ray, Brush.verticalGradient(listOf(Color(0x22BFD3FF), Color.Transparent), surfaceY, h))
        }

        // Hojas de jiquilite que se hunden soltando su azul.
        for (k in 0 until 5) {
            val period = 14f + k * 2.3f
            val p = ((t + k * 3.1f) % period) / period
            val x0 = w * (0.1f + 0.2f * k) + sin(t * 0.8f + k) * 24f * dp
            val y = surfaceY + 6f * dp + (h - surfaceY) * p
            val col = lerp(Color(0xFF6FAE4C), Color(0xFF3F6D8E), p)
            // Estela de tinte.
            for (j in 1..5) {
                val yy = y - j * 9f * dp
                if (yy > surfaceY) drawCircle(Color(0xFF4D72B9).copy(alpha = 0.16f * (1 - j / 6f) * (1 - p)), (5f + j * 2.5f) * dp, Offset(x0 + sin(t + j) * 4f * dp, yy))
            }
            rotate(sin(t * 1.3f + k) * 35f + k * 40f, Offset(x0, y)) {
                drawOval(col.copy(alpha = 0.9f * (1 - p * 0.6f)), Offset(x0 - 9f * dp, y - 3.5f * dp), Size(18f * dp, 7f * dp))
                drawLine(Color(0x55223A1C), Offset(x0 - 8f * dp, y), Offset(x0 + 8f * dp, y), 1f * dp)
            }
        }

        // Burbujas: suben en hileras, como un refresco. En la fermentación salen más.
        val count = 46
        for (k in 0 until count) {
            val speed = 0.10f + hv(k, 1) * 0.12f + ferment * 0.08f
            val p = ((t * speed + hv(k, 2)) % 1f)
            val col = (k % 7)
            val x = w * (0.06f + col * 0.148f) + (hv(k, 3) - 0.5f) * 26f * dp + sin(t * 3f + k) * 3f * dp
            val y = h - (h - surfaceY) * p
            if (y < surfaceY + 2f) continue
            val r = (1.6f + hv(k, 4) * 3.2f) * dp * (0.7f + p * 0.6f)
            val a = (0.35f + 0.4f * p) * (if (k % 3 == 0 || ferment > 0.1f) 1f else 0.6f) * pour
            drawCircle(Color(0xFFC8D7FF).copy(alpha = a), r, Offset(x, y), style = Stroke(1.2f * dp))
            drawCircle(Color.White.copy(alpha = a * 0.6f), r * 0.3f, Offset(x - r * 0.35f, y - r * 0.35f))
        }

        // Burbujas de cada toque.
        for (tp in taps) {
            val e = (now - tp.at) / 1000f
            if (e > 2.2f) continue
            for (j in 0 until 10) {
                val yy = tp.p.y - e * (90f + j * 18f) * dp
                if (yy < surfaceY) continue
                val xx = tp.p.x + sin(e * 6f + j) * (6f + j) * dp + (j - 5) * 4f * dp
                drawCircle(Color(0xFFDDE6FF).copy(alpha = 0.7f * (1 - e / 2.2f)), (2f + j % 4) * dp, Offset(xx, yy), style = Stroke(1.3f * dp))
            }
            val rr = e * 70f * dp
            drawCircle(Color(0xFFC8D7FF).copy(alpha = 0.5f * (1 - e / 2.2f)), rr, tp.p, style = Stroke(2f * dp))
        }

        // La manta: baja, se hunde, sale verde y en el aire se oxida a azul.
        val dipCycle = 13f
        val dp0 = ((t + 4f) % dipCycle) / dipCycle
        val stripX = w * 0.82f
        val stripW = w * 0.09f
        val down = when {
            dp0 < 0.25f -> smooth(dp0 / 0.25f)
            dp0 < 0.42f -> 1f
            dp0 < 0.62f -> 1f - smooth((dp0 - 0.42f) / 0.2f)
            else -> 0f
        }
        val bottom = surfaceY + (h - surfaceY) * 0.45f * down - 30f * dp * (1 - down)
        // Parte de la manta que está bajo el líquido.
        if (bottom > surfaceY) drawRect(Color(0xFF8E9FCF).copy(alpha = 0.85f), Offset(stripX, surfaceY), Size(stripW, bottom - surfaceY))
    }

    // Parte de la manta por encima del líquido (crudo arriba, verde/azul donde se mojó).
    run {
        val dipCycle = 13f
        val dp0 = ((t + 4f) % dipCycle) / dipCycle
        val stripX = w * 0.82f
        val stripW = w * 0.09f
        val down = when {
            dp0 < 0.25f -> smooth(dp0 / 0.25f)
            dp0 < 0.42f -> 1f
            dp0 < 0.62f -> 1f - smooth((dp0 - 0.42f) / 0.2f)
            else -> 0f
        }
        val bottom = surfaceY + (h - surfaceY) * 0.45f * down - 30f * dp * (1 - down)
        val dyedLen = (h - surfaceY) * 0.45f
        val top = 0f
        val visBottom = minOf(bottom, surfaceY)
        if (visBottom > top) {
            drawRect(Indigo.shades[0], Offset(stripX, top), Size(stripW, visBottom - top))
            // Lo que ya salió del tinte: verde al salir, azul después (oxidación).
            if (dp0 > 0.42f) {
                val out = ((dp0 - 0.42f) / 0.58f).coerceIn(0f, 1f)
                val ox = smooth((dp0 - 0.55f) / 0.3f)
                val col = lerp(lerp(Indigo.shades[1], Indigo.Green, 0.75f), Indigo.shades[2], ox)
                val dyedTop = maxOf(top, bottom - dyedLen)
                if (visBottom > dyedTop) {
                    drawRect(col, Offset(stripX, dyedTop), Size(stripW, visBottom - dyedTop))
                    if (out in 0.2f..0.6f) drawRect(Color.White.copy(alpha = 0.25f * sin((out - 0.2f) / 0.4f * PI.toFloat())), Offset(stripX, dyedTop), Size(stripW, visBottom - dyedTop))
                }
                // Gotas que caen de la manta.
                for (j in 0 until 3) {
                    val gp = ((t * 1.3f + j * 0.33f) % 1f)
                    val gy = bottom + gp * (surfaceY - bottom).coerceAtLeast(0f)
                    if (bottom < surfaceY) drawCircle(col, 2.5f * dp, Offset(stripX + stripW * (0.25f + j * 0.25f), gy))
                }
            }
            // Trama del algodón.
            var yy = top
            while (yy < visBottom) { drawLine(Color(0x1A3C2814), Offset(stripX, yy), Offset(stripX + stripW, yy), 1f); yy += 6f * dp }
            drawRect(Color(0x22000000), Offset(stripX + stripW - 3f * dp, top), Size(3f * dp, visBottom - top))
        }
    }

    // La flor del añil: espuma cobriza sobre la superficie. Al servirse crece
    // como la espuma de un refresco y luego se asienta; en la fermentación se esponja.
    val foamPuff = (if (t < 3.4f) sin((t / 3.4f) * PI.toFloat()) * 1.4f else 0f) + ferment * 0.9f
    val foamN = 38
    for (k in 0 until foamN) {
        val fx = w * (k + 0.5f) / foamN + sin(t * 0.7f + k * 1.9f) * 5f * dp
        val sy = waveY(fx)
        val r = (4f + hv(k, 7) * 6f) * dp * (0.6f + 0.4f * pour + foamPuff * 0.5f)
        val lift = (hv(k, 8) * 6f + foamPuff * 9f) * dp
        val c = Offset(fx, sy - lift * 0.5f)
        drawCircle(
            Brush.radialGradient(listOf(Color(0xF2F0BE78), Color(0xCCB06834), Color(0x005A3C78)), c - Offset(r * 0.3f, r * 0.3f), r * 1.3f),
            r, c,
        )
        // Burbujitas de la flor que revientan.
        val pop = ((t * (0.6f + hv(k, 9)) + hv(k, 10)) % 1f)
        if (pop > 0.85f) drawCircle(Color(0xFFFFE6B8).copy(alpha = (1 - pop) * 5f * 0.6f), r * (0.6f + (pop - 0.85f) * 6f), c, style = Stroke(1f * dp))
    }
    // Brillo de la superficie.
    val sheen = Path().apply {
        var x = 0f
        moveTo(0f, waveY(0f) + 3f * dp)
        while (x <= w) { lineTo(x, waveY(x) + 3f * dp); x += w / 48f }
    }
    drawPath(sheen, Color(0x55C8D7FF), style = Stroke(1.5f * dp))

    // Borde superior de la tina (madera) con aros de hierro a los lados.
    drawRect(Brush.verticalGradient(listOf(Color(0xFF8A5A30), Color(0xFF5B3A1E)), 0f, 12f * dp), Offset.Zero, Size(w, 12f * dp))
    drawRect(Color(0x33000000), Offset(0f, 12f * dp), Size(w, 5f * dp))
    for (y in listOf(h * 0.35f, h * 0.78f)) {
        drawRect(Color(0xFF2B2B33), Offset(0f, y), Size(7f * dp, 6f * dp))
        drawRect(Color(0xFF2B2B33), Offset(w - 7f * dp, y), Size(7f * dp, 6f * dp))
    }
}
