package com.yp.maystar.tv

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.RectF
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector4D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.TwoWayConverter
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlin.coroutines.coroutineContext

internal val InkBlack = Color(0xFF080808)
internal val Tile = Color(0xFF242424)
internal val RaisedTile = Color(0xFF393939)
internal val Line = Color(0xFF464646)
internal val Ice = Color(0xFFF4F4F4)
internal val SecondaryInk = Color(0xFFB8B8B8)
internal val Shape = RoundedCornerShape(13.dp)

internal object LauncherDesign {
    val horizontalInset = 36.dp
    val cardGap = 14.dp
    val rowGap = 14.dp
    val cardGutter = 8.dp
    val cardRatio = 16f / 9f
    val focusStroke = 2.dp
    val focusBackingStroke = 4.dp
    val focusEasing = FastOutSlowInEasing
    const val focusMillis = 180
    const val ambientHandoffMillis = 40L
    const val ambientMillis = 360

    fun cardWidth(size: Int) = when (size) {
        0 -> 132.dp
        2 -> 204.dp
        else -> 168.dp
    }

    fun ambientAlpha(level: Int) = when (level) {
        1 -> 0.15f
        2 -> 0.23f
        3 -> 0.33f
        else -> 0f
    }
}

internal val LocalMotion = compositionLocalOf { 1 }
internal val LocalAppFocus = compositionLocalOf<(Any, LauncherApp?) -> Unit> { { _, _ -> } }

internal data class FocusedArtwork(val owner: Any, val app: LauncherApp)

private val AmbientConverter = TwoWayConverter<Color, AnimationVector4D>(
    convertToVector = { AnimationVector4D(it.red, it.green, it.blue, it.alpha) },
    convertFromVector = {
        Color(it.v1.coerceIn(0f, 1f), it.v2.coerceIn(0f, 1f), it.v3.coerceIn(0f, 1f),
            it.v4.coerceIn(0f, 1f))
    },
)

@Composable
internal fun AmbientBackdrop(focus: () -> FocusedArtwork?, enabled: Boolean, level: Int) {
    val windowFocused = LocalWindowInfo.current.isWindowFocused
    val app = if (enabled && windowFocused && level != 0) focus()?.app else null
    val strength = LauncherDesign.ambientAlpha(level)
    val motion = LocalMotion.current
    val color = remember { Animatable(Color.Transparent, AmbientConverter) }
    LaunchedEffect(app, strength, motion, enabled, windowFocused, level) {
        // A focus loss can arrive before the next gain. Keep the last rendered hue.
        if (app == null && enabled && windowFocused && level != 0 && motion != 0) {
            delay(LauncherDesign.ambientHandoffMillis)
        }
        val target = if (app == null) {
            color.value.copy(alpha = 0f)
        } else {
            (cachedAppAccent(app) ?: loadAppArtwork(app).accent).copy(alpha = strength)
        }
        coroutineContext.ensureActive()
        if (motion == 0 || level == 0) {
            color.snapTo(target)
        } else if (target != color.value) {
            color.animateTo(target, tween(LauncherDesign.ambientMillis, easing = LauncherDesign.focusEasing))
        }
    }
    val ambient = remember(color) {
        Modifier.drawWithCache {
            // The neutral gradient mask is stable for the viewport. Animation only retints the mask.
            // Rasterize the soft gradient once at low resolution. TV GPUs then
            // sample a tiny texture instead of evaluating a radial shader per pixel.
            val maskWidth = 160
            val maskHeight = (maskWidth * size.height / size.width.coerceAtLeast(1f))
                .toInt().coerceIn(1, 320)
            val mask = Bitmap.createBitmap(maskWidth, maskHeight, Bitmap.Config.ARGB_8888)
            val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    maskWidth * 0.45f,
                    maskHeight * 0.22f,
                    maxOf(maskWidth, maskHeight) * 0.7f,
                    intArrayOf(0xFFFFFFFF.toInt(), 0xA0FFFFFF.toInt(), 0x36FFFFFF, 0x00FFFFFF),
                    floatArrayOf(0f, 0.36f, 0.69f, 1f),
                    Shader.TileMode.CLAMP,
                )
            }
            Canvas(mask).drawRect(0f, 0f, maskWidth.toFloat(), maskHeight.toFloat(), maskPaint)
            val destination = RectF(0f, 0f, size.width, size.height)
            val paint = Paint(Paint.FILTER_BITMAP_FLAG)
            var previousTint = 0
            onDrawBehind {
                val current = color.value
                if (current.alpha > 0f) {
                    val tint = current.copy(alpha = 1f).toArgb()
                    if (tint != previousTint) {
                        paint.colorFilter = PorterDuffColorFilter(tint, PorterDuff.Mode.SRC_IN)
                        previousTint = tint
                    }
                    paint.alpha = (255f * current.alpha).toInt()
                    drawIntoCanvas { it.nativeCanvas.drawBitmap(mask, null, destination, paint) }
                }
            }
        }
    }
    Box(Modifier.fillMaxSize().background(InkBlack).then(ambient))
}
