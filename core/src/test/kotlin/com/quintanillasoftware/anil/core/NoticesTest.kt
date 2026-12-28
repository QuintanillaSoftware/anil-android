package com.quintanillasoftware.anil.core

import com.quintanillasoftware.anil.core.notify.Notice
import com.quintanillasoftware.anil.core.notify.NoticeClock
import com.quintanillasoftware.anil.core.notify.NoticeContext
import com.quintanillasoftware.anil.core.notify.Notices
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone
import kotlin.random.Random

/** Avisos del taller: horarios, 4 horas de separación, textos en 4 idiomas y un año sin repetir. */
class NoticesTest {
    private val zones = listOf("America/El_Salvador", "Europe/Madrid", "Asia/Tokyo").map { TimeZone.getTimeZone(it) }

    private fun at(zone: TimeZone, y: Int, m: Int, d: Int, minute: Int): Long = Calendar.getInstance(zone).apply {
        clear(); set(y, m - 1, d, minute / 60, minute % 60)
    }.timeInMillis

    private fun ctx(now: Long, zone: TimeZone, slot: Int, lang: String = "es", streak: Int = 0, away: Int = 0) = NoticeContext(
        now = now, zone = zone, slot = slot, lang = lang, streak = streak, levelsToRank = 7, nextRank = "Oficial", starsToReward = 5,
        lastOpenAt = now - away * 86_400_000L,
        hourText = { t, z -> Calendar.getInstance(z).apply { timeInMillis = t }.get(Calendar.HOUR_OF_DAY).toString() + ":00" },
    )

    /** Android puede entregar la alarma justo al final de su margen: aun así debe caer dentro de la franja. */
    @Test fun lateAlarmStillFitsItsSlot() {
        for (seed in 0L until 300L) for (day in 20270101..20270131) {
            val p = NoticeClock.plan(day, seed)
            for (s in 0..2) assertEquals(s, NoticeClock.slotAt(p[s] + NoticeClock.WINDOW_MIN))
        }
    }

    @Test fun `el plan cae en cada franja con mas de 4 horas entre avisos`() {
        for (seed in 0L until 200L) for (d in 0 until 365) {
            val p = NoticeClock.plan(20260101 + d, seed)
            assertTrue(p[0] in 360..650 && p[1] in 720..1080 && p[2] in 1080..1250)
            assertTrue(p[1] - p[0] >= 250 && p[2] - p[1] >= 250)
        }
    }

    @Test fun `un anio de alarmas, aunque lleguen tarde, respeta franjas y separacion`() {
        for (zone in zones) {
            val r = Random(7)
            var now = at(zone, 2027, 1, 1, 0); val end = at(zone, 2028, 1, 1, 0)
            var last = 0L; var token = 0; var shown = 0
            while (true) {
                val next = NoticeClock.next(now, 99L, last, token, zone)
                assertTrue(next > now)
                if (next >= end) break
                now = next + r.nextLong(0, 590_000) // Android puede tardar hasta la ventana
                val c = Calendar.getInstance(zone).apply { timeInMillis = now }
                val slot = NoticeClock.slotAt(NoticeClock.minuteOf(c))
                assertTrue("fuera de franja", slot >= 0)
                assertTrue("menos de 4 horas", last == 0L || now - last >= 4 * 3_600_000L)
                last = now; token = NoticeClock.token(NoticeClock.dayKey(c), slot); shown++
            }
            assertTrue("$shown avisos", shown in 1085..1095)
        }
    }

    @Test fun `un anio entero sin repetir ni un texto, en los 4 idiomas`() {
        for (lang in Notices.LANGS) for (zone in zones.take(if (lang == "es") 3 else 1)) {
            val history = ArrayList<String>(); val seen = HashSet<String>(); val r = Random(3); var prevGroup = ""
            for (d in 0 until 365) for (slot in 0..2) {
                val now = at(zone, 2027, 1, 1, NoticeClock.plan(d, 5)[slot]) + d * 86_400_000L
                val n = Notices.pick(ctx(now, zone, slot, lang, streak = d % 9, away = d % 5), history, r)
                assertTrue("repetido: ${n.id} ${n.title} ${n.text}", seen.add(n.title + n.text))
                assertFalse("hueco sin llenar: ${n.title} ${n.text}", (n.title + n.text).contains('{'))
                assertTrue(n.title.isNotBlank() && n.text.isNotBlank())
                assertTrue("muy largo (${n.title.length}+${n.text.length}): ${n.title} / ${n.text}", n.title.length <= 65 && n.text.length <= 215)
                val group = n.id.substringBefore(':')
                assertTrue("dos seguidos de $group", group == "date" || group != prevGroup)
                history += n.id; prevGroup = group
            }
        }
    }

    @Test fun `las fechas senaladas salen en su dia`() {
        val z = zones[0]
        fun on(m: Int, d: Int, slot: Int, y: Int = 2027): Notice = Notices.pick(ctx(at(z, y, m, d, 480 + slot * 300), z, slot), emptyList(), Random(1))
        assertEquals("🎆 2027 llegó en blanco", on(1, 1, 0).title)
        assertEquals("👖 El blue jean cumple 154 años", on(5, 20, 1).title)
        assertEquals("🐈 Hoy el Michi no trabaja", on(8, 8, 0).title)
        assertEquals("🎂 El Encargo del día cumple 1", on(12, 8, 1).title)
        assertFalse(on(12, 8, 1, y = 2026).id.startsWith("date:1208"))
        assertEquals("⚗ Hoy nació quien descifró el índigo", on(10, 31, 0).title)
        assertEquals("👻 Una sábana sin teñir", on(10, 31, 2).title)
    }

    @Test fun `la fase de la Luna acierta en lunas conocidas`() {
        val utc = TimeZone.getTimeZone("UTC")
        assertEquals(0.5, Notices.moonPhase(at(utc, 2025, 3, 14, 6 * 60 + 55)), 0.03) // eclipse total de Luna
        val p = Notices.moonPhase(at(utc, 2026, 8, 12, 17 * 60 + 46)) // eclipse total de Sol
        assertTrue("$p", p < 0.03 || p > 0.97)
    }

    @Test fun `sin nada sin usar vuelve el mas viejo y no falla`() {
        val z = zones[0]; val now = at(z, 2027, 7, 7, 900)
        val history = ArrayList<String>()
        repeat(1500) { history += Notices.pick(ctx(now, z, 1), history, Random(it)).id }
        assertTrue(history.toSet().size >= 1490)
    }
}
