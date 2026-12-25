package app.sinceus.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import app.sinceus.data.Moment
import app.sinceus.data.MomentTags
import app.sinceus.data.PhotoFrame
import app.sinceus.data.formatNumber
import app.sinceus.data.longDate
import app.sinceus.data.ofEpochDay
import app.sinceus.data.plusDays
import app.sinceus.data.toEpochDay
import app.sinceus.ui.res.Res
import app.sinceus.ui.res.adjust_crop
import app.sinceus.ui.res.back
import app.sinceus.ui.res.cancel
import app.sinceus.ui.res.days
import app.sinceus.ui.res.delete
import app.sinceus.ui.res.discard
import app.sinceus.ui.res.moment_add_end
import app.sinceus.ui.res.moment_add_photo
import app.sinceus.ui.res.moment_counter
import app.sinceus.ui.res.moment_counter_summary
import app.sinceus.ui.res.moment_cover_hint
import app.sinceus.ui.res.moment_date_from_photo
import app.sinceus.ui.res.moment_delete
import app.sinceus.ui.res.moment_delete_question
import app.sinceus.ui.res.moment_delete_text
import app.sinceus.ui.res.moment_edit
import app.sinceus.ui.res.moment_field_date
import app.sinceus.ui.res.moment_field_end
import app.sinceus.ui.res.moment_field_from
import app.sinceus.ui.res.moment_field_note
import app.sinceus.ui.res.moment_field_place
import app.sinceus.ui.res.moment_field_title
import app.sinceus.ui.res.moment_for
import app.sinceus.ui.res.moment_make_cover
import app.sinceus.ui.res.moment_more_photos
import app.sinceus.ui.res.moment_new
import app.sinceus.ui.res.moment_photo_position
import app.sinceus.ui.res.moment_remind
import app.sinceus.ui.res.moment_remind_summary
import app.sinceus.ui.res.moment_remove_end
import app.sinceus.ui.res.moment_remove_photo
import app.sinceus.ui.res.moment_share
import app.sinceus.ui.res.moment_tag_add
import app.sinceus.ui.res.moment_tag_new
import app.sinceus.ui.res.moment_tags
import app.sinceus.ui.res.moment_unsaved_no_title
import app.sinceus.ui.res.moment_unsaved_text
import app.sinceus.ui.res.poly_all
import app.sinceus.ui.res.save
import app.sinceus.ui.res.tag_celebration
import app.sinceus.ui.res.tag_date
import app.sinceus.ui.res.tag_everyday
import app.sinceus.ui.res.tag_milestone
import app.sinceus.ui.res.tag_trip
import app.sinceus.ui.res.unsaved_title
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Neuen Moment anlegen ([existing] = null, optional mit [suggestedTitle]) oder bestehenden bearbeiten.
 * [onSave] bekommt den Moment und die Fotos in gewünschter Reihenfolge: Pfade bisheriger Fotos
 * und Links (Android: content-Uri) neu gewählter Fotos. Das erste Foto ist das Titelbild.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalUuidApi::class)
@Composable
fun MomentEditorScreen(
    existing: Moment?,
    suggestedTitle: String?,
    defaultDate: LocalDate,
    onClose: () -> Unit,
    onSave: (Moment, List<String>) -> Unit,
    onDelete: (Moment) -> Unit,
    /** Beziehungen zur Auswahl als ID und Titel; nur bei mehreren wird gefragt, zu wem der Moment gehört */
    relationships: List<Pair<String, String>> = emptyList(),
    /** Vorauswahl für neue Momente, null = für alle */
    defaultRelationship: String? = null,
    /** Gespeicherten Moment als Bild teilen */
    onShare: (Moment) -> Unit = {},
    /** Schon benutzte Schlagwörter, als Vorschläge */
    knownTags: List<String> = emptyList(),
    /** Symbole der Schlagwörter (Issue #121) */
    tagIcons: Map<String, String> = emptyMap(),
    /** Schlagwort in allen Momenten umbenennen und/oder Symbol setzen (alter Name, neuer Name, Symbol) */
    onEditTag: (String, String, String?) -> Unit = { _, _, _ -> },
    /** Schlagwort aus allen Momenten nehmen */
    onDeleteTag: (String) -> Unit = {},
    /** Aufnahmedatum eines neu gewählten Fotos, null = unbekannt */
    readPhotoDate: suspend (String) -> LocalDate? = { null },
) {
    var title by rememberSaveable { mutableStateOf(existing?.title ?: suggestedTitle.orEmpty()) }
    var epochDay by rememberSaveable { mutableStateOf((existing?.date ?: defaultDate).toEpochDay()) }
    // Letzter Tag bei mehreren Tagen als Epochentag, null = nur ein Tag (Issue #77)
    var endDay by rememberSaveable { mutableStateOf(existing?.endDate?.takeIf { existing.isRange }?.toEpochDay()) }
    var note by rememberSaveable { mutableStateOf(existing?.note.orEmpty()) }
    var remind by rememberSaveable { mutableStateOf(existing?.yearlyReminder ?: true) }
    // Voller Zähler wie bei der Beziehung, z. B. für eine Hochzeit (Issue #113)
    var counter by rememberSaveable { mutableStateOf(existing?.counter ?: false) }
    var place by rememberSaveable { mutableStateOf(existing?.place.orEmpty()) }
    var tags by rememberSaveable { mutableStateOf(ArrayList(existing?.tags.orEmpty())) }
    // Lange gedrücktes Schlagwort, das gerade bearbeitet wird (Issue #120)
    var editingTag by rememberSaveable { mutableStateOf<String?>(null) }
    var newTag by rememberSaveable { mutableStateOf("") }
    fun addTag() {
        tags = ArrayList(MomentTags.clean(tags + newTag))
        newTag = ""
    }
    var relationship by rememberSaveable {
        mutableStateOf(if (existing != null) existing.relationshipId else defaultRelationship)
    }
    // Bisherige Fotos als Pfad, neu gewählte als content-Uri
    var photos by rememberSaveable { mutableStateOf(ArrayList(existing?.photos.orEmpty())) }
    // Gewählte Bildausschnitte je Foto (Issue #49), als Text, damit sie Drehen überstehen
    var framesText by rememberSaveable { mutableStateOf(PhotoFrame.encodeMap(existing?.frames.orEmpty())) }
    val frames = remember(framesText) { PhotoFrame.decodeMap(framesText) }
    var framing by rememberSaveable { mutableStateOf<Int?>(null) }
    var dateDialog by rememberSaveable { mutableStateOf(false) }
    var endDialog by rememberSaveable { mutableStateOf(false) }
    var deleteDialog by rememberSaveable { mutableStateOf(false) }
    var askSave by rememberSaveable { mutableStateOf(false) }

    // Neuer Moment: Solange niemand das Datum selbst gewählt hat, kommt es vom ersten Foto
    var dateChosen by rememberSaveable { mutableStateOf(existing != null) }
    var dateFromPhoto by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val pick = rememberPhotoPicker { picked ->
        if (picked.isEmpty()) return@rememberPhotoPicker
        val first = photos.isEmpty()
        photos = ArrayList((photos + picked).distinct())
        if (first && !dateChosen) {
            scope.launch {
                val taken = readPhotoDate(picked.first()) ?: return@launch
                if (dateChosen) return@launch
                epochDay = taken.toEpochDay()
                if ((endDay ?: Long.MAX_VALUE) <= epochDay) endDay = null
                dateFromPhoto = true
            }
        }
    }

    // Hat sich gegenüber dem gespeicherten Moment (oder dem leeren neuen) etwas geändert?
    val changed = title != (existing?.title ?: suggestedTitle.orEmpty()) ||
        epochDay != (existing?.date ?: defaultDate).toEpochDay() ||
        endDay != existing?.endDate?.takeIf { existing.isRange }?.toEpochDay() ||
        note != existing?.note.orEmpty() ||
        remind != (existing?.yearlyReminder ?: true) ||
        counter != (existing?.counter ?: false) ||
        place != existing?.place.orEmpty() ||
        tags.toList() != existing?.tags.orEmpty() ||
        newTag.isNotBlank() ||
        relationship != (if (existing != null) existing.relationshipId else defaultRelationship) ||
        photos.toList() != existing?.photos.orEmpty() ||
        frames.filterKeys { it in photos } != existing?.frames.orEmpty()
    val canSave = title.isNotBlank()
    fun save() {
        val moment = Moment(
            id = existing?.id ?: Uuid.random().toString(),
            title = title.trim(),
            date = LocalDate.ofEpochDay(epochDay),
            endDate = endDay?.takeIf { it > epochDay }?.let { LocalDate.ofEpochDay(it) },
            note = note.trim(),
            yearlyReminder = remind,
            counter = counter,
            relationshipId = relationship?.takeIf { id -> relationships.any { it.first == id } },
            // Ein angefangenes Schlagwort ohne Tippen auf Hinzufügen nicht verlieren
            tags = MomentTags.clean(tags + newTag),
            place = place.trim(),
            frames = frames.filterKeys { it in photos },
        )
        onSave(moment, photos)
    }
    // Zurück mit ungespeicherten Änderungen fragt erst nach, statt alles zu verwerfen
    fun close() {
        if (changed) askSave = true else onClose()
    }

    val backPreview = rememberBackPreview(stays = changed, onBack = ::close)

    Scaffold(
        modifier = Modifier.backPreview(backPreview),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (existing == null) Res.string.moment_new else Res.string.moment_edit)) },
                navigationIcon = {
                    IconButton(onClick = ::close) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(Res.string.back))
                    }
                },
                actions = {
                    if (existing != null) {
                        IconButton(onClick = { onShare(existing) }) {
                            Icon(Icons.Rounded.Share, contentDescription = stringResource(Res.string.moment_share))
                        }
                        IconButton(onClick = { deleteDialog = true }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(Res.string.moment_delete))
                        }
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(stringResource(Res.string.moment_field_title)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
            )
            ListItem(
                headlineContent = {
                    Text(stringResource(if (endDay != null) Res.string.moment_field_from else Res.string.moment_field_date))
                },
                supportingContent = {
                    Column {
                        Text(longDate(LocalDate.ofEpochDay(epochDay)), color = MaterialTheme.colorScheme.primary)
                        if (dateFromPhoto) {
                            Text(
                                stringResource(Res.string.moment_date_from_photo),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                leadingContent = { Icon(Icons.Rounded.CalendarMonth, null) },
                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier
                    .clip(pickShape(RoundedCornerShape(16.dp), RoundedCornerShape(28.dp)))
                    .clickable { dateDialog = true },
            )
            // Optional ein letzter Tag, z. B. für einen Urlaub (Issue #77)
            val end = endDay
            if (end == null) {
                TextButton(onClick = { endDialog = true }) {
                    Icon(Icons.Rounded.DateRange, null, modifier = Modifier.size(18.dp))
                    Text(stringResource(Res.string.moment_add_end), Modifier.padding(start = 8.dp))
                }
            } else {
                val days = end - epochDay + 1
                ListItem(
                    headlineContent = { Text(stringResource(Res.string.moment_field_end)) },
                    supportingContent = {
                        Column {
                            Text(longDate(LocalDate.ofEpochDay(end)), color = MaterialTheme.colorScheme.primary)
                            Text(
                                pluralStringResource(Res.plurals.days, days.toInt(), formatNumber(days)),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                    leadingContent = { Icon(Icons.Rounded.DateRange, null) },
                    trailingContent = {
                        IconButton(onClick = { endDay = null }) {
                            Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.moment_remove_end))
                        }
                    },
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier
                        .clip(pickShape(RoundedCornerShape(16.dp), RoundedCornerShape(28.dp)))
                        .clickable { endDialog = true },
                )
            }
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text(stringResource(Res.string.moment_field_note)) },
                minLines = 3,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = place,
                onValueChange = { place = it },
                label = { Text(stringResource(Res.string.moment_field_place)) },
                leadingIcon = { Icon(Icons.Rounded.Place, null) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.fillMaxWidth(),
            )
            TagPicker(
                selected = tags,
                suggestions = MomentTags.clean(knownTags.ifEmpty { TagSuggestions.map { stringResource(it) } }),
                newTag = newTag,
                onNewTag = { if (it.length <= MomentTags.MAX_LENGTH) newTag = it },
                onAdd = ::addTag,
                onToggle = { tag ->
                    tags = ArrayList(
                        if (tags.any { it.equals(tag, ignoreCase = true) }) tags.filterNot { it.equals(tag, ignoreCase = true) } else tags + tag,
                    )
                },
                icons = tagIcons,
                onLongPress = { editingTag = it },
            )

            if (photos.isNotEmpty()) {
                val adjust = stringResource(Res.string.adjust_crop)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(MOMENT_PHOTO_RATIO)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(onClickLabel = adjust) { framing = 0 },
                ) {
                    FramedPhoto(photoModel(photos.first()), frames[photos.first()], Modifier.fillMaxSize())
                    // Hinweis unten rechts: hier lässt sich der Ausschnitt verschieben
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.Black.copy(alpha = 0.5f))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Icon(Icons.Rounded.OpenWith, null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Text(
                            adjust,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            modifier = Modifier.padding(start = 6.dp),
                        )
                    }
                }
                if (photos.size > 1) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(photos, key = { _, item -> item }) { index, item ->
                            PhotoThumb(
                                model = photoModel(item),
                                frame = frames[item],
                                isCover = index == 0,
                                position = stringResource(Res.string.moment_photo_position, index + 1, photos.size),
                                onClick = { photos = ArrayList(listOf(item) + (photos - item)) },
                                onRemove = { photos = ArrayList(photos - item) },
                            )
                        }
                    }
                    Text(
                        stringResource(Res.string.moment_cover_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = pick) {
                        Icon(Icons.Rounded.AddPhotoAlternate, null)
                        Text(stringResource(Res.string.moment_more_photos), Modifier.padding(start = 8.dp))
                    }
                    if (photos.size == 1) {
                        TextButton(onClick = { photos = ArrayList() }) { Text(stringResource(Res.string.moment_remove_photo)) }
                    }
                }
            } else {
                FilledTonalButton(onClick = pick, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.AddPhotoAlternate, null)
                    Text(stringResource(Res.string.moment_add_photo), Modifier.padding(start = 8.dp))
                }
            }

            if (relationships.size > 1) {
                Column {
                    Text(
                        stringResource(Res.string.moment_for),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = relationship == null,
                            onClick = { relationship = null },
                            label = { Text(stringResource(Res.string.poly_all)) },
                        )
                        relationships.forEach { (id, name) ->
                            FilterChip(
                                selected = relationship == id,
                                onClick = { relationship = id },
                                label = { Text(name) },
                            )
                        }
                    }
                }
            }

            ListItem(
                headlineContent = { Text(stringResource(Res.string.moment_remind)) },
                supportingContent = { Text(stringResource(Res.string.moment_remind_summary)) },
                trailingContent = { Switch(checked = remind, onCheckedChange = null) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier.toggleable(value = remind, role = Role.Switch) { remind = it },
            )

            ListItem(
                headlineContent = { Text(stringResource(Res.string.moment_counter)) },
                supportingContent = { Text(stringResource(Res.string.moment_counter_summary)) },
                trailingContent = { Switch(checked = counter, onCheckedChange = null) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier.toggleable(value = counter, role = Role.Switch) {
                    counter = it
                    // Ein voller Zähler feiert auch die Jahrestage
                    if (it) remind = true
                },
            )

            Button(
                onClick = ::save,
                enabled = canSave,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
            ) { Text(stringResource(Res.string.save)) }
        }
    }

    framing?.let { start ->
        PhotoFrameEditor(
            photos = photos,
            models = photos.map(::photoModel),
            frames = frames,
            start = start,
            onCancel = { framing = null },
            onDone = {
                framesText = PhotoFrame.encodeMap(it)
                framing = null
            },
        )
    }
    if (dateDialog) {
        DateDialog(
            LocalDate.ofEpochDay(epochDay),
            onDismiss = { dateDialog = false },
            title = Res.string.moment_field_date,
        ) {
            epochDay = it.toEpochDay()
            // Liegt der erste Tag jetzt am oder nach dem letzten, bleibt nur ein Tag
            if ((endDay ?: Long.MAX_VALUE) <= epochDay) endDay = null
            dateChosen = true
            dateFromPhoto = false
            dateDialog = false
        }
    }
    if (endDialog) {
        val first = LocalDate.ofEpochDay(epochDay)
        DateDialog(
            endDay?.let { LocalDate.ofEpochDay(it) } ?: first.plusDays(1),
            onDismiss = { endDialog = false },
            title = Res.string.moment_field_end,
            after = first,
        ) {
            endDay = it.toEpochDay().takeIf { day -> day > epochDay }
            dateChosen = true
            endDialog = false
        }
    }
    editingTag?.let { t ->
        TagEditDialog(
            tag = t,
            icon = tagIcons[MomentTags.key(t)],
            onSave = { name, icon ->
                onEditTag(t, name, icon)
                // Auch die (noch nicht gespeicherte) Auswahl hier übernimmt den neuen Namen
                tags = ArrayList(MomentTags.clean(tags.map { if (it.equals(t, ignoreCase = true)) name else it }))
                editingTag = null
            },
            onDelete = {
                onDeleteTag(t)
                tags = ArrayList(tags.filterNot { it.equals(t, ignoreCase = true) })
                editingTag = null
            },
            onDismiss = { editingTag = null },
        )
    }
    if (askSave) {
        AlertDialog(
            onDismissRequest = { askSave = false },
            title = { Text(stringResource(Res.string.unsaved_title)) },
            text = { Text(stringResource(if (canSave) Res.string.moment_unsaved_text else Res.string.moment_unsaved_no_title)) },
            confirmButton = {
                if (canSave) {
                    TextButton(onClick = {
                        askSave = false
                        save()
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
    if (deleteDialog && existing != null) {
        AlertDialog(
            onDismissRequest = { deleteDialog = false },
            icon = { Icon(Icons.Rounded.DeleteOutline, null) },
            title = { Text(stringResource(Res.string.moment_delete_question)) },
            text = { Text(stringResource(Res.string.moment_delete_text)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        deleteDialog = false
                        onDelete(existing)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text(stringResource(Res.string.delete)) }
            },
            dismissButton = { TextButton(onClick = { deleteDialog = false }) { Text(stringResource(Res.string.cancel)) } },
        )
    }
}

/** Bisherige Fotos liegen als Pfad im App-Speicher, neu gewählte als Link; Coil lädt beides als Text */
private fun photoModel(item: String): Any = item

/** Vorschaubild in der Fotoleiste: Tippen macht es zum Titelbild, das Kreuz entfernt es */
@Composable
private fun PhotoThumb(model: Any, frame: PhotoFrame?, isCover: Boolean, position: String, onClick: () -> Unit, onRemove: () -> Unit) {
    val makeCover = stringResource(Res.string.moment_make_cover)
    Box(
        Modifier
            .size(84.dp)
            .clip(RoundedCornerShape(14.dp))
            .then(
                if (isCover) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp)) else Modifier,
            )
            .semantics { contentDescription = position }
            .clickable(enabled = !isCover, onClickLabel = makeCover, onClick = onClick),
    ) {
        FramedPhoto(model, frame, Modifier.fillMaxSize())
        IconButton(
            onClick = onRemove,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(36.dp),
        ) {
            Box(
                Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.Close,
                    contentDescription = stringResource(Res.string.moment_remove_photo),
                    tint = Color.White,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

/** Vorschläge für Schlagwörter, solange noch keine eigenen benutzt wurden */
private val TagSuggestions = listOf(
    Res.string.tag_date,
    Res.string.tag_trip,
    Res.string.tag_milestone,
    Res.string.tag_celebration,
    Res.string.tag_everyday,
)

/** Schlagwörter antippen zum An- und Abwählen, darunter ein Feld für neue */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TagPicker(
    selected: List<String>,
    suggestions: List<String>,
    newTag: String,
    onNewTag: (String) -> Unit,
    onAdd: () -> Unit,
    onToggle: (String) -> Unit,
    icons: Map<String, String> = emptyMap(),
    onLongPress: (String) -> Unit = {},
) {
    Column {
        Text(
            stringResource(Res.string.moment_tags),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.padding(bottom = 4.dp),
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MomentTags.clean(selected + suggestions).forEach { tag ->
                val on = selected.any { it.equals(tag, ignoreCase = true) }
                TagChip(
                    tag = tag,
                    icon = icons[MomentTags.key(tag)],
                    selected = on,
                    onClick = { onToggle(tag) },
                    onLongClick = { onLongPress(tag) },
                    selectedFallback = Icons.Rounded.Check,
                    fallback = null,
                )
            }
        }
        OutlinedTextField(
            value = newTag,
            onValueChange = onNewTag,
            label = { Text(stringResource(Res.string.moment_tag_new)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onAdd() }),
            trailingIcon = if (newTag.isNotBlank()) {
                {
                    IconButton(onClick = onAdd) {
                        Icon(Icons.Rounded.Add, contentDescription = stringResource(Res.string.moment_tag_add))
                    }
                }
            } else {
                null
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
        )
    }
}
