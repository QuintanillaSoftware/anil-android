package com.quintanillasoftware.anil

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.quintanillasoftware.anil.audio.SoundPlayer
import com.quintanillasoftware.anil.core.Board
import com.quintanillasoftware.anil.core.Level
import com.quintanillasoftware.anil.core.Progression
import com.quintanillasoftware.anil.data.SaveData
import com.quintanillasoftware.anil.data.SaveStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.TimeZone

enum class Screen { HOME, GAME, RESULT }

/** Qué se está jugando: un nivel del camino o el Tinte del día. */
sealed class Mode {
    data class Path(val index: Int) : Mode()
    data class Daily(val yyyymmdd: Int, val number: Long) : Mode()
}

class GameViewModel(app: Application) : AndroidViewModel(app) {
    private val store = SaveStore(app)

    var data by mutableStateOf(store.load())
        private set
    var screen by mutableStateOf(Screen.HOME)
    var mode: Mode? by mutableStateOf(null)
        private set
    var level: Level? by mutableStateOf(null)
        private set
    var board: Board? by mutableStateOf(null)
        private set
    var moves by mutableStateOf(0)
        private set
    var selected: Int? by mutableStateOf(null)
        private set
    var loading by mutableStateOf(false)
        private set
    /** Tina que acaba de quedar terminada (para el destello). */
    var justDone: Int? by mutableStateOf(null)
        private set

    private val history = ArrayList<Board>()

    val canUndo: Boolean get() = history.isNotEmpty()

    // ---------- Fechas sin java.time (minSdk 24)
    fun today(): Int = ymd(Calendar.getInstance())
    private fun yesterday(): Int = ymd(Calendar.getInstance().apply { add(Calendar.DAY_OF_MONTH, -1) })
    private fun ymd(c: Calendar) = c.get(Calendar.YEAR) * 10_000 + (c.get(Calendar.MONTH) + 1) * 100 + c.get(Calendar.DAY_OF_MONTH)
    fun todayNumber(): Long {
        val c = Calendar.getInstance()
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear(); set(c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH))
        }
        return Progression.dailyNumber(utc.timeInMillis / 86_400_000L)
    }

    /** La racha que se muestra: si ayer no se jugó (y hoy tampoco), ya se perdió. */
    val shownStreak: Int get() = if (data.lastDaily == today() || data.lastDaily == yesterday()) data.streak else 0

    // ---------- Empezar a jugar
    fun playPath(index: Int = data.nextLevel) = start(Mode.Path(index)) { Progression.pathLevel(index) }

    fun playDaily() {
        val d = today()
        start(Mode.Daily(d, todayNumber())) { Progression.dailyLevel(d) }
    }

    private fun start(m: Mode, make: () -> Level?) {
        if (loading) return
        loading = true
        viewModelScope.launch {
            val lvl = withContext(Dispatchers.Default) { make() }
            loading = false
            if (lvl == null) return@launch
            mode = m
            level = lvl
            board = lvl.board
            moves = 0
            selected = null
            justDone = null
            history.clear()
            screen = Screen.GAME
        }
    }

    // ---------- Jugar
    fun tapTube(i: Int) {
        val b = board ?: return
        val sel = selected
        when {
            sel == null -> {
                if (b.tubes[i].isNotEmpty() && !b.isTubeDone(i)) { selected = i; SoundPlayer.chime(0, 0.18) }
            }
            sel == i -> selected = null
            b.canPour(sel, i) -> pour(b, sel, i)
            b.tubes[i].isNotEmpty() && !b.isTubeDone(i) -> { selected = i; SoundPlayer.error() }
            else -> { selected = null; SoundPlayer.error() }
        }
    }

    private fun pour(b: Board, from: Int, to: Int) {
        val amount = b.pourAmount(from, to)
        history.add(b)
        val nb = b.pour(from, to)
        board = nb
        moves++
        selected = null
        // Nota según la altura que alcanza el tinte: suena a "llenar".
        SoundPlayer.chime(nb.tubes[to].size + 2, 0.35)
        if (amount > 1) SoundPlayer.chime(nb.tubes[to].size + 4, 0.25, 90)
        if (nb.isTubeDone(to) && nb.tubes[to].isNotEmpty()) {
            justDone = to
            SoundPlayer.chime(7, 0.4, 160)
        }
        if (nb.isSolved()) finish()
    }

    fun undo() {
        if (history.isEmpty()) return
        board = history.removeAt(history.size - 1)
        moves = maxOf(0, moves - 1) // deshacer devuelve el movimiento: pensar no se castiga
        selected = null
        justDone = null
    }

    fun restart() {
        val lvl = level ?: return
        board = lvl.board
        moves = 0
        selected = null
        justDone = null
        history.clear()
    }

    val stars: Int get() = level?.let { Progression.stars(moves, it.par) } ?: 0

    private fun finish() {
        SoundPlayer.activation()
        val lvl = level ?: return
        val s = Progression.stars(moves, lvl.par)
        data = when (val m = mode) {
            is Mode.Path -> data.copy(
                nextLevel = maxOf(data.nextLevel, m.index + 1),
                stars = data.stars + (m.index to maxOf(s, data.stars[m.index] ?: 0)),
            )
            is Mode.Daily -> {
                val best = minOf(moves, data.dailyBest[m.yyyymmdd] ?: Int.MAX_VALUE)
                val streak = when (data.lastDaily) {
                    m.yyyymmdd -> data.streak
                    yesterday() -> data.streak + 1
                    else -> 1
                }
                data.copy(dailyBest = data.dailyBest + (m.yyyymmdd to best), streak = streak, lastDaily = m.yyyymmdd)
            }
            null -> data
        }
        store.save(data)
        screen = Screen.RESULT
    }

    fun shareText(gameName: String, movesWord: String): String? {
        val m = mode as? Mode.Daily ?: return null
        val lvl = level ?: return null
        return Progression.shareText(gameName, m.number, moves, lvl.par, movesWord)
    }

    fun nextAfterResult() {
        when (mode) {
            is Mode.Path -> playPath(data.nextLevel)
            else -> screen = Screen.HOME
        }
    }

    fun retry() {
        restart()
        screen = Screen.GAME
    }

    fun goHome() {
        screen = Screen.HOME
        selected = null
    }

    fun toggleSound() {
        data = data.copy(sound = !data.sound)
        SoundPlayer.enabled = data.sound
        store.save(data)
    }

    fun togglePatterns() {
        data = data.copy(patterns = !data.patterns)
        store.save(data)
    }

    fun onPause() {
        store.save(data)
        SoundPlayer.stopAll()
    }

    // ---------- Solo para las capturas automáticas de la CI (versión debug)
    /** Abre el nivel [index] y aplica los primeros [steps] movimientos de la solución óptima. */
    fun debugOpen(index: Int, steps: Int, solve: Boolean) {
        viewModelScope.launch {
            val lvl = withContext(Dispatchers.Default) { Progression.pathLevel(index) } ?: return@launch
            mode = Mode.Path(index); level = lvl; board = lvl.board; moves = 0; history.clear(); selected = null
            screen = Screen.GAME
            val n = if (solve) lvl.solution.size else minOf(steps, lvl.solution.size)
            for (k in 0 until n) { val mv = lvl.solution[k]; board?.let { pour(it, mv.from, mv.to) } }
        }
    }
}
