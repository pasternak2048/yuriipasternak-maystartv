package com.yp.maystar.tv
import org.junit.Assert.*
import org.junit.Test
class LauncherConfigTest {
    @Test fun defaultsAreUnifiedAndOptIn() {
        val config = LauncherConfig()
        assertTrue(config.hiddenApps.isEmpty())
        assertTrue(config.contentOrder.isEmpty())
        assertFalse(config.settings.grid)
        assertEquals(SortMode.ALPHABETICAL, config.sort)
    }
    @Test fun contentOrderCanMoveWithoutChangingApps() {
        val config = LauncherConfig(contentOrder = listOf("a", "b"), manualOrder = listOf("app"))
        val next = config.copy(contentOrder = moveInVisibleOrder(config.contentOrder, "b", -1, config.contentOrder.toSet()))
        assertEquals(listOf("b", "a"), next.contentOrder)
        assertEquals(config.manualOrder, next.manualOrder)
    }
}
