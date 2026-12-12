package com.quintanillasoftware.anil.core

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * La tela de Añil: un cuadrado de n×n cuadritos de algodón.
 *
 * Mientras se dobla, varios cuadritos quedan apilados en la misma posición.
 * Por eso el estado es un mapa "posición -> pila de cuadritos" (de abajo hacia
 * arriba). Cada cuadrito guarda su tono de añil: 0 = algodón crudo, 1 = celeste,
 * 2 = azul, 3 = añil profundo. El tinte atraviesa todas las capas de la pila,
 * salvo donde aprieta un cordón (amarre).
 *
 * Todo es inmutable: cada acción devuelve un estado nuevo, así "deshacer" es
 * solo volver al estado anterior.
 */
data class Cell(val x: Int, val y: Int)

enum class Axis { ROW, COL }

data class TieLine(val axis: Axis, val v: Int)

/** Direcciones de doblez, nombradas por el gesto del dedo. */
enum class FoldDir {
    /** Desliza a la derecha: la mitad izquierda cae sobre la derecha. */
    RIGHT,
    LEFT, DOWN, UP,
    /** Desliza abajo-izquierda: el triángulo de arriba a la derecha cae sobre la diagonal "\". */
    DOWN_LEFT,
    UP_RIGHT, DOWN_RIGHT, UP_LEFT;

    val diagonal get() = ordinal >= 4
}

sealed interface Op {
    /** ¿Cuenta como movida? Girar la tela es gratis. */
    val counts: Boolean get() = true

    data class Fold(val dir: FoldDir) : Op
    data object Rotate : Op { override val counts get() = false }
    data class Tie(val line: TieLine) : Op
    /** Correr un cordón ya puesto a otra fila o columna (paralela). Es gratis, como girar. */
    data class MoveTie(val from: TieLine, val to: TieLine) : Op { override val counts get() = false }
    /** Hundir la tela [depth] filas desde el borde de abajo. */
    data class Dip(val depth: Int) : Op
}

/** Recta del doblez: nx·x + ny·y = c. Se mueven los cuadritos del lado [side] (+1 o -1). */
data class FoldLine(val nx: Double, val ny: Double, val c: Double, val side: Int) {
    fun dist(x: Double, y: Double) = nx * x + ny * y - c
    /** Punto reflejado parcialmente: f = 0 sin mover, f = 2 reflejado del todo. */
    fun move(x: Double, y: Double, f: Double): Pair<Double, Double> {
        val d = dist(x, y)
        return (x - d * nx * f) to (y - d * ny * f)
    }
}

data class Box(val x0: Int, val x1: Int, val y0: Int, val y1: Int) {
    val w get() = x1 - x0 + 1
    val h get() = y1 - y0 + 1
}

data class ClothState(
    val n: Int,
    val stacks: Map<Cell, List<Int>>,
    val shade: List<Int>,
    val ties: List<TieLine> = emptyList(),
) {
    val box: Box by lazy { Cloth.box(stacks) }
    fun tied(c: Cell) = ties.any { if (it.axis == Axis.ROW) it.v == c.y else it.v == c.x }
}

/** Lo que pasó al aplicar una acción (la pantalla lo usa para animar). */
sealed interface Effect {
    data class Folded(val pre: Map<Cell, List<Int>>, val line: FoldLine, val moving: Set<Cell>) : Effect
    data class Rotated(val pre: Map<Cell, List<Int>>) : Effect
    data object Tied : Effect
    /** Cuadritos que recibieron tinte (para la oxidación de verde a azul). */
    data class Dipped(val dyed: List<Int>) : Effect
}

object Cloth {
    const val MAX_SHADE = 3
    private val R2 = sqrt(0.5)

    fun fresh(n: Int): ClothState {
        val m = LinkedHashMap<Cell, List<Int>>()
        for (y in 0 until n) for (x in 0 until n) m[Cell(x, y)] = listOf(y * n + x)
        return ClothState(n, m, List(n * n) { 0 })
    }

    fun box(stacks: Map<Cell, List<Int>>): Box {
        var x0 = Int.MAX_VALUE; var x1 = Int.MIN_VALUE; var y0 = Int.MAX_VALUE; var y1 = Int.MIN_VALUE
        for (c in stacks.keys) {
            if (c.x < x0) x0 = c.x; if (c.x > x1) x1 = c.x
            if (c.y < y0) y0 = c.y; if (c.y > y1) y1 = c.y
        }
        return Box(x0, x1, y0, y1)
    }

    /** Recta y cuadritos que se mueven para doblar en [dir], o null si ese doblez no se puede. */
    fun foldLine(stacks: Map<Cell, List<Int>>, dir: FoldDir): Pair<FoldLine, Set<Cell>>? {
        val b = box(stacks)
        val line = when (dir) {
            FoldDir.RIGHT -> if (b.w < 2) null else FoldLine(1.0, 0.0, b.x0 + floor(b.w / 2.0), -1)
            FoldDir.LEFT -> if (b.w < 2) null else FoldLine(1.0, 0.0, b.x0 + ceil(b.w / 2.0), 1)
            FoldDir.DOWN -> if (b.h < 2) null else FoldLine(0.0, 1.0, b.y0 + floor(b.h / 2.0), -1)
            FoldDir.UP -> if (b.h < 2) null else FoldLine(0.0, 1.0, b.y0 + ceil(b.h / 2.0), 1)
            else -> {
                // En diagonal solo se dobla una tela cuadrada y completa.
                if (b.w != b.h || b.w < 2 || stacks.size != b.w * b.h) null
                else when (dir) {
                    FoldDir.DOWN_LEFT -> FoldLine(R2, -R2, (b.x0 - b.y0) * R2, 1)
                    FoldDir.UP_RIGHT -> FoldLine(R2, -R2, (b.x0 - b.y0) * R2, -1)
                    FoldDir.DOWN_RIGHT -> FoldLine(R2, R2, (b.x0 + b.y0 + b.w) * R2, -1)
                    else -> FoldLine(R2, R2, (b.x0 + b.y0 + b.w) * R2, 1)
                }
            }
        } ?: return null
        val moving = stacks.keys.filter { line.dist(it.x + 0.5, it.y + 0.5) * line.side > 1e-6 }.toSet()
        return if (moving.isEmpty()) null else line to moving
    }

    fun apply(s: ClothState, op: Op): Pair<ClothState, Effect>? = when (op) {
        is Op.Fold -> fold(s, op.dir)
        Op.Rotate -> rotate(s)
        is Op.Tie -> tie(s, op.line)
        is Op.MoveTie -> moveTie(s, op.from, op.to)
        is Op.Dip -> dip(s, op.depth)
    }

    private fun fold(s: ClothState, dir: FoldDir): Pair<ClothState, Effect>? {
        if (s.ties.isNotEmpty()) return null // amarrada ya no se dobla
        val (line, moving) = foldLine(s.stacks, dir) ?: return null
        val m = LinkedHashMap(s.stacks)
        moving.forEach { m.remove(it) }
        for (c in moving) {
            val (X, Y) = line.move(c.x + 0.5, c.y + 0.5, 2.0)
            val t = Cell((X - 0.5).roundToInt(), (Y - 0.5).roundToInt())
            m[t] = (m[t] ?: emptyList()) + s.stacks.getValue(c).reversed()
        }
        return s.copy(stacks = m) to Effect.Folded(s.stacks, line, moving)
    }

    /** Gira 90° en el sentido del reloj (en pantalla, con y hacia abajo). */
    private fun rotate(s: ClothState): Pair<ClothState, Effect> {
        val m = LinkedHashMap<Cell, List<Int>>()
        s.stacks.forEach { (c, st) -> m[Cell(-c.y - 1, c.x)] = st }
        val ties = s.ties.map { if (it.axis == Axis.ROW) TieLine(Axis.COL, -it.v - 1) else TieLine(Axis.ROW, it.v) }
        return s.copy(stacks = m, ties = ties) to Effect.Rotated(s.stacks)
    }

    private fun tie(s: ClothState, line: TieLine): Pair<ClothState, Effect>? {
        val b = s.box
        val inside = if (line.axis == Axis.ROW) line.v in b.y0..b.y1 else line.v in b.x0..b.x1
        if (!inside || line in s.ties) return null
        return s.copy(ties = s.ties + line) to Effect.Tied
    }

    private fun moveTie(s: ClothState, from: TieLine, to: TieLine): Pair<ClothState, Effect>? {
        if (from !in s.ties || from.axis != to.axis || from == to) return null
        val b = s.box
        val inside = if (to.axis == Axis.ROW) to.v in b.y0..b.y1 else to.v in b.x0..b.x1
        if (!inside || to in s.ties) return null
        return s.copy(ties = s.ties.map { if (it == from) to else it }) to Effect.Tied
    }

    private fun dip(s: ClothState, depth: Int): Pair<ClothState, Effect>? {
        if (depth < 1) return null
        val b = s.box
        val shade = s.shade.toMutableList()
        val dyed = ArrayList<Int>()
        for ((c, st) in s.stacks) {
            if (c.y <= b.y1 - depth || s.tied(c)) continue
            for (id in st) if (shade[id] < MAX_SHADE) { shade[id]++; dyed += id }
        }
        return s.copy(shade = shade) to Effect.Dipped(dyed)
    }

    /** Aplica todas las acciones a una tela nueva; null si alguna no se puede. */
    fun simulate(n: Int, ops: List<Op>): ClothState? {
        var s = fresh(n)
        for (op in ops) s = apply(s, op)?.first ?: return null
        return s
    }
}
