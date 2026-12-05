package app.sinceus.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.sinceus.data.BackupCore
import app.sinceus.data.BackupReader
import app.sinceus.data.BirthdayMath
import app.sinceus.data.LoveMath
import app.sinceus.data.Milestone
import app.sinceus.data.Moment
import app.sinceus.data.MomentMath
import app.sinceus.data.Names
import app.sinceus.data.Relationship
import app.sinceus.data.daysBetween
import app.sinceus.data.now
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.decodeToImageBitmap

/** Die ganze Vorschau: Startseite mit Zähler, besonderen Tagen und Momenten aus einer Sicherung */
@Composable
fun PreviewApp(holder: BackupHolder, onPickBackup: () -> Unit) {
    val texts = remember { Texts.current() }
    SinceUsTheme {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            when (val state = holder.state) {
                PreviewState.Empty -> Welcome(texts, broken = false, onPickBackup)
                is PreviewState.Broken -> if (state.previous == null) {
                    Welcome(texts, broken = true, onPickBackup)
                } else {
                    Home(texts, state.previous, broken = true, onPickBackup)
                }
                is PreviewState.Loaded -> Home(texts, state, broken = false, onPickBackup)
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

@Composable
private fun Home(texts: Texts, state: PreviewState.Loaded, broken: Boolean, onPickBackup: () -> Unit) {
    val core = state.core
    val today = remember { LocalDate.now() }
    val upcoming = remember(core) { upcoming(core, today) }
    val moments = remember(core) { core.moments.sortedByDescending { it.date } }
    LazyColumn(
        Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(texts.appName, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    Text(texts.preview, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                OutlinedButton(onClick = onPickBackup) { Text(texts.pickOther) }
            }
        }
        if (broken) item { BrokenNote(texts) }
        items(core.relationships, key = { "r-" + it.id }) { r -> Counter(texts, core, r, today) }
        if (upcoming.isNotEmpty()) {
            item { Heading(texts.upcoming) }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        upcoming.forEach { (m, who) -> UpcomingRow(texts, m, who, today) }
                    }
                }
            }
        }
        item { Heading(texts.moments) }
        if (moments.isEmpty()) {
            item { Text(texts.noMoments, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        items(moments, key = { "m-" + it.id }) { m -> MomentCard(texts, state, m) }
        item {
            Text(
                texts.readOnly,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
            )
        }
    }
}

@Composable
private fun Heading(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
}

/** Namen einer Beziehung, im diskreten Modus nur Anfangsbuchstaben */
private fun names(core: BackupCore, r: Relationship): String {
    val names = r.members.mapNotNull { id -> core.people.firstOrNull { it.id == id }?.name }
    return Names.join(if (core.discreet) names.map { Names.initial(it) } else names)
}

@Composable
private fun Counter(texts: Texts, core: BackupCore, r: Relationship, today: LocalDate) {
    val together = remember(r, today) { LoveMath.together(r.startDate, today) }
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(names(core, r), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            Text(texts.days(together.totalDays), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
            Text(
                texts.period(together.period.years, together.period.months, together.period.days),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
            )
            Text(
                texts.together + " " + texts.date(r.startDate),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

/** Die nächsten besonderen Tage aller Beziehungen, mit Namen, wenn es mehrere Beziehungen gibt */
private fun upcoming(core: BackupCore, today: LocalDate): List<Pair<Milestone, String?>> {
    val several = core.relationships.size > 1
    val reminded = core.moments
    return (
        core.relationships.flatMap { r ->
            val who = if (several) names(core, r) else null
            LoveMath.upcoming(r.startDate, today, 4).map { it to who }
        } +
            MomentMath.upcoming(reminded, today, 4).map { it to null } +
            BirthdayMath.upcoming(core.people, today, 4).map { it to null } +
            MomentMath.planned(reminded, today, 4).map { it to null }
        )
        .sortedBy { it.first.date }
        .take(5)
}

@Composable
private fun UpcomingRow(texts: Texts, m: Milestone, who: String?, today: LocalDate) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(texts.milestone(m), fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (who != null) Text(who, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.padding(start = 12.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(texts.inDays(daysBetween(today, m.date)), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
            Text(texts.date(m.date), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun MomentCard(texts: Texts, state: PreviewState.Loaded, m: Moment) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        m.photoPath?.let { name -> MomentPhoto(state, name) }
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(m.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                texts.range(m.date, m.lastDay) + if (m.place.isNotBlank()) " · " + m.place else "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (m.note.isNotBlank()) {
                Text(m.note, style = MaterialTheme.typography.bodyMedium, maxLines = 4, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** Titelbild eines Moments, wird erst geladen, wenn die Karte zu sehen ist */
@OptIn(ExperimentalResourceApi::class)
@Composable
private fun MomentPhoto(state: PreviewState.Loaded, name: String) {
    var image by remember(name) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(state, name) {
        image = withContext(Dispatchers.Default) {
            runCatching { state.photo(BackupReader.MOMENTS, name)?.decodeToImageBitmap() }.getOrNull()
        }
    }
    val shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)
    Box(
        Modifier.fillMaxWidth().aspectRatio(16f / 10f).clip(shape).background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        image?.let {
            Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
    }
}
