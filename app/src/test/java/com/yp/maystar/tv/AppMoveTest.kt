package com.yp.maystar.tv
import org.junit.Assert.assertEquals
import org.junit.Test

class AppMoveTest {
    @Test fun horizontalAndVerticalSwaps() {
        val order = listOf("a", "b", "c", "d", "e", "f")
        assertEquals(listOf("a", "c", "b", "d", "e", "f"), reorderAppDraft(order, "b", MoveDirection.RIGHT, 3))
        assertEquals(listOf("a", "e", "c", "d", "b", "f"), reorderAppDraft(order, "b", MoveDirection.DOWN, 3))
    }
    @Test fun invalidMovesDoNothing() {
        val order = listOf("a", "b")
        assertEquals(order, reorderAppDraft(order, "a", MoveDirection.LEFT, 0))
        assertEquals(order, reorderAppDraft(order, "b", MoveDirection.DOWN, 2))
    }
    @Test fun hiddenSlotsSurviveCommit() {
        assertEquals(listOf("b", "hidden", "a"), mergeVisibleDraft(listOf("a", "hidden", "b"), listOf("b", "a")))
    }
}
