package com.soccertips.predictx.admob

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import com.google.android.libraries.ads.mobile.sdk.common.AdRequest
import com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.common.PreloadCallback
import com.google.android.libraries.ads.mobile.sdk.common.PreloadConfiguration
import com.google.android.libraries.ads.mobile.sdk.common.ResponseInfo
import com.google.android.libraries.ads.mobile.sdk.rewarded.OnUserEarnedRewardListener
import com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAdEventCallback
import com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAdPreloader
import com.soccertips.predictx.R
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import timber.log.Timber

/**
 * Manages Rewarded ads via the GMA Next-Gen SDK [RewardedAdPreloader] with strict
 * main-thread callback dispatching, AdStateManager overlap protection, and UMP consent checks.
 */
@Singleton
class RewardedAdManager
@Inject
constructor(
    private val applicationContext: Context,
    private val adStateManager: AdStateManager,
) {
    companion object {
        private const val PRELOAD_ID = "rewarded_all_games"
        private const val BUFFER_SIZE = 1
    }

    private val adUnitId: String by lazy {
        applicationContext.getString(R.string.reward)
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private val isPreloadingStarted = AtomicBoolean(false)

    private val _isAdReady = MutableStateFlow(false)
    val isAdReady: StateFlow<Boolean> = _isAdReady.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private fun isMobileAdsInitialized(): Boolean =
        (applicationContext as? com.soccertips.predictx.App)?.isMobileAdsInitialized?.value == true

    private fun safeIsAdAvailable(): Boolean {
        if (!isMobileAdsInitialized()) return false
        return try {
            RewardedAdPreloader.isAdAvailable(PRELOAD_ID)
        } catch (e: IllegalStateException) {
            Timber.tag("RewardedAd").w("MobileAds not initialized when checking availability: ${e.message}")
            false
        } catch (e: Exception) {
            Timber.tag("RewardedAd").w(e, "Failed to check rewarded ad availability")
            false
        }
    }

    /**
     * Starts [RewardedAdPreloader] once after MobileAds initialization.
     * Subsequent calls are no-ops until [stopPreloading] is called.
     */
    fun loadAdIfNeeded(force: Boolean = false) {
        if (adStateManager.isSubscribed()) return
        if (!adStateManager.isSafeForFullScreenAds()) return

        if (!isMobileAdsInitialized()) {
            Timber.tag("RewardedAd").d("MobileAds not initialized yet; deferring preloader start")
            return
        }

        val unitId = adUnitId
        if (unitId.isBlank()) {
            Timber.tag("RewardedAd").w("Rewarded ad unit ID is blank; cannot start preloader")
            return
        }

        try {
            if (RewardedAdPreloader.getConfiguration(PRELOAD_ID) != null) {
                isPreloadingStarted.set(true)
                val available = safeIsAdAvailable()
                _isAdReady.value = available
                _isLoading.value = !available
                return
            }
        } catch (e: Exception) {
            Timber.tag("RewardedAd").w(e, "Failed to read RewardedAdPreloader configuration")
            return
        }
        if (!isPreloadingStarted.compareAndSet(false, true)) return

        _isLoading.value = true
        val preloadConfig = PreloadConfiguration(
            AdRequest.Builder(unitId).build(),
            BUFFER_SIZE
        )

        Timber.tag("RewardedAd").d("Starting RewardedAdPreloader (id=$PRELOAD_ID, buffer=$BUFFER_SIZE)")
        val started = try {
            RewardedAdPreloader.start(
                PRELOAD_ID,
                preloadConfig,
                object : PreloadCallback {
                    override fun onAdPreloaded(preloadId: String, responseInfo: ResponseInfo) {
                        Timber.tag("RewardedAd").d("Callback: onAdPreloaded ($preloadId)")
                        mainHandler.post {
                            _isLoading.value = false
                            _isAdReady.value = true
                        }
                    }

                    override fun onAdsExhausted(preloadId: String) {
                        Timber.tag("RewardedAd").d("Callback: onAdsExhausted ($preloadId)")
                        mainHandler.post {
                            _isAdReady.value = false
                            _isLoading.value = false
                        }
                    }

                    override fun onAdFailedToPreload(preloadId: String, adError: LoadAdError) {
                        Timber.tag("RewardedAd")
                            .e("Callback: onAdFailedToPreload ($preloadId) - ${adError.message} (code: ${adError.code})")
                        mainHandler.post {
                            val available = safeIsAdAvailable()
                            _isAdReady.value = available
                            _isLoading.value = false
                        }
                    }
                }
            )
        } catch (e: Exception) {
            Timber.tag("RewardedAd").e(e, "Failed to start RewardedAdPreloader")
            false
        }

        if (!started) {
            Timber.tag("RewardedAd").w("RewardedAdPreloader.start returned false")
            isPreloadingStarted.set(false)
            _isLoading.value = false
        }
    }

    fun stopPreloading() {
        try {
            if (isMobileAdsInitialized()) {
                RewardedAdPreloader.destroyAll()
            }
        } catch (e: Exception) {
            Timber.tag("RewardedAd").w(e, "Failed to destroy RewardedAdPreloader")
        } finally {
            isPreloadingStarted.set(false)
            _isAdReady.value = false
            _isLoading.value = false
        }
    }

    /**
     * Shows a preloaded rewarded ad only after explicit user opt-in.
     * Polls and shows within the same method scope per GMA Preloading guidelines.
     * All completion callbacks are guaranteed to run on the main thread.
     */
    fun showRewardedAd(
        activity: Activity,
        onRewardEarned: () -> Unit,
        onDismissedWithoutReward: () -> Unit = {},
        onAdUnavailable: () -> Unit = {},
    ) {
        if (adStateManager.isSubscribed()) {
            mainHandler.post(onRewardEarned)
            return
        }

        if (!adStateManager.isSafeForFullScreenAds() || !canShowAdsWithConsent(activity)) {
            Timber.tag("RewardedAd").w("Device blacklisted or consent unavailable; granting graceful unlock")
            mainHandler.post(onRewardEarned)
            return
        }

        if (activity.isFinishing || activity.isDestroyed) {
            Timber.tag("RewardedAd").w("Activity finishing/destroyed; cannot show rewarded ad")
            mainHandler.post(onAdUnavailable)
            return
        }

        if (adStateManager.isFullScreenAdShowing()) {
            Timber.tag("RewardedAd").w("Another full-screen ad is showing; skipping rewarded ad")
            mainHandler.post(onAdUnavailable)
            return
        }

        if (!isMobileAdsInitialized()) {
            Timber.tag("RewardedAd").d("MobileAds not initialized yet; rewarded ad unavailable")
            mainHandler.post(onAdUnavailable)
            return
        }

        if (!safeIsAdAvailable()) {
            Timber.tag("RewardedAd").d("No preloaded rewarded ad ready yet")
            loadAdIfNeeded()
            mainHandler.post(onAdUnavailable)
            return
        }

        // Poll and show within the same method scope (GMA Preloading requirement)
        val ad = try {
            RewardedAdPreloader.pollAd(PRELOAD_ID)
        } catch (e: Exception) {
            Timber.tag("RewardedAd").w(e, "RewardedAdPreloader.pollAd failed")
            null
        }
        _isAdReady.value = safeIsAdAvailable()

        if (ad == null) {
            Timber.tag("RewardedAd").d("RewardedAdPreloader.pollAd returned null")
            mainHandler.post(onAdUnavailable)
            return
        }

        val rewardGranted = AtomicBoolean(false)

        ad.adEventCallback = object : RewardedAdEventCallback {
            override fun onAdShowedFullScreenContent() {
                Timber.tag("RewardedAd").d("Rewarded ad showed full-screen content")
                adStateManager.setFullScreenAdShowing(true)
            }

            override fun onAdImpression() {
                Timber.tag("RewardedAd").d("Rewarded ad impression recorded")
            }

            override fun onAdClicked() {
                Timber.tag("RewardedAd").d("Rewarded ad clicked")
            }

            override fun onAdDismissedFullScreenContent() {
                Timber.tag("RewardedAd").d("Rewarded ad dismissed (rewardGranted=${rewardGranted.get()})")
                adStateManager.setFullScreenAdShowing(false)
                mainHandler.post {
                    _isAdReady.value = safeIsAdAvailable()
                    if (!rewardGranted.get()) {
                        onDismissedWithoutReward()
                    }
                }
            }

            override fun onAdFailedToShowFullScreenContent(fullScreenContentError: FullScreenContentError) {
                Timber.tag("RewardedAd")
                    .e("Rewarded ad failed to show: ${fullScreenContentError.message} (code: ${fullScreenContentError.code})")
                adStateManager.setFullScreenAdShowing(false)
                mainHandler.post {
                    _isAdReady.value = safeIsAdAvailable()
                    onAdUnavailable()
                }
            }
        }

        try {
            adStateManager.setFullScreenAdShowing(true)
            ad.show(
                activity,
                OnUserEarnedRewardListener { rewardItem ->
                    Timber.tag("RewardedAd")
                        .d("User earned reward: ${rewardItem.amount} ${rewardItem.type}")
                    if (rewardGranted.compareAndSet(false, true)) {
                        mainHandler.post(onRewardEarned)
                    }
                }
            )
        } catch (e: Exception) {
            Timber.tag("RewardedAd").e(e, "Exception showing rewarded ad")
            adStateManager.setFullScreenAdShowing(false)
            _isAdReady.value = safeIsAdAvailable()
            mainHandler.post(onAdUnavailable)
        }
    }
}
