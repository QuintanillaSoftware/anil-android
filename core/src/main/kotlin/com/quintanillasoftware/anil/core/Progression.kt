package com.quintanillasoftware.anil.core

import kotlin.math.ceil

/**
 * Progresión del Camino de niveles y del Tinte del día. Todo es determinista:
 * el nivel N es el mismo en todos los teléfonos, sin servidor.
 */
object Progression {
    /** Tintes por nivel: 3 al empezar, hasta 8 (los 8 tintes naturales del MVP). */
    fun colorsFor(levelIndex: Int): Int = when {
        levelIndex < 3 -> 3
        levelIndex < 10 -> 4
        levelIndex < 25 -> 5
        levelIndex < 50 -> 6
        levelIndex < 90 -> 7
        else -> 8
    }

    fun specFor(levelIndex: Int): LevelSpec = LevelSpec(colors = colorsFor(levelIndex), empties = 2, capacity = 4)

    /** Semilla del nivel N del camino (distinta de la del Tinte del día). */
    fun pathSeed(levelIndex: Int): Long = 0x5041_5448L * 7_919L + levelIndex * 104_729L // "PATH"

    fun pathLevel(levelIndex: Int): Level? =
        Generator.generate(specFor(levelIndex), pathSeed(levelIndex), minPar = if (levelIndex < 3) 3 else specFor(levelIndex).colors + 1)

    /** El Tinte del día es siempre de 6 tintes: ni muy fácil ni muy largo. */
    val DAILY_SPEC = LevelSpec(colors = 6, empties = 2, capacity = 4)

    fun dailyLevel(yyyymmdd: Int): Level? = Generator.generate(DAILY_SPEC, Generator.dailySeed(yyyymmdd))

    /**
     * Estrellas: 3 si igualas el par, 2 si te pasas como mucho un 25 % (redondeado
     * hacia arriba), 1 si lo terminas de cualquier forma.
     */
    fun stars(moves: Int, par: Int): Int = when {
        moves <= par -> 3
        moves <= ceil(par * 1.25).toInt() -> 2
        else -> 1
    }

    /** Número del Tinte del día (el #1 es el 1 de diciembre de 2026). */
    fun dailyNumber(epochDay: Long): Long = epochDay - EPOCH_DAY_2026_12_01 + 1
    const val EPOCH_DAY_2026_12_01 = 20_788L

    /** Texto para compartir, sin servidor ni enlaces: "Añil #8 · 17/15 · ★★☆". */
    fun shareText(gameName: String, number: Long, moves: Int, par: Int, movesWord: String): String {
        val s = stars(moves, par)
        return "$gameName #$number · $moves/$par $movesWord · " + "★".repeat(s) + "☆".repeat(3 - s)
    }
}
