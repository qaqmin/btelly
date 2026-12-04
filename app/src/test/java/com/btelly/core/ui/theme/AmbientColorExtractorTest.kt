package com.btelly.core.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AmbientColorExtractorTest {

    @Test
    fun `extractDominantColor prefers vibrant subject over black and gray background`() {
        val darkGray = 0xFF101010.toInt()
        val warmOrange = 0xFFE66A20.toInt()
        val pixels = IntArray(64) { idx ->
            if (idx < 48) darkGray else warmOrange
        }

        val extracted = AmbientColorExtractor.extractDominantColor(
            pixels = pixels,
            fallbackAccent = 0xFF00C2A8.toInt()
        )

        val r = (extracted ushr 16) and 0xFF
        val g = (extracted ushr 8) and 0xFF
        val b = extracted and 0xFF
        assertTrue("Expected warm red/orange dominance, got r=$r g=$g b=$b", r > g && g > b)
    }

    @Test
    fun `extractDominantColor falls back to accent on empty or pure monochrome frame`() {
        val fallback = 0xFF00C2A8.toInt()
        assertEquals(fallback, AmbientColorExtractor.extractDominantColor(IntArray(0), fallback))

        val allBlack = IntArray(64) { 0xFF050505.toInt() }
        assertEquals(fallback, AmbientColorExtractor.extractDominantColor(allBlack, fallback))

        val allWhite = IntArray(64) { 0xFFFAFAFA.toInt() }
        assertEquals(fallback, AmbientColorExtractor.extractDominantColor(allWhite, fallback))
    }

    @Test
    fun `computeAmbientPalette clamps brightness for dark themes and fades to transparent edge`() {
        val brightNeonYellow = 0xFFFFFF00.toInt()
        val darkSurface = 0xFF0C0F16.toInt()

        val palette = AmbientColorExtractor.computeAmbientPalette(brightNeonYellow, darkSurface)

        val hotspotAlpha = (palette.hotspotColor ushr 24) and 0xFF
        val midAlpha = (palette.midColor ushr 24) and 0xFF
        val edgeAlpha = (palette.edgeColor ushr 24) and 0xFF

        assertTrue("Hotspot should be semi-transparent on dark theme", hotspotAlpha in 0x50..0x90)
        assertTrue("Mid stop should be softer than hotspot", midAlpha in 1 until hotspotAlpha)
        assertEquals("Edge stop must be fully transparent", 0, edgeAlpha)

        val hsv = FloatArray(3)
        AmbientColorExtractor.rgbToHsv(
            (palette.hotspotColor ushr 16) and 0xFF,
            (palette.hotspotColor ushr 8) and 0xFF,
            palette.hotspotColor and 0xFF,
            hsv
        )
        assertTrue("Dark theme hotspot value must be clamped <= 0.50, got ${hsv[2]}", hsv[2] <= 0.50f)
    }

    @Test
    fun `computeAmbientPalette produces soft pastel tint on light themes`() {
        val deepBlue = 0xFF0A24A8.toInt()
        val lightSurface = 0xFFF3F5F9.toInt()

        assertFalse(AmbientColorExtractor.isDarkColor(lightSurface))
        val palette = AmbientColorExtractor.computeAmbientPalette(deepBlue, lightSurface)

        val hotspotAlpha = (palette.hotspotColor ushr 24) and 0xFF
        val edgeAlpha = (palette.edgeColor ushr 24) and 0xFF
        assertTrue("Light theme hotspot should be subtle", hotspotAlpha in 0x25..0x60)
        assertEquals(0, edgeAlpha)

        val hsv = FloatArray(3)
        AmbientColorExtractor.rgbToHsv(
            (palette.hotspotColor ushr 16) and 0xFF,
            (palette.hotspotColor ushr 8) and 0xFF,
            palette.hotspotColor and 0xFF,
            hsv
        )
        assertTrue("Light theme tint should stay bright pastel >= 0.72, got ${hsv[2]}", hsv[2] >= 0.72f)
    }
}
