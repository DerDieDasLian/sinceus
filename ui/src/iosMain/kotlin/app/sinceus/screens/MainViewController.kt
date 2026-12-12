package app.sinceus.screens

import androidx.compose.ui.window.ComposeUIViewController
import app.sinceus.data.BackupReader
import app.sinceus.data.FileSource
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.dataWithBytes
import platform.Foundation.writeToFile
import platform.UIKit.UIViewController

/*
 * Einstieg für die Swift-App in iosApp. Swift kümmert sich um die Dateiauswahl und das Speichern
 * der Sicherung, Kotlin um das Lesen und die Bildschirme.
 */

private val holder = BackupHolder()

/** Der Bildschirm der App; [onPickBackup] öffnet in Swift die Dateiauswahl */
fun MainViewController(onPickBackup: () -> Unit): UIViewController =
    ComposeUIViewController { PreviewApp(holder, onPickBackup, ::storePhoto) }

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

/**
 * Legt ein Foto aus der Sicherung im Zwischenspeicher der App ab, damit die Bildschirme es wie
 * auf Android über seinen Pfad laden können. iOS darf den Ordner leeren, die Sicherung bleibt ja.
 */
@OptIn(ExperimentalForeignApi::class)
private fun storePhoto(folder: String, name: String, bytes: ByteArray): String? {
    if (bytes.isEmpty() || !BackupReader.isSafeName(name)) return null
    val dir = NSTemporaryDirectory().trimEnd('/') + "/backup-photos/" + folder
    NSFileManager.defaultManager.createDirectoryAtPath(dir, withIntermediateDirectories = true, attributes = null, error = null)
    val path = "$dir/$name"
    val data = bytes.usePinned { NSData.dataWithBytes(it.addressOf(0), bytes.size.toULong()) }
    return if (data.writeToFile(path, atomically = true)) path else null
}
