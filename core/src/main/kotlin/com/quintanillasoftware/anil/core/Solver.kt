package com.quintanillasoftware.anil.core

/** Un movimiento: verter de la tina [from] a la tina [to]. */
data class Move(val from: Int, val to: Int)

/**
 * Resultado del solver.
 * @param par mínimo de movimientos para resolver (el "par perfecto"), o null si no tiene solución.
 * @param moves una solución óptima (sirve para la pista y la repetición de la solución).
 * @param explored estados visitados (medida de lo enredado que está el nivel).
 * @param complete false si se cortó por el límite de estados (entonces par es null).
 */
data class Solution(val par: Int?, val moves: List<Move>, val explored: Int, val complete: Boolean)

/**
 * Solver exacto por búsqueda en anchura (BFS): el primer camino que llega a la meta
 * es el más corto, así que el par es el mínimo real, no una estimación.
 *
 * Podas que NO cambian el mínimo:
 *  - No se vierte una tina ya terminada.
 *  - No se vierte una tina de un solo tinte en una tina vacía (no avanza nada).
 *  - Los estados se comparan en forma canónica (tinas sin orden).
 */
object Solver {
    const val DEFAULT_MAX_STATES = 400_000

    fun legalMoves(b: Board): List<Move> {
        val out = ArrayList<Move>()
        for (i in 0 until b.size) {
            if (b.tubes[i].isEmpty() || b.isTubeDone(i)) continue
            val singleColor = b.topRun(i) == b.tubes[i].size
            for (j in 0 until b.size) {
                if (!b.canPour(i, j)) continue
                if (singleColor && b.tubes[j].isEmpty()) continue
                out.add(Move(i, j))
            }
        }
        return out
    }

    fun solve(start: Board, maxStates: Int = DEFAULT_MAX_STATES): Solution {
        if (start.isSolved()) return Solution(0, emptyList(), 1, true)
        // Para reconstruir el camino se guarda, por estado, el padre y el movimiento.
        val parent = HashMap<String, Pair<String, Move>?>()
        val boards = HashMap<String, Board>()
        val startKey = start.key()
        parent[startKey] = null
        boards[startKey] = start
        var frontier = listOf(start)
        var depth = 0
        while (frontier.isNotEmpty()) {
            depth++
            val next = ArrayList<Board>()
            for (b in frontier) {
                val bk = b.key()
                for (m in legalMoves(b)) {
                    val nb = b.pour(m.from, m.to)
                    val k = nb.key()
                    if (k in parent) continue
                    parent[k] = bk to m
                    if (nb.isSolved()) {
                        return Solution(depth, rebuild(parent, boards, k, start), parent.size, true)
                    }
                    if (parent.size > maxStates) return Solution(null, emptyList(), parent.size, false)
                    boards[k] = nb
                    next.add(nb)
                }
            }
            frontier = next
        }
        return Solution(null, emptyList(), parent.size, true)
    }

    /**
     * Los movimientos guardados usan los índices de cada tablero intermedio real,
     * así que se reproducen tal cual desde [start].
     */
    private fun rebuild(
        parent: Map<String, Pair<String, Move>?>,
        boards: Map<String, Board>,
        goalKey: String,
        start: Board,
    ): List<Move> {
        val rev = ArrayList<Move>()
        var k = goalKey
        while (true) {
            val p = parent[k] ?: break
            rev.add(p.second)
            k = p.first
        }
        rev.reverse()
        // Comprobación: la secuencia debe resolver el tablero inicial.
        var b = start
        for (m in rev) b = b.pour(m.from, m.to)
        check(b.isSolved()) { "solución reconstruida no válida" }
        return rev
    }
}
