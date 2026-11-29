package com.yp.maystar.tv

import android.content.Intent
import android.content.Context
import android.content.pm.ApplicationInfo
import androidx.compose.ui.graphics.Color
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.*

@Composable
internal fun HeaderControl(icon: Int, label: Int, modifier: Modifier = Modifier, click: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    IconButton(onClick = click, modifier = modifier.size(44.dp), colors = IconButtonDefaults.colors(containerColor = scheme.surfaceVariant, contentColor = scheme.onSurfaceVariant, focusedContainerColor = scheme.primary, focusedContentColor = scheme.onPrimary)) {
        Icon(painterResource(icon), stringResource(label), Modifier.size(24.dp))
    }
}

@Composable
internal fun SidePanel(title: String, page: String, back: () -> Unit, focusBack: Boolean, content: @Composable ColumnScope.() -> Unit) {
    val request = remember { FocusRequester() }
    Dialog(onDismissRequest = back, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        var entered by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { entered = true }
        val progress by animateFloatAsState(if(entered) 0f else 1f, label = "panel")
        Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.CenterEnd) {
            Column(Modifier.fillMaxHeight().fillMaxWidth(0.42f).widthIn(max = 440.dp)
                .graphicsLayer { translationX = size.width * progress }
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(24.dp)).padding(18.dp),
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

