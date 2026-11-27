package io.legado.app.domain.model

import kotlin.math.abs

/**
 * 双语对照排版：把原文段落与译文段落交替合并，供翻译阅读模式使用。
 *
 * 阅读器的可见段落由 `BookContent.textList` 决定（一个元素即一段），所以这里只合并
 * 已处理的段落列表，不再拆合原始文本——标题剔除、替换规则、简繁转换都已经在
 * `ContentProcessor` 两侧各做了一遍，合并阶段不会遇到标题错位问题。
 *
 * 两个来自真实章节的坑：
 * - 原文里的 `<img>` 段落会被翻译模型原样带回来；如果参与对齐，每张图会展示两次，
 *   并且把后面的文字整体挤偏。结构段落只保留原文那一份，译图丢弃。
 * - 模型可能把一句话拆成两段，导致译文段落数比原文多。单纯按下标比例分配会让
 *   “The grown-ups” 这类边界整体前移；这里改用累计可见文本长度对齐，断句/并段时
 *   仍能落在正确的原文段上。
 */
object BilingualContentMerger {

    private val htmlTagRegex = Regex("<[^>]*>")
    private val imageTagRegex = Regex("<img[^>]*>", RegexOption.IGNORE_CASE)

    /**
     * 交替输出「原文段、译文段」。结构段落（图片等）不配对；文本段落按累计长度
     * 对齐，同一原文段分到多段译文时用空格连接。
     *
     * 纯领域函数，不感知 `BookContent`/presentation，方便单测和跨层复用。
     */
    fun merge(original: List<String>, translated: List<String>): List<String> {
        val originalParagraphs = original.filter { it.isNotBlank() }
        // 模型可能把原文的 <img> 原样带回来；译图一律丢弃，避免同一张图出现两次。
        val translatedParagraphs = translated
            .map { it.replace(imageTagRegex, "").trim() }
            .filter { it.isNotBlank() && isTextual(it) }
        if (translatedParagraphs.isEmpty()) return original
        if (originalParagraphs.isEmpty()) return translatedParagraphs

        val originalTextIndices = originalParagraphs.indices.filter {
            isTextual(originalParagraphs[it])
        }
        if (originalTextIndices.isEmpty()) return originalParagraphs

        val mapping = mapTranslatedToOriginal(
            original = originalTextIndices.map { originalParagraphs[it] },
            translated = translatedParagraphs,
        )
        val buckets = Array(originalTextIndices.size) { mutableListOf<String>() }
        translatedParagraphs.forEachIndexed { index, paragraph ->
            buckets[mapping[index]].add(paragraph)
        }

        val result = ArrayList<String>(originalParagraphs.size * 2)
        var textIndex = 0
        for (paragraph in originalParagraphs) {
            result.add(paragraph)
            if (isTextual(paragraph)) {
                buckets[textIndex].takeIf { it.isNotEmpty() }?.let {
                    result.add(it.joinToString(" ").trim())
                }
                textIndex++
            }
        }
        return result
    }

    /**
     * 译文段落 -> 原文文本段落下标。
     *
     * - 段数相同：严格一对一，避免累计长度的微小误差把相邻段换位。
     * - 译文更多：按累计可见长度对齐最近的原文段边界，能吸收模型把一段拆成多段。
     * - 译文更少：沿用按下标比例分配，让被合并的译文覆盖靠前的原文段。
     */
    private fun mapTranslatedToOriginal(
        original: List<String>,
        translated: List<String>
    ): IntArray {
        val originalCount = original.size
        val translatedCount = translated.size

        if (originalCount == translatedCount) {
            return IntArray(translatedCount) { it }
        }

        if (translatedCount < originalCount) {
            return IntArray(translatedCount) { index ->
                (index.toLong() * originalCount / translatedCount)
                    .toInt()
                    .coerceIn(0, original.lastIndex)
            }
        }

        val originalBounds = cumulativeBounds(original)
        val translatedBounds = cumulativeBounds(translated)
        var cursor = 0
        return IntArray(translatedCount) { index ->
            val target = translatedBounds[index]
            var best = cursor
            while (best + 1 < originalCount &&
                abs(originalBounds[best + 1] - target) <= abs(originalBounds[best] - target)
            ) {
                best++
            }
            cursor = best
            best
        }
    }

    /** 每个段落末尾的累计可见文本长度占比，用于跨语言长度差异下的对齐。 */
    private fun cumulativeBounds(paragraphs: List<String>): DoubleArray {
        val lengths = paragraphs.map { visibleText(it).length.coerceAtLeast(1) }
        val total = lengths.sum().toDouble()
        var accumulated = 0
        return DoubleArray(paragraphs.size) { index ->
            accumulated += lengths[index]
            accumulated / total
        }
    }

    /** 图片、分隔线等只有标签没有可见文字的段落。 */
    private fun isTextual(paragraph: String): Boolean {
        return visibleText(paragraph).any { it.isLetterOrDigit() }
    }

    private fun visibleText(paragraph: String): String {
        return paragraph
            .replace(htmlTagRegex, " ")
            .replace("&nbsp;", " ")
            .trim()
    }
}
