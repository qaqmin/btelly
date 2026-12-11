package com.btelly.feature.marmot

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CctvSniffFilterTest {

    @Test
    fun acceptsRealCctvHlsManifest() {
        assertTrue(
            CctvSniffFilter.isRealHlsStreamUrl(
                "https://ldncctvwbcdkshw.v.kcdnvip.com/ldncctvwbcd/cdrmldcctv13_1/index.m3u8?b=200-2100"
            )
        )
    }

    @Test
    fun rejectsCctvTelemetryBeaconWithM3u8InQuery() {
        assertFalse(
            CctvSniffFilter.isRealHlsStreamUrl(
                "https://p.data.cctv.com/play.1.3?cna=uUqiI5hZIl4CATFQZOAiGsPx&gokey=%2Findex.m3u8"
            )
        )
    }

    @Test
    fun rejectsAudioOnlyAndAdStreams() {
        assertFalse(CctvSniffFilter.isRealHlsStreamUrl("https://cdn.example.com/live/audio/index.m3u8"))
        assertFalse(CctvSniffFilter.isRealHlsStreamUrl("https://ad.example.com/live/index.m3u8"))
        assertFalse(CctvSniffFilter.isRealHlsStreamUrl("https://example.com/page?next=foo.m3u8"))
    }
}
