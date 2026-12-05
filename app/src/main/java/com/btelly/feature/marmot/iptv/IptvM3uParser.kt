// B视机（BTelly）— by QAQMin (min09577)
package com.btelly.feature.marmot.iptv

/**
 * 标准 `#EXTM3U` / `#EXTINF` 电视频道源解析器（v4.0.13）。
 *
 * - 支持自定义 M3U 订阅与内置精选无广告纯 IPv4 源；
 * - 同名频道自动聚合多条备用线路，并自动将 **IPv4 线路排在 IPv6 之前**（避免无 IPv6 环境下卡死）；
 * - 精准屏蔽已知循环广告劫持 IP（`gslb/zbdq`、`gslb/dsdq`、`3m1080p` 等）。
 */
object IptvM3uParser {

    data class ParsedChannel(
        val group: String,
        val name: String,
        val urls: List<String>
    )

    private val GROUP_REGEX = Regex("""group-title="([^"]*)"""")
    private val IPV6_HOST_REGEX = Regex("""^https?://\[[0-9a-fA-F:]+\]""")
    private val SKIP_GROUP_KEYWORDS = listOf("更新", "时间", "公告", "说明", "测试", "update", "notice")

    private val BLOCKED_AD_HIJACK_PATTERNS = listOf(
        "127.0.0.1",
        "localhost",
        "gslb/zbdq",
        "gslb/dsdq",
        "3m1080p",
        "freem3u.xyz",
        "63.141.230.",
        "38.75.136.",
        "204.12.221.",
        "74.91.26.",
        "198.204.228."
    )
    private const val MAX_URLS_PER_CHANNEL = 6

    fun parse(content: String, onlyGroups: Set<String>? = null): List<ParsedChannel> {
        if (content.isBlank()) return emptyList()
        val lines = content.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        val aggregated = LinkedHashMap<String, Triple<String, String, LinkedHashSet<String>>>()

        var pendingGroup: String? = null
        var pendingName: String? = null

        for (line in lines) {
            if (line.startsWith("#EXTINF", ignoreCase = true)) {
                val rawGroup = GROUP_REGEX.find(line)?.groupValues?.getOrNull(1)?.trim().orEmpty()
                val rawName = line.substringAfterLast(',', "").trim()
                val blocked = rawName.contains("[Geo-blocked]", ignoreCase = true) ||
                    rawName.contains("[Not 24/7]", ignoreCase = true)

                if (rawName.isNotEmpty() && !blocked && !shouldSkipGroup(rawGroup)) {
                    val normGroup = normalizeGroupName(rawGroup)
                    if (onlyGroups == null || normGroup in onlyGroups) {
                        pendingGroup = normGroup
                        pendingName = cleanChannelName(rawName)
                    } else {
                        pendingGroup = null
                        pendingName = null
                    }
                } else {
                    pendingGroup = null
                    pendingName = null
                }
            } else if (!line.startsWith("#")) {
                val group = pendingGroup
                val name = pendingName
                pendingGroup = null
                pendingName = null
                if (group != null && name != null && isCleanUrl(line)) {
                    val key = "$group|${name.lowercase()}"
                    val entry = aggregated.getOrPut(key) { Triple(group, name, LinkedHashSet()) }
                    if (entry.third.size < MAX_URLS_PER_CHANNEL * 2) {
                        entry.third.add(line)
                    }
                }
            }
        }

        return aggregated.values.map { (group, name, urls) ->
            // IPv4 线路优先排在 IPv6 之前，防止无 IPv6 路由的盒端卡顿
            val sorted = urls.sortedBy { if (isIpv6Url(it)) 1 else 0 }.take(MAX_URLS_PER_CHANNEL)
            ParsedChannel(group = group, name = name, urls = sorted)
        }
    }

    internal fun isIpv6Url(url: String): Boolean = IPV6_HOST_REGEX.containsMatchIn(url)

    internal fun shouldSkipGroup(rawGroup: String): Boolean {
        if (rawGroup.isBlank()) return false
        val lower = rawGroup.lowercase()
        return SKIP_GROUP_KEYWORDS.any { lower.contains(it) }
    }

    internal fun normalizeGroupName(rawGroup: String): String {
        val cleaned = rawGroup
            .replace(Regex("""[^\u4e00-\u9fa5A-Za-z0-9·\s-]"""), "")
            .trim()
        if (cleaned.isEmpty()) return "综合频道"
        return when {
            cleaned.contains("动画") || cleaned.contains("少儿") || cleaned.contains("卡通") -> "动画轮播"
            cleaned.contains("电影") -> "电影轮播"
            cleaned.contains("剧场") -> "经典剧场"
            cleaned.contains("4K", ignoreCase = true) -> "4K 频道"
            cleaned.contains("体育") -> "体育频道"
            cleaned.contains("卫视") -> "卫视频道"
            cleaned.contains("央视") || cleaned.equals("CCTV", ignoreCase = true) -> "综合台"
            cleaned.contains("香港") || cleaned.contains("澳门") || cleaned.contains("港澳") || cleaned.contains("台") -> "港澳台"
            cleaned.contains("地方") -> "地方台"
            else -> cleaned
        }
    }

    internal fun cleanChannelName(rawName: String): String {
        return rawName
            .replace(Regex("""\s*\[[^\]]*]"""), "")
            .trim()
            .ifEmpty { rawName.trim() }
    }

    internal fun isCleanUrl(url: String): Boolean {
        val lower = url.lowercase()
        if (!lower.startsWith("http://") && !lower.startsWith("https://")) return false
        if (BLOCKED_AD_HIJACK_PATTERNS.any { lower.contains(it) }) return false
        return true
    }
}
