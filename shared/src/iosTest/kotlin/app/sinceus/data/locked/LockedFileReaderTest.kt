package app.sinceus.data.locked

import app.sinceus.data.ArraySource
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Läuft im iPhone-Simulator (ios.yml); die Werte stammen von Bouncy Castle und der Android-App */
class LockedFileReaderTest {
    private fun hex(s: String) = ByteArray(s.length / 2) { s.substring(it * 2, it * 2 + 2).toInt(16).toByte() }
    private fun hex(b: ByteArray) = b.joinToString("") { (it.toInt() and 0xFF).toString(16).padStart(2, '0') }

    @Test
    fun argon2idMatchesRfc9106() {
        val tag = Argon2id.hash(ByteArray(32) { 1 }, ByteArray(16) { 2 }, 32, 3, 4, 32, ByteArray(8) { 3 }, ByteArray(12) { 4 })
        assertEquals("0d640df58d78766c08c037a34a8b53c9d01ef0452d75b65eb52520e96b01e659", hex(tag))
    }

    @Test
    fun blake2bMatchesRfc7693() {
        assertEquals(
            "ba80a53f981c4d0d6a2797b69f12f6e94c212f14685ac4b74b12bb6fdbffa2d1" +
                "7d87c5392aab792dc252d5de4533cc9518d38aa8dbf1925ab92386edd4009923",
            hex(Blake2b.hash(64, "abc".encodeToByteArray())),
        )
    }

    @Test
    fun aesGcmMatchesNist() {
        // SP 800-38D, Testfall 16 (AES-256, mit zusätzlichen Daten)
        val key = hex("feffe9928665731c6d6a8f9467308308feffe9928665731c6d6a8f9467308308")
        val iv = hex("cafebabefacedbaddecaf888")
        val aad = hex("feedfacedeadbeeffeedfacedeadbeefabaddad2")
        val plain = hex(
            "d9313225f88406e5a55909c5aff5269a86a7a9531534f7da2e4c303d8a318a72" +
                "1c3c0c95956809532fcf0e2449a6b525b16aedf5aa0de657ba637b39",
        )
        val sealed = hex(
            "522dc1f099567d07f47f37a32a84427d643a8cdcbfe5c0c97598a2bd2555d1aa" +
                "8cb08e48590dbb3da7b08b1056828838c5f61e6393ba7a0abcc9f662" +
                "76fc6ece0f4e1768cddf8853bb2d551b",
        )
        assertContentEquals(plain, AesGcm(key).open(iv, aad, sealed))
        sealed[3] = (sealed[3].toInt() xor 1).toByte()
        assertNull(AesGcm(key).open(iv, aad, sealed))
    }

    @Test
    fun opensFileFromAndroid() {
        val file = ArraySource(hex(ANDROID_FILE))
        assertTrue(LockedFileReader.isLocked(file))
        val header = LockedFileReader.readHeader(file)
        assertEquals(LockedFileReader.Kind.PHOTOBOOK, header.kind)
        val key = LockedFileReader.deriveKey(header, "Alex & Sam 2025".encodeToByteArray())
        val out = ArrayList<Byte>()
        LockedFileReader.decrypt(file, header, key) { block -> block.forEach(out::add) }
        assertEquals("Since Us, seit dem 15.03.2025", out.toByteArray().decodeToString())
    }

    @Test
    fun wrongPasswordAndDamage() {
        val bytes = hex(ANDROID_FILE)
        val file = ArraySource(bytes)
        val header = LockedFileReader.readHeader(file)
        val wrong = LockedFileReader.deriveKey(header, "Sam & Alex".encodeToByteArray())
        assertFailsWith<LockedFileReader.WrongPasswordException> { LockedFileReader.decrypt(file, header, wrong) {} }
        val key = LockedFileReader.deriveKey(header, "Alex & Sam 2025".encodeToByteArray())
        assertFailsWith<LockedFileReader.LockedFileException> {
            LockedFileReader.decrypt(ArraySource(bytes.copyOf(bytes.size - 3)), header, key) {}
        }
        assertFalse(LockedFileReader.isLocked(ArraySource("PK hallo".encodeToByteArray())))
    }

    private companion object {
        // Mit LockedFile aus der Android-App geschützt (Argon2id 64 KiB, 2 Durchläufe, 2 Spuren)
        const val ANDROID_FILE =
            "53494e434555532d4c4f434b010101000000400000000202108546d3cae676832816635369a54f2f92017adfd41f3898b413" +
                "0000002d03dfad2e9fd1ad02750a98d6c28d4c7cca094f91e0c43737c859833b354b51cb6b850c686b1cb1f932ba300536"
    }
}
