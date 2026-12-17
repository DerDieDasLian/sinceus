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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.sinceus.data.MomentTags
import app.sinceus.data.now
import app.sinceus.ui.HomeScreen
import app.sinceus.ui.MomentEditorScreen
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/**
 * Die App auf iPhone und Desktop: Startseite und Momente bearbeiten, Daten aus [data].
 * Ohne Daten erscheint der Willkommensbildschirm zum Öffnen einer Sicherung von Android.
 * Das Zahnrad öffnet vorerst die Auswahl einer Sicherung, bis die Einstellungen umgezogen sind.
 */
@Composable
fun SinceUsApp(data: AppData, onPickBackup: () -> Unit, importFailed: Boolean) {
    val texts = remember { Texts.current() }
    val settings by data.settings.collectAsState(null)
    val scope = rememberCoroutineScope()
    val today = remember { LocalDate.now() }
    // Moment im Editor: "" = neuer Moment, sonst seine ID
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    var newOn by remember { mutableStateOf<LocalDate?>(null) }
    var suggestion by remember { mutableStateOf<String?>(null) }
    val s = settings
    if (s == null) {
        SinceUsTheme { Screen { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() } } }
        return
    }
    if (!s.onboardingDone) {
        SinceUsTheme { Screen { Welcome(texts, broken = importFailed, onPickBackup) } }
        return
    }
    SinceUsTheme(s.colors) {
        Screen {
            Box(Modifier.fillMaxSize()) {
                val id = editing
                if (id != null) {
                    MomentEditorScreen(
                        existing = s.moments.firstOrNull { it.id == id },
                        suggestedTitle = suggestion,
                        defaultDate = newOn ?: today,
                        onClose = { editing = null },
                        onSave = { moment, photos ->
                            scope.launch { data.saveMoment(moment, photos) }
                            editing = null
                        },
                        onDelete = {
                            scope.launch { data.deleteMoment(it.id) }
                            editing = null
                        },
                        relationships = s.relationships.map { it.id to s.namesOf(it) },
                        defaultRelationship = if (s.showAll) null else s.relationship.id,
                        knownTags = MomentTags.all(s.moments),
                        tagIcons = s.tagIcons,
                        onEditTag = { from, to, icon -> scope.launch { data.editTag(from, to, icon) } },
                        onDeleteTag = { tag -> scope.launch { data.deleteTag(tag) } },
                    )
                } else {
                    HomeScreen(
                        s,
                        today,
                        onOpenSettings = onPickBackup,
                        onPageChange = { page -> scope.launch { data.setHomePage(page) } },
                        onAddMoment = { title ->
                            suggestion = title
                            newOn = null
                            editing = ""
                        },
                        onAddMomentOn = { day ->
                            suggestion = null
                            newOn = day
                            editing = ""
                        },
                        onOpenMoment = {
                            suggestion = null
                            editing = it.id
                        },
                        onNewestFirst = { on -> scope.launch { data.setNewestFirst(on) } },
                        onSelect = { sel -> scope.launch { data.setSelected(sel) } },
                        onEditTag = { from, to, icon -> scope.launch { data.editTag(from, to, icon) } },
                        onDeleteTag = { tag -> scope.launch { data.deleteTag(tag) } },
                        onSaveRelationship = { r -> scope.launch { data.saveRelationship(r) } },
                    )
                }
                if (importFailed) {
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
private fun Screen(content: @Composable () -> Unit) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) { content() }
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
