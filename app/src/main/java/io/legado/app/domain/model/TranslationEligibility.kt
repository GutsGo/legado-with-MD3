package io.legado.app.domain.model

/**
 * 一本书是否需要/适合启用章节翻译。
 *
 * 判定只用于「入口要不要给」和「误开时自动纠正」，不做硬性拦截：语言识别永远有
 * 误判可能，Unknown 一律按可翻译处理，避免把功能藏起来。
 */
enum class TranslationEligibility {
    /** 样本不足或无法判断，默认允许翻译。 */
    Unknown,

    /** 源语言与目标语言不同，可以翻译。 */
    Needed,

    /** 源语言就是目标语言，例如中文书翻成中文。 */
    SameLanguage,

    /** 正文本身已是双语对照（例如英中逐段对照），再翻译没有意义。 */
    Bilingual,
}

/** 只有 Unknown / Needed 保留翻译入口；启发式判定不硬性拦截未知的情况。 */
val TranslationEligibility.isTranslatable: Boolean
    get() = this != TranslationEligibility.SameLanguage &&
            this != TranslationEligibility.Bilingual

data class TranslationEligibilityResult(
    val eligibility: TranslationEligibility = TranslationEligibility.Unknown,
    /** 识别出的源语言代码（zh/en/ja/ko/ru/ar/latin），无法判断时为 null。 */
    val detectedLanguage: String? = null,
    /** 主导文字占全部字母的比例，0..1。 */
    val confidence: Float = 0f,
) {
    val isTranslatable: Boolean
        get() = eligibility.isTranslatable
}

private const val MIN_LETTERS = 40
private const val MIN_PARAGRAPH_LETTERS = 8
private const val MIN_BILINGUAL_PARAGRAPHS = 4
private const val BILINGUAL_SAMPLE_PARAGRAPHS = 10

private val englishStopwords = setOf(
    "the", "and", "of", "to", "in", "a", "is", "that", "it", "for", "on",
    "with", "as", "was", "at", "by", "be", "this", "are", "or", "from",
    "not", "but", "have", "has", "had", "were", "you", "he", "she", "they",
    "his", "her", "their", "we", "i", "an", "been", "would", "there", "which",
)

private val latinWordSeparator = Regex("[^A-Za-z']+")
// 书源正文常带 HTML：标签名/属性是拉丁字母，会污染中文书的语言占比。
private val htmlTag = Regex("<[^>]*>")
private val htmlLineBreak = Regex("(?i)</p\\s*>|<br\\s*/?>")

/**
 * 基于字符脚本比例做轻量语言/双语检测，不依赖外部语言识别服务。
 *
 * 覆盖面：中/日/韩/俄/阿/拉丁字母。拉丁语系只额外区分英文（功能词比例），
 * 法/德/西等一律记作 `latin`——对「翻成英文」来说它们本来就该翻。
 */
object TranslationEligibilityAnalyzer {

    fun analyze(samples: List<String>, targetLanguage: String): TranslationEligibilityResult {
        val text = samples.joinToString("\n")
            .replace(htmlLineBreak, "\n")
            .replace(htmlTag, "")
        val profile = ScriptProfile.of(text)
        if (profile.letters < MIN_LETTERS) {
            return TranslationEligibilityResult()
        }

        val dominant = profile.dominantLanguage()
        if (dominant == null) {
            return TranslationEligibilityResult()
        }

        if (isBilingual(text, targetLanguage)) {
            return TranslationEligibilityResult(
                eligibility = TranslationEligibility.Bilingual,
                detectedLanguage = dominant.language,
                confidence = dominant.ratio,
            )
        }

        if (dominant.language == targetLanguage && dominant.ratio >= 0.75f) {
            return TranslationEligibilityResult(
                eligibility = TranslationEligibility.SameLanguage,
                detectedLanguage = dominant.language,
                confidence = dominant.ratio,
            )
        }

        return TranslationEligibilityResult(
            eligibility = TranslationEligibility.Needed,
            detectedLanguage = dominant.language,
            confidence = dominant.ratio,
        )
    }

    /**
     * 逐段看语言分布：目标语言段落与其它语言段落都占足够比例时，认为原书已经双语。
     * 只要求「两种语言同时明显存在」，不要求严格交替——教材、对照读物版式很多。
     */
    private fun isBilingual(text: String, targetLanguage: String): Boolean {
        val paragraphs = text.split('\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        if (paragraphs.size < BILINGUAL_SAMPLE_PARAGRAPHS) return false

        var targetParagraphs = 0
        var foreignParagraphs = 0
        for (paragraph in paragraphs) {
            val profile = ScriptProfile.of(paragraph)
            if (profile.letters < MIN_PARAGRAPH_LETTERS) continue
            val language = profile.dominantLanguage()?.language ?: continue
            if (language == targetLanguage) {
                targetParagraphs++
            } else {
                // 目标为英文时，非英文的拉丁文本（法/德…）同样算「另一种语言」。
                foreignParagraphs++
            }
        }

        val total = paragraphs.size
        return targetParagraphs >= MIN_BILINGUAL_PARAGRAPHS &&
                foreignParagraphs >= MIN_BILINGUAL_PARAGRAPHS &&
                targetParagraphs.toFloat() / total >= 0.25f &&
                foreignParagraphs.toFloat() / total >= 0.25f
    }
}

private data class DominantLanguage(val language: String, val ratio: Float)

private class ScriptProfile(
    var cjk: Int = 0,
    var kana: Int = 0,
    var hangul: Int = 0,
    var latin: Int = 0,
    var cyrillic: Int = 0,
    var arabic: Int = 0,
    /** 拉丁字母文本里英文功能词的占比；非拉丁文本为 0。 */
    var englishWordRatio: Float = 0f,
) {
    val letters: Int get() = cjk + kana + hangul + latin + cyrillic + arabic

    fun dominantLanguage(): DominantLanguage? {
        val total = letters
        if (total < MIN_PARAGRAPH_LETTERS) return null

        if (kana > 0 && (kana + cjk).toFloat() / total >= 0.5f && kana.toFloat() / total >= 0.03f) {
            return DominantLanguage("ja", (kana + cjk).toFloat() / total)
        }
        val hangulRatio = hangul.toFloat() / total
        if (hangulRatio >= 0.2f) return DominantLanguage("ko", hangulRatio)
        val cyrillicRatio = cyrillic.toFloat() / total
        if (cyrillicRatio >= 0.5f) return DominantLanguage("ru", cyrillicRatio)
        val arabicRatio = arabic.toFloat() / total
        if (arabicRatio >= 0.5f) return DominantLanguage("ar", arabicRatio)
        val cjkRatio = cjk.toFloat() / total
        if (cjkRatio >= 0.5f) return DominantLanguage("zh", cjkRatio)
        val latinRatio = latin.toFloat() / total
        if (latinRatio >= 0.6f) {
            val language = if (englishWordRatio >= 0.15f) "en" else "latin"
            return DominantLanguage(language, latinRatio)
        }
        return null
    }

    companion object {
        fun of(text: String): ScriptProfile {
            val profile = ScriptProfile()
            for (char in text) {
                when {
                    char.isHiraganaOrKatakana() -> profile.kana++
                    char.isHangul() -> profile.hangul++
                    char.isCjkIdeograph() -> profile.cjk++
                    char in 'A'..'Z' || char in 'a'..'z' -> profile.latin++
                    char in '\u0400'..'\u04FF' -> profile.cyrillic++
                    char in '\u0600'..'\u06FF' -> profile.arabic++
                }
            }
            if (profile.latin > 0) {
                profile.englishWordRatio = englishWordRatio(text)
            }
            return profile
        }

        /** 功能词（the/and/of…）在英文里通常占 25%～45%，其它拉丁语系明显更低。 */
        private fun englishWordRatio(text: String): Float {
            val words = text.split(latinWordSeparator)
                .filter { it.length >= 2 }
                .take(600)
            if (words.size < 5) return 0f
            val hits = words.count { it.lowercase() in englishStopwords }
            return hits.toFloat() / words.size
        }
    }
}

private fun Char.isHiraganaOrKatakana(): Boolean =
    this in '\u3040'..'\u30FF'

private fun Char.isHangul(): Boolean =
    this in '\uAC00'..'\uD7A3' || this in '\u1100'..'\u11FF'

private fun Char.isCjkIdeograph(): Boolean =
    this in '\u4E00'..'\u9FFF' ||
            this in '\u3400'..'\u4DBF' ||
            this in '\uF900'..'\uFAFF'
