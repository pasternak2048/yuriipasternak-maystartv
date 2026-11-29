package com.yp.maystar.tv

internal enum class MoveDirection { LEFT, RIGHT, UP, DOWN }

internal fun reorderAppDraft(order: List<String>, id: String, direction: MoveDirection, columns: Int): List<String> {
    val from = order.indexOf(id)
    if (from < 0) return order
    val to = when (direction) {
        MoveDirection.LEFT -> if (columns > 0 && from % columns == 0) from else from - 1
        MoveDirection.RIGHT -> if (columns > 0 && from % columns == columns - 1) from else from + 1
        MoveDirection.UP -> if (columns > 0) from - columns else from
        MoveDirection.DOWN -> if (columns > 0) from + columns else from
    }
    if (to !in order.indices || to == from) return order
    return order.toMutableList().apply { this[from] = order[to]; this[to] = id }
}

internal fun mergeVisibleDraft(previous: List<String>, draft: List<String>): List<String> {
    val visible = draft.toSet()
    val replacement = draft.distinct().iterator()
    return (previous + draft).distinct().map {
        if (it in visible && replacement.hasNext()) replacement.next() else it
    }
}

/** Only reposition the lazy viewport after the moving item's destination leaves its visible bounds. */
internal fun viewportScrollAnchor(
    destination: Int,
    fullyVisible: List<Int>,
    columns: Int = 1,
    leadingFullSpan: Int = 0,
): Int? {
    fun line(index: Int) = if (index < leadingFullSpan) index else
        leadingFullSpan + (index - leadingFullSpan) / columns
    fun start(line: Int) = if (line < leadingFullSpan) line else
        leadingFullSpan + (line - leadingFullSpan) * columns

    val target = line(destination)
    val first = fullyVisible.minOrNull()?.let(::line) ?: return start(target)
    val last = fullyVisible.maxOrNull()?.let(::line) ?: return start(target)
    return when {
        target in first..last -> null
        target > last -> start(first + target - last)
        else -> start(target)
    }
}
