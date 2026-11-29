package com.soccertips.predictx.admob

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import com.soccertips.predictx.R
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.pow
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback
import com.google.android.libraries.ads.mobile.sdk.common.AdRequest
import com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAd
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAdEventCallback

@EntryPoint
@InstallIn(SingletonComponent::class)
interface AdManagerEntryPoint {
    fun interstitialAdManager(): InterstitialAdManager
    fun adStateManager(): AdStateManager
}

@Singleton
class InterstitialAdManager
@Inject
constructor(
    private val applicationContext: Context,
    private val adStateManager: AdStateManager
) {

    private var interstitialAd: InterstitialAd? = null

    private val adUnitId: String by lazy {
        applicationContext.getString(R.string.interstitial_id)
    }

    private val _isAdReady = MutableStateFlow(false)
    val isAdReady: StateFlow<Boolean> = _isAdReady.asStateFlow()

    private var currentActivityContext: Activity? = null

    private var isAdLoading = false
    private var retryAttempt = 0
    private val maxRetries = 5

    private var lastLoadAttemptTime = 0L
    private val minLoadIntervalMs = 5000L

    // Handler for exponential-backoff retries — stored so stacked callbacks can be cancelled
    private val retryHandler = Handler(Looper.getMainLooper())
    private var retryRunnable: Runnable? = null

    fun setActivityContext(activity: Activity?) {
        val previous = currentActivityContext
        currentActivityContext = activity

        if (activity != null && activity != previous &&
            interstitialAd == null && !isAdLoading
        ) {
            Timber.tag("InterstitialAd").d("New activity → load trigger")
            loadAdIfNeeded()
        }
    }

    fun loadAdIfNeeded() {
        val now = System.currentTimeMillis()
        val diff = now - lastLoadAttemptTime

        if (diff < minLoadIntervalMs && lastLoadAttemptTime > 0) {
            Timber.tag("InterstitialAd").d("Rate limited ($diff ms)")
            return
        }

        if (interstitialAd == null && !isAdLoading) {
            loadInterstitialAd()
        }
    }

    fun forceLoadAd() {
        val app = applicationContext as? com.soccertips.predictx.App
        if (app?.isMobileAdsInitialized?.value != true) {
            Timber.tag("InterstitialAd").w("MobileAds not initialized yet, skipping force load")
            return
        }

        if (interstitialAd == null && !isAdLoading) {
            Timber.tag("InterstitialAd").d("Force loading ad")
            loadInterstitialAd()
        }
    }

    private fun loadInterstitialAd() {
        if (isAdLoading) return
        if (interstitialAd != null) {
            _isAdReady.value = true
            return
        }

        val app = applicationContext as? com.soccertips.predictx.App
        if (app?.isMobileAdsInitialized?.value != true) {
            Timber.tag("InterstitialAd").w("MobileAds not initialized yet, skipping load")
            return
        }

        isAdLoading = true
        lastLoadAttemptTime = System.currentTimeMillis()

        Timber.tag("InterstitialAd").d("Loading interstitial...")
        val request = AdRequest.Builder(adUnitId).build()

        InterstitialAd.load(
            request,
            object : AdLoadCallback<InterstitialAd> {

                override fun onAdLoaded(ad: InterstitialAd) {
                    Timber.tag("InterstitialAd").d("Callback: onAdLoaded - Interstitial ad loaded successfully")

                    interstitialAd = ad
                    isAdLoading = false
                    retryAttempt = 0
                    _isAdReady.value = true

                    attachCallbacks(ad)
                }

                override fun onAdFailedToLoad(adError: LoadAdError) {
                    Timber.tag("InterstitialAd")
                        .e("Callback: onAdFailedToLoad - Load failed: ${adError.message} (code: ${adError.code})")

                    interstitialAd = null
                    isAdLoading = false
                    _isAdReady.value = false

                    retryWithBackoff()
                }
            }
        )
    }

    // ✅ PURE Next-Gen callback system
    private fun attachCallbacks(ad: InterstitialAd) {
        ad.adEventCallback = object : InterstitialAdEventCallback {

            override fun onAdImpression() {
                Timber.tag("InterstitialAd").d("Callback: onAdImpression (base) - Interstitial ad impression recorded")
            }

            override fun onAdClicked() {
                Timber.tag("InterstitialAd").d("Callback: onAdClicked (base) - Interstitial ad clicked")
            }

            override fun onAdShowedFullScreenContent() {
                Timber.tag("InterstitialAd").d("Callback: onAdShowedFullScreenContent (base) - Interstitial ad showed full screen")
                adStateManager.setFullScreenAdShowing(true)
            }

            override fun onAdDismissedFullScreenContent() {
                Timber.tag("InterstitialAd").d("Callback: onAdDismissedFullScreenContent (base) - Interstitial ad dismissed, reloading next ad")

                adStateManager.setFullScreenAdShowing(false)

                interstitialAd = null
                _isAdReady.value = false
                retryAttempt = 0

                loadAdIfNeeded()
            }

            override fun onAdFailedToShowFullScreenContent(fullScreenContentError: FullScreenContentError) {
                Timber.tag("InterstitialAd")
                    .e("Callback: onAdFailedToShowFullScreenContent (base) - Show failed: ${fullScreenContentError.message} (code: ${fullScreenContentError.code})")

                adStateManager.setFullScreenAdShowing(false)

                interstitialAd = null
                _isAdReady.value = false

                loadAdIfNeeded()
            }
        }
    }

    private fun runWhenActivityResumed(activity: Activity, action: () -> Unit) {
        val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
        mainHandler.post {
            if (activity.isFinishing || activity.isDestroyed) {
                Timber.tag("InterstitialAd").w("runWhenActivityResumed: Activity is finishing or destroyed, dropping callback")
                return@post
            }
            if (activity !is LifecycleOwner) {
                Timber.tag("InterstitialAd").d("runWhenActivityResumed: Activity is not LifecycleOwner, executing callback on main thread")
                action()
                return@post
            }

            val lifecycle = activity.lifecycle
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                Timber.tag("InterstitialAd").d("runWhenActivityResumed: Activity already RESUMED (${lifecycle.currentState}), executing callback immediately on main thread")
                action()
            } else {
                Timber.tag("InterstitialAd").d("runWhenActivityResumed: Activity not RESUMED yet (currentState=${lifecycle.currentState}), observing onResume on main thread")
                var executed = false
                val observer = object : DefaultLifecycleObserver {
                    override fun onResume(owner: LifecycleOwner) {
                        owner.lifecycle.removeObserver(this)
                        if (!executed) {
                            executed = true
                            Timber.tag("InterstitialAd").d("runWhenActivityResumed: Activity onResume fired, executing callback")
                            action()
                        }
                    }
                }
                lifecycle.addObserver(observer)

                // Safety watchdog fallback (300ms) in case onResume was already processed or missed
                mainHandler.postDelayed({
                    if (!executed) {
                        executed = true
                        lifecycle.removeObserver(observer)
                        Timber.tag("InterstitialAd").d("runWhenActivityResumed: Watchdog fallback timer expired (currentState=${lifecycle.currentState}), executing callback")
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
        Timber.tag("InterstitialAd").d("showInterstitialAdWithCallback: Invoked")

        if (adStateManager.isSubscribed()) {
            Timber.tag("InterstitialAd").d("showInterstitialAdWithCallback: User subscribed, executing onAdDismissed callback immediately")
            onAdDismissed()
            return
        }

        if (!adStateManager.isSafeForFullScreenAds()) {
            Timber.tag("InterstitialAd").d("showInterstitialAdWithCallback: Device unsafe for full-screen ads, executing onAdDismissed callback immediately")
            onAdDismissed()
            return
        }

        if (activity.isFinishing || activity.isDestroyed) {
            Timber.tag("InterstitialAd").w("showInterstitialAdWithCallback: Activity finishing or destroyed, executing onAdDismissed callback immediately")
            onAdDismissed()
            return
        }

        if (!canShowAdsWithConsent(activity)) {
            Timber.tag("InterstitialAd").d("showInterstitialAdWithCallback: Consent not granted, executing onAdDismissed callback immediately")
            onAdDismissed()
            return
        }

        if (adStateManager.isFullScreenAdShowing()) {
            Timber.tag("InterstitialAd")
                .w("showInterstitialAdWithCallback: Ad already showing, invoking callback to prevent blocking user navigation/action")
            onAdDismissed()
            return
        }

        val ad = interstitialAd
        if (ad == null) {
            Timber.tag("InterstitialAd").d("showInterstitialAdWithCallback: Interstitial ad is null (not ready), loading ad and executing onAdDismissed callback immediately")
            loadAdIfNeeded()
            onAdDismissed()
            return
        }

        try {
            // 🎯 Wrap callback WITHOUT breaking base lifecycle
            val baseCallback = ad.adEventCallback

            ad.adEventCallback = object : InterstitialAdEventCallback {

                override fun onAdShowedFullScreenContent() {
                    Timber.tag("InterstitialAd").d("Callback: onAdShowedFullScreenContent (wrapped) - ad presented full screen")
                    baseCallback?.onAdShowedFullScreenContent()
                }

                override fun onAdDismissedFullScreenContent() {
                    Timber.tag("InterstitialAd").d("Callback: onAdDismissedFullScreenContent (wrapped) - ad dismissed, delegating to runWhenActivityResumed")
                    adStateManager.setFullScreenAdShowing(false)
                    interstitialAd = null
                    _isAdReady.value = false
                    baseCallback?.onAdDismissedFullScreenContent()
                    runWhenActivityResumed(activity) {
                        Timber.tag("InterstitialAd").d("Callback: onAdDismissedFullScreenContent -> executing onAdDismissed completion callback")
                        onAdDismissed()
                    }
                }

                override fun onAdFailedToShowFullScreenContent(fullScreenContentError: FullScreenContentError) {
                    Timber.tag("InterstitialAd").e("Callback: onAdFailedToShowFullScreenContent (wrapped) - error: ${fullScreenContentError.message} (code: ${fullScreenContentError.code}), delegating to runWhenActivityResumed")
                    adStateManager.setFullScreenAdShowing(false)
                    interstitialAd = null
                    _isAdReady.value = false
                    baseCallback?.onAdFailedToShowFullScreenContent(fullScreenContentError)
                    runWhenActivityResumed(activity) {
                        Timber.tag("InterstitialAd").d("Callback: onAdFailedToShowFullScreenContent -> executing onAdDismissed completion callback")
                        onAdDismissed()
                    }
                }

                override fun onAdImpression() {
                    Timber.tag("InterstitialAd").d("Callback: onAdImpression (wrapped) - impression recorded")
                    baseCallback?.onAdImpression()
                }

                override fun onAdClicked() {
                    Timber.tag("InterstitialAd").d("Callback: onAdClicked (wrapped) - ad clicked")
                    baseCallback?.onAdClicked()
                }
            }

            Timber.tag("InterstitialAd").d("showInterstitialAdWithCallback: Showing interstitial ad on activity ${activity.localClassName}")

            // Immediately mark as showing to preempt rapid double-clicks
            adStateManager.setFullScreenAdShowing(true)
            ad.show(activity)

        } catch (e: Exception) {
            Timber.tag("InterstitialAd")
                .e(e, "showInterstitialAdWithCallback: Show exception: ${e.message}, executing onAdDismissed callback")

            adStateManager.setFullScreenAdShowing(false)

            interstitialAd = null
            _isAdReady.value = false

            onAdDismissed()
            loadAdIfNeeded()
        }
    }

    private fun retryWithBackoff() {
        retryAttempt++

        if (retryAttempt > maxRetries) return

        val delay = (2.0.pow(retryAttempt)).toLong() * 1000

        // Cancel any pending retry before scheduling a new one
        retryRunnable?.let { retryHandler.removeCallbacks(it) }
        retryRunnable = Runnable { loadAdIfNeeded() }.also {
            retryHandler.postDelayed(it, delay)
        }
    }

    fun isCurrentlyLoading(): Boolean = isAdLoading
}
