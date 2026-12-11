// LiveTelly (视界频道) - Copyright (C) 2026 qaqmin <https://github.com/qaqmin/livetelly>
package com.btelly.feature.marmot.epg

import com.btelly.feature.marmot.domain.MarmotModels.Vod
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * IPTV 节目回看 / 时移协议构造器（v1.5.0）。
 * 兼容标准 M3U `catchup="append"`、`catchup="default"` 以及 `playseek=yyyyMMddHHmmss-yyyyMMddHHmmss` 模板。
 */
object CatchupProtocol {

    private val CATCHUP_REGEX = Regex("""catchup="([^"]*)"""", RegexOption.IGNORE_CASE)
    private val CATCHUP_SOURCE_REGEX = Regex("""catchup-source="([^"]*)"""", RegexOption.IGNORE_CASE)

    fun extractCatchupMode(extInfLine: String): String =
        CATCHUP_REGEX.find(extInfLine)?.groupValues?.getOrNull(1)?.trim().orEmpty()

    fun extractCatchupSource(extInfLine: String): String =
        CATCHUP_SOURCE_REGEX.find(extInfLine)?.groupValues?.getOrNull(1)?.trim().orEmpty()

    fun supportsCatchup(vod: Vod?): Boolean {
        if (vod == null) return false
        return vod.catchupMode.isNotBlank() || vod.catchupSource.isNotBlank()
    }

    /**
     * 根据频道基础播放地址、回看协议与目标节目的起止时间构造回看流 URL。
     * @param dateYmd 格式 "yyyyMMdd"，例如 "20261211"
     * @param startHhmm 格式 "HH:mm"，例如 "12:00"
     * @param endHhmm 格式 "HH:mm"，例如 "12:30"
     */
    fun buildCatchupUrl(
        baseUrl: String,
        catchupMode: String,
        catchupSource: String,
        dateYmd: String,
        startHhmm: String,
        endHhmm: String
    ): String? {
        if (baseUrl.isBlank()) return null
        val startStamp = toStamp14(dateYmd, startHhmm) ?: return null
        val endStamp = toStamp14(dateYmd, endHhmm) ?: return null
        val mode = catchupMode.trim().lowercase(Locale.US)
        val src = catchupSource.trim()

        val renderedTemplate = src
            .replace("\${(b)yyyyMMddHHmmss}", startStamp)
            .replace("\${(e)yyyyMMddHHmmss}", endStamp)
            .replace("{start}", startStamp)
            .replace("{end}", endStamp)

        return when {
            mode == "default" && renderedTemplate.startsWith("http", ignoreCase = true) -> renderedTemplate
            mode == "append" && renderedTemplate.isNotBlank() -> {
                if (renderedTemplate.startsWith("?") || renderedTemplate.startsWith("&")) {
                    if (baseUrl.contains("?")) "$baseUrl&${renderedTemplate.trimStart('?', '&')}"
                    else "$baseUrl?${renderedTemplate.trimStart('?', '&')}"
                } else {
                    baseUrl + renderedTemplate
                }
            }
            renderedTemplate.startsWith("http", ignoreCase = true) -> renderedTemplate
            mode.isNotBlank() -> {
                val sep = if (baseUrl.contains("?")) "&" else "?"
                "${baseUrl}${sep}playseek=${startStamp}-${endStamp}"
            }
            else -> null
        }
    }

    fun todayYmd(now: Date = Date()): String =
        SimpleDateFormat("yyyyMMdd", Locale.US).format(now)

    private fun toStamp14(dateYmd: String, hhmm: String): String? {
        val cleanDate = dateYmd.replace("-", "").trim()
        if (cleanDate.length != 8) return null
        val parts = hhmm.trim().split(":")
        if (parts.size < 2) return null
        val h = parts[0].toIntOrNull()?.coerceIn(0, 23) ?: return null
        val m = parts[1].toIntOrNull()?.coerceIn(0, 59) ?: return null
        return String.format(Locale.US, "%s%02d%02d00", cleanDate, h, m)
    }
}
