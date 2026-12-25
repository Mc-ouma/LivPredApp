package com.soccertips.predictx.admob

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.soccertips.predictx.R
import com.soccertips.predictx.ui.theme.LocalCardColors
import com.soccertips.predictx.ui.theme.LocalCardElevation
import timber.log.Timber
import androidx.core.graphics.toColorInt
import com.google.android.libraries.ads.mobile.sdk.common.AdChoicesPlacement
import com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.common.VideoOptions
import com.google.android.libraries.ads.mobile.sdk.nativead.MediaView
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAd
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdLoader
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdLoaderCallback
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdRequest
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdView

/**
 * Native Ad View Composable for displaying native ads in lists.
 * Styled to match the ItemCard design for a seamless user experience.
 *
 * @param modifier Modifier for the composable
 * @param adUnitId The AdMob ad unit ID for the native ad
 */
@Composable
fun NativeAdItem(
    modifier: Modifier = Modifier,
    adUnitId: String = stringResource(R.string.native_id)
) {
    if (isUserSubscribed()) return
    val context = LocalContext.current

    val app = context.applicationContext as? com.soccertips.predictx.App
    val isMobileAdsInitialized = app?.isMobileAdsInitialized?.collectAsState()?.value ?: false
    if (!isMobileAdsInitialized) return

    val adStateManager = remember(app) { app?.adStateManagerProvider() }
    val nativeTypes = remember { listOf(NativeAd.NativeAdType.NATIVE) }
    var currentNativeAd by remember { mutableStateOf<NativeAd?>(null) }

    // Load native ad
    DisposableEffect(adUnitId) {
        val request = NativeAdRequest.Builder(adUnitId, nativeTypes)
            .setAdChoicesPlacement(AdChoicesPlacement.TOP_RIGHT)
            .setMediaAspectRatio(NativeAd.NativeMediaAspectRatio.LANDSCAPE)
            .setVideoOptions(
                VideoOptions.Builder()
                    .setStartMuted(true)
                    .setClickToExpandRequested(true)
                    .build()
            )
            .build()

        NativeAdLoader.load(
            request,
            object : NativeAdLoaderCallback {
                override fun onNativeAdLoaded(nativeAd: NativeAd) {
                    currentNativeAd?.destroy()
                    currentNativeAd = nativeAd.apply {
                        adEventCallback =
                            object :
                                com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdEventCallback {
                                override fun onAdImpression() {
                                    Timber.d("Native ad impression recorded")
                                }

                                override fun onAdClicked() {
                                    Timber.d("Native ad clicked")
                                }

                                override fun onAdShowedFullScreenContent() {
                                    Timber.d("Native ad showed full screen content")
                                    adStateManager?.setFullScreenAdShowing(true)
                                }

                                override fun onAdDismissedFullScreenContent() {
                                    Timber.d("Native ad dismissed full screen content")
                                    adStateManager?.setFullScreenAdShowing(false)
                                }

                                override fun onAdFailedToShowFullScreenContent(
                                    fullScreenContentError: FullScreenContentError
                                ) {
                                    Timber.w("Native ad failed to show: $fullScreenContentError")
                                    adStateManager?.setFullScreenAdShowing(false)
                                }
                            }
                    }
                    Timber.d("Native ad loaded successfully")
                }

                override fun onAdFailedToLoad(adError: LoadAdError) {
                    Timber.e("Native ad failed to load: ${adError.message}")
                    currentNativeAd = null
                }
            }
        )

        onDispose {
            try {
                currentNativeAd?.destroy()
            } catch (e: Exception) {
                Timber.e("Error destroying NativeAd: ${e.message}")
            } finally {
                currentNativeAd = null
            }
        }
    }

    // Only show the ad view when the ad is loaded
    if (currentNativeAd != null) {
        NativeAdContent(
            nativeAd = currentNativeAd!!,
            modifier = modifier
        )
    }
}

/**
 * Compose-based native ad content styled to match ItemCard design.
 */
@Composable
private fun NativeAdContent(
    nativeAd: NativeAd,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cardColors = LocalCardColors.current
    val cardElevation = LocalCardElevation.current

    val primaryContainerColor =
        com.soccertips.predictx.ui.theme.ObsidianSurfaceHigh.toArgb()
    val onSurfaceColor = com.soccertips.predictx.ui.theme.SwissWhite.toArgb()
    val onSurfaceVariantColor = com.soccertips.predictx.ui.theme.SwissMuted.toArgb()
    val primaryColor = com.soccertips.predictx.ui.theme.VoltLime.toArgb()
    val secondaryContainerColor =
        com.soccertips.predictx.ui.theme.ObsidianSurfaceHigh.toArgb()

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 5.dp),
        colors = cardColors,
        elevation = cardElevation,
        shape = MaterialTheme.shapes.small,
        border = com.soccertips.predictx.ui.theme.LocalCardBorder.current
    ) {
        // We need AndroidView to wrap content in NativeAdView for proper ad tracking
        AndroidView(
            modifier = Modifier.fillMaxWidth(),
            factory = { ctx ->
                NativeAdView(ctx)
            },
            onRelease = { view ->
                try {
                    view.removeAllViews()
                    view.destroy()
                } catch (e: Exception) {
                    Timber.e("Error destroying NativeAdView: ${e.message}")
                }
            },
            update = { nativeAdView ->
                // Clear previous views
                nativeAdView.removeAllViews()

                // Create and add the content view styled like ItemCard
                val contentView = createItemCardStyleNativeAd(
                    context = context,
                    nativeAd = nativeAd,
                    nativeAdView = nativeAdView,
                    primaryContainerColor = primaryContainerColor,
                    onSurfaceColor = onSurfaceColor,
                    onSurfaceVariantColor = onSurfaceVariantColor,
                    primaryColor = primaryColor,
                    secondaryContainerColor = secondaryContainerColor
                )
                nativeAdView.addView(contentView)
            }
        )
    }
}

/**
 * Creates native ad content view styled to match ItemCard design.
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
    secondaryContainerColor: Int
): View {
    val density = context.resources.displayMetrics.density
    fun Int.dp() = (this * density).toInt()
    fun Float.dp() = (this * density)

    // Main container (matches ItemCard Column structure)
    val mainLayout = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
    }

    // === HEADER (matches MatchHeader style) ===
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

    // Ad icon in header (like league logo)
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

    // Advertiser name (like league name)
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
        setTextColor("#0A0B0D".toColorInt())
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

    // === CONTENT SECTION (matches TeamsRow style) ===
    val contentLayout = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(12.dp(), 12.dp(), 12.dp(), 12.dp())
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
    }

    // Headline (main title - like team names importance)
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

    // Body text (description)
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

    // Star rating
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

    // === MEDIA VIEW (for images and videos) ===
    val mediaContent = nativeAd.mediaContent
    val mediaView = MediaView(context)
    val aspectRatio = mediaContent.aspectRatio
    val calculatedHeight = if (aspectRatio > 0) {
        ((context.resources.displayMetrics.widthPixels - 24.dp()) / aspectRatio).toInt()
            .coerceIn(100.dp(), 250.dp()) // Min/max bounds
    } else {
        180.dp()
    }

    mediaView.layoutParams = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT,
        calculatedHeight
    ).apply {
        setMargins(12.dp(), 0, 12.dp(), 12.dp())
    }
    mediaView.imageScaleType = ImageView.ScaleType.FIT_CENTER // Better for varied content
    mediaView.mediaContent = mediaContent
    mainLayout.addView(mediaView)
    nativeAdView.registerNativeAd(nativeAd, mediaView)

    // === FOOTER (matches MatchStatusRow style) ===
    nativeAd.callToAction?.let { cta ->
        val footerLayout = FrameLayout(context).apply {
            setBackgroundColor(secondaryContainerColor)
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

    return mainLayout
}
