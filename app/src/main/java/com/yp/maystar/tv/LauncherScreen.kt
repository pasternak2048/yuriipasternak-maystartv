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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.foundation.interaction.MutableInteractionSource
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

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.Button
import androidx.tv.material3.IconButton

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
    refreshChannels: () -> Unit = {},
    requestChannelAccess: () -> Unit = {},
) {
    val config = state.config
    val settings = config.settings
    val context = LocalContext.current
    var panel by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<LauncherApp?>(null) }
    var selectedBounds by remember { mutableStateOf<Rect?>(null) }
    val appBounds = remember { mutableMapOf<String, Rect>() }
    var movingId by remember { mutableStateOf<String?>(null) }
    var draftOrder by remember { mutableStateOf<List<String>>(emptyList()) }
    var submittedOrder by remember { mutableStateOf<List<String>?>(null) }
    var failed by remember { mutableStateOf(false) }
    var lastApp by rememberSaveable { mutableStateOf("") }
    var restoreApp by remember { mutableStateOf<String?>(null) }
    val settingsFocus = remember { FocusRequester() }
    val appRequester = remember { FocusRequester() }
    val activation = remember { TileActivation() }
    val moveOwner = remember { Any() }
    var restoreSettings by remember { mutableStateOf(true) }
    var artworkFocus by remember { mutableStateOf<FocusedArtwork?>(null) }
    val trackFocus: (Any, LauncherApp?) -> Unit = remember {
        { owner, app ->
            if (app != null) artworkFocus = FocusedArtwork(owner, app)
            else if (artworkFocus?.owner === owner) artworkFocus = null
        }
    }
    val apps = remember(state.apps, config.hiddenApps, config.sort, config.manualOrder) {
        val visible = state.apps.filterNot { it.packageName in config.hiddenApps }
        if (config.sort == SortMode.MANUAL) rankedApps(visible, config.manualOrder) else visible
    }
    val displayedApps = remember(apps, movingId, draftOrder, submittedOrder) {
        val order = if (movingId != null) draftOrder else submittedOrder
        if (order == null) apps else rankedApps(apps, order)
    }
    LaunchedEffect(apps, config.sort, submittedOrder, state.error) {
        val pending = submittedOrder ?: return@LaunchedEffect
        if (state.error || config.sort == SortMode.MANUAL && rankedApps(apps, pending) == apps) {
            submittedOrder = null
        }
    }
    fun showOptions(app: LauncherApp) {
        selectedBounds = appBounds[app.packageName]
        selected = app
    }
    fun beginMove(app: LauncherApp) {
        draftOrder = rankedApps(apps, submittedOrder.orEmpty()).map(LauncherApp::packageName)
        movingId = app.packageName
        selected = null
        restoreApp = app.packageName
    }
    fun finishMove(save: Boolean) {
        val id = movingId ?: return
        if (save) {
            val result = rankedApps(apps, draftOrder).map(LauncherApp::packageName)
            submittedOrder = result
            update { current ->
                current.copy(
                    sort = SortMode.MANUAL,
                    manualOrder = mergeVisibleDraft(current.manualOrder, result),
                )
            }
        }
        activation.abandon(moveOwner)
        movingId = null
        draftOrder = emptyList()
        restoreApp = id
    }
    BackHandler(enabled = movingId != null) { finishMove(false) }
    LaunchedEffect(apps, movingId) {
        val id = movingId ?: return@LaunchedEffect
        if (apps.none { it.packageName == id }) finishMove(false)
    }
    val channels = (state.externalChannels as? ExternalChannelResult.Available)?.channels.orEmpty()
    val enabled = config.contentOrder.mapNotNull { id -> channels.firstOrNull { it.id == id } }
        .filter { it.programs.isNotEmpty() }
    fun closePanel() { panel = false; restoreSettings = true }
    fun closeOptions() { selected = null; restoreApp = lastApp }
    fun openApp(app: LauncherApp) { if (!launch(app)) failed = true }
    LaunchedEffect(homeRequest) {
        if (homeRequest > 0) {
            panel = false
            selected = null
            if (movingId != null) finishMove(false)
            restoreApp = null
            failed = false
            restoreSettings = true
        }
    }
    MaystarTheme {
        CompositionLocalProvider(
            LocalMotion provides settings.animation,
            LocalAppFocus provides trackFocus,
            LocalTileActivation provides activation,
        ) {
            Box(Modifier.fillMaxSize()) {
                AmbientBackdrop({ artworkFocus }, !panel && selected == null && !failed, settings.ambient)
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    val available = (maxWidth - LauncherDesign.horizontalInset * 2).coerceAtLeast(1.dp)
                    val nominal = LauncherDesign.cardWidth(settings.cardSize)
                    val columns = adaptiveAppColumns(available.value, nominal.value, LauncherDesign.cardGap.value)
                    val gridWidth = minOf(nominal, ((available - LauncherDesign.cardGap * (columns - 1)) / columns).coerceAtLeast(1.dp))
                    val grid = rememberLazyGridState()
                    val rail = rememberLazyListState()

                    fun revealMove(destination: Int) {
                        if (settings.grid) {
                            val layout = grid.layoutInfo
                            val visible = layout.visibleItemsInfo.filter {
                                it.index <= apps.size && it.offset.y >= layout.viewportStartOffset &&
                                    it.offset.y + it.size.height <= layout.viewportEndOffset
                            }.map { it.index }
                            viewportScrollAnchor(destination + 1, visible, columns, leadingFullSpan = 1)
                                ?.let { grid.requestScrollToItem(it) }
                        } else {
                            val layout = rail.layoutInfo
                            val visible = layout.visibleItemsInfo.filter {
                                it.offset >= layout.viewportStartOffset && it.offset + it.size <= layout.viewportEndOffset
                            }.map { it.index }
                            viewportScrollAnchor(destination, visible)?.let { rail.requestScrollToItem(it) }
                        }
                    }

                    fun moveKey(key: KeyEvent): Boolean {
                        val id = movingId ?: return false
                        val direction = when (key.keyCode) {
                            KeyEvent.KEYCODE_DPAD_LEFT -> MoveDirection.LEFT
                            KeyEvent.KEYCODE_DPAD_RIGHT -> MoveDirection.RIGHT
                            KeyEvent.KEYCODE_DPAD_UP -> MoveDirection.UP
                            KeyEvent.KEYCODE_DPAD_DOWN -> MoveDirection.DOWN
                            else -> null
                        }
                        if (direction != null) {
                            if (key.action == KeyEvent.ACTION_DOWN) {
                                val current = rankedApps(apps, draftOrder).map(LauncherApp::packageName)
                                val next = reorderAppDraft(current, id, direction, if (settings.grid) columns else 0)
                                if (next != current) {
                                    revealMove(next.indexOf(id))
                                    draftOrder = next
                                }
                            }
                            return true
                        }
                        val press = key.activationPress() ?: return false
                        when (key.action) {
                            KeyEvent.ACTION_DOWN -> activation.down(press, moveOwner, key.repeatCount)
                            KeyEvent.ACTION_UP -> if (activation.up(press, moveOwner, key.isCanceled)) finishMove(true)
                        }
                        return true
                    }

                    LaunchedEffect(restoreApp, settings.grid) {
                        val target = restoreApp ?: return@LaunchedEffect
                        val index = displayedApps.indexOfFirst { it.packageName == target }
                        if (index < 0) {
                            restoreApp = null
                            restoreSettings = true
                        } else {
                            val item = if (settings.grid) index + 1 else 1
                            if (grid.layoutInfo.visibleItemsInfo.none { it.index == item }) grid.scrollToItem(item)
                        }
                    }

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(if (settings.grid) columns else 1),
                        state = grid,
                        modifier = Modifier.onPreviewKeyEvent { moveKey(it.nativeKeyEvent) },
                        contentPadding = PaddingValues(
                            start = LauncherDesign.horizontalInset,
                            end = LauncherDesign.horizontalInset,
                            bottom = 24.dp,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(LauncherDesign.cardGap),
                        verticalArrangement = Arrangement.spacedBy(LauncherDesign.rowGap),
                    ) {
                        item("header", span = { GridItemSpan(maxLineSpan) }) {
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(Modifier.weight(1f)) {
                                    if (movingId != null) {
                                        Text(
                                            stringResource(R.string.may_move_hint),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                    } else if (wifiName == null) {
                                        Button(onClick = requestWifiName) { Text(stringResource(R.string.network_label)) }
                                    } else Text(wifiName, color = MaterialTheme.colorScheme.onBackground)
                                }
                                if (settings.clock) Clock()
                                RequestFocus(restoreSettings, settingsFocus) { restoreSettings = false }
                                HeaderControl(R.drawable.may_tune, R.string.launcher_preferences, Modifier.focusRequester(settingsFocus)) {
                                    if (movingId == null) panel = true
                                }
                                HeaderControl(R.drawable.may_settings, R.string.system_settings) {
                                    if (movingId == null && !systemSettings()) failed = true
                                }
                            }
                        }
                        if (apps.isEmpty()) {
                            item("empty", span = { GridItemSpan(maxLineSpan) }) {
                                val label = when {
                                    state.loading -> R.string.loading_apps
                                    state.error -> R.string.load_error
                                    else -> R.string.empty_apps
                                }
                                Text(stringResource(label))
                            }
                        } else if (settings.grid) {
                            items(displayedApps, key = { "app:${it.packageName}" }) { app ->
                                val active = restoreApp == app.packageName
                                RequestFocus(active, appRequester) { restoreApp = null }
                                AppCard(
                                    app, settings.cardSize,
                                    Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null,
                                        placementSpec = if (movingId != null && settings.animation != 0) spring(
                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                            stiffness = Spring.StiffnessMedium,
                                        ) else null)
                                        .conditionalRequester(active, appRequester)
                                        .onGloballyPositioned { appBounds[app.packageName] = it.boundsInWindow() },
                                    onFocused = { lastApp = app.packageName },
                                    open = { if (movingId == null) openApp(app) },
                                    options = { if (movingId == null) showOptions(app) },
                                    width = gridWidth,
                                    moving = movingId == app.packageName,
                                )
                            }
                        } else {
                            item("apps-row", span = { GridItemSpan(maxLineSpan) }) {
                                HomeAppRow(
                                    displayedApps, settings.cardSize, rail, restoreApp, appRequester,
                                    { restoreApp = null }, { lastApp = it }, { if (movingId == null) openApp(it) },
                                    { if (movingId == null) showOptions(it) }, movingId,
                                    { id, rect -> appBounds[id] = rect },
                                )
                            }
                        }
                        items(enabled, key = { "channel:${it.id}" }, span = { GridItemSpan(maxLineSpan) }) { channel ->
                            MediaChannelRow(
                                channel,
                                state.apps.firstOrNull { it.packageName == channel.sourcePackage },
                                horizontalInset = 0.dp,
                            ) { program ->
                                if (movingId == null && !openExternalProgram(context, channel, program)) failed = true
                            }
                        }
                    }
                }
            }
            if (panel) SettingsPanel(state, update, ::closePanel, refreshChannels, requestChannelAccess)
            selected?.let { app ->
                AppOptions(app, selectedBounds, !state.loading && apps.size > 1, update, ::closeOptions, { beginMove(app) }, { openApp(app) },
                    { if (!appInfo(app)) failed = true }, { if (!uninstall(app)) failed = true })
            }
            if (failed) ActionDialog(stringResource(R.string.action_unavailable), { failed = false },
                listOf(MenuAction("close", stringResource(R.string.close)) { failed = false }))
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
    Text(DateFormat.getTimeFormat(context).format(Date(now)), color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.titleSmall, maxLines = 1)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeAppRow(
    apps: List<LauncherApp>,
    size: Int,
    state: LazyListState,
    target: String?,
    requester: FocusRequester,
    settle: () -> Unit,
    focused: (String) -> Unit,
    launch: (LauncherApp) -> Unit,
    options: (LauncherApp) -> Unit,
    movingId: String?,
    positioned: (String, Rect) -> Unit,
) {
    val motion = LocalMotion.current
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        LaunchedEffect(target) {
            val index = apps.indexOfFirst { it.packageName == target }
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
                    vertical = LauncherDesign.cardGutter,
                ),
                horizontalArrangement = Arrangement.spacedBy(LauncherDesign.cardGap),
            ) {
                items(apps, key = LauncherApp::packageName) { app ->
                    val active = target == app.packageName
                    RequestFocus(active, requester, settle)
                    AppCard(
                        app, size,
                        modifier = Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null,
                            placementSpec = if (movingId != null && motion != 0) spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMedium,
                            ) else null)
                            .conditionalRequester(active, requester)
                            .onGloballyPositioned { positioned(app.packageName, it.boundsInWindow()) },
                        moving = movingId == app.packageName,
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
    moving: Boolean = false,
    containerShape: androidx.compose.ui.graphics.Shape = Shape,
    content: @Composable () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val focusInk = MaterialTheme.colorScheme.primary
    val raisedFill = MaterialTheme.colorScheme.surfaceVariant
    val activation = LocalTileActivation.current ?: remember { TileActivation() }
    val owner = remember { Any() }
    val timers = remember { mutableMapOf<ActivationPress, Job>() }
    fun clearActivation() {
        timers.values.forEach { it.cancel() }
        timers.clear()
        activation.abandon(owner)
    }
    DisposableEffect(activation, owner) { onDispose { clearActivation() } }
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
    // Artwork must not change brightness, scale or opacity on focus.
    val scaleDelta = 0f
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier
            .onFocusChanged {
                if (focused != it.isFocused) {
                    if (!it.isFocused) clearActivation()
                    focused = it.isFocused
                    focusChanged(it.isFocused)
                    if (it.isFocused) onFocused()
                }
            }
            .onPreviewKeyEvent { event ->
                val key = event.nativeKeyEvent
                val press = key.activationPress() ?: return@onPreviewKeyEvent false
                val timeout = ViewConfiguration.getLongPressTimeout().toLong()
                fun fireLong() {
                    val action = longClick ?: return
                    if (activation.longPress(press, owner)) action()
                }
                when (key.action) {
                    KeyEvent.ACTION_DOWN -> {
                        if (activation.down(press, owner, key.repeatCount) && longClick != null) {
                            timers[press] = scope.launch { delay(timeout); fireLong() }
                        } else if (key.isLongPress) {
                            fireLong()
                        }
                    }
                    KeyEvent.ACTION_UP -> {
                        timers.remove(press)?.cancel()
                        if (!key.isCanceled && key.eventTime - key.downTime >= timeout) fireLong()
                        if (activation.up(press, owner, key.isCanceled)) click()
                    }
                }
                true
            }
            .zIndex(if (focused) 1f else 0f)
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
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
                    shape = containerShape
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
                drawRect(if (isAppCard) fill else lerp(fill, raisedFill, progress))
            })
            content()
            Box(
                Modifier.matchParentSize()
                    .graphicsLayer {
                        alpha = if (isAppCard || motion == 0) {
                            if (focused || moving) 1f else 0f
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
                        val radius = CornerRadius((if (isAppCard) 11.dp else 9.dp).toPx())
                        drawRoundRect(
                            color = InkBlack, topLeft = inset, size = outlineSize,
                            cornerRadius = radius, style = Stroke(backing),
                        )
                        drawRoundRect(
                            color = focusInk, topLeft = inset, size = outlineSize,
                            cornerRadius = radius, style = Stroke((if (moving) 3.dp else LauncherDesign.focusStroke).toPx()),
                        )
                    },
            )
        }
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
    width: androidx.compose.ui.unit.Dp = LauncherDesign.cardWidth(size),
    moving: Boolean = false,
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
        modifier.width(width).aspectRatio(LauncherDesign.cardRatio)
            .semantics { if (banner != null) contentDescription = app.label },
        fill = MaterialTheme.colorScheme.surface,
        onFocused = onFocused,
        onLongClick = options,
        onClick = open,
        isAppCard = true,
        moving = moving,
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
                        color = if (asset == null && app.banner != null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }
    }
}
