package app.sinceus.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.sinceus.data.FunFacts
import app.sinceus.data.LoveSettings
import app.sinceus.data.MAX_PEOPLE
import app.sinceus.data.Person
import app.sinceus.data.Relationship
import app.sinceus.data.mediumDate
import app.sinceus.data.minusYears
import app.sinceus.data.now
import app.sinceus.data.ofUtcMillis
import app.sinceus.data.plusDays
import app.sinceus.data.toUtcMillis
import app.sinceus.ui.res.Res
import app.sinceus.ui.res.add_person
import app.sinceus.ui.res.add_time_optional
import app.sinceus.ui.res.adjust
import app.sinceus.ui.res.allow_notifications
import app.sinceus.ui.res.backup_restore_onboarding
import app.sinceus.ui.res.birthday
import app.sinceus.ui.res.distance_meeting
import app.sinceus.ui.res.distance_zone
import app.sinceus.ui.res.done
import app.sinceus.ui.res.holidays_text
import app.sinceus.ui.res.holidays_title
import app.sinceus.ui.res.lets_go
import app.sinceus.ui.res.name_n
import app.sinceus.ui.res.next
import app.sinceus.ui.res.notifications_on
import app.sinceus.ui.res.notify_time_title
import app.sinceus.ui.res.ob_birthday_add
import app.sinceus.ui.res.ob_birthdays
import app.sinceus.ui.res.ob_date_sub
import app.sinceus.ui.res.ob_date_title
import app.sinceus.ui.res.ob_days_sub
import app.sinceus.ui.res.ob_days_title
import app.sinceus.ui.res.ob_distance_no
import app.sinceus.ui.res.ob_distance_sub
import app.sinceus.ui.res.ob_distance_title
import app.sinceus.ui.res.ob_distance_yes
import app.sinceus.ui.res.ob_meeting_on
import app.sinceus.ui.res.ob_meeting_optional
import app.sinceus.ui.res.ob_names_poly_hint
import app.sinceus.ui.res.ob_names_sub
import app.sinceus.ui.res.ob_names_title
import app.sinceus.ui.res.ob_notify_sub
import app.sinceus.ui.res.ob_notify_title
import app.sinceus.ui.res.ob_photo_sub
import app.sinceus.ui.res.ob_photo_title
import app.sinceus.ui.res.pick_photo
import app.sinceus.ui.res.presets_short
import app.sinceus.ui.res.remove
import app.sinceus.ui.res.skip
import app.sinceus.ui.res.start_time_optional
import app.sinceus.ui.res.time_label
import app.sinceus.ui.res.travel_title
import app.sinceus.ui.res.welcome
import app.sinceus.ui.res.welcome_sub
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource

private const val STEPS = 7

/** Schritte, die man überspringen kann: Fernbeziehung, besondere Tage, Foto */
private val OPTIONAL = setOf(3, 4, 5)

/** Einrichtung beim ersten Start: Namen, Datum, Fernbeziehung, besondere Tage, Foto, Mitteilungen. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingScreen(
    settings: LoveSettings,
    notificationsAllowed: Boolean,
    onNames: (List<String>) -> Unit,
    onStartDate: (LocalDate) -> Unit,
    onPickPhoto: () -> Unit,
    onAdjustPhoto: () -> Unit,
    onPreset: (Int) -> Unit,
    onNotifications: (Boolean) -> Unit,
    onNotifyTime: (Int, Int) -> Unit,
    onFinish: () -> Unit,
    onStartTime: (LocalTime?) -> Unit,
    step: Int,
    onStep: (Int) -> Unit,
    /** Daten aus einer Sicherungsdatei laden, z. B. auf einem neuen Handy */
    onRestoreBackup: (() -> Unit)? = null,
    /** Fernbeziehung und Verkehrsmittel der ersten Beziehung */
    onSaveRelationship: (Relationship) -> Unit = {},
    /** Geburtstage */
    onSavePerson: (Person) -> Unit = {},
    /** Feiertage, die nicht mitgezählt werden */
    onHiddenFacts: (Set<FunFacts.Kind>) -> Unit = {},
) {
    // Alle Namen; mit „Weitere Person“ kommen Felder dazu (Poly-Modus)
    var names by rememberSaveable { mutableStateOf(ArrayList(settings.people.map { it.name })) }
    var presets by remember { mutableStateOf(false) }
    var time by remember { mutableStateOf(false) }
    var startTime by remember { mutableStateOf(false) }
    // Offenes Fenster im Schritt Fernbeziehung oder Geburtstage: "zone", "meet" oder "birthday:<id>"
    var pick by remember { mutableStateOf<String?>(null) }
    val date = rememberDatePickerState(
        initialSelectedDateMillis = settings.startDate.toUtcMillis(),
    )

    rememberBackPreview(enabled = step > 0, stays = true) { onStep(step - 1) }

    fun next() {
        when (step) {
            1 -> onNames(names)
            2 -> date.selectedDateMillis?.let {
                onStartDate(LocalDate.ofUtcMillis(it))
            }
        }
        if (step == STEPS - 1) onFinish() else onStep(step + 1)
    }

    val progress by animateFloatAsState((step + 1f) / STEPS, label = "progress")

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding(),
    ) {
        if (step > 0) {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
            )
        }
        AnimatedContent(
            targetState = step,
            transitionSpec = {
                val dir = if (targetState > initialState) 1 else -1
                (slideInHorizontally { dir * it / 3 } + fadeIn()) togetherWith
                    (slideOutHorizontally { -dir * it / 3 } + fadeOut())
            },
            label = "step",
            modifier = Modifier.weight(1f),
        ) { s ->
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                when (s) {
                    0 -> Welcome()
                    1 -> Step(stringResource(Res.string.ob_names_title), stringResource(Res.string.ob_names_sub)) {
                        val caps = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
                        names.forEachIndexed { i, name ->
                            if (i > 0) Spacer(Modifier.height(12.dp))
                            OutlinedTextField(
                                name,
                                { value -> names = ArrayList(names).apply { set(i, value) } },
                                label = { Text(stringResource(Res.string.name_n, i + 1)) },
                                singleLine = true,
                                keyboardOptions = caps,
                                trailingIcon = if (i >= 2) {
                                    {
                                        IconButton(onClick = { names = ArrayList(names).apply { removeAt(i) } }) {
                                            Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.remove))
                                        }
                                    }
                                } else {
                                    null
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        if (names.size < MAX_PEOPLE) {
                            TextButton(
                                onClick = { names = ArrayList(names).apply { add("") } },
                                modifier = Modifier.padding(top = 8.dp),
                            ) {
                                Icon(Icons.Rounded.PersonAdd, null)
                                Text(stringResource(Res.string.add_person), Modifier.padding(start = 8.dp))
                            }
                        }
                        Text(
                            stringResource(Res.string.ob_names_poly_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                    2 -> Step(stringResource(Res.string.ob_date_title), stringResource(Res.string.ob_date_sub)) {
                        Card(
                            shape = RoundedCornerShape(28.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        ) { DatePicker(state = date, title = null, headline = null, showModeToggle = true) }
                        FilledTonalButton(
                            onClick = { startTime = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp),
                        ) {
                            Icon(Icons.Rounded.Schedule, null)
                            Text(
                                settings.startTime?.let { stringResource(Res.string.time_label, timeText(it)) }
                                    ?: stringResource(Res.string.add_time_optional),
                                Modifier.padding(start = 8.dp),
                            )
                        }
                    }
                    3 -> Step(stringResource(Res.string.ob_distance_title), stringResource(Res.string.ob_distance_sub)) {
                        val rel = settings.relationships.first()
                        Choice(
                            selected = !rel.distance,
                            icon = Icons.Rounded.Home,
                            text = stringResource(Res.string.ob_distance_no),
                        ) { onSaveRelationship(rel.copy(distance = false)) }
                        Spacer(Modifier.height(12.dp))
                        Choice(
                            selected = rel.distance,
                            icon = rel.travel.icon,
                            text = stringResource(Res.string.ob_distance_yes),
                        ) { onSaveRelationship(rel.copy(distance = true)) }
                        if (rel.distance) {
                            Text(
                                stringResource(Res.string.travel_title),
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 24.dp, bottom = 8.dp),
                            )
                            TravelChips(rel.travel) { onSaveRelationship(rel.copy(travel = it)) }
                            FilledTonalButton(
                                onClick = { pick = "zone" },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 16.dp),
                            ) {
                                Icon(Icons.Rounded.Public, null)
                                Text(
                                    rel.farPlaceName ?: stringResource(Res.string.distance_zone),
                                    Modifier.padding(start = 8.dp),
                                )
                            }
                            FilledTonalButton(
                                onClick = { pick = "meet" },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp),
                            ) {
                                Icon(Icons.Rounded.Event, null)
                                Text(
                                    rel.nextMeeting?.let { stringResource(Res.string.ob_meeting_on, mediumDate(it)) }
                                        ?: stringResource(Res.string.ob_meeting_optional),
                                    Modifier.padding(start = 8.dp),
                                )
                            }
                        }
                    }
                    4 -> Step(stringResource(Res.string.ob_days_title), stringResource(Res.string.ob_days_sub)) {
                        Text(
                            stringResource(Res.string.ob_birthdays),
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                        )
                        settings.people.forEach { p ->
                            FilledTonalButton(
                                onClick = { pick = "birthday:${p.id}" },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp),
                            ) {
                                Icon(Icons.Rounded.CardGiftcard, null)
                                Text(
                                    p.birthday?.let { "${p.name}: ${mediumDate(it)}" }
                                        ?: stringResource(Res.string.ob_birthday_add, p.name),
                                    Modifier.padding(start = 8.dp),
                                )
                            }
                        }
                        Text(
                            stringResource(Res.string.holidays_title),
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 16.dp),
                        )
                        Text(
                            stringResource(Res.string.holidays_text),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Card(
                            shape = cardShape(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                        ) { HolidayChecks(settings.hiddenFacts, onHiddenFacts) }
                    }
                    5 -> Step(stringResource(Res.string.ob_photo_title), stringResource(Res.string.ob_photo_sub)) {
                        Box(
                            Modifier
                                .fillMaxWidth(0.75f)
                                .aspectRatio(if (LocalExpressive.current) 1f else 0.8f)
                                .clip(pickShape(RoundedCornerShape(28.dp), BlobShape(Blob.Cookie))),
                        ) {
                            CouplePhoto(settings, Modifier.fillMaxSize())
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .background(PhotoScrim),
                            )
                        }
                        Spacer(Modifier.height(20.dp))
                        Button(onClick = onPickPhoto, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Rounded.AddPhotoAlternate, null)
                            Text(stringResource(Res.string.pick_photo), Modifier.padding(start = 8.dp))
                        }
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilledTonalButton(onClick = { presets = true }, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.Collections, null)
                                Text(stringResource(Res.string.presets_short), Modifier.padding(start = 8.dp))
                            }
                            if (settings.photoPath != null) {
                                FilledTonalButton(onClick = onAdjustPhoto, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Rounded.OpenWith, null)
                                    Text(stringResource(Res.string.adjust), Modifier.padding(start = 8.dp))
                                }
                            }
                        }
                    }
                    else -> Step(
                        stringResource(Res.string.ob_notify_title),
                        stringResource(Res.string.ob_notify_sub),
                    ) {
                        Icon(
                            Icons.Rounded.NotificationsActive,
                            null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(72.dp),
                        )
                        Spacer(Modifier.height(24.dp))
                        if (settings.notificationsEnabled && notificationsAllowed) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.CheckCircle, null, tint = MaterialTheme.colorScheme.primary)
                                Text(stringResource(Res.string.notifications_on), Modifier.padding(start = 8.dp))
                            }
                        } else {
                            Button(onClick = { onNotifications(true) }, modifier = Modifier.fillMaxWidth()) {
                                Text(stringResource(Res.string.allow_notifications))
                            }
                        }
                        FilledTonalButton(
                            onClick = { time = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                        ) {
                            Icon(Icons.Rounded.Schedule, null)
                            Text(
                                stringResource(
                                    Res.string.time_label,
                                    timeText(LocalTime(settings.notifyHour, settings.notifyMinute)),
                                ),
                                Modifier.padding(start = 8.dp),
                            )
                        }
                    }
                }
            }
        }

        if (step == 0) {
            // Erste Seite: zwei gleich große Knöpfe untereinander, Loslegen oben,
            // darunter alles aus einer Sicherung zurückholen (neues Handy oder neu installiert)
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(onClick = ::next, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                    Text(stringResource(Res.string.lets_go))
                }
                if (onRestoreBackup != null) {
                    OutlinedButton(onClick = onRestoreBackup, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                        Icon(Icons.Rounded.Restore, null, Modifier.size(20.dp))
                        Text(stringResource(Res.string.backup_restore_onboarding), Modifier.padding(start = 8.dp))
                    }
                }
            }
        } else {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Namen und Datum sind Pflicht, Fernbeziehung, besondere Tage und Foto können warten
                if (step in OPTIONAL) {
                    TextButton(onClick = { onStep(step + 1) }) { Text(stringResource(Res.string.skip)) }
                }
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = ::next,
                    enabled = step != 1 || names.count { it.isNotBlank() } >= 2,
                ) {
                    Text(if (step == STEPS - 1) stringResource(Res.string.done) else stringResource(Res.string.next))
                }
            }
        }
    }

    if (presets) {
        PresetDialog(settings.presetIndex, onDismiss = { presets = false }) {
            onPreset(it)
            presets = false
        }
    }
    if (time) {
        TimeDialog(
            stringResource(Res.string.notify_time_title),
            LocalTime(settings.notifyHour, settings.notifyMinute),
            onDismiss = { time = false },
        ) {
            onNotifyTime(it.hour, it.minute)
            time = false
        }
    }
    val current = pick
    when {
        current == "zone" -> ZoneDialog(
            current = settings.relationships.first().farZone,
            currentPlace = settings.relationships.first().farPlaceName,
            onDismiss = { pick = null },
        ) { zone, place ->
            onSaveRelationship(settings.relationships.first().copy(farZone = zone, farPlace = place))
            pick = null
        }
        current == "meet" -> DateDialog(
            settings.relationships.first().nextMeeting ?: LocalDate.now().plusDays(7),
            onDismiss = { pick = null },
            title = Res.string.distance_meeting,
        ) {
            onSaveRelationship(settings.relationships.first().copy(nextMeeting = it))
            pick = null
        }
        current != null && current.startsWith("birthday:") -> {
            val person = settings.person(current.removePrefix("birthday:"))
            if (person != null) {
                DateDialog(
                    person.birthday ?: LocalDate.now().minusYears(25),
                    onDismiss = { pick = null },
                    title = Res.string.birthday,
                ) {
                    onSavePerson(person.copy(birthday = it))
                    pick = null
                }
            }
        }
    }
    if (startTime) {
        TimeDialog(
            stringResource(Res.string.start_time_optional),
            settings.startTime,
            onDismiss = { startTime = false },
            onClear = {
                onStartTime(null)
                startTime = false
            },
        ) {
            onStartTime(it)
            startTime = false
        }
    }
}

@Composable
private fun Welcome() {
    Spacer(Modifier.height(96.dp))
    Box(
        Modifier
            .size(160.dp)
            .clip(pickShape(RoundedCornerShape(48.dp), BlobShape(Blob.Cookie)))
            .background(Presets[0].brush),
        contentAlignment = Alignment.Center,
    ) {
        BeatingHeart(size = 80.dp)
    }
    Text(
        stringResource(Res.string.welcome),
        style = MaterialTheme.typography.displayMedium,
        modifier = Modifier.padding(top = 40.dp),
    )
    Text(
        stringResource(Res.string.welcome_sub),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(top = 12.dp, start = 16.dp, end = 16.dp),
    )
}

/** Große Auswahlkarte, z. B. „Wir wohnen nah beieinander“ */
@Composable
private fun Choice(selected: Boolean, icon: ImageVector, text: String, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        shape = cardShape(),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .semantics { this.selected = selected },
    ) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary)
            Text(
                text,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 16.dp),
            )
            if (selected) Icon(Icons.Rounded.CheckCircle, null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}

@Composable
private fun Step(title: String, subtitle: String, content: @Composable ColumnScope.() -> Unit) {
    Text(
        title,
        style = MaterialTheme.typography.headlineMedium,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(top = 24.dp),
    )
    Text(
        subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(top = 8.dp, bottom = 28.dp),
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally, content = content)
}
