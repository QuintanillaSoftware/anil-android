package com.quintanillasoftware.anil.core

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class ProgressionTest {
    @Test fun estrellas() {
        assertEquals(3, Progression.stars(15, 15))
        assertEquals(3, Progression.stars(14, 15)) // imposible en la práctica, pero no castiga
        assertEquals(2, Progression.stars(19, 15)) // ceil(18,75) = 19
        assertEquals(1, Progression.stars(20, 15))
    }

    @Test fun numeroDelTinteDelDia() {
        assertEquals(LocalDate.of(2026, 12, 1).toEpochDay(), Progression.EPOCH_DAY_2026_12_01)
        assertEquals(8L, Progression.dailyNumber(LocalDate.of(2026, 12, 8).toEpochDay()))
    }

    @Test fun textoCompartible() {
        assertEquals("Añil #8 · 17/15 mov. · ★★☆", Progression.shareText("Añil", 8, 17, 15, "mov."))
    }

    @Test fun primeros120NivelesDelCamino() {
        var prevColors = 0
        for (i in 0 until 120) {
            val lvl = Progression.pathLevel(i)
            assertNotNull("nivel $i", lvl)
            assertTrue(lvl!!.spec.colors >= prevColors)
            prevColors = lvl.spec.colors
        }
    }

    @Test fun tinteDelDia_30DiasSeguidos() {
        var d = LocalDate.of(2026, 12, 1)
        repeat(30) {
            val n = d.year * 10_000 + d.monthValue * 100 + d.dayOfMonth
            assertNotNull("día $n", Progression.dailyLevel(n))
            d = d.plusDays(1)
        }
    }

    @Test fun sintetizador_campanaNoSatura() {
        val s = Synth.chime(Synth.pentatonic(0), 0.5, 0.5)
        assertTrue(s.isNotEmpty())
        assertTrue(s.all { it in -1f..1f })
    }
}
