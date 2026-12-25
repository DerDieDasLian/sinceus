package app.sinceus.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import android.widget.Toast
import app.sinceus.R
import app.sinceus.data.AutoBackup
import app.sinceus.data.FunFacts
import app.sinceus.data.LockedFile
import app.sinceus.data.LoveRepository
import app.sinceus.update.UpdateChecker
import app.sinceus.update.UpdateInstaller
import app.sinceus.data.LoveSettings
import app.sinceus.data.FolderSync
import app.sinceus.data.Pairing
import app.sinceus.data.PairingStore
import app.sinceus.data.SyncCodec
import app.sinceus.data.now
import app.sinceus.notify.DailyScheduler
import app.sinceus.notify.Notifier
import app.sinceus.widget.LoveWidget
import app.sinceus.share.Photobook
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

class LoveViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = LoveRepository(app)

    /** null, solange die gespeicherten Daten noch geladen werden */
    val settings: StateFlow<LoveSettings?> =
        repo.settings.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _today = MutableStateFlow(LocalDate.now())
    val today: StateFlow<LocalDate> = _today.asStateFlow()

    init {
        // Beim Öffnen und danach nur, wenn sich etwas geändert hat, das Widgets und Wecker brauchen:
        // Wecker neu planen und Widgets aktualisieren. Seite wechseln, Sortierung oder Update-Suche
        // zeichnen die Widgets nicht mehr neu.
        viewModelScope.launch {
            settings.filterNotNull().map { it.forBackground() }.distinctUntilChanged().collect { s ->
                DailyScheduler.schedule(app, s)
                LoveWidget.refresh(app)
            }
        }
        // Ordner-Abgleich: nach einer Änderung an gemeinsamen Daten kurz warten und dann abgleichen
        viewModelScope.launch {
            settings.filterNotNull().map { Triple(it.people, it.relationships, it.moments) }.distinctUntilChanged().drop(1).collect {
                FolderSync.schedule(app, FolderSync.AFTER_CHANGE_MS)
            }
        }
        // Große Fotos (z. B. aus älteren Versionen) einmal verkleinern, damit Sicherungen klein bleiben
        viewModelScope.launch { if (repo.shrinkPhotos() > 0) LoveWidget.refresh(app) }
    }

    /** Gewünschter Sprung von einer App-Abkürzung: "moment" oder "live", null = keiner */
    val jump = MutableStateFlow<String?>(null)

    fun refreshToday() {
        _today.value = LocalDate.now()
        // Die automatische Sicherung läuft im Hintergrund, ihr Datum hier auffrischen
        _autoBackup.value = AutoBackup.load(getApplication())
        // Beim Öffnen schauen, ob andere Geräte etwas Neues in den Abgleich-Ordner gelegt haben
        _folderSync.value = FolderSync.load(getApplication())
        FolderSync.schedule(getApplication())
    }

    fun setNames(names: List<String>) = viewModelScope.launch { repo.setNames(names) }
    fun savePerson(person: app.sinceus.data.Person) = viewModelScope.launch { repo.savePerson(person) }
    fun deletePerson(id: String) = viewModelScope.launch { repo.deletePerson(id) }
    fun saveRelationship(r: app.sinceus.data.Relationship) = viewModelScope.launch { repo.saveRelationship(r) }
    fun deleteRelationship(id: String) = viewModelScope.launch { repo.deleteRelationship(id) }
    fun setSelected(id: String) = viewModelScope.launch { repo.setSelected(id) }
    fun setWidgetRelationship(id: String) = viewModelScope.launch { repo.setWidgetRelationship(id) }
    fun setDiscreet(on: Boolean) = viewModelScope.launch { repo.setDiscreet(on) }
    fun setStartDate(date: LocalDate) = viewModelScope.launch { repo.setStartDate(date) }
    fun setStartTime(time: LocalTime?) = viewModelScope.launch { repo.setStartTime(time) }
    fun resetAll() = viewModelScope.launch {
        repo.resetAll()
        _pairing.value = null
        _autoBackup.value = null
        _folderSync.value = null
    }
    fun setNotifications(enabled: Boolean) = viewModelScope.launch { repo.setNotifications(enabled) }
    fun setNotifyTime(h: Int, m: Int) = viewModelScope.launch { repo.setNotifyTime(h, m) }
    fun setRemindBefore(days: Int) = viewModelScope.launch { repo.setRemindBefore(days) }
    fun setFont(id: String) = viewModelScope.launch { repo.setFont(id) }
    fun setColors(id: String) = viewModelScope.launch { repo.setColors(id) }
    fun setChangelogSeen(code: Int) = viewModelScope.launch { repo.setChangelogSeen(code) }
    fun setShowChangelog(on: Boolean) = viewModelScope.launch { repo.setShowChangelog(on) }

    fun setNewestFirst(on: Boolean) = viewModelScope.launch { repo.setNewestFirst(on) }
    /** Foto setzen: [target] = ID einer Beziehung für ihr eigenes Foto, null = das Foto für alle */
    fun setPhoto(uri: Uri, target: String? = null) =
        viewModelScope.launch { if (target == null) repo.setPhoto(uri) else repo.setRelationPhoto(target, uri) }
    fun setPreset(index: Int) = viewModelScope.launch { repo.setPreset(index) }
    fun resetPhoto() = viewModelScope.launch { repo.resetPhoto() }
    fun setPhotoFrame(x: Float, y: Float, zoom: Float, target: String? = null) = viewModelScope.launch {
        if (target == null) repo.setPhotoFrame(x, y, zoom) else repo.setRelationFrame(target, x, y, zoom)
    }
    fun removeRelationPhoto(target: String) = viewModelScope.launch { repo.removeRelationPhoto(target) }
    fun setMomentsPhoto(on: Boolean) = viewModelScope.launch { repo.setMomentsPhoto(on) }
    fun setMomentsPhotoStrength(value: Float) = viewModelScope.launch { repo.setMomentsPhotoStrength(value) }
    fun setMomentsHearts(on: Boolean) = viewModelScope.launch { repo.setMomentsHearts(on) }
    fun setRelationCards(on: Boolean) = viewModelScope.launch { repo.setRelationCards(on) }
    fun setOnboardingDone(done: Boolean) = viewModelScope.launch { repo.setOnboardingDone(done) }
    fun setHomePage(page: Int) = viewModelScope.launch { repo.setHomePage(page) }

    fun saveMoment(moment: app.sinceus.data.Moment, photos: List<String>) =
        viewModelScope.launch { repo.saveMoment(moment, photos) }
    fun deleteMoment(id: String) = viewModelScope.launch { repo.deleteMoment(id) }
    fun editTag(from: String, to: String, icon: String?) = viewModelScope.launch { repo.editTag(from, to, icon) }
    fun deleteTag(tag: String) = viewModelScope.launch { repo.deleteTag(tag) }
    fun setShowMoments(show: Boolean) = viewModelScope.launch { repo.setShowMoments(show) }
    fun setShowLive(show: Boolean) = viewModelScope.launch { repo.setShowLive(show) }
    fun setShowFacts(show: Boolean) = viewModelScope.launch { repo.setShowFacts(show) }
    fun setHiddenFacts(hidden: Set<FunFacts.Kind>) = viewModelScope.launch { repo.setHiddenFacts(hidden) }
    fun setCelebrate(on: Boolean) = viewModelScope.launch { repo.setCelebrate(on) }
    fun setExpressive(on: Boolean) = viewModelScope.launch { repo.setExpressive(on) }

    fun setShowRecap(show: Boolean) = viewModelScope.launch { repo.setShowRecap(show) }
    fun addSlides(uris: List<Uri>, target: String? = null) =
        viewModelScope.launch { if (target == null) repo.addSlides(uris) else repo.addRelationSlides(target, uris) }
    fun removeSlide(path: String, target: String? = null) =
        viewModelScope.launch { if (target == null) repo.removeSlide(path) else repo.removeRelationSlide(target, path) }

    /**
     * Passwort für die nächste geschützte Datei, bis Android die Zieldatei gewählt hat. Liegt nur im
     * Speicher und wird nach dem Speichern überschrieben. Geht es verloren (App vom System beendet),
     * scheitert das Speichern lieber, als eine ungeschützte Datei anzulegen.
     */
    private var exportPassword: CharArray? = null

    fun setExportPassword(password: CharArray?) {
        exportPassword?.fill('\u0000')
        exportPassword = password
    }

    /**
     * Schreibt mit [write] in die gewählte Datei; mit [kind] verschlüsselt mit dem Passwort aus
     * [setExportPassword]. [write] muss den Stream schließen. Bei einem Fehler wird die halbe Datei gelöscht.
     */
    private suspend fun writeFile(uri: Uri, kind: LockedFile.Kind?, write: suspend (java.io.OutputStream) -> Unit): Boolean {
        val app = getApplication<Application>()
        val password = if (kind != null) exportPassword.also { exportPassword = null } else null
        return try {
            if (kind != null && password == null) throw IllegalStateException("password missing")
            val out = withContext(Dispatchers.IO) { app.contentResolver.openOutputStream(uri) }
                ?: throw java.io.IOException("no output stream")
            val target = if (kind != null && password != null) {
                val header = LockedFile.newHeader(kind)
                val key = withContext(Dispatchers.Default) { LockedFile.deriveKey(header, password) }
                // Der Stream löscht den Schlüssel beim Schließen
                withContext(Dispatchers.IO) { LockedFile.seal(out, header, key) }
            } else {
                out
            }
            write(target)
            true
        } catch (e: Exception) {
            android.util.Log.w("SinceUs", "Speichern fehlgeschlagen", e)
            // Nie eine halbe Datei liegen lassen, die wie eine echte aussieht
            withContext(Dispatchers.IO) {
                runCatching { android.provider.DocumentsContract.deleteDocument(app.contentResolver, uri) }
            }
            false
        } finally {
            password?.fill('\u0000')
        }
    }

    /** Speichert alle Daten mit Fotos in die gewählte Datei, mit [locked] geschützt durch ein Passwort. */
    fun exportBackup(uri: Uri, locked: Boolean = false) = viewModelScope.launch {
        val app = getApplication<Application>()
        val ok = writeFile(uri, LockedFile.Kind.BACKUP.takeIf { locked }) { repo.exportBackup(it) }
        Toast.makeText(app, app.getString(if (ok) R.string.backup_saved else R.string.backup_save_failed), Toast.LENGTH_SHORT).show()
    }

    /**
     * Speichert die Momente mit den IDs [ids] als Fotobuch (PDF) in die gewählte Datei, nach Datum
     * sortiert, mit [locked] geschützt durch ein Passwort.
     */
    fun exportPhotobook(uri: Uri, ids: List<String>, locked: Boolean = false) = viewModelScope.launch {
        val app = getApplication<Application>()
        val settings = repo.current()
        val moments = settings.moments.filter { it.id in ids }.sortedBy { it.date }
        val ok = moments.isNotEmpty() && writeFile(uri, LockedFile.Kind.PHOTOBOOK.takeIf { locked }) { out ->
            withContext(Dispatchers.IO) { out.use { Photobook.write(app, settings, moments, LocalDate.now(), it) } }
        }
        Toast.makeText(app, app.getString(if (ok) R.string.photobook_saved else R.string.photobook_failed), Toast.LENGTH_SHORT).show()
    }

    /** Geschützte Datei, für die gerade das Passwort abgefragt wird */
    data class UnlockRequest(val uri: Uri, val kind: LockedFile.Kind, val busy: Boolean = false, val wrong: Boolean = false)

    private val _unlock = MutableStateFlow<UnlockRequest?>(null)
    val unlock: StateFlow<UnlockRequest?> = _unlock.asStateFlow()

    /** Entsperrtes Fotobuch: Quelle und Schlüssel, bis die Zieldatei gewählt ist */
    private var unlockedPdf: Pair<Uri, ByteArray>? = null

    /** true = jetzt die Dateiauswahl zum Speichern des entsperrten Fotobuchs öffnen */
    private val _pdfReady = MutableStateFlow(false)
    val pdfReady: StateFlow<Boolean> = _pdfReady.asStateFlow()

    /** Ist [uri] eine geschützte Datei, wird nach dem Passwort gefragt und true geliefert */
    private suspend fun askIfLocked(uri: Uri): Boolean {
        val app = getApplication<Application>()
        val kind = withContext(Dispatchers.IO) {
            runCatching { app.contentResolver.openInputStream(uri)?.use(LockedFile::peekKind) }.getOrNull()
        } ?: return false
        _unlock.value = UnlockRequest(uri, kind)
        return true
    }

    /** Geschützte Datei von Hand öffnen; ist es keine, kommt ein kurzer Hinweis */
    fun openLocked(uri: Uri) = viewModelScope.launch {
        if (askIfLocked(uri)) return@launch
        val app = getApplication<Application>()
        Toast.makeText(app, app.getString(R.string.locked_not_locked), Toast.LENGTH_LONG).show()
    }

    fun cancelUnlock() {
        _unlock.value = null
    }

    /** Öffnet die geschützte Datei aus [unlock] mit [password]: Sicherung einspielen oder Fotobuch zum Speichern bereitlegen */
    fun unlock(password: CharArray) = viewModelScope.launch {
        val app = getApplication<Application>()
        val request = _unlock.value ?: return@launch
        if (request.busy) return@launch
        _unlock.value = request.copy(busy = true, wrong = false)
        val resolver = app.contentResolver
        fun open() = resolver.openInputStream(request.uri) ?: throw java.io.IOException("no input stream")
        var key: ByteArray? = null
        try {
            val header = withContext(Dispatchers.IO) { open().use(LockedFile::readHeader) }
            val derived = withContext(Dispatchers.Default) { LockedFile.deriveKey(header, password) }
            key = derived
            password.fill('\u0000')
            // Erst den ersten Block prüfen, damit ein falsches Passwort sofort auffällt
            withContext(Dispatchers.IO) {
                open().use { input -> LockedFile.open(input, LockedFile.readHeader(input), derived).read() }
            }
            when (header.kind) {
                LockedFile.Kind.BACKUP -> {
                    withContext(Dispatchers.IO) {
                        open().use { input -> repo.importBackup(LockedFile.open(input, LockedFile.readHeader(input), derived)) }
                    }
                    _unlock.value = null
                    Toast.makeText(app, app.getString(R.string.backup_restored), Toast.LENGTH_LONG).show()
                }
                LockedFile.Kind.PHOTOBOOK -> {
                    clearUnlockedPdf()
                    unlockedPdf = request.uri to derived
                    key = null
                    _unlock.value = null
                    _pdfReady.value = true
                }
            }
        } catch (_: LockedFile.WrongPasswordException) {
            _unlock.value = request.copy(busy = false, wrong = true)
        } catch (e: Exception) {
            android.util.Log.w("SinceUs", "Entsperren fehlgeschlagen", e)
            _unlock.value = null
            Toast.makeText(app, app.getString(R.string.locked_open_failed), Toast.LENGTH_LONG).show()
        } finally {
            password.fill('\u0000')
            key?.fill(0)
        }
    }

    /** Die Dateiauswahl für das entsperrte Fotobuch wurde geöffnet */
    fun pdfPickerShown() {
        _pdfReady.value = false
    }

    private fun clearUnlockedPdf() {
        unlockedPdf?.second?.fill(0)
        unlockedPdf = null
    }

    /** Speichert das entsperrte Fotobuch als normales PDF nach [target]; null = abgebrochen */
    fun saveUnlockedPdf(target: Uri?) = viewModelScope.launch {
        val app = getApplication<Application>()
        val (source, key) = unlockedPdf ?: return@launch
        if (target == null) {
            clearUnlockedPdf()
            return@launch
        }
        val ok = try {
            withContext(Dispatchers.IO) {
                val resolver = app.contentResolver
                val input = resolver.openInputStream(source) ?: throw java.io.IOException("no input stream")
                input.use {
                    val plain = LockedFile.open(it, LockedFile.readHeader(it), key)
                    val out = resolver.openOutputStream(target) ?: throw java.io.IOException("no output stream")
                    out.use { o -> plain.copyTo(o) }
                }
            }
            true
        } catch (e: Exception) {
            android.util.Log.w("SinceUs", "Fotobuch entsperren fehlgeschlagen", e)
            withContext(Dispatchers.IO) {
                runCatching { android.provider.DocumentsContract.deleteDocument(app.contentResolver, target) }
            }
            false
        } finally {
            clearUnlockedPdf()
        }
        Toast.makeText(app, app.getString(if (ok) R.string.photobook_saved else R.string.locked_open_failed), Toast.LENGTH_SHORT).show()
    }

    override fun onCleared() {
        super.onCleared()
        setExportPassword(null)
        clearUnlockedPdf()
    }

    private val _autoBackup = MutableStateFlow(AutoBackup.load(app))
    val autoBackup: StateFlow<AutoBackup.State?> = _autoBackup.asStateFlow()

    /** Automatische Sicherung in den gewählten Ordner einschalten und gleich die erste anlegen */
    fun enableAutoBackup(tree: Uri) = viewModelScope.launch {
        val app = getApplication<Application>()
        val ok = try {
            val state = AutoBackup.enable(app, tree)
            withContext(Dispatchers.IO) { AutoBackup.run(app, state) }
        } catch (e: Exception) {
            android.util.Log.w("SinceUs", "Automatische Sicherung fehlgeschlagen", e)
            false
        }
        _autoBackup.value = AutoBackup.load(app)
        Toast.makeText(app, app.getString(if (ok) R.string.backup_saved else R.string.backup_save_failed), Toast.LENGTH_SHORT).show()
    }

    fun disableAutoBackup() {
        AutoBackup.disable(getApplication())
        _autoBackup.value = null
    }

    /** Ersetzt alle Daten durch die aus der gewählten Sicherungsdatei. */
    fun importBackup(uri: Uri) = viewModelScope.launch {
        val app = getApplication<Application>()
        if (askIfLocked(uri)) return@launch
        val ok = try {
            val input = withContext(Dispatchers.IO) { app.contentResolver.openInputStream(uri) }
                ?: throw java.io.IOException("no input stream")
            input.use { repo.importBackup(it) }
            true
        } catch (e: Exception) {
            android.util.Log.w("SinceUs", "Wiederherstellung fehlgeschlagen", e)
            false
        }
        Toast.makeText(app, app.getString(if (ok) R.string.backup_restored else R.string.backup_restore_failed), Toast.LENGTH_LONG).show()
    }

    /** Kopplung mit dem Handy des anderen Menschen für den Abgleich, null = nicht gekoppelt */
    private val _pairing = MutableStateFlow(PairingStore.load(app))
    val pairing: StateFlow<Pairing?> = _pairing.asStateFlow()

    /** Neue Kopplung anlegen, deren QR-Code dann gezeigt wird */
    fun createPairing(me: String?) {
        val p = Pairing.create(me)
        PairingStore.save(getApplication(), p)
        _pairing.value = p
    }

    /** Gescannten QR-Code übernehmen; false, wenn es kein Kopplungscode von Since Us war */
    fun acceptPairing(qr: String?, me: String?): Boolean {
        val key = Pairing.keyFromQr(qr) ?: return false
        val p = Pairing(key, me, System.currentTimeMillis())
        PairingStore.save(getApplication(), p)
        _pairing.value = p
        return true
    }

    /** Kopplungscode als Text über das Teilen-Menü verschicken, wenn ihr euch nicht gegenüber sitzt */
    fun shareCode() {
        val app = getApplication<Application>()
        val p = _pairing.value ?: return
        val send = android.content.Intent(android.content.Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(android.content.Intent.EXTRA_TEXT, app.getString(R.string.sync_code_message, Pairing.qrText(p)))
        app.startActivity(
            android.content.Intent.createChooser(send, app.getString(R.string.sync_share_code))
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    /** Wer auf diesem Handy die App nutzt */
    fun setMe(me: String?) {
        val p = _pairing.value?.copy(me = me) ?: return
        PairingStore.save(getApplication(), p)
        _pairing.value = p
    }

    fun unpair() {
        PairingStore.clear(getApplication())
        _pairing.value = null
        // Ohne Kopplung gibt es nichts mehr abzugleichen
        FolderSync.disable(getApplication())
        _folderSync.value = null
    }

    private val _folderSync = MutableStateFlow(FolderSync.load(app))
    val folderSync: StateFlow<FolderSync.State?> = _folderSync.asStateFlow()

    /** Ordner-Abgleich mit dem gewählten Ordner einschalten und gleich zum ersten Mal abgleichen */
    fun enableFolderSync(tree: Uri) = viewModelScope.launch {
        val app = getApplication<Application>()
        try {
            FolderSync.enable(app, tree)
        } catch (e: Exception) {
            android.util.Log.w("SinceUs", "Ordner nicht übernommen", e)
            Toast.makeText(app, app.getString(R.string.sync_folder_failed), Toast.LENGTH_LONG).show()
            return@launch
        }
        syncFolderNow().join()
    }

    fun disableFolderSync() {
        FolderSync.disable(getApplication())
        _folderSync.value = null
    }

    /** Jetzt über den Ordner abgleichen und das Ergebnis kurz anzeigen */
    fun syncFolderNow() = viewModelScope.launch {
        val app = getApplication<Application>()
        val message = try {
            val outcome = FolderSync.run(app)
            _pairing.value = PairingStore.load(app)
            when {
                outcome == null -> null
                outcome.read == 0 -> app.getString(R.string.sync_folder_nothing_new)
                else -> app.getString(R.string.sync_folder_done, outcome.changes)
            }
        } catch (e: Exception) {
            android.util.Log.w("SinceUs", "Ordner-Abgleich fehlgeschlagen", e)
            app.getString(R.string.sync_folder_failed)
        }
        _folderSync.value = FolderSync.load(app)
        if (message != null) Toast.makeText(app, message, Toast.LENGTH_LONG).show()
    }

    /** Abgleich-Datei erstellen und über das Teilen-Menü verschicken (z. B. per Messenger) */
    fun shareSync() = viewModelScope.launch {
        val app = getApplication<Application>()
        val p = _pairing.value ?: return@launch
        try {
            val dir = java.io.File(app.cacheDir, "share").apply { mkdirs() }
            dir.listFiles { f -> f.name.endsWith(".${SyncCodec.EXTENSION}") }?.forEach { it.delete() }
            val file = java.io.File(dir, SyncCodec.fileName(today.value))
            repo.exportSync(file.outputStream(), p)
            val uri = androidx.core.content.FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", file)
            val send = android.content.Intent(android.content.Intent.ACTION_SEND)
                .setType(SyncCodec.MIME)
                .putExtra(android.content.Intent.EXTRA_STREAM, uri)
                .addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            send.clipData = android.content.ClipData.newRawUri(null, uri)
            app.startActivity(
                android.content.Intent.createChooser(send, app.getString(R.string.sync_send))
                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        } catch (e: Exception) {
            android.util.Log.w("SinceUs", "Abgleich-Datei fehlgeschlagen", e)
            Toast.makeText(app, app.getString(R.string.sync_send_failed), Toast.LENGTH_LONG).show()
        }
    }

    /** Abgleich-Datei vom anderen Handy übernehmen */
    fun importSync(uri: Uri) = viewModelScope.launch {
        val app = getApplication<Application>()
        // Auch geschützte Fotobücher und Sicherungen kommen über "Öffnen mit" hier an
        if (askIfLocked(uri)) return@launch
        val p = _pairing.value
        if (p == null) {
            Toast.makeText(app, app.getString(R.string.sync_not_paired), Toast.LENGTH_LONG).show()
            return@launch
        }
        val message = try {
            val input = withContext(Dispatchers.IO) { app.contentResolver.openInputStream(uri) }
                ?: throw java.io.IOException("no input stream")
            val result = input.use { repo.importSync(it, p) }
            _pairing.value = PairingStore.load(app)
            app.getString(R.string.sync_done, result.added, result.changed, result.removed)
        } catch (e: Exception) {
            android.util.Log.w("SinceUs", "Abgleich fehlgeschlagen", e)
            app.getString(R.string.sync_failed)
        }
        Toast.makeText(app, message, Toast.LENGTH_LONG).show()
    }

    fun setUpdateCheck(enabled: Boolean) = viewModelScope.launch { repo.setUpdateCheck(enabled) }

    /** Sucht sofort nach Updates und meldet das Ergebnis kurz als Hinweis. */
    fun checkUpdatesNow() = viewModelScope.launch {
        val app = getApplication<Application>()
        val message = try {
            val release = UpdateChecker.check(app)
            if (release == null) app.getString(R.string.update_none) else app.getString(R.string.update_available, release.version)
        } catch (_: Exception) {
            app.getString(R.string.update_failed)
        }
        Toast.makeText(app, message, Toast.LENGTH_SHORT).show()
    }

    /** Download-Fortschritt eines Updates in Prozent, null = kein Download */
    val updateProgress: StateFlow<Int?> = UpdateInstaller.progress

    /**
     * Lädt das Update und öffnet direkt den Installationsdialog von Android.
     * Vorher wird kurz neu gesucht, damit immer die neueste APK geladen wird (gespeicherte Treffer
     * können veraltet sein oder von einer älteren App-Version ohne Download-Link stammen).
     */
    fun installUpdate() = viewModelScope.launch {
        val app = getApplication<Application>()
        Toast.makeText(app, app.getString(R.string.update_downloading), Toast.LENGTH_SHORT).show()
        try {
            val apk = UpdateChecker.check(app)?.apkUrl
            if (apk == null) {
                Toast.makeText(app, app.getString(R.string.update_none), Toast.LENGTH_SHORT).show()
                return@launch
            }
            UpdateInstaller.downloadAndInstall(app, apk)
        } catch (e: Exception) {
            android.util.Log.w("SinceUs", "Update fehlgeschlagen", e)
            Toast.makeText(app, app.getString(R.string.update_download_failed), Toast.LENGTH_LONG).show()
        }
    }

    fun sendTestNotification() {
        settings.value?.let { Notifier.showTest(getApplication(), it) }
    }
}

/**
 * Die Daten ohne das, was nur die App selbst zeigt. Widgets und Mitteilungen brauchen diese Felder
 * nicht, eine Änderung daran muss also nichts im Hintergrund neu zeichnen oder planen.
 * Unbekannte neue Felder bleiben drin, im Zweifel wird also lieber einmal zu oft aktualisiert.
 */
internal fun LoveSettings.forBackground(): LoveSettings = copy(
    selected = widget.id,
    homePage = 0,
    focusX = 0f,
    focusY = 0f,
    zoom = 1f,
    updateCheck = true,
    updateVersion = null,
    updateUrl = null,
    updateApkUrl = null,
    showLive = true,
    showFacts = true,
    hiddenFacts = emptySet(),
    celebrate = true,
    showRecap = true,
    slides = emptyList(),
    changelogSeen = 0,
    showChangelog = true,
    newestFirst = false,
)
