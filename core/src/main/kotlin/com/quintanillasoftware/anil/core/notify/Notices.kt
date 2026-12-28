package com.quintanillasoftware.anil.core.notify

import java.util.Calendar
import java.util.TimeZone
import kotlin.random.Random

/**
 * Avisos del taller (v0.13.0): a qué hora suenan. Lógica pura, sin Android (la misma de Constelia).
 *
 * Cada día hay hasta tres, a una hora al azar dentro de su franja y con al menos
 * 4 horas entre uno y otro: mañana (6 a 11), tarde (12 a 18) y noche (18 a 21).
 */
object NoticeClock {
    const val MIN_GAP_MIN = 4 * 60
    /** Android puede retrasar un poco la alarma: ese margen ya va descontado de cada franja. */
    const val WINDOW_MIN = 10
    /** El margen termina 5 minutos antes que la franja: Android suele entregar la alarma justo al final. */
    const val TAIL_MIN = 5
    const val SLOTS = 3
    val START = intArrayOf(6 * 60, 12 * 60, 18 * 60)
    val END = intArrayOf(11 * 60, 18 * 60, 21 * 60)

    /** Minutos del día en que toca cada aviso. El mismo día y la misma semilla dan siempre lo mismo. */
    fun plan(dayKey: Int, seed: Long): IntArray {
        val r = Random(seed * 1_000_003L + dayKey)
        val gap = MIN_GAP_MIN + WINDOW_MIN
        val lastNight = END[2] - WINDOW_MIN - TAIL_MIN
        val m = r.nextInt(START[0], END[0] - WINDOW_MIN - TAIL_MIN + 1)
        // La tarde no puede pasarse tanto que la noche se quede sin sus 4 horas.
        val a = r.nextInt(maxOf(START[1], m + gap), lastNight - gap + 1)
        val n = r.nextInt(maxOf(START[2], a + gap), lastNight + 1)
        return intArrayOf(m, a, n)
    }

    /** Franja a la que pertenece un minuto del día, o -1. */
    fun slotAt(minute: Int): Int = (0 until SLOTS).firstOrNull { minute >= START[it] && minute < END[it] } ?: -1

    fun dayKey(c: Calendar): Int = c.get(Calendar.YEAR) * 10000 + (c.get(Calendar.MONTH) + 1) * 100 + c.get(Calendar.DAY_OF_MONTH)
    fun minuteOf(c: Calendar): Int = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)

    /** Identifica un aviso concreto: día y franja. */
    fun token(dayKey: Int, slot: Int): Int = dayKey * 10 + slot

    /**
     * Momento del próximo aviso después de [now]. Si el anterior ([lastShown]) llegó tarde,
     * este se corre para guardar las 4 horas; si ya no cabe en su franja, se salta.
     */
    fun next(now: Long, seed: Long, lastShown: Long, lastToken: Int, zone: TimeZone): Long {
        val shown = if (lastShown > now) 0L else lastShown // alguien atrasó el reloj
        for (d in 0..2) {
            val day = Calendar.getInstance(zone).apply { timeInMillis = now; add(Calendar.DAY_OF_YEAR, d) }
            val key = dayKey(day)
            val plan = plan(key, seed)
            for (s in 0 until SLOTS) {
                if (token(key, s) == lastToken) continue
                val at = maxOf(atMinute(day, plan[s]), shown + MIN_GAP_MIN * 60_000L)
                if (at > now && at <= atMinute(day, END[s] - WINDOW_MIN - TAIL_MIN)) return at
            }
        }
        return 0L
    }

    private fun atMinute(day: Calendar, minute: Int): Long = (day.clone() as Calendar).apply {
        set(Calendar.HOUR_OF_DAY, minute / 60); set(Calendar.MINUTE, minute % 60); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

/** Un aviso listo para mostrar. [id] es único por texto: sirve para no repetir. */
class Notice(val id: String, val title: String, val text: String)

/** Lo que el aviso necesita saber del momento y del jugador. */
class NoticeContext(
    val now: Long,
    val zone: TimeZone,
    val slot: Int,
    /** Idioma que se muestra: es, en, pt o fr. */
    val lang: String,
    /** Racha viva (0 si ya se rompió). */
    val streak: Int = 0,
    val dailySolved: Boolean = false,
    /** Niveles que faltan para la página siguiente del mapa y su rango (0 = no decirlo). */
    val levelsToRank: Int = 0,
    val nextRank: String = "",
    /** Estrellas que faltan para la próxima recompensa (0 = no decirlo). */
    val starsToReward: Int = 0,
    /** Última vez que se abrió el juego (0 = no se sabe). */
    val lastOpenAt: Long = 0L,
    /** Hora en punto con el formato del teléfono ("23:00", "11:00 p. m."). */
    val hourText: (Long, TimeZone) -> String,
)

/**
 * Qué dice cada aviso. Reúne los textos que encajan con la fecha, la hora, el mes, la Luna,
 * la hora en las ciudades del azul y el avance del jugador, y elige uno al azar que no haya salido.
 */
object Notices {
    val LANGS = listOf("es", "en", "pt", "fr")

    private class Line(val key: List<String>, val texts: List<String>)
    /** El texto se arma solo para el que sale elegido: hay miles de candidatos. */
    private class Candidate(val group: String, val theme: String, val id: String, val make: () -> Notice)

    /** Peso de cada grupo en el sorteo. "date" no entra: siempre va primero. */
    private val weights = mapOf(
        "slot" to 14, "whim" to 30, "order" to 18, "city" to 13, "fact" to 6, "craft" to 4, "riddle" to 4, "michi" to 5, "saying" to 4,
        "voice" to 4, "tip" to 3, "place" to 3, "month" to 4, "week" to 8, "moon" to 14, "streak" to 8, "daily" to 3, "rank" to 4,
        "reward" to 4, "away" to 12,
    )

    /** Tras salir una ciudad o un cliente, cuántos avisos pasan antes de que pueda volver. */
    private const val THEME_REST = 45

    private fun rows(block: String) = block.trim().lines().map { it.split('|') }
    private fun parse(block: String, keys: Int, texts: Int = 8): List<Line> = rows(block).map { f ->
        require(f.size == keys + texts) { "Aviso mal escrito: $f" }
        Line(f.take(keys), f.drop(keys))
    }

    private val slotLines by lazy { listOf(NoticeTexts.MORNING, NoticeTexts.AFTERNOON, NoticeTexts.NIGHT).map { parse(it, 1) } }
    private val weekLines by lazy { parse(NoticeTexts.WEEKDAY, 1) }
    private val dateLines by lazy { parse(NoticeTexts.DATES, 3) }
    /** Grupos que valen siempre, sin condiciones. */
    private val always by lazy {
        listOf("fact" to NoticeCraft.FACTS, "craft" to NoticeCraft.CRAFTS, "riddle" to NoticeCraft.RIDDLES,
            "michi" to NoticeCraft.MICHI, "tip" to NoticeCraft.TIPS, "place" to NoticeCraft.PLACES,
            "saying" to NoticeCraft.SAYINGS, "voice" to NoticeCraft.VOICES).map { it.first to parse(it.second, 1) }
    }
    private val monthLines by lazy { parse(NoticeCraft.MONTHS, 1) }
    private val moonLines by lazy { parse(NoticeCraft.MOON, 1) }
    private val cities by lazy { parse(NoticeCraft.CITIES, 2) }
    private val cityLines by lazy { parse(NoticeCraft.CITY_NOTICES, 1) }
    private val people by lazy { parse(NoticeCraft.PEOPLE, 0, 4) }
    private val garments by lazy { parse(NoticeCraft.GARMENTS, 0, 4) }
    private val orderLines by lazy { parse(NoticeCraft.ORDERS, 1) }
    private val whimLines by lazy { parse(NoticeCraft.WHIMS, 1) }
    private val reasons by lazy { parse(NoticeCraft.REASONS, 0, 4) }
    private val dailyLines by lazy { parse(NoticeCraft.DAILY, 1) }
    private val streakLines by lazy { parse(NoticeCraft.STREAK, 1) }
    private val rankLines by lazy { parse(NoticeCraft.RANK, 1) }
    private val rewardLines by lazy { parse(NoticeCraft.REWARD, 1) }
    private val awayLines by lazy { parse(NoticeCraft.AWAY, 1) }

    // Una sola pasada: lo que se inserta no se vuelve a leer.
    private fun fill(s: String, vars: Map<String, Any>): String =
        if (vars.isEmpty()) s else Regex("""\{(\w+)\}""").replace(s) { m -> vars[m.groupValues[1]]?.toString() ?: m.value }

    private fun Line.notice(id: String, lang: Int, vars: Map<String, Any>) =
        Notice(id, fill(texts[lang * 2], vars), fill(texts[lang * 2 + 1], vars))

    /**
     * Elige el aviso. [history] son los ids ya usados, del más viejo al más nuevo.
     * Nunca repite mientras quede alguno sin usar, y evita dos seguidos del mismo tipo.
     */
    fun pick(c: NoticeContext, history: List<String>, random: Random): Notice {
        val used = history.toHashSet()
        dates(c).firstOrNull { it.id !in used }?.let { return it }

        val all = everyday(c)
        val fresh = all.filter { it.id !in used }
        // Todos usados: el que lleva más tiempo sin salir.
        if (fresh.isEmpty()) return all.minBy { history.lastIndexOf(it.id) }.make()

        val lastGroup = history.lastOrNull()?.substringBefore(':')
        val lastSeen = HashMap<String, Int>() // tema -> cuántos avisos hace que salió
        history.takeLast(THEME_REST).asReversed().forEachIndexed { ago, id -> lastSeen.putIfAbsent(id.split(':').take(2).joinToString(":"), ago) }
        val groups = fresh.groupBy { it.group }.let { g -> if (g.size > 1) g - setOfNotNull(lastGroup) else g }
            .mapValues { (_, list) ->
                // Los que ya descansaron; si no hay, los que salieron hace más tiempo.
                val rest = list.maxOf { lastSeen[it.theme] ?: THEME_REST }
                list.filter { (lastSeen[it.theme] ?: THEME_REST) == rest }
            }.toList()
        var ticket = random.nextInt(groups.sumOf { weights.getValue(it.first) })
        for ((name, list) in groups) {
            ticket -= weights.getValue(name)
            if (ticket < 0) return list[random.nextInt(list.size)].make()
        }
        error("el sorteo siempre termina dentro de un grupo")
    }

    /** Fechas señaladas: primero lo que pide esta franja, luego lo que vale a cualquier hora. */
    private fun dates(c: NoticeContext): List<Notice> {
        val key = NoticeClock.dayKey(calendar(c))
        val year = key / 10000
        val today = dateLines.filter { it.key[0].toInt() == key % 10000 }
        return listOf("man"[c.slot].toString(), "-").flatMap { want -> today.filter { it.key[1] == want } }.mapNotNull { l ->
            val n = year - l.key[2].toInt()
            // El primer aniversario se celebra al año, no el mismo día.
            if (n < 1) null else l.notice("date:${l.key[0]}${l.key[1]}:$year", lang(c), mapOf("y" to year, "n" to n))
        }
    }

    private fun everyday(c: NoticeContext): List<Candidate> {
        val cal = calendar(c)
        val lang = lang(c)
        val dow = cal.get(Calendar.DAY_OF_WEEK).let { if (it == Calendar.SUNDAY) 7 else it - 1 }
        val slot = "man"[c.slot]
        val out = ArrayList<Candidate>()
        // El tema (grupo + primera parte del id) descansa un tiempo después de salir.
        fun add(group: String, id: String, line: Line, vars: Map<String, Any> = emptyMap()) {
            out += Candidate(group, "$group:${id.substringBefore(':')}", "$group:$id") { line.notice("$group:$id", lang, vars) }
        }

        for (l in slotLines[c.slot]) add("slot", l.key[0], l)
        for ((group, lines) in always) for (l in lines) add(group, l.key[0], l)
        for (l in weekLines) if (l.key[0] == "$dow$slot") add("week", l.key[0], l)
        val mm = "%02d".format(java.util.Locale.ROOT, cal.get(Calendar.MONTH) + 1)
        for (l in monthLines) if (l.key[0].startsWith(mm)) add("month", l.key[0], l)
        moonKey(c)?.let { k -> for (l in moonLines) if (l.key[0].startsWith(k)) add("moon", l.key[0], l) }

        for (city in cities) {
            val zone = TimeZone.getTimeZone(city.key[1])
            if (zone.id != city.key[1]) continue // el teléfono no conoce esa zona
            // Si allá es casi la misma hora que aquí, la postal no tiene gracia.
            val away = Math.floorMod(zone.getOffset(c.now) - c.zone.getOffset(c.now), 86_400_000)
            if (minOf(away, 86_400_000 - away) < 2 * 3_600_000) continue
            val there = when (Calendar.getInstance(zone).apply { timeInMillis = c.now }.get(Calendar.HOUR_OF_DAY)) { in 5..7 -> 'd'; in 8..17 -> 't'; in 19..23, in 0..3 -> 'n'; else -> continue }
            val vars = mapOf("c" to city.texts[lang], "k" to city.texts[4 + lang], "h" to c.hourText(c.now, zone))
            for (l in cityLines) if (l.key[0][0] == there) add("city", "${city.key[0]}:${l.key[0]}", l, vars)
        }

        for ((i, p) in people.withIndex()) {
            val who = p.texts[lang]
            for ((j, g) in garments.withIndex()) {
                val vars = mapOf("p" to who, "P" to who.replaceFirstChar { it.uppercaseChar() }, "g" to g.texts[lang])
                for (l in orderLines) if (l.key[0][0] == '-' || l.key[0][0] == slot) add("order", "$i:$j:${l.key[0]}", l, vars)
                // Cada prenda con cada motivo una sola vez por cliente; el título va rotando.
                for ((k, r) in reasons.withIndex()) add("whim", "$i:$j:$k", whimLines[(i + j * 3 + k * 5) % whimLines.size], vars + ("r" to r.texts[lang]))
            }
        }

        if (!c.dailySolved) {
            for (l in dailyLines) add("daily", l.key[0], l)
            if (c.streak >= 2) for (l in streakLines) add("streak", "${l.key[0]}:${c.streak}", l, mapOf("n" to c.streak, "n1" to c.streak + 1))
        }
        if (c.levelsToRank in 2..10 && c.nextRank.isNotEmpty())
            for (l in rankLines) add("rank", "${l.key[0]}:${c.nextRank}:${c.levelsToRank}", l, mapOf("n" to c.levelsToRank, "t" to c.nextRank))
        if (c.starsToReward > 0) for (l in rewardLines) add("reward", "${l.key[0]}:${c.starsToReward}", l, mapOf("n" to c.starsToReward))
        if (c.lastOpenAt > 0) {
            val days = ((c.now - c.lastOpenAt) / 86_400_000L).toInt()
            if (days >= 3) for (l in awayLines) add("away", "${l.key[0]}:$days", l, mapOf("n" to days))
        }
        return out
    }

    private fun calendar(c: NoticeContext) = Calendar.getInstance(c.zone).apply { timeInMillis = c.now }
    private fun lang(c: NoticeContext) = LANGS.indexOf(c.lang).let { if (it < 0) 1 else it } // sin traducción: inglés

    /** Fase de la Luna: 0 = nueva, 0.5 = llena (promedio; el error es de unas horas). */
    fun moonPhase(epochMs: Long): Double {
        val days = (epochMs - 947_182_440_000L) / 86_400_000.0 // luna nueva del 6 de enero de 2000, 18:14 UTC
        return (days / 29.530588853).mod(1.0)
    }

    /** Llena, nueva y creciente se cuentan de noche; la menguante, de mañana. */
    private fun moonKey(c: NoticeContext): String? {
        val p = moonPhase(c.now)
        val half = 0.5 / 29.53 // medio día a cada lado
        return when {
            c.slot == 2 && (p < half || p > 1 - half) -> "new"
            c.slot == 2 && p in 0.25 - half..0.25 + half -> "first"
            c.slot == 2 && p in 0.5 - half..0.5 + half -> "full"
            c.slot == 0 && p in 0.75 - half..0.75 + half -> "last"
            else -> null
        }
    }
}
