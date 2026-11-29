package com.yp.maystar.tv

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.darkColorScheme

/** Public Android dynamic palette, not private Google TV resources. */
@Composable
internal fun MaystarTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    // Read configuration so changes to system resource overlays invalidate composition.
    LocalConfiguration.current
    fun tone(id: Int, fallback: Color): Color =
        if (Build.VERSION.SDK_INT >= 31) {
            try { Color(context.getColor(id)) }
            catch (_: android.content.res.Resources.NotFoundException) { fallback }
        } else fallback
    val scheme = darkColorScheme(
        primary = tone(android.R.color.system_accent1_100, Color(0xFFB8DDE0)),
        onPrimary = tone(android.R.color.system_accent1_900, Color(0xFF142B2D)),
        secondary = tone(android.R.color.system_accent2_200, Color(0xFFADC9CC)),
        onSecondary = tone(android.R.color.system_accent2_900, Color(0xFF142B2D)),
        background = InkBlack,
        onBackground = tone(android.R.color.system_neutral1_50, Ice),
        surface = tone(android.R.color.system_neutral2_900, Color(0xFF203335)),
        onSurface = tone(android.R.color.system_neutral1_50, Ice),
        surfaceVariant = tone(android.R.color.system_neutral2_800, Color(0xFF30474A)),
        onSurfaceVariant = tone(android.R.color.system_neutral2_100, Ice),
        outline = tone(android.R.color.system_neutral2_400, Line),
    )
    MaterialTheme(colorScheme = scheme, content = content)
}
