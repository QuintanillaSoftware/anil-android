package com.quintanillasoftware.anil.data

import android.content.Context
import android.os.Bundle
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.crashlytics.FirebaseCrashlytics

/**
 * Único punto de contacto con Firebase (Analytics + Crashlytics).
 *
 *  - Solo se envían datos de juego anónimos: qué nivel se abre, si se terminó y
 *    con cuántas estrellas, cuántas pistas se usan y si los videos se vieron.
 *    Nunca nombres, correos ni nada escrito por el jugador.
 *  - Si el APK se compiló sin app/google-services.json, Firebase no arranca y
 *    todo esto no hace nada (el juego funciona igual).
 *  - Nada aquí puede cerrar el juego: cada llamada va dentro de runCatching.
 */
object Telemetry {
    private const val TAG = "Telemetry"
    private var analytics: FirebaseAnalytics? = null
    private var crashlytics: FirebaseCrashlytics? = null

    fun init(context: Context) {
        if (analytics != null) return
        runCatching {
            if (FirebaseApp.getApps(context).isEmpty()) {
                Log.i(TAG, "Firebase sin configurar (falta google-services.json): sin estadísticas")
                return
            }
            analytics = FirebaseAnalytics.getInstance(context)
            crashlytics = FirebaseCrashlytics.getInstance()
        }.onFailure { Log.w(TAG, "Firebase no arrancó", it) }
    }

    private fun log(name: String, vararg params: Pair<String, Any>) {
        val a = analytics ?: return
        runCatching {
            val b = Bundle()
            for ((k, v) in params) when (v) {
                is Int -> b.putLong(k, v.toLong())
                is Long -> b.putLong(k, v)
                is Boolean -> b.putLong(k, if (v) 1 else 0)
                else -> b.putString(k, v.toString())
            }
            a.logEvent(name, b)
        }
    }

    /** Idioma del juego, para ver de dónde juegan. */
    fun setLanguage(tag: String) {
        runCatching { analytics?.setUserProperty("idioma", tag.take(36)) }
    }

    /** Se abre un nivel (nivel = número visible, 0 = Encargo del día). */
    fun levelStart(level: Int) {
        log(FirebaseAnalytics.Event.LEVEL_START, FirebaseAnalytics.Param.LEVEL_NAME to levelName(level))
        runCatching { crashlytics?.setCustomKey("nivel", level) }
    }

    /** Se abrió la tela: ok = salió el diseño pedido. */
    fun levelEnd(level: Int, ok: Boolean, stars: Int, moves: Int, par: Int, hints: Boolean) {
        log(
            FirebaseAnalytics.Event.LEVEL_END,
            FirebaseAnalytics.Param.LEVEL_NAME to levelName(level),
            FirebaseAnalytics.Param.SUCCESS to if (ok) "si" else "no",
            "estrellas" to stars, "movidas" to moves, "par" to par, "uso_pistas" to hints,
        )
    }

    /** Se usó una pista: origen = gratis, reserva o video. */
    fun hint(level: Int, origen: String) {
        log("pista", FirebaseAnalytics.Param.LEVEL_NAME to levelName(level), "origen" to origen)
    }

    /** Resultado de un video con recompensa: lugar = pista | recompensa; resultado = completo | cerrado | sin_video. */
    fun rewarded(lugar: String, resultado: String) {
        log("video_recompensa", "lugar" to lugar, "resultado" to resultado)
    }

    private fun levelName(level: Int) = if (level <= 0) "encargo_del_dia" else "nivel_$level"
}
