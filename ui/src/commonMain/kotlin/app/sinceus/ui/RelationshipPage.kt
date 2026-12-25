package app.sinceus.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.sinceus.data.LoveSettings
import app.sinceus.data.MAX_PEOPLE
import app.sinceus.data.PeopleCodec
import app.sinceus.data.Person
import app.sinceus.data.RelationKind
import app.sinceus.data.Relationship
import app.sinceus.data.Travel
import app.sinceus.data.isBefore
import app.sinceus.data.mediumDate
import app.sinceus.data.minusYears
import app.sinceus.data.newId
import app.sinceus.data.now
import app.sinceus.data.plusDays
import app.sinceus.ui.res.Res
import app.sinceus.ui.res.add_person
import app.sinceus.ui.res.add_relationship
import app.sinceus.ui.res.back
import app.sinceus.ui.res.discard
import app.sinceus.ui.res.distance_hint
import app.sinceus.ui.res.distance_hint_summary
import app.sinceus.ui.res.distance_meeting
import app.sinceus.ui.res.distance_mode
import app.sinceus.ui.res.distance_mode_summary
import app.sinceus.ui.res.distance_zone
import app.sinceus.ui.res.distance_zone_none
import app.sinceus.ui.res.edit_relationship
import app.sinceus.ui.res.not_set
import app.sinceus.ui.res.ok
import app.sinceus.ui.res.rel_section_before
import app.sinceus.ui.res.rel_section_general
import app.sinceus.ui.res.relationship_before
import app.sinceus.ui.res.relationship_before_hint
import app.sinceus.ui.res.relationship_before_invalid
import app.sinceus.ui.res.relationship_before_since
import app.sinceus.ui.res.relationship_before_summary
import app.sinceus.ui.res.relationship_cant_save
import app.sinceus.ui.res.relationship_color
import app.sinceus.ui.res.relationship_color_auto
import app.sinceus.ui.res.relationship_color_number
import app.sinceus.ui.res.relationship_kind
import app.sinceus.ui.res.relationship_label
import app.sinceus.ui.res.relationship_label_hint
import app.sinceus.ui.res.relationship_members
import app.sinceus.ui.res.relationship_members_hint
import app.sinceus.ui.res.relationship_notify
import app.sinceus.ui.res.relationship_start_title
import app.sinceus.ui.res.relationship_start_title_help
import app.sinceus.ui.res.relationship_start_title_hint
import app.sinceus.ui.res.relationship_widget
import app.sinceus.ui.res.remove_relationship
import app.sinceus.ui.res.remove_relationship_confirm
import app.sinceus.ui.res.save
import app.sinceus.ui.res.section_notifications
import app.sinceus.ui.res.start_time_optional
import app.sinceus.ui.res.together_since_date
import app.sinceus.ui.res.travel_title
import app.sinceus.ui.res.unsaved_invalid
import app.sinceus.ui.res.unsaved_text
import app.sinceus.ui.res.unsaved_title
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/**
 * Eine Beziehung bearbeiten, als eigene Seite mit Abschnitten
 * (Allgemein, Davor, Fernbeziehung, Mitteilungen) statt in einem langen Fenster.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RelationshipPage(
    settings: LoveSettings,
    relationship: Relationship,
    isNew: Boolean,
    onClose: () -> Unit,
    onDelete: () -> Unit,
    onWidget: (String) -> Unit,
    /** Neuen Menschen speichern, direkt von hier aus */
    onAddPerson: (Person) -> Unit = {},
    /** Fenster zum Anlegen eines Menschen (liegt bei den Einstellungen); null = kein Knopf */
    personDialog: (@Composable (person: Person, onDismiss: () -> Unit, onSave: (Person) -> Unit) -> Unit)? = null,
    onSave: (Relationship) -> Unit,
) {
    var draft by remember { mutableStateOf(relationship) }
    var pick by remember { mutableStateOf<String?>(null) }
    var newPerson by remember { mutableStateOf<Person?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    var askSave by remember { mutableStateOf(false) }
    var showWhy by remember { mutableStateOf(false) }
    val canDelete = !isNew && settings.relationships.size > 1
    val valid = draft.members.size >= 2 && (draft.before == null || draft.earlier != null)
    val changed = draft != relationship
    val back = { if (changed) askSave = true else onClose() }
    // Bei Änderungen bleibt die Seite stehen und fragt nach
    val backPreview = rememberBackPreview(stays = changed, onBack = back)
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    val clear = ListItemDefaults.colors(containerColor = Color.Transparent)

    Scaffold(
        modifier = Modifier.backPreview(backPreview).nestedScroll(scroll.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text(stringResource(if (isNew) Res.string.add_relationship else Res.string.edit_relationship)) },
                navigationIcon = {
                    IconButton(onClick = back) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(Res.string.back))
                    }
                },
                actions = {
                    // Immer antippbar: sonst bleibt der Knopf grau und niemand weiß, was fehlt
                    TextButton(onClick = { if (valid) onSave(draft) else showWhy = true }) {
                        Text(
                            stringResource(Res.string.save),
                            color = if (valid) Color.Unspecified else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                        )
                    }
                },
                scrollBehavior = scroll,
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Section(stringResource(Res.string.rel_section_general)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(Res.string.relationship_members), style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        settings.people.forEach { p ->
                            val selected = p.id in draft.members
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    draft = draft.copy(members = if (selected) draft.members - p.id else draft.members + p.id)
                                },
                                label = { Text(p.name) },
                            )
                        }
                        // Wer noch fehlt, kann gleich hier angelegt werden (sonst nur über Menschen)
                        if (personDialog != null && settings.people.size < MAX_PEOPLE) {
                            AssistChip(
                                onClick = { newPerson = Person(newId(), "") },
                                label = { Text(stringResource(Res.string.add_person)) },
                                leadingIcon = { Icon(Icons.Rounded.PersonAdd, null, Modifier.size(18.dp)) },
                            )
                        }
                    }
                    // Sonst bleibt Speichern ohne Erklärung grau
                    if (draft.members.size < 2) {
                        Text(
                            stringResource(Res.string.relationship_members_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    Text(stringResource(Res.string.relationship_kind), style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RelationKind.entries.forEach { k ->
                            FilterChip(
                                selected = draft.kind == k,
                                // Hat die frühere Phase dieselbe Art, tauschen beide
                                onClick = { draft = draft.copy(kind = k, before = if (draft.before == k) draft.kind else draft.before) },
                                label = { Text(stringResource(k.title)) },
                                leadingIcon = { Icon(k.icon, null, Modifier.size(18.dp)) },
                            )
                        }
                    }
                    // Farbe nur, wenn es mehrere Beziehungen gibt: dann erkennt man sie auf einen Blick
                    if (settings.relationships.any { it.id != draft.id }) {
                        Text(stringResource(Res.string.relationship_color), style = MaterialTheme.typography.titleSmall)
                        RelationshipColorPicker(
                            selected = draft.color,
                            automatic = settings.colorOf(draft.copy(color = null)),
                        ) { draft = draft.copy(color = it) }
                    }
                    OutlinedTextField(
                        draft.label,
                        { draft = draft.copy(label = it) },
                        label = { Text(stringResource(Res.string.relationship_label)) },
                        placeholder = { Text(stringResource(Res.string.relationship_label_hint)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        draft.startTitle,
                        { draft = draft.copy(startTitle = it.take(PeopleCodec.MAX_TITLE)) },
                        label = { Text(stringResource(Res.string.relationship_start_title)) },
                        placeholder = { Text(stringResource(Res.string.relationship_start_title_hint)) },
                        supportingText = { Text(stringResource(Res.string.relationship_start_title_help)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Divider()
                ListItem(
                    headlineContent = { Text(stringResource(Res.string.together_since_date)) },
                    supportingContent = { Text(mediumDate(draft.startDate), color = MaterialTheme.colorScheme.primary) },
                    leadingContent = { Icon(Icons.Rounded.CalendarMonth, null) },
                    colors = clear,
                    modifier = Modifier.clickable { pick = "date" },
                )
                Divider()
                ListItem(
                    headlineContent = { Text(stringResource(Res.string.start_time_optional)) },
                    supportingContent = {
                        Text(
                            draft.startTime?.let { timeText(it) } ?: stringResource(Res.string.not_set),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    },
                    leadingContent = { Icon(Icons.Rounded.Schedule, null) },
                    colors = clear,
                    modifier = Modifier.clickable { pick = "time" },
                )
            }

            // Frühere Phase, z. B. erst befreundet und dann ein Paar
            Section(stringResource(Res.string.rel_section_before)) {
                val hasBefore = draft.before != null
                val toggleBefore = {
                    draft = if (hasBefore) {
                        draft.copy(before = null, beforeStart = null)
                    } else {
                        draft.copy(
                            before = RelationKind.entries.first { it != draft.kind },
                            beforeStart = draft.beforeStart ?: draft.startDate.minusYears(1),
                        )
                    }
                }
                ListItem(
                    headlineContent = { Text(stringResource(Res.string.relationship_before)) },
                    supportingContent = { Text(stringResource(Res.string.relationship_before_summary)) },
                    leadingContent = { Icon(Icons.Rounded.History, null) },
                    trailingContent = { Switch(checked = hasBefore, onCheckedChange = null) },
                    colors = clear,
                    modifier = Modifier.toggleable(value = hasBefore, role = Role.Switch) { toggleBefore() },
                )
                if (hasBefore) {
                    FlowRow(
                        Modifier.padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        RelationKind.entries.filter { it != draft.kind }.forEach { k ->
                            FilterChip(
                                selected = draft.before == k,
                                onClick = { draft = draft.copy(before = k) },
                                label = { Text(stringResource(k.title)) },
                                leadingIcon = { Icon(k.icon, null, Modifier.size(18.dp)) },
                            )
                        }
                    }
                    val beforeStart = draft.beforeStart ?: draft.startDate
                    val ok = beforeStart.isBefore(draft.startDate)
                    ListItem(
                        headlineContent = { Text(stringResource(Res.string.relationship_before_since)) },
                        supportingContent = {
                            Text(
                                if (ok) mediumDate(beforeStart) else stringResource(Res.string.relationship_before_invalid),
                                color = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                            )
                        },
                        leadingContent = { Icon(Icons.Rounded.CalendarMonth, null) },
                        colors = clear,
                        modifier = Modifier.clickable { pick = "before" },
                    )
                }
            }

            Section(stringResource(Res.string.distance_mode)) {
                ListItem(
                    headlineContent = { Text(stringResource(Res.string.distance_mode)) },
                    supportingContent = { Text(stringResource(Res.string.distance_mode_summary)) },
                    leadingContent = { Icon(draft.travel.icon, null) },
                    trailingContent = { Switch(checked = draft.distance, onCheckedChange = null) },
                    colors = clear,
                    modifier = Modifier.toggleable(value = draft.distance, role = Role.Switch) { draft = draft.copy(distance = it) },
                )
                if (draft.distance) {
                    Divider()
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(Res.string.travel_title), style = MaterialTheme.typography.titleSmall)
                        TravelChips(draft.travel) { draft = draft.copy(travel = it) }
                    }
                    Divider()
                    ListItem(
                        headlineContent = { Text(stringResource(Res.string.distance_zone)) },
                        supportingContent = {
                            Text(
                                draft.farPlaceName ?: stringResource(Res.string.distance_zone_none),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        },
                        leadingContent = { Icon(Icons.Rounded.Public, null) },
                        colors = clear,
                        modifier = Modifier.clickable { pick = "zone" },
                    )
                    Divider()
                    ListItem(
                        headlineContent = { Text(stringResource(Res.string.distance_meeting)) },
                        supportingContent = {
                            Text(
                                draft.nextMeeting?.let(::mediumDate) ?: stringResource(Res.string.not_set),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        },
                        leadingContent = { Icon(Icons.Rounded.Event, null) },
                        colors = clear,
                        modifier = Modifier.clickable { pick = "meet" },
                    )
                    Divider()
                    ListItem(
                        headlineContent = { Text(stringResource(Res.string.distance_hint)) },
                        supportingContent = { Text(stringResource(Res.string.distance_hint_summary)) },
                        leadingContent = { Icon(Icons.Rounded.Lightbulb, null) },
                        trailingContent = { Switch(checked = draft.meetingHint, onCheckedChange = null) },
                        colors = clear,
                        modifier = Modifier.toggleable(value = draft.meetingHint, role = Role.Switch) {
                            draft = draft.copy(meetingHint = it)
                        },
                    )
                }
            }

            Section(stringResource(Res.string.section_notifications)) {
                ListItem(
                    headlineContent = { Text(stringResource(Res.string.relationship_notify)) },
                    leadingContent = { Icon(Icons.Rounded.NotificationsActive, null) },
                    trailingContent = { Switch(checked = draft.notify, onCheckedChange = null) },
                    colors = clear,
                    modifier = Modifier.toggleable(value = draft.notify, role = Role.Switch) { draft = draft.copy(notify = it) },
                )
                if (!isNew && settings.relationships.size > 1) {
                    val inWidget = settings.widget.id == relationship.id
                    Divider()
                    ListItem(
                        headlineContent = { Text(stringResource(Res.string.relationship_widget)) },
                        leadingContent = { Icon(Icons.Rounded.Widgets, null) },
                        trailingContent = {
                            RadioButton(selected = inWidget, onClick = { onWidget(relationship.id) })
                        },
                        colors = clear,
                        modifier = Modifier.clickable { onWidget(relationship.id) },
                    )
                }
            }

            if (canDelete) {
                TextButton(
                    onClick = { if (confirmDelete) onDelete() else confirmDelete = true },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.padding(top = 8.dp),
                ) {
                    Text(
                        stringResource(
                            if (confirmDelete) Res.string.remove_relationship_confirm else Res.string.remove_relationship,
                        ),
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showWhy) {
        AlertDialog(
            onDismissRequest = { showWhy = false },
            title = { Text(stringResource(Res.string.relationship_cant_save)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (draft.members.size < 2) Text(stringResource(Res.string.relationship_members_hint))
                    if (draft.before != null && draft.earlier == null) Text(stringResource(Res.string.relationship_before_hint))
                }
            },
            confirmButton = { TextButton(onClick = { showWhy = false }) { Text(stringResource(Res.string.ok)) } },
        )
    }

    if (askSave) {
        AlertDialog(
            onDismissRequest = { askSave = false },
            title = { Text(stringResource(Res.string.unsaved_title)) },
            text = { Text(stringResource(if (valid) Res.string.unsaved_text else Res.string.unsaved_invalid)) },
            confirmButton = {
                if (valid) {
                    TextButton(onClick = {
                        askSave = false
                        onSave(draft)
                    }) { Text(stringResource(Res.string.save)) }
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    askSave = false
                    onClose()
                }) { Text(stringResource(Res.string.discard)) }
            },
        )
    }

    val dialog = personDialog
    newPerson?.let { fresh ->
        if (dialog != null) dialog(fresh, { newPerson = null }) {
            onAddPerson(it)
            draft = draft.copy(members = draft.members + it.id)
            newPerson = null
        }
    }

    when (pick) {
        "date" -> DateDialog(draft.startDate, onDismiss = { pick = null }) {
            // Liegt die frühere Phase danach nicht mehr davor, rückt sie mit, statt das Speichern still zu sperren
            val before = draft.beforeStart
            draft = if (before != null && !before.isBefore(it)) {
                draft.copy(startDate = it, beforeStart = it.minusYears(1))
            } else {
                draft.copy(startDate = it)
            }
            pick = null
        }
        "before" -> DateDialog(
            draft.beforeStart ?: draft.startDate.minusYears(1),
            onDismiss = { pick = null },
            title = Res.string.relationship_before_since,
        ) {
            draft = draft.copy(beforeStart = it)
            pick = null
        }
        "time" -> TimeDialog(
            stringResource(Res.string.start_time_optional),
            draft.startTime,
            onDismiss = { pick = null },
            onClear = {
                draft = draft.copy(startTime = null)
                pick = null
            },
        ) {
            draft = draft.copy(startTime = it)
            pick = null
        }
        "zone" -> ZoneDialog(current = draft.farZone, currentPlace = draft.farPlaceName, onDismiss = { pick = null }) { zone, place ->
            draft = draft.copy(farZone = zone, farPlace = place)
            pick = null
        }
        "meet" -> DateDialog(
            draft.nextMeeting ?: LocalDate.now().plusDays(7),
            onDismiss = { pick = null },
            title = Res.string.distance_meeting,
        ) {
            draft = draft.copy(nextMeeting = it)
            pick = null
        }
    }
}

/** Farbwahl einer Beziehung: automatisch oder eine der festen Farben */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RelationshipColorPicker(selected: Int?, automatic: Color, onPick: (Int?) -> Unit) {
    val auto = stringResource(Res.string.relationship_color_auto)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ColorDot(automatic, selected == null, auto, showAuto = true) { onPick(null) }
        RelationshipColors.forEachIndexed { i, color ->
            ColorDot(color, selected == i, stringResource(Res.string.relationship_color_number, i + 1)) { onPick(i) }
        }
    }
}

@Composable
private fun ColorDot(color: Color, selected: Boolean, description: String, showAuto: Boolean = false, onClick: () -> Unit) {
    Box(
        Modifier
            .size(40.dp)
            .clip(pickShape(CircleShape, BlobShape(if (selected) Blob.Flower else Blob.Cookie)))
            .background(color)
            .border(
                if (selected) 3.dp else 1.dp,
                if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant,
                pickShape(CircleShape, BlobShape(if (selected) Blob.Flower else Blob.Cookie)),
            )
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        if (showAuto) Icon(Icons.Rounded.AutoAwesome, null, Modifier.size(18.dp), tint = Color.Black.copy(alpha = 0.6f))
    }
}
