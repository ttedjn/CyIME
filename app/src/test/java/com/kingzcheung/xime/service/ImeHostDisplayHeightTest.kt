package com.kingzcheung.xime.service

import org.junit.Assert.assertEquals
import org.junit.Test

class ImeHostDisplayHeightTest {

    @Test
    fun landscapeIgnoresStalePortraitDecorAndMetricsHeight() {
        val h = resolveHostDisplayHeightPx(
            displayMetricsWidthPx = 1080,
            displayMetricsHeightPx = 2400,
            decorHeightPx = 2400,
            realDisplayWidthPx = 2400,
            realDisplayHeightPx = 1080,
            isLandscape = true,
        )
        assertEquals(1080, h)
    }

    @Test
    fun landscapeStillHonorsLargerExternalDexDisplay() {
        val h = resolveHostDisplayHeightPx(
            displayMetricsWidthPx = 1080,
            displayMetricsHeightPx = 2400,
            decorHeightPx = 1440,
            realDisplayWidthPx = 2560,
            realDisplayHeightPx = 1440,
            isLandscape = true,
        )
        assertEquals(1440, h)
    }

    @Test
    fun portraitUsesFullTallDimension() {
        val h = resolveHostDisplayHeightPx(
            displayMetricsWidthPx = 1080,
            displayMetricsHeightPx = 2400,
            decorHeightPx = 2300,
            realDisplayWidthPx = 1080,
            realDisplayHeightPx = 2400,
            isLandscape = false,
        )
        assertEquals(2400, h)
    }

    @Test
    fun landscapeFallsBackToOrientedMetricsWhenRealDisplayUnavailable() {
        val h = resolveHostDisplayHeightPx(
            displayMetricsWidthPx = 1080,
            displayMetricsHeightPx = 2340,
            decorHeightPx = 2340,
            realDisplayWidthPx = 0,
            realDisplayHeightPx = 0,
            isLandscape = true,
        )
        assertEquals(1080, h)
    }
}
