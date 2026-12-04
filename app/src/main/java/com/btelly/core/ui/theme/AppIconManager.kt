// B视机（BTelly）— by QAQMin (min09577)
package com.btelly.core.ui.theme

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.annotation.DrawableRes
import com.btelly.R
import java.util.concurrent.CopyOnWriteArraySet

/**
 * v4.0.6 内置多款自适应应用图标与 16:9 电视横幅管理器。
 *
 * 通过 `<activity-alias>` + `PackageManager.setComponentEnabledSetting` 切换桌面图标与电视横幅，
 * 先启用目标别名再禁用其余别名，确保任意时刻桌面入口不丢失；同时通知应用内品牌徽标即时刷新。
 */
object AppIconManager {

    private const val PREF_NAME = "btelly_app_icon"
    private const val KEY_SELECTED_ICON = "selected_icon_key"

    enum class AppIconStyle(
        val key: String,
        val displayName: String,
        val subtitle: String,
        val aliasClassName: String,
        @DrawableRes val previewDrawableRes: Int
    ) {
        NEON_RIBBON(
            key = "neon_ribbon",
            displayName = "霓虹折带 B",
            subtitle = "默认 · 粉蓝影院丝带",
            aliasClassName = "com.btelly.ui.activity.LauncherNeonRibbonAlias",
            previewDrawableRes = R.drawable.ic_app_icon_preview_neon_ribbon
        ),
        AURORA_GLASS(
            key = "aurora_glass",
            displayName = "极光液态 B",
            subtitle = "青蓝磨砂玻璃",
            aliasClassName = "com.btelly.ui.activity.LauncherAuroraGlassAlias",
            previewDrawableRes = R.drawable.ic_app_icon_preview_aurora_glass
        ),
        TITANIUM_B(
            key = "titanium_b",
            displayName = "暗夜钛金 B",
            subtitle = "拉丝金属 · 冰青光核",
            aliasClassName = "com.btelly.ui.activity.LauncherTitaniumBAlias",
            previewDrawableRes = R.drawable.ic_app_icon_preview_titanium_b
        ),
        PRISM_GLASS(
            key = "prism_glass",
            displayName = "极光玻璃块",
            subtitle = "立体水晶折射",
            aliasClassName = "com.btelly.ui.activity.LauncherPrismGlassAlias",
            previewDrawableRes = R.drawable.ic_app_icon_preview_prism_glass
        ),
        TITANIUM_TV(
            key = "titanium_tv",
            displayName = "钛金小电视",
            subtitle = "复古未来双天线",
            aliasClassName = "com.btelly.ui.activity.LauncherTitaniumTvAlias",
            previewDrawableRes = R.drawable.ic_app_icon_preview_titanium_tv
        ),
        CRYSTAL_TV(
            key = "crystal_tv",
            displayName = "液态水晶电视",
            subtitle = "3D 通透水晶小电视",
            aliasClassName = "com.btelly.ui.activity.LauncherCrystalTvAlias",
            previewDrawableRes = R.drawable.ic_app_icon_preview_crystal_tv
        );

        companion object {
            val DEFAULT: AppIconStyle = NEON_RIBBON

            fun fromKey(key: String?): AppIconStyle {
                return entries.firstOrNull { it.key == key } ?: DEFAULT
            }
        }
    }

    private val listeners = CopyOnWriteArraySet<(AppIconStyle) -> Unit>()

    fun addListener(listener: (AppIconStyle) -> Unit) {
        listeners.add(listener)
    }

    fun removeListener(listener: (AppIconStyle) -> Unit) {
        listeners.remove(listener)
    }

    fun currentStyle(context: Context): AppIconStyle {
        val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return AppIconStyle.fromKey(prefs.getString(KEY_SELECTED_ICON, AppIconStyle.DEFAULT.key))
    }

    @DrawableRes
    fun currentPreviewRes(context: Context): Int = currentStyle(context).previewDrawableRes

    internal fun computeComponentUpdates(target: AppIconStyle): List<Pair<String, Boolean>> {
        val ordered = mutableListOf<Pair<String, Boolean>>()
        ordered.add(target.aliasClassName to true)
        AppIconStyle.entries.forEach { style ->
            if (style != target) {
                ordered.add(style.aliasClassName to false)
            }
        }
        return ordered
    }

    fun apply(context: Context, style: AppIconStyle): Boolean {
        val appCtx = context.applicationContext
        val pm = appCtx.packageManager
        val pkg = appCtx.packageName
        return try {
            computeComponentUpdates(style).forEach { (className, enabled) ->
                val state = if (enabled) {
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                } else {
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                }
                pm.setComponentEnabledSetting(
                    ComponentName(pkg, className),
                    state,
                    PackageManager.DONT_KILL_APP
                )
            }
            appCtx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_SELECTED_ICON, style.key)
                .apply()
            listeners.forEach { it.invoke(style) }
            true
        } catch (_: Exception) {
            false
        }
    }
}
