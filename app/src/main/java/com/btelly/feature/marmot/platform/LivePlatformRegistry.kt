// B视机（BTelly）— by QAQMin (min09577)
package com.btelly.feature.marmot.platform

import android.content.Context
import com.btelly.core.common.log.AppLog
import com.btelly.feature.marmot.domain.MarmotModels.Live

/**
 * 直播平台直连注册表：统一管理所有官方直连提供者，便于后续插拔接入斗鱼、抖音等平台。
 */
object LivePlatformRegistry {

    private const val TAG = "LivePlatformRegistry"

    private val providers: List<LivePlatformProvider> = listOf(
        HuyaDirectProvider
    )

    fun isPlatformUrl(url: String): Boolean = providers.any { it.supportsUrl(url) }

    fun loadAllDirectGroups(context: Context, forceRefresh: Boolean = false): List<Live> {
        val all = mutableListOf<Live>()
        for (provider in providers) {
            val groups = runCatching { provider.loadGroups(context, forceRefresh) }
                .onFailure { AppLog.w(TAG, "加载 [${provider.displayName}] 失败: ${it.message}") }
                .getOrDefault(emptyList())
            all.addAll(groups)
        }
        return all
    }

    fun resolveIfPlatformUrl(url: String): ResolvedStream? {
        val provider = providers.firstOrNull { it.supportsUrl(url) } ?: return null
        return runCatching { provider.resolveStream(url) }
            .onFailure { AppLog.w(TAG, "解析 [${provider.displayName}] 流地址失败: ${it.message}") }
            .getOrNull()
    }
}
