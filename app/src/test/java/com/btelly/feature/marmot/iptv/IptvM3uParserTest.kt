package com.btelly.feature.marmot.iptv

import com.btelly.core.ui.focus.FocusLockRecyclerView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IptvM3uParserTest {

    @Test
    fun `classifies Huya treasure streams into dedicated top groups and prioritizes IPv4`() {
        val sample = """
            #EXTM3U
            #EXTINF:-1 group-title="动画",哆啦A梦
            https://live.metshop.top/huya/11601963
            #EXTINF:-1 group-title="•游戏「赛事」",「虎牙」英雄联盟 1
            https://cdn.ttvb.eu.org/huya/660000
            #EXTINF:-1 group-title="🪁动画频道",卡酷动画
            http://[2409:8087:1a15:10d1::33]/ottrrs.hl.chinamobile.com/PLTV/88888888/224/3221225654/index.m3u8
            #EXTINF:-1 group-title="🪁动画频道",卡酷动画
            https://ali-m-l.cztv.com/channels/lantian/channel001/1080p.m3u8
            #EXTINF:-1 group-title="📺央视频道",CCTV-1
            http://63.141.230.178:82/gslb/zbdq5.m3u8?id=cctv1hd
        """.trimIndent()

        val parsed = IptvM3uParser.parse(sample)
        assertEquals(3, parsed.size)
        assertEquals("虎牙轮播", parsed.first { it.name == "哆啦A梦" }.group)
        assertEquals("虎牙赛事", parsed.first { it.name == "「虎牙」英雄联盟 1" }.group)
        val kaku = parsed.first { it.name == "卡酷动画" }
        assertEquals("https://ali-m-l.cztv.com/channels/lantian/channel001/1080p.m3u8", kaku.urls[0])
        assertTrue(IptvM3uParser.isIpv6Url(kaku.urls[1]))
        assertFalse(parsed.any { it.name == "CCTV-1" })
    }

    @Test
    fun `extracts http-user-agent per url and prioritizes ua-tagged direct streams`() {
        val sample = """
            #EXTM3U
            #EXTINF:-1 tvg-id="CCTV14" http-user-agent="AptvPlayer-UA" group-title="央视频道",CCTV14
            http://101.35.240.114:88/live.php?id=CCTV14
            #EXTINF:-1 tvg-id="CCTV14" group-title="央视频道",CCTV14
            http://148.135.93.213/live.php?id=CCTV14
        """.trimIndent()
        val parsed = IptvM3uParser.parse(sample)
        assertEquals(1, parsed.size)
        val ch = parsed.first()
        assertEquals("综合台", ch.group)
        assertEquals("http://101.35.240.114:88/live.php?id=CCTV14", ch.urls[0])
        assertEquals("AptvPlayer-UA", ch.urlUserAgents["http://101.35.240.114:88/live.php?id=CCTV14"])
    }

    @Test
    fun `focus lock vertical wrap computes valid bounds without escaping`() {
        assertEquals(1, FocusLockRecyclerView.computeNextVerticalPosition(0, 10, isDown = true))
        assertEquals(0, FocusLockRecyclerView.computeNextVerticalPosition(9, 10, isDown = true))
        assertEquals(9, FocusLockRecyclerView.computeNextVerticalPosition(0, 10, isDown = false))
        assertEquals(4, FocusLockRecyclerView.computeNextVerticalPosition(5, 10, isDown = false))
        assertEquals(0, FocusLockRecyclerView.computeNextVerticalPosition(0, 1, isDown = true))
    }

    @Test
    fun `extracts http-referer and prioritizes official direct CDN over relay scripts`() {
        val sample = """
            #EXTM3U
            #EXTINF:-1 http-referer="https://api.chinaaudiovisual.cn/" group-title="卫视频道",浙江卫视
            http://101.35.240.114:88/live.php?id=浙江卫视
            #EXTINF:-1 group-title="卫视频道",浙江卫视
            http://ali-m-l.cztv.com/channels/lantian/channel001/1080p.m3u8
        """.trimIndent()
        val parsed = IptvM3uParser.parse(sample)
        assertEquals(1, parsed.size)
        val ch = parsed.first()
        assertEquals("http://ali-m-l.cztv.com/channels/lantian/channel001/1080p.m3u8", ch.urls[0])
        assertEquals(
            "https://api.chinaaudiovisual.cn/",
            ch.urlReferers["http://101.35.240.114:88/live.php?id=浙江卫视"]
        )
    }

    @Test
    fun `favorite channel store serializes and deserializes cleanly in order`() {
        val raw = FavoriteChannelStore.serialize(
            listOf(
                " https://tv.cctv.com/live/cctv13/ ",
                "",
                "https://live.metshop.top/huya/11342412",
                "https://tv.cctv.com/live/cctv13/"
            )
        )
        val restored = FavoriteChannelStore.deserialize(raw).toList()
        assertEquals(
            listOf(
                "https://tv.cctv.com/live/cctv13/",
                "https://live.metshop.top/huya/11342412"
            ),
            restored
        )
        assertTrue(FavoriteChannelStore.deserialize(null).isEmpty())
    }

    @Test
    fun `channel health filter removes dead hosts and ipv6 literals when ipv6 unavailable`() {
        val vAlive = com.btelly.feature.marmot.domain.MarmotModels.Vod(
            name = "浙江卫视",
            url = "https://ali-m-l.cztv.com/channels/lantian/channel001/1080p.m3u8"
        ).apply {
            isDirectStream = true
            backupUrls = mutableListOf(
                "http://dead.example.com:8000/live.m3u8",
                "https://ali-m-l.cztv.com/channels/lantian/channel001/1080p.m3u8"
            )
        }
        val vDeadIpv6 = com.btelly.feature.marmot.domain.MarmotModels.Vod(
            name = "纯IPv6台",
            url = "http://[2409:8087:5e00:24::2d]:6610/live/index.m3u8"
        ).apply {
            isDirectStream = true
            backupUrls = mutableListOf(url)
        }
        val live = com.btelly.feature.marmot.domain.MarmotModels.Live(
            tag = "iptv_卫视频道",
            name = "卫视频道",
            vods = mutableListOf(vAlive, vDeadIpv6)
        )
        val (filtered, removed) = ChannelHealthFilter.applyFilter(
            groups = listOf(live),
            deadHosts = setOf("http://dead.example.com:8000"),
            allowIpv6 = false
        )
        assertEquals(1, removed)
        assertEquals(1, filtered.size)
        assertEquals(1, filtered.first().vods.size)
        assertEquals(
            listOf("https://ali-m-l.cztv.com/channels/lantian/channel001/1080p.m3u8"),
            filtered.first().vods.first().backupUrls
        )
    }
}
