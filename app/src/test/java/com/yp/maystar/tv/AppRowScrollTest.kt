package com.yp.maystar.tv

import org.junit.Assert.assertEquals
import org.junit.Test

class AppRowScrollTest {
    @Test fun alignedCardDoesNotScroll() {
        assertEquals(0f, appRowScrollDistance(200f, 200f, 1000f), 0.001f)
    }
    @Test fun nextAndPreviousCardsScrollByOneSlot() {
        assertEquals(214f, appRowScrollDistance(414f, 200f, 1000f), 0.001f)
        assertEquals(-214f, appRowScrollDistance(-14f, 200f, 1000f), 0.001f)
    }
    @Test fun wideCardNeverTargetsNegativeLeadingEdge() {
        assertEquals(60f, appRowScrollDistance(60f, 800f, 1000f), 0.001f)
        assertEquals(60f, appRowScrollDistance(60f, 1200f, 1000f), 0.001f)
    }
    @Test fun unmeasuredViewportDoesNotScroll() {
        assertEquals(0f, appRowScrollDistance(100f, 200f, 0f), 0.001f)
        assertEquals(0f, appRowScrollDistance(100f, 0f, 1000f), 0.001f)
    }
}
