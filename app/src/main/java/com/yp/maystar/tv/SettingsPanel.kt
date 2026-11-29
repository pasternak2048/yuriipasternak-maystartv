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

@Composable
internal fun SettingsPanel(state: LauncherState, update: ((LauncherConfig) -> LauncherConfig) -> Unit,
    dismiss: () -> Unit, system: () -> Unit, account: () -> Unit) {
    var page by remember { mutableStateOf("root") }
    val request = remember { FocusRequester() }
    val config = state.config
    val settings = config.settings
    val channels = (state.externalChannels as? ExternalChannelResult.Available)?.channels.orEmpty()
    val actions = mutableListOf<MenuAction>()
    @Composable fun add(id: String, label: Int, run: () -> Unit) { actions.add(MenuAction(id, stringResource(label), run)) }
    fun change(f: (LauncherSettings) -> LauncherSettings) { update { it.copy(settings = f(it.settings)) } }
    when (page) {
        "root" -> {
            add("apps", R.string.all_apps) { page = "apps" }
            add("channels", R.string.channels) { page = "channels" }
            add("appearance", R.string.may_appearance) { page = "appearance" }
            add("system", R.string.system_settings, system)
            add("account", R.string.system_accounts, account)
            add("about", R.string.may_about) { page = "about" }
        }
        "apps" -> {
            add("layout", if (settings.grid) R.string.may_grid else R.string.may_horizontal) { change { it.copy(grid = !it.grid) } }
            add("sort", if (config.sort == SortMode.MANUAL) R.string.may_manual else R.string.may_alphabetical) {
                update { it.copy(sort = if (it.sort == SortMode.MANUAL) SortMode.ALPHABETICAL else SortMode.MANUAL) }
            }
            add("hidden", R.string.hidden_apps) { page = "hidden" }
        }
        "hidden" -> state.apps.filter { it.packageName in config.hiddenApps }.forEach { app ->
            actions += MenuAction(app.packageName, stringResource(R.string.may_restore, app.label)) {
                update { it.copy(hiddenApps = it.hiddenApps - app.packageName) }
            }
        }
        "channels" -> {
            config.contentOrder.forEach { id ->
                val title = channels.firstOrNull { it.id == id }?.name ?: id
                actions += MenuAction("remove:$id", stringResource(R.string.may_remove, title)) { update { it.copy(contentOrder = it.contentOrder - id) } }
                for ((step, label) in listOf(-1 to R.string.may_up, 1 to R.string.may_down)) {
                    if (config.contentOrder.indexOf(id) + step in config.contentOrder.indices) {
                        actions += MenuAction("move:$step:$id", stringResource(label, title)) {
                            update { it.copy(contentOrder = moveInVisibleOrder(it.contentOrder, id, step, it.contentOrder.toSet())) }
                        }
                    }
                }
            }
            channels.filterNot { it.id in config.contentOrder }.forEach { channel ->
                actions += MenuAction("add:${channel.id}", stringResource(R.string.may_add, channel.name)) {
                    update { it.copy(contentOrder = (it.contentOrder + channel.id).distinct()) }
                }
            }
        }
        "appearance" -> {
            val sizes = listOf(R.string.compact, R.string.standard, R.string.large)
            val motion = listOf(R.string.motion_off, R.string.motion_subtle, R.string.motion_full)
            val ambient = listOf(R.string.off, R.string.ambient_subtle, R.string.ambient_medium, R.string.ambient_strong)
            actions += MenuAction("size", stringResource(R.string.may_card_size, stringResource(sizes[settings.cardSize]))) { change { it.copy(cardSize = (it.cardSize + 1) % 3) } }
            actions += MenuAction("motion", stringResource(R.string.may_motion, stringResource(motion[settings.animation]))) { change { it.copy(animation = (it.animation + 1) % 3) } }
            actions += MenuAction("ambient", stringResource(R.string.may_ambient, stringResource(ambient[settings.ambient]))) { change { it.copy(ambient = (it.ambient + 1) % 4) } }
            actions += MenuAction("clock", stringResource(R.string.clock) + ": " + stringResource(if (settings.clock) R.string.on else R.string.off)) { change { it.copy(clock = !it.clock) } }
        }
    }
    fun back() { if (page == "root") dismiss() else page = if (page == "hidden") "apps" else "root" }
    Dialog(onDismissRequest = ::back, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        var entered by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { entered = true }
        val offset by animateFloatAsState(if (entered) 0f else 1f, label = "settings entry")
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterEnd) {
            Column(Modifier.fillMaxHeight().width(360.dp).graphicsLayer { translationX = size.width * offset }
                .background(Tile).padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.launcher_preferences), style = MaterialTheme.typography.headlineSmall)
                if (page == "channels" && channels.isEmpty()) Text(stringResource(R.string.may_no_channels))
                if (page == "about") Text("Maystar TV")
                Button(onClick = ::back, modifier = Modifier.fillMaxWidth().focusRequester(request)) { Text(stringResource(R.string.back)) }
                LaunchedEffect(page) { request.requestFocus() }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(actions, key = MenuAction::id) { action ->
                        Button(onClick = action.run, modifier = Modifier.fillMaxWidth()) { Text(action.title) }
                    }
                }
            }
        }
    }
}

@Composable
internal fun MediaChannelRow(channel: ExternalChannel, open: (ExternalProgram) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(channel.name, Modifier.padding(horizontal = LauncherDesign.horizontalInset), style = MaterialTheme.typography.titleLarge)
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
