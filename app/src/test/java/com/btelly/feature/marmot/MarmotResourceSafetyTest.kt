package com.btelly.feature.marmot

import com.btelly.feature.marmot.web.MarmotSystemWebViewClient
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody
import okio.Buffer
import okio.BufferedSource
import okio.ForwardingSource
import okio.buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

class MarmotResourceSafetyTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun resolveSafeZipTarget_acceptsNormalRelativePaths() {
        val root = tempFolder.newFolder("tv-web")
        val target = MarmotCloudUpdate.resolveSafeZipTarget(root, "js/cctv/tv2.json")
        assertNotNull(target)
        assertTrue(target!!.canonicalPath.startsWith(root.canonicalPath + File.separator))
    }

    @Test
    fun resolveSafeZipTarget_rejectsTraversalAndAbsolutePaths() {
        val root = tempFolder.newFolder("tv-web-sec")
        assertNull(MarmotCloudUpdate.resolveSafeZipTarget(root, "../escape.txt"))
        assertNull(MarmotCloudUpdate.resolveSafeZipTarget(root, "js/../../escape.txt"))
        assertNull(MarmotCloudUpdate.resolveSafeZipTarget(root, "/etc/passwd"))
        assertNull(MarmotCloudUpdate.resolveSafeZipTarget(root, ""))
        assertNull(MarmotCloudUpdate.resolveSafeZipTarget(root, "   "))
    }

    @Test
    fun wrapResponseStream_closesUnderlyingResponseOnStreamClose() {
        val closed = AtomicBoolean(false)
        val rawBuffer = Buffer().writeUtf8("hello-stream")
        val trackingSource = object : ForwardingSource(rawBuffer) {
            override fun close() {
                closed.set(true)
                super.close()
            }
        }
        val body = object : ResponseBody() {
            override fun contentType() = "text/plain".toMediaType()
            override fun contentLength() = 12L
            override fun source(): BufferedSource = trackingSource.buffer()
        }
        val response = Response.Builder()
            .request(Request.Builder().url("https://example.com/test").build())
            .protocol(Protocol.HTTP_1_1)
            .code(200)
            .message("OK")
            .body(body)
            .build()

        val stream = MarmotSystemWebViewClient.wrapResponseStream(response)
        assertNotNull(stream)
        val text = stream!!.use { it.bufferedReader().readText() }
        assertEquals("hello-stream", text)
        assertTrue("Closing wrapped stream must close OkHttp Response", closed.get())
    }

    @Test
    fun wrapResponseStream_closesImmediatelyOnNon2xx() {
        val closed = AtomicBoolean(false)
        val trackingSource = object : ForwardingSource(Buffer().writeUtf8("err")) {
            override fun close() {
                closed.set(true)
                super.close()
            }
        }
        val body = object : ResponseBody() {
            override fun contentType() = "text/plain".toMediaType()
            override fun contentLength() = 3L
            override fun source(): BufferedSource = trackingSource.buffer()
        }
        val response = Response.Builder()
            .request(Request.Builder().url("https://example.com/404").build())
            .protocol(Protocol.HTTP_1_1)
            .code(404)
            .message("Not Found")
            .body(body)
            .build()

        assertNull(MarmotSystemWebViewClient.wrapResponseStream(response))
        assertTrue("Non-2xx response must be closed immediately", closed.get())
    }
}
