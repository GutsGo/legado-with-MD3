package io.legado.app.ui.widget.components

/**
 * 搜索框“query 双向同步”的回声抑制器。
 *
 * 拼音/语音连续输入时，输入框推送出去的 query 要绕 ViewModel 往返一圈才会回到
 * 输入框的 query 属性上，带防抖的页面滞后可达 200ms 以上。如果按“query 与当前
 * 文本不一致就写回输入框”处理，滞后回来的旧值会截断正在输入的文字，还会销毁
 * IME 组合区间——表现为拼音还没选字就整段“上屏”。
 *
 * 判定规则：外部 query 只有在不是“近期由输入框自己推送过的值”时才允许写回
 * 输入框；空串例外放行，因为清空输入框（清空按钮、退出搜索）是明确的外部动作，
 * 而滞后空串回声只出现在刚清空后的毫秒级窗口里，实际不会与新输入相撞。
 *
 * 回声窗口只需覆盖 UI→ViewModel→重组的往返延迟，远小于用户“删掉重打同一段
 * 文字”的人类间隔；因此按时间截断即可，不需要无界历史。
 */
internal class QueryEchoGuard(
    private val nowMs: () -> Long = { System.currentTimeMillis() },
) {

    private val pushed = ArrayDeque<Pair<String, Long>>()

    /** 记录一次真正从输入框推向外部状态（ViewModel / 页面 state）的查询词。 */
    fun recordPushed(text: String) {
        val now = nowMs()
        pushed.addLast(text to now)
        prune(now)
    }

    /**
     * 外部 [query] 是否允许写回输入框（当前文本为 [currentText]）。
     * 返回 false 的两种情况：与当前文本一致（无需写回），或判定为滞后回声。
     */
    fun shouldApplyExternal(query: String, currentText: String): Boolean {
        if (query == currentText) return false
        if (query.isEmpty()) return true
        val now = nowMs()
        prune(now)
        return pushed.none { it.first == query }
    }

    private fun prune(now: Long) {
        while (pushed.isNotEmpty() && now - pushed.first().second > ECHO_WINDOW_MS) {
            pushed.removeFirst()
        }
        while (pushed.size > MAX_RECORDS) {
            pushed.removeFirst()
        }
    }

    private companion object {
        /**
         * 回声判定窗口：只需覆盖状态往返延迟（防抖 200ms + 调度抖动），
         * 远小于重新输入同一段文字的人类间隔。
         */
        const val ECHO_WINDOW_MS = 2_000L

        const val MAX_RECORDS = 32
    }
}
