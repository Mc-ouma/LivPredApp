package com.soccertips.predictx.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

// Fultra — Swiss Editorial Telemetry Palettes (Dark Obsidian & Light Paper)
// Strictly flat surfaces, 1px hairline borders, stark high-contrast accent, zero drop shadows.

@Immutable
data class FultraColors(
    val background: Color,
    val surface: Color,
    val surfaceHigh: Color,
    val hairline: Color,
    val hairlineStrong: Color,
    val textPrimary: Color,
    val textMuted: Color,
    val textSubtle: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSurface: Color,
    val accentBorder: Color,
    val signalPositive: Color,
    val signalPositiveSurface: Color,
    val signalWarning: Color,
    val signalWarningSurface: Color,
    val signalNegative: Color,
    val signalNegativeSurface: Color,
    val signalNeutral: Color,
    val signalNeutralSurface: Color,
)

val DarkFultraColors = FultraColors(
    background = Color(0xFF0A0B0D),
    surface = Color(0xFF111317),
    surfaceHigh = Color(0xFF181B21),
    hairline = Color(0xFF252932),
    hairlineStrong = Color(0xFF383E4B),
    textPrimary = Color(0xFFF3F4F6),
    textMuted = Color(0xFF939AA8),
    textSubtle = Color(0xFF606775),
    accent = Color(0xFFC8FF00),
    onAccent = Color(0xFF0A0B0D),
    accentSurface = Color(0xFF1A2108),
    accentBorder = Color(0xFF4B6100),
    signalPositive = Color(0xFFC8FF00),
    signalPositiveSurface = Color(0xFF1A2108),
    signalWarning = Color(0xFFE5A93C),
    signalWarningSurface = Color(0xFF231B0B),
    signalNegative = Color(0xFFFF4D4F),
    signalNegativeSurface = Color(0xFF261012),
    signalNeutral = Color(0xFF7B8394),
    signalNeutralSurface = Color(0xFF1A1E26),
)

// Light mode Swiss Editorial Paper palette (high-contrast ink + crisp hairlines + electric olive)
val LightFultraColors = FultraColors(
    background = Color(0xFFF4F5F2),
    surface = Color(0xFFFFFFFF),
    surfaceHigh = Color(0xFFE9ECE6),
    hairline = Color(0xFFD5D8D0),
    hairlineStrong = Color(0xFFB4BAC6),
    textPrimary = Color(0xFF0E1014),
    textMuted = Color(0xFF4E5563),
    textSubtle = Color(0xFF707785),
    accent = Color(0xFF3D6B00),
    onAccent = Color(0xFFFFFFFF),
    accentSurface = Color(0xFFECF7D6),
    accentBorder = Color(0xFF8FBF26),
    signalPositive = Color(0xFF2E6B00),
    signalPositiveSurface = Color(0xFFE8F5D4),
    signalWarning = Color(0xFF9A6700),
    signalWarningSurface = Color(0xFFFDF3D7),
    signalNegative = Color(0xFFC62828),
    signalNegativeSurface = Color(0xFFFDECEC),
    signalNeutral = Color(0xFF5A6270),
    signalNeutralSurface = Color(0xFFE9ECEF),
)

// Theme-aware semantic tokens consumed across all Compose screens
val ObsidianVoid: Color @Composable @ReadOnlyComposable get() = LocalFultraColors.current.background
val ObsidianSurface: Color @Composable @ReadOnlyComposable get() = LocalFultraColors.current.surface
val ObsidianSurfaceHigh: Color @Composable @ReadOnlyComposable get() = LocalFultraColors.current.surfaceHigh
val ObsidianHairline: Color @Composable @ReadOnlyComposable get() = LocalFultraColors.current.hairline
val ObsidianHairlineStrong: Color @Composable @ReadOnlyComposable get() = LocalFultraColors.current.hairlineStrong

val SwissWhite: Color @Composable @ReadOnlyComposable get() = LocalFultraColors.current.textPrimary
val SwissMuted: Color @Composable @ReadOnlyComposable get() = LocalFultraColors.current.textMuted
val SwissSubtle: Color @Composable @ReadOnlyComposable get() = LocalFultraColors.current.textSubtle

val VoltLime: Color @Composable @ReadOnlyComposable get() = LocalFultraColors.current.accent
val OnVoltLime: Color @Composable @ReadOnlyComposable get() = LocalFultraColors.current.onAccent
val VoltLimeSurface: Color @Composable @ReadOnlyComposable get() = LocalFultraColors.current.accentSurface
val VoltLimeBorder: Color @Composable @ReadOnlyComposable get() = LocalFultraColors.current.accentBorder

val SignalPositive: Color @Composable @ReadOnlyComposable get() = LocalFultraColors.current.signalPositive
val SignalPositiveSurface: Color @Composable @ReadOnlyComposable get() = LocalFultraColors.current.signalPositiveSurface
val SignalWarning: Color @Composable @ReadOnlyComposable get() = LocalFultraColors.current.signalWarning
val SignalWarningSurface: Color @Composable @ReadOnlyComposable get() = LocalFultraColors.current.signalWarningSurface
val SignalNegative: Color @Composable @ReadOnlyComposable get() = LocalFultraColors.current.signalNegative
val SignalNegativeSurface: Color @Composable @ReadOnlyComposable get() = LocalFultraColors.current.signalNegativeSurface
val SignalNeutral: Color @Composable @ReadOnlyComposable get() = LocalFultraColors.current.signalNeutral
val SignalNeutralSurface: Color @Composable @ReadOnlyComposable get() = LocalFultraColors.current.signalNeutralSurface

// Static Light Paper constants kept for compatibility
val SwissPaper = LightFultraColors.background
val SwissPaperSurface = LightFultraColors.surface
val SwissPaperHigh = LightFultraColors.surfaceHigh
val SwissPaperHairline = LightFultraColors.hairline
val SwissInk = LightFultraColors.textPrimary
val SwissInkMuted = LightFultraColors.textMuted
val SwissForestAccent = LightFultraColors.accent

// Material 3 dark tokens mapped directly to Fultra Dark Swiss tokens
val md_theme_dark_primary = DarkFultraColors.accent
val md_theme_dark_onPrimary = DarkFultraColors.onAccent
val md_theme_dark_primaryContainer = DarkFultraColors.accentSurface
val md_theme_dark_onPrimaryContainer = DarkFultraColors.accent
val md_theme_dark_secondary = DarkFultraColors.textPrimary
val md_theme_dark_onSecondary = DarkFultraColors.background
val md_theme_dark_secondaryContainer = DarkFultraColors.surfaceHigh
val md_theme_dark_onSecondaryContainer = DarkFultraColors.textPrimary
val md_theme_dark_tertiary = DarkFultraColors.signalNeutral
val md_theme_dark_onTertiary = DarkFultraColors.background
val md_theme_dark_tertiaryContainer = DarkFultraColors.signalNeutralSurface
val md_theme_dark_onTertiaryContainer = DarkFultraColors.textPrimary
val md_theme_dark_error = DarkFultraColors.signalNegative
val md_theme_dark_errorContainer = DarkFultraColors.signalNegativeSurface
val md_theme_dark_onError = DarkFultraColors.textPrimary
val md_theme_dark_onErrorContainer = DarkFultraColors.signalNegative
val md_theme_dark_background = DarkFultraColors.background
val md_theme_dark_onBackground = DarkFultraColors.textPrimary
val md_theme_dark_surface = DarkFultraColors.surface
val md_theme_dark_onSurface = DarkFultraColors.textPrimary
val md_theme_dark_surfaceVariant = DarkFultraColors.surfaceHigh
val md_theme_dark_onSurfaceVariant = DarkFultraColors.textMuted
val md_theme_dark_outline = DarkFultraColors.hairlineStrong
val md_theme_dark_inverseOnSurface = DarkFultraColors.background
val md_theme_dark_inverseSurface = DarkFultraColors.textPrimary
val md_theme_dark_inversePrimary = LightFultraColors.accent
val md_theme_dark_shadow = Color.Transparent
val md_theme_dark_surfaceTint = Color.Transparent
val md_theme_dark_outlineVariant = DarkFultraColors.hairline
val md_theme_dark_scrim = Color(0xCC000000)

// Material 3 light tokens mapped directly to Fultra Light Swiss Paper tokens
val md_theme_light_primary = LightFultraColors.accent
val md_theme_light_onPrimary = LightFultraColors.onAccent
val md_theme_light_primaryContainer = LightFultraColors.accentSurface
val md_theme_light_onPrimaryContainer = LightFultraColors.textPrimary
val md_theme_light_secondary = LightFultraColors.textPrimary
val md_theme_light_onSecondary = LightFultraColors.surface
val md_theme_light_secondaryContainer = LightFultraColors.surfaceHigh
val md_theme_light_onSecondaryContainer = LightFultraColors.textPrimary
val md_theme_light_tertiary = LightFultraColors.textMuted
val md_theme_light_onTertiary = LightFultraColors.surface
val md_theme_light_tertiaryContainer = LightFultraColors.surfaceHigh
val md_theme_light_onTertiaryContainer = LightFultraColors.textPrimary
val md_theme_light_error = LightFultraColors.signalNegative
val md_theme_light_errorContainer = LightFultraColors.signalNegativeSurface
val md_theme_light_onError = LightFultraColors.surface
val md_theme_light_onErrorContainer = Color(0xFF7F1D1D)
val md_theme_light_background = LightFultraColors.background
val md_theme_light_onBackground = LightFultraColors.textPrimary
val md_theme_light_surface = LightFultraColors.surface
val md_theme_light_onSurface = LightFultraColors.textPrimary
val md_theme_light_surfaceVariant = LightFultraColors.surfaceHigh
val md_theme_light_onSurfaceVariant = LightFultraColors.textMuted
val md_theme_light_outline = LightFultraColors.hairlineStrong
val md_theme_light_inverseOnSurface = LightFultraColors.background
val md_theme_light_inverseSurface = LightFultraColors.textPrimary
val md_theme_light_inversePrimary = DarkFultraColors.accent
val md_theme_light_shadow = Color.Transparent
val md_theme_light_surfaceTint = Color.Transparent
val md_theme_light_outlineVariant = LightFultraColors.hairline
val md_theme_light_scrim = Color(0x99000000)

val seed = DarkFultraColors.accent
