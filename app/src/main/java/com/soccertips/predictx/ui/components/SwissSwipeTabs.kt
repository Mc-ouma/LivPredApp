package com.soccertips.predictx.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.soccertips.predictx.ui.theme.FultraMonoLabel
import com.soccertips.predictx.ui.theme.ObsidianHairline
import com.soccertips.predictx.ui.theme.ObsidianSurface
import com.soccertips.predictx.ui.theme.ObsidianVoid
import com.soccertips.predictx.ui.theme.OnVoltLime
import com.soccertips.predictx.ui.theme.SwissMuted
import com.soccertips.predictx.ui.theme.SwissSubtle
import com.soccertips.predictx.ui.theme.SwissWhite
import com.soccertips.predictx.ui.theme.VoltLime
import com.soccertips.predictx.ui.theme.VoltLimeSurface
import kotlin.math.abs
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/**
 * Triggers a subtle haptic tick whenever the user swipes to a new settled page.
 */
@Composable
fun PagerSettledHaptics(pagerState: PagerState) {
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .drop(1)
            .collect {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
    }
}

/**
 * Strictly flat editorial alpha transition for HorizontalPager pages.
 * Keeps pages sharp and grounded (zero bounce, zero 3D tilt, zero shadow).
 */
fun Modifier.swissPagerPageTransition(
    pagerState: PagerState,
    page: Int,
    minAlpha: Float = 0.55f
): Modifier = this.graphicsLayer {
    val pageOffset = abs(
        (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
    ).coerceIn(0f, 1f)
    alpha = minAlpha + (1f - minAlpha) * (1f - pageOffset)
}

/**
 * Continuous finger-tracked 2dp Volt Lime progress rail synced directly to [PagerState].
 * Glides smoothly in lockstep with swipe gestures across [pageCount] segments.
 */
@Composable
fun SwissPagerIndicatorRail(
    pagerState: PagerState,
    pageCount: Int,
    modifier: Modifier = Modifier,
    height: Dp = 2.dp,
    trackColor: Color = ObsidianHairline,
    indicatorColor: Color = VoltLime
) {
    if (pageCount <= 0) return
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        drawRect(color = trackColor, size = size)
        val segmentWidth = size.width / pageCount.toFloat()
        val rawPosition = (pagerState.currentPage + pagerState.currentPageOffsetFraction)
            .coerceIn(0f, (pageCount - 1).toFloat())
        val left = rawPosition * segmentWidth
        drawRect(
            color = indicatorColor,
            topLeft = Offset(left, 0f),
            size = Size(segmentWidth, size.height)
        )
    }
}

/**
 * Flat Swiss scrollable swipe-tab bar synced to a [PagerState].
 * Features numbered uppercase monospace labels, smooth auto-centering, continuous finger-tracked
 * Volt Lime underline rail, and subtle haptic feedback.
 */
@Composable
fun SwissScrollableSwipeTabs(
    titles: List<String>,
    pagerState: PagerState,
    modifier: Modifier = Modifier,
    showIndexNumbers: Boolean = true,
    onTabSelected: ((Int) -> Unit)? = null
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current

    // Auto-scroll active tab smoothly into view as user swipes
    LaunchedEffect(pagerState.currentPage) {
        if (titles.isNotEmpty()) {
            listState.animateScrollToItem(
                index = pagerState.currentPage.coerceIn(0, titles.lastIndex),
                scrollOffset = -120
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(ObsidianVoid)
    ) {
        LazyRow(
            state = listState,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(0.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            itemsIndexed(
                items = titles,
                key = { index, title -> "${index}_$title" }
            ) { index, title ->
                val pageOffset = abs(
                    (pagerState.currentPage - index) + pagerState.currentPageOffsetFraction
                ).coerceIn(0f, 1f)
                val activeFraction = 1f - pageOffset
                val isSelected = pagerState.currentPage == index

                val bgColor = if (activeFraction > 0.5f) {
                    VoltLimeSurface.copy(alpha = activeFraction)
                } else {
                    Color.Transparent
                }
                val textColor = androidx.compose.ui.graphics.lerp(
                    SwissMuted,
                    VoltLime,
                    activeFraction
                )
                val indexColor = androidx.compose.ui.graphics.lerp(
                    SwissSubtle,
                    VoltLime,
                    activeFraction
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(
                        modifier = Modifier
                            .background(bgColor)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = ripple(color = VoltLime.copy(alpha = 0.14f)),
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    scope.launch { pagerState.animateScrollToPage(index) }
                                    onTabSelected?.invoke(index)
                                }
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (showIndexNumbers) {
                                Text(
                                    text = (index + 1).toString().padStart(2, '0'),
                                    style = FultraMonoLabel.copy(fontSize = 9.sp),
                                    color = indexColor
                                )
                            }
                            Text(
                                text = title.uppercase(),
                                style = FultraMonoLabel.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = textColor,
                                maxLines = 1
                            )
                        }

                        // Per-tab continuous active bottom edge synced to swipe offset
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp)
                                .background(VoltLime.copy(alpha = activeFraction))
                        )
                    }

                    if (index < titles.lastIndex) {
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(18.dp)
                                .background(ObsidianHairline)
                        )
                    }
                }
            }
        }

        // Continuous full-width position rail across all tabs
        SwissPagerIndicatorRail(
            pagerState = pagerState,
            pageCount = titles.size,
            height = 1.dp,
            trackColor = ObsidianHairline,
            indicatorColor = VoltLime
        )
    }
}

/**
 * Equal-width segmented Swiss swipe-tab bar for fixed 2..4 panel pagers (e.g. PredictionCarousel).
 * Features live finger-tracked Volt Lime indicator rail + crisp 1dp vertical dividers.
 */
@Composable
fun SwissSegmentedSwipeTabs(
    titles: List<String>,
    pagerState: PagerState,
    modifier: Modifier = Modifier,
    onTabSelected: ((Int) -> Unit)? = null
) {
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(ObsidianSurface)
    ) {
        HorizontalDivider(thickness = 1.dp, color = ObsidianHairline)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            titles.forEachIndexed { index, title ->
                val pageOffset = abs(
                    (pagerState.currentPage - index) + pagerState.currentPageOffsetFraction
                ).coerceIn(0f, 1f)
                val activeFraction = 1f - pageOffset
                val isSelected = pagerState.currentPage == index

                val cellBg = androidx.compose.ui.graphics.lerp(
                    ObsidianSurface,
                    VoltLime,
                    if (activeFraction > 0.5f) (activeFraction - 0.5f) * 2f else 0f
                )
                val cellFg = androidx.compose.ui.graphics.lerp(
                    SwissMuted,
                    OnVoltLime,
                    if (activeFraction > 0.5f) (activeFraction - 0.5f) * 2f else 0f
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .background(cellBg)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(color = VoltLime.copy(alpha = 0.14f)),
                            onClick = {
                                if (!isSelected) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    scope.launch { pagerState.animateScrollToPage(index) }
                                    onTabSelected?.invoke(index)
                                }
                            }
                        )
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title.uppercase(),
                        style = FultraMonoLabel.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = cellFg,
                        maxLines = 1
                    )
                }

                if (index < titles.lastIndex) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(34.dp)
                            .background(ObsidianHairline)
                    )
                }
            }
        }
        SwissPagerIndicatorRail(
            pagerState = pagerState,
            pageCount = titles.size,
            height = 2.dp,
            trackColor = ObsidianHairline,
            indicatorColor = VoltLime
        )
    }
}
