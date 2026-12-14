package com.quintanillasoftware.anil.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.quintanillasoftware.anil.core.Synth

/** Efectos de sonido de Añil (todos generados por [Synth]). */
enum class Sfx { FOLD, UNFOLD, TIE, SPLASH, AIR, TAP, WIN, MISS, STAR1, STAR2, STAR3 }

/**
 * Reproductor de los sonidos generados por [Synth].
 *
 * Un solo hilo mezcla los efectos sueltos y el fondo del taller (agua y
 * marimba lejana). El hilo se apaga solo cuando no hay nada sonando, así no
 * gasta batería.
 */
object SoundPlayer {
    @Volatile var enabled: Boolean = true
        set(value) {
            field = value
            if (!value) stopAll()
        }

    /** Música y ambiente del taller (ajuste propio desde la v0.7.0). */
    @Volatile var music: Boolean = true
        set(value) {
            field = value
            if (!value) stopAmbient()
        }

    /** Efectos de sonido sueltos (ajuste propio desde la v0.7.0). */
    @Volatile var sfx: Boolean = true

    /** v0.9.0: volumen de 0 a 1 de la música y de los efectos (curva cuadrática, como el oído). */
    @Volatile var musicVol: Float = 1f
    @Volatile var sfxVol: Float = 1f

    private val lock = Object()
    private val cache = java.util.EnumMap<Sfx, FloatArray>(Sfx::class.java)

    private fun make(s: Sfx): FloatArray = when (s) {
        Sfx.FOLD -> Synth.swish()
        Sfx.UNFOLD -> Synth.unfold()
        Sfx.TIE -> Synth.tie()
        Sfx.SPLASH -> Synth.splash()
        Sfx.AIR -> Synth.air()
        Sfx.TAP -> Synth.tap()
        Sfx.WIN -> Synth.win()
        Sfx.MISS -> Synth.miss()
        Sfx.STAR1 -> Synth.star(0)
        Sfx.STAR2 -> Synth.star(1)
        Sfx.STAR3 -> Synth.star(2)
    }

    private fun data(s: Sfx): FloatArray = synchronized(cache) { cache.getOrPut(s) { make(s) } }

    /** Prepara los sonidos en segundo plano para que el primero no tarde. */
    fun warmUp() {
        Thread({ runCatching { Sfx.entries.forEach { data(it) } } }, "anil-audio-warmup")
            .apply { isDaemon = true; start() }
    }
    private val voices = ArrayList<IntArrayVoice>()
    private var ambient: Synth.Ambient? = null
    private var thread: Thread? = null

    private class IntArrayVoice(val data: FloatArray, var pos: Int = 0, var delay: Int = 0)

    fun play(s: Sfx, delayMs: Int = 0) {
        if (!enabled || !sfx) return
        add(data(s), delayMs)
    }

    /** Empieza el fondo ambiental (si ya suena, no hace nada). */
    fun startAmbient(seed: Int = 1) {
        if (!enabled || !music) return
        synchronized(lock) {
            val a = ambient
            if (a != null && !a.fadingOut) return
            ambient = Synth.Ambient(seed)
        }
        ensureThread()
    }

    /** Apaga el fondo ambiental con un desvanecido suave. */
    fun stopAmbient() {
        synchronized(lock) { ambient?.fadingOut = true }
    }

    /** Silencio inmediato (pausa de la app, sonido desactivado). */
    fun stopAll() {
        synchronized(lock) {
            voices.clear()
            ambient = null
        }
    }

    private fun add(data: FloatArray, delayMs: Int) {
        synchronized(lock) {
            if (voices.size > 12) voices.removeAt(0)
            voices += IntArrayVoice(data, 0, Synth.SR * delayMs / 1000)
        }
        ensureThread()
    }

    private fun ensureThread() {
        synchronized(lock) {
            if (thread != null) return
            thread = Thread({ loop() }, "anil-audio").apply {
                isDaemon = true
                start()
            }
        }
    }

    private fun loop() {
        val track = runCatching { buildTrack() }.getOrNull()
        if (track == null) { synchronized(lock) { thread = null; voices.clear(); ambient = null }; return }
        val chunk = 1024
        val pcm = ShortArray(chunk)
        var idle = 0
        var stop = false
        try {
            track.play()
            while (true) {
                val mix = FloatArray(chunk)
                var active: Boolean
                synchronized(lock) {
                    val a = ambient
                    if (a != null) {
                        val amb = a.render(chunk)
                        val g = musicVol * musicVol
                        for (i in 0 until chunk) mix[i] += amb[i] * g
                        if (a.finished) ambient = null
                    }
                    val it = voices.iterator()
                    val gs = sfxVol * sfxVol
                    while (it.hasNext()) {
                        val v = it.next()
                        for (i in 0 until chunk) {
                            if (v.delay > 0) { v.delay--; continue }
                            if (v.pos >= v.data.size) break
                            mix[i] += v.data[v.pos++] * gs
                        }
                        if (v.pos >= v.data.size) it.remove()
                    }
                    active = ambient != null || voices.isNotEmpty()
                    idle = if (active) 0 else idle + 1
                    // ~1 s de silencio: se apaga el hilo (dentro del candado, para
                    // que un sonido nuevo arranque otro hilo y no se pierda).
                    if (idle > 40) { thread = null; stop = true }
                }
                for (i in 0 until chunk) {
                    // Limitador suave: nunca satura aunque suenen muchas campanas.
                    val x = mix[i]
                    val y = x / (1f + kotlin.math.abs(x))
                    pcm[i] = (y * 32000f).toInt().toShort()
                }
                track.write(pcm, 0, chunk)
                if (stop) break
            }
        } catch (_: Throwable) {
            // El sonido nunca debe tumbar la app.
            synchronized(lock) { thread = null }
        } finally {
            runCatching { track.stop() }
            runCatching { track.release() }
        }
    }

    private fun buildTrack(): AudioTrack {
        val minBuf = AudioTrack.getMinBufferSize(
            Synth.SR, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT
        )
        return AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(Synth.SR)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(maxOf(minBuf, 4096 * 2))
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
    }
}
