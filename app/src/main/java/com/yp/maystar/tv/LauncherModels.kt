package com.yp.maystar.tv

import android.content.Intent
import android.graphics.drawable.Drawable

data class LauncherApp(
    val packageName: String,
    val label: String,
    val banner: Drawable?,
    val icon: Drawable?,
    internal val launchTargets: List<Intent> = emptyList(),
    internal val canUninstall: Boolean = true,
)

enum class SortMode { MANUAL, ALPHABETICAL }

data class LauncherSettings(
    val clock: Boolean = true,
    val grid: Boolean = false,
    val cardSize: Int = 1,
    val animation: Int = 1,
    val ambient: Int = 1,
)

data class LauncherConfig(
    val hiddenApps: Set<String> = emptySet(),
    val contentOrder: List<String> = emptyList(),
    val manualOrder: List<String> = emptyList(),
    val sort: SortMode = SortMode.ALPHABETICAL,
    val settings: LauncherSettings = LauncherSettings(),
)

data class LauncherState(
    val apps: List<LauncherApp> = emptyList(),
    val config: LauncherConfig = LauncherConfig(),
    val loading: Boolean = true,
    val error: Boolean = false,
    val channelsLoading: Boolean = false,
    val externalChannels: ExternalChannelResult = ExternalChannelResult.Unavailable,
)
