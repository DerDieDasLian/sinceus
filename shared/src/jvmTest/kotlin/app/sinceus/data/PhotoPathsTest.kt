package app.sinceus.data

import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

/** Fotopfade nach einem Umzug des App-Ordners (iPhone-Update, neues iPhone) */
class PhotoPathsTest {
    private val old = "/var/mobile/Containers/Data/Application/AAAA/Documents"
    private val root = "/var/mobile/Containers/Data/Application/BBBB/Documents"

    /** Nur der neue Ordner existiert, der alte ist mit dem Update verschwunden */
    private val files = setOf(
        "$root/photos/photo_1.jpg",
        "$root/slides/slide_1_0.jpg",
        "$root/slides/relation_2.jpg",
        "$root/slides/relation_slide_3_0.jpg",
        "$root/moments/m1_5_0.jpg",
        "$root/moments/m1_5_1.jpg",
    )
    private val exists = { p: String -> p in files }

    @Test
    fun movesPathToNewFolder() {
        assertEquals("$root/photos/photo_1.jpg", PhotoPaths.rebase("$old/photos/photo_1.jpg", root, exists))
    }

    @Test
    fun keepsPathAlreadyInRoot() {
        assertEquals("$root/photos/gone.jpg", PhotoPaths.rebase("$root/photos/gone.jpg", root, exists))
    }

    @Test
    fun keepsPathWhenFileIsNotInNewFolder() {
        // Nichts raten: Fehlt die Datei auch im neuen Ordner, bleibt der Eintrag, wie er war
        assertEquals("$old/photos/other.jpg", PhotoPaths.rebase("$old/photos/other.jpg", root, exists))
    }

    @Test
    fun keepsPathWhenOldFileStillExists() {
        val both = files + "$old/photos/photo_1.jpg"
        assertEquals("$old/photos/photo_1.jpg", PhotoPaths.rebase("$old/photos/photo_1.jpg", root) { it in both })
    }

    @Test
    fun ignoresUnknownFoldersAndOddNames() {
        assertEquals("$old/other/photo_1.jpg", PhotoPaths.rebase("$old/other/photo_1.jpg", root, exists))
        assertEquals("$old/photos/..", PhotoPaths.rebase("$old/photos/..", root, exists))
        assertEquals("photo_1.jpg", PhotoPaths.rebase("photo_1.jpg", root, exists))
        // Schrägstrich am Ende des neuen Ordners ändert nichts
        assertEquals("$root/photos/photo_1.jpg", PhotoPaths.rebase("$old/photos/photo_1.jpg", "$root/", exists))
    }

    @Test
    fun rebasesEverythingAndKeepsTheRest() {
        val moment = Moment(
            id = "m1",
            title = "Erstes Date",
            date = LocalDate(2025, 3, 15),
            note = "Notiz mit $old/photos/photo_1.jpg im Text",
            photos = listOf("$old/moments/m1_5_0.jpg", "$old/moments/m1_5_1.jpg", "$old/moments/fehlt.jpg"),
            frames = mapOf("$old/moments/m1_5_1.jpg" to PhotoFrame(0.2f, -0.1f, 1.5f)),
            tags = listOf("Urlaub"),
            place = "Hamburg",
            updatedAt = 42,
            addedBy = "a",
        )
        val relation = RelationPhoto("$old/slides/relation_2.jpg", 0.1f, 0.2f, 1.3f, listOf("$old/slides/relation_slide_3_0.jpg"))
        val stored = PhotoPaths.Stored(
            photo = "$old/photos/photo_1.jpg",
            slides = PathListCodec.encode(listOf("$old/slides/slide_1_0.jpg")),
            relationPhotos = RelationPhotoCodec.encode(mapOf("r1" to relation)),
            moments = MomentCodec.encode(listOf(moment)),
        )

        val result = PhotoPaths.rebaseAll(stored, root, exists)!!

        assertEquals("$root/photos/photo_1.jpg", result.photo)
        assertEquals(listOf("$root/slides/slide_1_0.jpg"), PathListCodec.decode(result.slides))
        val r = RelationPhotoCodec.decode(result.relationPhotos) { it }.getValue("r1")
        assertEquals(relation.copy(path = "$root/slides/relation_2.jpg", slides = listOf("$root/slides/relation_slide_3_0.jpg")), r)
        val m = MomentCodec.decode(result.moments).single()
        // Fotos umgestellt, fehlendes Foto bleibt unverändert stehen, Ausschnitt wandert mit
        assertEquals(listOf("$root/moments/m1_5_0.jpg", "$root/moments/m1_5_1.jpg", "$old/moments/fehlt.jpg"), m.photos)
        assertEquals(mapOf("$root/moments/m1_5_1.jpg" to PhotoFrame(0.2f, -0.1f, 1.5f)), m.frames)
        // Alles andere bleibt, auch Text, der zufällig wie ein Pfad aussieht
        assertEquals(moment.copy(photos = m.photos, frames = m.frames), m)
    }

    @Test
    fun nothingToDoGivesNull() {
        val stored = PhotoPaths.Stored(
            photo = "$root/photos/photo_1.jpg",
            slides = PathListCodec.encode(listOf("$root/slides/slide_1_0.jpg")),
            moments = MomentCodec.encode(emptyList()),
        )
        assertNull(PhotoPaths.rebaseAll(stored, root, exists))
        assertNull(PhotoPaths.rebaseAll(PhotoPaths.Stored(), root, exists))
    }

    @Test
    fun unchangedValuesStayIdentical() {
        val moments = MomentCodec.encode(listOf(Moment(id = "x", title = "t", date = LocalDate(2025, 1, 1), photos = listOf("$root/moments/m1_5_0.jpg"))))
        val result = PhotoPaths.rebaseAll(PhotoPaths.Stored(photo = "$old/photos/photo_1.jpg", moments = moments), root, exists)!!
        assertSame(moments, result.moments)
    }
}
