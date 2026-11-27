package io.legado.app.data.entities

import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 翻译开关是章节级的：每章记录自己的开关结果，换章恢复目标章的状态，
 * 返回上一章不能丢失当时的选择。
 */
class BookTranslationChapterScopeTest {

    private val gson = Gson()

    @Test
    fun `translation state is remembered per chapter`() {
        val book = Book()

        book.setTranslationMode(true, 8)
        assertTrue(book.getTranslationMode())
        assertEquals(8, book.getTranslationChapterIndex())
        assertTrue(book.isTranslationEnabledForChapter(8))

        // 进入未开翻译的下一章：当前态关闭，但第 8 章的选择仍保留。
        book.restoreTranslationModeForChapter(9)
        assertFalse(book.getTranslationMode())
        assertNull(book.getTranslationChapterIndex())
        assertTrue(book.isTranslationEnabledForChapter(8))
        assertFalse(book.isTranslationEnabledForChapter(9))

        // 回到第 8 章：恢复当时未关闭的翻译。
        book.restoreTranslationModeForChapter(8)
        assertTrue(book.getTranslationMode())
        assertEquals(8, book.getTranslationChapterIndex())
    }

    @Test
    fun `manually disabled chapter is not restored`() {
        val book = Book()

        book.setTranslationMode(true, 8)
        book.setTranslationMode(false, 8)

        assertFalse(book.isTranslationEnabledForChapter(8))
        book.restoreTranslationModeForChapter(8)
        assertFalse(book.getTranslationMode())
        assertNull(book.getTranslationChapterIndex())
    }

    @Test
    fun `translation chapter set survives config json round trip`() {
        val book = Book()
        book.setTranslationMode(true, 3)
        book.setTranslationMode(true, 8)
        book.restoreTranslationModeForChapter(3)

        val restored = gson.fromJson(
            gson.toJson(book.config),
            Book.ReadConfig::class.java,
        )

        assertTrue(restored.translationMode)
        assertEquals(3, restored.translationChapterIndex)
        assertEquals(listOf(3, 8), restored.translationEnabledChapters)
    }

    @Test
    fun `legacy config without chapter fields stays disabled`() {
        val restored = gson.fromJson(
            """{"translationMode":true}""",
            Book.ReadConfig::class.java,
        )

        // 老配置没有章节集合；没有章节号的布尔值不能还原成任何一章的开启状态。
        assertTrue(restored.translationMode)
        assertNull(restored.translationChapterIndex)
        assertNull(restored.translationEnabledChapters)
    }
}
