package com.btelly.feature.player.danmaku.gl

import java.util.IdentityHashMap

/**
 * 纹理图集槽位（像素坐标 + 预计算归一化 UV）。
 */
internal data class GlAtlasSlot(
    val x: Int,
    val y: Int,
    val width: Int,
    val height: Int,
    val u0: Float,
    val v0: Float,
    val u1: Float,
    val v1: Float,
)

/**
 * 纯逻辑 OpenGL 弹幕纹理图集行架装箱器（Shelf Packer），便于 JVM 单元测试验证。
 *
 * - 维护单张大纹理（默认 2048×1024）的矩形槽位分配；
 * - 按对象引用（`IdentityHashMap<Any, GlAtlasSlot>`）缓存已上传的 Bitmap，命中时零上传开销；
 * - 图集写满时触发 O(1) 整体重置，由当帧在场弹幕自动重新填充，避免碎片与泄漏。
 */
internal class GlAtlasPacker(
    val atlasWidth: Int = DEFAULT_ATLAS_WIDTH,
    val atlasHeight: Int = DEFAULT_ATLAS_HEIGHT,
    private val paddingPx: Int = DEFAULT_PADDING_PX,
) {
    companion object {
        const val DEFAULT_ATLAS_WIDTH = 2048
        const val DEFAULT_ATLAS_HEIGHT = 1024
        const val DEFAULT_PADDING_PX = 1
    }

    data class AcquireResult(
        val slot: GlAtlasSlot?,
        val needsUpload: Boolean,
        val atlasWasReset: Boolean,
    )

    private val slots = IdentityHashMap<Any, GlAtlasSlot>(128)
    private var cursorX: Int = paddingPx
    private var cursorY: Int = paddingPx
    private var shelfHeight: Int = 0

    var resetCount: Int = 0
        private set

    var uploadCount: Long = 0L
        private set

    val cachedCount: Int
        get() = slots.size

    fun reset() {
        slots.clear()
        cursorX = paddingPx
        cursorY = paddingPx
        shelfHeight = 0
        resetCount++
    }

    /**
     * 获取或分配 [key] 对应的图集槽位。
     * - 命中缓存且宽高一致：返回 `needsUpload = false`，直接复用已上传纹理；
     * - 超出图集物理尺寸：返回 `slot = null`（跳过超大单条）；
     * - 图集空间不足：自动 `reset()` 后再分配，并标记 `atlasWasReset = true`。
     */
    fun acquire(key: Any, width: Int, height: Int): AcquireResult {
        if (width <= 0 || height <= 0) {
            return AcquireResult(slot = null, needsUpload = false, atlasWasReset = false)
        }
        val maxUsableW = atlasWidth - paddingPx * 2
        val maxUsableH = atlasHeight - paddingPx * 2
        if (width > maxUsableW || height > maxUsableH) {
            return AcquireResult(slot = null, needsUpload = false, atlasWasReset = false)
        }

        val existing = slots[key]
        if (existing != null && existing.width == width && existing.height == height) {
            return AcquireResult(slot = existing, needsUpload = false, atlasWasReset = false)
        }

        var didReset = false
        var allocated = tryAllocate(width, height)
        if (allocated == null) {
            reset()
            didReset = true
            allocated = tryAllocate(width, height)
        }
        if (allocated != null) {
            slots[key] = allocated
            uploadCount++
        }
        return AcquireResult(slot = allocated, needsUpload = allocated != null, atlasWasReset = didReset)
    }

    private fun tryAllocate(width: Int, height: Int): GlAtlasSlot? {
        if (cursorX + width + paddingPx > atlasWidth) {
            cursorX = paddingPx
            cursorY += shelfHeight + paddingPx
            shelfHeight = 0
        }
        if (cursorY + height + paddingPx > atlasHeight) {
            return null
        }
        val x = cursorX
        val y = cursorY
        cursorX += width + paddingPx
        if (height > shelfHeight) {
            shelfHeight = height
        }
        val invW = 1f / atlasWidth.toFloat()
        val invH = 1f / atlasHeight.toFloat()
        return GlAtlasSlot(
            x = x,
            y = y,
            width = width,
            height = height,
            u0 = x * invW,
            v0 = y * invH,
            u1 = (x + width) * invW,
            v1 = (y + height) * invH,
        )
    }
}
