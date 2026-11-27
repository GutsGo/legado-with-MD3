package io.legado.app.ui.dict

import androidx.compose.runtime.Stable
import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList

/**
 * 结构化词典页数据。
 *
 * 词典规则仍以字符串返回结果：`showRule` 输出本文约定的 JSON 时走结构化渲染，
 * 输出 HTML 时保留原有 [io.legado.app.ui.widget.components.text.HtmlContent] 渲染，
 * 因此所有既有用户规则不受影响。
 *
 * 约定示例：
 * ```
 * {
 *   "word": "design",
 *   "audio": "https://dict.youdao.com/dictvoice?audio=design&type=2",
 *   "phonetics": [{"region": "英", "value": "dɪˈzaɪn"}],
 *   "forms": "复数 designs",
 *   "tags": ["CET4", "考研"],
 *   "sections": [
 *     {"key": "defs", "title": "释义", "collapsed": false,
 *      "items": [{"kind": "def", "pos": "n.", "text": "设计；方案"}]}
 *   ]
 * }
 * ```
 */
@Stable
data class DictArticle(
    val word: String,
    val audioUrl: String?,
    val phonetics: ImmutableList<DictPhonetic>,
    val forms: String?,
    val tags: ImmutableList<String>,
    val sections: ImmutableList<DictSection>,
)

@Stable
data class DictPhonetic(
    val region: String,
    val value: String,
)

@Stable
data class DictSection(
    val key: String,
    val title: String,
    val collapsedByDefault: Boolean,
    val items: ImmutableList<DictItem>,
)

sealed interface DictItem {
    /** 词性释义；[lead] 用于「n. 1 [u][c]」这类不可点击的前缀。 */
    @Stable
    data class Definition(
        val pos: String? = null,
        val lead: String? = null,
        val text: String,
        val translation: String? = null,
    ) : DictItem

    /** 术语—释义对照，例如词组、网络释义。 */
    @Stable
    data class Pair(
        val term: String,
        val text: String,
    ) : DictItem

    @Stable
    data class Sentence(
        val text: String,
        val translation: String? = null,
    ) : DictItem

    @Stable
    data class Prose(
        val text: String,
    ) : DictItem
}

object DictArticleParser {

    private const val MAX_SECTIONS = 24
    private const val MAX_ITEMS_PER_SECTION = 60

    /** 规则输出上限：超过这个长度直接当作 HTML 回退，避免畸形响应拖垮解析与渲染。 */
    private const val MAX_RAW_LENGTH = 512 * 1024
    private const val MAX_TEXT_LENGTH = 4000

    /**
     * 只接受以 `{` 开头且带非空 `sections` 的 JSON；其它输出（HTML、纯文本）返回 null，
     * 由调用方回退到 HTML 渲染。
     */
    fun parse(raw: String): DictArticle? {
        if (raw.length > MAX_RAW_LENGTH) return null
        val trimmed = raw.trim()
        if (!trimmed.startsWith("{")) return null
        val root = runCatching { JsonParser.parseString(trimmed).asJsonObject }.getOrNull() ?: return null
        val sectionsJson = root.array("sections") ?: return null

        val sections = buildList {
            for (index in 0 until minOf(sectionsJson.size(), MAX_SECTIONS)) {
                val sectionJson = sectionsJson[index].takeIf { it.isJsonObject }?.asJsonObject
                    ?: continue
                val itemsJson = sectionJson.array("items") ?: continue
                val items = buildList {
                    for (itemIndex in 0 until minOf(itemsJson.size(), MAX_ITEMS_PER_SECTION)) {
                        parseItem(itemsJson[itemIndex])?.let(::add)
                    }
                }
                if (items.isEmpty()) continue
                val title = sectionJson.string("title") ?: continue
                add(
                    DictSection(
                        key = sectionJson.string("key") ?: title,
                        title = title,
                        collapsedByDefault = sectionJson.boolean("collapsed") == true,
                        items = items.toImmutableList(),
                    )
                )
            }
        }.toImmutableList()

        if (sections.isEmpty()) return null

        val phonetics = root.array("phonetics")?.mapNotNull { element ->
            val phonetic = element.takeIf { it.isJsonObject }?.asJsonObject ?: return@mapNotNull null
            val value = phonetic.string("value") ?: return@mapNotNull null
            DictPhonetic(
                region = phonetic.string("region").orEmpty(),
                value = value,
            )
        }?.toImmutableList() ?: persistentListOf()

        val tags = root.array("tags")?.mapNotNull { element ->
            runCatching { element.asString }.getOrNull()?.takeIf { it.isNotBlank() }
        }?.toImmutableList() ?: persistentListOf()

        return DictArticle(
            word = root.string("word").orEmpty(),
            audioUrl = root.string("audio")?.takeIf {
                // 只允许网络音频：file:// / content:// 会被 MediaPlayer 当成本地读取入口
                it.startsWith("https://") || it.startsWith("http://")
            },
            phonetics = phonetics,
            forms = root.string("forms"),
            tags = tags,
            sections = sections,
        )
    }

    private fun parseItem(element: JsonElement): DictItem? {
        val item = element.takeIf { it.isJsonObject }?.asJsonObject ?: return null
        val text = item.string("text").orEmpty()
        return when (item.string("kind")) {
            "pair" -> {
                val term = item.string("term") ?: return null
                if (text.isBlank()) null else DictItem.Pair(term, text)
            }

            "sentence" -> if (text.isBlank()) {
                null
            } else {
                DictItem.Sentence(text, item.string("translation"))
            }

            "prose" -> text.takeIf { it.isNotBlank() }?.let(DictItem::Prose)

            else -> {
                if (text.isBlank() && item.string("translation").isNullOrBlank()) return null
                DictItem.Definition(
                    pos = item.string("pos"),
                    lead = item.string("lead"),
                    text = text,
                    translation = item.string("translation"),
                )
            }
        }
    }

    private fun JsonObject.string(name: String): String? =
        get(name)?.takeIf { it.isJsonPrimitive }?.asString?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?.take(MAX_TEXT_LENGTH)

    private fun JsonObject.boolean(name: String): Boolean? =
        get(name)?.takeIf { it.isJsonPrimitive }?.let { runCatching { it.asBoolean }.getOrNull() }

    private fun JsonObject.array(name: String): JsonArray? =
        get(name)?.takeIf { it.isJsonArray }?.asJsonArray
}
