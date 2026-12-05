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
 * 公开免费 IPTV 直播源仓库（v4.0.11 恢复国内纯净直连源 + 国际精选公开台）。
 *
 * - 国内主源：`IPTV-CN`（中国移动 OTT / 广电直连流，含央视、卫视、少儿动画、地方与港澳，国内秒开）
 *   + `iptv-org` 中国区纯净流（彻底屏蔽 Guovin 广告污染野源）。
 * - 国际精选：`iptv-org/iptv` 官方 HTTPS 广播机构流（国际新闻 / 国际纪实体育 / 国际音乐）。
 */
object IptvSourceRepository {

    private const val TAG = "IptvSourceRepository"
    private const val CACHE_FILE_DOMESTIC = "btelly_clean_domestic_v4.m3u"
    private const val CACHE_FILE_GLOBAL = "btelly_clean_global_v4.m3u"
    private val LEGACY_CACHES = listOf(
        "btelly_public_iptv_cache.m3u",
        "btelly_public_iptv_cache_v2.m3u",
        "btelly_global_iptv_cache_v1.json",
        "btelly_clean_iptv_org_v3.m3u"
    )
    private const val CACHE_TTL_MS = 6L * 60L * 60L * 1000L

    /** 国内纯净直连源（彻底不含 Guovin 广告污染源）。 */
    private val DOMESTIC_CLEAN_SOURCES: List<Pair<String, String>> = listOf(
        "IPTV-CN" to "https://iptv-cn.github.io/IPTV/index.m3u",
        "iptv-org CN" to "https://iptv-org.github.io/iptv/countries/cn.m3u"
    )

    private data class CuratedSource(
        val label: String,
        val targetGroup: String,
        val url: String,
        val keywords: List<String>,
        val maxChannels: Int
    )

    private val CURATED_GLOBAL_SOURCES: List<CuratedSource> = listOf(
        CuratedSource(
            label = "iptv-org News",
            targetGroup = "国际新闻",
            url = "https://iptv-org.github.io/iptv/categories/news.m3u",
            keywords = listOf(
                "NHK World", "Al Jazeera English", "DW English", "France 24 English",
                "Euronews English", "Sky News", "ABC News Live", "Arirang TV",
                "CGTN", "Bloomberg"
            ),
            maxChannels = 18
        ),
        CuratedSource(
            label = "iptv-org Doc",
            targetGroup = "国际纪实体育",
            url = "https://iptv-org.github.io/iptv/categories/documentary.m3u",
            keywords = listOf("CGTN Documentary", "Autentic History", "Love Nature", "WildEarth", "Asharq Documentary"),
            maxChannels = 10
        ),
        CuratedSource(
            label = "iptv-org Science",
            targetGroup = "国际纪实体育",
            url = "https://iptv-org.github.io/iptv/categories/science.m3u",
            keywords = listOf("NASA", "Pluto TV Science"),
            maxChannels = 5
        ),
        CuratedSource(
            label = "iptv-org Sports",
            targetGroup = "国际纪实体育",
            url = "https://iptv-org.github.io/iptv/categories/sports.m3u",
            keywords = listOf("FIFA+", "Red Bull TV"),
            maxChannels = 8
        ),
        CuratedSource(
            label = "iptv-org Music",
            targetGroup = "国际音乐",
            url = "https://iptv-org.github.io/iptv/categories/music.m3u",
            keywords = listOf("Clubbing TV", "Classica", "Deluxe Music", "Vevo", "Trace Urban"),
            maxChannels = 12
        )
    )

    private val GROUP_ORDER = listOf(
        "央视直连",
        "卫视频道",
        "少儿动画",
        "港澳频道",
        "地方频道",
        "国际新闻",
        "国际纪实体育",
        "国际音乐",
        "公开频道"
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
        LEGACY_CACHES.forEach { old -> runCatching { File(context.filesDir, old).delete() } }
        val domestic = loadDomestic(context, forceRefresh)
        val global = loadGlobal(context, forceRefresh)
        return buildLiveGroups(domestic + global)
    }

    private fun loadDomestic(context: Context, forceRefresh: Boolean): List<IptvM3uParser.ParsedChannel> {
        val cacheFile = File(context.filesDir, CACHE_FILE_DOMESTIC)
        val cached = if (!forceRefresh && cacheFile.exists() &&
            System.currentTimeMillis() - cacheFile.lastModified() < CACHE_TTL_MS
        ) {
            runCatching { cacheFile.readText() }.getOrNull().orEmpty()
        } else ""

        val raw = if (cached.isNotBlank()) {
            cached
        } else {
            val sb = StringBuilder()
            for ((name, url) in DOMESTIC_CLEAN_SOURCES) {
                val body = fetchText(url)
                if (!body.isNullOrBlank() && body.contains("#EXTINF", ignoreCase = true)) {
                    AppLog.i(TAG, "国内纯净源 [$name] 拉取成功 (${body.length} 字符)")
                    sb.append('\n').append(body).append('\n')
                }
            }
            val fetched = sb.toString()
            if (fetched.isNotBlank()) {
                runCatching { cacheFile.writeText(fetched) }
                fetched
            } else {
                runCatching { if (cacheFile.exists()) cacheFile.readText() else "" }.getOrDefault("")
            }
        }
        return if (raw.isBlank()) emptyList() else IptvM3uParser.parse(raw, requireHttps = false)
    }

    private fun loadGlobal(context: Context, forceRefresh: Boolean): List<IptvM3uParser.ParsedChannel> {
        val cacheFile = File(context.filesDir, CACHE_FILE_GLOBAL)
        if (!forceRefresh && cacheFile.exists() &&
            System.currentTimeMillis() - cacheFile.lastModified() < CACHE_TTL_MS
        ) {
            val raw = runCatching { cacheFile.readText() }.getOrNull().orEmpty()
            if (raw.isNotBlank()) return IptvM3uParser.parse(raw, requireHttps = true)
        }

        val sb = StringBuilder("#EXTM3U\n")
        val pickedAll = mutableListOf<IptvM3uParser.ParsedChannel>()
        for (src in CURATED_GLOBAL_SOURCES) {
            val body = fetchText(src.url) ?: continue
            val picked = IptvM3uParser.parseCurated(
                content = body,
                targetGroup = src.targetGroup,
                whitelistKeywords = src.keywords,
                maxChannels = src.maxChannels,
                requireHttps = true
            )
            AppLog.i(TAG, "国际精选 [${src.label}] 命中 ${picked.size} 个频道")
            pickedAll.addAll(picked)
            for (ch in picked) {
                for (u in ch.urls) {
                    sb.append("#EXTINF:-1 group-title=\"").append(ch.group).append("\",").append(ch.name).append('\n')
                    sb.append(u).append('\n')
                }
            }
        }
        if (pickedAll.isNotEmpty()) {
            runCatching { cacheFile.writeText(sb.toString()) }
            return pickedAll
        }
        val fb = runCatching { if (cacheFile.exists()) cacheFile.readText() else "" }.getOrDefault("")
        return if (fb.isBlank()) emptyList() else IptvM3uParser.parse(fb, requireHttps = true)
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
                    if (existing.backupUrls.size < 4 && !existing.backupUrls.contains(u)) {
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
            val vods = byGroup[groupName]?.values?.take(60)?.toMutableList() ?: return@mapNotNull null
            if (vods.isEmpty()) return@mapNotNull null
            Live(tag = "iptv_$groupName", name = groupName, vods = vods)
        }
    }
}
