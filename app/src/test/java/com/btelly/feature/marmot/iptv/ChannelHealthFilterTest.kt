package com.btelly.feature.marmot.iptv

import com.btelly.feature.marmot.domain.MarmotModels.Live
import com.btelly.feature.marmot.domain.MarmotModels.Vod
import org.junit.Assert.assertEquals
import org.junit.Test

class ChannelHealthFilterTest {

    @Test
    fun `applyFilter prunes single dead URL while keeping healthy sibling line and sibling channel`() {
        val badOnly = Vod(name = "TVB翡翠台", url = "http://live.example.com/tvb.m3u8").apply {
            isDirectStream = true
            backupUrls = mutableListOf("http://live.example.com/tvb.m3u8")
        }
        val multiLine = Vod(name = "凤凰中文台", url = "http://live.example.com/dead_line.m3u8").apply {
            isDirectStream = true
            backupUrls = mutableListOf(
                "http://live.example.com/dead_line.m3u8",
                "http://live.example.com/good_line.m3u8"
            )
        }
        val healthySibling = Vod(name = "五星体育", url = "http://live.example.com/sport.m3u8").apply {
            isDirectStream = true
            backupUrls = mutableListOf("http://live.example.com/sport.m3u8")
        }

        val group = Live(tag = "iptv_aptv", name = "APTV专享", index = 0, vods = mutableListOf(badOnly, multiLine, healthySibling))
        val (filtered, removed) = ChannelHealthFilter.applyFilter(
            groups = listOf(group),
            deadHosts = emptySet(),
            allowIpv6 = false,
            deadUrls = setOf("http://live.example.com/tvb.m3u8", "http://live.example.com/dead_line.m3u8"),
        )

        assertEquals(1, removed)
        assertEquals(1, filtered.size)
        val remainingVods = filtered.first().vods
        assertEquals(listOf("凤凰中文台", "五星体育"), remainingVods.map { it.name })
        assertEquals("http://live.example.com/good_line.m3u8", remainingVods.first().url)
        assertEquals(listOf("http://live.example.com/good_line.m3u8"), remainingVods.first().backupUrls)
    }
}
