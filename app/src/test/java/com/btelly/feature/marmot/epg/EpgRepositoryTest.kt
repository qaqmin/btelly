package com.btelly.feature.marmot.epg

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class EpgRepositoryTest {

    @Test
    fun normalizeChannelName_handlesCctvAndSatelliteVariants() {
        assertEquals("CCTV1", EpgRepository.normalizeChannelName("CCTV-1 综合"))
        assertEquals("CCTV5+", EpgRepository.normalizeChannelName("CCTV-5+ 体育赛事 HD"))
        assertEquals("CCTV13", EpgRepository.normalizeChannelName("cctv 13 新闻"))
        assertEquals("湖南卫视", EpgRepository.normalizeChannelName("湖南卫视 4K 高清"))
        assertEquals("浙江卫视", EpgRepository.normalizeChannelName("浙江卫视 [备用]"))
    }

    @Test
    fun parseAndResolveSnapshot_findsCurrentNextAndProgress() {
        val sampleJson = """
            {
              "channel_name": "CCTV1",
              "date": "2026-12-11",
              "epg_data": [
                {"start": "12:00", "end": "12:30", "title": "新闻30分"},
                {"start": "12:30", "end": "13:30", "title": "今日说法"},
                {"start": "13:30", "end": "14:30", "title": "精选剧场"}
              ]
            }
        """.trimIndent()
        val list = EpgRepository.parseApiJson(sampleJson)
        assertEquals(3, list.size)

        val snap = EpgRepository.resolveSnapshot(list, 12 * 60 + 45)
        assertNotNull(snap)
        assertEquals("今日说法", snap!!.current.title)
        assertEquals("精选剧场", snap.next?.title)
        assertEquals(25, snap.progressPercent)

        assertNull(EpgRepository.resolveSnapshot(list, 10 * 60))
    }

    @Test
    fun parseApiJson_stripsFreeUseSuffix() {
        val sample = """{"epg_data":[{"start":"00:00","end":"01:00","title":"午夜新闻 --免费使用"}]}"""
        val list = EpgRepository.parseApiJson(sample)
        assertEquals(1, list.size)
        assertEquals("午夜新闻", list[0].title)
    }
}
