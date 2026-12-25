package com.soccertips.predictx.ui.theme

import androidx.compose.ui.graphics.Color

// Fultra — Swiss Editorial Dark Telemetry Palette
// Strictly flat matte obsidian surfaces, 1px hairline borders, stark high-contrast volt lime.

val ObsidianVoid = Color(0xFF0A0B0D)
val ObsidianSurface = Color(0xFF111317)
val ObsidianSurfaceHigh = Color(0xFF181B21)
val ObsidianHairline = Color(0xFF252932)
val ObsidianHairlineStrong = Color(0xFF383E4B)

val SwissWhite = Color(0xFFF3F4F6)
val SwissMuted = Color(0xFF939AA8)
val SwissSubtle = Color(0xFF606775)

// High-contrast Volt Lime — reserved strictly for focal accents, active states, and key highlights
val VoltLime = Color(0xFFC8FF00)
val OnVoltLime = Color(0xFF0A0B0D)
val VoltLimeSurface = Color(0xFF1A2108)
val VoltLimeBorder = Color(0xFF4B6100)

// Utilitarian data semantics (flat, zero neon bloom, zero pastel)
val SignalPositive = Color(0xFFC8FF00)
val SignalPositiveSurface = Color(0xFF1A2108)
val SignalWarning = Color(0xFFE5A93C)
val SignalWarningSurface = Color(0xFF231B0B)
val SignalNegative = Color(0xFFFF4D4F)
val SignalNegativeSurface = Color(0xFF261012)
val SignalNeutral = Color(0xFF7B8394)
val SignalNeutralSurface = Color(0xFF1A1E26)

// Light mode Swiss Editorial fallback (kept aligned with strict Swiss flat aesthetic)
val SwissPaper = Color(0xFFF6F6F3)
val SwissPaperSurface = Color(0xFFFFFFFF)
val SwissPaperHigh = Color(0xFFECECE6)
val SwissPaperHairline = Color(0xFFD2D4CC)
val SwissInk = Color(0xFF0E1014)
val SwissInkMuted = Color(0xFF555B67)
val SwissForestAccent = Color(0xFF2E5900)

// Material 3 dark tokens mapped directly to Fultra Swiss tokens
val md_theme_dark_primary = VoltLime
val md_theme_dark_onPrimary = OnVoltLime
val md_theme_dark_primaryContainer = VoltLimeSurface
val md_theme_dark_onPrimaryContainer = VoltLime
val md_theme_dark_secondary = SwissWhite
val md_theme_dark_onSecondary = ObsidianVoid
val md_theme_dark_secondaryContainer = ObsidianSurfaceHigh
val md_theme_dark_onSecondaryContainer = SwissWhite
val md_theme_dark_tertiary = SignalNeutral
val md_theme_dark_onTertiary = ObsidianVoid
val md_theme_dark_tertiaryContainer = SignalNeutralSurface
val md_theme_dark_onTertiaryContainer = SwissWhite
val md_theme_dark_error = SignalNegative
val md_theme_dark_errorContainer = SignalNegativeSurface
val md_theme_dark_onError = SwissWhite
val md_theme_dark_onErrorContainer = SignalNegative
val md_theme_dark_background = ObsidianVoid
val md_theme_dark_onBackground = SwissWhite
val md_theme_dark_surface = ObsidianSurface
val md_theme_dark_onSurface = SwissWhite
val md_theme_dark_surfaceVariant = ObsidianSurfaceHigh
val md_theme_dark_onSurfaceVariant = SwissMuted
val md_theme_dark_outline = ObsidianHairlineStrong
val md_theme_dark_inverseOnSurface = ObsidianVoid
val md_theme_dark_inverseSurface = SwissWhite
val md_theme_dark_inversePrimary = SwissForestAccent
val md_theme_dark_shadow = Color.Transparent
val md_theme_dark_surfaceTint = Color.Transparent
val md_theme_dark_outlineVariant = ObsidianHairline
val md_theme_dark_scrim = Color(0xCC000000)

// Material 3 light tokens
val md_theme_light_primary = SwissForestAccent
val md_theme_light_onPrimary = SwissPaperSurface
val md_theme_light_primaryContainer = Color(0xFFE5F4C8)
val md_theme_light_onPrimaryContainer = SwissInk
val md_theme_light_secondary = SwissInk
val md_theme_light_onSecondary = SwissPaperSurface
val md_theme_light_secondaryContainer = SwissPaperHigh
val md_theme_light_onSecondaryContainer = SwissInk
val md_theme_light_tertiary = SwissInkMuted
val md_theme_light_onTertiary = SwissPaperSurface
val md_theme_light_tertiaryContainer = SwissPaperHigh
val md_theme_light_onTertiaryContainer = SwissInk
val md_theme_light_error = Color(0xFFC62828)
val md_theme_light_errorContainer = Color(0xFFFDECEC)
val md_theme_light_onError = SwissPaperSurface
val md_theme_light_onErrorContainer = Color(0xFF7F1D1D)
val md_theme_light_background = SwissPaper
val md_theme_light_onBackground = SwissInk
val md_theme_light_surface = SwissPaperSurface
val md_theme_light_onSurface = SwissInk
val md_theme_light_surfaceVariant = SwissPaperHigh
val md_theme_light_onSurfaceVariant = SwissInkMuted
val md_theme_light_outline = SwissInkMuted
val md_theme_light_inverseOnSurface = SwissPaper
val md_theme_light_inverseSurface = SwissInk
val md_theme_light_inversePrimary = VoltLime
val md_theme_light_shadow = Color.Transparent
val md_theme_light_surfaceTint = Color.Transparent
val md_theme_light_outlineVariant = SwissPaperHairline
val md_theme_light_scrim = Color(0x99000000)

val seed = VoltLime
