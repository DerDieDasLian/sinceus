package app.sinceus.screens

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import app.sinceus.data.BackupCodec
import app.sinceus.data.BackupReader
import app.sinceus.data.DEFAULT_FOCUS_Y
import app.sinceus.data.LoveStore
import app.sinceus.data.MAX_SLIDES
import app.sinceus.data.Moment
import app.sinceus.data.MomentCodec
import app.sinceus.data.PathListCodec
import app.sinceus.data.PhotoFrame
import app.sinceus.data.RelationPhoto
import app.sinceus.data.StoreKeys
import app.sinceus.data.ZipReader
import app.sinceus.data.ZipWriter
import app.sinceus.data.nowMillis
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath

/**
 * Daten der App auf iPhone und Desktop: alle Einstellungen im gemeinsamen Speicher, Fotos als
 * Dateien im Ordner [dir] der App (photos, slides, moments wie in der Sicherung).
 * Auf Android erledigt das LoveRepository, mit Verkleinern der Fotos und Abgleich.
 */
class AppData(dir: String, versionCode: Int) : LoveStore(
    dataStore = PreferenceDataStoreFactory.createWithPath(
        scope = CoroutineScope(Dispatchers.IO + SupervisorJob()),
        produceFile = { dir.toPath() / "sinceus.preferences_pb" },
    ),
    versionCode = versionCode,
    dispatcher = Dispatchers.Default,
    exists = { FileSystem.SYSTEM.exists(it.toPath()) },
) {
    private val fs = FileSystem.SYSTEM
    private val root = dir.toPath()

    private fun folder(name: String): Path = (root / name).also { fs.createDirectories(it) }

    private fun delete(path: String) {
        runCatching { fs.delete(path.toPath(), mustExist = false) }
    }

    /**
     * Speichert einen Moment. Bisherige Fotos bleiben, neu gewählte (Pfade aus der Fotoauswahl)
     * werden in den App-Ordner kopiert, weggelassene gelöscht.
     */
    suspend fun saveMoment(moment: Moment, photos: List<String>) {
        val old = current().moments.firstOrNull { it.id == moment.id }
        val oldPhotos = old?.photos.orEmpty()
        val stamp = nowMillis()
        val placed = withContext(Dispatchers.IO) {
            photos.distinct().mapIndexedNotNull { i, item ->
                if (item in oldPhotos) return@mapIndexedNotNull item to item
                val target = folder(BackupReader.MOMENTS) / "${moment.id}_${stamp}_$i.jpg"
                runCatching { fs.copy(item.toPath(), target) }.getOrNull() ?: return@mapIndexedNotNull null
                item to target.toString()
            }
        }
        val kept = placed.map { it.second }
        val saved = moment.copy(
            photos = kept,
            frames = placed.mapNotNull { (item, path) ->
                moment.frames[item]?.clean()?.takeIf { it != PhotoFrame.CENTER }?.let { path to it }
            }.toMap(),
            updatedAt = nowMillis(),
        )
        dataStore.edit { prefs ->
            val list = MomentCodec.decode(prefs[StoreKeys.moments]).filterNot { it.id == moment.id } + saved
            prefs[StoreKeys.moments] = MomentCodec.encode(list)
        }
        // Alte Fotos erst löschen, wenn der Moment gespeichert ist
        oldPhotos.filter { it !in kept }.forEach(::delete)
    }

    /** Hintergrund statt Foto: altes Foto für alle löschen, Vorlage [index] wählen */
    suspend fun setPreset(index: Int) {
        withContext(Dispatchers.IO) { deleteCouplePhotos() }
        dataStore.edit {
            it.remove(StoreKeys.photo)
            it[StoreKeys.preset] = index
        }
    }

    /** Kopiert das gewählte Bild (Pfad aus der Fotoauswahl) als Foto für alle in den App-Ordner */
    suspend fun setPhoto(path: String) {
        val target = withContext(Dispatchers.IO) {
            deleteCouplePhotos()
            // Neuer Dateiname pro Foto, damit der Bild-Cache sicher aktualisiert
            val file = folder(BackupReader.PHOTOS) / "photo_${nowMillis()}.jpg"
            runCatching { fs.copy(path.toPath(), file) }.getOrNull() ?: return@withContext null
            file
        } ?: return
        dataStore.edit {
            it[StoreKeys.photo] = target.toString()
            // Neues Foto startet mit dem Standard-Ausschnitt
            it.remove(StoreKeys.focusX)
            it.remove(StoreKeys.focusY)
            it.remove(StoreKeys.zoom)
        }
    }

    private fun deleteCouplePhotos() {
        runCatching { fs.list(folder(BackupReader.PHOTOS)).forEach { fs.delete(it, mustExist = false) } }
    }

    /** Kopiert eine Datei aus der Fotoauswahl in [folderName], null = ging nicht */
    private fun copyIn(path: String, folderName: String, name: String): String? {
        val target = folder(folderName) / name
        return runCatching { fs.copy(path.toPath(), target) }.getOrNull()?.let { target.toString() }
    }

    /** Foto für alle ([target] null) oder für eine Beziehung */
    suspend fun setPhotoFor(target: String?, path: String) {
        if (target == null) return setPhoto(path)
        val file = withContext(Dispatchers.IO) { copyIn(path, BackupReader.SLIDES, "relation_${nowMillis()}.jpg") } ?: return
        val old = current().relationPhotos[target]?.path
        editRelationPhotos { map ->
            map + (target to (map[target]?.copy(path = file, focusX = 0f, focusY = DEFAULT_FOCUS_Y, zoom = 1f) ?: RelationPhoto(file)))
        }
        old?.let(::delete)
    }

    /** Weitere Fotos für die Diashow, für alle oder für eine Beziehung mit eigenem Foto */
    suspend fun addSlides(paths: List<String>, target: String?) {
        val now = current()
        val have = if (target == null) now.slides.size else (now.relationPhotos[target] ?: return).slides.size
        val room = MAX_SLIDES - have
        if (room <= 0 || paths.isEmpty()) return
        val stamp = nowMillis()
        val prefix = if (target == null) "slide" else "relation_slide"
        val added = withContext(Dispatchers.IO) {
            paths.take(room).mapIndexedNotNull { i, path -> copyIn(path, BackupReader.SLIDES, "${prefix}_${stamp}_$i.jpg") }
        }
        if (target == null) {
            dataStore.edit { prefs ->
                prefs[StoreKeys.slides] = PathListCodec.encode(PathListCodec.decode(prefs[StoreKeys.slides]) + added)
            }
        } else {
            editRelationPhotos { map ->
                val r = map[target] ?: return@editRelationPhotos map
                map + (target to r.copy(slides = (r.slides + added).take(MAX_SLIDES)))
            }
        }
    }

    suspend fun removeSlide(path: String, target: String?) {
        if (target == null) {
            dataStore.edit { prefs ->
                prefs[StoreKeys.slides] = PathListCodec.encode(PathListCodec.decode(prefs[StoreKeys.slides]) - path)
            }
        } else {
            editRelationPhotos { map ->
                val r = map[target] ?: return@editRelationPhotos map
                map + (target to r.copy(slides = r.slides - path))
            }
        }
        delete(path)
    }

    /** Beziehung nutzt wieder das Foto für alle; ihr eigenes Foto und ihre Diashow werden gelöscht */
    suspend fun removeRelationPhoto(target: String) {
        val old = current().relationPhotos[target] ?: return
        editRelationPhotos { it - target }
        (listOf(old.path) + old.slides).forEach(::delete)
    }

    /** Entfernt eine Beziehung (nie die letzte); ihre Momente gelten danach für alle */
    suspend fun deleteRelationship(id: String) {
        if (current().relationships.size <= 1) return
        removeRelationPhoto(id)
        deleteRelationshipData(id)
    }

    /** Löscht alle Daten und Fotos, danach startet die Einrichtung neu */
    suspend fun resetAll() {
        withContext(Dispatchers.IO) {
            listOf(BackupReader.PHOTOS, BackupReader.SLIDES, BackupReader.MOMENTS).forEach { name ->
                runCatching { fs.list(folder(name)).forEach { fs.delete(it, mustExist = false) } }
            }
        }
        dataStore.edit { it.clear() }
    }

    /**
     * Schreibt alle Daten mit Fotos als Sicherung nach [target]: backup.json plus die Ordner
     * photos/, slides/ und moments/, genau wie auf Android.
     */
    suspend fun exportBackup(target: String) {
        val s = current()
        withContext(Dispatchers.IO) {
            fs.write(target.toPath()) {
                val zip = ZipWriter { write(it) }
                zip.add(BackupReader.JSON, BackupCodec.encode(s).encodeToByteArray())
                val written = mutableSetOf<String>()
                fun add(folderName: String, path: String?) {
                    val file = path?.toPath()?.takeIf { fs.exists(it) } ?: return
                    val name = "$folderName/${file.name}"
                    if (written.add(name)) zip.add(name, fs.read(file) { readByteArray() })
                }
                add(BackupReader.PHOTOS, s.photoPath)
                s.slides.forEach { add(BackupReader.SLIDES, it) }
                // Eigene Fotos der Beziehungen liegen bei den Diashow-Fotos
                s.relationPhotos.values.forEach { r -> (listOf(r.path) + r.slides).forEach { add(BackupReader.SLIDES, it) } }
                s.moments.forEach { m -> m.photos.forEach { add(BackupReader.MOMENTS, it) } }
                zip.finish()
            }
        }
    }

    suspend fun deleteMoment(id: String) {
        val old = current().moments.firstOrNull { it.id == id } ?: return
        dataStore.edit { prefs ->
            prefs[StoreKeys.moments] = MomentCodec.encode(MomentCodec.decode(prefs[StoreKeys.moments]).filterNot { it.id == id })
            prefs[StoreKeys.deleted] = encodeDeleted(decodeDeleted(prefs[StoreKeys.deleted]) + (id to nowMillis()))
        }
        old.photos.forEach(::delete)
    }

    /**
     * Ersetzt alle Daten durch die Sicherung in [zip]. Wirft eine Exception, wenn es keine
     * Sicherung von Since Us ist; dann bleibt alles, wie es war.
     */
    suspend fun importBackup(zip: ZipReader) {
        val json = withContext(Dispatchers.IO) {
            zip.read(BackupReader.JSON, BackupReader.MAX_JSON_BYTES.toLong()) ?: throw IllegalArgumentException("no backup.json")
        }
        val data = BackupCodec.decode(json.decodeToString())
        val restored = withContext(Dispatchers.IO) {
            // Erst nach dem Lesen der Daten alte Fotos entfernen
            listOf(BackupReader.PHOTOS, BackupReader.SLIDES, BackupReader.MOMENTS).forEach { name ->
                runCatching { fs.deleteRecursively(root / name) }
            }
            val done = mutableMapOf<String, String?>()
            fun extract(folderName: String, name: String?): String? {
                if (name == null || !BackupReader.isSafeName(name)) return null
                return done.getOrPut("$folderName/$name") {
                    val bytes = runCatching { zip.read("$folderName/$name", BackupReader.MAX_PHOTO_BYTES) }.getOrNull()
                        ?: return@getOrPut null
                    val target = folder(folderName) / name
                    fs.write(target) { write(bytes) }
                    target.toString()
                }
            }
            data.copy(
                photoPath = extract(BackupReader.PHOTOS, data.photoPath),
                slides = data.slides.mapNotNull { extract(BackupReader.SLIDES, it) },
                relationPhotos = data.relationPhotos.mapNotNull { (id, r) ->
                    val path = extract(BackupReader.SLIDES, r.path) ?: return@mapNotNull null
                    id to r.copy(path = path, slides = r.slides.mapNotNull { extract(BackupReader.SLIDES, it) })
                }.toMap(),
                moments = data.moments.map { m -> m.mapPhotos { extract(BackupReader.MOMENTS, it) } },
            )
        }
        replaceAll(restored)
    }
}
