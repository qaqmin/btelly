// B视机（BTelly）— by QAQMin (min09577)
package com.btelly.feature.live

import com.btelly.model.live.LiveAreaCategoryParent
import com.btelly.model.live.LiveRoomItem

/**
 * 直播分类与关注开播状态过滤管线（纯逻辑，便于单元测试）。
 *
 * - 过滤掉非观影向的商业/互动/氪金类顶部分区（购物、互动玩法、活动/带货等）以及已失效的空子分区；
 * - 严格按 liveStatus == 1 判定「正在直播」，将已下播 (0) 与自动轮播 (2) 统一归入未开播队列，
 *   避免主播关播切轮播后仍停留在「我的关注」正在直播栏中。
 */
object LiveCategoryFilter {

    private val EXCLUDED_PARENT_KEYWORDS = listOf(
        "购物",
        "互动玩法",
        "带货",
        "商城",
        "氪金",
        "帮我买",
        "好物"
    )

    fun filterLiveCategories(raw: List<LiveAreaCategoryParent>): List<LiveAreaCategoryParent> {
        return raw.mapNotNull { parent ->
            val name = parent.name.trim()
            if (name.isEmpty()) return@mapNotNull null
            if (EXCLUDED_PARENT_KEYWORDS.any { name.contains(it, ignoreCase = true) }) {
                return@mapNotNull null
            }
            val validSubAreas = parent.areaList.orEmpty().filter { sub ->
                val subName = sub.name.ifBlank { sub.title }.trim()
                subName.isNotEmpty() &&
                    EXCLUDED_PARENT_KEYWORDS.none { subName.contains(it, ignoreCase = true) }
            }
            if (validSubAreas.isEmpty()) return@mapNotNull null
            parent.copy(areaList = validSubAreas)
        }
    }

    /** 仅 live_status == 1 视为正在直播；0（未开播）与 2（轮播中）均归入未开播队列。 */
    fun isActivelyLive(room: LiveRoomItem): Boolean = room.liveStatus == 1

    fun splitFollowRooms(rooms: List<LiveRoomItem>): Pair<List<LiveRoomItem>, List<LiveRoomItem>> {
        val live = rooms.filter(::isActivelyLive)
        val offline = rooms.filterNot(::isActivelyLive)
        return live to offline
    }
}
