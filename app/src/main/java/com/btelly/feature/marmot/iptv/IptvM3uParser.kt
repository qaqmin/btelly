// B视机（BTelly）— by QAQMin (min09577)
package com.btelly.feature.marmot.iptv

/**
 * 标准 `#EXTM3U` / `#EXTINF` 公开直播源解析器。
 *
 * 自动清洗无效/更新时间元信息行、剔除 `[Geo-blocked]` / `[Not 24/7]` 不可用标记、
 * 提取 `group-title` 与频道名，并将同名频道的多条线路聚合为单一频道条目（最多 6 条备用线路）。
 */
object IptvM3uParser {

    data class ParsedChannel(
        val group: String,
        val name: String,
        val urls: List<String>
    )

    private val GROUP_REGEX = Regex("""group-title="([^"]*)"""")
    private val SKIP_GROUP_KEYWORDS = listOf("更新", "时间", "公告", "说明", "测试", "update", "notice")
    private const val MAX_URLS_PER_CHANNEL = 6

    fun parse(content: String): List<ParsedChannel> {
        return parseInternal(content, forcedGroup = null, whitelistKeywords = null, maxChannels = Int.MAX_VALUE)
    }

    /**
     * 按精选白名单关键词解析 `iptv-org` 等大型全球列表，自动剔除锁区与非 24/7 台并归入指定分组。
     */
    fun parseCurated(
        content: String,
        targetGroup: String,
        whitelistKeywords: List<String>,
        maxChannels: Int = 25
    ): List<ParsedChannel> {
        return parseInternal(content, forcedGroup = targetGroup, whitelistKeywords = whitelistKeywords, maxChannels = maxChannels)
    }

    private fun parseInternal(
        content: String,
        forcedGroup: String?,
        whitelistKeywords: List<String>?,
        maxChannels: Int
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
                    pendingGroup = forcedGroup ?: normalizeGroupName(rawGroup)
                    pendingName = cleanChannelName(rawName)
                } else {
                    pendingGroup = null
                    pendingName = null
                }
            } else if (!line.startsWith("#")) {
                val group = pendingGroup
                val name = pendingName
                pendingGroup = null
                pendingName = null
                if (group != null && name != null && isPlayableUrl(line)) {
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

    internal fun normalizeGroupName(rawGroup: String): String {
        val cleaned = rawGroup
            .replace(Regex("""[^\u4e00-\u9fa5A-Za-z0-9·\s-]"""), "")
            .trim()
        if (cleaned.isEmpty()) return "公开频道"
        return when {
            cleaned.contains("央视") || cleaned.equals("CCTV", ignoreCase = true) -> "央视备用源"
            cleaned.contains("卫视") -> "卫视频道"
            cleaned.contains("地方") || cleaned.contains("省") -> "地方频道"
            cleaned.contains("香港") || cleaned.contains("澳门") || cleaned.contains("港澳") || cleaned.contains("台湾") -> "港澳台频道"
            cleaned.equals("News", ignoreCase = true) || cleaned.contains("新闻") -> "新闻频道"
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

    internal fun isPlayableUrl(url: String): Boolean {
        val lower = url.lowercase()
        if (!lower.startsWith("http://") && !lower.startsWith("https://")) return false
        if (lower.contains("127.0.0.1") || lower.contains("localhost")) return false
        return true
    }
}
