// LiveTelly (视界频道) - Copyright (C) 2026 qaqmin <https://github.com/qaqmin/livetelly>
package com.btelly.feature.marmot.iptv

import com.btelly.feature.marmot.domain.MarmotModels.Live
import org.junit.Assert.assertEquals
import org.junit.Test

class GroupPreferenceStoreTest {

    @Test
    fun applyPreferences_keepsFavoritesFirstPinsAndHidesSafely() {
        val groups = listOf(
            Live(tag = "btelly_favorites", name = "我的收藏"),
            Live(tag = "g1", name = "虎牙轮播"),
            Live(tag = "g2", name = "卫视频道"),
            Live(tag = "g3", name = "综合直播")
        )
        val res = GroupPreferenceStore.applyPreferences(
            allGroups = groups,
            hiddenNames = setOf("虎牙轮播"),
            pinnedNames = listOf("综合直播")
        )
        assertEquals(listOf("我的收藏", "综合直播", "卫视频道"), res.map { it.name })

        // Safety fallback if user hides every non-favorite group
        val fallback = GroupPreferenceStore.applyPreferences(
            allGroups = groups,
            hiddenNames = setOf("虎牙轮播", "卫视频道", "综合直播"),
            pinnedNames = emptyList()
        )
        assertEquals(4, fallback.size)
    }
}
