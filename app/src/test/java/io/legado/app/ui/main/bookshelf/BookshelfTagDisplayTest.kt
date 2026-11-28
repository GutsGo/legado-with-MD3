package io.legado.app.ui.main.bookshelf

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BookshelfTagDisplayTest {
    @Test
    fun `all source combinations retain the original order`() {
        val expected = listOf(
            emptyList(),
            listOf("待看"),
            listOf("仙侠"),
            listOf("待看", "仙侠"),
            listOf("120万字"),
            listOf("待看", "120万字"),
            listOf("仙侠", "120万字"),
            listOf("待看", "仙侠", "120万字"),
        )
        expected.forEachIndexed { mask, tags ->
            assertEquals(
                "source mask $mask",
                tags,
                book.getDisplayTags(
                    showCustomTags = mask and 1 != 0,
                    showSourceTags = mask and 2 != 0,
                    showWordCount = mask and 4 != 0,
                ),
            )
        }
        assertEquals(expected.last(), book.toUiItem().displayTags)
    }

    @Test
    fun `overlapping source labels survive when custom tags are hidden`() {
        val overlapping = book.copy(customTag = "仙侠,待看\n120万字")
        assertEquals(listOf("仙侠", "待看", "120万字"), overlapping.getDisplayTags())
        assertEquals(
            listOf("仙侠", "120万字"),
            overlapping.getDisplayTags(showCustomTags = false),
        )
    }

    @Test
    fun `hiding every tag keeps name and author searchable`() {
        val item = book.toUiItem()
        assertTrue(item.book.getDisplayTags(false, false, false).isEmpty())
        // 搜索只匹配书名与作者名；标签、分类、字数、来源名不再参与匹配，
        // 否则分类词/字数区间会带出大量与搜索词无关的书
        assertTrue(item.matches("书名"))
        assertTrue(item.matches("作者"))
        assertFalse(item.matches("待看"))
        assertFalse(item.matches("仙侠"))
        assertFalse(item.matches("120万字"))
        assertFalse(item.matches("书源"))
    }

    @Test
    fun `missing metadata creates no empty labels`() {
        assertTrue(book.copy(customTag = null, kind = " ,\n", wordCount = " ")
            .getDisplayTags().isEmpty())
    }

    private val book = BookShelfItem(
        bookUrl = "book-url",
        name = "书名",
        author = "作者",
        origin = "source",
        originName = "书源",
        coverUrl = null,
        customCoverUrl = null,
        durChapterTitle = null,
        durChapterTime = 0L,
        durChapterPos = 0,
        latestChapterTitle = null,
        latestChapterTime = 0L,
        lastCheckCount = 0,
        totalChapterNum = 0,
        durChapterIndex = 0,
        type = 0,
        group = 0L,
        order = 0,
        customTag = "待看",
        kind = "仙侠",
        wordCount = "120万字",
    )
}
