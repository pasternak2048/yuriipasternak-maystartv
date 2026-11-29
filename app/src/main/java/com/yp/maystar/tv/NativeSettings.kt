package com.yp.maystar.tv

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.platform.LocalView
import android.view.WindowManager
import androidx.tv.material3.*

@Composable
internal fun HeaderControl(icon: Int, label: Int, modifier: Modifier = Modifier, click: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    IconButton(onClick = click, modifier = modifier.size(44.dp), scale = IconButtonDefaults.scale(focusedScale = 1f, pressedScale = 1f), colors = IconButtonDefaults.colors(containerColor = scheme.surfaceVariant, contentColor = scheme.onSurfaceVariant, focusedContainerColor = scheme.primary, focusedContentColor = scheme.onPrimary)) {
        Icon(painterResource(icon), stringResource(label), Modifier.size(24.dp))
    }
}

@Composable
internal fun SidePanel(title: String, page: String, back: () -> Unit, focusBack: Boolean, content: @Composable ColumnScope.() -> Unit) {
    val request = remember { FocusRequester() }
    Dialog(onDismissRequest = back, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        val motion = LocalMotion.current
        SideEffect {
            window?.apply {
                // Android WindowManager owns both transitions, including dismissal.
                setWindowAnimations(if (motion == 0) 0 else R.style.MaystarPanelWindowAnimation)
                addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                setDimAmount(0.32f)
            }
        }
        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterEnd) {
            // Stock dashboard proportions estimated from the supplied TV screenshots.
            // Use the full viewport once, rather than chaining fractional width constraints.
            val edge = maxWidth * 0.025f
            val vertical = maxHeight * 0.045f
            val width = (maxWidth * 0.30f).coerceIn(280.dp, 420.dp)
                .coerceAtMost((maxWidth - edge * 2).coerceAtLeast(1.dp))
            Column(Modifier.padding(end = edge, top = vertical, bottom = vertical)
                .width(width).fillMaxHeight()
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(22.dp)).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    HeaderControl(R.drawable.may_back, R.string.back, Modifier.focusRequester(request), back)
                    Text(title, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleLarge, maxLines = 2)
                }
                LaunchedEffect(page, focusBack) { if (focusBack) { androidx.compose.runtime.withFrameNanos {}; request.requestFocus() } }
                content()
            }
        }
    }
}

