package app.sinceus.data.locked

import app.sinceus.data.ByteSource
import app.sinceus.data.sync.SyncPrimitives

/**
 * Öffnet mit Passwort geschützte Dateien (`.sinceuslock`) auf dem iPhone. Das Format beschreibt
 * LockedFile.kt in der Android-App; hier gibt es das Lesen mit denselben Prüfungen.
 * Geschützt gespeichert wird mit [LockedFileWriter]. AES-256-GCM kommt aus CryptoKit von Apple
 * ([SyncPrimitives], wie beim Abgleich); nur Argon2id ist eigener Code, weil es das im System nicht gibt.
 */
object LockedFileReader {
    internal val MAGIC = "SINCEUS-LOCK".encodeToByteArray()
    internal const val VERSION = 1
    internal const val KDF_ARGON2ID = 1
    internal const val CIPHER_AES_GCM_64K = 1
    internal const val PREFIX_BYTES = 8
    internal const val KEY_BYTES = 32
    private const val TAG_BYTES = 16
    internal const val CHUNK = 64 * 1024

    // Obergrenzen wie auf Android, damit eine präparierte Datei das Gerät nicht lahmlegt
    private const val MAX_MEMORY_KIB = 256 * 1024
    private const val MAX_ITERATIONS = 16
    private const val MAX_PARALLELISM = 16

    enum class Kind(val id: Int) { PHOTOBOOK(1), BACKUP(2) }

    class Header internal constructor(
        val kind: Kind,
        internal val memoryKiB: Int,
        internal val iterations: Int,
        internal val parallelism: Int,
        internal val salt: ByteArray,
        internal val prefix: ByteArray,
        internal val raw: ByteArray,
    )

    /** Keine (unterstützte) geschützte Datei, oder sie ist beschädigt */
    open class LockedFileException(message: String) : Exception(message)

    /** Falsches Passwort oder eine veränderte Datei; beides lässt sich nicht unterscheiden */
    class WrongPasswordException : LockedFileException("wrong password or damaged file")

    /** true, wenn die Datei mit der Kennung einer geschützten Datei beginnt */
    fun isLocked(source: ByteSource): Boolean =
        source.size >= MAGIC.size && source.read(0, MAGIC.size).contentEquals(MAGIC)

    /** Liest den Kopf; wirft [LockedFileException], wenn es keine (unterstützte) geschützte Datei ist */
    fun readHeader(source: ByteSource): Header {
        var pos = 0L
        val raw = ArrayList<Byte>()
        fun bytes(n: Int): ByteArray {
            if (pos + n > source.size) throw LockedFileException("file too short")
            return source.read(pos, n).also {
                pos += n
                it.forEach(raw::add)
            }
        }
        fun byte() = bytes(1)[0].toInt() and 0xFF
        fun int() = bytes(4).let { b -> b.fold(0) { acc, x -> (acc shl 8) or (x.toInt() and 0xFF) } }

        if (!bytes(MAGIC.size).contentEquals(MAGIC)) throw LockedFileException("not a locked Since Us file")
        if (byte() != VERSION) throw LockedFileException("unsupported version")
        val kind = byte().let { id -> Kind.entries.firstOrNull { it.id == id } } ?: throw LockedFileException("unknown content")
        if (byte() != KDF_ARGON2ID) throw LockedFileException("unknown key derivation")
        val memory = int()
        val iterations = int()
        val parallelism = byte()
        if (parallelism !in 1..MAX_PARALLELISM || iterations !in 1..MAX_ITERATIONS || memory !in 8 * parallelism..MAX_MEMORY_KIB) {
            throw LockedFileException("unsupported key derivation settings")
        }
        val saltSize = byte()
        if (saltSize !in 16..64) throw LockedFileException("bad salt")
        val salt = bytes(saltSize)
        if (byte() != CIPHER_AES_GCM_64K) throw LockedFileException("unknown cipher")
        val prefix = bytes(PREFIX_BYTES)
        return Header(kind, memory, iterations, parallelism, salt, prefix, raw.toByteArray())
    }

    /**
     * Leitet den Schlüssel ab. [password] sind die UTF-8-Bytes des Passworts in Unicode-Form NFC
     * (wie auf Android). Dauert gewollt eine bis wenige Sekunden.
     */
    fun deriveKey(header: Header, password: ByteArray): ByteArray =
        Argon2id.hash(password, header.salt, header.memoryKiB, header.iterations, header.parallelism, KEY_BYTES)

    /**
     * Entschlüsselt den Inhalt nach dem Kopf und gibt ihn Block für Block an [write].
     * Wirft [WrongPasswordException], wenn schon der erste Block nicht passt, und
     * [LockedFileException] bei später veränderten, vertauschten oder abgeschnittenen Blöcken.
     * Erst wenn die Funktion ohne Fehler endet, ist die ganze Datei geprüft.
     */
    fun decrypt(source: ByteSource, header: Header, key: ByteArray, crypto: SyncPrimitives, write: (ByteArray) -> Unit) {
        var pos = header.raw.size.toLong()
        var counter = 0
        while (true) {
            if (pos + 4 > source.size) throw LockedFileException(if (counter == 0) "file too short" else "file truncated")
            val length = source.read(pos, 4).fold(0) { acc, x -> (acc shl 8) or (x.toInt() and 0xFF) }
            pos += 4
            if (length !in TAG_BYTES..CHUNK + TAG_BYTES) throw LockedFileException("bad block")
            if (pos + length > source.size) throw LockedFileException("file truncated")
            val block = source.read(pos, length)
            pos += length
            // Volle Blöcke erst als „nicht letzter Block“ prüfen, alles andere als letzter
            if (length == CHUNK + TAG_BYTES) {
                val plain = crypto.open(key, nonce(header, counter), aad(header, last = false), block)
                if (plain != null) {
                    write(plain)
                    counter++
                    continue
                }
            }
            val plain = crypto.open(key, nonce(header, counter), aad(header, last = true), block)
                ?: throw if (counter == 0) WrongPasswordException() else LockedFileException("damaged block")
            if (pos != source.size) throw LockedFileException("data after last block")
            write(plain)
            return
        }
    }

    internal fun nonce(header: Header, counter: Int): ByteArray =
        header.prefix + byteArrayOf((counter ushr 24).toByte(), (counter ushr 16).toByte(), (counter ushr 8).toByte(), counter.toByte())

    internal fun aad(header: Header, last: Boolean): ByteArray = header.raw + byteArrayOf(if (last) 1 else 0)
}
