package com.quintanillasoftware.anil.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quintanillasoftware.anil.GameViewModel
import com.quintanillasoftware.anil.R
import com.quintanillasoftware.anil.Screen
import com.quintanillasoftware.anil.core.Guide
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * "Cómo jugar": la guía del taller. Un capítulo por herramienta (teñir,
 * doblar, girar, amarrar...), cada uno con su dibujo animado y, si tiene, un
 * video donde la mano lo hace por ti. Los capítulos se abren al llegar al
 * nivel donde la herramienta empieza a importar, y los nuevos se marcan.
 */
@Composable
fun GuideScreen(vm: GameViewModel) {
    BackHandler { vm.screen = Screen.HOME }
    val titles = stringArrayResource(R.array.guide_titles)
    val bodies = stringArrayResource(R.array.guide_bodies)
    val clock = rememberFrameClock()
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Pill(stringResource(R.string.back), solid = true) { vm.screen = Screen.HOME }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.how_to_play), style = MaterialTheme.typography.titleLarge)
                Text(stringResource(R.string.guide_sub), color = Workshop.Mist, fontSize = 13.sp)
            }
        }
        LazyColumn(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(Guide.CHAPTERS.size) { i ->
                val ch = Guide.CHAPTERS[i]
                val open = vm.chapterOpen(i)
                val isNew = open && i !in vm.data.guideSeen && vm.data.nextLevel > 0
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                        .background(if (open) Workshop.Surface else Workshop.Surface.copy(alpha = 0.45f))
                        .border(1.5.dp, if (isNew) Workshop.Gold else Workshop.Line, RoundedCornerShape(16.dp))
                        .clickable(enabled = open) { if (ch.demo >= 0) vm.openChapterDemo(i) else vm.markChapterSeen(i) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(62.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF131A3A)), contentAlignment = Alignment.Center) {
                        Canvas(Modifier.size(54.dp)) { if (open) drawGuideIcon(ch.icon, clock) else drawLock() }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(titles[i], style = MaterialTheme.typography.titleMedium, color = if (open) Workshop.Text else Workshop.Mist, modifier = Modifier.weight(1f, fill = false))
                            if (isNew) Text(
                                stringResource(R.string.guide_new), color = Workshop.BgBottom, fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(start = 8.dp).clip(RoundedCornerShape(8.dp)).background(Workshop.Gold).padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                        Text(
                            if (open) bodies[i] else stringResource(R.string.guide_locked, ch.level + 1),
                            color = Workshop.Mist, fontSize = 14.sp,
                        )
                        if (open && ch.demo >= 0) Text(stringResource(R.string.guide_watch), color = Workshop.Gold, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawLock() {
    val c = center
    val u = size.width / 10
    drawRoundRect(Workshop.Mist.copy(alpha = 0.5f), Offset(c.x - 2.5f * u, c.y - u * 0.5f), Size(5 * u, 4 * u), androidx.compose.ui.geometry.CornerRadius(u * 0.6f))
    drawArc(Workshop.Mist.copy(alpha = 0.5f), 180f, 180f, false, Offset(c.x - 1.7f * u, c.y - 3.2f * u), Size(3.4f * u, 5.4f * u), style = Stroke(u * 0.7f))
}

/** Dibujos animados de cada capítulo (un ciclo cada 2,4 s). */
private fun DrawScope.drawGuideIcon(icon: Guide.Icon, clock: State<Long>) {
    val now = clock.value
    val ph = (now % 2400L) / 2400f
    val w = size.width
    val u = w / 10
    val c = center
    fun cloth(tl: Offset, s: Float, col: Color = Indigo.shades[0]) = drawRect(col, tl, Size(s, s))
    val ease = (1 - kotlin.math.cos(ph * 2 * PI.toFloat())) / 2 // 0 -> 1 -> 0
    when (icon) {
        Guide.Icon.DYE -> {
            val y = u * 1.5f + ease * u * 2.5f
            drawRect(Color(0xFF1C2A6E), Offset(0f, u * 6.5f), Size(w, u * 3.5f))
            cloth(Offset(u * 2.5f, y), u * 5)
            val wet = (y + u * 5 - u * 6.5f).coerceAtLeast(0f)
            if (wet > 0) drawRect(lerp(Indigo.Green, Indigo.shades[2], 0.3f), Offset(u * 2.5f, y + u * 5 - wet), Size(u * 5, wet))
            drawRect(Indigo.shades[2], Offset(u * 2.5f, y + u * 3.5f), Size(u * 5, u * 1.5f * (1 - ease)))
        }
        Guide.Icon.OPEN, Guide.Icon.FOLD -> {
            val f = if (icon == Guide.Icon.FOLD) ease else 1 - ease
            cloth(Offset(u * 2, u * 5), u * 6)
            drawRect(Indigo.shades[2], Offset(u * 2, u * 8), Size(u * 6, u))
            // Solapa que se dobla hacia abajo.
            val h = u * 3 * (1 - 2 * f)
            drawRect(if (h >= 0) Indigo.shades[0] else Color(0xFFD9CCB0), Offset(u * 2, if (h >= 0) u * 5 - h else u * 5), Size(u * 6, abs(h)))
            if (icon == Guide.Icon.OPEN) drawRect(Indigo.shades[2], Offset(u * 2, u * 2), Size(u * 6, u * (1 - f) * 1f))
        }
        Guide.Icon.ROTATE, Guide.Icon.NO_ROTATE -> {
            val a = if (icon == Guide.Icon.ROTATE) (ph * 4).toInt() * 90f + 90f * ((ph * 4 % 1f).let { if (it > 0.6f) (it - 0.6f) / 0.4f else 0f }) else 0f
            rotate(a, c) {
                cloth(Offset(u * 3, u * 3), u * 4)
                drawRect(Indigo.shades[3], Offset(u * 3, u * 6), Size(u * 4, u))
            }
            drawArc(Workshop.Gold, -60f, 280f, false, Offset(u, u), Size(u * 8, u * 8), style = Stroke(u * 0.6f, cap = StrokeCap.Round))
            if (icon == Guide.Icon.NO_ROTATE) drawLine(Color(0xFFE07050), Offset(u, u * 9), Offset(u * 9, u), u * 0.9f, cap = StrokeCap.Round)
        }
        Guide.Icon.HINT -> {
            cloth(Offset(u * 2, u * 2), u * 6)
            drawLine(Workshop.Gold, Offset(u * 5, u * 2.5f), Offset(u * 5, u * 7.5f), u * 0.5f, cap = StrokeCap.Round)
            val p = Offset(u * 5, u * 2.5f + ph * u * 5)
            drawCircle(Color.White.copy(alpha = 0.3f), u * 1.6f, p)
            drawCircle(Color.White, u * 0.9f, p)
            drawCircle(Workshop.Gold, u * 0.9f, p, style = Stroke(u * 0.3f))
        }
        Guide.Icon.STARS -> {
            for (k in 0 until 3) {
                val b = (sin((ph - k * 0.15f) * 2 * PI.toFloat()) * 0.5f + 0.5f)
                scale(0.8f + 0.3f * b, Offset(u * (2 + k * 3), u * (if (k == 1) 4.2f else 5.2f))) {
                    drawStar(Offset(u * (2 + k * 3), u * (if (k == 1) 4.2f else 5.2f)), u * 1.5f, Workshop.Gold)
                }
            }
        }
        Guide.Icon.UNDO -> {
            drawArc(Workshop.Text, 200f, 230f * (0.3f + 0.7f * ease), false, Offset(u * 2, u * 2), Size(u * 6, u * 6), style = Stroke(u * 0.8f, cap = StrokeCap.Round))
            val tip = Path().apply { moveTo(u * 1.2f, u * 4.2f); lineTo(u * 3.4f, u * 4.6f); lineTo(u * 1.9f, u * 6.4f); close() }
            drawPath(tip, Workshop.Text)
        }
        Guide.Icon.TONES -> {
            for (k in 0 until 3) {
                val on = ph * 3 > k
                drawRect(if (on) Indigo.shades[k + 1] else Indigo.shades[0], Offset(u * (1.5f + k * 2.5f), u * 2.5f), Size(u * 2.2f, u * 5))
            }
        }
        Guide.Icon.TIE -> {
            cloth(Offset(u * 2, u * 2), u * 6, Indigo.shades[2])
            drawRect(Indigo.shades[0], Offset(u * 4.4f, u * 2), Size(u * 1.2f, u * 6))
            val k = ease
            drawLine(Workshop.CordLight, Offset(u * 5, u * 2), Offset(u * 5, u * 2 + u * 6 * k), u * 0.7f, cap = StrokeCap.Round)
        }
        Guide.Icon.DIAGONAL -> {
            cloth(Offset(u * 2, u * 2), u * 6)
            val f = ease
            val tri = Path().apply {
                moveTo(u * 2, u * 2); lineTo(u * 8, u * 8)
                lineTo(u * 8 - u * 6 * f, u * 2 + u * 6 * f); close()
            }
            drawPath(tri, Color(0xFFD9CCB0))
            drawLine(Workshop.Gold, Offset(u * 2, u * 2), Offset(u * 8, u * 8), u * 0.3f)
        }
        Guide.Icon.BETWEEN -> {
            cloth(Offset(u * 2, u * 2), u * 6)
            drawRect(Indigo.shades[1], Offset(u * 2, u * 2), Size(u * 6, u))
            drawRect(Indigo.shades[1], Offset(u * 2, u * 7), Size(u * 6, u))
            drawRect(Indigo.shades[3].copy(alpha = ease), Offset(u * 2, u * 2), Size(u, u * 6))
            drawRect(Indigo.shades[3].copy(alpha = ease), Offset(u * 7, u * 2), Size(u, u * 6))
        }
        Guide.Icon.ALL -> {
            val pat = listOf(3, 0, 0, 3, 0, 2, 2, 0, 0, 2, 2, 0, 3, 0, 0, 3)
            val z = u * 1.5f
            val reveal = (ph * 1.3f).coerceAtMost(1f)
            for (i in pat.indices) {
                val show = i / 16f < reveal
                drawRect(if (show) Indigo.shades[pat[i]] else Indigo.shades[0], Offset(u * 2 + (i % 4) * z, u * 2 + (i / 4) * z), Size(z + 0.5f, z + 0.5f))
            }
        }
        Guide.Icon.DAILY -> {
            drawRect(Indigo.shades[0], Offset(u * 2, u * 2.5f), Size(u * 6, u * 6))
            drawRect(Color(0xFFB5653A), Offset(u * 2, u * 2.5f), Size(u * 6, u * 1.5f))
            drawLine(Workshop.Text, Offset(u * 3.5f, u * 1.6f), Offset(u * 3.5f, u * 3.2f), u * 0.5f)
            drawLine(Workshop.Text, Offset(u * 6.5f, u * 1.6f), Offset(u * 6.5f, u * 3.2f), u * 0.5f)
            for (k in 0 until 6) drawRect(if (k == (ph * 6).toInt()) Indigo.shades[3] else Indigo.shades[1], Offset(u * (2.6f + (k % 3) * 1.7f), u * (4.7f + (k / 3) * 1.7f)), Size(u * 1.2f, u * 1.2f))
        }
        Guide.Icon.REWARDS -> {
            val jump = abs(sin(ph * 2 * PI.toFloat())) * u
            drawCircle(Workshop.Gold.copy(alpha = 0.25f), u * 4, c)
            drawBundle(Offset(c.x, c.y + u * 0.5f - jump), u * 2.6f, Indigo.shades[3], Workshop.Gold)
        }
    }
}
