package com.quintanillasoftware.anil.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ClothTest {
    private fun grid(s: ClothState) = s.shade.chunked(s.n).joinToString("/") { it.joinToString("") }

    @Test fun dipFromBottom() {
        val s = Cloth.simulate(4, listOf(Op.Dip(1)))!!
        assertEquals("0000/0000/0000/1111", grid(s))
    }

    @Test fun foldDownThenDipDyesBothEdges() {
        val s = Cloth.simulate(4, listOf(Op.Fold(FoldDir.DOWN), Op.Dip(1)))!!
        assertEquals("1111/0000/0000/1111", grid(s))
    }

    @Test fun foldStacksAllLayersAndUnfoldKeepsCells() {
        var s = Cloth.fresh(6)
        s = Cloth.apply(s, Op.Fold(FoldDir.RIGHT))!!.first
        s = Cloth.apply(s, Op.Fold(FoldDir.DOWN))!!.first
        assertEquals(36, s.stacks.values.sumOf { it.size })
        assertEquals(9, s.stacks.size)
        assertTrue(s.stacks.values.all { it.size == 4 })
    }

    @Test fun oddWidthFoldsSmallerHalfOnTop() {
        var s = Cloth.fresh(6)
        s = Cloth.apply(s, Op.Fold(FoldDir.RIGHT))!!.first // 3 de ancho
        s = Cloth.apply(s, Op.Fold(FoldDir.RIGHT))!!.first // cae 1 columna sobre 2
        assertEquals(2, s.box.w)
        assertEquals(36, s.stacks.values.sumOf { it.size })
    }

    @Test fun rotateThenDipDyesASide() {
        val s = Cloth.simulate(4, listOf(Op.Rotate, Op.Dip(1)))!!
        // Girar a la derecha deja abajo la columna derecha original.
        assertEquals("0001/0001/0001/0001", grid(s))
    }

    @Test fun tieResistsDye() {
        val s = Cloth.simulate(6, listOf(Op.Tie(TieLine(Axis.COL, 2)), Op.Dip(6)))!!
        assertTrue(grid(s).split("/").all { it == "110111" })
    }

    @Test fun tiedClothCannotFold() {
        val s = Cloth.apply(Cloth.fresh(4), Op.Tie(TieLine(Axis.ROW, 1)))!!.first
        assertNull(Cloth.apply(s, Op.Fold(FoldDir.DOWN)))
    }

    @Test fun diagonalFoldIsSymmetric() {
        val s = Cloth.simulate(6, listOf(Op.Fold(FoldDir.DOWN_LEFT), Op.Dip(2)))!!
        for (y in 0 until 6) for (x in 0 until 6) assertEquals(s.shade[y * 6 + x], s.shade[x * 6 + y])
        assertNull(Cloth.apply(Cloth.apply(Cloth.fresh(6), Op.Fold(FoldDir.RIGHT))!!.first, Op.Fold(FoldDir.DOWN_LEFT)))
    }

    @Test fun shadeCapsAtThree() {
        val s = Cloth.simulate(4, List(5) { Op.Dip(4) })!!
        assertTrue(s.shade.all { it == Cloth.MAX_SHADE })
    }

    @Test fun everyDirectionKeepsAllCells() {
        for (d in FoldDir.entries) {
            val r = Cloth.apply(Cloth.fresh(6), Op.Fold(d))
            assertNotNull(d.name, r)
            assertEquals(36, r!!.first.stacks.values.sumOf { it.size })
            assertEquals(36, r.first.stacks.values.flatten().toSet().size)
        }
    }
}

class OrdersTest {
    @Test fun tutorialTargetsAreFixed() {
        assertEquals(listOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 1, 1, 1), Orders.level(0).target)
        assertEquals(2, Orders.level(1).par)
        assertEquals(1, Orders.level(2).par) // girar no cuenta
    }

    @Test fun generatedLevelsAreSolvableAndTight() {
        for (i in 6 until 120) {
            val o = Orders.level(i)
            val s = Cloth.simulate(o.n, o.solution)
            assertNotNull("nivel $i", s)
            assertEquals("nivel $i", o.target, s!!.shade)
            assertEquals(o.solution.count { it.counts }, o.par)
            assertTrue("nivel $i sin tela cruda", o.target.any { it == 0 })
            assertTrue("nivel $i con un solo tono", o.target.toSet().size >= 2)
            // Ninguna acción sobra.
            for (j in o.solution.indices) if (o.solution[j].counts) {
                val alt = Cloth.simulate(o.n, o.solution.filterIndexed { q, _ -> q != j })
                assertTrue("nivel $i acción $j sobra", alt == null || alt.shade != o.target)
            }
        }
    }

    @Test fun deepLevelsStayValid() {
        for (i in listOf(29, 39, 59, 60, 61, 89, 90, 91, 92, 149, 300, 999)) {
            val o = Orders.level(i)
            assertEquals("nivel $i", o.target, Cloth.simulate(o.n, o.solution)!!.shade)
            if (Orders.isNoRotate(i)) assertTrue("nivel $i sin girar", o.solution.none { it == Op.Rotate } && o.noRotate)
        }
        assertEquals(10, Orders.level(90).n)
        assertEquals(10, Orders.level(60).n)
    }

    @Test fun tutorialExamplesWork() {
        for (i in Tutorial.EXAMPLES.indices) {
            val o = Tutorial.order(i)
            assertTrue("ejemplo $i", o.target.any { it > 0 } && o.target.any { it == 0 })
        }
    }

    @Test fun tieCanBeMovedLineByLine() {
        val a = Cloth.apply(Cloth.fresh(6), Op.Tie(TieLine(Axis.COL, 1)))!!.first
        val b = Cloth.apply(a, Op.MoveTie(TieLine(Axis.COL, 1), TieLine(Axis.COL, 4)))!!.first
        assertEquals(listOf(TieLine(Axis.COL, 4)), b.ties)
        assertNull(Cloth.apply(b, Op.MoveTie(TieLine(Axis.COL, 4), TieLine(Axis.COL, 6))))
        assertNull(Cloth.apply(b, Op.MoveTie(TieLine(Axis.COL, 4), TieLine(Axis.ROW, 2))))
        assertTrue(!Op.MoveTie(TieLine(Axis.COL, 1), TieLine(Axis.COL, 2)).counts)
        // El cordón movido protege su nueva columna.
        val d = Cloth.apply(b, Op.Dip(6))!!.first
        assertEquals(0, d.shade[4]); assertEquals(1, d.shade[1])
    }

    @Test fun guideChaptersPointToDemos() {
        for (c in Guide.CHAPTERS) assertTrue(c.demo < Tutorial.EXAMPLES.size)
        assertTrue(Tutorial.EXAMPLES.indices.all { d -> Guide.CHAPTERS.any { it.demo == d } })
        assertEquals(-1, Guide.newAt(0))
        assertTrue(Guide.newAt(4) >= 0)
    }

    @Test fun rewardsLadder() {
        assertEquals(0, Rewards.reached(8))
        assertEquals(1, Rewards.reached(9))
        assertEquals(2, Rewards.reached(21))
        var prev = 0
        for (i in 0 until 30) { val r = Rewards.at(i); assertTrue(r.stars > prev); prev = r.stars }
        assertEquals(setOf(0, 1, 2, 3), Rewards.decorOwned(30))
        assertEquals(setOf(0), Rewards.decorOwned(2))
        // Con 3 estrellas en cada nivel siempre hay una recompensa a la vista.
        for (lv in 3 until 200) assertTrue(Rewards.reached(lv * 3) >= 1)
    }

    @Test fun levelsAreDeterministicAndGrow() {
        assertEquals(Orders.level(33), Orders.level(33))
        assertEquals(6, Orders.level(10).n)
        assertEquals(8, Orders.level(25).n)
        assertEquals(Orders.daily(20261208), Orders.daily(20261208))
        assertTrue(Orders.daily(20261208).target != Orders.daily(20261209).target)
    }

    @Test fun starRule() {
        assertEquals(3, Orders.stars(4, 4))
        assertEquals(3, Orders.stars(3, 4))
        assertEquals(2, Orders.stars(6, 4))
        assertEquals(1, Orders.stars(7, 4))
    }
}

class SynthTest {
    @Test fun soundsAreAudibleAndNotClipped() {
        val all = listOf(Synth.splash(), Synth.tie(), Synth.swish(), Synth.win(), Synth.miss(), Synth.air(), Synth.unfold(), Synth.tap())
        for (s in all) {
            val rms = Synth.rms(s)
            assertTrue("rms $rms", rms > 0.005)
            assertTrue(s.all { it.isFinite() })
        }
        val amb = Synth.Ambient(3)
        val chunk = amb.render(Synth.SR * 8)
        assertTrue(Synth.rms(chunk) > 0.001)
    }
}
