// B视机（BTelly）— by QAQMin (min09577)
package com.btelly.feature.marmot.iptv

/**
 * 标准 `#EXTM3U` / `#EXTINF` 公开直播源解析器（纯净反污染版）。
 *
 * 严格过滤裸 IP 抓取源、PHP 代理劫持源、广告污染域名以及 `[Geo-blocked]` / `[Not 24/7]` 频道，
 * 仅保留官方广播机构 CDN 提供的纯净 HTTPS 公开流。
 */
object IptvM3uParser {

    data class ParsedChannel(
        val group: String,
        val name: String,
        val urls: List<String>
    )

    private val GROUP_REGEX = Regex("""group-title="([^"]*)"""")
    private val RAW_IP_HOST_REGEX = Regex("""^https?://(?:\d{1,3}\.){3}\d{1,3}(?:[:/]|$)""")
    private val SKIP_GROUP_KEYWORDS = listOf("更新", "时间", "公告", "说明", "测试", "update", "notice")
    private val BLOCKED_URL_PATTERNS = listOf(
        "127.0.0.1",
        "localhost",
        ".php?",
        "jdshipin.com",
        "freem3u.xyz",
        "bkpcp.top",
        "cqshushu.com",
        "tvbus.cc",
        "gslb/zbdq",
        "gslb/dsdq"
    )
    private const val MAX_URLS_PER_CHANNEL = 4

    fun parse(content: String): List<ParsedChannel> {
        return parseInternal(content, forcedGroup = null, whitelistKeywords = null, maxChannels = Int.MAX_VALUE)
    }

    fun parseCurated(
        content: String,
        targetGroup: String,
        whitelistKeywords: List<String>,
        maxChannels: Int = 20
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
                if (group != null && name != null && isCleanOfficialUrl(line)) {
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
        if (cleaned.isEmpty()) return "国际公开"
        return cleaned
    }

    internal fun cleanChannelName(rawName: String): String {
        return rawName
            .replace(Regex("""\s*\[[^\]]*]"""), "")
            .trim()
            .ifEmpty { rawName.trim() }
    }

    /**
     * 纯净 URL 校验：仅允许标准域名 HTTPS 流（剔除全部裸 IP 与第三方 PHP 广告劫持代理）。
     */
    internal fun isCleanOfficialUrl(url: String): Boolean {
        val lower = url.lowercase()
        if (!lower.startsWith("https://")) return false
        if (RAW_IP_HOST_REGEX.containsMatchIn(lower)) return false
        if (BLOCKED_URL_PATTERNS.any { lower.contains(it) }) return false
        return true
    }
}
