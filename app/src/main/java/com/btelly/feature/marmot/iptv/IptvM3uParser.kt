// B视机（BTelly）— by QAQMin (min09577)
package com.btelly.feature.marmot.iptv

/**
 * 标准 `#EXTM3U` / `#EXTINF` 电视频道源解析器（v4.0.21）。
 *
 * - 自动识别并将直连最稳的 **虎牙（Huya）一起看/轮播与游戏赛事源** 归类置顶（「虎牙轮播」「虎牙赛事」）；
 * - 解析单线路 `http-user-agent` 与 `http-referer` 请求头（兼容 `#EXTINF` 属性与 `#EXTVLCOPT` 指令）；
 * - IPv4 线路优先排在 IPv6 之前，官方高稳直连 CDN 与带专用 UA 线路优先，精准屏蔽已知循环广告劫持与失效节点；
 * - 过滤失效率极高的「港澳代理」「国际频道」杂项。
 */
object IptvM3uParser {

    data class ParsedChannel(
        val group: String,
        val name: String,
        val urls: List<String>,
        val urlUserAgents: Map<String, String> = emptyMap(),
        val urlReferers: Map<String, String> = emptyMap()
    )

    private val GROUP_REGEX = Regex("""group-title="([^"]*)"""")
    private val USER_AGENT_REGEX = Regex("""http-user-agent="([^"]*)"""", RegexOption.IGNORE_CASE)
    private val REFERER_REGEX = Regex("""http-referer="([^"]*)"""", RegexOption.IGNORE_CASE)
    private val IPV6_HOST_REGEX = Regex("""^https?://\[[0-9a-fA-F:]+\]""")
    private val SKIP_GROUP_KEYWORDS = listOf("更新", "时间", "公告", "说明", "测试", "update", "notice", "港澳代理", "国际频道", "春晚")

    private val PREFERRED_DIRECT_CDN_HOSTS = listOf(
        "cztv.com",
        "bestv.cn",
        "miguvideo.com",
        "chinamobile.com"
    )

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
        "198.204.228.",
        "148.135.93.213",
        "iptv.huuc.edu.cn",
        "175.8.28.207",
        "t.061899.xyz",
        // v4.0.22 实机网络探测确认 100% 不可达 / SSL 损坏 / 403 / 404 / 410 / 500 失效节点
        "zby.130519.xyz",
        "vip.lqcc.xyz",
        "112.27.235.94:8000",
        "111.22.153.159:35455",
        "cdn.ttvb.eu.org",
        "1.94.31.214",
        "php.jdshipin.com",
        "www.lizhinas.top",
        "livestream-bt.nmtv.cn",
        "nn.7x9d.cn",
        "tvbox6.icu",
        "live4play.uk",
        "112.46.105.20:8009",
        "www.goodiptv.club",
        "wouu.net:9977",
        "stream1.freetv.fun",
        "cdn6.163189.xyz",
        "cdn8.163189.xyz",
        "cdn9.163189.xyz",
        "www.cdnstv.com",
        "p.ytelc.com",
        "bp-livetytv.bestv.cn",
        "litv.zapi.us.kg",
        "hls.gstv.com.cn",
        "stream.appwuhan.com",
        "hls.ningxiahuangheyun.com",
        "119.32.12.17:2901",
        "liveflash.sxrtv.com",
        "rrs01.hw.gmcc.net",
        "ali.hlspull.yximgs.com",
        "61.221.215.25:8800",
        "live.metshop.top/bilibili/"
    )
    private const val MAX_URLS_PER_CHANNEL = 6

    fun parse(content: String, onlyGroups: Set<String>? = null): List<ParsedChannel> {
        if (content.isBlank()) return emptyList()
        val lines = content.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        val aggregated = LinkedHashMap<String, Triple<String, String, LinkedHashSet<String>>>()
        val uaByChannelKey = HashMap<String, LinkedHashMap<String, String>>()
        val refByChannelKey = HashMap<String, LinkedHashMap<String, String>>()

        var pendingRawGroup: String? = null
        var pendingName: String? = null
        var pendingUserAgent: String? = null
        var pendingReferer: String? = null

        for (line in lines) {
            if (line.startsWith("#EXTINF", ignoreCase = true)) {
                val rawGroup = GROUP_REGEX.find(line)?.groupValues?.getOrNull(1)?.trim().orEmpty()
                val rawName = line.substringAfterLast(',', "").trim()
                val blocked = rawName.contains("[Geo-blocked]", ignoreCase = true) ||
                    rawName.contains("[Not 24/7]", ignoreCase = true)

                if (rawName.isNotEmpty() && !blocked && !shouldSkipGroup(rawGroup)) {
                    pendingRawGroup = rawGroup
                    pendingName = cleanChannelName(rawName)
                    pendingUserAgent = USER_AGENT_REGEX.find(line)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() }
                    pendingReferer = REFERER_REGEX.find(line)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() }
                } else {
                    pendingRawGroup = null
                    pendingName = null
                    pendingUserAgent = null
                    pendingReferer = null
                }
            } else if (line.startsWith("#EXTVLCOPT:http-user-agent=", ignoreCase = true)) {
                val optUa = line.substringAfter('=').trim()
                if (optUa.isNotEmpty()) pendingUserAgent = optUa
            } else if (line.startsWith("#EXTVLCOPT:http-referer=", ignoreCase = true)) {
                val optRef = line.substringAfter('=').trim()
                if (optRef.isNotEmpty()) pendingReferer = optRef
            } else if (!line.startsWith("#")) {
                val rawGroup = pendingRawGroup
                val name = pendingName
                val ua = pendingUserAgent
                val ref = pendingReferer
                pendingRawGroup = null
                pendingName = null
                pendingUserAgent = null
                pendingReferer = null
                if (rawGroup != null && name != null && isCleanUrl(line)) {
                    val normGroup = normalizeGroupName(rawGroup, name, line)
                    if (onlyGroups == null || normGroup in onlyGroups) {
                        val key = "$normGroup|${name.lowercase()}"
                        val entry = aggregated.getOrPut(key) { Triple(normGroup, name, LinkedHashSet()) }
                        if (entry.third.size < MAX_URLS_PER_CHANNEL * 2) {
                            entry.third.add(line)
                            if (!ua.isNullOrBlank()) {
                                uaByChannelKey.getOrPut(key) { LinkedHashMap() }[line] = ua
                            }
                            if (!ref.isNullOrBlank()) {
                                refByChannelKey.getOrPut(key) { LinkedHashMap() }[line] = ref
                            }
                        }
                    }
                }
            }
        }

        return aggregated.entries.map { (key, triple) ->
            val (group, name, urls) = triple
            val uaMap = uaByChannelKey[key].orEmpty()
            val refMap = refByChannelKey[key].orEmpty()
            val sorted = urls.sortedWith(
                compareBy<String> { if (isIpv6Url(it)) 1 else 0 }
                    .thenBy { if (it.lowercase().contains("/huya/")) 0 else 1 }
                    .thenBy { if (isPreferredDirectCdn(it)) 0 else 1 }
                    .thenBy { if (uaMap.containsKey(it)) 0 else 1 }
            ).take(MAX_URLS_PER_CHANNEL)
            val keptUas = sorted.mapNotNull { u -> uaMap[u]?.let { u to it } }.toMap()
            val keptRefs = sorted.mapNotNull { u -> refMap[u]?.let { u to it } }.toMap()
            ParsedChannel(
                group = group,
                name = name,
                urls = sorted,
                urlUserAgents = keptUas,
                urlReferers = keptRefs
            )
        }
    }

    internal fun isIpv6Url(url: String): Boolean = IPV6_HOST_REGEX.containsMatchIn(url)

    internal fun isPreferredDirectCdn(url: String): Boolean {
        val lower = url.lowercase()
        return PREFERRED_DIRECT_CDN_HOSTS.any { lower.contains(it) }
    }

    internal fun shouldSkipGroup(rawGroup: String): Boolean {
        if (rawGroup.isBlank()) return false
        val lower = rawGroup.lowercase()
        return SKIP_GROUP_KEYWORDS.any { lower.contains(it) }
    }

    internal fun normalizeGroupName(rawGroup: String, channelName: String = "", url: String = ""): String {
        val lowerUrl = url.lowercase()
        val isHuya = lowerUrl.contains("/huya/") || channelName.contains("虎牙")
        val isDouyu = lowerUrl.contains("/douyu/") || channelName.contains("斗鱼")
        if (isHuya || isDouyu) {
            return if (rawGroup.contains("游戏") || rawGroup.contains("赛事") ||
                channelName.contains("英雄联盟") || channelName.contains("王者") ||
                channelName.contains("CS") || channelName.contains("DOTA", ignoreCase = true)
            ) {
                "虎牙赛事"
            } else {
                "虎牙轮播"
            }
        }

        val cleaned = rawGroup
            .replace(Regex("""[^\u4e00-\u9fa5A-Za-z0-9·\s-]"""), "")
            .trim()
        if (cleaned.isEmpty()) return "综合频道"
        return when {
            cleaned.contains("动画") || cleaned.contains("少儿") || cleaned.contains("卡通") -> "动画轮播"
            cleaned.contains("电影") || cleaned.contains("影视") -> "电影轮播"
            cleaned.contains("剧场") || cleaned.contains("电视剧") -> "经典剧场"
            cleaned.contains("4K", ignoreCase = true) -> "4K 频道"
            cleaned.contains("体育") || cleaned.contains("赛事") -> "体育频道"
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
        // 虎牙房间号走官方 WUP 长连接直连解析，不依赖原 M3U 中转域名是否存活
        if (lower.contains("/huya/")) return true
        if (BLOCKED_AD_HIJACK_PATTERNS.any { lower.contains(it) }) return false
        return true
    }
}
