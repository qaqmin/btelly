package com.btelly.feature.marmot.iptv

import com.btelly.feature.marmot.domain.MarmotModels.Live
import com.btelly.feature.marmot.domain.MarmotModels.Vod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChannelNumberIndexTest {

    private fun sampleGroups(): List<Live> {
        val fav = Live(tag = "btelly_favorites", name = "★ 我的收藏", vods = mutableListOf(Vod(name = "CCTV-1", url = "u1")))
        val g1 = Live(tag = "cctv", name = "综合直播", vods = mutableListOf(Vod(name = "CCTV-13", url = "u13"), Vod(name = "CCTV-1", url = "u1")))
        val g2 = Live(tag = "iptv_ws", name = "卫视频道", vods = mutableListOf(Vod(name = "湖南卫视", url = "uhunan")))
        return listOf(fav, g1, g2)
    }

    @Test
    fun excludesFavoritesAndIndexesOneBased() {
        val groups = sampleGroups()
        assertEquals("CCTV-13", ChannelNumberIndex.findByNumber(groups, 1)?.name)
        assertEquals("CCTV-1", ChannelNumberIndex.findByNumber(groups, 2)?.name)
        assertEquals("湖南卫视", ChannelNumberIndex.findByNumber(groups, 3)?.name)
        assertNull(ChannelNumberIndex.findByNumber(groups, 0))
        assertNull(ChannelNumberIndex.findByNumber(groups, 4))
    }

    @Test
    fun resolvesAndFormatsChannelNumber() {
        val groups = sampleGroups()
        assertEquals(2, ChannelNumberIndex.numberOf(groups, Vod(name = "CCTV-1", url = "u1")))
        assertEquals("002", ChannelNumberIndex.formatNumber(2))
        assertEquals("---", ChannelNumberIndex.formatNumber(0))
    }

    @Test
    fun cacheExpiryChecksTtlCorrectly() {
        val now = 1_700_000_000_000L
        assertFalse(IptvCacheStore.isExpired(now - 1000L, now))
        assertTrue(IptvCacheStore.isExpired(now - 7L * 3600L * 1000L, now))
        assertTrue(IptvCacheStore.isExpired(0L, now))
    }
}
