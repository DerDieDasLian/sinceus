package app.sinceus.screens

import androidx.compose.runtime.mutableStateOf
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

/**
 * Der Bildschirm der App; [onPickBackup] öffnet in Swift die Dateiauswahl,
 * [onShareFile] bietet eine fertige Datei zum Speichern oder Teilen an.
 */
fun MainViewController(onPickBackup: () -> Unit, onShareFile: (String) -> Unit): UIViewController =
    ComposeUIViewController {
        SinceUsApp(data, onPickBackup, importFailed.value, versionName, onExportBackup = { exportBackup(onShareFile) })
    }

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
