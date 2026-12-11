package com.quintanillasoftware.anil.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * Los adornos que se ganan con estrellas y aparecen en el taller. Cada uno se
 * dibuja con código alrededor de un punto [c] y con una unidad [u] (px), así
 * sirve igual de icono en la lista de recompensas que de adorno en la pared.
 */

/** Torogoz (Eumomota superciliosa), el ave nacional: mueve la cola como péndulo. */
fun DrawScope.drawTorogoz(c: Offset, u: Float, now: Long) {
    val t = now / 1000f
    // La cola: varilla larga con dos raquetas al final, de lado a lado.
    val swing = sin(t * 2.2f) * 22f
    rotate(swing, c + Offset(0f, u * 0.6f)) {
        val base = c + Offset(0f, u * 0.6f)
        val end = base + Offset(0f, u * 2.3f)
        drawLine(Color(0xFF2C5F6E), base, end, u * 0.08f)
        drawOval(Color(0xFF3FB6C8), Offset(end.x - u * 0.2f, end.y - u * 0.1f), Size(u * 0.4f, u * 0.55f))
        drawOval(Color(0xFF15252C), Offset(end.x - u * 0.2f, end.y + u * 0.28f), Size(u * 0.4f, u * 0.22f))
    }
    // Cuerpo verde y pecho canela.
    drawOval(Color(0xFF5E9E4A), Offset(c.x - u * 0.45f, c.y - u * 0.55f), Size(u * 0.9f, u * 1.3f))
    drawOval(Color(0xFFC0703A), Offset(c.x - u * 0.28f, c.y - u * 0.15f), Size(u * 0.56f, u * 0.8f))
    drawOval(Color(0xFF3D7A35), Offset(c.x - u * 0.5f, c.y - u * 0.35f), Size(u * 0.35f, u * 0.95f))
    // Cabeza con la ceja turquesa y el antifaz negro.
    val head = c + Offset(u * 0.05f, -u * 0.7f)
    drawCircle(Color(0xFF6BAA50), u * 0.36f, head)
    drawOval(Color(0xFF1B1B1F), Offset(head.x - u * 0.1f, head.y - u * 0.08f), Size(u * 0.38f, u * 0.16f))
    drawOval(Color(0xFF55E0E6), Offset(head.x - u * 0.12f, head.y - u * 0.24f), Size(u * 0.42f, u * 0.1f))
    drawCircle(Color(0xFFE8A33C), u * 0.05f, head + Offset(u * 0.1f, 0f))
    // Pico.
    val beak = Path().apply {
        moveTo(head.x + u * 0.3f, head.y - u * 0.04f); lineTo(head.x + u * 0.62f, head.y + u * 0.06f); lineTo(head.x + u * 0.3f, head.y + u * 0.1f); close()
    }
    drawPath(beak, Color(0xFF2A2A2A))
    // Patitas.
    drawLine(Color(0xFF4A3A2A), c + Offset(-u * 0.1f, u * 0.62f), c + Offset(-u * 0.12f, u * 0.82f), u * 0.06f)
    drawLine(Color(0xFF4A3A2A), c + Offset(u * 0.1f, u * 0.62f), c + Offset(u * 0.12f, u * 0.82f), u * 0.06f)
}

/** Telar de cintura con una tela a medio tejer, rayada de añil. */
fun DrawScope.drawTelar(c: Offset, u: Float, now: Long) {
    val t = now / 1000f
    val sway = sin(t * 0.9f) * 2.5f
    rotate(sway, c - Offset(0f, u * 1.4f)) {
        val top = c.y - u * 1.1f
        val bottom = c.y + u * 1.1f
        val l = c.x - u * 1.0f
        val r = c.x + u * 1.0f
        // Cordones que lo cuelgan.
        drawLine(Workshop.CordLight, Offset(l + u * 0.1f, top), Offset(c.x, c.y - u * 1.5f), u * 0.05f)
        drawLine(Workshop.CordLight, Offset(r - u * 0.1f, top), Offset(c.x, c.y - u * 1.5f), u * 0.05f)
        // Hilos de la urdimbre.
        var x = l + u * 0.1f
        while (x < r - u * 0.05f) { drawLine(Color(0xFFF1E9D8), Offset(x, top), Offset(x, c.y), u * 0.035f); x += u * 0.13f }
        // Lo ya tejido: franjas de añil.
        val stripes = listOf(Indigo.shades[3], Indigo.shades[0], Indigo.shades[2], Indigo.shades[0], Indigo.shades[1], Indigo.shades[3])
        val sh = (bottom - c.y) / stripes.size
        stripes.forEachIndexed { i, col -> drawRect(col, Offset(l + u * 0.05f, c.y + i * sh), Size(r - l - u * 0.1f, sh + 0.5f)) }
        // Lanzadera que va y viene.
        val sx = c.x + sin(t * 1.6f) * u * 0.7f
        drawRoundRect(Color(0xFF8A5A30), Offset(sx - u * 0.25f, c.y - u * 0.12f), Size(u * 0.5f, u * 0.14f), androidx.compose.ui.geometry.CornerRadius(u * 0.07f))
        // Palos de arriba y de abajo.
        drawRect(Color(0xFF6B4423), Offset(l - u * 0.12f, top - u * 0.08f), Size(r - l + u * 0.24f, u * 0.14f))
        drawRect(Color(0xFF6B4423), Offset(l - u * 0.12f, bottom - u * 0.06f), Size(r - l + u * 0.24f, u * 0.14f))
    }
}

/** Flor de izote (la flor nacional) en un cántaro: racimo de campanas blancas. */
fun DrawScope.drawIzote(c: Offset, u: Float, now: Long) {
    val t = now / 1000f
    // Hojas en punta.
    for (k in 0 until 7) {
        val a = -70f + k * 23f + sin(t * 1.1f + k) * 3f
        rotate(a, c + Offset(0f, u * 0.4f)) {
            drawOval(Color(0xFF4F7F3A), Offset(c.x - u * 0.07f, c.y - u * 0.7f), Size(u * 0.14f, u * 1.1f))
        }
    }
    // Tallo.
    val sway = sin(t * 0.8f) * u * 0.08f
    drawLine(Color(0xFF6E8E45), c + Offset(0f, u * 0.2f), c + Offset(sway, -u * 1.6f), u * 0.08f)
    // Racimo de flores (campanitas).
    for (k in 0 until 14) {
        val fy = -u * (0.9f + (k / 2) * 0.13f)
        val fx = (if (k % 2 == 0) -1 else 1) * u * (0.28f - (k / 2) * 0.025f) + sway * (k / 14f)
        val p = c + Offset(fx, fy)
        drawOval(Color(0xFFFBF6E6), Offset(p.x - u * 0.12f, p.y - u * 0.08f), Size(u * 0.24f, u * 0.2f))
        drawOval(Color(0x22806040), Offset(p.x - u * 0.06f, p.y + u * 0.02f), Size(u * 0.12f, u * 0.08f))
    }
    // Cántaro.
    drawOval(Color(0xFFB5653A), Offset(c.x - u * 0.5f, c.y + u * 0.2f), Size(u * 1.0f, u * 0.95f))
    drawRect(Color(0xFF9E5530), Offset(c.x - u * 0.22f, c.y + u * 0.05f), Size(u * 0.44f, u * 0.25f))
    drawOval(Color(0x33FFFFFF), Offset(c.x - u * 0.32f, c.y + u * 0.35f), Size(u * 0.18f, u * 0.4f))
}

/** Marimba de tecla de madera: cada tanto una tecla se enciende, como si sonara. */
fun DrawScope.drawMarimba(c: Offset, u: Float, now: Long) {
    val t = now / 1000f
    val keys = 9
    val wTot = u * 2.6f
    val l = c.x - wTot / 2
    // Patas y marco.
    drawLine(Color(0xFF4A2D1B), Offset(l + u * 0.1f, c.y), Offset(l + u * 0.1f, c.y + u * 1.0f), u * 0.1f)
    drawLine(Color(0xFF4A2D1B), Offset(l + wTot - u * 0.1f, c.y), Offset(l + wTot - u * 0.1f, c.y + u * 1.0f), u * 0.1f)
    drawRect(Color(0xFF5C3A24), Offset(l, c.y - u * 0.05f), Size(wTot, u * 0.12f))
    val kw = wTot / keys
    val playing = ((t * 3f).toInt() * 7 + 3) % keys
    for (k in 0 until keys) {
        val kh = u * (0.9f - k * 0.06f)
        val x = l + k * kw
        // Resonadores (tubos) debajo.
        drawRect(Color(0xFF3A2214), Offset(x + kw * 0.3f, c.y + u * 0.08f), Size(kw * 0.4f, kh * 0.7f))
        // Tecla.
        val glow = if (k == playing) (1f - (t * 3f % 1f)) else 0f
        drawRect(androidx.compose.ui.graphics.lerp(Color(0xFFC8955A), Color(0xFFFFE2A8), glow), Offset(x + kw * 0.06f, c.y - kh * 0.5f), Size(kw * 0.88f, kh * 0.5f))
        if (glow > 0f) drawCircle(Workshop.Gold.copy(alpha = 0.35f * glow), kw * 0.8f, Offset(x + kw / 2, c.y - kh * 0.25f))
    }
    // Baquetas.
    val bx = l + (playing + 0.5f) * kw
    drawLine(Color(0xFF6B4423), Offset(bx + u * 0.3f, c.y - u * 0.9f), Offset(bx, c.y - u * 0.55f), u * 0.05f)
    drawCircle(Color(0xFF2A2A2A), u * 0.08f, Offset(bx, c.y - u * 0.55f))
}

/** Manojo de jiquilite amarrado: el icono de las pistas de reserva. */
fun DrawScope.drawJiquiliteBundle(c: Offset, u: Float, now: Long) {
    val t = now / 1000f
    for (k in 0 until 9) {
        val a = -40f + k * 10f + sin(t * 1.4f + k) * 3f
        rotate(a, c + Offset(0f, u * 0.6f)) {
            drawLine(Color(0xFF3F6B2E), c + Offset(0f, u * 0.6f), c + Offset(0f, -u * 0.9f), u * 0.05f)
            for (j in 0 until 4) {
                val y = c.y - u * (0.1f + j * 0.22f)
                drawOval(if ((k + j) % 2 == 0) Color(0xFF58994A) else Color(0xFF3F7A33), Offset(c.x - u * 0.16f, y - u * 0.05f), Size(u * 0.14f, u * 0.09f))
                drawOval(if ((k + j) % 2 == 0) Color(0xFF3F7A33) else Color(0xFF58994A), Offset(c.x + u * 0.02f, y - u * 0.05f), Size(u * 0.14f, u * 0.09f))
            }
        }
    }
    // Amarre.
    drawRect(Workshop.CordLight, Offset(c.x - u * 0.2f, c.y + u * 0.3f), Size(u * 0.4f, u * 0.12f))
    drawLine(Workshop.CordLight, c + Offset(0f, u * 0.36f), c + Offset(u * 0.25f, u * 0.7f), u * 0.05f, cap = StrokeCap.Round)
}

/** Dibuja el adorno [i] del taller (ver Rewards.DECOR_COUNT). */
fun DrawScope.drawDecor(i: Int, c: Offset, u: Float, now: Long) = when (i) {
    0 -> drawTorogoz(c, u, now)
    1 -> drawTelar(c, u, now)
    2 -> drawIzote(c, u, now)
    else -> drawMarimba(c, u, now)
}

/** Estrella de cinco puntas (para el mapa y la barra de recompensas). */
fun DrawScope.drawStar(c: Offset, r: Float, color: Color, outline: Boolean = false) {
    val p = Path()
    for (k in 0 until 10) {
        val rr = if (k % 2 == 0) r else r * 0.45f
        val a = -PI / 2 + k * PI / 5
        val x = c.x + (cos(a) * rr).toFloat()
        val y = c.y + (sin(a) * rr).toFloat()
        if (k == 0) p.moveTo(x, y) else p.lineTo(x, y)
    }
    p.close()
    if (outline) drawPath(p, color, style = Stroke(r * 0.18f)) else drawPath(p, color)
}

/** Fardo de tela amarrado: la recompensa en el mapa. */
fun DrawScope.drawBundle(c: Offset, u: Float, color: Color, knot: Color) {
    val body = Path().apply {
        moveTo(c.x - u * 0.8f, c.y - u * 0.2f)
        quadraticTo(c.x - u * 0.9f, c.y + u * 0.8f, c.x, c.y + u * 0.8f)
        quadraticTo(c.x + u * 0.9f, c.y + u * 0.8f, c.x + u * 0.8f, c.y - u * 0.2f)
        quadraticTo(c.x, c.y - u * 0.45f, c.x - u * 0.8f, c.y - u * 0.2f)
        close()
    }
    drawPath(body, color)
    // Orejas del nudo.
    drawOval(color, Offset(c.x - u * 0.55f, c.y - u * 0.75f), Size(u * 0.5f, u * 0.6f))
    drawOval(color, Offset(c.x + u * 0.05f, c.y - u * 0.75f), Size(u * 0.5f, u * 0.6f))
    drawCircle(knot, u * 0.17f, Offset(c.x, c.y - u * 0.3f))
    // Franja del amarre (blanca, como el teñido real).
    drawRect(Color.White.copy(alpha = 0.55f), Offset(c.x - u * 0.75f, c.y + u * 0.25f), Size(u * 1.5f, u * 0.12f))
    drawPath(body, Color(0x33000000), style = Stroke(u * 0.06f))
}
