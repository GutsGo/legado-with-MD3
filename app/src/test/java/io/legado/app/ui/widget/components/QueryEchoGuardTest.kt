package io.legado.app.ui.widget.components

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QueryEchoGuardTest {

    @Test
    fun `stale echo of a recently pushed value does not overwrite newer text`() {
        var now = 0L
        val guard = QueryEchoGuard { now }
        // 用户连续输入拼音：每次文本变化都推送过
        guard.recordPushed("q")
        guard.recordPushed("qi")
        guard.recordPushed("qiu")
        // ViewModel 往返滞后，旧值 "qi" 绕回来时输入框已经是 "qiu"
        assertFalse(guard.shouldApplyExternal("qi", "qiu"))
    }

    @Test
    fun `value resurfaces after being superseded is still treated as echo`() {
        var now = 0L
        val guard = QueryEchoGuard { now }
        guard.recordPushed("qiu")
        guard.recordPushed("qiu'zhu")
        guard.recordPushed("qiu")
        // 旧值 "qiu'zhu" 滞后回声不得复活：它已被更新的推送取代
        assertFalse(guard.shouldApplyExternal("qiu'zhu", "qiu"))
    }

    @Test
    fun `genuine external change is applied`() {
        var now = 0L
        val guard = QueryEchoGuard { now }
        guard.recordPushed("qiu")
        // 搜索历史/联想词等真正的外部改写
        assertTrue(guard.shouldApplyExternal("球状闪电", "qiu"))
    }

    @Test
    fun `current text is never overwritten`() {
        var now = 0L
        val guard = QueryEchoGuard { now }
        assertFalse(guard.shouldApplyExternal("球状闪电", "球状闪电"))
    }

    @Test
    fun `empty query always applies so clear actions work`() {
        var now = 0L
        val guard = QueryEchoGuard { now }
        guard.recordPushed("")
        guard.recordPushed("abc")
        assertTrue(guard.shouldApplyExternal("", "abc"))
    }

    @Test
    fun `echo window expires`() {
        var now = 0L
        val guard = QueryEchoGuard { now }
        guard.recordPushed("qiu")
        now = 3_000L
        // 超过回声窗口后，同词重输/外部改写都应放行
        assertTrue(guard.shouldApplyExternal("qiu", "xuanhuan"))
    }
}
