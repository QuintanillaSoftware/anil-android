package com.quintanillasoftware.anil.core

/**
 * Generador pseudoaleatorio propio (SplitMix64). Copiado de Constelia (core/Rng.kt).
 *
 * Es determinista: la misma semilla produce siempre la misma secuencia en
 * cualquier teléfono. Así el "Encargo del día" y los códigos de reto generan
 * exactamente el mismo encargo para todos, sin servidor.
 */
class Rng(seed: Long) {
    private var state: Long = seed

    fun nextLong(): Long {
        state += -0x61c8864680b583ebL // 0x9E3779B97F4A7C15
        var z = state
        z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L // 0xBF58476D1CE4E5B9
        z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L // 0x94D049BB133111EB
        return z xor (z ushr 31)
    }

    /** Entero uniforme en [0, bound). */
    fun nextInt(bound: Int): Int {
        require(bound > 0)
        val r = (nextLong() ushr 1) % bound
        return r.toInt()
    }

    /** Real uniforme en [0, 1). */
    fun nextDouble(): Double = (nextLong() ushr 11) * (1.0 / (1L shl 53))

    /** Entero uniforme en [a, b] (ambos incluidos). */
    fun between(a: Int, b: Int): Int = if (b <= a) a else a + nextInt(b - a + 1)

    fun <T> pick(list: List<T>): T = list[nextInt(list.size)]

    fun <T> shuffle(list: MutableList<T>) {
        for (i in list.size - 1 downTo 1) {
            val j = nextInt(i + 1)
            val t = list[i]; list[i] = list[j]; list[j] = t
        }
    }

    fun shuffle(arr: IntArray) {
        for (i in arr.size - 1 downTo 1) {
            val j = nextInt(i + 1)
            val t = arr[i]; arr[i] = arr[j]; arr[j] = t
        }
    }
}
