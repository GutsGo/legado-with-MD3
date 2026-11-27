package io.legado.app.domain.model

object TranslationConstants {

    const val PROVIDER_OPENAI = "openai"
    const val PROVIDER_APP_AI = "app_ai"
    const val PROVIDER_GOOGLE = "google"

    /**
     * B 站 Index-Translate 的免费 OpenAI 兼容接口。
     *
     * 模型权重（35B-A3B / 9B / 2B）体积远超 APK，无法内置；这里内置的是官方公共
     * 推理服务入口，调用的是同一模型家族的远端实例，依赖联网和对方服务可用性。
     */
    const val PROVIDER_INDEX_TRANSLATE = "index_translate"
    const val INDEX_TRANSLATE_BASE_URL = "https://index-translate.bilibili.com/v1"
    const val INDEX_TRANSLATE_API_KEY = "index-translate"
    const val INDEX_TRANSLATE_MODEL = "Index-Translate-35B-A3B"

    /** 该网关会拦截非浏览器 UA（实测 Python-urllib 返回 412），固定一个常见浏览器 UA。 */
    const val INDEX_TRANSLATE_USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/114.0.0.0 Safari/537.36"
    const val INDEX_TRANSLATE_MAX_OUTPUT_TOKENS = 4096
    /** 该模型适合较小的输入块；2000 字符原文的译文能稳定落在 4096 输出 token 内。 */
    const val INDEX_TRANSLATE_MAX_CHARS_PER_CHUNK = 2000

    const val MIN_TEMPERATURE = 0f
    const val MAX_TEMPERATURE = 2f
    const val DEFAULT_TEMPERATURE = 0.7f

    val providerDisplayNames = listOf("Google Translate", "应用 AI 接口", "Index-Translate（内置）")
    val providerValues = listOf(PROVIDER_GOOGLE, PROVIDER_APP_AI, PROVIDER_INDEX_TRANSLATE)

    val targetLanguages = listOf(
        "zh" to "简体中文",
        "en" to "English",
        "ja" to "日本語",
        "ko" to "한국어",
        "fr" to "Français",
        "de" to "Deutsch",
        "es" to "Español",
        "ru" to "Русский",
        "ar" to "العربية"
    )

    const val DEFAULT_PROMPT =
        """You are a professional literary translator, please translate according to the following requirements:

1. Keep the original paragraph count and order unchanged
2. Maintain the literary style and tone of the original text
3. Do not summarize, condense, or omit any content
4. Only output the translation result, do not add comments or explanations
5. Keep name consistency across abbreviations/nicknames (e.g., Alexander → Alex → same name). Add nickname mapping to dictionary.

"""

    /**
     * Index-Translate 是训练过的直出译文模型，不需要词典抽取格式；提示词越短越省 token。
     */
    const val INDEX_TRANSLATE_PROMPT =
        """You are a professional literary translator. Translate the user's text faithfully.

1. Keep the original paragraph count and order unchanged
2. Preserve the literary style, tone, and implied emotion
3. Do not summarize, condense, explain, or omit any content
4. Keep names and terminology consistent within the text
5. Output only the translation, with no tags, notes, or commentary"""

    const val OUTPUT_FORMAT = """Output is divided into two parts:

**New** proper nouns, place names that need to be recorded for context, and the translation result.

Only select the most common and important terms (max 10) to include in the dictionary.

Output format as follows, IMPORTANT, **dictionary** part must begin with english word **[dictionary]**, MUST NOT start with any other words. **result** part must begin with english word **[result]**,  MUST NOT start with any other words:
<example>
[dictionary]
Jack -> 杰克
Harry Port -> 哈利波特

[result]
...
</example>
    """
}
