package app.sinceus.data

/** Datei, aus der man an beliebiger Stelle lesen kann, ohne sie ganz in den Speicher zu laden */
interface ByteSource {
    val size: Long

    /** Liest genau [length] Bytes ab [offset]; wirft, wenn die Datei vorher endet */
    fun read(offset: Long, length: Int): ByteArray
}

/** [ByteSource] für Daten, die schon im Speicher liegen (z. B. in Tests) */
class ArraySource(private val bytes: ByteArray) : ByteSource {
    override val size: Long get() = bytes.size.toLong()

    override fun read(offset: Long, length: Int): ByteArray {
        require(offset >= 0 && length >= 0 && offset + length <= bytes.size) { "read past end" }
        return bytes.copyOfRange(offset.toInt(), offset.toInt() + length)
    }
}

/** Entpackt Daten im Deflate-Format (ohne Kopf), wie sie in ZIP-Dateien stehen; [size] ist die erwartete Länge */
internal expect fun inflateRaw(data: ByteArray, size: Int): ByteArray

/**
 * Liest ZIP-Dateien wie die Sicherung von Since Us. Es wird nur das Inhaltsverzeichnis am Ende
 * gelesen, jede Datei darin erst bei [read]. So passen auch große Sicherungen mit vielen Fotos
 * auf Geräte mit wenig Speicher. Kann gespeicherte und gepackte (Deflate) Einträge, keine
 * Verschlüsselung und kein ZIP64 (Sicherungen über 4 GB).
 */
class ZipReader(private val source: ByteSource) {
    private class Entry(
        val method: Int,
        val compressedSize: Long,
        val size: Long,
        val offset: Long,
    )

    private val entries: Map<String, Entry> = readDirectory()

    /** Namen aller Einträge, z. B. „backup.json“ oder „moments/a1b2.jpg“ */
    val names: Set<String> get() = entries.keys

    operator fun contains(name: String): Boolean = name in entries

    /** Inhalt von [name], null wenn es den Eintrag nicht gibt; wirft, wenn er größer als [maxBytes] ist */
    fun read(name: String, maxBytes: Long): ByteArray? {
        val e = entries[name] ?: return null
        require(e.size <= maxBytes && e.compressedSize <= maxBytes + SLACK) { "$name too large" }
        val head = source.read(e.offset, LOCAL_HEADER)
        require(head.u32(0) == LOCAL_SIG) { "broken entry $name" }
        val start = e.offset + LOCAL_HEADER + head.u16(26) + head.u16(28)
        val raw = source.read(start, e.compressedSize.toInt())
        return when (e.method) {
            STORED -> raw.also { require(it.size.toLong() == e.size) { "broken entry $name" } }
            DEFLATED -> inflateRaw(raw, e.size.toInt())
            else -> throw IllegalArgumentException("unsupported compression in $name")
        }
    }

    private fun readDirectory(): Map<String, Entry> {
        val size = source.size
        require(size >= END_HEADER) { "not a zip file" }
        // Das Ende des Verzeichnisses steht in den letzten Bytes, dahinter höchstens ein Kommentar
        val tailLength = minOf(size, (END_HEADER + 0xFFFF).toLong()).toInt()
        val tail = source.read(size - tailLength, tailLength)
        val end = (tailLength - END_HEADER downTo 0).firstOrNull { tail.u32(it) == END_SIG }
            ?: throw IllegalArgumentException("not a zip file")
        val count = tail.u16(end + 10)
        val dirSize = tail.u32(end + 12)
        val dirOffset = tail.u32(end + 16)
        require(count <= MAX_ENTRIES && dirSize <= MAX_DIRECTORY && dirOffset + dirSize <= size) { "broken zip file" }
        val dir = source.read(dirOffset, dirSize.toInt())
        val result = LinkedHashMap<String, Entry>()
        var p = 0
        repeat(count) {
            require(p + CENTRAL_HEADER <= dir.size && dir.u32(p) == CENTRAL_SIG) { "broken zip file" }
            val flags = dir.u16(p + 8)
            val nameLength = dir.u16(p + 28)
            val next = p + CENTRAL_HEADER + nameLength + dir.u16(p + 30) + dir.u16(p + 32)
            require(next <= dir.size) { "broken zip file" }
            val name = dir.copyOfRange(p + CENTRAL_HEADER, p + CENTRAL_HEADER + nameLength).decodeToString()
            val entry = Entry(
                method = dir.u16(p + 10),
                compressedSize = dir.u32(p + 20),
                size = dir.u32(p + 24),
                offset = dir.u32(p + 42),
            )
            // Verschlüsselte Einträge und Platzhalter für ZIP64 überspringen
            val usable = (flags and 1) == 0 && entry.compressedSize != 0xFFFFFFFFL && entry.size != 0xFFFFFFFFL &&
                entry.offset + LOCAL_HEADER + entry.compressedSize <= size
            if (usable && name !in result) result[name] = entry
            p = next
        }
        return result
    }

    private companion object {
        const val LOCAL_SIG = 0x04034b50L
        const val CENTRAL_SIG = 0x02014b50L
        const val END_SIG = 0x06054b50L
        const val LOCAL_HEADER = 30
        const val CENTRAL_HEADER = 46
        const val END_HEADER = 22
        const val STORED = 0
        const val DEFLATED = 8
        const val MAX_ENTRIES = 20_000
        const val MAX_DIRECTORY = 16L * 1024 * 1024

        /** Gepackte Daten können bei Fotos minimal größer sein als ungepackt */
        const val SLACK = 64L * 1024

        fun ByteArray.u16(i: Int): Int = (this[i].toInt() and 0xff) or ((this[i + 1].toInt() and 0xff) shl 8)

        fun ByteArray.u32(i: Int): Long = u16(i).toLong() or (u16(i + 2).toLong() shl 16)
    }
}
