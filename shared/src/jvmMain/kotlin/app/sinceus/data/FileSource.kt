package app.sinceus.data

import java.io.File
import java.io.RandomAccessFile

/** [ByteSource] für eine Datei auf dem Computer; mit [close] wieder freigeben */
class FileSource(file: File) : ByteSource, AutoCloseable {
    private val raf = RandomAccessFile(file, "r")

    override val size: Long = raf.length()

    @Synchronized
    override fun read(offset: Long, length: Int): ByteArray {
        require(offset >= 0 && length >= 0 && offset + length <= size) { "read past end" }
        val out = ByteArray(length)
        raf.seek(offset)
        raf.readFully(out)
        return out
    }

    override fun close() = raf.close()
}
