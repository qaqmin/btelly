package com.btelly.feature.marmot.platform

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64

class HuyaDirectProviderTest {

    @Test
    fun `extractRoomId validates huya scheme proxy and web urls`() {
        assertEquals("30590779", HuyaDirectProvider.extractRoomId("huya://30590779"))
        assertEquals("11336726", HuyaDirectProvider.extractRoomId("huya://11336726?from=test"))
        assertEquals("21277391", HuyaDirectProvider.extractRoomId("https://cdn.ttvb.eu.org/huya/21277391"))
        assertEquals("11601963", HuyaDirectProvider.extractRoomId("https://live.metshop.top/huya/11601963?foo=bar"))
        assertEquals("30590779", HuyaDirectProvider.extractRoomId("https://www.huya.com/30590779"))
        assertTrue(HuyaDirectProvider.supportsUrl("https://cdn.ttvb.eu.org/huya/21277391"))
        assertNull(HuyaDirectProvider.extractRoomId("https://example.com/live/30590779"))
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
    fun `rotl64 rotates low 32 bits left by 8`() {
        val uid = 525857291L // 0x1F57F20B
        assertEquals(1475480351L, HuyaDirectProvider.rotl64(uid))
    }

    @Test
    fun `buildAntiCode signs huya_pc_exe with rotl64 uid and preserves fm`() {
        val fm = Base64.getEncoder().encodeToString("DWq8BcJ3h6DJt6TY_\$0_\$1_\$2_\$3".toByteArray())
        val rawAnti = "wsSecret=old&wsTime=6b195535&fm=$fm&ctype=huya_pc_exe&fs=gctex"
        val uid = 525857291L
        val signed = HuyaDirectProvider.buildAntiCode(
            streamName = "525857291-stream",
            rawAntiCode = rawAnti,
            uid = uid,
            nowMs = 1796400000000L
        )
        assertNotNull(signed)
        assertTrue(signed!!.contains("wsSecret="))
        assertTrue(signed.contains("wsTime=6b195535"))
        assertTrue(signed.contains("seqid="))
        assertTrue(signed.contains("ctype=huya_pc_exe"))
        assertTrue(signed.contains("t=100"))
        assertTrue(signed.contains("u=${HuyaDirectProvider.rotl64(uid)}"))
        assertTrue(signed.contains("fm="))
    }

    @Test
    fun `encodeGetCdnTokenExPacket and extractWupFlvToken round-trip`() {
        val pkt = HuyaDirectProvider.encodeGetCdnTokenExPacket("525857291-test")
        assertTrue(pkt.size > 40)
        val fakeResp = byteArrayOf(0x00, 0x01, 0x06) +
            "wsSecret=abc123&wsTime=6b195535&fm=RFdx&ctype=huya_pc_exe&fs=gctex".toByteArray() +
            byteArrayOf(0x00, 0x0B)
        val extracted = HuyaDirectProvider.extractWupFlvToken(fakeResp)
        assertEquals("wsSecret=abc123&wsTime=6b195535&fm=RFdx&ctype=huya_pc_exe&fs=gctex", extracted)
    }

    @Test
    fun `parseProfileRoomStreams prefers WUP huya_pc_exe FLV with codec=264 and skips offline rooms`() {
        val fm = Base64.getEncoder().encodeToString("DWq8BcJ3h6DJt6TY_\$0_\$1_\$2_\$3".toByteArray())
        val onlineJson = """
            {
              "data": {
                "liveStatus": "ON",
                "profileInfo": { "uid": "525857291" },
                "stream": {
                  "baseSteamInfoList": [
                    {
                      "sCdnType": "AL",
                      "sStreamName": "12345-test",
                      "sHlsUrl": "http://al.hls.huya.com/src",
                      "sHlsUrlSuffix": "m3u8",
                      "sHlsAntiCode": "fm=$fm&ctype=tars_mp&fs=bgct&t=102",
                      "sFlvUrl": "http://al.flv.huya.com/src",
                      "sFlvUrlSuffix": "flv",
                      "sFlvAntiCode": "fm=$fm&ctype=tars_mp&fs=bgct&t=102"
                    }
                  ]
                }
              }
            }
        """.trimIndent()
        val urls = HuyaDirectProvider.parseProfileRoomStreams(
            jsonText = onlineJson,
            nowMs = 1796400000000L,
            wupTokenProvider = { "wsSecret=wup&wsTime=6b195535&fm=$fm&ctype=huya_pc_exe&fs=gctex" }
        )
        assertEquals(2, urls.size)
        assertTrue(urls[0].startsWith("https://al.flv.huya.com/src/12345-test.flv?"))
        assertTrue(urls[0].contains("ctype=huya_pc_exe"))
        assertTrue(urls[0].endsWith("&codec=264"))
        assertTrue(urls[1].startsWith("https://al.hls.huya.com/src/12345-test.m3u8?"))

        val offlineJson = """{"data": {"liveStatus": "OFF"}}"""
        assertTrue(HuyaDirectProvider.parseProfileRoomStreams(offlineJson).isEmpty())
    }
}
