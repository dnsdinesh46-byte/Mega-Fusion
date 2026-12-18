package com.example.game.manager

import android.app.Activity
import android.content.Context
import com.example.BuildConfig
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAd
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAdLoadCallback
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * AdManager: Manages Google Mobile Ads (AdMob) Banner, Interstitial, Rewarded Interstitial,
 * and Rewarded ads with automatic preloading, respectful interstitial cooldowns, and audio pausing.
 *
 * Uses Google official sample unit IDs in debug builds to protect against invalid traffic,
 * and Mega Fusion's production AdMob unit IDs in release builds.
 */
class AdManager(private val appContext: Context) {

    companion object {
        const val AD_REWARD_COINS = 49

        // Production AdMob Ad Unit IDs (Publisher ca-app-pub-6179042405075833)
        const val PROD_BANNER_UNIT_ID = "ca-app-pub-6179042405075833/5937957657"
        const val PROD_INTERSTITIAL_UNIT_ID = "ca-app-pub-6179042405075833/9815624926"
        const val PROD_REWARDED_INTERSTITIAL_UNIT_ID = "ca-app-pub-6179042405075833/8602589954"
        const val PROD_REWARDED_UNIT_ID = "ca-app-pub-6179042405075833/6826473857"

        // Google official sample Ad Unit IDs for Debug testing
        private const val TEST_BANNER_UNIT_ID = "ca-app-pub-3940256099942544/9214589741"
        private const val TEST_INTERSTITIAL_UNIT_ID = "ca-app-pub-3940256099942544/1033173712"
        private const val TEST_REWARDED_INTERSTITIAL_UNIT_ID = "ca-app-pub-3940256099942544/5354046379"
        private const val TEST_REWARDED_UNIT_ID = "ca-app-pub-3940256099942544/5224354917"

        private const val INTERSTITIAL_COOLDOWN_MS = 75_000L
        private const val MATCHES_PER_INTERSTITIAL = 2
    }

    val bannerAdUnitId: String
        get() = if (BuildConfig.DEBUG) TEST_BANNER_UNIT_ID else PROD_BANNER_UNIT_ID

    private val interstitialAdUnitId: String
        get() = if (BuildConfig.DEBUG) TEST_INTERSTITIAL_UNIT_ID else PROD_INTERSTITIAL_UNIT_ID

    private val rewardedInterstitialAdUnitId: String
        get() = if (BuildConfig.DEBUG) TEST_REWARDED_INTERSTITIAL_UNIT_ID else PROD_REWARDED_INTERSTITIAL_UNIT_ID

    private val rewardedAdUnitId: String
        get() = if (BuildConfig.DEBUG) TEST_REWARDED_UNIT_ID else PROD_REWARDED_UNIT_ID

    private var interstitialAd: InterstitialAd? = null
    private var rewardedAd: RewardedAd? = null
    private var rewardedInterstitialAd: RewardedInterstitialAd? = null

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var isLoadingInterstitial = false
    private var isLoadingRewarded = false
    private var isLoadingRewardedInterstitial = false
    private var isInitialized = false

    private var completedMatchesSinceLastInterstitial = 0
    private var lastInterstitialShownMs = 0L

    private var onPauseAudio: () -> Unit = {}
    private var onResumeAudio: () -> Unit = {}

    private val _isRewardedReady = MutableStateFlow(false)
    val isRewardedReady: StateFlow<Boolean> = _isRewardedReady.asStateFlow()

    private val _isRewardedInterstitialReady = MutableStateFlow(false)
    val isRewardedInterstitialReady: StateFlow<Boolean> = _isRewardedInterstitialReady.asStateFlow()

    private val _isInterstitialReady = MutableStateFlow(false)
    val isInterstitialReady: StateFlow<Boolean> = _isInterstitialReady.asStateFlow()

    private val _adsDisabled = MutableStateFlow(false)
    val adsDisabled: StateFlow<Boolean> = _adsDisabled.asStateFlow()

    private val _isSdkReady = MutableStateFlow(false)
    val isSdkReady: StateFlow<Boolean> = _isSdkReady.asStateFlow()

    fun setAdsDisabled(disabled: Boolean) {
        _adsDisabled.value = disabled
        if (disabled) {
            interstitialAd = null
            _isInterstitialReady.value = false
        }
    }

    fun initialize(
        onPauseAudio: () -> Unit,
        onResumeAudio: () -> Unit
    ) {
        this.onPauseAudio = onPauseAudio
        this.onResumeAudio = onResumeAudio
        if (isInitialized) return
        isInitialized = true
        ioScope.launch {
            try {
                MobileAds.initialize(appContext) {
                    mainScope.launch {
                        _isSdkReady.value = true
                        preloadInterstitial()
                        preloadRewarded()
                        preloadRewardedInterstitial()
                    }
                }
            } catch (_: Throwable) {
            }
        }
    }

    fun release() {
        ioScope.cancel()
        mainScope.cancel()
        interstitialAd = null
        rewardedAd = null
        rewardedInterstitialAd = null
    }

    fun recordMatchCompleted() {
        completedMatchesSinceLastInterstitial++
    }

    fun preloadInterstitial() {
        if (interstitialAd != null || isLoadingInterstitial) return
        isLoadingInterstitial = true
        try {
            InterstitialAd.load(
                appContext,
                interstitialAdUnitId,
                AdRequest.Builder().build(),
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        interstitialAd = ad
                        isLoadingInterstitial = false
                        _isInterstitialReady.value = true
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        interstitialAd = null
                        isLoadingInterstitial = false
                        _isInterstitialReady.value = false
                    }
                }
            )
        } catch (_: Throwable) {
            isLoadingInterstitial = false
        }
    }

    fun preloadRewarded() {
        if (rewardedAd != null || isLoadingRewarded) return
        isLoadingRewarded = true
        try {
            RewardedAd.load(
                appContext,
                rewardedAdUnitId,
                AdRequest.Builder().build(),
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        rewardedAd = ad
                        isLoadingRewarded = false
                        _isRewardedReady.value = true
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        rewardedAd = null
                        isLoadingRewarded = false
                        _isRewardedReady.value = false
                    }
                }
            )
        } catch (_: Throwable) {
            isLoadingRewarded = false
        }
    }

    fun preloadRewardedInterstitial() {
        if (rewardedInterstitialAd != null || isLoadingRewardedInterstitial) return
        isLoadingRewardedInterstitial = true
        try {
            RewardedInterstitialAd.load(
                appContext,
                rewardedInterstitialAdUnitId,
                AdRequest.Builder().build(),
                object : RewardedInterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedInterstitialAd) {
                        rewardedInterstitialAd = ad
                        isLoadingRewardedInterstitial = false
                        _isRewardedInterstitialReady.value = true
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        rewardedInterstitialAd = null
                        isLoadingRewardedInterstitial = false
                        _isRewardedInterstitialReady.value = false
                    }
                }
            )
        } catch (_: Throwable) {
            isLoadingRewardedInterstitial = false
        }
    }

    /**
     * Shows an Interstitial ad between matches when paced appropriately,
     * otherwise immediately continues via [onContinue].
     */
    fun showInterstitialIfReady(activity: Activity?, onContinue: () -> Unit) {
        if (_adsDisabled.value) {
            onContinue()
            return
        }
        val now = System.currentTimeMillis()
        val pacingReady = completedMatchesSinceLastInterstitial >= MATCHES_PER_INTERSTITIAL &&
            (now - lastInterstitialShownMs) >= INTERSTITIAL_COOLDOWN_MS

        val ad = interstitialAd
        if (activity == null || ad == null || !pacingReady) {
            if (ad == null) preloadInterstitial()
            onContinue()
            return
        }

        interstitialAd = null
        _isInterstitialReady.value = false
        completedMatchesSinceLastInterstitial = 0
        lastInterstitialShownMs = now

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                onPauseAudio()
            }

            override fun onAdDismissedFullScreenContent() {
                onResumeAudio()
                preloadInterstitial()
                onContinue()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                onResumeAudio()
                preloadInterstitial()
                onContinue()
            }
        }

        try {
            ad.show(activity)
        } catch (_: Throwable) {
            onResumeAudio()
            preloadInterstitial()
            onContinue()
        }
    }

    /**
     * Shows a Rewarded or Rewarded Interstitial ad to grant +49 coins.
     */
    fun showRewardedOrInterstitial(
        activity: Activity?,
        preferRewardedInterstitial: Boolean = false,
        onRewardEarned: (Int) -> Unit,
        onUnavailable: () -> Unit
    ) {
        if (activity == null) {
            onUnavailable()
            return
        }

        if (preferRewardedInterstitial && rewardedInterstitialAd != null) {
            showRewardedInterstitialInternal(activity, onRewardEarned, onUnavailable)
            return
        }
        if (!preferRewardedInterstitial && rewardedAd != null) {
            showRewardedInternal(activity, onRewardEarned, onUnavailable)
            return
        }

        // Cross-fallback to whichever rewarded format is currently cached
        when {
            rewardedAd != null -> showRewardedInternal(activity, onRewardEarned, onUnavailable)
            rewardedInterstitialAd != null -> showRewardedInterstitialInternal(activity, onRewardEarned, onUnavailable)
            else -> {
                preloadRewarded()
                preloadRewardedInterstitial()
                onUnavailable()
            }
        }
    }

    private fun showRewardedInternal(
        activity: Activity,
        onRewardEarned: (Int) -> Unit,
        onUnavailable: () -> Unit
    ) {
        val ad = rewardedAd ?: run {
            preloadRewarded()
            onUnavailable()
            return
        }
        rewardedAd = null
        _isRewardedReady.value = false

        var earnedCoins = 0
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                onPauseAudio()
            }

            override fun onAdDismissedFullScreenContent() {
                onResumeAudio()
                preloadRewarded()
                if (earnedCoins > 0) {
                    onRewardEarned(earnedCoins)
                }
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                onResumeAudio()
                preloadRewarded()
                onUnavailable()
            }
        }

        try {
            ad.show(activity) { rewardItem ->
                earnedCoins = if (BuildConfig.DEBUG) {
                    AD_REWARD_COINS
                } else {
                    rewardItem.amount.takeIf { it > 0 } ?: AD_REWARD_COINS
                }
            }
        } catch (_: Throwable) {
            onResumeAudio()
            preloadRewarded()
            onUnavailable()
        }
    }

    private fun showRewardedInterstitialInternal(
        activity: Activity,
        onRewardEarned: (Int) -> Unit,
        onUnavailable: () -> Unit
    ) {
        val ad = rewardedInterstitialAd ?: run {
            preloadRewardedInterstitial()
            onUnavailable()
            return
        }
        rewardedInterstitialAd = null
        _isRewardedInterstitialReady.value = false

        var earnedCoins = 0
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                onPauseAudio()
            }

            override fun onAdDismissedFullScreenContent() {
                onResumeAudio()
                preloadRewardedInterstitial()
                if (earnedCoins > 0) {
                    onRewardEarned(earnedCoins)
                }
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                onResumeAudio()
                preloadRewardedInterstitial()
                onUnavailable()
            }
        }

        try {
            ad.show(activity) { rewardItem ->
                earnedCoins = if (BuildConfig.DEBUG) {
                    AD_REWARD_COINS
                } else {
                    rewardItem.amount.takeIf { it > 0 } ?: AD_REWARD_COINS
                }
            }
        } catch (_: Throwable) {
            onResumeAudio()
            preloadRewardedInterstitial()
            onUnavailable()
        }
    }
}
