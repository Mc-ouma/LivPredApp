package com.soccertips.predictx.admob

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.toColorInt
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.libraries.ads.mobile.sdk.common.AdChoicesPlacement
import com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.common.VideoOptions
import com.google.android.libraries.ads.mobile.sdk.nativead.MediaView
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAd
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdEventCallback
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdLoader
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdLoaderCallback
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdRequest
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdView
import com.soccertips.predictx.R
import com.soccertips.predictx.ui.theme.LocalCardColors
import com.soccertips.predictx.ui.theme.LocalCardElevation
import com.soccertips.predictx.ui.theme.LocalFultraLayout
import com.soccertips.predictx.ui.theme.ObsidianSurfaceHigh
import com.soccertips.predictx.ui.theme.OnVoltLime
import com.soccertips.predictx.ui.theme.SwissMuted
import com.soccertips.predictx.ui.theme.SwissWhite
import com.soccertips.predictx.ui.theme.VoltLime
import java.util.concurrent.ConcurrentHashMap
import timber.log.Timber

/**
 * Slot-keyed in-memory cache for loaded [NativeAd] instances so scrolling a feed
 * up and down reuses already-loaded ads instead of destroying and re-fetching them
 * on every scroll pass (eliminating layout pop-in and preserving AdMob Show Rate).
 */
private object NativeAdSlotCache {
    private const val AD_TTL_MS = 45 * 60 * 1000L // 45 minutes
    private const val FAILURE_COOLDOWN_MS = 60 * 1000L // 60s cooldown after No Fill
    private const val MAX_CACHED_SLOTS = 4

    private data class CachedEntry(
        val ad: NativeAd,
        val loadedAtMs: Long,
    )

    private val entries = ConcurrentHashMap<String, CachedEntry>()
    private val inFlightSlots = ConcurrentHashMap.newKeySet<String>()
    private val failedAtTimestamps = ConcurrentHashMap<String, Long>()
    private val mainHandler = Handler(Looper.getMainLooper())

    fun getValid(slotKey: String): NativeAd? {
        val entry = entries[slotKey] ?: return null
        if (System.currentTimeMillis() - entry.loadedAtMs < AD_TTL_MS) {
            return entry.ad
        }
        entries.remove(slotKey)?.let { expired ->
            mainHandler.post {
                try {
                    expired.ad.destroy()
                } catch (_: Exception) {
                }
            }
        }
        return null
    }

    fun requestIfNeeded(
        slotKey: String,
        adUnitId: String,
        adStateManager: AdStateManager?,
        onLoaded: (NativeAd) -> Unit,
    ) {
        getValid(slotKey)?.let { cached ->
            onLoaded(cached)
            return
        }
        val lastFailedAt = failedAtTimestamps[slotKey]
        if (lastFailedAt != null && System.currentTimeMillis() - lastFailedAt < FAILURE_COOLDOWN_MS) {
            return
        }
        if (!inFlightSlots.add(slotKey)) return

        val request = NativeAdRequest.Builder(adUnitId, listOf(NativeAd.NativeAdType.NATIVE))
            .setAdChoicesPlacement(AdChoicesPlacement.TOP_RIGHT)
            .setMediaAspectRatio(NativeAd.NativeMediaAspectRatio.ANY)
            .setVideoOptions(
                VideoOptions.Builder()
                    .setStartMuted(true)
                    .setClickToExpandRequested(true)
                    .build()
            )
            .build()

        try {
            NativeAdLoader.load(
                request,
                object : NativeAdLoaderCallback {
                    override fun onNativeAdLoaded(nativeAd: NativeAd) {
                        nativeAd.adEventCallback = object : NativeAdEventCallback {
                            override fun onAdImpression() {
                                Timber.d("Native ad impression recorded ($slotKey)")
                            }

                            override fun onAdClicked() {
                                Timber.d("Native ad clicked ($slotKey)")
                            }

                            override fun onAdShowedFullScreenContent() {
                                adStateManager?.setFullScreenAdShowing(true)
                            }

                            override fun onAdDismissedFullScreenContent() {
                                adStateManager?.setFullScreenAdShowing(false)
                            }

                            override fun onAdFailedToShowFullScreenContent(
                                fullScreenContentError: FullScreenContentError
                            ) {
                                Timber.w("Native ad failed to show: $fullScreenContentError")
                                adStateManager?.setFullScreenAdShowing(false)
                            }
                        }

                        mainHandler.post {
                            inFlightSlots.remove(slotKey)
                            failedAtTimestamps.remove(slotKey)
                            if (adStateManager?.isSubscribed() == true) {
                                try {
                                    nativeAd.destroy()
                                } catch (_: Exception) {
                                }
                                return@post
                            }
                            evictIfFull(slotKey)
                            val previous = entries.put(
                                slotKey,
                                CachedEntry(nativeAd, System.currentTimeMillis())
                            )
                            if (previous != null && previous.ad !== nativeAd) {
                                try {
                                    previous.ad.destroy()
                                } catch (_: Exception) {
                                }
                            }
                            Timber.d("Native ad loaded and cached ($slotKey)")
                            onLoaded(nativeAd)
                        }
                    }

                    override fun onAdFailedToLoad(adError: LoadAdError) {
                        Timber.e("Native ad failed to load ($slotKey): ${adError.message}")
                        mainHandler.post {
                            failedAtTimestamps[slotKey] = System.currentTimeMillis()
                            inFlightSlots.remove(slotKey)
                        }
                    }
                }
            )
        } catch (e: Exception) {
            Timber.e(e, "NativeAdLoader.load threw exception ($slotKey)")
            inFlightSlots.remove(slotKey)
        }
    }

    private fun evictIfFull(incomingKey: String) {
        if (entries.size < MAX_CACHED_SLOTS || entries.containsKey(incomingKey)) return
        val oldestKey = entries.entries.minByOrNull { it.value.loadedAtMs }?.key ?: return
        entries.remove(oldestKey)?.let { old ->
            try {
                old.ad.destroy()
            } catch (_: Exception) {
            }
        }
    }

    fun clearAll() {
        mainHandler.post {
            val snapshot = entries.values.toList()
            entries.clear()
            inFlightSlots.clear()
            failedAtTimestamps.clear()
            snapshot.forEach { entry ->
                try {
                    entry.ad.destroy()
                } catch (_: Exception) {
                }
            }
        }
    }
}

fun clearNativeAdCache() {
    NativeAdSlotCache.clearAll()
}

/**
 * Pre-warms a native ad slot silently before the user scrolls to it so the card renders
 * immediately with zero pop-in jump and near-100% Show Rate.
 */
fun preloadNativeAdSlot(
    context: Context,
    slotKey: String,
    adUnitId: String = context.getString(R.string.native_id),
) {
    val app = context.applicationContext as? com.soccertips.predictx.App ?: return
    if (!app.isMobileAdsInitialized.value) return
    val adStateManager = app.adStateManagerProvider()
    if (adStateManager.isSubscribed()) return

    NativeAdSlotCache.requestIfNeeded(
        slotKey = slotKey,
        adUnitId = adUnitId,
        adStateManager = adStateManager,
        onLoaded = { /* cached for instant render when slot enters composition */ }
    )
}

/**
 * Native Ad View Composable for displaying cached native ads in the All Games feed.
 * Styled to match Fultra's Swiss dark/light editorial card design.
 *
 * @param modifier Modifier for the composable
 * @param slotKey Stable cache slot identifier so scrolling reuses the loaded ad without reload churn
 * @param adUnitId The AdMob ad unit ID for the native ad
 */
@Composable
fun NativeAdItem(
    modifier: Modifier = Modifier,
    slotKey: String = "default_native_slot",
    adUnitId: String = stringResource(R.string.native_id),
) {
    if (isUserSubscribed()) return
    val context = LocalContext.current

    val app = context.applicationContext as? com.soccertips.predictx.App ?: return
    val isMobileAdsInitialized by app.isMobileAdsInitialized.collectAsStateWithLifecycle()
    if (!isMobileAdsInitialized) return

    val adStateManager = remember(app) { app.adStateManagerProvider() }
    var currentNativeAd by remember(slotKey) { mutableStateOf(NativeAdSlotCache.getValid(slotKey)) }

    LaunchedEffect(slotKey, adUnitId) {
        NativeAdSlotCache.requestIfNeeded(
            slotKey = slotKey,
            adUnitId = adUnitId,
            adStateManager = adStateManager,
            onLoaded = { loadedAd ->
                currentNativeAd = loadedAd
            }
        )
    }

    currentNativeAd?.let { ad ->
        NativeAdContent(
            nativeAd = ad,
            modifier = modifier
        )
    }
}

private data class NativeAdRenderKey(
    val nativeAd: NativeAd,
    val primaryContainerColor: Int,
    val onSurfaceColor: Int,
    val onSurfaceVariantColor: Int,
    val primaryColor: Int,
    val onPrimaryColor: Int,
)

/**
 * Compose-based native ad content styled to match Fultra's card design.
 */
@Composable
private fun NativeAdContent(
    nativeAd: NativeAd,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cardColors = LocalCardColors.current
    val cardElevation = LocalCardElevation.current

    val primaryContainerColor = ObsidianSurfaceHigh.toArgb()
    val onSurfaceColor = SwissWhite.toArgb()
    val onSurfaceVariantColor = SwissMuted.toArgb()
    val primaryColor = VoltLime.toArgb()
    val onPrimaryColor = OnVoltLime.toArgb()

    val renderKey = remember(
        nativeAd,
        primaryContainerColor,
        onSurfaceColor,
        onSurfaceVariantColor,
        primaryColor,
        onPrimaryColor
    ) {
        NativeAdRenderKey(
            nativeAd = nativeAd,
            primaryContainerColor = primaryContainerColor,
            onSurfaceColor = onSurfaceColor,
            onSurfaceVariantColor = onSurfaceVariantColor,
            primaryColor = primaryColor,
            onPrimaryColor = onPrimaryColor,
        )
    }

    val layout = LocalFultraLayout.current
    val maxWidthDp = layout.maxFocusedContentWidth
    val widthModifier = if (maxWidthDp != Dp.Unspecified) {
        Modifier.widthIn(max = maxWidthDp)
    } else {
        Modifier
    }

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = widthModifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 5.dp),
            colors = cardColors,
            elevation = cardElevation,
            shape = MaterialTheme.shapes.small,
            border = com.soccertips.predictx.ui.theme.LocalCardBorder.current
        ) {
            AndroidView(
                modifier = Modifier.fillMaxWidth(),
                factory = { ctx -> NativeAdView(ctx) },
                onRelease = { view ->
                    // Only detach child views; cached NativeAd stays alive for smooth scroll reuse
                    try {
                        view.removeAllViews()
                        view.tag = null
                    } catch (e: Exception) {
                        Timber.e("Error releasing NativeAdView: ${e.message}")
                    }
                },
                update = { nativeAdView ->
                    if (nativeAdView.tag == renderKey) return@AndroidView
                    nativeAdView.tag = renderKey
                    nativeAdView.removeAllViews()

                    val contentView = createItemCardStyleNativeAd(
                        context = context,
                        nativeAd = nativeAd,
                        nativeAdView = nativeAdView,
                        primaryContainerColor = primaryContainerColor,
                        onSurfaceColor = onSurfaceColor,
                        onSurfaceVariantColor = onSurfaceVariantColor,
                        primaryColor = primaryColor,
                        onPrimaryColor = onPrimaryColor,
                        maxWidthDp = if (maxWidthDp != Dp.Unspecified) maxWidthDp.value else null,
                    )
                    nativeAdView.addView(contentView)
                }
            )
        }
    }
}

/**
 * Builds the native ad view hierarchy styled like Fultra match cards.
 * Registers all asset views (including callToActionView) BEFORE calling
 * [NativeAdView.registerNativeAd] per GMA Next-Gen SDK requirements.
 */
@SuppressLint("UseKtx", "SetTextI18n")
private fun createItemCardStyleNativeAd(
    context: Context,
    nativeAd: NativeAd,
    nativeAdView: NativeAdView,
    primaryContainerColor: Int,
    onSurfaceColor: Int,
    onSurfaceVariantColor: Int,
    primaryColor: Int,
    onPrimaryColor: Int,
    maxWidthDp: Float? = null,
): View {
    val density = context.resources.displayMetrics.density
    fun Int.dp() = (this * density).toInt()

    val mainLayout = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
    }

    // === HEADER ===
    val headerLayout = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        setBackgroundColor(primaryContainerColor)
        setPadding(12.dp(), 8.dp(), 12.dp(), 8.dp())
        gravity = Gravity.CENTER_VERTICAL
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
    }

    val iconView = ImageView(context).apply {
        layoutParams = LinearLayout.LayoutParams(24.dp(), 24.dp()).apply {
            marginEnd = 8.dp()
        }
        scaleType = ImageView.ScaleType.CENTER_CROP
    }
    nativeAd.icon?.drawable?.let {
        iconView.setImageDrawable(it)
        headerLayout.addView(iconView)
        nativeAdView.iconView = iconView
    }

    val advertiserView = TextView(context).apply {
        text = nativeAd.advertiser ?: context.getString(R.string.native_sponsored)
        textSize = 14f
        setTextColor(onSurfaceColor)
        setTypeface(typeface, Typeface.BOLD)
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
        layoutParams = LinearLayout.LayoutParams(
            0,
            LinearLayout.LayoutParams.WRAP_CONTENT,
            1f
        )
    }
    headerLayout.addView(advertiserView)
    nativeAd.advertiser?.let { nativeAdView.advertiserView = advertiserView }

    val adBadge = TextView(context).apply {
        text = context.getString(R.string.ad_badge).uppercase()
        textSize = 10f
        setTextColor(onPrimaryColor)
        setTypeface(Typeface.MONOSPACE, Typeface.BOLD)
        setPadding(6.dp(), 2.dp(), 6.dp(), 2.dp())
        setBackgroundColor(primaryColor)
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            marginStart = 8.dp()
        }
    }
    headerLayout.addView(adBadge)

    mainLayout.addView(headerLayout)

    // === CONTENT SECTION ===
    val contentLayout = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(12.dp(), 12.dp(), 12.dp(), 12.dp())
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
    }

    val headlineView = TextView(context).apply {
        text = nativeAd.headline
        textSize = 16f
        setTextColor(onSurfaceColor)
        setTypeface(typeface, Typeface.BOLD)
        maxLines = 2
        ellipsize = TextUtils.TruncateAt.END
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
    }
    contentLayout.addView(headlineView)
    nativeAdView.headlineView = headlineView

    nativeAd.body?.let { body ->
        val bodyView = TextView(context).apply {
            text = body
            textSize = 13f
            setTextColor(onSurfaceVariantColor)
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = 4.dp()
            }
        }
        contentLayout.addView(bodyView)
        nativeAdView.bodyView = bodyView
    }

    nativeAd.starRating?.let { rating ->
        val ratingContainer = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = 4.dp()
            }
        }

        val intRating = rating.toInt().coerceIn(0, 5)
        val ratingText = TextView(context).apply {
            text = "★".repeat(intRating) + "☆".repeat(5 - intRating)
            textSize = 12f
            setTextColor("#FFC107".toColorInt())
        }
        ratingContainer.addView(ratingText)

        val ratingValue = TextView(context).apply {
            text = " (${String.format("%.1f", rating)})"
            textSize = 12f
            setTextColor(onSurfaceVariantColor)
        }
        ratingContainer.addView(ratingValue)

        contentLayout.addView(ratingContainer)
        nativeAdView.starRatingView = ratingContainer
    }

    mainLayout.addView(contentLayout)

    // === MEDIA VIEW ===
    val mediaContent = nativeAd.mediaContent
    val mediaView = MediaView(context)
    val aspectRatio = mediaContent.aspectRatio
    val effectiveWidthPx = if (maxWidthDp != null) {
        minOf(context.resources.displayMetrics.widthPixels, (maxWidthDp * density).toInt())
    } else {
        context.resources.displayMetrics.widthPixels
    }
    val calculatedHeight = if (aspectRatio > 0) {
        ((effectiveWidthPx - 56.dp()) / aspectRatio).toInt()
            .coerceIn(120.dp(), 250.dp())
    } else {
        180.dp()
    }

    mediaView.layoutParams = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        calculatedHeight
    ).apply {
        setMargins(12.dp(), 0, 12.dp(), 12.dp())
    }
    mediaView.imageScaleType = ImageView.ScaleType.FIT_CENTER
    mediaView.mediaContent = mediaContent
    mainLayout.addView(mediaView)

    // === FOOTER (CTA) — MUST be registered BEFORE registerNativeAd() ===
    nativeAd.callToAction?.let { cta ->
        val footerLayout = FrameLayout(context).apply {
            setBackgroundColor(primaryContainerColor)
            setPadding(12.dp(), 8.dp(), 12.dp(), 8.dp())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val ctaButton = TextView(context).apply {
            text = cta.uppercase()
            textSize = 14f
            setTextColor(primaryColor)
            setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            )
        }
        footerLayout.addView(ctaButton)
        nativeAdView.callToActionView = ctaButton

        mainLayout.addView(footerLayout)
    }

    // Bind NativeAd after ALL asset views (headline, body, icon, advertiser, rating, CTA) are assigned
    nativeAdView.registerNativeAd(nativeAd, mediaView)

    return mainLayout
}
