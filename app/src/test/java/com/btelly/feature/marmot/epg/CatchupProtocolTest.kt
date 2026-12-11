// LiveTelly (视界频道) - Copyright (C) 2026 qaqmin <https://github.com/qaqmin/livetelly>
package com.btelly.feature.marmot.epg

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CatchupProtocolTest {

    @Test
    fun extractAttributes_parsesCatchupModeAndSource() {
        val tpl = "?playseek=\${(b)yyyyMMddHHmmss}-\${(e)yyyyMMddHHmmss}"
        val line = "#EXTINF:-1 catchup=\"append\" catchup-source=\"$tpl\",CCTV-1"
        assertEquals("append", CatchupProtocol.extractCatchupMode(line))
        assertEquals(tpl, CatchupProtocol.extractCatchupSource(line))
    }

    @Test
    fun buildCatchupUrl_handlesAppendDefaultAndFallback() {
        val tpl = "?playseek=\${(b)yyyyMMddHHmmss}-\${(e)yyyyMMddHHmmss}"
        val appendUrl = CatchupProtocol.buildCatchupUrl(
            baseUrl = "http://tv.example.com/cctv1.m3u8",
            catchupMode = "append",
            catchupSource = tpl,
            dateYmd = "20261211",
            startHhmm = "19:00",
            endHhmm = "19:30"
        )
        assertEquals("http://tv.example.com/cctv1.m3u8?playseek=20261211190000-20261211193000", appendUrl)

        val defaultUrl = CatchupProtocol.buildCatchupUrl(
            baseUrl = "http://tv.example.com/live.m3u8",
            catchupMode = "default",
            catchupSource = "http://replay.example.com/{start}_{end}.m3u8",
            dateYmd = "20261211",
            startHhmm = "20:00",
            endHhmm = "21:00"
        )
        assertEquals("http://replay.example.com/20261211200000_20261211210000.m3u8", defaultUrl)

        assertNull(CatchupProtocol.buildCatchupUrl("http://tv.example.com/a.m3u8", "", "", "20261211", "10:00", "11:00"))
    }
}
