package com.quintanillasoftware.anil.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Lo que hace cada campesino del obraje. */
enum class Task {
    /** Camina con un manojo de jiquilite a la espalda. */
    CARRY_LEAVES,
    /** Agachado, corta jiquilite con el corvo. */
    CUT,
    /** Bate la pila con una paleta (el "bateo" que oxida el añil). */
    STIR,
    /** Camina con un cántaro al hombro. */
    CARRY_JAR,
    /** Enjuaga una tela en el río: la sube y la baja. */
    RINSE,
    /** Camina con una tela teñida al hombro. */
    CARRY_CLOTH,
    /** Cuelga una tela en el tendedero, con los brazos arriba. */
    HANG,
    /** Camina de noche con un farol. */
    LANTERN,
}

private val Skin = listOf(Color(0xFFA86B45), Color(0xFF8E5A3A), Color(0xFFC08458))
private val Shirt = listOf(Color(0xFFF3ECDC), Color(0xFFE8D9B8), Color(0xFF93B6DE), Color(0xFFF3ECDC))
private val Straw = Color(0xFFD9B66A)
private val StrawDark = Color(0xFFB08C45)
private val Pants = Color(0xFF223A80)

/**
 * Un campesino de sombrero de palma, camisa de manta y pantalón teñido de
 * añil. [feet] = punto de los pies; [u] = unidad (la figura mide ~32u);
 * [facing] = 1 mira a la derecha, -1 a la izquierda; [walk] = fase del paso
 * (radianes, 0 si está quieto); [act] = fase de su tarea (radianes).
 * [who] varía piel y camisa; [skirt] dibuja falda (tintorera).
 */
fun DrawScope.drawCampesino(feet: Offset, u: Float, facing: Float, walk: Float, act: Float, task: Task, who: Int = 0, skirt: Boolean = false) {
    val skin = Skin[who % Skin.size]
    val shirt = Shirt[who % Shirt.size]
    val bend = when (task) {
        Task.CUT -> 28f + 8f * sin(act)
        Task.RINSE -> 32f + 6f * sin(act)
        Task.STIR -> 8f + 4f * sin(act)
        else -> 0f
    }
    val bob = if (walk != 0f) abs(sin(walk)) * 1.2f * u else 0f
    // Sombra.
    drawOval(Color(0x33000000), Offset(feet.x - 7 * u, feet.y - 1.5f * u), Size(14 * u, 3 * u))
    scale(facing, 1f, feet) {
        val hip = Offset(feet.x, feet.y - 11 * u - bob)
        // Piernas (se mueven al caminar).
        val sw = if (walk != 0f) sin(walk) * 26f else 0f
        if (skirt) {
            val sk = Path().apply {
                moveTo(hip.x - 3.5f * u, hip.y - 2 * u); lineTo(hip.x + 3.5f * u, hip.y - 2 * u)
                lineTo(hip.x + 5.5f * u + sw * 0.05f * u, feet.y - 3 * u); lineTo(hip.x - 5.5f * u + sw * 0.05f * u, feet.y - 3 * u); close()
            }
            drawLine(skin, Offset(hip.x - 2 * u, feet.y - 3.5f * u), Offset(hip.x - 2 * u + sw * 0.06f * u, feet.y), 1.8f * u, cap = StrokeCap.Round)
            drawLine(skin, Offset(hip.x + 2 * u, feet.y - 3.5f * u), Offset(hip.x + 2 * u - sw * 0.06f * u, feet.y), 1.8f * u, cap = StrokeCap.Round)
            drawPath(sk, Color(0xFF4D72B9))
            drawLine(Color(0xFFF3ECDC), Offset(hip.x - 5 * u, feet.y - 5 * u), Offset(hip.x + 5 * u, feet.y - 5 * u), 1.2f * u)
        } else {
            for (side in listOf(-1f, 1f)) {
                rotate(sw * side, hip) {
                    drawLine(Pants, hip, Offset(hip.x, feet.y - 1.2f * u), 2.8f * u, cap = StrokeCap.Round)
                    drawLine(Color(0xFF4A3A2A), Offset(hip.x, feet.y - 0.6f * u), Offset(hip.x + 2.2f * u, feet.y - 0.6f * u), 1.6f * u, cap = StrokeCap.Round)
                }
            }
        }
        rotate(bend, hip) {
            val neck = Offset(hip.x, hip.y - 10 * u)
            val shoulder = Offset(hip.x, hip.y - 8.5f * u)
            // Brazo de atrás.
            val armSwing = if (walk != 0f) -sin(walk) * 30f else 0f
            fun arm(angle: Float, len: Float = 8f, back: Boolean = false): Offset {
                val a = Math.toRadians((90 + angle).toDouble())
                val hand = Offset(shoulder.x + (cos(a) * len * u).toFloat(), shoulder.y + (sin(a) * len * u).toFloat())
                drawLine(if (back) shirt.copy(alpha = 0.85f) else shirt, shoulder, hand, 2.4f * u, cap = StrokeCap.Round)
                drawCircle(skin, 1.2f * u, hand)
                return hand
            }
            // Carga a la espalda (detrás del cuerpo).
            when (task) {
                Task.CARRY_LEAVES -> {
                    for (k in 0 until 7) {
                        val a = -150f + k * 14f
                        rotate(a, Offset(shoulder.x - 3 * u, shoulder.y + 2 * u)) {
                            drawOval(if (k % 2 == 0) Color(0xFF3F7A33) else Color(0xFF58994A), Offset(shoulder.x - 4 * u, shoulder.y + 2 * u - 9 * u), Size(2.4f * u, 9 * u))
                        }
                    }
                }
                else -> {}
            }
            when (task) {
                Task.CUT -> arm(70f + 50f * sin(act), back = true)
                Task.STIR, Task.RINSE -> arm(60f + 20f * sin(act), back = true)
                Task.HANG -> arm(-150f + 10f * sin(act), back = true)
                else -> arm(armSwing, back = true)
            }
            // Cuerpo: camisa de manta.
            drawRoundRect(shirt, Offset(hip.x - 3.6f * u, neck.y), Size(7.2f * u, 10.5f * u), CornerRadius(2.5f * u))
            drawLine(Color(0x22000000), Offset(hip.x, neck.y + 1 * u), Offset(hip.x, hip.y), 0.6f * u)
            // Cabeza.
            val head = Offset(neck.x + 0.6f * u, neck.y - 3.4f * u)
            drawCircle(skin, 3.4f * u, head)
            drawCircle(Color(0xFF2A1A10), 0.45f * u, head + Offset(1.6f * u, -0.2f * u))
            // Sombrero de palma: ala ancha y copa con cinta.
            drawOval(StrawDark, Offset(head.x - 7.5f * u, head.y - 2.6f * u), Size(15 * u, 3.4f * u))
            drawOval(Straw, Offset(head.x - 7.2f * u, head.y - 3.0f * u), Size(14.4f * u, 3.0f * u))
            drawRoundRect(Straw, Offset(head.x - 3.6f * u, head.y - 6.6f * u), Size(7.2f * u, 4.4f * u), CornerRadius(2.4f * u))
            drawRect(Color(0xFF6B4423), Offset(head.x - 3.6f * u, head.y - 3.6f * u), Size(7.2f * u, 1.1f * u))
            // Brazo de adelante con su herramienta.
            when (task) {
                Task.CUT -> {
                    val h = arm(40f + 60f * sin(act))
                    val a = 40f + 60f * sin(act)
                    rotate(a - 20f, h) { drawLine(Color(0xFFC9CED6), h, h + Offset(7 * u, 0f), 1.2f * u, cap = StrokeCap.Round) }
                }
                Task.STIR -> {
                    val h = arm(35f + 25f * sin(act))
                    val tip = h + Offset((10 + 3 * cos(act)) * u, (10 + 3 * sin(act)) * u)
                    drawLine(Color(0xFF8A5A30), h - Offset(2 * u, 4 * u), tip, 1.4f * u, cap = StrokeCap.Round)
                    drawOval(Color(0xFF8A5A30), Offset(tip.x - 1.5f * u, tip.y - 1 * u), Size(3 * u, 5 * u))
                }
                Task.RINSE -> {
                    val h = arm(45f + 25f * sin(act))
                    val cl = Path().apply {
                        moveTo(h.x - 1.5f * u, h.y); lineTo(h.x + 1.5f * u, h.y)
                        quadraticTo(h.x + 3 * u + sin(act * 2) * u, h.y + 6 * u, h.x + 2 * u, h.y + 10 * u + 2 * sin(act) * u)
                        lineTo(h.x - 2 * u, h.y + 10 * u + 2 * sin(act) * u); close()
                    }
                    drawPath(cl, Indigo.shades[2])
                }
                Task.CARRY_JAR -> {
                    val h = arm(-150f)
                    drawOval(Color(0xFFB5653A), Offset(h.x - 3.5f * u, h.y - 6.5f * u), Size(7 * u, 6.5f * u))
                    drawRect(Color(0xFF9E5530), Offset(h.x - 1.4f * u, h.y - 8 * u), Size(2.8f * u, 2 * u))
                }
                Task.CARRY_CLOTH -> {
                    arm(armSwing * 0.3f + 20f)
                    drawRect(Indigo.shades[3], Offset(shoulder.x - 4.5f * u, shoulder.y - 1.2f * u), Size(9 * u, 2.4f * u))
                    drawRect(Indigo.shades[3], Offset(shoulder.x - 4.5f * u, shoulder.y - 1 * u), Size(2.4f * u, 8 * u + sin(walk) * u))
                    drawRect(Indigo.shades[0], Offset(shoulder.x - 4.5f * u, shoulder.y + 3 * u), Size(2.4f * u, 1.2f * u))
                }
                Task.HANG -> {
                    val h = arm(-170f + 10f * sin(act + 1f))
                    drawRect(Indigo.shades[2], Offset(h.x - 3 * u, h.y), Size(6 * u, 8 * u + sin(act) * u))
                }
                Task.LANTERN -> {
                    val h = arm(armSwing * 0.4f + 35f, 7f)
                    val lp = h + Offset(0f, 3.5f * u)
                    drawLine(Color(0xFF4A3A2A), h, lp - Offset(0f, 1.5f * u), 0.6f * u)
                    val fl = 0.8f + 0.2f * sin(act * 3)
                    drawCircle(Brush.radialGradient(listOf(Color(0x99FFD27A), Color.Transparent), lp, 14 * u * fl), 14 * u * fl, lp)
                    drawRoundRect(Color(0xFFFFE08A), Offset(lp.x - 1.6f * u, lp.y - 2 * u), Size(3.2f * u, 4 * u), CornerRadius(0.8f * u))
                    drawRoundRect(Color(0xFF4A3A2A), Offset(lp.x - 1.6f * u, lp.y - 2 * u), Size(3.2f * u, 4 * u), CornerRadius(0.8f * u), style = Stroke(0.5f * u))
                }
                else -> arm(-armSwing)
            }
        }
    }
}

/**
 * Un campesino que camina de ida y vuelta entre [x0] y [x1] a la altura [y],
 * y se da la vuelta en cada punta. [t] = segundos; [speed] en px/s.
 */
fun DrawScope.drawWalker(x0: Float, x1: Float, y: Float, u: Float, t: Float, speed: Float, phase: Float, task: Task, who: Int, skirt: Boolean = false) {
    val span = (x1 - x0).coerceAtLeast(1f)
    val period = 2 * span / speed
    val p = ((t + phase * period) % period) / period
    val goingRight = p < 0.5f
    val f = if (goingRight) p * 2 else (1 - p) * 2
    // Pausa breve en cada punta (se acomoda la carga).
    val ease = (0.5f - 0.5f * cos(f * PI.toFloat()))
    val x = x0 + span * ease
    val moving = f in 0.04f..0.96f
    val walk = if (moving) t * 9f + phase * 7f else 0f
    drawCampesino(Offset(x, y), u, if (goingRight) 1f else -1f, walk, t * 3f, task, who, skirt)
}
