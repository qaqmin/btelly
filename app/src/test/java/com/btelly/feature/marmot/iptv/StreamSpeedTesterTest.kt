package com.btelly.feature.marmot.iptv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StreamSpeedTesterTest {

    @Test
    fun pickBestIndex_prefersFastestReachable() {
        val results = listOf(
            StreamSpeedTester.LineProbeResult(0, "http://a", 420L, true),
            StreamSpeedTester.LineProbeResult(1, "http://b", Long.MAX_VALUE, false),
            StreamSpeedTester.LineProbeResult(2, "http://c", 135L, true)
        )
        assertEquals(2, StreamSpeedTester.pickBestIndex(results))
    }

    @Test
    fun selectNextBackupIndex_skipsFailedLinesAndWraps() {
        assertEquals(1, StreamSpeedTester.selectNextBackupIndex(0, 3, setOf(0)))
        assertEquals(2, StreamSpeedTester.selectNextBackupIndex(0, 3, setOf(0, 1)))
        assertNull(StreamSpeedTester.selectNextBackupIndex(0, 3, setOf(0, 1, 2)))
    }
}
