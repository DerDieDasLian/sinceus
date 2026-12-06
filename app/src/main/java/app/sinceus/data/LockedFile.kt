package app.sinceus.data

import org.bouncycastle.crypto.generators.Argon2BytesGenerator
import org.bouncycastle.crypto.params.Argon2Parameters
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.EOFException
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.security.GeneralSecurityException
import java.security.SecureRandom
import java.text.Normalizer
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Mit Passwort geschützte Dateien (Fotobuch oder Sicherung), Endung `.sinceuslock`.
 * Alles passiert auf dem Handy, ohne Konto und ohne Internet.
 *
 * Aufbau, alle Zahlen Big Endian. Der Kopf steht offen in der Datei, damit spätere Versionen
 * (und andere Plattformen) sie mit denselben Werten wieder öffnen können:
 *
 * | Bytes | Inhalt                                                       |
 * |-------|--------------------------------------------------------------|
 * | 12    | "SINCEUS-LOCK" (ASCII)                                       |
 * | 1     | Formatversion, zurzeit 1                                     |
 * | 1     | Inhalt: 1 = Fotobuch (PDF), 2 = Sicherung (ZIP)              |
 * | 1     | Schlüsselableitung: 1 = Argon2id Version 1.3 (RFC 9106)      |
 * | 4     | Argon2-Speicher in KiB                                       |
 * | 4     | Argon2-Durchläufe                                            |
 * | 1     | Argon2-Parallelität                                          |
 * | 1     | Länge des Salts, danach das Salt (zufällig, 16 Bytes)        |
 * | 1     | Verschlüsselung: 1 = AES-256-GCM in Blöcken zu 64 KiB        |
 * | 8     | zufälliger Nonce-Anfang                                      |
 *
 * Danach folgen Blöcke aus Länge (4 Bytes) und verschlüsseltem Inhalt mit 16 Bytes Prüfsiegel.
 * Der Schlüssel (32 Bytes) entsteht mit Argon2id aus dem Passwort (Unicode NFC, UTF-8) und dem Salt.
 * Die Nonce eines Blocks ist der Nonce-Anfang plus Blocknummer (4 Bytes, ab 0). Als zusätzliche
 * geprüfte Daten fließen der ganze Kopf und ein Byte "letzter Block ja (1) oder nein (0)" ein.
 * So fällt jede Änderung am Kopf oder Inhalt, jedes Vertauschen und jedes Abschneiden auf.
 * Alle Blöcke außer dem letzten enthalten genau 64 KiB.
 */
object LockedFile {
    const val EXTENSION = "sinceuslock"
    const val MIME = "application/octet-stream"
    const val MIN_PASSWORD = 8

    private val MAGIC = "SINCEUS-LOCK".toByteArray(Charsets.US_ASCII)
    private const val VERSION = 1
    private const val KDF_ARGON2ID = 1
    private const val CIPHER_AES_GCM_64K = 1
    private const val SALT_BYTES = 16
    private const val PREFIX_BYTES = 8
    private const val KEY_BYTES = 32
    private const val TAG_BITS = 128
    internal const val CHUNK = 64 * 1024

    /** So viele Bytes reichen, um eine geschützte Datei zu erkennen */
    val MAGIC_SIZE = MAGIC.size

    enum class Kind(val id: Int) { PHOTOBOOK(1), BACKUP(2) }

    data class Argon(val memoryKiB: Int, val iterations: Int, val parallelism: Int)

    /** Zweite Empfehlung aus RFC 9106: 64 MiB Speicher, 3 Durchläufe, 4 Spuren */
    val DEFAULT_ARGON = Argon(memoryKiB = 64 * 1024, iterations = 3, parallelism = 4)

    // Obergrenzen beim Öffnen, damit eine präparierte Datei das Handy nicht lahmlegt
    private const val MAX_MEMORY_KIB = 256 * 1024
    private const val MAX_ITERATIONS = 16
    private const val MAX_PARALLELISM = 16

    class Header internal constructor(
        val version: Int,
        val kind: Kind,
        val argon: Argon,
        internal val salt: ByteArray,
        internal val prefix: ByteArray,
        /** Der Kopf genau so, wie er in der Datei steht (wird bei jedem Block mitgeprüft) */
        internal val raw: ByteArray,
    )

    /** Falsches Passwort oder eine veränderte bzw. kaputte Datei; beides lässt sich nicht unterscheiden */
    class WrongPasswordException : IOException("wrong password or damaged file")

    /** true, wenn [head] (die ersten Bytes einer Datei) zu einer geschützten Datei von Since Us gehört */
    fun isLocked(head: ByteArray): Boolean =
        head.size >= MAGIC.size && head.copyOfRange(0, MAGIC.size).contentEquals(MAGIC)

    /** Liest nur den Anfang von [input], ohne ihn zu schließen; null = keine geschützte Datei */
    fun peekKind(input: InputStream): Kind? = runCatching { readHeader(input).kind }.getOrNull()

    fun fileName(base: String) = "$base.$EXTENSION"

    /** Neuer Kopf mit frischem Salt und Nonce-Anfang */
    fun newHeader(kind: Kind, argon: Argon = DEFAULT_ARGON, random: SecureRandom = SecureRandom()): Header {
        val salt = ByteArray(SALT_BYTES).also(random::nextBytes)
        val prefix = ByteArray(PREFIX_BYTES).also(random::nextBytes)
        val raw = ByteArrayOutputStream().also { bytes ->
            DataOutputStream(bytes).apply {
                write(MAGIC)
                writeByte(VERSION)
                writeByte(kind.id)
                writeByte(KDF_ARGON2ID)
                writeInt(argon.memoryKiB)
                writeInt(argon.iterations)
                writeByte(argon.parallelism)
                writeByte(salt.size)
                write(salt)
                writeByte(CIPHER_AES_GCM_64K)
                write(prefix)
                flush()
            }
        }.toByteArray()
        return Header(VERSION, kind, argon, salt, prefix, raw)
    }

    /** Liest den Kopf; wirft eine IOException, wenn es keine (unterstützte) geschützte Datei ist */
    fun readHeader(input: InputStream): Header {
        val raw = ByteArrayOutputStream()
        val data = DataInputStream(input)
        fun bytes(n: Int) = ByteArray(n).also { data.readFully(it); raw.write(it) }
        fun byte() = bytes(1)[0].toInt() and 0xFF
        fun int() = ByteBuffer.wrap(bytes(4)).int
        try {
            if (!bytes(MAGIC.size).contentEquals(MAGIC)) throw IOException("not a locked Since Us file")
            val version = byte()
            if (version != VERSION) throw IOException("unsupported version $version")
            val kind = byte().let { id -> Kind.entries.firstOrNull { it.id == id } } ?: throw IOException("unknown content")
            if (byte() != KDF_ARGON2ID) throw IOException("unknown key derivation")
            val argon = Argon(memoryKiB = int(), iterations = int(), parallelism = byte())
            if (argon.parallelism !in 1..MAX_PARALLELISM ||
                argon.iterations !in 1..MAX_ITERATIONS ||
                argon.memoryKiB !in 8 * argon.parallelism..MAX_MEMORY_KIB
            ) {
                throw IOException("unsupported key derivation settings")
            }
            val saltSize = byte()
            if (saltSize !in 16..64) throw IOException("bad salt")
            val salt = bytes(saltSize)
            if (byte() != CIPHER_AES_GCM_64K) throw IOException("unknown cipher")
            val prefix = bytes(PREFIX_BYTES)
            return Header(version, kind, argon, salt, prefix, raw.toByteArray())
        } catch (_: EOFException) {
            throw IOException("file too short")
        }
    }

    /** Leitet den Schlüssel mit Argon2id ab. Dauert gewollt etwa eine bis wenige Sekunden. */
    fun deriveKey(header: Header, password: CharArray): ByteArray {
        val pw = passwordBytes(password)
        try {
            val params = Argon2Parameters.Builder(Argon2Parameters.ARGON2_id)
                .withVersion(Argon2Parameters.ARGON2_VERSION_13)
                .withSalt(header.salt)
                .withMemoryAsKB(header.argon.memoryKiB)
                .withIterations(header.argon.iterations)
                .withParallelism(header.argon.parallelism)
                .build()
            val key = ByteArray(KEY_BYTES)
            Argon2BytesGenerator().apply { init(params) }.generateBytes(pw, key)
            return key
        } finally {
            pw.fill(0)
        }
    }

    /** Gleiche Passwörter ergeben auf jedem Gerät dieselben Bytes, egal wie die Tastatur Umlaute zusammensetzt */
    internal fun passwordBytes(password: CharArray): ByteArray =
        Normalizer.normalize(String(password), Normalizer.Form.NFC).toByteArray(Charsets.UTF_8)

    /**
     * Schreibt den Kopf nach [out] und liefert einen Stream, der alles Geschriebene verschlüsselt.
     * Erst [OutputStream.close] schreibt den letzten Block; ohne close ist die Datei unvollständig.
     * Beim Schließen wird [key] mit Nullen überschrieben.
     */
    fun seal(out: OutputStream, header: Header, key: ByteArray): OutputStream {
        out.write(header.raw)
        return SealingStream(DataOutputStream(out), header, key)
    }

    /**
     * Liest den Inhalt nach dem Kopf (siehe [readHeader]) und entschlüsselt ihn. Wirft beim Lesen
     * [WrongPasswordException], wenn schon der erste Block nicht passt, und eine IOException bei
     * später veränderten, vertauschten oder abgeschnittenen Blöcken. Erst wenn der Stream bis zum
     * Ende (-1) gelesen wurde, ist die ganze Datei geprüft.
     */
    fun open(input: InputStream, header: Header, key: ByteArray): InputStream =
        OpeningStream(DataInputStream(input), header, key)

    private fun cipher(mode: Int, key: ByteArray, header: Header, counter: Int, last: Boolean): Cipher {
        val nonce = ByteBuffer.allocate(12).put(header.prefix).putInt(counter).array()
        return Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(mode, SecretKeySpec(key, "AES"), GCMParameterSpec(TAG_BITS, nonce))
            updateAAD(header.raw)
            updateAAD(byteArrayOf(if (last) 1 else 0))
        }
    }

    private class SealingStream(
        private val out: DataOutputStream,
        private val header: Header,
        private val key: ByteArray,
    ) : OutputStream() {
        private val buffer = ByteArray(CHUNK)
        private var filled = 0
        private var counter = 0
        private var closed = false

        override fun write(b: Int) = write(byteArrayOf(b.toByte()), 0, 1)

        override fun write(b: ByteArray, off: Int, len: Int) {
            if (closed) throw IOException("closed")
            var offset = off
            var left = len
            while (left > 0) {
                // Ein voller Block wird erst verschlüsselt, wenn noch mehr kommt: sonst wäre er der letzte
                if (filled == CHUNK) block(last = false)
                val n = minOf(left, CHUNK - filled)
                System.arraycopy(b, offset, buffer, filled, n)
                filled += n
                offset += n
                left -= n
            }
        }

        private fun block(last: Boolean) {
            val sealed = cipher(Cipher.ENCRYPT_MODE, key, header, counter, last).doFinal(buffer, 0, filled)
            out.writeInt(sealed.size)
            out.write(sealed)
            counter++
            filled = 0
        }

        override fun flush() = out.flush()

        override fun close() {
            if (closed) return
            closed = true
            try {
                block(last = true)
                out.flush()
            } finally {
                buffer.fill(0)
                key.fill(0)
                out.close()
            }
        }
    }

    private class OpeningStream(
        private val input: DataInputStream,
        private val header: Header,
        private val key: ByteArray,
    ) : InputStream() {
        private var current = ByteArray(0)
        private var pos = 0
        private var counter = 0
        private var done = false

        /** Lädt den nächsten Block; false = Ende der Datei */
        private fun next(): Boolean {
            if (done) return false
            val length = try {
                input.readInt()
            } catch (_: EOFException) {
                throw if (counter == 0) IOException("file too short") else IOException("file truncated")
            }
            if (length !in TAG_BITS / 8..CHUNK + TAG_BITS / 8) throw IOException("bad block")
            val block = ByteArray(length)
            try {
                input.readFully(block)
            } catch (_: EOFException) {
                throw IOException("file truncated")
            }
            // Volle Blöcke erst als „nicht letzter Block“ prüfen, alles andere als letzter
            if (length == CHUNK + TAG_BITS / 8) {
                val plain = tryOpen(block, last = false)
                if (plain != null) {
                    current = plain
                    pos = 0
                    counter++
                    return true
                }
            }
            val plain = tryOpen(block, last = true)
                ?: throw if (counter == 0) WrongPasswordException() else IOException("damaged block")
            if (input.read() != -1) throw IOException("data after last block")
            current = plain
            pos = 0
            counter++
            done = true
            return plain.isNotEmpty()
        }

        private fun tryOpen(block: ByteArray, last: Boolean): ByteArray? = try {
            cipher(Cipher.DECRYPT_MODE, key, header, counter, last).doFinal(block)
        } catch (_: GeneralSecurityException) {
            null
        }

        override fun read(): Int {
            while (pos >= current.size) if (!next()) return -1
            return current[pos++].toInt() and 0xFF
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            if (len == 0) return 0
            while (pos >= current.size) if (!next()) return -1
            val n = minOf(len, current.size - pos)
            System.arraycopy(current, pos, b, off, n)
            pos += n
            return n
        }

        override fun available(): Int = current.size - pos

        override fun close() = input.close()
    }
}
