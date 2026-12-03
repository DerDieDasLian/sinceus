package app.sinceus.data

import java.util.zip.Inflater

internal actual fun inflateRaw(data: ByteArray, size: Int): ByteArray {
    val out = ByteArray(size)
    if (size == 0) return out
    val inflater = Inflater(true)
    try {
        // Ohne Kopf braucht der Inflater ein zusätzliches Byte am Ende
        inflater.setInput(data.copyOf(data.size + 1))
        var n = 0
        while (n < size) {
            val read = inflater.inflate(out, n, size - n)
            if (read == 0 && (inflater.finished() || inflater.needsInput() || inflater.needsDictionary())) break
            n += read
        }
        require(n == size) { "broken compressed data" }
        return out
    } finally {
        inflater.end()
    }
}
