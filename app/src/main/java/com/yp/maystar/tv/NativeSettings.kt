package com.yp.maystar.tv

import android.content.Intent
import android.provider.Settings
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
    IconButton(onClick = click, modifier = modifier.size(44.dp)) {
        Icon(painterResource(icon), stringResource(label), Modifier.size(24.dp))
    }
}

@Composable
internal fun SidePanel(title: String, page: String, back: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val request = remember { FocusRequester() }
    Dialog(onDismissRequest = back, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        var entered by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { entered = true }
        val progress by animateFloatAsState(if(entered) 0f else 1f, label = "panel")
        Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.CenterEnd) {
            Column(Modifier.fillMaxHeight().widthIn(max = 380.dp).fillMaxWidth(0.44f)
                .graphicsLayer { translationX = size.width * progress }
                .background(Tile, RoundedCornerShape(20.dp)).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    HeaderControl(R.drawable.may_back, R.string.back, Modifier.focusRequester(request), back)
                    Text(title, style = MaterialTheme.typography.headlineSmall)
                }
                LaunchedEffect(page) { androidx.compose.runtime.withFrameNanos {}; request.requestFocus() }
                content()
            }
        }
    }
}

@Composable
internal fun SystemQuickPanel(dismiss: () -> Unit, fullSettings: () -> Unit, account: () -> Unit, failed: () -> Unit) {
    val context = LocalContext.current
    val choices = remember(context) {
        listOf(
            Triple(Settings.ACTION_WIFI_SETTINGS, R.string.may_wifi, R.drawable.may_wifi),
            Triple(Settings.ACTION_BLUETOOTH_SETTINGS, R.string.may_bluetooth, R.drawable.may_bluetooth),
            Triple(Settings.ACTION_DISPLAY_SETTINGS, R.string.may_display, R.drawable.may_home),
            Triple(Settings.ACTION_SOUND_SETTINGS, R.string.may_sound, R.drawable.may_sound),
            Triple(Settings.ACTION_ACCESSIBILITY_SETTINGS, R.string.may_accessibility, R.drawable.may_info),
            Triple(Settings.ACTION_DREAM_SETTINGS, R.string.may_screensaver, R.drawable.may_palette),
        ).filter { (action, _, _) -> Intent(action).resolveActivity(context.packageManager) != null }
    }
    SidePanel(stringResource(R.string.system_settings), "system", dismiss) {
        Text(stringResource(R.string.may_system_shortcuts), style = MaterialTheme.typography.bodySmall)
        Button(onClick = fullSettings, modifier = Modifier.fillMaxWidth()) { Icon(painterResource(R.drawable.may_settings), null); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.may_all_settings)) }
        choices.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (action, label, icon) ->
                    Button(onClick = {
                        try { context.startActivity(Intent(action)); dismiss() }
                        catch (_: android.content.ActivityNotFoundException) { failed() }
                        catch (_: SecurityException) { failed() }
                    }, modifier = Modifier.weight(1f)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(painterResource(icon), null, Modifier.size(24.dp))
                            Text(stringResource(label), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
        Button(onClick = account, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.system_accounts)) }
    }
}
