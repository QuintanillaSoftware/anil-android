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
) {
    val totalStars: Int get() = stars.values.sum()
}

/**
 * Guardado JSON atómico (misma idea que el SaveStore de Constelia): se escribe a
 * un archivo temporal y se renombra, así nunca queda un guardado a medias.
 */
class SaveStore(context: Context) {
    private val file = File(context.filesDir, "save.json")

    fun load(): SaveData = runCatching {
        if (!file.exists()) return SaveData()
        val o = JSONObject(file.readText())
        SaveData(
            nextLevel = o.optInt("nextLevel", 0),
            stars = o.optJSONObject("stars").toIntMap(),
            dailyBest = o.optJSONObject("dailyBest").toIntMap(),
            streak = o.optInt("streak", 0),
            lastDaily = o.optInt("lastDaily", 0),
            sound = o.optBoolean("sound", true),
            patterns = o.optBoolean("patterns", true),
        )
    }.getOrElse { SaveData() }

    fun save(d: SaveData) {
        runCatching {
            val o = JSONObject()
                .put("v", 1)
                .put("nextLevel", d.nextLevel)
                .put("stars", d.stars.toJson())
                .put("dailyBest", d.dailyBest.toJson())
                .put("streak", d.streak)
                .put("lastDaily", d.lastDaily)
                .put("sound", d.sound)
                .put("patterns", d.patterns)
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
