package app.sinceus.data.sync

import app.sinceus.data.ArraySource
import app.sinceus.data.Moment
import app.sinceus.data.Person
import app.sinceus.data.Relationship
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/** Gemeinsamer Abgleich; die festen Werte stammen aus Sync.kt der Android-App */
class SyncCoreTest {
    private object JavaPrimitives : SyncPrimitives {
        private fun cipher(mode: Int, key: ByteArray, nonce: ByteArray, aad: ByteArray) =
            Cipher.getInstance("AES/GCM/NoPadding").apply {
                init(mode, SecretKeySpec(key, "AES"), GCMParameterSpec(128, nonce))
                updateAAD(aad)
            }

        override fun seal(key: ByteArray, nonce: ByteArray, aad: ByteArray, plain: ByteArray): ByteArray =
            cipher(Cipher.ENCRYPT_MODE, key, nonce, aad).doFinal(plain)

        override fun open(key: ByteArray, nonce: ByteArray, aad: ByteArray, sealed: ByteArray): ByteArray? =
            runCatching { cipher(Cipher.DECRYPT_MODE, key, nonce, aad).doFinal(sealed) }.getOrNull()

        override fun sha256(data: ByteArray): ByteArray = MessageDigest.getInstance("SHA-256").digest(data)

        override fun random(size: Int): ByteArray = ByteArray(size).also { SecureRandom().nextBytes(it) }
    }

    private val crypto = SyncCrypto(JavaPrimitives)
    private val key = ByteArray(32) { it.toByte() }

    private fun hex(s: String) = ByteArray(s.length / 2) { s.substring(it * 2, it * 2 + 2).toInt(16).toByte() }

    @Test
    fun opensFileFromAndroid() {
        val file = ArraySource(
            hex(
                "53494e434555532d53594e433182397a34abdc4203d9869c7d3bb7db390000002b7d5b303f342f45d707f665d6ad27800b66" +
                    "a4ecb47bf5564448924ee72d7c8df17e2fc55d09ce04ed81c156",
            ),
        )
        assertTrue(crypto.isSyncFile(file))
        assertTrue(crypto.belongsTo(file, key))
        val out = ByteArrayOutputStream()
        crypto.decrypt(file, key) { out.write(it) }
        assertEquals("Alex & Sam, seit 15.03.2025", out.toString(Charsets.UTF_8))
        assertTrue(runCatching { crypto.decrypt(file, ByteArray(32)) {} }.isFailure)
    }

    @Test
    fun roundTripAllSizes() {
        for (size in listOf(0, 1, 65_536, 65_537, 200_000)) {
            val plain = ByteArray(size) { (it * 7).toByte() }
            val sealed = ByteArrayOutputStream()
            crypto.encrypt(ArraySource(plain), key) { sealed.write(it) }
            val out = ByteArrayOutputStream()
            crypto.decrypt(ArraySource(sealed.toByteArray()), key) { out.write(it) }
            assertContentEquals(plain, out.toByteArray())
            if (size > 0) {
                val cut = ArraySource(sealed.toByteArray().copyOf(sealed.size() - 1))
                assertTrue(runCatching { crypto.decrypt(cut, key) {} }.isFailure)
            }
        }
    }

    @Test
    fun pairingCode() {
        // So schreibt die Android-App den Code (Base64 URL-sicher ohne Auffüllen)
        val android = "sinceus:pair:1:AAECAwQFBgcICQoLDA0ODxAREhMUFRYXGBkaGxwdHh8"
        assertEquals(android, PairingCode.text(key))
        assertContentEquals(key, PairingCode.key("Mein Code: $android, bis bald"))
        assertNull(PairingCode.key("sinceus:pair:1:AAEC"))
        assertNull(PairingCode.key("hallo"))
    }

    @Test
    fun codecRoundTrip() {
        val data = SyncData(
            people = listOf(Person("p1", "Alex", "they", LocalDate(1999, 3, 1), updatedAt = 5)),
            relationships = listOf(Relationship(id = "r1", members = listOf("p1", "p2"), startDate = LocalDate(2025, 3, 15))),
            moments = listOf(
                Moment(id = "m1", title = "Erstes Date", date = LocalDate(2025, 3, 15), photos = listOf("/x/moments/m1_1_0.jpg"), updatedAt = 3),
            ),
            deleted = mapOf("m9" to 123L),
            from = "p1",
        )
        val back = SyncCodec.decode(SyncCodec.encode(data))
        assertEquals(data.people, back.people)
        assertEquals(data.relationships, back.relationships)
        assertEquals(listOf("m1_1_0.jpg"), back.moments.single().photos)
        assertEquals(data.deleted, back.deleted)
        assertEquals("p1", back.from)
    }

    @Test
    fun newerMomentWinsAndDeletedStaysDeleted() {
        val day = LocalDate(2025, 3, 15)
        val local = listOf(Moment(id = "a", title = "alt", date = day, updatedAt = 1), Moment(id = "b", title = "b", date = day, updatedAt = 1))
        val remote = SyncData(
            people = emptyList(),
            relationships = emptyList(),
            moments = listOf(Moment(id = "a", title = "neu", date = day, updatedAt = 2), Moment(id = "c", title = "c", date = day, updatedAt = 1)),
            deleted = mapOf("b" to 5L),
            from = null,
        )
        val result = SyncMerge.merge(emptyList(), emptyList(), local, emptyMap(), remote, now = 10)
        assertEquals(listOf("neu", "c"), result.moments.sortedBy { it.id }.map { it.title })
        assertEquals(1, result.added)
        assertEquals(1, result.changed)
        assertEquals(1, result.removed)
    }
}
