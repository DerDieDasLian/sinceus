package app.sinceus.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class LoveStoreTest {
    private val dir: File = Files.createTempDirectory("love-store").toFile()
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val dataStore = PreferenceDataStoreFactory.create(scope = scope) { File(dir, "love.preferences_pb") }
    private val photo = File(dir, "photo.jpg").apply { writeText("x") }
    private val store = LoveStore(dataStore, versionCode = 70) { File(it).exists() }

    @After
    fun cleanUp() {
        scope.cancel()
        dir.deleteRecursively()
    }

    @Test
    fun oldCoupleDataStillReadable() = runBlocking {
        // So haben Versionen vor dem Poly-Modus gespeichert
        dataStore.edit {
            it[StoreKeys.name1] = "Alex"
            it[StoreKeys.name2] = "Sam"
            it[StoreKeys.start] = LocalDate.of(2025, 3, 15).toEpochDay()
        }
        val s = store.current()
        assertEquals(listOf("Alex", "Sam"), s.memberNames())
        assertEquals(LocalDate.of(2025, 3, 15), s.startDate)
    }

    @Test
    fun settersWriteAndReadBack() = runBlocking {
        store.setNames(listOf("Alex", "Sam", "Kim"))
        store.setStartDate(LocalDate.of(2025, 3, 15))
        store.setFont("serif")
        store.setColors("ocean")
        store.setNotifyTime(20, 30)
        store.setHiddenFacts(setOf(FunFacts.HOLIDAYS.first()))
        val s = store.current()
        assertEquals(listOf("Alex", "Sam", "Kim"), s.memberNames())
        assertEquals(LocalDate.of(2025, 3, 15), s.startDate)
        assertEquals("serif", s.font)
        assertEquals("ocean", s.colors)
        assertEquals(20, s.notifyHour)
        assertEquals(30, s.notifyMinute)
        assertEquals(setOf(FunFacts.HOLIDAYS.first()), s.hiddenFacts)
    }

    @Test
    fun missingPhotosAreDropped() = runBlocking {
        dataStore.edit {
            it[StoreKeys.photo] = photo.absolutePath
            it[StoreKeys.slides] = PathListCodec.encode(listOf(photo.absolutePath, File(dir, "weg.jpg").absolutePath))
        }
        val s = store.current()
        assertEquals(photo.absolutePath, s.photoPath)
        assertEquals(listOf(photo.absolutePath), s.slides)
        photo.delete()
        assertNull(store.current().photoPath)
    }

    @Test
    fun onboardingRemembersVersion() = runBlocking {
        store.setOnboardingDone(true)
        assertEquals(70, store.current().changelogSeen)
    }

    @Test
    fun notifiedOncePerDay() = runBlocking {
        val day = LocalDate.of(2026, 3, 15)
        assertTrue(store.markNotified(day))
        assertFalse(store.markNotified(day))
        assertTrue(store.markNotified(day.plusDays(1)))
    }

    @Test
    fun codecsReadOldFormat() {
        // So hat org.json bis Version 3.9 geschrieben
        assertEquals(listOf("/a.jpg", "/b.jpg"), PathListCodec.decode("""["/a.jpg","/b.jpg"]"""))
        val old = """{"r1":{"path":"/a.jpg","focusX":0.5,"focusY":-0.6000000238418579,"zoom":2,"slides":["/b.jpg"]}}"""
        val r = RelationPhotoCodec.decode(old) { it }.getValue("r1")
        assertEquals(RelationPhoto("/a.jpg", 0.5f, DEFAULT_FOCUS_Y, 2f, listOf("/b.jpg")), r)
        val map = mapOf("r1" to r)
        assertEquals(map, RelationPhotoCodec.decode(RelationPhotoCodec.encode(map)) { it })
    }
}
