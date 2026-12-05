package com.btelly.feature.marmot.iptv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IptvM3uParserTest {

    @Test
    fun `blocks ad-hijack CCTV IPs while keeping animation and movie streams`() {
        assertFalse(IptvM3uParser.isCleanUrl("http://63.141.230.178:82/gslb/zbdq5.m3u8?id=cctv1hd"))
        assertFalse(IptvM3uParser.isCleanUrl("http://38.75.136.137:98/gslb/dsdqbv/cctv1hd.m3u8"))
        assertFalse(IptvM3uParser.isCleanUrl("http://204.12.221.218:8181/3m1080p/cctv1.m3u8"))
        assertTrue(IptvM3uParser.isCleanUrl("https://stream1.freetv.fun/dong-man-xiu-chang-11.m3u8"))
        assertTrue(IptvM3uParser.isCleanUrl("https://ali-m-l.cztv.com/channels/lantian/channel008/1080p.m3u8"))
        assertTrue(IptvM3uParser.isCleanUrl("http://dbiptv.sn.chinamobile.com/PLTV/88888888/224/3221226231/1.m3u8"))
    }

    @Test
    fun `preserves animation, movie, and theater groups cleanly`() {
        val sample = """
            #EXTM3U
            #EXTINF:-1 group-title="🪁动画频道",动漫秀场
            https://stream1.freetv.fun/dong-man-xiu-chang-11.m3u8
            #EXTINF:-1 group-title="🎬电影频道",CHC动作电影
            https://ali-m-l.cztv.com/channels/lantian/channel001/1080p.m3u8
            #EXTINF:-1 group-title="🏛经典剧场",经典剧场
            https://ali-m-l.cztv.com/channels/lantian/channel002/1080p.m3u8
        """.trimIndent()
        val parsed = IptvM3uParser.parse(sample)
        assertEquals(3, parsed.size)
        assertEquals("动画频道", parsed[0].group)
        assertEquals("电影频道", parsed[1].group)
        assertEquals("经典剧场", parsed[2].group)
    }
}
