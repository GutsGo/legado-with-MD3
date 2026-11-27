package io.legado.app.data.repository

import com.google.gson.Gson
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter
import io.legado.app.data.entities.TranslationCache
import io.legado.app.domain.gateway.TranslationCacheGateway
import io.legado.app.domain.model.TranslationConstants
import io.legado.app.help.book.BookHelp
import io.legado.app.utils.MD5Utils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class TranslationCacheRepositoryImpl : TranslationCacheGateway {

    private val cacheDir: File = File(BookHelp.cachePath)
    private val gson = Gson()

    override fun getCacheFile(
        book: Book,
        bookChapter: BookChapter,
        targetLanguage: String,
        provider: String?
    ): File {
        val bookFolder = File(cacheDir, book.getFolderName())
        // getFileName() returns "{index}-{titleMD5}.nb", remove .nb to avoid double extension
        val chapterFileName = bookChapter.getFileName().removeSuffix(".nb")
        val providerSuffix = provider?.takeIf { it.isNotBlank() }?.let { ".$it" }.orEmpty()
        val translationFileName = "$chapterFileName.$targetLanguage$providerSuffix.nb"
        return File(bookFolder, translationFileName)
    }

    /**
     * 找一个可读的整章译文。
     *
     * Index-Translate 上线后整章缓存按 provider 分文件；旧的无 provider 文件只在
     * 非 Index 引擎下作为兼容回退，避免把 Google 的旧译文当成 Index 的结果。
     */
    private fun resolveReadFile(
        book: Book,
        bookChapter: BookChapter,
        targetLanguage: String,
        provider: String?
    ): File? {
        val primary = getCacheFile(book, bookChapter, targetLanguage, provider)
        if (primary.exists()) return primary
        if (provider != null && provider != TranslationConstants.PROVIDER_INDEX_TRANSLATE) {
            val legacy = getCacheFile(book, bookChapter, targetLanguage, null)
            if (legacy.exists()) return legacy
        }
        return null
    }

    private fun getChunkFile(book: Book, bookChapter: BookChapter, targetLanguage: String): File {
        val bookFolder = File(cacheDir, book.getFolderName())
        val chapterFileName = bookChapter.getFileName().removeSuffix(".nb")
        return File(bookFolder, "$chapterFileName.$targetLanguage.chunks.jsonl")
    }

    override suspend fun readTranslation(
        book: Book,
        bookChapter: BookChapter,
        targetLanguage: String,
        provider: String?
    ): String? = withContext(Dispatchers.IO) {
        val cacheFile = resolveReadFile(book, bookChapter, targetLanguage, provider)
            ?: return@withContext null
        cacheFile.readText().ifEmpty { null }
    }

    override suspend fun writeTranslation(
        book: Book,
        bookChapter: BookChapter,
        targetLanguage: String,
        content: String,
        provider: String?
    ) = withContext(Dispatchers.IO) {
        val cacheFile = getCacheFile(book, bookChapter, targetLanguage, provider)
        cacheFile.parentFile?.mkdirs()
        cacheFile.writeText(content)
    }

    override suspend fun deleteTranslation(
        book: Book,
        bookChapter: BookChapter,
        targetLanguage: String
    ) = withContext(Dispatchers.IO) {
        val bookFolder = File(cacheDir, book.getFolderName())
        val chapterFileName = bookChapter.getFileName().removeSuffix(".nb")
        val prefix = "$chapterFileName.$targetLanguage"
        bookFolder.listFiles()
            ?.filter { it.isFile && it.name.startsWith("$prefix.") && it.name.endsWith(".nb") }
            ?.forEach { it.delete() }
        clearChunkCacheForChapter(book, bookChapter, targetLanguage)
        Unit
    }

    override suspend fun deleteTranslationForBook(book: Book, targetLanguage: String) = withContext(Dispatchers.IO) {
        val bookFolder = File(cacheDir, book.getFolderName())
        if (bookFolder.exists()) {
            bookFolder.listFiles()
                ?.filter { it.isFile && it.name.contains(".$targetLanguage.") && it.name.endsWith(".nb") }
                ?.forEach { it.delete() }
        }
        clearChunkCacheForBook(book, targetLanguage)
        Unit
    }

    override suspend fun deleteAllTranslation() = withContext(Dispatchers.IO) {
        clearAllChunkCache()
        Unit
    }

    override fun getTranslationCacheSize(): Long {
        var totalSize = 0L
        cacheDir.listFiles()?.forEach { bookFolder ->
            bookFolder.listFiles()?.filter { it.name.endsWith(".nb") && it.name.contains(".") }?.forEach { file ->
                totalSize += file.length()
            }
        }
        return totalSize
    }

    override fun computeContentHash(content: String): String {
        return MD5Utils.md5Encode(content)
    }

    override fun computeCacheKey(
        bookUrl: String,
        chapterIndex: Int,
        chunkIndex: Int,
        targetLanguage: String
    ): String {
        return "${bookUrl}_${chapterIndex}_${chunkIndex}_$targetLanguage"
    }

    private suspend fun readAllChunks(book: Book, bookChapter: BookChapter, targetLanguage: String): Map<Int, TranslationCache> = withContext(Dispatchers.IO) {
        val chunkFile = getChunkFile(book, bookChapter, targetLanguage)
        if (!chunkFile.exists()) return@withContext emptyMap()
        val result = mutableMapOf<Int, TranslationCache>()
        chunkFile.forEachLine { line ->
            try {
                val chunk = gson.fromJson(line, TranslationCache::class.java)
                result[chunk.chunkIndex] = chunk
            } catch (_: Exception) {
                // skip malformed line
            }
        }
        result
    }

    override suspend fun getCachedChunks(
        book: Book,
        bookChapter: BookChapter,
        targetLanguage: String,
        contentHash: String
    ): List<TranslationCache> = withContext(Dispatchers.IO) {
        val allChunks = readAllChunks(book, bookChapter, targetLanguage)
        allChunks.values
            .filter { it.originalContentHash == contentHash && it.isSuccess }
            .sortedBy { it.chunkIndex }
    }

    override suspend fun getCachedChunk(
        book: Book,
        bookChapter: BookChapter,
        targetLanguage: String,
        chunkIndex: Int
    ): TranslationCache? = withContext(Dispatchers.IO) {
        val allChunks = readAllChunks(book, bookChapter, targetLanguage)
        allChunks[chunkIndex]
    }

    override suspend fun saveChunk(
        book: Book,
        bookChapter: BookChapter,
        targetLanguage: String,
        chunkIndex: Int,
        originalChunkContent: String,
        originalContentHash: String,
        provider: String,
        status: Int,
        translatedContent: String?,
        errorMessage: String?
    ) = withContext(Dispatchers.IO) {
        val chunk = TranslationCache(
            chunkIndex = chunkIndex,
            originalChunkContent = originalChunkContent,
            translatedChunkContent = translatedContent,
            status = status,
            errorMessage = errorMessage,
            originalContentHash = originalContentHash,
            provider = provider
        )
        val chunkFile = getChunkFile(book, bookChapter, targetLanguage)
        chunkFile.parentFile?.mkdirs()
        chunkFile.appendText(gson.toJson(chunk) + "\n")
    }

    override suspend fun clearChunkCacheForChapter(
        book: Book,
        bookChapter: BookChapter,
        targetLanguage: String
    ) = withContext(Dispatchers.IO) {
        val chunkFile = getChunkFile(book, bookChapter, targetLanguage)
        chunkFile.delete()
        Unit
    }

    override suspend fun clearChunkCacheForBook(book: Book, targetLanguage: String) = withContext(Dispatchers.IO) {
        val bookFolder = File(cacheDir, book.getFolderName())
        if (bookFolder.exists()) {
            bookFolder.listFiles()?.filter { it.name.endsWith(".$targetLanguage.chunks.jsonl") }?.forEach { it.delete() }
        }
        Unit
    }

    override suspend fun clearAllChunkCache() = withContext(Dispatchers.IO) {
        cacheDir.listFiles()?.forEach { bookFolder ->
            bookFolder.listFiles()?.filter { it.name.endsWith(".chunks.jsonl") }?.forEach { it.delete() }
        }
        Unit
    }
}
