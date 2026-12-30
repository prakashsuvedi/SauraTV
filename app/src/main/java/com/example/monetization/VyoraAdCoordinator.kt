package com.example.monetization

import android.app.Activity
import android.content.Context
import android.util.Log
import com.example.util.DeviceEnvironment
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

class VyoraAdCoordinator(
    context: Context,
    private val unitConfig: AdUnitConfiguration = AdUnitConfiguration.resolve(),
    private val isEmulatorEnvironment: Boolean = DeviceEnvironment.isEmulator()
) {
    private val appContext = context.applicationContext
    private val initScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val isMobileAdsInitStarted = AtomicBoolean(false)

    private val _runtimeState = MutableStateFlow(
        MonetizationRuntimeState(isUsingTestUnits = unitConfig.isUsingTestUnits)
    )
    val runtimeState: StateFlow<MonetizationRuntimeState> = _runtimeState.asStateFlow()

    private val _nativeAds = MutableStateFlow<List<NativeAd>>(emptyList())
    val nativeAds: StateFlow<List<NativeAd>> = _nativeAds.asStateFlow()

    private var interstitialAd: InterstitialAd? = null
    private var isLoadingInterstitial = false

    private var rewardedAd: RewardedAd? = null
    private var isLoadingRewarded = false

    private var isLoadingNative = false

    fun gatherConsentAndInitialize(activity: Activity) {
        if (isEmulatorEnvironment || (!com.example.BuildConfig.DEBUG && unitConfig.isUsingTestUnits)) {
            _runtimeState.update {
                it.copy(
                    consentStatus = ConsentFlowStatus.NOT_REQUIRED,
                    isPrivacyOptionsRequired = false,
                    canRequestAds = false,
                    isMobileAdsInitialized = false
                )
            }
            return
        }
        try {
            val consentInformation = UserMessagingPlatform.getConsentInformation(appContext)
            val params = ConsentRequestParameters.Builder()
                .setTagForUnderAgeOfConsent(false)
                .build()

            consentInformation.requestConsentInfoUpdate(
                activity,
                params,
                {
                    if (activity.isFinishing || activity.isDestroyed) return@requestConsentInfoUpdate
                    runCatching {
                        UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { loadAndShowError ->
                            if (loadAndShowError != null) {
                                Log.w(TAG, "UMP consent form warning: ${loadAndShowError.message}")
                            }
                            syncConsentState(consentInformation)
                            if (consentInformation.canRequestAds()) {
                                initializeMobileAdsIfNeeded()
                            }
                        }
                    }.onFailure { err ->
                        Log.w(TAG, "UMP consent presentation skipped: ${err.message}")
                    }
                },
                { requestConsentError ->
                    Log.w(TAG, "UMP consent update failed: ${requestConsentError.message}")
                    syncConsentState(consentInformation, hadError = true)
                    if (consentInformation.canRequestAds()) {
                        initializeMobileAdsIfNeeded()
                    }
                }
            )

            if (consentInformation.canRequestAds()) {
                syncConsentState(consentInformation)
                initializeMobileAdsIfNeeded()
            }
        } catch (t: Throwable) {
            Log.w(TAG, "UMP consent unavailable in current environment: ${t.message}")
            _runtimeState.update {
                it.copy(
                    consentStatus = ConsentFlowStatus.ERROR,
                    canRequestAds = false
                )
            }
        }
    }

    fun showPrivacyOptionsForm(activity: Activity, onDismissed: (String?) -> Unit = {}) {
        if (isEmulatorEnvironment) {
            onDismissed(null)
            return
        }
        try {
            UserMessagingPlatform.showPrivacyOptionsForm(activity) { formError ->
                val consentInfo = runCatching {
                    UserMessagingPlatform.getConsentInformation(appContext)
                }.getOrNull()
                if (consentInfo != null) {
                    syncConsentState(consentInfo)
                    if (consentInfo.canRequestAds()) {
                        initializeMobileAdsIfNeeded()
                    }
                }
                onDismissed(formError?.message)
            }
        } catch (t: Throwable) {
            onDismissed(t.localizedMessage)
        }
    }

    private fun syncConsentState(
        consentInfo: ConsentInformation,
        hadError: Boolean = false
    ) {
        val status = when {
            hadError && !consentInfo.canRequestAds() -> ConsentFlowStatus.ERROR
            consentInfo.consentStatus == ConsentInformation.ConsentStatus.OBTAINED -> ConsentFlowStatus.OBTAINED
            consentInfo.consentStatus == ConsentInformation.ConsentStatus.NOT_REQUIRED -> ConsentFlowStatus.NOT_REQUIRED
            consentInfo.consentStatus == ConsentInformation.ConsentStatus.REQUIRED -> ConsentFlowStatus.REQUIRED
            else -> ConsentFlowStatus.UNKNOWN
        }
        val privacyRequired =
            consentInfo.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
        _runtimeState.update {
            it.copy(
                consentStatus = status,
                isPrivacyOptionsRequired = privacyRequired,
                canRequestAds = consentInfo.canRequestAds()
            )
        }
    }

    fun initializeMobileAdsIfNeeded() {
        if (isEmulatorEnvironment) return
        if (!isMobileAdsInitStarted.compareAndSet(false, true)) return
        initScope.launch {
            try {
                val requestConfig = RequestConfiguration.Builder()
                    .setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_PG)
                    .build()
                MobileAds.setRequestConfiguration(requestConfig)
                MobileAds.initialize(appContext) {
                    _runtimeState.update {
                        it.copy(isMobileAdsInitialized = true, canRequestAds = true)
                    }
                    initScope.launch(Dispatchers.Main) {
                        preloadAllFormats()
                    }
                }
            } catch (t: Throwable) {
                isMobileAdsInitStarted.set(false)
                Log.w(TAG, "MobileAds initialization skipped: ${t.message}")
            }
        }
    }

    fun preloadAllFormats() {
        if (isEmulatorEnvironment || !_runtimeState.value.canRequestAds) return
        preloadNativeAd()
        preloadInterstitial()
        preloadRewarded()
    }

    fun preloadNativeAd() {
        if (isEmulatorEnvironment || !_runtimeState.value.canRequestAds || isLoadingNative) return
        if (_nativeAds.value.size >= MAX_NATIVE_POOL) return

        isLoadingNative = true
        try {
            val adLoader = AdLoader.Builder(appContext, unitConfig.nativeUnitId)
                .forNativeAd { nativeAd ->
                    isLoadingNative = false
                    _nativeAds.update { current ->
                        (current + nativeAd).takeLast(MAX_NATIVE_POOL)
                    }
                    _runtimeState.update { it.copy(isNativeAdReady = true) }
                }
                .withAdListener(object : AdListener() {
                    override fun onAdFailedToLoad(error: LoadAdError) {
                        isLoadingNative = false
                        Log.d(TAG, "Native ad load failed: ${error.message}")
                    }
                })
                .withNativeAdOptions(
                    NativeAdOptions.Builder()
                        .setAdChoicesPlacement(NativeAdOptions.ADCHOICES_TOP_RIGHT)
                        .build()
                )
                .build()

            adLoader.loadAd(AdRequest.Builder().build())
        } catch (t: Throwable) {
            isLoadingNative = false
            Log.w(TAG, "Native ad load exception: ${t.message}")
        }
    }

    fun preloadInterstitial() {
        if (isEmulatorEnvironment || !_runtimeState.value.canRequestAds || isLoadingInterstitial || interstitialAd != null) return
        isLoadingInterstitial = true
        try {
            InterstitialAd.load(
                appContext,
                unitConfig.interstitialUnitId,
                AdRequest.Builder().build(),
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        isLoadingInterstitial = false
                        interstitialAd = ad
                        _runtimeState.update { it.copy(isInterstitialReady = true) }
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        isLoadingInterstitial = false
                        interstitialAd = null
                        _runtimeState.update { it.copy(isInterstitialReady = false) }
                        Log.d(TAG, "Interstitial load failed: ${error.message}")
                    }
                }
            )
        } catch (t: Throwable) {
            isLoadingInterstitial = false
            Log.w(TAG, "Interstitial load exception: ${t.message}")
        }
    }

    fun preloadRewarded() {
        if (isEmulatorEnvironment || !_runtimeState.value.canRequestAds || isLoadingRewarded || rewardedAd != null) return
        isLoadingRewarded = true
        try {
            RewardedAd.load(
                appContext,
                unitConfig.rewardedUnitId,
                AdRequest.Builder().build(),
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        isLoadingRewarded = false
                        rewardedAd = ad
                        _runtimeState.update { it.copy(isRewardedReady = true) }
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        isLoadingRewarded = false
                        rewardedAd = null
                        _runtimeState.update { it.copy(isRewardedReady = false) }
                        Log.d(TAG, "Rewarded ad load failed: ${error.message}")
                    }
                }
            )
        } catch (t: Throwable) {
            isLoadingRewarded = false
            Log.w(TAG, "Rewarded ad load exception: ${t.message}")
        }
    }

    fun showVodPreRollInterstitial(
        activity: Activity,
        onShown: () -> Unit,
        onComplete: () -> Unit
    ) {
        val ad = interstitialAd
        if (ad == null) {
            if (!isEmulatorEnvironment) preloadInterstitial()
            onComplete()
            return
        }
        interstitialAd = null
        _runtimeState.update { it.copy(isInterstitialReady = false) }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                onShown()
            }

            override fun onAdDismissedFullScreenContent() {
                preloadInterstitial()
                onComplete()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                preloadInterstitial()
                onComplete()
            }
        }
        try {
            ad.show(activity)
        } catch (t: Throwable) {
            Log.w(TAG, "Failed to show interstitial: ${t.message}")
            onComplete()
        }
    }

    fun showRewardedAdFreePass(
        activity: Activity,
        onRewardEarned: () -> Unit,
        onFinished: (rewardEarned: Boolean) -> Unit
    ) {
        val ad = rewardedAd
        if (ad == null) {
            if (isEmulatorEnvironment) {
                _runtimeState.update {
                    it.copy(lastAdNotice = "Rewarded video ads are paused on emulator builds.")
                }
            } else {
                preloadRewarded()
                _runtimeState.update {
                    it.copy(lastAdNotice = "Rewarded video is warming up. Please try again in a moment.")
                }
            }
            onFinished(false)
            return
        }
        rewardedAd = null
        _runtimeState.update { it.copy(isRewardedReady = false) }
        var earned = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                preloadRewarded()
                onFinished(earned)
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                preloadRewarded()
                onFinished(false)
            }
        }
        try {
            ad.show(activity) {
                earned = true
                onRewardEarned()
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Failed to show rewarded ad: ${t.message}")
            onFinished(false)
        }
    }

    fun clearNotice() {
        _runtimeState.update { it.copy(lastAdNotice = null) }
    }

    fun destroy() {
        initScope.cancel()
        _nativeAds.value.forEach { runCatching { it.destroy() } }
        _nativeAds.value = emptyList()
        interstitialAd = null
        rewardedAd = null
    }

    companion object {
        private const val TAG = "VyoraAdCoordinator"
        private const val MAX_NATIVE_POOL = 2
    }
}
