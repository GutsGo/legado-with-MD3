package io.legado.app.ui.widget.components.rules

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.TextButton
import androidx.compose.material3.animateFloatingActionButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.legado.app.R
import io.legado.app.ui.widget.components.ActionItem
import io.legado.app.ui.widget.components.AppFloatingActionButton
import io.legado.app.ui.widget.components.EmptyMessage
import io.legado.app.ui.widget.components.SelectionActions
import io.legado.app.ui.widget.components.alert.AppAlertDialog
import io.legado.app.ui.widget.components.icon.AppIcon
import io.legado.app.ui.widget.components.icon.symbols.AppSymbols
import io.legado.app.ui.widget.components.list.ListScaffold
import io.legado.app.ui.widget.components.list.ListUiState
import io.legado.app.ui.widget.components.menu.AppActionGroup
import io.legado.app.ui.widget.components.text.AppText
import io.legado.app.ui.widget.components.topbar.GlassTopAppBarScrollBehavior
import kotlinx.collections.immutable.ImmutableList

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun <T> RuleListScaffold(
    title: String,
    state: ListUiState<T>,
    subtitle: String? = null,
    onBackClick: () -> Unit,
    onSearchToggle: (Boolean) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    searchPlaceholder: String? = null,
    /** 列表为空时的占位文案；为空表示该页面自行处理空状态。搜索无结果时统一显示 [R.string.search_empty]。 */
    emptyMessage: String? = null,
    topBarActions: @Composable RowScope.() -> Unit = {},
    bottomContent: @Composable (ColumnScope.(GlassTopAppBarScrollBehavior) -> Unit)? = null,
    dropDownMenuContent: (@Composable ColumnScope.(dismiss: () -> Unit) -> Unit)? = null,
    /** 声明式溢出菜单；与 [dropDownMenuContent] 二选一，非空时优先。 */
    menuGroups: ImmutableList<AppActionGroup>? = null,
    onMenuAction: (String) -> Unit = {},
    onClearSelection: () -> Unit,
    onSelectAll: () -> Unit,
    onSelectInvert: () -> Unit,
    selectionSecondaryActions: List<ActionItem>,
    onDeleteSelected: (Set<Any>) -> Unit,
    onAddClick: (() -> Unit)? = null,
    floatingActionButton: @Composable () -> Unit = {
        onAddClick?.let { onClick ->
            AppFloatingActionButton(
                onClick = onClick,
                modifier = Modifier.animateFloatingActionButton(
                    visible = state.selectedIds.isEmpty(),
                    alignment = Alignment.BottomEnd,
                ),
                tooltipText = stringResource(R.string.add),
                icon = AppSymbols.Add
            )
        }
    },
    snackbarHostState: SnackbarHostState,
    content: @Composable (PaddingValues) -> Unit
) {
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    AppAlertDialog(
        show = showDeleteConfirmDialog,
        onDismissRequest = { showDeleteConfirmDialog = false },
        title = stringResource(R.string.delete),
        text = stringResource(R.string.sure_del),
        confirmText = stringResource(R.string.ok),
        onConfirm = {
            onDeleteSelected(state.selectedIds)
            showDeleteConfirmDialog = false
        },
        dismissText = stringResource(R.string.cancel),
        onDismiss = { showDeleteConfirmDialog = false }
    )

    ListScaffold(
        title = title,
        subtitle = subtitle,
        state = state,
        onBackClick = onBackClick,
        onSearchToggle = onSearchToggle,
        onSearchQueryChange = onSearchQueryChange,
        searchPlaceholder = searchPlaceholder,
        topBarActions = topBarActions,
        bottomContent = bottomContent,
        dropDownMenuContent = dropDownMenuContent,
        menuGroups = menuGroups,
        onMenuAction = onMenuAction,
        onAddClick = onAddClick,
        floatingActionButton = floatingActionButton,
        snackbarHostState = snackbarHostState,
        selectionActions = SelectionActions(
            onClearSelection = onClearSelection,
            onSelectAll = onSelectAll,
            onSelectInvert = onSelectInvert,
            primaryAction = ActionItem(
                text = stringResource(R.string.delete),
                icon = AppSymbols.Delete,
                onClick = { showDeleteConfirmDialog = true }
            ),
            secondaryActions = selectionSecondaryActions
        ),
        content = { paddingValues ->
            if (emptyMessage != null && state.items.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyMessage(
                        message = if (state.isSearch) {
                            stringResource(R.string.search_empty)
                        } else {
                            emptyMessage
                        },
                        isLoading = state.isLoading
                    )
                }
            } else {
                content(paddingValues)
            }
        }
    )
}
