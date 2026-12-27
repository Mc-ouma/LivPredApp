package com.soccertips.predictx.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.soccertips.predictx.ui.theme.FultraMonoLabel
import com.soccertips.predictx.ui.theme.FultraMonoValue
import com.soccertips.predictx.ui.theme.ObsidianHairline
import com.soccertips.predictx.ui.theme.ObsidianSurface
import com.soccertips.predictx.ui.theme.ObsidianSurfaceHigh
import com.soccertips.predictx.ui.theme.ObsidianVoid
import com.soccertips.predictx.ui.theme.OnVoltLime
import com.soccertips.predictx.ui.theme.SwissMuted
import com.soccertips.predictx.ui.theme.SwissSubtle
import com.soccertips.predictx.ui.theme.SwissWhite
import com.soccertips.predictx.ui.theme.VoltLime

/**
 * Strictly flat Swiss live-status indicator square (zero glow, crisp alpha pulse).
 */
@Composable
fun LivePulseSquare(
    modifier: Modifier = Modifier,
    color: Color = VoltLime
) {
    val transition = rememberInfiniteTransition(label = "liveSquare")
    val alpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "liveSquareAlpha"
    )
    Box(
        modifier = modifier
            .size(6.dp)
            .background(color.copy(alpha = alpha))
    )
}

/**
 * Flat rectangular Swiss filter tab with tabular count.
 */
@Composable
fun SwissFilterChip(
    label: String,
    count: Int? = null,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val bg = if (selected) VoltLime else ObsidianSurface
    val fg = if (selected) OnVoltLime else SwissMuted
    val borderColor = if (selected) VoltLime else ObsidianHairline

    Surface(
        modifier = modifier
            .height(34.dp)
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        color = bg,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = label.uppercase(),
                style = FultraMonoLabel.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = fg
            )
            if (count != null) {
                Text(
                    text = count.toString().padStart(2, '0'),
                    style = FultraMonoLabel.copy(fontWeight = FontWeight.Bold),
                    color = if (selected) OnVoltLime.copy(alpha = 0.78f) else SwissSubtle
                )
            }
        }
    }
}

/**
 * Flat Swiss 1-row hairline-divided KPI telemetry strip.
 */
@Composable
fun SwissTelemetryStrip(
    metrics: List<Pair<String, String>>,
    highlightIndex: Int = -1,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = ObsidianSurface,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, ObsidianHairline)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            metrics.forEachIndexed { index, (label, value) ->
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.Start
                ) {
                    Text(
                        text = label.uppercase(),
                        style = FultraMonoLabel,
                        color = SwissSubtle,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = value,
                        style = FultraMonoValue,
                        fontWeight = FontWeight.Bold,
                        color = if (index == highlightIndex) VoltLime else SwissWhite,
                        maxLines = 1
                    )
                }
                if (index < metrics.lastIndex) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(34.dp)
                            .background(ObsidianHairline)
                    )
                }
            }
        }
    }
}

/**
 * Architectural flat matte skeleton for the Match Hub grid (hero card + 2-column grid).
 */
@Composable
fun CategoriesSkeletonGrid(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "hubSkeleton")
    val pulse by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hubSkeletonAlpha"
    )
    val blockColor = ObsidianSurfaceHigh.copy(alpha = pulse)

    val layout = com.soccertips.predictx.ui.theme.LocalFultraLayout.current

    LazyVerticalGrid(
        columns = GridCells.Fixed(layout.categoryGridColumns),
        contentPadding = PaddingValues(horizontal = layout.horizontalPadding, vertical = 16.dp),
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        userScrollEnabled = false
    ) {
        // Header bar skeleton
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(modifier = Modifier.width(130.dp).height(16.dp).background(blockColor))
                Box(modifier = Modifier.width(84.dp).height(16.dp).background(blockColor))
            }
        }

        // Featured hero card skeleton
        item(span = { GridItemSpan(maxLineSpan) }) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
                    .background(ObsidianSurface)
                    .border(1.dp, ObsidianHairline)
                    .padding(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(modifier = Modifier.width(90.dp).height(12.dp).background(blockColor))
                    Box(modifier = Modifier.width(190.dp).height(22.dp).background(blockColor))
                    Box(modifier = Modifier.width(140.dp).height(12.dp).background(blockColor))
                }
            }
        }

        // 4 index tile skeletons
        items(4) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp)
                    .background(ObsidianSurface)
                    .border(1.dp, ObsidianHairline)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(modifier = Modifier.width(24.dp).height(10.dp).background(blockColor))
                        Box(modifier = Modifier.size(12.dp).background(blockColor))
                    }
                    HorizontalDivider(thickness = 1.dp, color = ObsidianHairline)
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(modifier = Modifier.size(38.dp).background(blockColor))
                        Box(modifier = Modifier.fillMaxWidth(0.75f).height(14.dp).background(blockColor))
                        Box(modifier = Modifier.fillMaxWidth(0.5f).height(10.dp).background(blockColor))
                    }
                }
            }
        }
    }
}

/**
 * Architectural flat matte skeleton matching ItemCard's exact 3-band Swiss geometry.
 */
@Composable
fun MatchesSkeletonList(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "matchesSkeleton")
    val pulse by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "matchesSkeletonAlpha"
    )
    val blockColor = ObsidianSurfaceHigh.copy(alpha = pulse)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        userScrollEnabled = false
    ) {
        items(5) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ObsidianSurface)
                    .border(1.dp, ObsidianHairline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ObsidianSurfaceHigh)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(modifier = Modifier.width(130.dp).height(11.dp).background(blockColor))
                    Box(modifier = Modifier.size(14.dp).background(blockColor))
                }
                HorizontalDivider(thickness = 1.dp, color = ObsidianHairline)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(modifier = Modifier.size(28.dp).background(blockColor))
                        Box(modifier = Modifier.width(84.dp).height(12.dp).background(blockColor))
                    }
                    Box(modifier = Modifier.width(64.dp).height(26.dp).background(blockColor))
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(modifier = Modifier.size(28.dp).background(blockColor))
                        Box(modifier = Modifier.width(84.dp).height(12.dp).background(blockColor))
                    }
                }
                HorizontalDivider(thickness = 1.dp, color = ObsidianHairline)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(modifier = Modifier.width(88.dp).height(10.dp).background(blockColor))
                    Box(modifier = Modifier.width(64.dp).height(10.dp).background(blockColor))
                }
            }
        }
    }
}
