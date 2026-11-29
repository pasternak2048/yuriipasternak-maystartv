package com.yp.maystar.tv

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import org.junit.Assert.assertEquals
import org.junit.Test

class AppMenuPositionTest {
    private val viewport = IntSize(960, 540)
    private val menu = IntSize(192, 192)

    @Test
    fun opensBelowAnchorAndClampsHorizontalEdges() {
        assertEquals(
            IntOffset(756, 166),
            appMenuPosition(IntRect(830, 80, 960, 160), viewport, menu, gap = 6, margin = 12, rtl = false),
        )
        assertEquals(
            IntOffset(12, 166),
            appMenuPosition(IntRect(0, 80, 100, 160), viewport, menu, gap = 6, margin = 12, rtl = true),
        )
    }

    @Test
    fun flipsAboveBottomEdge() {
        assertEquals(
            IntOffset(300, 216),
            appMenuPosition(IntRect(300, 414, 464, 506), viewport, menu, gap = 6, margin = 12, rtl = false),
        )
    }
}
