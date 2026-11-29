package com.yp.maystar.tv

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize

internal fun appMenuPosition(
    anchor: IntRect,
    viewport: IntSize,
    menu: IntSize,
    gap: Int,
    margin: Int,
    rtl: Boolean,
): IntOffset {
    val insetX = margin.coerceAtMost(((viewport.width - menu.width) / 2).coerceAtLeast(0))
    val insetY = margin.coerceAtMost(((viewport.height - menu.height) / 2).coerceAtLeast(0))
    val maxX = (viewport.width - menu.width - insetX).coerceAtLeast(insetX)
    val maxY = (viewport.height - menu.height - insetY).coerceAtLeast(insetY)
    val start = if (rtl) anchor.right - menu.width else anchor.left
    val below = anchor.bottom + gap
    val above = anchor.top - gap - menu.height
    val y = when {
        below <= maxY -> below
        above >= insetY -> above
        viewport.height - anchor.bottom >= anchor.top -> below
        else -> above
    }
    return IntOffset(start.coerceIn(insetX, maxX), y.coerceIn(insetY, maxY))
}
