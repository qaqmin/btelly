package com.btelly.feature.marmot.iptv

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * 多线路并发测速优选与卡顿自动切源决策器（v1.2.0）。
 */
object StreamSpeedTester {

    data class LineProbeResult(
        val index: Int,
        val url: String,
        val latencyMs: Long,
        val reachable: Boolean
    )

    private val probeClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(1800, TimeUnit.MILLISECONDS)
            .readTimeout(1800, TimeUnit.MILLISECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    /**
     * 对一组备用线路并发发起轻量级 TTFB 测速，按“可用优先 + 延迟升序”返回排序结果。
     */
    suspend fun probeAll(
        urls: List<String>,
        userAgents: Map<String, String> = emptyMap(),
        referers: Map<String, String> = emptyMap()
    ): List<LineProbeResult> = coroutineScope {
        urls.mapIndexed { idx, url ->
            async(Dispatchers.IO) {
                probeSingle(idx, url, userAgents[url], referers[url])
            }
        }.awaitAll().sortedWith(
            compareByDescending<LineProbeResult> { it.reachable }
                .thenBy { it.latencyMs }
                .thenBy { it.index }
        )
    }

    private fun probeSingle(
        index: Int,
        url: String,
        ua: String?,
        referer: String?
    ): LineProbeResult {
        val start = System.currentTimeMillis()
        val ok = runCatching {
            val builder = Request.Builder()
                .url(url)
                .header("User-Agent", ua?.takeIf { it.isNotBlank() } ?: "Mozilla/5.0 (Linux; Android TV) LiveTelly/1.2.0")
                .header("Range", "bytes=0-1023")
            if (!referer.isNullOrBlank()) {
                builder.header("Referer", referer)
            }
            probeClient.newCall(builder.get().build()).execute().use { resp ->
                resp.code in 200..399
            }
        }.getOrDefault(false)
        val elapsed = (System.currentTimeMillis() - start).coerceAtLeast(1L)
        return LineProbeResult(
            index = index,
            url = url,
            latencyMs = if (ok) elapsed else Long.MAX_VALUE,
            reachable = ok
        )
    }

    /**
     * 按延迟结果选出最优线路下标（无可用线路时返回 null）。
     */
    fun pickBestIndex(results: List<LineProbeResult>): Int? =
        results.filter { it.reachable }.minByOrNull { it.latencyMs }?.index

    /**
     * 卡顿/报错时选择下一个尚未失败的备用线路下标。
     */
    fun selectNextBackupIndex(
        currentIndex: Int,
        totalLines: Int,
        failedIndices: Set<Int>
    ): Int? {
        if (totalLines <= 1) return null
        for (offset in 1 until totalLines) {
            val candidate = (currentIndex + offset) % totalLines
            if (candidate !in failedIndices) return candidate
        }
        return null
    }
}
