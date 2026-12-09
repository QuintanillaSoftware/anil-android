package com.quintanillasoftware.anil.core

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Sonido propio de Añil, generado con matemáticas (sin archivos de audio).
 * Nada se comparte con Constelia: aquí suena el taller de tinte.
 *
 * - Agua: la tela entra a la tina (ruido filtrado + "glup" + burbujas).
 * - Tela: el doblez es un roce de algodón (ruido con filtro que barre).
 * - Cordón: una cuerda pulsada (algoritmo de Karplus-Strong) al amarrar.
 * - Marimba: barras de madera afinadas al cuarto parcial, como la marimba
 *   centroamericana; los "redobles" (golpes rápidos repetidos) en el triunfo.
 * Escala: Sol mayor, la de muchos sones de marimba.
 */
object Synth {
    const val SR = 44_100
    private const val TWO_PI = 2.0 * PI
    private val MAJOR = intArrayOf(0, 2, 4, 5, 7, 9, 11)

    /** Frecuencia del grado [step] de Sol mayor (0 = Sol4). */
    fun note(step: Int): Double {
        val oct = Math.floorDiv(step, 7)
        val semis = MAJOR[Math.floorMod(step, 7)] + 12 * oct
        return 392.0 * 2.0.pow(semis / 12.0)
    }

    private fun buf(seconds: Double) = FloatArray((SR * seconds).toInt())

    /** Golpe de marimba: fundamental cálida + parcial 4 (afinación de la barra) + golpe de mazo. */
    fun marimba(freq: Double, seconds: Double = 0.9, volume: Double = 0.5): FloatArray {
        val out = buf(seconds)
        for (i in out.indices) {
            val t = i.toDouble() / SR
            val attack = (t / 0.002).coerceAtMost(1.0)
            val v = sin(TWO_PI * freq * t) * exp(-4.2 * t) +
                0.35 * sin(TWO_PI * freq * 3.93 * t) * exp(-14.0 * t) +
                0.12 * sin(TWO_PI * freq * 9.2 * t) * exp(-40.0 * t)
            out[i] = (v * attack * volume * 0.6).toFloat()
        }
        return out
    }

    /** Redoble: la misma barra golpeada rápido, como sostiene la nota un marimbista. */
    fun roll(freq: Double, seconds: Double, volume: Double = 0.4): FloatArray {
        val out = buf(seconds + 0.6)
        val hit = marimba(freq, 0.6, volume)
        var t = 0.0
        var k = 0
        while (t < seconds) {
            val start = (t * SR).toInt()
            val g = if (k % 2 == 0) 1.0 else 0.8
            for (i in hit.indices) if (start + i < out.size) out[start + i] += (hit[i] * g).toFloat()
            t += 0.062; k++
        }
        return out
    }

    private class Biquad {
        var b0 = 0.0; var b1 = 0.0; var b2 = 0.0; var a1 = 0.0; var a2 = 0.0
        var x1 = 0.0; var x2 = 0.0; var y1 = 0.0; var y2 = 0.0
        fun bandpass(f: Double, q: Double) = set(f, q, true)
        fun lowpass(f: Double, q: Double) = set(f, q, false)
        private fun set(f: Double, q: Double, band: Boolean) {
            val w = TWO_PI * f / SR
            val alpha = sin(w) / (2 * q)
            val a0 = 1 + alpha
            if (band) { b0 = alpha / a0; b1 = 0.0; b2 = -alpha / a0 }
            else { b0 = (1 - cos(w)) / 2 / a0; b1 = (1 - cos(w)) / a0; b2 = b0 }
            a1 = -2 * cos(w) / a0; a2 = (1 - alpha) / a0
        }
        fun run(x: Double): Double {
            val y = b0 * x + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2
            x2 = x1; x1 = x; y2 = y1; y1 = y
            return y
        }
    }

    /** Roce de tela: ruido con un filtro que barre de [f0] a [f1] Hz. */
    fun swish(seconds: Double = 0.34, f0: Double = 500.0, f1: Double = 2400.0, volume: Double = 0.7, seed: Int = 3): FloatArray {
        val out = buf(seconds)
        val rnd = Random(seed)
        val f = Biquad()
        for (i in out.indices) {
            val p = i.toDouble() / out.size
            if (i % 32 == 0) f.bandpass(f0 * (f1 / f0).pow(p), 1.1)
            val env = sin(PI * p.pow(0.6)).coerceAtLeast(0.0)
            out[i] = (f.run(rnd.nextDouble() * 2 - 1) * env * volume * 1.6).toFloat()
        }
        return out
    }

    /** La tela entra al agua: chapuzón grave, "glup" y burbujitas que suben. */
    fun splash(volume: Double = 0.75): FloatArray {
        val out = buf(1.0)
        val rnd = Random(11)
        val lp = Biquad()
        var ph = 0.0
        for (i in out.indices) {
            val t = i.toDouble() / SR
            if (i % 32 == 0) lp.lowpass(1400.0 * exp(-3.0 * t) + 180, 0.9)
            val noise = lp.run(rnd.nextDouble() * 2 - 1) * exp(-5.5 * t) * 1.4
            val f = 140 + 380 * exp(-14 * t)
            ph += TWO_PI * f / SR
            val glup = sin(ph) * exp(-9 * t) * 0.5
            out[i] = ((noise + glup) * volume).toFloat()
        }
        // Burbujas: tonos cortos que suben de golpe.
        repeat(7) { k ->
            val start = (SR * (0.18 + k * 0.08 + rnd.nextDouble() * 0.04)).toInt()
            val f0 = 700 + rnd.nextDouble() * 900
            var p = 0.0
            val len = (SR * 0.05).toInt()
            for (i in 0 until len) {
                val t = i.toDouble() / SR
                p += TWO_PI * f0 * (1 + 9 * t) / SR
                if (start + i < out.size) out[start + i] += (sin(p) * exp(-60 * t) * 0.16 * volume).toFloat()
            }
        }
        return out
    }

    /** Cuerda pulsada (Karplus-Strong): el cordón que se tensa al amarrar. */
    fun pluck(freq: Double, seconds: Double = 0.45, volume: Double = 0.5, seed: Int = 5): FloatArray {
        val out = buf(seconds)
        val len = (SR / freq).toInt().coerceAtLeast(2)
        val rnd = Random(seed)
        val ring = DoubleArray(len) { rnd.nextDouble() * 2 - 1 }
        var idx = 0
        for (i in out.indices) {
            val a = ring[idx]
            val b = ring[(idx + 1) % len]
            ring[idx] = 0.497 * (a + b)
            out[i] = (a * volume * 0.8).toFloat()
            idx = (idx + 1) % len
        }
        return out
    }

    fun tie(): FloatArray {
        val a = pluck(196.0, 0.4, 0.55, 5)
        val b = pluck(262.0, 0.35, 0.45, 9)
        val creak = swish(0.09, 3200.0, 1600.0, 0.35, 7)
        return mixAll(listOf(a to 0.0, b to 0.08, creak to 0.0))
    }

    /** Al aire, el verde se vuelve azul: destellos agudos de marimba suave. */
    fun air(): FloatArray = mixAll(listOf(10, 12, 14).mapIndexed { k, s -> marimba(note(s), 0.6, 0.16) to k * 0.11 })

    fun unfold(): FloatArray = swish(0.3, 1800.0, 600.0, 0.55, 13)

    fun tap(): FloatArray = marimba(note(7), 0.25, 0.22)

    fun win(): FloatArray {
        val seq = listOf(0, 2, 4, 5, 7, 9)
        val parts = seq.mapIndexed { k, s -> marimba(note(s), 0.9, 0.42) to k * 0.1 }.toMutableList()
        parts += roll(note(7), 0.7, 0.3) to 0.7
        parts += roll(note(4), 0.7, 0.22) to 0.7
        parts += roll(note(2), 0.7, 0.18) to 0.7
        return mixAll(parts)
    }

    /** Cada estrella que aparece: marimba con brillo, más aguda en cada una. */
    fun star(k: Int): FloatArray = mixAll(listOf(
        marimba(note(7 + k * 2), 0.8, 0.42) to 0.0,
        marimba(note(14 + k * 2), 0.5, 0.18) to 0.04,
        roll(note(11 + k * 2), 0.25, 0.12) to 0.08,
    ))

    fun miss(): FloatArray = mixAll(listOf(marimba(note(2), 0.7, 0.4) to 0.0, marimba(note(1), 0.7, 0.38) to 0.18, marimba(note(0), 0.9, 0.36) to 0.36))

    fun mixAll(parts: List<Pair<FloatArray, Double>>): FloatArray {
        val end = parts.maxOf { (d, t) -> (t * SR).toInt() + d.size }
        val out = FloatArray(end)
        for ((d, t) in parts) {
            val o = (t * SR).toInt()
            for (i in d.indices) out[o + i] += d[i]
        }
        return out
    }

    /**
     * Fondo del taller: agua quieta muy suave y una marimba lejana que toca
     * frases cortas en Sol mayor, a veces con redoble. Nunca se repite igual.
     */
    class Ambient(seed: Int = 1, private val volume: Double = 0.26) {
        private val rnd = Random(seed)
        private val lp = Biquad().apply { lowpass(380.0, 0.7) }
        private val voices = ArrayList<IntArray>() // [índice de sonido, posición]
        private val sounds = ArrayList<FloatArray>()
        private var next = (SR * 1.2).toLong()
        private var t = 0L
        private var fade = 0.0
        private var phrase = 0
        var fadingOut = false

        private fun schedule() {
            // Frase de 3 a 5 notas cerca del centro de la escala.
            val base = rnd.nextInt(5)
            val notes = (0 until 3 + rnd.nextInt(3)).map { base + listOf(0, 2, 4, 2, 1, 3)[(it + phrase) % 6] }
            var offset = 0.0
            val parts = ArrayList<Pair<FloatArray, Double>>()
            notes.forEachIndexed { k, s ->
                val last = k == notes.size - 1
                parts += (if (last && rnd.nextDouble() < 0.5) roll(note(s - 7), 0.6, 0.12) else marimba(note(s - 7), 0.9, 0.16)) to offset
                offset += 0.28 + rnd.nextInt(2) * 0.14
            }
            sounds += mixAll(parts)
            voices += intArrayOf(sounds.size - 1, 0)
            phrase++
        }

        fun render(n: Int): FloatArray {
            val out = FloatArray(n)
            for (i in 0 until n) {
                if (t >= next) {
                    schedule()
                    next = t + (SR * (3.0 + rnd.nextDouble() * 3.5)).toLong()
                }
                val time = t.toDouble() / SR
                val water = lp.run(rnd.nextDouble() * 2 - 1) * (0.5 + 0.5 * sin(TWO_PI * 0.11 * time)) * 0.25
                var v = water
                val it2 = voices.iterator()
                while (it2.hasNext()) {
                    val s = it2.next()
                    val snd = sounds[s[0]]
                    if (s[1] >= snd.size) { it2.remove(); continue }
                    v += snd[s[1]]; s[1]++
                }
                if (voices.isEmpty() && sounds.size > 8) sounds.clear().also { voices.clear() }
                fade = if (fadingOut) (fade - 1.0 / (SR * 1.5)).coerceAtLeast(0.0)
                else (fade + 1.0 / (SR * 3.0)).coerceAtMost(1.0)
                out[i] = (v * volume * fade).toFloat().coerceIn(-0.95f, 0.95f)
                t++
            }
            return out
        }

        val finished get() = fadingOut && fade <= 0.0
    }

    /** Raíz cuadrática media (para las pruebas: el sonido no está vacío ni saturado). */
    fun rms(d: FloatArray): Double = sqrt(d.sumOf { it.toDouble() * it } / d.size)
}
