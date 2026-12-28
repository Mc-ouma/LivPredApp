package com.soccertips.predictx.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Window width breakpoints aligned with Android Large Screen, Foldable, and Android XR guidelines:
 * - COMPACT: < 600dp (phones in portrait)
 * - MEDIUM: 600dp..839dp (unfolded foldables, small tablets, split-screen)
 * - EXPANDED: >= 840dp (tablets, landscape foldables, Chromebooks, Android XR spatial panels)
 */
enum class FultraWidthSizeClass {
    COMPACT,
    MEDIUM,
    EXPANDED
}

@Immutable
data class FultraLayoutMetrics(
    val widthDp: Int,
    val heightDp: Int,
    val widthClass: FultraWidthSizeClass,
    val isLandscape: Boolean,
    val useNavigationRail: Boolean,
    val useTwoPaneFixtureDetails: Boolean,
    val categoryGridColumns: Int,
    val matchGridColumns: Int,
    val horizontalPadding: Dp,
    val maxFocusedContentWidth: Dp,
)

fun computeFultraLayout(widthDp: Int, heightDp: Int): FultraLayoutMetrics {
    val widthClass = when {
        widthDp >= 840 -> FultraWidthSizeClass.EXPANDED
        widthDp >= 600 -> FultraWidthSizeClass.MEDIUM
        else -> FultraWidthSizeClass.COMPACT
    }
    val isLandscape = widthDp > heightDp
    val useNavigationRail = widthClass != FultraWidthSizeClass.COMPACT
    val useTwoPaneFixtureDetails = widthClass == FultraWidthSizeClass.EXPANDED && heightDp >= 480
    val categoryColumns = when {
        widthDp >= 1000 -> 4
        widthDp >= 600 -> 3
        else -> 2
    }
    val matchColumns = when {
        widthDp >= 1100 -> 3
        widthDp >= 640 -> 2
        else -> 1
    }
    val horizontalPadding = when (widthClass) {
        FultraWidthSizeClass.COMPACT -> 16.dp
        FultraWidthSizeClass.MEDIUM -> 24.dp
        FultraWidthSizeClass.EXPANDED -> 28.dp
    }
    val maxFocusedWidth = when (widthClass) {
        FultraWidthSizeClass.COMPACT -> Dp.Unspecified
        FultraWidthSizeClass.MEDIUM -> 580.dp
        FultraWidthSizeClass.EXPANDED -> 620.dp
    }

    return FultraLayoutMetrics(
        widthDp = widthDp,
        heightDp = heightDp,
        widthClass = widthClass,
        isLandscape = isLandscape,
        useNavigationRail = useNavigationRail,
        useTwoPaneFixtureDetails = useTwoPaneFixtureDetails,
        categoryGridColumns = categoryColumns,
        matchGridColumns = matchColumns,
        horizontalPadding = horizontalPadding,
        maxFocusedContentWidth = maxFocusedWidth,
    )
}

val LocalFultraLayout = staticCompositionLocalOf {
    computeFultraLayout(widthDp = 390, heightDp = 844)
}

@Composable
fun rememberFultraLayout(): FultraLayoutMetrics {
    val config = LocalConfiguration.current
    return computeFultraLayout(
        widthDp = config.screenWidthDp,
        heightDp = config.screenHeightDp
    )
}
