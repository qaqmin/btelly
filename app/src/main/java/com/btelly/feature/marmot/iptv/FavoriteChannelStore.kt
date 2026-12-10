// B视机（BTelly）— by QAQMin (min09577)
package com.btelly.feature.marmot.iptv

import android.content.Context

/**
 * 电视直播频道收藏持久化存储（v4.0.21）。
 *
 * 按收藏顺序保存频道主 URL（支持央视、虎牙轮播/赛事及全部 M3U 分组），
 * 提供纯 Kotlin 序列化/反序列化方法以便 JVM 单元测试验证。
 */
object FavoriteChannelStore {

    private const val PREF_NAME = "btelly_channel_favorites"
    private const val KEY_FAVORITE_URLS = "favorite_urls_v1"
    private const val DELIMITER = "\n"
    private const val MAX_FAVORITES = 80

    fun load(context: Context): LinkedHashSet<String> {
        val raw = context.applicationContext
            .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_FAVORITE_URLS, null)
        return deserialize(raw)
    }

    fun save(context: Context, urls: Collection<String>) {
        context.applicationContext
            .getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_FAVORITE_URLS, serialize(urls))
            .apply()
    }

    fun toggle(context: Context, url: String): Boolean {
        val cleaned = url.trim()
        if (cleaned.isEmpty()) return false
        val current = load(context)
        val nowFav = if (current.contains(cleaned)) {
            current.remove(cleaned)
            false
        } else {
            current.add(cleaned)
            true
        }
        save(context, current)
        return nowFav
    }

    internal fun serialize(urls: Collection<String>): String {
        return urls.asSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(MAX_FAVORITES)
            .joinToString(DELIMITER)
    }

    internal fun deserialize(raw: String?): LinkedHashSet<String> {
        val out = LinkedHashSet<String>()
        if (raw.isNullOrBlank()) return out
        raw.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .take(MAX_FAVORITES)
            .forEach { out.add(it) }
        return out
    }
}
