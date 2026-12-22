package app.sinceus.data.locked

/**
 * Argon2id, Version 1.3, nach RFC 9106. Leitet aus Passwort und Salt den Schlüssel einer
 * geschützten Datei ab, mit denselben Ergebnissen wie Bouncy Castle auf Android.
 * Läuft in einem Faden nacheinander durch alle Spuren; das Ergebnis ist dasselbe wie parallel.
 */
internal object Argon2id {
    private const val VERSION = 0x13
    private const val TYPE_ID = 2
    private const val SYNC_POINTS = 4
    private const val QWORDS = 128
    private const val BLOCK_BYTES = 1024

    fun hash(
        password: ByteArray,
        salt: ByteArray,
        memoryKiB: Int,
        iterations: Int,
        parallelism: Int,
        length: Int,
        secret: ByteArray = ByteArray(0),
        associated: ByteArray = ByteArray(0),
    ): ByteArray {
        require(parallelism >= 1 && iterations >= 1 && memoryKiB >= 8 * parallelism && length >= 4)
        val h0 = Blake2b(64)
            .updateInt(parallelism).updateInt(length).updateInt(memoryKiB).updateInt(iterations)
            .updateInt(VERSION).updateInt(TYPE_ID)
            .updateInt(password.size).update(password)
            .updateInt(salt.size).update(salt)
            .updateInt(secret.size).update(secret)
            .updateInt(associated.size).update(associated)
            .digest()

        val blocks = 4 * parallelism * (memoryKiB / (4 * parallelism))
        val laneLength = blocks / parallelism
        val segmentLength = laneLength / SYNC_POINTS
        val memory = LongArray(blocks * QWORDS)

        // Die ersten beiden Blöcke jeder Spur kommen direkt aus H0
        val seed = ByteArray(BLOCK_BYTES)
        for (lane in 0 until parallelism) {
            for (col in 0..1) {
                variableHash(BLOCK_BYTES, h0 + le32(col) + le32(lane)).copyInto(seed)
                val base = (lane * laneLength + col) * QWORDS
                for (i in 0 until QWORDS) memory[base + i] = readLong(seed, i * 8)
            }
        }

        val state = Work(memory, blocks, laneLength, segmentLength, parallelism, iterations)
        for (pass in 0 until iterations) {
            for (slice in 0 until SYNC_POINTS) {
                for (lane in 0 until parallelism) state.fillSegment(pass, lane, slice)
            }
        }

        // Ergebnis: letzter Block aller Spuren, zusammen mit XOR
        val last = LongArray(QWORDS)
        for (lane in 0 until parallelism) {
            val base = (lane * laneLength + laneLength - 1) * QWORDS
            for (i in 0 until QWORDS) last[i] = last[i] xor memory[base + i]
        }
        val bytes = ByteArray(BLOCK_BYTES)
        for (i in 0 until QWORDS) writeLong(bytes, i * 8, last[i])
        memory.fill(0)
        return variableHash(length, bytes)
    }

    /** H' aus RFC 9106 Abschnitt 3.3: BLAKE2b mit beliebig langer Ausgabe */
    fun variableHash(length: Int, input: ByteArray): ByteArray {
        if (length <= 64) return Blake2b.hash(length, le32(length), input)
        val out = ByteArray(length)
        val rounds = (length + 31) / 32 - 2
        var v = Blake2b.hash(64, le32(length), input)
        v.copyInto(out, 0, 0, 32)
        for (i in 1 until rounds) {
            v = Blake2b.hash(64, v)
            v.copyInto(out, i * 32, 0, 32)
        }
        v = Blake2b.hash(length - 32 * rounds, v)
        v.copyInto(out, rounds * 32)
        return out
    }

    private class Work(
        val memory: LongArray,
        val blocks: Int,
        val laneLength: Int,
        val segmentLength: Int,
        val lanes: Int,
        val passes: Int,
    ) {
        private val r = LongArray(QWORDS)
        private val tmp = LongArray(QWORDS)
        private val zero = LongArray(QWORDS)
        private val input = LongArray(QWORDS)
        private val address = LongArray(QWORDS)

        fun fillSegment(pass: Int, lane: Int, slice: Int) {
            // Argon2id: im ersten Durchlauf die ersten zwei Abschnitte unabhängig von den Daten
            val independent = pass == 0 && slice < SYNC_POINTS / 2
            if (independent) {
                input.fill(0)
                input[0] = pass.toLong()
                input[1] = lane.toLong()
                input[2] = slice.toLong()
                input[3] = blocks.toLong()
                input[4] = passes.toLong()
                input[5] = TYPE_ID.toLong()
            }
            var start = 0
            if (pass == 0 && slice == 0) {
                start = 2
                if (independent) nextAddresses()
            }
            var current = lane * laneLength + slice * segmentLength + start
            var previous = if (current % laneLength == 0) current + laneLength - 1 else current - 1

            for (index in start until segmentLength) {
                if (current % laneLength == 1) previous = current - 1
                val random = if (independent) {
                    if (index % QWORDS == 0) nextAddresses()
                    address[index % QWORDS]
                } else {
                    memory[previous * QWORDS]
                }
                val refLane = if (pass == 0 && slice == 0) lane else ((random ushr 32) % lanes).toInt()
                val refIndex = referenceIndex(pass, slice, index, random and 0xFFFFFFFFL, refLane == lane)
                val reference = refLane * laneLength + refIndex
                compress(previous, reference, current, xorInto = pass != 0)
                previous = current
                current++
            }
        }

        private fun referenceIndex(pass: Int, slice: Int, index: Int, j1: Long, sameLane: Boolean): Int {
            val area: Long = if (pass == 0) {
                if (slice == 0) {
                    (index - 1).toLong()
                } else if (sameLane) {
                    (slice * segmentLength + index - 1).toLong()
                } else {
                    (slice * segmentLength + if (index == 0) -1 else 0).toLong()
                }
            } else {
                if (sameLane) {
                    (laneLength - segmentLength + index - 1).toLong()
                } else {
                    (laneLength - segmentLength + if (index == 0) -1 else 0).toLong()
                }
            }
            var relative = (j1 * j1) ushr 32
            relative = area - 1 - ((area * relative) ushr 32)
            val startPosition = if (pass != 0 && slice != SYNC_POINTS - 1) (slice + 1) * segmentLength else 0
            return ((startPosition + relative) % laneLength).toInt()
        }

        private fun nextAddresses() {
            input[6]++
            // address = G(0, G(0, input))
            mix(zero, 0, input, 0, address, 0, xorInto = false)
            mix(zero, 0, address, 0, address, 0, xorInto = false)
        }

        private fun compress(prev: Int, ref: Int, out: Int, xorInto: Boolean) {
            mix(memory, prev * QWORDS, memory, ref * QWORDS, memory, out * QWORDS, xorInto)
        }

        /** G aus RFC 9106: R = X xor Y, Permutation über Zeilen und Spalten, Ergebnis xor R */
        private fun mix(x: LongArray, xo: Int, y: LongArray, yo: Int, out: LongArray, oo: Int, xorInto: Boolean) {
            for (i in 0 until QWORDS) {
                r[i] = x[xo + i] xor y[yo + i]
                tmp[i] = r[i]
            }
            // Zeilen: je 16 aufeinanderfolgende Wörter
            for (row in 0 until 8) {
                val b = row * 16
                permute(tmp, b, b + 1, b + 2, b + 3, b + 4, b + 5, b + 6, b + 7, b + 8, b + 9, b + 10, b + 11, b + 12, b + 13, b + 14, b + 15)
            }
            // Spalten: je 2 Wörter aus jeder Zeile
            for (col in 0 until 8) {
                val b = col * 2
                permute(
                    tmp, b, b + 1, b + 16, b + 17, b + 32, b + 33, b + 48, b + 49,
                    b + 64, b + 65, b + 80, b + 81, b + 96, b + 97, b + 112, b + 113,
                )
            }
            if (xorInto) {
                for (i in 0 until QWORDS) out[oo + i] = out[oo + i] xor tmp[i] xor r[i]
            } else {
                for (i in 0 until QWORDS) out[oo + i] = tmp[i] xor r[i]
            }
        }

        private fun permute(
            v: LongArray, v0: Int, v1: Int, v2: Int, v3: Int, v4: Int, v5: Int, v6: Int, v7: Int,
            v8: Int, v9: Int, v10: Int, v11: Int, v12: Int, v13: Int, v14: Int, v15: Int,
        ) {
            gb(v, v0, v4, v8, v12)
            gb(v, v1, v5, v9, v13)
            gb(v, v2, v6, v10, v14)
            gb(v, v3, v7, v11, v15)
            gb(v, v0, v5, v10, v15)
            gb(v, v1, v6, v11, v12)
            gb(v, v2, v7, v8, v13)
            gb(v, v3, v4, v9, v14)
        }

        private fun gb(v: LongArray, a: Int, b: Int, c: Int, d: Int) {
            v[a] = fBlaMka(v[a], v[b])
            v[d] = (v[d] xor v[a]).rotateRight(32)
            v[c] = fBlaMka(v[c], v[d])
            v[b] = (v[b] xor v[c]).rotateRight(24)
            v[a] = fBlaMka(v[a], v[b])
            v[d] = (v[d] xor v[a]).rotateRight(16)
            v[c] = fBlaMka(v[c], v[d])
            v[b] = (v[b] xor v[c]).rotateRight(63)
        }

        private fun fBlaMka(x: Long, y: Long): Long = x + y + 2 * (x and 0xFFFFFFFFL) * (y and 0xFFFFFFFFL)
    }
}
