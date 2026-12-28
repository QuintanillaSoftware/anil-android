package com.quintanillasoftware.anil

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import com.quintanillasoftware.anil.audio.SoundPlayer
import com.quintanillasoftware.anil.audio.Sfx
import com.quintanillasoftware.anil.core.Cell
import com.quintanillasoftware.anil.core.Cloth
import com.quintanillasoftware.anil.core.ClothState
import com.quintanillasoftware.anil.core.Effect
import com.quintanillasoftware.anil.core.FoldLine
import com.quintanillasoftware.anil.core.Op
import com.quintanillasoftware.anil.core.Order
import com.quintanillasoftware.anil.core.Orders
import com.quintanillasoftware.anil.core.Guide
import com.quintanillasoftware.anil.core.Rewards
import com.quintanillasoftware.anil.core.Achievements
import com.quintanillasoftware.anil.ui.Prefs
import com.quintanillasoftware.anil.core.Tutorial
import com.quintanillasoftware.anil.core.TieLine
import com.quintanillasoftware.anil.data.SaveData
import com.quintanillasoftware.anil.data.SaveStore
import com.quintanillasoftware.anil.data.Telemetry
import com.quintanillasoftware.anil.data.Alerts
import java.time.LocalDate

enum class Screen { INTRO, HOME, LEVELS, GAME, TUTORIAL, GUIDE, ABOUT, PRIVACY, SETTINGS, NOTEBOOK }
enum class Mode { FOLD, TIE, DYE }

/** Una animación de la tela. La pantalla la corre de 0 a 1 y avisa al terminar. */
sealed interface Anim {
    val durationMs: Int
    data class Fold(
        val pre: Map<Cell, List<Int>>, val post: Map<Cell, List<Int>>, val line: FoldLine,
        val moving: Set<Cell>, val reverse: Boolean, override val durationMs: Int,
    ) : Anim
    data class Rotate(
        val pre: Map<Cell, List<Int>>, val post: Map<Cell, List<Int>>, val reverse: Boolean,
        override val durationMs: Int,
    ) : Anim
    data class Pause(override val durationMs: Int) : Anim
}

data class Outcome(
    val ok: Boolean, val stars: Int, val moves: Int, val par: Int, val mine: List<Int>,
    /** Estrellas totales antes y después de este encargo (para la barra de recompensas). */
    val totalBefore: Int = 0, val totalAfter: Int = 0,
    /** Logros que se acaban de ganar con este encargo (v0.7.0). */
    val newAch: List<Int> = emptyList(),
)

const val HINTS_PER_LEVEL = 2
/** Hasta qué nivel se ve la línea punteada de dónde va cada cordón. */
const val TIE_GUIDE_LEVELS = 15

/** Reloj de las animaciones (el mismo que usa Compose para cada cuadro). */
fun nowMs(): Long = System.nanoTime() / 1_000_000

class GameViewModel(app: Application) : AndroidViewModel(app) {
    private val store = SaveStore(app)
    var data by mutableStateOf(store.load()); private set

    init {
        applyPrefs()
        // Vuelve a programar los avisos (por si cambió la hora del teléfono).
        Alerts.schedule(app, data)
    }

    // ---------------------------------------------------------- Ajustes (v0.7.0)
    /** Pasa los ajustes guardados al sonido y a los dibujos. */
    private fun applyPrefs() {
        SoundPlayer.music = data.music
        SoundPlayer.sfx = data.sfx
        Prefs.haptics = data.haptics
        Prefs.reduceMotion = data.reduceMotion
        Prefs.highContrast = data.highContrast
        SoundPlayer.musicVol = data.musicVol / 100f
        SoundPlayer.sfxVol = data.sfxVol / 100f
        Prefs.leftHanded = data.leftHanded
        Prefs.fastVat = data.fastVat
        Prefs.keepAwake = data.keepAwake
    }

    private fun setPrefs(d: SaveData) {
        data = d
        applyPrefs()
        store.save(data)
    }

    fun setMusic(on: Boolean) {
        setPrefs(data.copy(music = on))
        if (on && data.sound) SoundPlayer.startAmbient()
    }
    fun setSfx(on: Boolean) { setPrefs(data.copy(sfx = on)); if (on) SoundPlayer.play(Sfx.TAP) }
    fun setHaptics(on: Boolean) = setPrefs(data.copy(haptics = on))
    fun setReduceMotion(on: Boolean) = setPrefs(data.copy(reduceMotion = on))
    fun setHighContrast(on: Boolean) = setPrefs(data.copy(highContrast = on))

    // ---------------------------------------------------------- Ajustes nuevos (v0.9.0)
    /** Volumen de la música (0–100). En 0 la música queda apagada, como el interruptor de antes. */
    fun setMusicVol(v: Int) {
        val on = v > 0
        val was = data.music
        setPrefs(data.copy(musicVol = if (on) v else data.musicVol, music = on))
        if (on && !was && data.sound) SoundPlayer.startAmbient()
    }
    fun setSfxVol(v: Int) {
        setPrefs(data.copy(sfxVol = if (v > 0) v else data.sfxVol, sfx = v > 0))
    }
    /** El valor que muestra cada deslizador. */
    val musicLevel get() = if (data.music) data.musicVol else 0
    val sfxLevel get() = if (data.sfx) data.sfxVol else 0
    /** Al soltar el deslizador de efectos suena una muestra con el volumen nuevo. */
    fun sfxSample() { if (data.sound && data.sfx) SoundPlayer.play(Sfx.TAP) }

    fun setRemind(on: Boolean) { setPrefs(data.copy(remind = on)); Alerts.schedule(getApplication<Application>(), data) }
    fun setRemindHour(h: Int) { setPrefs(data.copy(remindHour = h)); Alerts.schedule(getApplication<Application>(), data) }
    /** v0.13.0: avisos del taller. Encenderlos o apagarlos también cuenta como respuesta a la oferta de la portada. */
    fun setNotices(on: Boolean) { setPrefs(data.copy(notices = on, noticesAsked = true)); Alerts.schedule(getApplication<Application>(), data) }
    /** La portada los ofrece una vez, cuando ya se ganó el primer nivel. */
    val offerNotices: Boolean get() = !data.noticesAsked && data.nextLevel > 0 && !showRewards && justClaimed == null
    /** Solo para las pruebas de la CI: con false, la portada vuelve a ofrecerlos. */
    fun debugNoticesAsked(asked: Boolean) = setPrefs(data.copy(noticesAsked = asked))
    fun setLeftHanded(on: Boolean) = setPrefs(data.copy(leftHanded = on))
    fun setKeepAwake(on: Boolean) = setPrefs(data.copy(keepAwake = on))
    fun setFastVat(on: Boolean) = setPrefs(data.copy(fastVat = on))

    /** "Ver la introducción otra vez": la de la mata al azul; al terminar vuelve a Ajustes. */
    var introReturn = Screen.HOME
    /** Solo para las capturas: baja Ajustes a este porcentaje (-1 = nada). */
    var settingsScrollTo by mutableIntStateOf(-1)
    fun replayIntro() { introReturn = Screen.SETTINGS; screen = Screen.INTRO }

    /**
     * Borra el progreso (niveles, estrellas, recompensas, racha, cuaderno y logros).
     * Se conservan los ajustes y que ya vio el tutorial.
     */
    fun resetProgress() {
        val d = data
        setPrefs(
            SaveData(
                sound = d.sound, patterns = d.patterns, tutorialSeen = d.tutorialSeen,
                music = d.music, sfx = d.sfx, haptics = d.haptics, reduceMotion = d.reduceMotion,
                highContrast = d.highContrast, reviewAsked = d.reviewAsked,
                musicVol = d.musicVol, sfxVol = d.sfxVol, remind = d.remind, remindHour = d.remindHour,
                leftHanded = d.leftHanded, keepAwake = d.keepAwake, fastVat = d.fastVat,
                notices = d.notices, noticesAsked = d.noticesAsked,
            ),
        )
    }

    // ---------------------------------------------------------- Cuaderno del tintorero (v0.7.0)
    val stats: Achievements.Stats
        get() {
            val d = data
            return Achievements.Stats(
                reached = d.nextLevel,
                levelsWon = d.stars.size,
                totalStars = d.totalStars,
                perfect = d.stars.values.count { it >= 3 },
                underPar = d.underPar,
                cleanWins = d.cleanWins,
                dailies = d.dailyBest.size,
                streak = d.streak,
                bestStreak = maxOf(d.bestStreak, d.streak),
                noRotateWins = d.stars.keys.count { Orders.isNoRotate(it) },
                decor = Rewards.decorOwned(d.rewardsClaimed).size,
                folds = d.folds,
                ties = d.ties,
                dips = d.dips,
                hintsUsed = d.hintsUsed,
            )
        }

    /** Logros ganados que aún no se ven en el cuaderno (marca "nuevo"). */
    var achNew by mutableStateOf<Set<Int>>(emptySet()); private set
    fun clearAchNew() { achNew = emptySet() }

    /** Avisa una vez, al terminar el encargo, de los logros recién ganados. */
    private fun announceAchievements(): List<Int> {
        val fresh = (Achievements.unlocked(stats) - data.achSeen).sorted()
        if (fresh.isNotEmpty()) {
            data = data.copy(achSeen = data.achSeen + fresh)
            achNew = achNew + fresh
        }
        return fresh
    }

    /** Pedir la reseña de Google Play (una sola vez, tras 3 estrellas desde el nivel 12). */
    var askReview by mutableStateOf(false)

    /** ¿Se usó alguna pista en el nivel actual? (para el logro "Sin ayuda"). */
    private var hintUsedHere = false

    var screen by mutableStateOf(Screen.INTRO)
    var order by mutableStateOf<Order?>(null); private set
    /** Índice del nivel del camino, o -1 en el Encargo del día. */
    var levelIndex by mutableIntStateOf(0); private set
    /** v0.8.0: lugar del taller, la tina y la tela (cambia cada 30 niveles; 0 en el Encargo del día). */
    val pageTheme: Int get() = if (levelIndex < 0) 0 else com.quintanillasoftware.anil.ui.themeOf(levelIndex / Orders.PAGE)
    var cloth by mutableStateOf(Cloth.fresh(4)); private set
    var moves by mutableIntStateOf(0); private set
    var mode by mutableStateOf(Mode.FOLD)
    var anim by mutableStateOf<Anim?>(null); private set
    var opening by mutableStateOf(false); private set
    var outcome by mutableStateOf<Outcome?>(null); private set
    /** Cuándo empezó a oxidarse cada cuadrito recién teñido (verde -> azul). */
    val dyedAt = mutableStateMapOf<Int, Long>()
    /** Sube en cada inmersión: la pantalla lanza el chapuzón y las gotas. */
    var dipCount by mutableIntStateOf(0); private set
    var lastDipDepth by mutableIntStateOf(0); private set
    /** Momento en que terminó de abrirse la tela (destello y sacudida). */
    var revealAt by mutableStateOf(0L); private set
    /** Mensaje corto cuando una acción no se puede (id de texto), y cuándo. */
    var nudge by mutableStateOf<Pair<Int, Long>?>(null); private set

    // ---------------------------------------------------------- Video tutorial
    /** Esta instancia solo reproduce el video tutorial (no guarda nada). */
    var demo = false; private set
    /** En el video, la "mano" baja la tela sola: avance de 0 a 1 hasta [autoDepth] filas. */
    var autoDipRows by mutableFloatStateOf(0f)
    var autoDepth by mutableIntStateOf(0)

    fun loadDemo(o: Order) {
        guideBannerOff = true
        demo = true
        load(0, o)
        guided = false; hintIntro = false; hintsLeft = 0; coachStep = null
    }

    /** Muestra la guía del paso [i] del ejemplo (o la de "abrir" si ya no hay pasos). */
    fun showStep(i: Int?) { coachStep = i }

    fun demoAct(op: Op): Boolean {
        val g = guided; guided = false
        val r = act(op)
        guided = g
        return r
    }

    // ---------------------------------------------------------- Guía "Cómo jugar"
    /** Demostraciones que reproduce el video (índices de Tutorial.EXAMPLES). */
    var tutorialList by mutableStateOf(Tutorial.INTRO); private set
    var tutorialStart by mutableIntStateOf(0); private set
    /** A dónde vuelve el video al salir (portada, guía o el juego). */
    var tutorialReturn by mutableStateOf(Screen.HOME); private set

    fun chapterOpen(ch: Int) = Guide.CHAPTERS[ch].level <= data.nextLevel
    val guideNew: Int get() = Guide.CHAPTERS.indices.count { chapterOpen(it) && it !in data.guideSeen }

    fun markChapterSeen(ch: Int) {
        if (ch !in data.guideSeen) { data = data.copy(guideSeen = data.guideSeen + ch); store.save(data) }
    }

    /** El primer "Jugar": el video de 4 ejemplos, y luego al nivel 1. */
    fun openIntro() {
        tutorialList = Tutorial.INTRO; tutorialStart = 0; tutorialReturn = Screen.HOME
        screen = Screen.TUTORIAL
    }

    /** Desde la guía: todas las demostraciones abiertas, empezando por la del capítulo [ch]. */
    fun openChapterDemo(ch: Int, fromGame: Boolean = false) {
        val demoIdx = Guide.CHAPTERS[ch].demo
        markChapterSeen(ch)
        if (demoIdx < 0) return
        if (fromGame) {
            tutorialList = listOf(demoIdx); tutorialStart = 0; tutorialReturn = Screen.GAME
        } else {
            val list = Guide.CHAPTERS.indices.filter { chapterOpen(it) && Guide.CHAPTERS[it].demo >= 0 }.map { Guide.CHAPTERS[it].demo }
            tutorialList = list; tutorialStart = list.indexOf(demoIdx).coerceAtLeast(0); tutorialReturn = Screen.GUIDE
        }
        screen = Screen.TUTORIAL
    }

    /** Capítulo de la guía que se estrena en el nivel que se está jugando (aviso en el juego). */
    var guideBannerOff by mutableStateOf(false)
    val guideBanner: Int?
        get() {
            if (demo || levelIndex < 0 || guided || guideBannerOff) return null
            val ch = Guide.newAt(levelIndex)
            return if (ch >= 0 && ch !in data.guideSeen) ch else null
        }

    // ---------------------------------------------------------- Recompensas de estrellas
    var showRewards by mutableStateOf(false)
    /** Recompensa recién recibida (índice), para la celebración. */
    var justClaimed by mutableStateOf<Int?>(null)
    val rewardsReady: Int get() = (Rewards.reached(data.totalStars) - data.rewardsClaimed).coerceAtLeast(0)
    val decor: Set<Int> get() = Rewards.decorOwned(data.rewardsClaimed)

    /** El jugador vio el video completo (o no había video): recibe la siguiente recompensa. */
    fun claimNextReward() {
        if (rewardsReady <= 0) return
        val i = data.rewardsClaimed
        val r = Rewards.at(i)
        data = data.copy(
            rewardsClaimed = i + 1,
            reserveHints = data.reserveHints + if (r.kind == Rewards.Kind.HINTS) r.amount else 0,
        )
        store.save(data)
        justClaimed = i
        SoundPlayer.play(Sfx.WIN)
    }

    // ---------------------------------------------------------- Mapa
    fun markMapSeen() {
        if (data.mapSeen != data.nextLevel) { data = data.copy(mapSeen = data.nextLevel); store.save(data) }
    }

    fun markTutorialSeen() {
        if (!data.tutorialSeen) { data = data.copy(tutorialSeen = true); store.save(data) }
    }

    // ---------------------------------------------------------- Guía y pistas
    /** Estados de la tela a lo largo de la solución del maestro (0 = tela nueva). */
    private var path: List<ClothState> = emptyList()
    /** Niveles 1 y 2: cada paso se guía y solo se acepta el paso indicado. */
    var guided by mutableStateOf(false); private set
    /** Paso de la solución que se está mostrando (o null si no hay guía a la vista). */
    var coachStep by mutableStateOf<Int?>(null); private set
    var hintsLeft by mutableIntStateOf(0); private set
    /** Nivel 3: el tutorial presenta la pista (la primera es gratis y obligatoria). */
    var hintIntro by mutableStateOf(false); private set

    /** La acción que la guía muestra ahora; null con guía activa = "Desatar y abrir". */
    val coachOp: Op? get() = if (rotateBack > 0) Op.Rotate else coachStep?.let { order?.solution?.getOrNull(it) }

    /**
     * Pista a la vista pero el jugador giró de más: cuántos giros faltan para volver
     * a la tela del paso que se muestra (0 si ya está ahí o si no se arregla girando).
     */
    private val rotateBack: Int
        get() {
            val st = coachStep ?: return 0
            if (guided) return 0
            val want = path.getOrNull(st) ?: return 0
            if (cloth == want) return 0
            var c = cloth
            for (k in 1..3) {
                c = Cloth.apply(c, Op.Rotate)?.first ?: return 0
                if (c == want) return k
            }
            return 0
        }
    val coachOpen: Boolean get() = coachStep != null && coachOp == null

    private fun stepOf(c: ClothState): Int? = path.indices.lastOrNull { path[it] == c }

    /**
     * Primeros niveles: dónde van los cordones que faltan (o que quedaron en otro hilo).
     * Se busca el paso de la solución con la misma tela doblada y teñida, sin mirar los cordones.
     */
    val tieGuides: List<TieLine>
        get() {
            if (levelIndex !in 0 until TIE_GUIDE_LEVELS || guided || hintIntro || mode != Mode.TIE || opening || outcome != null || demo) return emptyList()
            val c = cloth
            val j = path.indices.lastOrNull { path[it].stacks == c.stacks && path[it].shade == c.shade } ?: return emptyList()
            val want = path[j].ties.toMutableSet()
            (order?.solution?.getOrNull(j) as? Op.Tie)?.let { want += it.line }
            return want.filter { it !in c.ties }
        }

    private fun refreshCoach() {
        coachStep = if (guided) stepOf(cloth) ?: coachStep else null
    }

    /** ¿Ya no quedan pistas gratis ni de reserva? Entonces la siguiente se gana con un video. */
    val hintNeedsVideo: Boolean get() = !hintIntro && hintsLeft <= 0 && data.reserveHints <= 0

    /** ¿La pista ya está a la vista? (no se cobra otra por lo mismo). */
    val hintShowing: Boolean get() = !guided && coachStep != null && !hintIntro

    /**
     * Giros seguidos que pide la pista desde el paso que se muestra (0 si no toca girar).
     * Así la barra dice "Gira la tela 2 veces" y el botón Girar late hasta completarlos.
     */
    val coachRotations: Int
        get() {
            val st = coachStep ?: return 0
            val sol = order?.solution ?: return 0
            var k = 0
            while (sol.getOrNull(st + k) == Op.Rotate) k++
            return (rotateBack + k) % 4
        }

    /**
     * Usa una pista: muestra con animación el siguiente movimiento del maestro.
     * Primero las 2 gratis del nivel, luego las de reserva; después, una por video
     * ([fromVideo] = true cuando AdMob avisó que el video se vio completo;
     * [noVideo] = true cuando no había video y la pista va gratis).
     */
    fun hint(fromVideo: Boolean = false, noVideo: Boolean = false) {
        if (busy || outcome != null) return
        // Si la pista ya se está mostrando, no se gasta otra.
        if (hintShowing) { SoundPlayer.play(Sfx.TAP); return }
        if (!fromVideo && !noVideo && hintNeedsVideo) return
        var step = stepOf(cloth)
        if (step == null) {
            // Te desviaste: vuelve al último estado que sí iba por el camino del maestro.
            val k = undo.indices.lastOrNull { stepOf(undo[it].cloth) != null }
            if (k != null) {
                val sn = undo[k]
                while (undo.size > k) undo.removeAt(undo.size - 1)
                cloth = sn.cloth; log = ArrayList(sn.log); moves = sn.moves
                canUndo = undo.isNotEmpty()
                step = stepOf(cloth)
                nudge = R.string.hint_back to nowMs()
            }
        }
        if (step == null) return
        val origen = when {
            fromVideo -> "video"
            noVideo -> "sin_video"
            hintIntro -> { hintIntro = false; "gratis" }
            hintsLeft > 0 -> { hintsLeft--; "gratis" }
            else -> { data = data.copy(reserveHints = data.reserveHints - 1); store.save(data); "reserva" }
        }
        if (!demo) Telemetry.hint(levelIndex + 1, origen)
        coachStep = step
        if (!demo) { hintUsedHere = true; data = data.copy(hintsUsed = data.hintsUsed + 1) }
        SoundPlayer.play(Sfx.TAP)
    }

    /** Pista por video: avisa en la barra si el jugador cerró el video antes del final. */
    fun hintVideoClosed() { nudge = R.string.hint_video_closed to nowMs() }

    /** No había video (sin internet o sin anuncio): la pista se da igual, gratis (v0.12.2). */
    fun hintWithoutVideo() {
        if (busy || outcome != null) return
        nudge = R.string.hint_video_none to nowMs()
        hint(noVideo = true)
    }

    /**
     * Solo depuración (capturas de la CI, v0.10.1): abre el primer nivel desde el 6 cuya
     * solución gira, justo antes del giro, y da una pista por video (la de girar).
     */
    fun debugTurnHint() {
        for (i in 5 until 300) {
            val o = Orders.level(i)
            if (o.noRotate) continue
            val k = o.solution.indexOfFirst { it == Op.Rotate }
            if (k < 0) continue
            debugOpen(i, k, false)
            debugNoHints()
            hint(fromVideo = true)
            return
        }
    }

    /** Solo depuración: deja el nivel sin pistas gratis (para ver el botón del video). */
    fun debugNoHints() { hintsLeft = 0; hintIntro = false; data = data.copy(reserveHints = 0) }

    private data class Snap(val cloth: ClothState, val log: List<Effect>, val moves: Int)
    private val undo = ArrayList<Snap>()
    var canUndo by mutableStateOf(false); private set
    private var log = ArrayList<Effect>()
    private val queue = ArrayDeque<Pair<Anim, () -> Unit>>()
    private var onAnimEnd: (() -> Unit)? = null

    val busy get() = anim != null || opening

    fun today(): Int = LocalDate.now().let { it.year * 10000 + it.monthValue * 100 + it.dayOfMonth }

    fun openLevel(i: Int) = load(i, Orders.level(i))
    fun openDaily() = load(-1, Orders.daily(today()))

    private fun load(i: Int, o: Order) {
        levelIndex = i
        order = o
        cloth = Cloth.fresh(o.n)
        moves = 0
        undo.clear(); canUndo = false
        log = ArrayList()
        queue.clear(); anim = null; onAnimEnd = null
        opening = false; outcome = null; revealAt = 0L
        dyedAt.clear()
        mode = Mode.FOLD
        path = buildList {
            var c = Cloth.fresh(o.n); add(c)
            for (op in o.solution) { c = Cloth.apply(c, op)?.first ?: break; add(c) }
        }
        guided = i in 0..1
        guideBannerOff = false
        hintIntro = i == 2
        hintsLeft = if (i in 0..1) 0 else HINTS_PER_LEVEL
        coachStep = if (guided) 0 else null
        hintUsedHere = false
        screen = Screen.GAME
        if (!demo) Telemetry.levelStart(i + 1)
    }

    fun restart() { if (!opening) order?.let { load(levelIndex, it) } }

    /** Intenta una acción del jugador. Devuelve false si no se puede (y avisa). */
    fun act(op: Op): Boolean {
        if (busy) return false
        if (op == Op.Rotate && order?.noRotate == true) { nudge = R.string.no_rotate_nudge to nowMs(); return false }
        if (guided || hintIntro) {
            val want = coachOp
            if (op != want) { nudge = (if (hintIntro) R.string.hint_intro_wrong else R.string.coach_wrong) to nowMs(); return false }
        }
        // v0.10.1: ¿la pista a la vista es de girar? (al completar sus giros se acaba: 1 pista = 1 movimiento)
        val hintWasTurn = !guided && coachStep?.let { order?.solution?.getOrNull(it) } == Op.Rotate
        val res = Cloth.apply(cloth, op)
        if (res == null) {
            val msg = when {
                op is Op.Fold && cloth.ties.isNotEmpty() -> R.string.nudge_tied
                op is Op.Fold -> R.string.nudge_fold
                op is Op.Tie -> R.string.nudge_tie
                else -> R.string.nudge_fold
            }
            nudge = msg to nowMs()
            return false
        }
        undo += Snap(cloth, log.toList(), moves); canUndo = true
        cloth = res.first
        if (op.counts) moves++
        if (!demo) when (op) {
            is Op.Fold -> data = data.copy(folds = data.folds + 1)
            is Op.Tie -> data = data.copy(ties = data.ties + 1)
            is Op.Dip -> data = data.copy(dips = data.dips + 1)
            else -> {}
        }
        when (val e = res.second) {
            is Effect.Folded -> {
                log += e
                enqueue(Anim.Fold(e.pre, cloth.stacks, e.line, e.moving, false, 440)) {}
                SoundPlayer.play(Sfx.FOLD)
            }
            is Effect.Rotated -> {
                log += e
                enqueue(Anim.Rotate(e.pre, cloth.stacks, false, 320)) {}
                SoundPlayer.play(Sfx.FOLD)
            }
            Effect.Tied -> SoundPlayer.play(Sfx.TIE)
            is Effect.Dipped -> {
                val t = nowMs() + 380
                e.dyed.forEach { dyedAt[it] = t }
                lastDipDepth = (op as Op.Dip).depth
                dipCount++
                SoundPlayer.play(Sfx.SPLASH)
                SoundPlayer.play(Sfx.AIR, 900)
            }
        }
        // La pista dura un movimiento (o los giros que falten para volver al camino).
        if (guided) refreshCoach()
        else if (coachStep != null) coachStep = when {
            // v0.10.1: una pista es un solo movimiento. Si la pista era girar, sigue viva solo
            // mientras falten giros; al completarlos se acaba y NO muestra lo que sigue (eso es
            // otra pista). Si la pista era otra cosa y el jugador giró de más, sigue mostrando
            // la misma (con los giros para volver), sin adelantar otro paso.
            op == Op.Rotate && hintWasTurn -> {
                val ns = stepOf(cloth)
                when {
                    ns == null -> coachStep
                    order?.solution?.getOrNull(ns) == Op.Rotate -> ns
                    else -> null
                }
            }
            op == Op.Rotate -> coachStep
            else -> null
        }
        return true
    }

    fun undo() {
        if (busy || undo.isEmpty() || guided) return
        val s = undo.removeAt(undo.size - 1)
        cloth = s.cloth; log = ArrayList(s.log); moves = s.moves
        canUndo = undo.isNotEmpty()
        coachStep = null
        SoundPlayer.play(Sfx.TAP)
    }

    private fun enqueue(a: Anim, end: () -> Unit) {
        if (anim == null) { anim = a; onAnimEnd = end } else queue.addLast(a to end)
    }

    /** La pantalla terminó de animar [a]. */
    fun animFinished(a: Anim) {
        if (anim !== a) return
        onAnimEnd?.invoke()
        val next = queue.removeFirstOrNull()
        anim = next?.first
        onAnimEnd = next?.second
        val nf = next?.first
        if (nf is Anim.Fold && nf.reverse) SoundPlayer.play(Sfx.UNFOLD)
    }

    /** Desata los cordones y abre la tela doblez por doblez, al revés. */
    fun open() {
        if (busy) return
        if (guided && !coachOpen) { nudge = R.string.coach_wrong to nowMs(); return }
        coachStep = null
        opening = true
        SoundPlayer.play(Sfx.UNFOLD)
        val hadTies = cloth.ties.isNotEmpty()
        enqueue(Anim.Pause(if (hadTies) 420 else 60)) { cloth = cloth.copy(ties = emptyList()) }
        for (i in log.indices.reversed()) {
            val post = if (i == log.size - 1) cloth.stacks else when (val nx = log[i + 1]) {
                is Effect.Folded -> nx.pre
                is Effect.Rotated -> nx.pre
                else -> cloth.stacks
            }
            when (val e = log[i]) {
                is Effect.Folded -> enqueue(Anim.Fold(e.pre, post, e.line, e.moving, true, 540)) { cloth = cloth.copy(stacks = e.pre) }
                is Effect.Rotated -> enqueue(Anim.Rotate(e.pre, post, true, 380)) { cloth = cloth.copy(stacks = e.pre) }
                else -> {}
            }
        }
        enqueue(Anim.Pause(900)) { revealAt = nowMs() }
        enqueue(Anim.Pause(700)) { finish() }
    }

    private fun finish() {
        if (demo) { opening = false; return }
        val o = order ?: return
        val mine = cloth.shade
        val ok = mine == o.target
        val stars = if (ok) Orders.stars(moves, o.par) else 0
        val before = data.totalStars
        if (ok) {
            SoundPlayer.play(Sfx.WIN)
            data = if (levelIndex >= 0) {
                data.copy(
                    nextLevel = maxOf(data.nextLevel, levelIndex + 1),
                    stars = data.stars + (levelIndex to maxOf(data.stars[levelIndex] ?: 0, stars)),
                )
            } else {
                val d = today()
                val yesterday = LocalDate.now().minusDays(1).let { it.year * 10000 + it.monthValue * 100 + it.dayOfMonth }
                val streak = when (data.lastDaily) { d -> data.streak; yesterday -> data.streak + 1; else -> 1 }
                data.copy(
                    dailyBest = data.dailyBest + (d to minOf(data.dailyBest[d] ?: Int.MAX_VALUE, moves)),
                    lastDaily = d, streak = streak,
                )
            }
            // v0.7.0: números del cuaderno, logros y reseña.
            data = data.copy(
                bestStreak = maxOf(data.bestStreak, data.streak),
                cleanWins = data.cleanWins + if (levelIndex >= 2 && !hintUsedHere) 1 else 0,
                underPar = data.underPar + if (moves < o.par) 1 else 0,
            )
            if (stars == 3 && levelIndex >= 11 && !data.reviewAsked) {
                data = data.copy(reviewAsked = true)
                askReview = true
            }
            store.save(data)
        } else SoundPlayer.play(Sfx.MISS)
        val fresh = if (ok) announceAchievements() else emptyList()
        if (fresh.isNotEmpty()) store.save(data)
        outcome = Outcome(ok, stars, moves, o.par, mine, before, data.totalStars, fresh)
        opening = false
        Telemetry.levelEnd(levelIndex + 1, ok, stars, moves, o.par, hintUsedHere)
    }

    /** v0.10.1: «Tapar la tina»: deja de jugar por ahora y vuelve a la portada (el avance ya quedó guardado). */
    fun coverVatAndRest() {
        if (outcome == null) return
        outcome = null
        store.save(data)
        SoundPlayer.play(Sfx.UNFOLD)
        screen = Screen.HOME
    }

    fun dismissOutcome(next: Boolean) {
        val o = outcome ?: return
        outcome = null
        when {
            next && o.ok && levelIndex >= 0 -> openLevel(levelIndex + 1)
            next && levelIndex < 0 -> screen = Screen.HOME
            else -> restart()
        }
    }

    fun toggleSound() {
        data = data.copy(sound = !data.sound)
        SoundPlayer.enabled = data.sound
        if (data.sound) SoundPlayer.startAmbient()
        store.save(data)
    }

    fun onPause() { store.save(data); SoundPlayer.stopAmbient() }
    fun onResume() { if (data.sound) SoundPlayer.startAmbient() }

    /**
     * Solo en debug (capturas de la CI): progreso de prueba hasta el nivel [n]
     * (estrellas variadas) con [claimed] recompensas reclamadas y el añil del
     * mapa en [seen] (para ver la subida).
     */
    fun debugProgress(n: Int, claimed: Int, seen: Int) {
        val st = (0 until n).associateWith { if (it % 7 == 3) 2 else 3 }
        data = data.copy(nextLevel = n, stars = st, rewardsClaimed = claimed, mapSeen = seen, tutorialSeen = true)
        store.save(data)
    }

    /** Solo en debug (capturas de la CI): números de ejemplo para ver el cuaderno lleno. */
    fun debugNotebook() {
        val n = data.nextLevel
        val days = (1..9).associate { 20261200 + it to 7 }
        data = data.copy(
            folds = n * 3, ties = n, dips = n * 2 + 7, hintsUsed = n / 4, cleanWins = n / 2, underPar = 2,
            streak = 5, bestStreak = 9, lastDaily = today(), dailyBest = data.dailyBest + days,
        )
        val all = Achievements.unlocked(stats)
        data = data.copy(achSeen = all)
        achNew = all.sortedDescending().take(3).toSet()
        store.save(data)
    }

    /**
     * Solo en debug (capturas de la CI): abre el nivel [i] con los primeros
     * [steps] pasos de la solución hechos; [solve] la termina y abre la tela.
     */
    fun debugOpen(i: Int, steps: Int, solve: Boolean) {
        val o = if (i < 0) Orders.daily(today()) else Orders.level(i)
        load(i, o)
        val ops = if (solve) o.solution else o.solution.take(steps)
        for (op in ops) {
            val r = Cloth.apply(cloth, op) ?: break
            cloth = r.first
            if (op.counts) moves++
            if (r.second is Effect.Folded || r.second is Effect.Rotated) log += r.second
        }
        refreshCoach()
        if (solve) { if (guided) coachStep = path.size - 1; open() }
    }
}
