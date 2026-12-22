package app.sinceus.screens

import androidx.compose.runtime.mutableStateOf
import app.sinceus.data.now
import app.sinceus.data.nowMillis
import app.sinceus.ui.AutoBackupInfo
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import platform.Foundation.NSFileManager
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUserDefaults

/**
 * Automatische Sicherung auf dem iPhone: einmal einen Ordner in der Dateien-App wählen
 * (z. B. iCloud Drive oder "Auf meinem iPhone"), dann legt die App dort jede Woche eine
 * Sicherung ab. Das iPhone führt Hintergrundaufgaben nicht verlässlich pünktlich aus,
 * darum sichert die App beim Öffnen, wenn die letzte Sicherung eine Woche alt ist.
 *
 * Kotlin schreibt die Sicherung, Swift (AutoBackupFolder in iosApp) merkt sich den Ordner,
 * legt die Datei dort ab und behält die drei neuesten. Die Angaben gehören zu diesem Gerät
 * und stehen deshalb in NSUserDefaults, nicht in der Sicherung.
 */
internal object AutoBackup {
    // Gleiche Schlüssel wie in AutoBackupFolder (Swift)
    private const val BOOKMARK = "auto_backup_bookmark"
    private const val NAME = "auto_backup_name"
    private const val LAST = "auto_backup_last"
    private const val PREFIX = "since-us-auto-"
    private const val WEEK_MS = 7L * 24 * 60 * 60 * 1000

    /** Etwas Spielraum, damit eine Sicherung am selben Wochentag nicht knapp verpasst wird */
    private const val SLACK_MS = 2L * 60 * 60 * 1000

    private val defaults get() = NSUserDefaults.standardUserDefaults
    private val scope = MainScope()
    private var running = false

    /** Gewählter Ordner und letzte Sicherung, null = aus */
    val info = mutableStateOf(load())

    private fun load(): AutoBackupInfo? {
        if (defaults.objectForKey(BOOKMARK) == null) return null
        return AutoBackupInfo(defaults.stringForKey(NAME).orEmpty(), defaults.doubleForKey(LAST).toLong())
    }

    fun isDue(last: Long, now: Long): Boolean = now - last >= WEEK_MS - SLACK_MS

    /** Swift hat einen Ordner gewählt oder eine Sicherung abgelegt (oder es nicht geschafft) */
    fun refresh() {
        info.value = load()
        running = false
    }

    fun disable() {
        listOf(BOOKMARK, NAME, LAST).forEach { defaults.removeObjectForKey(it) }
        refresh()
    }

    /**
     * Schreibt eine Sicherung in den Zwischenspeicher und gibt sie an [store] (Swift) weiter,
     * wenn die Sicherung an ist und die letzte mindestens eine Woche alt ist.
     */
    @OptIn(ExperimentalForeignApi::class)
    fun runIfDue(data: AppData, store: (String) -> Unit) {
        val state = info.value ?: return
        if (running || !isDue(state.last, nowMillis())) return
        running = true
        scope.launch {
            val path = NSTemporaryDirectory().trimEnd('/') + "/" + PREFIX + LocalDate.now() + ".zip"
            val written = runCatching { data.exportBackup(path) }.isSuccess
            if (written) {
                store(path)
            } else {
                // Nie eine halbe Sicherung liegen lassen, die wie eine echte aussieht
                NSFileManager.defaultManager.removeItemAtPath(path, error = null)
                running = false
            }
        }
    }
}
