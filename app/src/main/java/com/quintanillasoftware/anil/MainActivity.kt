package com.quintanillasoftware.anil

import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.quintanillasoftware.anil.ads.AdService
import com.quintanillasoftware.anil.audio.SoundPlayer
import com.quintanillasoftware.anil.ui.AnilTheme
import com.quintanillasoftware.anil.ui.AppRoot

/** La aplicación: guarda un único AdService para toda la vida del proceso. */
class AnilApp : Application() {
    val ads: AdService by lazy { AdService(this) }

    override fun onCreate() {
        super.onCreate()
        // Firebase (si el APK trae google-services.json): estadísticas y cierres inesperados.
        com.quintanillasoftware.anil.data.Telemetry.init(this)
        runCatching { com.quintanillasoftware.anil.data.Telemetry.setLanguage(com.quintanillasoftware.anil.data.Language.shown(this)) }
        com.quintanillasoftware.anil.play.PlayGames.init(this)
    }
}

class MainActivity : ComponentActivity() {
    private val vm: GameViewModel by viewModels()

    companion object {
        /** ¿El juego está en pantalla? Entonces no hace falta avisar. */
        @Volatile var visible = false; private set
        /** Extra de los avisos del taller: abrir directo el Encargo del día. */
        const val EXTRA_DAILY = "encargo_del_dia"
    }

    // v0.9.0: en Android 7–12 el idioma elegido en Ajustes se aplica aquí.
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(com.quintanillasoftware.anil.data.Language.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        SoundPlayer.enabled = vm.data.sound
        SoundPlayer.warmUp()
        val ads = (application as AnilApp).ads
        // Nunca se muestra un anuncio al abrir. Si ya hay recompensas alcanzadas,
        // el video se precarga en silencio (sin aviso de consentimiento: ese solo
        // aparece cuando el jugador toca "Mira un video").
        if (vm.data.totalStars >= com.quintanillasoftware.anil.core.Rewards.at(0).stars) {
            ads.prepare(this, allowConsentForm = false, mutedAds = !vm.data.sound)
        }
        setContent { AnilTheme { AppRoot(vm, ads) } }
        if (savedInstanceState == null) { handleNotice(intent); handleDebugLink(intent) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotice(intent)
        handleDebugLink(intent)
    }

    /** Se tocó un aviso del taller: abre el Encargo del día, sin quitar un nivel a medias. */
    private fun handleNotice(intent: Intent?) {
        if (intent?.getBooleanExtra(EXTRA_DAILY, false) != true) return
        if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return
        if (vm.data.tutorialSeen && (vm.screen == Screen.INTRO || vm.screen == Screen.HOME)) vm.openDaily()
    }

    /**
     * Solo en la versión debug: anil://debug?nivel=5&pasos=3 abre el nivel 5 con
     * 3 pasos de la solución hechos; &resolver=1 la termina y abre la tela
     * (nivel=0 abre el Encargo del día); &modo=tenir|amarrar|doblar elige el modo
     * y &pista=1 usa una pista (&pista=video, una ganada con video; &sinpistas=1 gasta las gratis). Lo usan las
     * capturas automáticas de la CI. En la versión de Play no hace nada.
     */
    private fun handleDebugLink(intent: Intent?) {
        if (!BuildConfig.DEBUG) return
        val data = intent?.data ?: return
        if (data.scheme != "anil" || data.host != "debug") return
        vm.showRewards = false; vm.justClaimed = null
        // v0.13.0: &oferta=1 vuelve a ofrecer los avisos en la portada; &notificar=0..2 muestra uno de esa franja.
        vm.debugNoticesAsked(data.getQueryParameter("oferta") == null)
        data.getQueryParameter("notificar")?.toIntOrNull()?.takeIf { it in 0..2 }?.let {
            com.quintanillasoftware.anil.data.WorkshopNotices.show(this, it, vm.data); return
        }
        data.getQueryParameter("progreso")?.toIntOrNull()?.let { n ->
            vm.debugProgress(n, data.getQueryParameter("reclamadas")?.toIntOrNull() ?: 0, data.getQueryParameter("visto")?.toIntOrNull() ?: n)
        }
        if (data.getQueryParameter("numeros") != null) vm.debugNotebook()
        // v0.7.0: &contraste=1|0 y &movimiento=1|0 (reducir movimiento) para las capturas.
        data.getQueryParameter("contraste")?.let { vm.setHighContrast(it == "1") }
        data.getQueryParameter("movimiento")?.let { vm.setReduceMotion(it == "1") }
        // v0.9.0: &zurdo=1, &rapida=1, &encendida=1, &aviso=1 (sin pedir permiso), &musica=0..100.
        data.getQueryParameter("zurdo")?.let { vm.setLeftHanded(it == "1") }
        data.getQueryParameter("rapida")?.let { vm.setFastVat(it == "1") }
        data.getQueryParameter("encendida")?.let { vm.setKeepAwake(it == "1") }
        data.getQueryParameter("aviso")?.let { vm.setRemind(it == "1"); vm.setNotices(it != "1") }
        data.getQueryParameter("musica")?.toIntOrNull()?.let { vm.setMusicVol(it) }
        data.getQueryParameter("bajar")?.toIntOrNull()?.let { vm.settingsScrollTo = it }
        when (data.getQueryParameter("pantalla")) {
            "ajustes" -> { vm.screen = Screen.SETTINGS; return }
            "cuaderno" -> { vm.screen = Screen.NOTEBOOK; return }
            "tutorial" -> { vm.openIntro(); return }
            "guia" -> { vm.screen = Screen.GUIDE; return }
            "recompensas" -> { vm.showRewards = true; vm.screen = Screen.LEVELS; return }
            "demo" -> { vm.openChapterDemo(data.getQueryParameter("cap")?.toIntOrNull() ?: 0); return }
            "niveles" -> { vm.screen = Screen.LEVELS; return }
            "inicio" -> { vm.screen = Screen.HOME; return }
            "acerca" -> { vm.screen = Screen.ABOUT; return }
            "privacidad" -> { vm.screen = Screen.PRIVACY; return }
        }
        if (data.getQueryParameter("giro") != null) { vm.debugTurnHint(); return }
        val nivel = data.getQueryParameter("nivel")?.toIntOrNull() ?: return
        val pasos = data.getQueryParameter("pasos")?.toIntOrNull() ?: 0
        val resolver = data.getQueryParameter("resolver") != null
        val modo = when (data.getQueryParameter("modo")) { "tenir" -> Mode.DYE; "amarrar" -> Mode.TIE; "doblar" -> Mode.FOLD; else -> null }
        vm.debugOpen(nivel - 1, pasos, resolver)
        modo?.let { vm.mode = it }
        if (data.getQueryParameter("sinpistas") != null) vm.debugNoHints()
        when (data.getQueryParameter("pista")) {
            null -> {}
            "video" -> vm.hint(fromVideo = true)
            else -> vm.hint()
        }
    }

    override fun onResume() {
        super.onResume()
        visible = true
        com.quintanillasoftware.anil.data.WorkshopNotices.opened(this)
        vm.onResume()
    }

    override fun onPause() {
        visible = false
        // Guardado inmediato: el progreso sobrevive a llamadas o a que Android cierre la app.
        vm.onPause()
        super.onPause()
    }
}
