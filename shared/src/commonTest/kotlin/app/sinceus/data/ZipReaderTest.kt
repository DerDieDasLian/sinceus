package app.sinceus.data

import kotlinx.datetime.LocalDate
import kotlin.io.encoding.Base64
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Läuft auf allen Plattformen, auch im iPhone-Simulator: dort entpackt Apples Bibliothek statt Java */
class ZipReaderTest {
    // Kleine ZIP-Datei (mit Python gebaut): backup.json und moments/a.txt gepackt, moments/b.txt ungepackt
    private val zip = Base64.decode(
        "UEsDBBQAAAAIAAAAIQCjHRAFSAAAAFgAAAALAAAAYmFja3VwLmpzb26rVkosKFCyUgBResWZecmppcVKOgpKaflFuYklQAlDICcvMTfVEKTIMSe1QgkqYAQSCE7MBfGLSxKLSlwSS1KBYkYGhmZGtQBQSwMEFAAAAAgAk5CDXdH/JvYoAAAAMBEAAA0AAABtb21lbnRzL2EudHh07cYhAQAgEASwKqfo8RlIgMDx/uNTZFOrdycr+3RKVVVVVVVVVVU7H1BLAwQUAAAAAACTkINdC/lDVgYAAAAGAAAADQAAAG1vbWVudHMvYi50eHRzdG9yZWRQSwECFAMUAAAACAAAACEAox0QBUgAAABYAAAACwAAAAAAAAAAAAAAgAEAAAAAYmFja3VwLmpzb25QSwECFAMUAAAACACTkINd0f8m9igAAAAwEQAADQAAAAAAAAAAAAAAgAFxAAAAbW9tZW50cy9hLnR4dFBLAQIUAxQAAAAAAJOQg10L+UNWBgAAAAYAAAANAAAAAAAAAAAAAACAAcQAAABtb21lbnRzL2IudHh0UEsFBgAAAAADAAMArwAAAPUAAAAAAA==",
    )

    @Test
    fun readsPackedAndStoredEntries() {
        val reader = ZipReader(ArraySource(zip))
        assertEquals(setOf("backup.json", "moments/a.txt", "moments/b.txt"), reader.names)
        assertEquals("Alex & Sam ".repeat(400), reader.read("moments/a.txt", 100_000)?.decodeToString())
        assertEquals("stored", reader.read("moments/b.txt", 100)?.decodeToString())
        assertNull(reader.read("moments/c.txt", 100))
    }

    @Test
    fun readsBackup() {
        val core = BackupReader.read(ZipReader(ArraySource(zip)), LocalDate(2026, 12, 3))
        assertEquals(listOf("Alex", "Sam"), core.people.map { it.name })
        assertEquals(LocalDate(2025, 3, 15), core.relationships.single().startDate)
    }
}
