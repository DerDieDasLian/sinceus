package app.sinceus.screens

import androidx.compose.runtime.mutableStateOf
import app.sinceus.data.newId
import app.sinceus.data.nowMillis
import app.sinceus.data.sync.SyncCodec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path.Companion.toPath
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSUserDefaults
import platform.UIKit.UIApplication
import platform.UIKit.UIBackgroundTaskInvalid

/** Stand des Ordner-Abgleichs für die Seite „Abgleich“ */
internal class FolderState(val name: String, val last: Long, val failed: Boolean)

/**
 * Abgleich über einen Ordner, wie auf Android: Man wählt einmal einen Ordner, den eine andere
 * App (z. B. iCloud Drive) mit den anderen Geräten abgleicht. Since Us selbst braucht dafür kein
 * Internet.
 *
 * Jedes Gerät schreibt nur seine eigene Datei (since-us-sync-<Geräte-Nummer>.sinceus) und liest
 * die Dateien der anderen Geräte, die mit demselben Schlüssel gekoppelt sind. Gleiche Dateinamen
 * wie auf Android, damit iPhone und Android denselben Ordner nutzen können. Der Zugriff auf den
 * Ordner (Lesezeichen, koordiniertes Lesen und Schreiben) liegt in Swift.
 *
 * Abgeglichen wird beim Öffnen der App, kurz nach Änderungen und auf Knopfdruck. Ordner,
 * Geräte-Nummer und was schon gelesen wurde gehören zu diesem Gerät.
 */
internal object IosFolderSync {
    private const val DEVICE = "folder_sync_device"
    private const val LAST = "folder_sync_last"
    private const val FAILED = "folder_sync_failed"
    private const val SEEN = "folder_sync_seen"
    private const val WRITTEN = "folder_sync_written"

    private const val PREFIX = "since-us-sync-"
    private val NAME = Regex("^since-us-sync-([a-z0-9]{1,32})\\.${SyncCodec.EXTENSION}$")

    /** Etwas warten nach einer Änderung, damit mehrere Änderungen hintereinander nur eine Datei ergeben */
    const val AFTER_CHANGE_MS = 15_000L

    /** Ergebnis: wie viele Dateien anderer Geräte gelesen und wie viele Momente dabei geändert wurden */
    class Outcome(val read: Int, val changes: Int)

    private val scope = MainScope()
    private val lock = Mutex()
    private var planned: Job? = null

    val state = mutableStateOf<FolderState?>(null)

    private val defaults get() = NSUserDefaults.standardUserDefaults

    fun refresh() {
        val name = IosSync.services?.syncFolderName()
        state.value = name?.let { FolderState(it, defaults.doubleForKey(LAST).toLong(), defaults.boolForKey(FAILED)) }
    }

    /** Zufällige Nummer dieses Geräts, bleibt auch beim Wechsel des Ordners gleich */
    private fun deviceId(): String =
        defaults.stringForKey(DEVICE) ?: newId().lowercase().also { defaults.setObject(it, DEVICE) }

    private fun fileName(device: String) = "$PREFIX$device.${SyncCodec.EXTENSION}"

    /** true, wenn [name] die Datei eines anderen Geräts ist (Konfliktkopien von Ordner-Apps zählen nicht) */
    private fun isOtherDevice(name: String, own: String): Boolean {
        val id = NAME.matchEntire(name)?.groupValues?.get(1) ?: return false
        return id != own
    }

    /** Swift hat einen neuen Ordner gewählt: von vorn anfangen und gleich abgleichen */
    fun chosen(data: AppData) {
        listOf(LAST, FAILED, SEEN, WRITTEN).forEach { defaults.removeObjectForKey(it) }
        refresh()
        syncNow(data)
    }

    /** Ordner-Abgleich ausschalten; die Dateien im Ordner und die Geräte-Nummer bleiben */
    fun disable() {
        planned?.cancel()
        IosSync.services?.forgetSyncFolder()
        listOf(LAST, FAILED, SEEN, WRITTEN).forEach { defaults.removeObjectForKey(it) }
        refresh()
    }

    /** Plant einen Abgleich in [delayMs]; ein schon geplanter wird dabei ersetzt */
    fun schedule(data: AppData, delayMs: Long = 0) {
        if (state.value == null || IosSync.pairing.value == null) return
        planned?.cancel()
        planned = scope.launch {
            delay(delayMs)
            runCatching { run(data) }
        }
    }

    /**
     * Die App geht in den Hintergrund: Wartet noch ein Abgleich nach einer Änderung, läuft er
     * sofort, solange iOS der App dafür noch ein paar Sekunden gibt.
     */
    fun flush(data: AppData) {
        val job = planned ?: return
        if (!job.isActive) return
        job.cancel()
        val app = UIApplication.sharedApplication
        var task = UIBackgroundTaskInvalid
        task = app.beginBackgroundTaskWithExpirationHandler {
            app.endBackgroundTask(task)
            task = UIBackgroundTaskInvalid
        }
        planned = scope.launch {
            runCatching { run(data) }
            if (task != UIBackgroundTaskInvalid) app.endBackgroundTask(task)
        }
    }

    /** Jetzt abgleichen und das Ergebnis oben kurz anzeigen */
    fun syncNow(data: AppData) {
        planned?.cancel()
        planned = scope.launch {
            IosSync.note.value = try {
                val outcome = run(data)
                when {
                    outcome == null -> null
                    outcome.read == 0 -> SyncNote.FolderNothingNew
                    else -> SyncNote.FolderDone(outcome.changes)
                }
            } catch (e: Exception) {
                SyncNote.FolderFailed
            }
        }
    }

    /**
     * Neue Dateien anderer Geräte einlesen, danach die eigene Datei schreiben, falls sich etwas
     * geändert hat. null = kein Ordner gewählt oder nicht gekoppelt. Wirft eine Exception, wenn
     * der Ordner nicht erreichbar ist.
     */
    suspend fun run(data: AppData): Outcome? = lock.withLock {
        val services = IosSync.services ?: return null
        if (services.syncFolderName() == null) return null
        val pairing = IosSync.pairing.value ?: return null
        try {
            val outcome = sync(data, services, pairing)
            defaults.setDouble(nowMillis().toDouble(), LAST)
            defaults.setBool(false, FAILED)
            outcome
        } catch (e: Exception) {
            defaults.setBool(true, FAILED)
            throw e
        } finally {
            refresh()
        }
    }

    private suspend fun sync(data: AppData, services: IosServices, pairing: IosPairing): Outcome {
        val tmp = NSTemporaryDirectory().trimEnd('/')
        val own = deviceId()
        val files = withContext(Dispatchers.IO) { services.syncFolderList() }
            ?.mapNotNull { line -> line.split('\t').takeIf { it.size == 2 }?.let { it[0] to it[1] } }
            ?: throw IllegalStateException("folder not readable")

        // Dateien der anderen Geräte, die sich seit dem letzten Mal geändert haben
        val seen = readSeen()
        var read = 0
        var changes = 0
        for ((name, stamp) in files) {
            if (!isOtherDevice(name, own) || seen[name] == stamp) continue
            val copy = "$tmp/folder-in-${nowMillis()}.sinceus"
            try {
                if (!withContext(Dispatchers.IO) { services.syncFolderRead(name, copy) }) continue
                if (!IosSync.belongsTo(copy, pairing)) {
                    // Gehört zu einer anderen Kopplung: nicht jedes Mal neu versuchen
                    seen[name] = stamp
                    continue
                }
                // Wird die Datei gerade noch hochgeladen, schlägt das Entschlüsseln fehl und sie kommt beim nächsten Mal dran
                val result = runCatching { IosSync.merge(data, copy, pairing) }.getOrNull() ?: continue
                seen[name] = stamp
                read++
                changes += result.added + result.changed + result.removed
            } finally {
                runCatching { FileSystem.SYSTEM.delete(copy.toPath(), mustExist = false) }
            }
        }
        // Dateien, die nicht mehr da sind, vergessen
        val names = files.map { it.first }.toSet()
        writeSeen(seen.filterKeys { it in names })

        // Eigene Datei nur neu schreiben, wenn sich etwas geändert hat oder sie fehlt
        val name = fileName(own)
        val current = IosSync.pairing.value ?: pairing
        val fingerprint = IosSync.fingerprint(data, current)
        if (files.none { it.first == name } || fingerprint == null || defaults.stringForKey(WRITTEN) != fingerprint) {
            val out = "$tmp/folder-out-${nowMillis()}.sinceus"
            try {
                IosSync.writeFile(data, current, out)
                if (!withContext(Dispatchers.IO) { services.syncFolderWrite(out, name) }) {
                    throw IllegalStateException("cannot write sync file")
                }
            } finally {
                runCatching { FileSystem.SYSTEM.delete(out.toPath(), mustExist = false) }
            }
            if (fingerprint != null) defaults.setObject(fingerprint, WRITTEN)
        }
        return Outcome(read, changes)
    }

    /** Zuletzt gelesener Stand (Änderungszeit und Größe) je Datei anderer Geräte */
    private fun readSeen(): MutableMap<String, String> {
        val stored = defaults.dictionaryForKey(SEEN) ?: return mutableMapOf()
        return stored.entries
            .mapNotNull { (k, v) -> if (k is String && v is String) k to v else null }
            .toMap()
            .toMutableMap()
    }

    private fun writeSeen(seen: Map<String, String>) {
        defaults.setObject(seen, SEEN)
    }
}
