package com.quintanillasoftware.anil.core

/**
 * Parámetros de un nivel: tintes distintos, tinas vacías extra y capacidad.
 * El total de tinas es colors + empties.
 */
data class LevelSpec(val colors: Int, val empties: Int = 2, val capacity: Int = 4)

/** Nivel listo para jugar: tablero inicial, par óptimo y la semilla que lo reproduce. */
data class Level(val board: Board, val par: Int, val seed: Long, val spec: LevelSpec, val solution: List<Move>)

/**
 * Generador de niveles con solución garantizada y par calculado.
 *
 * Mezcla todas las capas al azar con la semilla, reparte en tinas llenas y deja
 * [LevelSpec.empties] tinas vacías. Rechaza los tableros:
 *  - con alguna tina ya terminada al empezar,
 *  - sin solución o demasiado grandes para el solver,
 *  - con par menor que el mínimo pedido (demasiado fáciles).
 * Misma semilla = mismo nivel en cualquier teléfono (Tinte del día y retos sin servidor).
 */
object Generator {
    const val MAX_ATTEMPTS = 200

    fun generate(spec: LevelSpec, seed: Long, minPar: Int = spec.colors + 1): Level? {
        require(spec.colors in 2..12) { "entre 2 y 12 tintes" }
        val rng = Rng(seed)
        repeat(MAX_ATTEMPTS) {
            val layers = MutableList(spec.colors * spec.capacity) { it / spec.capacity }
            rng.shuffle(layers)
            val tubes = ArrayList<List<Int>>()
            for (t in 0 until spec.colors) tubes.add(layers.subList(t * spec.capacity, (t + 1) * spec.capacity).toList())
            repeat(spec.empties) { tubes.add(emptyList()) }
            val board = Board(tubes, spec.capacity)
            if ((0 until spec.colors).any { board.isTubeDone(it) }) return@repeat
            val sol = Solver.solve(board)
            val par = sol.par ?: return@repeat
            if (par < minPar) return@repeat
            return Level(board, par, seed, spec, sol.moves)
        }
        return null
    }

    /** Semilla del Tinte del día: igual para todos el mismo día (fecha en formato AAAAMMDD). */
    fun dailySeed(yyyymmdd: Int): Long = 0x41_4E_49_4CL * 1_000_003L + yyyymmdd // "ANIL"
}
