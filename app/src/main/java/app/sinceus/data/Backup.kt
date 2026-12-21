package app.sinceus.data

import kotlinx.datetime.LocalDate
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

/** Aufbau der Sicherungsdatei (ZIP): backup.json plus die Fotos in photos/, slides/ und moments/. */
object Backup {
    const val MIME = "application/zip"
    const val JSON = BackupReader.JSON
    const val PHOTOS = BackupReader.PHOTOS
    const val SLIDES = BackupReader.SLIDES
    const val MOMENTS = BackupReader.MOMENTS
    val FOLDERS = setOf(PHOTOS, SLIDES, MOMENTS)

    /** Größte erlaubte backup.json, schützt vor kaputten oder untergeschobenen Dateien */
    private const val MAX_JSON_BYTES = BackupReader.MAX_JSON_BYTES

    fun fileName(today: LocalDate) = "since-us-backup-$today.zip"

    /** Nur einfache Dateinamen ohne Ordner oder „..“, damit nichts außerhalb des App-Speichers landet */
    fun isSafeName(name: String) = BackupReader.isSafeName(name)

    /** Größtes erlaubtes Foto in einer Sicherung oder Abgleich-Datei; verkleinerte Fotos sind weit darunter */
    const val MAX_PHOTO_BYTES = BackupReader.MAX_PHOTO_BYTES

    /** So viel Platz bleibt beim Einspielen immer frei, damit das Handy nicht volläuft */
    private const val KEEP_FREE_BYTES = 200L * 1024 * 1024

    /** Wie viel eine Sicherung beim Einspielen insgesamt in [dir] schreiben darf */
    fun budget(dir: File): Long = (dir.usableSpace - KEEP_FREE_BYTES).coerceAtLeast(0)

    /**
     * Kopiert höchstens [max] Bytes und wirft, wenn es mehr sind. Schützt vor kaputten oder
     * präparierten Dateien, die beim Einspielen sonst den Speicher füllen könnten.
     * Liefert die Zahl der kopierten Bytes.
     */
    internal fun copyLimited(input: InputStream, out: OutputStream, max: Long): Long {
        val buffer = ByteArray(8192)
        var total = 0L
        while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            total += n
            if (total > max) throw IOException("file too large")
            out.write(buffer, 0, n)
        }
        return total
    }

    /**
     * Verschiebt [source] nach [target] und ersetzt eine vorhandene Datei. Im selben Speicher braucht
     * das keinen zusätzlichen Platz. Klappt das Umbenennen nicht, wird kopiert und das Original gelöscht.
     */
    internal fun move(source: File, target: File) {
        target.parentFile?.mkdirs()
        if (target.exists()) target.delete()
        if (source.renameTo(target)) return
        source.copyTo(target, overwrite = true)
        source.delete()
    }

    internal fun readLimited(input: InputStream): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            out.write(buffer, 0, n)
            if (out.size() > MAX_JSON_BYTES) throw IOException("backup.json too large")
        }
        return out.toByteArray()
    }
}
