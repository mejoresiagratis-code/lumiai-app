package com.mejoresiagratis.lumiai.ads

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import com.mejoresiagratis.lumiai.BuildConfig
import com.mejoresiagratis.lumiai.core.torch.TorchController
import com.mejoresiagratis.lumiai.monetization.Entitlements
import com.mejoresiagratis.lumiai.monetization.MonetizationStore
import com.mejoresiagratis.lumiai.monetization.REWARDED_BATCH
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/** Estado de la tanda de vídeos recompensados que ve la UI. */
sealed interface BatchState {
    data object Idle : BatchState
    /** Mostrando o cargando el vídeo [n] de [REWARDED_BATCH]. */
    data class Playing(val n: Int) : BatchState
    data object Unlocked : BatchState
    /** No había anuncio disponible; el progreso ya visto se conserva. */
    data object Unavailable : BatchState
}

/**
 * Todo lo de AdMob en un sitio (plan §4):
 * - UMP antes de pedir nada; "Opciones de privacidad" cuando la normativa lo exige.
 * - Intersticial solo en pausas naturales, máximo 1 cada 3 min y nunca en la primera sesión.
 * - Tanda de 3 recompensados con un toque, precargando el siguiente mientras se ve el actual.
 * - Con Pro para siempre no se pide ni se muestra ningún anuncio.
 */
@Singleton
class AdsManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val entitlements: Entitlements,
    private val store: MonetizationStore,
    private val diag: TorchController,
) {
    /** Registro de diagnóstico compartido (se ve y se copia en el laboratorio). */
    private fun note(text: String) = diag.note("Anuncios: $text")

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val consent: ConsentInformation = UserMessagingPlatform.getConsentInformation(context)

    private val _ready = MutableStateFlow(false)
    /** AdMob inicializado con consentimiento válido: ya se pueden pedir anuncios. */
    val ready: StateFlow<Boolean> = _ready.asStateFlow()

    private val _privacyOptions = MutableStateFlow(false)
    val privacyOptionsRequired: StateFlow<Boolean> = _privacyOptions.asStateFlow()

    private val _batch = MutableStateFlow<BatchState>(BatchState.Idle)
    val batch: StateFlow<BatchState> = _batch.asStateFlow()

    private var initStarted = false
    private var interstitial: InterstitialAd? = null
    private var interstitialLoading = false
    private var lastInterstitialAt = 0L
    private var rewarded: RewardedAd? = null
    private var rewardedLoading = false
    private var onRewardedLoaded: (() -> Unit)? = null

    /** Llamar desde la actividad al arrancar: pide/actualiza el consentimiento y, si se puede, inicia AdMob. */
    fun gatherConsent(activity: Activity) {
        consent.requestConsentInfoUpdate(
            activity,
            ConsentRequestParameters.Builder().build(),
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { afterConsent() }
            },
            { afterConsent() },
        )
        // Si ya había consentimiento de otra sesión, no esperar a la red.
        if (consent.canRequestAds()) afterConsent()
    }

    fun showPrivacyOptions(activity: Activity) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { afterConsent() }
    }

    private fun afterConsent() {
        _privacyOptions.value =
            consent.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
        note("consentimiento ${consent.consentStatus}, puede pedir=${consent.canRequestAds()}, opciones privacidad=${_privacyOptions.value}")
        if (!consent.canRequestAds() || initStarted) return
        initStarted = true
        scope.launch {
            // Con Pro para siempre no se inicializa AdMob: cero peticiones.
            if (!entitlements.state.value.showAds) { note("Pro para siempre: AdMob no se inicia"); return@launch }
            MobileAds.initialize(context) {
                note("AdMob iniciado")
                _ready.value = true
                preloadInterstitial()
                preloadRewarded()
            }
        }
    }

    /** Foto del estado de anuncios para la prueba guiada del laboratorio. */
    fun diagnostics(): String =
        "consentimiento=${consent.consentStatus} puedePedir=${consent.canRequestAds()} admob=${_ready.value} " +
            "intersticialCargado=${interstitial != null} recompensadoCargado=${rewarded != null} " +
            "bannerId=${BuildConfig.ADMOB_BANNER.isNotEmpty()} intersticialId=${BuildConfig.ADMOB_INTERSTITIAL.isNotEmpty()}"

    val rewardedLoaded: Boolean get() = rewarded != null
    val interstitialLoaded: Boolean get() = interstitial != null

    private fun canRequest() = _ready.value && consent.canRequestAds() && entitlements.state.value.showAds

    // ---------- Intersticial ----------

    private fun preloadInterstitial() {
        if (!canRequest() || BuildConfig.ADMOB_INTERSTITIAL.isEmpty() || interstitial != null || interstitialLoading) return
        interstitialLoading = true
        InterstitialAd.load(context, BuildConfig.ADMOB_INTERSTITIAL, AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) { interstitial = ad; interstitialLoading = false; note("intersticial cargado") }
                override fun onAdFailedToLoad(error: LoadAdError) { interstitialLoading = false; note("intersticial sin cargar (${error.code}) ${error.message}") }
            })
    }

    /** Pausa natural (volver de un modo Pro o de Ajustes). Respeta frecuencia y primera sesión. */
    fun maybeShowInterstitial(activity: Activity) {
        scope.launch {
            val now = System.currentTimeMillis()
            val firstSession = store.prefs.first().launches <= 1
            val ad = interstitial
            if (!canRequest() || firstSession || now - lastInterstitialAt < INTERSTITIAL_GAP_MS || ad == null) {
                note(
                    "intersticial no mostrado: " + when {
                        !canRequest() -> "sin permiso/AdMob o con Pro"
                        firstSession -> "primera sesión"
                        now - lastInterstitialAt < INTERSTITIAL_GAP_MS -> "menos de 3 min desde el último"
                        else -> "no cargado"
                    }
                )
                preloadInterstitial()
                return@launch
            }
            interstitial = null
            lastInterstitialAt = now
            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() = preloadInterstitial()
                override fun onAdFailedToShowFullScreenContent(error: AdError) = preloadInterstitial()
            }
            note("intersticial mostrado")
            ad.show(activity)
        }
    }

    // ---------- Tanda de recompensados ----------

    private fun preloadRewarded() {
        if (!canRequest() || rewarded != null || rewardedLoading) return
        rewardedLoading = true
        RewardedAd.load(context, BuildConfig.ADMOB_REWARDED, AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    note("recompensado cargado")
                    rewarded = ad
                    rewardedLoading = false
                    onRewardedLoaded?.invoke()
                }
                override fun onAdFailedToLoad(error: LoadAdError) {
                    note("recompensado sin cargar (${error.code}) ${error.message}")
                    rewardedLoading = false
                    onRewardedLoaded?.invoke()
                }
            })
    }

    /**
     * Un toque: reproduce los vídeos que falten de la tanda, uno tras otro. Cada vídeo completado se
     * guarda; si se corta a mitad, el progreso se conserva 30 min. Al completar la tanda: 5 min de Pro.
     */
    fun startBatch(activity: Activity) {
        if (_batch.value is BatchState.Playing) return
        if (!_ready.value) {
            _batch.value = BatchState.Unavailable
            return
        }
        playNext(activity)
    }

    fun clearBatchState() { if (_batch.value !is BatchState.Playing) _batch.value = BatchState.Idle }

    private fun playNext(activity: Activity) {
        val n = entitlements.state.value.batchDone + 1
        _batch.value = BatchState.Playing(n.coerceAtMost(REWARDED_BATCH))
        note("tanda: vídeo $n de $REWARDED_BATCH")
        val ad = rewarded
        if (ad == null) {
            if (!rewardedLoading) preloadRewarded()
            if (!rewardedLoading) { _batch.value = BatchState.Unavailable; return }
            onRewardedLoaded = {
                onRewardedLoaded = null
                if (rewarded != null) playNext(activity) else _batch.value = BatchState.Unavailable
            }
            return
        }
        rewarded = null
        var earned = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() = preloadRewarded() // precarga del siguiente
            override fun onAdDismissedFullScreenContent() {
                if (!earned) { note("tanda: vídeo cerrado sin recompensa"); _batch.value = BatchState.Idle; return }
                scope.launch {
                    val unlocked = store.addRewardedView(System.currentTimeMillis())
                    if (unlocked) { note("tanda completa: 5 min de Pro"); _batch.value = BatchState.Unlocked } else playNext(activity)
                }
            }
            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                note("recompensado no se pudo mostrar (${error.code}) ${error.message}")
                _batch.value = BatchState.Unavailable
            }
        }
        ad.show(activity) { earned = true }
    }

    private companion object {
        const val INTERSTITIAL_GAP_MS = 3 * 60_000L
    }
}
