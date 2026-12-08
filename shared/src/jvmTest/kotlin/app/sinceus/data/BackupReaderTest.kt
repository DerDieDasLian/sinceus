package app.sinceus.data

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.random.Random

/** Sicherungen lesen wie die Android-App sie schreibt, ohne java.util.zip (für iPhone und Computer) */
class BackupReaderTest {
    private val today = LocalDate(2026, 12, 3)

    private val json = """
        {
          "app": "app.sinceus",
          "format": 2,
          "people": [{"id": "a", "name": "Alex"}, {"id": "s", "name": "Sam", "birthday": ${LocalDate(1998, 8, 20).toEpochDays()}}],
          "relationships": [{"id": "r1", "members": ["a", "s"], "start": ${LocalDate(2025, 3, 15).toEpochDays()}}],
          "selected": "r1",
          "discreet": true,
          "photo": "home.jpg",
          "moments": [
            {"id": "m2", "title": "Urlaub", "date": ${LocalDate(2025, 8, 1).toEpochDays()}, "photos": ["b.jpg", "../evil", "c.jpg"]},
            {"id": "m1", "title": "Erstes Date", "date": ${LocalDate(2025, 3, 15).toEpochDays()}}
          ]
        }
    """.trimIndent()

    private fun zip(vararg files: Pair<String, ByteArray>, stored: Boolean = false): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            files.forEach { (name, bytes) ->
                val entry = ZipEntry(name)
                if (stored) {
                    entry.method = ZipEntry.STORED
                    entry.size = bytes.size.toLong()
                    entry.crc = CRC32().apply { update(bytes) }.value
                }
                zip.putNextEntry(entry)
                zip.write(bytes)
                zip.closeEntry()
            }
        }
        return out.toByteArray()
    }

    @Test
    fun readsBackupWithPhotos() {
        val photo = Random(1).nextBytes(200_000)
        val text = ByteArray(100_000) { (it % 7).toByte() }
        for (stored in listOf(false, true)) {
            val bytes = zip(
                "backup.json" to json.encodeToByteArray(),
                "moments/b.jpg" to photo,
                "moments/c.jpg" to text,
                "moments/empty.jpg" to ByteArray(0),
                stored = stored,
            )
            val zip = ZipReader(ArraySource(bytes))
            assertTrue("moments/b.jpg" in zip)
            assertArrayEquals(photo, zip.read("moments/b.jpg", BackupReader.MAX_PHOTO_BYTES))
            assertArrayEquals(text, zip.read("moments/c.jpg", BackupReader.MAX_PHOTO_BYTES))
            assertArrayEquals(ByteArray(0), zip.read("moments/empty.jpg", BackupReader.MAX_PHOTO_BYTES))
            assertNull(zip.read("moments/missing.jpg", BackupReader.MAX_PHOTO_BYTES))

            val core = BackupReader.read(zip, today)
            assertEquals(listOf("Alex", "Sam"), core.people.map { it.name })
            assertEquals(LocalDate(2025, 3, 15), core.relationships.single().startDate)
            assertEquals("r1", core.selected)
            assertTrue(core.discreet)
            assertEquals("home.jpg", core.photo)
            // Nach Datum sortiert, unsichere Dateinamen fallen weg
            assertEquals(listOf("m1", "m2"), core.moments.map { it.id })
            assertEquals(listOf("b.jpg", "c.jpg"), core.moments[1].photos)
        }
    }

    @Test
    fun readsFile() {
        val file = File.createTempFile("backup", ".zip")
        try {
            file.writeBytes(zip("backup.json" to json.encodeToByteArray()))
            FileSource(file).use { source ->
                assertEquals("Alex", BackupReader.read(ZipReader(source), today).people.first().name)
            }
        } finally {
            file.delete()
        }
    }

    @Test
    fun readsFormatOne() {
        val old = """{"app": "app.sinceus", "format": 1, "name1": " Alex ", "name2": "Sam",
            "startDate": ${LocalDate(2025, 3, 15).toEpochDays()}, "startTime": ${20 * 3600}}"""
        val core = BackupReader.decode(old, today)
        assertEquals(listOf("Alex", "Sam"), core.people.map { it.name })
        assertEquals(LocalTime(20, 0), core.relationships.single().startTime)
        assertEquals(PeopleCodec.MAIN_ID, core.selected)
        assertFalse(core.discreet)
        assertNull(core.photo)
    }

    @Test
    fun rejectsOtherFiles() {
        fun fails(block: () -> Unit) = assertTrue(runCatching(block).isFailure)
        fails { BackupReader.decode("""{"app": "other", "format": 2}""", today) }
        fails { BackupReader.decode("""{"app": "app.sinceus", "format": 3}""", today) }
        fails { BackupReader.decode("""{"app": "app.sinceus", "format": 2, "people": []}""", today) }
        fails { BackupReader.decode("kaputt", today) }
        fails { ZipReader(ArraySource("kein zip".encodeToByteArray())) }
        fails { BackupReader.read(ZipReader(ArraySource(zip("other.txt" to ByteArray(3)))), today) }
        // Zu groß
        val big = ZipReader(ArraySource(zip("moments/a.jpg" to ByteArray(2000))))
        fails { big.read("moments/a.jpg", 1000) }
    }

    @Test
    fun safeNames() {
        assertTrue(BackupReader.isSafeName("a1b2.jpg"))
        assertFalse(BackupReader.isSafeName(".."))
        assertFalse(BackupReader.isSafeName("a/b.jpg"))
        assertFalse(BackupReader.isSafeName(".hidden"))
    }
}
