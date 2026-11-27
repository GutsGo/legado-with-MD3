package io.legado.app.ui.widget.components.settingItem

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.legado.app.ui.theme.ComposeEngine
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.SplicedColumnDivider
import io.legado.app.ui.widget.components.icon.symbols.AppSymbols
import top.yukonga.miuix.kmp.basic.BasicComponentDefaults
import top.yukonga.miuix.kmp.preference.ArrowPreference

@Composable
fun ClickableSettingItem(
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    option: String? = null,
    imageVector: ImageVector? = null,
    iconSize: Dp = 24.dp,
    onLongClick: (() -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    val composeEngine = LegadoTheme.composeEngine
    SplicedColumnDivider()

    when (composeEngine) {
        ComposeEngine.Miuix -> {
            ArrowPreference(
                title = title,
                summary = description,
                insideMargin = BasicComponentDefaults.InsideMargin,
                onClick = onClick
            )
        }
        ComposeEngine.Oxygen, ComposeEngine.Material, ComposeEngine.Mochi, ComposeEngine.Coui -> {
            SettingItem(
                modifier = modifier,
                title = title,
                description = description,
                option = option,
                imageVector = imageVector,
                iconSize = iconSize,
                trailingContent = trailingContent ?: {
                    Icon(
                        imageVector = AppSymbols.ChevronRight,
                        contentDescription = null,
                        modifier = Modifier.size(iconSize),
                        tint = LegadoTheme.colorScheme.onSurfaceVariant
                    )
                },
                onClick = onClick,
                onLongClick = onLongClick
            )
        }
    }
}
