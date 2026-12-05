// BTelly - Copyright (C) 2026 qaqmin <https://github.com/qaqmin/btelly>
package com.btelly

import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Internal provenance verification module (anti-tamper / authorship watermark).
 * Original Author: qaqmin
 * Official Repository: https://github.com/qaqmin/btelly
 * Codeberg Mirror: https://codeberg.org/min09577/btelly
 */
object SignatureMark {
    const val AUTHOR = "qaqmin"
    const val REPO_URL = "https://github.com/qaqmin/btelly"
    const val MIRROR_URL = "https://codeberg.org/min09577/btelly"

    private val K1 = byteArrayOf(0x71.toByte(), 0x61.toByte(), 0x71.toByte(), 0x6D.toByte(), 0x69.toByte(), 0x6E.toByte(), 0x21.toByte(), 0x23.toByte())
    private val K2 = byteArrayOf(0x42.toByte(), 0x54.toByte(), 0x65.toByte(), 0x6C.toByte(), 0x6C.toByte(), 0x79.toByte(), 0x32.toByte(), 0x36.toByte())
    private val S1 = byteArrayOf(0x7F.toByte(), 0xF3.toByte(), 0x4E.toByte(), 0xEB.toByte(), 0xAA.toByte(), 0x77.toByte(), 0xE9.toByte(), 0x29.toByte(), 0x03.toByte(), 0x6B.toByte(), 0xB7.toByte(), 0x1A.toByte(), 0x9F.toByte(), 0x80.toByte(), 0x41.toByte(), 0x97.toByte())
    private val S2 = byteArrayOf(0x4D.toByte(), 0xF6.toByte(), 0x10.toByte(), 0x3A.toByte(), 0x54.toByte(), 0x60.toByte(), 0x09.toByte(), 0xC8.toByte(), 0x13.toByte(), 0xD8.toByte(), 0xD7.toByte(), 0x8D.toByte(), 0xAF.toByte(), 0xF9.toByte(), 0xEA.toByte(), 0xAF.toByte(), 0x25.toByte(), 0xF8.toByte(), 0x76.toByte(), 0xD4.toByte(), 0x95.toByte(), 0xCC.toByte(), 0x8C.toByte())

    private fun key(): SecretKeySpec {
        val full = ByteArray(16)
        K1.copyInto(full, 0)
        K2.copyInto(full, 8)
        return SecretKeySpec(full, "AES")
    }

    private fun dec(data: ByteArray, ivSeed: Byte): String = try {
        val cipher = Cipher.getInstance("AES/CTR/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(), IvParameterSpec(ByteArray(16) { ivSeed }))
        String(cipher.doFinal(data), Charsets.UTF_8).trim('\u0000')
    } catch (_: Exception) { "" }

    fun mark(): String = dec(S1, 0x11) + dec(S2, 0x22)

    fun verify(): Boolean = mark() == "$AUTHOR|$REPO_URL"
}
