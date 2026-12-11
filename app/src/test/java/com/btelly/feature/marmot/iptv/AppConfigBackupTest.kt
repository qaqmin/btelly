// LiveTelly (视界频道) - Copyright (C) 2026 qaqmin <https://github.com/qaqmin/livetelly>
package com.btelly.feature.marmot.iptv

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppConfigBackupTest {

    @Test
    fun parsePayload_parsesValidBackupAndRejectsInvalidJson() {
        val json = """
            {
              "schemaVersion": 1,
              "activeCustomM3uUrl": "https://example.com/my.m3u",
              "hiddenGroups": ["虎牙轮播"],
              "pinnedGroups": ["综合直播"],
              "invertUpDown": true,
              "autoSwitchLine": true,
              "decoderSoftPreferred": true,
              "bootAutoStart": false
            }
        """.trimIndent()
        val p = AppConfigBackup.parsePayload(json)
        assertNotNull(p)
        assertEquals("https://example.com/my.m3u", p!!.activeCustomM3uUrl)
        assertTrue(p.invertUpDown)
        assertTrue(p.decoderSoftPreferred)
        assertEquals(listOf("虎牙轮播"), p.hiddenGroups)
        assertNull(AppConfigBackup.parsePayload("not-json"))
    }
}
