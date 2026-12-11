package com.btelly.feature.marmot.epg

import com.google.gson.annotations.SerializedName
import com.btelly.core.common.json.GsonHolder
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * 轻量级 TV 电子节目单（EPG）仓库（v1.2.0）。
 * 支持频道名规范化、按天内存缓存、当前/下一档节目与实时进度计算。
 */
object EpgRepository {

    data class EpgProgram(
        val start: String = "",
        val end: String = "",
        val title: String = ""
    )

    data class EpgApiResponse(
        @SerializedName("channel_name") val channelName: String? = null,
        @SerializedName("date") val date: String? = null,
        @SerializedName("epg_data") val epgData: List<EpgProgram>? = null
    )

    data class EpgSnapshot(
        val current: EpgProgram,
        val next: EpgProgram?,
        val progressPercent: Int
    )

    private val ENDPOINTS = listOf(
        "https://epg.51zmt.top:8001/api/diyp/?ch=%s&date=%s",
        "https://diyp.112114.xyz/?ch=%s&date=%s",
        "https://epg.112114.xyz/?ch=%s&date=%s"
    )

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(2500, TimeUnit.MILLISECONDS)
            .readTimeout(3000, TimeUnit.MILLISECONDS)
            .followRedirects(true)
            .build()
    }

    private val dayCache = ConcurrentHashMap<String, List<EpgProgram>>()
    private val failedKeys = ConcurrentHashMap<String, Long>()
    private const val FAIL_COOLDOWN_MS = 10L * 60L * 1000L

    /**
     * 将频道展示名规范化为标准 EPG 频道标识：
     * - "CCTV-1 综合" -> "CCTV1"
     * - "CCTV-5+ 体育赛事" -> "CCTV5+"
     * - "CCTV-13 新闻 HD" -> "CCTV13"
     * - "湖南卫视 4K" -> "湖南卫视"
     */
    fun normalizeChannelName(rawName: String): String {
        val trimmed = rawName.trim()
        if (trimmed.isEmpty()) return ""
        val cctvRegex = Regex("(?i)cctv[-_\\s]*(\\d{1,2}\\+?)")
        val cctvMatch = cctvRegex.find(trimmed)
        if (cctvMatch != null) {
            return "CCTV${cctvMatch.groupValues[1]}"
        }
        val cleaned = trimmed
            .replace(Regex("(?i)\\b(fhd|uhd|hd|sd|4k|8k|1080p|720p|50fps|60fps|hdr|hevc|h265)\\b"), "")
            .replace(Regex("(超清|高清|标清|蓝光|备用|测试|专线|IPV6|IPV4)", RegexOption.IGNORE_CASE), "")
            .replace(Regex("[\\[\\]()（）\\s_-]+"), "")
            .trim()
        return cleaned.ifEmpty { trimmed }
    }

    fun parseApiJson(json: String): List<EpgProgram> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            val resp = GsonHolder.DEFAULT.fromJson(json, EpgApiResponse::class.java)
            resp?.epgData
                ?.filter { it.start.isNotBlank() && it.end.isNotBlank() && it.title.isNotBlank() }
                ?.map { p ->
                    val cleanTitle = p.title.replace(Regex("\\s*--\\s*免费使用.*$"), "").trim()
                    if (cleanTitle.isNotEmpty() && cleanTitle != p.title) p.copy(title = cleanTitle) else p
                }
                .orEmpty()
        }.getOrDefault(emptyList())
    }

    fun parseMinutesOfDay(hhmm: String): Int {
        val parts = hhmm.trim().split(":")
        if (parts.size < 2) return -1
        val h = parts[0].toIntOrNull() ?: return -1
        val m = parts[1].toIntOrNull() ?: return -1
        return h * 60 + m
    }

    fun resolveSnapshot(programs: List<EpgProgram>, nowMinutes: Int): EpgSnapshot? {
        if (programs.isEmpty() || nowMinutes < 0) return null
        for (i in programs.indices) {
            val p = programs[i]
            val startMin = parseMinutesOfDay(p.start)
            var endMin = parseMinutesOfDay(p.end)
            if (startMin < 0 || endMin < 0) continue
            if (endMin <= startMin) endMin += 24 * 60
            val effectiveNow = if (nowMinutes < startMin && endMin > 24 * 60) nowMinutes + 24 * 60 else nowMinutes
            if (effectiveNow in startMin until endMin) {
                val duration = (endMin - startMin).coerceAtLeast(1)
                val pct = (((effectiveNow - startMin) * 100) / duration).coerceIn(0, 100)
                return EpgSnapshot(
                    current = p,
                    next = programs.getOrNull(i + 1),
                    progressPercent = pct
                )
            }
        }
        return null
    }


    /** 仅查内存缓存（0ms，不发网络请求），供频道抽屉滚动时即时显示节目名。 */
    fun getCachedSnapshotNow(rawChannelName: String, nowDate: Date = Date()): EpgSnapshot? {
        val norm = normalizeChannelName(rawChannelName)
        if (norm.isBlank()) return null
        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(nowDate)
        val hhmm = SimpleDateFormat("HH:mm", Locale.US).format(nowDate)
        val list = dayCache["$norm|$dateStr"] ?: return null
        return resolveSnapshot(list, parseMinutesOfDay(hhmm))
    }


    /** 获取某频道当日完整 EPG 节目表（优先命中按天内存缓存）。 */
    fun fetchDayProgramsSync(rawChannelName: String, nowDate: Date = Date()): List<EpgProgram> {
        val norm = normalizeChannelName(rawChannelName)
        if (norm.isBlank()) return emptyList()
        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(nowDate)
        val cacheKey = "$norm|$dateStr"
        dayCache[cacheKey]?.let { return it }
        fetchSnapshotSync(rawChannelName, nowDate, forceRetry = true)
        return dayCache[cacheKey].orEmpty()
    }

    fun fetchSnapshotSync(rawChannelName: String, nowDate: Date = Date(), forceRetry: Boolean = false): EpgSnapshot? {
        val norm = normalizeChannelName(rawChannelName)
        if (norm.isBlank()) return null
        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(nowDate)
        val hhmm = SimpleDateFormat("HH:mm", Locale.US).format(nowDate)
        val nowMin = parseMinutesOfDay(hhmm)
        val cacheKey = "$norm|$dateStr"

        dayCache[cacheKey]?.let { cached ->
            return resolveSnapshot(cached, nowMin)
        }
        val lastFail = failedKeys[cacheKey]
        if (!forceRetry && lastFail != null && System.currentTimeMillis() - lastFail < FAIL_COOLDOWN_MS) {
            return null
        }

        val encoded = URLEncoder.encode(norm, "UTF-8")
        for (tpl in ENDPOINTS) {
            val url = String.format(Locale.US, tpl, encoded, dateStr)
            val body = runCatching {
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", "Mozilla/5.0 (Linux; Android TV) LiveTelly/1.2.0")
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) null else resp.body?.string()
                }
            }.getOrNull()
            if (!body.isNullOrBlank()) {
                val list = parseApiJson(body)
                if (list.isNotEmpty()) {
                    dayCache[cacheKey] = list
                    failedKeys.remove(cacheKey)
                    return resolveSnapshot(list, nowMin)
                }
            }
        }
        failedKeys[cacheKey] = System.currentTimeMillis()
        return null
    }
}
