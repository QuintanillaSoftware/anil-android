package com.quintanillasoftware.anil.ads

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.quintanillasoftware.anil.BuildConfig
import com.quintanillasoftware.anil.data.Telemetry
import com.google.android.libraries.ads.mobile.sdk.MobileAds
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback
import com.google.android.libraries.ads.mobile.sdk.common.AdRequest
import com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.initialization.InitializationConfig
import com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAd
import com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAdEventCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import java.util.concurrent.Executors
import kotlinx.coroutines.delay

/**
 * Único punto de contacto con AdMob (GMA Next-Gen SDK, el mismo de Constelia)
 * y con el aviso de consentimiento (UMP). Añil solo usa VIDEOS CON RECOMPENSA,
 * y solo cuando el jugador los pide: "Mira un video" (recompensa de estrellas)
 * o "▶ Pista" (una pista más, cuando ya usó las gratis del nivel).
 * Nunca aparece un anuncio sin que el jugador lo pida.
 *
 *  - El SDK no se inicia hasta que el jugador alcanza su primera recompensa
 *    o se le acaban las pistas gratis de un nivel.
 *  - Sin video disponible (sin internet o sin anuncio), el juego da la pista o la
 *    recompensa igual, gratis (v0.12.2).
 *  - Los callbacks del SDK pueden llegar en otro hilo: todo pasa al hilo principal.
 */
class AdService(context: Context) {

    companion object {
        private const val TAG = "AdService"
        private const val MAX_WAIT_MS = 5_000L
        // IDs de AdMob: vienen de app/build.gradle.kts. En los APK de prueba son
        // siempre los de prueba de Google; en la versión de Play, los reales
        // (gradle.properties → admob.appId y admob.rewarded).
        val APP_ID: String = BuildConfig.ADMOB_APP_ID
        val REWARDED_ID: String = BuildConfig.ADMOB_REWARDED_ID
    }

    enum class RewardResult { EARNED, CLOSED_EARLY, UNAVAILABLE }

    private val appContext = context.applicationContext
    private val main = Handler(Looper.getMainLooper())
    private val background = Executors.newSingleThreadExecutor()
    private val consentInfo: ConsentInformation = UserMessagingPlatform.getConsentInformation(appContext)

    @Volatile var sdkReady = false
        private set
    private var initStarted = false
    private var rewarded: RewardedAd? = null
    private var loadingRewarded = false
    /** La última carga terminó sin video: no vale la pena seguir esperando. */
    private var loadFailed = false
    private var muted = false

    /** ¿La ley pide ofrecer el botón "Opciones de privacidad"? (lo decide Google UMP según la región). */
    val privacyOptionsRequired: Boolean
        get() = consentInfo.privacyOptionsRequirementStatus ==
            ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED

    /** Abre el formulario de Google para cambiar el consentimiento de anuncios. */
    fun showPrivacyOptions(activity: Activity) {
        runCatching { UserMessagingPlatform.showPrivacyOptionsForm(activity) { } }
    }


    /**
     * Prepara los videos. Aquí no se muestra nada, solo se cargan.
     * @param allowConsentForm si es true y la ley lo exige, aparece el aviso de
     *   consentimiento (solo cuando el jugador tocó "Mira un video").
     */
    fun prepare(activity: Activity, allowConsentForm: Boolean, mutedAds: Boolean) {
        muted = mutedAds
        if (sdkReady) { applyMute(); loadRewarded(); return }
        val params = ConsentRequestParameters.Builder().build()
        runCatching {
            consentInfo.requestConsentInfoUpdate(
                activity,
                params,
                {
                    if (allowConsentForm) {
                        UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { formError ->
                            if (formError != null) Log.w(TAG, "Consentimiento: ${formError.message}")
                            if (consentInfo.canRequestAds()) initSdk()
                        }
                    } else if (consentInfo.canRequestAds()) {
                        initSdk()
                    }
                },
                { error ->
                    Log.w(TAG, "No se pudo actualizar el consentimiento: ${error.message}")
                    if (consentInfo.canRequestAds()) initSdk()
                },
            )
        }.onFailure { Log.w(TAG, "Consentimiento", it) }
    }

    private fun initSdk() {
        if (initStarted) return
        initStarted = true
        // La inicialización va en un hilo de fondo para evitar ANR.
        background.execute {
            runCatching {
                MobileAds.initialize(appContext, InitializationConfig.Builder(APP_ID).build()) {
                    main.post {
                        sdkReady = true
                        applyMute()
                        loadRewarded()
                    }
                }
            }.onFailure { Log.w(TAG, "Fallo al iniciar AdMob", it); initStarted = false }
        }
    }

    private fun applyMute() {
        if (sdkReady) runCatching { MobileAds.setUserMutedApp(muted) }
    }

    private fun loadRewarded() {
        if (!sdkReady || rewarded != null || loadingRewarded) return
        loadingRewarded = true
        loadFailed = false
        RewardedAd.load(
            AdRequest.Builder(REWARDED_ID).build(),
            object : AdLoadCallback<RewardedAd> {
                override fun onAdLoaded(ad: RewardedAd) {
                    main.post { rewarded = ad; loadingRewarded = false }
                }
                override fun onAdFailedToLoad(adError: LoadAdError) {
                    main.post { loadingRewarded = false; loadFailed = true }
                    Log.i(TAG, "Video no cargó: ${adError.message}")
                }
            },
        )
    }

    fun rewardedReady(): Boolean = sdkReady && rewarded != null

    /**
     * Espera a que el video esté listo, sin dejar al jugador colgado: termina en
     * cuanto carga, en cuanto AdMob dice que no hay, o a los [MAX_WAIT_MS].
     */
    suspend fun awaitRewarded(): Boolean {
        var waited = 0L
        while (!rewardedReady() && !(loadFailed && !loadingRewarded) && waited < MAX_WAIT_MS) { delay(250); waited += 250 }
        return rewardedReady()
    }

    /**
     * Muestra el video con recompensa. La recompensa se entrega solo si AdMob
     * avisa que se vio completo; si no hay video, se devuelve UNAVAILABLE y el
     * juego la da gratis.
     */
    fun showRewarded(activity: Activity, placement: String, onResult: (RewardResult) -> Unit) {
        val ad = rewarded
        if (!sdkReady || ad == null) { loadRewarded(); Telemetry.rewarded(placement, "sin_video"); onResult(RewardResult.UNAVAILABLE); return }
        rewarded = null
        var earned = false
        var finished = false
        fun finish(r: RewardResult) {
            if (finished) return
            finished = true
            Telemetry.rewarded(placement, when (r) { RewardResult.EARNED -> "completo"; RewardResult.CLOSED_EARLY -> "cerrado"; RewardResult.UNAVAILABLE -> "sin_video" })
            onResult(r); loadRewarded()
        }
        ad.adEventCallback = object : RewardedAdEventCallback {
            override fun onAdDismissedFullScreenContent() {
                main.post { finish(if (earned) RewardResult.EARNED else RewardResult.CLOSED_EARLY) }
            }
            override fun onAdFailedToShowFullScreenContent(fullScreenContentError: FullScreenContentError) {
                main.post { finish(if (earned) RewardResult.EARNED else RewardResult.UNAVAILABLE) }
            }
        }
        runCatching {
            ad.show(activity) { _ -> main.post { earned = true } }
        }.onFailure { finish(RewardResult.UNAVAILABLE) }
    }
}
