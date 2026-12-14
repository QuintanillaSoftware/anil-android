package com.quintanillasoftware.anil.ui

import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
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
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.first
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
private fun lookOf(tier: Int): Look = when (val th = themeOf(tier)) {
    0 -> Look(Color(0xFF5E8F45), Color(0xFF8FBF6E))      // campo de jiquilite, mañana
    1 -> Look(Color(0xFF8A5C3E), Color(0xFFC28E60))      // pilas de fermento, adobe
    2 -> Look(Color(0xFF3E7C8C), Color(0xFF79B4C2))      // río del enjuague, mediodía
    3 -> Look(Color(0xFFB0627A), Color(0xFFF0A868))      // tendedero, atardecer
    4 -> Look(Color(0xFF141B40), Color(0xFF2A3570))      // noche de volcanes
    else -> newLook(th).let { Look(it.first, it.second) } // v0.8.0: lugares del 151 al 300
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
    fun placeName(k: Int) = places[themeOf(k).coerceAtMost(places.size - 1)]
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
    // Si no hubo avance, el añil corre igual desde la compuerta hasta tu pila (la "habilita").
    val front = remember { Animatable(if (d.mapSeen < d.nextLevel) d.mapSeen.toFloat() else d.nextLevel - 0.75f) }
    var pressed by remember { mutableStateOf(-1 to 0L) }
    var shake by remember { mutableStateOf(-1 to 0L) }
    var toast by remember { mutableStateOf<Pair<String, Long>?>(null) }
    val lockedMsg = stringResource(R.string.map_locked)
    val gateMsg = stringResource(R.string.page_locked, count)
    val readyMsg = stringResource(R.string.map_bundle_ready)
    val doneMsg = stringResource(R.string.map_bundle_done)
    val mapDesc = stringResource(R.string.a11y_map, d.nextLevel + 1, d.totalStars)
    val playLabel = stringResource(R.string.a11y_map_play, d.nextLevel + 1)

    fun nodeY(s: Float) = totalPx - botPx - (s + 0.5f) * stepPx
    fun nodeXf(s: Float) = 0.5f + 0.27f * sin(s * 0.82f)

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val viewPx = with(density) { maxHeight.toPx() }
        LaunchedEffect(Unit) {
            // Espera a que el mapa tenga su largo y centra la pila donde quedó el añil.
            snapshotFlow { scroll.maxValue }.first { it in 1 until Int.MAX_VALUE }
            val target = nodeY(front.value) - viewPx * 0.5f
            scroll.scrollTo(target.toInt().coerceIn(0, scroll.maxValue))
            delay(450)
            val dist = d.nextLevel - front.value
            launch { front.animateTo(d.nextLevel.toFloat(), tween((900 + 650 * minOf(dist, 4f)).toInt(), easing = FastOutSlowInEasing)) }
            SoundPlayer.play(Sfx.SPLASH)
            val goal = nodeY(d.nextLevel.toFloat()) - viewPx * 0.5f
            if (abs(goal - scroll.value) > 4f) scroll.animateScrollTo(goal.toInt().coerceIn(0, scroll.maxValue), tween(1400))
            delay(700)
            SoundPlayer.play(Sfx.AIR)
            vm.markMapSeen()
        }

        Box(Modifier.fillMaxSize().verticalScroll(scroll)) {
            Canvas(
                Modifier.fillMaxWidth().height(totalDp)
                    // v0.7.0: con TalkBack el mapa se lee y tiene la acción "Jugar el nivel N".
                    .semantics {
                        contentDescription = mapDesc
                        customActions = listOf(CustomAccessibilityAction(playLabel) { vm.openLevel(d.nextLevel); true })
                    }
                    .pointerInput(d) {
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
                drawPeople(now, sLo, sHi, ::nodeY, ::nodeXf, P)
                drawChannel(now, sLo, sHi, count, front.value, ::nodeY, ::nodeXf)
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
                    // Cuánto se llenó la pila k con el añil que corre (0 seca, 1 llena).
                    val fill = ((front.value - k + 0.3f) / 0.3f).coerceIn(0f, 1f)
                    val pr = if (pressed.first == k) ((now - pressed.second) / 260f).coerceIn(0f, 1f) else 1f
                    val press = 1f - 0.18f * sin(pr * PI.toFloat())
                    val sh = if (shake.first == k) ((now - shake.second) / 450f).coerceIn(0f, 1f) else 1f
                    val dx = if (sh < 1f) sin(sh * 6 * PI.toFloat()) * 8.dp.toPx() * (1 - sh) else 0f
                    // Al llenarse, la pila "salta".
                    val since = front.value - k
                    val pop = if (since in 0f..0.4f) sin(since / 0.4f * PI.toFloat()) * 0.5f else 0f
                    translate(dx, 0f) {
                        scale(press * (1f + 0.3f * pop), c) {
                            when {
                                k < d.nextLevel && fill >= 1f -> {
                                    val o = orders.getOrPut(k) { Orders.level(k) }
                                    drawDoneNode(c, o, d.stars[k] ?: 0, k, measurer, labels, now)
                                }
                                k <= d.nextLevel -> drawCurrentNode(c, k, measurer, labels, now, fill, k == d.nextLevel)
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
        val tier = themeOf(floor((k + 0.5f) / P).toInt().coerceAtLeast(0))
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
            tier >= 5 -> drawMapSideNew(tier, k, x, y, left, t, u, nodeY(0f) - nodeY(1f))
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

/**
 * Los campesinos del obraje, a los lados del canal: en el campo cortan y
 * cargan jiquilite, en las pilas baten el añil y cargan cántaros, en el río
 * enjuagan telas, en el tendedero las cuelgan y de noche caminan con farol.
 */
private fun DrawScope.drawPeople(now: Long, sLo: Float, sHi: Float, nodeY: (Float) -> Float, nodeXf: (Float) -> Float, P: Int) {
    val t = now / 1000f
    val w = size.width
    val u = 1.25f.dp.toPx()
    for (k in floor(sLo).toInt()..ceil(sHi).toInt()) {
        if (k < -1) continue
        val tier = themeOf(floor((k + 0.5f) / P).toInt().coerceAtLeast(0))
        val y = nodeY(k + 0.5f)
        val left = nodeXf(k + 0.5f) > 0.5f
        val dir = if (left) 1f else -1f
        val xDecor = if (left) w * (0.07f + hm(k, 1) * 0.08f) else w * (0.93f - hm(k, 1) * 0.08f)
        val who = (k * 7 + 3) % 5
        // El que trabaja junto a lo que hay en ese lugar (mata, pila, río, tendedero).
        val work = when (tier) { 0 -> Task.CUT; 1 -> Task.STIR; 2 -> Task.RINSE; 3 -> Task.HANG; 4 -> null; else -> newTasks(tier).first }
        if (work != null && k % 2 == 0) {
            val wx = xDecor + dir * (if (tier == 1) 40f else 26f) * u / 1.25f
            val wy = y + (if (tier == 3) 30f else 22f) * u / 1.25f
            drawCampesino(Offset(wx, wy), u, -dir, 0f, t * 2.6f + k, work, who, skirt = tier == 2 || (tier == 3 && k % 4 == 0))
        }
        // El que camina de ida y vuelta, con su carga.
        if (k % 2 == 1 || work == null) {
            val walkTask = when (tier) { 0 -> Task.CARRY_LEAVES; 1 -> Task.CARRY_JAR; 2, 3 -> Task.CARRY_CLOTH; 4 -> Task.LANTERN; else -> newTasks(tier).second }
            val x0 = if (left) w * 0.03f else w * 0.72f
            val x1 = if (left) w * 0.28f else w * 0.97f
            drawWalker(x0, x1, y + 46f * u / 1.25f, u, t, 22f * u, hm(k, 9), walkTask, who + 1, skirt = k % 3 == 0)
        }
    }
}

private fun label(m: androidx.compose.ui.text.TextMeasurer, cache: HashMap<String, TextLayoutResult>, key: String, text: String, size: Int, color: Color, bold: Boolean = true): TextLayoutResult =
    cache.getOrPut(key) {
        m.measure(text, TextStyle(fontFamily = Lexend, fontSize = size.sp, color = color, fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal))
    }

private fun DrawScope.drawCentered(l: TextLayoutResult, c: Offset) {
    drawText(l, topLeft = Offset(c.x - l.size.width / 2f, c.y - l.size.height / 2f))
}

private val StoneDark = Color(0xFF6E665A)
private val Stone = Color(0xFF9A9080)
private val StoneLight = Color(0xFFB9AE9A)
private val DryBed = Color(0xFFCFC3AC)
private val Liquid = Color(0xFF223A80)
private val LiquidLight = Color(0xFF3A5BB0)

/**
 * El canal de piedra que une las pilas. El añil corre por él desde la pila
 * madre (abajo) hasta [front]: corriente con brillos y espuma que avanzan, y
 * la punta verde que en el aire se vuelve azul. Lo que falta está seco.
 */
private fun DrawScope.drawChannel(now: Long, sLo: Float, sHi: Float, count: Int, front: Float, nodeY: (Float) -> Float, nodeXf: (Float) -> Float) {
    val w = size.width
    val wide = 22.dp.toPx()
    val a = maxOf(sLo - 1f, -1.6f)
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
    // Muro de piedra con su sombra, borde claro y lecho seco.
    drawPath(all, Color(0x40000000), style = Stroke(wide + 16.dp.toPx(), cap = StrokeCap.Round))
    drawPath(all, StoneDark, style = Stroke(wide + 12.dp.toPx(), cap = StrokeCap.Round))
    drawPath(all, Stone, style = Stroke(wide + 8.dp.toPx(), cap = StrokeCap.Round))
    drawPath(all, DryBed, style = Stroke(wide, cap = StrokeCap.Round))
    // Juntas de las piedras del muro (fijas al canal).
    var s = ceil(a / 0.2f) * 0.2f
    while (s < b) {
        val p0 = pt(s); val p1 = pt(s + 0.03f)
        val dx = p1.x - p0.x; val dy = p1.y - p0.y
        val len = sqrt(dx * dx + dy * dy).coerceAtLeast(0.001f)
        val nx = -dy / len; val ny = dx / len
        val r0 = wide / 2; val r1 = wide / 2 + 6.dp.toPx()
        drawLine(StoneDark, Offset(p0.x + nx * r0, p0.y + ny * r0), Offset(p0.x + nx * r1, p0.y + ny * r1), 1.2.dp.toPx())
        drawLine(StoneDark, Offset(p0.x - nx * r0, p0.y - ny * r0), Offset(p0.x - nx * r1, p0.y - ny * r1), 1.2.dp.toPx())
        s += 0.2f
    }
    // El añil que corre.
    val end = minOf(front, b)
    if (end > a) {
        drawPath(pathOf(a, end), Liquid, style = Stroke(wide - 2.dp.toPx(), cap = StrokeCap.Round))
        // Corriente: rayitas claras que avanzan hacia arriba del mapa.
        val flow = (now / 1000f) * 0.7f
        var q = floor((a - flow) / 0.18f) * 0.18f + flow
        while (q < end) {
            if (q > a) {
                val p0 = pt(q); val p1 = pt(minOf(end, q + 0.06f))
                val k = (q * 37f).toInt()
                val off = ((k % 3) - 1) * wide * 0.22f
                val dx = p1.x - p0.x; val dy = p1.y - p0.y
                val len = sqrt(dx * dx + dy * dy).coerceAtLeast(0.001f)
                val nx = -dy / len * off; val ny = dx / len * off
                drawLine(LiquidLight.copy(alpha = 0.9f), Offset(p0.x + nx, p0.y + ny), Offset(p1.x + nx, p1.y + ny), 2.dp.toPx(), cap = StrokeCap.Round)
            }
            q += 0.18f
        }
        // Burbujitas y flor cobriza que viajan con la corriente.
        var r = floor((a - flow * 0.8f) / 0.45f) * 0.45f + flow * 0.8f
        while (r < end) {
            if (r > a) drawCircle(Color(0xFFB06834).copy(alpha = 0.8f), 2.4.dp.toPx(), pt(r) + Offset(sin(r * 9f) * wide * 0.2f, 0f))
            r += 0.45f
        }
        // Punta fresca: verde amarillento que se oxida a azul.
        val tipLen = 0.45f
        var t = maxOf(a, end - tipLen)
        while (t < end) {
            val f = (t - (end - tipLen)) / tipLen
            drawLine(lerp(Liquid, lerp(Indigo.shades[1], Indigo.Green, 0.75f), f * f), pt(t), pt(minOf(end, t + 0.06f)), wide - 2.dp.toPx(), cap = StrokeCap.Butt)
            t += 0.05f
        }
        // Espuma en el frente.
        val fp = pt(end)
        for (k in 0 until 5) {
            val ang = k * 1.3f + now / 300f
            drawCircle(Color(0xFFF0BE78).copy(alpha = 0.85f), (3f + (k % 2) * 1.5f).dp.toPx(), fp + Offset(cos(ang) * wide * 0.3f, sin(ang) * wide * 0.15f))
        }
    }
    // La pila madre, abajo de todo, de donde sale el añil.
    val src = pt(-1.6f)
    if (-1.6f in sLo - 1..sHi + 1) {
        val rw = 70.dp.toPx(); val rh = 34.dp.toPx()
        drawOval(Color(0x40000000), Offset(src.x - rw - 4.dp.toPx(), src.y - rh + 6.dp.toPx()), Size(rw * 2 + 8.dp.toPx(), rh * 2))
        drawOval(StoneDark, Offset(src.x - rw, src.y - rh), Size(rw * 2, rh * 2))
        drawOval(Stone, Offset(src.x - rw + 4.dp.toPx(), src.y - rh + 3.dp.toPx()), Size(rw * 2 - 8.dp.toPx(), rh * 2 - 6.dp.toPx()))
        drawOval(Liquid, Offset(src.x - rw + 12.dp.toPx(), src.y - rh + 9.dp.toPx()), Size(rw * 2 - 24.dp.toPx(), rh * 2 - 18.dp.toPx()))
        for (k in 0 until 8) {
            val p = ((now / 1000f * 0.6f + k * 0.125f) % 1f)
            drawCircle(Color(0xFFC8D7FF).copy(alpha = 0.6f * (1 - p)), (2 + p * 5).dp.toPx(), src + Offset(sin(k * 2.1f) * rw * 0.6f, cos(k * 1.7f) * rh * 0.4f), style = Stroke(1.2.dp.toPx()))
        }
        for (k in 0 until 7) drawCircle(Color(0xFFB06834), (4 + k % 3).dp.toPx(), src + Offset(-rw * 0.5f + k * rw * 0.17f + sin(now / 900f + k) * 3f, -rh * 0.35f + (k % 2) * 6f))
    }
    // Compuertas de madera antes de cada pila: se levantan cuando llega el añil.
    for (k in maxOf(1, floor(a).toInt())..minOf(count - 1, ceil(b).toInt())) {
        val gs = k - 0.42f
        val p0 = pt(gs); val p1 = pt(gs + 0.03f)
        val dx = p1.x - p0.x; val dy = p1.y - p0.y
        val len = sqrt(dx * dx + dy * dy).coerceAtLeast(0.001f)
        val nx = -dy / len; val ny = dx / len
        val half = wide / 2 + 7.dp.toPx()
        val open = ((front - (k - 0.62f)) / 0.22f).coerceIn(0f, 1f)
        // Postes.
        drawCircle(Color(0xFF5C3A24), 3.5.dp.toPx(), Offset(p0.x + nx * half, p0.y + ny * half))
        drawCircle(Color(0xFF5C3A24), 3.5.dp.toPx(), Offset(p0.x - nx * half, p0.y - ny * half))
        // La tabla: cerrada cruza el canal; abierta queda levantada (más angosta y corrida).
        val lift = open * 9.dp.toPx()
        val col = Color(0xFF8A5A30).copy(alpha = 1f - open * 0.55f)
        drawLine(col, Offset(p0.x + nx * half - dx / len * lift, p0.y + ny * half - dy / len * lift), Offset(p0.x - nx * half - dx / len * lift, p0.y - ny * half - dy / len * lift), (5f - open * 2f).dp.toPx(), cap = StrokeCap.Round)
    }
}

/** Una pila de piedra cuadrada (vista desde arriba). Devuelve el rectángulo interior. */
private fun DrawScope.basin(c: Offset, z: Float): Pair<Offset, Float> {
    val rim = 7.dp.toPx()
    val outer = z + rim * 2
    drawRoundRect(Color(0x55000000), Offset(c.x - outer / 2 + 3.dp.toPx(), c.y - outer / 2 + 5.dp.toPx()), Size(outer, outer), CornerRadius(12.dp.toPx()))
    drawRoundRect(StoneDark, Offset(c.x - outer / 2, c.y - outer / 2), Size(outer, outer), CornerRadius(12.dp.toPx()))
    drawRoundRect(StoneLight, Offset(c.x - outer / 2 + 2.dp.toPx(), c.y - outer / 2 + 2.dp.toPx()), Size(outer - 4.dp.toPx(), outer - 4.dp.toPx()), CornerRadius(10.dp.toPx()))
    // Juntas de las piedras.
    drawLine(Stone, Offset(c.x, c.y - outer / 2 + 2.dp.toPx()), Offset(c.x, c.y - z / 2), 1.dp.toPx())
    drawLine(Stone, Offset(c.x, c.y + z / 2), Offset(c.x, c.y + outer / 2 - 2.dp.toPx()), 1.dp.toPx())
    drawLine(Stone, Offset(c.x - outer / 2 + 2.dp.toPx(), c.y), Offset(c.x - z / 2, c.y), 1.dp.toPx())
    drawLine(Stone, Offset(c.x + z / 2, c.y), Offset(c.x + outer / 2 - 2.dp.toPx(), c.y), 1.dp.toPx())
    val tl = Offset(c.x - z / 2, c.y - z / 2)
    drawRoundRect(DryBed, tl, Size(z, z), CornerRadius(6.dp.toPx()))
    return tl to z
}

private fun DrawScope.ripples(c: Offset, z: Float, now: Long, k: Int) {
    for (j in 0 until 2) {
        val p = ((now / 2200f + j * 0.5f + k * 0.13f) % 1f)
        drawCircle(Color.White.copy(alpha = 0.22f * (1 - p)), z * (0.12f + 0.4f * p), c + Offset(sin(k * 1.7f) * z * 0.15f, cos(k * 2.3f) * z * 0.15f), style = Stroke(1.5.dp.toPx()))
    }
}

/** Nivel ganado: pila llena de añil con la tela que teñiste remojando, y sus estrellas. */
private fun DrawScope.drawDoneNode(c: Offset, o: Order, stars: Int, k: Int, m: androidx.compose.ui.text.TextMeasurer, cache: HashMap<String, TextLayoutResult>, now: Long) {
    val z = 56.dp.toPx()
    val (tl, _) = basin(c, z)
    drawRoundRect(Liquid, tl, Size(z, z), CornerRadius(6.dp.toPx()))
    // La tela flota y se mece un poquito en el añil.
    val cz = z * 0.78f
    val ang = sin(now / 1100f + k) * 4f
    val cc = c + Offset(sin(now / 1500f + k) * 1.5.dp.toPx(), cos(now / 1300f + k) * 1.5.dp.toPx())
    rotate(ang, cc) {
        val ctl = Offset(cc.x - cz / 2, cc.y - cz / 2)
        val cell = cz / o.n
        for (i in o.target.indices) drawRect(Indigo.shades[o.target[i]], Offset(ctl.x + (i % o.n) * cell, ctl.y + (i / o.n) * cell), Size(cell + 0.6f, cell + 0.6f))
        drawRect(Color(0x33223A80), ctl, Size(cz, cz))
    }
    ripples(c, z, now, k)
    // Número.
    val num = label(m, cache, "n$k", "${k + 1}", 12, Workshop.BgBottom)
    val bc = Offset(tl.x - 5.dp.toPx(), tl.y - 5.dp.toPx())
    drawCircle(Workshop.Gold, 11.dp.toPx(), bc)
    drawCentered(num, bc)
    // Estrellas debajo.
    for (j in 0 until 3) {
        val sc = Offset(c.x + (j - 1) * 17.dp.toPx(), c.y + z / 2 + 19.dp.toPx() - (if (j == 1) 3.dp.toPx() else 0f))
        if (j < stars) {
            drawStar(sc + Offset(1.dp.toPx(), 1.5.dp.toPx()), 8.dp.toPx(), Color(0x66000000))
            drawStar(sc, 8.dp.toPx(), Workshop.Gold)
        } else drawStar(sc, 7.dp.toPx(), Color(0xCCF3ECDC), outline = true)
    }
}

/** La pila que toca: se llena con el añil que corre ([fill]) y queda latiendo en dorado. */
private fun DrawScope.drawCurrentNode(c: Offset, k: Int, m: androidx.compose.ui.text.TextMeasurer, cache: HashMap<String, TextLayoutResult>, now: Long, fill: Float, current: Boolean) {
    val z = 62.dp.toPx()
    val beat = 0.5f + 0.5f * sin(now / 260f)
    if (fill >= 1f && current) drawCircle(Brush.radialGradient(listOf(Workshop.Gold.copy(alpha = 0.6f * (0.6f + 0.4f * beat)), Color.Transparent), c, z * 1.25f), z * 1.25f, c)
    val (tl, _) = basin(c, z)
    if (fill > 0f) {
        // El añil entra por abajo y sube hasta llenarla; la punta llega verde.
        val h = z * fill
        val col = lerp(lerp(Indigo.shades[1], Indigo.Green, 0.6f), Liquid, fill)
        drawRoundRect(col, Offset(tl.x, tl.y + z - h), Size(z, h), CornerRadius(6.dp.toPx()))
        for (j in 0 until 6) drawCircle(Color(0xFFF0BE78).copy(alpha = 0.8f * (1 - fill * 0.6f)), 3.dp.toPx(), Offset(tl.x + z * (j + 0.5f) / 6, tl.y + z - h + sin(now / 200f + j) * 2f))
        if (fill >= 1f) ripples(c, z, now, k)
    }
    if (current) drawRoundRect(
        Workshop.Gold, tl - Offset(3.dp.toPx(), 3.dp.toPx()), Size(z + 6.dp.toPx(), z + 6.dp.toPx()), CornerRadius(8.dp.toPx()),
        style = Stroke(3.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 5.dp.toPx()), (now / 30f) % 13f)),
    )
    drawCentered(label(m, cache, if (fill >= 1f) "cw$k" else "cd$k", "${k + 1}", 22, if (fill >= 0.6f) Workshop.Text else Workshop.BgBottom), c)
}

/** Pila cerrada: seca, con su número tallado en la piedra. */
private fun DrawScope.drawLockedNode(c: Offset, k: Int, m: androidx.compose.ui.text.TextMeasurer, cache: HashMap<String, TextLayoutResult>) {
    val z = 40.dp.toPx()
    val (tl, _) = basin(c, z)
    // Grietas del lecho seco.
    drawLine(Color(0x33604A30), tl + Offset(z * 0.2f, z * 0.3f), tl + Offset(z * 0.45f, z * 0.5f), 1.dp.toPx())
    drawLine(Color(0x33604A30), tl + Offset(z * 0.45f, z * 0.5f), tl + Offset(z * 0.4f, z * 0.8f), 1.dp.toPx())
    drawLine(Color(0x33604A30), tl + Offset(z * 0.45f, z * 0.5f), tl + Offset(z * 0.8f, z * 0.6f), 1.dp.toPx())
    drawCentered(label(m, cache, "l$k", "${k + 1}", 14, Color(0xCC5C4A36)), c)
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
