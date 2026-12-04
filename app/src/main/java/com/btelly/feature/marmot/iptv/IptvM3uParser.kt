// B视机（BTelly）— by QAQMin (min09577)
package com.btelly.feature.marmot.iptv

/**
 * 标准 `#EXTM3U` / `#EXTINF` 公开直播源解析器。
 *
 * 自动清洗无效/更新时间元信息行、提取 `group-title` 与频道名，并将同名频道的多条线路
 * 聚合为单一频道条目（最多保留 6 条备用线路），供原生 ExoPlayer 故障自动切换。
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
        if (content.isBlank()) return emptyList()
        val lines = content.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        val aggregated = LinkedHashMap<String, Triple<String, String, LinkedHashSet<String>>>()

        var pendingGroup: String? = null
        var pendingName: String? = null

        for (line in lines) {
            if (line.startsWith("#EXTINF", ignoreCase = true)) {
                val rawGroup = GROUP_REGEX.find(line)?.groupValues?.getOrNull(1)?.trim().orEmpty()
                val rawName = line.substringAfterLast(',', "").trim()
                if (rawName.isNotEmpty() && !shouldSkipGroup(rawGroup)) {
                    pendingGroup = normalizeGroupName(rawGroup)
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
                    val entry = aggregated.getOrPut(key) { Triple(group, name, LinkedHashSet()) }
                    if (entry.third.size < MAX_URLS_PER_CHANNEL) {
                        entry.third.add(line)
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
            cleaned.contains("香港") || cleaned.contains("澳门") || cleaned.contains("港澳") -> "港澳频道"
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
