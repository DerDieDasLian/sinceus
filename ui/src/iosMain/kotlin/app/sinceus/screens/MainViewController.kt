package app.sinceus.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.ComposeUIViewController
import app.sinceus.data.FileSource
import app.sinceus.data.ZipReader
import app.sinceus.data.locked.LockedFileReader
import app.sinceus.data.locked.LockedFileWriter
import app.sinceus.data.now
import app.sinceus.data.sync.SyncCodec
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import platform.Foundation.NSBundle
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSLocale
import platform.Foundation.NSLocaleIdentifier
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSTimeZone
import platform.Foundation.NSURL
import platform.Foundation.NSUserDomainMask
import platform.Foundation.resetSystemTimeZone
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.UIKit.UIViewController

/*
 * Einstieg für die Swift-App in iosApp. Swift kümmert sich um die Dateiauswahl,
 * Kotlin um Speichern, Lesen und die Bildschirme.
 */

/** Version der Daten auf dem iPhone; zählt erst mit eigenen Veröffentlichungen hoch */
private const val VERSION_CODE = 1

private val scope = MainScope()

private val data by lazy {
    val documents = NSSearchPathForDirectoriesInDomains(NSDocumentDirectory, NSUserDomainMask, true).first() as String
    AppData(documents, VERSION_CODE).apply {
        // Wie auf Android: neue Momente merken sich, wer sie auf diesem Gerät angelegt hat
        me = { IosSync.pairing.value?.me }
    }
}

/** Version aus Xcode (MARKETING_VERSION in iosApp/project.yml) */
private val versionName: String
    get() = NSBundle.mainBundle.infoDictionary?.get("CFBundleShortVersionString") as? String ?: "?"

/** Die zuletzt gewählte Datei war keine Sicherung von Since Us; der Hinweis verschwindet nach ein paar Sekunden */
private val importFailed = mutableStateOf(false)
private var hideImportNote: Job? = null

/** So lange bleibt der Hinweis stehen, dass die Datei nicht geladen werden konnte */
private const val IMPORT_NOTE_MS = 8_000L

private fun setImportFailed(failed: Boolean) {
    hideImportNote?.cancel()
    importFailed.value = failed
    if (failed) {
        hideImportNote = scope.launch {
            delay(IMPORT_NOTE_MS)
            importFailed.value = false
        }
    }
}

/** Die nächste gewählte Datei soll ein geschütztes Fotobuch oder eine geschützte Sicherung sein */
private var expectLocked = false

/** Legt eine automatische Sicherung im gewählten Ordner ab (Swift) */
private var storeAutoBackup: (String) -> Unit = {}

/**
 * Der Bildschirm der App; [onPickBackup] öffnet in Swift die Dateiauswahl,
 * [onShareFile] bietet eine fertige Datei zum Speichern oder Teilen an.
 * [onChooseBackupFolder] lässt einen Ordner für die automatische Sicherung wählen,
 * [onStoreAutoBackup] legt eine fertige Sicherung dort ab.
 * [services] bringt Verschlüsselung, QR-Codes und Schlüsselbund aus Swift mit (für den Abgleich).
 */
fun MainViewController(
    onPickBackup: () -> Unit,
    onShareFile: (String) -> Unit,
    onChooseBackupFolder: () -> Unit,
    onStoreAutoBackup: (String) -> Unit,
    services: IosServices,
): UIViewController {
    storeAutoBackup = onStoreAutoBackup
    cleanTemporaryFiles()
    IosSync.start(services)
    IosFolderSync.refresh()
    // Ordner-Abgleich: nach einer Änderung an gemeinsamen Daten kurz warten und dann abgleichen
    scope.launch {
        data.settings.map { Triple(it.people, it.relationships, it.moments) }.distinctUntilChanged().drop(1).collect {
            IosFolderSync.schedule(data, IosFolderSync.AFTER_CHANGE_MS)
        }
    }
    return ComposeUIViewController {
        val settings by data.settings.collectAsState(null)
        Box(Modifier.fillMaxSize()) {
            SinceUsApp(
                data = data,
                onPickBackup = {
                    expectLocked = false
                    onPickBackup()
                },
                importFailed = importFailed.value,
                versionName = versionName,
                onExportBackup = { exportBackup(onShareFile) },
                appLock = AppLock.enabled.value,
                onAppLock = AppLock::setEnabled,
                autoBackup = AutoBackup.info.value,
                onAutoBackup = { on -> if (on) onChooseBackupFolder() else AutoBackup.disable() },
                syncPage = { s ->
                    SyncPage(
                        s,
                        onSend = { IosSync.send(data, onShareFile) },
                        onOpen = onPickBackup,
                        onChooseFolder = { services.chooseSyncFolder() },
                        onSyncNow = { IosFolderSync.syncNow(data) },
                    )
                },
                syncPaired = IosSync.pairing.value != null,
                onOpenLocked = {
                    expectLocked = true
                    onPickBackup()
                },
                // Widgets lassen sich auf dem iPhone nicht aus der App heraus anlegen: kurz erklären, wie es geht
                onAddWidget = { IosSync.note.value = SyncNote.WidgetHint },
                onShare = { IosShare.pending.value = it },
                languageLabel = languageLabel,
                onLanguage = ::openAppSettings,
            )
            ShareLayer(settings, Today.value, onShareFile)
            settings?.takeIf { it.onboardingDone }?.let { WidgetSync(it, Today.value) }
            SyncNoteLayer(settings?.colors.orEmpty(), settings?.font.orEmpty())
            LockedFilesLayer(settings?.colors.orEmpty(), settings?.font.orEmpty(), data, onShareFile)
            // Liegt über allem, damit nichts von der App durchscheint
            AppLockLayer(settings?.colors.orEmpty(), settings?.font.orEmpty())
        }
    }
}

/** Die App geht in den Hintergrund (aus Swift, scenePhase); wartenden Ordner-Abgleich noch erledigen */
fun appDidLeave() {
    AppLock.left()
    IosFolderSync.flush(data)
}

/**
 * Die App ist wieder vorne (aus Swift, scenePhase): fällige automatische Sicherung anlegen und
 * schauen, ob andere Geräte etwas Neues in den Abgleich-Ordner gelegt haben
 */
fun appDidReturn() {
    // Zeitzone und Tag neu lesen: Die App kann Tage im Hintergrund gelegen haben
    NSTimeZone.resetSystemTimeZone()
    Today.refresh()
    AppLock.returned()
    AutoBackup.runIfDue(data, storeAutoBackup)
    IosFolderSync.schedule(data)
}

/** Ordner für den Abgleich gewählt (aus Swift): gleich abgleichen */
fun syncFolderChosen() = IosFolderSync.chosen(data)

/** Ordner für die automatische Sicherung gewählt: gleich die erste Sicherung anlegen */
fun autoBackupFolderChosen() {
    AutoBackup.refresh()
    AutoBackup.runIfDue(data, storeAutoBackup)
}

/** Swift hat die automatische Sicherung abgelegt (oder es nicht geschafft) */
fun autoBackupStored() = AutoBackup.refresh()

/** Ob Swift die App in der App-Übersicht abdecken soll */
fun appLockOn(): Boolean = AppLock.enabled.value

/** Name der Sprache, in der die App gerade läuft, in dieser Sprache (z. B. „Deutsch“) */
private val languageLabel: String by lazy {
    val code = NSBundle.mainBundle.preferredLocalizations.firstOrNull() as? String ?: "en"
    val locale = NSLocale(localeIdentifier = code)
    (locale.displayNameForKey(NSLocaleIdentifier, code) ?: code).replaceFirstChar { it.uppercase() }
}

/**
 * Öffnet die Seite von Since Us in den iPhone-Einstellungen. Dort steht unter „Sprache“ jede
 * Sprache aus CFBundleLocalizations (project.yml); nach dem Wechsel startet das System die App neu.
 */
private fun openAppSettings() {
    val url = NSURL.URLWithString(UIApplicationOpenSettingsURLString) ?: return
    UIApplication.sharedApplication.openURL(url, options = emptyMap<Any?, Any>(), completionHandler = null)
}

/** Fragt wie auf Android nach dem Passwort, schreibt die Sicherung in den Zwischenspeicher und reicht sie an Swift weiter */
private fun exportBackup(onShareFile: (String) -> Unit) {
    val name = "since-us-backup-" + LocalDate.now()
    LockedFiles.protect(LockedFileReader.Kind.BACKUP, name, onShareFile) {
        val path = NSTemporaryDirectory().trimEnd('/') + "/" + name + ".zip"
        path.takeIf { runCatching { data.exportBackup(path) }.isSuccess }
    }
}

/**
 * Übernimmt die Sicherung unter [path] in die App und löscht die Datei danach. Ist es keine
 * Sicherung von Since Us, bleibt alles, wie es war, und ein Hinweis erscheint.
 * Eine Abgleich-Datei vom anderen Handy wird stattdessen mit den eigenen Daten zusammengeführt.
 */
@OptIn(ExperimentalForeignApi::class)
fun importBackup(path: String) {
    // Geschützte Datei: erst nach dem Passwort fragen (Sicherung oder Fotobuch)
    val wantedLocked = expectLocked
    expectLocked = false
    if (LockedFiles.offer(path)) return
    if (wantedLocked) {
        LockedFiles.notLocked(path)
        return
    }
    scope.launch {
        if (IosSync.isSyncFile(path)) {
            setImportFailed(false)
            IosSync.import(data, path)
            NSFileManager.defaultManager.removeItemAtPath(path, error = null)
            return@launch
        }
        val ok = runCatching {
            FileSource(path).use { source -> data.importBackup(ZipReader(source)) }
        }.isSuccess
        setImportFailed(!ok)
        NSFileManager.defaultManager.removeItemAtPath(path, error = null)
    }
}

/** Die gewählte Datei ließ sich nicht kopieren */
fun showBackupError() {
    setImportFailed(true)
}

/**
 * Räumt beim Start Kopien aus dem letzten Mal weg, die nichts mehr braucht: ausgewählte Fotos
 * (sie liegen längst als eigene Kopie in der App) und Sicherungen oder Abgleich-Dateien, die
 * zum Speichern oder Teilen angeboten wurden. Sonst blieben sie liegen, bis iOS selbst aufräumt.
 */
@OptIn(ExperimentalForeignApi::class)
private fun cleanTemporaryFiles() {
    val fm = NSFileManager.defaultManager
    val tmp = NSTemporaryDirectory().trimEnd('/')
    fm.removeItemAtPath("$tmp/picked", error = null)
    val names = fm.contentsOfDirectoryAtPath(tmp, error = null).orEmpty().filterIsInstance<String>()
    names.filter { it.startsWith("since-us-") && (it.endsWith(".zip") || it.endsWith(".${SyncCodec.EXTENSION}")) }
        .forEach { fm.removeItemAtPath("$tmp/$it", error = null) }
    // Entschlüsselte Reste, falls die App mitten im Abgleich oder beim Öffnen einer geschützten Datei endete
    names.filter { it.startsWith("sync-in-") || it.startsWith("sync-out-") || it.startsWith("unlocked-") }
        .forEach { fm.removeItemAtPath("$tmp/$it", error = null) }
    // Fotobücher (PDF) und geschützte Dateien zum Teilen; Name hängt von der Sprache ab
    names.filter { it.endsWith(".pdf") || it.endsWith(".${LockedFileWriter.EXTENSION}") }
        .forEach { fm.removeItemAtPath("$tmp/$it", error = null) }
}
