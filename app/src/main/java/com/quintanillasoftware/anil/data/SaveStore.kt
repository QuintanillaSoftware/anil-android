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
