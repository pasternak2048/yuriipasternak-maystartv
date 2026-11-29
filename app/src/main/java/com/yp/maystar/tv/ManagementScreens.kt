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
    app: LauncherApp, anchor: androidx.compose.ui.geometry.Rect?,
    update: ((LauncherConfig) -> LauncherConfig) -> Unit, dismiss: () -> Unit,
    move: () -> Unit, launch: () -> Unit, info: () -> Unit, uninstall: () -> Unit,
) {
    val actions = listOf(
        MenuAction("open", stringResource(R.string.open_app)) { dismiss(); launch() },
        MenuAction("move", stringResource(R.string.may_move_app), move),
        MenuAction("hide", stringResource(R.string.hide_app)) { update { it.copy(hiddenApps = it.hiddenApps + app.packageName) }; dismiss() },
        MenuAction("info", stringResource(R.string.app_info)) { dismiss(); info() },
        MenuAction("uninstall", stringResource(R.string.uninstall)) { dismiss(); uninstall() },
    )
    val requester = remember { FocusRequester() }
    val provider = remember(anchor) {
        object : androidx.compose.ui.window.PopupPositionProvider {
            override fun calculatePosition(anchorBounds: androidx.compose.ui.unit.IntRect,
                windowSize: androidx.compose.ui.unit.IntSize,
                layoutDirection: androidx.compose.ui.unit.LayoutDirection,
                popupContentSize: androidx.compose.ui.unit.IntSize): androidx.compose.ui.unit.IntOffset {
                val rect = anchor
                val x = (rect?.left?.toInt() ?: anchorBounds.left)
                    .coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0))
                val below = rect?.bottom?.toInt() ?: anchorBounds.bottom
                val above = (rect?.top?.toInt() ?: anchorBounds.top) - popupContentSize.height
                val y = (if (below + popupContentSize.height <= windowSize.height) below else above)
                    .coerceIn(0, (windowSize.height - popupContentSize.height).coerceAtLeast(0))
                return androidx.compose.ui.unit.IntOffset(x, y)
            }
        }
    }
    androidx.compose.ui.window.Popup(popupPositionProvider = provider, onDismissRequest = dismiss,
        properties = androidx.compose.ui.window.PopupProperties(focusable = true)) {
        val scheme = MaterialTheme.colorScheme
        Column(Modifier.widthIn(min = 196.dp, max = 270.dp)
            .background(scheme.surface, androidx.compose.foundation.shape.RoundedCornerShape(18.dp))
            .padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(app.label, Modifier.padding(horizontal = 10.dp, vertical = 6.dp), color = scheme.onSurface,
                style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            actions.forEachIndexed { index, action ->
                androidx.tv.material3.Surface(onClick = action.run,
                    modifier = Modifier.fillMaxWidth().conditionalRequester(index == 0, requester),
                    shape = androidx.tv.material3.ClickableSurfaceDefaults.shape(shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)),
                    colors = androidx.tv.material3.ClickableSurfaceDefaults.colors(
                        containerColor = scheme.surface, contentColor = scheme.onSurface,
                        focusedContainerColor = scheme.primary, focusedContentColor = scheme.onPrimary),
                    scale = androidx.tv.material3.ClickableSurfaceDefaults.scale(focusedScale = 1f)) {
                    Text(action.title, Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        style = MaterialTheme.typography.bodyMedium)
                }
            }
            RequestFocus(true, requester)
        }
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

