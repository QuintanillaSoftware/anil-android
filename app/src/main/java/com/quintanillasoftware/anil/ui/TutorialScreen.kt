package com.quintanillasoftware.anil.ui

import android.app.Application
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quintanillasoftware.anil.GameViewModel
import com.quintanillasoftware.anil.Mode
import com.quintanillasoftware.anil.R
import com.quintanillasoftware.anil.Screen
import com.quintanillasoftware.anil.core.Op
import com.quintanillasoftware.anil.core.Tutorial
import kotlinx.coroutines.delay

/**
 * "Cómo jugar": un video tutorial que se juega solo. Una mano invisible hace
 * cada paso con la misma guía de las pistas (dedo, flecha y tela fantasma),
 * y la tela de verdad se dobla, se gira, se amarra, se hunde y se abre.
 * Cuatro ejemplos, de sencillo a complejo. Se puede pausar, repetir y saltar.
 */
@Composable
fun TutorialScreen(vm: GameViewModel) {
    val app = LocalContext.current.applicationContext as Application
    val demo = remember { GameViewModel(app) }
    val list = vm.tutorialList
    var ex by remember { mutableIntStateOf(vm.tutorialStart.coerceIn(0, list.size - 1)) }
    var step by remember { mutableIntStateOf(-1) }
    var playing by remember { mutableStateOf(true) }
    var run by remember { mutableIntStateOf(0) }
    val last = list.size - 1
    fun leave(play: Boolean) {
        vm.markTutorialSeen()
        when {
            vm.tutorialReturn == Screen.GAME -> vm.screen = Screen.GAME
            play -> vm.openLevel(vm.data.nextLevel)
            else -> vm.screen = vm.tutorialReturn
        }
    }
    BackHandler { leave(false) }

    LaunchedEffect(ex, run, playing) {
        val e = Tutorial.EXAMPLES[list[ex]]
        demo.loadDemo(Tutorial.order(list[ex]))
        step = -1
        if (!playing) return@LaunchedEffect
        delay(1000)
        for ((i, op) in e.steps.withIndex()) {
            step = i
            when (op) {
                is Op.Fold -> demo.mode = Mode.FOLD
                is Op.Tie -> demo.mode = Mode.TIE
                is Op.Dip -> demo.mode = Mode.DYE
                else -> {}
            }
            demo.showStep(i)
            delay(2600)
            if (op is Op.Dip) {
                demo.autoDepth = op.depth
                animate(0f, 1f, animationSpec = tween(750)) { v, _ -> demo.autoDipRows = v }
                demo.showStep(null)
                demo.demoAct(op)
                delay(250)
                animate(1f, 0f, animationSpec = tween(500)) { v, _ -> demo.autoDipRows = v }
            } else {
                demo.showStep(null)
                demo.demoAct(op)
            }
            while (demo.anim != null) delay(40)
            delay(900)
        }
        step = e.steps.size
        demo.showStep(e.steps.size) // destella "Desatar y abrir"
        delay(1800)
        demo.showStep(null)
        demo.open()
        delay(200)
        while (demo.opening || demo.anim != null) delay(40)
        step = e.steps.size + 1
        delay(4200)
        if (ex < last) ex++ else playing = false
    }

    val titles = stringArrayResource(R.array.tut_titles)
    val captions = stringArrayResource(
        listOf(R.array.tut_d0, R.array.tut_d1, R.array.tut_d2, R.array.tut_d3, R.array.tut_d4, R.array.tut_d5, R.array.tut_d6, R.array.tut_d7)[list[ex]],
    )
    val caption = when {
        step < 0 -> stringResource(R.string.tut_watch)
        else -> captions.getOrElse(step) { "" }
    }
    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color(0xF0131A3A), Color(0xB3131A3A)))).padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Pill("‹", Modifier.width(48.dp), desc = stringResource(R.string.a11y_back)) { leave(false) }
                Column(Modifier.weight(1f).padding(start = 10.dp)) {
                    Text(stringResource(R.string.how_to_play), style = MaterialTheme.typography.titleMedium)
                    Text(titles[list[ex]], color = Workshop.Gold, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
                Text(stringResource(R.string.tut_count, ex + 1, last + 1), color = Workshop.Mist, fontSize = 13.sp)
            }
            Text(
                caption, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Workshop.Text,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Workshop.Gold.copy(alpha = 0.18f)).padding(12.dp),
            )
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            ClothStage(demo, Modifier.fillMaxSize())
            Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                // Los modos se encienden solos, igual que en el juego.
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(Mode.FOLD to R.string.mode_fold, Mode.TIE to R.string.mode_tie, Mode.DYE to R.string.mode_dye).forEach { (m, r) ->
                        Pill(stringResource(r), Modifier.weight(1f), on = demo.mode == m) {}
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Pill("⏮", Modifier.width(56.dp), enabled = ex > 0, desc = stringResource(R.string.a11y_prev)) { ex--; playing = true }
                    Pill(if (playing) "⏸" else "▶", Modifier.width(56.dp)) { playing = !playing; if (playing) run++ }
                    Pill("⏭", Modifier.width(56.dp), enabled = ex < last, desc = stringResource(R.string.a11y_next)) { ex++; playing = true }
                    Pill(stringResource(R.string.tut_try), Modifier.weight(1f), primary = true, glow = !playing || ex == last) { leave(true) }
                }
            }
        }
    }
}
