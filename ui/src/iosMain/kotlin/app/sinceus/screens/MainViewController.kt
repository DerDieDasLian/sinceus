package app.sinceus.screens

import androidx.compose.ui.window.ComposeUIViewController
import app.sinceus.data.FileSource
import platform.UIKit.UIViewController

/*
 * Einstieg für die Swift-App in iosApp. Swift kümmert sich um die Dateiauswahl und das Speichern
 * der Sicherung, Kotlin um das Lesen und die Bildschirme.
 */

private val holder = BackupHolder()

/** Der Bildschirm der App; [onPickBackup] öffnet in Swift die Dateiauswahl */
fun MainViewController(onPickBackup: () -> Unit): UIViewController =
    ComposeUIViewController { PreviewApp(holder, onPickBackup) }

/** Öffnet die Sicherung unter [path]; false, wenn es keine Sicherung von Since Us ist */
fun openBackup(path: String): Boolean {
    val source = runCatching { FileSource(path) }.getOrNull()
    if (source == null) {
        holder.failed()
        return false
    }
    return holder.show(source)
}

/** Die gewählte Datei ließ sich nicht kopieren; die vorige Sicherung bleibt sichtbar */
fun showBackupError() = holder.failed()
