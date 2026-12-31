package app.sinceus.data.sync

import kotlinx.coroutines.sync.Mutex

/**
 * Immer nur ein Abgleich gleichzeitig: Datei öffnen, Datei senden und Ordner-Abgleich teilen sich
 * diese Sperre. Sonst könnten zwei Läufe gleichzeitig dieselben Daten zusammenführen.
 */
object SyncLock {
    val mutex = Mutex()
}
