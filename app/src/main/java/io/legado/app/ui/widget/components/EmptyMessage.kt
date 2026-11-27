package io.legado.app.ui.widget.components

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.button.series.SmallTonalButton
import io.legado.app.ui.widget.components.icon.AppIcon
import io.legado.app.ui.widget.components.icon.AppIcons
import io.legado.app.ui.widget.components.progressIndicator.AppContainedLoadingIndicator
import io.legado.app.ui.widget.components.text.AnimatedTextLine

/**
 * 空状态：图标 + 文案，可选操作按钮。
 *
 * 图标是装饰性的（`contentDescription = null`），可读语义完全由 [message] 承担，
 * 避免读屏把占位图形当内容念出来。默认用幽灵图标，调用方可按场景传入更贴切的图标。
 */
@Composable
fun EmptyMessage(
    message: String,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    buttonText: String? = null,
    buttonImageVector: ImageVector = AppIcons.Search,
    onButtonClick: (() -> Unit)? = null,
    icon: ImageVector = AppIcons.Ghost,
    iconSize: Dp = 32.dp
) {
    Column(
        modifier = modifier
            .wrapContentSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AnimatedContent(
            targetState = isLoading,
            contentAlignment = Alignment.Center,
            label = "LoadingStateAnimation"
        ) { loading ->
            if (loading) {
                AppContainedLoadingIndicator()
            } else {
                AppIcon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = LegadoTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(iconSize)
                )
            }
        }

        AnimatedTextLine(
            text = message,
            style = LegadoTheme.typography.labelMediumEmphasized,
            textAlign = TextAlign.Center,
            maxLines = 2,
            softWrap = true,
            modifier = Modifier.widthIn(max = 240.dp)
        )

        if (buttonText != null && onButtonClick != null) {
            Spacer(modifier = Modifier.height(8.dp))
            SmallTonalButton(
                onClick = onButtonClick,
                text = buttonText,
                icon = buttonImageVector
            )
        }
    }
}

@Composable
fun EmptyMessage(
    @StringRes messageResId: Int,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    buttonText: String? = null,
    buttonImageVector: ImageVector = AppIcons.Search,
    onButtonClick: (() -> Unit)? = null,
    icon: ImageVector = AppIcons.Ghost,
    iconSize: Dp = 32.dp
) {
    val message = stringResource(id = messageResId)
    EmptyMessage(
        message = message,
        modifier = modifier,
        isLoading = isLoading,
        buttonText = buttonText,
        buttonImageVector = buttonImageVector,
        onButtonClick = onButtonClick,
        icon = icon,
        iconSize = iconSize
    )
}
