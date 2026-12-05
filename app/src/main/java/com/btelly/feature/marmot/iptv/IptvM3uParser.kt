// B视机（BTelly）— by QAQMin (min09577)
package com.btelly.feature.marmot.iptv

/**
 * 标准 `#EXTM3U` / `#EXTINF` 公开直播源解析器（国内运营商纯净源 + 国际官方 HTTPS 源）。
 *
 * 保留国内可直连的运营商公开流（如 `IPTV-CN` 移动 OTT / 广电直连流，含央视、卫视、少儿动画与港澳台），
 * 同时精准拉黑已知被循环广告污染的第三方野源（`gslb/zbdq`、`gslb/dsdq`、`3m1080p`、海外广告代理等）。
 */
object IptvM3uParser {

    data class ParsedChannel(
        val group: String,
        val name: String,
        val urls: List<String>
    )

    private val GROUP_REGEX = Regex("""group-title="([^"]*)"""")
    private val SKIP_GROUP_KEYWORDS = listOf("更新", "时间", "公告", "说明", "测试", "update", "notice")
    private val ANIMATION_KEYWORDS = listOf("少儿", "卡通", "动漫", "动画", "卡酷", "炫动", "金鹰", "优漫", "嘉佳")

    /** 精准拉黑已知广告/菠菜劫持野源特征（不影响国内运营商 PLTV 与广电直连流）。 */
    private val BLOCKED_POLLUTED_PATTERNS = listOf(
        "127.0.0.1",
        "localhost",
        "gslb/zbdq",
        "gslb/dsdq",
        "3m1080p",
        "freem3u.xyz",
        "jdshipin.com",
        "bkpcp.top",
        "cqshushu.com",
        "tvbus.cc",
        ".php?",
        "63.141.230.",
        "38.75.136.",
        "204.12.221.",
        "74.91.26.",
        "198.204.228."
    )
    private const val MAX_URLS_PER_CHANNEL = 4

    fun parse(content: String, requireHttps: Boolean = false): List<ParsedChannel> {
        return parseInternal(
            content = content,
            forcedGroup = null,
            whitelistKeywords = null,
            maxChannels = Int.MAX_VALUE,
            requireHttps = requireHttps
        )
    }

    fun parseCurated(
        content: String,
        targetGroup: String,
        whitelistKeywords: List<String>,
        maxChannels: Int = 20,
        requireHttps: Boolean = true
    ): List<ParsedChannel> {
        return parseInternal(
            content = content,
            forcedGroup = targetGroup,
            whitelistKeywords = whitelistKeywords,
            maxChannels = maxChannels,
            requireHttps = requireHttps
        )
    }

    private fun parseInternal(
        content: String,
        forcedGroup: String?,
        whitelistKeywords: List<String>?,
        maxChannels: Int,
        requireHttps: Boolean
    ): List<ParsedChannel> {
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
                val matchesWhitelist = whitelistKeywords == null ||
                    whitelistKeywords.any { kw -> rawName.contains(kw, ignoreCase = true) }

                if (rawName.isNotEmpty() && !blocked && matchesWhitelist && (forcedGroup != null || !shouldSkipGroup(rawGroup))) {
                    val cleanName = cleanChannelName(rawName)
                    pendingGroup = forcedGroup ?: normalizeGroupName(rawGroup, cleanName)
                    pendingName = cleanName
                } else {
                    pendingGroup = null
                    pendingName = null
                }
            } else if (!line.startsWith("#")) {
                val group = pendingGroup
                val name = pendingName
                pendingGroup = null
                pendingName = null
                if (group != null && name != null && isCleanUrl(line, requireHttps)) {
                    val key = "$group|${name.lowercase()}"
                    val existing = aggregated[key]
                    if (existing != null) {
                        if (existing.third.size < MAX_URLS_PER_CHANNEL) {
                            existing.third.add(line)
                        }
                    } else if (aggregated.size < maxChannels) {
                        aggregated[key] = Triple(group, name, LinkedHashSet<String>().apply { add(line) })
                    }
                }
            }
        }

        return aggregated.values.map { (group, name, urls) ->
            ParsedChannel(group = group, name = name, urls = urls.toList())
        }
    }

    internal fun shouldSkipGroup(rawGroup: String): Boolean {
        if (rawGroup.isBlank()) return false
        val lower = rawGroup.lowercase()
        return SKIP_GROUP_KEYWORDS.any { lower.contains(it) }
    }

    internal fun normalizeGroupName(rawGroup: String, channelName: String = ""): String {
        if (ANIMATION_KEYWORDS.any { channelName.contains(it) }) {
            return "少儿动画"
        }
        val cleaned = rawGroup
            .replace(Regex("""[^\u4e00-\u9fa5A-Za-z0-9·\s-]"""), "")
            .trim()
        if (cleaned.isEmpty()) return "公开频道"
        return when {
            cleaned.contains("央视") || cleaned.equals("CCTV", ignoreCase = true) -> "央视直连"
            cleaned.contains("卫视") -> "卫视频道"
            cleaned.contains("地方") || cleaned.contains("省") -> "地方频道"
            cleaned.contains("香港") || cleaned.contains("澳门") || cleaned.contains("港澳") || cleaned.contains("台湾") -> "港澳频道"
            cleaned.equals("General", ignoreCase = true) || cleaned.equals("Undefined", ignoreCase = true) || cleaned.equals("Other", ignoreCase = true) -> "公开频道"
            else -> cleaned
        }
    }

    internal fun cleanChannelName(rawName: String): String {
        return rawName
            .replace(Regex("""\s*\[[^\]]*]"""), "")
            .trim()
            .ifEmpty { rawName.trim() }
    }

    internal fun isCleanUrl(url: String, requireHttps: Boolean = false): Boolean {
        val lower = url.lowercase()
        if (requireHttps) {
            if (!lower.startsWith("https://")) return false
        } else {
            if (!lower.startsWith("http://") && !lower.startsWith("https://")) return false
        }
        if (BLOCKED_POLLUTED_PATTERNS.any { lower.contains(it) }) return false
        return true
    }
}
