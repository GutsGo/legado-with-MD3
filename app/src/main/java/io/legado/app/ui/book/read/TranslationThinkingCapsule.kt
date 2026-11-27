package io.legado.app.ui.book.read

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.legado.app.R
import io.legado.app.model.translation.TranslationChapterProgress
import io.legado.app.model.translation.TranslationChapterStatus
import io.legado.app.ui.theme.LegadoTheme

/**
 * 翻译进行中的底部胶囊。
 *
 * 点击翻译后立刻出现（不等待首个网络响应）；分块数已知时显示 x/y，模型思考阶段单独提示。
 */
@Composable
fun TranslationProgressCapsule(progress: TranslationChapterProgress) {
    val transition = rememberInfiniteTransition(label = "translationThinking")
    val capsuleAlpha by transition.animateFloat(
        initialValue = 0.62f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2_500),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "translationThinkingAlpha",
    )

    val label = when (progress.status) {
        TranslationChapterStatus.Thinking -> stringResource(R.string.translation_model_thinking)
        TranslationChapterStatus.Translating -> if (progress.totalChunks > 0) {
            stringResource(
                R.string.translation_progress_chunk,
                progress.currentChunk.coerceAtLeast(0),
                progress.totalChunks,
            )
        } else {
            stringResource(R.string.translation_in_progress_indeterminate)
        }
        else -> return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 88.dp)
                .graphicsLayer { alpha = capsuleAlpha },
            shape = RoundedCornerShape(24.dp),
            color = LegadoTheme.colorScheme.surfaceContainer.copy(alpha = 0.72f),
            contentColor = LegadoTheme.colorScheme.onSurface,
            tonalElevation = 2.dp,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    strokeWidth = 2.dp,
                    color = LegadoTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = label,
                    style = LegadoTheme.typography.labelLarge,
                )
            }
        }
    }
}
