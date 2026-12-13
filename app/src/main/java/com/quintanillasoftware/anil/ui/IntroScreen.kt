package com.quintanillasoftware.anil.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.quintanillasoftware.anil.GameViewModel
import com.quintanillasoftware.anil.R
import com.quintanillasoftware.anil.Screen
import com.quintanillasoftware.anil.audio.Sfx
import com.quintanillasoftware.anil.audio.SoundPlayer
import com.quintanillasoftware.anil.nowMs
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

/** Duración de la introducción (ms). */
private const val INTRO_MS = 7600L

private fun sm(t: Float): Float { val c = t.coerceIn(0f, 1f); return c * c * (3 - 2 * c) }
private fun seg(t: Float, a: Float, b: Float) = sm((t - a) / (b - a))

/**
 * La introducción: "de la mata al azul", en unos segundos.
 *
 * Amanece sobre una pila de piedra. Brota una mata de jiquilite que crece y
 * suelta sus hojas; caen al agua y la tiñen de verde. Una paleta bate la pila,
 * sube la espuma cobriza y el agua se vuelve azul frente a tus ojos (así se
 * oxida el añil). El añil se desborda y llena la pantalla como un refresco, y
 * una manta blanca sale de él con el nombre del juego: las letras salen verdes
 * y en el aire se vuelven azules. Se salta con un toque.
 */
@Composable
fun IntroScreen(vm: GameViewModel) {
    val clock = rememberFrameClock()
    val t0 = remember { nowMs() }
    val measurer = rememberTextMeasurer()
    val studio = stringResource(R.string.studio)
    val tagline = stringResource(R.string.tagline)
    val skip = stringResource(R.string.intro_skip)
    val name = stringResource(R.string.app_name)
    fun done() { if (vm.screen == Screen.INTRO) { vm.screen = vm.introReturn; vm.introReturn = Screen.HOME } }
    BackHandler { done() }
    LaunchedEffect(Unit) {
        delay(2100); SoundPlayer.play(Sfx.SPLASH)
        delay(900); SoundPlayer.play(Sfx.FOLD)
        delay(700); SoundPlayer.play(Sfx.AIR)
        delay(1200); SoundPlayer.play(Sfx.SPLASH)
        delay(1000); SoundPlayer.play(Sfx.STAR1)
        delay(250); SoundPlayer.play(Sfx.STAR2)
        delay(250); SoundPlayer.play(Sfx.STAR3)
        delay(INTRO_MS - 6400)
        done()
    }
    Canvas(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { done() } }) {
        drawIntro((clock.value - t0) / 1000f, measurer, studio, tagline, skip, name)
    }
}

private fun DrawScope.drawIntro(t: Float, m: TextMeasurer, studio: String, tagline: String, skip: String, name: String) {
    val w = size.width
    val h = size.height
    val u = minOf(w, h * 0.6f) / 100f
    // Cielo: de noche índigo a amanecer.
    val dawn = seg(t, 0f, 2.2f)
    drawRect(
        Brush.verticalGradient(
            listOf(lerp(Color(0xFF0E1330), Color(0xFF7FB6EA), dawn), lerp(Color(0xFF1F2A5C), Color(0xFFF7D9A8), dawn)),
        ),
    )
    // Estrellas que se apagan con el amanecer.
    for (k in 0 until 40) {
        val x = ((k * 0.618f) % 1f) * w
        val y = ((k * 0.377f) % 1f) * h * 0.5f
        drawCircle(Color.White.copy(alpha = (1 - dawn) * (0.4f + 0.4f * sin(t * 3 + k))), 1.5f + (k % 3), Offset(x, y))
    }
    // Sol que asoma.
    val sun = Offset(w * 0.78f, h * (0.42f - 0.2f * dawn))
    drawCircle(Brush.radialGradient(listOf(Color(0x88FFF1C2), Color.Transparent), sun, 40 * u), 40 * u, sun)
    drawCircle(Color(0xFFFFE08A).copy(alpha = dawn), 9 * u, sun)
    // Suelo.
    val ground = h * 0.62f
    drawRect(lerp(Color(0xFF1E2A18), Color(0xFF5E8F45), dawn), Offset(0f, ground), Size(w, h - ground))

    // La pila de piedra, abajo al centro.
    val pc = Offset(w / 2, h * 0.74f)
    val pw = 40 * u
    val ph = 12 * u
    drawOval(Color(0xFF6E665A), Offset(pc.x - pw, pc.y - ph), Size(pw * 2, ph * 2))
    drawOval(Color(0xFFB9AE9A), Offset(pc.x - pw + 2 * u, pc.y - ph + 1.5f * u), Size(pw * 2 - 4 * u, ph * 2 - 3 * u))
    // El agua: clara -> verde (hojas) -> azul (batida).
    val green = seg(t, 2.1f, 3.0f)
    val blue = seg(t, 3.2f, 4.4f)
    val water = lerp(lerp(Color(0xFF8FC6D8), Color(0xFF9DB84A), green), Color(0xFF223A80), blue)
    drawOval(water, Offset(pc.x - pw + 5 * u, pc.y - ph + 4 * u), Size(pw * 2 - 10 * u, ph * 2 - 8 * u))
    // Espuma cobriza al batir.
    val foam = seg(t, 3.0f, 3.6f) * (1 - seg(t, 4.6f, 5.0f))
    if (foam > 0f) for (k in 0 until 14) {
        val fx = pc.x - pw * 0.7f + k * pw * 0.1f + sin(t * 4 + k) * u
        drawCircle(Color(0xFFF0BE78).copy(alpha = 0.9f * foam), (1.5f + (k % 3)) * u * foam, Offset(fx, pc.y - ph * 0.2f + sin(k * 1.3f) * ph * 0.4f))
    }
    // La paleta que bate (sale y entra).
    val stir = seg(t, 2.9f, 3.2f) * (1 - seg(t, 4.3f, 4.6f))
    if (stir > 0f) {
        val a = sin(t * 9f) * 25f
        rotate(a, Offset(pc.x, pc.y - 30 * u)) {
            drawLine(Color(0xFF8A5A30).copy(alpha = stir), Offset(pc.x, pc.y - 30 * u), Offset(pc.x, pc.y), 2.2f * u)
            drawOval(Color(0xFF8A5A30).copy(alpha = stir), Offset(pc.x - 2.5f * u, pc.y - 3 * u), Size(5 * u, 7 * u))
        }
    }

    // La mata de jiquilite: brota, crece y suelta las hojas.
    val grow = seg(t, 0.3f, 1.6f)
    val plantBase = Offset(w / 2, ground)
    val plantH = 34 * u * grow
    if (grow > 0f && t < 5f) {
        val sway = sin(t * 2f) * 3f
        rotate(sway, plantBase) {
            drawLine(Color(0xFF3F6B2E), plantBase, plantBase - Offset(0f, plantH), 1.6f * u)
            for (j in 0 until 7) {
                val hy = plantH * (0.25f + j * 0.11f)
                val leaf = seg(t, 0.5f + j * 0.12f, 0.9f + j * 0.12f)
                for (side in listOf(-1f, 1f)) {
                    rotate(side * (55f - j * 4f), plantBase - Offset(0f, hy)) {
                        drawOval(if ((j + side.toInt()) % 2 == 0) Color(0xFF58994A) else Color(0xFF3F7A33), Offset(plantBase.x - 1.6f * u, plantBase.y - hy - 7 * u * leaf), Size(3.2f * u, 7 * u * leaf))
                    }
                }
            }
        }
    }
    // Hojas que caen a la pila (de 1.6 s a 2.3 s) y salpicadura.
    for (k in 0 until 10) {
        val start = 1.5f + k * 0.06f
        val p = seg(t, start, start + 0.7f)
        if (p <= 0f || p >= 1f) continue
        val sx = plantBase.x + (if (k % 2 == 0) -1 else 1) * (4 + k) * u
        val sy = plantBase.y - 14 * u - (k % 4) * 4 * u
        val ex = pc.x + (k - 5) * 5 * u
        val ey = pc.y
        val x = sx + (ex - sx) * p + sin(p * 9 + k) * 3 * u
        val y = sy + (ey - sy) * p * p
        rotate(p * 400f + k * 30f, Offset(x, y)) { drawOval(Color(0xFF58994A), Offset(x - 2.5f * u, y - u), Size(5 * u, 2 * u)) }
    }
    val splash = seg(t, 2.05f, 2.25f) * (1 - seg(t, 2.4f, 2.9f))
    if (splash > 0f) for (k in 0 until 10) {
        val a = PI.toFloat() * (k / 9f)
        val r = 16 * u * seg(t, 2.05f, 2.7f)
        drawCircle(Color(0xFFBFE0EA).copy(alpha = splash), 1.4f * u, pc + Offset(-kotlin.math.cos(a) * r, -sin(a) * r * 0.9f))
    }

    // El añil se desborda y sube hasta llenar la pantalla, con burbujas.
    val rise = seg(t, 4.5f, 5.6f)
    if (rise > 0f) {
        val top = h - (h + 20 * u) * rise
        val wave = Path().apply {
            moveTo(0f, h)
            var x = 0f
            lineTo(0f, top)
            while (x <= w) { lineTo(x, top + sin(x / w * 12f + t * 5f) * 2.5f * u); x += w / 40f }
            lineTo(w, h); close()
        }
        drawPath(wave, Brush.verticalGradient(listOf(Color(0xFF2E47A8), Color(0xFF131A3A)), top, h))
        for (k in 0 until 50) {
            val p = ((t * (0.35f + (k % 7) * 0.05f) + k * 0.137f) % 1f)
            val by = h - (h - top) * p
            if (by < top + 3) continue
            drawCircle(Color(0xFFC8D7FF).copy(alpha = 0.5f), (0.6f + (k % 4) * 0.4f) * u, Offset(((k * 0.618f) % 1f) * w, by), style = Stroke(0.4f * u))
        }
        for (k in 0 until 24) {
            val fx = w * (k + 0.5f) / 24
            drawCircle(Color(0xFFF0BE78).copy(alpha = 0.9f), (1.6f + (k % 3) * 0.8f) * u, Offset(fx, top + sin(t * 4 + k) * u))
        }
    }

    // La manta sale del añil con el nombre: letras verdes que se vuelven azules.
    val cloth = seg(t, 5.4f, 6.1f)
    if (cloth > 0f) {
        val cw = w * 0.78f
        val chh = 38 * u
        val cy = h * 0.42f + (1 - cloth) * h * 0.4f
        val tl = Offset(w / 2 - cw / 2, cy - chh / 2)
        rotate(sin(t * 2f) * 1.5f, Offset(w / 2, tl.y)) {
            drawRect(Color(0x55000000), tl + Offset(1.5f * u, 2 * u), Size(cw, chh))
            drawRect(Indigo.shades[0], tl, Size(cw, chh))
            // Trama.
            var yy = tl.y
            while (yy < tl.y + chh) { drawLine(Color(0x1A3C2814), Offset(tl.x, yy), Offset(tl.x + cw, yy), 1f); yy += 1.4f * u }
            // Franjas de amarre en los bordes.
            drawRect(Indigo.shades[3], tl, Size(cw, 4 * u))
            drawRect(Indigo.shades[3], Offset(tl.x, tl.y + chh - 4 * u), Size(cw, 4 * u))
            // El nombre.
            val ox = seg(t, 6.0f, 6.9f)
            val col = lerp(lerp(Indigo.shades[1], Indigo.Green, 0.8f), Indigo.shades[3], ox)
            val title = m.measure(name, TextStyle(fontFamily = Lexend, fontSize = (u * 16f / density).sp, fontWeight = FontWeight.SemiBold, color = col, letterSpacing = (u * 0.8f / density).sp))
            val tx = w / 2 - title.size.width / 2f
            val ty = cy - title.size.height / 2f - 2 * u
            drawText(title, topLeft = Offset(tx, ty))
            // Destello de la oxidación.
            if (ox in 0.05f..0.95f) {
                val gx = tl.x + cw * ox
                clipRect(tl.x, tl.y, tl.x + cw, tl.y + chh) {
                    drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Color(0x88FFFFFF), Color.Transparent), gx - 12 * u, gx + 12 * u), Offset(gx - 12 * u, tl.y), Size(24 * u, chh))
                }
            }
            val tag = m.measure(tagline, TextStyle(fontFamily = Lexend, fontSize = (u * 4.2f / density).sp, fontWeight = FontWeight.Medium, color = Color(0xFFB5653A)))
            drawText(tag, topLeft = Offset(w / 2 - tag.size.width / 2f, ty + title.size.height - 1 * u), alpha = seg(t, 6.3f, 6.9f))
        }
        // Gotas que caen de la manta.
        for (k in 0 until 6) {
            val p = ((t * 1.4f + k * 0.17f) % 1f)
            drawCircle(Indigo.shades[2], 0.9f * u, Offset(tl.x + cw * (0.1f + k * 0.16f), tl.y + chh + p * 20 * u))
        }
    }

    // El estudio, al principio.
    val st = seg(t, 0.3f, 1.0f) * (1 - seg(t, 3.6f, 4.3f))
    if (st > 0f) {
        val l = m.measure(studio, TextStyle(fontFamily = Lexend, fontSize = (u * 4.4f / density).sp, color = Color.White))
        drawText(l, topLeft = Offset(w / 2 - l.size.width / 2f, h * 0.12f), alpha = st)
    }
    // "Toca para saltar".
    val sk = m.measure(skip, TextStyle(fontFamily = Lexend, fontSize = (u * 3.4f / density).sp, color = Color.White))
    drawText(sk, topLeft = Offset(w / 2 - sk.size.width / 2f, h - sk.size.height - 4 * u), alpha = 0.55f * seg(t, 0.8f, 1.4f))
    // Fundido final hacia la portada.
    val out = seg(t, INTRO_MS / 1000f - 0.5f, INTRO_MS / 1000f)
    if (out > 0f) drawRect(Color(0xFF131A3A).copy(alpha = out))
}
