package com.btelly.feature.marmot

import java.net.URI

/**
 * 央视官网无头 WebView 直播流 URL 精准过滤器（v4.0.25）。
 *
 * 根治央视统计埋点（如 p.data.cctv.com/play.1.3?...index.m3u8）在 query 参数中
 * 携带 .m3u8 导致的误拦截与播放器异常回退。
 */
object CctvSniffFilter {

    private val BLOCKED_HOST_PREFIXES = listOf(
        "p.data.cctv.com",
        "data.cctv.com",
        "beacon.",
        "log.",
        "stat.",
        "analytics.",
        "metrics.",
        "track.",
        "ad.",
        "ads."
    )

    fun isRealHlsStreamUrl(rawUrl: String?): Boolean {
        if (rawUrl.isNullOrBlank()) return false
        val uri = runCatching { URI(rawUrl.trim()) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase() ?: return false
        if (scheme != "http" && scheme != "https") return false
        val host = uri.host?.lowercase() ?: return false
        if (BLOCKED_HOST_PREFIXES.any { host == it || host.startsWith(it) || host.contains(".$it") }) {
            return false
        }
        val path = uri.rawPath?.lowercase() ?: return false
        if (!path.endsWith(".m3u8")) return false
        if (path.contains("/audio/")) return false
        return true
    }
}
