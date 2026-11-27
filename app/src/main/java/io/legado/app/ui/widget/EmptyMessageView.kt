package io.legado.app.ui.widget

import android.content.Context
import android.util.AttributeSet
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.StringRes
import io.legado.app.R
import io.legado.app.utils.dpToPx
import androidx.core.content.withStyledAttributes

/**
 * 遗留 View 版空状态：只显示一行提示文案。
 *
 * 原颜文字占位已移除；容器宽度上限按文案可读性固定为 240dp。
 * 仍被 `dialog_recycler_view.xml` 的导入弹窗使用，待这些弹窗迁到 Compose 的
 * `EmptyMessage` 后可整体删除。
 */
class EmptyMessageView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : LinearLayout(context, attrs) {

    private val messageTextView: TextView

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER
        layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT)
        setPadding(16.dpToPx(), 16.dpToPx(), 16.dpToPx(), 16.dpToPx())

        messageTextView = TextView(context).apply {
            layoutParams = LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT)
            gravity = Gravity.CENTER
            maxWidth = 240.dpToPx()
            setText(R.string.empty)
        }

        addView(messageTextView)

        attrs?.let {
            context.withStyledAttributes(it, R.styleable.EmptyMessageView) {
                getString(R.styleable.EmptyMessageView_messageText)?.let { msg ->
                    messageTextView.text = msg
                }
            }
        }
    }

    /** 设置文字消息 */
    fun setMessage(@StringRes resId: Int) {
        messageTextView.setText(resId)
    }

    fun setMessage(msg: String) {
        messageTextView.text = msg
    }

}
