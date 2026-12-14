package com.quintanillasoftware.anil.core

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * "Cuaderno del tintorero": números del jugador y logros.
 *
 * Todo se calcula a partir del guardado, así que un jugador que ya venía
 * jugando recibe de una vez los logros que ya se había ganado.
 */
object Achievements {
    /** Números del jugador (los que alimentan los logros y la pantalla del cuaderno). */
    data class Stats(
        /** Hasta qué nivel llegó (siguiente nivel del camino, 0 = ninguno). */
        val reached: Int = 0,
        val levelsWon: Int = 0,
        val totalStars: Int = 0,
        /** Niveles con 3 estrellas (en el par o mejor). */
        val perfect: Int = 0,
        /** Veces que se ganó con menos movidas que el maestro. */
        val underPar: Int = 0,
        /** Niveles ganados sin usar pistas (desde el nivel 3). */
        val cleanWins: Int = 0,
        val dailies: Int = 0,
        val streak: Int = 0,
        val bestStreak: Int = 0,
        val noRotateWins: Int = 0,
        val decor: Int = 0,
        val folds: Int = 0,
        val ties: Int = 0,
        val dips: Int = 0,
        val hintsUsed: Int = 0,
    )

    /** Un logro: [id] fijo (se guarda), su meta y cómo se mide. */
    data class Ach(val id: Int, val goal: Int, val value: (Stats) -> Int) {
        fun progress(s: Stats): Int = value(s).coerceIn(0, goal)
        fun done(s: Stats): Boolean = value(s) >= goal
    }

    /** El orden de la lista es el de la pantalla; los títulos están en strings.xml (ach_titles, mismo orden que los id). */
    val ALL: List<Ach> = listOf(
        Ach(0, 1) { it.levelsWon },          // Primer encargo
        Ach(1, 30) { it.reached },           // Aprendiz
        Ach(2, 60) { it.reached },           // Oficial
        Ach(3, 90) { it.reached },           // Tintorero
        Ach(4, 120) { it.reached },          // Maestro
        Ach(5, 10) { it.perfect },           // Par perfecto
        Ach(6, 50) { it.perfect },           // Mano firme
        Ach(7, 1) { it.underPar },           // Mejor que el maestro
        Ach(8, 10) { it.cleanWins },         // Sin ayuda
        Ach(9, 1) { it.dailies },            // Encargo del día
        Ach(10, 7) { it.bestStreak },        // Una semana en la tina
        Ach(11, 30) { it.bestStreak },       // Un mes de añil
        Ach(12, 1) { it.noRotateWins },      // Sin girar
        Ach(13, 50) { it.ties },             // Amarrador
        Ach(14, 100) { it.dips },            // Cien inmersiones
        Ach(15, Rewards.DECOR_COUNT) { it.decor }, // Taller completo
        Ach(16, 300) { it.totalStars },      // Cielo de estrellas
    )

    fun unlocked(s: Stats): Set<Int> = ALL.filter { it.done(s) }.map { it.id }.toSet()

    /** Número del Encargo del día para compartir: el 8 de diciembre de 2026 fue el #1. */
    fun dailyNumber(yyyymmdd: Int): Int {
        val d = LocalDate.of(yyyymmdd / 10000, yyyymmdd / 100 % 100, yyyymmdd % 100)
        return (ChronoUnit.DAYS.between(LocalDate.of(2026, 12, 8), d) + 1).toInt().coerceAtLeast(1)
    }

    /** Cuadritos para compartir: un emoji por tono (crudo y 1, 2 o 3 inmersiones). */
    private val EMOJI = listOf("⬜", "🟦", "🟪", "⬛")

    fun emojiGrid(shades: List<Int>, n: Int): String =
        shades.chunked(n).joinToString("\n") { row -> row.joinToString("") { EMOJI[it.coerceIn(0, 3)] } }
}
