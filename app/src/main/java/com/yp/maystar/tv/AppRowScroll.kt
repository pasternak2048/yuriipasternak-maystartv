package com.yp.maystar.tv

/**
 * Target a consistent focus line in the horizontal viewport. The LazyRow owns
 * scrolling and clamps movement to its actual content boundaries.
 * All values are in pixels, independent of the animated artwork scale.
 */
internal fun appRowScrollDistance(offset: Float, itemSize: Float, viewport: Float): Float {
    if (viewport <= 0f || itemSize <= 0f) return 0f
    val target = (viewport * 0.30f - itemSize * 0.5f)
        .coerceIn(0f, (viewport - itemSize).coerceAtLeast(0f))
    return offset - target
}
