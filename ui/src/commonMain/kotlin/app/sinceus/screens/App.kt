package app.sinceus.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.sinceus.data.BackupReader
import app.sinceus.data.LoveSettings
import app.sinceus.data.now
import app.sinceus.ui.HomeScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate

/** Legt ein Foto aus der Sicherung als Datei ab (Ordner, Dateiname, Inhalt) und gibt den Pfad zurück */
typealias PhotoStore = (String, String, ByteArray) -> String?

/**
 * Die App ohne Einstellungen: die echte Startseite (Übersicht, Live, Momente) mit den Daten
 * einer Sicherung. Das Zahnrad öffnet vorerst die Auswahl einer anderen Sicherung.
 */
@Composable
fun PreviewApp(holder: BackupHolder, onPickBackup: () -> Unit, store: PhotoStore) {
    val texts = remember { Texts.current() }
    when (val state = holder.state) {
        PreviewState.Empty -> SinceUsTheme { Screen { Welcome(texts, broken = false, onPickBackup) } }
        is PreviewState.Broken -> if (state.previous == null) {
            SinceUsTheme { Screen { Welcome(texts, broken = true, onPickBackup) } }
        } else {
            Home(texts, state.previous, broken = true, onPickBackup, store)
        }
        is PreviewState.Loaded -> Home(texts, state, broken = false, onPickBackup, store)
    }
}

@Composable
private fun Screen(content: @Composable () -> Unit) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { content() }
}

/** Macht aus einer geöffneten Sicherung die Einstellungen der Startseite, Fotos landen über [store] als Dateien */
fun PreviewState.Loaded.toSettings(store: PhotoStore): LoveSettings {
    fun file(folder: String, name: String): String? = photo(folder, name)?.let { store(folder, name, it) }
    return LoveSettings(
        people = core.people,
        relationships = core.relationships,
        selected = core.selected,
        discreet = core.discreet,
        moments = core.moments.map { m -> m.mapPhotos { file(BackupReader.MOMENTS, it) } },
        photoPath = core.photo?.let { file(BackupReader.PHOTOS, it) },
    )
}

@Composable
private fun Home(texts: Texts, state: PreviewState.Loaded, broken: Boolean, onPickBackup: () -> Unit, store: PhotoStore) {
    val today = remember { LocalDate.now() }
    // Fotos auspacken dauert bei vielen Momenten etwas, das läuft nicht auf dem Hauptfaden
    val base by produceState<LoveSettings?>(null, state) {
        value = withContext(Dispatchers.Default) { state.toSettings(store) }
    }
    var selected by remember(state) { mutableStateOf<String?>(null) }
    val loaded = base
    if (loaded == null) {
        SinceUsTheme {
            Screen {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            }
        }
        return
    }
    val settings = selected?.let { loaded.copy(selected = it) } ?: loaded
    SinceUsTheme(settings.colors) {
        Screen {
            Box(Modifier.fillMaxSize()) {
                HomeScreen(
                    settings,
                    today,
                    onOpenSettings = onPickBackup,
                    onPageChange = {},
                    onSelect = { selected = it },
                )
                if (broken) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                            .padding(16.dp),
                    ) {
                        Box(Modifier.padding(12.dp)) { BrokenNote(texts) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Welcome(texts: Texts, broken: Boolean, onPickBackup: () -> Unit) {
    Column(
        Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(texts.appName, style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        Text(texts.preview, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(texts.welcome, textAlign = TextAlign.Center, modifier = Modifier.widthIn(max = 480.dp))
        Text(
            texts.howTo,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.widthIn(max = 480.dp),
        )
        if (broken) BrokenNote(texts)
        Button(onClick = onPickBackup) { Text(texts.pick) }
    }
}

@Composable
private fun BrokenNote(texts: Texts) {
    Text(
        texts.broken,
        color = MaterialTheme.colorScheme.error,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}
