package com.yp.maystar.tv

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import java.util.UUID

internal data class MenuAction(val id: String, val title: String, val run: () -> Unit)

private data class AppMenuAction(val title: String, val icon: Int, val run: () -> Unit)

@Composable
internal fun AppOptions(
    app: LauncherApp,
    anchor: Rect?,
    canMove: Boolean,
    update: ((LauncherConfig) -> LauncherConfig) -> Unit,
    dismiss: () -> Unit,
    move: () -> Unit,
    launch: () -> Unit,
    info: () -> Unit,
    uninstall: () -> Unit,
) {
    val actions = buildList {
        add(AppMenuAction(stringResource(R.string.open_app), R.drawable.may_action_open) { dismiss(); launch() })
        if (canMove) add(AppMenuAction(stringResource(R.string.may_move_app), R.drawable.may_action_move, move))
        add(AppMenuAction(stringResource(R.string.may_popup_hide), R.drawable.may_action_hide) {
            update { it.copy(hiddenApps = it.hiddenApps + app.packageName) }
            dismiss()
        })
        add(AppMenuAction(stringResource(R.string.may_popup_info), R.drawable.may_action_info) { dismiss(); info() })
        if (app.canUninstall) {
            add(AppMenuAction(stringResource(R.string.may_popup_uninstall), R.drawable.may_action_uninstall) { dismiss(); uninstall() })
        }
    }
    val requester = remember { FocusRequester() }
    val gap = with(LocalDensity.current) { 6.dp.roundToPx() }
    val margin = with(LocalDensity.current) { 12.dp.roundToPx() }
    val provider = remember(anchor, gap, margin) {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize,
            ) = appMenuPosition(
                anchor = anchor?.let { IntRect(it.left.toInt(), it.top.toInt(), it.right.toInt(), it.bottom.toInt()) }
                    ?: anchorBounds,
                viewport = windowSize,
                menu = popupContentSize,
                gap = gap,
                margin = margin,
                rtl = layoutDirection == LayoutDirection.Rtl,
            )
        }
    }
    Popup(
        popupPositionProvider = provider,
        onDismissRequest = dismiss,
        properties = PopupProperties(focusable = true),
    ) {
        val scheme = MaterialTheme.colorScheme
        val surfaceShape = androidx.compose.foundation.shape.RoundedCornerShape(15.dp)
        val itemShape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp)
        Column(
            Modifier.widthIn(min = 176.dp, max = 218.dp)
                .shadow(10.dp, surfaceShape)
                .background(scheme.surface, surfaceShape)
                .border(1.dp, scheme.onSurfaceVariant.copy(alpha = 0.28f), surfaceShape)
                .padding(6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                app.label, Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                color = scheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            actions.forEachIndexed { index, action ->
                FocusTile(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 34.dp)
                        .conditionalRequester(index == 0, requester),
                    fill = scheme.surface,
                    onFocused = {},
                    onClick = action.run,
                    onLongClick = null,
                    containerShape = itemShape,
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 11.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Image(
                            painterResource(action.icon), null, Modifier.size(17.dp),
                            colorFilter = ColorFilter.tint(scheme.onSurface),
                        )
                        Text(action.title, color = scheme.onSurface, style = MaterialTheme.typography.labelLarge)
                    }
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
