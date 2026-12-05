package com.btelly.feature.marmot.iptv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IptvM3uParserTest {

    @Test
    fun `rejects raw IP streams, plain http, and sketchy php proxy hijackers`() {
        assertFalse(IptvM3uParser.isCleanOfficialUrl("http://63.141.230.178:82/gslb/zbdq5.m3u8?id=cctv1hd"))
        assertFalse(IptvM3uParser.isCleanOfficialUrl("https://38.75.136.137:98/live/cctv1.m3u8"))
        assertFalse(IptvM3uParser.isCleanOfficialUrl("https://freem3u.xyz/api/live/play.m3u8?vid=106"))
        assertFalse(IptvM3uParser.isCleanOfficialUrl("https://php.jdshipin.com/TVOD/iptv.php?id=viutv"))
        assertTrue(IptvM3uParser.isCleanOfficialUrl("https://live-hls-apps-aje-fa.getaj.net/AJE/index.m3u8"))
        assertTrue(IptvM3uParser.isCleanOfficialUrl("https://cdn.pishow.tv/ott/live/455/master.m3u8"))
    }

    @Test
    fun `parseCurated keeps only clean official https non-geoblocked streams`() {
        val globalSample = """
            #EXTM3U
            #EXTINF:-1 group-title="News",NHK World-Japan (1080p)
            https://cdn.pishow.tv/ott/live/455/master.m3u8
            #EXTINF:-1 group-title="News",NHK World-Japan HD (1080p)
            https://freem3u.xyz/api/live/play.m3u8?vid=106
            #EXTINF:-1 group-title="News",BBC News (1080p) [Geo-blocked]
            https://cdn.example.com/bbc.m3u8
            #EXTINF:-1 group-title="News",Al Jazeera English (1080p)
            https://live-hls-apps-aje-fa.getaj.net/AJE/index.m3u8
        """.trimIndent()

        val picked = IptvM3uParser.parseCurated(
            content = globalSample,
            targetGroup = "国际新闻",
            whitelistKeywords = listOf("NHK World", "BBC News", "Al Jazeera English"),
            maxChannels = 10
        )
        assertEquals(2, picked.size)
        assertEquals("NHK World-Japan (1080p)", picked[0].name)
        assertEquals("Al Jazeera English (1080p)", picked[1].name)
    }
}
