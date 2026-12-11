package com.quintanillasoftware.anil.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quintanillasoftware.anil.GameViewModel
import com.quintanillasoftware.anil.R
import com.quintanillasoftware.anil.Screen
import com.quintanillasoftware.anil.audio.Sfx
import com.quintanillasoftware.anil.audio.SoundPlayer
import com.quintanillasoftware.anil.core.Order
import com.quintanillasoftware.anil.core.Orders
import com.quintanillasoftware.anil.core.Rewards
import com.quintanillasoftware.anil.nowMs
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * El mapa de niveles: "La cinta del tintorero".
 *
 * Los niveles están cosidos sobre una cinta de manta que sube serpenteando
 * por los lugares del oficio: el campo de jiquilite, las pilas de fermento,
 * el río del enjuague, el tendedero del obraje y, de noche, los volcanes.
 * El AÑIL SUBE POR LA CINTA conforme avanzas: al volver de un nivel ganado,
 * el tinte trepa hasta el siguiente botón, sale verde y se oxida a azul. Cada
 * nivel ganado muestra la tela que teñiste (un muestrario de tus encargos) y
 * sus estrellas. Los niveles cerrados son botones de madera cosidos a la
 * cinta, y los fardos amarrados a un lado son las recompensas de estrellas.
 */

private data class Look(val bottom: Color, val top: Color)

/** Cada página de 30 niveles es un lugar del oficio, con su luz del día. */
private fun lookOf(tier: Int): Look = when {
    tier == 0 -> Look(Color(0xFF5E8F45), Color(0xFF8FBF6E))      // campo de jiquilite, mañana
    tier == 1 -> Look(Color(0xFF8A5C3E), Color(0xFFC28E60))      // pilas de fermento, adobe
    tier == 2 -> Look(Color(0xFF3E7C8C), Color(0xFF79B4C2))      // río del enjuague, mediodía
    tier == 3 -> Look(Color(0xFFB0627A), Color(0xFFF0A868))      // tendedero, atardecer
    tier % 2 == 0 -> Look(Color(0xFF141B40), Color(0xFF2A3570))  // noche de volcanes
    else -> Look(Color(0xFF1B1440), Color(0xFF3A2F6E))
}

private fun hm(i: Int, salt: Int): Float {
    var x = i * 374761393 + salt * 668265263
    x = (x xor (x ushr 13)) * 1274126177
    return ((x xor (x ushr 16)) and 0xFFFFFF) / 16777216f
}

@Composable
fun LevelsScreen(vm: GameViewModel) {
    BackHandler { vm.screen = Screen.HOME }
    val d = vm.data
    val P = Orders.PAGE
    // Se ve la página actual completa; arriba, la siguiente espera cerrada.
    val count = (d.nextLevel / P + 1) * P
    val tiers = stringArrayResource(R.array.tiers)
    val places = stringArrayResource(R.array.places)
    fun tierName(k: Int) = tiers[minOf(k, tiers.size - 1)] + if (k >= tiers.size) " ${k - tiers.size + 2}" else ""
    fun placeName(k: Int) = places[if (k < places.size) k else places.size - 1]
    val density = LocalDensity.current
    val stepPx = with(density) { 104.dp.toPx() }
    val topPx = with(density) { 300.dp.toPx() }
    val botPx = with(density) { 190.dp.toPx() }
    val totalPx = topPx + stepPx * count + botPx
    val totalDp = with(density) { totalPx.toDp() }
    val scroll = rememberScrollState()
    val clock = rememberFrameClock()
    val measurer = rememberTextMeasurer()
    val scope = rememberCoroutineScope()
    val orders = remember { HashMap<Int, Order>() }
    val labels = remember { HashMap<String, TextLayoutResult>() }
    // El añil sube desde donde lo dejaste la última vez hasta tu nivel actual.
    val front = remember { Animatable(minOf(d.mapSeen, d.nextLevel).toFloat()) }
    var pressed by remember { mutableStateOf(-1 to 0L) }
    var shake by remember { mutableStateOf(-1 to 0L) }
    var toast by remember { mutableStateOf<Pair<String, Long>?>(null) }
    val lockedMsg = stringResource(R.string.map_locked)
    val gateMsg = stringResource(R.string.page_locked, count)
    val readyMsg = stringResource(R.string.map_bundle_ready)
    val doneMsg = stringResource(R.string.map_bundle_done)

    fun nodeY(s: Float) = totalPx - botPx - (s + 0.5f) * stepPx
    fun nodeXf(s: Float) = 0.5f + 0.27f * sin(s * 0.82f)

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val viewPx = with(density) { maxHeight.toPx() }
        LaunchedEffect(Unit) {
            // Espera un cuadro (para conocer el largo del mapa) y centra el nivel donde quedó el añil.
            withFrameMillis { }
            val target = nodeY(front.value) - viewPx * 0.55f
            scroll.scrollTo(target.toInt().coerceIn(0, scroll.maxValue))
            if (d.nextLevel > front.value) {
                delay(500)
                val dist = d.nextLevel - front.value
                launch { front.animateTo(d.nextLevel.toFloat(), tween((1300 + 500 * minOf(dist, 4f)).toInt(), easing = FastOutSlowInEasing)) }
                SoundPlayer.play(Sfx.SPLASH)
                val goal = nodeY(d.nextLevel.toFloat()) - viewPx * 0.55f
                scroll.animateScrollTo(goal.toInt().coerceIn(0, scroll.maxValue), tween(1500))
                delay(900)
                SoundPlayer.play(Sfx.AIR)
            }
            vm.markMapSeen()
        }

        Box(Modifier.fillMaxSize().verticalScroll(scroll)) {
            Canvas(
                Modifier.fillMaxWidth().height(totalDp).pointerInput(d) {
                    detectTapGestures { p ->
                        val w = size.width.toFloat()
                        val now = nowMs()
                        // ¿Un fardo de recompensa?
                        var i = 0
                        while (true) {
                            val r = Rewards.at(i)
                            val s = r.stars / 3f - 1f
                            if (s > count) break
                            val side = if (nodeXf(s) > 0.5f) 0.16f else 0.84f
                            val c = Offset(w * side, nodeY(s))
                            if ((p - c).getDistance() < 46.dp.toPx()) {
                                SoundPlayer.play(Sfx.TIE)
                                vm.showRewards = true
                                return@detectTapGestures
                            }
                            i++
                        }
                        // ¿Un nivel?
                        val sApprox = (totalPx - botPx - p.y) / stepPx - 0.5f
                        for (k in floor(sApprox - 1).toInt()..ceil(sApprox + 1).toInt()) {
                            if (k < 0 || k >= count) continue
                            val c = Offset(w * nodeXf(k.toFloat()), nodeY(k.toFloat()))
                            if ((p - c).getDistance() < 40.dp.toPx()) {
                                if (k <= d.nextLevel) {
                                    pressed = k to now
                                    SoundPlayer.play(Sfx.TAP)
                                    scope.launch { delay(260); vm.openLevel(k) }
                                } else {
                                    shake = k to now
                                    SoundPlayer.play(Sfx.MISS)
                                    toast = lockedMsg.format(d.nextLevel + 1) to now
                                }
                                return@detectTapGestures
                            }
                        }
                    }
                },
            ) {
                val now = clock.value
                val sv = scroll.value.toFloat()
                // Solo se dibuja lo que se ve (más un margen).
                val yTop = sv - stepPx
                val yBot = sv + viewPx + stepPx
                val sHi = ((totalPx - botPx - yTop) / stepPx).coerceAtMost(count + 3f)
                val sLo = ((totalPx - botPx - yBot) / stepPx - 1f).coerceAtLeast(-2.5f)
                drawMapBackground(now, sLo, sHi, ::nodeY, P)
                drawSideScenery(now, sLo, sHi, ::nodeY, ::nodeXf, P)
                drawRibbon(now, sLo, sHi, count, front.value, ::nodeY, ::nodeXf)
                // Letreros de cada lugar, al empezar su página.
                for (k in 0..count / P) {
                    val s = k * P - 0.5f
                    if (s < sLo - 1 || s > sHi + 1) continue
                    val side = if (nodeXf(s) > 0.5f) 0.25f else 0.75f
                    drawSign(Offset(size.width * side, nodeY(s)), tierName(k), placeName(k), measurer, k < count / P || k == d.nextLevel / P)
                }
                // Botones de los niveles.
                for (k in maxOf(0, floor(sLo).toInt())..minOf(count - 1, ceil(sHi).toInt())) {
                    val c = Offset(size.width * nodeXf(k.toFloat()), nodeY(k.toFloat()))
                    val dyed = k + 1 <= front.value
                    val pr = if (pressed.first == k) ((now - pressed.second) / 260f).coerceIn(0f, 1f) else 1f
                    val press = 1f - 0.18f * sin(pr * PI.toFloat())
                    val sh = if (shake.first == k) ((now - shake.second) / 450f).coerceIn(0f, 1f) else 1f
                    val dx = if (sh < 1f) sin(sh * 6 * PI.toFloat()) * 8.dp.toPx() * (1 - sh) else 0f
                    // Al llegar el añil, la tela "salta" y muestra su dibujo.
                    val since = front.value - (k + 1)
                    val pop = if (since in 0f..0.5f) sin(since / 0.5f * PI.toFloat()) else 0f
                    translate(dx, 0f) {
                        scale(press * (1f + 0.3f * pop), c) {
                            when {
                                dyed && k < d.nextLevel -> {
                                    val o = orders.getOrPut(k) { Orders.level(k) }
                                    drawDoneNode(c, o, d.stars[k] ?: 0, k, measurer, labels, now)
                                }
                                k == d.nextLevel || (k < d.nextLevel && !dyed) -> drawCurrentNode(c, k, measurer, labels, now, k == d.nextLevel)
                                else -> drawLockedNode(c, k, measurer, labels)
                            }
                            if (Orders.isNoRotate(k)) drawNoRotateTag(c + Offset(30.dp.toPx(), -30.dp.toPx()))
                        }
                    }
                }
                // Fardos de recompensa a un lado de la cinta.
                var i = 0
                while (true) {
                    val r = Rewards.at(i)
                    val s = r.stars / 3f - 1f
                    if (s > count) break
                    if (s in sLo - 1..sHi + 1) {
                        val side = if (nodeXf(s) > 0.5f) 0.16f else 0.84f
                        val c = Offset(size.width * side, nodeY(s))
                        val state = when {
                            i < d.rewardsClaimed -> 2
                            r.stars <= d.totalStars -> 1
                            else -> 0
                        }
                        drawRewardBundle(c, r.stars, state, i, measurer, labels, now, readyMsg, doneMsg)
                    }
                    i++
                }
                // Arriba: la siguiente página, cerrada con un fardo amarrado.
                val gs = count + 0.9f
                if (gs in sLo - 2..sHi + 2) drawGate(Offset(size.width / 2, nodeY(gs)), tierName(count / P), gateMsg, measurer, now)
            }
        }

        // Barra de arriba.
        Row(
            Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color(0xF0131A3A), Color(0x00131A3A))))
                .padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 22.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Pill(stringResource(R.string.back), solid = true) { vm.screen = Screen.HOME }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.levels), style = MaterialTheme.typography.titleLarge)
                Text(tierName(d.nextLevel / P), color = Workshop.Gold, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        // Abajo: para qué sirven las estrellas.
        RewardProgressBar(vm, Modifier.align(Alignment.BottomCenter).padding(12.dp))
        toast?.let { (msg, at) ->
            LaunchedEffect(at) { delay(2200); if (toast?.second == at) toast = null }
            Text(
                msg, color = Workshop.Text, fontSize = 15.sp, textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.Center).padding(24.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xE6131A3A)).padding(14.dp),
            )
        }
    }
}

/** Tarjeta con la barra de estrellas hacia la siguiente recompensa (se toca para ver todas). */
@Composable
fun RewardProgressBar(vm: GameViewModel, modifier: Modifier = Modifier) {
    val d = vm.data
    val ready = vm.rewardsReady
    val nextIdx = d.rewardsClaimed + ready
    val next = Rewards.at(nextIdx)
    val prevStars = if (nextIdx == 0) 0 else Rewards.at(nextIdx - 1).stars
    val f = ((d.totalStars - prevStars).toFloat() / (next.stars - prevStars)).coerceIn(0f, 1f)
    val clock = rememberFrameClock()
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Workshop.Surface)
            .border(1.5.dp, if (ready > 0) Workshop.Gold else Workshop.Line, RoundedCornerShape(16.dp))
            .clickable { vm.showRewards = true }.padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(40.dp)) {
            val c = center
            if (ready > 0) {
                val b = 1f + 0.08f * sin(clock.value / 160f)
                drawCircle(Brush.radialGradient(listOf(Workshop.Gold.copy(alpha = 0.6f), Color.Transparent), c, size.width * 0.6f), size.width * 0.6f, c)
                scale(b, c) { drawBundle(c + Offset(0f, size.height * 0.05f), size.width * 0.38f, Indigo.shades[3], Workshop.Gold) }
            } else drawStar(c, size.width * 0.45f, Workshop.Gold)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                if (ready > 0) stringResource(R.string.reward_ready_bar) else stringResource(R.string.reward_next_bar, d.totalStars, next.stars),
                color = Workshop.Text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(6.dp))
            Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(Workshop.Line)) {
                Box(Modifier.fillMaxWidth(if (ready > 0) 1f else f).height(8.dp).clip(RoundedCornerShape(4.dp)).background(Workshop.Gold))
            }
        }
        Spacer(Modifier.width(10.dp))
        Text(stringResource(R.string.stars_total, d.totalStars), color = Workshop.Gold, fontWeight = FontWeight.SemiBold)
    }
}

// ------------------------------------------------------------------ Dibujo del mapa

private fun DrawScope.drawMapBackground(now: Long, sLo: Float, sHi: Float, nodeY: (Float) -> Float, P: Int) {
    // Bandas horizontales: el color pasa suave de un lugar al siguiente.
    val band = 18.dp.toPx()
    val yA = nodeY(sHi + 1f)
    val yB = nodeY(sLo - 1f)
    var y = yA
    while (y < yB) {
        val s = (nodeY(0f) - y) / (nodeY(0f) - nodeY(1f))
        val tier = floor((s + 0.5f) / P).toInt().coerceAtLeast(0)
        val f = ((s + 0.5f) / P - tier).coerceIn(0f, 1f)
        val lk = lookOf(tier)
        var col = lerp(lk.bottom, lk.top, f)
        if (f > 0.86f) col = lerp(col, lookOf(tier + 1).bottom, (f - 0.86f) / 0.14f)
        drawRect(col, Offset(0f, y), Size(size.width, band + 1f))
        y += band
    }
    // Trama de manta muy suave sobre todo el mapa.
    val g = 22.dp.toPx()
    var x = 0f
    while (x < size.width) { drawLine(Color(0x0CFFFFFF), Offset(x, yA), Offset(x, yB), 1f); x += g }
}

private fun DrawScope.drawSideScenery(now: Long, sLo: Float, sHi: Float, nodeY: (Float) -> Float, nodeXf: (Float) -> Float, P: Int) {
    val t = now / 1000f
    val w = size.width
    val u = 1.dp.toPx()
    for (k in floor(sLo).toInt()..ceil(sHi).toInt()) {
        if (k < -2) continue
        val tier = floor((k + 0.5f) / P).toInt().coerceAtLeast(0)
        val y = nodeY(k + 0.5f)
        // Del lado contrario a la cinta.
        val left = nodeXf(k + 0.5f) > 0.5f
        val x = if (left) w * (0.07f + hm(k, 1) * 0.08f) else w * (0.93f - hm(k, 1) * 0.08f)
        when {
            tier == 0 -> {
                // Matas de jiquilite que se mecen, con mariposas.
                for (j in 0 until 9) {
                    val a = -70f + j * 17f + sin(t * 2.1f + k + j * 0.3f) * 6f
                    rotate(a, Offset(x, y)) {
                        drawOval(if (j % 2 == 0) Color(0xFF3F7A33) else Color(0xFF58994A), Offset(x - 5 * u, y - 36 * u), Size(10 * u, 32 * u))
                    }
                }
                if (k % 3 == 0) {
                    val bx = x + sin(t * 0.9f + k) * 40 * u
                    val by = y - 50 * u + cos(t * 1.3f + k) * 18 * u
                    val flap = abs(sin(t * 9f + k))
                    drawOval(Color(0xFFF0B43C), Offset(bx - 7 * u * flap, by - 4 * u), Size(7 * u * flap, 8 * u))
                    drawOval(Color(0xFFF0B43C), Offset(bx, by - 4 * u), Size(7 * u * flap, 8 * u))
                }
            }
            tier == 1 -> {
                // Pilas de fermento: tanques de piedra con añil que burbujea y su flor cobriza.
                val r = 30 * u
                drawOval(Color(0xFF6E5A48), Offset(x - r - 5 * u, y - r * 0.55f - 5 * u), Size(r * 2 + 10 * u, r * 1.1f + 10 * u))
                drawOval(Color(0xFF1C2A6E), Offset(x - r, y - r * 0.55f), Size(r * 2, r * 1.1f))
                for (j in 0 until 6) {
                    val p = ((t * 0.5f + j * 0.17f + hm(k, j)) % 1f)
                    val bx = x + (hm(k * 7 + j, 3) - 0.5f) * r * 1.4f
                    drawCircle(Color(0xFFC8D7FF).copy(alpha = 0.6f * (1 - p)), (2 + p * 4) * u, Offset(bx, y + (hm(j, k) - 0.5f) * r * 0.6f), style = Stroke(1.2f * u))
                }
                for (j in 0 until 5) drawCircle(Color(0xFFB06834), (4 + j % 2 * 2) * u, Offset(x - r * 0.5f + j * r * 0.25f + sin(t + j) * 2 * u, y - r * 0.25f + (j % 2) * 4 * u))
            }
            tier == 2 -> {
                // El río del enjuague: corriente con brillos y piedras.
                for (j in 0 until 4) {
                    val p = ((t * 0.35f + j * 0.25f) % 1f)
                    val rx = x + (p - 0.5f) * 90 * u * (if (left) 1f else -1f)
                    drawLine(Color.White.copy(alpha = 0.45f * sin(p * PI.toFloat())), Offset(rx, y + j * 9 * u - 14 * u), Offset(rx + 22 * u, y + j * 9 * u - 14 * u), 2 * u, cap = StrokeCap.Round)
                }
                drawOval(Color(0xFF6E7A80), Offset(x - 16 * u, y + 14 * u), Size(30 * u, 16 * u))
                drawOval(Color(0xFF8C979C), Offset(x + 8 * u, y + 20 * u), Size(18 * u, 10 * u))
            }
            tier == 3 -> {
                // El tendedero: telas teñidas que ondean.
                val lx0 = x - 40 * u
                val lx1 = x + 40 * u
                drawLine(Color(0xFF6B4423), Offset(lx0, y - 40 * u), Offset(lx0, y + 30 * u), 4 * u)
                drawLine(Color(0xFF6B4423), Offset(lx1, y - 40 * u), Offset(lx1, y + 30 * u), 4 * u)
                drawLine(Workshop.CordLight, Offset(lx0, y - 36 * u), Offset(lx1, y - 36 * u), 2 * u)
                for (j in 0 until 2) {
                    val cx = x - 18 * u + j * 36 * u
                    rotate(sin(t * 2f + j + k) * 7f, Offset(cx, y - 36 * u)) {
                        drawRect(Indigo.shades[3 - j], Offset(cx - 13 * u, y - 36 * u), Size(26 * u, 38 * u))
                        drawRect(Indigo.shades[0], Offset(cx - 13 * u, y - 22 * u), Size(26 * u, 5 * u))
                    }
                }
            }
            else -> {
                // Noche de volcanes: estrellas que titilan y luciérnagas.
                for (j in 0 until 5) {
                    val sx = w * hm(k * 5 + j, 4)
                    val sy = y + (hm(k * 5 + j, 5) - 0.5f) * 100 * u
                    val tw = 0.5f + 0.5f * sin(t * 2f + j + k)
                    drawCircle(Color.White.copy(alpha = 0.3f + 0.6f * tw), (1 + tw) * u, Offset(sx, sy))
                }
                if (k % 4 == 0) {
                    val vol = Path().apply {
                        moveTo(x - 60 * u, y + 30 * u); lineTo(x - 10 * u, y - 30 * u); lineTo(x + 10 * u, y - 30 * u); lineTo(x + 60 * u, y + 30 * u); close()
                    }
                    drawPath(vol, Color(0xFF0E1330))
                    for (j in 0 until 4) {
                        val p = ((t * 0.15f + j * 0.25f) % 1f)
                        drawCircle(Color.White.copy(alpha = 0.25f * (1 - p)), (6 + p * 14) * u, Offset(x + p * 20 * u, y - 34 * u - p * 50 * u))
                    }
                }
                val fx = x + sin(t * 0.7f + k) * 30 * u
                val fy = y + cos(t * 0.9f + k * 2) * 24 * u
                drawCircle(Brush.radialGradient(listOf(Color(0xCCF7E27A), Color.Transparent), Offset(fx, fy), 10 * u), 10 * u, Offset(fx, fy))
            }
        }
    }
}

/** La cinta de manta, cruda arriba y teñida de añil hasta [front]. */
private fun DrawScope.drawRibbon(now: Long, sLo: Float, sHi: Float, count: Int, front: Float, nodeY: (Float) -> Float, nodeXf: (Float) -> Float) {
    val w = size.width
    val wide = 24.dp.toPx()
    val a = maxOf(sLo - 1f, -2.5f)
    val b = minOf(sHi + 1f, count + 0.6f)
    if (b <= a) return
    fun pt(s: Float) = Offset(w * nodeXf(s), nodeY(s))
    fun pathOf(from: Float, to: Float): Path {
        val p = Path()
        var s = from
        p.moveTo(pt(s).x, pt(s).y)
        while (s < to) { s = minOf(to, s + 0.05f); val q = pt(s); p.lineTo(q.x, q.y) }
        return p
    }
    val all = pathOf(a, b)
    drawPath(all, Color(0x33000000), style = Stroke(wide + 8.dp.toPx(), cap = StrokeCap.Round))
    drawPath(all, Color(0xFFD9CCB0), style = Stroke(wide + 3.dp.toPx(), cap = StrokeCap.Round))
    drawPath(all, Indigo.shades[0], style = Stroke(wide, cap = StrokeCap.Round))
    // Lo teñido: el frente sube; la punta sale verde y en el aire se vuelve azul.
    val dyeTo = front - 0.5f
    if (dyeTo > a) {
        val end = minOf(dyeTo, b)
        drawPath(pathOf(a, end), Indigo.shades[3], style = Stroke(wide, cap = StrokeCap.Round))
        drawPath(pathOf(a, end), Color(0x22FFFFFF), style = Stroke(wide * 0.25f, cap = StrokeCap.Round))
        // Punta fresca: degradado de azul a verde.
        val tipLen = 0.7f
        var s = maxOf(a, end - tipLen)
        while (s < end) {
            val f = (s - (end - tipLen)) / tipLen
            val col = lerp(Indigo.shades[3], lerp(Indigo.shades[1], Indigo.Green, 0.7f), f * f)
            drawLine(col, pt(s), pt(minOf(end, s + 0.06f)), wide, cap = StrokeCap.Butt)
            s += 0.05f
        }
        // Brillo que recorre la tela teñida (la oxidación).
        val shine = ((now / 2600f) % 1f)
        val ss = a + (end - a) * shine
        drawCircle(Brush.radialGradient(listOf(Color(0x55FFFFFF), Color.Transparent), pt(ss), wide), wide, pt(ss))
    }
    // Puntadas de hilván a los dos lados (fijas a la cinta, no se mueven al deslizar).
    var s = ceil(a / 0.14f) * 0.14f
    val off = wide * 0.38f
    while (s < b) {
        val p0 = pt(s)
        val p1 = pt(s + 0.07f)
        val dx = p1.x - p0.x
        val dy = p1.y - p0.y
        val len = sqrt(dx * dx + dy * dy).coerceAtLeast(0.001f)
        val nx = -dy / len * off
        val ny = dx / len * off
        val col = if (s < dyeTo) Color(0xCCF1E9D8) else Color(0xAA8A5A30)
        drawLine(col, Offset(p0.x + nx, p0.y + ny), Offset(p1.x + nx, p1.y + ny), 1.6.dp.toPx(), cap = StrokeCap.Round)
        drawLine(col, Offset(p0.x - nx, p0.y - ny), Offset(p1.x - nx, p1.y - ny), 1.6.dp.toPx(), cap = StrokeCap.Round)
        s += 0.14f
    }
}

private fun label(m: androidx.compose.ui.text.TextMeasurer, cache: HashMap<String, TextLayoutResult>, key: String, text: String, size: Int, color: Color, bold: Boolean = true): TextLayoutResult =
    cache.getOrPut(key) {
        m.measure(text, TextStyle(fontFamily = Lexend, fontSize = size.sp, color = color, fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal))
    }

private fun DrawScope.drawCentered(l: TextLayoutResult, c: Offset) {
    drawText(l, topLeft = Offset(c.x - l.size.width / 2f, c.y - l.size.height / 2f))
}

/** Nivel ganado: la tela que teñiste, enmarcada, con sus estrellas. */
private fun DrawScope.drawDoneNode(c: Offset, o: Order, stars: Int, k: Int, m: androidx.compose.ui.text.TextMeasurer, cache: HashMap<String, TextLayoutResult>, now: Long) {
    val z = 54.dp.toPx()
    val tl = Offset(c.x - z / 2, c.y - z / 2)
    // Se mece un poquito, como tela colgada.
    val ang = sin(now / 900f + k) * 2.5f
    rotate(ang, Offset(c.x, tl.y)) {
        drawRoundRect(Color(0x55000000), tl + Offset(3.dp.toPx(), 4.dp.toPx()), Size(z, z), CornerRadius(8.dp.toPx()))
        drawRoundRect(Color(0xFFF7F1E3), tl - Offset(4.dp.toPx(), 4.dp.toPx()), Size(z + 8.dp.toPx(), z + 8.dp.toPx()), CornerRadius(9.dp.toPx()))
        val cell = z / o.n
        for (i in o.target.indices) {
            drawRect(Indigo.shades[o.target[i]], Offset(tl.x + (i % o.n) * cell, tl.y + (i / o.n) * cell), Size(cell + 0.6f, cell + 0.6f))
        }
        // Alfiler de madera arriba.
        drawRect(Color(0xFFB07A44), Offset(c.x - 3.dp.toPx(), tl.y - 9.dp.toPx()), Size(6.dp.toPx(), 12.dp.toPx()))
    }
    // Número.
    val num = label(m, cache, "n$k", "${k + 1}", 12, Workshop.BgBottom)
    val bc = Offset(tl.x - 2.dp.toPx(), tl.y - 2.dp.toPx())
    drawCircle(Workshop.Gold, 11.dp.toPx(), bc)
    drawCentered(num, bc)
    // Estrellas debajo.
    for (j in 0 until 3) {
        val sc = Offset(c.x + (j - 1) * 17.dp.toPx(), c.y + z / 2 + 14.dp.toPx() - (if (j == 1) 3.dp.toPx() else 0f))
        if (j < stars) {
            drawStar(sc + Offset(1.dp.toPx(), 1.5.dp.toPx()), 8.dp.toPx(), Color(0x66000000))
            drawStar(sc, 8.dp.toPx(), Workshop.Gold)
        } else drawStar(sc, 7.dp.toPx(), Color(0xCCF3ECDC), outline = true)
    }
}

/** El nivel que toca: tela cruda con aguja e hilo, latiendo en dorado. */
private fun DrawScope.drawCurrentNode(c: Offset, k: Int, m: androidx.compose.ui.text.TextMeasurer, cache: HashMap<String, TextLayoutResult>, now: Long, current: Boolean) {
    val z = 60.dp.toPx()
    val beat = 0.5f + 0.5f * sin(now / 260f)
    if (current) drawCircle(Brush.radialGradient(listOf(Workshop.Gold.copy(alpha = 0.55f * (0.6f + 0.4f * beat)), Color.Transparent), c, z * 1.2f), z * 1.2f, c)
    val tl = Offset(c.x - z / 2, c.y - z / 2)
    drawRoundRect(Indigo.shades[0], tl, Size(z, z), CornerRadius(10.dp.toPx()))
    var y = tl.y + 5.dp.toPx()
    while (y < tl.y + z) { drawLine(Color(0x1A3C2814), Offset(tl.x, y), Offset(tl.x + z, y), 1f); y += 5.dp.toPx() }
    drawRoundRect(
        Workshop.Gold, tl, Size(z, z), CornerRadius(10.dp.toPx()),
        style = Stroke(3.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 5.dp.toPx()), (now / 30f) % 13f)),
    )
    drawCentered(label(m, cache, "c$k", "${k + 1}", 22, Workshop.BgBottom), c)
    if (current) {
        // Aguja que sube y baja cosiendo, con su hilo de añil.
        val bob = sin(now / 320f) * 6.dp.toPx()
        val nTop = Offset(c.x + 24.dp.toPx(), c.y - 58.dp.toPx() + bob)
        val nTip = Offset(c.x + 12.dp.toPx(), c.y - 22.dp.toPx() + bob)
        val thread = Path().apply {
            moveTo(nTop.x, nTop.y)
            cubicTo(nTop.x + 30.dp.toPx(), nTop.y - 10.dp.toPx(), c.x + 46.dp.toPx(), c.y, c.x + z / 2, c.y + 8.dp.toPx())
        }
        drawPath(thread, Indigo.shades[2], style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
        drawLine(Color(0xFFD8DDE6), nTop, nTip, 3.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(Color(0xFF8A93A6), 2.5.dp.toPx(), nTop, style = Stroke(1.2.dp.toPx()))
    }
}

/** Nivel cerrado: un botón de madera cosido a la cinta. */
private fun DrawScope.drawLockedNode(c: Offset, k: Int, m: androidx.compose.ui.text.TextMeasurer, cache: HashMap<String, TextLayoutResult>) {
    val r = 20.dp.toPx()
    drawCircle(Color(0x44000000), r, c + Offset(2.dp.toPx(), 3.dp.toPx()))
    drawCircle(Color(0xFF8A5A30), r, c)
    drawCircle(Color(0xFF6B4423), r * 0.78f, c, style = Stroke(2.dp.toPx()))
    val hole = 3.dp.toPx()
    for ((dx, dy) in listOf(-1 to -1, 1 to -1, -1 to 1, 1 to 1)) drawCircle(Color(0xFF3A2214), hole, c + Offset(dx * 5.dp.toPx(), dy * 5.dp.toPx()))
    // Hilo cruzado en los agujeros.
    drawLine(Color(0xFFF1E9D8), c + Offset(-5.dp.toPx(), -5.dp.toPx()), c + Offset(5.dp.toPx(), 5.dp.toPx()), 1.5.dp.toPx())
    drawLine(Color(0xFFF1E9D8), c + Offset(5.dp.toPx(), -5.dp.toPx()), c + Offset(-5.dp.toPx(), 5.dp.toPx()), 1.5.dp.toPx())
    drawCentered(label(m, cache, "l$k", "${k + 1}", 12, Color(0xE6F3ECDC)), c + Offset(0f, r + 11.dp.toPx()))
}

/** Etiqueta de barro de los retos "sin girar". */
private fun DrawScope.drawNoRotateTag(c: Offset) {
    val r = 11.dp.toPx()
    drawCircle(Color(0xFFB5653A), r, c)
    drawArc(Color.White, 30f, 270f, false, Offset(c.x - r * 0.55f, c.y - r * 0.55f), Size(r * 1.1f, r * 1.1f), style = Stroke(1.8.dp.toPx()))
    drawLine(Color.White, c + Offset(-r * 0.7f, r * 0.7f), c + Offset(r * 0.7f, -r * 0.7f), 2.dp.toPx())
}

/** Letrero de madera colgado al empezar cada lugar. */
private fun DrawScope.drawSign(c: Offset, tier: String, place: String, m: androidx.compose.ui.text.TextMeasurer, open: Boolean) {
    val t1 = m.measure(tier, TextStyle(fontFamily = Lexend, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Workshop.Gold))
    val t2 = m.measure(place, TextStyle(fontFamily = Lexend, fontSize = 11.sp, color = Workshop.Text))
    val wSign = maxOf(t1.size.width, t2.size.width) + 24.dp.toPx()
    val hSign = t1.size.height + t2.size.height + 12.dp.toPx()
    val tl = Offset(c.x - wSign / 2, c.y - hSign / 2)
    drawLine(Workshop.CordLight, Offset(tl.x + 10.dp.toPx(), tl.y), Offset(c.x, tl.y - 16.dp.toPx()), 2.dp.toPx())
    drawLine(Workshop.CordLight, Offset(tl.x + wSign - 10.dp.toPx(), tl.y), Offset(c.x, tl.y - 16.dp.toPx()), 2.dp.toPx())
    drawRoundRect(Color(0x55000000), tl + Offset(2.dp.toPx(), 3.dp.toPx()), Size(wSign, hSign), CornerRadius(6.dp.toPx()))
    drawRoundRect(Color(0xFF5C3A24), tl, Size(wSign, hSign), CornerRadius(6.dp.toPx()))
    drawRoundRect(Color(0xFF8A5A30), tl, Size(wSign, hSign), CornerRadius(6.dp.toPx()), style = Stroke(2.dp.toPx()))
    drawText(t1, topLeft = Offset(c.x - t1.size.width / 2f, tl.y + 5.dp.toPx()), alpha = if (open) 1f else 0.6f)
    drawText(t2, topLeft = Offset(c.x - t2.size.width / 2f, tl.y + 5.dp.toPx() + t1.size.height), alpha = if (open) 1f else 0.6f)
}

/** Fardo de recompensa: 0 = falta, 1 = listo para abrir (brilla y salta), 2 = ya abierto. */
private fun DrawScope.drawRewardBundle(
    c: Offset, stars: Int, state: Int, i: Int, m: androidx.compose.ui.text.TextMeasurer, cache: HashMap<String, TextLayoutResult>, now: Long,
    readyMsg: String, doneMsg: String,
) {
    val u = 22.dp.toPx()
    when (state) {
        1 -> {
            val jump = abs(sin(now / 300f)) * 8.dp.toPx()
            rotate((now / 30f) % 360f, c) {
                for (k in 0 until 8) {
                    rotate(k * 45f, c) { drawLine(Workshop.Gold.copy(alpha = 0.45f), c + Offset(0f, -u * 1.2f), c + Offset(0f, -u * 2f), 4.dp.toPx(), cap = StrokeCap.Round) }
                }
            }
            drawCircle(Brush.radialGradient(listOf(Workshop.Gold.copy(alpha = 0.6f), Color.Transparent), c, u * 1.8f), u * 1.8f, c)
            drawBundle(c - Offset(0f, jump), u, Indigo.shades[3], Workshop.Gold)
            val l = label(m, cache, "r1", readyMsg, 12, Workshop.BgBottom)
            val lc = c + Offset(0f, u * 1.55f)
            drawRoundRect(Workshop.Gold, Offset(lc.x - l.size.width / 2f - 6.dp.toPx(), lc.y - l.size.height / 2f - 2.dp.toPx()), Size(l.size.width + 12.dp.toPx(), l.size.height + 4.dp.toPx()), CornerRadius(8.dp.toPx()))
            drawCentered(l, lc)
        }
        2 -> {
            drawBundle(c, u * 0.8f, Indigo.shades[1].copy(alpha = 0.75f), Color(0xFF8A5A30))
            drawCentered(label(m, cache, "r2", doneMsg, 11, Color(0xE6F3ECDC)), c + Offset(0f, u * 1.3f))
        }
        else -> {
            drawBundle(c, u * 0.85f, Color(0xFF9A8F7C), Color(0xFF6B4423))
            val l = label(m, cache, "r0$i", "$stars ★", 12, Workshop.Text)
            val lc = c + Offset(0f, u * 1.35f)
            drawRoundRect(Color(0xB3131A3A), Offset(lc.x - l.size.width / 2f - 6.dp.toPx(), lc.y - l.size.height / 2f - 2.dp.toPx()), Size(l.size.width + 12.dp.toPx(), l.size.height + 4.dp.toPx()), CornerRadius(8.dp.toPx()))
            drawCentered(l, lc)
        }
    }
}

/** Arriba de todo: la siguiente página, envuelta y amarrada hasta pasar el último nivel. */
private fun DrawScope.drawGate(c: Offset, tier: String, msg: String, m: androidx.compose.ui.text.TextMeasurer, now: Long) {
    val wB = size.width * 0.7f
    val hB = 120.dp.toPx()
    val tl = Offset(c.x - wB / 2, c.y - hB / 2)
    val sway = sin(now / 1400f) * 1.5f
    rotate(sway, Offset(c.x, tl.y)) {
        drawRoundRect(Color(0x55000000), tl + Offset(4.dp.toPx(), 5.dp.toPx()), Size(wB, hB), CornerRadius(14.dp.toPx()))
        drawRoundRect(Indigo.shades[3], tl, Size(wB, hB), CornerRadius(14.dp.toPx()))
        // Cordones que la amarran.
        drawRect(Workshop.CordLight, Offset(c.x - 5.dp.toPx(), tl.y), Size(10.dp.toPx(), hB))
        drawRect(Workshop.CordLight, Offset(tl.x, c.y - 5.dp.toPx()), Size(wB, 10.dp.toPx()))
        drawCircle(Workshop.Cord, 12.dp.toPx(), c)
        val t1 = m.measure(tier, TextStyle(fontFamily = Lexend, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Workshop.Gold))
        val t2 = m.measure(msg, TextStyle(fontFamily = Lexend, fontSize = 12.sp, color = Workshop.Text, textAlign = TextAlign.Center), constraints = androidx.compose.ui.unit.Constraints(maxWidth = (wB - 24.dp.toPx()).toInt()))
        drawRoundRect(Color(0xCC131A3A), Offset(c.x - wB / 2 + 10.dp.toPx(), tl.y + 8.dp.toPx()), Size(wB - 20.dp.toPx(), t1.size.height + 4.dp.toPx()), CornerRadius(8.dp.toPx()))
        drawText(t1, topLeft = Offset(c.x - t1.size.width / 2f, tl.y + 10.dp.toPx()))
        drawRoundRect(Color(0xCC131A3A), Offset(c.x - wB / 2 + 10.dp.toPx(), tl.y + hB - t2.size.height - 14.dp.toPx()), Size(wB - 20.dp.toPx(), t2.size.height + 6.dp.toPx()), CornerRadius(8.dp.toPx()))
        drawText(t2, topLeft = Offset(c.x - t2.size.width / 2f, tl.y + hB - t2.size.height - 11.dp.toPx()))
    }
}
