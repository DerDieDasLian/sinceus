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
import app.sinceus.data.now
import kotlinx.datetime.LocalDate
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import platform.Foundation.NSBundle
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUserDomainMask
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
    AppData(documents, VERSION_CODE)
}

/** Version aus Xcode (MARKETING_VERSION in iosApp/project.yml) */
private val versionName: String
    get() = NSBundle.mainBundle.infoDictionary?.get("CFBundleShortVersionString") as? String ?: "?"

/** Die zuletzt gewählte Datei war keine Sicherung von Since Us */
private val importFailed = mutableStateOf(false)

/** Die nächste gewählte Datei soll ein geschütztes Fotobuch oder eine geschützte Sicherung sein */
private var expectLocked = false

/** Legt eine automatische Sicherung im gewählten Ordner ab (Swift) */
private var storeAutoBackup: (String) -> Unit = {}

/**
 * Der Bildschirm der App; [onPickBackup] öffnet in Swift die Dateiauswahl,
 * [onShareFile] bietet eine fertige Datei zum Speichern oder Teilen an.
 * [onChooseBackupFolder] lässt einen Ordner für die automatische Sicherung wählen,
 * [onStoreAutoBackup] legt eine fertige Sicherung dort ab.
 */
fun MainViewController(
    onPickBackup: () -> Unit,
    onShareFile: (String) -> Unit,
    onChooseBackupFolder: () -> Unit,
    onStoreAutoBackup: (String) -> Unit,
): UIViewController {
    storeAutoBackup = onStoreAutoBackup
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
                onOpenLocked = {
                    expectLocked = true
                    onPickBackup()
                },
            )
            LockedFilesLayer(settings?.colors.orEmpty(), settings?.font.orEmpty(), data, onShareFile)
            // Liegt über allem, damit nichts von der App durchscheint
            AppLockLayer(settings?.colors.orEmpty(), settings?.font.orEmpty())
        }
    }
}

/** Die App geht in den Hintergrund (aus Swift, scenePhase) */
fun appDidLeave() = AppLock.left()

/** Die App ist wieder vorne (aus Swift, scenePhase); fällige automatische Sicherung anlegen */
fun appDidReturn() {
    AppLock.returned()
    AutoBackup.runIfDue(data, storeAutoBackup)
}

/** Ordner für die automatische Sicherung gewählt: gleich die erste Sicherung anlegen */
fun autoBackupFolderChosen() {
    AutoBackup.refresh()
    AutoBackup.runIfDue(data, storeAutoBackup)
}

/** Swift hat die automatische Sicherung abgelegt (oder es nicht geschafft) */
fun autoBackupStored() = AutoBackup.refresh()

/** Ob Swift die App in der App-Übersicht abdecken soll */
fun appLockOn(): Boolean = AppLock.enabled.value

/** Schreibt die Sicherung in den Zwischenspeicher und reicht sie an Swift weiter */
private fun exportBackup(onShareFile: (String) -> Unit) {
    scope.launch {
        val path = NSTemporaryDirectory().trimEnd('/') + "/since-us-backup-" + LocalDate.now() + ".zip"
        if (runCatching { data.exportBackup(path) }.isSuccess) onShareFile(path)
    }
}

/**
 * Übernimmt die Sicherung unter [path] in die App und löscht die Datei danach. Ist es keine
 * Sicherung von Since Us, bleibt alles, wie es war, und ein Hinweis erscheint.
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
        val ok = runCatching {
            FileSource(path).use { source -> data.importBackup(ZipReader(source)) }
        }.isSuccess
        importFailed.value = !ok
        NSFileManager.defaultManager.removeItemAtPath(path, error = null)
    }
}

/** Die gewählte Datei ließ sich nicht kopieren */
fun showBackupError() {
    importFailed.value = true
}
