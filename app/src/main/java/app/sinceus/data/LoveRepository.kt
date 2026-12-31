package app.sinceus.data

import app.sinceus.BuildConfig
import app.sinceus.data.sync.SyncLock
import android.content.Context
import android.net.Uri
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

private val Context.dataStore by preferencesDataStore(name = "love")

/** Android-Teil des Speichers: Fotos kopieren, Sicherung, Abgleich. Alles andere steht in [LoveStore]. */
class LoveRepository(private val context: Context) : LoveStore(
    dataStore = context.dataStore,
    versionCode = BuildConfig.VERSION_CODE,
    dispatcher = Dispatchers.IO,
    exists = { File(it).exists() },
) {

    /** Entfernt eine Beziehung (nie die letzte); ihre Momente gelten danach für alle. */
    suspend fun deleteRelationship(id: String) {
        if (current().relationships.size <= 1) return
        // Eigenes Foto und Diashow der Beziehung gehen mit (Issue #124)
        removeRelationPhoto(id)
        deleteRelationshipData(id)
    }

    override suspend fun endRelationship(id: String) = deleteRelationship(id)

    /**
     * Speichert einen neuen oder geänderten Moment. [photos] ist die gewünschte Fotoreihenfolge:
     * Pfade bisheriger Fotos bleiben, neu gewählte Fotos kommen als content-Uri und werden
     * verkleinert in den App-Speicher kopiert. Weggelassene Fotos werden gelöscht.
     */
    suspend fun saveMoment(moment: Moment, photos: List<String>) {
        val old = current().moments.firstOrNull { it.id == moment.id }
        val oldPhotos = old?.photos.orEmpty()
        val stamp = System.currentTimeMillis()
        // Ausschnitte hängen am Eintrag aus dem Editor (Pfad oder content-Uri) und wandern mit
        val placed = withContext(Dispatchers.IO) {
            photos.distinct().mapIndexedNotNull { i, item ->
                if (item in oldPhotos) return@mapIndexedNotNull item to item
                val uri = Uri.parse(item).takeIf { it.scheme == "content" } ?: return@mapIndexedNotNull null
                val file = File(momentDir(), "${moment.id}_${stamp}_$i.jpg")
                if (PhotoShrink.copy(context, uri, file)) item to file.absolutePath else null
            }
        }
        val kept = placed.map { it.second }
        val saved = moment.copy(
            photos = kept,
            frames = placed.mapNotNull { (item, path) ->
                moment.frames[item]?.clean()?.takeIf { it != PhotoFrame.CENTER }?.let { path to it }
            }.toMap(),
            updatedAt = System.currentTimeMillis(),
            addedBy = old?.addedBy ?: moment.addedBy ?: PairingStore.load(context)?.me,
        )
        dataStore.edit { prefs ->
            val list = MomentCodec.decode(prefs[StoreKeys.moments]).filterNot { it.id == moment.id } + saved
            prefs[StoreKeys.moments] = MomentCodec.encode(list)
        }
        // Alte Fotos erst löschen, wenn der Moment gespeichert ist
        oldPhotos.filter { it !in kept }.forEach { deleteFile(it) }
    }

    suspend fun deleteMoment(id: String) {
        val old = current().moments.firstOrNull { it.id == id } ?: return
        old.photos.forEach { deleteFile(it) }
        dataStore.edit { prefs ->
            prefs[StoreKeys.moments] = MomentCodec.encode(MomentCodec.decode(prefs[StoreKeys.moments]).filterNot { it.id == id })
            // Merker fürs Löschen, damit der Abgleich den Moment nicht wiederbringt
            prefs[StoreKeys.deleted] = encodeDeleted(decodeDeleted(prefs[StoreKeys.deleted]) + (id to System.currentTimeMillis()))
        }
    }

    /**
     * Schreibt eine verschlüsselte Abgleich-Datei für das gekoppelte Handy: Menschen, Beziehungen,
     * Momente mit Fotos und gelöschte Momente. Der Stream wird danach geschlossen.
     */
    suspend fun exportSync(out: OutputStream, pairing: Pairing) = SyncLock.mutex.withLock {
        val s = current()
        val deleted = decodeDeleted(dataStore.data.first()[StoreKeys.deleted])
        withContext(Dispatchers.IO) {
            // Eigener Name je Lauf: Ordner-Abgleich und Senden können gleichzeitig schreiben
            val zipFile = File.createTempFile("sync-out-", ".zip", context.cacheDir)
            try {
                ZipOutputStream(zipFile.outputStream().buffered()).use { zip ->
                    zip.putNextEntry(ZipEntry(SyncCodec.JSON))
                    zip.write(
                        SyncCodec.encode(SyncData(s.people, s.relationships, s.moments, deleted, pairing.me))
                            .toByteArray(Charsets.UTF_8),
                    )
                    zip.closeEntry()
                    val written = mutableSetOf<String>()
                    s.moments.flatMap { it.photos }.forEach { path ->
                        val file = File(path).takeIf { it.isFile } ?: return@forEach
                        if (!written.add(file.name)) return@forEach
                        zip.putNextEntry(ZipEntry("${Backup.MOMENTS}/${file.name}"))
                        file.inputStream().use { it.copyTo(zip) }
                        zip.closeEntry()
                    }
                }
                out.buffered().use { o -> zipFile.inputStream().buffered().use { SyncCrypto.encrypt(it, o, pairing.key) } }
            } finally {
                zipFile.delete()
            }
        }
    }

    /**
     * Fingerabdruck dessen, was [exportSync] gerade schreiben würde. Der Ordner-Abgleich schreibt
     * seine Datei nur neu, wenn er sich geändert hat, damit die Ordner-App nicht ständig hochlädt.
     */
    suspend fun syncFingerprint(pairing: Pairing): String {
        val s = current()
        val deleted = decodeDeleted(dataStore.data.first()[StoreKeys.deleted])
        val json = SyncCodec.encode(SyncData(s.people, s.relationships, s.moments, deleted, pairing.me))
        return java.security.MessageDigest.getInstance("SHA-256").digest(json.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }

    /**
     * Übernimmt eine Abgleich-Datei vom gekoppelten Handy und führt sie mit den eigenen Daten
     * zusammen. Gehört die Datei zu keiner Kopplung mit diesem Handy oder ist sie beschädigt,
     * wird eine Exception geworfen und nichts verändert.
     *
     * Immer nur ein Abgleich gleichzeitig (geöffnete Datei und Ordner-Abgleich), jeder mit eigenem
     * Zwischenordner. Sonst könnte einer die ausgepackten Fotos des anderen wegräumen.
     */
    suspend fun importSync(input: InputStream, pairing: Pairing): app.sinceus.data.sync.MergeResult =
        SyncLock.mutex.withLock {
            val dir = withContext(Dispatchers.IO) {
                // Reste früherer Läufe (App mittendrin beendet) wegräumen; gerade läuft kein anderer
                context.cacheDir.listFiles { f -> f.name.startsWith("sync-in") || f.name.startsWith("sync-out") }
                    ?.forEach { it.deleteRecursively() }
                File(context.cacheDir, "sync-in-${System.nanoTime()}").apply { mkdirs() }
            }
            try {
                mergeSync(input, pairing, dir)
            } finally {
                // Auch nach einem Fehler nichts im Zwischenspeicher liegen lassen
                withContext(NonCancellable + Dispatchers.IO) { dir.deleteRecursively() }
            }
        }

    private suspend fun mergeSync(input: InputStream, pairing: Pairing, dir: File): app.sinceus.data.sync.MergeResult {
        val remote = withContext(Dispatchers.IO) {
            val zipFile = File(dir, "sync.zip")
            zipFile.outputStream().buffered().use { SyncCrypto.decrypt(input.buffered(), it, pairing.key) }
            var json: String? = null
            var budget = Backup.budget(context.cacheDir)
            ZipInputStream(zipFile.inputStream().buffered()).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    if (entry.isDirectory) continue
                    val parts = entry.name.split('/')
                    if (entry.name == SyncCodec.JSON) {
                        json = Backup.readLimited(zip).toString(Charsets.UTF_8)
                    } else if (parts.size == 2 && parts[0] == Backup.MOMENTS && Backup.isSafeName(parts[1])) {
                        File(File(dir, Backup.MOMENTS).apply { mkdirs() }, parts[1]).outputStream().use {
                            budget -= Backup.copyLimited(zip, it, minOf(Backup.MAX_PHOTO_BYTES, budget))
                        }
                    }
                }
            }
            zipFile.delete()
            SyncCodec.decode(json ?: throw IOException("sync.json missing")).let {
                app.sinceus.data.sync.SyncData(it.people, it.relationships, it.moments, it.deleted, it.from)
            }
        }

        // Erster Durchgang: welche Momente kommen dazu? Deren Fotos in den App-Speicher holen
        val local = current()
        val first = app.sinceus.data.sync.SyncMerge.merge(
            local.people,
            local.relationships,
            local.moments,
            decodeDeleted(dataStore.data.first()[StoreKeys.deleted]),
            remote,
            System.currentTimeMillis(),
        )
        val prepared = withContext(Dispatchers.IO) {
            val moved = mutableSetOf<String>()
            first.taken.associate { m ->
                m.id to m.mapPhotos { name ->
                    val target = File(momentDir(), name)
                    // Dasselbe Foto in einem zweiten Moment: Es wurde schon verschoben
                    if (name in moved) return@mapPhotos target.absolutePath
                    val source = File(File(dir, Backup.MOMENTS), name).takeIf { it.isFile } ?: return@mapPhotos null
                    Backup.move(source, target)
                    moved += name
                    target.absolutePath
                }
            }
        }
        // Zweiter Durchgang mit dem Stand von jetzt, dann nicht mehr gebrauchte Fotos löschen
        val (result, unused) = commitSync(remote, prepared)
        withContext(Dispatchers.IO) { unused.forEach { File(it).delete() } }
        PairingStore.save(context, pairing.copy(lastSync = System.currentTimeMillis()))
        return result
    }

    private fun momentDir() = File(context.filesDir, "moments").apply { mkdirs() }

    private suspend fun deleteFile(path: String) = withContext(Dispatchers.IO) { File(path).delete() }

    /** Fügt weitere Fotos für die Diashow hinzu (höchstens [MAX_SLIDES] insgesamt). */
    suspend fun addSlides(uris: List<Uri>) {
        val room = MAX_SLIDES - current().slides.size
        if (room <= 0 || uris.isEmpty()) return
        val stamp = System.currentTimeMillis()
        val added = withContext(Dispatchers.IO) {
            uris.take(room).mapIndexedNotNull { i, uri ->
                val file = File(slideDir(), "slide_${stamp}_$i.jpg")
                if (PhotoShrink.copy(context, uri, file)) file.absolutePath else null
            }
        }
        dataStore.edit { prefs ->
            prefs[StoreKeys.slides] = PathListCodec.encode(PathListCodec.decode(prefs[StoreKeys.slides]) + added)
        }
    }

    /** Eigenes Titelfoto einer Beziehung (Issue #124); die Diashow der Beziehung bleibt */
    suspend fun setRelationPhoto(target: String, uri: Uri) {
        val file = withContext(Dispatchers.IO) {
            val file = File(slideDir(), "relation_${System.currentTimeMillis()}.jpg")
            if (PhotoShrink.copy(context, uri, file)) file else null
        } ?: return
        val old = current().relationPhotos[target]?.path
        editRelationPhotos { map ->
            map + (target to (map[target]?.copy(path = file.absolutePath, focusX = 0f, focusY = DEFAULT_FOCUS_Y, zoom = 1f) ?: RelationPhoto(file.absolutePath)))
        }
        old?.let { deleteFile(it) }
    }

    /** Weitere Fotos für die Diashow einer Beziehung, nur wenn sie ein eigenes Foto hat */
    suspend fun addRelationSlides(target: String, uris: List<Uri>) {
        val room = MAX_SLIDES - (current().relationPhotos[target] ?: return).slides.size
        if (room <= 0 || uris.isEmpty()) return
        val stamp = System.currentTimeMillis()
        val added = withContext(Dispatchers.IO) {
            uris.take(room).mapIndexedNotNull { i, uri ->
                val file = File(slideDir(), "relation_slide_${stamp}_$i.jpg")
                if (PhotoShrink.copy(context, uri, file)) file.absolutePath else null
            }
        }
        editRelationPhotos { map ->
            val r = map[target] ?: return@editRelationPhotos map
            map + (target to r.copy(slides = (r.slides + added).take(MAX_SLIDES)))
        }
    }

    suspend fun removeRelationSlide(target: String, path: String) {
        editRelationPhotos { map ->
            val r = map[target] ?: return@editRelationPhotos map
            map + (target to r.copy(slides = r.slides - path))
        }
        deleteFile(path)
    }

    /** Beziehung nutzt wieder das Foto für alle; ihr eigenes Foto und ihre Diashow werden gelöscht */
    suspend fun removeRelationPhoto(target: String) {
        val old = current().relationPhotos[target] ?: return
        editRelationPhotos { it - target }
        (listOf(old.path) + old.slides).forEach { deleteFile(it) }
    }

    suspend fun removeSlide(path: String) {
        dataStore.edit { prefs ->
            prefs[StoreKeys.slides] = PathListCodec.encode(PathListCodec.decode(prefs[StoreKeys.slides]) - path)
        }
        deleteFile(path)
    }

    private fun slideDir() = File(context.filesDir, "slides").apply { mkdirs() }

    /**
     * Schreibt alle Daten mit Fotos als ZIP-Datei in [out]: backup.json plus die Ordner
     * photos/, slides/ und moments/. Der Stream wird danach geschlossen.
     */
    suspend fun exportBackup(out: OutputStream) {
        val s = current()
        withContext(Dispatchers.IO) {
            ZipOutputStream(out.buffered()).use { zip ->
                zip.putNextEntry(ZipEntry(Backup.JSON))
                zip.write(BackupCodec.encode(s).toByteArray(Charsets.UTF_8))
                zip.closeEntry()
                val written = mutableSetOf<String>()
                fun add(folder: String, path: String?) {
                    val file = path?.let(::File)?.takeIf { it.isFile } ?: return
                    val name = "$folder/${file.name}"
                    if (!written.add(name)) return
                    zip.putNextEntry(ZipEntry(name))
                    file.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                }
                add(Backup.PHOTOS, s.photoPath)
                s.slides.forEach { add(Backup.SLIDES, it) }
                // Eigene Fotos der Beziehungen liegen bei den Diashow-Fotos
                s.relationPhotos.values.forEach { r -> (listOf(r.path) + r.slides).forEach { add(Backup.SLIDES, it) } }
                s.moments.forEach { m -> m.photos.forEach { add(Backup.MOMENTS, it) } }
            }
        }
    }

    /**
     * Stellt eine Sicherung aus [input] wieder her und ersetzt dabei alle bisherigen Daten.
     * Ist die Datei keine gültige Sicherung, wird eine Exception geworfen und nichts verändert.
     */
    suspend fun importBackup(input: InputStream) {
        val restore = File(context.cacheDir, "restore")
        try {
            restoreBackup(input, restore)
        } finally {
            // Auch nach einem Fehler nichts im Zwischenspeicher liegen lassen
            withContext(NonCancellable + Dispatchers.IO) { restore.deleteRecursively() }
        }
    }

    private suspend fun restoreBackup(input: InputStream, restore: File) {
        val data = withContext(Dispatchers.IO) {
            restore.deleteRecursively()
            var json: String? = null
            var budget = Backup.budget(context.cacheDir)
            ZipInputStream(input.buffered()).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    if (entry.isDirectory) continue
                    val parts = entry.name.split('/')
                    if (entry.name == Backup.JSON) {
                        json = Backup.readLimited(zip).toString(Charsets.UTF_8)
                    } else if (parts.size == 2 && parts[0] in Backup.FOLDERS && Backup.isSafeName(parts[1])) {
                        // Nur einfache Dateinamen in den bekannten Ordnern, nie Pfade nach außerhalb
                        val target = File(File(restore, parts[0]).apply { mkdirs() }, parts[1])
                        target.outputStream().use { budget -= Backup.copyLimited(zip, it, minOf(Backup.MAX_PHOTO_BYTES, budget)) }
                    }
                }
                // Bis zum Ende lesen: Bei einer geschützten Sicherung prüft erst das das letzte Siegel,
                // so fällt auch eine abgeschnittene oder am Ende veränderte Datei auf
                val rest = ByteArray(8192)
                while (input.read(rest) >= 0) Unit
            }
            BackupCodec.decode(json ?: throw IOException("backup.json missing"))
        }

        // Ab hier ist die Sicherung gültig: alte Dateien durch die aus der Sicherung ersetzen
        val restored = withContext(Dispatchers.IO) {
            // Verschieben statt kopieren: Das braucht keinen zusätzlichen Platz und kann deshalb nicht
            // mittendrin am vollen Speicher scheitern, nachdem die alten Fotos schon gelöscht sind
            val moved = mutableSetOf<String>()
            fun move(folder: String, dir: File, name: String?): String? {
                if (name == null) return null
                val target = File(dir, name)
                // Dasselbe Foto ein zweites Mal: Es wurde schon verschoben
                if ("$folder/$name" in moved) return target.absolutePath
                val source = File(File(restore, folder), name).takeIf { it.isFile } ?: return null
                Backup.move(source, target)
                moved += "$folder/$name"
                return target.absolutePath
            }
            deletePhotos()
            slideDir().listFiles()?.forEach { it.delete() }
            momentDir().listFiles()?.forEach { it.delete() }
            val result = data.copy(
                photoPath = move(Backup.PHOTOS, photoDir(), data.photoPath),
                slides = data.slides.mapNotNull { move(Backup.SLIDES, slideDir(), it) },
                relationPhotos = data.relationPhotos.mapNotNull { (id, r) ->
                    val path = move(Backup.SLIDES, slideDir(), r.path) ?: return@mapNotNull null
                    id to r.copy(path = path, slides = r.slides.mapNotNull { move(Backup.SLIDES, slideDir(), it) })
                }.toMap(),
                moments = data.moments.map { m -> m.mapPhotos { move(Backup.MOMENTS, momentDir(), it) } },
            )
            restore.deleteRecursively()
            result
        }

        replaceAll(restored)
    }

    /** Löscht alle Daten und das Foto, danach startet die Einrichtung neu. */
    suspend fun resetAll() {
        deletePhotos()
        withContext(Dispatchers.IO) {
            momentDir().listFiles()?.forEach { it.delete() }
            slideDir().listFiles()?.forEach { it.delete() }
        }
        dataStore.edit {
            it.clear()
        }
        // Mit allen Daten verschwindet auch die Kopplung mit dem anderen Handy und die automatische Sicherung
        PairingStore.clear(context)
        FolderSync.disable(context)
        AutoBackup.disable(context)
    }

    suspend fun setPreset(index: Int) {
        deletePhotos()
        dataStore.edit {
            it.remove(StoreKeys.photo)
            it[StoreKeys.preset] = index
        }
    }

    suspend fun resetPhoto() = setPreset(0)

    /** Kopiert das gewählte Bild in den privaten App-Speicher. */
    suspend fun setPhoto(uri: Uri) {
        val target = withContext(Dispatchers.IO) {
            deletePhotos()
            // Neuer Dateiname pro Foto, damit der Bild-Cache sicher aktualisiert
            val file = File(photoDir(), "photo_${System.currentTimeMillis()}.jpg")
            if (!PhotoShrink.copy(context, uri, file)) return@withContext null
            file
        } ?: return
        dataStore.edit {
            it[StoreKeys.photo] = target.absolutePath
            // Neues Foto startet mit dem Standard-Ausschnitt
            it.remove(StoreKeys.focusX)
            it.remove(StoreKeys.focusY)
            it.remove(StoreKeys.zoom)
        }
    }

    private fun photoDir() = File(context.filesDir, "photos").apply { mkdirs() }

    /** Verkleinert große Fotos aus älteren Versionen, aus Sicherungen oder vom Abgleich */
    suspend fun shrinkPhotos() = withContext(Dispatchers.IO) {
        PhotoShrink.shrinkAll(listOf(photoDir(), slideDir(), momentDir()))
    }

    private suspend fun deletePhotos() = withContext(Dispatchers.IO) {
        photoDir().listFiles()?.forEach { it.delete() }
    }
}
