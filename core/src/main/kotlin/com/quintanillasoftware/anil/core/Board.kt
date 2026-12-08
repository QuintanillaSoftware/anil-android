package com.quintanillasoftware.anil.core

/**
 * Estado de un nivel: tinas con capas de tinte, de abajo (índice 0) hacia arriba.
 *
 * Regla base de Añil (nunca cambia, ni en las Rutas del tinte):
 *  - Se vierte desde una tina con tinte hacia otra que no esté llena.
 *  - Solo se puede verter sobre el MISMO tinte de arriba o en una tina vacía.
 *  - Se vierte todo el bloque de arriba del mismo color que quepa.
 *  - Se gana cuando cada tina está vacía o llena de un solo tinte.
 *
 * Los tintes son enteros 0..n-1 (el color y el dibujo los pone la interfaz).
 */
class Board(tubes: List<List<Int>>, val capacity: Int) {
    val tubes: List<List<Int>> = tubes.map { it.toList() }

    init {
        require(capacity >= 2) { "capacidad mínima 2" }
        require(this.tubes.all { it.size <= capacity }) { "una tina supera la capacidad" }
    }

    val size: Int get() = tubes.size

    fun top(i: Int): Int? = tubes[i].lastOrNull()

    /** Cuántas capas seguidas del mismo tinte hay arriba de la tina i. */
    fun topRun(i: Int): Int {
        val t = tubes[i]
        if (t.isEmpty()) return 0
        var n = 1
        while (n < t.size && t[t.size - 1 - n] == t.last()) n++
        return n
    }

    fun isTubeDone(i: Int): Boolean {
        val t = tubes[i]
        return t.isEmpty() || (t.size == capacity && t.all { it == t[0] })
    }

    fun isSolved(): Boolean = tubes.indices.all { isTubeDone(it) }

    fun canPour(from: Int, to: Int): Boolean {
        if (from == to) return false
        val src = tubes[from]
        val dst = tubes[to]
        if (src.isEmpty() || dst.size >= capacity) return false
        return dst.isEmpty() || dst.last() == src.last()
    }

    /** Capas que se moverían al verter de from a to (0 si no se puede). */
    fun pourAmount(from: Int, to: Int): Int =
        if (!canPour(from, to)) 0 else minOf(topRun(from), capacity - tubes[to].size)

    fun pour(from: Int, to: Int): Board {
        val n = pourAmount(from, to)
        require(n > 0) { "movimiento no válido: $from -> $to" }
        val next = tubes.map { it.toMutableList() }
        val color = next[from].last()
        repeat(n) { next[from].removeAt(next[from].size - 1) }
        repeat(n) { next[to].add(color) }
        return Board(next, capacity)
    }

    /**
     * Clave canónica: las tinas son intercambiables, así que dos tableros con
     * las mismas tinas en otro orden cuentan como el mismo estado.
     */
    fun key(): String = tubes.map { it.joinToString(",") }.sorted().joinToString("|")

    override fun toString(): String = tubes.joinToString(" | ") { it.joinToString("") }

    companion object {
        /** Lee "0011 1100 _" (una tina por palabra, "_" = vacía). Útil en pruebas. */
        fun parse(text: String, capacity: Int): Board =
            Board(text.trim().split(Regex("\\s+")).map { w ->
                if (w == "_") emptyList() else w.map { it.digitToInt() }
            }, capacity)
    }
}
