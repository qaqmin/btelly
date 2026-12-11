// B视机（BTelly）— by QAQMin (min09577)
package com.btelly.feature.marmot.iptv

import android.content.Context
import com.google.gson.reflect.TypeToken
import com.btelly.core.common.json.GsonHolder
import com.btelly.core.common.log.AppLog
import com.btelly.feature.marmot.domain.MarmotModels.Live
import com.btelly.feature.marmot.domain.MarmotModels.Vod
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * 电视频道源仓库（v4.0.13：支持自定义 M3U 订阅 + 内置精选高稳纯 IPv4 源与动画/电影轮播）。
 */
object IptvSourceRepository {

    private const val TAG = "IptvSourceRepository"
    private const val PREF_NAME = "btelly_channel_source"
    private const val KEY_CUSTOM_M3U_URL = "custom_m3u_url"
    private const val KEY_SAVED_SOURCES_JSON = "saved_m3u_sources_json"
    private const val LOCAL_UPLOADED_SENTINEL = "local://uploaded.m3u"

    private const val CACHE_FILE_DEFAULT = "btelly_v422_default.m3u"
    private const val CACHE_FILE_CUSTOM = "btelly_v422_custom.m3u"
    private val LEGACY_CACHES = listOf(
        "btelly_public_iptv_cache.m3u",
        "btelly_public_iptv_cache_v2.m3u",
        "btelly_global_iptv_cache_v1.json",
        "btelly_clean_iptv_org_v3.m3u",
        "btelly_clean_domestic_v4.m3u",
        "btelly_clean_global_v4.m3u",
        "btelly_v412_domestic.m3u",
        "btelly_v412_global.m3u",
        "btelly_v413_default.m3u",
        "btelly_v413_custom.m3u",
        "btelly_v414_default.m3u",
        "btelly_v414_custom.m3u",
        "btelly_v419_default.m3u",
        "btelly_v419_custom.m3u",
        "btelly_v420_default.m3u",
        "btelly_v420_custom.m3u",
        "btelly_v421_default.m3u",
        "btelly_v421_custom.m3u"
    )
    private const val CACHE_TTL_MS = 6L * 60L * 60L * 1000L

    /** 内置精选高稳纯 IPv4 源（不含易失效海外源，Guovin 仅提取动画/电影/剧场轮播分组）。 */
    private data class BuiltinSource(
        val name: String,
        val urls: List<String>,
        val onlyGroups: Set<String>? = null
    )

    private val BUILTIN_SOURCES: List<BuiltinSource> = listOf(
        BuiltinSource(
            name = "动画/电影/剧场轮播",
            urls = listOf(
                "https://ghfast.top/https://raw.githubusercontent.com/Guovin/iptv-api/gd/output/result.m3u",
                "https://gh-proxy.com/https://raw.githubusercontent.com/Guovin/iptv-api/gd/output/result.m3u",
                "https://raw.githubusercontent.com/Guovin/iptv-api/gd/output/result.m3u"
            ),
            onlyGroups = setOf("动画轮播", "电影轮播", "经典剧场")
        ),
        BuiltinSource(
            name = "纯 IPv4 精选源 (suxuang)",
            urls = listOf(
                "https://ghfast.top/https://raw.githubusercontent.com/suxuang/myIPTV/main/ipv4.m3u",
                "https://gh-proxy.com/https://raw.githubusercontent.com/suxuang/myIPTV/main/ipv4.m3u",
                "https://raw.githubusercontent.com/suxuang/myIPTV/main/ipv4.m3u"
            ),
            onlyGroups = null
        ),
        BuiltinSource(
            name = "日更聚合源 (HerbertHe)",
            urls = listOf(
                "https://m3u.ibert.me/y_g.m3u"
            ),
            onlyGroups = setOf("虎牙轮播", "虎牙赛事", "电影轮播", "卫视频道", "体育频道", "4K 频道")
        )
    )

    private val GROUP_ORDER = listOf(
        "虎牙轮播",
        "虎牙赛事",
        "动画轮播",
        "电影轮播",
        "经典剧场",
        "4K 频道",
        "卫视频道",
        "综合台",
        "体育频道",
        "港澳台",
        "地方台",
        "综合频道"
    )

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }


    data class SavedM3uSource(
        val name: String = "",
        val url: String = ""
    )

    fun listSavedSources(context: Context): List<SavedM3uSource> {
        val raw = context.applicationContext
            .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_SAVED_SOURCES_JSON, "")
            .orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val type = object : TypeToken<List<SavedM3uSource>>() {}.type
            GsonHolder.DEFAULT.fromJson<List<SavedM3uSource>>(raw, type).orEmpty()
        }.getOrDefault(emptyList())
    }

    fun addOrUpdateSavedSource(context: Context, name: String, url: String) {
        val cleanUrl = url.trim()
        if (cleanUrl.isEmpty()) return
        val cleanName = name.trim().ifEmpty { cleanUrl.substringAfterLast('/').ifBlank { "自定义源" }.take(24) }
        val current = listSavedSources(context).filterNot { it.url.equals(cleanUrl, ignoreCase = true) }.toMutableList()
        current.add(0, SavedM3uSource(cleanName, cleanUrl))
        val trimmed = current.take(12)
        context.applicationContext
            .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SAVED_SOURCES_JSON, GsonHolder.DEFAULT.toJson(trimmed))
            .apply()
    }

    fun removeSavedSource(context: Context, url: String) {
        val remaining = listSavedSources(context).filterNot { it.url.equals(url.trim(), ignoreCase = true) }
        context.applicationContext
            .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SAVED_SOURCES_JSON, GsonHolder.DEFAULT.toJson(remaining))
            .apply()
    }

    fun getCustomM3uUrl(context: Context): String {
        return context.applicationContext
            .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_CUSTOM_M3U_URL, "")
            .orEmpty()
            .trim()
    }

    fun setCustomM3uUrl(context: Context, url: String) {
        val cleaned = url.trim()
        context.applicationContext
            .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CUSTOM_M3U_URL, cleaned)
            .apply()
        if (cleaned.startsWith("http://", true) || cleaned.startsWith("https://", true)) {
            addOrUpdateSavedSource(context, "", cleaned)
        }
        clearCache(context)
    }

    fun saveUploadedM3uContent(context: Context, rawM3u: String) {
        val cleaned = rawM3u.trim()
        if (cleaned.isEmpty()) return
        context.applicationContext
            .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CUSTOM_M3U_URL, LOCAL_UPLOADED_SENTINEL)
            .apply()
        runCatching { File(context.filesDir, CACHE_FILE_CUSTOM).writeText(cleaned) }
    }

    fun clearCache(context: Context) {
        runCatching { File(context.filesDir, CACHE_FILE_DEFAULT).delete() }
        runCatching { File(context.filesDir, CACHE_FILE_CUSTOM).delete() }
    }

    fun formatSettingSummary(context: Context): String {
        val custom = getCustomM3uUrl(context)
        return if (custom.isBlank()) "默认精选源" else "自定义订阅"
    }

    fun loadPublicGroups(context: Context, forceRefresh: Boolean = false): List<Live> {
        LEGACY_CACHES.forEach { old -> runCatching { File(context.filesDir, old).delete() } }

        val customUrl = getCustomM3uUrl(context)
        val rawGroups = if (customUrl.isNotBlank()) {
            loadCustomSubscription(context, customUrl, forceRefresh)
        } else {
            loadDefaultCurated(context, forceRefresh)
        }
        val deadHosts = ChannelHealthFilter.loadCachedDeadHosts(context)
        val deadUrls = ChannelHealthFilter.loadCachedDeadUrls(context)
        val allowIpv6 = ChannelHealthFilter.hasGlobalIpv6()
        return ChannelHealthFilter.applyFilter(rawGroups, deadHosts, allowIpv6, deadUrls).first
    }

    private fun loadCustomSubscription(context: Context, customUrl: String, forceRefresh: Boolean): List<Live> {
        val cacheFile = File(context.filesDir, CACHE_FILE_CUSTOM)
        if (customUrl == LOCAL_UPLOADED_SENTINEL) {
            val localRaw = runCatching { if (cacheFile.exists()) cacheFile.readText() else "" }.getOrDefault("")
            return if (localRaw.isBlank()) emptyList() else buildLiveGroups(IptvM3uParser.parse(localRaw))
        }
        val cached = if (!forceRefresh && cacheFile.exists() &&
            System.currentTimeMillis() - cacheFile.lastModified() < CACHE_TTL_MS
        ) {
            runCatching { cacheFile.readText() }.getOrNull().orEmpty()
        } else ""

        val raw = if (cached.isNotBlank()) {
            cached
        } else {
            val fetched = fetchText(customUrl).orEmpty()
            if (fetched.contains("#EXTINF", ignoreCase = true)) {
                AppLog.i(TAG, "自定义 M3U 订阅拉取成功 (${fetched.length} 字符): $customUrl")
                runCatching { cacheFile.writeText(fetched) }
                fetched
            } else {
                AppLog.w(TAG, "自定义 M3U 订阅暂不可用，回退旧缓存: $customUrl")
                runCatching { if (cacheFile.exists()) cacheFile.readText() else "" }.getOrDefault("")
            }
        }
        return if (raw.isBlank()) emptyList() else buildLiveGroups(IptvM3uParser.parse(raw))
    }

    private fun loadDefaultCurated(context: Context, forceRefresh: Boolean): List<Live> {
        val cacheFile = File(context.filesDir, CACHE_FILE_DEFAULT)
        if (!forceRefresh && cacheFile.exists() &&
            System.currentTimeMillis() - cacheFile.lastModified() < CACHE_TTL_MS
        ) {
            val raw = runCatching { cacheFile.readText() }.getOrNull().orEmpty()
            if (raw.isNotBlank()) {
                return buildLiveGroups(IptvM3uParser.parse(raw))
            }
        }

        val sb = StringBuilder("#EXTM3U\n")
        val allParsed = mutableListOf<IptvM3uParser.ParsedChannel>()
        for (src in BUILTIN_SOURCES) {
            var body: String? = null
            for (u in src.urls) {
                body = fetchText(u)
                if (!body.isNullOrBlank() && body.contains("#EXTINF", ignoreCase = true)) {
                    AppLog.i(TAG, "内置源 [${src.name}] 拉取成功 (${body.length} 字符)")
                    break
                }
            }
            if (!body.isNullOrBlank()) {
                val parsed = IptvM3uParser.parse(body, onlyGroups = src.onlyGroups)
                allParsed.addAll(parsed)
                for (ch in parsed) {
                    for (url in ch.urls) {
                        val ua = ch.urlUserAgents[url]
                        val ref = ch.urlReferers[url]
                        sb.append("#EXTINF:-1 ")
                        if (!ua.isNullOrBlank()) {
                            sb.append("http-user-agent=\"").append(ua).append("\" ")
                        }
                        if (!ref.isNullOrBlank()) {
                            sb.append("http-referer=\"").append(ref).append("\" ")
                        }
                        sb.append("group-title=\"").append(ch.group).append("\",").append(ch.name).append('\n')
                        sb.append(url).append('\n')
                    }
                }
            }
        }

        if (allParsed.isNotEmpty()) {
            runCatching { cacheFile.writeText(sb.toString()) }
            return buildLiveGroups(allParsed)
        }
        val fb = runCatching { if (cacheFile.exists()) cacheFile.readText() else "" }.getOrDefault("")
        return if (fb.isBlank()) emptyList() else buildLiveGroups(IptvM3uParser.parse(fb))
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
                existing.urlUserAgents.putAll(ch.urlUserAgents)
                existing.urlReferers.putAll(ch.urlReferers)
            } else {
                groupMap[key] = Vod(name = ch.name, url = ch.urls.first()).apply {
                    backupUrls = ch.urls.toMutableList()
                    isDirectStream = true
                    urlUserAgents.putAll(ch.urlUserAgents)
                    urlReferers.putAll(ch.urlReferers)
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
