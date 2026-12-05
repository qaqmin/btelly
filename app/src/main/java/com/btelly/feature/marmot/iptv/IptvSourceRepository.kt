// B视机（BTelly）— by QAQMin (min09577)
package com.btelly.feature.marmot.iptv

import android.content.Context
import com.btelly.core.common.log.AppLog
import com.btelly.feature.marmot.domain.MarmotModels.Live
import com.btelly.feature.marmot.domain.MarmotModels.Vod
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * 公开免费 IPTV 直播源仓库（开源公益 M3U 订阅 + iptv-org 全球高人气精选 + 本地 6 小时缓存）。
 */
object IptvSourceRepository {

    private const val TAG = "IptvSourceRepository"
    private const val CACHE_FILE_DOMESTIC = "btelly_public_iptv_cache_v2.m3u"
    private const val CACHE_FILE_GLOBAL = "btelly_global_iptv_cache_v1.json"
    private const val CACHE_TTL_MS = 6L * 60L * 60L * 1000L

    private val DOMESTIC_M3U_SOURCES: List<Pair<String, List<String>>> = listOf(
        "Guovin/iptv-api" to listOf(
            "https://gh-proxy.com/https://raw.githubusercontent.com/Guovin/iptv-api/gd/output/result.m3u",
            "https://raw.githubusercontent.com/Guovin/iptv-api/gd/output/result.m3u"
        ),
        "IPTV-CN" to listOf(
            "https://iptv-cn.github.io/IPTV/index.m3u"
        ),
        "iptv-org CN" to listOf(
            "https://iptv-org.github.io/iptv/countries/cn.m3u"
        )
    )

    private data class CuratedSource(
        val label: String,
        val targetGroup: String,
        val url: String,
        val keywords: List<String>,
        val maxChannels: Int
    )

    /** iptv-org 精选全球无锁区 24/7 高人气公开频道配置。 */
    private val CURATED_GLOBAL_SOURCES: List<CuratedSource> = listOf(
        CuratedSource(
            label = "iptv-org News",
            targetGroup = "国际新闻",
            url = "https://iptv-org.github.io/iptv/categories/news.m3u",
            keywords = listOf(
                "NHK World", "Al Jazeera English", "DW English", "France 24 English",
                "Euronews English", "Sky News", "ABC News Live", "CNA International",
                "Arirang TV", "CGTN", "Bloomberg"
            ),
            maxChannels = 20
        ),
        CuratedSource(
            label = "iptv-org Doc",
            targetGroup = "国际纪实体育",
            url = "https://iptv-org.github.io/iptv/categories/documentary.m3u",
            keywords = listOf("CGTN Documentary", "Autentic History", "Love Nature", "BBC Earth", "WildEarth", "Asharq Documentary"),
            maxChannels = 10
        ),
        CuratedSource(
            label = "iptv-org Science",
            targetGroup = "国际纪实体育",
            url = "https://iptv-org.github.io/iptv/categories/science.m3u",
            keywords = listOf("NASA", "Pluto TV Science", "Discovery Science"),
            maxChannels = 6
        ),
        CuratedSource(
            label = "iptv-org Sports",
            targetGroup = "国际纪实体育",
            url = "https://iptv-org.github.io/iptv/categories/sports.m3u",
            keywords = listOf("FIFA+", "Red Bull TV", "Trace Sport"),
            maxChannels = 8
        ),
        CuratedSource(
            label = "iptv-org Music",
            targetGroup = "国际音乐",
            url = "https://iptv-org.github.io/iptv/categories/music.m3u",
            keywords = listOf("Clubbing TV", "Classica", "Deluxe Music", "BRIDGE Rock", "Vevo", "Trace Urban"),
            maxChannels = 14
        ),
        CuratedSource(
            label = "iptv-org HK",
            targetGroup = "港澳台频道",
            url = "https://iptv-org.github.io/iptv/countries/hk.m3u",
            keywords = listOf("Phoenix", "ViuTV", "RTHK", "HOY", "TVB"),
            maxChannels = 10
        ),
        CuratedSource(
            label = "iptv-org TW",
            targetGroup = "港澳台频道",
            url = "https://iptv-org.github.io/iptv/countries/tw.m3u",
            keywords = listOf("PTS", "TTV", "EBC", "TVBS", "FTV", "CTI"),
            maxChannels = 10
        )
    )

    private val GROUP_ORDER = listOf(
        "卫视频道",
        "港澳台频道",
        "地方频道",
        "国际新闻",
        "国际纪实体育",
        "国际音乐",
        "公开频道",
        "央视备用源"
    )

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    fun loadPublicGroups(context: Context, forceRefresh: Boolean = false): List<Live> {
        val domesticChannels = loadDomesticChannels(context, forceRefresh)
        val globalChannels = loadCuratedGlobalChannels(context, forceRefresh)
        return buildLiveGroups(domesticChannels + globalChannels)
    }

    private fun loadDomesticChannels(context: Context, forceRefresh: Boolean): List<IptvM3uParser.ParsedChannel> {
        val cacheFile = File(context.filesDir, CACHE_FILE_DOMESTIC)
        val cached = if (!forceRefresh && cacheFile.exists() &&
            System.currentTimeMillis() - cacheFile.lastModified() < CACHE_TTL_MS
        ) {
            runCatching { cacheFile.readText() }.getOrNull().orEmpty()
        } else ""

        val effective = if (cached.isNotBlank()) {
            cached
        } else {
            val sb = StringBuilder()
            for ((name, urls) in DOMESTIC_M3U_SOURCES) {
                var body: String? = null
                for (url in urls) {
                    body = fetchText(url)
                    if (!body.isNullOrBlank() && body.contains("#EXTINF", ignoreCase = true)) {
                        AppLog.i(TAG, "国内公开源 [$name] 拉取成功 (${body.length} 字符)")
                        break
                    }
                }
                if (!body.isNullOrBlank()) sb.append('\n').append(body).append('\n')
            }
            val res = sb.toString()
            if (res.isNotBlank()) {
                runCatching { cacheFile.writeText(res) }
                res
            } else {
                runCatching { if (cacheFile.exists()) cacheFile.readText() else "" }.getOrDefault("")
            }
        }
        return if (effective.isBlank()) emptyList() else IptvM3uParser.parse(effective)
    }

    private fun loadCuratedGlobalChannels(context: Context, forceRefresh: Boolean): List<IptvM3uParser.ParsedChannel> {
        val cacheFile = File(context.filesDir, CACHE_FILE_GLOBAL)
        if (!forceRefresh && cacheFile.exists() &&
            System.currentTimeMillis() - cacheFile.lastModified() < CACHE_TTL_MS
        ) {
            val raw = runCatching { cacheFile.readText() }.getOrNull().orEmpty()
            if (raw.isNotBlank()) {
                return IptvM3uParser.parse(raw)
            }
        }

        val curatedM3u = StringBuilder("#EXTM3U\n")
        val allCurated = mutableListOf<IptvM3uParser.ParsedChannel>()
        for (src in CURATED_GLOBAL_SOURCES) {
            val body = fetchText(src.url) ?: continue
            val picked = IptvM3uParser.parseCurated(
                content = body,
                targetGroup = src.targetGroup,
                whitelistKeywords = src.keywords,
                maxChannels = src.maxChannels
            )
            AppLog.i(TAG, "全球精选 [${src.label}] 命中 ${picked.size} 个无锁区频道")
            allCurated.addAll(picked)
            for (ch in picked) {
                for (u in ch.urls) {
                    curatedM3u.append("#EXTINF:-1 group-title=\"").append(ch.group).append("\",").append(ch.name).append('\n')
                    curatedM3u.append(u).append('\n')
                }
            }
        }

        if (allCurated.isNotEmpty()) {
            runCatching { cacheFile.writeText(curatedM3u.toString()) }
            return allCurated
        }
        val fallback = runCatching { if (cacheFile.exists()) cacheFile.readText() else "" }.getOrDefault("")
        return if (fallback.isBlank()) emptyList() else IptvM3uParser.parse(fallback)
    }

    private fun fetchText(url: String): String? {
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                resp.body?.string()
            }
        }.getOrNull()
    }

    internal fun buildLiveGroups(parsed: List<IptvM3uParser.ParsedChannel>): List<Live> {
        if (parsed.isEmpty()) return emptyList()
        val byGroup = LinkedHashMap<String, LinkedHashMap<String, Vod>>()
        for (ch in parsed) {
            if (ch.urls.isEmpty()) continue
            val groupMap = byGroup.getOrPut(ch.group) { LinkedHashMap() }
            val key = ch.name.lowercase()
            val existing = groupMap[key]
            if (existing != null) {
                for (u in ch.urls) {
                    if (existing.backupUrls.size < 6 && !existing.backupUrls.contains(u)) {
                        existing.backupUrls.add(u)
                    }
                }
            } else {
                groupMap[key] = Vod(name = ch.name, url = ch.urls.first()).apply {
                    backupUrls = ch.urls.toMutableList()
                    isDirectStream = true
                }
            }
        }

        val orderedGroups = byGroup.keys.sortedWith(compareBy<String> { g ->
            val idx = GROUP_ORDER.indexOf(g)
            if (idx >= 0) idx else GROUP_ORDER.size
        }.thenBy { it })

        return orderedGroups.mapNotNull { groupName ->
            val vods = byGroup[groupName]?.values?.take(80)?.toMutableList() ?: return@mapNotNull null
            if (vods.isEmpty()) return@mapNotNull null
            Live(tag = "iptv_$groupName", name = groupName, vods = vods)
        }
    }
}
