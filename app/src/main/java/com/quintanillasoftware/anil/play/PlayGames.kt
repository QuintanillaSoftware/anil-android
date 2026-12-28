package com.quintanillasoftware.anil.play

import android.content.Context
import android.util.Log
import com.google.android.gms.games.PlayGamesSdk

/**
 * Google Play Juegos: inicio de sesión automático ("sin clics").
 *
 * Al arrancar el SDK, Google conecta solo a quien ya tiene un perfil de Play
 * Juegos con la conexión automática activada. El juego no pide nada ni guarda
 * ningún dato del perfil, y sin Play Juegos funciona exactamente igual.
 */
object PlayGames {
    fun init(context: Context) {
        runCatching { PlayGamesSdk.initialize(context) }
            .onFailure { Log.w("PlayGames", "Play Juegos no arrancó", it) }
    }
}
