package com.soccertips.predictx.admob

import android.os.Bundle
import android.view.ViewGroup
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.soccertips.predictx.R
import timber.log.Timber
import com.google.android.libraries.ads.mobile.sdk.banner.AdSize
import com.google.android.libraries.ads.mobile.sdk.banner.AdView
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAd
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAdEventCallback
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAdRequest
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback
import com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError

/**
 * Compact upgrade prompt shown as fallback when banner ads fail to load.
 */
@Composable
fun UpgradePromptBanner(
    modifier: Modifier = Modifier,
    onUpgradeClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onUpgradeClick),
        color = com.soccertips.predictx.ui.theme.ObsidianSurface,
        shape = RoundedCornerShape(0.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, com.soccertips.predictx.ui.theme.VoltLimeBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Star,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = com.soccertips.predictx.ui.theme.VoltLime
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.upgrade_banner_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = com.soccertips.predictx.ui.theme.SwissWhite
                )
                Text(
                    text = stringResource(R.string.upgrade_banner_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = com.soccertips.predictx.ui.theme.SwissMuted
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = onUpgradeClick,
                shape = MaterialTheme.shapes.small,
                colors = ButtonDefaults.buttonColors(
                    containerColor = com.soccertips.predictx.ui.theme.VoltLime,
                    contentColor = com.soccertips.predictx.ui.theme.OnVoltLime
                ),
                contentPadding = ButtonDefaults.ContentPadding
            ) {
                Text(
                    text = stringResource(R.string.upgrade_button).uppercase(),
                    style = com.soccertips.predictx.ui.theme.FultraMonoLabel
                )
            }
        }
    }
}

private fun BannerAd.setupBannerCallbacks(adStateManager: AdStateManager?, adType: String) {
    this.adEventCallback = object : BannerAdEventCallback {
        override fun onAdImpression() {
            Timber.d("$adType impression recorded")
        }

        override fun onAdClicked() {
            Timber.d("$adType clicked")
        }

        override fun onAdShowedFullScreenContent() {
            Timber.d("$adType showed full screen content")
            adStateManager?.setFullScreenAdShowing(true)
        }

        override fun onAdDismissedFullScreenContent() {
            Timber.d("$adType dismissed full screen content")
            adStateManager?.setFullScreenAdShowing(false)
        }

        override fun onAdFailedToShowFullScreenContent(
            fullScreenContentError: FullScreenContentError
        ) {
            Timber.w("$adType failed to show: $fullScreenContentError")
            adStateManager?.setFullScreenAdShowing(false)
        }
    }
}

@Composable
fun BannerAdView(
    modifier: Modifier = Modifier,
    adUnitId: String = stringResource(R.string.banner_id),
    onUpgradeClick: (() -> Unit)? = null
) {
    if (isUserSubscribed()) return
    val context = LocalContext.current

    val app = context.applicationContext as? com.soccertips.predictx.App
    val isMobileAdsInitialized = app?.isMobileAdsInitialized?.collectAsStateWithLifecycle()?.value ?: false
    if (!isMobileAdsInitialized) return

    val adStateManager = remember(app) { app.adStateManagerProvider() }
    val activity = context.findActivity()
    val configuration = LocalConfiguration.current
    // Cap banner width to standard leaderboard on tablets/XR so ads never overflow or stretch
    val bannerWidthDp = configuration.screenWidthDp.coerceAtMost(728)
    // Key on adUnitId so state resets if the ID changes
    var adFailed by remember(adUnitId, bannerWidthDp) { mutableStateOf(false) }
    var adViewRef by remember { mutableStateOf<AdView?>(null) }

    val adSize = remember(bannerWidthDp) {
        AdSize.getLargeAnchoredAdaptiveBannerAdSize(context, bannerWidthDp)
    }

    // Retry after a delay when the banner fails, so it recovers when network returns
    LaunchedEffect(adFailed) {
        if (adFailed) {
            kotlinx.coroutines.delay(30_000)
            adFailed = false
        }
    }

    DisposableEffect(adUnitId, adSize) {
        onDispose {
            try {
                adViewRef?.let { view ->
                    (view.parent as? ViewGroup)?.removeView(view)
                    view.destroy()
                }
            } catch (e: Exception) {
                Timber.e("Error destroying AdView: ${e.message}")
            } finally {
                adViewRef = null
            }
        }
    }

    if (adFailed && onUpgradeClick != null) {
        UpgradePromptBanner(modifier = modifier, onUpgradeClick = onUpgradeClick)
    } else {
        key(adUnitId, adSize) {
        AndroidView(
            modifier =
                modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(
                        WindowInsets.navigationBars
                    ),
            factory = { factoryContext ->
                AdView(factoryContext).apply {
                    adViewRef = this
                    val request = BannerAdRequest.Builder(adUnitId, adSize).build()
                    loadAd(
                        request,
                        object : AdLoadCallback<BannerAd> {
                            override fun onAdLoaded(ad: BannerAd) {
                                ad.setupBannerCallbacks(adStateManager, "Banner")
                                this@apply.post {
                                    if (adViewRef === this@apply &&
                                        activity != null &&
                                        !activity.isFinishing &&
                                        !activity.isDestroyed
                                    ) {
                                        registerBannerAd(ad, activity)
                                    }
                                }
                            }

                            override fun onAdFailedToLoad(adError: LoadAdError) {
                                Timber.e("Banner ad failed to load: ${adError.message}")
                                this@apply.post { adFailed = true }
                            }
                        }
                    )
                }
            },
            update = { view ->
                adViewRef = view
            }
        )
        }
    }
}

/**
 * Collapsible Banner Ad that starts expanded and can be collapsed by the user.
 * The banner will automatically expand when the ad loads and collapse when closed.
 *
 * @param modifier Modifier for the composable
 * @param adUnitId The AdMob ad unit ID for the collapsible banner
 * @param collapsiblePosition Position of the collapsible banner - "bottom" or "top"
 */
@Composable
fun CollapsibleBannerAdView(
    modifier: Modifier = Modifier,
    adUnitId: String = stringResource(R.string.collapsible_banner_id),
    collapsiblePosition: String = "bottom",
    onUpgradeClick: (() -> Unit)? = null
) {
    if (isUserSubscribed()) return
    val context = LocalContext.current

    val app = context.applicationContext as? com.soccertips.predictx.App
    val isMobileAdsInitialized = app?.isMobileAdsInitialized?.collectAsStateWithLifecycle()?.value ?: false
    if (!isMobileAdsInitialized) return

    val adStateManager = remember(app) { app.adStateManagerProvider() }
    val activity = context.findActivity()

    val configuration = LocalConfiguration.current
    val bannerWidthDp = configuration.screenWidthDp.coerceAtMost(728)

    var adFailed by remember(adUnitId, bannerWidthDp) { mutableStateOf(false) }
    var adViewRef by remember { mutableStateOf<AdView?>(null) }

    val adSize = remember(bannerWidthDp) {
        AdSize.getLargeAnchoredAdaptiveBannerAdSize(context, bannerWidthDp)
    }

    // Retry after a delay when the banner fails, so it recovers when network returns
    LaunchedEffect(adFailed) {
        if (adFailed) {
            kotlinx.coroutines.delay(30_000)
            adFailed = false
        }
    }

    DisposableEffect(adUnitId, adSize) {
        onDispose {
            try {
                adViewRef?.let { view ->
                    (view.parent as? ViewGroup)?.removeView(view)
                    view.destroy()
                }
            } catch (e: Exception) {
                Timber.e("Error destroying AdView: ${e.message}")
            } finally {
                adViewRef = null
            }
        }
    }

    when {
        adFailed && onUpgradeClick != null -> {
            UpgradePromptBanner(modifier = modifier, onUpgradeClick = onUpgradeClick)
        }

        else -> {
            key(adUnitId, adSize) {
            AndroidView(
                modifier = modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .windowInsetsPadding(WindowInsets.navigationBars),
                factory = { factoryContext ->
                    AdView(factoryContext).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                        )
                        adViewRef = this
                        val extras = Bundle().apply {
                            putString("collapsible", collapsiblePosition)
                        }
                        val request = BannerAdRequest.Builder(adUnitId, adSize)
                            .setGoogleExtrasBundle(extras)
                            .build()

                        loadAd(
                            request,
                            object : AdLoadCallback<BannerAd> {
                                override fun onAdLoaded(ad: BannerAd) {
                                    Timber.d("Collapsible banner loaded. isCollapsible=${ad.isCollapsible()}")
                                    ad.setupBannerCallbacks(adStateManager, "Collapsible banner")
                                    this@apply.post {
                                        if (adViewRef === this@apply &&
                                            activity != null &&
                                            !activity.isFinishing &&
                                            !activity.isDestroyed
                                        ) {
                                            registerBannerAd(ad, activity)
                                        }
                                    }
                                }

                                override fun onAdFailedToLoad(adError: LoadAdError) {
                                    Timber.e("Collapsible banner failed: ${adError.message}")
                                    this@apply.post { adFailed = true }
                                }
                            }
                        )
                    }
                },
                update = { view ->
                    adViewRef = view
                }
            )
            }
        }
    }
}
