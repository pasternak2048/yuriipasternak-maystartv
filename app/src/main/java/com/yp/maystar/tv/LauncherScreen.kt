package com.yp.maystar.tv

import android.text.format.DateFormat
import android.view.KeyEvent
import android.view.ViewConfiguration
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import androidx.tv.material3.darkColorScheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.util.Date

private const val NAVIGATION = "navigation"
private enum class Screen { HOME, APPS, CHANNELS, HIDDEN, SETTINGS }

internal data class AppSelection(val row: String, val app: LauncherApp)

@Composable
fun LauncherScreen(
    state: LauncherState,
    update: ((LauncherConfig) -> LauncherConfig) -> Unit,
    launch: (LauncherApp) -> Boolean,
    appInfo: (LauncherApp) -> Boolean,
    uninstall: (LauncherApp) -> Boolean,
    systemAccount: () -> Boolean,
    systemSettings: () -> Boolean,
    wifiName: String?,
    requestWifiName: () -> Unit,
    homeRequest: Int = 0,
) {
    var screen by rememberSaveable { mutableStateOf(Screen.HOME.name) }
    var homeRow by rememberSaveable { mutableStateOf(NAVIGATION) }
    var homeItem by rememberSaveable { mutableStateOf("apps") }
    var appFocus by rememberSaveable { mutableStateOf("") }
    var appFilter by rememberSaveable { mutableStateOf(AppFilter.ALL.name) }
    var appQuery by rememberSaveable { mutableStateOf("") }
    var selection by remember { mutableStateOf<AppSelection?>(null) }
    var actionFailed by remember { mutableStateOf(false) }
    var homeRestore by remember { mutableStateOf(0) }
    var appRestore by remember { mutableStateOf(0) }
    val config = state.config
    val settings = config.settings
    var artworkFocus by remember { mutableStateOf<FocusedArtwork?>(null) }
    val trackFocus: (Any, LauncherApp?) -> Unit = remember {
        { owner, app ->
            if (app != null) artworkFocus = FocusedArtwork(owner, app)
            else if (artworkFocus?.owner === owner) artworkFocus = null
        }
    }
    val visible = remember(state.apps, config.hiddenApps) {
        state.apps.filterNot { it.packageName in config.hiddenApps }
    }
    val byPackage = remember(visible) { visible.associateBy(LauncherApp::packageName) }
    val allApps = remember(visible, config.sort, config.manualOrder, config.recent) {
        when (config.sort) {
            SortMode.MANUAL -> rankedApps(visible, config.manualOrder)
            SortMode.ALPHABETICAL -> visible
            SortMode.RECENT -> rankedApps(visible, config.recent)
        }
    }
    fun go(destination: Screen) {
        if (screen != destination.name) artworkFocus = null
        if (destination == Screen.HOME) homeRestore++
        screen = destination.name
    }
    fun closeAppOptions() {
        selection = null
        if (screen == Screen.APPS.name) appRestore++ else homeRestore++
    }
    fun openApp(app: LauncherApp) {
        if (!launch(app)) actionFailed = true
    }
    LaunchedEffect(homeRequest) {
        if (homeRequest > 0) {
            selection = null
            actionFailed = false
            go(Screen.HOME)
        }
    }
    BackHandler(enabled = screen != Screen.HOME.name && selection == null && !actionFailed) {
        if (screen == Screen.HIDDEN.name) go(Screen.APPS) else go(Screen.HOME)
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Ice,
            background = InkBlack,
            surface = Tile,
            onSurface = Ice,
            onBackground = Ice,
        ),
    ) {
        CompositionLocalProvider(
            LocalMotion provides settings.animation,
            LocalAppFocus provides trackFocus,
        ) {
            Box(Modifier.fillMaxSize()) {
                AmbientBackdrop(
                    focus = { artworkFocus },
                    enabled = selection == null && !actionFailed &&
                        (screen == Screen.HOME.name || screen == Screen.APPS.name),
                    level = settings.ambient,
                )
                Box(Modifier.fillMaxSize()) {
                    when (Screen.valueOf(screen)) {
                        Screen.HOME -> HomeScreen(
                            config = config,
                            loading = state.loading,
                            error = state.error,
                            allApps = allApps,
                            byPackage = byPackage,
                            previousFocus = { homeRow to homeItem },
                            restore = homeRestore,
                            focused = { row, item -> homeRow = row; homeItem = item },
                            openApps = { go(Screen.APPS) },
                            openChannels = { go(Screen.CHANNELS) },
                            openPreferences = { go(Screen.SETTINGS) },
                            wifiName = wifiName,
                            requestWifiName = requestWifiName,
                            openSystemAccount = { if (!systemAccount()) actionFailed = true },
                            openSystemSettings = { if (!systemSettings()) actionFailed = true },
                            launch = ::openApp,
                            options = { row, app -> selection = AppSelection(row, app) },
                        )
                        Screen.APPS -> AppsScreen(
                            apps = allApps,
                            favorites = config.favorites,
                            recent = config.recent,
                            filter = AppFilter.valueOf(appFilter),
                            query = appQuery,
                            changeFilter = { appFilter = it.name },
                            changeQuery = { appQuery = it },
                            sort = config.sort,
                            cardSize = settings.cardSize,
                            loading = state.loading,
                            error = state.error,
                            previousFocus = { appFocus },
                            restore = appRestore,
                            focused = { appFocus = it },
                            back = { go(Screen.HOME) },
                            openHidden = { go(Screen.HIDDEN) },
                            changeSort = { mode -> update { it.copy(sort = mode) } },
                            launch = ::openApp,
                            options = { selection = AppSelection(ALL, it) },
                        )
                        Screen.CHANNELS -> ChannelsScreen(config, state.error, update) { go(Screen.HOME) }
                        Screen.HIDDEN -> HiddenAppsScreen(state.apps, config.hiddenApps, update) {
                            go(Screen.APPS)
                        }
                        Screen.SETTINGS -> SettingsScreen(settings, update) { go(Screen.HOME) }
                    }
                }
            }
            val selected = selection
            if (selected != null) {
                val current = state.apps.firstOrNull { it.packageName == selected.app.packageName }
                AppOptions(
                    selection = selected,
                    appAvailable = current != null,
                    config = config,
                    allApps = allApps,
                    byPackage = byPackage,
                    update = update,
                    dismiss = ::closeAppOptions,
                    launch = { current?.let(::openApp) },
                    info = { if (current == null || !appInfo(current)) actionFailed = true },
                    uninstall = { if (current == null || !uninstall(current)) actionFailed = true },
                )
            }
            if (actionFailed) {
                ActionDialog(
                    title = stringResource(R.string.action_unavailable),
                    dismiss = { actionFailed = false },
                    actions = listOf(MenuAction("close", stringResource(R.string.close)) { actionFailed = false }),
                )
            }
        }
    }
}

@Composable
internal fun rowTitle(id: String, channels: List<Channel>): String = when (id) {
    FAVORITES -> stringResource(R.string.favorites)
    RECENT -> stringResource(R.string.recent)
    ALL -> stringResource(R.string.all_apps)
    else -> channels.firstOrNull { it.id == id }?.name.orEmpty()
}

private data class HomeSection(val id: String, val title: String, val apps: List<LauncherApp>)

@Composable
private fun HomeScreen(
    config: LauncherConfig,
    loading: Boolean,
    error: Boolean,
    allApps: List<LauncherApp>,
    byPackage: Map<String, LauncherApp>,
    previousFocus: () -> Pair<String, String>,
    restore: Int,
    focused: (String, String) -> Unit,
    openApps: () -> Unit,
    openChannels: () -> Unit,
    openPreferences: () -> Unit,
    wifiName: String?,
    requestWifiName: () -> Unit,
    openSystemAccount: () -> Unit,
    openSystemSettings: () -> Unit,
    launch: (LauncherApp) -> Unit,
    options: (String, LauncherApp) -> Unit,
) {
    val sections = pinnedChannelOrder(config).mapNotNull { id ->
        val custom = config.channels.firstOrNull { it.id == id }
        if (id != ALL && (id in config.hiddenRows || custom?.hidden == true ||
                (id == RECENT && !config.settings.recents))) {
            return@mapNotNull null
        }
        val apps = when (id) {
            FAVORITES -> config.favorites.mapNotNull(byPackage::get)
            RECENT -> config.recent.mapNotNull(byPackage::get)
            ALL -> allApps
            else -> custom?.apps.orEmpty().mapNotNull(byPackage::get)
        }
        if (apps.isEmpty()) return@mapNotNull null
        HomeSection(id, rowTitle(id, config.channels), apps)
    }
    val status = when {
        error -> stringResource(R.string.load_error)
        loading -> stringResource(R.string.loading_apps)
        allApps.isEmpty() -> stringResource(R.string.empty_apps)
        else -> null
    }
    val list = rememberLazyListState()
    val ids = listOf(NAVIGATION) +
        listOfNotNull("status".takeIf { status != null }) + sections.map(HomeSection::id)
    val request = remember { FocusRequester() }
    var targetRow by remember { mutableStateOf<String?>(null) }
    var targetItem by remember { mutableStateOf("") }
    val headerTargets = listOf("apps", "channels", "account", "system_settings") +
        listOfNotNull("network".takeIf { wifiName == null })
    val missingFocus by remember(ids, sections, headerTargets, previousFocus) {
        derivedStateOf {
            val (row, item) = previousFocus()
            val section = sections.firstOrNull { it.id == row }
            row !in ids || row == NAVIGATION && item !in headerTargets ||
                (section != null && section.apps.none { it.packageName == item })
        }
    }
    val restoreGate = remember { FocusRestoreGate<Int>() }
    LaunchedEffect(restore, missingFocus) {
        if (!restoreGate.shouldRestore(restore, missingFocus)) return@LaunchedEffect
        val (previousRow, previousItem) = previousFocus()
        val row = previousRow.takeIf { it in ids } ?: NAVIGATION
        val section = sections.firstOrNull { it.id == row }
        targetItem = when {
            row == NAVIGATION -> previousItem.takeIf { it in headerTargets } ?: "apps"
            section == null -> ""
            section.apps.any { it.packageName == previousItem } -> previousItem
            else -> section.apps.first().packageName
        }
        targetRow = row
        val index = ids.indexOf(row)
        if (list.layoutInfo.visibleItemsInfo.none { it.index == index }) list.scrollToItem(index)
    }
    val settle = { targetRow = null }

    LazyColumn(
        state = list,
        contentPadding = PaddingValues(bottom = LauncherDesign.horizontalInset),
        verticalArrangement = Arrangement.spacedBy(LauncherDesign.rowGap),
    ) {
        item(key = NAVIGATION) {
            val apps = stringResource(R.string.all_apps)
            val channels = stringResource(R.string.channels)
            val preferences = stringResource(R.string.launcher_preferences)
            Row(
                Modifier.fillMaxWidth().padding(horizontal = LauncherDesign.horizontalInset, vertical = 16.dp).focusGroup(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (wifiName != null) {
                        Text(
                            wifiName,
                            color = Ice,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    } else {
                        val active = targetRow == NAVIGATION && targetItem == "network"
                        RequestFocus(active, request, settle)
                        ActionTile(
                            stringResource(R.string.network_label),
                            modifier = Modifier.conditionalRequester(active, request),
                            onFocused = { focused(NAVIGATION, "network") },
                            onClick = requestWifiName,
                        )
                    }
                }
                listOf(Triple("apps", apps, openApps), Triple("channels", channels, openChannels))
                    .forEach { (id, label, action) ->
                    val active = targetRow == NAVIGATION && targetItem == id
                    RequestFocus(active, request, settle)
                    ActionTile(
                        label,
                        modifier = Modifier.conditionalRequester(active, request),
                        onFocused = { focused(NAVIGATION, id) },
                        onClick = action,
                    )
                }
                listOf(
                    Triple("account", R.drawable.launcher_profile, openSystemAccount),
                    Triple("system_settings", R.drawable.launcher_gear, openSystemSettings),
                ).forEach { (id, icon, action) ->
                    val active = targetRow == NAVIGATION && targetItem == id
                    val label = stringResource(
                        if (id == "account") R.string.system_accounts else R.string.system_settings,
                    )
                    RequestFocus(active, request, settle)
                    FocusTile(
                        modifier = Modifier.conditionalRequester(active, request).size(44.dp)
                            .semantics { contentDescription = label },
                        fill = Tile,
                        onFocused = { focused(NAVIGATION, id) },
                        onLongClick = openPreferences.takeIf { id == "system_settings" },
                        longClickLabel = preferences.takeIf { id == "system_settings" },
                        onClick = action,
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Image(painterResource(icon), null, Modifier.size(23.dp))
                        }
                    }
                }
                if (config.settings.clock) {
                    Spacer(Modifier.width(4.dp))
                    Clock()
                }
            }
        }
        if (status != null) {
            item(key = "status") {
                Text(status, Modifier.padding(horizontal = LauncherDesign.horizontalInset), color = SecondaryInk)
            }
        }
        items(sections, key = HomeSection::id) { section ->
            HomeAppRow(
                section = section,
                size = config.settings.cardSize,
                target = targetItem.takeIf { targetRow == section.id },
                requester = request,
                settle = settle,
                focused = { focused(section.id, it) },
                launch = launch,
                options = { options(section.id, it) },
            )
        }
    }
}

@Composable
private fun Clock() {
    val context = LocalContext.current
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(60_000L - now % 60_000L)
        }
    }
    Text(DateFormat.getTimeFormat(context).format(Date(now)), color = SecondaryInk,
        style = MaterialTheme.typography.titleSmall, maxLines = 1)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeAppRow(
    section: HomeSection,
    size: Int,
    target: String?,
    requester: FocusRequester,
    settle: () -> Unit,
    focused: (String) -> Unit,
    launch: (LauncherApp) -> Unit,
    options: (LauncherApp) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(section.title, Modifier.padding(horizontal = LauncherDesign.horizontalInset), color = Ice,
            style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        val state = rememberLazyListState()
        LaunchedEffect(target) {
            val index = section.apps.indexOfFirst { it.packageName == target }
            if (index >= 0 && state.layoutInfo.visibleItemsInfo.none { it.index == index }) {
                state.scrollToItem(index)
            }
        }
        // Use a stable TV focus line and the framework's single scrolling owner.
        val scrollSpec = remember {
            object : BringIntoViewSpec {
                override fun calculateScrollDistance(
                    offset: Float, size: Float, containerSize: Float,
                ): Float = appRowScrollDistance(offset, size, containerSize)
            }
        }
        CompositionLocalProvider(LocalBringIntoViewSpec provides scrollSpec) {
            LazyRow(
                state = state,
                modifier = Modifier.focusRestorer().focusGroup(),
                contentPadding = PaddingValues(
                    horizontal = LauncherDesign.horizontalInset, vertical = LauncherDesign.cardGutter,
                ),
                horizontalArrangement = Arrangement.spacedBy(LauncherDesign.cardGap),
            ) {
                items(section.apps, key = LauncherApp::packageName) { app ->
                    val active = target == app.packageName
                    RequestFocus(active, requester, settle)
                    AppCard(
                        app, size,
                        modifier = Modifier.conditionalRequester(active, requester),
                        onFocused = { focused(app.packageName) },
                        open = { launch(app) },
                        options = { options(app) },
                    )
                }
            }
        }
    }
}

@Composable
internal fun RequestFocus(active: Boolean, requester: FocusRequester, settled: () -> Unit = {}) {
    LaunchedEffect(active) {
        if (active) {
            withFrameNanos { }
            if (requester.requestFocus()) settled()
        }
    }
}

internal fun Modifier.conditionalRequester(enabled: Boolean, requester: FocusRequester) =
    if (enabled) focusRequester(requester) else this

@Composable
internal fun ActionTile(
    label: String,
    modifier: Modifier = Modifier,
    fill: Color = Tile,
    onFocused: () -> Unit = {},
    onLongClick: (() -> Unit)? = null,
    longClickLabel: String? = null,
    onClick: () -> Unit,
) {
    FocusTile(modifier, fill, onFocused, onLongClick, onClick, longClickLabel = longClickLabel) {
        Text(label, Modifier.padding(horizontal = 15.dp, vertical = 10.dp), color = Ice,
            maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge)
    }
}


@Composable
internal fun FocusTile(
    modifier: Modifier,
    fill: Color,
    onFocused: () -> Unit,
    onLongClick: (() -> Unit)?,
    onClick: () -> Unit,
    isAppCard: Boolean = false,
    longClickLabel: String? = null,
    focusChanged: (Boolean) -> Unit = {},
    content: @Composable () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val activation = remember { TileActivation() }
    val scope = rememberCoroutineScope()
    val click by rememberUpdatedState(onClick)
    val longClick by rememberUpdatedState(onLongClick)
    val motion = LocalMotion.current
    // One interruptible visual state, sampled only in draw/layer phases.
    val focusProgress = animateFloatAsState(
        targetValue = if (focused) 1f else 0f,
        animationSpec = if (motion == 0) snap<Float>() else spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
            visibilityThreshold = 0.002f,
        ),
        label = "tile focus progress",
    )
    val scaleDelta = when {
        motion == 0 -> 0f
        isAppCard && motion == 2 -> 0.045f
        isAppCard -> 0.03f
        else -> 0f
    }
    Box(
        modifier
            .onFocusChanged {
                if (focused != it.isFocused) {
                    if (!it.isFocused) activation.clear()
                    focused = it.isFocused
                    focusChanged(it.isFocused)
                    if (it.isFocused) onFocused()
                }
            }
            .onPreviewKeyEvent { event ->
                val key = event.nativeKeyEvent
                if (key.keyCode != KeyEvent.KEYCODE_DPAD_CENTER &&
                    key.keyCode != KeyEvent.KEYCODE_ENTER &&
                    key.keyCode != KeyEvent.KEYCODE_NUMPAD_ENTER
                ) return@onPreviewKeyEvent false

                when (key.action) {
                    KeyEvent.ACTION_DOWN -> {
                        if (key.repeatCount == 0 && activation.keyCode == null) {
                            activation.keyCode = key.keyCode
                            if (longClick != null) {
                                activation.timer = scope.launch {
                                    delay(ViewConfiguration.getLongPressTimeout().toLong())
                                    activation.longPress(longClick)
                                }
                            }
                        } else if (activation.keyCode == key.keyCode && key.isLongPress) {
                            activation.longPress(longClick)
                        }
                    }
                    KeyEvent.ACTION_UP -> {
                        if (activation.keyCode == key.keyCode && !key.isCanceled &&
                            key.eventTime - key.downTime >= ViewConfiguration.getLongPressTimeout()
                        ) activation.longPress(longClick)
                        val shortPress = activation.keyCode == key.keyCode &&
                            !activation.firedLongPress && !key.isCanceled
                        if (activation.keyCode == key.keyCode) activation.clear()
                        if (shortPress) click()
                    }
                }
                // A held key can outlive this tile's focus and reach a newly opened dialog.
                true
            }
            .zIndex(if (focused) 1f else 0f)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
                onLongClickLabel = longClickLabel ?: if (onLongClick != null) stringResource(R.string.app_options) else null,
                role = Role.Button,
            ),
        contentAlignment = Alignment.CenterStart,
        propagateMinConstraints = true,
    ) {
        // Focus, semantics and bring-into-view use the outer, unscaled bounds.
        // Only the non-focusable artwork layer changes its visual geometry.
        Box(
            Modifier
                .graphicsLayer {
                    val scale = 1f + scaleDelta * focusProgress.value.coerceIn(0f, 1f)
                    scaleX = scale
                    scaleY = scale
                    shape = Shape
                    clip = true
                },
            contentAlignment = Alignment.CenterStart,
            propagateMinConstraints = true,
        ) {
            // Keep artwork display lists independent of animated outline/background.
            Box(Modifier.matchParentSize().drawBehind {
                val progress = if (motion == 0) {
                    if (focused) 1f else 0f
                } else focusProgress.value.coerceIn(0f, 1f)
                drawRect(if (isAppCard) fill else lerp(fill, RaisedTile, progress))
            })
            content()
            Box(
                Modifier.matchParentSize()
                    .graphicsLayer {
                        alpha = if (motion == 0) {
                            if (focused) 1f else 0f
                        } else focusProgress.value.coerceIn(0f, 1f)
                        compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.ModulateAlpha
                    }
                    .drawBehind {
                        val backing = LauncherDesign.focusBackingStroke.toPx()
                        val inset = Offset(backing / 2, backing / 2)
                        val outlineSize = Size(
                            (size.width - backing).coerceAtLeast(0f),
                            (size.height - backing).coerceAtLeast(0f),
                        )
                        val radius = CornerRadius(11.dp.toPx())
                        drawRoundRect(
                            color = InkBlack, topLeft = inset, size = outlineSize,
                            cornerRadius = radius, style = Stroke(backing),
                        )
                        drawRoundRect(
                            color = Ice, topLeft = inset, size = outlineSize,
                            cornerRadius = radius, style = Stroke(LauncherDesign.focusStroke.toPx()),
                        )
                    },
            )
        }
    }
}

private class TileActivation {
    var keyCode: Int? = null
    var timer: Job? = null
    var firedLongPress = false
        private set

    fun longPress(action: (() -> Unit)?) {
        if (keyCode == null || firedLongPress || action == null) return
        firedLongPress = true
        action()
    }

    fun clear() {
        timer?.cancel()
        timer = null
        keyCode = null
        firedLongPress = false
    }
}

@Composable
internal fun AppCard(
    app: LauncherApp,
    size: Int,
    modifier: Modifier = Modifier,
    onFocused: () -> Unit = {},
    open: () -> Unit,
    options: () -> Unit,
) {
    val owner = remember { Any() }
    val trackFocus = LocalAppFocus.current
    var isFocused by remember { mutableStateOf(false) }
    DisposableEffect(owner) {
        onDispose { trackFocus(owner, null) }
    }
    LaunchedEffect(app) {
        if (isFocused) trackFocus(owner, app)
    }
    var artwork by remember(app) { mutableStateOf(cachedAppArtwork(app)) }
    LaunchedEffect(app) {
        if (artwork == null) artwork = loadAppArtwork(app)
    }
    val asset = artwork
    val banner = asset?.image?.takeIf { asset.isBanner }
    FocusTile(
        modifier.width(LauncherDesign.cardWidth(size)).aspectRatio(LauncherDesign.cardRatio)
            .semantics { if (banner != null) contentDescription = app.label },
        fill = Tile,
        onFocused = onFocused,
        onLongClick = options,
        onClick = open,
        isAppCard = true,
        focusChanged = { focused ->
            isFocused = focused
            trackFocus(owner, app.takeIf { focused })
        },
    ) {
        when {
            banner != null -> Image(banner, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            else -> {
                Column(
                    Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    val icon = asset?.image
                    val iconSize = when (size) { 0 -> 31.dp; 2 -> 46.dp; else -> 38.dp }
                    if (icon != null) {
                        Image(icon, null, Modifier.size(iconSize), contentScale = ContentScale.Fit)
                    } else if (asset != null || app.banner == null) {
                        Image(painterResource(R.drawable.maystar_icon), null, Modifier.size(iconSize))
                    }
                    Text(
                        app.label, Modifier.padding(top = 4.dp),
                        color = if (asset == null && app.banner != null) SecondaryInk else Ice,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }
    }
}
