package com.btelly.feature.player

import com.btelly.core.common.media.ChipsetFamily
import com.btelly.core.common.media.DeviceHardwareProfile
import com.btelly.core.common.media.HardwareCompatMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveEngineRoutingPolicyTest {

    private val allwinnerProfile = DeviceHardwareProfile.resolve(
        HardwareCompatMode.AUTO,
        ChipsetFamily.ALLWINNER,
    )
    private val genericProfile = DeviceHardwareProfile.resolve(
        HardwareCompatMode.AUTO,
        ChipsetFamily.AMLOGIC,
    )

    @Test
    fun selectEngine_allwinnerRoutesAvcOriginToIjkAndHevcToExo() {
        assertEquals(
            LiveEngineTarget.IJK,
            LiveEngineRoutingPolicy.selectEngine(
                url = "https://d1--cn-gotcha01.bilivideo.com/live-bvc/123.flv?codec=0",
                qualityQn = 10_000,
                profile = allwinnerProfile,
            ),
        )
        assertEquals(
            LiveEngineTarget.EXO,
            LiveEngineRoutingPolicy.selectEngine(
                url = "https://d1--cn-gotcha01.bilivideo.com/live-bvc/123_prohevc.flv?codec=1",
                qualityQn = 10_000,
                profile = allwinnerProfile,
            ),
        )
        assertEquals(
            LiveEngineTarget.EXO,
            LiveEngineRoutingPolicy.selectEngine(
                url = "https://d1--cn-gotcha01.bilivideo.com/live-bvc/123.flv?codec=0",
                qualityQn = 400,
                profile = allwinnerProfile,
            ),
        )
    }

    @Test
    fun selectEngine_genericDevicesKeepExoForAvcOrigin() {
        assertEquals(
            LiveEngineTarget.EXO,
            LiveEngineRoutingPolicy.selectEngine(
                url = "https://d1--cn-gotcha01.bilivideo.com/live-bvc/123.flv?codec=0",
                qualityQn = 10_000,
                profile = genericProfile,
            ),
        )
    }

    @Test
    fun selectEngine_respectsLockedFallbackExceptHevc() {
        assertEquals(
            LiveEngineTarget.EXO,
            LiveEngineRoutingPolicy.selectEngine(
                url = "https://d1--cn-gotcha01.bilivideo.com/live-bvc/123.flv?codec=0",
                qualityQn = 10_000,
                profile = allwinnerProfile,
                lockedFallbackEngine = LiveEngineTarget.EXO,
            ),
        )
        assertEquals(
            LiveEngineTarget.EXO,
            LiveEngineRoutingPolicy.selectEngine(
                url = "https://d1--cn-gotcha01.bilivideo.com/live-bvc/123_hevc.flv",
                qualityQn = 10_000,
                profile = genericProfile,
                lockedFallbackEngine = LiveEngineTarget.IJK,
            ),
        )
    }

    @Test
    fun decideRecovery_switchesLineFirstThenCrossFallbacksEngine() {
        val attempt1 = LiveEngineRoutingPolicy.decideRecovery(
            currentEngine = LiveEngineTarget.IJK,
            isHevc = false,
            retryAttempt = 1,
            hasAlternativeLine = true,
            isDecodeOrTimeoutError = true,
        )
        assertEquals(LiveEngineTarget.IJK, attempt1.nextEngine)
        assertTrue(attempt1.switchToNextLine)
        assertTrue(attempt1.needRebuildPlayer)
        assertFalse(attempt1.lockFallbackEngine)

        val attempt2 = LiveEngineRoutingPolicy.decideRecovery(
            currentEngine = LiveEngineTarget.IJK,
            isHevc = false,
            retryAttempt = 2,
            hasAlternativeLine = true,
            isDecodeOrTimeoutError = true,
        )
        assertEquals(LiveEngineTarget.EXO, attempt2.nextEngine)
        assertTrue(attempt2.switchToNextLine)
        assertTrue(attempt2.needRebuildPlayer)
        assertTrue(attempt2.lockFallbackEngine)

        val attempt2Hevc = LiveEngineRoutingPolicy.decideRecovery(
            currentEngine = LiveEngineTarget.EXO,
            isHevc = true,
            retryAttempt = 2,
            hasAlternativeLine = true,
            isDecodeOrTimeoutError = true,
        )
        assertEquals(LiveEngineTarget.EXO, attempt2Hevc.nextEngine)
        assertFalse(attempt2Hevc.lockFallbackEngine)
    }
}
