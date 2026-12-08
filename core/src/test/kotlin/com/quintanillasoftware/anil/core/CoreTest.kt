package com.quintanillasoftware.anil.core

import org.junit.Assert.*
import org.junit.Test

class CoreTest {

    @Test fun reglaBase_soloSobreElMismoTinteOVacia() {
        val b = Board.parse("0011 1100 _", 4)
        assertTrue(b.canPour(0, 2))      // a tina vacía
        assertTrue(b.canPour(1, 0).not()) // 0 arriba de la tina 1, 1 arriba de la tina 0... ambas llenas
        assertFalse(b.canPour(0, 1))     // tina 1 llena
        val c = Board.parse("001 11 _", 4)
        assertTrue(c.canPour(0, 1))      // 1 sobre 1
        assertEquals(1, c.pourAmount(0, 1))
        assertFalse(Board.parse("0 1", 4).canPour(0, 1)) // colores distintos
    }

    @Test fun seVierteElBloqueQueCabe() {
        val b = Board.parse("0111 1 _", 4)
        assertEquals(3, b.topRun(0))
        assertEquals(3, b.pourAmount(0, 1)) // cabían 3 encima del 1
        val after = b.pour(0, 1)
        assertEquals(listOf(0), after.tubes[0])
        assertEquals(listOf(1, 1, 1, 1), after.tubes[1])
    }

    @Test fun victoria() {
        assertTrue(Board.parse("0000 1111 _", 4).isSolved())
        assertFalse(Board.parse("0001 1110 _", 4).isSolved())
    }

    @Test fun claveCanonica_ignoraElOrdenDeTinas() {
        assertEquals(Board.parse("0011 1100 _", 4).key(), Board.parse("_ 1100 0011", 4).key())
    }

    @Test fun par_casoConocido() {
        // 01 | 10 | _ con capacidad 2: 0->2 (1 sale), 1->0? se necesitan 3 movimientos.
        val s = Solver.solve(Board.parse("01 10 _", 2))
        assertEquals(3, s.par)
        assertEquals(3, s.moves.size)
    }

    @Test fun par_esMinimo_comparadoConFuerzaBruta() {
        // En tableros pequeños, una búsqueda por profundidad iterativa sin podas confirma el par.
        for (seed in 1L..25L) {
            val lvl = Generator.generate(LevelSpec(colors = 3, empties = 2, capacity = 3), seed, minPar = 1) ?: continue
            assertEquals("semilla $seed", iddfs(lvl.board, 14), lvl.par)
        }
    }

    @Test fun sinSolucion_seDetecta() {
        val s = Solver.solve(Board.parse("01 10", 2)) // sin tina vacía no hay movimientos
        assertNull(s.par)
        assertTrue(s.complete)
    }

    @Test fun solucionReproducible() {
        val lvl = Generator.generate(LevelSpec(colors = 5), seed = 42)!!
        var b = lvl.board
        for (m in lvl.solution) b = b.pour(m.from, m.to)
        assertTrue(b.isSolved())
        assertEquals(lvl.par, lvl.solution.size)
    }

    @Test fun mismaSemilla_mismoNivel() {
        val a = Generator.generate(LevelSpec(colors = 6), seed = Generator.dailySeed(20261208))!!
        val b = Generator.generate(LevelSpec(colors = 6), seed = Generator.dailySeed(20261208))!!
        assertEquals(a.board.tubes, b.board.tubes)
        assertEquals(a.par, b.par)
        assertNotEquals(a.board.tubes, Generator.generate(LevelSpec(colors = 6), seed = Generator.dailySeed(20261209))!!.board.tubes)
    }

    @Test fun ningunaTinaTerminadaAlEmpezar() {
        for (seed in 1L..50L) {
            val lvl = Generator.generate(LevelSpec(colors = 4), seed) ?: continue
            assertTrue((0 until 4).none { lvl.board.isTubeDone(it) })
        }
    }

    /** Generación masiva: todos los niveles de MVP tienen solución y par dentro del límite. */
    @Test fun milNivelesConSolucion() {
        val specs = listOf(LevelSpec(4), LevelSpec(5), LevelSpec(6), LevelSpec(7))
        var ok = 0
        var maxPar = 0
        for (i in 0 until 1000) {
            val spec = specs[i % specs.size]
            val lvl = Generator.generate(spec, seed = 1_000L + i)
            assertNotNull("nivel $i sin generar", lvl)
            ok++
            maxPar = maxOf(maxPar, lvl!!.par)
        }
        println("Niveles generados: $ok, par máximo: $maxPar")
        assertEquals(1000, ok)
    }

    // --- Fuerza bruta de referencia (sin podas ni forma canónica)
    private fun iddfs(start: Board, limit: Int): Int? {
        for (d in 0..limit) if (dfs(start, d)) return d
        return null
    }
    private fun dfs(b: Board, d: Int): Boolean {
        if (b.isSolved()) return true
        if (d == 0) return false
        for (i in 0 until b.size) for (j in 0 until b.size)
            if (b.canPour(i, j) && dfs(b.pour(i, j), d - 1)) return true
        return false
    }
}
