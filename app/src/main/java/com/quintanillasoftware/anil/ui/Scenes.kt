package com.quintanillasoftware.anil.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameMillis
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
import androidx.compose.ui.graphics.drawscope.clipRect
import com.quintanillasoftware.anil.core.Order
import com.quintanillasoftware.anil.nowMs
import kotlin.math.PI
import kotlin.math.sin

/** Reloj por cuadro. Léelo dentro de un dibujo para no recomponer la pantalla entera. */
@Composable
fun rememberFrameClock(): State<Long> {
    val f = remember { mutableLongStateOf(nowMs()) }
    LaunchedEffect(Unit) { while (true) withFrameMillis { f.longValue = nowMs() } }
    return f
}

/**
 * Reloj de los fondos decorativos (v0.7.0). Con "Reducir movimiento" el tiempo
 * de la escena corre mucho más lento: el viento, las nubes y las telas se
 * mueven apenas, sin saltos al cambiar el ajuste.
 */
@Composable
fun rememberSceneClock(): State<Long> {
    val f = remember { mutableLongStateOf(nowMs()) }
    LaunchedEffect(Unit) {
        var last = nowMs()
        while (true) withFrameMillis {
            val n = nowMs()
            val dt = n - last
            last = n
            f.longValue += if (Prefs.reduceMotion) dt / 8 else dt
        }
    }
    return f
}

/** Número pseudoaleatorio fijo para la posición [i] (el dibujo no cambia entre cuadros). */
private fun h01(i: Int, salt: Int = 0): Float {
    var x = i * 374761393 + salt * 668265263
    x = (x xor (x ushr 13)) * 1274126177
    return ((x xor (x ushr 16)) and 0xFFFFFF) / 16777216f
}

// ====================================================================== Taller
/**
 * El taller de teñido detrás de la tina: pared de adobe, vigas de madera,
 * una ventana con rayos de sol y polvo flotando, telas teñidas colgadas que
 * se mecen y un estante con cántaros y un manojo de jiquilite.
 */
@Composable
fun WorkshopBackdrop(modifier: Modifier, decor: Set<Int> = emptySet(), theme: Int = 0) {
    val clock = rememberSceneClock()
    // v0.8.0: cada 30 niveles el taller es otro (WorkshopPages.kt); la página 0 es el de siempre.
    Canvas(modifier) { if (theme in 1..9) drawWorkshopPage(clock.value, theme, decor) else drawWorkshop(clock.value, decor) }
}

fun DrawScope.drawWorkshop(now: Long, decor: Set<Int> = emptySet()) {
    val w = size.width
    val h = size.height
    // Pared de adobe encalado, cálida.
    drawRect(Brush.verticalGradient(listOf(Color(0xFF8A5C3E), Color(0xFF6A4330), Color(0xFF3E271C))))
    for (i in 0 until 46) {
        val x = h01(i, 1) * w; val y = h01(i, 2) * h * 0.9f
        val r = 18f + h01(i, 3) * 70f
        drawOval(if (i % 2 == 0) Color(0x0DFFFFFF) else Color(0x10000000), Offset(x - r, y - r * 0.5f), Size(r * 2, r))
    }
    // Grietas finas del repello.
    for (i in 0 until 9) {
        val x = h01(i, 4) * w; val y = h01(i, 5) * h * 0.8f
        val p = Path().apply { moveTo(x, y); lineTo(x + 14f, y + 20f); lineTo(x + 8f, y + 38f); lineTo(x + 20f, y + 60f) }
        drawPath(p, Color(0x22000000), style = Stroke(1.5f))
    }
    // Vigas del techo.
    drawRect(Color(0xFF3B2415), size = Size(w, h * 0.035f))
    drawRect(Color(0xFF52331F), Offset(0f, h * 0.035f), Size(w, h * 0.012f))
    for (i in 0..5) {
        val x = w * (0.04f + i * 0.19f)
        drawRect(Color(0xFF2E1B10), Offset(x, h * 0.035f), Size(w * 0.05f, h * 0.03f))
    }
    // Ventana con cielo y una rama que se mueve afuera.
    val wx = w * 0.06f; val wy = h * 0.3f; val ww = w * 0.26f; val wh = h * 0.17f
    drawRect(Brush.verticalGradient(listOf(Color(0xFFFCE6B0), Color(0xFFF2B866)), wy, wy + wh), Offset(wx, wy), Size(ww, wh))
    val sway = sin(now / 1100f) * 6f
    for (k in 0 until 7) {
        drawOval(Color(0xFF5E8A3E), Offset(wx + ww * 0.55f + k * 9f + sway * (k / 7f), wy + 6f + k * 7f), Size(16f, 8f))
    }
    // Afuera: nubes que pasan y, cada tanto, un campesino con su carga de jiquilite.
    val tt = now / 1000f
    clipRect(wx, wy, wx + ww, wy + wh) {
        for (k in 0 until 3) {
            val cx = wx + ((tt * (6f + k * 3f) + k * 70f) % (ww + 80f)) - 40f
            val cy = wy + wh * (0.18f + k * 0.15f)
            drawCircle(Color(0xCCFFFFFF), wh * 0.07f, Offset(cx, cy))
            drawCircle(Color(0xCCFFFFFF), wh * 0.09f, Offset(cx + wh * 0.08f, cy - wh * 0.02f))
            drawCircle(Color(0xCCFFFFFF), wh * 0.06f, Offset(cx + wh * 0.17f, cy))
        }
        val pass = (tt % 17f) / 17f
        if (pass < 0.6f) {
            val px = wx - ww * 0.3f + (ww * 1.6f) * (pass / 0.6f)
            drawCampesino(Offset(px, wy + wh * 1.05f), wh * 0.028f, 1f, tt * 8f, tt * 3f, Task.CARRY_LEAVES, 1)
        }
    }
    drawRect(Color(0xFF4A2D1B), Offset(wx, wy), Size(ww, wh), style = Stroke(8f))
    drawLine(Color(0xFF4A2D1B), Offset(wx + ww / 2, wy), Offset(wx + ww / 2, wy + wh), 6f)
    drawLine(Color(0xFF4A2D1B), Offset(wx, wy + wh / 2), Offset(wx + ww, wy + wh / 2), 6f)
    drawRect(Color(0xFF5C3A24), Offset(wx - 10f, wy + wh), Size(ww + 20f, 10f))
    // Rayos de sol que cruzan el taller.
    val glow = 0.07f + 0.03f * sin(now / 2600f)
    val ray = Path().apply {
        moveTo(wx, wy); lineTo(wx + ww, wy)
        lineTo(w * 1.05f, h * 0.95f); lineTo(w * 0.45f, h * 0.95f); close()
    }
    drawPath(ray, Brush.linearGradient(listOf(Color(0xFFFFE9B8).copy(alpha = glow * 2.2f), Color.Transparent), Offset(wx, wy), Offset(w, h)))
    // Polvo que flota en la luz.
    for (i in 0 until 28) {
        val period = 9000f + h01(i, 6) * 7000f
        val p = ((now % period.toLong()) / period + h01(i, 7)) % 1f
        val t = h01(i, 8)
        val x = wx + ww * t + (w * 0.75f - wx) * p + sin(now / 900f + i) * 8f
        val y = wy + wh * 0.5f + (h * 0.55f) * p - sin(p * PI.toFloat()) * 40f
        val a = (0.25f + 0.35f * sin(now / 400f + i * 1.3f)).coerceIn(0f, 0.6f)
        drawCircle(Color(0xFFFFF3D6).copy(alpha = a), 1.6f + h01(i, 9) * 2f, Offset(x, y))
    }
    // Cordel con telas teñidas colgando, meciéndose.
    val cy = h * 0.115f
    drawLine(Workshop.CordLight, Offset(w * 0.38f, cy), Offset(w, cy - 6f), 3f)
    val shades = listOf(Indigo.shades[3], Indigo.shades[2], Indigo.shades[1], Indigo.shades[3])
    for (k in 0 until 4) {
        val x = w * (0.44f + k * 0.14f)
        val ang = sin(now / (1300f + k * 210f) + k) * 3.5f
        rotate(ang, Offset(x, cy)) {
            drawRect(shades[k], Offset(x - w * 0.05f, cy), Size(w * 0.1f, h * 0.11f + k % 2 * h * 0.03f))
            drawRect(Color(0x33FFFFFF), Offset(x - w * 0.05f, cy + h * 0.04f), Size(w * 0.1f, h * 0.012f))
            drawRect(Color(0xFFB07A44), Offset(x - 4f, cy - 6f), Size(8f, 14f))
        }
    }
    // Adornos ganados con estrellas.
    if (1 in decor) drawTelar(Offset(w * 0.19f, h * 0.19f), w * 0.08f, now)
    if (0 in decor) drawTorogoz(Offset(w * 0.40f, h * 0.115f - w * 0.035f * 0.85f), w * 0.035f, now)
    // Estante con cántaros de barro y un manojo de jiquilite.
    val sy = h * 0.47f
    drawRect(Color(0xFF4A2D1B), Offset(w * 0.7f, sy), Size(w * 0.3f, 10f))
    drawRect(Color(0xFF3A2214), Offset(w * 0.74f, sy + 10f), Size(6f, 24f))
    for (k in 0 until 3) {
        val px = w * (0.76f + k * 0.085f)
        val ph = h * (0.05f + (k % 2) * 0.012f)
        drawOval(Color(0xFFB5653A), Offset(px - ph * 0.45f, sy - ph), Size(ph * 0.9f, ph))
        drawRect(Color(0xFF9E5530), Offset(px - ph * 0.15f, sy - ph * 1.25f), Size(ph * 0.3f, ph * 0.3f))
        drawOval(Color(0x33FFFFFF), Offset(px - ph * 0.3f, sy - ph * 0.85f), Size(ph * 0.2f, ph * 0.45f))
    }
    for (k in 0 until 9) {
        val a = -60f + k * 15f + sin(now / 1500f + k) * 3f
        rotate(a, Offset(w * 0.96f, sy)) {
            drawOval(Color(0xFF4F8A3A), Offset(w * 0.96f - 5f, sy - h * 0.06f), Size(10f, h * 0.05f))
        }
    }
    if (2 in decor) drawIzote(Offset(w * 0.70f, sy - w * 0.05f * 1.15f), w * 0.05f, now)
    if (3 in decor) drawMarimba(Offset(w * 0.83f, h * 0.56f), w * 0.05f, now)
    drawWorkshopLife(now, w, h, wx, wy, ww, wh, sy)
}

/**
 * La vida del taller mientras juegas: vapor de los cántaros, un gato en la
 * ventana que mueve la cola, una golondrina que cruza bajo las vigas y un
 * ayudante que pasa detrás de la tina con telas o cántaros. Todo se dibuja en
 * el fondo (no toca el juego) y son pocas figuras, así no lo hace lento.
 */
private fun DrawScope.drawWorkshopLife(now: Long, w: Float, h: Float, wx: Float, wy: Float, ww: Float, wh: Float, sy: Float) {
    val t = now / 1000f
    // Vapor que sube de los cántaros del estante.
    for (k in 0 until 6) {
        val p = ((t * 0.25f + k / 6f) % 1f)
        val x = w * 0.845f + sin(t * 1.2f + k) * w * 0.012f + p * w * 0.02f
        val y = sy - h * 0.06f - p * h * 0.12f
        drawCircle(Color.White.copy(alpha = 0.13f * (1 - p)), w * (0.012f + p * 0.03f), Offset(x, y))
    }
    // El gato del taller en el borde de la ventana: cola que se mece y parpadeo.
    val cx = wx + ww * 0.16f
    val cy = wy + wh + 2f
    val cu = w * 0.012f
    val tail = sin(t * 1.6f) * 30f
    rotate(tail, Offset(cx + 3 * cu, cy - 1.5f * cu)) {
        drawLine(Color(0xFF3A2C24), Offset(cx + 3 * cu, cy - 1.5f * cu), Offset(cx + 6.5f * cu, cy - 4.5f * cu), 1.3f * cu, cap = StrokeCap.Round)
    }
    drawOval(Color(0xFF3A2C24), Offset(cx - 3 * cu, cy - 5.5f * cu), Size(6 * cu, 5.5f * cu))
    drawCircle(Color(0xFF3A2C24), 2.2f * cu, Offset(cx - 1.2f * cu, cy - 6.8f * cu))
    val ear = Path().apply {
        moveTo(cx - 3 * cu, cy - 7.6f * cu); lineTo(cx - 2.6f * cu, cy - 9.8f * cu); lineTo(cx - 1.6f * cu, cy - 8.4f * cu)
        moveTo(cx - 0.8f * cu, cy - 8.4f * cu); lineTo(cx + 0.2f * cu, cy - 9.8f * cu); lineTo(cx + 0.6f * cu, cy - 7.6f * cu)
    }
    drawPath(ear, Color(0xFF3A2C24))
    val blink = (t % 4.3f) > 4.15f
    if (!blink) {
        drawCircle(Color(0xFFE8C24A), 0.45f * cu, Offset(cx - 2f * cu, cy - 7f * cu))
        drawCircle(Color(0xFFE8C24A), 0.45f * cu, Offset(cx - 0.4f * cu, cy - 7f * cu))
    }
    // Una golondrina cruza bajo las vigas cada tanto.
    val bp = (t % 11f) / 11f
    if (bp < 0.35f) {
        val f = bp / 0.35f
        val bx = -w * 0.1f + w * 1.2f * f
        val by = h * (0.36f + 0.05f * sin(f * PI.toFloat() * 2))
        val flap = sin(t * 18f) * 0.9f * w * 0.015f
        val b = Path().apply {
            moveTo(bx - w * 0.03f, by - flap); quadraticTo(bx - w * 0.012f, by - w * 0.004f, bx, by)
            quadraticTo(bx + w * 0.012f, by - w * 0.004f, bx + w * 0.03f, by - flap)
        }
        drawPath(b, Color(0xFF1E2238), style = Stroke(w * 0.006f, cap = StrokeCap.Round))
        drawLine(Color(0xFF1E2238), Offset(bx, by), Offset(bx - w * 0.02f, by + w * 0.008f), w * 0.004f)
    }
    // Un ayudante pasa detrás de la tina (se le ve de la cintura para arriba).
    val wp = (t % 19f) / 19f
    if (wp < 0.55f) {
        val f = wp / 0.55f
        val right = ((t / 19f).toInt() % 2) == 0
        val x = if (right) -w * 0.1f + w * 1.2f * f else w * 1.1f - w * 1.2f * f
        val task = if (right) Task.CARRY_CLOTH else Task.CARRY_JAR
        drawCampesino(Offset(x, h * 0.78f), w * 0.012f, if (right) 1f else -1f, t * 7f, t * 3f, task, (t / 19f).toInt() % 3, skirt = !right)
    }
}

// ====================================================================== Portada
/**
 * Patio del obraje a la mañana: cielo, sol, nubes que pasan, volcanes,
 * pájaros, matas de jiquilite, viento que levanta hojas y sacude las telas
 * recién teñidas en el lazo, y la tina con su flor cobriza.
 */
@Composable
fun HomeScene(cloths: List<Order>, modifier: Modifier, decor: Set<Int> = emptySet()) {
    val clock = rememberSceneClock()
    Canvas(modifier) { drawHome(clock.value, cloths, decor) }
}

private fun DrawScope.drawHome(now: Long, cloths: List<Order>, decor: Set<Int> = emptySet()) {
    val w = size.width
    val h = size.height
    val t = now / 1000f
    // Ráfagas de viento: de 0 (calma) a 1 (ráfaga).
    val gust = (0.55f + 0.45f * sin(t * 0.55f) * sin(t * 1.3f + 1f)).coerceIn(0f, 1f)

    drawRect(Brush.verticalGradient(listOf(Color(0xFF7FB6EA), Color(0xFFB9D7F0), Color(0xFFF7D9A8))))
    // Sol con brillo que respira.
    val sun = Offset(w * 0.8f, h * 0.2f)
    drawCircle(Brush.radialGradient(listOf(Color(0x88FFF1C2), Color.Transparent), sun, h * 0.22f), h * 0.22f, sun)
    drawCircle(Color(0xFFFFE08A), h * (0.065f + 0.004f * sin(t * 2f)), sun)
    // Nubes que cruzan.
    for (k in 0 until 4) {
        val speed = 14f + k * 6f
        val x = ((t * speed + k * w * 0.37f) % (w * 1.5f)) - w * 0.25f
        val y = h * (0.08f + k * 0.07f)
        val s = 0.7f + (k % 3) * 0.25f
        for ((dx, r) in listOf(0f to 22f, 22f to 30f, 48f to 20f, 30f to 18f)) {
            drawCircle(Color(0xEEFFFFFF), r * s, Offset(x + dx * s, y + (if (r < 20f) 6f else 0f)))
        }
    }
    // Pájaros.
    for (k in 0 until 3) {
        val x = ((t * (30f + k * 8f) + k * 140f) % (w + 80f)) - 40f
        val y = h * (0.16f + k * 0.04f) + sin(t * 2f + k) * 6f
        val flap = sin(t * 9f + k) * 5f
        val p = Path().apply { moveTo(x - 9f, y - flap); quadraticTo(x - 4f, y - 2f, x, y); quadraticTo(x + 4f, y - 2f, x + 9f, y - flap) }
        drawPath(p, Color(0xFF3B4366), style = Stroke(2.2f, cap = StrokeCap.Round))
    }
    // Volcanes (lejos y cerca), con una fumarola.
    val far = Path().apply { moveTo(0f, h * 0.62f); lineTo(w * 0.28f, h * 0.36f); lineTo(w * 0.34f, h * 0.36f); lineTo(w * 0.7f, h * 0.62f); close() }
    drawPath(far, Color(0xFF8D9CC8))
    val near = Path().apply { moveTo(w * 0.35f, h * 0.66f); lineTo(w * 0.7f, h * 0.42f); lineTo(w * 0.76f, h * 0.42f); lineTo(w * 1.1f, h * 0.66f); close() }
    drawPath(near, Color(0xFF5E739E))
    for (k in 0 until 5) {
        val p = ((t * 0.12f + k * 0.2f) % 1f)
        drawCircle(Color.White.copy(alpha = 0.5f * (1 - p)), 6f + p * 18f, Offset(w * 0.73f + p * 40f * (0.5f + gust), h * 0.41f - p * h * 0.12f))
    }
    // Terreno.
    drawRect(Brush.verticalGradient(listOf(Color(0xFF6E8E45), Color(0xFF4E6B32)), h * 0.64f, h), Offset(0f, h * 0.64f), Size(w, h * 0.36f))
    // Postes y lazo con las telas que el viento sacude.
    val ly = h * 0.24f
    drawRect(Color(0xFF6B4423), Offset(w * 0.04f, ly - 10f), Size(8f, h * 0.5f))
    drawRect(Color(0xFF6B4423), Offset(w * 0.95f, ly - 10f), Size(8f, h * 0.5f))
    val sag = Path().apply { moveTo(w * 0.05f, ly - 8f); quadraticTo(w / 2, ly + 22f + gust * 6f, w * 0.955f, ly - 8f) }
    drawPath(sag, Workshop.CordLight, style = Stroke(3f))
    val cw = minOf(w * 0.24f, h * 0.36f)
    cloths.forEachIndexed { i, o ->
        val cx = w * (0.22f + 0.28f * i)
        val dxn = (cx - w / 2) / (w * 0.45f)
        val top = ly - 8f + (30f + gust * 6f) * (1 - dxn * dxn) * 0.5f + 4f
        val ang = -gust * 14f + sin(t * (2.2f + i * 0.4f) + i * 1.7f) * (3f + gust * 5f)
        rotate(ang, Offset(cx, top)) {
            val z = cw / o.n
            for (y in 0 until o.n) {
                // Cuanto más abajo, más se ondula y más la empuja el viento.
                val push = gust * y * 1.8f
                val wave = sin(t * 6f + y * 0.7f + i) * (y + 1) * (0.4f + gust * 0.9f)
                for (x in 0 until o.n) {
                    val lift = sin(t * 7f + x * 0.9f + i) * gust * y * 0.35f
                    drawRect(Indigo.shades[o.target[y * o.n + x]], Offset(cx - cw / 2 + x * z + wave + push, top + y * z + lift), Size(z + 0.7f, z + 0.7f))
                }
            }
            drawRect(Color(0xFFB07A44), Offset(cx - cw * 0.3f, top - 8f), Size(7f, 18f))
            drawRect(Color(0xFFB07A44), Offset(cx + cw * 0.3f - 7f, top - 8f), Size(7f, 18f))
        }
    }
    // Rachas de viento.
    for (k in 0 until 6) {
        val sp = 260f + k * 40f
        val x = ((t * sp + k * 170f) % (w + 300f)) - 150f
        val y = h * (0.3f + 0.08f * k) + sin(t + k) * 10f
        val a = 0.15f + 0.35f * gust
        val p = Path().apply { moveTo(x, y); quadraticTo(x + 40f, y - 10f, x + 90f, y); quadraticTo(x + 110f, y + 6f, x + 100f, y + 14f) }
        drawPath(p, Color.White.copy(alpha = a), style = Stroke(2.5f, cap = StrokeCap.Round))
    }
    // Matas de jiquilite al frente, meciéndose.
    for (b in 0 until 5) {
        val bx = w * (0.06f + b * 0.22f)
        val by = h * 0.86f + (b % 2) * 10f
        for (k in 0 until 9) {
            val a = -70f + k * 17f + sin(t * 2.4f + b + k * 0.3f) * (4f + gust * 9f)
            rotate(a, Offset(bx, by)) {
                drawOval(if (k % 2 == 0) Color(0xFF3F7A33) else Color(0xFF58994A), Offset(bx - 5f, by - h * 0.09f), Size(10f, h * 0.08f))
            }
        }
    }
    // Hojas que vuelan con el viento.
    for (k in 0 until 9) {
        val sp = (90f + h01(k, 11) * 80f) * (0.6f + gust)
        val x = ((t * sp + h01(k, 12) * w * 2) % (w + 60f)) - 30f
        val y = h * (0.35f + h01(k, 13) * 0.45f) + sin(t * 2f + k) * 22f
        rotate(t * 180f + k * 40f, Offset(x, y)) {
            drawOval(Color(0xFF4F8A3A), Offset(x - 7f, y - 3f), Size(14f, 6f))
        }
    }
    // Adornos ganados con estrellas: el patio del obraje se va llenando.
    if (3 in decor) drawMarimba(Offset(w * 0.16f, h * 0.80f), minOf(w, h) * 0.07f, now)
    if (2 in decor) drawIzote(Offset(w * 0.86f, h * 0.80f), minOf(w, h) * 0.07f, now)
    if (1 in decor) drawTelar(Offset(w * 0.09f, h * 0.62f), minOf(w, h) * 0.06f, now)
    if (0 in decor) drawTorogoz(Offset(w * 0.954f, ly - 10f - minOf(w, h) * 0.045f * 0.85f), minOf(w, h) * 0.045f, now)
}
