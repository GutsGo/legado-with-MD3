package io.legado.app.ui.dict

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.legado.app.R
import io.legado.app.ui.theme.LegadoTheme
import io.legado.app.ui.widget.components.icon.symbols.AppSymbols

/**
 * 结构化词典正文：音标 + 发音、标签、可折叠分区。
 *
 * 分区展开状态是纯 UI 兜底状态，放在组合内，不进入 ViewModel。
 */
@Composable
fun DictArticleContent(
    article: DictArticle,
    modifier: Modifier = Modifier,
) {
    val expandedSections = remember(article) { mutableStateMapOf<String, Boolean>() }
    val context = LocalContext.current
    val player = rememberDictAudioPlayer()
    val failedText = stringResource(R.string.dict_pronounce_failed)

    Column(modifier = modifier) {
        DictArticleHeader(
            article = article,
            onPlayAudio = { url ->
                player.play(url) {
                    Toast.makeText(context, failedText, Toast.LENGTH_SHORT).show()
                }
            },
        )
        article.sections.forEachIndexed { index, section ->
            // 用下标参与 key：规则给错重复 key 时不会让两个分区共享展开状态
            val stateKey = index.toString() + ':' + section.key
            val expanded = expandedSections[stateKey] ?: !section.collapsedByDefault
            DictSectionBlock(
                section = section,
                expanded = expanded,
                onToggle = { expandedSections[stateKey] = !expanded },
            )
        }
    }
}

@Composable
private fun DictArticleHeader(
    article: DictArticle,
    onPlayAudio: (String) -> Unit,
) {
    val typography = LegadoTheme.typography
    val colors = LegadoTheme.colorScheme
    Column(modifier = Modifier.padding(bottom = 4.dp)) {
        val audioUrl = article.audioUrl
        if (article.phonetics.isNotEmpty() || audioUrl != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val phoneticText = remember(article.phonetics) {
                    buildAnnotatedString {
                        article.phonetics.forEachIndexed { index, phonetic ->
                            if (index > 0) append("　")
                            if (phonetic.region.isNotBlank()) {
                                withStyle(
                                    androidx.compose.ui.text.SpanStyle(
                                        fontSize = 11.sp,
                                        color = colors.onSurfaceVariant,
                                    )
                                ) {
                                    append(phonetic.region)
                                    append(' ')
                                }
                            }
                            withStyle(
                                androidx.compose.ui.text.SpanStyle(
                                    fontSize = 13.sp,
                                    color = colors.onSurfaceVariant,
                                )
                            ) {
                                append('/')
                                append(phonetic.value)
                                append('/')
                            }
                        }
                    }
                }
                Text(
                    text = phoneticText,
                    style = typography.bodySmall,
                    modifier = Modifier.weight(1f),
                )
                if (audioUrl != null) {
                    IconButton(onClick = { onPlayAudio(audioUrl) }) {
                        Icon(
                            imageVector = AppSymbols.VolumeUp,
                            contentDescription = stringResource(R.string.dict_pronounce),
                            tint = colors.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
        article.forms?.let { forms ->
            Text(
                text = forms,
                style = typography.bodySmall,
                fontSize = 11.sp,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 2.dp),
            )
        }
        if (article.tags.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                article.tags.forEach { tag -> DictTagChip(tag) }
            }
        }
    }
}

@Composable
private fun DictTagChip(text: String) {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = LegadoTheme.colorScheme.surfaceContainerHigh,
    ) {
        Text(
            text = text,
            style = LegadoTheme.typography.labelSmall,
            color = LegadoTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun DictSectionBlock(
    section: DictSection,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    val colors = LegadoTheme.colorScheme
    val expandLabel = stringResource(R.string.dict_section_expand)
    val collapseLabel = stringResource(R.string.dict_section_collapse)
    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.6f))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClickLabel = if (expanded) collapseLabel else expandLabel) {
                    onToggle()
                }
                .semantics {
                    heading()
                    stateDescription = if (expanded) collapseLabel else expandLabel
                }
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = section.title,
                style = LegadoTheme.typography.labelLarge,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = AppSymbols.ExpandMore,
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier
                    .size(18.dp)
                    .rotate(if (expanded) 180f else 0f),
            )
        }
        if (expanded) {
            Column(
                modifier = Modifier.padding(bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                section.items.forEach { item -> DictItemRow(item) }
            }
        }
    }
}

@Composable
private fun DictItemRow(item: DictItem) {
    val colors = LegadoTheme.colorScheme
    when (item) {
        is DictItem.Definition -> DictDefinitionRow(item)
        is DictItem.Pair -> Row(verticalAlignment = Alignment.Top) {
            Text(
                text = item.term,
                style = LegadoTheme.typography.bodyMediumEmphasized,
                fontSize = 13.sp,
                color = colors.onSurface,
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = item.text,
                style = LegadoTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
        }

        is DictItem.Sentence -> Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = item.text,
                style = LegadoTheme.typography.bodyMedium,
                color = colors.onSurface,
            )
            item.translation?.let { translation ->
                Text(
                    text = translation,
                    style = LegadoTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
        }

        is DictItem.Prose -> Text(
            text = item.text,
            style = LegadoTheme.typography.bodySmall,
            fontStyle = FontStyle.Italic,
            color = colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun DictDefinitionRow(item: DictItem.Definition) {
    val colors = LegadoTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
    ) {
        item.pos?.let { pos ->
            DictPosChip(pos)
            Spacer(Modifier.width(6.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            val body: AnnotatedString = remember(item.lead, item.text, colors.onSurfaceVariant) {
                buildAnnotatedString {
                    item.lead?.let { lead ->
                        withStyle(
                            androidx.compose.ui.text.SpanStyle(
                                color = colors.onSurfaceVariant,
                                fontSize = 11.sp,
                            )
                        ) {
                            append(lead)
                            append(' ')
                        }
                    }
                    append(item.text)
                }
            }
            if (item.text.isNotEmpty() || item.lead != null) {
                Text(
                    text = body,
                    style = LegadoTheme.typography.bodyMedium,
                    color = colors.onSurface,
                )
            }
            item.translation?.let { translation ->
                Text(
                    text = translation,
                    style = LegadoTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun DictPosChip(pos: String) {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = LegadoTheme.colorScheme.primaryContainer,
    ) {
        Text(
            text = pos,
            style = LegadoTheme.typography.labelSmall,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = LegadoTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
        )
    }
}
