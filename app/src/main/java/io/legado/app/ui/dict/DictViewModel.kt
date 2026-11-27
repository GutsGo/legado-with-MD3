package io.legado.app.ui.dict

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.legado.app.data.entities.DictRule
import io.legado.app.data.repository.DictRuleRepository
import io.legado.app.model.analyzeRule.AnalyzeUrl
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class DictViewModel(
    private val dictRuleRepository: DictRuleRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DictUiState())
    val uiState = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<DictEffect>(extraBufferCapacity = 16)
    val effects = _effects.asSharedFlow()

    private var dictRules: List<DictRule> = emptyList()

    // 每个字典页各用一个任务：切 tab 不应取消另一个 tab 正在进行的请求，
    // 这样先加载完的页面留在状态里，来回切换不再重复请求。
    private val pageJobs = mutableMapOf<Int, Job>()

    fun onIntent(intent: DictIntent) {
        when (intent) {
            is DictIntent.Load -> load(intent.word)
            is DictIntent.SelectRule -> selectRule(intent.index)
            DictIntent.OpenSelectedRuleInWebView -> openSelectedRuleInWebView()
        }
    }

    private fun load(word: String) {
        val query = word.trim()
        // 同一个词再次打开面板：页面已全部加载完成就复用，避免重复请求
        val current = _uiState.value
        if (query.isNotBlank() && query == current.word && dictRules.isNotEmpty() &&
            current.pages.isNotEmpty() && current.pages.all { it.isLoaded() }
        ) {
            return
        }
        cancelPageJobs()
        _uiState.value = DictUiState(
            word = query,
            emptyReason = if (query.isBlank()) DictEmptyReason.BlankWord else null,
        )
        if (query.isBlank()) return

        viewModelScope.launch {
            dictRules = withContext(Dispatchers.IO) {
                dictRuleRepository.getEnabled()
            }
            _uiState.update { state ->
                state.copy(
                    rules = dictRules.map { DictRuleUi(it.name) }.toImmutableList(),
                    pages = dictRules.map { DictPageUiState() }.toImmutableList(),
                    emptyReason = if (dictRules.isEmpty()) DictEmptyReason.NoRules else null,
                )
            }
            if (dictRules.isNotEmpty()) {
                searchRule(index = 0, word = query)
            }
        }
    }

    private fun selectRule(index: Int) {
        val state = _uiState.value
        if (index !in dictRules.indices || index !in state.pages.indices) return
        val page = state.pages[index]
        if (page.isLoading) {
            _uiState.update { it.copy(selectedIndex = index) }
            return
        }
        if (page.isLoaded()) {
            _uiState.update { it.copy(selectedIndex = index) }
            return
        }
        searchRule(index = index, word = state.word)
    }

    private fun searchRule(index: Int, word: String) {
        pageJobs.remove(index)?.cancel()
        val rule = dictRules.getOrNull(index) ?: return
        _uiState.update {
            it.copy(
                selectedIndex = index,
                emptyReason = null,
            ).updatePage(index) { page ->
                page.copy(
                    isLoading = true,
                    htmlContent = "",
                    article = null,
                    emptyReason = null,
                )
            }
        }
        pageJobs[index] = viewModelScope.launch {
            val result = try {
                withContext(Dispatchers.IO) {
                    val body = rule.search(word)
                    // 解析器自己的异常不能变成页面正文，失败就回退 HTML 渲染
                    val article = runCatching { DictArticleParser.parse(body) }.getOrNull()
                    DictSearchResult(body = body, article = article)
                }
            } catch (error: CancellationException) {
                _uiState.update { state ->
                    if (state.word == word && dictRules.getOrNull(index) === rule) {
                        state.updatePage(index) { page ->
                            if (page.isLoading) {
                                page.copy(isLoading = false)
                            } else {
                                page
                            }
                        }
                    } else {
                        state
                    }
                }
                throw error
            } catch (error: Throwable) {
                DictSearchResult(body = error.localizedMessage ?: "ERROR")
            }
            _uiState.update {
                if (it.word != word || dictRules.getOrNull(index) !== rule) {
                    return@update it
                }
                if (result.body.isBlank()) {
                    it.updatePage(index) { page ->
                        page.copy(
                            isLoading = false,
                            htmlContent = "",
                            emptyReason = DictEmptyReason.NoResult,
                        )
                    }
                } else {
                    it.updatePage(index) { page ->
                        page.copy(
                            isLoading = false,
                            article = result.article,
                            htmlContent = if (result.article == null) result.body else "",
                            emptyReason = null,
                        )
                    }
                }
            }
        }
    }

    private fun openSelectedRuleInWebView() {
        val rule = dictRules.getOrNull(_uiState.value.selectedIndex) ?: return
        val word = _uiState.value.word
        if (word.isBlank()) return

        viewModelScope.launch {
            val url = try {
                withContext(Dispatchers.IO) {
                    AnalyzeUrl(rule.urlRule, key = word, coroutineContext = coroutineContext).url
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                _effects.emit(DictEffect.ShowToast(error.localizedMessage ?: "ERROR"))
                return@launch
            }
            if (url.isNotBlank()) {
                _effects.emit(DictEffect.OpenWebPage(rule.name, url))
            }
        }
    }

    override fun onCleared() {
        cancelPageJobs()
        super.onCleared()
    }

    private fun cancelPageJobs() {
        pageJobs.values.forEach { it.cancel() }
        pageJobs.clear()
    }
}

private fun DictPageUiState.isLoaded(): Boolean =
    article != null || htmlContent.isNotBlank() || emptyReason == DictEmptyReason.NoResult

private data class DictSearchResult(
    val body: String,
    val article: DictArticle? = null,
)

private fun DictUiState.updatePage(
    index: Int,
    transform: (DictPageUiState) -> DictPageUiState,
): DictUiState {
    if (index !in pages.indices) return this
    return copy(
        pages = pages.mapIndexed { pageIndex, page ->
            if (pageIndex == index) transform(page) else page
        }.toImmutableList()
    )
}
