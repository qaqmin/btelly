package com.btelly.feature.marmot.platform

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64

class HuyaDirectProviderTest {

    @Test
    fun `extractRoomId validates huya scheme and digits`() {
        assertEquals("30590779", HuyaDirectProvider.extractRoomId("huya://30590779"))
        assertEquals("11336726", HuyaDirectProvider.extractRoomId("huya://11336726?from=test"))
        assertNull(HuyaDirectProvider.extractRoomId("https://www.huya.com/30590779"))
        assertNull(HuyaDirectProvider.extractRoomId("huya://not_a_number"))
    }

    @Test
    fun `parseLiveList extracts deduplicated live rooms`() {
        val json = """
            {
              "data": {
                "datas": [
                  {"profileRoom": "30590779", "introduction": "周星驰电影24小时轮播", "nick": "播剧间"},
                  {"profileRoom": "30590779", "introduction": "重复房间", "nick": "dup"},
                  {"profileRoom": "11336726", "introduction": "", "roomName": "经典动漫连播", "nick": "动漫台"}
                ]
              }
            }
        """.trimIndent()
        val list = HuyaDirectProvider.parseLiveList(json, limit = 10)
        assertEquals(2, list.size)
        assertEquals("huya://30590779", list[0].url)
        assertEquals("周星驰电影24小时轮播", list[0].name)
        assertTrue(list[0].isDirectStream)
        assertEquals("huya://11336726", list[1].url)
        assertEquals("经典动漫连播", list[1].name)
    }

    @Test
    fun `buildAntiCode produces valid signed query parameters`() {
        val fm = Base64.getEncoder().encodeToString("DWq8BcJ3h6DJt6TY_\$0_\$1_\$2_\$3".toByteArray())
        val rawAnti = "wsSecret=old&wsTime=6b1557ac&fm=$fm&ctype=huya_live&fs=bgct&t=100"
        val signed = HuyaDirectProvider.buildAntiCode(
            streamName = "525857291-stream",
            rawAntiCode = rawAnti,
            uid = 1461234567890L,
            nowMs = 1796400000000L
        )
        assertNotNull(signed)
        assertTrue(signed!!.contains("wsSecret="))
        assertTrue(signed.contains("wsTime="))
        assertTrue(signed.contains("seqid="))
        assertTrue(signed.contains("ctype=huya_live"))
        assertTrue(signed.contains("u=1461234567890"))
    }

    @Test
    fun `parseProfileRoomStreams prefers HTTPS HLS before FLV and skips offline rooms`() {
        val fm = Base64.getEncoder().encodeToString("DWq8BcJ3h6DJt6TY_\$0_\$1_\$2_\$3".toByteArray())
        val onlineJson = """
            {
              "data": {
                "liveStatus": "ON",
                "stream": {
                  "baseSteamInfoList": [
                    {
                      "sCdnType": "AL",
                      "sStreamName": "12345-test",
                      "sHlsUrl": "http://al.hls.huya.com/src",
                      "sHlsUrlSuffix": "m3u8",
                      "sHlsAntiCode": "fm=$fm&ctype=huya_live&fs=bgct&t=100",
                      "sFlvUrl": "http://al.flv.huya.com/src",
                      "sFlvUrlSuffix": "flv",
                      "sFlvAntiCode": "fm=$fm&ctype=huya_live&fs=bgct&t=100"
                    }
                  ]
                }
              }
            }
        """.trimIndent()
        val urls = HuyaDirectProvider.parseProfileRoomStreams(onlineJson, nowMs = 1796400000000L, uidOverride = 1460000000001L)
        assertEquals(2, urls.size)
        assertTrue(urls[0].startsWith("https://al.hls.huya.com/src/12345-test.m3u8?"))
        assertTrue(urls[1].startsWith("https://al.flv.huya.com/src/12345-test.flv?"))

        val offlineJson = """{"data": {"liveStatus": "OFF"}}"""
        assertTrue(HuyaDirectProvider.parseProfileRoomStreams(offlineJson).isEmpty())
    }
}
