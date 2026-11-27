package io.legado.app.ui.dict

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DictArticleParserTest {

    @Test
    fun `parses full structured article`() {
        val json = """
            {
              "word": "design",
              "audio": "https://dict.youdao.com/dictvoice?audio=design&type=2",
              "phonetics": [
                {"region": "英", "value": "dɪˈzaɪn"},
                {"region": "美", "value": "dɪˈzaɪn"}
              ],
              "forms": "复数 designs",
              "tags": ["CET4", "考研"],
              "sections": [
                {
                  "key": "defs",
                  "title": "释义",
                  "collapsed": false,
                  "items": [
                    {"kind": "def", "pos": "n.", "text": "设计；方案"},
                    {"kind": "def", "pos": "v.", "text": "设计；构思", "translation": "to design"}
                  ]
                },
                {
                  "key": "phrs",
                  "title": "词组",
                  "collapsed": true,
                  "items": [{"kind": "pair", "term": "design method", "text": "设计方法"}]
                },
                {
                  "key": "sentences",
                  "title": "双语例句",
                  "collapsed": false,
                  "items": [{"kind": "sentence", "text": "They design things.", "translation": "他们设计东西。"}]
                },
                {
                  "key": "etym",
                  "title": "词源",
                  "collapsed": true,
                  "items": [{"kind": "prose", "text": "From Latin designo."}]
                }
              ]
            }
        """.trimIndent()

        val article = DictArticleParser.parse(json)
        assertNotNull(article)
        article!!.let {
            assertEquals("design", it.word)
            assertEquals("https://dict.youdao.com/dictvoice?audio=design&type=2", it.audioUrl)
            assertEquals(2, it.phonetics.size)
            assertEquals("英", it.phonetics[0].region)
            assertEquals("复数 designs", it.forms)
            assertEquals(listOf("CET4", "考研"), it.tags)
            assertEquals(4, it.sections.size)

            val defs = it.sections[0]
            assertEquals("释义", defs.title)
            assertTrue(!defs.collapsedByDefault)
            val first = defs.items[0] as DictItem.Definition
            assertEquals("n.", first.pos)
            assertEquals("设计；方案", first.text)
            assertNull(first.translation)

            assertTrue(it.sections[1].collapsedByDefault)
            assertTrue(it.sections[1].items[0] is DictItem.Pair)
            assertTrue(it.sections[2].items[0] is DictItem.Sentence)
            assertTrue(it.sections[3].items[0] is DictItem.Prose)
        }
    }

    @Test
    fun `parses lead prefix for bilingual detail rows`() {
        val json =
            """{"word":"run","sections":[{"key":"detail","title":"英汉详解","items":[""" +
                """{"kind":"def","lead":"1 [u][c]","text":"跑；奔跑","translation":"to move using your legs"}]}]}"""

        val article = DictArticleParser.parse(json)
        assertNotNull(article)
        val item = article!!.sections[0].items[0] as DictItem.Definition
        assertEquals("1 [u][c]", item.lead)
        assertEquals("跑；奔跑", item.text)
        assertEquals("to move using your legs", item.translation)
        assertNull(article.audioUrl)
        assertTrue(article.phonetics.isEmpty())
        assertTrue(article.tags.isEmpty())
    }

    @Test
    fun `only http audio urls are accepted`() {
        fun payload(audio: String) =
            """{"audio":"$audio","sections":[{"title":"释义","items":[{"kind":"def","text":"设计"}]}]}"""

        assertNull(DictArticleParser.parse(payload("file:///etc/passwd"))?.audioUrl)
        assertNull(DictArticleParser.parse(payload("content://media/1"))?.audioUrl)
        assertNull(DictArticleParser.parse(payload("javascript:alert(1)"))?.audioUrl)
        assertEquals(
            "https://example.com/a.mp3",
            DictArticleParser.parse(payload("https://example.com/a.mp3"))?.audioUrl,
        )
        assertEquals(
            "http://example.com/a.mp3",
            DictArticleParser.parse(payload("http://example.com/a.mp3"))?.audioUrl,
        )
    }

    @Test
    fun `oversized payloads are rejected instead of parsed`() {
        val padding = "x".repeat(600 * 1024)
        val json =
            """{"sections":[{"title":"释义","items":[{"kind":"def","text":"设计"}]}],"forms":"$padding"}"""

        assertNull(DictArticleParser.parse(json))
    }

    @Test
    fun `over long item text is truncated`() {
        val longText = "设".repeat(5000)
        val json = """{"sections":[{"title":"释义","items":[{"kind":"def","text":"$longText"}]}]}"""

        val article = DictArticleParser.parse(json)
        assertNotNull(article)
        val item = article!!.sections[0].items[0] as DictItem.Definition
        assertEquals(4000, item.text.length)
    }

    @Test
    fun `returns null for html rules so they keep the legacy renderer`() {
        assertNull(DictArticleParser.parse("<p><b>释义</b></p><ul><li>设计</li></ul>"))
        assertNull(DictArticleParser.parse(""))
        assertNull(DictArticleParser.parse("""{"word":"design"}"""))
        assertNull(DictArticleParser.parse("""{"sections":[]}"""))
        assertNull(DictArticleParser.parse("{not json"))
    }

    @Test
    fun `skips malformed sections and items instead of failing the page`() {
        val json = """
            {"sections":[
              {"title":"空分区","items":[]},
              {"key":"ok","title":"释义","items":[
                {"kind":"def","text":""},
                {"kind":"pair","term":"only term"},
                {"kind":"def","text":"设计"}
              ]}
            ]}
        """.trimIndent()

        val article = DictArticleParser.parse(json)
        assertNotNull(article)
        assertEquals(1, article!!.sections.size)
        assertEquals("释义", article.sections[0].title)
        assertEquals(1, article.sections[0].items.size)
        assertEquals("设计", (article.sections[0].items[0] as DictItem.Definition).text)
    }
}
