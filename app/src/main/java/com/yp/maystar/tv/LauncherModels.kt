package com.yp.maystar.tv

import android.content.Intent
import android.graphics.drawable.Drawable

data class LauncherApp(
    val packageName: String,
    val label: String,
    val banner: Drawable?,
    val icon: Drawable?,
    internal val launchTargets: List<Intent> = emptyList(),
)

data class Channel(
    val id: String,
    val name: String,
    val apps: List<String>,
    val hidden: Boolean = false,
)

enum class SortMode { MANUAL, ALPHABETICAL, RECENT }

data class LauncherSettings(
    val clock: Boolean = true,
    val recents: Boolean = true,
    val cardSize: Int = 1,
    val animation: Int = 1,
    val ambient: Int = 1,
)

data class LauncherConfig(
    val favorites: List<String> = emptyList(),
    val recent: List<String> = emptyList(),
    val hiddenApps: Set<String> = emptySet(),
    val channels: List<Channel> = emptyList(),
    val rowOrder: List<String> = listOf("favorites", "recent", "all"),
    val hiddenRows: Set<String> = emptySet(),
    val manualOrder: List<String> = emptyList(),
    val sort: SortMode = SortMode.ALPHABETICAL,
    val settings: LauncherSettings = LauncherSettings(),
) {
    internal fun withRecentLaunch(packageName: String): LauncherConfig =
        copy(recent = (listOf(packageName) + recent.filterNot { it == packageName }).take(30))
}

data class LauncherState(
    val apps: List<LauncherApp> = emptyList(),
    val config: LauncherConfig = LauncherConfig(),
    val loading: Boolean = true,
    val error: Boolean = false,
    val externalChannels: ExternalChannelResult = ExternalChannelResult.Unavailable,
)
