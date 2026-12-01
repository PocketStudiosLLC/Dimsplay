package io.github.malverma.dimsplay.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DimLevelTest {
    @Test
    fun zeroLevelIsFullyTransparent() {
        assertEquals(0f, overlayAlpha(0), 0f)
    }

    @Test
    fun fullLevelMapsToTouchSafeCap() {
        assertEquals(MAX_OVERLAY_ALPHA, overlayAlpha(MAX_LEVEL), 0f)
        assertTrue(overlayAlpha(MAX_LEVEL) <= 0.8f)
    }

    @Test
    fun levelScalesLinearly() {
        assertEquals(0.4f, overlayAlpha(50), 1e-6f)
        assertEquals(0.32f, overlayAlpha(40), 1e-6f)
    }

    @Test
    fun outOfRangeLevelsAreClamped() {
        assertEquals(0f, overlayAlpha(-20), 0f)
        assertEquals(MAX_OVERLAY_ALPHA, overlayAlpha(250), 0f)
    }

    @Test
    fun noFilterIsPlainBlackDim() {
        val look = overlayLook(50, ScreenFilter.OFF, 100)
        assertEquals(0xFF000000.toInt(), look.color)
        assertEquals(overlayAlpha(50), look.alpha, 1e-6f)
    }

    @Test
    fun filterWithoutDimIsPureTint() {
        val look = overlayLook(0, ScreenFilter.RED_LIGHT, 50)
        assertEquals(0xFFFF0000.toInt(), look.color)
        assertEquals(0.4f, look.alpha, 1e-6f)
    }

    @Test
    fun dimDarkensTheTint() {
        // Tint 0.4 under black 0.4: alpha 1 - 0.6 * 0.6 = 0.64, tint share 0.6 * 0.4 / 0.64 = 0.375.
        val look = overlayLook(50, ScreenFilter.RED_LIGHT, 50)
        assertEquals(0.64f, look.alpha, 1e-6f)
        assertEquals(0xFF600000.toInt(), look.color)
    }

    @Test
    fun combinedAlphaStaysTouchSafe() {
        ScreenFilter.entries.forEach { filter ->
            assertTrue(overlayLook(MAX_LEVEL, filter, MAX_LEVEL).alpha <= MAX_OVERLAY_ALPHA)
        }
    }

    @Test
    fun nothingToDrawIsTransparent() {
        assertEquals(0f, overlayLook(0, ScreenFilter.BLUE_LIGHT, 0).alpha, 0f)
        assertEquals(0f, overlayLook(0, ScreenFilter.OFF, 100).alpha, 0f)
    }
}
