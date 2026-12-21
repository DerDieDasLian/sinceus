package app.sinceus.data

/**
 * Schreibt eine einfache ZIP-Datei ohne Kompression (Fotos sind schon komprimiert) Stück für
 * Stück an [out]. Android und [ZipReader] lesen sie wie jede andere Sicherung.
 */
class ZipWriter(private val out: (ByteArray) -> Unit) {
    private class Entry(val name: ByteArray, val crc: Int, val size: Int, val offset: Int)

    private val entries = mutableListOf<Entry>()
    private var written = 0

    fun add(name: String, bytes: ByteArray) {
        val entry = Entry(name.encodeToByteArray(), crc32(bytes), bytes.size, written)
        emit(Bytes().int(0x04034b50).short(VERSION).common(entry).bytes(entry.name))
        emit(bytes)
        entries += entry
    }

    /** Inhaltsverzeichnis am Ende schreiben; danach ist die Datei fertig */
    fun finish() {
        val start = written
        entries.forEach { e ->
            emit(
                Bytes().int(0x02014b50).short(VERSION).short(VERSION).common(e)
                    .short(0) // Kommentar
                    .short(0) // Datenträger
                    .short(0) // interne Merkmale
                    .int(0) // externe Merkmale
                    .int(e.offset)
                    .bytes(e.name),
            )
        }
        val size = written - start
        emit(Bytes().int(0x06054b50).short(0).short(0).short(entries.size).short(entries.size).int(size).int(start).short(0))
    }

    private fun emit(b: Bytes) = emit(b.toByteArray())

    private fun emit(bytes: ByteArray) {
        out(bytes)
        written += bytes.size
    }

    /** Teil, der im Eintrag und im Inhaltsverzeichnis gleich ist */
    private fun Bytes.common(e: Entry) = short(UTF8_NAMES)
        .short(0) // ohne Kompression
        .short(0) // Uhrzeit
        .short(DATE_1980)
        .int(e.crc)
        .int(e.size)
        .int(e.size)
        .short(e.name.size)
        .short(0) // Zusatzfeld

    /** Kleiner Puffer für Zahlen im ZIP-Format (niedrigstes Byte zuerst) */
    private class Bytes {
        private val list = ArrayList<Byte>()

        fun short(v: Int) = apply { repeat(2) { i -> list += (v ushr (8 * i)).toByte() } }

        fun int(v: Int) = apply { repeat(4) { i -> list += (v ushr (8 * i)).toByte() } }

        fun bytes(b: ByteArray) = apply { b.forEach { list += it } }

        fun toByteArray() = list.toByteArray()
    }

    private companion object {
        const val VERSION = 20
        const val UTF8_NAMES = 0x0800

        /** 1. Januar 1980, das kleinste Datum im ZIP-Format */
        const val DATE_1980 = (1 shl 5) or 1

        val table = IntArray(256) { n ->
            var c = n
            repeat(8) { c = if (c and 1 != 0) (c ushr 1) xor 0xEDB88320.toInt() else c ushr 1 }
            c
        }

        fun crc32(bytes: ByteArray): Int {
            var c = -1
            for (b in bytes) c = table[(c xor b.toInt()) and 0xff] xor (c ushr 8)
            return c.inv()
        }
    }
}
