package com.soccertips.predictx.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardElevation
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

val LocalFultraColors = staticCompositionLocalOf { DarkFultraColors }

val LocalCardColors = compositionLocalOf<CardColors> {
    error("No CardColors provided!")
}

val LocalCardElevation = compositionLocalOf<CardElevation> {
    error("No CardElevation provided!")
}

val LocalCardBorder = compositionLocalOf<BorderStroke> {
    BorderStroke(1.dp, DarkFultraColors.hairline)
}
