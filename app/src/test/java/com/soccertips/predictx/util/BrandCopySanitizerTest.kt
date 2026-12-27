package com.soccertips.predictx.util

import org.junit.Assert.assertEquals
import org.junit.Test

class BrandCopySanitizerTest {

    @Test
    fun `preserves original category names while trimming whitespace`() {
        assertEquals("Today Tips", BrandCopySanitizer.sanitizeCategoryName("Today Tips"))
        assertEquals("Daily 2 Odds", BrandCopySanitizer.sanitizeCategoryName("  Daily 2 Odds  "))
        assertEquals("BTTS", BrandCopySanitizer.sanitizeCategoryName("BTTS"))
        assertEquals("Over/Under", BrandCopySanitizer.sanitizeCategoryName("Over/Under"))
        assertEquals("HT/FT", BrandCopySanitizer.sanitizeCategoryName("HT/FT"))
        assertEquals("Home/Away", BrandCopySanitizer.sanitizeCategoryName("Home/Away"))
        assertEquals("Combo", BrandCopySanitizer.sanitizeCategoryName("Combo"))
        assertEquals("Matches", BrandCopySanitizer.sanitizeCategoryName("   "))
    }

    @Test
    fun `returns clear football subtitle tags for categories`() {
        assertEquals("GOALS", BrandCopySanitizer.categorySubtitleTag("Over/Under", "https://api.scorecastapp.com/storage/json/json_ov_un_two_five.json"))
        assertEquals("BOTH TO SCORE", BrandCopySanitizer.categorySubtitleTag("BTTS", "https://api.scorecastapp.com/storage/json/json_btts.json"))
        assertEquals("HALF / FULL TIME", BrandCopySanitizer.categorySubtitleTag("HT/FT", "https://api.scorecastapp.com/storage/json/json_htft.json"))
        assertEquals("HOME / AWAY", BrandCopySanitizer.categorySubtitleTag("Home/Away", "https://api.scorecastapp.com/storage/json/json_homeawaydraw.json"))
        assertEquals("TOP PICKS", BrandCopySanitizer.categorySubtitleTag("Daily 2 Odds", "https://api.scorecastapp.com/storage/json/json_betofday.json"))
        assertEquals("FEATURED", BrandCopySanitizer.categorySubtitleTag("Daily Bonus", "https://api.scorecastapp.com/storage/json/json_combo.json"))
        assertEquals("MULTI-MATCH", BrandCopySanitizer.categorySubtitleTag("Combo", "https://api.scorecastapp.com/storage/json/json_combo.json"))
    }

    @Test
    fun `preserves prediction labels and falls back to dash when blank`() {
        assertEquals("Home Win", BrandCopySanitizer.sanitizeOutlookValue("Home Win"))
        assertEquals("Over 2.5 Goals", BrandCopySanitizer.sanitizeOutlookValue("  Over 2.5 Goals  "))
        assertEquals("—", BrandCopySanitizer.sanitizeOutlookValue(null))
        assertEquals("—", BrandCopySanitizer.sanitizeOutlookValue("   "))
    }
}
