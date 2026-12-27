package app.sinceus.data.locked

/**
 * AES-256-GCM nach NIST SP 800-38D, nur für die Tests. Die App selbst nutzt CryptoKit von Apple
 * (über Swift, siehe aesGcmSeal/aesGcmOpen in SinceUsApp.swift), das im Test-Simulator ohne die
 * Swift-Hülle nicht bereitsteht. So lassen sich Dateien von Android hier trotzdem prüfen.
 */
internal class AesGcm(key: ByteArray) {
    private val aes = Aes256(key)
    private val hHi: Long
    private val hLo: Long

    init {
        val h = ByteArray(16)
        aes.encrypt(h, h)
        hHi = readBe(h, 0)
        hLo = readBe(h, 8)
    }

    /** Entschlüsselt [sealed] (Inhalt plus 16 Bytes Prüfsiegel); null, wenn das Siegel nicht passt */
    fun open(nonce: ByteArray, aad: ByteArray, sealed: ByteArray): ByteArray? {
        require(nonce.size == 12)
        if (sealed.size < TAG) return null
        val length = sealed.size - TAG
        // Erst prüfen, dann entschlüsseln
        val hash = Ghash()
        hash.update(aad, 0, aad.size)
        hash.update(sealed, 0, length)
        hash.lengths(aad.size.toLong(), length.toLong())
        val counter = ByteArray(16)
        nonce.copyInto(counter)
        counter[15] = 1
        val mask = ByteArray(16)
        aes.encrypt(counter, mask)
        val expected = ByteArray(16)
        writeBe(expected, 0, hash.hi)
        writeBe(expected, 8, hash.lo)
        var diff = 0
        for (i in 0 until TAG) diff = diff or ((expected[i].toInt() xor mask[i].toInt()) xor sealed[length + i].toInt())
        if (diff and 0xFF != 0) return null

        val plain = ByteArray(length)
        val stream = ByteArray(16)
        var pos = 0
        while (pos < length) {
            increment(counter)
            aes.encrypt(counter, stream)
            val n = minOf(16, length - pos)
            for (i in 0 until n) plain[pos + i] = (sealed[pos + i].toInt() xor stream[i].toInt()).toByte()
            pos += n
        }
        return plain
    }

    /** Verschlüsselt [plain] und hängt das 16 Bytes lange Prüfsiegel an */
    fun seal(nonce: ByteArray, aad: ByteArray, plain: ByteArray): ByteArray {
        require(nonce.size == 12)
        val length = plain.size
        val sealed = ByteArray(length + TAG)
        val counter = ByteArray(16)
        nonce.copyInto(counter)
        counter[15] = 1
        val mask = ByteArray(16)
        aes.encrypt(counter, mask)
        val stream = ByteArray(16)
        var pos = 0
        while (pos < length) {
            increment(counter)
            aes.encrypt(counter, stream)
            val n = minOf(16, length - pos)
            for (i in 0 until n) sealed[pos + i] = (plain[pos + i].toInt() xor stream[i].toInt()).toByte()
            pos += n
        }
        val hash = Ghash()
        hash.update(aad, 0, aad.size)
        hash.update(sealed, 0, length)
        hash.lengths(aad.size.toLong(), length.toLong())
        val tag = ByteArray(16)
        writeBe(tag, 0, hash.hi)
        writeBe(tag, 8, hash.lo)
        for (i in 0 until TAG) sealed[length + i] = (tag[i].toInt() xor mask[i].toInt()).toByte()
        return sealed
    }

    private fun increment(counter: ByteArray) {
        for (i in 15 downTo 12) {
            counter[i]++
            if (counter[i].toInt() != 0) return
        }
    }

    /** GHASH über Daten, die in 16-Byte-Blöcke aufgefüllt werden */
    private inner class Ghash {
        var hi = 0L
        var lo = 0L

        fun update(data: ByteArray, offset: Int, length: Int) {
            var pos = 0
            val block = ByteArray(16)
            while (pos < length) {
                val n = minOf(16, length - pos)
                if (n == 16) {
                    mix(readBe(data, offset + pos), readBe(data, offset + pos + 8))
                } else {
                    block.fill(0)
                    data.copyInto(block, 0, offset + pos, offset + pos + n)
                    mix(readBe(block, 0), readBe(block, 8))
                }
                pos += n
            }
        }

        fun lengths(aadBytes: Long, textBytes: Long) = mix(aadBytes * 8, textBytes * 8)

        private fun mix(xHi: Long, xLo: Long) {
            multiply(hi xor xHi, lo xor xLo)
        }

        /** (x * H) im Galois-Feld GF(2^128), Bit für Bit wie in SP 800-38D */
        private fun multiply(xHi: Long, xLo: Long) {
            var zHi = 0L
            var zLo = 0L
            var vHi = hHi
            var vLo = hLo
            for (i in 0 until 128) {
                val bit = if (i < 64) (xHi ushr (63 - i)) and 1L else (xLo ushr (127 - i)) and 1L
                if (bit != 0L) {
                    zHi = zHi xor vHi
                    zLo = zLo xor vLo
                }
                val carry = vLo and 1L
                vLo = (vLo ushr 1) or (vHi shl 63)
                vHi = vHi ushr 1
                if (carry != 0L) vHi = vHi xor R
            }
            hi = zHi
            lo = zLo
        }
    }

    companion object {
        private const val TAG = 16
        private const val R = -0x1f00000000000000L // 0xE1 gefolgt von Nullen

        private fun readBe(b: ByteArray, off: Int): Long {
            var r = 0L
            for (i in 0 until 8) r = (r shl 8) or (b[off + i].toLong() and 0xFF)
            return r
        }

        private fun writeBe(b: ByteArray, off: Int, value: Long) {
            for (i in 0 until 8) b[off + i] = (value ushr (56 - 8 * i)).toByte()
        }
    }
}

/** AES mit 256-Bit-Schlüssel, nur Verschlüsseln eines Blocks (mehr braucht GCM nicht) */
internal class Aes256(key: ByteArray) {
    private val roundKeys = IntArray(60)

    init {
        require(key.size == 32)
        for (i in 0 until 8) roundKeys[i] = be32(key, i * 4)
        for (i in 8 until 60) {
            var t = roundKeys[i - 1]
            if (i % 8 == 0) {
                t = subWord(t.rotateLeft(8)) xor (RCON[i / 8 - 1] shl 24)
            } else if (i % 8 == 4) {
                t = subWord(t)
            }
            roundKeys[i] = roundKeys[i - 8] xor t
        }
    }

    fun encrypt(input: ByteArray, output: ByteArray) {
        var s0 = be32(input, 0) xor roundKeys[0]
        var s1 = be32(input, 4) xor roundKeys[1]
        var s2 = be32(input, 8) xor roundKeys[2]
        var s3 = be32(input, 12) xor roundKeys[3]
        for (round in 1 until 14) {
            val k = round * 4
            val t0 = T0[s0 ushr 24] xor T1[(s1 ushr 16) and 0xFF] xor T2[(s2 ushr 8) and 0xFF] xor T3[s3 and 0xFF] xor roundKeys[k]
            val t1 = T0[s1 ushr 24] xor T1[(s2 ushr 16) and 0xFF] xor T2[(s3 ushr 8) and 0xFF] xor T3[s0 and 0xFF] xor roundKeys[k + 1]
            val t2 = T0[s2 ushr 24] xor T1[(s3 ushr 16) and 0xFF] xor T2[(s0 ushr 8) and 0xFF] xor T3[s1 and 0xFF] xor roundKeys[k + 2]
            val t3 = T0[s3 ushr 24] xor T1[(s0 ushr 16) and 0xFF] xor T2[(s1 ushr 8) and 0xFF] xor T3[s2 and 0xFF] xor roundKeys[k + 3]
            s0 = t0
            s1 = t1
            s2 = t2
            s3 = t3
        }
        lastRound(s0, s1, s2, s3, roundKeys[56], output, 0)
        lastRound(s1, s2, s3, s0, roundKeys[57], output, 4)
        lastRound(s2, s3, s0, s1, roundKeys[58], output, 8)
        lastRound(s3, s0, s1, s2, roundKeys[59], output, 12)
    }

    private fun lastRound(a: Int, b: Int, c: Int, d: Int, k: Int, out: ByteArray, off: Int) {
        val v = (SBOX[a ushr 24] shl 24) or (SBOX[(b ushr 16) and 0xFF] shl 16) or
            (SBOX[(c ushr 8) and 0xFF] shl 8) or SBOX[d and 0xFF]
        val w = v xor k
        out[off] = (w ushr 24).toByte()
        out[off + 1] = (w ushr 16).toByte()
        out[off + 2] = (w ushr 8).toByte()
        out[off + 3] = w.toByte()
    }

    private companion object {
        val SBOX = IntArray(256)
        val T0 = IntArray(256)
        val T1 = IntArray(256)
        val T2 = IntArray(256)
        val T3 = IntArray(256)
        val RCON = intArrayOf(0x01, 0x02, 0x04, 0x08, 0x10, 0x20, 0x40)

        init {
            // S-Box aus dem Inversen in GF(2^8) und der affinen Abbildung berechnen
            var p = 1
            var q = 1
            do {
                p = p xor (p shl 1) xor (if (p and 0x80 != 0) 0x1B else 0)
                p = p and 0xFF
                q = q xor (q shl 1)
                q = q xor (q shl 2)
                q = q xor (q shl 4)
                q = q and 0xFF
                if (q and 0x80 != 0) q = q xor 0x09
                val x = q xor rotl8(q, 1) xor rotl8(q, 2) xor rotl8(q, 3) xor rotl8(q, 4)
                SBOX[p] = (x xor 0x63) and 0xFF
            } while (p != 1)
            SBOX[0] = 0x63
            for (i in 0 until 256) {
                val s = SBOX[i]
                val s2 = xtime(s)
                val s3 = s2 xor s
                val t = (s2 shl 24) or (s shl 16) or (s shl 8) or s3
                T0[i] = t
                T1[i] = t.rotateRight(8)
                T2[i] = t.rotateRight(16)
                T3[i] = t.rotateRight(24)
            }
        }

        fun rotl8(x: Int, n: Int) = ((x shl n) or (x ushr (8 - n))) and 0xFF

        fun xtime(x: Int) = ((x shl 1) xor (if (x and 0x80 != 0) 0x1B else 0)) and 0xFF

        fun subWord(w: Int) = (SBOX[w ushr 24] shl 24) or (SBOX[(w ushr 16) and 0xFF] shl 16) or
            (SBOX[(w ushr 8) and 0xFF] shl 8) or SBOX[w and 0xFF]

        fun be32(b: ByteArray, off: Int) = ((b[off].toInt() and 0xFF) shl 24) or ((b[off + 1].toInt() and 0xFF) shl 16) or
            ((b[off + 2].toInt() and 0xFF) shl 8) or (b[off + 3].toInt() and 0xFF)
    }
}
