package com.quintanillasoftware.anil.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quintanillasoftware.anil.GameViewModel
import com.quintanillasoftware.anil.R
import com.quintanillasoftware.anil.Screen
import com.quintanillasoftware.anil.audio.Sfx
import com.quintanillasoftware.anil.audio.SoundPlayer
import com.quintanillasoftware.anil.core.Achievements
import com.quintanillasoftware.anil.nowMs
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/*
 * v0.10.0: Cuaderno del tintorero rediseñado. "La libreta de muestras a la luz
 * del candil": de noche, sobre la mesa de tablones del taller, el cuaderno son
 * hojas de papel crudo cosidas con hilo de añil. Un candil de barro se mece
 * arriba con su llama, su luz respira sobre el papel y tres palomillas lo
 * rondan. Tocar un espacio vacío deja caer una gota de añil (y una palomilla
 * vuela a verla).
 *
 * Cada número tiene su dibujo a tinta y su animación; cada logro es una
 * muestra de tela clavada con alfiler: el añil sube según el avance, el dibujo
 * de amarrado aparece al ganarlo y el avance es una costura con su aguja.
 * Los números, los logros y los textos son los mismos de antes.
 */

private val Paper = Color(0xFFF3ECDC)
private val Ink = Color(0xFF223A80)
private val InkTitle = Color(0xFF1F2A5C)
private val InkSoft = Color(0xFF4F4A66)
private val InkGrey = Color(0xFF3D3A52)
private val Pencil = Color(0xFF8E8799)
private val Clay = Color(0xFFB5653A)
private val Flame = Color(0xFFE8893A)
private val GoldDark = Color(0xFFA8741A)
private val Raw = Color(0xFFEFE6D2)
private const val TAU = (2 * PI).toFloat()

/** Gotas de añil donde se toca y la palomilla que va a verlas. */
private class NotebookFx {
    class Drop(val p: Offset, val t: Long)
    val drops = mutableStateListOf<Drop>()
    var moth by mutableStateOf<Drop?>(null)
    fun tap(p: Offset) {
        val now = nowMs()
        drops.removeAll { now - it.t > 1900 }
        if (drops.size < 8) drops += Drop(p, now)
        moth = Drop(p, now)
    }
}

/** Animación de un toque: cuándo empezó (0 = ninguna). */
private class Taps {
    val start = mutableStateMapOf<Int, Long>()
    fun hit(key: Int, ms: Long): Boolean {
        val s = start[key] ?: 0L
        if (s != 0L && nowMs() - s < ms) return false
        start[key] = nowMs(); return true
    }
    /** 0..1 mientras dura, -1 si no hay animación. */
    fun k(key: Int, ms: Long, now: Long): Float {
        val s = start[key] ?: return -1f
        val e = (now - s).toFloat() / ms
        return if (e in 0f..1f) e else -1f
    }
}

@Composable
fun NotebookScreen(vm: GameViewModel) {
    BackHandler { vm.screen = Screen.HOME }
    // Al salir, los logros dejan de marcarse como nuevos.
    DisposableEffect(Unit) { onDispose { vm.clearAchNew() } }
    val clock = rememberSceneClock()
    val scroll = rememberScrollState()
    val fx = remember { NotebookFx() }
    val topInset = WindowInsets.statusBars.getTop(LocalDensity.current).toFloat()
    // Para las capturas: &bajar=N baja la pantalla al N %.
    androidx.compose.runtime.LaunchedEffect(vm.settingsScrollTo) {
        val pct = vm.settingsScrollTo
        if (pct >= 0) { delay(400); scroll.scrollTo(scroll.maxValue * pct / 100); vm.settingsScrollTo = -1 }
    }
    var origin by remember { mutableStateOf(Offset.Zero) }
    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) { drawTable(clock.value / 1000f, scroll.value.toFloat(), topInset) }
        Column(
            Modifier.fillMaxSize()
                .onGloballyPositioned { origin = it.positionInRoot() }
                .pointerInput(Unit) { detectTapGestures { p -> fx.tap(p); SoundPlayer.play(Sfx.SPLASH) } }
                .verticalScroll(scroll)
                .safeDrawingPadding()
                .padding(bottom = 30.dp),
        ) {
            NotebookHeader(vm)
            NotebookPages(vm, clock, scroll)
        }
        Canvas(Modifier.fillMaxSize()) { drawLampLight(clock.value / 1000f, topInset, scroll.value.toFloat(), fx, origin) }
    }
}

@Composable
private fun NotebookHeader(vm: GameViewModel) {
    Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 14.dp)) {
        Row(Modifier.height(60.dp), verticalAlignment = Alignment.CenterVertically) {
            WoodButton(stringResource(R.string.back)) { vm.screen = Screen.HOME }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.nb_title),
            style = TextStyle(
                fontFamily = Lexend, fontSize = 27.sp, fontWeight = FontWeight.SemiBold, color = Workshop.Text, lineHeight = 31.sp,
                shadow = Shadow(Color(0x99000000), Offset(0f, 4f), 12f),
            ),
            modifier = Modifier.semantics { heading() },
        )
        Text(stringResource(R.string.nb_sub), color = Color(0xFFE2C9A0), fontSize = 14.sp)
    }
}

@Composable
private fun NotebookPages(vm: GameViewModel, clock: State<Long>, scroll: ScrollState) {
    val s = vm.stats
    val labels = stringArrayResource(R.array.nb_stat_labels)
    val titles = stringArrayResource(R.array.ach_titles)
    val descs = stringArrayResource(R.array.ach_descs)
    val values = listOf(
        s.levelsWon, s.totalStars, s.perfect, s.underPar, s.cleanWins, s.dailies,
        s.streak, s.bestStreak, s.folds, s.ties, s.dips, s.hintsUsed,
    )
    val done = Achievements.ALL.count { it.done(s) }
    val taps = remember { Taps() }
    val haptic = LocalHapticFeedback.current
    val buzz: () -> Unit = { if (Prefs.haptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
    val rows = remember { arrayOfNulls<LayoutCoordinates>(Achievements.ALL.size) }
    var hl by remember { mutableIntStateOf(-1) }
    var hlAt by remember { mutableLongStateOf(0L) }
    val scope = rememberCoroutineScope()

    // ---------------------------------------------------------------- Tus números
    PaperPage(-0.6f) {
        PageHeading(stringResource(R.string.nb_numbers), 120)
        for (row in values.indices.chunked(3)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (i in row) {
                    StatCell(i, values[i], labels[i], taps, clock, Modifier.weight(1f)) {
                        if (taps.hit(i, 1100)) {
                            SoundPlayer.play(if (i == 1) Sfx.STAR2 else if (i == 10) Sfx.SPLASH else if (i == 9) Sfx.TIE else if (i == 8) Sfx.FOLD else Sfx.TAP)
                            buzz()
                        }
                    }
                }
            }
        }
    }

    // ---------------------------------------------------------------- Herramientas entre las hojas
    Tools(taps, clock)

    // ---------------------------------------------------------------- Logros
    PaperPage(0.4f) {
        PageHeading(stringResource(R.string.nb_achievements, done, Achievements.ALL.size), 150)
        BeadCord(s, clock) { i ->
            val c = rows[i]
            if (c != null && c.isAttached) {
                val y = c.positionInRoot().y
                scope.launch {
                    scroll.animateScrollTo((scroll.value + y - 260f).roundToInt().coerceIn(0, scroll.maxValue))
                    hl = i; hlAt = nowMs()
                    val a = Achievements.ALL[i]
                    if (taps.hit(100 + i, 1600)) {
                        SoundPlayer.play(if (a.done(s)) Sfx.STAR3 else if (a.progress(s) > 0) Sfx.SPLASH else Sfx.TIE)
                    }
                }
            }
            SoundPlayer.play(Sfx.TAP); buzz()
        }
        for (a in Achievements.ALL) {
            AchRow(
                a, s, titles[a.id], descs[a.id], a.id in vm.achNew, taps, clock,
                highlight = { hl == a.id && nowMs() - hlAt < 1800 },
                modifier = Modifier.onGloballyPositioned { rows[a.id] = it },
            ) {
                if (taps.hit(100 + a.id, 1600)) {
                    SoundPlayer.play(if (a.done(s)) Sfx.STAR3 else if (a.progress(s) > 0) Sfx.SPLASH else Sfx.TIE)
                    buzz()
                }
            }
        }
    }
}

/** Hoja de papel crudo, un poco ladeada, con renglones y la costura de añil a la izquierda. */
@Composable
private fun PaperPage(tilt: Float, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = 14.dp)
            .graphicsLayer { rotationZ = if (Prefs.reduceMotion) 0f else tilt }
            .shadow(14.dp, RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 10.dp, bottomEnd = 10.dp), ambientColor = Color.Black, spotColor = Color.Black)
            .background(Paper, RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 10.dp, bottomEnd = 10.dp))
            .drawBehind {
                val step = 32.dp.toPx()
                var y = step
                while (y < size.height) {
                    drawLine(Color(0x264D72B9), Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
                    y += step
                }
                // Costura de hilo de añil.
                val x = 14.dp.toPx()
                drawLine(
                    Ink, Offset(x, 12.dp.toPx()), Offset(x, size.height - 12.dp.toPx()), 3.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(9.dp.toPx(), 6.dp.toPx())),
                )
            }
            .padding(start = 30.dp, end = 12.dp, top = 20.dp, bottom = 12.dp),
    ) { content() }
}

@Composable
private fun PageHeading(text: String, underlineDp: Int) {
    Text(text, color = Ink, fontSize = 21.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
    Canvas(Modifier.padding(top = 2.dp, bottom = 8.dp).size(underlineDp.dp, 8.dp)) {
        val p = Path().apply {
            moveTo(2f, size.height * 0.62f)
            cubicTo(size.width * 0.25f, 0f, size.width * 0.5f, size.height, size.width - 2f, size.height * 0.35f)
        }
        drawPath(p, Workshop.Gold, style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
    }
}

// ---------------------------------------------------------------------------- Números
@Composable
private fun StatCell(i: Int, value: Int, label: String, taps: Taps, clock: State<Long>, modifier: Modifier, onTap: () -> Unit) {
    val playing = taps.start[i]?.let { nowMs() - it < 1100 } ?: false
    // Mientras dura la animación el número se vuelve a escribir contando desde 0.
    val shown = if (playing) {
        clock.value
        val e = ((nowMs() - (taps.start[i] ?: 0L)) / 650f).coerceIn(0f, 1f)
        (value * e).roundToInt()
    } else value
    Column(
        modifier.clip(RoundedCornerShape(12.dp))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClick = onTap)
            .background(if (playing) Color(0x14223A80) else Color.Transparent)
            .padding(top = 8.dp, bottom = 10.dp, start = 2.dp, end = 2.dp)
            .semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Canvas(Modifier.size(34.dp)) {
            clock.value
            drawStatIcon(i, taps.k(i, 1000, nowMs()))
        }
        Text(
            shown.toString(), color = Ink, fontSize = 26.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.graphicsLayer {
                val k = taps.k(i, 700, nowMs().also { clock.value })
                if (k >= 0f) {
                    alpha = 0.3f + 0.7f * k
                    val sc = 1.4f - 0.4f * k
                    scaleX = sc; scaleY = sc
                }
            },
        )
        Text(label, color = InkSoft, fontSize = 12.sp, lineHeight = 14.sp, textAlign = TextAlign.Center)
    }
}

/** Trazos de los dibujos (en el mismo lenguaje que un SVG de 32 × 32). */
private object Ico {
    private fun p(d: String) = PathParser().parsePathString(d).toPath()
    val star = p("M16 3l3.6 8.6 9.3.7-7.1 6 2.2 9.1L16 22.6l-8 4.8 2.2-9.1-7.1-6 9.3-.7z")
    val check = p("M10 16l4 4 8-9")
    val hat = p("M3 22c4 3 22 3 26 0M8 21c0-6 3-11 8-11s8 5 8 11")
    val hatFill = p("M8 21c0-6 3-11 8-11s8 5 8 11z")
    val bulb = p("M11 20c-3-2-4-5-4-8a9 9 0 0118 0c0 3-1 6-4 8v3H11z")
    val flame = p("M16 3c2 6 9 9 9 17a9 9 0 01-18 0c0-5 3-7 4-11 1 3 3 4 5 5-1-4-1-8 0-11z")
    val flameIn = p("M16 29a4 4 0 01-4-4c0-3 3-4 4-7 1 3 4 4 4 7a4 4 0 01-4 4z")
    val flame2 = p("M16 7c2 5 8 8 8 14a8 8 0 01-16 0c0-4 3-6 4-9 1 2 2 3 4 4-1-3-1-6 0-9z")
    val crown = p("M10 6l2-4 4 3 4-3 2 4z")
    val drop = p("M16 3c3 4 5 7 5 9.5a5 5 0 01-10 0C11 10 13 7 16 3z")
    val tri = p("M5 16h22L16 27z")
    val cords = p("M7 12c6 3 12 3 18 0M7 20c6-3 12-3 18 0")
}

private fun bump(k: Float) = if (k < 0f) 0f else sin(PI.toFloat() * k)
private fun decay(k: Float, n: Float) = if (k < 0f) 0f else sin(k * PI.toFloat() * n) * (1 - k)

/** Dibujo a tinta de cada número; [k] = avance de su animación (−1 = quieto). */
private fun DrawScope.drawStatIcon(i: Int, k: Float) {
    val u = size.width / 32f
    scale(u, Offset.Zero) {
        val thin = Stroke(2f, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
        when (i) {
            0 -> translate(0f, -5f * bump(k)) {
                drawRoundRect(Indigo.shades[1], Offset(5f, 6f), Size(22f, 20f), CornerRadius(2f))
                drawRoundRect(Ink, Offset(5f, 6f), Size(22f, 20f), CornerRadius(2f), style = thin)
                // La palomita se vuelve a trazar.
                val f = if (k < 0f) 1f else min(1f, k * 1.3f)
                val pm = PathMeasure().apply { setPath(Ico.check, false) }
                val part = Path(); pm.getSegment(0f, pm.length * f, part, true)
                drawPath(part, Ink, style = Stroke(2.6f, cap = StrokeCap.Round))
            }
            1 -> {
                val e = if (k < 0f) 0f else 1 - (1 - k).pow(3)
                val sc = 1f + 0.35f * bump(k)
                withTransform({ rotate(360f * e, Offset(16f, 16f)); scale(sc, sc, Offset(16f, 16f)) }) {
                    drawPath(Ico.star, Workshop.Gold)
                    drawPath(Ico.star, GoldDark, style = Stroke(1.6f, join = androidx.compose.ui.graphics.StrokeJoin.Round))
                }
            }
            2 -> {
                val d = 6f * bump(k)
                translate(d, 0f) { drawRect(Paper, Offset(3f, 8f), Size(12f, 16f)); drawRect(Ink, Offset(3f, 8f), Size(12f, 16f), style = thin) }
                translate(-d, 0f) { drawRect(Indigo.shades[2], Offset(17f, 8f), Size(12f, 16f)); drawRect(Ink, Offset(17f, 8f), Size(12f, 16f), style = thin) }
            }
            3 -> rotate(decay(k, 3f) * 16f, Offset(16f, 20f)) {
                drawPath(Ico.hatFill, Workshop.CordLight)
                drawPath(Ico.hat, Ink, style = thin)
            }
            4 -> translate(decay(k, 4f) * 4f, 0f) {
                drawPath(Ico.bulb, Paper); drawPath(Ico.bulb, Ink, style = thin)
                drawLine(Ink, Offset(12f, 27f), Offset(20f, 27f), 2f, StrokeCap.Round)
                drawLine(Clay, Offset(5f, 5f), Offset(27f, 27f), 2.6f, StrokeCap.Round)
            }
            5 -> {
                val r = if (k < 0f) 0f else 180f * (1 - (1 - k).pow(2))
                rotate(r, Offset(16f, 16f)) {
                    for (a in 0 until 8) {
                        val an = a * TAU / 8
                        drawLine(GoldDark, Offset(16f + cos(an) * 10f, 16f + sin(an) * 10f), Offset(16f + cos(an) * 14f, 16f + sin(an) * 14f), 2f, StrokeCap.Round)
                    }
                }
                drawCircle(Workshop.Gold, 6.5f, Offset(16f, 16f))
            }
            6 -> withTransform({ scale(1f - decay(k, 3f) * 0.12f, 1f + decay(k, 3f) * 0.3f, Offset(16f, 29f)) }) {
                drawPath(Ico.flame, Flame); drawPath(Ico.flame, Clay, style = Stroke(1.6f))
                drawPath(Ico.flameIn, Workshop.Gold)
            }
            7 -> {
                val sc = 1f + 0.45f * bump(k)
                withTransform({ scale(sc, sc, Offset(16f, 26f)) }) {
                    drawPath(Ico.flame2, Indigo.shades[2]); drawPath(Ico.flame2, Ink, style = Stroke(1.6f))
                    drawPath(Ico.crown, Workshop.Gold); drawPath(Ico.crown, GoldDark, style = Stroke(1.2f))
                }
            }
            8 -> {
                drawRect(Indigo.shades[1], Offset(5f, 5f), Size(22f, 22f)); drawRect(Ink, Offset(5f, 5f), Size(22f, 22f), style = thin)
                // La mitad de abajo se dobla hacia arriba y vuelve.
                val fy = if (k < 0f) 1f else cos(k * TAU)
                withTransform({ scale(1f, fy, Offset(16f, 16f)) }) {
                    drawPath(Ico.tri, if (fy >= 0f) Paper else Indigo.shades[2]); drawPath(Ico.tri, Ink, style = thin)
                }
                drawLine(Ink, Offset(5f, 16f), Offset(27f, 16f), 1.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f, 2f)))
            }
            9 -> {
                drawCircle(Paper, 11f, Offset(16f, 16f)); drawCircle(Ink, 11f, Offset(16f, 16f), style = thin)
                val sc = 1f - 0.4f * bump(min(1f, k * 1.6f).let { if (k < 0f) -1f else it }) + 0.2f * bump(if (k < 0.5f) -1f else (k - 0.5f) * 2f)
                withTransform({ rotate(-30f * bump(k), Offset(16f, 16f)); scale(sc, sc, Offset(16f, 16f)) }) {
                    drawPath(Ico.cords, Clay, style = Stroke(2.4f, cap = StrokeCap.Round))
                    drawCircle(Clay, 2.6f, Offset(16f, 16f))
                }
            }
            10 -> {
                val dy = if (k < 0f) 0f else -8f + 14f * min(1f, k * 2f)
                val a = if (k in 0.5f..0.62f) 0f else 1f
                translate(0f, dy) {
                    drawPath(Ico.drop, Indigo.shades[2].copy(alpha = a)); drawPath(Ico.drop, Ink.copy(alpha = a), style = Stroke(1.6f))
                }
                val rk = if (k < 0.45f) -1f else (k - 0.45f) / 0.55f
                val rs = if (rk < 0f) 1f else 0.4f + rk
                drawOval(
                    Indigo.shades[2].copy(alpha = if (rk < 0f) 1f else 1f - rk), Offset(16f - 9f * rs, 24f - 3f * rs), Size(18f * rs, 6f * rs),
                    style = Stroke(1.6f),
                )
                val tub = Path().apply { moveTo(3f, 24f); cubicTo(5f, 28f, 27f, 28f, 29f, 24f) }
                drawPath(tub, Workshop.Wood, style = Stroke(2.4f, cap = StrokeCap.Round))
            }
            else -> {
                val g = bump(k)
                if (g > 0f) drawCircle(Workshop.Gold.copy(alpha = 0.4f * g), 14f, Offset(16f, 13f))
                drawPath(Ico.bulb, lerp(Paper, Workshop.Gold, g)); drawPath(Ico.bulb, Ink, style = thin)
                drawLine(Ink, Offset(12f, 27f), Offset(20f, 27f), 2f, StrokeCap.Round)
            }
        }
    }
}

// ---------------------------------------------------------------------------- Herramientas
/** Lápiz, carrete de hilo y tijeras sobre la mesa, entre las dos hojas: ruedan, giran y cortan. */
@Composable
private fun Tools(taps: Taps, clock: State<Long>) {
    Row(
        Modifier.fillMaxWidth().height(70.dp).padding(top = 8.dp).clearAndSetSemantics {},
        horizontalArrangement = Arrangement.spacedBy(30.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Tool(taps, clock, 50, 78, 18, 1150, Sfx.UNFOLD) { k ->
            // Lápiz: rueda hacia la derecha y vuelve.
            val u = size.height / 16f
            val dx = 30.dp.toPx() * bump(k)
            withTransform({ translate(dx, 0f); rotate(300f * bump(k), Offset(size.width / 2, size.height / 2)) }) {
                scale(u, Offset.Zero) {
                    drawRoundRect(Workshop.Gold, Offset(10f, 3f), Size(56f, 10f), CornerRadius(2f))
                    drawRoundRect(GoldDark, Offset(10f, 3f), Size(56f, 10f), CornerRadius(2f), style = Stroke(1f))
                    drawPath(Path().apply { moveTo(66f, 3f); lineTo(76f, 8f); lineTo(66f, 13f); close() }, Color(0xFFE2C9A0))
                    drawPath(Path().apply { moveTo(73f, 6.5f); lineTo(76f, 8f); lineTo(73f, 9.5f); close() }, Ink)
                    drawRoundRect(Color(0xFFE88A8A), Offset(3f, 3f), Size(8f, 10f), CornerRadius(2f))
                }
            }
        }
        Tool(taps, clock, 51, 34, 34, 1050, Sfx.AIR) { k ->
            // Carrete: da dos vueltas.
            val e = if (k < 0f) 0f else 1 - (1 - k).pow(2)
            val u = size.width / 34f
            rotate(720f * e) {
                scale(u, Offset.Zero) {
                    drawRoundRect(Workshop.WoodLight, Offset(6f, 3f), Size(22f, 5f), CornerRadius(2f))
                    drawRoundRect(Workshop.WoodLight, Offset(6f, 26f), Size(22f, 5f), CornerRadius(2f))
                    drawRect(Ink, Offset(9f, 8f), Size(16f, 18f))
                    for (y in listOf(11f, 15f, 19f, 23f)) drawLine(Indigo.shades[2], Offset(9f, y), Offset(25f, y), 1.4f)
                }
            }
        }
        Tool(taps, clock, 52, 40, 30, 800, Sfx.TAP) { k ->
            // Tijeras: tres cortes.
            val u = size.width / 40f
            scale(u, Offset.Zero) {
                val c = Workshop.Mist
                drawCircle(c, 5f, Offset(7f, 8f), style = Stroke(2.4f)); drawCircle(c, 5f, Offset(7f, 22f), style = Stroke(2.4f))
                drawLine(c, Offset(11f, 19f), Offset(37f, 10f), 2.4f, StrokeCap.Round)
                rotate(18f * abs(sin(if (k < 0f) 0f else k * 3f * PI.toFloat())), Offset(20f, 15f)) {
                    drawLine(c, Offset(11f, 11f), Offset(37f, 20f), 2.4f, StrokeCap.Round)
                }
            }
        }
    }
}

@Composable
private fun Tool(taps: Taps, clock: State<Long>, key: Int, w: Int, h: Int, ms: Long, sfx: Sfx, draw: DrawScope.(Float) -> Unit) {
    Canvas(
        Modifier.size(w.dp, h.dp).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
            if (taps.hit(key, ms)) SoundPlayer.play(sfx)
        },
    ) { clock.value; draw(taps.k(key, ms, nowMs())) }
}

// ---------------------------------------------------------------------------- Logros
private fun beadColors(done: Boolean, part: Boolean) = when {
    done -> listOf(Color(0xFFFFE39A), Workshop.Gold, GoldDark)
    part -> listOf(Indigo.shades[1], Indigo.shades[2], Ink)
    else -> listOf(Color(0xFFFFF8EA), Color(0xFFE2D6BE), Color(0xFFB9A988))
}

/** Cordel con una cuenta por logro: dorada si ya se ganó, azul si va a medias, cruda si no ha empezado. */
@Composable
private fun BeadCord(s: Achievements.Stats, clock: State<Long>, onBead: (Int) -> Unit) {
    val n = Achievements.ALL.size
    Canvas(
        Modifier.fillMaxWidth().height(40.dp).clearAndSetSemantics {}
            .pointerInput(Unit) {
                detectTapGestures { p ->
                    val i = ((p.x / size.width) * n).toInt().coerceIn(0, n - 1)
                    onBead(i)
                }
            },
    ) {
        val t = clock.value / 1000f
        val w = size.width
        val sway = sin(t * 0.8f) * 2.dp.toPx()
        val cord = Path().apply { moveTo(0f, 8.dp.toPx()); quadraticTo(w / 2, 34.dp.toPx() + sway, w, 8.dp.toPx()) }
        drawPath(cord, Workshop.CordLight, style = Stroke(2.dp.toPx()))
        val r = 8.dp.toPx()
        for (i in 0 until n) {
            val a = Achievements.ALL[i]
            val fx = (i + 0.5f) / n
            val x = w * fx
            // Sobre la curva del cordel.
            val y = 8.dp.toPx() + (26.dp.toPx() + sway) * 2 * fx * (1 - fx) + 0f
            val c = beadColors(a.done(s), a.progress(s) > 0)
            drawCircle(Color(0x55000000), r, Offset(x + 1.5f, y + 2f))
            drawCircle(Brush.radialGradient(c, Offset(x - r * 0.3f, y - r * 0.3f), r * 1.5f), r, Offset(x, y))
        }
    }
}

@Composable
private fun AchRow(
    a: Achievements.Ach, s: Achievements.Stats, title: String, desc: String, isNew: Boolean,
    taps: Taps, clock: State<Long>, highlight: () -> Boolean, modifier: Modifier, onTap: () -> Unit,
) {
    val ok = a.done(s)
    val prog = a.progress(s)
    val pct = if (ok) 1f else prog.toFloat() / a.goal
    val doneText = stringResource(R.string.ach_done)
    val key = 100 + a.id
    Row(
        modifier.fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .drawBehind {
                clock.value
                if (highlight()) drawRect(Workshop.Gold.copy(alpha = 0.25f))
                drawLine(
                    InkSoft.copy(alpha = 0.3f), Offset(0f, size.height - 1f), Offset(size.width, size.height - 1f), 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx())),
                )
            }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClick = onTap)
            .padding(vertical = 12.dp, horizontal = 4.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = "$title. $desc " + if (ok) doneText else "$prog / ${a.goal}"
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val tilt = ((a.id * 37) % 7 - 3).toFloat()
        Box(Modifier.size(62.dp), contentAlignment = Alignment.Center) {
            Canvas(
                Modifier.size(58.dp).graphicsLayer {
                    val k = taps.k(key, 1600, nowMs().also { clock.value })
                    rotationZ = if (Prefs.reduceMotion) 0f else tilt
                    if (k >= 0f && !Prefs.reduceMotion) {
                        when {
                            ok -> { rotationY = 360f * (k * k * (3 - 2 * k)); cameraDistance = 12f * density }
                            prog > 0 -> { val d = if (k < 0.5f) sin(k * 2 * PI.toFloat()) else 0f; translationY = 7.dp.toPx() * d; scaleY = 1f - 0.04f * d }
                            else -> translationX = 4.dp.toPx() * decay(k, 4f)
                        }
                    }
                },
            ) { drawSwatch(a.id, ok, pct, clock.value / 1000f, taps.k(key, 1600, nowMs())) }
            // Alfiler.
            Canvas(Modifier.size(62.dp)) {
                drawCircle(Color(0x66000000), 4.5.dp.toPx(), Offset(size.width / 2 + 1f, 4.dp.toPx() + 2f))
                drawCircle(Workshop.Gold, 4.5.dp.toPx(), Offset(size.width / 2, 4.dp.toPx()))
                // Chispas al tocar un logro ganado.
                val k = taps.k(key, 1000, nowMs().also { clock.value })
                if (ok && k >= 0f) {
                    for (j in 0 until 6) {
                        val an = j * TAU / 6 + 0.4f
                        val d = 40.dp.toPx() * (1 - (1 - k).pow(2))
                        drawCircle(Workshop.Gold.copy(alpha = 1 - k), 3.dp.toPx(), center + Offset(cos(an) * d, sin(an) * d))
                    }
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, color = if (ok) InkTitle else InkGrey, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f, fill = false))
                if (isNew) Text(
                    stringResource(R.string.ach_new), color = InkTitle, fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 8.dp)
                        .graphicsLayer {
                            rotationZ = if (Prefs.reduceMotion) 0f else -8f * (0.5f + 0.5f * sin(clock.value / 1000f * 2.6f))
                            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, -0.3f)
                        }
                        .background(Workshop.Gold, RoundedCornerShape(topStart = 3.dp, bottomStart = 3.dp, topEnd = 8.dp, bottomEnd = 8.dp))
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                )
            }
            Text(desc, color = InkSoft, fontSize = 13.sp, lineHeight = 17.sp, modifier = Modifier.padding(top = 2.dp))
            if (!ok && a.goal > 1) {
                Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Canvas(Modifier.weight(1f).height(14.dp)) {
                        drawSeam(pct.coerceIn(0f, 1f), taps.k(key, 1600, nowMs().also { clock.value }))
                    }
                    Spacer(Modifier.width(8.dp))
                    Text("$prog / ${a.goal}", color = InkSoft, fontSize = 12.sp)
                }
            }
        }
    }
}

/** La costura del avance: puntadas de añil hasta donde vas, lápiz el resto, y la aguja. */
private fun DrawScope.drawSeam(f: Float, k: Float) {
    val y = size.height / 2
    drawLine(Pencil, Offset(0f, y), Offset(size.width, y), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())))
    val x = size.width * f
    if (x > 0f) drawLine(
        Ink, Offset(0f, y), Offset(x, y), 4.dp.toPx(), cap = StrokeCap.Round,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(), 3.dp.toPx())),
    )
    // La aguja da tres puntadas cuando se toca la muestra.
    val poke = if (k < 0f || k > 0.75f) 0f else abs(sin(k / 0.75f * 3 * PI.toFloat()))
    val o = Offset(x - 2.dp.toPx(), y + 4.dp.toPx() - poke * 6.dp.toPx())
    rotate(-poke * 20f, o) {
        drawLine(Color(0xFF6E7499), o, o + Offset(13.dp.toPx(), -9.dp.toPx()), 1.8.dp.toPx(), StrokeCap.Round)
        drawOval(Paper, o + Offset(10.5.dp.toPx(), -9.8.dp.toPx()), Size(3.2.dp.toPx(), 2.dp.toPx()))
    }
}

/**
 * La muestra de tela: manta cruda con su trama; el añil sube desde abajo según
 * el avance (con una ola) y el dibujo de amarrado aparece al ganar el logro.
 * Antes de ganarlo el dibujo se ve apenas, como trazado a lápiz.
 * Al tocar una muestra a medias, el tinte sale verde y se oxida a azul.
 */
private fun DrawScope.drawSwatch(id: Int, ok: Boolean, pct: Float, t: Float, k: Float) {
    val w = size.width; val h = size.height
    drawRect(Color(0x55000000), Offset(2f, 4f), size)
    clipRect {
        drawRect(Raw)
        val step = 3.dp.toPx()
        var p = 0f
        while (p < w) { drawLine(Color(0x0F3C2814), Offset(p, 0f), Offset(p, h), 1f); drawLine(Color(0x0F3C2814), Offset(0f, p), Offset(w, p), 1f); p += step }
        if (ok) {
            drawRect(Ink)
            drawPattern(id, Paper)
            drawRoundRect(
                Workshop.Gold, Offset(5.dp.toPx(), 5.dp.toPx()), Size(w - 10.dp.toPx(), h - 10.dp.toPx()), CornerRadius(2f),
                style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 3.dp.toPx()))),
            )
        } else {
            drawPattern(id, Color(0x290E1627))
            if (pct > 0f) {
                val top = h * (1 - pct)
                // Verde recién salido de la tina, se oxida a azul.
                val tint = when {
                    k < 0f -> 0f
                    k < 0.3f -> 1f
                    else -> (1 - (k - 0.3f) / 0.7f).coerceIn(0f, 1f)
                }
                val c1 = lerp(Indigo.shades[2], Indigo.Green, tint)
                val c2 = lerp(Ink, Color(0xFF6A9A8E), tint)
                val speed = if (k >= 0f) 6f else 1.6f
                val amp = 2.5.dp.toPx() * (if (k >= 0f) 1.8f else 1f)
                val wave = Path().apply {
                    moveTo(0f, h)
                    var x = 0f
                    while (x <= w) { lineTo(x, top + sin(x / w * TAU * 1.5f + t * speed) * amp); x += 2f }
                    lineTo(w, h); close()
                }
                drawPath(wave, Brush.verticalGradient(listOf(c1, c2), top, h))
            }
        }
    }
}

/** Ocho dibujos de amarrado (shibori) que se repiten. */
private fun DrawScope.drawPattern(id: Int, c: Color) {
    val w = size.width; val h = size.height; val m = center
    when (id % 8) {
        0 -> drawCircle(c, w * 0.15f, m)
        1 -> { var y = h * 0.16f; while (y < h) { drawRect(c, Offset(0f, y), Size(w, h * 0.07f)); y += h * 0.22f } }
        2 -> { var x = w * 0.16f; while (x < w) { drawRect(c, Offset(x, 0f), Size(w * 0.07f, h)); x += w * 0.22f } }
        3 -> { drawCircle(c, w * 0.26f, m, style = Stroke(w * 0.07f)); drawCircle(if (c.alpha < 1f) c else Indigo.shades[1], w * 0.09f, m) }
        4 -> { var d = -h; while (d < w) { drawLine(c, Offset(d, h), Offset(d + h, 0f), w * 0.06f); d += w * 0.2f } }
        5 -> for (j in 0 until 8) { val an = j * TAU / 8; drawLine(c, m, m + Offset(cos(an) * w, sin(an) * w), w * 0.06f) }
        6 -> { val z = w / 3; for (i in 0 until 3) for (j in 0 until 3) if ((i + j) % 2 == 0) drawRect(c, Offset(i * z, j * z), Size(z, z)) }
        else -> { drawCircle(c, w * 0.27f, m, style = Stroke(w * 0.07f)); drawCircle(if (c.alpha < 1f) c else Indigo.shades[1], w * 0.11f, m) }
    }
}

// ---------------------------------------------------------------------------- Fondo
/** Dónde cuelga el candil: se mece un poco. */
private class Lamp(val x: Float, val y: Float, val a: Float)

/** El candil sube con la pantalla (más despacio que el texto) para no tapar las hojas. */
private fun DrawScope.lamp(t: Float, topInset: Float, scroll: Float): Lamp {
    val a = sin(t * 0.7f) * 0.07f + sin(t * 1.9f) * 0.012f
    val len = topInset + 46.dp.toPx()
    return Lamp(size.width * 0.815f + sin(a) * len, cos(a) * len - scroll * 0.6f, a)
}

private fun flicker(t: Float) = 0.75f + 0.25f * sin(t * 13f) * sin(t * 7.3f + 1f)

/** La mesa de tablones con su veta (sube despacio al bajar la pantalla) y el charco de luz del candil. */
private fun DrawScope.drawTable(t: Float, scroll: Float, topInset: Float) {
    val w = size.width; val h = size.height
    drawRect(Brush.verticalGradient(listOf(Color(0xFF2E1E13), Color(0xFF170F09))))
    val plank = w / 4
    val dp = 1.dp.toPx()
    for (k in 0 until 4) {
        val x0 = k * plank
        drawLine(Color(0x8C000000), Offset(x0, 0f), Offset(x0, h), 2 * dp)
        for (j in 0 until 6) {
            val p = Path()
            var y = 0f
            while (y <= h + 24 * dp) {
                val x = x0 + plank * (0.09f + j * 0.15f) + sin((y + scroll * 0.5f) * 0.015f / dp + j * 1.3f + k) * 3 * dp
                if (y == 0f) p.moveTo(x, y) else p.lineTo(x, y)
                y += 24 * dp
            }
            drawPath(p, Color(0x21966437), style = Stroke(dp))
        }
        // Nudos de la madera.
        val span = 1400 * dp
        val ky = ((h01n(k, 3) * span - scroll * 0.5f) % span + span) % span - 200 * dp
        drawOval(Color(0x66140A05), Offset(x0 + plank * (0.3f + h01n(k, 4) * 0.4f) - 6 * dp, ky - 14 * dp), Size(12 * dp, 28 * dp), style = Stroke(dp))
    }
    val l = lamp(t, topInset, scroll)
    val r = 430 * dp * (0.96f + 0.04f * flicker(t))
    drawCircle(Brush.radialGradient(listOf(Color(0x61FFBE6E), Color(0x00FFBE6E)), Offset(l.x, l.y + 30 * dp), r), r, Offset(l.x, l.y + 30 * dp))
}

/**
 * Encima de todo (sin recibir toques): la luz cálida que respira, el candil de
 * barro con su llama, el polvo dorado, las gotas de añil y las palomillas.
 */
private fun DrawScope.drawLampLight(t: Float, topInset: Float, scroll: Float, fx: NotebookFx, origin: Offset) {
    val w = size.width; val h = size.height
    val dp = 1.dp.toPx()
    val l = lamp(t, topInset, scroll)
    val fl = flicker(t)
    drawRect(Brush.radialGradient(listOf(Color(0xFFFFC478).copy(alpha = 0.13f * fl), Color(0x00FFC478)), Offset(l.x, l.y.coerceAtLeast(-150 * dp) + 20 * dp), 560 * dp))
    drawRect(Brush.radialGradient(listOf(Color(0x000A0614), Color(0xFF0A0614).copy(alpha = 0.30f - 0.04f * fl)), Offset(w / 2, h * 0.5f), h * 0.75f))
    // Cordel y candil.
    drawLine(Workshop.Cord, Offset(w * 0.815f, -scroll * 0.6f), Offset(l.x, l.y - 6 * dp), 2 * dp)
    val fpos: Offset
    withTransform({ translate(l.x, l.y); rotate(l.a * 57.3f, Offset.Zero) }) {
        val f = Offset(15 * dp, -9 * dp)
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFD68C).copy(alpha = 0.55f * fl), Color(0x00FFD68C)), f + Offset(0f, -4 * dp), 46 * dp), 46 * dp, f + Offset(0f, -4 * dp))
        drawOval(Workshop.WoodLight, Offset(-16 * dp, -9 * dp), Size(32 * dp, 18 * dp))
        drawArc(Workshop.Wood, 0f, 180f, true, Offset(-15 * dp, -2 * dp), Size(30 * dp, 10 * dp))
        drawPath(Path().apply { moveTo(8 * dp, -4 * dp); lineTo(18 * dp, -8 * dp); lineTo(16 * dp, -3 * dp); close() }, Workshop.WoodLight)
        drawOval(Color(0xFF3E2712), Offset(-9 * dp, -9 * dp), Size(18 * dp, 6 * dp))
        val fh = (13 * fl + 2) * dp
        val flame = Path().apply {
            moveTo(f.x - 4 * dp, f.y)
            quadraticTo(f.x - 3 * dp, f.y - fh * 0.6f, f.x + sin(t * 9f) * 1.5f * dp, f.y - fh)
            quadraticTo(f.x + 3 * dp, f.y - fh * 0.6f, f.x + 4 * dp, f.y)
            close()
        }
        drawPath(flame, Workshop.Gold)
        drawOval(Color(0xFFFFF3C8), Offset(f.x - 1.6f * dp, f.y - 6 * dp), Size(3.2f * dp, 7 * dp))
    }
    fpos = Offset(l.x + 15 * dp, l.y - 14 * dp)
    // Polvo dorado que baja en la luz.
    for (i in 0 until 16) {
        val x = fpos.x - 160 * dp * h01n(i, 1) + sin(t * 0.4f + i) * 10 * dp
        val y = ((h01n(i, 2) * 520 + t * (5 + 8 * h01n(i, 3))) % 520) * dp + fpos.y
        drawCircle(Workshop.Gold.copy(alpha = (0.25f + 0.25f * sin(t * 1.5f + i)).coerceIn(0f, 1f)), (0.9f + h01n(i, 4) * 1.4f) * dp, Offset(x, y))
    }
    // Gotas de añil donde se tocó.
    val now = nowMs()
    for (d in fx.drops) {
        val k = (now - d.t) / 1900f
        if (k !in 0f..1f) continue
        val p = d.p + origin
        drawCircle(Ink.copy(alpha = 0.55f * (1 - k)), (4 + k * 7) * dp, p)
        for (j in 0 until 2) {
            val kk = (k - j * 0.15f).coerceAtLeast(0f)
            drawOval(
                Indigo.shades[2].copy(alpha = 0.8f * (1 - kk)), Offset(p.x - (8 + kk * 46) * dp, p.y - (4 + kk * 22) * dp),
                Size((16 + kk * 92) * dp, (8 + kk * 44) * dp), style = Stroke(2 * dp),
            )
        }
    }
    // Palomillas que rondan la llama; una vuela a ver la gota.
    for (i in 0 until 3) {
        val an = t * (1.4f + i * 0.35f) + i * 2.1f
        var x = fpos.x + cos(an) * (34 + i * 14) * dp - 6 * dp
        var y = fpos.y + 14 * dp + sin(an * 1.3f) * (18 + i * 6) * dp
        val m = fx.moth
        if (i == 0 && m != null) {
            val age = (now - m.t) / 1000f
            val k = when {
                age < 1f -> 1 - (1 - age).pow(3)
                age < 2.6f -> 1f
                else -> (1 - (age - 2.6f) / 1.2f).coerceAtLeast(0f)
            }
            val p = m.p + origin
            val hx = p.x + cos(t * 5) * 8 * dp; val hy = p.y - 14 * dp + sin(t * 6) * 5 * dp
            x += (hx - x) * k; y += (hy - y) * k
        }
        val flap = 0.35f + 0.65f * abs(sin(t * 26 + i * 2))
        withTransform({ translate(x, y); rotate(cos(an) * 28f, Offset.Zero) }) {
            val c = Color(0xE6D6C6AA)
            rotate(-28f, Offset(-4 * dp, 0f)) { drawOval(c, Offset(-9 * dp, -3.4f * flap * dp), Size(10 * dp, 6.8f * flap * dp)) }
            rotate(28f, Offset(4 * dp, 0f)) { drawOval(c, Offset(-1 * dp, -3.4f * flap * dp), Size(10 * dp, 6.8f * flap * dp)) }
            drawOval(Workshop.Cord, Offset(-1.3f * dp, -3.6f * dp), Size(2.6f * dp, 7.2f * dp))
        }
    }
}

/** Número pseudoaleatorio fijo (el dibujo no cambia entre cuadros). */
private fun h01n(i: Int, salt: Int): Float {
    var x = i * 374761393 + salt * 668265263
    x = (x xor (x ushr 13)) * 1274126177
    return ((x xor (x ushr 16)) and 0xFFFFFF) / 16777216f
}
