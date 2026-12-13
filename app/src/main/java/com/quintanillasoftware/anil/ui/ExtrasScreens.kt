package com.quintanillasoftware.anil.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quintanillasoftware.anil.GameViewModel
import com.quintanillasoftware.anil.R
import com.quintanillasoftware.anil.Screen
import com.quintanillasoftware.anil.core.Achievements
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Encabezado de las pantallas nuevas: botón Volver, título y subtítulo. */
@Composable
private fun Header(vm: GameViewModel, title: String, sub: String) {
    Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Pill(stringResource(R.string.back), solid = true) { vm.screen = Screen.HOME }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
            Text(sub, color = Workshop.Mist, fontSize = 13.sp)
        }
    }
}

// ---------------------------------------------------------------- Ajustes
@Composable
fun SettingsScreen(vm: GameViewModel) {
    BackHandler { vm.screen = Screen.HOME }
    val d = vm.data
    Column(Modifier.fillMaxSize()) {
        Header(vm, stringResource(R.string.settings), stringResource(R.string.settings_sub))
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Toggle(stringResource(R.string.set_sound), stringResource(R.string.set_sound_d), d.sound) { vm.toggleSound() }
            Toggle(
                stringResource(R.string.set_music), stringResource(if (d.sound) R.string.set_music_d else R.string.set_needs_sound),
                d.music, enabled = d.sound,
            ) { vm.setMusic(it) }
            Toggle(
                stringResource(R.string.set_sfx), stringResource(if (d.sound) R.string.set_sfx_d else R.string.set_needs_sound),
                d.sfx, enabled = d.sound,
            ) { vm.setSfx(it) }
            Toggle(stringResource(R.string.set_haptics), stringResource(R.string.set_haptics_d), d.haptics) { vm.setHaptics(it) }
            Toggle(stringResource(R.string.set_motion), stringResource(R.string.set_motion_d), d.reduceMotion) { vm.setReduceMotion(it) }
            Toggle(stringResource(R.string.set_contrast), stringResource(R.string.set_contrast_d), d.highContrast) { vm.setHighContrast(it) }
            // Muestra de los cuatro tonos (con o sin las marcas de alto contraste).
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Workshop.Surface)
                    .border(1.5.dp, Workshop.Line, RoundedCornerShape(16.dp)).padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Canvas(Modifier.fillMaxWidth().height(64.dp)) {
                    val z = minOf(size.height, size.width / 4.6f)
                    val gap = (size.width - 4 * z) / 3
                    for (s in 0..3) {
                        val tl = Offset(s * (z + gap), (size.height - z) / 2)
                        drawRect(Indigo.shades[s], tl, Size(z, z))
                        drawRect(Color(0x33000000), tl, Size(z, z), style = Stroke(1.5f))
                        if (Prefs.highContrast) drawShadeMark(s, tl, z)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(stringResource(R.string.set_contrast_sample), color = Workshop.Mist, fontSize = 13.sp)
            }
            Text(stringResource(R.string.set_text), color = Workshop.Mist, fontSize = 14.sp, modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp))
        }
    }
}

/** Un ajuste de sí/no: toda la fila se toca (y TalkBack la lee como interruptor). */
@Composable
private fun Toggle(title: String, desc: String, value: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    val alpha = if (enabled) 1f else 0.5f
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).clip(RoundedCornerShape(16.dp)).background(Workshop.Surface)
            .border(1.5.dp, if (value && enabled) Workshop.Gold.copy(alpha = 0.7f) else Workshop.Line, RoundedCornerShape(16.dp))
            .toggleable(value = value, enabled = enabled, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = Workshop.Text.copy(alpha = alpha))
            Text(desc, color = Workshop.Mist.copy(alpha = alpha), fontSize = 14.sp)
        }
        Spacer(Modifier.width(12.dp))
        // Interruptor con forma de cordón: la cuenta dorada se corre a la derecha.
        val on = value && enabled
        Box(
            Modifier.size(width = 58.dp, height = 32.dp).clip(RoundedCornerShape(16.dp))
                .background(if (on) Workshop.Gold else Workshop.Line.copy(alpha = alpha)),
            contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart,
        ) {
            Box(Modifier.padding(4.dp).size(24.dp).clip(RoundedCornerShape(12.dp)).background(if (on) Workshop.BgBottom else Workshop.Mist.copy(alpha = alpha)))
        }
        Spacer(Modifier.width(8.dp))
        Text(stringResource(if (on) R.string.on else R.string.off), color = if (on) Workshop.Gold else Workshop.Mist, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(26.dp))
    }
}

// ---------------------------------------------------------------- Cuaderno del tintorero
@Composable
fun NotebookScreen(vm: GameViewModel) {
    BackHandler { vm.screen = Screen.HOME }
    // Al salir, los logros dejan de marcarse como nuevos.
    DisposableEffect(Unit) { onDispose { vm.clearAchNew() } }
    val s = vm.stats
    val labels = stringArrayResource(R.array.nb_stat_labels)
    val titles = stringArrayResource(R.array.ach_titles)
    val descs = stringArrayResource(R.array.ach_descs)
    val values = listOf(
        s.levelsWon, s.totalStars, s.perfect, s.underPar, s.cleanWins, s.dailies,
        s.streak, s.bestStreak, s.folds, s.ties, s.dips, s.hintsUsed,
    )
    val done = Achievements.ALL.count { it.done(s) }
    Column(Modifier.fillMaxSize()) {
        Header(vm, stringResource(R.string.nb_title), stringResource(R.string.nb_sub))
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(stringResource(R.string.nb_numbers), style = MaterialTheme.typography.titleMedium, color = Workshop.Gold, modifier = Modifier.semantics { heading() })
            // Números en tarjetas de 3 por fila.
            for (row in values.indices.chunked(3)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (i in row) {
                        Column(
                            Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(Workshop.Surface)
                                .border(1.5.dp, Workshop.Line, RoundedCornerShape(14.dp)).padding(vertical = 10.dp, horizontal = 6.dp)
                                .semantics(mergeDescendants = true) {},
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(values[i].toString(), style = MaterialTheme.typography.titleLarge, color = Workshop.Text)
                            Text(labels[i], color = Workshop.Mist, fontSize = 12.sp, lineHeight = 14.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(R.string.nb_achievements, done, Achievements.ALL.size), style = MaterialTheme.typography.titleMedium, color = Workshop.Gold,
                modifier = Modifier.semantics { heading() },
            )
            for (a in Achievements.ALL) {
                val ok = a.done(s)
                val isNew = a.id in vm.achNew
                val doneText = stringResource(R.string.ach_done)
                val newText = stringResource(R.string.ach_new)
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                        .background(if (ok) Workshop.Surface else Workshop.Surface.copy(alpha = 0.5f))
                        .border(1.5.dp, if (isNew) Workshop.Gold else Workshop.Line, RoundedCornerShape(16.dp))
                        .padding(12.dp)
                        .semantics(mergeDescendants = true) {
                            contentDescription = titles[a.id] + ". " + descs[a.id] + " " + if (ok) doneText else "${a.progress(s)} / ${a.goal}"
                        },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Canvas(Modifier.size(52.dp)) { drawMedal(a.id, ok) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(titles[a.id], style = MaterialTheme.typography.titleMedium, color = if (ok) Workshop.Text else Workshop.Mist, modifier = Modifier.weight(1f, fill = false))
                            if (isNew) Text(
                                newText, color = Workshop.BgBottom, fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(start = 8.dp).clip(RoundedCornerShape(8.dp)).background(Workshop.Gold).padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                        Text(descs[a.id], color = Workshop.Mist, fontSize = 14.sp)
                        if (!ok && a.goal > 1) {
                            // Barra de avance teñida de añil.
                            val f = a.progress(s).toFloat() / a.goal
                            Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(4.dp)).background(Indigo.shades[0].copy(alpha = 0.25f))) {
                                    Box(Modifier.fillMaxWidth(f.coerceIn(0f, 1f)).height(8.dp).background(Indigo.shades[2]))
                                }
                                Spacer(Modifier.width(8.dp))
                                Text("${a.progress(s)} / ${a.goal}", color = Workshop.Mist, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

/**
 * Medalla de tela: un círculo de manta teñido con un dibujo distinto por logro
 * (franjas, círculo de amarre, rombo...), con cinta dorada si ya se ganó.
 */
private fun DrawScope.drawMedal(id: Int, ok: Boolean) {
    val c = center
    val r = size.minDimension * 0.42f
    val base = if (ok) Indigo.shades[3] else Color(0xFF3A426E)
    val light = if (ok) Indigo.shades[0] else Color(0xFF59618C)
    val mid = if (ok) Indigo.shades[1] else Color(0xFF4A527D)
    // Cintas de la medalla.
    if (ok) {
        val ribbon = Path().apply {
            moveTo(c.x - r * 0.55f, c.y + r * 0.4f); lineTo(c.x - r * 0.85f, c.y + r * 1.15f); lineTo(c.x - r * 0.45f, c.y + r * 1.0f)
            lineTo(c.x - r * 0.25f, c.y + r * 1.2f); lineTo(c.x, c.y + r * 0.5f); close()
            moveTo(c.x + r * 0.55f, c.y + r * 0.4f); lineTo(c.x + r * 0.85f, c.y + r * 1.15f); lineTo(c.x + r * 0.45f, c.y + r * 1.0f)
            lineTo(c.x + r * 0.25f, c.y + r * 1.2f); lineTo(c.x, c.y + r * 0.5f); close()
        }
        drawPath(ribbon, Color(0xFFB5653A))
    }
    drawCircle(base, r, c)
    // Dibujo de teñido según el logro (8 variantes que se repiten).
    when (id % 8) {
        0 -> drawCircle(light, r * 0.35f, c)
        1 -> for (k in -1..1) drawRect(light, Offset(c.x - r, c.y + k * r * 0.5f - r * 0.08f), Size(2 * r, r * 0.16f))
        2 -> for (k in -1..1) drawRect(light, Offset(c.x + k * r * 0.5f - r * 0.08f, c.y - r), Size(r * 0.16f, 2 * r))
        3 -> { drawCircle(light, r * 0.6f, c, style = Stroke(r * 0.14f)); drawCircle(mid, r * 0.22f, c) }
        4 -> {
            val p = Path().apply { moveTo(c.x, c.y - r * 0.6f); lineTo(c.x + r * 0.6f, c.y); lineTo(c.x, c.y + r * 0.6f); lineTo(c.x - r * 0.6f, c.y); close() }
            drawPath(p, light)
        }
        5 -> for (k in 0 until 8) {
            val a = k * PI / 4
            drawLine(light, c, c + Offset((cos(a) * r * 0.85f).toFloat(), (sin(a) * r * 0.85f).toFloat()), r * 0.1f)
        }
        6 -> for (i in -1..1) for (j in -1..1) if ((i + j) % 2 == 0) drawRect(light, Offset(c.x + i * r * 0.45f - r * 0.18f, c.y + j * r * 0.45f - r * 0.18f), Size(r * 0.36f, r * 0.36f))
        else -> { drawCircle(mid, r * 0.62f, c); drawCircle(light, r * 0.3f, c) }
    }
    drawCircle(if (ok) Workshop.Gold else Color(0xFF59618C), r, c, style = Stroke(r * 0.12f))
}
