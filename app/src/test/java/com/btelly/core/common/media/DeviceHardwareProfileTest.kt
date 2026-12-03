package com.btelly.core.common.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceHardwareProfileTest {

    @Test
    fun detectChipsetFamily_identifiesAllwinnerH618FromDecoderAndHardware() {
        assertEquals(
            ChipsetFamily.ALLWINNER,
            DeviceHardwareProfile.detectChipsetFamily(
                decoderNames = listOf("OMX.allwinner.video.decoder.avc", "OMX.allwinner.video.decoder.hevc"),
                hardware = "sun50iw9p1",
            ),
        )
        assertEquals(
            ChipsetFamily.ALLWINNER,
            DeviceHardwareProfile.detectChipsetFamily(
                decoderNames = emptyList(),
                hardware = "sun50i",
                socModel = "H618",
            ),
        )
    }

    @Test
    fun detectChipsetFamily_identifiesAmlogicRockchipQualcommMediatekAndGeneric() {
        assertEquals(
            ChipsetFamily.AMLOGIC,
            DeviceHardwareProfile.detectChipsetFamily(
                decoderNames = listOf("OMX.amlogic.hevc.decoder.awesome2"),
            ),
        )
        assertEquals(
            ChipsetFamily.ROCKCHIP,
            DeviceHardwareProfile.detectChipsetFamily(
                decoderNames = listOf("c2.rk.hevc.decoder"),
            ),
        )
        assertEquals(
            ChipsetFamily.QUALCOMM,
            DeviceHardwareProfile.detectChipsetFamily(
                decoderNames = listOf("c2.qti.avc.decoder"),
                socModel = "SA8155P",
            ),
        )
        assertEquals(
            ChipsetFamily.MEDIATEK,
            DeviceHardwareProfile.detectChipsetFamily(
                decoderNames = listOf("OMX.MTK.VIDEO.DECODER.HEVC"),
            ),
        )
        assertEquals(
            ChipsetFamily.GENERIC,
            DeviceHardwareProfile.detectChipsetFamily(
                decoderNames = listOf("c2.android.avc.decoder"),
                hardware = "ranchu",
            ),
        )
    }

    @Test
    fun resolve_autoEnablesCompatOnlyOnAllwinner() {
        val h618 = DeviceHardwareProfile.resolve(HardwareCompatMode.AUTO, ChipsetFamily.ALLWINNER)
        assertEquals(HardwareCompatMode.ALLWINNER_COMPAT, h618.effectiveMode)
        assertTrue(h618.disableAsyncMediaCodec)
        assertTrue(h618.preferIjkForAvcOriginLive)

        val amlogic = DeviceHardwareProfile.resolve(HardwareCompatMode.AUTO, ChipsetFamily.AMLOGIC)
        assertEquals(HardwareCompatMode.GENERIC_HIGH_PERF, amlogic.effectiveMode)
        assertFalse(amlogic.disableAsyncMediaCodec)
        assertFalse(amlogic.preferIjkForAvcOriginLive)

        val car8155 = DeviceHardwareProfile.resolve(HardwareCompatMode.AUTO, ChipsetFamily.QUALCOMM)
        assertEquals(HardwareCompatMode.GENERIC_HIGH_PERF, car8155.effectiveMode)
        assertFalse(car8155.disableAsyncMediaCodec)
        assertFalse(car8155.preferIjkForAvcOriginLive)
    }

    @Test
    fun resolve_manualModesAlwaysOverrideDetectedChipset() {
        val forceGenericOnH618 = DeviceHardwareProfile.resolve(
            HardwareCompatMode.GENERIC_HIGH_PERF,
            ChipsetFamily.ALLWINNER,
        )
        assertFalse(forceGenericOnH618.disableAsyncMediaCodec)
        assertFalse(forceGenericOnH618.preferIjkForAvcOriginLive)

        val forceCompatOnAmlogic = DeviceHardwareProfile.resolve(
            HardwareCompatMode.ALLWINNER_COMPAT,
            ChipsetFamily.AMLOGIC,
        )
        assertTrue(forceCompatOnAmlogic.disableAsyncMediaCodec)
        assertTrue(forceCompatOnAmlogic.preferIjkForAvcOriginLive)
    }

    @Test
    fun settingValueParsingAndSummaryFormatting() {
        assertEquals(HardwareCompatMode.AUTO, HardwareCompatMode.fromSettingValue(null))
        assertEquals(HardwareCompatMode.AUTO, HardwareCompatMode.fromSettingValue("自动（全志·兼容优化）"))
        assertEquals(HardwareCompatMode.GENERIC_HIGH_PERF, HardwareCompatMode.fromSettingValue("通用高性能"))
        assertEquals(HardwareCompatMode.ALLWINNER_COMPAT, HardwareCompatMode.fromSettingValue("全志/弱板兼容"))

        assertEquals(
            "自动（全志·兼容优化）",
            DeviceHardwareProfile.formatSettingSummary(HardwareCompatMode.AUTO, ChipsetFamily.ALLWINNER),
        )
        assertEquals(
            "自动（晶晨·高性能）",
            DeviceHardwareProfile.formatSettingSummary(HardwareCompatMode.AUTO, ChipsetFamily.AMLOGIC),
        )
        assertEquals(
            "通用高性能",
            DeviceHardwareProfile.formatSettingSummary(HardwareCompatMode.GENERIC_HIGH_PERF, ChipsetFamily.ALLWINNER),
        )
    }

    @Test
    fun glDanmaku_autoAdaptsToChipsetAndRespectsManualOverrides() {
        // 自动模式：全志关闭 GL 省带宽，晶晨/高通等宽总线设备开启 GL 加速
        assertFalse(
            DeviceHardwareProfile.resolveGlDanmakuEnabled(
                prefValue = null,
                compatMode = HardwareCompatMode.AUTO,
                detectedFamily = ChipsetFamily.ALLWINNER,
            )
        )
        assertTrue(
            DeviceHardwareProfile.resolveGlDanmakuEnabled(
                prefValue = "自动",
                compatMode = HardwareCompatMode.AUTO,
                detectedFamily = ChipsetFamily.AMLOGIC,
            )
        )
        assertTrue(
            DeviceHardwareProfile.resolveGlDanmakuEnabled(
                prefValue = "自动",
                compatMode = HardwareCompatMode.AUTO,
                detectedFamily = ChipsetFamily.QUALCOMM,
            )
        )

        // 手动覆写优先
        assertTrue(
            DeviceHardwareProfile.resolveGlDanmakuEnabled(
                prefValue = "开",
                compatMode = HardwareCompatMode.ALLWINNER_COMPAT,
                detectedFamily = ChipsetFamily.ALLWINNER,
            )
        )
        assertFalse(
            DeviceHardwareProfile.resolveGlDanmakuEnabled(
                prefValue = "关",
                compatMode = HardwareCompatMode.GENERIC_HIGH_PERF,
                detectedFamily = ChipsetFamily.AMLOGIC,
            )
        )

        assertEquals(
            "自动（关·Canvas）",
            DeviceHardwareProfile.formatGlDanmakuSummary(null, HardwareCompatMode.AUTO, ChipsetFamily.ALLWINNER),
        )
        assertEquals(
            "自动（开·OpenGL）",
            DeviceHardwareProfile.formatGlDanmakuSummary("自动", HardwareCompatMode.AUTO, ChipsetFamily.AMLOGIC),
        )
        assertEquals(
            "开",
            DeviceHardwareProfile.formatGlDanmakuSummary("开", HardwareCompatMode.AUTO, ChipsetFamily.ALLWINNER),
        )
    }
}
