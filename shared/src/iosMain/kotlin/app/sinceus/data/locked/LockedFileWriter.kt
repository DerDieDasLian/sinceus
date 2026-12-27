package app.sinceus.data.locked

import app.sinceus.data.ByteSource
import app.sinceus.data.sync.SyncPrimitives

/**
 * Speichert Fotobücher und Sicherungen mit Passwort geschützt (`.sinceuslock`), im selben
 * Format wie LockedFile.kt in der Android-App. Beide Seiten öffnen die Dateien der anderen.
 * AES-256-GCM und die Zufallsbytes kommen vom System ([SyncPrimitives], CryptoKit).
 */
object LockedFileWriter {
    // Wie auf Android: zweite Empfehlung aus RFC 9106, 64 MiB Speicher, 3 Durchläufe, 4 Spuren
    private const val MEMORY_KIB = 64 * 1024
    private const val ITERATIONS = 3
    private const val PARALLELISM = 4
    private const val SALT_BYTES = 16

    /** Mindestlänge des Passworts, wie auf Android */
    const val MIN_PASSWORD = 8

    const val EXTENSION = "sinceuslock"

    /** Neuer Kopf mit frischem Salt und Nonce-Anfang vom System */
    fun newHeader(kind: LockedFileReader.Kind, crypto: SyncPrimitives): LockedFileReader.Header {
        val salt = crypto.random(SALT_BYTES)
        val prefix = crypto.random(LockedFileReader.PREFIX_BYTES)
        require(salt.size == SALT_BYTES && prefix.size == LockedFileReader.PREFIX_BYTES)
        val raw = LockedFileReader.MAGIC +
            byteArrayOf(LockedFileReader.VERSION.toByte(), kind.id.toByte(), LockedFileReader.KDF_ARGON2ID.toByte()) +
            be32(MEMORY_KIB) + be32(ITERATIONS) +
            byteArrayOf(PARALLELISM.toByte(), SALT_BYTES.toByte()) + salt +
            byteArrayOf(LockedFileReader.CIPHER_AES_GCM_64K.toByte()) + prefix
        return LockedFileReader.Header(kind, MEMORY_KIB, ITERATIONS, PARALLELISM, salt, prefix, raw)
    }

    /**
     * Verschlüsselt [source] und gibt die fertige Datei Stück für Stück an [write]: erst den Kopf,
     * dann Blöcke zu 64 KiB, jeweils mit Länge davor. Der letzte Block ist eigens markiert,
     * damit sich eine abgeschnittene Datei erkennen lässt (auch bei leerem Inhalt gibt es einen).
     */
    fun encrypt(source: ByteSource, header: LockedFileReader.Header, key: ByteArray, crypto: SyncPrimitives, write: (ByteArray) -> Unit) {
        write(header.raw)
        var pos = 0L
        var counter = 0
        while (true) {
            val n = minOf(LockedFileReader.CHUNK.toLong(), source.size - pos).toInt()
            val plain = source.read(pos, n)
            pos += n
            val last = pos >= source.size
            val sealed = crypto.seal(key, LockedFileReader.nonce(header, counter), LockedFileReader.aad(header, last), plain)
            plain.fill(0)
            write(be32(sealed.size))
            write(sealed)
            counter++
            if (last) return
        }
    }

    private fun be32(v: Int) = byteArrayOf((v ushr 24).toByte(), (v ushr 16).toByte(), (v ushr 8).toByte(), v.toByte())
}
