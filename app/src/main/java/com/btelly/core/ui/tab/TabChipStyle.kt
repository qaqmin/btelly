// B视机（BTelly）— by QAQMin (min09577)
package com.btelly.core.ui.tab

import android.content.Context
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import com.btelly.R
import com.btelly.core.ui.base.UiCarSpacing
import com.btelly.core.ui.focus.animateFocusSpring
import com.google.android.material.tabs.TabLayout

/**
 * tab chip 化（v4.0 高对比影院语言）：首页 / 分类 / 直播 / 搜索 / 我的 共用。
 *
 * - 聚焦态（光标悬停、尚未确认）：bg_chip 亮起实心 ?attr/tvAccent + 2dp 亮白描边，
 *   文字自动反色为 ?attr/tvAccentOn，3 米外清晰可辨；
 * - 选中态（当前已激活、失焦）：抬升深色胶囊 + ?attr/tvAccent 描边与文字；
 * - 常态：透明底 + ?attr/tvTextSecondary 文字。
 */
fun TabLayout.applyChipTabStyle() {
    clipChildren = false
    clipToPadding = false
    for (i in 0 until childCount) {
        (getChildAt(i) as? ViewGroup)?.clipChildren = false
    }
    val normalTextColor = context.resolveThemeAttrColor(R.attr.tvTextSecondary)
    val selectedTextColor = context.resolveThemeAttrColor(R.attr.tvAccent)
    val focusedOnAccentColor = context.resolveThemeAttrColor(R.attr.tvAccentOn)

    setTabTextColors(normalTextColor, selectedTextColor)

    val tabMargin = resources.getDimensionPixelSize(R.dimen.home_tab_margin)
    for (i in 0 until tabCount) {
        val tab = getTabAt(i) ?: continue
        val tabView = tab.view
        tabView.isFocusable = true
        tabView.isClickable = true
        tabView.setBackgroundResource(R.drawable.bg_chip)
        (tabView.layoutParams as? ViewGroup.MarginLayoutParams)?.let { lp ->
            lp.marginStart = if (i == 0) 0 else tabMargin
            tabView.layoutParams = lp
        }
        UiCarSpacing.apply(tabView)
        val syncColor: (View, Boolean) -> Unit = { view, hasFocus ->
            val color = when {
                hasFocus -> focusedOnAccentColor
                tab.isSelected -> selectedTextColor
                else -> normalTextColor
            }
            applyTextColorToChildren(view, color)
        }
        syncColor(tabView, tabView.isFocused)
        tabView.setOnFocusChangeListener { view, hasFocus ->
            view.animateFocusSpring(hasFocus)
            syncColor(view, hasFocus)
        }
    }
}

private fun applyTextColorToChildren(view: View, color: Int) {
    if (view is TextView) {
        view.setTextColor(color)
        return
    }
    if (view is ViewGroup) {
        for (i in 0 until view.childCount) {
            applyTextColorToChildren(view.getChildAt(i), color)
        }
    }
}

private fun Context.resolveThemeAttrColor(attr: Int): Int {
    val typed = TypedValue()
    return if (theme.resolveAttribute(attr, typed, true)) typed.data else 0
}
