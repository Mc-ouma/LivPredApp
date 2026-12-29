package com.soccertips.predictx.admob

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import com.google.android.libraries.ads.mobile.sdk.common.AdRequest
import com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.common.PreloadCallback
import com.google.android.libraries.ads.mobile.sdk.common.PreloadConfiguration
import com.google.android.libraries.ads.mobile.sdk.common.ResponseInfo
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAdEventCallback
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAdPreloader
import com.soccertips.predictx.R
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import timber.log.Timber

@EntryPoint
@InstallIn(SingletonComponent::class)
interface AdManagerEntryPoint {
    fun interstitialAdManager(): InterstitialAdManager
    fun rewardedAdManager(): RewardedAdManager
    fun adStateManager(): AdStateManager
}

/**
 * Manages Interstitial ads via the GMA Next-Gen SDK [InterstitialAdPreloader].
 * Automatic caching, retries, and replenishment are handled by the SDK.
 */
@Singleton
class InterstitialAdManager
@Inject
constructor(
    private val applicationContext: Context,
    private val adStateManager: AdStateManager
) {
    companion object {
        private const val PRELOAD_ID = "interstitial_main"
        private const val BUFFER_SIZE = 2
    }

    private val adUnitId: String by lazy {
        applicationContext.getString(R.string.interstitial_id)
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private val isPreloadingStarted = AtomicBoolean(false)

    private val _isAdReady = MutableStateFlow(false)
    val isAdReady: StateFlow<Boolean> = _isAdReady.asStateFlow()

    private var currentActivityContext: Activity? = null

    private fun isMobileAdsInitialized(): Boolean =
        (applicationContext as? com.soccertips.predictx.App)?.isMobileAdsInitialized?.value == true

    private fun safeIsAdAvailable(): Boolean {
        if (!isMobileAdsInitialized()) return false
        return try {
            InterstitialAdPreloader.isAdAvailable(PRELOAD_ID)
        } catch (e: IllegalStateException) {
            Timber.tag("InterstitialAd").w("MobileAds not initialized when checking availability: ${e.message}")
            false
        } catch (e: Exception) {
            Timber.tag("InterstitialAd").w(e, "Failed to check interstitial ad availability")
            false
        }
    }

    fun setActivityContext(activity: Activity?) {
        val previous = currentActivityContext
        currentActivityContext = activity

        if (activity != null && activity != previous) {
            loadAdIfNeeded()
        }
    }

    fun loadAdIfNeeded() {
        startPreloadingIfNeeded()
    }

    fun forceLoadAd() {
        startPreloadingIfNeeded()
    }

    /**
     * Starts [InterstitialAdPreloader] once after MobileAds initialization.
     * Subsequent calls are no-ops until [stopPreloading] is called.
     */
    private fun startPreloadingIfNeeded() {
        if (adStateManager.isSubscribed()) return
        if (!adStateManager.isSafeForFullScreenAds()) return

        if (!isMobileAdsInitialized()) {
            Timber.tag("InterstitialAd").d("MobileAds not initialized yet; deferring preloader start")
            return
        }

        val unitId = adUnitId
        if (unitId.isBlank()) {
            Timber.tag("InterstitialAd").w("Interstitial ad unit ID is blank; cannot start preloader")
            return
        }

        try {
            if (InterstitialAdPreloader.getConfiguration(PRELOAD_ID) != null) {
                isPreloadingStarted.set(true)
                _isAdReady.value = safeIsAdAvailable()
                return
            }
        } catch (e: Exception) {
            Timber.tag("InterstitialAd").w(e, "Failed to read InterstitialAdPreloader configuration")
            return
        }
        if (!isPreloadingStarted.compareAndSet(false, true)) return

        val preloadConfig = PreloadConfiguration(
            AdRequest.Builder(unitId).build(),
            BUFFER_SIZE
        )

        Timber.tag("InterstitialAd").d("Starting InterstitialAdPreloader (id=$PRELOAD_ID, buffer=$BUFFER_SIZE)")
        val started = try {
            InterstitialAdPreloader.start(
                PRELOAD_ID,
                preloadConfig,
                object : PreloadCallback {
                    override fun onAdPreloaded(preloadId: String, responseInfo: ResponseInfo) {
                        Timber.tag("InterstitialAd").d("Callback: onAdPreloaded ($preloadId)")
                        mainHandler.post { _isAdReady.value = true }
                    }

                    override fun onAdsExhausted(preloadId: String) {
                        Timber.tag("InterstitialAd").d("Callback: onAdsExhausted ($preloadId)")
                        mainHandler.post { _isAdReady.value = false }
                    }

                    override fun onAdFailedToPreload(preloadId: String, adError: LoadAdError) {
                        Timber.tag("InterstitialAd")
                            .e("Callback: onAdFailedToPreload ($preloadId) - ${adError.message} (code: ${adError.code})")
                        mainHandler.post {
                            _isAdReady.value = safeIsAdAvailable()
                        }
                    }
                }
            )
        } catch (e: Exception) {
            Timber.tag("InterstitialAd").e(e, "Failed to start InterstitialAdPreloader")
            false
        }

        if (!started) {
            Timber.tag("InterstitialAd").w("InterstitialAdPreloader.start returned false")
            isPreloadingStarted.set(false)
        }
    }

    fun stopPreloading() {
        try {
            if (isMobileAdsInitialized()) {
                InterstitialAdPreloader.destroyAll()
            }
        } catch (e: Exception) {
            Timber.tag("InterstitialAd").w(e, "Failed to destroy InterstitialAdPreloader")
        } finally {
            isPreloadingStarted.set(false)
            _isAdReady.value = false
        }
    }

    private fun runWhenActivityResumed(activity: Activity, action: () -> Unit) {
        mainHandler.post {
            if (activity.isFinishing || activity.isDestroyed) {
                Timber.tag("InterstitialAd").w("runWhenActivityResumed: Activity is finishing or destroyed, dropping callback")
                return@post
            }
            if (activity !is LifecycleOwner) {
                action()
                return@post
            }

            val lifecycle = activity.lifecycle
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                action()
            } else {
                var executed = false
                val observer = object : DefaultLifecycleObserver {
                    override fun onResume(owner: LifecycleOwner) {
                        owner.lifecycle.removeObserver(this)
                        if (!executed) {
                            executed = true
                            action()
                        }
                    }
                }
                lifecycle.addObserver(observer)

                // Safety watchdog fallback (300ms) in case onResume was already processed
                mainHandler.postDelayed({
                    if (!executed) {
                        executed = true
                        lifecycle.removeObserver(observer)
                        if (!activity.isFinishing && !activity.isDestroyed) {
                            action()
                        }
                    }
                }, 300L)
            }
        }
    }

    fun showInterstitialAdWithCallback(
        activity: Activity,
        onAdDismissed: () -> Unit
    ) {
        if (adStateManager.isSubscribed()) {
            onAdDismissed()
            return
        }

        if (!adStateManager.isSafeForFullScreenAds()) {
            onAdDismissed()
            return
        }

        if (activity.isFinishing || activity.isDestroyed) {
            onAdDismissed()
            return
        }

        if (!canShowAdsWithConsent(activity)) {
            onAdDismissed()
            return
        }

        if (adStateManager.isFullScreenAdShowing()) {
            onAdDismissed()
            return
        }

        if (!isMobileAdsInitialized()) {
            Timber.tag("InterstitialAd").d("showInterstitialAdWithCallback: MobileAds not initialized yet, skipping ad")
            onAdDismissed()
            return
        }

        if (!safeIsAdAvailable()) {
            startPreloadingIfNeeded()
            onAdDismissed()
            return
        }

        // Poll and show within the same method scope (GMA Preloading requirement)
        val ad = try {
            InterstitialAdPreloader.pollAd(PRELOAD_ID)
        } catch (e: Exception) {
            Timber.tag("InterstitialAd").w(e, "showInterstitialAdWithCallback: pollAd failed")
            null
        }
        _isAdReady.value = safeIsAdAvailable()

        if (ad == null) {
            onAdDismissed()
            return
        }

        try {
            ad.adEventCallback = object : InterstitialAdEventCallback {
                override fun onAdShowedFullScreenContent() {
                    Timber.tag("InterstitialAd").d("Callback: onAdShowedFullScreenContent")
                    adStateManager.setFullScreenAdShowing(true)
                }

                override fun onAdDismissedFullScreenContent() {
                    Timber.tag("InterstitialAd").d("Callback: onAdDismissedFullScreenContent")
                    adStateManager.setFullScreenAdShowing(false)
                    mainHandler.post {
                        _isAdReady.value = safeIsAdAvailable()
                    }
                    runWhenActivityResumed(activity) {
                        onAdDismissed()
                    }
                }

                override fun onAdFailedToShowFullScreenContent(fullScreenContentError: FullScreenContentError) {
                    Timber.tag("InterstitialAd")
                        .e("Callback: onAdFailedToShowFullScreenContent - ${fullScreenContentError.message} (code: ${fullScreenContentError.code})")
                    adStateManager.setFullScreenAdShowing(false)
                    mainHandler.post {
                        _isAdReady.value = safeIsAdAvailable()
                    }
                    runWhenActivityResumed(activity) {
                        onAdDismissed()
                    }
                }

                override fun onAdImpression() {
                    Timber.tag("InterstitialAd").d("Callback: onAdImpression")
                }

                override fun onAdClicked() {
                    Timber.tag("InterstitialAd").d("Callback: onAdClicked")
                }
            }

            adStateManager.setFullScreenAdShowing(true)
            ad.show(activity)
        } catch (e: Exception) {
            Timber.tag("InterstitialAd").e(e, "showInterstitialAdWithCallback: Show exception")
            adStateManager.setFullScreenAdShowing(false)
            _isAdReady.value = safeIsAdAvailable()
            onAdDismissed()
        }
    }

    fun isCurrentlyLoading(): Boolean =
        isPreloadingStarted.get() && !safeIsAdAvailable()
}
