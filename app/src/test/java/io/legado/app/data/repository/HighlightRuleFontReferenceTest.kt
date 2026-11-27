package io.legado.app.data.repository

import android.app.Application
import android.net.Uri
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.nio.file.Files

/**
 * 规则字体引用的两种存法（绝对路径 / `file://` uri）都必须被判成可读。
 *
 * 回归的是「导入字体后选中、保存即被清掉」：`load()` 会用
 * [Context.isReadableHighlightFont] 过滤引用，只认裸路径时 `file://` 一律不可读，
 * 保存完立刻从库里抹掉，表现就是「设置没保存上、一直不生效」。
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [35])
class HighlightRuleFontReferenceTest {

    private val context get() = RuntimeEnvironment.getApplication()

    @Test
    fun `应用私有字体目录的 file uri 与绝对路径都算可读`() {
        val font = Files.createTempDirectory("highlight-rule-font")
            .resolve("dialog.ttf")
            .toFile()
            .apply { writeText("font") }

        assertTrue(context.isReadableHighlightFont(font.absolutePath))
        // 字体选择器给的就是 Uri.fromFile 的形态：file:///...
        assertTrue(context.isReadableHighlightFont(Uri.fromFile(font).toString()))
    }

    @Test
    fun `不存在的字体引用算不可读`() {
        assertFalse(context.isReadableHighlightFont("/fonts/missing.ttf"))
        assertFalse(context.isReadableHighlightFont("file:///fonts/missing.ttf"))
    }
}
