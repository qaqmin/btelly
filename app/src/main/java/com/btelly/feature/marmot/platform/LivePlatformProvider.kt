// B视机（BTelly）— by QAQMin (min09577)
package com.btelly.feature.marmot.platform

import android.content.Context
import com.btelly.feature.marmot.domain.MarmotModels.Live

/**
 * 直播平台直连解析结果。
 */
data class ResolvedStream(
    val urls: List<String>,
    val referer: String? = null,
    val origin: String? = null,
    val userAgent: String? = null
)

/**
 * 统一的第三方直播平台直连提供者接口（可插拔扩展虎牙、斗鱼等官方直连源）。
 */
interface LivePlatformProvider {
    val id: String
    val displayName: String

    fun supportsUrl(url: String): Boolean

    fun loadGroups(context: Context, forceRefresh: Boolean = false): List<Live>

    fun resolveStream(url: String): ResolvedStream?
}
