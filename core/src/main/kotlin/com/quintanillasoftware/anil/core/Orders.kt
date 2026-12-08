package com.quintanillasoftware.anil.core

/**
 * Un encargo: el diseño que hay que lograr, el par (movidas del maestro) y la
 * solución con la que se generó (sirve para las pruebas y para las capturas).
 */
data class Order(
    val n: Int,
    val target: List<Int>,
    val par: Int,
    val solution: List<Op>,
    /** Índice del consejo del tutorial, o -1 si no es nivel guiado. */
    val tutorial: Int = -1,
    /** Quién encarga y qué (índices de las listas de nombres y prendas). */
    val who: Int = 0,
    val what: Int = 0,
)

object Orders {
    /** Los 6 primeros niveles enseñan una idea cada uno. */
    val TUTORIAL: List<Pair<Int, List<Op>>> = listOf(
        4 to listOf(Op.Dip(1)),
        4 to listOf(Op.Fold(FoldDir.DOWN), Op.Dip(1)),
        4 to listOf(Op.Rotate, Op.Dip(1)),
        6 to listOf(Op.Dip(4), Op.Dip(2)),
        6 to listOf(Op.Tie(TieLine(Axis.COL, 2)), Op.Dip(6)),
        6 to listOf(Op.Fold(FoldDir.DOWN_LEFT), Op.Dip(2)),
    )

    const val WHO_COUNT = 8
    const val WHAT_COUNT = 8

    data class Cfg(
        val n: Int, val folds: IntRange, val diagonal: Boolean, val ties: Int,
        val dips: IntRange, val dipBetween: Boolean,
    )

    fun cfg(level: Int): Cfg = when {
        level < 12 -> Cfg(6, 1..2, level >= 9, 0, 1..2, false)
        level < 20 -> Cfg(6, 1..3, true, 1, 1..2, true)
        level < 40 -> Cfg(8, 2..3, true, 2, 2..3, true)
        else -> Cfg(8, 2..4, true, 2, 2..3, true)
    }

    fun level(i: Int): Order {
        val who = i % WHO_COUNT
        val what = (i * 3 + 1) % WHAT_COUNT
        if (i < TUTORIAL.size) {
            val (n, ops) = TUTORIAL[i]
            val s = Cloth.simulate(n, ops)!!
            return Order(n, s.shade, ops.count { it.counts }, ops, i, who, what)
        }
        return generate(i * 7919L + 13, cfg(i)).copy(who = who, what = what)
    }

    /** Encargo del día: el mismo para todos en la misma fecha (AAAAMMDD). */
    fun daily(yyyymmdd: Int): Order =
        generate(yyyymmdd * 31L + 7, Cfg(8, 2..3, true, 1, 2..3, true))
            .copy(who = yyyymmdd % WHO_COUNT, what = (yyyymmdd / 7) % WHAT_COUNT)

    fun stars(moves: Int, par: Int) = when {
        moves <= par -> 3
        moves <= par + 2 -> 2
        else -> 1
    }

    /**
     * Genera una secuencia de acciones al azar y guarda el resultado como
     * encargo. Solo se acepta si: tiene al menos dos tonos, deja algo sin teñir
     * y NINGUNA acción sobra (quitar cualquiera cambia el diseño). Así el par
     * es exigente.
     */
    fun generate(seed: Long, c: Cfg): Order {
        val r = Rng(seed)
        repeat(400) {
            var s = Cloth.fresh(c.n)
            val ops = ArrayList<Op>()
            fun push(op: Op): Boolean {
                val res = Cloth.apply(s, op) ?: return false
                s = res.first; ops += op; return true
            }
            val dirs = FoldDir.entries.filter { c.diagonal || !it.diagonal }
            val nf = r.between(c.folds.first, c.folds.last)
            for (f in 0 until nf) {
                if (c.dipBetween && f > 0 && r.nextDouble() < 0.3) push(Op.Dip(r.between(1, maxOf(1, s.box.h - 1))))
                for (k in 0 until 6) if (push(Op.Fold(r.pick(dirs)))) break
            }
            val nt = r.between(0, c.ties)
            for (t in 0 until nt) {
                val b = s.box
                if (r.nextDouble() < 0.5) push(Op.Tie(TieLine(Axis.ROW, r.between(b.y0, b.y1))))
                else push(Op.Tie(TieLine(Axis.COL, r.between(b.x0, b.x1))))
            }
            val nd = r.between(c.dips.first, c.dips.last)
            for (d in 0 until nd) {
                repeat(r.between(0, 3)) { push(Op.Rotate) }
                push(Op.Dip(r.between(1, maxOf(1, s.box.h - (if (s.ties.isEmpty()) 1 else 0)))))
            }
            val tgt = Cloth.simulate(c.n, ops)?.shade ?: return@repeat
            if (tgt.toSet().size < 2 || tgt.all { it > 0 }) return@repeat
            val redundant = ops.indices.any { j ->
                ops[j].counts && Cloth.simulate(c.n, ops.filterIndexed { q, _ -> q != j })?.shade == tgt
            }
            if (redundant) return@repeat
            return Order(c.n, tgt, ops.count { it.counts }, ops.toList())
        }
        return generate(seed * 31 + 1, c)
    }
}
