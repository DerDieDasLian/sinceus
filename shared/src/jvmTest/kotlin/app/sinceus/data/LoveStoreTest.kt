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
    private val store = TestStore(dataStore) { File(it).exists() }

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

    @Test
    fun removingPersonEndsTheirCoupleRelationships() = runBlocking {
        store.setNames(listOf("Alex", "Sam"))
        store.setStartDate(LocalDate.of(2025, 3, 15))
        val (alex, sam) = store.current().people
        val kim = Person("kim", "Kim")
        store.savePerson(kim)
        store.saveRelationship(Relationship("ak", listOf(alex.id, kim.id), LocalDate.of(2025, 6, 1)))
        saveMoment("m", "ak")
        store.setSelected("ak")
        assertEquals(listOf("ak"), store.current().endingWithout(kim.id).map { it.id })

        store.deletePerson(kim.id)
        val s = store.current()
        assertEquals(listOf(alex.id, sam.id), s.people.map { it.id })
        // Die Beziehung mit Kim ist weg, die erste bleibt mit ihrem Startdatum
        assertEquals(1, s.relationships.size)
        assertEquals(listOf(alex.id, sam.id), s.relationships.single().members)
        assertEquals(LocalDate.of(2025, 3, 15), s.relationships.single().startDate)
        // Ihre Momente gelten danach für alle
        assertNull(s.moments.single().relationshipId)
    }

    @Test
    fun lastRelationshipIsNeverReplaced() = runBlocking {
        store.setNames(listOf("Alex", "Sam"))
        store.setStartDate(LocalDate.of(2025, 3, 15))
        val (alex, sam) = store.current().people
        // Kim ist eingetragen, aber noch in keiner Beziehung
        store.savePerson(Person("kim", "Kim"))
        assertFalse(store.current().canRemovePerson(sam.id))
        store.deletePerson(sam.id)
        val s = store.current()
        assertEquals(3, s.people.size)
        assertEquals(listOf(alex.id, sam.id), s.relationships.single().members)
        assertEquals(LocalDate.of(2025, 3, 15), s.relationships.single().startDate)
        assertTrue(s.canRemovePerson("kim"))
    }

    @Test
    fun syncKeepsWhatWasSavedMeanwhile() = runBlocking {
        store.setNames(listOf("Alex", "Sam"))
        val remote = app.sinceus.data.sync.SyncData(
            people = emptyList(),
            relationships = emptyList(),
            moments = listOf(Moment("there", "Von dort", LocalDate.of(2025, 5, 1), photos = listOf("there.jpg"), updatedAt = 10)),
            deleted = emptyMap(),
            from = null,
        )
        val prepared = mapOf("there" to remote.moments.single().mapPhotos { "/app/moments/$it" })
        // Während der Abgleich die Fotos holt, kommt hier ein neuer Moment dazu
        saveMoment("here", null)
        val (result, unused) = store.commitSyncForTest(remote, prepared)
        val moments = store.current().moments
        assertEquals(setOf("here", "there"), moments.map { it.id }.toSet())
        assertEquals(listOf("/app/moments/there.jpg"), moments.first { it.id == "there" }.photos)
        assertEquals(1, result.added)
        assertTrue(unused.isEmpty())
    }

    private suspend fun saveMoment(id: String, relationship: String?) = dataStore.edit { prefs ->
        val list = MomentCodec.decode(prefs[StoreKeys.moments]) + Moment(id, id, LocalDate.of(2025, 4, 1), relationshipId = relationship, updatedAt = 5)
        prefs[StoreKeys.moments] = MomentCodec.encode(list)
    }

}

/** Macht die geschützten Teile des Abgleichs für Tests erreichbar */
private class TestStore(
    dataStore: androidx.datastore.core.DataStore<androidx.datastore.preferences.core.Preferences>,
    exists: (String) -> Boolean,
) : LoveStore(dataStore, versionCode = 70, exists = exists) {
    suspend fun commitSyncForTest(remote: app.sinceus.data.sync.SyncData, prepared: Map<String, Moment>) = commitSync(remote, prepared)
}
