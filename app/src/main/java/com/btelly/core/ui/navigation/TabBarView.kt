// B视机（BTelly）— by QAQMin (min09577)
package com.btelly.core.ui.navigation

import android.content.Context
import android.graphics.Outline
import android.graphics.PorterDuff
import android.view.ViewOutlineProvider
import com.btelly.core.ui.theme.AppIconManager
import android.util.AttributeSet
import android.util.TypedValue
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import com.btelly.R
import com.btelly.core.ui.base.ScaledTextView
import com.btelly.core.ui.base.UiCarSpacing
import com.btelly.core.ui.base.UiDisplayMode
import com.btelly.core.ui.base.UiTextScale
import com.btelly.core.ui.focus.SpatialFocusNavigator
import com.btelly.core.ui.focus.attachFocusSpring
import com.btelly.core.ui.image.AvatarBadgeView
import com.btelly.core.ui.image.ImageLoader

/**
 * v4.0 影院沉浸顶部悬浮玻璃胶囊导航栏（Apple TV 风格）。
 *
 * 结构：左侧品牌头 + 中央悬浮胶囊主导航（首页/分区/动态/直播/CCTV/我的）+ 右侧圆形玻璃工具按钮（搜索/设置/头像）。
 * 交互：
 * - DPAD_DOWN 从任意顶栏项无缝进入当前页面内容区；
 * - DPAD_LEFT / DPAD_RIGHT 横向流畅穿梭整个顶栏；
 * - DPAD_UP 锁定在顶栏不越界；
 * - 聚焦态自动反色为 tvAccentOn（配合发光 tvAccent 胶囊），7 套深浅皮肤均具备极高对比度。
 */
class TabBarView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    private class NavItem(
        val container: View,
        val icon: ImageView,
        val label: TextView,
        val indicator: View
    )

    private val navSearch: NavItem
    private val navHome: NavItem
    private val navCategory: NavItem
    private val navDynamic: NavItem
    private val navLive: NavItem
    private val navCctvLive: NavItem
    private val navMe: NavItem
    private val navSetting: NavItem

    private val imageAvatar: AvatarBadgeView
    private val navAvatar: View
    private val brandLogo: ImageView?
    private val iconChangeListener: (AppIconManager.AppIconStyle) -> Unit = { style ->
        brandLogo?.setImageResource(style.previewDrawableRes)
    }

    /** tab 顺序契约（MainActivity 的 tab 索引）：首页/分区/动态/直播/CCTV/我的/搜索。 */
    private val tabButtons: List<NavItem>

    private var currentSelectedIndex = -1
    private var onTabClickListener: OnTabClickListener? = null

    private val selectedColor: Int
    private val focusedOnAccentColor: Int
    private val normalColor: Int

    init {
        val view = LayoutInflater.from(context).inflate(R.layout.view_tab_bar, this, true)
        UiCarSpacing.apply(view)
        clipChildren = false
        clipToPadding = false
        navSearch = navItem(view, R.id.nav_search, R.id.button_search, R.id.label_search, R.id.indicator_search)
        navHome = navItem(view, R.id.nav_home, R.id.button_home, R.id.label_home, R.id.indicator_home)
        navCategory = navItem(view, R.id.nav_category, R.id.button_category, R.id.label_category, R.id.indicator_category)
        navDynamic = navItem(view, R.id.nav_dynamic, R.id.button_dynamic, R.id.label_dynamic, R.id.indicator_dynamic)
        navLive = navItem(view, R.id.nav_live, R.id.button_live, R.id.label_live, R.id.indicator_live)
        navCctvLive = navItem(view, R.id.nav_cctv_live, R.id.button_cctv_live, R.id.label_cctv_live, R.id.indicator_cctv_live)
        navMe = navItem(view, R.id.nav_me, R.id.button_me, R.id.label_me, R.id.indicator_me)
        navSetting = navItem(view, R.id.nav_setting, R.id.button_setting, R.id.label_setting, 0)
        navAvatar = view.findViewById(R.id.nav_avatar)
        imageAvatar = view.findViewById(R.id.image_avatar)
        brandLogo = view.findViewById<ImageView>(R.id.brand_logo)?.apply {
            setImageResource(AppIconManager.currentPreviewRes(context))
            scaleType = ImageView.ScaleType.CENTER_CROP
            clipToOutline = true
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(v: View, outline: Outline) {
                    outline.setRoundRect(0, 0, v.width, v.height, resources.displayMetrics.density * 6f)
                }
            }
        }

        tabButtons = listOf(navHome, navCategory, navDynamic, navLive, navCctvLive, navMe, navSearch)

        selectedColor = resolveThemeColor(R.attr.tvAccent, context.getColor(R.color.tv_accent))
        focusedOnAccentColor = resolveThemeColor(R.attr.tvAccentOn, context.getColor(R.color.tv_accent_on))
        normalColor = resolveThemeColor(R.attr.tvTextSecondary, context.getColor(R.color.tv_text_secondary))

        tabButtons.forEach { applyTabColor(it, isSelected = false, isFocused = false) }
        applyTabColor(navSetting, isSelected = false, isFocused = false)

        // 焦点弹簧 + 动态反色（聚焦时背景点亮 tvAccent，文字与图标自动切为 tvAccentOn）
        tabButtons.forEachIndexed { index, item ->
            item.container.attachFocusSpring(
                onFocusChanged = { _, hasFocus ->
                    applyTabColor(item, isSelected = (index == currentSelectedIndex), isFocused = hasFocus)
                }
            )
        }
        navSetting.container.attachFocusSpring(
            onFocusChanged = { _, hasFocus ->
                applyTabColor(navSetting, isSelected = false, isFocused = hasFocus)
            }
        )
        navAvatar.attachFocusSpring()

        setupClickListeners()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        brandLogo?.setImageResource(AppIconManager.currentPreviewRes(context))
        AppIconManager.addListener(iconChangeListener)
    }

    override fun onDetachedFromWindow() {
        AppIconManager.removeListener(iconChangeListener)
        super.onDetachedFromWindow()
    }

    private fun navItem(
        root: View,
        containerId: Int,
        iconId: Int,
        labelId: Int,
        indicatorId: Int
    ): NavItem {
        val container = root.findViewById<View>(containerId)
        val icon = root.findViewById<ImageView>(iconId)
        val label = root.findViewById<TextView>(labelId)
        if (label.visibility == VISIBLE && label !is ScaledTextView) {
            label.setTextSize(
                TypedValue.COMPLEX_UNIT_PX,
                resources.getDimension(R.dimen.text_body) * UiTextScale.scale() * UiDisplayMode.boost
            )
        }
        val indicator = if (indicatorId != 0) root.findViewById<View>(indicatorId) else container
        return NavItem(container, icon, label, indicator)
    }

    private fun resolveThemeColor(attr: Int, fallback: Int): Int {
        val typedValue = TypedValue()
        return if (context.theme.resolveAttribute(attr, typedValue, true) && typedValue.data != 0) {
            typedValue.data
        } else {
            fallback
        }
    }

    private fun applyTabColor(item: NavItem, isSelected: Boolean, isFocused: Boolean = item.container.isFocused) {
        val color = when {
            isFocused -> focusedOnAccentColor
            isSelected -> selectedColor
            else -> normalColor
        }
        item.icon.setColorFilter(color, PorterDuff.Mode.SRC_IN)
        item.label.setTextColor(color)
        item.container.isSelected = isSelected
        if (item !== navSetting && item !== navSearch) {
            item.indicator.visibility = if (isSelected && !isFocused) VISIBLE else GONE
        }
    }

    private fun setupClickListeners() {
        tabButtons.forEachIndexed { index, item ->
            item.container.setOnClickListener {
                selectTab(index)
            }
            item.container.setOnKeyListener { _, keyCode, event ->
                if (event.action != KeyEvent.ACTION_DOWN) {
                    return@setOnKeyListener false
                }
                when (keyCode) {
                    KeyEvent.KEYCODE_DPAD_DOWN -> {
                        onTabClickListener?.onTabNavigateRight(index) == true
                    }
                    KeyEvent.KEYCODE_DPAD_UP -> true
                    else -> false
                }
            }
        }

        navSetting.container.setOnClickListener {
            onTabClickListener?.onSettingClick()
        }
        navSetting.container.setOnKeyListener { _, keyCode, event ->
            if (event.action != KeyEvent.ACTION_DOWN) {
                return@setOnKeyListener false
            }
            when (keyCode) {
                KeyEvent.KEYCODE_DPAD_UP -> true
                KeyEvent.KEYCODE_DPAD_DOWN -> onTabClickListener?.onSideButtonNavigateRight() ?: false
                else -> false
            }
        }

        navAvatar.setOnClickListener {
            onTabClickListener?.onAvatarClick()
        }
        navAvatar.setOnKeyListener { _, keyCode, event ->
            if (event.action != KeyEvent.ACTION_DOWN) {
                return@setOnKeyListener false
            }
            when (keyCode) {
                KeyEvent.KEYCODE_DPAD_UP -> true
                KeyEvent.KEYCODE_DPAD_RIGHT -> true
                KeyEvent.KEYCODE_DPAD_DOWN -> onTabClickListener?.onSideButtonNavigateRight() ?: false
                else -> false
            }
        }
    }

    fun selectTab(index: Int) {
        com.btelly.core.common.log.AppLog.d(
            "FocusTrace",
            "selectTab index=$index currentSelectedIndex=$currentSelectedIndex"
        )
        if (index < 0 || index >= tabButtons.size) return
        if (index == 1 && navCategory.container.visibility == GONE) return
        if (index == 3 && navLive.container.visibility == GONE) return
        if (index == 4 && navCctvLive.container.visibility == GONE) return
        if (currentSelectedIndex == index) {
            if (index == 6) {
                onTabClickListener?.onSearchClick()
            } else {
                onTabClickListener?.onTabReselected(index)
            }
            return
        }

        tabButtons.getOrNull(currentSelectedIndex)?.let { applyTabColor(it, isSelected = false) }
        currentSelectedIndex = index
        applyTabColor(tabButtons[currentSelectedIndex], isSelected = true)

        if (index == 6) {
            onTabClickListener?.onSearchClick()
        } else {
            onTabClickListener?.onTabSelected(index)
        }
    }

    fun setOnTabClickListener(listener: OnTabClickListener) {
        this.onTabClickListener = listener
    }

    fun setLiveButtonVisible(visible: Boolean) {
        navLive.container.visibility = if (visible) VISIBLE else GONE
    }

    fun isLiveButtonVisible(): Boolean {
        return navLive.container.visibility == VISIBLE
    }

    fun setCctvLiveButtonVisible(visible: Boolean) {
        navCctvLive.container.visibility = if (visible) VISIBLE else GONE
    }

    fun isCctvLiveButtonVisible(): Boolean {
        return navCctvLive.container.visibility == VISIBLE
    }

    fun setCategoryButtonVisible(visible: Boolean) {
        navCategory.container.visibility = if (visible) VISIBLE else GONE
    }

    fun isCategoryButtonVisible(): Boolean {
        return navCategory.container.visibility == VISIBLE
    }

    fun showAvatar(show: Boolean) {
        navAvatar.visibility = if (show) VISIBLE else GONE
    }

    fun setAvatarUrl(avatarUrl: String?) {
        if (avatarUrl.isNullOrBlank()) {
            ImageLoader.loadDrawableRes(
                imageView = imageAvatar,
                resId = R.drawable.default_avatar,
                circleCrop = true
            )
            return
        }

        ImageLoader.loadCircle(
            imageView = imageAvatar,
            url = avatarUrl,
            placeholder = R.drawable.default_avatar,
            error = R.drawable.default_avatar
        )
    }

    fun setAvatarBadge(officialVerifyType: Int, vipStatus: Int = 0, vipType: Int = 0, vipAvatarSubscript: Int = 0) {
        imageAvatar.setBadge(officialVerifyType, vipStatus, vipType, vipAvatarSubscript)
    }

    fun getCurrentSelectedIndex(): Int = currentSelectedIndex

    fun restoreTabHighlight(index: Int) {
        if (index < 0 || index >= tabButtons.size) return
        tabButtons.getOrNull(currentSelectedIndex)?.let { applyTabColor(it, isSelected = false) }
        currentSelectedIndex = index
        applyTabColor(tabButtons[currentSelectedIndex], isSelected = true)
    }

    fun focusCurrentTab(): Boolean {
        return tabButtons.getOrNull(currentSelectedIndex)?.container?.requestFocus() == true
    }

    fun focusNearestButtonTo(anchorView: View?): Boolean {
        val candidates = buildList {
            addAll(tabButtons.map { it.container })
            add(navSetting.container)
            add(navAvatar)
        }.filter { it.visibility == VISIBLE && it.isFocusable }
        if (candidates.isEmpty()) {
            return false
        }
        return SpatialFocusNavigator.requestBestCandidate(
            anchorView = anchorView,
            candidates = candidates,
            direction = View.FOCUS_UP,
            fallback = {
                focusCurrentTab() || candidates.firstOrNull()?.requestFocus() == true
            }
        )
    }

    interface OnTabClickListener {
        fun onTabSelected(index: Int)
        fun onTabReselected(index: Int)
        fun onTabNavigateRight(index: Int): Boolean
        fun onSideButtonNavigateRight(): Boolean
        fun onSearchClick()
        fun onSettingClick()
        fun onAvatarClick()
    }
}
