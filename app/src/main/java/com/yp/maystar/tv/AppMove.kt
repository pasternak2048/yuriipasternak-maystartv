package com.yp.maystar.tv

internal enum class MoveDirection { LEFT, RIGHT, UP, DOWN }

internal fun reorderAppDraft(order: List<String>, id: String, direction: MoveDirection, columns: Int): List<String> {
    val from = order.indexOf(id)
    if (from < 0) return order
    val to = when (direction) {
        MoveDirection.LEFT -> from - 1
        MoveDirection.RIGHT -> from + 1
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
