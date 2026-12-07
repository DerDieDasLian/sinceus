package app.sinceus.data

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import kotlin.random.Random

class LockedFileTest {
    // Kleine Werte, damit die Tests schnell laufen; die App nutzt LockedFile.DEFAULT_ARGON
    private val fast = LockedFile.Argon(memoryKiB = 64, iterations = 1, parallelism = 1)
    private val password = "richtig gutes Passwort".toCharArray()

    private fun lock(
        data: ByteArray,
        kind: LockedFile.Kind = LockedFile.Kind.PHOTOBOOK,
        pw: CharArray = password,
    ): ByteArray {
        val header = LockedFile.newHeader(kind, fast)
        val key = LockedFile.deriveKey(header, pw)
        return ByteArrayOutputStream().also { out -> LockedFile.seal(out, header, key).use { it.write(data) } }.toByteArray()
    }

    private fun unlock(file: ByteArray, pw: CharArray = password): ByteArray {
        val input = ByteArrayInputStream(file)
        val header = LockedFile.readHeader(input)
        val key = LockedFile.deriveKey(header, pw)
        return LockedFile.open(input, header, key).readBytes()
    }

    @Test
    fun roundTripsAllSizes() {
        val chunk = LockedFile.CHUNK
        listOf(0, 1, 1000, chunk - 1, chunk, chunk + 1, 2 * chunk, 3 * chunk + 17).forEach { size ->
            val data = Random(size).nextBytes(size)
            assertArrayEquals("size $size", data, unlock(lock(data)))
        }
    }

    @Test
    fun writesInSmallPieces() {
        val data = Random(1).nextBytes(3 * LockedFile.CHUNK + 5)
        val header = LockedFile.newHeader(LockedFile.Kind.BACKUP, fast)
        val key = LockedFile.deriveKey(header, password)
        val out = ByteArrayOutputStream()
        LockedFile.seal(out, header, key).use { s ->
            var i = 0
            while (i < data.size) {
                val n = minOf(777, data.size - i)
                s.write(data, i, n)
                i += n
            }
            s.write(byteArrayOf())
        }
        assertArrayEquals(data, unlock(out.toByteArray()))
    }

    @Test
    fun keepsHeaderReadable() {
        val file = lock(byteArrayOf(1, 2, 3), LockedFile.Kind.BACKUP)
        assertTrue(LockedFile.isLocked(file))
        assertTrue(String(file, 0, 12, Charsets.US_ASCII) == "SINCEUS-LOCK")
        val header = LockedFile.readHeader(ByteArrayInputStream(file))
        assertEquals(1, header.version)
        assertEquals(LockedFile.Kind.BACKUP, header.kind)
        assertEquals(fast, header.argon)
        assertEquals(LockedFile.Kind.BACKUP, LockedFile.peekKind(ByteArrayInputStream(file)))
    }

    @Test
    fun usesFreshSaltAndNonceEveryTime() {
        val data = ByteArray(100)
        val a = lock(data)
        val b = lock(data)
        assertFalse(a.contentEquals(b))
    }

    @Test
    fun recognisesOtherFiles() {
        assertFalse(LockedFile.isLocked("PK\u0003\u0004 zip".toByteArray()))
        assertNull(LockedFile.peekKind(ByteArrayInputStream("%PDF-1.7".toByteArray())))
        assertNull(LockedFile.peekKind(ByteArrayInputStream(ByteArray(0))))
    }

    @Test
    fun wrongPasswordFailsAtOnce() {
        val file = lock(Random(2).nextBytes(200_000))
        assertThrows(LockedFile.WrongPasswordException::class.java) { unlock(file, "falsches Passwort".toCharArray()) }
    }

    @Test
    fun changedHeaderIsNoticed() {
        val file = lock(Random(3).nextBytes(1000), LockedFile.Kind.PHOTOBOOK)
        // Inhalt "Fotobuch" in "Sicherung" umschreiben
        file[13] = LockedFile.Kind.BACKUP.id.toByte()
        assertThrows(IOException::class.java) { unlock(file) }
        // Nonce-Anfang (die letzten 8 Bytes des Kopfs) verändern
        val other = lock(Random(3).nextBytes(1000))
        val headerSize = 12 + 1 + 1 + 1 + 4 + 4 + 1 + 1 + 16 + 1 + 8
        other[headerSize - 1] = (other[headerSize - 1] + 1).toByte()
        assertThrows(IOException::class.java) { unlock(other) }
    }

    @Test
    fun changedOrCutContentIsNoticed() {
        val data = Random(4).nextBytes(2 * LockedFile.CHUNK)
        val file = lock(data)
        // Ein Byte im zweiten Block ändern
        val flipped = file.copyOf().also { it[it.size - 5] = (it[it.size - 5].toInt() xor 1).toByte() }
        val e = assertThrows(IOException::class.java) { unlock(flipped) }
        assertFalse(e is LockedFile.WrongPasswordException)
        // Letzten Block abschneiden: der erste Block ist nicht als letzter versiegelt
        val oneBlock = 4 + LockedFile.CHUNK + 16
        val cut = file.copyOf(file.size - oneBlock)
        assertThrows(IOException::class.java) { unlock(cut) }
        // Mitten im Block abschneiden
        assertThrows(IOException::class.java) { unlock(file.copyOf(file.size - 3)) }
        // Etwas anhängen
        assertThrows(IOException::class.java) { unlock(file + byteArrayOf(0)) }
    }

    @Test
    fun refusesExtremeSettings() {
        val file = lock(ByteArray(10))
        // Speicher auf 2 GiB setzen (Bytes 15 bis 18)
        val huge = file.copyOf().also { f -> byteArrayOf(0, 0x20, 0, 0).copyInto(f, 15) }
        assertThrows(IOException::class.java) { LockedFile.readHeader(ByteArrayInputStream(huge)) }
        val newer = file.copyOf().also { it[12] = 2 }
        assertThrows(IOException::class.java) { LockedFile.readHeader(ByteArrayInputStream(newer)) }
    }

    @Test
    fun sameKeyForComposedAndDecomposedUmlauts() {
        val composed = "Grüße 2025".toCharArray()
        val decomposed = "Grüße 2025".toCharArray()
        assertArrayEquals(LockedFile.passwordBytes(composed), LockedFile.passwordBytes(decomposed))
        val file = lock(byteArrayOf(9, 8, 7), pw = composed)
        assertArrayEquals(byteArrayOf(9, 8, 7), unlock(file, decomposed))
    }

    @Test
    fun defaultSettingsWork() {
        val header = LockedFile.newHeader(LockedFile.Kind.BACKUP)
        assertEquals(LockedFile.DEFAULT_ARGON, header.argon)
        val key = LockedFile.deriveKey(header, password)
        assertEquals(32, key.size)
        val out = ByteArrayOutputStream()
        LockedFile.seal(out, header, key.copyOf()).use { it.write(byteArrayOf(42)) }
        val input = ByteArrayInputStream(out.toByteArray())
        assertArrayEquals(byteArrayOf(42), LockedFile.open(input, LockedFile.readHeader(input), key).readBytes())
    }

    @Test
    fun matchesArgon2idReference() {
        // Erwartete Werte aus der Referenz-Implementierung (libargon2 über argon2-cffi), Argon2id v1.3
        val salt = "somesaltsomesalt".toByteArray()
        val a = LockedFile.readHeader(ByteArrayInputStream(headerBytes(salt, 64, 2, 1)))
        assertEquals(
            "1a98fba8e6394425c9bdc333a9c750aaf811df070f5fb4a5788e1cf4db5793a1",
            LockedFile.deriveKey(a, "password".toCharArray()).toHex(),
        )
        val b = LockedFile.readHeader(ByteArrayInputStream(headerBytes(salt, 256, 3, 4)))
        assertEquals(
            "ac9d176094dc6256bb7ba90404fe5575204b1d6dafdfe1ce4caf177fd9618b45",
            LockedFile.deriveKey(b, "Grüße".toCharArray()).toHex(),
        )
    }

    private fun ByteArray.toHex() = joinToString("") { "%02x".format(it) }

    private fun headerBytes(salt: ByteArray, m: Int, t: Int, p: Int): ByteArray {
        val out = ByteArrayOutputStream()
        java.io.DataOutputStream(out).apply {
            write("SINCEUS-LOCK".toByteArray(Charsets.US_ASCII))
            writeByte(1); writeByte(2); writeByte(1)
            writeInt(m); writeInt(t); writeByte(p)
            writeByte(salt.size); write(salt)
            writeByte(1)
            write(ByteArray(8))
        }
        return out.toByteArray()
    }
}
