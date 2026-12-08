package com.quintanillasoftware.anil.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quintanillasoftware.anil.GameViewModel
import com.quintanillasoftware.anil.HINTS_PER_LEVEL
import com.quintanillasoftware.anil.core.Op
import com.quintanillasoftware.anil.Mode
import com.quintanillasoftware.anil.R
import com.quintanillasoftware.anil.Screen
import com.quintanillasoftware.anil.core.Orders
import com.quintanillasoftware.anil.nowMs
import kotlin.math.sin

@Composable
fun AppRoot(vm: GameViewModel) {
    Box(Modifier.fillMaxSize().background(Workshop.background).safeDrawingPadding()) {
        when (vm.screen) {
            Screen.HOME -> HomeScreen(vm)
            Screen.LEVELS -> LevelsScreen(vm)
            Screen.GAME -> GameScreen(vm)
        }
    }
}

// ---------------------------------------------------------------- Piezas comunes
@Composable
fun Pill(
    text: String, modifier: Modifier = Modifier, primary: Boolean = false, on: Boolean = false,
    enabled: Boolean = true, glow: Boolean = false, onClick: () -> Unit,
) {
    val bg = when { primary -> Workshop.Gold; on -> Workshop.Text; else -> Workshop.Surface }
    val fg = if (primary || on) Workshop.BgBottom else Workshop.Text
    // "Destello": el botón que hay que tocar late y se rodea de dorado.
    val pulse = if (glow) {
        val tr = rememberInfiniteTransition(label = "destello")
        tr.animateFloat(0f, 1f, infiniteRepeatable(tween(650), RepeatMode.Reverse), label = "p")
    } else null
    Box(
        modifier
            .graphicsLayer { val p = pulse?.value ?: 0f; scaleX = 1f + 0.07f * p; scaleY = 1f + 0.07f * p }
            .then(if (pulse != null) Modifier.border(3.dp, Workshop.Gold.copy(alpha = 0.55f + 0.45f * (pulse.value)), RoundedCornerShape(16.dp)).padding(3.dp) else Modifier)
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bg.copy(alpha = if (enabled) 1f else 0.4f))
            .border(1.5.dp, if (primary || on) bg else Workshop.Line, RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = fg.copy(alpha = if (enabled) 1f else 0.6f), fontWeight = FontWeight.SemiBold, fontSize = 15.sp, textAlign = TextAlign.Center)
    }
}

/** Dibuja un diseño de tela n×n. [compare] marca en dorado los cuadros distintos. */
fun DrawScope.drawPattern(shades: List<Int>, n: Int, compare: List<Int>? = null) {
    val z = size.width / n
    for (i in shades.indices) {
        val tl = Offset((i % n) * z, (i / n) * z)
        drawRect(Indigo.shades[shades[i]], tl, Size(z + 0.5f, z + 0.5f))
        if (compare != null && compare[i] != shades[i]) drawRect(Workshop.Gold, tl + Offset(2f, 2f), Size(z - 4f, z - 4f), style = Stroke(3f))
    }
}

@Composable
fun PatternView(shades: List<Int>, n: Int, modifier: Modifier, compare: List<Int>? = null) {
    Canvas(modifier.aspectRatio(1f).clip(RoundedCornerShape(8.dp))) { drawPattern(shades, n, compare) }
}

/** Reloj por cuadro. Léelo dentro de un dibujo para no recomponer la pantalla entera. */
@Composable
private fun frameClock(): State<Long> {
    val f = remember { mutableLongStateOf(nowMs()) }
    LaunchedEffect(Unit) { while (true) withFrameMillis { f.longValue = nowMs() } }
    return f
}

// ---------------------------------------------------------------- Portada
@Composable
fun HomeScreen(vm: GameViewModel) {
    val d = vm.data
    val showcase = remember { listOf(Orders.level(6), Orders.level(14), Orders.level(25)) }
    val doneToday = d.dailyBest[vm.today()]
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        DryingLine(showcase, Modifier.fillMaxWidth().height(250.dp))
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineLarge, color = Workshop.Text, fontSize = 52.sp)
        Text(stringResource(R.string.tagline), style = MaterialTheme.typography.titleMedium, color = Workshop.Gold)
        Spacer(Modifier.height(4.dp))
        Pill(if (d.nextLevel == 0) stringResource(R.string.play_first) else stringResource(R.string.play_path, d.nextLevel + 1), Modifier.fillMaxWidth(), primary = true) { vm.openLevel(d.nextLevel) }
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Workshop.Surface).clickable { vm.openDaily() }.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(stringResource(R.string.daily_title), style = MaterialTheme.typography.titleMedium, color = Workshop.Text)
            Text(
                if (doneToday != null) stringResource(R.string.daily_done, doneToday) else stringResource(R.string.daily_play),
                color = Workshop.Mist, fontSize = 15.sp,
            )
            if (d.streak > 0) Text(stringResource(R.string.streak, d.streak), color = Workshop.Gold, fontSize = 14.sp)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill(stringResource(R.string.levels), Modifier.weight(1f)) { vm.screen = Screen.LEVELS }
            Pill(stringResource(if (d.sound) R.string.sound_on else R.string.sound_off), Modifier.weight(1f)) { vm.toggleSound() }
        }
        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.fact), color = Workshop.Mist, fontSize = 14.sp, textAlign = TextAlign.Center)
        Text(stringResource(R.string.studio), color = Workshop.Mist.copy(alpha = 0.7f), fontSize = 13.sp)
    }
}

/** Telas teñidas secándose en un lazo, meciéndose con el viento, sobre la tina. */
@Composable
fun DryingLine(cloths: List<com.quintanillasoftware.anil.core.Order>, modifier: Modifier) {
    val clock = frameClock()
    Canvas(modifier) {
        val now = clock.value
        val w = size.width
        val h = size.height
        val lineY = h * 0.12f
        val sag = Path().apply { moveTo(0f, lineY - 10f); quadraticTo(w / 2, lineY + 22f, w, lineY - 10f) }
        drawPath(sag, Workshop.CordLight, style = Stroke(3f))
        val cw = minOf(w * 0.27f, h * 0.56f)
        cloths.forEachIndexed { i, o ->
            val cx = w * (0.2f + 0.3f * i)
            val top = lineY - 10f + 32f * (1 - ((cx - w / 2) / (w / 2)).let { it * it }) * 0.5f + 4f
            val ang = sin(now / (900f + i * 170f) + i * 1.7f) * 4.5f
            rotate(ang, Offset(cx, top)) {
                val z = cw / o.n
                // Ondulación: cada fila se desplaza un poco, como tela al viento.
                for (y in 0 until o.n) {
                    val wave = sin(now / 350f + y * 0.6f + i) * (y + 1) * 0.5f
                    for (x in 0 until o.n) {
                        drawRect(Indigo.shades[o.target[y * o.n + x]], Offset(cx - cw / 2 + x * z + wave, top + y * z), Size(z + 0.6f, z + 0.6f))
                    }
                }
                drawRect(Color(0xFFB07A44), Offset(cx - cw * 0.3f, top - 8f), Size(7f, 18f))
                drawRect(Color(0xFFB07A44), Offset(cx + cw * 0.3f - 7f, top - 8f), Size(7f, 18f))
            }
        }
        // La tina con su flor cobriza.
        val vy = h * 0.86f
        drawRect(Workshop.Wood, Offset(w * 0.05f, vy - 4f), Size(w * 0.9f, 8f))
        drawRect(Brush.verticalGradient(listOf(Color(0xFF1C2A6E), Color(0xFF0A1030)), vy, h), Offset(w * 0.07f, vy + 4f), Size(w * 0.86f, h - vy - 4f))
        for (k in 0 until 18) {
            val fx = w * 0.09f + ((k * 0.381f) % 1f) * w * 0.82f + sin(now / 1300f + k) * 5f
            val r = 3f + ((k * 0.53f) % 1f) * 5f
            drawOval(Color(0xFFB06834), Offset(fx - r, vy + 5f - r * 0.5f), Size(r * 2, r))
        }
    }
}

// ---------------------------------------------------------------- Niveles
@Composable
fun LevelsScreen(vm: GameViewModel) {
    BackHandler { vm.screen = Screen.HOME }
    val d = vm.data
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Pill(stringResource(R.string.back)) { vm.screen = Screen.HOME }
            Spacer(Modifier.width(12.dp))
            Text(stringResource(R.string.levels), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            Text(stringResource(R.string.stars_total, d.totalStars), color = Workshop.Gold, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(12.dp))
        LazyVerticalGrid(GridCells.Fixed(5), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(maxOf(30, d.nextLevel + 10)) { i ->
                val open = i <= d.nextLevel
                val stars = d.stars[i] ?: 0
                Column(
                    Modifier.aspectRatio(1f).clip(RoundedCornerShape(12.dp))
                        .background(if (open) Workshop.Surface else Workshop.Surface.copy(alpha = 0.35f))
                        .clickable(enabled = open) { vm.openLevel(i) },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                ) {
                    Text("${i + 1}", color = if (open) Workshop.Text else Workshop.Mist.copy(alpha = 0.4f), fontWeight = FontWeight.SemiBold)
                    if (stars > 0) Text("★".repeat(stars), color = Workshop.Gold, fontSize = 11.sp)
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Juego
@Composable
fun GameScreen(vm: GameViewModel) {
    val o = vm.order ?: return
    BackHandler { if (!vm.opening) vm.screen = Screen.HOME }
    var big by remember { mutableStateOf(false) }
    val who = stringArrayResource(R.array.who)
    val what = stringArrayResource(R.array.what)
    val beatT = rememberInfiniteTransition(label = "encargo")
    val beat by beatT.animateFloat(1f, 1.05f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "latido")
    var nudgeOn by remember { mutableStateOf(false) }
    LaunchedEffect(vm.nudge) { if (vm.nudge != null) { nudgeOn = true; kotlinx.coroutines.delay(2600); nudgeOn = false } }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Pill("‹", Modifier.width(48.dp)) { if (!vm.opening) vm.screen = Screen.HOME }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        if (vm.levelIndex >= 0) stringResource(R.string.level_n, vm.levelIndex + 1) else stringResource(R.string.daily_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(stringResource(R.string.order_from, who[o.who], what[o.what]), color = Workshop.Mist, fontSize = 13.sp, maxLines = 1)
                    Text(stringResource(R.string.moves_par, vm.moves, o.par), color = Workshop.Gold, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    // El encargo late suave para invitar a tocarlo.
                    PatternView(o.target, o.n, Modifier.size(64.dp).graphicsLayer { scaleX = beat; scaleY = beat }.border(2.dp, Workshop.Gold, RoundedCornerShape(8.dp)).clickable { big = true })
                    Text(stringResource(R.string.order), color = Workshop.Gold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            val nudge = vm.nudge
            val cOp = vm.coachOp
            val needMode = when (cOp) { is Op.Fold -> Mode.FOLD; is Op.Tie -> Mode.TIE; is Op.Dip -> Mode.DYE; else -> null }
            val modeName = mapOf(Mode.FOLD to R.string.mode_fold, Mode.TIE to R.string.mode_tie, Mode.DYE to R.string.mode_dye)
            val coachText: String? = when {
                vm.hintIntro -> stringResource(R.string.hint_intro)
                vm.coachStep == null -> null
                vm.coachOpen -> stringResource(R.string.coach_open)
                cOp == Op.Rotate -> stringResource(R.string.coach_rotate)
                needMode != null && needMode != vm.mode -> stringResource(R.string.coach_tap_mode, stringResource(modeName.getValue(needMode)))
                cOp is Op.Fold -> stringResource(R.string.coach_fold)
                cOp is Op.Tie -> stringResource(R.string.coach_tie)
                else -> stringResource(R.string.coach_dip)
            }
            val lesson = if (o.tutorial >= 0) stringResource(listOf(R.string.tut_0, R.string.tut_1, R.string.tut_2, R.string.tut_3, R.string.tut_4, R.string.tut_5)[o.tutorial]) else null
            val main = when {
                nudge != null && nudgeOn -> stringResource(nudge.first)
                coachText != null -> coachText
                lesson != null -> lesson
                else -> stringResource(when (vm.mode) { Mode.FOLD -> R.string.hint_fold; Mode.TIE -> R.string.hint_tie; Mode.DYE -> R.string.hint_dye })
            }
            Row(
                Modifier.padding(horizontal = 12.dp, vertical = 6.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp))
                    .background(if (coachText != null) Workshop.Gold.copy(alpha = 0.16f) else Workshop.Surface).padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(main, fontSize = 15.sp, color = Workshop.Text, fontWeight = if (coachText != null) FontWeight.SemiBold else FontWeight.Normal)
                    if (coachText != null && lesson != null && !vm.hintIntro) Text(lesson, fontSize = 13.sp, color = Workshop.Mist)
                }
                if (!vm.guided) {
                    Spacer(Modifier.width(8.dp))
                    Pill(
                        stringResource(R.string.hint_btn, if (vm.hintIntro) HINTS_PER_LEVEL else vm.hintsLeft),
                        primary = vm.hintIntro, glow = vm.hintIntro, enabled = vm.hintIntro || vm.hintsLeft > 0,
                    ) { vm.hint() }
                }
            }
            ClothStage(vm, Modifier.weight(1f).fillMaxWidth())
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(Mode.FOLD to R.string.mode_fold, Mode.TIE to R.string.mode_tie, Mode.DYE to R.string.mode_dye).forEach { (m, r) ->
                    Pill(stringResource(r), Modifier.weight(1f), on = vm.mode == m, glow = needMode == m && vm.mode != m) { vm.mode = m }
                }
            }
            Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Pill("↶", Modifier.width(52.dp), enabled = vm.canUndo && !vm.busy && !vm.guided) { vm.undo() }
                Pill("↺", Modifier.width(52.dp), enabled = !vm.opening) { vm.restart() }
                Pill(stringResource(R.string.rotate), Modifier.weight(1f), enabled = !vm.busy, glow = cOp == Op.Rotate && !vm.hintIntro) { vm.act(com.quintanillasoftware.anil.core.Op.Rotate) }
                Pill(stringResource(R.string.open), Modifier.weight(1.6f), primary = true, enabled = !vm.busy, glow = vm.coachOpen) { vm.open() }
            }
        }
        if (big) {
            Box(Modifier.fillMaxSize().background(Color(0xDD0A0E22)).clickable { big = false }, contentAlignment = Alignment.Center) {
                Column(Modifier.padding(24.dp).clip(RoundedCornerShape(18.dp)).background(Workshop.Surface).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.order), style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(12.dp))
                    PatternView(o.target, o.n, Modifier.size(280.dp))
                    Spacer(Modifier.height(12.dp))
                    Pill(stringResource(R.string.close_big), Modifier.fillMaxWidth()) { big = false }
                }
            }
        }
        vm.outcome?.let { ResultCard(vm, it) }
    }
}

@Composable
private fun ResultCard(vm: GameViewModel, r: com.quintanillasoftware.anil.Outcome) {
    val o = vm.order ?: return
    val pops = remember(r) { List(3) { Animatable(0f) } }
    LaunchedEffect(r) {
        pops.forEachIndexed { i, a ->
            kotlinx.coroutines.delay(if (i == 0) 250L else 220L)
            a.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
        }
    }
    Box(Modifier.fillMaxSize().background(Color(0xDB0A0E22)), contentAlignment = Alignment.Center) {
        Column(
            Modifier.padding(20.dp).widthIn(max = 420.dp).clip(RoundedCornerShape(20.dp)).background(Workshop.Surface).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                stringResource(if (!r.ok) R.string.res_miss else if (r.moves < r.par) R.string.res_better else R.string.res_ok),
                style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center,
            )
            if (r.ok) Row {
                for (i in 0 until 3) Text(
                    if (i < r.stars) "★" else "☆", fontSize = 42.sp, color = Workshop.Gold,
                    modifier = Modifier.padding(horizontal = 4.dp).scale(pops[i].value),
                )
            }
            Text(
                if (r.ok) stringResource(R.string.res_moves, r.moves, r.par) + (if (r.stars < 3) " " + stringResource(R.string.res_par, r.par) else "")
                else stringResource(R.string.res_miss_body),
                color = Workshop.Mist, fontSize = 15.sp, textAlign = TextAlign.Center,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.order), color = Workshop.Mist, fontSize = 13.sp)
                    PatternView(o.target, o.n, Modifier.fillMaxWidth())
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.yours), color = Workshop.Mist, fontSize = 13.sp)
                    PatternView(r.mine, o.n, Modifier.fillMaxWidth(), compare = if (r.ok) null else o.target)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill(stringResource(if (r.ok) R.string.again else R.string.try_again), Modifier.weight(1f)) { vm.dismissOutcome(false) }
                if (r.ok) Pill(
                    stringResource(if (vm.levelIndex >= 0) R.string.next_level else R.string.home), Modifier.weight(1f), primary = true,
                ) { vm.dismissOutcome(true) }
            }
        }
    }
}
