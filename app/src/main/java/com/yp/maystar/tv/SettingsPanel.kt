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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.style.TextOverflow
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
    val rememberedFocus = remember { mutableMapOf<String, String>() }
    val rememberedIndex = remember { mutableMapOf<String, Int>() }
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
            add("apps", R.drawable.may_apps, R.string.may_apps_short, stringResource(if(settings.grid) R.string.may_grid else R.string.may_horizontal)) { page = "apps" }
            add("channels", R.drawable.may_channels, R.string.channels, config.contentOrder.size.toString()) { page = "channels" }
            add("appearance", R.drawable.may_palette, R.string.may_appearance_short) { page = "appearance" }
            add("home", R.drawable.may_home, R.string.may_home_short) { page = "home" }
            add("about", R.drawable.may_info, R.string.may_about_short) { page = "about" }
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
    SidePanel(if (page == "root") "Maystar TV" else stringResource(title), page, ::back, focusBack = entries.isEmpty()) {
        if(page == "diagnostics") {
            val reason = (state.externalChannels as? ExternalChannelResult.Failed)?.reason
            Text("Android API ${android.os.Build.VERSION.SDK_INT}", color = MaterialTheme.colorScheme.onSurface)
            Text(stringResource(when(reason) { "permission" -> R.string.may_permission; "api" -> R.string.may_api; "query", "provider" -> R.string.may_query; else -> R.string.may_no_channels }), color = MaterialTheme.colorScheme.onSurface)
            Text(stringResource(R.string.may_channel_count, channels.size, channels.sumOf { it.programs.size }), color = MaterialTheme.colorScheme.onSurface)
            channels.map { it.sourcePackage }.distinct().forEach { Text(it, color = MaterialTheme.colorScheme.onSurface) }
        }
        if(page == "discover" && entries.isEmpty()) Text(stringResource(if(state.channelsLoading) R.string.loading_apps else R.string.may_no_channels), color = MaterialTheme.colorScheme.onSurface)
        if(page == "about") Text("Maystar TV", color = MaterialTheme.colorScheme.onSurface)
        // Scope lazy state to a page, but retain stable entry IDs when navigating back.
        key(page) {
            val list = androidx.compose.foundation.lazy.rememberLazyListState()
            val requester = remember { FocusRequester() }
            var pending by remember { mutableStateOf<String?>(null) }
            var current by remember { mutableStateOf(rememberedFocus[page]) }
            var initialized by remember { mutableStateOf(false) }
            val ids = entries.map(Preference::id)
            val root = page == "root"
            LaunchedEffect(ids) {
                if (!initialized || (current != null && current !in ids)) {
                    val target = preferenceFocusTarget(ids, current, rememberedIndex[page] ?: 0)
                    pending = target
                    initialized = true
                    if (target != null) {
                        val index = ids.indexOf(target).let { if (root) it / 2 else it }
                        if (list.layoutInfo.visibleItemsInfo.none { it.index == index }) list.scrollToItem(index)
                    }
                }
            }
            @Composable fun Item(entry: Preference, modifier: Modifier) {
                val active = pending == entry.id
                RequestFocus(active, requester) { pending = null }
                PreferenceTile(entry, modifier.conditionalRequester(active, requester), root) {
                    current = entry.id
                    rememberedFocus[page] = entry.id
                    rememberedIndex[page] = ids.indexOf(entry.id)
                }
            }
            LazyColumn(state = list, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (root) {
                    items(entries.chunked(2), key = { it.first().id }) { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { entry -> key(entry.id) { Item(entry, Modifier.weight(1f)) } }
                            if (row.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                } else items(entries, key = Preference::id) { entry -> Item(entry, Modifier.fillMaxWidth()) }
            }
        }
    }
}

@Composable
private fun PreferenceTile(entry: Preference, modifier: Modifier, grid: Boolean, onFocused: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    var focused by remember { mutableStateOf(false) }
    androidx.tv.material3.Surface(
        onClick = entry.action,
        modifier = modifier.onFocusChanged { focused = it.isFocused; if (it.isFocused) onFocused() },
        shape = androidx.tv.material3.ClickableSurfaceDefaults.shape(shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp)),
        colors = androidx.tv.material3.ClickableSurfaceDefaults.colors(
            containerColor = scheme.surfaceVariant, contentColor = scheme.onSurfaceVariant,
            focusedContainerColor = scheme.primary, focusedContentColor = scheme.onPrimary),
        scale = androidx.tv.material3.ClickableSurfaceDefaults.scale(focusedScale = 1f),
    ) {
        val ink = if (focused) scheme.onPrimary else scheme.onSurfaceVariant
        Row(Modifier.fillMaxWidth().heightIn(min = if (grid) 60.dp else 52.dp).padding(horizontal = if (grid) 9.dp else 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (grid) 6.dp else 10.dp)) {
            Icon(painterResource(entry.icon), null, Modifier.size(if (grid) 18.dp else 20.dp), tint = ink)
            Column(Modifier.weight(1f)) {
                Text(entry.title, color = ink, style = if (grid) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodyMedium)
                if (!grid && entry.detail.isNotEmpty()) Text(entry.detail, color = ink, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
internal fun MediaChannelRow(
    channel: ExternalChannel,
    source: LauncherApp?,
    horizontalInset: androidx.compose.ui.unit.Dp = LauncherDesign.horizontalInset,
    open: (ExternalProgram) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.padding(horizontal = horizontalInset), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (source != null) {
                val artwork by produceState<AppArtwork?>(cachedAppArtwork(source), source) { value = loadAppArtwork(source) }
                artwork?.image?.let { bitmap -> Image(bitmap, null, Modifier.size(28.dp), contentScale = ContentScale.Fit) }
            }
            Column {
                Text(channel.name, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
                Text(source?.label ?: channel.sourcePackage, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
            }
        }
        LazyRow(contentPadding = PaddingValues(horizontal = horizontalInset, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(LauncherDesign.cardGap)) {
            items(channel.programs.distinctBy { it.contentId?.takeIf(String::isNotBlank) ?: it.actionUri }, key = ExternalProgram::id) { program ->
                val portrait = program.aspectRatio == 1 || program.aspectRatio == 4
                val width = if (portrait) 104.dp else 176.dp
                Column(Modifier.width(width)) {
                    androidx.tv.material3.Card(onClick = { open(program) },
                        modifier = Modifier.fillMaxWidth().aspectRatio(if (portrait) 2f / 3f else 16f / 9f),
                        shape = androidx.tv.material3.CardDefaults.shape(shape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp))) {
                        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface), contentAlignment = Alignment.Center) {
                            MediaArtwork(program.thumbnailUri, program.artworkUri)
                            // Keep a readable fallback inside the fixed card when no image loads.
                        }
                    }
                    Text(program.title, color = MaterialTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 5.dp))
                }
            }
        }
    }
}

private val mediaCache = android.util.LruCache<String, androidx.compose.ui.graphics.ImageBitmap>(64)

@Composable
private fun MediaArtwork(thumbnail: String?, poster: String?) {
    val context = LocalContext.current
    val key = listOfNotNull(thumbnail, poster).joinToString("|")
    val image by produceState<androidx.compose.ui.graphics.ImageBitmap?>(mediaCache.get(key), key) {
        value = withContext(Dispatchers.IO) {
            mediaCache.get(key) ?: listOfNotNull(thumbnail, poster).distinct().firstNotNullOfOrNull { raw ->
                loadMediaImage(context, raw)
            }?.also { mediaCache.put(key, it) }
        }
    }
    val bitmap = image
    if (bitmap != null) Image(bitmap, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
    else Icon(painterResource(R.drawable.may_channels), null, Modifier.size(32.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
}

private fun loadMediaImage(context: android.content.Context, raw: String): androidx.compose.ui.graphics.ImageBitmap? {
    return try {
        val uri = Uri.parse(raw)
        val bytes = when (uri.scheme) {
            "content", "android.resource" -> context.contentResolver.openInputStream(uri)?.use { boundedArtwork(it) }
            "https" -> {
                val connection = java.net.URL(raw).openConnection() as javax.net.ssl.HttpsURLConnection
                try {
                    connection.connectTimeout = 4000
                    connection.readTimeout = 4000
                    connection.instanceFollowRedirects = false
                    if (connection.responseCode == 200) connection.inputStream.use { boundedArtwork(it) } else null
                } finally { connection.disconnect() }
            }
            else -> null
        } ?: return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 640) sample *= 2
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })?.asImageBitmap()
    } catch (_: Exception) { null }
}

private fun boundedArtwork(input: java.io.InputStream): ByteArray? {
    val output = java.io.ByteArrayOutputStream()
    val buffer = ByteArray(8192)
    while (true) {
        val count = input.read(buffer)
        if (count < 0) break
        if (output.size() + count > 4 * 1024 * 1024) return null
        output.write(buffer, 0, count)
    }
    return output.toByteArray()
}
