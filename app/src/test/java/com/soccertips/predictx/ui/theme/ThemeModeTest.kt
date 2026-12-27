package com.soccertips.predictx.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class ThemeModeTest {

    @Test
    fun `parses stored theme mode keys safely with system fallback`() {
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromKey("system"))
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromKey("light"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromKey("DARK"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromKey(null))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromKey("unknown"))
    }

    @Test
    fun `light and dark palettes define distinct backgrounds and primary ink`() {
        assertNotEquals(DarkFultraColors.background, LightFultraColors.background)
        assertNotEquals(DarkFultraColors.surface, LightFultraColors.surface)
        assertNotEquals(DarkFultraColors.textPrimary, LightFultraColors.textPrimary)
        assertNotEquals(DarkFultraColors.accent, LightFultraColors.accent)
    }
}
