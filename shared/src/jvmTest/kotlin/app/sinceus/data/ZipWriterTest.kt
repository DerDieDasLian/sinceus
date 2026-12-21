package app.sinceus.data

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

/** Sicherungen vom iPhone müssen sich überall öffnen lassen: mit Java (Android) und mit [ZipReader] */
class ZipWriterTest {
    private val photo = Random(7).nextBytes(5000)
    private val json = """{"app":"app.sinceus","format":2}""".encodeToByteArray()

    private fun zip(): ByteArray {
        val out = ByteArrayOutputStream()
        ZipWriter { out.write(it) }.apply {
            add("backup.json", json)
            add("moments/Café_1.jpg", photo)
            add("slides/leer.jpg", ByteArray(0))
            finish()
        }
        return out.toByteArray()
    }

    @Test
    fun javaReadsAndChecksCrc() {
        val found = mutableMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(zip())).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                // readBytes prüft am Ende jedes Eintrags die Prüfsumme
                found[entry.name] = zip.readBytes()
            }
        }
        assertEquals(setOf("backup.json", "moments/Café_1.jpg", "slides/leer.jpg"), found.keys)
        assertContentEquals(photo, found["moments/Café_1.jpg"])
        assertContentEquals(json, found["backup.json"])
    }

    @Test
    fun zipReaderReadsIt() {
        val reader = ZipReader(ArraySource(zip()))
        assertEquals(setOf("backup.json", "moments/Café_1.jpg", "slides/leer.jpg"), reader.names)
        assertContentEquals(photo, reader.read("moments/Café_1.jpg", 10_000))
        assertContentEquals(ByteArray(0), reader.read("slides/leer.jpg", 10))
    }
}
