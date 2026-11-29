package com.yp.maystar.tv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LauncherConfigTest {
    @Test
    fun newConfigurationContainsNoUserAppsOrGroups() {
        val config = LauncherConfig()

        assertTrue(config.favorites.isEmpty())
        assertTrue(config.recent.isEmpty())
        assertTrue(config.hiddenApps.isEmpty())
        assertTrue(config.channels.isEmpty())
        assertEquals(listOf("favorites", "recent", "all"), config.rowOrder)
        assertEquals(SortMode.ALPHABETICAL, config.sort)
    }

    @Test
    fun relaunchMovesPackageToFrontWithoutDuplicatingIt() {
        val config = LauncherConfig(recent = listOf("first", "second", "third"))

        assertEquals(listOf("second", "first", "third"), config.withRecentLaunch("second").recent)
    }

    @Test
    fun newLaunchEvictsOnlyTheOldestHistoryEntry() {
        val history = (1..30).map { "app.$it" }
        val config = LauncherConfig(recent = history, favorites = listOf("app.30"))
        val updated = config.withRecentLaunch("app.new")

        assertEquals(listOf("app.new") + history.dropLast(1), updated.recent)
        assertFalse("app.30" in updated.recent)
        assertEquals(config.favorites, updated.favorites)
    }
}
