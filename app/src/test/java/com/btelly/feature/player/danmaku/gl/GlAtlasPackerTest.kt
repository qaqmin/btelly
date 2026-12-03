package com.btelly.feature.player.danmaku.gl

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GlAtlasPackerTest {

    @Test
    fun acquire_packsMultipleItemsAndDeduplicatesByIdentity() {
        val packer = GlAtlasPacker(atlasWidth = 512, atlasHeight = 256, paddingPx = 1)
        val bmpA = Any()
        val bmpB = Any()

        val r1 = packer.acquire(bmpA, 200, 40)
        assertNotNull(r1.slot)
        assertTrue(r1.needsUpload)
        assertFalse(r1.atlasWasReset)
        assertEquals(1, r1.slot!!.x)
        assertEquals(1, r1.slot!!.y)

        // Same bitmap identity -> cache hit, zero upload
        val r1Hit = packer.acquire(bmpA, 200, 40)
        assertEquals(r1.slot, r1Hit.slot)
        assertFalse(r1Hit.needsUpload)
        assertEquals(1L, packer.uploadCount)

        // Second item placed on same shelf
        val r2 = packer.acquire(bmpB, 200, 50)
        assertNotNull(r2.slot)
        assertTrue(r2.needsUpload)
        assertEquals(202, r2.slot!!.x)
        assertEquals(1, r2.slot!!.y)
        assertEquals(2, packer.cachedCount)
    }

    @Test
    fun acquire_wrapsToNextShelfAndResetsWhenAtlasFull() {
        val packer = GlAtlasPacker(atlasWidth = 256, atlasHeight = 128, paddingPx = 2)
        val a = Any()
        val b = Any()
        val c = Any()

        val ra = packer.acquire(a, 150, 60)
        assertEquals(2, ra.slot!!.x)
        assertEquals(2, ra.slot!!.y)

        // Does not fit on first shelf (2 + 150 + 2 + 150 + 2 > 256), wraps to y = 2 + 60 + 2 = 64
        val rb = packer.acquire(b, 150, 58)
        assertNotNull(rb.slot)
        assertFalse(rb.atlasWasReset)
        assertEquals(2, rb.slot!!.x)
        assertEquals(64, rb.slot!!.y)

        // Atlas is now full -> automatic O(1) reset & reallocate at origin
        val rc = packer.acquire(c, 150, 50)
        assertNotNull(rc.slot)
        assertTrue(rc.atlasWasReset)
        assertTrue(rc.needsUpload)
        assertEquals(1, packer.resetCount)
        assertEquals(1, packer.cachedCount)
        assertEquals(2, rc.slot!!.x)
        assertEquals(2, rc.slot!!.y)
    }

    @Test
    fun acquire_rejectsOversizedOrInvalidDimensions() {
        val packer = GlAtlasPacker(atlasWidth = 256, atlasHeight = 128, paddingPx = 1)
        assertNull(packer.acquire(Any(), 0, 20).slot)
        assertNull(packer.acquire(Any(), 300, 20).slot)
        assertNull(packer.acquire(Any(), 100, 200).slot)
    }

    @Test
    fun acquire_computesExactNormalizedUvs() {
        val packer = GlAtlasPacker(atlasWidth = 1000, atlasHeight = 500, paddingPx = 0)
        val slot = packer.acquire(Any(), 250, 100).slot!!
        assertEquals(0.0f, slot.u0, 1e-6f)
        assertEquals(0.0f, slot.v0, 1e-6f)
        assertEquals(0.25f, slot.u1, 1e-6f)
        assertEquals(0.20f, slot.v1, 1e-6f)
    }
}
