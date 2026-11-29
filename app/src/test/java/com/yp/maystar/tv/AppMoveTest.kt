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

    @Test fun gridDoesNotWrapLeftOrRightAtRowEdges() {
        val order = listOf("a", "b", "c", "d", "e", "f")
        assertEquals(order, reorderAppDraft(order, "d", MoveDirection.LEFT, 3))
        assertEquals(order, reorderAppDraft(order, "c", MoveDirection.RIGHT, 3))
    }

    @Test fun cancelLeavesOriginalOrderAndRapidConfirmationUsesLatestDraft() {
        val original = listOf("a", "b", "c", "d")
        val first = reorderAppDraft(original, "a", MoveDirection.RIGHT, 0)
        val second = reorderAppDraft(first, "a", MoveDirection.RIGHT, 0)
        assertEquals(listOf("a", "b", "c", "d"), original)
        assertEquals(
            listOf("b", "hidden", "c", "a", "d"),
            mergeVisibleDraft(listOf("a", "hidden", "b", "c", "d"), second),
        )
    }

    @Test fun gridScrollRevealsAWholeNewLineAfterFullSpanHeader() {
        val visible = (5..12).toList()
        assertEquals(null, viewportScrollAnchor(10, visible, 4, leadingFullSpan = 1))
        assertEquals(9, viewportScrollAnchor(13, visible, 4, leadingFullSpan = 1))
        assertEquals(1, viewportScrollAnchor(4, visible, 4, leadingFullSpan = 1))
        assertEquals(5, viewportScrollAnchor(8, emptyList(), 4, leadingFullSpan = 1))
    }
}
