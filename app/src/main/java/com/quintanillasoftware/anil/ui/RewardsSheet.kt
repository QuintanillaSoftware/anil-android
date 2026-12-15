package com.quintanillasoftware.anil.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quintanillasoftware.anil.GameViewModel
import com.quintanillasoftware.anil.R
import com.quintanillasoftware.anil.ads.AdService
import com.quintanillasoftware.anil.audio.SoundPlayer
import com.quintanillasoftware.anil.core.Rewards
import com.quintanillasoftware.anil.nowMs
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sin

internal fun Context.findActivity(): Activity? {
    var c: Context? = this
    while (c is ContextWrapper) { if (c is Activity) return c; c = c.baseContext }
    return null
}

/** Dibuja el icono de la recompensa [i] (manojo de jiquilite o el adorno). */
fun DrawScope.drawRewardIcon(i: Int, now: Long) {
    val r = Rewards.at(i)
    val c = center
    if (r.kind == Rewards.Kind.HINTS) drawJiquiliteBundle(c, size.width * 0.42f, now)
    else when (r.decor) {
        0 -> drawTorogoz(c - Offset(0f, size.height * 0.18f), size.width * 0.2f, now)
        1 -> drawTelar(c + Offset(0f, size.height * 0.08f), size.width * 0.3f, now)
        2 -> drawIzote(c + Offset(0f, size.height * 0.05f), size.width * 0.26f, now)
        else -> drawMarimba(c, size.width * 0.32f, now)
    }
}

/**
 * Recompensas del taller: cada fardo se abre al juntar sus estrellas, y se
 * recibe al ver un video corto (AdMob, videos con recompensa).
 */
@Composable
fun RewardsSheet(vm: GameViewModel, ads: AdService) {
    val activity = LocalContext.current.findActivity()
    var loading by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf<Int?>(null) }
    val scope = rememberCoroutineScope()
    val clock = rememberFrameClock()
    val decorNames = stringArrayResource(R.array.decor_names)
    val decorDesc = stringArrayResource(R.array.decor_desc)
    val d = vm.data
    BackHandler { if (!loading) { vm.showRewards = false; vm.justClaimed = null } }

    fun claim() {
        val act = activity ?: return
        loading = true; msg = null
        ads.prepare(act, allowConsentForm = true, mutedAds = !d.sound)
        scope.launch {
            var waited = 0
            while (!ads.rewardedReady() && waited < 10_000) { delay(250); waited += 250 }
            if (!ads.rewardedReady()) { loading = false; msg = R.string.reward_no_video; return@launch }
            SoundPlayer.stopAmbient()
            ads.showRewarded(act, "recompensa") { res ->
                loading = false
                when (res) {
                    AdService.RewardResult.EARNED -> vm.claimNextReward()
                    AdService.RewardResult.CLOSED_EARLY -> msg = R.string.reward_closed
                    AdService.RewardResult.UNAVAILABLE -> msg = R.string.reward_no_video
                }
                if (vm.data.sound) SoundPlayer.startAmbient()
            }
        }
    }

    fun title(i: Int): String {
        val r = Rewards.at(i)
        return if (r.kind == Rewards.Kind.HINTS) "" else decorNames[r.decor]
    }

    Box(
        Modifier.fillMaxSize().background(Color(0xE60A0E22))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.padding(16.dp).widthIn(max = 440.dp).clip(RoundedCornerShape(20.dp)).background(Workshop.Surface)
                .border(1.5.dp, Workshop.Line, RoundedCornerShape(20.dp)).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.rewards_title), style = MaterialTheme.typography.titleLarge)
                    Text(stringResource(R.string.rewards_sub), color = Workshop.Mist, fontSize = 13.sp)
                }
                Text(stringResource(R.string.stars_total, d.totalStars), color = Workshop.Gold, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
            }
            val ready = vm.rewardsReady
            val shown = d.rewardsClaimed + maxOf(ready, 1) + 3
            val list = rememberLazyListState(initialFirstVisibleItemIndex = maxOf(0, d.rewardsClaimed - 1))
            LazyColumn(Modifier.heightIn(max = 420.dp), state = list, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(shown) { i ->
                    val r = Rewards.at(i)
                    val claimed = i < d.rewardsClaimed
                    val reached = r.stars <= d.totalStars
                    val next = i == d.rewardsClaimed && reached
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                            .background(if (next) Workshop.Gold.copy(alpha = 0.14f) else Color(0xFF16204A))
                            .border(1.5.dp, if (next) Workshop.Gold else Color.Transparent, RoundedCornerShape(14.dp)).padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(58.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF8A5C3E).copy(alpha = if (claimed || next) 1f else 0.45f)), contentAlignment = Alignment.Center) {
                            Canvas(Modifier.size(58.dp)) { drawRewardIcon(i, clock.value) }
                            if (!claimed && !reached) Box(Modifier.size(58.dp).background(Color(0x99131A3A)))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                if (r.kind == Rewards.Kind.HINTS) stringResource(R.string.reward_hints, r.amount) else title(i),
                                color = Workshop.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                if (r.kind == Rewards.Kind.HINTS) stringResource(R.string.reward_hints_desc) else decorDesc[r.decor],
                                color = Workshop.Mist, fontSize = 13.sp,
                            )
                            when {
                                claimed -> Text(stringResource(R.string.reward_claimed), color = Color(0xFF8FD08A), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                next -> Pill(
                                    stringResource(if (loading) R.string.reward_loading else R.string.reward_watch),
                                    Modifier.fillMaxWidth().padding(top = 4.dp), primary = true, glow = !loading, enabled = !loading,
                                ) { claim() }
                                reached -> Text(stringResource(R.string.reward_after_prev), color = Workshop.Mist, fontSize = 13.sp)
                                else -> Text(stringResource(R.string.reward_missing, r.stars - d.totalStars, r.stars), color = Workshop.Gold, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
            msg?.let { Text(stringResource(it), color = Workshop.Gold, fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) }
            if (com.quintanillasoftware.anil.BuildConfig.DEBUG) Text(stringResource(R.string.reward_test_ads), color = Workshop.Mist.copy(alpha = 0.7f), fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            Pill(stringResource(R.string.close_big_rewards), Modifier.fillMaxWidth(), solid = true, enabled = !loading) { vm.showRewards = false; vm.justClaimed = null }
        }

        // Celebración al recibirla: rayos dorados, confeti de tela y el adorno o el manojo.
        vm.justClaimed?.let { i ->
            val t0 = remember(i) { nowMs() }
            Box(
                Modifier.fillMaxSize().background(Color(0xEE0A0E22))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { vm.justClaimed = null },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val now = clock.value
                    val e = ((now - t0) / 1000f)
                    val c = Offset(size.width / 2, size.height * 0.42f)
                    rotate(e * 20f, c) {
                        for (k in 0 until 12) rotate(k * 30f, c) {
                            drawLine(Workshop.Gold.copy(alpha = 0.35f), c + Offset(0f, -90.dp.toPx()), c + Offset(0f, -170.dp.toPx()), 10.dp.toPx(), cap = StrokeCap.Round)
                        }
                    }
                    drawCircle(Brush.radialGradient(listOf(Workshop.Gold.copy(alpha = 0.5f), Color.Transparent), c, 140.dp.toPx()), 140.dp.toPx(), c)
                    for (k in 0 until 60) {
                        val x = (k * 0.618f % 1f) * size.width + sin(e * 2f + k) * 30f
                        val y = -40f + e * (220f + (k % 7) * 50f) - (k % 5) * 80f
                        if (y > size.height || y < -50f) continue
                        val col = listOf(Workshop.Gold, Indigo.shades[1], Indigo.shades[2], Indigo.shades[3], Color.White)[k % 5]
                        rotate(e * 220f + k * 30f, Offset(x, y)) { drawRect(col, Offset(x - 6f, y - 4f), Size(12f, 8f)) }
                    }
                    val pop = (e / 0.6f).coerceIn(0f, 1f)
                    val sc = (pop + 0.25f * sin(pop * Math.PI.toFloat())).coerceAtLeast(0.05f)
                    scale(sc, c) {
                        val r = Rewards.at(i)
                        if (r.kind == Rewards.Kind.HINTS) drawJiquiliteBundle(c, 70.dp.toPx(), now)
                        else drawDecor(r.decor, c, when (r.decor) { 0 -> 34.dp.toPx(); 3 -> 52.dp.toPx(); else -> 46.dp.toPx() }, now)
                    }
                }
                Column(
                    Modifier.align(Alignment.BottomCenter).padding(24.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val r = Rewards.at(i)
                    Text(stringResource(R.string.reward_got), style = MaterialTheme.typography.titleLarge, color = Workshop.Gold)
                    Text(
                        if (r.kind == Rewards.Kind.HINTS) stringResource(R.string.reward_got_hints, r.amount, vm.data.reserveHints)
                        else stringResource(R.string.reward_got_decor, decorNames[r.decor]),
                        color = Workshop.Text, fontSize = 16.sp, textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(4.dp))
                    Pill(stringResource(R.string.reward_great), Modifier.fillMaxWidth(), primary = true) { vm.justClaimed = null }
                }
            }
        }
    }
}
