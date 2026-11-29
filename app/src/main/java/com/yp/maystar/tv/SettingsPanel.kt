package com.yp.maystar.tv

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.Button
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

import androidx.compose.ui.res.painterResource
import androidx.tv.material3.Icon

private data class Preference(val id: String, val icon: Int, val title: String, val detail: String = "", val action: () -> Unit)

@Composable
internal fun SettingsPanel(state: LauncherState, update: ((LauncherConfig) -> LauncherConfig) -> Unit,
    dismiss: () -> Unit, refresh: () -> Unit, requestAccess: () -> Unit) {
    var page by remember { mutableStateOf("root") }
    val config = state.config
    val settings = config.settings
    val channels = (state.externalChannels as? ExternalChannelResult.Available)?.channels.orEmpty()
    val entries = mutableListOf<Preference>()
    @Composable fun add(id: String, icon: Int, label: Int, detail: String = "", action: () -> Unit) {
        entries += Preference(id, icon, stringResource(label), detail, action)
    }
    fun change(f: (LauncherSettings) -> LauncherSettings) { update { it.copy(settings = f(it.settings)) } }
    fun back() { page = when(page) { "root" -> { dismiss(); "root" }; "hidden", "layout", "order" -> "apps"; "discover", "diagnostics" -> "channels"; "size", "motion", "ambient" -> "appearance"; else -> "root" } }
    val sizes = listOf(R.string.compact, R.string.standard, R.string.large)
    val motion = listOf(R.string.motion_off, R.string.motion_subtle, R.string.motion_full)
    val ambient = listOf(R.string.off, R.string.ambient_subtle, R.string.ambient_medium, R.string.ambient_strong)
    when(page) {
        "root" -> {
            add("apps", R.drawable.may_apps, R.string.all_apps, stringResource(if(settings.grid) R.string.may_grid else R.string.may_horizontal)) { page = "apps" }
            add("channels", R.drawable.may_channels, R.string.channels, config.contentOrder.size.toString()) { page = "channels" }
            add("appearance", R.drawable.may_palette, R.string.may_appearance) { page = "appearance" }
            add("home", R.drawable.may_home, R.string.may_home) { page = "home" }
            add("about", R.drawable.may_info, R.string.may_about) { page = "about" }
        }
        "apps" -> {
            add("layout", R.drawable.may_apps, R.string.may_layout, stringResource(if(settings.grid) R.string.may_grid else R.string.may_horizontal)) { page = "layout" }
            add("order", R.drawable.may_tune, R.string.may_order, stringResource(if(config.sort == SortMode.MANUAL) R.string.may_manual else R.string.may_alphabetical)) { page = "order" }
            add("hidden", R.drawable.may_apps, R.string.hidden_apps) { page = "hidden" }
        }
        "layout" -> listOf(false to R.string.may_horizontal, true to R.string.may_grid).forEach { (grid, label) ->
            add("layout:$grid", if(settings.grid == grid) R.drawable.may_checked else R.drawable.may_unchecked, label) { change { it.copy(grid = grid) } }
        }
        "order" -> listOf(SortMode.MANUAL to R.string.may_manual, SortMode.ALPHABETICAL to R.string.may_alphabetical).forEach { (sort, label) ->
            add(sort.name, if(config.sort == sort) R.drawable.may_checked else R.drawable.may_unchecked, label) { update { it.copy(sort = sort) } }
        }
        "hidden" -> state.apps.filter { it.packageName in config.hiddenApps }.forEach { app ->
            entries += Preference(app.packageName, R.drawable.may_add, app.label, stringResource(R.string.show_app)) { update { it.copy(hiddenApps = it.hiddenApps - app.packageName) } }
        }
        "channels" -> {
            add("discover", R.drawable.may_add, R.string.may_add_channel) { page = "discover"; requestAccess() }
            add("refresh", R.drawable.may_refresh, R.string.may_refresh_channels, if(state.channelsLoading) stringResource(R.string.loading_apps) else "") { refresh() }
            add("diagnostics", R.drawable.may_info, R.string.may_diagnostics) { page = "diagnostics" }
            config.contentOrder.forEachIndexed { index, id ->
                val title = channels.firstOrNull { it.id == id }?.name ?: id
                entries += Preference("remove:$id", R.drawable.may_remove, stringResource(R.string.may_remove, title)) { update { it.copy(contentOrder = it.contentOrder - id) } }
                for ((step, label) in listOf(-1 to R.string.may_up, 1 to R.string.may_down)) if(index + step in config.contentOrder.indices) {
                    entries += Preference("move:$step:$id", R.drawable.may_tune, stringResource(label, title)) { update { it.copy(contentOrder = moveInVisibleOrder(it.contentOrder, id, step, it.contentOrder.toSet())) } }
                }
            }
        }
        "discover" -> {
            if ((state.externalChannels as? ExternalChannelResult.Failed)?.reason == "permission") {
                add("permission", R.drawable.may_info, R.string.may_grant_channels) { requestAccess() }
            }
            channels.filterNot { it.id in config.contentOrder }.filter { it.programs.isNotEmpty() }.forEach { channel ->
            val source = state.apps.firstOrNull { it.packageName == channel.sourcePackage }?.label ?: channel.sourcePackage
            entries += Preference(channel.id, R.drawable.may_add, channel.name, source) { update { it.copy(contentOrder = (it.contentOrder + channel.id).distinct()) } }
        }
        }
        "appearance" -> {
            add("size", R.drawable.may_apps, R.string.may_size_label, stringResource(sizes[settings.cardSize])) { page = "size" }
            add("motion", R.drawable.may_tune, R.string.may_motion_label, stringResource(motion[settings.animation])) { page = "motion" }
            add("ambient", R.drawable.may_palette, R.string.may_ambient_label, stringResource(ambient[settings.ambient])) { page = "ambient" }
        }
        "size", "motion", "ambient" -> {
            val choices = when(page) { "size" -> sizes; "motion" -> motion; else -> ambient }
            val current = when(page) { "size" -> settings.cardSize; "motion" -> settings.animation; else -> settings.ambient }
            choices.forEachIndexed { index, label ->
                add("choice:$index", if(current == index) R.drawable.may_checked else R.drawable.may_unchecked, label) {
                    change { when(page) { "size" -> it.copy(cardSize = index); "motion" -> it.copy(animation = index); else -> it.copy(ambient = index) } }
                }
            }
        }
        "home" -> add("clock", if(settings.clock) R.drawable.may_checked else R.drawable.may_unchecked, R.string.clock, stringResource(if(settings.clock) R.string.on else R.string.off)) { change { it.copy(clock = !it.clock) } }
    }
    val title = when(page) { "root" -> R.string.launcher_preferences; "apps" -> R.string.all_apps; "channels" -> R.string.channels; "discover" -> R.string.may_add_channel; "diagnostics" -> R.string.may_diagnostics; "appearance" -> R.string.may_appearance; "home" -> R.string.may_home; "hidden" -> R.string.hidden_apps; "layout" -> R.string.may_layout; "order" -> R.string.may_order; "size" -> R.string.may_size_label; "motion" -> R.string.may_motion_label; "ambient" -> R.string.may_ambient_label; else -> R.string.may_about }
    SidePanel(stringResource(title), page, ::back) {
        if(page == "diagnostics") {
            val reason = (state.externalChannels as? ExternalChannelResult.Failed)?.reason
            Text("Android API ${android.os.Build.VERSION.SDK_INT}", color = Ice)
            Text(stringResource(when(reason) { "permission" -> R.string.may_permission; "api" -> R.string.may_api; "query", "provider" -> R.string.may_query; else -> R.string.may_no_channels }), color = Ice)
            Text(stringResource(R.string.may_channel_count, channels.size, channels.sumOf { it.programs.size }), color = Ice)
            channels.map { it.sourcePackage }.distinct().forEach { Text(it, color = Ice) }
        }
        if(page == "discover" && entries.isEmpty()) Text(stringResource(if(state.channelsLoading) R.string.loading_apps else R.string.may_no_channels), color = Ice)
        if(page == "about") Text("Maystar TV", color = Ice)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (page == "root") {
                items(entries.chunked(2), key = { it.first().id }) { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { entry -> PreferenceTile(entry, Modifier.weight(1f), true) }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            } else items(entries, key = Preference::id) { entry ->
                PreferenceTile(entry, Modifier.fillMaxWidth(), false)
            }
        }
    }
}

@Composable
private fun PreferenceTile(entry: Preference, modifier: Modifier, grid: Boolean) {
    Button(onClick = entry.action, modifier = modifier,
        colors = androidx.tv.material3.ButtonDefaults.colors(
            containerColor = androidx.compose.ui.graphics.Color(0xFF35465E),
            contentColor = Ice, focusedContainerColor = androidx.compose.ui.graphics.Color(0xFFB8D5FF),
            focusedContentColor = androidx.compose.ui.graphics.Color(0xFF142B48))) {
        if (grid) Column(Modifier.fillMaxWidth().height(76.dp), verticalArrangement = Arrangement.Center) {
            Icon(painterResource(entry.icon), null, Modifier.size(24.dp))
            Spacer(Modifier.height(6.dp))
            Text(entry.title, maxLines = 2, style = MaterialTheme.typography.labelMedium)
        } else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(painterResource(entry.icon), null, Modifier.size(22.dp))
            Column(Modifier.weight(1f)) {
                Text(entry.title)
                if (entry.detail.isNotEmpty()) Text(entry.detail, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
internal fun MediaChannelRow(channel: ExternalChannel, open: (ExternalProgram) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(channel.name, Modifier.padding(horizontal = LauncherDesign.horizontalInset), color = Ice, style = MaterialTheme.typography.titleLarge)
        LazyRow(contentPadding = PaddingValues(horizontal = LauncherDesign.horizontalInset, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(LauncherDesign.cardGap)) {
            items(channel.programs, key = ExternalProgram::id) { program ->
                Button(onClick = { open(program) }, modifier = Modifier.width(200.dp)) {
                    Column {
                        MediaArtwork(program.artworkUri)
                        Text(program.title, maxLines = 2)
                    }
                }
            }
        }
    }
}

@Composable
private fun MediaArtwork(uri: String?) {
    val context = LocalContext.current
    val image by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, uri) {
        value = withContext(Dispatchers.IO) {
            try {
                val parsed = Uri.parse(uri ?: return@withContext null)
                if (parsed.scheme != "content" && parsed.scheme != "android.resource") return@withContext null
                context.contentResolver.openInputStream(parsed)?.use {
                    BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = 4 })?.asImageBitmap()
                }
            } catch (_: Exception) { null }
        }
    }
    image?.let { Image(it, null, Modifier.fillMaxWidth().height(90.dp), contentScale = ContentScale.Crop) }
}
