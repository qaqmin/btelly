// BTelly - Copyright (C) 2026 qaqmin <https://github.com/qaqmin/btelly>
package com.btelly

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SignatureMarkTest {
    @Test
    fun testProvenanceMarkVerifies() {
        assertEquals("qaqmin", SignatureMark.AUTHOR)
        assertEquals("https://github.com/qaqmin/btelly", SignatureMark.REPO_URL)
        assertEquals("https://codeberg.org/min09577/btelly", SignatureMark.MIRROR_URL)
        assertEquals("qaqmin|https://github.com/qaqmin/btelly", SignatureMark.mark())
        assertTrue(SignatureMark.verify())
    }
}
