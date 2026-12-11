package com.btelly.feature.marmot.iptv

import android.content.Context
import com.btelly.core.common.json.GsonHolder
import com.btelly.core.common.log.AppLog
import com.btelly.feature.marmot.domain.MarmotModels.Live
import java.io.File

/**
 * 本地 IPTV / 直连频道列表磁盘快照缓存（v1.1.0）。
 *
 * 作用：冷启动 0ms 立即展示全部 500+ 频道并支持跨分组秒开上次频道，
 * 同时后台静默拉取最新源并刷新快照。
 */
object IptvCacheStore {
    private const val TAG = "IptvCacheStore"
    private const val FILE_NAME = "livetelly_iptv_cache_v1.json"
    private const val TTL_MS = 6L * 60L * 60L * 1000L // 6 小时

    data class CachePayload(
        var savedAtMs: Long = 0L,
        var customM3uUrl: String = "",
        var directGroups: List<Live> = emptyList(),
        var publicGroups: List<Live> = emptyList()
    )

    fun loadFresh(context: Context, expectedCustomUrl: String): Pair<List<Live>, List<Live>>? {
        val file = File(context.filesDir, FILE_NAME)
        if (!file.isFile) return null
        return runCatching {
            val payload = GsonHolder.DEFAULT.fromJson(file.readText(Charsets.UTF_8), CachePayload::class.java)
                ?: return null
            if (payload.customM3uUrl != expectedCustomUrl) return null
            if (isExpired(payload.savedAtMs, System.currentTimeMillis())) return null
            if (payload.directGroups.isEmpty() && payload.publicGroups.isEmpty()) return null
            payload.directGroups to payload.publicGroups
        }.onFailure {
            AppLog.w(TAG, "读取频道缓存失败: ${it.message}")
        }.getOrNull()
    }

    fun save(context: Context, customUrl: String, directGroups: List<Live>, publicGroups: List<Live>) {
        if (directGroups.isEmpty() && publicGroups.isEmpty()) return
        runCatching {
            val payload = CachePayload(
                savedAtMs = System.currentTimeMillis(),
                customM3uUrl = customUrl,
                directGroups = directGroups,
                publicGroups = publicGroups
            )
            val tmp = File(context.filesDir, "$FILE_NAME.tmp")
            val dst = File(context.filesDir, FILE_NAME)
            tmp.writeText(GsonHolder.DEFAULT.toJson(payload), Charsets.UTF_8)
            if (!tmp.renameTo(dst)) {
                dst.writeText(tmp.readText(Charsets.UTF_8), Charsets.UTF_8)
                tmp.delete()
            }
        }.onFailure {
            AppLog.w(TAG, "写入频道缓存失败: ${it.message}")
        }
    }

    fun clear(context: Context) {
        runCatching { File(context.filesDir, FILE_NAME).delete() }
    }

    internal fun isExpired(savedAtMs: Long, nowMs: Long): Boolean {
        if (savedAtMs <= 0L || nowMs < savedAtMs) return true
        return (nowMs - savedAtMs) > TTL_MS
    }
}
