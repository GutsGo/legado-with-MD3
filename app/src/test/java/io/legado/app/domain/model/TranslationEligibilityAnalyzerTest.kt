package io.legado.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TranslationEligibilityAnalyzerTest {

    private val chineseChapter = """
        第一章 山雨欲来
        天边压着厚厚的云层，风从山口灌下来，带着潮湿的泥土气息。少年背着旧竹篓，
        沿着青石板路慢慢往镇上走。他记得母亲说过，今天一定要把药换回来。
        镇口的老槐树下，卖豆腐的老人正在收摊。远处传来几声犬吠，雨点终于落了下来。
    """.trimIndent()

    private val englishChapter = """
        The rain had been falling since morning, and the road to the village was empty.
        The boy carried an old basket on his back and walked slowly along the stone path.
        He remembered what his mother had said, and he knew that he could not fail her.
        Under the old tree at the gate, the man who sold tofu was closing his stall.
    """.trimIndent()

    @Test
    fun `chinese book targeting chinese needs no translation`() {
        val result = TranslationEligibilityAnalyzer.analyze(listOf(chineseChapter), "zh")

        assertEquals(TranslationEligibility.SameLanguage, result.eligibility)
        assertEquals("zh", result.detectedLanguage)
    }

    @Test
    fun `chinese book targeting english is translatable`() {
        val result = TranslationEligibilityAnalyzer.analyze(listOf(chineseChapter), "en")

        assertEquals(TranslationEligibility.Needed, result.eligibility)
    }

    @Test
    fun `english book targeting english needs no translation`() {
        val result = TranslationEligibilityAnalyzer.analyze(listOf(englishChapter), "en")

        assertEquals(TranslationEligibility.SameLanguage, result.eligibility)
        assertEquals("en", result.detectedLanguage)
    }

    @Test
    fun `english book targeting chinese is translatable`() {
        val result = TranslationEligibilityAnalyzer.analyze(listOf(englishChapter), "zh")

        assertEquals(TranslationEligibility.Needed, result.eligibility)
    }

    @Test
    fun `alternating bilingual paragraphs are detected`() {
        val bilingual = buildList {
            for (index in 0 until 5) {
                add("这是第${index}段中文原文，讲述少年在山中赶路的故事。")
                add("This is paragraph $index of the English translation, describing the boy on the road.")
            }
        }.joinToString("\n")

        val result = TranslationEligibilityAnalyzer.analyze(listOf(bilingual), "zh")

        assertEquals(TranslationEligibility.Bilingual, result.eligibility)
    }

    @Test
    fun `too little text stays unknown and translatable`() {
        val result = TranslationEligibilityAnalyzer.analyze(listOf("Hi."), "zh")

        assertEquals(TranslationEligibility.Unknown, result.eligibility)
        assertTrue(result.isTranslatable)
    }
}
