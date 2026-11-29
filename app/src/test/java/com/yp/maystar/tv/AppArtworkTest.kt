package com.yp.maystar.tv

import org.junit.Assert.assertEquals
import org.junit.Test

class AppArtworkTest {
    @Test
    fun transparentAndMonochromePixelsReturnNeutralGray() {
        val artwork = intArrayOf(0x00FF0000, 0x11FF2200, 0xFF777777.toInt(), -1)

        assertEquals(NeutralArtworkAccentArgb, representativeArtworkAccent(artwork))
    }

    @Test
    fun saturatedBrandMarkSurvivesBlackAndWhiteBackground() {
        val red = 0xFFFF1428.toInt()
        val artwork = IntArray(100) { index ->
            when {
                index < 50 -> 0xFF101010.toInt()
                index < 96 -> -1
                else -> red
            }
        }

        assertEquals(red, representativeArtworkAccent(artwork))
    }

    @Test
    fun multicolorArtworkKeepsTheDominantHue() {
        val green = 0xFF3ADE70.toInt()
        val blue = 0xFF4283F5.toInt()
        val artwork = intArrayOf(green, green, green, blue)

        assertEquals(green, representativeArtworkAccent(artwork))
    }

    @Test
    fun defaultAmbientIntensityIsSubtle() {
        assertEquals(1, LauncherSettings().ambient)
    }
}
