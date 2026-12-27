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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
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
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.sp
import com.quintanillasoftware.anil.GameViewModel
import com.quintanillasoftware.anil.ads.AdService
import com.quintanillasoftware.anil.core.Guide
import com.quintanillasoftware.anil.core.Rewards
import com.quintanillasoftware.anil.audio.SoundPlayer
import com.quintanillasoftware.anil.audio.Sfx
import androidx.compose.runtime.mutableStateListOf
import kotlinx.coroutines.launch
import kotlin.math.PI
import com.quintanillasoftware.anil.HINTS_PER_LEVEL
import com.quintanillasoftware.anil.core.Op
import com.quintanillasoftware.anil.Mode
import com.quintanillasoftware.anil.R
import com.quintanillasoftware.anil.Screen
import com.quintanillasoftware.anil.core.Orders
import com.quintanillasoftware.anil.nowMs
import kotlin.math.sin

@Composable
fun AppRoot(vm: GameViewModel, ads: AdService) {
    val aboutScroll = rememberScrollState()
    val settingsScroll = rememberScrollState()
    Box(Modifier.fillMaxSize().background(Workshop.background)) {
        if (vm.screen == Screen.GAME || vm.screen == Screen.TUTORIAL) WorkshopBackdrop(Modifier.fillMaxSize(), vm.decor, if (vm.screen == Screen.GAME) vm.pageTheme else 0)
        if (vm.screen == Screen.ABOUT) AboutBackdrop(Modifier.fillMaxSize(), aboutScroll)
        if (vm.screen == Screen.SETTINGS) SettingsBackdrop(Modifier.fillMaxSize(), settingsScroll)
    }
    // v0.10.0: el Cuaderno pinta su mesa y su candil hasta los bordes (él mismo deja libres las barras del sistema).
    Box(Modifier.fillMaxSize().then(if (vm.screen == Screen.NOTEBOOK) Modifier else Modifier.safeDrawingPadding())) {
        when (vm.screen) {
            Screen.INTRO -> IntroScreen(vm)
            Screen.HOME -> HomeScreen(vm)
            Screen.LEVELS -> LevelsScreen(vm)
            Screen.GAME -> GameScreen(vm, ads)
            Screen.TUTORIAL -> TutorialScreen(vm)
            Screen.GUIDE -> GuideScreen(vm)
            Screen.ABOUT -> AboutScreen(vm, ads, aboutScroll)
            Screen.PRIVACY -> PrivacyScreen(vm)
            Screen.SETTINGS -> SettingsScreen(vm, settingsScroll)
            Screen.NOTEBOOK -> NotebookScreen(vm)
        }
        if (vm.showRewards || vm.justClaimed != null) RewardsSheet(vm, ads)
        if (vm.screen == Screen.HOME && vm.offerNotices) NoticesOffer(vm)
    }
}

/** v0.13.0: la portada ofrece una vez los avisos del taller y, si hace falta, pide el permiso de Android. */
@Composable
private fun NoticesOffer(vm: GameViewModel) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val ask = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
    ) { ok -> vm.setNotices(ok) }
    BackHandler { vm.setNotices(false) }
    Box(
        Modifier.fillMaxSize().background(Color(0xE60A0E22))
            .clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) {},
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.padding(20.dp).widthIn(max = 420.dp).clip(RoundedCornerShape(20.dp)).background(Workshop.Surface)
                .border(1.5.dp, Workshop.Line, RoundedCornerShape(20.dp)).verticalScroll(rememberScrollState()).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Image(painterResource(R.drawable.logo_anil), contentDescription = null, modifier = Modifier.size(72.dp).clip(RoundedCornerShape(16.dp)))
            Text(stringResource(R.string.offer_title), style = MaterialTheme.typography.titleLarge, color = Workshop.Text, textAlign = TextAlign.Center)
            Text(stringResource(R.string.offer_text), color = Workshop.Mist, fontSize = 15.sp, textAlign = TextAlign.Center)
            Pill(stringResource(R.string.offer_yes), Modifier.fillMaxWidth(), primary = true) {
                if (com.quintanillasoftware.anil.data.DailyReminder.needsPermission(ctx)) ask.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                else vm.setNotices(true)
            }
            Pill(stringResource(R.string.offer_no), Modifier.fillMaxWidth(), solid = true) { vm.setNotices(false) }
        }
    }
}

// ---------------------------------------------------------------- Piezas comunes
@Composable
fun Pill(
    text: String, modifier: Modifier = Modifier, primary: Boolean = false, on: Boolean = false,
    enabled: Boolean = true, glow: Boolean = false, solid: Boolean = false,
    /** Lo que lee TalkBack cuando el botón es solo un símbolo (‹, ↶, ✕...). */
    desc: String? = null,
    onClick: () -> Unit,
) {
    val bg = when { primary -> Workshop.Gold; on -> Workshop.Text; solid -> Workshop.Surface; else -> Workshop.Surface.copy(alpha = 0.88f) }
    val fg = if (primary || on) Workshop.BgBottom else Workshop.Text
    // "Destello": el botón que hay que tocar late y se rodea de dorado.
    val pulse = if (glow) {
        val tr = rememberInfiniteTransition(label = "destello")
        tr.animateFloat(0f, 1f, infiniteRepeatable(tween(650), RepeatMode.Reverse), label = "p")
    } else null
    Box(
        modifier
            .graphicsLayer { val p = if (Prefs.reduceMotion) 0f else pulse?.value ?: 0f; scaleX = 1f + 0.07f * p; scaleY = 1f + 0.07f * p }
            .then(if (pulse != null) Modifier.border(3.dp, Workshop.Gold.copy(alpha = if (Prefs.reduceMotion) 1f else 0.55f + 0.45f * (pulse.value)), RoundedCornerShape(16.dp)).padding(3.dp) else Modifier)
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(bg.copy(alpha = if (enabled) bg.alpha else 0.4f))
            .border(1.5.dp, if (primary || on) bg else Workshop.Line, RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        // v0.9.0: si la palabra más larga no cabe a lo ancho (p. ej. «Tourner» en un teléfono
        // angosto), la letra se achica un poco en vez de partir la palabra a la mitad.
        androidx.compose.foundation.layout.BoxWithConstraints(contentAlignment = Alignment.Center) {
            val measurer = androidx.compose.ui.text.rememberTextMeasurer()
            val style = androidx.compose.material3.LocalTextStyle.current.merge(
                androidx.compose.ui.text.TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 15.sp),
            )
            val avail = if (constraints.hasBoundedWidth) constraints.maxWidth else Int.MAX_VALUE
            val widest = remember(text, style) {
                text.split(' ', '\n').filter { it.isNotEmpty() }.maxOfOrNull { measurer.measure(it, style, softWrap = false).size.width } ?: 0
            }
            val fs = if (widest > avail && avail > 0) (15f * avail / widest * 0.97f).coerceAtLeast(11f) else 15f
            Text(
                text, color = fg.copy(alpha = if (enabled) 1f else 0.6f), fontWeight = FontWeight.SemiBold, fontSize = fs.sp, textAlign = TextAlign.Center,
                modifier = if (desc != null) Modifier.semantics { contentDescription = desc } else Modifier,
            )
        }
    }
}

/** Dibuja un diseño de tela n×n. [compare] marca en dorado los cuadros distintos. */
fun DrawScope.drawPattern(shades: List<Int>, n: Int, compare: List<Int>? = null) {
    val z = size.width / n
    for (i in shades.indices) {
        val tl = Offset((i % n) * z, (i / n) * z)
        drawRect(Indigo.shades[shades[i]], tl, Size(z + 0.5f, z + 0.5f))
        if (Prefs.highContrast) drawShadeMark(shades[i], tl, z)
        if (compare != null && compare[i] != shades[i]) drawRect(Workshop.Gold, tl + Offset(2f, 2f), Size(z - 4f, z - 4f), style = Stroke(3f))
    }
}

@Composable
fun PatternView(shades: List<Int>, n: Int, modifier: Modifier, compare: List<Int>? = null) {
    val desc = stringResource(R.string.a11y_pattern, n)
    Canvas(modifier.aspectRatio(1f).clip(RoundedCornerShape(8.dp)).semantics { contentDescription = desc }) { drawPattern(shades, n, compare) }
}

// ---------------------------------------------------------------- Portada
/** Texto pequeño sobre la tina animada: lleva un fondo suave para leerse siempre. */
@Composable
private fun Readable(text: String, color: Color, size: Int, weight: FontWeight = FontWeight.Normal, onClick: (() -> Unit)? = null) {
    Text(
        text, color = color, fontSize = size.sp, fontWeight = weight, textAlign = TextAlign.Center,
        textDecoration = if (onClick != null) TextDecoration.Underline else null,
        modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(Color(0xB3131A3A))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick).heightIn(min = 40.dp).wrapContentHeight() else Modifier)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

@Composable
fun HomeScreen(vm: GameViewModel) {
    val d = vm.data
    val showcase = remember { listOf(Orders.level(6), Orders.level(14), Orders.level(25)) }
    val doneToday = d.dailyBest[vm.today()]
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val sceneH = 360.dp
        val minBottom = (maxHeight - sceneH).coerceAtLeast(0.dp)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Box(Modifier.fillMaxWidth().height(sceneH)) {
                HomeScene(showcase, Modifier.fillMaxSize(), vm.decor)
                Column(Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    // El logo «Michi del taller» junto al nombre, mirando la tina.
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painterResource(R.drawable.logo_anil), contentDescription = null,
                            modifier = Modifier.padding(end = 10.dp).size(58.dp).clip(RoundedCornerShape(14.dp)),
                        )
                        AnilWordmark(60.sp)
                    }
                }
            }
            // La mitad de abajo es la tina por dentro: el añil sube, burbujea y fermenta.
            Box(Modifier.fillMaxWidth().heightIn(min = minBottom)) {
                HomeVat(Modifier.matchParentSize())
                Column(
                    Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, top = 24.dp, bottom = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Readable(stringResource(R.string.tagline), Workshop.Gold, 19, FontWeight.Medium)
                    Pill(
                        if (d.nextLevel == 0) stringResource(R.string.play_first) else stringResource(R.string.play_path, d.nextLevel + 1),
                        Modifier.fillMaxWidth(), primary = true, glow = d.nextLevel == 0,
                    ) { if (!d.tutorialSeen && d.nextLevel == 0) vm.openIntro() else vm.openLevel(d.nextLevel) }
                    if (vm.rewardsReady > 0) {
                        Pill(stringResource(R.string.reward_ready_home), Modifier.fillMaxWidth(), primary = true, glow = true) { vm.showRewards = true }
                    }
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Workshop.Surface).border(1.5.dp, Workshop.Line, RoundedCornerShape(16.dp))
                            .clickable { vm.openDaily() }.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(stringResource(R.string.daily_title), style = MaterialTheme.typography.titleMedium, color = Workshop.Text)
                        Text(
                            if (doneToday != null) (if (doneToday == 1) stringResource(R.string.daily_done_one) else stringResource(R.string.daily_done, doneToday)) else stringResource(R.string.daily_play),
                            color = Workshop.Mist, fontSize = 15.sp,
                        )
                        if (d.streak > 0) Text(stringResource(R.string.streak, d.streak), color = Workshop.Gold, fontSize = 14.sp)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val nw = vm.guideNew
                        Pill(
                            if (nw > 0 && d.nextLevel > 0) stringResource(R.string.how_to_play_new, nw) else stringResource(R.string.how_to_play),
                            Modifier.weight(1f), solid = true,
                        ) { vm.screen = Screen.GUIDE }
                        Pill(stringResource(R.string.levels), Modifier.weight(1f), solid = true) { vm.screen = Screen.LEVELS }
                    }
                    Pill(stringResource(if (d.sound) R.string.sound_on else R.string.sound_off), Modifier.fillMaxWidth(), solid = true) { vm.toggleSound() }
                    // v0.7.0: el cuaderno (números y logros) y los ajustes.
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Pill(stringResource(R.string.notebook) + if (vm.achNew.isNotEmpty()) " •" else "", Modifier.weight(1f), solid = true, glow = vm.achNew.isNotEmpty()) { vm.screen = Screen.NOTEBOOK }
                        Pill(stringResource(R.string.settings), Modifier.weight(1f), solid = true) { vm.screen = Screen.SETTINGS }
                    }
                    Readable(stringResource(R.string.fact), Workshop.Mist, 14)
                    Readable(stringResource(R.string.studio) + "  ›", Workshop.Text, 13) { vm.screen = Screen.ABOUT }
                    // v0.11.0: las redes del estudio, colgadas en el tendedero del taller.
                    SocialClothesline(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xB3131A3A)).padding(vertical = 10.dp, horizontal = 6.dp), clothW = 54.dp)
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Juego
@Composable
fun GameScreen(vm: GameViewModel, ads: AdService) {
    val o = vm.order ?: return
    BackHandler { if (!vm.opening) vm.screen = Screen.HOME }
    // v0.9.0: "Pantalla siempre encendida" mientras se juega.
    val view = androidx.compose.ui.platform.LocalView.current
    androidx.compose.runtime.DisposableEffect(Prefs.keepAwake) {
        view.keepScreenOn = Prefs.keepAwake
        onDispose { view.keepScreenOn = false }
    }
    var big by remember { mutableStateOf(false) }
    val who = stringArrayResource(R.array.who)
    val what = stringArrayResource(R.array.what)
    val beatT = rememberInfiniteTransition(label = "encargo")
    val beat by beatT.animateFloat(1f, 1.05f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "latido")
    var nudgeOn by remember { mutableStateOf(false) }
    LaunchedEffect(vm.nudge) { if (vm.nudge != null) { nudgeOn = true; kotlinx.coroutines.delay(2600); nudgeOn = false } }
    // Pistas por video: cuando se acaban las gratis y las de reserva, cada pista sale de un video con recompensa.
    val activity = androidx.compose.ui.platform.LocalContext.current.findActivity()
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var videoLoading by remember { mutableStateOf(false) }
    val needVideo = vm.hintNeedsVideo && !vm.guided
    // El video se precarga en silencio en cuanto hace falta (el aviso de consentimiento, si lo exige la ley, solo al tocar).
    LaunchedEffect(needVideo) { if (needVideo && activity != null) ads.prepare(activity, allowConsentForm = false, mutedAds = !vm.data.sound) }
    fun hintByVideo() {
        val act = activity ?: return
        if (videoLoading || vm.busy || vm.outcome != null) return
        if (vm.hintShowing) { vm.hint(); return }
        videoLoading = true
        ads.prepare(act, allowConsentForm = true, mutedAds = !vm.data.sound)
        scope.launch {
            if (!ads.awaitRewarded()) { videoLoading = false; vm.hintWithoutVideo(); return@launch }
            SoundPlayer.stopAmbient()
            ads.showRewarded(act, "pista") { res ->
                videoLoading = false
                when (res) {
                    AdService.RewardResult.EARNED -> vm.hint(fromVideo = true)
                    AdService.RewardResult.CLOSED_EARLY -> vm.hintVideoClosed()
                    AdService.RewardResult.UNAVAILABLE -> vm.hintWithoutVideo()
                }
                if (vm.data.sound) SoundPlayer.startAmbient()
            }
        }
    }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color(0xF0131A3A), Color(0xB3131A3A))))
                    .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Pill("‹", Modifier.width(48.dp), desc = stringResource(R.string.a11y_back)) { if (!vm.opening) vm.screen = Screen.HOME }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        if (vm.levelIndex >= 0) stringResource(R.string.level_n, vm.levelIndex + 1) else stringResource(R.string.daily_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(stringResource(R.string.order_from, who[o.who], what[o.what]), color = Workshop.Mist, fontSize = 13.sp, maxLines = 1)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.moves_par, vm.moves, o.par), color = Workshop.Gold, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        if (o.noRotate) Text(
                            "  " + stringResource(R.string.no_rotate_badge), color = Workshop.Text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(start = 6.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFFB5653A)).padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    // El encargo late suave para invitar a tocarlo.
                    PatternView(o.target, o.n, Modifier.size(64.dp).graphicsLayer { val b = if (Prefs.reduceMotion) 1f else beat; scaleX = b; scaleY = b }.border(2.dp, Workshop.Gold, RoundedCornerShape(8.dp)).clickable { big = true })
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
                cOp == Op.Rotate && vm.coachRotations >= 2 -> stringResource(R.string.coach_rotate_n, vm.coachRotations)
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
                    val reserve = vm.data.reserveHints
                    Pill(
                        when {
                            videoLoading -> stringResource(R.string.hint_btn_loading)
                            needVideo -> stringResource(R.string.hint_btn_video)
                            !vm.hintIntro && vm.hintsLeft == 0 && reserve > 0 -> stringResource(R.string.hint_btn_reserve, reserve)
                            else -> stringResource(R.string.hint_btn, if (vm.hintIntro) HINTS_PER_LEVEL else vm.hintsLeft)
                        },
                        primary = vm.hintIntro, glow = vm.hintIntro, enabled = !videoLoading,
                    ) { if (needVideo) hintByVideo() else vm.hint() }
                }
            }
            // Herramienta nueva en este nivel: invita a verla en la guía.
            vm.guideBanner?.let { ch ->
                val gt = stringArrayResource(R.array.guide_titles)
                Row(
                    Modifier.padding(horizontal = 12.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        .background(Workshop.Surface).border(1.5.dp, Workshop.Gold, RoundedCornerShape(12.dp)).padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.guide_banner, gt[ch]), color = Workshop.Text, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    if (Guide.CHAPTERS[ch].demo >= 0) Pill(stringResource(R.string.guide_banner_go), primary = true) { vm.openChapterDemo(ch, fromGame = true) }
                    Spacer(Modifier.width(6.dp))
                    Pill("✕", Modifier.width(44.dp), desc = stringResource(R.string.a11y_close)) { vm.markChapterSeen(ch); vm.guideBannerOff = true }
                }
            }
            // La tina ocupa todo el fondo; los controles flotan sobre el depósito, como sobre vidrio.
            Box(Modifier.weight(1f).fillMaxWidth()) {
                ClothStage(vm, Modifier.fillMaxSize())
                Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(Mode.FOLD to R.string.mode_fold, Mode.TIE to R.string.mode_tie, Mode.DYE to R.string.mode_dye).forEach { (m, r) ->
                            Pill(stringResource(r), Modifier.weight(1f), on = vm.mode == m, glow = needMode == m && vm.mode != m) { vm.mode = m }
                        }
                    }
                    // v0.9.0: en modo zurdo la fila se refleja: "Desatar y abrir" queda bajo el pulgar izquierdo.
                    Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        val undoB = @Composable { Pill("↶", Modifier.width(52.dp), enabled = vm.canUndo && !vm.busy && !vm.guided, desc = stringResource(R.string.a11y_undo)) { vm.undo() } }
                        val restartB = @Composable { Pill("↺", Modifier.width(52.dp), enabled = !vm.opening, desc = stringResource(R.string.a11y_restart)) { vm.restart() } }
                        val turns = if (cOp == Op.Rotate && !vm.hintIntro) vm.coachRotations else 0
                        val rotateB = @Composable {
                            Pill(
                                stringResource(R.string.rotate) + if (turns >= 2) " ×$turns" else "", Modifier.weight(1.2f), enabled = !vm.busy && !o.noRotate,
                                glow = cOp == Op.Rotate && !vm.hintIntro,
                            ) { vm.act(Op.Rotate) }
                        }
                        val openB = @Composable { Pill(stringResource(R.string.open), Modifier.weight(1.5f), primary = true, enabled = !vm.busy, glow = vm.coachOpen) { vm.open() } }
                        if (Prefs.leftHanded) { openB(); rotateB(); restartB(); undoB() } else { undoB(); restartB(); rotateB(); openB() }
                    }
                }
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
    val t0 = remember(r) { nowMs() }
    val clock = rememberFrameClock()
    // Cada estrella entra con rebote, su propio sonido de marimba y un estallido.
    val starAt = remember(r) { mutableStateListOf(0L, 0L, 0L) }
    LaunchedEffect(r) {
        if (!r.ok) return@LaunchedEffect
        for (i in 0 until r.stars) {
            kotlinx.coroutines.delay(if (i == 0) 450L else 380L)
            starAt[i] = nowMs()
            SoundPlayer.play(listOf(Sfx.STAR1, Sfx.STAR2, Sfx.STAR3)[i])
            launch { pops[i].animateTo(1f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessLow)) }
        }
        for (i in r.stars until 3) { kotlinx.coroutines.delay(200L); pops[i].animateTo(1f, spring()) }
    }
    Box(Modifier.fillMaxSize().background(Color(0xDB0A0E22)), contentAlignment = Alignment.Center) {
        // Confeti de tela: cuadritos índigo y dorados que caen girando (3 estrellas).
        if (r.ok && r.stars == 3 && !Prefs.reduceMotion) Canvas(Modifier.fillMaxSize()) {
            val t = (clock.value - t0 - 1300) / 1000f
            if (t > 0f) for (k in 0 until 70) {
                val x = (k * 0.618f % 1f) * size.width + sin(t * 2f + k) * 30f
                val y = -40f + (t * (180f + (k % 7) * 40f)) + (k % 5) * -60f
                if (y > size.height || y < -50f) continue
                val col = listOf(Workshop.Gold, Indigo.shades[1], Indigo.shades[2], Indigo.shades[3], Color.White)[k % 5]
                rotate(t * 220f + k * 30f, Offset(x, y)) { drawRect(col, Offset(x - 6f, y - 4f), Size(12f, 8f)) }
            }
        }
        Column(
            // v0.10.1: con el tercer botón puede no caber en teléfonos bajitos: se desliza.
            Modifier.padding(20.dp).widthIn(max = 420.dp).clip(RoundedCornerShape(20.dp)).background(Workshop.Surface)
                .verticalScroll(rememberScrollState()).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                stringResource(if (!r.ok) R.string.res_miss else if (r.moves < r.par) R.string.res_better else R.string.res_ok),
                style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center,
            )
            val starsDesc = stringResource(R.string.a11y_stars, r.stars)
            if (r.ok) Row(Modifier.clearAndSetSemantics { contentDescription = starsDesc }) {
                for (i in 0 until 3) Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                    val got = i < r.stars
                    if (got) Canvas(Modifier.size(64.dp)) {
                        val at = starAt[i]
                        if (at == 0L) return@Canvas
                        val e = ((clock.value - at) / 900f).coerceIn(0f, 1f)
                        val c = center
                        // Aura dorada que respira.
                        val breathe = 0.8f + 0.2f * sin(clock.value / 300f)
                        drawCircle(Brush.radialGradient(listOf(Workshop.Gold.copy(alpha = 0.55f * breathe), Color.Transparent), c, size.width * 0.75f), size.width * 0.75f, c)
                        // Anillo que se expande y chispas que salen disparadas.
                        if (e < 1f && !Prefs.reduceMotion) {
                            drawCircle(Color.White.copy(alpha = 0.8f * (1 - e)), size.width * (0.3f + e * 0.9f), c, style = Stroke(4f * (1 - e) + 1f))
                            for (k in 0 until 12) {
                                val a = k * (2 * PI / 12) + i
                                val d = size.width * (0.25f + e * 1.1f)
                                val p = c + Offset((kotlin.math.cos(a) * d).toFloat(), (sin(a) * d).toFloat())
                                drawCircle((if (k % 2 == 0) Workshop.Gold else Indigo.shades[1]).copy(alpha = 1 - e), 5f * (1 - e) + 1.5f, p)
                            }
                        }
                    }
                    Text(
                        if (got) "★" else "☆", fontSize = 46.sp, color = if (got) Workshop.Gold else Workshop.Mist.copy(alpha = 0.5f),
                        modifier = Modifier.graphicsLayer {
                            val v = pops[i].value
                            scaleX = v; scaleY = v
                            rotationZ = (1 - v) * -90f
                        },
                    )
                }
            }
            Text(
                if (r.ok) (if (r.moves == 1) stringResource(R.string.res_moves_one, r.par) else stringResource(R.string.res_moves, r.moves, r.par)) + (if (r.stars < 3) " " + stringResource(R.string.res_par, r.par) else "")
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
            if (r.ok && vm.levelIndex >= 0) ResultRewardLine(vm, r)
            // v0.7.0: logros recién ganados.
            if (r.newAch.isNotEmpty()) {
                val at = stringArrayResource(R.array.ach_titles)
                Text(
                    if (r.newAch.size == 1) stringResource(R.string.res_ach_one, at[r.newAch[0]]) else stringResource(R.string.res_ach_many, r.newAch.size),
                    color = Workshop.Gold, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF16204A)).padding(10.dp),
                )
            }
            // v0.7.0: compartir el Encargo del día (imagen de la tela y cuadritos, como los juegos diarios).
            if (r.ok && vm.levelIndex < 0) {
                val ctx = androidx.compose.ui.platform.LocalContext.current
                Pill("↗ " + stringResource(R.string.share), Modifier.fillMaxWidth(), solid = true) { DailyShare.share(ctx, vm, o, r) }
            }
            // v0.7.0: la reseña de Google Play se pide una sola vez, cuando ya pasaron las estrellas.
            if (vm.askReview) {
                val act = androidx.compose.ui.platform.LocalContext.current.findActivity()
                LaunchedEffect(Unit) {
                    kotlinx.coroutines.delay(2600)
                    vm.askReview = false
                    if (act != null) ReviewAsk.launch(act)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill(stringResource(if (r.ok) R.string.again else R.string.try_again), Modifier.weight(1f)) { vm.dismissOutcome(false) }
                if (r.ok) Pill(
                    stringResource(if (vm.levelIndex >= 0) R.string.next_level else R.string.home), Modifier.weight(1f), primary = true,
                ) { vm.dismissOutcome(true) }
            }
            // v0.10.1: tercer botón para dejar de jugar por ahora: se tapa la tina y se vuelve a la portada.
            if (!(r.ok && vm.levelIndex < 0)) Pill(
                stringResource(R.string.cover_vat), Modifier.fillMaxWidth(), solid = true,
                desc = stringResource(R.string.cover_vat_desc),
            ) { vm.coverVatAndRest() }
        }
    }
}

/**
 * Debajo de las estrellas: cuánto falta para la siguiente recompensa. Si este
 * encargo la alcanzó, lo celebra y lleva a abrirla. Así las 3 estrellas importan.
 */
@Composable
private fun ResultRewardLine(vm: GameViewModel, r: com.quintanillasoftware.anil.Outcome) {
    val d = vm.data
    val crossed = Rewards.reached(r.totalAfter) > Rewards.reached(r.totalBefore) && vm.rewardsReady > 0
    val nextIdx = d.rewardsClaimed + vm.rewardsReady
    val next = Rewards.at(nextIdx)
    val prev = if (nextIdx == 0) 0 else Rewards.at(nextIdx - 1).stars
    val f = ((d.totalStars - prev).toFloat() / (next.stars - prev)).coerceIn(0f, 1f)
    val gained = r.totalAfter - r.totalBefore
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF16204A))
            .border(1.5.dp, if (crossed) Workshop.Gold else Color.Transparent, RoundedCornerShape(12.dp)).padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (crossed) {
            Text(stringResource(R.string.res_reward_ready), color = Workshop.Gold, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Pill(stringResource(R.string.res_reward_open), Modifier.fillMaxWidth(), primary = true, glow = true) { vm.showRewards = true }
        } else {
            Text(
                (if (gained > 0) stringResource(R.string.res_stars_gained, gained) + " " else "") +
                    stringResource(R.string.reward_next_bar, d.totalStars, next.stars),
                color = Workshop.Text, fontSize = 14.sp,
            )
            Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(Workshop.Line)) {
                Box(Modifier.fillMaxWidth(f).height(8.dp).clip(RoundedCornerShape(4.dp)).background(Workshop.Gold))
            }
            if (r.stars < 3) Text(stringResource(R.string.res_go_three), color = Workshop.Mist, fontSize = 12.sp)
        }
    }
}
