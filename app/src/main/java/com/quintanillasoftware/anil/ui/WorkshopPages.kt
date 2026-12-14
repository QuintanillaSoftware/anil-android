package com.quintanillasoftware.anil.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/*
 * v0.8.0: el taller donde se juega cambia cada 30 niveles. Siempre es el
 * interior de un taller de teñido (pared, vigas, cordel con telas teñidas,
 * remos de batir, jiquilite y cántaros); por la ventana se ve el lugar del
 * mapa de esa página. El tema 0 (niveles 1–30) es el taller de siempre
 * (Scenes.kt) y no se toca.
 *
 * Las medidas salen de una maqueta de 540 x 1200: X(v) y Y(v) pasan a la
 * pantalla, y [k] es la escala de los tamaños.
 */

private class Room(
    val wall: List<Color>,
    val beam: Color,
    val frame: Color,
    val light: Color?,
    val cloths: List<Color>,
)

private val Ind = Indigo.shades

private fun roomOf(th: Int): Room = when (th) {
    1 -> Room(listOf(Color(0xFF9A6A48), Color(0xFF7A4E36), Color(0xFF4A2E20)), Color(0xFF3B2415), Color(0xFF4A2D1B), Color(0xFFFFE9B8), listOf(Ind[3], Ind[2], Ind[1], Ind[3]))
    2 -> Room(listOf(Color(0xFFA9C2C6), Color(0xFF86A2A8), Color(0xFF5A7278)), Color(0xFF3E4A50), Color(0xFF5A4632), Color(0xFFE8F6F4), listOf(Ind[3], Ind[2], Ind[1], Ind[3]))
    3 -> Room(listOf(Color(0xFFC08470), Color(0xFF9A5E52), Color(0xFF5E3A36)), Color(0xFF3A2018), Color(0xFF4A2D1B), Color(0xFFFFC88A), listOf(Ind[3], Ind[2], Ind[1], Ind[3]))
    4 -> Room(listOf(Color(0xFF2A2A4E), Color(0xFF1E1E3C), Color(0xFF121226)), Color(0xFF140E1C), Color(0xFF4A2D1B), null, listOf(Ind[3], Ind[2], Ind[3], Ind[1]))
    5 -> Room(listOf(Color(0xFFEBCB80), Color(0xFFC99A50), Color(0xFF8A6030)), Color(0xFF5A3A1E), Color(0xFF2B4FA0), Color(0xFFFFF2C0), listOf(Ind[3], Ind[0], Ind[2], Ind[1]))
    6 -> Room(listOf(Color(0xFF7E8A80), Color(0xFF5E6A62), Color(0xFF3A443E)), Color(0xFF2E241C), Color(0xFF4A2D1B), Color(0xFFDDEBF2), listOf(Ind[3], Ind[2], Ind[1], Ind[3]))
    7 -> Room(listOf(Color(0xFF9A7A62), Color(0xFF76584A), Color(0xFF4A362A)), Color(0xFF2E1F16), Color(0xFF4A2D1B), Color(0xFFF4F0FF), listOf(Ind[3], Ind[1], Ind[2], Ind[3]))
    8 -> Room(listOf(Color(0xFFC99A6A), Color(0xFFA87048), Color(0xFF7A4A30)), Color(0xFFC9A25C), Color(0xFF4A2D1B), null, listOf(Ind[3], Ind[2], Ind[1], Ind[3]))
    else -> Room(listOf(Color(0xFF6A4470), Color(0xFF4E2E56), Color(0xFF2E1A36)), Color(0xFF1E1024), Color(0xFFC8342C), Color(0xFFFFC88A), listOf(Ind[3], Color(0xFFD6AA3C), Ind[2], Ind[1]))
}

/** El taller de la página con tema [th] (1–9), detrás de la tela y la tina. */
fun DrawScope.drawWorkshopPage(now: Long, th: Int, decor: Set<Int>) {
    val w = size.width
    val h = size.height
    val k = w / 540f
    fun X(v: Float) = v * w / 540f
    fun Y(v: Float) = v * h / 1200f
    val t = now / 1000f
    val r = roomOf(th)

    // Pared y su textura.
    drawRect(Brush.verticalGradient(r.wall))
    for (i in 0 until 46) {
        val rr = (18 + mh(i, 3) * 70) * k
        drawOval(if (i % 2 == 0) Color(0x0DFFFFFF) else Color(0x12000000), Offset(mh(i, 1) * w - rr, mh(i, 2) * h * 0.72f - rr / 2), Size(rr * 2, rr))
    }
    when (th) {
        2 -> for (i in 0 until 26) drawLine(Color(0x2E3C505A), Offset(0f, Y(70f + i * 30)), Offset(w, Y(74f + i * 30)), 2 * k)
        6 -> ellipse(Color(0x401E2823), X(150f), Y(70f), 60 * k, 120 * k)
        7 -> for (i in 0 until 16) drawLine(Color(0x4D28190F), Offset(X(i * 36f), Y(60f)), Offset(X(i * 36f), h), 2 * k)
        8 -> {
            for (i in 0 until 30) drawLine(Color(0x405A371E), Offset(0f, Y(90f + i * 26)), Offset(w, Y(92f + i * 26)), 3 * k)
            for (i in 0 until 14) drawLine(Color(0x405A371E), Offset(X(i * 40f), Y(80f)), Offset(X(i * 40f + 6), h), 3 * k)
        }
    }

    // La ventana (en el taller maya, la puerta) con el lugar de la página.
    val win = if (th == 8) floatArrayOf(300f, 300f, 200f, 330f) else floatArrayOf(286f, 372f, 236f, 250f)
    val wl = X(win[0]); val wt = Y(win[1]); val ww = win[2] * k; val wh = Y(win[1] + win[3]) - wt
    clipRect(wl, wt, wl + ww, wt + wh) { drawOutside(th, wl, wt, ww, wh, k, t) }
    drawRect(Color(0x1F000000), Offset(wl, wt), Size(ww, wh))
    drawRect(r.frame, Offset(wl, wt), Size(ww, wh), style = Stroke(12 * k))
    if (th != 8) {
        drawLine(r.frame, Offset(wl + ww / 2, wt), Offset(wl + ww / 2, wt + wh), 6 * k)
        drawRect(lerp(r.frame, Color.Black, 0.15f), Offset(wl - 12 * k, wt + wh), Size(ww + 24 * k, 14 * k))
    }
    // Luz que entra por la ventana, con polvo que flota.
    r.light?.let { lc ->
        val beam = Path().apply { moveTo(wl, wt); lineTo(wl, wt + wh); lineTo(0f, Y(850f)); lineTo(0f, Y(590f)); close() }
        drawPath(beam, Brush.linearGradient(listOf(lc.copy(alpha = 0.22f), lc.copy(alpha = 0f)), Offset(wl, wt), Offset(0f, Y(850f))))
        for (i in 0 until 22) {
            val p = (t / (9 + mh(i, 6) * 7) + mh(i, 7)) % 1f
            val x = X(40f + 380f * p + mh(i, 8) * 120f) + sin(t + i) * 8 * k
            val y = Y(300f + 500f * p) - sin(p * PI.toFloat()) * 40 * k
            drawCircle(lc.copy(alpha = (0.25f + 0.3f * sin(t * 2.5f + i)).coerceIn(0f, 0.55f)), (1.6f + mh(i, 9) * 2f) * k, Offset(x, y))
        }
    }

    // Taller maya: techo de paja, nicho, friso de glifos, copal y ceniza.
    if (th == 8) drawMayaRoom(k, t, ::X, ::Y)

    // Vigas del techo.
    if (th != 8) {
        drawRect(r.beam, Offset.Zero, Size(w, Y(60f)))
        drawRect(r.beam, Offset(0f, Y(196f)), Size(w, 12 * k))
    }
    // Cordel con telas teñidas que se mecen.
    val cy = Y(384f)
    drawLine(Workshop.CordLight, Offset(X(-6f), cy), Offset(X(262f), cy - 4 * k), 2.5f * k)
    for (i in 0 until 4) {
        val x = X(-6f + (i + 0.5f) * 67f)
        rotate(sin(t * (0.8f + i * 0.13f) + i) * 3.4f, Offset(x, cy)) {
            drawRect(r.cloths[i], Offset(x - 24 * k, cy), Size(48 * k, (90 + (i % 2) * 25) * k))
            drawRect(Color(0x2EFFFFFF), Offset(x - 24 * k, cy + 32 * k), Size(48 * k, 6 * k))
            drawRect(Color(0xFFB07A44), Offset(x - 4 * k, cy - 6 * k), Size(8 * k, 13 * k))
        }
    }
    // Remos de batir apoyados y manojo de jiquilite colgado.
    drawLine(Color(0xFF6B4423), Offset(X(30f), Y(840f)), Offset(X(62f), Y(520f)), 6 * k)
    drawLine(Color(0xFF6B4423), Offset(X(58f), Y(840f)), Offset(X(80f), Y(560f)), 6 * k)
    ellipse(Color(0xFF6B4423), X(62f), Y(528f), 9 * k, 22 * k)
    if (1 in decor) drawTelar(Offset(X(46f), Y(600f)), w * 0.08f, now)
    else drawJiquiliteBundle(Offset(X(26f), Y(610f)), 60 * k, now)
    // Cántaros en el piso, con vapor.
    drawRect(lerp(r.wall[2], Color.Black, 0.3f), Offset(X(444f), Y(800f)), Size(X(96f), Y(50f)))
    for (i in 0 until 2) {
        val px = X(470f + i * 40)
        val ph = (54 - i * 10) * k
        ellipse(if (i == 0) Color(0xFFB5653A) else Color(0xFF9E5530), px, Y(800f) - ph / 2, ph * 0.42f, ph / 2)
        drawRect(if (i == 0) Color(0xFFB5653A) else Color(0xFF9E5530), Offset(px - 7 * k, Y(800f) - ph - 10 * k), Size(14 * k, 12 * k))
    }
    for (i in 0 until 5) {
        val p = (t * 0.25f + i / 5f) % 1f
        drawCircle(Color.White.copy(alpha = 0.14f * (1 - p)), (5 + p * 12) * k, Offset(X(470f) + sin(t + i) * 6 * k, Y(730f) - p * 110 * k))
    }

    drawRoomExtras(th, k, t, ::X, ::Y)

    // Adornos ganados con estrellas (en el mismo taller de cada página).
    if (0 in decor) drawTorogoz(Offset(X(262f), Y(384f) - w * 0.035f * 0.85f), w * 0.035f, now)
    if (2 in decor) drawIzote(Offset(X(330f), Y(622f) - w * 0.05f * 1.15f), w * 0.05f, now)
    if (3 in decor) drawMarimba(Offset(X(470f), Y(700f)), w * 0.05f, now)
}

private fun DrawScope.drawMayaRoom(k: Float, t: Float, X: (Float) -> Float, Y: (Float) -> Float) {
    val w = size.width
    // Techo de paja.
    drawRect(Color(0xFFC9A25C), Offset.Zero, Size(w, Y(100f)))
    var i = 0
    while (i < 60) { drawLine(Color(0x99785A28), Offset(X(i * 10f), 0f), Offset(X(i * 10f - 6), Y(104f)), 1.2f * k); i++ }
    // Nicho con vasija pintada y el malacate que gira.
    drawRoundRect(Color(0xFF6E4028), Offset(X(40f), Y(300f)), Size(200 * k, Y(440f) - Y(300f)), CornerRadius(10 * k))
    ellipse(Color(0xFFC47A4A), X(100f), Y(410f), 40 * k, 34 * k)
    drawRect(Color(0xFF3BA7B5), Offset(X(62f), Y(398f)), Size(76 * k, 8 * k))
    drawRect(Color(0xFF7A2E22), Offset(X(64f), Y(414f)), Size(72 * k, 5 * k))
    rotate(t * 230f, Offset(X(190f), Y(410f))) {
        drawCircle(Color(0xFFE8D2A8), 13 * k, Offset(X(190f), Y(410f)))
        drawLine(Color(0xFF7A4A2A), Offset(X(190f), Y(410f) - 34 * k), Offset(X(190f), Y(410f) + 34 * k), 2 * k)
        drawLine(Color(0xFFB0453A), Offset(X(180f), Y(410f)), Offset(X(200f), Y(410f)), 2 * k)
    }
    // Friso de glifos en azul maya que se encienden uno a uno.
    drawRect(Color(0xFF7A2E22), Offset(0f, Y(446f)), Size(w, Y(506f) - Y(446f)))
    for (j in 0 until 8) {
        val x = X(34f + j * 68)
        val y = (Y(446f) + Y(506f)) / 2
        val on = max(0f, sin(t * 1.2f - j * 0.6f))
        glowAt(Offset(x, y), 40 * k, Color(0xFF3BBECD).copy(alpha = 0.35f * on))
        val ink = Color(0xFF50C8D7).copy(alpha = 0.45f + 0.55f * on)
        drawRoundRect(ink, Offset(x - 20 * k, y - 20 * k), Size(40 * k, 40 * k), CornerRadius(10 * k), style = Stroke(3 * k))
        drawCircle(ink, 7 * k, Offset(x - 4 * k, y - 4 * k), style = Stroke(3 * k))
        drawLine(ink, Offset(x - 12 * k, y + 12 * k), Offset(x + 12 * k, y + 12 * k), 3 * k)
        drawCircle(ink, 3 * k, Offset(x + 9 * k, y - 8 * k))
    }
    // Incensario de copal con su humo.
    val ix = X(258f); val iy = Y(720f)
    drawPath(Path().apply { moveTo(ix - 18 * k, iy - 20 * k); lineTo(ix + 18 * k, iy - 20 * k); lineTo(ix + 10 * k, iy + 20 * k); lineTo(ix - 10 * k, iy + 20 * k); close() }, Color(0xFF7A4028))
    for (j in 0 until 7) {
        val p = (t * 0.22f + j / 7f) % 1f
        drawCircle(Color(0xFFF5F0E6).copy(alpha = 0.4f * (1 - p)), (5 + p * 16) * k, Offset(ix + sin(p * 7 + t) * 18 * k * p, iy - 30 * k - p * 300 * k))
    }
    // Ceniza fina que cae.
    for (j in 0 until 30) {
        val x = mh(j, 60) * w + sin(t + j) * 10 * k
        val y = Y(100f) + (mh(j, 61) * Y(850f) + t * 22 * k) % Y(750f)
        drawCircle(Color(0x59EBE1D2), 1.6f * k, Offset(x, y))
    }
}

private fun DrawScope.drawRoomExtras(th: Int, k: Float, t: Float, X: (Float) -> Float, Y: (Float) -> Float) {
    val w = size.width
    when (th) {
        1 -> drawCampesino(Offset(X(470f), Y(760f)), 3.6f * k, -1f, 0f, t * 2.6f, Task.STIR, 2)
        2 -> for (c in 0 until 4) for (j in 0 until 2) { // Telas recién enjuagadas que gotean.
            val p = (t * 0.9f + c * 0.3f + j * 0.5f) % 1f
            drawCircle(Ind[2], 2.6f * k, Offset(X(30f + c * 64 + j * 14), Y(500f) + p * 120 * k))
        }
        3 -> for (c in 0 until 4) { // Sombras de las telas en la pared.
            val x = X(30f + c * 64) + sin(t + c) * 4 * k
            drawPath(Path().apply { moveTo(x - 20 * k, Y(520f)); lineTo(x + 20 * k, Y(520f)); lineTo(x + 50 * k, Y(520f) + 84 * k); lineTo(x + 10 * k, Y(520f) + 84 * k); close() }, Color(0x293C141E))
        }
        4 -> { // Candil que titila y luciérnagas que entraron.
            val fl = 0.75f + 0.25f * sin(t * 13) * sin(t * 7.3f)
            glowAt(Offset(X(470f), Y(690f)), 230 * k * fl, Color(0xFFFFBE64).copy(alpha = 0.28f * fl))
            drawRoundRect(Color(0xFFB5653A), Offset(X(458f), Y(720f)), Size(26 * k, 40 * k), CornerRadius(6 * k))
            ellipse(Color(0xFFFFD678).copy(alpha = fl), X(471f), Y(706f), 6 * k * fl, 13 * k * fl)
            for (i in 0 until 6) glowAt(Offset(X(260f) + sin(t * 0.6f + i * 2) * 200 * k, Y(300f + i * 40) + cos(t * 0.8f + i) * 150 * k), 11 * k, Color(0xFFF7E27A).copy(alpha = 0.5f + 0.4f * sin(t * 3 + i)))
        }
        5 -> { // Papel picado en la viga y mostrador con telas dobladas para vender.
            for (i in 0 until 10) {
                val x = X(290f + i * 26)
                val y = Y(330f)
                rotate(sin(t * 2.4f + i * 0.7f) * 10f, Offset(x, y)) {
                    drawRect(listOf(Color(0xFFE05A8A), Color(0xFF3BA7B5), Color(0xFFF2B33D), Color(0xFF7BB04A), Color(0xFF2B4FA0), Color(0xFFC8342C))[i % 6], Offset(x - 11 * k, y), Size(22 * k, 24 * k))
                    drawCircle(Color(0x80FFFFFF), 3.5f * k, Offset(x, y + 10 * k))
                }
            }
            drawRect(Color(0xFF7A4A2A), Offset(X(444f), Y(690f)), Size(96 * k, Y(800f) - Y(690f)))
            for (j in 0 until 3) {
                drawRoundRect(Ind[3 - j], Offset(X(452f), Y(690f) - (26 + j * 16) * k), Size(80 * k, 16 * k), CornerRadius(3 * k))
                drawRect(Ind[0], Offset(X(452f), Y(690f) - (20 + j * 16) * k), Size(80 * k, 2 * k))
            }
        }
        6 -> { // Gotera del techo en una palangana, y el relámpago que ilumina el taller.
            val p = (t * 1.4f) % 1f
            drawCircle(Color(0xE6D2E6F0), 3.5f * k, Offset(X(200f), Y(210f) + p * (Y(512f) - Y(210f))))
            ellipse(Color(0xFF5A6A72), X(200f), Y(515f), 32 * k, 9 * k)
            val q = (t * 1.4f + 0.1f) % 1f
            drawOval(Color(0xFFDCEBF5).copy(alpha = 0.8f * (1 - q)), Offset(X(200f) - (4 + q * 22) * k, Y(513f) - (1 + q * 6) * k), Size((4 + q * 22) * 2 * k, (1 + q * 6) * 2 * k), style = Stroke(1.5f * k))
            val ph = t % 7f
            if (ph < 0.25f) drawRect(Color(0xFFE6F0FF).copy(alpha = 0.25f * (1 - ph / 0.25f)), Offset.Zero, Size(w, size.height))
        }
        7 -> { // Costales de café y neblina que entra por la ventana.
            for (i in 0 until 3) drawRoundRect(Color(0xFFC9A877), Offset(X(448f + (i % 2) * 44), Y(760f) - (i / 2) * 34 * k), Size(44 * k, 36 * k), CornerRadius(10 * k))
            for (j in 0 until 2) {
                val x = ((t * 14 + j * 300) * k % (w + 300 * k)) - 150 * k
                val y = Y(470f + j * 90)
                drawOval(Brush.verticalGradient(listOf(Color(0x00FFFFFF), Color(0x33FFFFFF), Color(0x00FFFFFF)), y - 30 * k, y + 30 * k), Offset(x - 200 * k, y - 30 * k), Size(400 * k, 60 * k))
            }
            flyingTorogoz(Offset(X(330f), Y(360f)), k, t, 2)
        }
        9 -> { // Banderines, farolito y confeti de la fiesta.
            val cl = listOf(Color(0xFFE05A8A), Color(0xFFF2B33D), Color(0xFF3BA7B5), Color(0xFF7BB04A), Color(0xFFF1E9D8))
            for (i in 0 until 11) {
                val x = X(290f + i * 24)
                rotate(sin(t * 3 + i) * 11f, Offset(x, Y(336f))) {
                    drawPath(Path().apply { moveTo(x - 10 * k, Y(336f)); lineTo(x + 10 * k, Y(336f)); lineTo(x, Y(336f) + 22 * k); close() }, cl[i % 5])
                }
            }
            val ly = Y(690f) + sin(t * 2) * 4 * k
            glowAt(Offset(X(470f), ly), 40 * k, Color(0x80FFB45A))
            drawRoundRect(Color(0xFFE05A8A), Offset(X(458f), ly - 16 * k), Size(24 * k, 32 * k), CornerRadius(9 * k))
            for (i in 0 until 25) {
                val x = mh(i, 90) * w + sin(t * 2 + i) * 14 * k
                val y = Y(220f) + (mh(i, 91) * Y(600f) + t * 60 * k) % (Y(820f) - Y(220f))
                rotate(t * 170 + i * 57f, Offset(x, y)) { drawRect(cl[i % 5], Offset(x - 3 * k, y - 1.5f * k), Size(6 * k, 3 * k)) }
            }
        }
    }
}

/** Lo que se ve por la ventana: el lugar del mapa de la página. */
private fun DrawScope.drawOutside(th: Int, l: Float, tp: Float, ww: Float, wh: Float, k: Float, t: Float) {
    fun P(x: Float, y: Float) = Offset(l + x * k, tp + y * k)
    fun band(c: List<Color>, y0: Float, y1: Float) = drawRect(Brush.verticalGradient(c, tp + y0 * k, tp + y1 * k), Offset(l, tp + y0 * k), Size(ww, (y1 - y0) * k))
    when (th) {
        1 -> { // Las pilas de fermento, con un hombre batiendo.
            band(listOf(Color(0xFFF3D9A6), Color(0xFFE8B878)), 0f, 80f)
            band(listOf(Color(0xFFB98858), Color(0xFF8A5C3E)), 80f, 260f)
            for (p in 0 until 2) {
                val c = if (p == 0) P(60f, 140f) else P(180f, 200f)
                val rx = (if (p == 0) 58f else 48f) * k
                ellipse(Color(0xFF6E5A48), c.x, c.y, rx + 8 * k, rx * 0.42f + 6 * k)
                ellipse(Color(0xFF1C2A6E), c.x, c.y, rx, rx * 0.4f)
                for (j in 0 until 5) {
                    val q = (t * 0.5f + j * 0.2f + p * 0.3f) % 1f
                    drawCircle(Color(0xFFC8D7FF).copy(alpha = 0.6f * (1 - q)), (3 + q * 6) * k, c + Offset((mh(p * 7 + j, 3) - 0.5f) * rx * 1.4f, (mh(j, p) - 0.5f) * rx * 0.4f), style = Stroke(1.5f * k))
                    drawCircle(Color(0xFFB06834), 5 * k, c + Offset(-rx * 0.5f + j * rx * 0.25f + sin(t + j) * 3 * k, (j % 2) * 5 * k - 4 * k))
                }
            }
            drawCampesino(P(130f, 175f), 3.4f * k, -1f, 0f, t * 2.6f, Task.STIR, 1)
        }
        2 -> { // El río al mediodía: corriente, piedras y una mujer enjuagando.
            band(listOf(Color(0xFFBFE3EC), Color(0xFFE9F4F0)), 0f, 60f)
            drawCircle(Color(0xFF3F7A4A), 60 * k, P(220f, 40f)); drawCircle(Color(0xFF58994A), 42 * k, P(222f + sin(t * 0.8f) * 3, 22f))
            band(listOf(Color(0xFF7FB8B0), Color(0xFF5E9C90)), 60f, 80f)
            band(listOf(Color(0xFF3E7C8C), Color(0xFF24525E)), 80f, 260f)
            for (i in 0 until 14) {
                val p = (t * 0.25f + mh(i, 1)) % 1f
                val y = 90f + mh(i, 2) * 160f
                drawLine(Color.White.copy(alpha = 0.45f * sin(p * PI.toFloat())), P(-40f + p * 300f, y), P(-10f + p * 300f, y), 2.5f * k)
            }
            ellipse(Color(0xFF6E7A80), l + 40 * k, tp + 220 * k, 30 * k, 14 * k)
            drawCampesino(P(80f, 130f), 3.2f * k, 1f, 0f, t * 2.4f, Task.RINSE, 0, skirt = true)
        }
        3 -> { // El tendedero al atardecer.
            band(listOf(Color(0xFF7A4A78), Color(0xFFC8627A), Color(0xFFF0A868), Color(0xFFF6C77E)), 0f, 260f)
            glowAt(P(150f, 130f), 110 * k, Color(0x99FFE096)); drawCircle(Color(0xFFFFE3A0), 36 * k, P(150f, 130f))
            drawPath(Path().apply { moveTo(l, tp + 200 * k); lineTo(l + 90 * k, tp + 160 * k); lineTo(l + 170 * k, tp + 195 * k); lineTo(l + ww, tp + 170 * k); lineTo(l + ww, tp + wh); lineTo(l, tp + wh); close() }, Color(0xFF7A4060))
            drawLine(Color(0xFFC8955A), P(0f, 40f), P(236f, 36f), 2.5f * k)
            for (i in 0 until 3) {
                val x = l + (40 + i * 75) * k
                rotate(sin(t * (0.9f + i * 0.2f) + i) * 6f, Offset(x, tp + 38 * k)) {
                    drawRect(Ind[3 - i], Offset(x - 20 * k, tp + 38 * k), Size(40 * k, 70 * k))
                    drawRect(Ind[0], Offset(x - 20 * k, tp + 60 * k), Size(40 * k, 5 * k))
                }
            }
        }
        4 -> { // La noche: estrellas, luna y un volcán con humo.
            band(listOf(Color(0xFF141B40), Color(0xFF2A3570)), 0f, 260f)
            for (i in 0 until 25) {
                val tw = 0.5f + 0.5f * sin(t * 2 + i)
                drawCircle(Color.White.copy(alpha = 0.3f + 0.6f * tw), (1 + tw) * k, P(mh(i, 1) * 236f, mh(i, 2) * 150f))
            }
            drawCircle(Color(0xFFF3ECDC), 20 * k, P(180f, 50f))
            drawPath(Path().apply { moveTo(l - 20 * k, tp + wh); lineTo(l + 90 * k, tp + 110 * k); lineTo(l + 120 * k, tp + 110 * k); lineTo(l + ww + 30 * k, tp + wh); close() }, Color(0xFF0E1330))
            for (j in 0 until 4) {
                val p = (t * 0.15f + j * 0.25f) % 1f
                drawCircle(Color.White.copy(alpha = 0.25f * (1 - p)), (8 + p * 16) * k, P(105f + p * 20, 104f - p * 70))
            }
        }
        5 -> { // El tiangue: iglesia con campana, toldos y gente que pasa.
            band(listOf(Color(0xFFF9E3A0), Color(0xFFF5C95E)), 0f, 160f)
            drawRect(Color(0xFFFFF6E4), P(60f, 60f), Size(130 * k, 100 * k))
            drawPath(Path().apply { moveTo(l + 54 * k, tp + 60 * k); lineTo(l + 125 * k, tp + 22 * k); lineTo(l + 196 * k, tp + 60 * k); close() }, Color(0xFFFFF6E4))
            drawRect(Color(0xFF8A5A30), P(110f, 120f), Size(30 * k, 40 * k))
            rotate(sin(t * 3) * 25f, P(125f, 40f)) { drawRect(Color(0xFFD6AA3C), P(119f, 40f), Size(12 * k, 14 * k)) }
            band(listOf(Color(0xFFD4A060), Color(0xFFB07A44)), 160f, 260f)
            for (i in 0 until 3) {
                val x = 10f + i * 80f
                drawRect(Color(0xFF7A4A2A), P(x, 190f), Size(64 * k, 30 * k))
                for (j in 0 until 4) drawRect(listOf(Color(0xFFC8342C), Color(0xFFF1E9D8), Color(0xFF2B4FA0), Color(0xFFF1E9D8))[j], P(x + j * 16f, 168f + sin(t * 2 + i + j) * 1.5f), Size(16 * k, 20 * k))
            }
            val p = (t % 16f) / 16f
            drawCampesino(P(-30f + 300f * p, 250f), 3.2f * k, 1f, t * 8f, t * 3f, Task.CARRY_CLOTH, 2, skirt = true)
            papelPicado(tp + 8 * k, 6 * k, 8, k * 0.8f, t, 0, flags = false)
        }
        6 -> { // La lluvia sobre el patio de jiquilite.
            band(listOf(Color(0xFF5E7A78), Color(0xFF7D9893)), 0f, 120f)
            band(listOf(Color(0xFF4E7A55), Color(0xFF3C5A47)), 120f, 260f)
            for (i in 0 until 5) {
                val c = P(20f + i * 50f, 170f + (i % 2) * 40f)
                for (j in 0 until 7) rotate(-60f + j * 20f + sin(t * 3 + i + j) * 4f, c) { ellipse(if (j % 2 == 0) Color(0xFF2F7040) else Color(0xFF4E9A50), c.x, c.y - 18 * k, 4 * k, 14 * k) }
            }
            for (i in 0 until 40) {
                val x = (mh(i, 50) * 300f + t * 120f) % 300f - 30f
                val y = (mh(i, 51) * 260f + t * 800f) % 260f
                drawLine(Color(0x8CD2E4F0), P(x, y), P(x - 7f, y + 20f), 1.3f * k)
            }
            for (i in 0 until 5) {
                val x = 12f + i * 46f
                drawLine(Color(0x8CD2E6F0), P(x, 0f), P(x, 260f), 2.2f * k, pathEffect = PathEffect.dashPathEffect(floatArrayOf(16 * k, 10 * k), -t * 260 * k - i * 7))
            }
        }
        7 -> { // Los cafetales en la neblina.
            band(listOf(Color(0xFFB5B3CF), Color(0xFF9A9CBA)), 0f, 140f)
            drawPath(Path().apply { moveTo(l - 20 * k, tp + 140 * k); lineTo(l + 100 * k, tp + 40 * k); lineTo(l + 130 * k, tp + 40 * k); lineTo(l + 260 * k, tp + 140 * k); close() }, Color(0x8C5F698C))
            band(listOf(Color(0xFF4F6E5A), Color(0xFF3A5546)), 140f, 260f)
            for (i in 0 until 6) {
                val c = P(10f + i * 46f, 160f + (i % 2) * 40f)
                val sw = sin(t * 1.2f + i) * 2 * k
                ellipse(if (i % 2 == 0) Color(0xFF3F8457) else Color(0xFF2F6A44), c.x + sw, c.y, 28 * k, 22 * k)
                for (j in 0 until 5) drawCircle(Color(0xFFC8342C), 3 * k, Offset(c.x - 16 * k + mh(i, j) * 32 * k + sw, c.y - 10 * k + mh(i, j + 9) * 22 * k))
            }
            for (j in 0 until 3) {
                val x = ((t * (10 + j * 4) + j * 120) % 500f) - 130f
                val y = 60f + j * 70f
                drawOval(Brush.verticalGradient(listOf(Color(0x00FFFFFF), Color(0x59FFFFFF), Color(0x00FFFFFF)), tp + (y - 30) * k, tp + (y + 30) * k), P(x - 150f, y - 30f), Size(300 * k, 60 * k))
            }
        }
        8 -> { // Por la puerta: el volcán humeando y la pirámide.
            band(listOf(Color(0xFFE8B07A), Color(0xFFCF8656)), 0f, 330f)
            drawPath(Path().apply { moveTo(l - 20 * k, tp + 200 * k); lineTo(l + 60 * k, tp + 80 * k); lineTo(l + 90 * k, tp + 80 * k); lineTo(l + 180 * k, tp + 200 * k); close() }, Color(0xFF7E3F27))
            for (j in 0 until 5) {
                val p = (t * 0.1f + j * 0.2f) % 1f
                drawCircle(Color(0xFF78645A).copy(alpha = 0.4f * (1 - p)), (8 + p * 22) * k, P(75f + p * 30, 74f - p * 90))
            }
            for (i in 0 until 5) drawRect(Color(0xFF9A5A38), P(90f + i * 10, 250f - i * 22), Size((120 - i * 20) * k, 22 * k))
            band(listOf(Color(0xFF8E5A3A), Color(0xFF6E4028)), 250f, 330f)
        }
        else -> { // La plaza en fiesta: cohetes sobre la iglesia y banderines.
            band(listOf(Color(0xFF1A0A2E), Color(0xFF3A1A52)), 0f, 260f)
            val cols = listOf(Color(0xFFF2B33D), Color(0xFFE05A8A), Color(0xFF3BA7B5), Color(0xFF93B6DE), Color(0xFFFF8A3D))
            for (j in 0 until 3) {
                val per = 3.2f
                val p = ((t + j * 0.9f) % per) / per
                val c = P(40f + j * 75f, 50f + (j % 2) * 40f)
                if (p < 0.3f) drawCircle(Color(0xFFFFE3A0), 2.5f * k, Offset(c.x, tp + wh - (tp + wh - c.y) * (p / 0.3f)))
                else {
                    val q = (p - 0.3f) / 0.7f
                    val r = (14 + q * 50) * k
                    glowAt(c, 50 * k * (1 - q), Color(0xFFFFDC96).copy(alpha = 0.3f * (1 - q)))
                    for (i in 0 until 16) {
                        val a = i * 2 * PI.toFloat() / 16
                        drawCircle(cols[(i + j) % 5].copy(alpha = 1 - q), 2.4f * k * (1 - q * 0.5f), Offset(c.x + cos(a) * r, c.y + sin(a) * r + q * q * 30 * k))
                    }
                }
            }
            drawRect(Color(0xFFEADBC4), P(50f, 170f), Size(140 * k, 90 * k))
            drawPath(Path().apply { moveTo(l + 44 * k, tp + 170 * k); lineTo(l + 120 * k, tp + 140 * k); lineTo(l + 196 * k, tp + 170 * k); close() }, Color(0xFFEADBC4))
            drawCircle(Color(0xFFFFD26E).copy(alpha = 0.6f + 0.4f * sin(t * 5)), 12 * k, P(120f, 200f))
            papelPicado(tp + 130 * k, 8 * k, 10, k * 0.8f, t, 1, flags = true)
        }
    }
}

// ====================================================================== Telas
/** Color crudo (sin teñir) de la tela de cada página. El de la página 0 es el de siempre. */
private val FabricBase = listOf(
    Color(0xFFF1E9D8), Color(0xFFEEE3CB), Color(0xFFE9E2D2), Color(0xFFF5EDE0), Color(0xFFEFE3C9),
    Color(0xFFF1E7D1), Color(0xFFE8D8AE), Color(0xFFE2CFA6), Color(0xFFEAD8BB), Color(0xFFF6EEDD),
)

fun fabricBase(th: Int): Color = FabricBase[th.coerceIn(0, FabricBase.size - 1)]

/**
 * La textura del tipo de tela sobre un cuadro de lado [cs] en [tl]. [id] es el
 * cuadro original (fila = id / n) para los orillos y franjas de los bordes.
 * Los azules del tinte no cambian: la textura es suave y no los tapa.
 */
fun DrawScope.drawFabricWeave(th: Int, tl: Offset, cs: Float, shade: Int, id: Int, n: Int, now: Long) {
    val k = cs / 87f
    val ln = if (shade >= 2) Color(0x1AFFFFFF) else Color(0x213C2814)
    val row = if (n > 0) id / n else 0
    val col = if (n > 0) id % n else 0
    val t = now / 1000f
    clipRect(tl.x, tl.y, tl.x + cs, tl.y + cs) {
        val x = tl.x; val y = tl.y
        when (th) {
            1 -> { var i = -cs; while (i < cs) { drawLine(ln, Offset(x + i, y + cs), Offset(x + i + cs, y), 1.6f * k); i += 7 * k } }
            2 -> {
                var i = 3 * k
                while (i < cs) { drawLine(ln, Offset(x, y + i), Offset(x + cs, y + i), (0.6f + mh(id * 31 + (i / k).toInt(), 3) * 2.2f) * k); i += 5 * k }
                i = 6 * k
                while (i < cs) { drawLine(ln, Offset(x + i, y), Offset(x + i, y + cs), 0.5f * k); i += 9 * k }
            }
            3 -> {
                val p = ((t * 0.25f) % 1.6f) - 0.3f
                val gx = p * size.width * 1.4f
                drawRect(Brush.linearGradient(listOf(Color(0x00FFFFFF), Color.White.copy(alpha = if (shade >= 2) 0.22f else 0.5f), Color(0x00FFFFFF)), Offset(gx - 70 * k, y), Offset(gx + 70 * k, y + cs)), tl, Size(cs, cs))
                var i = 3 * k
                while (i < cs) { drawLine(ln, Offset(x, y + i), Offset(x + cs, y + i), 0.5f * k); i += 3 * k }
                if (row == 0) for (j in 0 until 10) { // flecos del rebozo
                    val fx = x + (j + 0.5f) * cs / 10
                    drawLine(Color(0xF2DCCDB4), Offset(fx, y), Offset(fx + sin(t * 2.4f + j + col) * 3 * k, y + 12 * k), 2 * k)
                }
            }
            4 -> {
                var i = 4 * k
                while (i < cs) { drawLine(ln, Offset(x, y + i), Offset(x + cs, y + i), 2 * k); drawLine(ln, Offset(x + i, y), Offset(x + i, y + cs), 1 * k); i += 8 * k }
                val ori = listOf(Color(0xFFC8342C), Color(0xFFF2B33D), Color(0xFF2E8C96), Color(0xFFC8342C))
                if (col == 0) ori.forEachIndexed { j, c -> drawRect(c, Offset(x + (2 + j * 4) * k, y), Size(3 * k, cs)) }
                if (col == n - 1) ori.forEachIndexed { j, c -> drawRect(c, Offset(x + cs - (5 + j * 4) * k, y), Size(3 * k, cs)) }
            }
            5 -> {
                var i = 0f
                while (i < cs) { var j = 0f; while (j < cs) { drawRect(ln, Offset(x + i + 3 * k, y + j + 3 * k), Size(13 * k, 13 * k), style = Stroke(1.3f * k)); drawRect(ln, Offset(x + i + 6.5f * k, y + j + 6.5f * k), Size(6 * k, 6 * k), style = Stroke(1.3f * k)); j += 19 * k }; i += 19 * k }
                if (row == 0) { drawRect(Color(0xD9C8342C), Offset(x, y + 6 * k), Size(cs, 4 * k)); drawRect(Color(0xD92B4FA0), Offset(x, y + 13 * k), Size(cs, 3 * k)) }
            }
            6 -> {
                for (i in 0 until 40) {
                    val a = mh(id * 97 + i, 5) * cs
                    val b = mh(id * 97 + i, 6) * cs
                    drawLine(ln, Offset(x + a - 9 * k, y + b), Offset(x + a + 9 * k, y + b + (mh(i, 7) - 0.5f) * 3 * k), 1.4f * k)
                }
                if (row == 0) for (j in 0 until 8) drawLine(Color(0xFFCDB27A), Offset(x + (j + 0.5f) * cs / 8, y), Offset(x + (j + 0.5f) * cs / 8 + sin(t * 1.8f + j) * 2 * k, y + 10 * k), 2.4f * k)
            }
            7 -> {
                var i = 3 * k
                while (i < cs) { drawLine(ln, Offset(x, y + i), Offset(x + cs, y + i), 2.6f * k); drawLine(ln, Offset(x + i, y), Offset(x + i, y + cs), 2.6f * k); i += 8 * k }
                val dot = if (shade >= 2) Color(0x40000000) else Color(0x475A3C1E)
                i = 7 * k
                while (i < cs) { var j = 7 * k; while (j < cs) { drawRect(dot, Offset(x + i - k, y + j - k), Size(2.5f * k, 2.5f * k)); j += 8 * k }; i += 8 * k }
            }
            8 -> {
                var i = 3 * k
                while (i < cs) {
                    val p = Path().apply {
                        moveTo(x, y + i)
                        var j = 0f
                        while (j <= cs) { lineTo(x + j, y + i + (mh(id * 7 + (i / k).toInt() + (j / k).toInt(), 2) - 0.5f) * 2.4f * k); j += 10 * k }
                    }
                    drawPath(p, ln, style = Stroke(1.3f * k)); i += 6 * k
                }
                if (row == 0) for (j in 0 until 4) {
                    val cx = x + (j + 0.5f) * cs / 4
                    val cy = y + 12 * k
                    drawPath(Path().apply { moveTo(cx, cy - 7 * k); lineTo(cx + 7 * k, cy); lineTo(cx, cy + 7 * k); lineTo(cx - 7 * k, cy); close() }, if ((j + col) % 2 == 0) Color(0xFF2E8C96) else Color(0xFFB0453A))
                }
            }
            else -> {
                var i = 4 * k
                while (i < cs) { drawLine(ln, Offset(x, y + i), Offset(x + cs, y + i), 0.6f * k); i += 4 * k }
                drawRect(Color(0xE6D6AA3C), Offset(x + 3 * k, y + 3 * k), Size(cs - 6 * k, cs - 6 * k), style = Stroke(2 * k))
                val p = (t * 0.6f + mh(id, 81)) % 1f
                val a = sin(p * PI.toFloat())
                val sx = x + mh(id, 82) * cs
                val sy = y + mh(id, 83) * cs
                val r = 7 * k * a
                drawPath(Path().apply {
                    moveTo(sx, sy - r); lineTo(sx + r * 0.25f, sy - r * 0.25f); lineTo(sx + r, sy); lineTo(sx + r * 0.25f, sy + r * 0.25f)
                    lineTo(sx, sy + r); lineTo(sx - r * 0.25f, sy + r * 0.25f); lineTo(sx - r, sy); lineTo(sx - r * 0.25f, sy - r * 0.25f); close()
                }, Color(0xFFFFECAA).copy(alpha = a))
            }
        }
    }
}

// ====================================================================== Tinas
/**
 * El borde y los lados de la tina de cada página (en lugar de las duelas de
 * madera de la página 0). [surf] es la superficie del tinte.
 */
fun DrawScope.drawVatTheme(th: Int, surf: Float, now: Long) {
    val w = size.width
    val h = size.height
    val k = w / 540f
    val t = now / 1000f
    fun sides(c: Color, light: Color) {
        drawRect(c, Offset(0f, surf), Size(w * 0.05f, h - surf)); drawRect(c, Offset(w * 0.95f, surf), Size(w * 0.05f, h - surf))
        drawRect(light, Offset(w * 0.03f, surf), Size(w * 0.008f, h - surf)); drawRect(light, Offset(w * 0.945f, surf), Size(w * 0.008f, h - surf))
    }
    fun stoneRim() {
        drawRect(Color(0xFF8C8478), Offset(0f, surf - 16 * k), Size(w, 20 * k))
        for (i in 0 until 10) drawRoundRect(if (i % 2 == 0) Color(0xFF968D7F) else Color(0xFFA39A8C), Offset(i * 62 * k - 10 * k, surf - 18 * k), Size(58 * k, 18 * k), CornerRadius(5 * k))
        drawRect(Color(0x59FFFFFF), Offset(0f, surf - 18 * k), Size(w, 3 * k))
        sides(Color(0xFF7E766A), Color(0xFF8C8478))
    }
    when (th) {
        1 -> { // Pila de piedra y cal, con burbujas grandes de fermento.
            stoneRim()
            for (i in 0 until 5) {
                val p = (t * 0.4f + i * 0.2f) % 1f
                val c = Offset(w * (0.15f + i * 0.17f), surf + 4 * k)
                val r = (4 + p * 12) * k
                drawArc(Color(0xFFF0BE78).copy(alpha = 0.8f * (1 - p)), 180f, 180f, false, Offset(c.x - r, c.y - r), Size(r * 2, r * 2), style = Stroke(2 * k))
            }
        }
        2 -> { // Batea de madera con reflejos del río.
            sides(Color(0xFF7A5530), Color(0xFF9A7040))
            drawRect(Color(0xFF7A5530), Offset(w * 0.03f, surf - 7 * k), Size(w * 0.94f, 10 * k)); drawRect(Color(0xFFB08A55), Offset(w * 0.03f, surf - 7 * k), Size(w * 0.94f, 3 * k))
            for (i in 0 until 6) {
                val p = (t * 0.3f + i / 6f) % 1f
                val x = w * 0.1f + p * w * 0.7f
                drawLine(Color(0xFFC8E6F0).copy(alpha = 0.35f * sin(p * PI.toFloat())), Offset(x, surf + (16 + i * 9) * k), Offset(x + 40 * k, surf + (16 + i * 9) * k), 2 * k)
            }
        }
        3 -> { // Tinaja de barro con franjas blancas.
            drawRoundRect(Color(0xFFB5653A), Offset(w * 0.01f, surf - 14 * k), Size(w * 0.98f, 20 * k), CornerRadius(10 * k))
            drawRect(Color(0xFFD9884E), Offset(w * 0.03f, surf - 12 * k), Size(w * 0.94f, 4 * k))
            sides(Color(0xFFA0552E), Color(0xFFB5653A))
            for (i in 0 until 5) { drawRect(Color(0xFFF1E9D8), Offset(w * 0.01f, surf + (40 + i * 70) * k), Size(w * 0.035f, 6 * k)); drawRect(Color(0xFFF1E9D8), Offset(w * 0.955f, surf + (40 + i * 70) * k), Size(w * 0.035f, 6 * k)) }
        }
        4 -> { // Tina de madera oscura con la luna reflejada.
            sides(Color(0xFF4A2F1A), Color(0xFF5E3C22))
            drawRect(Color(0xFF4A2F1A), Offset(w * 0.03f, surf - 7 * k), Size(w * 0.94f, 10 * k)); drawRect(Color(0xFF6B4423), Offset(w * 0.03f, surf - 7 * k), Size(w * 0.94f, 3 * k))
            val mx = w * 0.72f + sin(t * 0.8f) * 6 * k
            ellipse(Color(0x8CF3ECDC), mx, surf + 14 * k, 26 * k, 5 * k)
            for (i in 1 until 4) drawRect(Color(0xFFF3ECDC).copy(alpha = 0.3f - i * 0.07f), Offset(mx - (22 - i * 4) * k + sin(t * 2 + i) * 5 * k, surf + (14 + i * 9) * k), Size((44 - i * 8) * k, 2.5f * k))
        }
        5 -> { // Palangana de peltre azul con su borde blanco y despostillado.
            drawRoundRect(Color(0xFF2B4FA0), Offset(0f, surf - 14 * k), Size(w, 20 * k), CornerRadius(10 * k))
            drawRect(Color(0xFFF1E9D8), Offset(4 * k, surf - 14 * k), Size(w - 8 * k, 5 * k))
            for (x in listOf(60f, 300f, 470f)) ellipse(Color(0xFF2B2B33), x * k, surf - 6 * k, 6 * k, 3 * k)
            sides(Color(0xFFE9E4D8), Color(0xFFF6F2EA))
            drawRect(Color(0xFF2B4FA0), Offset(0f, surf + 60 * k), Size(w * 0.05f, 6 * k)); drawRect(Color(0xFF2B4FA0), Offset(w * 0.95f, surf + 60 * k), Size(w * 0.05f, 6 * k))
        }
        6 -> { // Pila de agua llovida: gotas que abren ondas.
            stoneRim()
            for (i in 0 until 7) {
                val p = (t * 1.1f + i * 0.143f + mh(i, 4)) % 1f
                val x = w * (0.1f + mh(i, 9) * 0.8f)
                drawOval(Color(0xFFDCEBF5).copy(alpha = 0.7f * (1 - p)), Offset(x - (3 + p * 22) * k, surf + 6 * k - (1 + p * 5) * k), Size((3 + p * 22) * 2 * k, (1 + p * 5) * 2 * k), style = Stroke(1.5f * k))
            }
        }
        7 -> { // Paila de cobre con un brillo que corre.
            drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFF0A868), Color(0xFFB8692E), Color(0xFF7A3E1A)), surf - 16 * k, surf + 6 * k), Offset(0f, surf - 16 * k), Size(w, 22 * k), CornerRadius(11 * k))
            val sx = ((t * 60 * k) % (w + 200 * k)) - 100 * k
            drawRect(Brush.horizontalGradient(listOf(Color(0x00FFFFFF), Color(0xB3FFF0D2), Color(0x00FFFFFF)), sx - 40 * k, sx + 40 * k), Offset(0f, surf - 15 * k), Size(w, 6 * k))
            sides(Color(0xFF9A5226), Color(0xFFB8692E))
        }
        8 -> { // Vasija maya pintada, con glifos azul maya que brillan.
            drawRoundRect(Color(0xFFC47A4A), Offset(0f, surf - 20 * k), Size(w, 26 * k), CornerRadius(13 * k))
            val gl = 0.55f + 0.45f * sin(t * 1.5f)
            for (i in 0 until 12) {
                val x = (22 + i * 45) * k
                if (i % 2 == 1) drawRect(Color(0xFF7A2E22), Offset(x - 6 * k, surf - 14 * k), Size(12 * k, 12 * k))
                else { drawCircle(Color(0xFF3BA7B5).copy(alpha = gl), 7 * k, Offset(x, surf - 8 * k)); drawCircle(Color(0xFFC47A4A), 3 * k, Offset(x, surf - 8 * k)) }
            }
            sides(Color(0xFFA85E36), Color(0xFFC47A4A))
        }
        else -> { // Tina adornada de fiesta: flores en el borde y la luz de los cohetes en el tinte.
            for (j in 0 until 3) {
                val p = ((t + j * 1.1f) % 3.2f) / 3.2f
                if (p > 0.3f) glowAt(Offset(w * (0.2f + j * 0.3f), surf + 30 * k), 70 * k, listOf(Color(0xFFF2B33D), Color(0xFFE05A8A), Color(0xFF3BA7B5))[j].copy(alpha = 0.35f * (1 - (p - 0.3f) / 0.7f)))
            }
            drawRoundRect(Color(0xFFC8342C), Offset(0f, surf - 14 * k), Size(w, 20 * k), CornerRadius(8 * k))
            val cols = listOf(Color(0xFFF2B33D), Color(0xFF3BA7B5), Color(0xFFE05A8A), Color(0xFF7BB04A))
            var i = 0
            while (i * 30 * k < w) { drawCircle(if (i % 3 == 0) Color(0xFFF6EEDD) else cols[i % 4], 6 * k, Offset((15 + i * 30) * k, surf - 4 * k)); drawCircle(Color(0xFFF2B33D), 2 * k, Offset((15 + i * 30) * k, surf - 4 * k)); i++ }
            sides(Color(0xFF2B4FA0), Color(0xFF3A5BB0))
            for (j in 0 until 6) { drawRect(Color(0xFFF2B33D), Offset(0f, surf + (30 + j * 60) * k), Size(w * 0.05f, 5 * k)); drawRect(Color(0xFFF2B33D), Offset(w * 0.95f, surf + (30 + j * 60) * k), Size(w * 0.05f, 5 * k)) }
        }
    }
}
