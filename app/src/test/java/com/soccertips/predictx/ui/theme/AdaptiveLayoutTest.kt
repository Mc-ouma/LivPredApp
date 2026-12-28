package com.soccertips.predictx.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptiveLayoutTest {

    @Test
    fun `compact phone uses bottom navigation and single-column match list`() {
        val phone = computeFultraLayout(widthDp = 390, heightDp = 844)
        assertEquals(FultraWidthSizeClass.COMPACT, phone.widthClass)
        assertFalse(phone.useNavigationRail)
        assertFalse(phone.useTwoPaneFixtureDetails)
        assertEquals(2, phone.categoryGridColumns)
        assertEquals(1, phone.matchGridColumns)
    }

    @Test
    fun `unfolded foldable uses navigation rail and multi-column grids`() {
        val foldable = computeFultraLayout(widthDp = 673, heightDp = 841)
        assertEquals(FultraWidthSizeClass.MEDIUM, foldable.widthClass)
        assertTrue(foldable.useNavigationRail)
        assertFalse(foldable.useTwoPaneFixtureDetails)
        assertEquals(3, foldable.categoryGridColumns)
        assertEquals(2, foldable.matchGridColumns)
    }

    @Test
    fun `tablet and Android XR spatial panel enable two-pane details and wide grids`() {
        val xrPanel = computeFultraLayout(widthDp = 1280, heightDp = 720)
        assertEquals(FultraWidthSizeClass.EXPANDED, xrPanel.widthClass)
        assertTrue(xrPanel.useNavigationRail)
        assertTrue(xrPanel.useTwoPaneFixtureDetails)
        assertEquals(4, xrPanel.categoryGridColumns)
        assertEquals(3, xrPanel.matchGridColumns)
    }
}
