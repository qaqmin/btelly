// B视机（BTelly）— by QAQMin (min09577)
package com.btelly.feature.marmot.iptv

import android.content.Context
import com.btelly.core.common.log.AppLog
import com.btelly.feature.marmot.domain.MarmotModels.Live
import com.btelly.feature.marmot.domain.MarmotModels.Vod
import com.btelly.feature.marmot.platform.LivePlatformRegistry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.net.HttpURLConnection
import java.net.Inet6Address
import java.net.NetworkInterface
import java.net.URI
import java.net.URL

/**
 * 基于当前设备网络的低频限速主机健康探测与死链剔除器（v4.0.22）。
 *
 * 设计原则（避免触发上游速率限制/封 IP）：
 * - 按 `scheme://host:port` 去重，每个主机仅发 1 次轻量探测（读前 512 字节验证 `#EXTM3U`/`FLV`/`TS` 头后立即断开）；
 * - 全局最大并发 6 个不同主机，绝不并发轰炸同一服务器；
 * - 探测结果按 24 小时 TTL 缓存到本地，并支持在 MENU 中手动触发按当前网络重新清理。
 */
object ChannelHealthFilter {

    private const val TAG = "ChannelHealthFilter"
    private const val PREF_NAME = "btelly_channel_health"
    private const val KEY_DEAD_HOSTS = "dead_hosts_v1"
    private const val KEY_DEAD_URLS = "dead_urls_v1"
    private const val KEY_DEAD_URLS_UPDATED_AT = "dead_urls_updated_at"
    private const val KEY_UPDATED_AT = "dead_hosts_updated_at"
    private const val CACHE_TTL_MS = 24L * 60L * 60L * 1000L
    private const val MAX_CONCURRENCY = 6
    private const val CONNECT_TIMEOUT_MS = 3_000
    private const val READ_TIMEOUT_MS = 4_000

    data class FilterSummary(
        val probedHosts: Int,
        val deadHosts: Int,
        val removedChannels: Int,
        val remainingChannels: Int
    )

    fun hasGlobalIpv6(): Boolean {
        return runCatching {
            val ifaces = NetworkInterface.getNetworkInterfaces() ?: return false
            while (ifaces.hasMoreElements()) {
                val ni = ifaces.nextElement()
                if (!ni.isUp || ni.isLoopback) continue
                val addrs = ni.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet6Address && !addr.isLoopbackAddress &&
                        !addr.isLinkLocalAddress && !addr.isSiteLocalAddress &&
                        !addr.isMulticastAddress
                    ) {
                        val b0 = addr.address[0].toInt() and 0xFF
                        if ((b0 and 0xFE) != 0xFC) return true
                    }
                }
            }
            false
        }.getOrDefault(false)
    }

    internal fun extractHostKey(url: String): String? {
        return runCatching {
            val uri = URI(url)
            val scheme = uri.scheme?.lowercase() ?: return null
            val host = uri.host?.lowercase() ?: return null
            val port = uri.port
            if (port > 0) "$scheme://$host:$port" else "$scheme://$host"
        }.getOrNull()
    }

    fun hasFreshCache(context: Context): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val updatedAt = prefs.getLong(KEY_UPDATED_AT, 0L)
        return updatedAt > 0L && (System.currentTimeMillis() - updatedAt <= CACHE_TTL_MS)
    }

    fun loadCachedDeadHosts(context: Context): Set<String> {
        val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val updatedAt = prefs.getLong(KEY_UPDATED_AT, 0L)
        if (System.currentTimeMillis() - updatedAt > CACHE_TTL_MS) return emptySet()
        val raw = prefs.getString(KEY_DEAD_HOSTS, null) ?: return emptySet()
        return raw.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    }

    fun saveDeadHosts(context: Context, deadHosts: Set<String>) {
        context.applicationContext
            .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_DEAD_HOSTS, deadHosts.sorted().joinToString("\n"))
            .putLong(KEY_UPDATED_AT, System.currentTimeMillis())
            .apply()
    }

    fun loadCachedDeadUrls(context: Context): Set<String> {
        val prefs = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val updatedAt = prefs.getLong(KEY_DEAD_URLS_UPDATED_AT, 0L)
        if (updatedAt <= 0L || System.currentTimeMillis() - updatedAt > CACHE_TTL_MS) return emptySet()
        val raw = prefs.getString(KEY_DEAD_URLS, null) ?: return emptySet()
        return raw.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    }

    fun markDeadUrl(context: Context, url: String) {
        val clean = url.trim()
        if (clean.isEmpty() || LivePlatformRegistry.isPlatformUrl(clean)) return
        val existing = loadCachedDeadUrls(context).toMutableSet()
        if (existing.add(clean)) {
            val capped = existing.toList().takeLast(200)
            context.applicationContext
                .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_DEAD_URLS, capped.joinToString("\n"))
                .putLong(KEY_DEAD_URLS_UPDATED_AT, System.currentTimeMillis())
                .apply()
        }
    }

    fun clearCache(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
    }

    fun applyFilter(
        groups: List<Live>,
        deadHosts: Set<String>,
        allowIpv6: Boolean,
        deadUrls: Set<String> = emptySet()
    ): Pair<List<Live>, Int> {
        var removedChannels = 0
        val outGroups = ArrayList<Live>(groups.size)
        for (live in groups) {
            val keptVods = ArrayList<Vod>(live.vods.size)
            for (vod in live.vods) {
                if (!vod.isDirectStream || LivePlatformRegistry.isPlatformUrl(vod.url)) {
                    keptVods.add(vod)
                    continue
                }
                val origUrls = if (vod.backupUrls.isNotEmpty()) vod.backupUrls else listOf(vod.url)
                val aliveUrls = origUrls.filter { u ->
                    if (LivePlatformRegistry.isPlatformUrl(u)) return@filter true
                    if (!allowIpv6 && IptvM3uParser.isIpv6Url(u)) return@filter false
                    if (u in deadUrls) return@filter false
                    val hk = extractHostKey(u)
                    hk == null || hk !in deadHosts
                }
                if (aliveUrls.isNotEmpty()) {
                    val cloned = Vod(name = vod.name, url = aliveUrls.first()).apply {
                        favorite = vod.favorite
                        isDirectStream = vod.isDirectStream
                        backupUrls = aliveUrls.toMutableList()
                        for (u in aliveUrls) {
                            vod.urlUserAgents[u]?.let { urlUserAgents[u] = it }
                            vod.urlReferers[u]?.let { urlReferers[u] = it }
                        }
                    }
                    keptVods.add(cloned)
                } else {
                    removedChannels++
                }
            }
            if (keptVods.isNotEmpty()) {
                outGroups.add(Live(tag = live.tag, name = live.name, index = live.index, vods = keptVods))
            }
        }
        return outGroups to removedChannels
    }

    suspend fun probeAndFilter(
        context: Context,
        groups: List<Live>,
        forceReprobe: Boolean = false
    ): Pair<List<Live>, FilterSummary> = coroutineScope {
        val allowIpv6 = hasGlobalIpv6()
        val cachedDead = if (forceReprobe) emptySet() else loadCachedDeadHosts(context)

        val hostSamples = LinkedHashMap<String, Triple<String, String?, String?>>()
        for (live in groups) {
            for (vod in live.vods) {
                if (!vod.isDirectStream) continue
                val urls = if (vod.backupUrls.isNotEmpty()) vod.backupUrls else listOf(vod.url)
                for (u in urls) {
                    if (LivePlatformRegistry.isPlatformUrl(u)) continue
                    if (!allowIpv6 && IptvM3uParser.isIpv6Url(u)) continue
                    val hk = extractHostKey(u) ?: continue
                    if (hk !in cachedDead && !hostSamples.containsKey(hk)) {
                        hostSamples[hk] = Triple(u, vod.urlUserAgents[u], vod.urlReferers[u])
                    }
                }
            }
        }

        val sem = Semaphore(MAX_CONCURRENCY)
        val newlyDead = hostSamples.entries.map { (hk, sample) ->
            async(Dispatchers.IO) {
                sem.withPermit {
                    val alive = probeSingleUrl(sample.first, sample.second, sample.third, allowIpv6)
                    if (alive) null else hk
                }
            }
        }.awaitAll().filterNotNull().toSet()

        val allDead = cachedDead + newlyDead
        saveDeadHosts(context, allDead)
        val deadUrls = if (forceReprobe) emptySet() else loadCachedDeadUrls(context)
        val (filtered, removedCount) = applyFilter(groups, allDead, allowIpv6, deadUrls)
        val remaining = filtered.sumOf { it.vods.size }
        AppLog.i(
            TAG,
            "本地网络健康探测完成：探测 ${hostSamples.size} 主机，失效 ${allDead.size} 主机，剔除 $removedCount 个死链频道，保留 $remaining 个可用频道 (ipv6=$allowIpv6)"
        )
        filtered to FilterSummary(
            probedHosts = hostSamples.size,
            deadHosts = allDead.size,
            removedChannels = removedCount,
            remainingChannels = remaining
        )
    }

    internal fun probeSingleUrl(urlStr: String, ua: String?, referer: String?, allowIpv6: Boolean): Boolean {
        var cur = urlStr
        return runCatching {
            for (hop in 0 until 5) {
                val u = URL(cur)
                if (!allowIpv6 && u.host.startsWith("[")) return false
                val conn = (u.openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = false
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    setRequestProperty(
                        "User-Agent",
                        ua?.takeIf { it.isNotBlank() }
                            ?: "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36"
                    )
                    if (!referer.isNullOrBlank()) setRequestProperty("Referer", referer)
                }
                try {
                    val code = conn.responseCode
                    if (code in setOf(301, 302, 303, 307, 308)) {
                        val loc = conn.getHeaderField("Location") ?: return false
                        cur = URL(u, loc).toString()
                        continue
                    }
                    if (code !in 200..299) return false
                    val ct = conn.contentType.orEmpty().lowercase()
                    val buf = ByteArray(512)
                    var total = 0
                    conn.inputStream.use { input ->
                        while (total < buf.size) {
                            val n = input.read(buf, total, buf.size - total)
                            if (n <= 0) break
                            total += n
                            if (total >= 16) break
                        }
                    }
                    if (total <= 0) return false
                    val head = String(buf, 0, total, Charsets.UTF_8).trim()
                    val isM3u = head.startsWith("#EXTM3U")
                    val isFlv = total >= 3 && buf[0] == 'F'.code.toByte() && buf[1] == 'L'.code.toByte() && buf[2] == 'V'.code.toByte()
                    val isTs = (buf[0].toInt() and 0xFF) == 0x47
                    val isMediaCt = ct.contains("mpegurl") || ct.contains("video/") ||
                        ct.contains("octet-stream") || ct.contains("mp2t")
                    return isM3u || isFlv || isTs || (isMediaCt && !head.startsWith("<"))
                } finally {
                    runCatching { conn.disconnect() }
                }
            }
            false
        }.getOrDefault(false)
    }
}
