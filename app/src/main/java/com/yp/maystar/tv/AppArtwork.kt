package com.yp.maystar.tv

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.lang.ref.WeakReference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

internal data class AppArtwork(val image: ImageBitmap?, val isBanner: Boolean, val accent: Color)

internal val NeutralArtworkAccentArgb = 0xFF858585.toInt()

private data class CachedArtwork(
    val banner: WeakReference<Drawable>?,
    val icon: WeakReference<Drawable>?,
    val artwork: AppArtwork,
    val bytes: Int,
)

private data class RenderedArtwork(val bitmap: Bitmap, val accentArgb: Int)

private data class CachedAccent(
    val banner: WeakReference<Drawable>?,
    val icon: WeakReference<Drawable>?,
    val color: Color,
)

private object ArtworkCache {
    val items = object : LruCache<String, CachedArtwork>(8 * 1024 * 1024) {
        override fun sizeOf(key: String, value: CachedArtwork): Int = value.bytes
    }
    val accents = LruCache<String, CachedAccent>(512)
    val renderLock = Mutex()
}

internal fun cachedAppArtwork(app: LauncherApp): AppArtwork? = ArtworkCache.items[app.packageName]
    ?.takeIf { it.banner.matches(app.banner) && it.icon.matches(app.icon) }
    ?.artwork

private fun WeakReference<Drawable>?.matches(drawable: Drawable?): Boolean =
    if (drawable == null) this == null else this?.get() === drawable

internal fun cachedAppAccent(app: LauncherApp): Color? =
    ArtworkCache.accents[app.packageName]
        ?.takeIf { it.banner.matches(app.banner) && it.icon.matches(app.icon) }
        ?.color ?: cachedAppArtwork(app)?.accent

internal suspend fun loadAppArtwork(app: LauncherApp): AppArtwork {
    cachedAppArtwork(app)?.let { return it }
    return withContext(Dispatchers.Default) {
        ArtworkCache.renderLock.withLock {
            cachedAppArtwork(app) ?: renderArtwork(app).also { cached ->
                ArtworkCache.items.put(app.packageName, cached)
                ArtworkCache.accents.put(
                    app.packageName, CachedAccent(cached.banner, cached.icon, cached.artwork.accent),
                )
            }.artwork
        }
    }
}

private fun renderArtwork(app: LauncherApp): CachedArtwork {
    val banner = app.banner?.render(maxSize = 384, fallbackHeight = 216)
    val rendered = banner ?: app.icon?.render(maxSize = 128, fallbackHeight = 128)
    val artwork = AppArtwork(
        image = rendered?.bitmap?.asImageBitmap(),
        isBanner = banner != null,
        accent = Color(rendered?.accentArgb ?: NeutralArtworkAccentArgb),
    )
    return CachedArtwork(
        app.banner?.let(::WeakReference),
        app.icon?.let(::WeakReference),
        artwork,
        rendered?.bitmap?.allocationByteCount ?: 256,
    )
}

private fun Drawable.render(maxSize: Int, fallbackHeight: Int): RenderedArtwork? {
    val bitmap = drawBitmap(maxSize, fallbackHeight) ?: return null
    val pixels = samplePixels(bitmap)
    if (pixels.none { (it ushr 24) >= 16 }) {
        bitmap.recycle()
        return null
    }
    return RenderedArtwork(bitmap, representativeArtworkAccent(pixels))
}

private fun Drawable.drawBitmap(maxSize: Int, fallbackHeight: Int): Bitmap? {
    var bitmap: Bitmap? = null
    return try {
        val drawable = constantState?.newDrawable()?.mutate() ?: this
        val width = drawable.intrinsicWidth.takeIf { it > 0 } ?: maxSize
        val height = drawable.intrinsicHeight.takeIf { it > 0 } ?: fallbackHeight
        val scale = (maxSize.toFloat() / maxOf(width, height)).coerceAtMost(1f)
        val scaledWidth = (width * scale).roundToInt().coerceAtLeast(1)
        val scaledHeight = (height * scale).roundToInt().coerceAtLeast(1)
        val rendered = Bitmap.createBitmap(scaledWidth, scaledHeight, Bitmap.Config.ARGB_8888)
        bitmap = rendered
        val bounds = Rect(drawable.bounds)
        try {
            drawable.setBounds(0, 0, scaledWidth, scaledHeight)
            drawable.draw(Canvas(rendered))
        } finally {
            drawable.bounds = bounds
        }
        rendered
    } catch (_: RuntimeException) {
        bitmap?.recycle()
        null
    }
}

private fun samplePixels(bitmap: Bitmap): IntArray {
    val columns = minOf(32, bitmap.width)
    val rows = minOf(20, bitmap.height)
    return IntArray(columns * rows) { index ->
        val x = (2 * (index % columns) + 1) * bitmap.width / (2 * columns)
        val y = (2 * (index / columns) + 1) * bitmap.height / (2 * rows)
        bitmap.getPixel(x, y)
    }
}

internal fun representativeArtworkAccent(pixels: IntArray): Int {
    // Accumulate hue groups so distinct colors never average into gray or brown.
    val buckets = Array(12) { FloatArray(4) }
    for (pixel in pixels) {
        val alpha = (pixel ushr 24) / 255f
        if (alpha < 0.45f) continue
        val red = (pixel shr 16) and 255
        val green = (pixel shr 8) and 255
        val blue = pixel and 255
        val peak = maxOf(red, green, blue)
        val chroma = peak - minOf(red, green, blue)
        if (peak < 32 || chroma < 20 || chroma / peak.toFloat() < 0.20f) continue

        val hue = when (peak) {
            red -> (green - blue) / chroma.toFloat()
            green -> 2f + (blue - red) / chroma.toFloat()
            else -> 4f + (red - green) / chroma.toFloat()
        }
        val bucket = buckets[(hue * 2).roundToInt().mod(buckets.size)]
        val weight = alpha * (chroma / 255f) * (chroma / peak.toFloat())
        bucket[0] += weight
        bucket[1] += weight * red
        bucket[2] += weight * green
        bucket[3] += weight * blue
    }

    val dominant = buckets.maxBy { it[0] }
    val total = dominant[0]
    if (total == 0f) return NeutralArtworkAccentArgb
    val red = (dominant[1] / total).roundToInt()
    val green = (dominant[2] / total).roundToInt()
    val blue = (dominant[3] / total).roundToInt()
    return (255 shl 24) or (red shl 16) or (green shl 8) or blue
}
