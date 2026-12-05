package com.btelly.feature.marmot.iptv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IptvM3uParserTest {

    @Test
    fun `parses m3u skips metadata groups and aggregates backup urls`() {
        val sample = """
            #EXTM3U
            #EXTINF:-1 group-title="🕘️更新时间",2026-12-04 20:00:00
            http://example.com/ignored.m3u8
            #EXTINF:-1 tvg-name="湖南卫视" group-title="卫视",湖南卫视
            http://cdn1.example.com/hnws.m3u8
            #EXTINF:-1 tvg-name="湖南卫视" group-title="卫视频道",湖南卫视 [1080p]
            http://cdn2.example.com/hnws.m3u8
            #EXTINF:-1 group-title="📺央视频道",CCTV-1
            https://cdn3.example.com/cctv1.m3u8
            #EXTINF:-1 group-title="香港",凤凰中文
            http://cdn4.example.com/phoenix.m3u8
        """.trimIndent()

        val channels = IptvM3uParser.parse(sample)
        assertEquals(3, channels.size)

        val hn = channels.first { it.name == "湖南卫视" }
        assertEquals("卫视频道", hn.group)
        assertEquals(2, hn.urls.size)

        val hk = channels.first { it.name == "凤凰中文" }
        assertEquals("港澳台频道", hk.group)
        assertTrue(hk.urls.single().startsWith("http://"))
    }

    @Test
    fun `parseCurated excludes geo-blocked and non-24-7 and keeps whitelisted channels`() {
        val globalSample = """
            #EXTM3U
            #EXTINF:-1 group-title="News",NHK World-Japan (1080p)
            https://cdn.example.com/nhk.m3u8
            #EXTINF:-1 group-title="News",BBC News (1080p) [Geo-blocked]
            https://cdn.example.com/bbc.m3u8
            #EXTINF:-1 group-title="News",DW English (1080p) [Not 24/7]
            https://cdn.example.com/dw_part.m3u8
            #EXTINF:-1 group-title="News",Al Jazeera English (1080p)
            https://cdn.example.com/aje.m3u8
            #EXTINF:-1 group-title="News",Random Local Channel
            https://cdn.example.com/random.m3u8
        """.trimIndent()

        val picked = IptvM3uParser.parseCurated(
            content = globalSample,
            targetGroup = "国际新闻",
            whitelistKeywords = listOf("NHK World", "BBC News", "DW English", "Al Jazeera English"),
            maxChannels = 10
        )
        assertEquals(2, picked.size)
        assertEquals("国际新闻", picked[0].group)
        assertEquals("NHK World-Japan (1080p)", picked[0].name)
        assertEquals("Al Jazeera English (1080p)", picked[1].name)
    }
}
