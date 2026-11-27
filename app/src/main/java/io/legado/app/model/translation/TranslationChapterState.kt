package io.legado.app.model.translation

/**
 * Key for per-chapter translation display state.
 * Used as task key for looking up ongoing translation tasks in TranslationManager.
 */
data class TranslationChapterKey(
    val bookUrl: String,
    val chapterIndex: Int
)

/**
 * Per-chapter translation status.
 */
enum class TranslationChapterStatus {
    Idle,
    Translating,
    Thinking,
    Translated,
    Failed
}

/**
 * Per-chapter translation state stored in TranslationManager.
 * Runtime-only, derived from translation cache on app restart.
 */
data class TranslationChapterState(
    val key: TranslationChapterKey,
    val status: TranslationChapterStatus = TranslationChapterStatus.Idle,
    val currentChunk: Int = 0,
    val totalChunks: Int = 0,
    val mixedContent: String? = null,
    val translatedContent: String? = null,
    val errorMessage: String? = null
)

/**
 * UI 侧只读的翻译进度快照（放在 model 层，供 VM / Compose 共用）。
 *
 * [totalChunks] 为 0 表示分块还没算出来：此时状态是「正在准备/正在首次请求」，
 * 胶囊显示不确定进度而不是 0%。
 */
data class TranslationChapterProgress(
    val status: TranslationChapterStatus = TranslationChapterStatus.Idle,
    val currentChunk: Int = 0,
    val totalChunks: Int = 0,
) {
    val isActive: Boolean
        get() = status == TranslationChapterStatus.Translating ||
                status == TranslationChapterStatus.Thinking
}
