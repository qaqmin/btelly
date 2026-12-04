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
        assertEquals("http://cdn1.example.com/hnws.m3u8", hn.urls[0])
        assertEquals("http://cdn2.example.com/hnws.m3u8", hn.urls[1])

        val cctv = channels.first { it.name == "CCTV-1" }
        assertEquals("央视备用源", cctv.group)

        val hk = channels.first { it.name == "凤凰中文" }
        assertEquals("港澳频道", hk.group)
        assertTrue(hk.urls.single().startsWith("http://"))
    }
}
