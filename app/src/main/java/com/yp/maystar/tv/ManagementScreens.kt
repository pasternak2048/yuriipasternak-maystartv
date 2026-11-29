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

internal data class MenuAction(val id: String, val title: String, val run: () -> Unit)

@Composable
internal fun AppOptions(
    app: LauncherApp, apps: List<LauncherApp>, config: LauncherConfig,
    update: ((LauncherConfig) -> LauncherConfig) -> Unit, dismiss: () -> Unit,
    launch: () -> Unit, info: () -> Unit, uninstall: () -> Unit,
) {
    val id = app.packageName
    val order = apps.map(LauncherApp::packageName)
    val position = order.indexOf(id)
    ActionDialog(app.label, dismiss, buildList {
        add(MenuAction("open", stringResource(R.string.open_app)) { dismiss(); launch() })
        for ((step, label) in listOf(-1 to R.string.move_left, 1 to R.string.move_right)) {
            if (position >= 0 && position + step in order.indices) add(MenuAction("move_$step", stringResource(label)) {
                update { current ->
                    val initial = if (current.sort == SortMode.MANUAL) (current.manualOrder + order).distinct() else order
                    current.copy(sort = SortMode.MANUAL, manualOrder = moveInVisibleOrder(initial, id, step, order.toSet()))
                }
            })
        }
        add(MenuAction("hide", stringResource(R.string.hide_app)) { update { it.copy(hiddenApps = it.hiddenApps + id) }; dismiss() })
        add(MenuAction("info", stringResource(R.string.app_info)) { dismiss(); info() })
        add(MenuAction("uninstall", stringResource(R.string.uninstall)) { dismiss(); uninstall() })
        add(MenuAction("close", stringResource(R.string.close), dismiss))
    })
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
                .background(MaterialTheme.colorScheme.surface, Shape).border(1.dp, MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f), Shape)
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(title, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.headlineSmall, maxLines = 2,
                overflow = TextOverflow.Ellipsis)
            if (description != null) Text(description, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                        fill = MaterialTheme.colorScheme.surfaceVariant,
                        onFocused = { focused = action.id },
                        onClick = action.run,
                    )
                }
            }
        }
    }
}

