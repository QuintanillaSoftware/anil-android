package com.quintanillasoftware.anil.ui

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quintanillasoftware.anil.GameViewModel
import com.quintanillasoftware.anil.R
import com.quintanillasoftware.anil.Screen
import com.quintanillasoftware.anil.audio.Sfx
import com.quintanillasoftware.anil.audio.SoundPlayer
import com.quintanillasoftware.anil.data.DailyReminder
import com.quintanillasoftware.anil.data.Language
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.math.PI
import kotlin.math.sin

/*
 * v0.9.0: Ajustes rediseñados. "El taller al atardecer": un cordel con telas
 * que se mecen, rayos de luz, hojas de jiquilite y la tina de añil abajo.
 * Los interruptores son cordones con una cuenta dorada que se tiñen al
 * encenderse; los volúmenes se ajustan hundiendo una tela en la tina; cada
 * idioma es una tela colgada que se tiñe al tocarla.
 */

private val Crudo = Color(0xFFF1E9D8)
private val CardBg = Color(0xD61C2552)
private val Danger = Color(0xFFF7A58C)
private const val TAU = (2 * PI).toFloat()

@Composable
fun SettingsScreen(vm: GameViewModel, scroll: ScrollState) {
    BackHandler { vm.screen = Screen.HOME }
    LaunchedEffect(vm.settingsScrollTo) {
        val pct = vm.settingsScrollTo
        if (pct >= 0) { delay(400); scroll.scrollTo(scroll.maxValue * pct / 100); vm.settingsScrollTo = -1 }
    }
    Box(Modifier.fillMaxSize()) {
        // El fondo (SettingsBackdrop) lo pinta AppRoot detrás, a pantalla completa.
        Column(
            Modifier.fillMaxSize().verticalScroll(scroll)
                .padding(start = 14.dp, end = 14.dp, top = 96.dp, bottom = 130.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SettingsHeader(vm)
            LanguageCard()
            SoundCard(vm)
            FeelCard(vm)
            PlayCard(vm)
            WorkshopCard(vm)
            Text(stringResource(R.string.set_text), color = Workshop.Mist, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 6.dp))
        }
    }
}

@Composable
private fun SettingsHeader(vm: GameViewModel) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        WoodButton(stringResource(R.string.back)) { vm.screen = Screen.HOME }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.settings), style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
            Text(stringResource(R.string.settings_sub), color = Workshop.Mist, fontSize = 13.sp)
        }
    }
}

/** Botón de madera con su canto oscuro abajo; se hunde al tocarlo. */
@Composable
internal fun WoodButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    var down by remember { mutableStateOf(false) }
    val press by animateFloatAsState(if (down) 1f else 0f, tween(90), label = "madera")
    val scope = rememberCoroutineScope()
    Box(
        modifier.heightIn(min = 48.dp)
            .graphicsLayer { translationY = press * 3.dp.toPx() }
            .drawBehind {
                val r = CornerRadius(14.dp.toPx())
                drawRoundRect(Color(0xFF3E2712), Offset(0f, 3.dp.toPx() * (1 - press)), size, r)
                drawRoundRect(Workshop.Wood, Offset.Zero, size, r)
                // Vetas de la madera.
                for (i in 1..3) {
                    val y = size.height * i / 4f
                    drawLine(Workshop.WoodLight.copy(alpha = 0.45f), Offset(10f, y), Offset(size.width - 10f, y + sin(i * 1.7f) * 4f), 1.2f)
                }
                drawRoundRect(Workshop.WoodLight, Offset.Zero, size, r, style = Stroke(2.dp.toPx()))
            }
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.Button) {
                down = true
                SoundPlayer.play(Sfx.TAP)
                scope.launch { delay(110); down = false; onClick() }
            }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = Workshop.Text, fontSize = 16.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(CardBg)
            .border(1.5.dp, Workshop.Line, RoundedCornerShape(18.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(title, color = Workshop.Gold, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
        content()
    }
}

// ------------------------------------------------------------------ Idioma
@Composable
private fun LanguageCard() {
    val ctx = LocalContext.current
    val activity = ctx.findActivity()
    val current = remember { Language.current(ctx) }
    var picked by remember { mutableStateOf(current) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val shownName = Language.NATIVE[Language.shown(ctx)] ?: ""
    SettingsCard(stringResource(R.string.sec_lang)) {
        Text(stringResource(R.string.set_lang_help), color = Workshop.Mist, fontSize = 13.sp)
        // El cordel del que cuelgan las telas.
        Canvas(Modifier.fillMaxWidth().height(8.dp)) {
            val p = Path().apply { moveTo(0f, 2f); quadraticTo(size.width / 2, size.height + 6f, size.width, 2f) }
            drawPath(p, Workshop.CordLight, style = Stroke(2.dp.toPx()))
        }
        val pick: (String) -> Unit = { code ->
            if (code != picked) {
                picked = code
                SoundPlayer.play(Sfx.SPLASH)
                if (Prefs.haptics) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                // Primero se ve la tela teñirse; luego el juego cambia de idioma.
                scope.launch { delay(650); activity?.let { Language.set(it, code) } }
            }
        }
        LangCloth(stringResource(R.string.lang_auto), stringResource(R.string.lang_auto_now, shownName), picked == Language.AUTO, 0, Modifier.fillMaxWidth()) { pick(Language.AUTO) }
        val codes = Language.CODES.drop(1)
        for (row in codes.chunked(2)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for ((i, code) in row.withIndex()) {
                    LangCloth(Language.NATIVE.getValue(code), null, picked == code, i + 1, Modifier.weight(1f)) { pick(code) }
                }
            }
        }
    }
}

/** Una tela colgada: cruda si no está elegida; al elegirla baja a la tina y sale teñida de añil. */
@Composable
private fun LangCloth(name: String, sub: String?, on: Boolean, seed: Int, modifier: Modifier, onClick: () -> Unit) {
    val dye by animateFloatAsState(if (on) 1f else 0f, tween(600), label = "tinte")
    val clock = rememberSceneClock()
    Box(
        modifier.heightIn(min = 60.dp)
            .graphicsLayer {
                val t = clock.value / 1000f
                // Se mece un poco colgada del cordel; al teñirse baja como si entrara a la tina.
                rotationZ = sin(t * 1.3f + seed * 1.9f) * 1.6f
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0f)
                translationY = sin(dye * PI.toFloat()) * 8.dp.toPx() + dye * 2.dp.toPx()
            }
            .drawBehind {
                val r = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                drawRoundRect(Crudo, cornerRadius = r)
                // El añil sube desde abajo: claro, medio y profundo.
                if (dye > 0f) {
                    val h = size.height * dye
                    drawRect(
                        Brush.verticalGradient(listOf(Indigo.shades[1], Indigo.shades[2], Indigo.shades[3]), startY = size.height - h, endY = size.height),
                        Offset(0f, size.height - h), Size(size.width, h),
                    )
                }
                // Pinzas de madera.
                val pw = 6.dp.toPx(); val ph = 10.dp.toPx()
                drawRect(Workshop.WoodLight, Offset(size.width * 0.18f, -ph * 0.5f), Size(pw, ph))
                drawRect(Workshop.WoodLight, Offset(size.width * 0.82f - pw, -ph * 0.5f), Size(pw, ph))
                drawRoundRect(if (on) Workshop.Gold else Workshop.CordLight, cornerRadius = r, style = Stroke(2.dp.toPx()))
            }
            .selectable(selected = on, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        val fg = if (dye > 0.5f) Workshop.Text else Indigo.shades[3]
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(name, color = fg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false, modifier = Modifier.weight(1f, fill = false))
                if (on) Text(" ✓", color = Workshop.Gold, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
            if (sub != null) Text(sub, color = fg.copy(alpha = 0.85f), fontSize = 12.sp)
        }
    }
}

// ------------------------------------------------------------------ Sonido
@Composable
private fun SoundCard(vm: GameViewModel) {
    val d = vm.data
    SettingsCard(stringResource(R.string.sec_sound)) {
        CordToggle(stringResource(R.string.set_sound), stringResource(R.string.set_sound_d), d.sound) { vm.toggleSound() }
        VatSlider(
            stringResource(R.string.set_music), stringResource(if (d.sound) R.string.set_music_vol_d else R.string.set_needs_sound),
            vm.musicLevel, d.sound, onChange = { vm.setMusicVol(it) },
        )
        VatSlider(
            stringResource(R.string.set_sfx), stringResource(if (d.sound) R.string.set_sfx_vol_d else R.string.set_needs_sound),
            vm.sfxLevel, d.sound, onChange = { vm.setSfxVol(it) }, onDone = { vm.sfxSample() },
        )
    }
}

/**
 * Interruptor de cordón: al encenderse, la cuenta dorada corre por el cordón
 * (con un rebote) y la tela del fondo se tiñe de añil de izquierda a derecha.
 * Toda la fila se toca y TalkBack la lee como interruptor.
 */
@Composable
private fun CordToggle(title: String, desc: String, value: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    val on = value && enabled
    val k by animateFloatAsState(if (on) 1f else 0f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow), label = "cuenta")
    val haptic = LocalHapticFeedback.current
    val alpha = if (enabled) 1f else 0.5f
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(12.dp))
            .toggleable(value = value, enabled = enabled, role = Role.Switch) {
                SoundPlayer.play(if (it) Sfx.TIE else Sfx.UNFOLD)
                if (Prefs.haptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onChange(it)
            }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontSize = 17.sp, color = Workshop.Text.copy(alpha = alpha))
            Text(desc, color = Workshop.Mist.copy(alpha = alpha), fontSize = 13.sp)
        }
        Spacer(Modifier.width(12.dp))
        Canvas(Modifier.size(width = 68.dp, height = 36.dp).graphicsLayer { this.alpha = alpha }) {
            val r = CornerRadius(size.height / 2)
            val kk = k.coerceIn(0f, 1f)
            drawRoundRect(Crudo, cornerRadius = r)
            // Tinte que avanza con la cuenta.
            val pad = 4.dp.toPx()
            val bead = size.height / 2 - pad
            val cx = pad + bead + (size.width - 2 * (pad + bead)) * k
            if (kk > 0f) {
                drawRoundRect(
                    Brush.horizontalGradient(listOf(Indigo.shades[3], Indigo.shades[2])),
                    size = Size(cx + bead, size.height), cornerRadius = r,
                )
            }
            // El cordón, con una curva que se tensa al encender.
            val sag = (1f - kk) * 4.dp.toPx()
            val p = Path().apply {
                moveTo(pad * 2, size.height / 2); quadraticTo(size.width / 2, size.height / 2 + sag, size.width - pad * 2, size.height / 2)
            }
            drawPath(p, Workshop.CordLight, style = Stroke(2.5.dp.toPx()))
            drawRoundRect(if (on) Workshop.Gold else Workshop.Line, cornerRadius = r, style = Stroke(2.dp.toPx()))
            // La cuenta dorada (o de barro cuando está apagado).
            val c = Offset(cx, size.height / 2)
            drawCircle(Color(0x66000000), bead, c + Offset(0f, 2f))
            drawCircle(
                Brush.radialGradient(
                    if (on) listOf(Color(0xFFFFE3A0), Workshop.Gold, Color(0xFFB07A18)) else listOf(Color(0xFFC9CFE8), Workshop.Mist, Color(0xFF6E779E)),
                    center = c - Offset(bead * 0.3f, bead * 0.3f), radius = bead * 1.4f,
                ),
                bead, c,
            )
        }
    }
}

/**
 * Volumen como profundidad en la tina: a la derecha, una tela que baja más
 * entre más alto el volumen y sale teñida hasta donde se hundió.
 */
@Composable
private fun VatSlider(title: String, desc: String, value: Int, enabled: Boolean, onChange: (Int) -> Unit, onDone: () -> Unit = {}) {
    var v by remember { mutableFloatStateOf(value.toFloat()) }
    LaunchedEffect(value) { v = value.toFloat() }
    val alpha = if (enabled) 1f else 0.5f
    val shown = if (enabled) v else 0f
    val clock = rememberSceneClock()
    Column(Modifier.fillMaxWidth().graphicsLayer { this.alpha = alpha }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontSize = 17.sp, color = Workshop.Text)
                Text(desc, color = Workshop.Mist, fontSize = 13.sp)
            }
            Spacer(Modifier.width(10.dp))
            Canvas(Modifier.size(52.dp)) { drawMiniVat(shown / 100f, clock.value / 1000f) }
        }
        Slider(
            value = shown, onValueChange = { v = it; onChange(it.toInt()) }, onValueChangeFinished = onDone,
            valueRange = 0f..100f, enabled = enabled,
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = title },
            colors = SliderDefaults.colors(
                thumbColor = Workshop.Gold, activeTrackColor = Indigo.shades[2], inactiveTrackColor = Crudo.copy(alpha = 0.35f),
                disabledThumbColor = Workshop.Mist, disabledActiveTrackColor = Workshop.Line, disabledInactiveTrackColor = Workshop.Line,
            ),
        )
    }
}

private fun DrawScope.drawMiniVat(level: Float, t: Float) {
    val w = size.width; val h = size.height
    val rim = h * 0.48f
    // Tela que cuelga y baja según el volumen.
    val clothH = h * 0.5f
    val top = h * 0.06f + level * h * 0.34f
    val clothL = w * 0.32f; val clothW = w * 0.36f
    drawRect(Crudo, Offset(clothL, top), Size(clothW, clothH))
    val wet = (top + clothH - rim).coerceAtLeast(0f)
    if (wet > 0f) drawRect(Indigo.shades[2], Offset(clothL, top + clothH - wet), Size(clothW, wet))
    // Tina de barro con añil.
    val p = Path().apply {
        moveTo(w * 0.06f, rim); lineTo(w * 0.16f, h * 0.97f); lineTo(w * 0.84f, h * 0.97f); lineTo(w * 0.94f, rim); close()
    }
    drawPath(p, Workshop.Wood)
    drawRect(Indigo.shades[3], Offset(w * 0.1f, rim + 2f), Size(w * 0.8f, h * 0.1f))
    // Onda en la superficie que crece con el volumen.
    val a = level * h * 0.04f
    val wave = Path().apply {
        moveTo(w * 0.1f, rim + 2f)
        var x = w * 0.1f
        while (x <= w * 0.9f) { lineTo(x, rim + 2f + sin(x / 5f + t * 4f) * a); x += 2f }
    }
    drawPath(wave, Indigo.shades[1], style = Stroke(1.5f))
}

// ------------------------------------------------------------------ Tacto y vista
@Composable
private fun FeelCard(vm: GameViewModel) {
    val d = vm.data
    SettingsCard(stringResource(R.string.sec_feel)) {
        CordToggle(stringResource(R.string.set_haptics), stringResource(R.string.set_haptics_d), d.haptics) { vm.setHaptics(it) }
        CordToggle(stringResource(R.string.set_motion), stringResource(R.string.set_motion_d), d.reduceMotion) { vm.setReduceMotion(it) }
        CordToggle(stringResource(R.string.set_contrast), stringResource(R.string.set_contrast_d), d.highContrast) { vm.setHighContrast(it) }
        // Muestra de los cuatro tonos (con o sin las marcas de alto contraste).
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Canvas(Modifier.fillMaxWidth().height(60.dp)) {
                val z = minOf(size.height, size.width / 4.6f)
                val gap = (size.width - 4 * z) / 3
                for (s in 0..3) {
                    val tl = Offset(s * (z + gap), (size.height - z) / 2)
                    drawRect(Indigo.shades[s], tl, Size(z, z))
                    drawRect(Color(0x33000000), tl, Size(z, z), style = Stroke(1.5f))
                    if (Prefs.highContrast) drawShadeMark(s, tl, z)
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.set_contrast_sample), color = Workshop.Mist, fontSize = 13.sp)
        }
    }
}

// ------------------------------------------------------------------ Para jugar
@Composable
private fun PlayCard(vm: GameViewModel) {
    val d = vm.data
    val ctx = LocalContext.current
    var denied by remember { mutableStateOf(false) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        denied = !ok
        vm.setRemind(ok)
    }
    var noticesDenied by remember { mutableStateOf(false) }
    val askNotices = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        noticesDenied = !ok
        vm.setNotices(ok)
    }
    SettingsCard(stringResource(R.string.sec_play)) {
        // v0.13.0: avisos del taller. Sin el permiso se ven apagados, porque no van a llegar.
        CordToggle(stringResource(R.string.set_notices), stringResource(R.string.set_notices_d), d.notices && !DailyReminder.needsPermission(ctx)) { on ->
            if (on && DailyReminder.needsPermission(ctx)) askNotices.launch(Manifest.permission.POST_NOTIFICATIONS)
            else { noticesDenied = false; vm.setNotices(on) }
        }
        if (noticesDenied) Text(stringResource(R.string.set_remind_denied), color = Danger, fontSize = 13.sp)
        // El del Encargo del día solo hace falta con los del taller apagados.
        val remindOn = d.remind && !d.notices
        if (!d.notices) CordToggle(stringResource(R.string.set_remind), stringResource(R.string.set_remind_d), remindOn) { on ->
            if (on && DailyReminder.needsPermission(ctx)) ask.launch(Manifest.permission.POST_NOTIFICATIONS)
            else { denied = false; vm.setRemind(on) }
        }
        if (denied) Text(stringResource(R.string.set_remind_denied), color = Danger, fontSize = 13.sp)
        if (remindOn) {
            val fmt = remember { DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (h in listOf(8, 12, 19)) {
                    val sel = d.remindHour == h
                    Box(
                        Modifier.weight(1f).heightIn(min = 46.dp).clip(RoundedCornerShape(12.dp))
                            .background(if (sel) Workshop.Gold else Color.Transparent)
                            .border(2.dp, if (sel) Workshop.Gold else Workshop.Line, RoundedCornerShape(12.dp))
                            .selectable(selected = sel, role = Role.RadioButton) { SoundPlayer.play(Sfx.TAP); vm.setRemindHour(h) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(LocalTime.of(h, 0).format(fmt), color = if (sel) Workshop.BgBottom else Workshop.Text, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
        CordToggle(stringResource(R.string.set_left), stringResource(R.string.set_left_d), d.leftHanded) { vm.setLeftHanded(it) }
        CordToggle(stringResource(R.string.set_awake), stringResource(R.string.set_awake_d), d.keepAwake) { vm.setKeepAwake(it) }
        CordToggle(stringResource(R.string.set_fast), stringResource(R.string.set_fast_d), d.fastVat) { vm.setFastVat(it) }
    }
}

// ------------------------------------------------------------------ Tu taller
@Composable
private fun WorkshopCard(vm: GameViewModel) {
    var stage by remember { mutableIntStateOf(0) }
    // La confirmación se desarma sola si no se vuelve a tocar.
    LaunchedEffect(stage) { if (stage in 1..2) { delay(5000); stage = 0 } }
    val haptic = LocalHapticFeedback.current
    val shake = remember { Animatable(0f) }
    LaunchedEffect(stage) { if (stage in 1..2) { shake.snapTo(1f); shake.animateTo(0f, tween(380)) } }
    SettingsCard(stringResource(R.string.sec_data)) {
        WoodButton(stringResource(R.string.set_replay), Modifier.fillMaxWidth()) { vm.replayIntro() }
        Text(stringResource(R.string.set_replay_d), color = Workshop.Mist, fontSize = 13.sp)
        val label = stringResource(
            when (stage) { 1 -> R.string.set_reset_1; 2 -> R.string.set_reset_2; 3 -> R.string.set_reset_done; else -> R.string.set_reset },
        )
        Box(
            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .graphicsLayer { translationX = sin(shake.value * TAU * 3) * shake.value * 6.dp.toPx() }
                .clip(RoundedCornerShape(14.dp))
                .background(if (stage in 1..2) Color(0x339C4A3A) else Color.Transparent)
                .border(2.dp, if (stage == 3) Workshop.Line else Color(0xFF9C4A3A), RoundedCornerShape(14.dp))
                .clickable(enabled = stage < 3, role = Role.Button) {
                    if (Prefs.haptics) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    if (stage == 2) { vm.resetProgress(); SoundPlayer.play(Sfx.SPLASH); stage = 3 } else { SoundPlayer.play(Sfx.MISS); stage++ }
                }
                .padding(horizontal = 12.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(label, color = if (stage == 3) Workshop.Mist else Danger, fontSize = 16.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
        }
        Text(stringResource(R.string.set_reset_d), color = Workshop.Mist, fontSize = 13.sp)
    }
}

// ------------------------------------------------------------------ Fondo
/**
 * El taller al atardecer: pared índigo cálida, rayos de luz que respiran, la
 * viga con el cordel y cuatro telas teñidas que se mecen (suben con el
 * desplazamiento), hojas de jiquilite que flotan y la tina abajo con ondas y
 * burbujas que suben. Con "Reducir movimiento" todo va mucho más lento.
 */
@Composable
fun SettingsBackdrop(modifier: Modifier, scroll: ScrollState) {
    val clock = rememberSceneClock()
    Canvas(modifier) {
        val t = (clock.value % 3_600_000L) / 1000f
        val par = scroll.value.toFloat()
        val w = size.width; val h = size.height
        drawRect(Brush.verticalGradient(listOf(Color(0xFF2A2F66), Workshop.BgTop, Workshop.BgBottom)))
        // Rayos de luz desde la ventana (arriba a la derecha).
        for (i in 0 until 2) {
            val a = 0.07f + 0.05f * (0.5f + 0.5f * sin(t * 0.5f + i * 2f))
            val x0 = w * (0.62f + i * 0.22f)
            val p = Path().apply {
                moveTo(x0, 0f); lineTo(x0 + w * 0.2f, 0f); lineTo(x0 - w * 0.35f, h * 0.75f); lineTo(x0 - w * 0.6f, h * 0.75f); close()
            }
            drawPath(p, Brush.verticalGradient(listOf(Workshop.Gold.copy(alpha = a), Color.Transparent), 0f, h * 0.75f))
        }
        // Polvo que flota en la luz.
        for (i in 0 until 18) {
            val sx = hs(i, 1); val sy = hs(i, 2)
            val x = w * (0.3f + 0.6f * sx) + sin(t * 0.3f + i) * 12f
            val y = (h * sy - t * (4f + 6f * hs(i, 3)) - par * 0.2f).mod(h)
            drawCircle(Workshop.Gold.copy(alpha = 0.25f + 0.25f * sin(t + i)), 1.2f + hs(i, 4) * 1.6f, Offset(x, y))
        }
        // Viga, cordel y telas (se van con el desplazamiento, más despacio que el texto).
        val top = 30.dp.toPx() - par * 0.6f
        val sag = 18.dp.toPx()
        if (top > -400f) {
            drawRect(Workshop.Wood, Offset(0f, top - 40f), Size(w, 44f))
            drawRect(Workshop.WoodLight, Offset(0f, top - 40f), Size(w, 9f))
            val cord = Path().apply { moveTo(0f, top + 14f); quadraticTo(w / 2, top + 14f + sag * 2, w, top + 14f) }
            drawPath(cord, Workshop.CordLight, style = Stroke(5f))
            val cloths = listOf(
                Triple(0.07f, 0.15f, 0), Triple(0.27f, 0.12f, 1), Triple(0.60f, 0.13f, 2), Triple(0.80f, 0.15f, 3),
            )
            for ((i, c) in cloths.withIndex()) {
                val (fx, fw, kind) = c
                val cx = w * fx
                val sagY = top + 14f + sag * (1 - ((fx + fw / 2) * 2 - 1).let { it * it })
                val cw = w * fw; val ch = (cw * (1.3f + 0.25f * (i % 2))).coerceAtMost(58.dp.toPx() + 8.dp.toPx() * (i % 2))
                rotate(sin(t * 0.9f + i * 1.7f) * 4f, Offset(cx + cw / 2, sagY)) {
                    drawHangingCloth(Offset(cx, sagY), Size(cw, ch), kind)
                    drawRect(Workshop.WoodLight, Offset(cx + cw * 0.15f, sagY - 8f), Size(10f, 18f))
                    drawRect(Workshop.WoodLight, Offset(cx + cw * 0.85f - 10f, sagY - 8f), Size(10f, 18f))
                }
            }
        }
        // Hojas de jiquilite que flotan.
        for (i in 0 until 6) {
            val x = w * hs(i, 7) + sin(t * 0.25f + i * 2f) * 30f
            val y = (h * hs(i, 8) - par * 0.35f + sin(t * 0.3f + i) * 24f).mod(h)
            rotate(t * 20f * (if (i % 2 == 0) 1 else -1) + i * 40f, Offset(x, y)) {
                drawOval(
                    (if (i % 3 == 0) Indigo.Green else Color(0xFF7FA34A)).copy(alpha = 0.55f),
                    Offset(x - 14f, y - 6f), Size(28f, 12f),
                )
            }
        }
        // La tina, fija abajo.
        drawVat(t)
    }
}

private fun DrawScope.drawHangingCloth(o: Offset, s: Size, kind: Int) {
    drawRect(Color(0x33000000), o + Offset(4f, 6f), s)
    when (kind) {
        0 -> { drawRect(Indigo.shades[3], o, s); drawRect(Indigo.shades[2], Offset(o.x, o.y + s.height * 0.78f), Size(s.width, s.height * 0.22f)) }
        1 -> { drawRect(Indigo.shades[1], o, s); drawRect(Indigo.shades[3], Offset(o.x, o.y + s.height * 0.35f), Size(s.width, s.height * 0.12f)) }
        2 -> {
            drawRect(Indigo.shades[2], o, s)
            // Anillos de amarrado (kumo).
            val c = Offset(o.x + s.width / 2, o.y + s.height / 2)
            drawCircle(Crudo, s.width * 0.26f, c)
            drawCircle(Indigo.shades[2], s.width * 0.14f, c)
            drawCircle(Crudo, s.width * 0.05f, c)
        }
        else -> { drawRect(Crudo, o, s); drawRect(Indigo.shades[1], o, Size(s.width, s.height * 0.38f)); drawRect(Indigo.shades[2], o, Size(s.width, s.height * 0.16f)) }
    }
}

private fun DrawScope.drawVat(t: Float) {
    val w = size.width; val h = size.height
    val cy = h - 26f
    // Matas de jiquilite a los lados.
    for ((x, dir) in listOf(w * 0.04f to 1f, w * 0.96f to -1f)) {
        for (k in 0 until 4) {
            val sway = sin(t * 0.8f + k + x) * 6f
            val stem = Path().apply { moveTo(x, h); quadraticTo(x + dir * (14f + k * 10f), h - 80f - k * 22f, x + dir * (24f + k * 12f) + sway, h - 110f - k * 26f) }
            drawPath(stem, Color(0xFF5E8A3A), style = Stroke(4f))
            drawOval(Color(0xFF7FA34A), Offset(x + dir * (24f + k * 12f) + sway - 12f, h - 116f - k * 26f), Size(24f, 11f))
        }
    }
    val rx = w * 0.56f; val ry = 70f
    drawOval(Workshop.Wood, Offset(w / 2 - rx, cy - ry * 0.8f), Size(rx * 2, ry * 2))
    drawOval(Workshop.WoodLight, Offset(w / 2 - rx, cy - ry * 0.8f), Size(rx * 2, ry * 2), style = Stroke(4f))
    drawOval(Color(0xFF14204F), Offset(w / 2 - rx * 0.88f, cy - ry * 0.66f), Size(rx * 1.76f, ry * 1.2f))
    drawOval(Indigo.shades[3], Offset(w / 2 - rx * 0.8f, cy - ry * 0.6f), Size(rx * 1.6f, ry * 0.95f))
    // La flor del añil: espuma cobriza y azul en el centro.
    for (i in 0 until 5) {
        val a = t * 0.4f + i * 1.25f
        val c = Offset(w / 2 + sin(a) * rx * 0.25f, cy - ry * 0.15f + sin(a * 1.3f) * 6f)
        drawCircle(Color(0xFF5D7FC4).copy(alpha = 0.55f), 10f + 6f * hs(i, 9), c)
    }
    // Ondas que se abren.
    for (i in 0 until 3) {
        val k = ((t * 0.35f + i / 3f) % 1f)
        val c = Offset(w / 2 + (hs(i, 10) - 0.5f) * rx, cy - ry * 0.15f)
        drawOval(
            Indigo.shades[1].copy(alpha = (1 - k) * 0.6f),
            Offset(c.x - 20f - k * 60f, c.y - 5f - k * 14f), Size(40f + k * 120f, 10f + k * 28f), style = Stroke(2f),
        )
    }
    // Burbujas que suben y se desvanecen.
    for (i in 0 until 7) {
        val k = ((t * (0.18f + 0.1f * hs(i, 11)) + hs(i, 12)) % 1f)
        val x = w / 2 + (hs(i, 13) - 0.5f) * rx * 1.2f + sin(k * 8f + i) * 6f
        val y = cy - ry * 0.2f - k * 170f
        drawCircle((if (i % 3 == 0) Indigo.Green else Indigo.shades[1]).copy(alpha = (1 - k) * 0.8f), 3f + 3f * hs(i, 14), Offset(x, y))
    }
}

/** Número pseudoaleatorio fijo (el dibujo no cambia entre cuadros). */
private fun hs(i: Int, salt: Int): Float {
    var x = i * 374761393 + salt * 668265263
    x = (x xor (x ushr 13)) * 1274126177
    return ((x xor (x ushr 16)) and 0xFFFFFF) / 16777216f
}
