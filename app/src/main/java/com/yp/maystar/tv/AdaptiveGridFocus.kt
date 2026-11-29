package com.yp.maystar.tv

import kotlin.math.floor

/** Preserve the nominal size, allowing up to 12% shrink to fit one additional column. */
internal fun adaptiveAppColumns(available: Float, nominal: Float, gap: Float): Int {
    if (available <= 0f || nominal <= 0f || gap < 0f) return 1
    val normal = floor((available + gap) / (nominal + gap)).toInt().coerceAtLeast(1)
    val next = normal + 1
    val fitted = (available - gap * (next - 1)) / next
    return if (fitted >= nominal * 0.88f) next else normal
}

internal fun preferenceFocusTarget(ids: List<String>, previous: String?, previousIndex: Int): String? {
    if (previous != null && previous in ids) return previous
    return if (ids.isEmpty()) null else ids[previousIndex.coerceIn(0, ids.lastIndex)]
}
