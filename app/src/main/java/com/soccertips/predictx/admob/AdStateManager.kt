package com.soccertips.predictx.admob

import android.app.Activity
import android.content.Context
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton
import com.google.android.ump.UserMessagingPlatform

// Helper function to check consent status efficiently.
// Internal so all ad managers in this package can share the same logic.
internal fun canShowAdsWithConsent(activity: Activity): Boolean {
    return try {
        val consentInfo = UserMessagingPlatform.getConsentInformation(activity)
        val canRequest = consentInfo.canRequestAds()
        Timber.d("Consent check: canRequestAds = $canRequest, status = ${consentInfo.consentStatus}")
        canRequest
    } catch (e: Exception) {
        Timber.e("Error checking consent: ${e.message}")
        // Default to false for safety - don't show ads if we can't verify consent
        false
    }
}

fun Context.findActivity(): Activity? {
    var current = this
    while (current is android.content.ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

// Helper function to check if device/manufacturer has known AdActivity issues
private fun isProblematicDeviceForFullScreenAds(): Boolean {
    val manufacturer = Build.MANUFACTURER.lowercase()
    val model = Build.MODEL.lowercase()
    val brand = Build.BRAND.lowercase()

    // Known problematic manufacturers/devices for AdActivity
    val problematicManufacturers = listOf(
        "huawei",  // HwPhoneWindow issues
        "honor",   // Huawei sub-brand
        "oppo",    // ColorOS modifications
        "vivo",    // FuntouchOS modifications  
        "realme"   // RealmeUI modifications
    )

    // Check if manufacturer is in the problematic list
    if (problematicManufacturers.any { manufacturer.contains(it) || brand.contains(it) }) {
        Timber.tag("AdSafety").w("Detected potentially problematic device: $manufacturer $model")
        return true
    }

    // Additional check for specific Android versions with high crash rates
    if (Build.VERSION.SDK_INT in 28..30) { // Android 9, 10, 11
        Timber.tag("AdSafety")
            .d("Device on Android ${Build.VERSION.SDK_INT} - monitoring for issues")
    }

    return false
}

// Global singleton to track ad state across different ad types
@Singleton
class AdStateManager @Inject constructor() {
    // Tracks if any full screen ad is currently showing
    private val isAnyFullScreenAdShowing = java.util.concurrent.atomic.AtomicBoolean(false)
    private var fullScreenAdShowingTimestamp = 0L
    private val adShowingTimeoutMs = 20_000L // 20 seconds maximum watchdog timeout

    // Tracks subscription status - when true, all ads are suppressed
    private val _isSubscribed = java.util.concurrent.atomic.AtomicBoolean(false)

    // Reactive subscription state for Compose observers
    private val _isSubscribedFlow = MutableStateFlow(false)
    val isSubscribedFlow: StateFlow<Boolean> = _isSubscribedFlow.asStateFlow()

    fun setSubscribed(subscribed: Boolean) {
        _isSubscribed.set(subscribed)
        _isSubscribedFlow.value = subscribed
        Timber.tag("AdStateManager").d("Subscription state: $subscribed")
    }

    fun isSubscribed(): Boolean = _isSubscribed.get()

    // Lock any full screen ad from showing
    fun setFullScreenAdShowing(isShowing: Boolean) {
        isAnyFullScreenAdShowing.set(isShowing)
        fullScreenAdShowingTimestamp = if (isShowing) System.currentTimeMillis() else 0L
        Timber.tag("AdStateManager").d("Full screen ad state: $isShowing")
    }

    // Check if any full screen ad is currently showing
    fun isFullScreenAdShowing(): Boolean {
        if (isAnyFullScreenAdShowing.get()) {
            val elapsed = System.currentTimeMillis() - fullScreenAdShowingTimestamp
            if (fullScreenAdShowingTimestamp > 0L && elapsed > adShowingTimeoutMs) {
                Timber.tag("AdStateManager").w("Full screen ad state timed out after ${elapsed}ms; auto-resetting")
                isAnyFullScreenAdShowing.set(false)
                fullScreenAdShowingTimestamp = 0L
                return false
            }
            return true
        }
        return false
    }

    // Check if device is safe for full screen ads
    fun isSafeForFullScreenAds(): Boolean {
        return !isProblematicDeviceForFullScreenAds()
    }

    // Check if ads should be shown (not subscribed and device is safe)
    fun shouldShowAds(): Boolean {
        return !_isSubscribed.get()
    }
}

/**
 * Reactively checks if the user is subscribed via [AdStateManager]'s StateFlow.
 * Recomposes only when the subscription state actually changes, avoiding
 * SharedPreferences reads on every recomposition.
 */
@Composable
internal fun isUserSubscribed(): Boolean {
    val app = LocalContext.current.applicationContext as? com.soccertips.predictx.App
    // AdStateManager is a Hilt singleton — access it via the App field
    // Fall back to false (show ads) if it's unavailable.
    val adStateManager = remember(app) {
        app?.let {
            // Retrieve the singleton from the Hilt component via the application class
            it.adStateManagerProvider()
        }
    }
    return adStateManager?.isSubscribedFlow?.collectAsState()?.value ?: false
}
