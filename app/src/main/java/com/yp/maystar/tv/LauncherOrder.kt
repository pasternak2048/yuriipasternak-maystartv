package com.yp.maystar.tv

internal const val FAVORITES = "favorites"
internal const val RECENT = "recent"
internal const val ALL = "all"

internal fun rankedApps(apps: List<LauncherApp>, preferred: List<String>): List<LauncherApp> {
    val ranks = preferred.withIndex().associate { it.value to it.index }
    return apps.sortedBy { ranks[it.packageName] ?: Int.MAX_VALUE }
}

internal fun orderedRows(config: LauncherConfig): List<String> {
    val valid = listOf(FAVORITES, RECENT, ALL) + config.channels.map(Channel::id)
    return (config.rowOrder + valid).filter { it in valid }.distinct()
}

internal fun pinnedChannelOrder(config: LauncherConfig): List<String> =
    listOf(ALL) + orderedRows(config).filterNot { it == ALL }

internal fun moveInVisibleOrder(
    order: List<String>,
    id: String,
    step: Int,
    visible: Set<String>,
): List<String> {
    val visibleIndices = order.indices.filter { order[it] in visible }
    val position = visibleIndices.indexOf(order.indexOf(id))
    if (position < 0 || position + step !in visibleIndices.indices) return order
    val from = visibleIndices[position]
    val to = visibleIndices[position + step]
    return order.toMutableList().apply {
        this[from] = order[to]
        this[to] = id
    }
}
