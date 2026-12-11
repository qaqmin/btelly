package com.btelly.feature.marmot.iptv

import com.btelly.feature.marmot.domain.MarmotModels.Live
import com.btelly.feature.marmot.domain.MarmotModels.Vod

/**
 * 电视遥控器数字键（0-9）频道编号索引（v1.1.0）。
 *
 * 按非收藏分组顺序为全部频道分配 1-based 全局编号（001, 002, ...），
 * 支持数字键直达换台与 OSD 频道号展示。
 */
object ChannelNumberIndex {
    private const val TAG_FAVORITES = "btelly_favorites"

    fun allNumberedChannels(groups: List<Live>): List<Vod> =
        groups.asSequence()
            .filter { it.tag != TAG_FAVORITES }
            .flatMap { it.vods.asSequence() }
            .toList()

    fun findByNumber(groups: List<Live>, number: Int): Vod? {
        if (number <= 0) return null
        val list = allNumberedChannels(groups)
        return list.getOrNull(number - 1)
    }

    fun numberOf(groups: List<Live>, vod: Vod?): Int {
        if (vod == null) return 0
        val idx = allNumberedChannels(groups).indexOfFirst { it.url == vod.url }
        return if (idx >= 0) idx + 1 else 0
    }

    fun formatNumber(number: Int): String =
        if (number > 0) number.toString().padStart(3, '0') else "---"
}
