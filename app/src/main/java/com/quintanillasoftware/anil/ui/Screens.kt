package com.quintanillasoftware.anil.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.quintanillasoftware.anil.GameViewModel
import com.quintanillasoftware.anil.Mode
import com.quintanillasoftware.anil.R
import com.quintanillasoftware.anil.Screen
import com.quintanillasoftware.anil.core.Board
import kotlin.math.ceil
import kotlin.math.min

@Composable
fun AppRoot(vm: GameViewModel) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Workshop.background)
            .safeDrawingPadding()
    ) {
        when (vm.screen) {
            Screen.HOME -> HomeScreen(vm)
            Screen.GAME -> GameScreen(vm)
            Screen.RESULT -> ResultScreen(vm)
        }
        if (vm.loading) {
            CircularProgressIndicator(Modifier.align(Alignment.Center), color = Workshop.Gold)
        }
    }
}

// ---------------------------------------------------------------- Portada
@Composable
fun HomeScreen(vm: GameViewModel) {
    val d = vm.data
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Spacer(Modifier.height(12.dp))
        Text(stringResource(R.string.app_name).uppercase(), style = MaterialTheme.typography.headlineLarge, color = Workshop.Gold)
        Text(stringResource(R.string.tagline), style = MaterialTheme.typography.titleMedium, color = Workshop.Mist)
        // Muestra decorativa: las tinas del icono, con los 8 tintes.
        DyeStrip(Modifier.fillMaxWidth().height(28.dp), patterns = d.patterns)
        Spacer(Modifier.height(8.dp))

        BigButton(stringResource(R.string.play_path, d.nextLevel + 1)) { vm.playPath() }

        // Tinte del día
        Card(
            colors = CardDefaults.cardColors(containerColor = Workshop.Surface),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.daily_title, vm.todayNumber().toInt()), style = MaterialTheme.typography.titleLarge, color = Workshop.Gold)
                val best = d.dailyBest[vm.today()]
                if (best != null) {
                    Text(stringResource(R.string.daily_done, best, "✓"), style = MaterialTheme.typography.bodyMedium)
                }
                Text(stringResource(R.string.streak, vm.shownStreak), style = MaterialTheme.typography.bodyMedium, color = Workshop.Mist)
                OutlinedButton(onClick = { vm.playDaily() }, modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp)) {
                    Text(stringResource(R.string.daily_play), style = MaterialTheme.typography.labelLarge, color = Workshop.Text)
                }
            }
        }

        Text(stringResource(R.string.stars_total, d.totalStars) + "  ★", style = MaterialTheme.typography.bodyLarge, color = Workshop.Gold)

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TextButton(onClick = { vm.toggleSound() }, modifier = Modifier.weight(1f)) {
                Text(stringResource(if (d.sound) R.string.sound_on else R.string.sound_off), color = Workshop.Mist, textAlign = TextAlign.Center)
            }
            TextButton(onClick = { vm.togglePatterns() }, modifier = Modifier.weight(1f)) {
                Text(stringResource(if (d.patterns) R.string.patterns_on else R.string.patterns_off), color = Workshop.Mist, textAlign = TextAlign.Center)
            }
        }
        Text(stringResource(R.string.studio), style = MaterialTheme.typography.bodyMedium, color = Workshop.Mist)
    }
}

@Composable
private fun BigButton(text: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Workshop.Gold, contentColor = Workshop.BgBottom),
    ) { Text(text, style = MaterialTheme.typography.titleMedium, color = Workshop.BgBottom) }
}

@Composable
private fun DyeStrip(modifier: Modifier, patterns: Boolean) {
    Canvas(modifier) {
        val w = size.width / Dyes.size
        Dyes.forEachIndexed { i, dye ->
            val r = Rect(Offset(i * w + 3f, 0f), Size(w - 6f, size.height))
            drawRoundRect(dye.color, r.topLeft, r.size, CornerRadius(8f, 8f))
            if (patterns) drawPattern(dye.pattern, r)
        }
    }
}

// ---------------------------------------------------------------- Juego
@Composable
fun GameScreen(vm: GameViewModel) {
    BackHandler { vm.goHome() }
    val b = vm.board ?: return
    val lvl = vm.level ?: return
    val title = when (val m = vm.mode) {
        is Mode.Path -> stringResource(R.string.level_n, m.index + 1)
        is Mode.Daily -> stringResource(R.string.daily_title, m.number.toInt())
        null -> ""
    }
    Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { vm.goHome() }) { Text(stringResource(R.string.back), color = Workshop.Mist) }
            Spacer(Modifier.weight(1f))
            Text(title, style = MaterialTheme.typography.titleMedium, color = Workshop.Gold)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.moves_par, vm.moves, lvl.par),
            style = MaterialTheme.typography.titleLarge,
            color = if (vm.moves <= lvl.par) Workshop.Text else Workshop.Mist,
        )
        if (vm.moves == 0 && (vm.mode as? Mode.Path)?.index == 0) {
            Text(stringResource(R.string.hint_tap), style = MaterialTheme.typography.bodyMedium, color = Workshop.Mist, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
        }
        BoardView(
            board = b,
            selected = vm.selected,
            patterns = vm.data.patterns,
            onTap = { vm.tapTube(it) },
            modifier = Modifier.weight(1f).fillMaxWidth(),
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = { vm.undo() }, enabled = vm.canUndo, modifier = Modifier.weight(1f).heightIn(min = 54.dp)) {
                Text("↶ " + stringResource(R.string.undo), style = MaterialTheme.typography.labelLarge, color = Workshop.Text)
            }
            OutlinedButton(onClick = { vm.restart() }, modifier = Modifier.weight(1f).heightIn(min = 54.dp)) {
                Text("⟲ " + stringResource(R.string.restart), style = MaterialTheme.typography.labelLarge, color = Workshop.Text)
            }
        }
    }
}

/**
 * Las tinas, dibujadas con código. Hasta 5 por fila. La tina elegida sube un poco
 * y se marca en dorado. Toda la columna de la tina responde al toque.
 */
@Composable
fun BoardView(board: Board, selected: Int?, patterns: Boolean, onTap: (Int) -> Unit, modifier: Modifier) {
    val n = board.size
    val perRow = if (n <= 5) n else ceil(n / 2.0).toInt()
    val rows = ceil(n / perRow.toDouble()).toInt()
    val lift by animateFloatAsState(if (selected != null) 1f else 0f, label = "lift")
    var rects by remember { mutableStateOf(emptyList<Rect>()) }
    Canvas(
        modifier.pointerInput(board, selected) {
            detectTapGestures { p ->
                val i = rects.indexOfFirst { r -> p.x in r.left..r.right && p.y in (r.top - r.height * 0.25f)..(r.bottom + r.height * 0.1f) }
                if (i >= 0) onTap(i)
            }
        }
    ) {
        val cellW = size.width / perRow
        val tubeW = min(cellW * 0.62f, 86.dp.toPx())
        val rowH = size.height / rows
        val tubeH = min(rowH * 0.72f, tubeW * 3.4f)
        val out = ArrayList<Rect>(n)
        for (i in 0 until n) {
            val row = i / perRow
            val col = i % perRow
            val inRow = if (row == rows - 1) n - perRow * (rows - 1) else perRow
            val rowStart = (size.width - inRow * cellW) / 2f
            val cx = rowStart + col * cellW + cellW / 2f
            val cy = row * rowH + rowH / 2f
            val up = if (selected == i) tubeH * 0.10f * lift else 0f
            val r = Rect(Offset(cx - tubeW / 2f, cy - tubeH / 2f - up), Size(tubeW, tubeH))
            out += r.translate(0f, up) // el área de toque no se mueve
            drawTube(r, board.tubes[i], board.capacity, selected == i, board.isTubeDone(i) && board.tubes[i].isNotEmpty(), patterns)
        }
        rects = out
    }
}

private fun DrawScope.drawTube(r: Rect, layers: List<Int>, capacity: Int, isSelected: Boolean, done: Boolean, patterns: Boolean) {
    val radius = r.width / 2f
    val glass = Path().apply {
        moveTo(r.left, r.top)
        lineTo(r.left, r.bottom - radius)
        arcTo(Rect(Offset(r.left, r.bottom - 2 * radius), Size(r.width, 2 * radius)), 180f, -180f, false)
        lineTo(r.right, r.top)
        close()
    }
    // Interior del vidrio
    drawPath(glass, Color.White.copy(alpha = 0.06f))
    val inset = r.width * 0.09f
    val fillTop = r.top + r.height * 0.08f
    val layerH = (r.bottom - inset - fillTop) / capacity
    clipPath(glass) {
        layers.forEachIndexed { k, dyeIndex ->
            val dye = Dyes[dyeIndex % Dyes.size]
            val bottom = r.bottom - inset * 0.5f - k * layerH
            val lr = Rect(Offset(r.left + inset, bottom - layerH), Size(r.width - 2 * inset, layerH + 1f))
            drawRect(dye.color, lr.topLeft, lr.size)
            if (patterns) drawPattern(dye.pattern, lr)
        }
    }
    // Borde del vidrio (dorado si está elegida o terminada)
    val stroke = when {
        isSelected -> Workshop.Gold
        done -> Workshop.Gold.copy(alpha = 0.7f)
        else -> Workshop.Glass.copy(alpha = 0.85f)
    }
    drawPath(glass, stroke, style = Stroke(width = if (isSelected) 5f else 3.5f))
    drawLine(stroke, Offset(r.left - 6f, r.top), Offset(r.right + 6f, r.top), strokeWidth = 4f)
    // Brillo del vidrio
    drawLine(Color.White.copy(alpha = 0.18f), Offset(r.left + r.width * 0.2f, r.top + r.height * 0.1f), Offset(r.left + r.width * 0.2f, r.bottom - radius), strokeWidth = r.width * 0.07f)
}

/** Dibujo propio de cada tinte, para distinguirlos sin depender del color. */
fun DrawScope.drawPattern(p: Pattern, r: Rect) {
    val ink = Color.Black.copy(alpha = 0.28f)
    val s = 14f
    clipRect(r.left, r.top, r.right, r.bottom) {
        when (p) {
            Pattern.NONE -> {}
            Pattern.DOTS -> { var y = r.top + s / 2; var row = 0
                while (y < r.bottom) { var x = r.left + s / 2 + (row % 2) * s / 2; while (x < r.right) { drawCircle(ink, 3f, Offset(x, y)); x += s }; y += s; row++ } }
            Pattern.DIAGONAL -> { var x = r.left - r.height; while (x < r.right) { drawLine(ink, Offset(x, r.bottom), Offset(x + r.height, r.top), 3f); x += s } }
            Pattern.HORIZONTAL -> { var y = r.top + s / 2; while (y < r.bottom) { drawLine(ink, Offset(r.left, y), Offset(r.right, y), 3f); y += s } }
            Pattern.VERTICAL -> { var x = r.left + s / 2; while (x < r.right) { drawLine(ink, Offset(x, r.top), Offset(x, r.bottom), 3f); x += s } }
            Pattern.CROSS -> { var y = r.top + s / 2
                while (y < r.bottom) { var x = r.left + s / 2; while (x < r.right) { drawLine(ink, Offset(x - 4, y), Offset(x + 4, y), 2.5f); drawLine(ink, Offset(x, y - 4), Offset(x, y + 4), 2.5f); x += s }; y += s } }
            Pattern.RINGS -> { var y = r.top + s / 2
                while (y < r.bottom) { var x = r.left + s / 2; while (x < r.right) { drawCircle(ink, 4.5f, Offset(x, y), style = Stroke(2f)); x += s * 1.2f }; y += s * 1.2f } }
            Pattern.CHECKS -> { var y = r.top; var row = 0
                while (y < r.bottom) { var x = r.left + (row % 2) * s / 2; while (x < r.right) { drawRect(ink, Offset(x, y), Size(s / 2, s / 2)); x += s }; y += s / 2; row++ } }
        }
    }
}

// ---------------------------------------------------------------- Resultado
@Composable
fun ResultScreen(vm: GameViewModel) {
    BackHandler { vm.goHome() }
    val lvl = vm.level ?: return
    val ctx = LocalContext.current
    val stars = vm.stars
    val isDaily = vm.mode is Mode.Daily
    val name = stringResource(R.string.app_name)
    val movesWord = stringResource(R.string.moves_word)
    val shareLabel = stringResource(R.string.share)
    Column(
        Modifier.fillMaxSize().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
    ) {
        Text(stringResource(R.string.solved), style = MaterialTheme.typography.titleLarge, color = Workshop.Gold, textAlign = TextAlign.Center)
        Text("★".repeat(stars) + "☆".repeat(3 - stars), style = MaterialTheme.typography.headlineLarge, color = Workshop.Gold)
        Text(stringResource(R.string.result_moves, vm.moves, lvl.par), style = MaterialTheme.typography.titleLarge)
        Text(stringResource(if (stars == 3) R.string.perfect else R.string.near), style = MaterialTheme.typography.bodyLarge, color = Workshop.Mist)
        DyeStrip(Modifier.fillMaxWidth().height(22.dp).clip(RoundedCornerShape(8.dp)), patterns = vm.data.patterns)
        if (isDaily) {
            BigButton(shareLabel) {
                val text = vm.shareText(name, movesWord) ?: return@BigButton
                val send = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text) }
                runCatching { ctx.startActivity(Intent.createChooser(send, shareLabel)) }
            }
        } else {
            BigButton(stringResource(R.string.next_level)) { vm.nextAfterResult() }
        }
        if (stars < 3) {
            OutlinedButton(onClick = { vm.retry() }, modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp)) {
                Text(stringResource(R.string.try_again), style = MaterialTheme.typography.labelLarge, color = Workshop.Text)
            }
        }
        TextButton(onClick = { vm.goHome() }) { Text(stringResource(R.string.home), color = Workshop.Mist) }
    }
}

