package com.btelly.feature.marmot.iptv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IptvM3uParserTest {

    @Test
    fun `allows clean China Mobile OTT and CZTV streams while blocking Guovin ad hijackers`() {
        assertTrue(IptvM3uParser.isCleanUrl("http://dbiptv.sn.chinamobile.com/PLTV/88888888/224/3221226231/1.m3u8"))
        assertTrue(IptvM3uParser.isCleanUrl("http://39.134.24.24/PLTV/88888888/224/3221225598/index.m3u8"))
        assertTrue(IptvM3uParser.isCleanUrl("http://hw-m-l.cztv.com/channels/lantian/channel08/1080p.m3u8"))
        assertFalse(IptvM3uParser.isCleanUrl("http://63.141.230.178:82/gslb/zbdq5.m3u8?id=cctv1hd"))
        assertFalse(IptvM3uParser.isCleanUrl("http://38.75.136.137:98/gslb/dsdqbv/cctv1hd.m3u8"))
        assertFalse(IptvM3uParser.isCleanUrl("http://204.12.221.218:8181/3m1080p/cctv1.m3u8"))
        assertFalse(IptvM3uParser.isCleanUrl("https://freem3u.xyz/api/live/play.m3u8?vid=106"))
    }

    @Test
    fun `classifies cartoon channels into dedicated kids animation group`() {
        val sample = """
            #EXTM3U
            #EXTINF:-1 group-title="地方",北京卡酷少儿
            http://39.134.24.24/PLTV/88888888/224/3221225598/index.m3u8
            #EXTINF:-1 group-title="卫视",北京卫视
            http://39.135.34.150:8080/000000001000/1000000001000017156/1.m3u8
            #EXTINF:-1 group-title="CCTV",CCTV1 综合
            http://dbiptv.sn.chinamobile.com/PLTV/88888888/224/3221226231/1.m3u8
        """.trimIndent()

        val parsed = IptvM3uParser.parse(sample)
        assertEquals(3, parsed.size)
        assertEquals("少儿动画", parsed.first { it.name == "北京卡酷少儿" }.group)
        assertEquals("卫视频道", parsed.first { it.name == "北京卫视" }.group)
        assertEquals("央视直连", parsed.first { it.name == "CCTV1 综合" }.group)
    }
}
