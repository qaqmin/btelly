package com.btelly.core.ui.theme

import com.btelly.core.ui.theme.AppIconManager.AppIconStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppIconManagerTest {

    @Test
    fun `default icon style is neon ribbon`() {
        assertEquals(AppIconStyle.NEON_RIBBON, AppIconStyle.DEFAULT)
        assertEquals(AppIconStyle.NEON_RIBBON, AppIconStyle.fromKey(null))
        assertEquals(AppIconStyle.NEON_RIBBON, AppIconStyle.fromKey("unknown_key"))
    }

    @Test
    fun `all six icon styles have unique keys and alias names`() {
        val styles = AppIconStyle.entries
        assertEquals(6, styles.size)
        assertEquals(styles.size, styles.map { it.key }.toSet().size)
        assertEquals(styles.size, styles.map { it.aliasClassName }.toSet().size)
        styles.forEach { style ->
            assertEquals(style, AppIconStyle.fromKey(style.key))
        }
    }

    @Test
    fun `computeComponentUpdates enables target first before disabling others`() {
        val updates = AppIconManager.computeComponentUpdates(AppIconStyle.CRYSTAL_TV)
        assertEquals(AppIconStyle.entries.size, updates.size)
        assertEquals(AppIconStyle.CRYSTAL_TV.aliasClassName, updates.first().first)
        assertTrue(updates.first().second)
        updates.drop(1).forEach { (_, enabled) ->
            assertFalse(enabled)
        }
    }
}
