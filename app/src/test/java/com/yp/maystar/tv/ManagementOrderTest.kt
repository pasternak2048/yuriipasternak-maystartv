package com.yp.maystar.tv

import org.junit.Assert.assertEquals
import org.junit.Test

class ManagementOrderTest {
    @Test
    fun reorderingVisibleAppsKeepsHiddenAndUnavailableSlots() {
        val original = listOf("one", "hidden", "two", "unavailable", "three")
        val visible = setOf("one", "two", "three")
        assertEquals(
            listOf("two", "hidden", "one", "unavailable", "three"),
            moveInVisibleOrder(original, "two", -1, visible),
        )
        assertEquals(original, moveInVisibleOrder(original, "one", -1, visible))
        assertEquals(original, moveInVisibleOrder(original, "hidden", 1, visible))
    }

    @Test
    fun rowOrderDropsDeletedAndDuplicateIdsAndIncludesMissingRows() {
        val config = LauncherConfig(
            channels = listOf(Channel("cinema", "Cinema", emptyList())),
            rowOrder = listOf(ALL, "deleted", "cinema", ALL),
        )
        assertEquals(listOf(ALL, "cinema", FAVORITES, RECENT), orderedRows(config))
    }

    @Test
    fun unrankedAppsRetainCatalogOrder() {
        fun app(id: String) = LauncherApp(id, id, null, null)
        val installed = listOf(app("one"), app("two"), app("three"))
        assertEquals(
            listOf("three", "one", "two"),
            rankedApps(installed, listOf("removed", "three")).map(LauncherApp::packageName),
        )
    }

    @Test
    fun allAppsIsPinnedFirstDespiteLegacyOrderAndVisibility() {
        val config = LauncherConfig(
            channels = listOf(Channel("games", "Games", emptyList())),
            rowOrder = listOf(RECENT, "games", ALL, FAVORITES),
            hiddenRows = setOf(ALL),
        )
        assertEquals(listOf(ALL, RECENT, "games", FAVORITES), pinnedChannelOrder(config))
    }
}
