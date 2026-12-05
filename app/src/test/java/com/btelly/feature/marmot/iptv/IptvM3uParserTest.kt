package com.btelly.feature.marmot.iptv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IptvM3uParserTest {

    @Test
    fun `prioritizes IPv4 URLs ahead of IPv6 and blocks ad hijackers`() {
        val sample = """
            #EXTM3U
            #EXTINF:-1 group-title="🪁动画频道",卡酷动画
            http://[2409:8087:1a15:10d1::33]/ottrrs.hl.chinamobile.com/PLTV/88888888/224/3221225654/index.m3u8
            #EXTINF:-1 group-title="🪁动画频道",卡酷动画
            https://zby.130519.xyz/PLTV/11/224/3221226019/index.m3u8
            #EXTINF:-1 group-title="📺央视频道",CCTV-1
            http://63.141.230.178:82/gslb/zbdq5.m3u8?id=cctv1hd
        """.trimIndent()

        val parsed = IptvM3uParser.parse(sample)
        assertEquals(1, parsed.size)
        assertEquals("动画轮播", parsed[0].group)
        assertEquals("https://zby.130519.xyz/PLTV/11/224/3221226019/index.m3u8", parsed[0].urls[0])
        assertTrue(IptvM3uParser.isIpv6Url(parsed[0].urls[1]))
    }

    @Test
    fun `onlyGroups filters Guovin strictly to animation, movie, and theater`() {
        val sample = """
            #EXTM3U
            #EXTINF:-1 group-title="🪁动画频道",动漫秀场
            https://stream1.freetv.fun/dong-man-xiu-chang-11.m3u8
            #EXTINF:-1 group-title="📺央视频道",CCTV-1
            https://example.com/cctv1.m3u8
            #EXTINF:-1 group-title="🎬电影频道",CHC动作电影
            https://example.com/chc.m3u8
        """.trimIndent()

        val parsed = IptvM3uParser.parse(sample, onlyGroups = setOf("动画轮播", "电影轮播", "经典剧场"))
        assertEquals(2, parsed.size)
        assertFalse(parsed.any { it.name == "CCTV-1" })
    }
}
