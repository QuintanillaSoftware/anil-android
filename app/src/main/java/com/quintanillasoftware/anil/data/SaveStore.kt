package com.quintanillasoftware.anil.data

import android.content.Context
import org.json.JSONObject
import java.io.File

/** Todo lo que se guarda, solo en el teléfono (archivo interno save.json). */
data class SaveData(
    /** Índice del siguiente nivel del camino (0 = nivel 1). */
    val nextLevel: Int = 0,
    /** Mejores estrellas por nivel del camino. */
    val stars: Map<Int, Int> = emptyMap(),
    /** Tinte del día: fecha AAAAMMDD -> menos movimientos conseguidos. */
    val dailyBest: Map<Int, Int> = emptyMap(),
    val streak: Int = 0,
    /** Última fecha (AAAAMMDD) en que se resolvió el Tinte del día. */
    val lastDaily: Int = 0,
    val sound: Boolean = true,
    val patterns: Boolean = true,
    /** ¿Ya vio el video tutorial "Cómo jugar"? */
    val tutorialSeen: Boolean = false,
    /** Recompensas de estrellas ya reclamadas (se reclaman en orden). */
    val rewardsClaimed: Int = 0,
    /** Pistas de reserva (de las recompensas): se usan cuando se acaban las del nivel. */
    val reserveHints: Int = 0,
    /** Capítulos de la guía ya vistos (para la marca "nuevo"). */
    val guideSeen: Set<Int> = emptySet(),
    /** Hasta qué nivel llegaba el añil del mapa la última vez (para animar la subida). */
    val mapSeen: Int = 0,
    // --- v0.7.0: ajustes, cuaderno y logros (campos nuevos; los guardados viejos toman estos valores) ---
    /** Música y ambiente del taller (agua y marimba lejana). */
    val music: Boolean = true,
    /** Efectos de sonido (tela, agua, cuerda, estrellas). */
    val sfx: Boolean = true,
    val haptics: Boolean = true,
    /** Fondos más tranquilos y sin confeti ni destellos que laten. */
    val reduceMotion: Boolean = false,
    /** Marcas en la tela: 1, 2 o 3 puntos según las inmersiones de cada cuadro. */
    val highContrast: Boolean = false,
    val bestStreak: Int = 0,
    val folds: Int = 0,
    val ties: Int = 0,
    val dips: Int = 0,
    val hintsUsed: Int = 0,
    /** Niveles ganados sin pistas (desde el nivel 3) y con menos movidas que el par. */
    val cleanWins: Int = 0,
    val underPar: Int = 0,
    /** Logros ya anunciados (para avisar solo los nuevos). */
    val achSeen: Set<Int> = emptySet(),
    /** ¿Ya se pidió la reseña de Google Play? (una sola vez). */
    val reviewAsked: Boolean = false,
    // --- v0.9.0: ajustes nuevos ---
    /** Volumen de 0 a 100 (con music/sfx en falso el deslizador se ve en 0). */
    val musicVol: Int = 100,
    val sfxVol: Int = 100,
    /** Aviso diario del Encargo del día y a qué hora (0–23). */
    val remind: Boolean = false,
    val remindHour: Int = 19,
    /** Modo zurdo: Deshacer, Reiniciar y Girar pasan a la izquierda. */
    val leftHanded: Boolean = false,
    /** La pantalla no se apaga mientras se juega un nivel. */
    val keepAwake: Boolean = false,
    /** Tina rápida: doblar, girar y abrir duran la mitad. */
    val fastVat: Boolean = false,
    // --- v0.13.0: avisos del taller ---
    /** Hasta 3 avisos temáticos al día, a horas sorpresa. */
    val notices: Boolean = true,
    /** ¿Ya se ofrecieron en la portada? (una sola vez). */
    val noticesAsked: Boolean = false,
) {
    val totalStars: Int get() = stars.values.sum()
}

/**
 * Guardado JSON atómico (misma idea que el SaveStore de Constelia): se escribe a
 * un archivo temporal y se renombra, así nunca queda un guardado a medias.
 */
private const val SAVE_VERSION = 2

class SaveStore(context: Context) {
    private val file = File(context.filesDir, "save.json")

    fun load(): SaveData = runCatching {
        if (!file.exists()) return SaveData()
        val o = JSONObject(file.readText())
        // Versión 2 = mecánica de doblar, amarrar y teñir (v0.2). El progreso de la
        // v0.1 era de otro juego (verter tintes): se descarta y solo se conserva el sonido.
        if (o.optInt("v", 1) < SAVE_VERSION) return SaveData(sound = o.optBoolean("sound", true))
        SaveData(
            nextLevel = o.optInt("nextLevel", 0),
            stars = o.optJSONObject("stars").toIntMap(),
            dailyBest = o.optJSONObject("dailyBest").toIntMap(),
            streak = o.optInt("streak", 0),
            lastDaily = o.optInt("lastDaily", 0),
            sound = o.optBoolean("sound", true),
            patterns = o.optBoolean("patterns", true),
            tutorialSeen = o.optBoolean("tutorialSeen", false),
            rewardsClaimed = o.optInt("rewardsClaimed", 0),
            reserveHints = o.optInt("reserveHints", 0),
            guideSeen = o.optString("guideSeen", "").split(',').mapNotNull { it.toIntOrNull() }.toSet(),
            mapSeen = o.optInt("mapSeen", o.optInt("nextLevel", 0)),
            music = o.optBoolean("music", true),
            sfx = o.optBoolean("sfx", true),
            haptics = o.optBoolean("haptics", true),
            reduceMotion = o.optBoolean("reduceMotion", false),
            highContrast = o.optBoolean("highContrast", false),
            bestStreak = maxOf(o.optInt("bestStreak", 0), o.optInt("streak", 0)),
            folds = o.optInt("folds", 0),
            ties = o.optInt("ties", 0),
            dips = o.optInt("dips", 0),
            hintsUsed = o.optInt("hintsUsed", 0),
            cleanWins = o.optInt("cleanWins", 0),
            underPar = o.optInt("underPar", 0),
            achSeen = o.optString("achSeen", "").split(',').mapNotNull { it.toIntOrNull() }.toSet(),
            reviewAsked = o.optBoolean("reviewAsked", false),
            musicVol = o.optInt("musicVol", 100).coerceIn(0, 100),
            sfxVol = o.optInt("sfxVol", 100).coerceIn(0, 100),
            remind = o.optBoolean("remind", false),
            remindHour = o.optInt("remindHour", 19).coerceIn(0, 23),
            leftHanded = o.optBoolean("leftHanded", false),
            keepAwake = o.optBoolean("keepAwake", false),
            fastVat = o.optBoolean("fastVat", false),
            notices = o.optBoolean("notices", true),
            noticesAsked = o.optBoolean("noticesAsked", false),
        )
    }.getOrElse { SaveData() }

    fun save(d: SaveData) {
        runCatching {
            val o = JSONObject()
                .put("v", SAVE_VERSION)
                .put("nextLevel", d.nextLevel)
                .put("stars", d.stars.toJson())
                .put("dailyBest", d.dailyBest.toJson())
                .put("streak", d.streak)
                .put("lastDaily", d.lastDaily)
                .put("sound", d.sound)
                .put("patterns", d.patterns)
                .put("tutorialSeen", d.tutorialSeen)
                .put("rewardsClaimed", d.rewardsClaimed)
                .put("reserveHints", d.reserveHints)
                .put("guideSeen", d.guideSeen.joinToString(","))
                .put("mapSeen", d.mapSeen)
                .put("music", d.music)
                .put("sfx", d.sfx)
                .put("haptics", d.haptics)
                .put("reduceMotion", d.reduceMotion)
                .put("highContrast", d.highContrast)
                .put("bestStreak", d.bestStreak)
                .put("folds", d.folds)
                .put("ties", d.ties)
                .put("dips", d.dips)
                .put("hintsUsed", d.hintsUsed)
                .put("cleanWins", d.cleanWins)
                .put("underPar", d.underPar)
                .put("achSeen", d.achSeen.joinToString(","))
                .put("reviewAsked", d.reviewAsked)
                .put("musicVol", d.musicVol)
                .put("sfxVol", d.sfxVol)
                .put("remind", d.remind)
                .put("remindHour", d.remindHour)
                .put("leftHanded", d.leftHanded)
                .put("keepAwake", d.keepAwake)
                .put("fastVat", d.fastVat)
                .put("notices", d.notices)
                .put("noticesAsked", d.noticesAsked)
            val tmp = File(file.parentFile, "save.json.tmp")
            tmp.writeText(o.toString())
            if (!tmp.renameTo(file)) { file.delete(); tmp.renameTo(file) }
        }
    }

    private fun JSONObject?.toIntMap(): Map<Int, Int> {
        if (this == null) return emptyMap()
        val m = HashMap<Int, Int>()
        for (k in keys()) k.toIntOrNull()?.let { m[it] = optInt(k) }
        return m
    }

    private fun Map<Int, Int>.toJson(): JSONObject {
        val o = JSONObject()
        for ((k, v) in this) o.put(k.toString(), v)
        return o
    }
}
