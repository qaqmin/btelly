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
 * 公开免费 IPTV 直播源仓库（开源公益 M3U 订阅 + 本地 6 小时缓存 + 镜像回退）。
 */
object IptvSourceRepository {

    private const val TAG = "IptvSourceRepository"
    private const val CACHE_FILE = "btelly_public_iptv_cache.m3u"
    private const val CACHE_TTL_MS = 6L * 60L * 60L * 1000L

    private val PUBLIC_M3U_SOURCES: List<Pair<String, List<String>>> = listOf(
        "Guovin/iptv-api" to listOf(
            "https://gh-proxy.com/https://raw.githubusercontent.com/Guovin/iptv-api/gd/output/result.m3u",
            "https://raw.githubusercontent.com/Guovin/iptv-api/gd/output/result.m3u"
        ),
        "IPTV-CN" to listOf(
            "https://iptv-cn.github.io/IPTV/index.m3u"
        ),
        "iptv-org" to listOf(
            "https://iptv-org.github.io/iptv/countries/cn.m3u"
        )
    )

    private val GROUP_ORDER = listOf(
        "卫视频道",
        "港澳频道",
        "地方频道",
        "新闻频道",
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
        val cacheFile = File(context.filesDir, CACHE_FILE)
        val rawM3u = if (!forceRefresh && cacheFile.exists() &&
            System.currentTimeMillis() - cacheFile.lastModified() < CACHE_TTL_MS
        ) {
            runCatching { cacheFile.readText() }.getOrNull().orEmpty()
        } else {
            ""
        }

        val effectiveM3u = if (rawM3u.isNotBlank()) {
            rawM3u
        } else {
            val fetched = fetchAllPublicPlaylists()
            if (fetched.isNotBlank()) {
                runCatching { cacheFile.writeText(fetched) }
                fetched
            } else {
                runCatching { if (cacheFile.exists()) cacheFile.readText() else "" }.getOrDefault("")
            }
        }

        if (effectiveM3u.isBlank()) return emptyList()
        return buildLiveGroups(IptvM3uParser.parse(effectiveM3u))
    }

    private fun fetchAllPublicPlaylists(): String {
        val sb = StringBuilder()
        for ((name, urls) in PUBLIC_M3U_SOURCES) {
            var body: String? = null
            for (url in urls) {
                body = fetchText(url)
                if (!body.isNullOrBlank() && body.contains("#EXTINF", ignoreCase = true)) {
                    AppLog.i(TAG, "公开源 [$name] 拉取成功 (${body.length} 字符): $url")
                    break
                }
            }
            if (!body.isNullOrBlank()) {
                sb.append('\n').append(body).append('\n')
            } else {
                AppLog.w(TAG, "公开源 [$name] 暂不可达，已跳过")
            }
        }
        return sb.toString()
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
        val byGroup = LinkedHashMap<String, MutableList<Vod>>()
        for (ch in parsed) {
            if (ch.urls.isEmpty()) continue
            val vod = Vod(name = ch.name, url = ch.urls.first()).apply {
                backupUrls = ch.urls.toMutableList()
                isDirectStream = true
            }
            byGroup.getOrPut(ch.group) { mutableListOf() }.add(vod)
        }

        val orderedGroups = byGroup.keys.sortedWith(compareBy<String> { g ->
            val idx = GROUP_ORDER.indexOf(g)
            if (idx >= 0) idx else GROUP_ORDER.size
        }.thenBy { it })

        return orderedGroups.mapNotNull { groupName ->
            val vods = byGroup[groupName]?.take(80)?.toMutableList() ?: return@mapNotNull null
            if (vods.isEmpty()) return@mapNotNull null
            Live(tag = "iptv_$groupName", name = groupName, vods = vods)
        }
    }
}
