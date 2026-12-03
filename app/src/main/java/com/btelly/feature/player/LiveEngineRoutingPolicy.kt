package com.btelly.feature.player

import com.btelly.core.common.media.HardwareProfileResolution

enum class LiveEngineTarget {
    EXO,
    IJK,
}

data class LiveRecoveryDecision(
    val nextEngine: LiveEngineTarget,
    val switchToNextLine: Boolean,
    val needRebuildPlayer: Boolean,
    val lockFallbackEngine: Boolean,
)

/**
 * 直播播放内核路由与错误容错策略（纯逻辑，便于单元测试验证）。
 */
object LiveEngineRoutingPolicy {

    const val ORIGIN_QUALITY_QN = 10_000

    fun isHevcLiveUrl(url: String): Boolean {
        return url.contains("codec=1", ignoreCase = true) ||
            url.contains("prohevc", ignoreCase = true) ||
            url.contains("hevc", ignoreCase = true)
    }

    /**
     * 根据流编码、画质、当前硬件策略以及是否已被容错锁定来决定播放内核：
     * - HEVC 直播必须走 ExoPlayer（内置 ijk ffmpeg 未编译 HEVC 解码器）。
     * - 若本次播放已触发跨核容错锁定，优先遵守锁定引擎（HEVC 除外）。
     * - 否则：仅在命中全志/弱板兼容策略且为 AVC 原画时路由至 IjkPlayer；
     *   通用高性能设备（Amlogic / Rockchip / 高通车机等）默认全量走 ExoPlayer。
     */
    fun selectEngine(
        url: String,
        qualityQn: Int,
        profile: HardwareProfileResolution,
        lockedFallbackEngine: LiveEngineTarget? = null,
    ): LiveEngineTarget {
        if (isHevcLiveUrl(url)) {
            return LiveEngineTarget.EXO
        }
        if (lockedFallbackEngine != null) {
            return lockedFallbackEngine
        }
        return if (profile.preferIjkForAvcOriginLive && qualityQn >= ORIGIN_QUALITY_QN) {
            LiveEngineTarget.IJK
        } else {
            LiveEngineTarget.EXO
        }
    }

    /**
     * 直播播放出错/看门狗假死时的分层容错决策：
     * - 第 1 次失败：有备用 CDN 线路则优先切换下一条线路；若为解码/超时错误同时重建引擎。
     * - 第 2 次失败：优先跨核降级（Ijk -> Exo，或非 HEVC 场景 Exo -> Ijk）并锁定本次播放引擎，
     *   避免重新下发 URL 后又被默认路由拉回故障内核；若还有备用线路同步切换。
     * - 第 3 次失败：重建当前目标引擎并向服务端重新请求最新流地址。
     */
    fun decideRecovery(
        currentEngine: LiveEngineTarget,
        isHevc: Boolean,
        retryAttempt: Int,
        hasAlternativeLine: Boolean,
        isDecodeOrTimeoutError: Boolean,
    ): LiveRecoveryDecision {
        return when (retryAttempt) {
            1 -> LiveRecoveryDecision(
                nextEngine = currentEngine,
                switchToNextLine = hasAlternativeLine,
                needRebuildPlayer = isDecodeOrTimeoutError,
                lockFallbackEngine = false,
            )

            2 -> {
                val canCrossFallback = when (currentEngine) {
                    LiveEngineTarget.IJK -> true
                    LiveEngineTarget.EXO -> !isHevc
                }
                val fallbackEngine = if (canCrossFallback) {
                    if (currentEngine == LiveEngineTarget.IJK) LiveEngineTarget.EXO else LiveEngineTarget.IJK
                } else {
                    currentEngine
                }
                LiveRecoveryDecision(
                    nextEngine = fallbackEngine,
                    switchToNextLine = hasAlternativeLine,
                    needRebuildPlayer = true,
                    lockFallbackEngine = canCrossFallback,
                )
            }

            else -> LiveRecoveryDecision(
                nextEngine = currentEngine,
                switchToNextLine = false,
                needRebuildPlayer = true,
                lockFallbackEngine = false,
            )
        }
    }
}
