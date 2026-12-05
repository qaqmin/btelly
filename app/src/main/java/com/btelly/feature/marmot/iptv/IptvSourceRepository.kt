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
 * 纯净公开 IPTV 直播源仓库（仅收录 `iptv-org/iptv` 官方 HTTPS 广播机构流）。
 *
 * v4.0.10 彻底移除易遭广告/菠菜污染的第三方裸 IP 聚合源（Guovin / IPTV-CN），
 * 并自动清理历史污染缓存；所有入选频道必须通过纯域名 HTTPS 官方流校验。
 */
object IptvSourceRepository {

    private const val TAG = "IptvSourceRepository"
    private const val CACHE_FILE_CLEAN = "btelly_clean_iptv_org_v3.m3u"
    private val LEGACY_POLLUTED_CACHES = listOf(
        "btelly_public_iptv_cache.m3u",
        "btelly_public_iptv_cache_v2.m3u",
        "btelly_global_iptv_cache_v1.json"
    )
    private const val CACHE_TTL_MS = 6L * 60L * 60L * 1000L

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
        "国际新闻",
        "国际纪实体育",
        "国际音乐"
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
        // 清理历史可能含污染源的缓存文件
        LEGACY_POLLUTED_CACHES.forEach { oldName ->
            runCatching { File(context.filesDir, oldName).delete() }
        }

        val cacheFile = File(context.filesDir, CACHE_FILE_CLEAN)
        if (!forceRefresh && cacheFile.exists() &&
            System.currentTimeMillis() - cacheFile.lastModified() < CACHE_TTL_MS
        ) {
            val raw = runCatching { cacheFile.readText() }.getOrNull().orEmpty()
            if (raw.isNotBlank()) {
                return buildLiveGroups(IptvM3uParser.parse(raw))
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
            AppLog.i(TAG, "纯净全球源 [${src.label}] 命中 ${picked.size} 个官方 HTTPS 频道")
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
            return buildLiveGroups(allCurated)
        }
        val fallback = runCatching { if (cacheFile.exists()) cacheFile.readText() else "" }.getOrDefault("")
        return if (fallback.isBlank()) emptyList() else buildLiveGroups(IptvM3uParser.parse(fallback))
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
            val vods = byGroup[groupName]?.values?.take(40)?.toMutableList() ?: return@mapNotNull null
            if (vods.isEmpty()) return@mapNotNull null
            Live(tag = "iptv_$groupName", name = groupName, vods = vods)
        }
    }
}
