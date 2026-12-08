package app.sinceus.data

import platform.Foundation.NSFileHandle
import platform.Foundation.NSLock
import platform.Foundation.closeFile
import platform.Foundation.fileHandleForReadingAtPath
import platform.Foundation.readDataOfLength
import platform.Foundation.seekToEndOfFile
import platform.Foundation.seekToFileOffset

/** [ByteSource] für eine Datei auf dem iPhone; mit [close] wieder freigeben */
class FileSource(path: String) : ByteSource, AutoCloseable {
    private val handle = NSFileHandle.fileHandleForReadingAtPath(path)
        ?: throw IllegalArgumentException("cannot open file")

    override val size: Long = handle.seekToEndOfFile().toLong()

    private val lock = NSLock()

    override fun read(offset: Long, length: Int): ByteArray {
        require(offset >= 0 && length >= 0 && offset + length <= size) { "read past end" }
        // Mehrere Fotos können gleichzeitig laden; die Sperre verhindert, dass sie sich die Leseposition verstellen
        lock.lock()
        try {
            handle.seekToFileOffset(offset.toULong())
            val data = handle.readDataOfLength(length.toULong())
            return data.toByteArray().also { require(it.size == length) { "read past end" } }
        } finally {
            lock.unlock()
        }
    }

    override fun close() = handle.closeFile()
}
