package com.quintanillasoftware.anil.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/*
 * v0.8.0: los lugares nuevos del mapa, del nivel 151 al 300 (una página de 30
 * niveles cada uno). Del 31 al 150 siguen los de antes. Después del 300 se
 * repiten de la noche de volcanes a las fiestas.
 *
 *  5 · El tiangue del pueblo      (151–180)
 *  6 · El invierno: lluvias        (181–210)
 *  7 · Los cafetales de la neblina (211–240)
 *  8 · Joya de Cerén: azul maya    (241–270)
 *  9 · Las fiestas patronales      (271–300)
 */

/** Lugar (tema) de una página: 0–9 hasta el nivel 300; luego se repiten 4–9. */
fun themeOf(page: Int): Int = if (page < 10) page.coerceAtLeast(0) else 4 + (page - 10) % 6

internal fun mh(i: Int, salt: Int): Float {
    var x = i * 374761393 + salt * 668265263
    x = (x xor (x ushr 13)) * 1274126177
    return ((x xor (x ushr 16)) and 0xFFFFFF) / 16777216f
}

private val PapelColors = listOf(Color(0xFFE05A8A), Color(0xFF3BA7B5), Color(0xFFF2B33D), Color(0xFF7BB04A), Color(0xFF2B4FA0), Color(0xFFC8342C))
private val Turquesa = Color(0xFF3BA7B5)

internal fun DrawScope.glowAt(c: Offset, r: Float, color: Color) {
    if (r <= 0f) return
    drawCircle(Brush.radialGradient(listOf(color, Color.Transparent), c, r), r, c)
}

internal fun DrawScope.ellipse(color: Color, cx: Float, cy: Float, rx: Float, ry: Float) =
    drawOval(color, Offset(cx - rx, cy - ry), Size(rx * 2, ry * 2))

/** Tira de papel picado (o banderines) de lado a lado, colgando en curva. */
internal fun DrawScope.papelPicado(y0: Float, sag: Float, n: Int, s: Float, t: Float, salt: Int, flags: Boolean) {
    val w = size.width
    val p = Path().apply { moveTo(0f, y0); quadraticTo(w / 2, y0 + sag * 2, w, y0) }
    drawPath(p, Color(0x99503C28), style = Stroke(1.2f * s))
    for (i in 0 until n) {
        val f = (i + 0.5f) / n
        val x = f * w
        val y = y0 + sag * 4 * f * (1 - f)
        rotate(sin(t * 2.4f + i * 0.7f + salt) * 10f, Offset(x, y)) {
            val c = PapelColors[(i + salt) % PapelColors.size]
            if (flags) {
                drawPath(Path().apply { moveTo(x - 9 * s, y); lineTo(x + 9 * s, y); lineTo(x, y + 18 * s); close() }, c)
            } else {
                drawPath(Path().apply {
                    moveTo(x - 15 * s, y); lineTo(x + 15 * s, y); lineTo(x + 15 * s, y + 28 * s); lineTo(x + 8 * s, y + 23 * s)
                    lineTo(x, y + 30 * s); lineTo(x - 8 * s, y + 23 * s); lineTo(x - 15 * s, y + 28 * s); close()
                }, c)
                drawCircle(Color(0x8CFFFFFF), 4 * s, Offset(x, y + 11 * s))
            }
        }
    }
}

/** Torogoz pequeño que vuela con su cola de péndulo. */
internal fun DrawScope.flyingTorogoz(c: Offset, s: Float, t: Float, k: Int) {
    val flap = abs(sin(t * 8f + k))
    rotate(sin(t * 3f + k) * 28f, c) {
        drawLine(Color(0xFF2B6E8C), c + Offset(0f, 4 * s), c + Offset(0f, 30 * s), 2 * s)
        ellipse(Color(0xFF1F4C70), c.x, c.y + 32 * s, 4 * s, 6 * s)
    }
    ellipse(Color(0xFF3F9A6A), c.x, c.y, 9 * s, 6 * s)
    ellipse(Color(0xFFD9773A), c.x + 2 * s, c.y + 3 * s, 6 * s, 3 * s)
    drawCircle(Color(0xFF2B6E8C), 4 * s, c + Offset(8 * s, -3 * s))
    ellipse(Color(0xFF2F7A50), c.x - 2 * s, c.y - 4 * s - flap * 6 * s, 8 * s, 3 * s)
}

/**
 * Decorado de una fila [k] del mapa para los lugares nuevos (tema 5–9), del
 * lado contrario a la cinta. [step] = alto de una fila.
 */
internal fun DrawScope.drawMapSideNew(th: Int, k: Int, x: Float, y: Float, left: Boolean, t: Float, u: Float, step: Float) {
    val s = 0.76f * u
    val w = size.width
    when (th) {
        5 -> { // El tiangue: puesto con toldo, telas de añil y comal con pupusas.
            val pw = 104 * s
            drawRect(Color(0xFF7A4A2A), Offset(x - pw / 2 + 4 * s, y - 40 * s), Size(4 * s, 70 * s))
            drawRect(Color(0xFF7A4A2A), Offset(x + pw / 2 - 8 * s, y - 40 * s), Size(4 * s, 70 * s))
            drawRect(Color(0xFF8A5A30), Offset(x - pw / 2, y + 4 * s), Size(pw, 26 * s))
            for (j in 0 until 4) {
                val cx = x - pw / 2 + 6 * s + j * 24 * s
                val ty = y - 8 * s - (j % 2) * 4 * s
                drawRect(Indigo.shades[3 - j % 3], Offset(cx, ty), Size(22 * s, 14 * s + (j % 2) * 4 * s))
                drawRect(Indigo.shades[0], Offset(cx, ty + 6 * s), Size(22 * s, 2 * s))
            }
            val sway = sin(t * 1.8f + k) * 3 * s
            val stripes = listOf(Color(0xFFC8342C), Color(0xFFF1E9D8), Color(0xFF2B4FA0), Color(0xFFF1E9D8))
            val sw = (pw + 12 * s) / 7
            for (j in 0 until 7) {
                val xa = x - pw / 2 - 6 * s + j * sw
                drawPath(Path().apply {
                    moveTo(xa, y - 46 * s); lineTo(xa + sw, y - 46 * s); lineTo(xa + sw + sway, y - 30 * s)
                    quadraticTo(xa + sw / 2 + sway, y - 22 * s, xa + sway, y - 30 * s); close()
                }, stripes[j % 4])
            }
            if (k % 2 == 0) {
                val cx = x + (if (left) 30 else -30) * s
                val cy = y + 46 * s
                ellipse(Color(0xFF3B2E20), cx, cy, 24 * s, 7 * s)
                for (j in 0 until 3) ellipse(Color(0xFFF0D9A0), cx - 12 * s + j * 12 * s, cy - 2 * s, 6 * s, 2.6f * s)
                ellipse(Color(0xFFFF8C32).copy(alpha = 0.6f + 0.4f * sin(t * 12 + k)), cx, cy + 8 * s, 16 * s, 3 * s)
                for (j in 0 until 4) {
                    val p = (t * 0.45f + j * 0.25f) % 1f
                    drawCircle(Color.White.copy(alpha = 0.45f * (1 - p)), (4 + p * 7) * s, Offset(cx - 8 * s + j * 5 * s + sin(t * 2 + j) * 6 * s, cy - 8 * s - p * 46 * s))
                }
            }
            if (k % 3 == 0) papelPicado(y - step * 0.55f, 15 * s, 12, s, t, k, flags = false)
        }
        6 -> { // Las lluvias: jiquilite que rebrota, charco con ondas, lluvia y relámpago.
            val grow = 0.75f + 0.25f * (0.5f + 0.5f * sin(t * 0.6f + k))
            for (j in 0 until 9) {
                rotate(-70f + j * 17f + sin(t * 3f + k + j * 0.5f) * 4f, Offset(x, y)) {
                    ellipse(if (j % 2 == 0) Color(0xFF2F7040) else Color(0xFF4E9A50), x, y - 30 * s * grow, 6 * s, 21 * s * grow)
                }
            }
            val px = x + (if (left) 42 else -42) * s
            val py = y + 42 * s
            ellipse(Color(0x80284658), px, py, 34 * s, 10 * s)
            for (j in 0 until 3) {
                val p = (t * 0.9f + j * 0.33f + mh(k, j)) % 1f
                drawOval(Color(0xFFDCEBF5).copy(alpha = 0.7f * (1 - p)), Offset(px - 14 * s + j * 14 * s - (2 + p * 12) * s, py - (1 + p * 4) * s), Size((2 + p * 12) * 2 * s, (1 + p * 4) * 2 * s), style = Stroke(1.3f * s))
            }
            // Lluvia en esta franja del mapa.
            for (i in 0 until 16) {
                val rx = (mh(k * 16 + i, 50) * (w + 200 * s) + t * 120 * s) % (w + 200 * s) - 100 * s
                val ry = y - step / 2 + (mh(k * 16 + i, 51) * step + t * 900 * s) % step
                drawLine(Color(0x8CD2E4F0), Offset(rx, ry), Offset(rx - 7 * s, ry + 22 * s), 1.4f * s)
            }
            val ph = t % 7f
            if (ph < 0.25f) drawRect(Color(0xFFE6F0FF).copy(alpha = 0.35f * (1 - ph / 0.25f)), Offset(0f, y - step / 2), Size(w, step + 1f))
        }
        7 -> { // Los cafetales: cafeto con grano rojo, flor que abre, torogoz y neblina.
            val sw = sin(t * 1.2f + k) * 2 * s
            drawRect(Color(0xFF5A4030), Offset(x - 2 * s, y - 6 * s), Size(4 * s, 30 * s))
            val leaves = listOf(-22f to -10f, 22f to -10f, -14f to -30f, 14f to -30f, 0f to -46f, -28f to 8f, 28f to 8f, 0f to -14f)
            leaves.forEachIndexed { i, (dx, dy) ->
                rotate(i * 23f, Offset(x + dx * s + sw, y + dy * s)) {
                    ellipse(if (i % 2 == 0) Color(0xFF3F8457) else Color(0xFF2F6A44), x + dx * s + sw, y + dy * s, 17 * s, 11 * s)
                }
            }
            for (j in 0 until 9) drawCircle(if (j % 3 == 0) Color(0xFF8E1F1F) else Color(0xFFC8342C), 3.4f * s, Offset(x - 24 * s + mh(k, j + 20) * 48 * s + sw, y - 40 * s + mh(k, j + 30) * 50 * s))
            val op = 0.5f + 0.5f * sin(t * 0.8f + k)
            for (j in 0 until 5) {
                val a = j * 2 * PI.toFloat() / 5 + t * 0.2f
                drawCircle(Color(0xE6FFFFFF), (2.2f * op + 1) * s, Offset(x + 20 * s + cos(a) * 5 * s * op, y - 40 * s + sin(a) * 5 * s * op))
            }
            if (((k % 3) + 3) % 3 == 1) flyingTorogoz(Offset(x + sin(t * 0.5f + k) * 60 * s, y - 70 * s + cos(t * 0.9f + k) * 12 * s), s, t, k)
            if (k % 2 == 0) {
                val mx = ((t * (10 + k % 4 * 4) * s + mh(k, 7) * w) % (w + 400 * s)) - 200 * s
                drawOval(Brush.verticalGradient(listOf(Color(0x00FFFFFF), Color(0x47FFFFFF), Color(0x00FFFFFF)), y - 40 * s, y + 40 * s), Offset(mx - 260 * s, y - 40 * s), Size(520 * s, 80 * s))
            }
        }
        8 -> { // Joya de Cerén: casa de bajareque o estela con glifo azul maya, copal, milpa y ceniza.
            if (k % 2 == 0) {
                drawRect(Color(0xFFB97E52), Offset(x - 40 * s, y - 20 * s), Size(80 * s, 46 * s))
                drawRect(Color(0xFF5A3A26), Offset(x - 10 * s, y + 2 * s), Size(20 * s, 24 * s))
                drawPath(Path().apply { moveTo(x - 56 * s, y - 16 * s); lineTo(x, y - 62 * s); lineTo(x + 56 * s, y - 16 * s); close() }, Color(0xFFC9A25C))
                for (j in 0 until 9) drawLine(Color(0x99785A28), Offset(x - 48 * s + j * 12 * s, y - 20 * s), Offset(x - 22 * s + j * 5 * s, y - 50 * s), 1f * s)
                drawRect(Turquesa.copy(alpha = 0.55f + 0.45f * sin(t * 2 + k)), Offset(x - 40 * s, y - 12 * s), Size(80 * s, 6 * s))
            } else {
                drawRoundRect(Color(0xFF8C7A62), Offset(x - 24 * s, y - 52 * s), Size(48 * s, 84 * s), androidx.compose.ui.geometry.CornerRadius(10 * s))
                drawRoundRect(Color(0xFF6E5E48), Offset(x - 18 * s, y - 44 * s), Size(36 * s, 68 * s), androidx.compose.ui.geometry.CornerRadius(7 * s))
                val g = 0.35f + 0.65f * max(0f, sin(t * 1.5f + k))
                glowAt(Offset(x, y - 10 * s), 34 * s, Color(0xFF3BBECD).copy(alpha = 0.35f * g))
                val ink = Color(0xFF50C8D7).copy(alpha = 0.5f + 0.5f * g)
                drawCircle(ink, 10 * s, Offset(x, y - 18 * s), style = Stroke(3 * s))
                drawLine(ink, Offset(x - 10 * s, y + 2 * s), Offset(x + 10 * s, y + 2 * s), 3 * s)
                drawLine(ink, Offset(x - 6 * s, y + 10 * s), Offset(x + 6 * s, y + 10 * s), 3 * s)
                drawCircle(ink, 3 * s, Offset(x, y - 18 * s))
                val ix = x + (if (left) 36 else -36) * s
                val iy = y + 30 * s
                drawPath(Path().apply { moveTo(ix - 9 * s, iy - 12 * s); lineTo(ix + 9 * s, iy - 12 * s); lineTo(ix + 6 * s, iy + 4 * s); lineTo(ix - 6 * s, iy + 4 * s); close() }, Color(0xFF7A4028))
                for (j in 0 until 5) {
                    val p = (t * 0.25f + j * 0.2f) % 1f
                    drawCircle(Color(0xFFF0EBE1).copy(alpha = 0.4f * (1 - p)), (3 + p * 9) * s, Offset(ix + sin(p * 6 + t) * 10 * s * p, iy - 16 * s - p * 70 * s))
                }
            }
            for (j in 0 until 3) {
                val mx = x + (if (left) -1 else 1) * (52 + j * 9) * s
                rotate(sin(t * 1.6f + j + k) * 4.5f, Offset(mx, y + 34 * s)) {
                    drawLine(Color(0xFF6F8A3A), Offset(mx, y + 34 * s), Offset(mx, y - 26 * s), 2.5f * s)
                    ellipse(Color(0xFF7FA048), mx - 7 * s, y + 4 * s, 9 * s, 2.5f * s)
                    ellipse(Color(0xFF7FA048), mx + 7 * s, y - 8 * s, 9 * s, 2.5f * s)
                    ellipse(Color(0xFFE8C25A), mx + 3 * s, y + 10 * s, 3 * s, 7 * s)
                }
            }
            for (i in 0 until 6) {
                val ax = mh(k * 6 + i, 60) * w + sin(t + i) * 12 * s
                val ay = y - step / 2 + (mh(k * 6 + i, 61) * step + t * 25 * s) % step
                drawCircle(Color(0x59E6DCCD), 1.6f * s, Offset(ax, ay))
            }
        }
        else -> { // Las fiestas patronales: casita con farolitos, cohetes, banderines y torito pinto.
            drawRect(Color(0xFF3A1E52), Offset(x - 38 * s, y - 18 * s), Size(76 * s, 52 * s))
            drawPath(Path().apply { moveTo(x - 46 * s, y - 16 * s); lineTo(x, y - 46 * s); lineTo(x + 46 * s, y - 16 * s); close() }, Color(0xFF8E3A3A))
            val lit = 0.6f + 0.4f * sin(t * 5 + k)
            drawRect(Color(0xFFFFD26E).copy(alpha = lit), Offset(x - 26 * s, y - 4 * s), Size(14 * s, 14 * s))
            drawRect(Color(0xFFFFD26E).copy(alpha = lit), Offset(x + 12 * s, y - 4 * s), Size(14 * s, 14 * s))
            val farol = listOf(Color(0xFFE05A8A), Color(0xFFF2B33D), Color(0xFF3BA7B5))
            for (j in 0 until 3) {
                val lx = x - 30 * s + j * 30 * s
                val ly = y - 62 * s + sin(t * 2 + j + k) * 3 * s
                glowAt(Offset(lx, ly), 14 * s, Color(0xFFFFB45A).copy(alpha = 0.5f * lit))
                drawRoundRect(farol[j], Offset(lx - 6 * s, ly - 8 * s), Size(12 * s, 16 * s), androidx.compose.ui.geometry.CornerRadius(5 * s))
            }
            // Estrellas.
            for (j in 0 until 4) {
                val tw = 0.5f + 0.5f * sin(t * 2 + j + k)
                drawCircle(Color.White.copy(alpha = 0.2f + 0.4f * tw), (1 + tw) * s, Offset(w * mh(k * 4 + j, 77), y + (mh(k * 4 + j, 78) - 0.5f) * step))
            }
            // Un cohete que sube y estalla.
            if (k % 2 == 0) {
                val per = 3.2f
                val p = ((t + mh(k, 5) * per) % per) / per
                val cx = w * (0.15f + 0.7f * mh(k, 6))
                val cy = y - step * 0.3f
                if (p < 0.3f) {
                    drawCircle(Color(0xFFFFE3A0), 2.5f * s, Offset(cx, y + step * 0.5f - (y + step * 0.5f - cy) * (p / 0.3f)))
                } else {
                    val q = (p - 0.3f) / 0.7f
                    val r = (20 + q * 70) * s
                    glowAt(Offset(cx, cy), 60 * s * (1 - q), Color(0xFFFFDC96).copy(alpha = 0.3f * (1 - q)))
                    for (i in 0 until 18) {
                        val a = i * 2 * PI.toFloat() / 18
                        drawCircle(PapelColors[(i + k) % PapelColors.size].copy(alpha = 1 - q), 2.8f * s * (1 - q * 0.5f), Offset(cx + cos(a) * r, cy + sin(a) * r + q * q * 40 * s))
                    }
                }
            }
            if (k % 3 == 1) papelPicado(y - step * 0.5f, 18 * s, 16, s, t, k, flags = true)
            // El torito pinto cruza echando chispas.
            if (k % 4 == 3) {
                val per = 9f
                val p = ((t + mh(k, 3) * per) % per) / per
                val tx = -60 * s + (w + 120 * s) * p
                val ty = y + 50 * s
                drawCampesino(Offset(tx, ty), 1.25f * s, 1f, t * 8f, t * 3f, Task.CARRY_CLOTH, k % 3)
                drawRoundRect(Color(0xFF7A2E2E), Offset(tx - 24 * s, ty - 66 * s), Size(44 * s, 16 * s), androidx.compose.ui.geometry.CornerRadius(6 * s))
                drawCircle(Color(0xFF7A2E2E), 7 * s, Offset(tx + 24 * s, ty - 62 * s))
                drawLine(Color(0xFFF1E9D8), Offset(tx + 26 * s, ty - 68 * s), Offset(tx + 32 * s, ty - 74 * s), 2 * s)
                for (i in 0 until 3) drawCircle(Color(0xFFF1E9D8), 3 * s, Offset(tx - 14 * s + i * 12 * s, ty - 58 * s))
                for (i in 0 until 12) {
                    val a = t * 6 + i * 0.9f
                    val rr = (8 + (i * 7 % 11) + ((t * 3 + i) % 1f) * 10) * s
                    drawCircle(if (i % 2 == 0) Color(0xFFFF8A3D) else Color(0xFFFFD66E), 1.8f * s, Offset(tx + cos(a) * rr, ty - 76 * s + sin(a) * rr * 0.7f))
                }
            }
        }
    }
}

/** Colores de fondo (abajo, arriba) de los lugares nuevos. */
internal fun newLook(th: Int): Pair<Color, Color> = when (th) {
    5 -> Color(0xFFD9822B) to Color(0xFFF5C95E)
    6 -> Color(0xFF3C5A57) to Color(0xFF7D9893)
    7 -> Color(0xFF5F6B84) to Color(0xFFB5B3CF)
    8 -> Color(0xFF7E3F27) to Color(0xFFCF8656)
    else -> Color(0xFF25103C) to Color(0xFF57296B)
}

/** Qué hace la gente en cada lugar nuevo: (trabajo junto al decorado o null, carga al caminar). */
internal fun newTasks(th: Int): Pair<Task?, Task> = when (th) {
    5 -> null to Task.CARRY_CLOTH
    6 -> Task.CUT to Task.CARRY_LEAVES
    7 -> Task.HANG to Task.CARRY_LEAVES
    8 -> Task.HANG to Task.CARRY_JAR
    else -> null to Task.LANTERN
}

@Suppress("unused")
private val keepStrokeCap = StrokeCap.Round
