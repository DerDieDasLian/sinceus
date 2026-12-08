package app.sinceus.screens

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.sinceus.data.BackupCore
import app.sinceus.data.BackupReader
import app.sinceus.data.ByteSource
import app.sinceus.data.ZipReader

/** Was die Vorschau gerade zeigt */
sealed interface PreviewState {
    /** Noch keine Sicherung gewählt */
    data object Empty : PreviewState

    /** Die gewählte Datei ist keine Sicherung; [previous] bleibt sichtbar, wenn es eine gab */
    data class Broken(val previous: Loaded?) : PreviewState

    class Loaded(val core: BackupCore, val zip: ZipReader) : PreviewState {
        /** Foto aus der Sicherung, null wenn es fehlt oder zu groß ist */
        fun photo(folder: String, name: String): ByteArray? =
            runCatching { zip.read("$folder/$name", BackupReader.MAX_PHOTO_BYTES) }.getOrNull()
    }
}

/** Hält die geöffnete Sicherung. Jede Plattform reicht ihre Datei als [ByteSource] herein. */
class BackupHolder {
    var state: PreviewState by mutableStateOf(PreviewState.Empty)
        private set

    private var open: AutoCloseable? = null

    /**
     * Prüft [source] und zeigt sie an. Klappt das, wird die vorige Datei geschlossen und true
     * zurückgegeben; sonst bleibt die vorige Sicherung, und [source] wird geschlossen.
     */
    fun <T> show(source: T): Boolean where T : ByteSource, T : AutoCloseable {
        val loaded = runCatching {
            val zip = ZipReader(source)
            PreviewState.Loaded(BackupReader.read(zip), zip)
        }.getOrNull()
        if (loaded == null) {
            runCatching { source.close() }
            failed()
            return false
        }
        runCatching { open?.close() }
        open = source
        state = loaded
        return true
    }

    /** Die gewählte Datei ließ sich nicht öffnen; die vorige Sicherung bleibt sichtbar */
    fun failed() {
        state = PreviewState.Broken(current())
    }

    /** Schließt die geöffnete Datei, z. B. bevor sie ersetzt wird */
    fun close() {
        runCatching { open?.close() }
        open = null
        state = PreviewState.Empty
    }

    private fun current(): PreviewState.Loaded? = when (val s = state) {
        is PreviewState.Loaded -> s
        is PreviewState.Broken -> s.previous
        PreviewState.Empty -> null
    }
}
