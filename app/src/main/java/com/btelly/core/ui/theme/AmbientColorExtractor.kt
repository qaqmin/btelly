// B视机（BTelly）— by QAQMin (min09577)
package com.btelly.core.ui.theme

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.drawable.Drawable
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * UI 2.0 封面主色提取与零模糊径向氛围渐变工具。
 *
 * 将封面下采样到 8×8（仅 64 像素）提取主色，再结合当前皮肤的深浅色表面令牌
 * 生成柔和的径向氛围光，全程无 GPU 高斯模糊与额外 Surface 图层开销，弱板设备零负担。
 */
object AmbientColorExtractor {

    private const val SAMPLE_SIZE = 8

    data class AmbientPalette(
        val hotspotColor: Int,
        val midColor: Int,
        val edgeColor: Int
    )

    /**
     * 从 ARGB 像素数组中提取视觉代表色（纯 JVM 实现，便于单元测试）。
     * 优先选择饱和度与明度适中的像素；若整图偏纯黑/纯白/灰阶，则回退到 [fallbackAccent]。
     */
    fun extractDominantColor(pixels: IntArray, fallbackAccent: Int): Int {
        if (pixels.isEmpty()) return opaque(fallbackAccent)

        var bestScore = 0f
        var weightedR = 0f
        var weightedG = 0f
        var weightedB = 0f
        var totalWeight = 0f

        var fallbackR = 0L
        var fallbackG = 0L
        var fallbackB = 0L
        var fallbackCount = 0

        val hsv = FloatArray(3)
        for (px in pixels) {
            val alpha = (px ushr 24) and 0xFF
            if (alpha < 128) continue
            val r = (px ushr 16) and 0xFF
            val g = (px ushr 8) and 0xFF
            val b = px and 0xFF

            fallbackR += r
            fallbackG += g
            fallbackB += b
            fallbackCount++

            rgbToHsv(r, g, b, hsv)
            val s = hsv[1]
            val v = hsv[2]

            // 忽略过暗或过亮无彩度像素，避免死黑/死白主导氛围色
            if (v < 0.14f || (s < 0.10f && v > 0.88f)) continue

            val lightnessWeight = 1f - kotlin.math.abs(v - 0.58f) * 1.15f
            val score = (0.15f + s * 0.85f) * lightnessWeight.coerceAtLeast(0.1f)
            if (score > 0.18f) {
                val weight = score * score
                weightedR += r * weight
                weightedG += g * weight
                weightedB += b * weight
                totalWeight += weight
                if (score > bestScore) {
                    bestScore = score
                }
            }
        }

        if (totalWeight > 0f && bestScore >= 0.24f) {
            val r = (weightedR / totalWeight).roundToInt().coerceIn(0, 255)
            val g = (weightedG / totalWeight).roundToInt().coerceIn(0, 255)
            val b = (weightedB / totalWeight).roundToInt().coerceIn(0, 255)
            return argb(255, r, g, b)
        }

        if (fallbackCount > 0) {
            val avgR = (fallbackR / fallbackCount).toInt()
            val avgG = (fallbackG / fallbackCount).toInt()
            val avgB = (fallbackB / fallbackCount).toInt()
            rgbToHsv(avgR, avgG, avgB, hsv)
            if (hsv[1] >= 0.12f && hsv[2] in 0.18f..0.85f) {
                return argb(255, avgR, avgG, avgB)
            }
        }

        return opaque(fallbackAccent)
    }

    /**
     * 结合当前主题表面色 [surfaceColor]，计算径向渐变的 3 个色标（中心热点 -> 中段过渡 -> 透明边缘）。
     * 深色主题压低明度与透明度防止抢正文对比度；浅色主题转为柔和粉彩晕染。
     */
    fun computeAmbientPalette(dominantColor: Int, surfaceColor: Int): AmbientPalette {
        val hsv = FloatArray(3)
        rgbToHsv(
            (dominantColor ushr 16) and 0xFF,
            (dominantColor ushr 8) and 0xFF,
            dominantColor and 0xFF,
            hsv
        )

        val isDark = isDarkColor(surfaceColor)
        val clampedColor = if (isDark) {
            hsv[1] = hsv[1].coerceIn(0.28f, 0.68f)
            hsv[2] = hsv[2].coerceIn(0.26f, 0.48f)
            hsvToRgb(hsv[0], hsv[1], hsv[2])
        } else {
            hsv[1] = hsv[1].coerceIn(0.18f, 0.42f)
            hsv[2] = hsv[2].coerceIn(0.76f, 0.92f)
            hsvToRgb(hsv[0], hsv[1], hsv[2])
        }

        val hotspotAlpha = if (isDark) 0x7A else 0x45 // ~48% on dark, ~27% on light
        val midAlpha = if (isDark) 0x2E else 0x1A     // ~18% on dark, ~10% on light

        return AmbientPalette(
            hotspotColor = withAlpha(clampedColor, hotspotAlpha),
            midColor = withAlpha(clampedColor, midAlpha),
            edgeColor = withAlpha(clampedColor, 0x00)
        )
    }

    /**
     * 从已加载的封面 [Bitmap] 下采样到 8×8 并生成径向渐变 Drawable。
     */
    fun createDrawableFromBitmap(
        bitmap: Bitmap,
        surfaceColor: Int,
        fallbackAccent: Int
    ): Drawable {
        val scaled = if (bitmap.width == SAMPLE_SIZE && bitmap.height == SAMPLE_SIZE) {
            bitmap
        } else {
            Bitmap.createScaledBitmap(bitmap, SAMPLE_SIZE, SAMPLE_SIZE, true)
        }
        val pixels = IntArray(SAMPLE_SIZE * SAMPLE_SIZE)
        scaled.getPixels(pixels, 0, SAMPLE_SIZE, 0, 0, SAMPLE_SIZE, SAMPLE_SIZE)
        if (scaled !== bitmap) {
            scaled.recycle()
        }
        val dominant = extractDominantColor(pixels, fallbackAccent)
        val palette = computeAmbientPalette(dominant, surfaceColor)
        return AmbientRadialDrawable(palette)
    }

    internal fun isDarkColor(color: Int): Boolean {
        val r = (color ushr 16) and 0xFF
        val g = (color ushr 8) and 0xFF
        val b = color and 0xFF
        val luminance = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
        return luminance < 0.5f
    }

    internal fun rgbToHsv(r: Int, g: Int, b: Int, out: FloatArray) {
        val rf = r / 255f
        val gf = g / 255f
        val bf = b / 255f
        val cMax = max(rf, max(gf, bf))
        val cMin = min(rf, min(gf, bf))
        val delta = cMax - cMin

        val h = when {
            delta == 0f -> 0f
            cMax == rf -> 60f * (((gf - bf) / delta) % 6f)
            cMax == gf -> 60f * (((bf - rf) / delta) + 2f)
            else -> 60f * (((rf - gf) / delta) + 4f)
        }.let { if (it < 0f) it + 360f else it }

        val s = if (cMax == 0f) 0f else delta / cMax
        out[0] = h
        out[1] = s
        out[2] = cMax
    }

    internal fun hsvToRgb(h: Float, s: Float, v: Float): Int {
        val c = v * s
        val x = c * (1f - kotlin.math.abs((h / 60f) % 2f - 1f))
        val m = v - c
        val (rf, gf, bf) = when {
            h < 60f -> Triple(c, x, 0f)
            h < 120f -> Triple(x, c, 0f)
            h < 180f -> Triple(0f, c, x)
            h < 240f -> Triple(0f, x, c)
            h < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        val r = ((rf + m) * 255f).roundToInt().coerceIn(0, 255)
        val g = ((gf + m) * 255f).roundToInt().coerceIn(0, 255)
        val b = ((bf + m) * 255f).roundToInt().coerceIn(0, 255)
        return argb(255, r, g, b)
    }

    private fun argb(a: Int, r: Int, g: Int, b: Int): Int {
        return ((a and 0xFF) shl 24) or ((r and 0xFF) shl 16) or ((g and 0xFF) shl 8) or (b and 0xFF)
    }

    private fun opaque(color: Int): Int = color or (0xFF shl 24)

    private fun withAlpha(color: Int, alpha: Int): Int =
        ((alpha and 0xFF) shl 24) or (color and 0x00FFFFFF)

    /**
     * 自适应尺寸的径向氛围光 Drawable：热点锁定在封面左上方 (24%, 22%)，
     * 半径按画布宽度 78% 动态计算，兼容 720p/1080p/4K 与车机带鱼屏。
     */
    private class AmbientRadialDrawable(
        private val palette: AmbientPalette
    ) : Drawable() {

        private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG)

        override fun onBoundsChange(bounds: Rect) {
            super.onBoundsChange(bounds)
            rebuildShader(bounds)
        }

        private fun rebuildShader(bounds: Rect) {
            val w = bounds.width().toFloat()
            val h = bounds.height().toFloat()
            if (w <= 0f || h <= 0f) {
                paint.shader = null
                return
            }
            val cx = bounds.left + w * 0.24f
            val cy = bounds.top + h * 0.22f
            val radius = (max(w, h) * 0.78f).coerceAtLeast(1f)
            paint.shader = RadialGradient(
                cx,
                cy,
                radius,
                intArrayOf(palette.hotspotColor, palette.midColor, palette.edgeColor),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
        }

        override fun draw(canvas: Canvas) {
            if (paint.shader == null && !bounds.isEmpty) {
                rebuildShader(bounds)
            }
            if (paint.shader != null) {
                canvas.drawRect(bounds, paint)
            }
        }

        override fun setAlpha(alpha: Int) {
            paint.alpha = alpha
            invalidateSelf()
        }

        override fun setColorFilter(colorFilter: ColorFilter?) {
            paint.colorFilter = colorFilter
            invalidateSelf()
        }

        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }
}
