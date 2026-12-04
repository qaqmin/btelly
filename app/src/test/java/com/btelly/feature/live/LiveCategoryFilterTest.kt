package com.btelly.feature.live

import com.btelly.model.live.LiveAreaCategory
import com.btelly.model.live.LiveAreaCategoryParent
import com.btelly.model.live.LiveRoomItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveCategoryFilterTest {

    @Test
    fun `filterLiveCategories removes shopping, interactive gameplay, and empty categories`() {
        val input = listOf(
            LiveAreaCategoryParent(
                id = 2,
                name = "网游",
                areaList = listOf(LiveAreaCategory(id = 86, name = "英雄联盟"))
            ),
            LiveAreaCategoryParent(
                id = 10,
                name = "购物",
                areaList = listOf(LiveAreaCategory(id = 500, name = "好物推荐"))
            ),
            LiveAreaCategoryParent(
                id = 11,
                name = "互动玩法",
                areaList = listOf(LiveAreaCategory(id = 501, name = "弹幕互动"))
            ),
            LiveAreaCategoryParent(
                id = 12,
                name = "已失效空区",
                areaList = emptyList()
            ),
            LiveAreaCategoryParent(
                id = 6,
                name = "单机游戏",
                areaList = listOf(
                    LiveAreaCategory(id = 235, name = "主机游戏"),
                    LiveAreaCategory(id = 999, name = "互动玩法测试")
                )
            )
        )

        val filtered = LiveCategoryFilter.filterLiveCategories(input)
        assertEquals(listOf("网游", "单机游戏"), filtered.map { it.name })
        assertEquals(listOf("主机游戏"), filtered[1].areaList?.map { it.name })
    }

    @Test
    fun `splitFollowRooms treats only liveStatus 1 as live and moves offline 0 and replay 2 to offline`() {
        val live = LiveRoomItem(roomId = 1, uname = "主播A", liveStatus = 1)
        val offline = LiveRoomItem(roomId = 2, uname = "主播B", liveStatus = 0)
        val replay = LiveRoomItem(roomId = 3, uname = "主播C", liveStatus = 2)

        assertTrue(LiveCategoryFilter.isActivelyLive(live))
        assertFalse(LiveCategoryFilter.isActivelyLive(offline))
        assertFalse(LiveCategoryFilter.isActivelyLive(replay))

        val (liveList, offlineList) = LiveCategoryFilter.splitFollowRooms(listOf(live, offline, replay))
        assertEquals(listOf(1L), liveList.map { it.roomId })
        assertEquals(listOf(2L, 3L), offlineList.map { it.roomId })
    }
}
