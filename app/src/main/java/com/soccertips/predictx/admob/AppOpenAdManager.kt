package com.soccertips.predictx.admob

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import com.google.android.libraries.ads.mobile.sdk.appopen.AppOpenAdEventCallback
import com.google.android.libraries.ads.mobile.sdk.appopen.AppOpenAdPreloader
import com.google.android.libraries.ads.mobile.sdk.common.AdRequest
import com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.common.PreloadCallback
import com.google.android.libraries.ads.mobile.sdk.common.PreloadConfiguration
import com.google.android.libraries.ads.mobile.sdk.common.ResponseInfo
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.soccertips.predictx.R
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton
import timber.log.Timber

/**
 * Manages App Open ads via the GMA Next-Gen SDK [AppOpenAdPreloader].
 * Automatic caching, expiration, and replenishment are handled by the SDK.
 */
@Singleton
class AppOpenAdManager
@Inject
constructor(private val context: Context, private val adStateManager: AdStateManager) {

    // Lazy load ad unit ID only when actually needed, not during construction
    private val adUnitId: String by lazy { context.getString(R.string.appOpen_id) }

    private val mainHandler = Handler(Looper.getMainLooper())
    private val isPreloadingStarted = AtomicBoolean(false)

    // Track current activity context for readiness checks
    private var currentActivityContext: Activity? = null

    // Track whether the app is in foreground to avoid showing ads when app is in background
    private var isAppInForeground = false

    // Track when the app was sent to background
    private var wasAppInBackground = false

    // Track ad impression events
    private var adImpressionListener: (() -> Unit)? = null

    // Track ad failure events for analytics
    private var adFailureListener: ((String) -> Unit)? = null

    // Track when the last ad was shown to prevent excessive ad displays
    private var lastAdDisplayTime: Long = 0

    companion object {
        private const val PRELOAD_ID = "app_open_main"
        private const val BUFFER_SIZE = 1

        // Controls whether to show ads on app resume
        private var showAdOnAppResume = true

        // Controls whether to show ads on cold start
        private var showAdOnAppStart = true

        // Minimum elapsed time between showing ads (in milliseconds)
        private const val MIN_AD_DISPLAY_INTERVAL = 1 * 60 * 1000L // 1 minute
    }

    fun setActivityContext(activity: Activity?) {
        currentActivityContext = activity
    }

    fun setAdImpressionListener(listener: () -> Unit) {
        adImpressionListener = listener
    }

    fun setAdFailureListener(listener: (String) -> Unit) {
        adFailureListener = listener
    }

    fun shouldShowAdOnAppStart(isFirstLaunch: Boolean): Boolean {
        val available = isAdAvailable()
        val intervalOk = canShowAdBasedOnInterval()
        val noOtherAd = !adStateManager.isFullScreenAdShowing()
        val eligible = showAdOnAppStart &&
            !isFirstLaunch &&
            available &&
            intervalOk &&
            noOtherAd

        Timber.tag("AppOpenAd").d(
            "shouldShowAdOnAppStart check: eligible=$eligible (enabled=$showAdOnAppStart, isFirstLaunch=$isFirstLaunch, adAvailable=$available, intervalOk=$intervalOk, noOtherFullScreenAd=$noOtherAd)"
        )
        return eligible
    }

    fun shouldShowAdOnAppResume(): Boolean {
        val available = isAdAvailable()
        val intervalOk = canShowAdBasedOnInterval()
        val noOtherAd = !adStateManager.isFullScreenAdShowing()
        val eligible = showAdOnAppResume &&
            wasAppInBackground &&
            available &&
            intervalOk &&
            noOtherAd

        val elapsed = System.currentTimeMillis() - lastAdDisplayTime
        Timber.tag("AppOpenAd").d(
            "shouldShowAdOnAppResume check: eligible=$eligible (enabled=$showAdOnAppResume, wasBackgrounded=$wasAppInBackground, adAvailable=$available, intervalOk=$intervalOk [elapsed=${elapsed}ms / min ${MIN_AD_DISPLAY_INTERVAL}ms], noOtherFullScreenAd=$noOtherAd)"
        )
        return eligible
    }

    fun onAppBackgrounded() {
        Timber.tag("AppOpenAd").d("onAppBackgrounded: App moved to background")
        isAppInForeground = false
        wasAppInBackground = true
    }

    fun onAppForegrounded() {
        Timber.tag("AppOpenAd").d("onAppForegrounded: App returned to foreground")
        isAppInForeground = true
    }

    private fun canShowAdBasedOnInterval(): Boolean {
        val currentTime = System.currentTimeMillis()
        return currentTime - lastAdDisplayTime >= MIN_AD_DISPLAY_INTERVAL
    }

    private fun isMobileAdsInitialized(): Boolean =
        (context.applicationContext as? com.soccertips.predictx.App)?.isMobileAdsInitialized?.value == true

    /**
     * Starts GMA Next-Gen [AppOpenAdPreloader] once after MobileAds initialization.
     * Subsequent calls are no-ops until [stopPreloading] is invoked.
     */
    fun loadAppOpenAd() {
        if (adStateManager.isSubscribed()) return
        if (!adStateManager.isSafeForFullScreenAds()) return

        if (!isMobileAdsInitialized()) {
            Timber.tag("AppOpenAd").d("MobileAds not initialized yet; deferring preloader start")
            return
        }

        val unitId = adUnitId
        if (unitId.isBlank()) {
            Timber.tag("AppOpenAd").w("App Open ad unit ID is blank; cannot start preloader")
            return
        }

        try {
            if (AppOpenAdPreloader.getConfiguration(PRELOAD_ID) != null) {
                isPreloadingStarted.set(true)
                return
            }
        } catch (e: Exception) {
            Timber.tag("AppOpenAd").w(e, "Failed to read AppOpenAdPreloader configuration")
            return
        }
        if (!isPreloadingStarted.compareAndSet(false, true)) return

        val preloadConfig = PreloadConfiguration(
            AdRequest.Builder(unitId).build(),
            BUFFER_SIZE
        )

        Timber.tag("AppOpenAd").d("Starting AppOpenAdPreloader (id=$PRELOAD_ID, buffer=$BUFFER_SIZE)")
        try {
            FirebaseCrashlytics.getInstance().log("AppOpen: preloader start")
        } catch (_: Exception) {
        }

        val started = try {
            AppOpenAdPreloader.start(
                PRELOAD_ID,
                preloadConfig,
                object : PreloadCallback {
                    override fun onAdPreloaded(preloadId: String, responseInfo: ResponseInfo) {
                        Timber.tag("AppOpenAd").d("Callback: onAdPreloaded ($preloadId)")
                        try {
                            FirebaseCrashlytics.getInstance().log("AppOpen: onAdPreloaded")
                        } catch (_: Exception) {
                        }
                    }

                    override fun onAdsExhausted(preloadId: String) {
                        Timber.tag("AppOpenAd").d("Callback: onAdsExhausted ($preloadId)")
                    }

                    override fun onAdFailedToPreload(preloadId: String, adError: LoadAdError) {
                        Timber.tag("AppOpenAd")
                            .e("Callback: onAdFailedToPreload ($preloadId) - ${adError.message} (code: ${adError.code})")
                        try {
                            FirebaseCrashlytics.getInstance()
                                .log("AppOpen: onAdFailedToPreload ${adError.code}")
                        } catch (_: Exception) {
                        }
                        mainHandler.post { adFailureListener?.invoke(adError.message) }
                    }
                }
            )
        } catch (e: Exception) {
            Timber.tag("AppOpenAd").e(e, "Failed to start AppOpenAdPreloader")
            false
        }

        if (!started) {
            Timber.tag("AppOpenAd").w("AppOpenAdPreloader.start returned false")
            isPreloadingStarted.set(false)
        }
    }

    fun stopPreloading() {
        try {
            if (isMobileAdsInitialized()) {
                AppOpenAdPreloader.destroyAll()
            }
        } catch (e: Exception) {
            Timber.tag("AppOpenAd").w(e, "Failed to destroy AppOpenAdPreloader")
        } finally {
            isPreloadingStarted.set(false)
        }
    }

    fun showAdIfAvailable(activity: Activity, onShowAdCompleteListener: () -> Unit) {
        if (adStateManager.isSubscribed()) {
            Timber.tag("AppOpenAd").d("showAdIfAvailable: User is subscribed, skipping app open ad")
            onShowAdCompleteListener()
            return
        }

        if (!adStateManager.isSafeForFullScreenAds()) {
            Timber.tag("AppOpenAd").w("showAdIfAvailable: Skipping ad on problematic device: ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}")
            try {
                FirebaseCrashlytics.getInstance().log("AppOpen: Skipped on ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL} (Android ${android.os.Build.VERSION.SDK_INT})")
            } catch (_: Exception) {
            }
            onShowAdCompleteListener()
            return
        }

        if (!canShowAdsWithConsent(activity)) {
            Timber.tag("AppOpenAd").w("showAdIfAvailable: Cannot show ad - consent not granted")
            try {
                FirebaseCrashlytics.getInstance().log("AppOpen: Skipped - no consent")
            } catch (_: Exception) {
            }
            onShowAdCompleteListener()
            return
        }

        if (activity.isFinishing || activity.isDestroyed) {
            Timber.tag("AppOpenAd").w("showAdIfAvailable: Cannot show ad - activity is finishing or destroyed")
            onShowAdCompleteListener()
            return
        }

        try {
            val window = activity.window
            if (window == null || !window.decorView.isAttachedToWindow) {
                Timber.tag("AppOpenAd").w("showAdIfAvailable: Activity window/decorView not attached")
                onShowAdCompleteListener()
                return
            }
        } catch (e: Exception) {
            Timber.tag("AppOpenAd").e("showAdIfAvailable: Error validating activity window state: ${e.message}")
            onShowAdCompleteListener()
            return
        }

        if (adStateManager.isFullScreenAdShowing()) {
            Timber.tag("AppOpenAd").d("showAdIfAvailable: Skipped - another full screen ad is already showing")
            onShowAdCompleteListener()
            return
        }

        if (!isAppInForeground) {
            Timber.tag("AppOpenAd").d("showAdIfAvailable: App is in background, not showing ad")
            onShowAdCompleteListener()
            return
        }

        if (!isMobileAdsInitialized()) {
            Timber.tag("AppOpenAd").d("showAdIfAvailable: MobileAds not initialized yet")
            onShowAdCompleteListener()
            return
        }

        if (!isAdAvailable()) {
            Timber.tag("AppOpenAd").d("showAdIfAvailable: No preloaded App Open ad ready yet")
            loadAppOpenAd()
            onShowAdCompleteListener()
            return
        }

        // Poll and show within the same method scope (GMA Preloading requirement)
        val ad = try {
            AppOpenAdPreloader.pollAd(PRELOAD_ID)
        } catch (e: Exception) {
            Timber.tag("AppOpenAd").w(e, "showAdIfAvailable: pollAd failed")
            null
        }
        if (ad == null) {
            Timber.tag("AppOpenAd").d("showAdIfAvailable: pollAd returned null")
            onShowAdCompleteListener()
            return
        }

        ad.adEventCallback = object : AppOpenAdEventCallback {
            override fun onAdDismissedFullScreenContent() {
                Timber.tag("AppOpenAd").d("Callback: onAdDismissedFullScreenContent - App open ad dismissed")
                try {
                    FirebaseCrashlytics.getInstance().log("AppOpen: onAdDismissedFullScreenContent")
                } catch (_: Exception) {
                }
                adStateManager.setFullScreenAdShowing(false)
                mainHandler.post { onShowAdCompleteListener() }
            }

            override fun onAdFailedToShowFullScreenContent(fullScreenContentError: FullScreenContentError) {
                Timber.tag("AppOpenAd")
                    .e("Callback: onAdFailedToShowFullScreenContent - Error: ${fullScreenContentError.message} (code: ${fullScreenContentError.code})")
                try {
                    FirebaseCrashlytics.getInstance().log("AppOpen: onAdFailedToShow ${fullScreenContentError.code}")
                } catch (_: Exception) {
                }
                adStateManager.setFullScreenAdShowing(false)
                mainHandler.post {
                    adFailureListener?.invoke(fullScreenContentError.message)
                    onShowAdCompleteListener()
                }
            }

            override fun onAdShowedFullScreenContent() {
                Timber.tag("AppOpenAd").d("Callback: onAdShowedFullScreenContent - App open ad presented full screen")
                try {
                    FirebaseCrashlytics.getInstance().log("AppOpen: onAdShowedFullScreenContent")
                } catch (_: Exception) {
                }
                adStateManager.setFullScreenAdShowing(true)
                lastAdDisplayTime = System.currentTimeMillis()
                wasAppInBackground = false
            }

            override fun onAdImpression() {
                Timber.tag("AppOpenAd").d("Callback: onAdImpression - App open ad impression recorded")
                try {
                    FirebaseCrashlytics.getInstance().log("AppOpen: onAdImpression")
                } catch (_: Exception) {
                }
                mainHandler.post { adImpressionListener?.invoke() }
            }

            override fun onAdClicked() {
                Timber.tag("AppOpenAd").d("Callback: onAdClicked - App open ad clicked")
            }
        }

        Timber.tag("AppOpenAd").d("showAdIfAvailable: Presenting preloaded App Open ad on ${activity.localClassName}")
        try {
            FirebaseCrashlytics.getInstance().log("AppOpen: show")
        } catch (_: Exception) {
        }

        try {
            adStateManager.setFullScreenAdShowing(true)
            ad.show(activity)
        } catch (e: Exception) {
            Timber.tag("AppOpenAd").e("showAdIfAvailable: Exception showing app open ad: ${e.message}")
            try {
                FirebaseCrashlytics.getInstance().recordException(e)
                FirebaseCrashlytics.getInstance().log("AppOpen: show exception - ${e.message}")
            } catch (_: Exception) {
            }
            adStateManager.setFullScreenAdShowing(false)
            mainHandler.post { onShowAdCompleteListener() }
        }
    }

    fun isAdAvailable(): Boolean {
        if (!isMobileAdsInitialized()) return false
        return try {
            AppOpenAdPreloader.isAdAvailable(PRELOAD_ID)
        } catch (_: Exception) {
            false
        }
    }
}
