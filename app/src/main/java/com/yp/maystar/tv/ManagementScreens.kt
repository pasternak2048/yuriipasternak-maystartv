package com.yp.maystar.tv

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import java.util.UUID

internal enum class AppFilter { ALL, FAVORITES, RECENT }

@Composable
internal fun AppsScreen(
    apps: List<LauncherApp>,
    favorites: List<String>,
    recent: List<String>,
    filter: AppFilter,
    query: String,
    changeFilter: (AppFilter) -> Unit,
    changeQuery: (String) -> Unit,
    sort: SortMode,
    cardSize: Int,
    loading: Boolean,
    error: Boolean,
    previousFocus: () -> String,
    restore: Int,
    focused: (String) -> Unit,
    back: () -> Unit,
    openHidden: () -> Unit,
    changeSort: (SortMode) -> Unit,
    launch: (LauncherApp) -> Unit,
    options: (LauncherApp) -> Unit,
) {
    var dialog by rememberSaveable { mutableStateOf<String?>(null) }
    var menuRestore by remember { mutableStateOf(0) }
    val matchingApps = remember(apps, favorites, recent, filter, query) {
        val allowed = when (filter) {
            AppFilter.ALL -> null
            AppFilter.FAVORITES -> favorites.toSet()
            AppFilter.RECENT -> recent.toSet()
        }
        apps.filter { app ->
            (allowed == null || app.packageName in allowed) &&
                (query.isEmpty() || app.label.contains(query, ignoreCase = true))
        }
    }
    fun dismiss() {
        dialog = null
        menuRestore++
    }
    val requester = remember { FocusRequester() }
    val grid = rememberLazyGridState()
    val targets = listOf("back", "sort", "filter", "hidden")
    val missingFocus by remember(matchingApps, targets, previousFocus) {
        derivedStateOf {
            val item = previousFocus()
            item !in targets && matchingApps.none { it.packageName == item }
        }
    }
    var pending by remember { mutableStateOf<String?>(null) }
    val restoreGate = remember { FocusRestoreGate<Pair<Int, Int>>() }
    LaunchedEffect(restore, menuRestore, missingFocus) {
        if (dialog != null) return@LaunchedEffect
        if (!restoreGate.shouldRestore(restore to menuRestore, missingFocus)) return@LaunchedEffect
        val previousItem = previousFocus()
        pending = when {
            previousItem in targets -> previousItem
            !missingFocus -> previousItem
            previousItem.isEmpty() -> "back"
            else -> "filter"
        }
        val index = matchingApps.indexOfFirst { it.packageName == pending }
        if (index >= 0 && grid.layoutInfo.visibleItemsInfo.none { it.index == index }) {
            grid.scrollToItem(index)
        }
    }
    val settled = { pending = null }
    Column(Modifier.fillMaxSize().padding(horizontal = LauncherDesign.horizontalInset, vertical = 24.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val navigation = listOf(
                MenuAction("back", stringResource(R.string.back), back),
                MenuAction("sort", stringResource(R.string.sort_value, sortName(sort))) { dialog = "sort" },
                MenuAction("filter", stringResource(R.string.filter_value, filterName(filter))) { dialog = "filter" },
                MenuAction("hidden", stringResource(R.string.hidden_apps), openHidden),
            )
            navigation.forEach { action ->
                RequestFocus(pending == action.id, requester, settled)
                ActionTile(action.title, Modifier.conditionalRequester(pending == action.id, requester),
                    onFocused = { focused(action.id) }, onClick = action.run)
            }
        }
        Text(stringResource(R.string.all_apps), Modifier.padding(top = 20.dp, bottom = 5.dp), color = Ice,
            style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(R.string.hold_for_options), Modifier.padding(bottom = 10.dp),
            color = SecondaryInk)
        if (query.isNotEmpty()) {
            Text(
                stringResource(R.string.app_search_value, query),
                Modifier.padding(bottom = 8.dp),
                color = SecondaryInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        val status = when {
            error -> stringResource(R.string.load_error)
            loading -> stringResource(R.string.loading_apps)
            apps.isEmpty() -> stringResource(R.string.empty_apps)
            matchingApps.isEmpty() -> stringResource(R.string.empty_app_filter)
            else -> null
        }
        if (status != null) Text(status, color = SecondaryInk)
        LazyVerticalGrid(
            columns = GridCells.Adaptive(LauncherDesign.cardWidth(cardSize) + LauncherDesign.cardGutter * 2),
            state = grid,
            contentPadding = PaddingValues(LauncherDesign.cardGutter),
            horizontalArrangement = Arrangement.spacedBy(LauncherDesign.cardGap),
            verticalArrangement = Arrangement.spacedBy(LauncherDesign.cardGap),
        ) {
            items(matchingApps, key = LauncherApp::packageName) { app ->
                val active = pending == app.packageName
                RequestFocus(active, requester, settled)
                AppCard(app, cardSize, Modifier.conditionalRequester(active, requester),
                    onFocused = { focused(app.packageName) },
                    open = { launch(app) }, options = { options(app) })
            }
        }
    }
    when (dialog) {
        "sort" -> ActionDialog(
            title = stringResource(R.string.sort),
            dismiss = ::dismiss,
            actions = SortMode.entries.map { mode ->
                MenuAction(mode.name, sortName(mode)) { changeSort(mode); dismiss() }
            },
            initial = sort.name,
        )
        "filter" -> {
            val filters = AppFilter.entries.map { candidate ->
                MenuAction(candidate.name, stringResource(
                    if (filter == candidate) R.string.checked_name else R.string.unchecked_name,
                    filterName(candidate),
                )) { changeFilter(candidate); dismiss() }
            }
            val actions = buildList {
                addAll(filters)
                add(MenuAction("search", stringResource(R.string.app_search)) { dialog = "search" })
                if (query.isNotEmpty()) {
                    add(MenuAction("clear", stringResource(R.string.clear_app_search)) {
                        changeQuery("")
                        dismiss()
                    })
                }
            }
            ActionDialog(
                title = stringResource(R.string.filter_apps),
                dismiss = ::dismiss,
                actions = actions,
                initial = filter.name,
            )
        }
        "search" -> TextEntryDialog(
            purpose = TextEntryPurpose.SEARCH,
            title = stringResource(R.string.app_search),
            original = query,
            dismiss = { dialog = "filter" },
        ) { text -> changeQuery(text); dismiss() }
    }
}

@Composable
private fun filterName(filter: AppFilter) = stringResource(when (filter) {
    AppFilter.ALL -> R.string.all_apps
    AppFilter.FAVORITES -> R.string.favorites
    AppFilter.RECENT -> R.string.recent
})

@Composable
private fun sortName(mode: SortMode) = stringResource(when (mode) {
    SortMode.MANUAL -> R.string.sort_manual
    SortMode.ALPHABETICAL -> R.string.sort_alphabetical
    SortMode.RECENT -> R.string.recent
})

internal data class MenuAction(val id: String, val title: String, val run: () -> Unit)

@Composable
internal fun AppOptions(
    selection: AppSelection,
    appAvailable: Boolean,
    config: LauncherConfig,
    allApps: List<LauncherApp>,
    byPackage: Map<String, LauncherApp>,
    update: ((LauncherConfig) -> LauncherConfig) -> Unit,
    dismiss: () -> Unit,
    launch: () -> Unit,
    info: () -> Unit,
    uninstall: () -> Unit,
) {
    val id = selection.app.packageName
    val selectedChannel = config.channels.firstOrNull { it.id == selection.row }
    var picking by remember { mutableStateOf(false) }
    var hiding by remember { mutableStateOf(false) }
    if (hiding) {
        ActionDialog(
            title = stringResource(R.string.hide_confirm, selection.app.label),
            dismiss = { hiding = false },
            actions = listOf(
                MenuAction("hide", stringResource(R.string.hide_app)) {
                    update { it.copy(hiddenApps = it.hiddenApps + id) }
                    dismiss()
                },
                MenuAction("cancel", stringResource(R.string.cancel)) { hiding = false },
            ),
            initial = "cancel",
        )
        return
    }
    if (picking) {
        ActionDialog(
            title = stringResource(R.string.add_to_channel),
            dismiss = { picking = false },
            description = stringResource(R.string.channel_picker_hint),
            actions = config.channels.map { channel ->
                MenuAction(channel.id, stringResource(
                    if (id in channel.apps) R.string.checked_name else R.string.unchecked_name,
                    channel.name,
                )) {
                    update { current ->
                        current.copy(channels = current.channels.map {
                            if (it.id != channel.id) it
                            else it.copy(apps = if (id in it.apps) it.apps - id else it.apps + id)
                        })
                    }
                }
            } + MenuAction("done", stringResource(R.string.done)) { picking = false },
        )
        return
    }
    val availableIds = byPackage.keys
    val order = when {
        selection.row == FAVORITES -> config.favorites.filter { it in availableIds }
        selection.row == ALL && config.sort == SortMode.MANUAL -> allApps.map(LauncherApp::packageName)
        selectedChannel != null -> selectedChannel.apps.filter { it in availableIds }
        else -> emptyList()
    }
    val position = order.indexOf(id)
    val actions = buildList {
        if (appAvailable) {
            add(MenuAction("open", stringResource(R.string.open_app)) { dismiss(); launch() })
            add(MenuAction("favorite", stringResource(
                if (id in config.favorites) R.string.remove_favorite else R.string.add_favorite,
            )) {
                update {
                    it.copy(favorites = if (id in it.favorites) it.favorites - id else it.favorites + id)
                }
                if (selection.row == FAVORITES) dismiss()
            })
            for ((step, label) in listOf(-1 to R.string.move_left, 1 to R.string.move_right)) {
                if (position >= 0 && position + step in order.indices) {
                    add(MenuAction("move_$step", stringResource(label)) {
                        update { current ->
                            when {
                                selection.row == FAVORITES -> current.copy(
                                    favorites = moveInVisibleOrder(current.favorites, id, step, availableIds),
                                )
                                selection.row == ALL && current.sort == SortMode.MANUAL -> current.copy(
                                    manualOrder = moveInVisibleOrder(
                                        (current.manualOrder + order).distinct(), id, step, availableIds,
                                    ),
                                )
                                selectedChannel != null -> current.copy(channels = current.channels.map { channel ->
                                    if (channel.id != selectedChannel.id) channel else channel.copy(
                                        apps = moveInVisibleOrder(channel.apps, id, step, availableIds),
                                    )
                                })
                                else -> current
                            }
                        }
                    })
                }
            }
            if (config.channels.isNotEmpty()) {
                add(MenuAction("channel", stringResource(R.string.add_to_channel)) { picking = true })
            }
            if (selectedChannel != null && id in selectedChannel.apps) {
                add(MenuAction("remove", stringResource(R.string.remove_from_channel)) {
                    update { current ->
                        current.copy(channels = current.channels.map {
                            if (it.id == selectedChannel.id) it.copy(apps = it.apps - id) else it
                        })
                    }
                    dismiss()
                })
            }
            add(MenuAction("hide", stringResource(R.string.hide_app)) { hiding = true })
            add(MenuAction("info", stringResource(R.string.app_info)) { dismiss(); info() })
            add(MenuAction("uninstall", stringResource(R.string.uninstall)) { dismiss(); uninstall() })
        }
        add(MenuAction("close", stringResource(R.string.close), dismiss))
    }
    ActionDialog(
        title = selection.app.label,
        dismiss = dismiss,
        actions = actions,
        description = if (appAvailable) null else stringResource(R.string.action_unavailable),
    )
}

private data class ChannelReorder(val id: String, val draft: List<String>)

@Composable
internal fun ChannelsScreen(
    config: LauncherConfig,
    error: Boolean,
    update: ((LauncherConfig) -> LauncherConfig) -> Unit,
    back: () -> Unit,
) {
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    var editing by rememberSaveable { mutableStateOf(false) }
    var deleting by rememberSaveable { mutableStateOf(false) }
    var restore by remember { mutableStateOf(0) }
    var focusId by rememberSaveable { mutableStateOf("create") }
    val requester = remember { FocusRequester() }
    val committedOrder = pinnedChannelOrder(config)
    var reorder by remember { mutableStateOf<ChannelReorder?>(null) }
    var awaitingOrder by remember { mutableStateOf<List<String>?>(null) }
    val submittedOrder = awaitingOrder?.let { draft ->
        (draft + committedOrder).distinct().filter { it in committedOrder }
    }
    val order = reorder?.draft ?: submittedOrder ?: committedOrder
    LaunchedEffect(submittedOrder, committedOrder, error) {
        if (submittedOrder == committedOrder || error) awaitingOrder = null
    }
    val activeChannel = config.channels.firstOrNull { it.id == selected }
    val target = if (focusId == "back" || focusId == "create" || focusId in order) focusId else "create"
    var pending by remember { mutableStateOf<String?>(null) }
    val state = rememberLazyListState()
    LaunchedEffect(restore, target != focusId) {
        pending = target
        val index = order.indexOf(target)
        if (index >= 0 && state.layoutInfo.visibleItemsInfo.none { it.index == index }) {
            state.scrollToItem(index)
        }
    }
    val settle = { pending = null }
    fun close() {
        editing = false
        deleting = false
        selected = null
        restore++
    }

    fun grab(id: String) {
        if (id == ALL || reorder != null) return
        reorder = ChannelReorder(id, order)
        focusId = id
        close()
    }

    fun release(save: Boolean) {
        val active = reorder ?: return
        if (save && active.draft != (submittedOrder ?: committedOrder)) {
            awaitingOrder = active.draft
            update { current ->
                val latest = pinnedChannelOrder(current)
                current.copy(rowOrder = (active.draft + latest).distinct().filter { it in latest })
            }
        }
        reorder = null
        focusId = active.id
        restore++
    }

    BackHandler(enabled = reorder != null) { release(save = false) }
    ManagerPane(
        stringResource(R.string.channels), back, pending == "back", requester, settle,
        onBackFocused = { focusId = "back" },
        modifier = Modifier.onPreviewKeyEvent { event ->
            val active = reorder ?: return@onPreviewKeyEvent false
            val step = when (event.key) {
                Key.DirectionUp -> -1
                Key.DirectionDown -> 1
                Key.DirectionLeft, Key.DirectionRight -> return@onPreviewKeyEvent true
                else -> return@onPreviewKeyEvent false
            }
            if (event.type == KeyEventType.KeyDown) {
                val draft = moveInVisibleOrder(active.draft, active.id, step, active.draft.toSet() - ALL)
                if (draft != active.draft) {
                    val destination = draft.indexOf(active.id)
                    val layout = state.layoutInfo
                    val fullyVisible = layout.visibleItemsInfo.filter {
                        it.offset >= layout.viewportStartOffset && it.offset + it.size <= layout.viewportEndOffset
                    }
                    if (fullyVisible.none { it.index == destination }) {
                        val index = if (step < 0) destination else destination - fullyVisible.size + 1
                        state.requestScrollToItem(index.coerceIn(0, destination))
                    }
                    reorder = active.copy(draft = draft)
                }
            }
            true
        },
    ) {
        Text(stringResource(if (reorder == null) R.string.channel_hint else R.string.channel_reorder_hint), color = SecondaryInk)
        RequestFocus(pending == "create", requester, settle)
        ActionTile(
            stringResource(R.string.create_channel),
            Modifier.conditionalRequester(pending == "create", requester),
            onFocused = { focusId = "create" },
        ) { if (reorder == null) editing = true }
        LazyColumn(
            state = state,
            contentPadding = PaddingValues(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(order, key = { it }) { id ->
                val channel = config.channels.firstOrNull { it.id == id }
                val hidden = id != ALL && (id in config.hiddenRows || channel?.hidden == true ||
                    (id == RECENT && !config.settings.recents))
                val label = rowTitle(id, config.channels)
                val title = when {
                    id == reorder?.id -> stringResource(R.string.channel_moving, label)
                    id == ALL -> stringResource(R.string.channel_pinned, label)
                    hidden -> stringResource(R.string.hidden_name, label)
                    else -> label
                }
                RequestFocus(pending == id, requester, settle)
                ActionTile(
                    title,
                    Modifier.fillMaxWidth().conditionalRequester(pending == id, requester),
                    onFocused = { focusId = id },
                    onLongClick = if (id == ALL) null else { { grab(id) } },
                    longClickLabel = if (id == ALL) null else stringResource(R.string.reorder_channel),
                ) {
                    val active = reorder
                    if (active == null) selected = id
                    else if (id == active.id) release(save = true)
                }
            }
        }
    }

    val id = selected
    when {
        editing -> {
            TextEntryDialog(
                purpose = TextEntryPurpose.CHANNEL,
                title = stringResource(if (id == null) R.string.create_channel else R.string.rename_channel),
                original = activeChannel?.name.orEmpty(),
                dismiss = { if (id == null) close() else editing = false },
            ) { name ->
                if (id == null) {
                    val newChannel = Channel(UUID.randomUUID().toString(), name, emptyList())
                    update { current ->
                        current.copy(channels = current.channels + newChannel,
                            rowOrder = pinnedChannelOrder(current) + newChannel.id)
                    }
                } else {
                    update { current ->
                        current.copy(channels = current.channels.map {
                            if (it.id == id) it.copy(name = name) else it
                        })
                    }
                }
                close()
            }
        }
        deleting && activeChannel != null -> ActionDialog(
            title = stringResource(R.string.delete_confirm, activeChannel.name),
            dismiss = { deleting = false },
            actions = listOf(
                MenuAction("delete", stringResource(R.string.delete_channel)) {
                    update { current ->
                        current.copy(channels = current.channels.filterNot { it.id == id },
                            rowOrder = current.rowOrder.filterNot { it == id })
                    }
                    focusId = "create"
                    close()
                },
                MenuAction("cancel", stringResource(R.string.cancel)) { deleting = false },
            ),
            initial = "cancel",
        )
        id != null && id in order -> {
            val hidden = id in config.hiddenRows || activeChannel?.hidden == true ||
                (id == RECENT && !config.settings.recents)
            val actions = buildList {
                if (id != ALL) add(MenuAction("visible", stringResource(if (hidden) R.string.show_channel else R.string.hide_channel)) {
                    update { current ->
                        if (activeChannel != null) {
                            current.copy(channels = current.channels.map {
                                if (it.id == id) it.copy(hidden = !it.hidden) else it
                            })
                        } else {
                            current.copy(
                                hiddenRows = if (hidden) current.hiddenRows - id else current.hiddenRows + id,
                                settings = if (id == RECENT) current.settings.copy(recents = hidden) else current.settings,
                            )
                        }
                    }
                })
                if (id != ALL) {
                    add(MenuAction("reorder", stringResource(R.string.reorder_channel)) { grab(id) })
                }
                if (activeChannel != null) {
                    add(MenuAction("rename", stringResource(R.string.rename_channel)) { editing = true })
                    add(MenuAction("delete", stringResource(R.string.delete_channel)) { deleting = true })
                }
                add(MenuAction("done", stringResource(R.string.done), ::close))
            }
            ActionDialog(
                title = rowTitle(id, config.channels),
                dismiss = ::close,
                actions = actions,
                description = if (id == ALL) stringResource(R.string.channel_pin_hint) else null,
            )
        }
    }
}

@Composable
internal fun HiddenAppsScreen(
    apps: List<LauncherApp>,
    hidden: Set<String>,
    update: ((LauncherConfig) -> LauncherConfig) -> Unit,
    back: () -> Unit,
) {
    var selected by remember { mutableStateOf<LauncherApp?>(null) }
    val requester = remember { FocusRequester() }
    var target by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { target = "back" }
    val settle = { target = null }
    val hiddenApps = remember(apps, hidden) { apps.filter { it.packageName in hidden } }
    ManagerPane(stringResource(R.string.hidden_apps), back, target == "back", requester, settle) {
        if (hiddenApps.isEmpty()) Text(stringResource(R.string.empty_hidden), color = SecondaryInk)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(hiddenApps, key = LauncherApp::packageName) { app ->
                val active = target == app.packageName
                RequestFocus(active, requester, settle)
                ActionTile(app.label, Modifier.fillMaxWidth().conditionalRequester(active, requester)) {
                    selected = app
                }
            }
        }
    }
    selected?.let { app ->
        val dismiss = { selected = null; target = app.packageName }
        ActionDialog(
            title = app.label,
            dismiss = dismiss,
            actions = listOf(
                MenuAction("restore", stringResource(R.string.show_app)) {
                    update { it.copy(hiddenApps = it.hiddenApps - app.packageName) }
                    selected = null
                    target = "back"
                },
                MenuAction("cancel", stringResource(R.string.cancel), dismiss),
            ),
        )
    }
}

@Composable
internal fun SettingsScreen(
    settings: LauncherSettings,
    update: ((LauncherConfig) -> LauncherConfig) -> Unit,
    back: () -> Unit,
) {
    var settingDialog by remember { mutableStateOf<String?>(null) }
    var restore by remember { mutableStateOf(0) }
    var previous by rememberSaveable { mutableStateOf("clock") }
    var pending by remember { mutableStateOf<String?>(null) }
    val requester = remember { FocusRequester() }
    val list = androidx.compose.foundation.lazy.rememberLazyListState()

    fun change(transform: (LauncherSettings) -> LauncherSettings) {
        update { it.copy(settings = transform(it.settings)) }
    }
    fun dismiss() {
        settingDialog = null
        restore++
    }
    val cardSizes = labels(R.string.compact, R.string.standard, R.string.large)
    val animationLevels = labels(R.string.motion_off, R.string.motion_subtle, R.string.motion_full)
    val ambientModes = labels(R.string.off, R.string.ambient_subtle, R.string.ambient_medium, R.string.ambient_strong)
    val toggleOptions = labels(R.string.off, R.string.on)
    val options = listOf(
        SettingOption("clock", stringResource(R.string.clock), toggleOptions, if (settings.clock) 1 else 0) {
            index -> change { it.copy(clock = index == 1) }
        },
        SettingOption("recents", stringResource(R.string.recent), toggleOptions, if (settings.recents) 1 else 0) {
            index -> update {
                it.copy(settings = it.settings.copy(recents = index == 1),
                    hiddenRows = if (index == 1) it.hiddenRows - RECENT else it.hiddenRows)
            }
        },
        SettingOption("size", stringResource(R.string.card_size), cardSizes, settings.cardSize) {
            index -> change { it.copy(cardSize = index) }
        },
        SettingOption("animation", stringResource(R.string.animation), animationLevels, settings.animation) {
            index -> change { it.copy(animation = index) }
        },
        SettingOption("ambient", stringResource(R.string.ambient_lighting), ambientModes, settings.ambient) {
            index -> change { it.copy(ambient = index) }
        },
    )
    val actions = options.map { option ->
        MenuAction(
            option.id, stringResource(R.string.setting_value, option.title,
                option.choices.getOrElse(option.selected) { option.choices.first() }),
        ) { settingDialog = option.id }
    } + MenuAction("reset", stringResource(R.string.restore_defaults)) { settingDialog = "reset" }

    LaunchedEffect(restore) {
        pending = previous
        val index = actions.indexOfFirst { it.id == previous }
        if (index >= 0 && list.layoutInfo.visibleItemsInfo.none { it.index == index }) {
            list.scrollToItem(index)
        }
    }
    val settle = { pending = null }
    ManagerPane(stringResource(R.string.settings), back, pending == "back", requester, settle,
        onBackFocused = { previous = "back" }) {
        LazyColumn(state = list, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(actions, key = MenuAction::id) { action ->
                val active = pending == action.id
                RequestFocus(active, requester, settle)
                ActionTile(action.title, Modifier.fillMaxWidth().conditionalRequester(active, requester),
                    onFocused = { previous = action.id }, onClick = action.run)
            }
        }
    }

    when (val id = settingDialog) {
        null -> Unit
        "reset" -> ActionDialog(
            title = stringResource(R.string.restore_defaults),
            dismiss = ::dismiss,
            description = stringResource(R.string.restore_defaults_hint),
            actions = listOf(
                MenuAction("restore", stringResource(R.string.restore_defaults)) {
                    update { it.copy(settings = LauncherSettings(), hiddenRows = it.hiddenRows - RECENT) }
                    dismiss()
                },
                MenuAction("cancel", stringResource(R.string.cancel), ::dismiss),
            ),
            initial = "cancel",
        )
        else -> options.firstOrNull { it.id == id }?.let { option ->
            ActionDialog(
                title = option.title,
                dismiss = ::dismiss,
                actions = option.choices.mapIndexed { index, label ->
                    MenuAction(index.toString(),
                        stringResource(if (index == option.selected) R.string.checked_name else R.string.unchecked_name,
                            label)) {
                        option.change(index)
                        dismiss()
                    }
                },
                initial = option.selected.toString(),
            )
        }
    }
}

private data class SettingOption(
    val id: String,
    val title: String,
    val choices: List<String>,
    val selected: Int,
    val change: (Int) -> Unit,
)

@Composable
private fun labels(vararg ids: Int): List<String> = ids.map { stringResource(it) }

@Composable
private fun ManagerPane(
    title: String,
    back: () -> Unit,
    backFocused: Boolean,
    requester: FocusRequester,
    settled: () -> Unit,
    onBackFocused: () -> Unit = {},
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(
        modifier.fillMaxSize().padding(horizontal = LauncherDesign.horizontalInset, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RequestFocus(backFocused, requester, settled)
        ActionTile(stringResource(R.string.back), Modifier.conditionalRequester(backFocused, requester),
            onFocused = onBackFocused, onClick = back)
        Text(title, color = Ice, style = MaterialTheme.typography.headlineMedium, maxLines = 2,
            overflow = TextOverflow.Ellipsis)
        content()
    }
}

@Composable
internal fun ActionDialog(
    title: String,
    dismiss: () -> Unit,
    actions: List<MenuAction>,
    description: String? = null,
    initial: String? = null,
) {
    val requester = remember { FocusRequester() }
    val list = androidx.compose.foundation.lazy.rememberLazyListState()
    var focused by remember { mutableStateOf(initial) }
    var pending by remember { mutableStateOf<String?>(null) }
    val missingFocus = focused == null || actions.none { it.id == focused }
    LaunchedEffect(missingFocus) {
        val index = actions.indexOfFirst { it.id == focused }.coerceAtLeast(0)
        pending = actions.getOrNull(index)?.id
        if (pending != null && list.layoutInfo.visibleItemsInfo.none { it.index == index }) {
            list.scrollToItem(index)
        }
    }
    Dialog(
        onDismissRequest = dismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            Modifier.widthIn(min = 345.dp, max = 490.dp).fillMaxHeight(0.8f)
                .background(Tile, Shape).border(1.dp, Line, Shape)
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(title, color = Ice, style = MaterialTheme.typography.headlineSmall, maxLines = 2,
                overflow = TextOverflow.Ellipsis)
            if (description != null) Text(description, color = SecondaryInk)
            LazyColumn(
                state = list,
                contentPadding = PaddingValues(vertical = 5.dp, horizontal = 4.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                items(actions, key = MenuAction::id) { action ->
                    val active = action.id == pending
                    RequestFocus(active, requester) { pending = null }
                    ActionTile(
                        action.title,
                        Modifier.fillMaxWidth().conditionalRequester(active, requester),
                        fill = MaterialTheme.colorScheme.background,
                        onFocused = { focused = action.id },
                        onClick = action.run,
                    )
                }
            }
        }
    }
}

private enum class TextEntryPurpose(
    val label: Int,
    val hint: Int,
    val action: Int,
    val limit: Int,
    val imeAction: ImeAction,
) {
    CHANNEL(R.string.channel_name, R.string.channel_name_hint, R.string.save, 40, ImeAction.Done),
    SEARCH(R.string.app_search_label, R.string.app_search_hint, R.string.app_search, 80, ImeAction.Search),
}

@Composable
private fun TextEntryDialog(
    purpose: TextEntryPurpose,
    title: String,
    original: String,
    dismiss: () -> Unit,
    save: (String) -> Unit,
) {
    var name by rememberSaveable(original) { mutableStateOf(original) }
    var hasFocus by remember { mutableStateOf(false) }
    val request = remember { FocusRequester() }
    val saveButton = remember { FocusRequester() }
    val cancelButton = remember { FocusRequester() }
    val canSave = name.isNotBlank()
    val accent = MaterialTheme.colorScheme.primary
    fun submit() {
        val normalized = name.trim()
        if (normalized.isNotEmpty()) save(normalized)
    }
    Dialog(dismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier.widthIn(min = 360.dp, max = 490.dp).background(Tile, Shape)
                .padding(22.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(title, color = Ice, style = MaterialTheme.typography.headlineSmall)
            val label = stringResource(purpose.label)
            Text(label, color = SecondaryInk)
            BasicTextField(
                value = name,
                onValueChange = { name = it.take(purpose.limit) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 42.dp).focusRequester(request)
                    .onFocusChanged { hasFocus = it.isFocused }
                    // The single-line editor can consume Down before directional focus search.
                    .onPreviewKeyEvent { event ->
                        if (event.key != Key.DirectionDown) return@onPreviewKeyEvent false
                        if (event.type == KeyEventType.KeyDown) {
                            val target = if (canSave) saveButton else cancelButton
                            target.requestFocus()
                        }
                        true
                    }
                    .border(2.dp, if (hasFocus) accent else SecondaryInk, Shape)
                    .padding(12.dp),
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = Ice),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = purpose.imeAction),
                keyboardActions = KeyboardActions(onDone = { submit() }, onSearch = { submit() }),
                cursorBrush = SolidColor(accent),
            )
            RequestFocus(true, request)
            if (!canSave) Text(stringResource(purpose.hint), color = SecondaryInk)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (canSave) {
                    ActionTile(
                        stringResource(purpose.action),
                        modifier = Modifier.focusProperties { up = request }.focusRequester(saveButton),
                        fill = MaterialTheme.colorScheme.background,
                        onClick = ::submit,
                    )
                }
                ActionTile(
                    stringResource(R.string.cancel),
                    modifier = Modifier.focusProperties { up = request }.focusRequester(cancelButton),
                    fill = MaterialTheme.colorScheme.background,
                    onClick = dismiss,
                )
            }
        }
    }
}
