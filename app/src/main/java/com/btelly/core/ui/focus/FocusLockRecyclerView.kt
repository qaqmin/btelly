// B视机（BTelly）— by QAQMin (min09577)
package com.btelly.core.ui.focus

import android.content.Context
import android.util.AttributeSet
import android.view.KeyEvent
import android.view.View
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

/**
 * 电视遥控器长按防飞出 RecyclerView（v4.0.14 修复）。
 *
 * 根治长按「下 / 上」方向键快速连发时焦点跑出屏幕或错乱的问题：
 * 1. 禁用默认 ItemAnimator 避免聚焦刷新重建 ViewHolder 导致丢焦；
 * 2. 在 `focusSearch` 与 `dispatchKeyEvent` 层严格锁死上下边界与未布局项滚动，
 *    当下一项尚未完成布局时先就地滚动并保持焦点在当前列表内，绝不逸出到外部容器。
 */
class FocusLockRecyclerView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : RecyclerView(context, attrs, defStyleAttr) {

    init {
        itemAnimator = null
        setItemViewCacheSize(16)
    }

    override fun focusSearch(focused: View?, direction: Int): View? {
        if (focused != null && (direction == View.FOCUS_DOWN || direction == View.FOCUS_UP)) {
            val itemCount = adapter?.itemCount ?: 0
            if (itemCount <= 0) return focused
            val holderView = findContainingItemView(focused) ?: return focused
            val currentPos = getChildAdapterPosition(holderView)
            if (currentPos == NO_POSITION) return focused

            val targetPos = computeNextVerticalPosition(currentPos, itemCount, direction == View.FOCUS_DOWN)
            val lm = layoutManager as? LinearLayoutManager
            val existing = lm?.findViewByPosition(targetPos)
            if (existing != null && existing.isFocusable) {
                return existing
            }
            // 目标项尚未布局完成（长按连发高速滚动常见）：立即滚动到位并把焦点锁回列表内，防止飞出屏幕
            scrollToPosition(targetPos)
            post {
                val target = layoutManager?.findViewByPosition(targetPos)
                if (target != null && target.isAttachedToWindow) {
                    target.requestFocus()
                }
            }
            return focused
        }
        return super.focusSearch(focused, direction)
    }

    override fun dispatchKeyEvent(event: KeyEvent?): Boolean {
        if (event == null) return super.dispatchKeyEvent(null)
        if (event.action == KeyEvent.ACTION_DOWN &&
            (event.keyCode == KeyEvent.KEYCODE_DPAD_DOWN || event.keyCode == KeyEvent.KEYCODE_DPAD_UP)
        ) {
            val itemCount = adapter?.itemCount ?: 0
            if (itemCount <= 0) return true
            val focused = focusedChild
            val currentPos = if (focused != null) getChildAdapterPosition(focused) else NO_POSITION
            if (currentPos != NO_POSITION) {
                val isDown = event.keyCode == KeyEvent.KEYCODE_DPAD_DOWN
                val targetPos = computeNextVerticalPosition(currentPos, itemCount, isDown)
                val lm = layoutManager as? LinearLayoutManager
                val nextView = lm?.findViewByPosition(targetPos)
                if (nextView != null && nextView.isFocusable) {
                    // 确保目标项完全滚入可视区后再请求焦点，避免光标半截出屏
                    if (lm.findFirstCompletelyVisibleItemPosition() > targetPos ||
                        lm.findLastCompletelyVisibleItemPosition() < targetPos
                    ) {
                        scrollToPosition(targetPos)
                    }
                    nextView.requestFocus()
                    return true
                }
                // 目标项在视口外（如首尾环形跳转或长按高速滚动）：立刻定位并在下一帧落焦
                scrollToPosition(targetPos)
                post {
                    layoutManager?.findViewByPosition(targetPos)?.requestFocus()
                }
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }

    companion object {
        /** 计算上下方向键的目标位置（支持首尾安全环形跳转）。 */
        internal fun computeNextVerticalPosition(currentPos: Int, itemCount: Int, isDown: Boolean): Int {
            if (itemCount <= 1) return 0
            return if (isDown) {
                if (currentPos >= itemCount - 1) 0 else currentPos + 1
            } else {
                if (currentPos <= 0) itemCount - 1 else currentPos - 1
            }
        }
    }
}
