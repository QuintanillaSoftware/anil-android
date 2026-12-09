package com.quintanillasoftware.anil.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quintanillasoftware.anil.Anim
import com.quintanillasoftware.anil.GameViewModel
import com.quintanillasoftware.anil.Mode
import com.quintanillasoftware.anil.R
import com.quintanillasoftware.anil.core.Axis
import com.quintanillasoftware.anil.core.Cell
import com.quintanillasoftware.anil.core.Cloth
import com.quintanillasoftware.anil.core.FoldDir
import com.quintanillasoftware.anil.core.Op
import com.quintanillasoftware.anil.core.TieLine
import com.quintanillasoftware.anil.nowMs
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/** Dónde está la tela en pantalla: centro en x de su caja y borde de abajo. */
private data class Cam(val cx: Float, val by: Float, val h: Int)

private fun camOf(stacks: Map<Cell, List<Int>>): Cam {
    val b = Cloth.box(stacks)
    return Cam((b.x0 + b.x1 + 1) / 2f, (b.y1 + 1).toFloat(), b.h)
}

private fun lerpCam(a: Cam, b: Cam, t: Float) = Cam(a.cx + (b.cx - a.cx) * t, a.by + (b.by - a.by) * t, a.h)

/** Medidas del último cuadro (las usan los gestos y las salpicaduras). */
private class Geo { var w = 1f; var h = 1f; var cs = 1f; var gap = 1f; var surf = 1f }

private class Drop(val x: Float, val y: Float, val vx: Float, val vy: Float, val r: Float, val delay: Float)
private class Splash(val t0: Long, val cx: Float, val width: Float, val drops: List<Drop>, val drips: List<Drop>, val clothBottom: Float)

private fun ease(t: Float) = if (t < 0.5f) 2 * t * t else 1 - (-2 * t + 2) * (-2 * t + 2) / 2

/**
 * La tina y la tela, vivas: la tela se mece colgada, se dobla con su sombra,
 * se hunde en el tinte, sale verde y se oxida a azul, gotea, y al final se
 * abre doblez por doblez.
 */
@Composable
fun ClothStage(vm: GameViewModel, modifier: Modifier = Modifier) {
    val frame = remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) { while (true) withFrameMillis { frame.longValue = nowMs() } }

    val progress = remember { Animatable(0f) }
    val a = vm.anim
    LaunchedEffect(a) {
        if (a != null) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(a.durationMs, easing = FastOutSlowInEasing))
            vm.animFinished(a)
        }
    }

    var dragDy by remember { mutableFloatStateOf(0f) }
    var dipK by remember { mutableIntStateOf(0) }
    val geo = remember { Geo() }
    val splashes = remember { ArrayList<Splash>() }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val measurer = rememberTextMeasurer()
    val rowsOne = stringResource(R.string.rows_one)
    val rowsMany = stringResource(R.string.rows_many, 99)
    val hereText = stringResource(R.string.here)

    // Cada inmersión: anillos en el agua, gotas que saltan y goteo de la tela.
    LaunchedEffect(vm.dipCount) {
        if (vm.dipCount == 0) return@LaunchedEffect
        val r = Random(vm.dipCount)
        val b = vm.cloth.box
        val width = b.w * geo.cs
        val cx = geo.w / 2
        val drops = List(16) { Drop(cx + (r.nextFloat() - 0.5f) * width, geo.surf, (r.nextFloat() - 0.5f) * 5f, -5f - r.nextFloat() * 6f, 2f + r.nextFloat() * 3f, 0f) }
        val bottom = geo.surf - geo.gap
        val drips = List(9) { Drop(cx + (r.nextFloat() - 0.5f) * width * 0.9f, bottom, 0f, 0f, 2.2f + r.nextFloat() * 1.8f, 0.35f + r.nextFloat() * 1.5f) }
        splashes += Splash(nowMs(), cx, width, drops, drips, bottom)
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    Canvas(
        modifier.pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown()
                if (vm.demo || vm.busy || vm.outcome != null) return@awaitEachGesture
                val start = down.position
                var pos = start
                val dyeing = vm.mode == Mode.DYE
                while (true) {
                    val ev = awaitPointerEvent()
                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                    pos = ch.position
                    if (dyeing) {
                        val b = vm.cloth.box
                        dragDy = (pos.y - start.y).coerceIn(0f, geo.gap + b.h * geo.cs + 10f)
                        val k = ((dragDy - geo.gap) / geo.cs).roundToInt().coerceIn(0, b.h)
                        if (k != dipK) { dipK = k; if (k > 0) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                    }
                    ch.consume()
                    if (!ch.pressed) break
                }
                val dx = pos.x - start.x
                val dy = pos.y - start.y
                val ax = abs(dx); val ay = abs(dy)
                if (dyeing) {
                    val k = dipK
                    dipK = 0
                    if (k > 0) vm.act(Op.Dip(k))
                    val from = dragDy
                    scope.launch { animate(from, 0f, animationSpec = tween(420)) { v, _ -> dragDy = v } }
                    return@awaitEachGesture
                }
                if (maxOf(ax, ay) < 24.dp.toPx()) return@awaitEachGesture
                when (vm.mode) {
                    Mode.FOLD -> {
                        val d = when {
                            ax > ay * 2 -> if (dx > 0) FoldDir.RIGHT else FoldDir.LEFT
                            ay > ax * 2 -> if (dy > 0) FoldDir.DOWN else FoldDir.UP
                            dy > 0 -> if (dx < 0) FoldDir.DOWN_LEFT else FoldDir.DOWN_RIGHT
                            else -> if (dx > 0) FoldDir.UP_RIGHT else FoldDir.UP_LEFT
                        }
                        if (vm.act(Op.Fold(d))) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    Mode.TIE -> {
                        val c = camOf(vm.cloth.stacks)
                        val mx = (start.x + pos.x) / 2
                        val my = (start.y + pos.y) / 2
                        val x = floor(c.cx + (mx - geo.w / 2) / geo.cs).toInt()
                        val y = floor(c.by - (geo.surf - geo.gap - my) / geo.cs).toInt()
                        val line = if (ax >= ay) TieLine(Axis.ROW, y) else TieLine(Axis.COL, x)
                        if (vm.act(Op.Tie(line))) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    Mode.DYE -> {}
                }
            }
        }
    ) {
        val now = frame.longValue
        val n = vm.cloth.n
        val w = size.width
        val h = size.height
        // Tina honda: el tinte empieza al 58 % y llega hasta abajo (los botones flotan encima).
        val surf = h * 0.58f
        val floorY = h - 6.dp.toPx()
        val base = min(62.dp.toPx(), w * 0.86f / n)
        val gap = base * 0.35f
        val cs = min(base, (surf - gap - 14.dp.toPx()) / n)
        geo.w = w; geo.h = h; geo.cs = cs; geo.gap = gap; geo.surf = surf

        drawVatBack(surf)

        // En el video tutorial la "mano" baja la tela sola.
        val autoDrag = vm.autoDipRows * (gap + vm.autoDepth * cs)
        val drag = dragDy + autoDrag
        fun scr(c: Cam, x: Float, y: Float) = Offset(w / 2 + (x - c.cx) * cs, surf - gap - (c.by - y) * cs + drag)

        fun colorOf(id: Int): Color {
            val s = vm.cloth.shade[id]
            val t0 = vm.dyedAt[id] ?: return Indigo.shades[s]
            if (s == 0) return Indigo.shades[0]
            val e = ((now - t0) / 1300f).coerceIn(0f, 1f)
            if (e >= 1f) return Indigo.shades[s]
            val green = lerp(Indigo.shades[s - 1], Indigo.Green, 0.75f)
            val k = e * e * (3 - 2 * e)
            return lerp(lerp(green, Indigo.shades[s], k), Color.White, 0.18f * sin(PI.toFloat() * e))
        }

        fun cellAt(tl: Offset, color: Color) {
            val bottom = tl.y + cs
            if (bottom > floorY) {
                // Toca el fondo de la tina: lo que sobra se pliega hacia arriba, como tela real.
                if (tl.y < floorY) drawRect(color, tl, Size(cs, floorY - tl.y))
                val from = maxOf(tl.y, floorY)
                val y1 = floorY - (bottom - floorY) * 0.45f
                val y2 = floorY - (from - floorY) * 0.45f
                drawRect(lerp(color, Color.Black, 0.22f), Offset(tl.x, y1), Size(cs, y2 - y1))
                drawLine(Color(0x55000000), Offset(tl.x, y1), Offset(tl.x + cs, y1), 2f)
                return
            }
            drawRect(color, tl, Size(cs, cs))
            val weave = Color(0x1A3C2814)
            var k = cs / 5
            while (k < cs) {
                drawLine(weave, Offset(tl.x, tl.y + k), Offset(tl.x + cs, tl.y + k), 1f)
                drawLine(weave, Offset(tl.x + k, tl.y), Offset(tl.x + k, tl.y + cs), 1f)
                k += cs / 5
            }
            drawRect(Color(0x1F281E14), tl, Size(cs, cs), style = Stroke(1f))
        }

        fun drawStacks(stacks: Map<Cell, List<Int>>, c: Cam, skip: Set<Cell>?) {
            for ((cell, st) in stacks) {
                if (skip != null && cell in skip) continue
                val th = min(6f, (st.size - 1) * 1.3f)
                if (th > 0) drawRect(Color(0x47000000), scr(c, cell.x.toFloat(), cell.y.toFloat()) + Offset(th, th), Size(cs, cs))
            }
            for ((cell, st) in stacks) {
                if (skip != null && cell in skip) continue
                cellAt(scr(c, cell.x.toFloat(), cell.y.toFloat()), colorOf(st.last()))
            }
        }

        fun drawFlap(af: Anim.Fold, c: Cam, t: Float, alpha: Float = 1f) {
            val f = 1 - cos(PI * t)
            val up = cos(PI * t) > 0
            val lift = sin(PI * t).toFloat() * 10f
            for (cell in af.moving) {
                val st = af.pre[cell] ?: continue
                val pts = listOf(0 to 0, 1 to 0, 1 to 1, 0 to 1).map { (ox, oy) ->
                    val (px, py) = af.line.move((cell.x + ox).toDouble(), (cell.y + oy).toDouble(), f)
                    scr(c, px.toFloat(), py.toFloat())
                }
                val path = Path().apply { moveTo(pts[0].x, pts[0].y); for (i in 1..3) lineTo(pts[i].x, pts[i].y); close() }
                translate(lift, lift) { drawPath(path, Color(0x40000000), alpha = alpha) }
                val id = if (up) st.last() else st.first()
                val col = if (up) colorOf(id) else lerp(colorOf(id), Color.Black, 0.1f)
                drawPath(path, col, alpha = alpha)
                drawPath(path, Color(0x24281E14), style = Stroke(1f), alpha = alpha)
            }
        }

        fun drawTies(c: Cam, alpha: Float) {
            if (vm.cloth.ties.isEmpty()) return
            val b = vm.cloth.box
            for (t in vm.cloth.ties) {
                val (p, q) = if (t.axis == Axis.ROW) scr(c, b.x0 - 0.25f, t.v + 0.5f) to scr(c, b.x1 + 1.25f, t.v + 0.5f)
                else scr(c, t.v + 0.5f, b.y0 - 0.25f) to scr(c, t.v + 0.5f, b.y1 + 1.25f)
                drawLine(Workshop.Cord.copy(alpha = alpha), p, q, maxOf(4f, cs * 0.16f), StrokeCap.Round)
                // Fibras torcidas del cordón.
                val segs = 14
                for (i in 0 until segs step 2) {
                    val a0 = p + (q - p) * (i / segs.toFloat())
                    val a1 = p + (q - p) * ((i + 1) / segs.toFloat())
                    drawLine(Workshop.CordLight.copy(alpha = alpha), a0, a1, maxOf(1.5f, cs * 0.05f), StrokeCap.Round)
                }
                drawCircle(Workshop.Cord.copy(alpha = alpha), cs * 0.17f, p)
                val tail = Path().apply { moveTo(p.x, p.y); quadraticTo(p.x - cs * 0.3f, p.y + cs * 0.4f, p.x - cs * 0.1f + sin(now / 400f) * 3f, p.y + cs * 0.8f) }
                drawPath(tail, Workshop.Cord.copy(alpha = alpha), style = Stroke(3f, cap = StrokeCap.Round))
            }
        }

        val an = vm.anim
        val e = ease(progress.value)
        val sway = if (an == null && drag == 0f && !vm.opening) sin(now / 1300f) * 1.1f else 0f
        val camNow = camOf(vm.cloth.stacks)
        val topPivot = scr(camNow, camNow.cx, camNow.by - camNow.h)
        rotate(sway, topPivot) {
            when (an) {
                is Anim.Fold -> {
                    val t = if (an.reverse) 1 - e else e
                    val c = lerpCam(camOf(an.pre), camOf(an.post), t)
                    drawStacks(an.pre, c, an.moving)
                    drawFlap(an, c, t)
                }
                is Anim.Rotate -> {
                    val m = if (an.reverse) an.pre else an.post
                    val from = camOf(if (an.reverse) an.post else an.pre)
                    val c = camOf(m)
                    val ang = (if (an.reverse) 1f else -1f) * 90f * (1 - e)
                    val cyS = surf - gap - ((from.h + (c.h - from.h) * e) / 2f) * cs
                    val own = scr(c, c.cx, c.by - c.h / 2f)
                    translate(0f, cyS - own.y) { rotate(ang, Offset(w / 2, own.y)) { drawStacks(m, c, null) } }
                }
                is Anim.Pause, null -> {
                    val c = camNow
                    val rv = if (vm.revealAt > 0) ((now - vm.revealAt) / 900f).coerceIn(0f, 1f) else 1f
                    val pulse = 1f + 0.045f * sin(PI.toFloat() * rv)
                    val b = vm.cloth.box
                    val tl = scr(c, b.x0.toFloat(), b.y0.toFloat())
                    val br = scr(c, b.x1 + 1f, b.y1 + 1f)
                    scale(pulse, (tl + br) / 2f) {
                        drawStacks(vm.cloth.stacks, c, null)
                        val tieAlpha = if (an is Anim.Pause && vm.opening) 1f - e else 1f
                        drawTies(c, tieAlpha)
                        if (vm.revealAt > 0 && rv < 1f) clipRect(tl.x, tl.y, br.x, br.y) {
                            // Destello de sol que cruza la tela recién abierta.
                            val gx = tl.x + (br.x - tl.x + 200f) * rv - 100f
                            drawRect(Brush.linearGradient(listOf(Color.Transparent, Color(0x66FFFFFF), Color.Transparent), Offset(gx - 60f, tl.y), Offset(gx + 60f, br.y)), tl, Size(br.x - tl.x, br.y - tl.y))
                        }
                    }
                    if (dipK > 0 && vm.mode == Mode.DYE) {
                        val label = if (dipK == 1) rowsOne else rowsMany.replace("99", dipK.toString())
                        val lay = measurer.measure(label, TextStyle(color = Workshop.Gold, fontSize = 15.sp, fontWeight = FontWeight.Bold, fontFamily = Lexend))
                        val y = scr(c, 0f, (b.y1 + 1 - dipK).toFloat()).y
                        drawText(lay, topLeft = Offset(minOf(br.x + 10f, w - lay.size.width - 6f), y))
                        drawLine(Workshop.Gold, Offset(tl.x - 6f, y), Offset(br.x + 6f, y), 2f)
                    }
                }
            }
        }

        drawVatFront(surf, now, splashes)

        // ---- Guía animada (niveles guiados y pistas): dedo, flecha y "video" del movimiento.
        val cOp = vm.coachOp
        val guideOn = an == null && !vm.opening && cOp != null && when (cOp) {
            is Op.Fold -> vm.mode == Mode.FOLD
            is Op.Tie -> vm.mode == Mode.TIE
            is Op.Dip -> vm.mode == Mode.DYE
            else -> false
        }
        if (guideOn) {
            val ph = (now % 1700L) / 1700f
            val b = vm.cloth.box
            val tl = scr(camNow, b.x0.toFloat(), b.y0.toFloat())
            val br = scr(camNow, b.x1 + 1f, b.y1 + 1f)
            val center = (tl + br) / 2f
            val gold = Workshop.Gold
            val fingerR = 13.dp.toPx()
            fun finger(p: Offset, press: Float) {
                drawCircle(Color.White.copy(alpha = 0.25f * press), fingerR * (1.6f + press), p)
                drawCircle(Color.White.copy(alpha = 0.92f), fingerR, p)
                drawCircle(gold, fingerR, p, style = Stroke(3.dp.toPx()))
            }
            fun arrow(a: Offset, z: Offset) {
                val sw = 5.dp.toPx()
                drawLine(gold.copy(alpha = 0.9f), a, z, sw, StrokeCap.Round)
                val d = z - a
                val len = d.getDistance().coerceAtLeast(1f)
                val u = Offset(d.x / len, d.y / len)
                val head = 16.dp.toPx()
                val left = Offset(-u.y, u.x)
                drawLine(gold, z, z - u * head + left * head * 0.6f, sw, StrokeCap.Round)
                drawLine(gold, z, z - u * head - left * head * 0.6f, sw, StrokeCap.Round)
            }
            val move = ease((ph * 1.25f).coerceAtMost(1f))
            val press = if (ph < 0.12f) ph / 0.12f else if (ph > 0.85f) 0f else 1f
            when (cOp) {
                is Op.Fold -> {
                    Cloth.foldLine(vm.cloth.stacks, cOp.dir)?.let { (line, moving) ->
                        drawFlap(Anim.Fold(vm.cloth.stacks, vm.cloth.stacks, line, moving, false, 0), camNow, move, 0.5f)
                    }
                    val r = 0.7071f
                    val v = when (cOp.dir) {
                        FoldDir.RIGHT -> Offset(1f, 0f); FoldDir.LEFT -> Offset(-1f, 0f)
                        FoldDir.DOWN -> Offset(0f, 1f); FoldDir.UP -> Offset(0f, -1f)
                        FoldDir.DOWN_LEFT -> Offset(-r, r); FoldDir.DOWN_RIGHT -> Offset(r, r)
                        FoldDir.UP_RIGHT -> Offset(r, -r); FoldDir.UP_LEFT -> Offset(-r, -r)
                    }
                    val len = maxOf(minOf(br.x - tl.x, br.y - tl.y) * 0.85f, 110.dp.toPx())
                    val a0 = center - v * (len / 2); val a1 = center + v * (len / 2)
                    arrow(a0, a1)
                    finger(a0 + (a1 - a0) * move, press)
                }
                is Op.Dip -> {
                    val y = scr(camNow, 0f, (b.y1 + 1 - cOp.depth).toFloat()).y
                    drawLine(gold, Offset(tl.x - 14f, y), Offset(br.x + 14f, y), 3.dp.toPx(), StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f), (now % 1000L) / 1000f * 30f))
                    val lay = measurer.measure(hereText, TextStyle(color = gold, fontSize = 14.sp, fontWeight = FontWeight.Bold, fontFamily = Lexend))
                    drawText(lay, topLeft = Offset(minOf(br.x + 16f, w - lay.size.width - 6f), y - lay.size.height / 2f))
                    if (drag == 0f) {
                        val drop = gap + cOp.depth * cs
                        val a0 = Offset(center.x, center.y)
                        arrow(a0, a0 + Offset(0f, drop))
                        finger(a0 + Offset(0f, drop * move), press)
                    }
                }
                is Op.Tie -> {
                    val (p, q) = if (cOp.line.axis == Axis.ROW) scr(camNow, b.x0 - 0.25f, cOp.line.v + 0.5f) to scr(camNow, b.x1 + 1.25f, cOp.line.v + 0.5f)
                    else scr(camNow, cOp.line.v + 0.5f, b.y0 - 0.25f) to scr(camNow, cOp.line.v + 0.5f, b.y1 + 1.25f)
                    drawLine(Workshop.CordLight.copy(alpha = 0.5f + 0.4f * sin(now / 250f)), p, q, maxOf(4f, cs * 0.16f), StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 12f)))
                    finger(p + (q - p) * move, press)
                }
                else -> {}
            }
        }

        if (vm.revealAt > 0) {
            val rv = ((now - vm.revealAt) / 900f).coerceIn(0f, 1f)
            if (rv < 1f) drawRect(Color.White.copy(alpha = 0.3f * (1 - rv)), size = Size(w, surf))
        }
    }
}

private fun DrawScope.drawVatBack(surf: Float) {
    val w = size.width
    drawRect(Brush.verticalGradient(listOf(Color(0xFF2A1A0E), Color(0xFF140C06)), surf, size.height), Offset(w * 0.03f, surf - 8f), Size(w * 0.94f, size.height - surf + 8f))
}

/** Frente de la tina: el tinte (semitransparente sobre la tela hundida), la flor cobriza, burbujas, ondas y gotas. */
private fun DrawScope.drawVatFront(surf: Float, now: Long, splashes: MutableList<Splash>) {
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(Color(0xCC1C2A6E), Color(0xF70A1030)), surf, h), Offset(w * 0.05f, surf), Size(w * 0.9f, h - surf))
    // Burbujas que suben despacio desde el fondo.
    for (i in 0 until 12) {
        val period = 2600f + i * 173f
        val p = ((now % period.toLong()) / period + i * 0.37f) % 1f
        val x = w * (0.1f + 0.8f * ((i * 0.618f) % 1f)) + sin(now / 500f + i) * 4f
        val y = h - p * (h - surf - 6f)
        drawCircle(Color(0x55B8C8FF), 1.5f + (i % 3), Offset(x, y))
    }
    // La "flor" del añil: espuma cobriza que flota en la superficie.
    for (i in 0 until 26) {
        val fx = w * 0.07f + ((i * 0.381f) % 1f) * w * 0.86f + sin(now / 1400f + i) * 6f
        val r = 4f + ((i * 0.53f) % 1f) * 6f
        drawOval(
            Brush.radialGradient(listOf(Color(0xF2F0BE78), Color(0xCCB06834), Color(0x005A3C78)), Offset(fx - r * 0.3f, surf + 3f - r * 0.3f), r * 1.2f),
            Offset(fx - r, surf + 3f - r * 0.55f), Size(r * 2, r * 1.1f),
        )
    }
    val it = splashes.iterator()
    while (it.hasNext()) {
        val s = it.next()
        val t = (now - s.t0) / 1000f
        if (t > 3.2f) { it.remove(); continue }
        if (t < 1.3f) {
            val e = t / 1.3f
            for (k in 0..1) {
                val ee = (e - k * 0.18f).coerceIn(0f, 1f)
                if (ee <= 0f) continue
                val rw = s.width * (0.5f + ee * 1.1f)
                drawOval(Color(0xFFC8D7FF).copy(alpha = 0.6f * (1 - ee)), Offset(s.cx - rw, surf + 2f - (6f + ee * 10f)), Size(rw * 2, (6f + ee * 10f) * 2), style = Stroke(2f))
            }
        }
        val f = t * 60f // cuadros a 60 por segundo
        for (d in s.drops) {
            val y = d.y + d.vy * f + 0.25f * f * f
            if (y > surf + 18f) continue
            drawCircle(Color(0xFF3A5BB0), d.r, Offset(d.x + d.vx * f, y))
        }
        // La tela gotea al salir de la tina.
        for (d in s.drips) {
            val td = t - d.delay
            if (td < 0f) continue
            val y = d.y + 900f * td * td
            if (y > surf) continue
            drawCircle(Color(0xFF4D72B9), d.r, Offset(d.x, y))
        }
    }
    // Duelas de madera a los lados y aros de hierro: la tina del taller.
    for (k in 0..1) {
        val x = if (k == 0) w * 0.03f else w * 0.945f
        drawRect(Workshop.Wood, Offset(x, surf), Size(w * 0.025f, h - surf))
    }
    for (f in listOf(0.35f, 0.75f)) {
        val y = surf + (h - surf) * f
        drawRect(Color(0xFF2B2B33), Offset(w * 0.03f, y), Size(w * 0.025f, 5f))
        drawRect(Color(0xFF2B2B33), Offset(w * 0.945f, y), Size(w * 0.025f, 5f))
    }
    drawRect(Workshop.Wood, Offset(w * 0.03f, surf - 6f), Size(w * 0.94f, 8f))
    drawRect(Workshop.WoodLight, Offset(w * 0.03f, surf - 6f), Size(w * 0.94f, 2.5f))
    drawRect(Workshop.WoodLight, Offset(w * 0.03f, surf), Size(w * 0.025f, h - surf))
    drawRect(Workshop.WoodLight, Offset(w * 0.945f, surf), Size(w * 0.025f, h - surf))
}
