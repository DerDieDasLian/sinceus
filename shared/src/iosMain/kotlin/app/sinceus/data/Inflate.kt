package app.sinceus.data

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.NSDataCompressionAlgorithmZlib
import platform.Foundation.create
import platform.Foundation.decompressedDataUsingAlgorithm
import platform.posix.memcpy

// Apples „Zlib“ ist Deflate ohne Kopf, genau wie in ZIP-Dateien
@OptIn(ExperimentalForeignApi::class)
internal actual fun inflateRaw(data: ByteArray, size: Int): ByteArray {
    if (size == 0) return ByteArray(0)
    require(data.isNotEmpty()) { "broken compressed data" }
    val packed = data.usePinned { NSData.create(bytes = it.addressOf(0), length = data.size.convert()) }
    val unpacked = packed.decompressedDataUsingAlgorithm(NSDataCompressionAlgorithmZlib, null)
        ?: throw IllegalArgumentException("broken compressed data")
    return unpacked.toByteArray().also { require(it.size == size) { "broken compressed data" } }
}

/** Inhalt von NSData als ByteArray */
@OptIn(ExperimentalForeignApi::class)
fun NSData.toByteArray(): ByteArray {
    val out = ByteArray(length.toInt())
    if (out.isNotEmpty()) out.usePinned { memcpy(it.addressOf(0), bytes, length) }
    return out
}
