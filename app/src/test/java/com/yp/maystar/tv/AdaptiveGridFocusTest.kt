package com.yp.maystar.tv

import org.junit.Assert.*
import org.junit.Test

class AdaptiveGridFocusTest {
    @Test fun fiveCardsFitAtTypicalTvViewport() {
        assertEquals(5, adaptiveAppColumns(888f, 168f, 14f))
    }
    @Test fun noExcessiveShrink() {
        assertEquals(4, adaptiveAppColumns(760f, 168f, 14f))
    }
    @Test fun exactFitAndNarrowViewport() {
        assertEquals(5, adaptiveAppColumns(896f, 168f, 14f))
        assertEquals(1, adaptiveAppColumns(80f, 168f, 14f))
    }
    @Test fun focusSurvivesReordering() {
        assertEquals("b", preferenceFocusTarget(listOf("b", "a"), "b", 1))
    }
    @Test fun removedEntryChoosesNeighbor() {
        assertEquals("c", preferenceFocusTarget(listOf("a", "c"), "b", 1))
        assertEquals("a", preferenceFocusTarget(listOf("a"), "b", 1))
        assertNull(preferenceFocusTarget(emptyList(), "b", 1))
    }
}
