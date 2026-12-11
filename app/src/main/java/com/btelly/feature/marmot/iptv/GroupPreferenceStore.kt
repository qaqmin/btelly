// LiveTelly (视界频道) - Copyright (C) 2026 qaqmin <https://github.com/qaqmin/livetelly>
package com.btelly.feature.marmot.iptv

import android.content.Context
import com.google.gson.reflect.TypeToken
import com.btelly.core.common.json.GsonHolder
import com.btelly.feature.marmot.domain.MarmotModels.Live

/**
 * 频道分组显示偏好存储（v1.5.0）：支持隐藏不常看的分组与置顶常用分组。
 */
object GroupPreferenceStore {
    private const val PREF_NAME = "livetelly_prefs"
    private const val KEY_HIDDEN_GROUPS = "hidden_groups_json"
    private const val KEY_PINNED_GROUPS = "pinned_groups_json"
    private const val TAG_FAVORITES = "btelly_favorites"

    fun getHiddenGroups(context: Context): Set<String> {
        val raw = context.applicationContext
            .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_HIDDEN_GROUPS, "").orEmpty()
        if (raw.isBlank()) return emptySet()
        return runCatching {
            val type = object : TypeToken<List<String>>() {}.type
            GsonHolder.DEFAULT.fromJson<List<String>>(raw, type).orEmpty().toSet()
        }.getOrDefault(emptySet())
    }

    fun setHiddenGroups(context: Context, hidden: Set<String>) {
        context.applicationContext
            .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_HIDDEN_GROUPS, GsonHolder.DEFAULT.toJson(hidden.toList()))
            .apply()
    }

    fun toggleHiddenGroup(context: Context, groupName: String): Boolean {
        val set = getHiddenGroups(context).toMutableSet()
        val nowHidden = if (set.contains(groupName)) {
            set.remove(groupName); false
        } else {
            set.add(groupName); true
        }
        setHiddenGroups(context, set)
        return nowHidden
    }

    fun getPinnedGroups(context: Context): List<String> {
        val raw = context.applicationContext
            .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_PINNED_GROUPS, "").orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val type = object : TypeToken<List<String>>() {}.type
            GsonHolder.DEFAULT.fromJson<List<String>>(raw, type).orEmpty()
        }.getOrDefault(emptyList())
    }

    fun setPinnedGroups(context: Context, pinned: List<String>) {
        context.applicationContext
            .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PINNED_GROUPS, GsonHolder.DEFAULT.toJson(pinned.distinct()))
            .apply()
    }

    fun togglePinnedGroup(context: Context, groupName: String): Boolean {
        val list = getPinnedGroups(context).toMutableList()
        val nowPinned = if (list.contains(groupName)) {
            list.remove(groupName); false
        } else {
            list.add(0, groupName); true
        }
        setPinnedGroups(context, list)
        return nowPinned
    }

    /**
     * 按规则过滤并排序分组：
     * 1. 收藏分组始终保持首位；
     * 2. 隐藏分组不展示（若全部被隐藏则安全回退展示全部）；
     * 3. 置顶分组紧随收藏分组之后按置顶顺序排列。
     */
    fun applyPreferences(
        allGroups: List<Live>,
        hiddenNames: Set<String>,
        pinnedNames: List<String>
    ): List<Live> {
        if (allGroups.isEmpty()) return emptyList()
        val favs = allGroups.filter { it.tag == TAG_FAVORITES }
        val nonFavs = allGroups.filter { it.tag != TAG_FAVORITES }
        val visibleNonFavs = nonFavs.filterNot { hiddenNames.contains(it.name) }
        val effectiveNonFavs = if (visibleNonFavs.isEmpty()) nonFavs else visibleNonFavs

        val pinnedOrder = pinnedNames.withIndex().associate { it.value to it.index }
        val sorted = effectiveNonFavs.sortedWith(
            compareBy<Live> { pinnedOrder[it.name] ?: Int.MAX_VALUE }
        )
        return favs + sorted
    }
}
