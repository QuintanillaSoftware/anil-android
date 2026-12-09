package com.quintanillasoftware.anil

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.quintanillasoftware.anil.audio.SoundPlayer
import com.quintanillasoftware.anil.ui.AnilTheme
import com.quintanillasoftware.anil.ui.AppRoot

class MainActivity : ComponentActivity() {
    private val vm: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        SoundPlayer.enabled = vm.data.sound
        SoundPlayer.warmUp()
        setContent { AnilTheme { AppRoot(vm) } }
        if (savedInstanceState == null) handleDebugLink(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleDebugLink(intent)
    }

    /**
     * Solo en la versión debug: anil://debug?nivel=5&pasos=3 abre el nivel 5 con
     * 3 pasos de la solución hechos; &resolver=1 la termina y abre la tela
     * (nivel=0 abre el Encargo del día); &modo=tenir|amarrar|doblar elige el modo
     * y &pista=1 usa una pista. Lo usan las
     * capturas automáticas de la CI. En la versión de Play no hace nada.
     */
    private fun handleDebugLink(intent: Intent?) {
        if (!BuildConfig.DEBUG) return
        val data = intent?.data ?: return
        if (data.scheme != "anil" || data.host != "debug") return
        when (data.getQueryParameter("pantalla")) {
            "tutorial" -> { vm.screen = Screen.TUTORIAL; return }
            "niveles" -> { vm.screen = Screen.LEVELS; return }
            "inicio" -> { vm.screen = Screen.HOME; return }
        }
        val nivel = data.getQueryParameter("nivel")?.toIntOrNull() ?: return
        val pasos = data.getQueryParameter("pasos")?.toIntOrNull() ?: 0
        val resolver = data.getQueryParameter("resolver") != null
        val modo = when (data.getQueryParameter("modo")) { "tenir" -> Mode.DYE; "amarrar" -> Mode.TIE; "doblar" -> Mode.FOLD; else -> null }
        vm.debugOpen(nivel - 1, pasos, resolver)
        modo?.let { vm.mode = it }
        if (data.getQueryParameter("pista") != null) vm.hint()
    }

    override fun onResume() {
        super.onResume()
        vm.onResume()
    }

    override fun onPause() {
        // Guardado inmediato: el progreso sobrevive a llamadas o a que Android cierre la app.
        vm.onPause()
        super.onPause()
    }
}
