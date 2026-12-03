package com.btelly.feature.player.danmaku.gl

import android.graphics.Bitmap
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import com.btelly.core.common.log.AppLog
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.roundToInt

/**
 * 单条待绘制的 GL 弹幕指令（复用对象池，零帧内 GC 分配）。
 */
internal class GlDanmakuDrawCmd {
    var bitmap: Bitmap? = null
    var x: Float = 0f
    var y: Float = 0f
    var width: Int = 0
    var height: Int = 0
}

internal interface GlDanmakuFrameProvider {
    /**
     * 在 GL 线程采集当前帧待绘制弹幕列表并写入 [outCmds]，返回有效条数与透明度。
     * 注意：快照租约必须在 [releaseFrame] 中成对释放。
     */
    fun acquireFrame(outCmds: ArrayList<GlDanmakuDrawCmd>): AcquiredGlFrame

    fun releaseFrame(frame: AcquiredGlFrame)
}

internal data class AcquiredGlFrame(
    val count: Int,
    val alpha: Float,
    val leaseToken: Any?,
)

/**
 * OpenGL ES 2.0 纹理图集批处理弹幕渲染器。
 *
 * 核心特性：
 * - 单张 2048×1024 RGBA8 纹理图集，新弹幕通过 `GLUtils.texSubImage2D` 局部增量写入；
 * - 整屏所有弹幕合并进单块 Direct FloatBuffer，每帧仅发起 **1 次 `glDrawElements`**；
 * - 坐标整像素对齐 + `GL_NEAREST` 最近邻采样，文字锐利且显著降低弱板 GPU 纹理带宽；
 * - 独立 GLThread 运行，不唤醒 Activity 主线程与 RenderThread。
 */
internal class GlDanmakuRenderer(
    private val frameProvider: GlDanmakuFrameProvider,
    private val onGlFatalError: (Throwable) -> Unit,
) : GLSurfaceView.Renderer {

    companion object {
        private const val TAG = "GlDanmakuRenderer"
        private const val MAX_QUADS = 512
        private const val FLOATS_PER_VERTEX = 4 // x, y, u, v
        private const val VERTICES_PER_QUAD = 4
        private const val INDICES_PER_QUAD = 6

        private const val VERTEX_SHADER = """
            attribute vec2 aPos;
            attribute vec2 aTexCoord;
            uniform vec2 uViewport;
            varying vec2 vTexCoord;
            void main() {
                vec2 ndc = vec2(
                    (aPos.x / uViewport.x) * 2.0 - 1.0,
                    1.0 - (aPos.y / uViewport.y) * 2.0
                );
                gl_Position = vec4(ndc, 0.0, 1.0);
                vTexCoord = aTexCoord;
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform sampler2D uTexture;
            uniform float uAlpha;
            varying vec2 vTexCoord;
            void main() {
                vec4 c = texture2D(uTexture, vTexCoord);
                gl_FragColor = c * uAlpha;
            }
        """
    }

    private val packer = GlAtlasPacker()
    private val cmdPool = ArrayList<GlDanmakuDrawCmd>(128)
    private val vertexData = FloatArray(MAX_QUADS * VERTICES_PER_QUAD * FLOATS_PER_VERTEX)

    private val vertexBuffer: FloatBuffer = ByteBuffer
        .allocateDirect(vertexData.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()

    private val indexBuffer: ShortBuffer = ByteBuffer
        .allocateDirect(MAX_QUADS * INDICES_PER_QUAD * 2)
        .order(ByteOrder.nativeOrder())
        .asShortBuffer()
        .apply {
            val indices = ShortArray(MAX_QUADS * INDICES_PER_QUAD)
            for (q in 0 until MAX_QUADS) {
                val v = q * 4
                val i = q * 6
                indices[i] = v.toShort()
                indices[i + 1] = (v + 1).toShort()
                indices[i + 2] = (v + 2).toShort()
                indices[i + 3] = (v + 2).toShort()
                indices[i + 4] = (v + 1).toShort()
                indices[i + 5] = (v + 3).toShort()
            }
            put(indices)
            position(0)
        }

    private var programId: Int = 0
    private var textureId: Int = 0
    private var aPosLoc: Int = -1
    private var aTexLoc: Int = -1
    private var uViewportLoc: Int = -1
    private var uTextureLoc: Int = -1
    private var uAlphaLoc: Int = -1

    private var surfaceWidth: Int = 1
    private var surfaceHeight: Int = 1
    private var glReady: Boolean = false
    private var fallbackReported: Boolean = false

    @Volatile
    var lastFrameQuadCount: Int = 0
        private set

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        glReady = false
        try {
            programId = createProgram(VERTEX_SHADER, FRAGMENT_SHADER)
            aPosLoc = GLES20.glGetAttribLocation(programId, "aPos")
            aTexLoc = GLES20.glGetAttribLocation(programId, "aTexCoord")
            uViewportLoc = GLES20.glGetUniformLocation(programId, "uViewport")
            uTextureLoc = GLES20.glGetUniformLocation(programId, "uTexture")
            uAlphaLoc = GLES20.glGetUniformLocation(programId, "uAlpha")

            val texIds = IntArray(1)
            GLES20.glGenTextures(1, texIds, 0)
            textureId = texIds[0]
            if (textureId == 0) error("glGenTextures returned 0")

            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textureId)
            // 1:1 整像素弹幕使用 GL_NEAREST：文字边缘更锐利，且显存采样带宽远低于 GL_LINEAR。
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_NEAREST)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_NEAREST)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)

            // 一次性分配 2048×1024 RGBA8 纹理图集，后续仅用 texSubImage2D 局部增量上传。
            GLES20.glTexImage2D(
                GLES20.GL_TEXTURE_2D,
                0,
                GLES20.GL_RGBA,
                packer.atlasWidth,
                packer.atlasHeight,
                0,
                GLES20.GL_RGBA,
                GLES20.GL_UNSIGNED_BYTE,
                null,
            )

            // Android ARGB_8888 Bitmap 为预乘 Alpha：GL_ONE + GL_ONE_MINUS_SRC_ALPHA 防止黑边。
            GLES20.glEnable(GLES20.GL_BLEND)
            GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE_MINUS_SRC_ALPHA)
            GLES20.glDisable(GLES20.GL_DEPTH_TEST)
            GLES20.glDisable(GLES20.GL_CULL_FACE)
            GLES20.glClearColor(0f, 0f, 0f, 0f)

            packer.reset()
            glReady = true
            AppLog.i(TAG, "GL danmaku renderer ready atlas=${packer.atlasWidth}x${packer.atlasHeight} tex=$textureId")
        } catch (t: Throwable) {
            AppLog.e(TAG, "GL init failed, falling back to Canvas: ${t.message}", t)
            reportFatalOnce(t)
        }
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        surfaceWidth = width.coerceAtLeast(1)
        surfaceHeight = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, surfaceWidth, surfaceHeight)
    }

    override fun onDrawFrame(gl: GL10?) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
        if (!glReady) return

        val frame = frameProvider.acquireFrame(cmdPool)
        try {
            val count = frame.count.coerceAtMost(MAX_QUADS)
            if (count <= 0 || frame.alpha <= 0.001f) {
                lastFrameQuadCount = 0
                return
            }

            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textureId)

            var quadCount = 0
            var vOffset = 0
            for (i in 0 until count) {
                val cmd = cmdPool[i]
                val bmp = cmd.bitmap ?: continue
                if (bmp.isRecycled) continue

                val acquired = packer.acquire(bmp, cmd.width, cmd.height)
                val slot = acquired.slot ?: continue
                if (acquired.needsUpload) {
                    GLUtils.texSubImage2D(GLES20.GL_TEXTURE_2D, 0, slot.x, slot.y, bmp)
                }

                // 整像素对齐避免亚像素模糊
                val x0 = cmd.x.roundToInt().toFloat()
                val y0 = cmd.y.roundToInt().toFloat()
                val x1 = x0 + slot.width.toFloat()
                val y1 = y0 + slot.height.toFloat()

                // 0: Top-Left
                vertexData[vOffset++] = x0
                vertexData[vOffset++] = y0
                vertexData[vOffset++] = slot.u0
                vertexData[vOffset++] = slot.v0
                // 1: Bottom-Left
                vertexData[vOffset++] = x0
                vertexData[vOffset++] = y1
                vertexData[vOffset++] = slot.u0
                vertexData[vOffset++] = slot.v1
                // 2: Top-Right
                vertexData[vOffset++] = x1
                vertexData[vOffset++] = y0
                vertexData[vOffset++] = slot.u1
                vertexData[vOffset++] = slot.v0
                // 3: Bottom-Right
                vertexData[vOffset++] = x1
                vertexData[vOffset++] = y1
                vertexData[vOffset++] = slot.u1
                vertexData[vOffset++] = slot.v1

                quadCount++
            }

            lastFrameQuadCount = quadCount
            if (quadCount <= 0) return

            vertexBuffer.position(0)
            vertexBuffer.put(vertexData, 0, vOffset)
            vertexBuffer.position(0)

            GLES20.glUseProgram(programId)
            GLES20.glUniform2f(uViewportLoc, surfaceWidth.toFloat(), surfaceHeight.toFloat())
            GLES20.glUniform1i(uTextureLoc, 0)
            GLES20.glUniform1f(uAlphaLoc, frame.alpha.coerceIn(0f, 1f))

            val strideBytes = FLOATS_PER_VERTEX * 4
            GLES20.glEnableVertexAttribArray(aPosLoc)
            GLES20.glVertexAttribPointer(aPosLoc, 2, GLES20.GL_FLOAT, false, strideBytes, vertexBuffer)

            vertexBuffer.position(2)
            GLES20.glEnableVertexAttribArray(aTexLoc)
            GLES20.glVertexAttribPointer(aTexLoc, 2, GLES20.GL_FLOAT, false, strideBytes, vertexBuffer)

            // 整屏所有弹幕一次 Draw Call 输出
            GLES20.glDrawElements(
                GLES20.GL_TRIANGLES,
                quadCount * INDICES_PER_QUAD,
                GLES20.GL_UNSIGNED_SHORT,
                indexBuffer,
            )

            GLES20.glDisableVertexAttribArray(aPosLoc)
            GLES20.glDisableVertexAttribArray(aTexLoc)
        } catch (t: Throwable) {
            AppLog.e(TAG, "GL draw frame error: ${t.message}", t)
            reportFatalOnce(t)
        } finally {
            for (i in 0 until frame.count.coerceAtMost(cmdPool.size)) {
                cmdPool[i].bitmap = null
            }
            frameProvider.releaseFrame(frame)
        }
    }

    private fun reportFatalOnce(t: Throwable) {
        if (!fallbackReported) {
            fallbackReported = true
            glReady = false
            onGlFatalError(t)
        }
    }

    private fun createProgram(vsSource: String, fsSource: String): Int {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vsSource)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fsSource)
        val prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, vs)
        GLES20.glAttachShader(prog, fs)
        GLES20.glLinkProgram(prog)
        val linkStatus = IntArray(1)
        GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, linkStatus, 0)
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)
        if (linkStatus[0] == 0) {
            val log = GLES20.glGetProgramInfoLog(prog)
            GLES20.glDeleteProgram(prog)
            error("GL program link failed: $log")
        }
        return prog
    }

    private fun compileShader(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        val status = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            val log = GLES20.glGetShaderInfoLog(shader)
            GLES20.glDeleteShader(shader)
            error("GL shader compile failed ($type): $log")
        }
        return shader
    }
}
