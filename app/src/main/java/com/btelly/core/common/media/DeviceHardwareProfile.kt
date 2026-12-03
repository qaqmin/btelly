package com.btelly.core.common.media

import android.media.MediaCodecList
import android.os.Build
import com.btelly.core.common.log.AppLog

/**
 * 硬件解码与直播兼容模式（设置页三态选项）。
 *
 * - [AUTO]：自动识别设备芯片家族（全志自动启用兼容套件，其余主流平台启用通用高性能路径）。
 * - [GENERIC_HIGH_PERF]：强制走通用高性能路径（保留 Media3 异步 MediaCodec，直播默认 ExoPlayer）。
 * - [ALLWINNER_COMPAT]：强制走全志/弱板兼容路径（同步 MediaCodec 适配器 + AVC 原画直播走 IjkPlayer）。
 */
enum class HardwareCompatMode(
    val settingValue: String,
    val displayName: String,
) {
    AUTO("自动", "自动"),
    GENERIC_HIGH_PERF("通用高性能", "通用高性能"),
    ALLWINNER_COMPAT("全志/弱板兼容", "全志/弱板兼容");

    companion object {
        const val KEY_HARDWARE_COMPAT_MODE = "hardware_compat_mode"

        val CHOICE_VALUES: Array<String> = arrayOf(
            AUTO.settingValue,
            GENERIC_HIGH_PERF.settingValue,
            ALLWINNER_COMPAT.settingValue,
        )

        fun fromSettingValue(value: String?): HardwareCompatMode {
            val normalized = value?.trim() ?: return AUTO
            return when {
                normalized.isEmpty() ||
                    normalized.equals(AUTO.settingValue, ignoreCase = true) ||
                    normalized.equals("AUTO", ignoreCase = true) ||
                    normalized.startsWith("自动（") ||
                    normalized.startsWith("自动(") -> AUTO

                normalized.equals(GENERIC_HIGH_PERF.settingValue, ignoreCase = true) ||
                    normalized.equals("GENERIC_HIGH_PERF", ignoreCase = true) ||
                    normalized.equals("GENERIC", ignoreCase = true) -> GENERIC_HIGH_PERF

                normalized.equals(ALLWINNER_COMPAT.settingValue, ignoreCase = true) ||
                    normalized.equals("ALLWINNER_COMPAT", ignoreCase = true) ||
                    normalized.equals("ALLWINNER", ignoreCase = true) -> ALLWINNER_COMPAT

                else -> AUTO
            }
        }
    }
}

enum class ChipsetFamily(val label: String) {
    ALLWINNER("全志"),
    AMLOGIC("晶晨"),
    ROCKCHIP("瑞芯微"),
    QUALCOMM("高通"),
    MEDIATEK("联发科"),
    GENERIC("通用"),
}

/**
 * 解析后的硬件策略快照，供播放器和直播路由统一消费。
 */
data class HardwareProfileResolution(
    val userMode: HardwareCompatMode,
    val detectedFamily: ChipsetFamily,
    val effectiveMode: HardwareCompatMode,
    val disableAsyncMediaCodec: Boolean,
    val preferIjkForAvcOriginLive: Boolean,
)

/**
 * 设备硬件解码能力与芯片家族识别中心。
 *
 * 所有针对特定芯片（如全志 H618）的解码器/播放路由特化均统一收口于此，
 * 避免对 Amlogic / Rockchip / 高通车机等通用设备产生负优化。
 */
object DeviceHardwareProfile {

    private const val TAG = "DeviceHardwareProfile"

    @Volatile
    private var cachedFamily: ChipsetFamily? = null

    fun detectDeviceChipsetFamily(): ChipsetFamily {
        cachedFamily?.let { return it }
        val decoderNames = runCatching {
            MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos
                .asSequence()
                .filter { !it.isEncoder }
                .filter { info -> info.supportedTypes.any { it.startsWith("video/", ignoreCase = true) } }
                .map { it.name }
                .toList()
        }.getOrDefault(emptyList())

        val hardware = runCatching { Build.HARDWARE.orEmpty() }.getOrDefault("")
        val socModel = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Build.SOC_MODEL.orEmpty() else ""
        }.getOrDefault("")
        val manufacturer = runCatching { Build.MANUFACTURER.orEmpty() }.getOrDefault("")

        val family = detectChipsetFamily(
            decoderNames = decoderNames,
            hardware = hardware,
            socModel = socModel,
            manufacturer = manufacturer,
        )
        cachedFamily = family
        AppLog.i(
            TAG,
            "detected chipset family=${family.name} hw=$hardware soc=$socModel decoders=${decoderNames.take(6)}",
        )
        return family
    }

    /**
     * 纯逻辑芯片家族判定，便于 JVM 单元测试覆盖不同平台指纹。
     */
    fun detectChipsetFamily(
        decoderNames: Collection<String>,
        hardware: String = "",
        socModel: String = "",
        manufacturer: String = "",
    ): ChipsetFamily {
        val joinedDecoders = decoderNames.joinToString(" ").lowercase()
        val platformText = "$hardware $socModel $manufacturer".lowercase()

        return when {
            containsAny(joinedDecoders, "allwinner", "sunxi", "cedarx") ||
                containsAny(platformText, "sun50i", "sun55i", "sun60i", "sunxi", "allwinner", "h618", "h616", "h626", "h700", "h313") ->
                ChipsetFamily.ALLWINNER

            containsAny(joinedDecoders, "amlogic", "amvdec") ||
                containsAny(platformText, "amlogic", "meson", "s905", "s922", "s928") ->
                ChipsetFamily.AMLOGIC

            containsAny(joinedDecoders, "rk.", "rockchip") ||
                containsAny(platformText, "rk30", "rk31", "rk32", "rk33", "rk35", "rockchip") ->
                ChipsetFamily.ROCKCHIP

            containsAny(joinedDecoders, "qti.", "qcom.") ||
                containsAny(platformText, "qcom", "qualcomm", "sm8", "sa8155", "sa8295", "snapdragon") ->
                ChipsetFamily.QUALCOMM

            containsAny(joinedDecoders, "mtk.", "mediatek") ||
                containsAny(platformText, "mt6", "mt8", "mt9", "mediatek") ->
                ChipsetFamily.MEDIATEK

            else -> ChipsetFamily.GENERIC
        }
    }

    fun resolve(
        userMode: HardwareCompatMode,
        detectedFamily: ChipsetFamily = detectDeviceChipsetFamily(),
    ): HardwareProfileResolution {
        val effective = when (userMode) {
            HardwareCompatMode.AUTO -> {
                if (detectedFamily == ChipsetFamily.ALLWINNER) {
                    HardwareCompatMode.ALLWINNER_COMPAT
                } else {
                    HardwareCompatMode.GENERIC_HIGH_PERF
                }
            }
            HardwareCompatMode.GENERIC_HIGH_PERF -> HardwareCompatMode.GENERIC_HIGH_PERF
            HardwareCompatMode.ALLWINNER_COMPAT -> HardwareCompatMode.ALLWINNER_COMPAT
        }
        val useAllwinnerCompat = effective == HardwareCompatMode.ALLWINNER_COMPAT
        return HardwareProfileResolution(
            userMode = userMode,
            detectedFamily = detectedFamily,
            effectiveMode = effective,
            disableAsyncMediaCodec = useAllwinnerCompat,
            preferIjkForAvcOriginLive = useAllwinnerCompat,
        )
    }

    /**
     * 解析「OpenGL 弹幕加速」三态设置（自动 / 开 / 关）：
     * - 自动：通用高性能设备开启 OpenGL ES 2.0 图集加速；全志/弱板（DDR3 窄总线）走 2 层 HWC 优化版 Canvas，
     *   避免额外全屏图层占用硬解内存带宽。
     */
    fun resolveGlDanmakuEnabled(
        prefValue: String?,
        compatMode: HardwareCompatMode,
        detectedFamily: ChipsetFamily = detectDeviceChipsetFamily(),
    ): Boolean {
        return when (prefValue?.trim()?.uppercase()) {
            "开", "ON", "TRUE", "1" -> true
            "关", "OFF", "FALSE", "0" -> false
            else -> !resolve(compatMode, detectedFamily).disableAsyncMediaCodec
        }
    }

    fun normalizeGlDanmakuPref(prefValue: String?): String {
        return when (prefValue?.trim()?.uppercase()) {
            "开", "ON", "TRUE", "1" -> "开"
            "关", "OFF", "FALSE", "0" -> "关"
            else -> "自动"
        }
    }

    fun formatGlDanmakuSummary(
        prefValue: String?,
        compatMode: HardwareCompatMode,
        detectedFamily: ChipsetFamily = detectDeviceChipsetFamily(),
    ): String {
        val norm = normalizeGlDanmakuPref(prefValue)
        if (norm != "自动") return norm
        val enabled = resolveGlDanmakuEnabled(norm, compatMode, detectedFamily)
        return if (enabled) "自动（开·OpenGL）" else "自动（关·Canvas）"
    }

    /**
     * 设置页副标题展示文本：自动模式下附带识别到的芯片与实际生效策略。
     */
    fun formatSettingSummary(
        userMode: HardwareCompatMode,
        detectedFamily: ChipsetFamily = detectDeviceChipsetFamily(),
    ): String {
        if (userMode != HardwareCompatMode.AUTO) {
            return userMode.displayName
        }
        val effectiveLabel = if (detectedFamily == ChipsetFamily.ALLWINNER) "兼容优化" else "高性能"
        return "自动（${detectedFamily.label}·$effectiveLabel）"
    }

    private fun containsAny(haystack: String, vararg needles: String): Boolean {
        return needles.any { haystack.contains(it) }
    }
}
