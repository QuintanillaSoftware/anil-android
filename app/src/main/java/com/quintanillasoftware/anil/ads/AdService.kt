package com.quintanillasoftware.anil.ads

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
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

/**
 * Único punto de contacto con AdMob (GMA Next-Gen SDK, el mismo de Constelia)
 * y con el aviso de consentimiento (UMP). Añil solo usa VIDEOS CON RECOMPENSA,
 * y solo cuando el jugador los pide: "Mira un video" (recompensa de estrellas)
 * o "▶ Pista" (una pista más, cuando ya usó las gratis del nivel).
 * Nunca aparece un anuncio sin que el jugador lo pida.
 *
 *  - El SDK no se inicia hasta que el jugador alcanza su primera recompensa
 *    o se le acaban las pistas gratis de un nivel.
 *  - Sin internet simplemente no hay video (la recompensa espera).
 *  - Los callbacks del SDK pueden llegar en otro hilo: todo pasa al hilo principal.
 */
class AdService(context: Context) {

    companion object {
        private const val TAG = "AdService"
        // ====== IDs DE PRUEBA DE GOOGLE ======
        // Antes de publicar en Play, reemplázalos por los de la cuenta de AdMob
        // (y también el de AndroidManifest.xml). Con estos se ven videos de
        // prueba de Google y no se cobra nada.
        const val APP_ID = "ca-app-pub-3940256099942544~3347511713"
        const val REWARDED_ID = "ca-app-pub-3940256099942544/5224354917"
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
        RewardedAd.load(
            AdRequest.Builder(REWARDED_ID).build(),
            object : AdLoadCallback<RewardedAd> {
                override fun onAdLoaded(ad: RewardedAd) {
                    main.post { rewarded = ad; loadingRewarded = false }
                }
                override fun onAdFailedToLoad(adError: LoadAdError) {
                    main.post { loadingRewarded = false }
                    Log.i(TAG, "Video no cargó: ${adError.message}")
                }
            },
        )
    }

    fun rewardedReady(): Boolean = sdkReady && rewarded != null

    /**
     * Muestra el video con recompensa. La recompensa se entrega solo si AdMob
     * avisa que se vio completo.
     */
    fun showRewarded(activity: Activity, onResult: (RewardResult) -> Unit) {
        val ad = rewarded
        if (!sdkReady || ad == null) { loadRewarded(); onResult(RewardResult.UNAVAILABLE); return }
        rewarded = null
        var earned = false
        var finished = false
        fun finish(r: RewardResult) { if (!finished) { finished = true; onResult(r); loadRewarded() } }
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
