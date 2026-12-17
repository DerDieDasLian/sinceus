package app.sinceus.ui

import app.sinceus.data.RelationKind
import app.sinceus.data.Travel
import app.sinceus.data.FunFacts
import app.sinceus.data.PeopleCodec
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.sinceus.data.LoveSettings
import app.sinceus.BuildConfig
import app.sinceus.R
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Update
import app.sinceus.data.Texts
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.background
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CardGiftcard
import app.sinceus.data.REMIND_OPTIONS
import app.sinceus.data.AutoBackup
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Slideshow
import app.sinceus.data.MAX_SLIDES
import coil3.compose.AsyncImage
import java.io.File
import java.util.Locale
import java.text.NumberFormat
import app.sinceus.AppLanguage
import app.sinceus.data.MAX_PEOPLE
import app.sinceus.data.MAX_RELATIONSHIPS
import app.sinceus.data.Names
import app.sinceus.data.Person
import app.sinceus.data.Pairing
import androidx.compose.material.icons.rounded.Sync
import app.sinceus.data.Relationship
import app.sinceus.data.newId
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Search
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.FilterChip
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import app.sinceus.data.dateOfMillis
import app.sinceus.data.minusYears
import app.sinceus.data.now
import app.sinceus.data.ofEpochDay
import app.sinceus.data.ofUtcMillis
import app.sinceus.data.plusDays
import app.sinceus.data.toEpochDay
import app.sinceus.data.toUtcMillis
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: LoveSettings,
    notificationsAllowed: Boolean,
    onBack: () -> Unit = {},
    onPickPhoto: () -> Unit = {},
    onPreset: (Int) -> Unit = {},
    onResetPhoto: () -> Unit = {},
    onNotifications: (Boolean) -> Unit = {},
    onNotifyTime: (Int, Int) -> Unit = { _, _ -> },
    onRemindBefore: (Int) -> Unit = {},
    onTestNotification: () -> Unit = {},
    onAddWidget: () -> Unit = {},
    onAdjustPhoto: () -> Unit = {},
    onRestartOnboarding: () -> Unit = {},
    onResetAll: () -> Unit = {},
    onUpdateCheck: (Boolean) -> Unit = {},
    onCheckUpdates: () -> Unit = {},
    onOpenUpdate: () -> Unit = {},
    onShowMoments: (Boolean) -> Unit = {},
    onShowLive: (Boolean) -> Unit = {},
    onShowFacts: (Boolean) -> Unit = {},
    onHiddenFacts: (Set<FunFacts.Kind>) -> Unit = {},
    onCelebrate: (Boolean) -> Unit = {},
    onShowRecap: (Boolean) -> Unit = {},
    /** Download-Fortschritt eines Updates in Prozent (-1 = unbekannt), null = kein Download */
    updateProgress: Int? = null,
    onOpenLicenses: () -> Unit = {},
    onAddSlides: () -> Unit = {},
    onRemoveSlide: (String) -> Unit = {},
    /** Für wen das Foto bearbeitet wird: ID einer Beziehung, null = das Foto für alle (Issue #124) */
    photoTarget: String? = null,
    onPhotoTarget: (String?) -> Unit = {},
    /** Die gewählte Beziehung nutzt wieder das Foto für alle */
    onRemoveRelationPhoto: () -> Unit = {},
    /** Hintergrund im Momente-Tab (Issue #122) */
    onShowMomentsPhoto: (Boolean) -> Unit = {},
    onMomentsPhotoStrength: (Float) -> Unit = {},
    onMomentsHearts: (Boolean) -> Unit = {},
    onRelationCards: (Boolean) -> Unit = {},
    onExportBackup: () -> Unit = {},
    onImportBackup: () -> Unit = {},
    /** Geschütztes Fotobuch (oder geschützte Sicherung) öffnen */
    onOpenLocked: () -> Unit = {},
    /** Automatische Sicherung, null = aus */
    autoBackup: AutoBackup.State? = null,
    onAutoBackup: (Boolean) -> Unit = {},
    onShowChangelog: (Boolean) -> Unit = {},
    /** Neuigkeiten dieser Version zeigen */
    onOpenChangelog: () -> Unit = {},
    /** Gewählte App-Sprache, "" = wie das Handy */
    language: String = "",
    onLanguage: (String) -> Unit = {},
    onSavePerson: (Person) -> Unit = {},
    onDeletePerson: (String) -> Unit = {},
    onSaveRelationship: (Relationship) -> Unit = {},
    onDeleteRelationship: (String) -> Unit = {},
    onWidgetRelationship: (String) -> Unit = {},
    onDiscreet: (Boolean) -> Unit = {},
    onFont: (String) -> Unit = {},
    onColors: (String) -> Unit = {},
    /** App-Sperre mit Fingerabdruck, Gesicht oder PIN */
    appLock: Boolean = false,
    onAppLock: (Boolean) -> Unit = {},
    /** Kopplung für den Abgleich, null = nicht gekoppelt */
    pairing: Pairing? = null,
    sync: SyncActions = SyncActions(),
    folderSync: app.sinceus.data.FolderSync.State? = null,
    /** Geöffnete Unterseite beim Start (für Tests), null = Übersicht */
    initialPage: SettingsPage? = null,
    /** Geöffnete Beziehung beim Start (für Tests), null = keine */
    initialRelationship: String? = null,
    /** Suchtext beim Start (für Tests) */
    initialQuery: String = "",
) {
    var dialog by remember { mutableStateOf<String?>(null) }
    var page by rememberSaveable { mutableStateOf(initialPage) }
    // Geöffnete Beziehung: ihre ID, "" = neue Beziehung, null = keine
    var editing by rememberSaveable { mutableStateOf(initialRelationship) }
    // Suchtext auf der Übersicht, bleibt beim Zurückkommen erhalten
    var query by rememberSaveable { mutableStateOf(initialQuery) }
    // Zurück schließt erst die Unterseite, dann die Einstellungen
    val backPreview = rememberBackPreview(stays = page != null) { if (page != null) page = null else onBack() }
    val context = LocalContext.current

    val editingId = editing
    if (editingId != null) {
        val existing = settings.relationships.firstOrNull { it.id == editingId }
        val fresh = remember(editingId) { Relationship(newId(), emptyList(), LocalDate.now()) }
        key(editingId) {
            RelationshipPage(
                settings = settings,
                relationship = existing ?: fresh,
                isNew = existing == null,
                onClose = { editing = null },
                onDelete = {
                    onDeleteRelationship(editingId)
                    editing = null
                },
                onWidget = onWidgetRelationship,
                onAddPerson = onSavePerson,
            ) {
                onSaveRelationship(it)
                editing = null
            }
        }
        return
    }
    // Die Schriftauswahl ist eine eigene Seite, kein Fenster: so passt die lange Liste auf den ganzen Bildschirm
    if (dialog == "font") {
        FontPage(settings.font, onSelect = onFont, onClose = { dialog = null })
        return
    }
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())

    Scaffold(
        modifier = Modifier.backPreview(backPreview).nestedScroll(scroll.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text(stringResource(page?.title ?: R.string.settings)) },
                navigationIcon = {
                    IconButton(onClick = { if (page != null) page = null else onBack() }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                scrollBehavior = scroll,
            )
        },
    ) { padding ->
        // Jede Seite startet oben
        key(page) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(padding)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when (page) {
                    null -> Overview(
                        settings,
                        notificationsAllowed,
                        pairing,
                        appLock = appLock,
                        languageLabel = languageLabel(language),
                        query = query,
                        onQuery = { query = it },
                        onDialog = { dialog = it },
                        onOpen = { page = it },
                    )
                    SettingsPage.Couple -> {
                        if (!settings.isPoly) {
                            Text(
                                stringResource(R.string.poly_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            )
                        }
                        Section(stringResource(R.string.section_people)) {
                            settings.people.forEachIndexed { i, p ->
                                if (i > 0) Divider()
                                ListItem(
                                    headlineContent = { Text(p.name.ifBlank { "?" }) },
                                    supportingContent = listOfNotNull(p.pronouns.ifBlank { null }, p.birthday?.let(Texts::mediumDate))
                                        .joinToString(" · ").ifBlank { null }?.let { { Text(it) } },
                                    leadingContent = { Avatar(p.name) },
                                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                    modifier = Modifier.clickable { dialog = "person:${p.id}" },
                                )
                            }
                            if (settings.people.size < MAX_PEOPLE) {
                                Divider()
                                Row(Icons.Rounded.PersonAdd, stringResource(R.string.add_person), null) { dialog = "person:" }
                            }
                        }
                        Section(stringResource(R.string.section_relationships)) {
                            settings.relationships.forEachIndexed { i, r ->
                                if (i > 0) Divider()
                                ListItem(
                                    headlineContent = { Text(settings.namesOf(r)) },
                                    supportingContent = {
                                        Text(
                                            listOfNotNull(
                                                r.label.ifBlank { null },
                                                if (r.distance) stringResource(R.string.distance_mode) else null,
                                                stringResource(r.kind.sinceLong, Texts.mediumDate(r.startDate)),
                                                r.earlier?.let { (k, d) -> stringResource(k.beforeLong, Texts.mediumDate(d)) },
                                            ).joinToString(" · "),
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    },
                                    leadingContent = { Icon(r.kind.icon, null) },
                                    trailingContent = { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null) },
                                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                    modifier = Modifier.clickable { editing = r.id },
                                )
                            }
                            if (settings.relationships.size < MAX_RELATIONSHIPS) {
                                Divider()
                                Row(Icons.Rounded.Add, stringResource(R.string.add_relationship), null) { editing = "" }
                            }
                        }
                    }
                    SettingsPage.Photo -> {
                        // Mit mehreren Beziehungen kann jede ihr eigenes Foto haben (Issue #124)
                        val target = photoTarget?.takeIf { id -> settings.relationships.any { it.id == id } }
                        if (settings.relationships.size > 1) PhotoTargetPicker(settings, target, onPhotoTarget)
                        val photo = settings.photoFor(target)
                        val own = target != null && settings.relationPhotos[target] != null
                        Section(null) {
                            if (target != null && !own) {
                                ListItem(
                                    headlineContent = { Text(stringResource(R.string.relation_photo_shared)) },
                                    supportingContent = { Text(stringResource(R.string.relation_photo_shared_summary)) },
                                    leadingContent = { Icon(Icons.Rounded.Image, null) },
                                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                )
                                Divider()
                                Row(Icons.Rounded.AddPhotoAlternate, stringResource(R.string.relation_photo_pick), null, onClick = onPickPhoto)
                            } else {
                                Row(Icons.Rounded.AddPhotoAlternate, stringResource(R.string.pick_own_photo), null, onClick = onPickPhoto)
                                Divider()
                                if (photo.photoPath != null) {
                                    Row(Icons.Rounded.Crop, stringResource(R.string.adjust_crop), null, onClick = onAdjustPhoto)
                                    Divider()
                                }
                                if (target == null) {
                                    Row(Icons.Rounded.Collections, stringResource(R.string.pick_preset), null) { dialog = "presets" }
                                    Divider()
                                }
                                Row(
                                    Icons.Rounded.Slideshow,
                                    stringResource(R.string.slideshow),
                                    if (photo.slides.isEmpty()) {
                                        stringResource(R.string.slideshow_off)
                                    } else {
                                        pluralStringResource(R.plurals.slideshow_count, photo.slides.size, photo.slides.size.toString())
                                    },
                                ) { dialog = "slides" }
                                Divider()
                                if (target == null) {
                                    Row(Icons.Rounded.RestartAlt, stringResource(R.string.reset_photo), null, onClick = onResetPhoto)
                                } else {
                                    Row(Icons.Rounded.RestartAlt, stringResource(R.string.relation_photo_remove), null, onClick = onRemoveRelationPhoto)
                                }
                            }
                        }
                    }
                    SettingsPage.Privacy -> Section(null) {
                        ListItem(
                            headlineContent = { Text(stringResource(R.string.discreet)) },
                            supportingContent = { Text(stringResource(R.string.discreet_summary)) },
                            leadingContent = { Icon(Icons.Rounded.VisibilityOff, null) },
                            trailingContent = { Switch(checked = settings.discreet, onCheckedChange = null) },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier.toggleable(value = settings.discreet, role = Role.Switch, onValueChange = onDiscreet),
                        )
                        Divider()
                        ListItem(
                            headlineContent = { Text(stringResource(R.string.app_lock)) },
                            supportingContent = { Text(stringResource(R.string.app_lock_summary)) },
                            leadingContent = { Icon(Icons.Rounded.Lock, null) },
                            trailingContent = { Switch(checked = appLock, onCheckedChange = null) },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier.toggleable(value = appLock, role = Role.Switch, onValueChange = onAppLock),
                        )
                    }
                    SettingsPage.Notifications -> Section(null) {
                        ListItem(
                            headlineContent = { Text(stringResource(R.string.notify_special)) },
                            supportingContent = {
                                Text(
                                    if (settings.notificationsEnabled && !notificationsAllowed) {
                                        stringResource(R.string.notify_blocked)
                                    } else {
                                        stringResource(R.string.notify_summary)
                                    },
                                )
                            },
                            leadingContent = { Icon(Icons.Rounded.NotificationsActive, null) },
                            trailingContent = {
                                Switch(checked = settings.notificationsEnabled, onCheckedChange = null)
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier.toggleable(value = settings.notificationsEnabled, role = Role.Switch, onValueChange = onNotifications),
                        )
                        if (settings.notificationsEnabled) {
                            Divider()
                            Row(
                                Icons.Rounded.Schedule,
                                stringResource(R.string.notify_time),
                                Texts.time(context, LocalTime(settings.notifyHour, settings.notifyMinute)),
                            ) { dialog = "time" }
                            Divider()
                            Row(
                                Icons.Rounded.Alarm,
                                stringResource(R.string.remind_before),
                                stringResource(remindLabel(settings.remindBefore)),
                            ) { dialog = "remind" }
                            Divider()
                            Row(Icons.Rounded.Send, stringResource(R.string.send_test), null, onClick = onTestNotification)
                        }
                    }
                    SettingsPage.Home -> Section(null) {
                        ListItem(
                            headlineContent = { Text(stringResource(R.string.moments_show)) },
                            supportingContent = { Text(stringResource(R.string.moments_show_summary)) },
                            leadingContent = { Icon(Icons.Rounded.AutoStories, null) },
                            trailingContent = { Switch(checked = settings.showMoments, onCheckedChange = null) },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier.toggleable(value = settings.showMoments, role = Role.Switch, onValueChange = onShowMoments),
                        )
                        Divider()
                        ListItem(
                            headlineContent = { Text(stringResource(R.string.live_show)) },
                            supportingContent = { Text(stringResource(R.string.live_show_summary)) },
                            leadingContent = { Icon(Icons.Rounded.Timer, null) },
                            trailingContent = { Switch(checked = settings.showLive, onCheckedChange = null) },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier.toggleable(value = settings.showLive, role = Role.Switch, onValueChange = onShowLive),
                        )
                        if (settings.showMoments) {
                            Divider()
                            ListItem(
                                headlineContent = { Text(stringResource(R.string.moments_photo_bg)) },
                                supportingContent = { Text(stringResource(R.string.moments_photo_bg_summary)) },
                                leadingContent = { Icon(Icons.Rounded.Image, null) },
                                trailingContent = { Switch(checked = settings.momentsPhoto, onCheckedChange = null) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                modifier = Modifier.toggleable(value = settings.momentsPhoto, role = Role.Switch, onValueChange = onShowMomentsPhoto),
                            )
                            if (settings.momentsPhoto) {
                                // Stärke erst beim Loslassen speichern, damit nicht bei jeder Bewegung geschrieben wird
                                var strength by remember(settings.momentsPhotoStrength) { mutableStateOf(settings.momentsPhotoStrength) }
                                Column(Modifier.padding(horizontal = 16.dp)) {
                                    Text(
                                        stringResource(R.string.moments_photo_strength),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Slider(
                                        value = strength,
                                        onValueChange = { strength = it },
                                        onValueChangeFinished = { onMomentsPhotoStrength(strength) },
                                        valueRange = 0.1f..0.6f,
                                    )
                                }
                            }
                            Divider()
                            ListItem(
                                headlineContent = { Text(stringResource(R.string.moments_hearts)) },
                                supportingContent = { Text(stringResource(R.string.moments_hearts_summary)) },
                                leadingContent = { Icon(Icons.Rounded.Favorite, null) },
                                trailingContent = { Switch(checked = settings.momentsHearts, onCheckedChange = null) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                modifier = Modifier.toggleable(value = settings.momentsHearts, role = Role.Switch, onValueChange = onMomentsHearts),
                            )
                            if (settings.relationships.size > 1) {
                                Divider()
                                ListItem(
                                    headlineContent = { Text(stringResource(R.string.relation_cards)) },
                                    supportingContent = { Text(stringResource(R.string.relation_cards_summary)) },
                                    leadingContent = { Icon(Icons.Rounded.Palette, null) },
                                    trailingContent = { Switch(checked = settings.relationCards, onCheckedChange = null) },
                                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                    modifier = Modifier.toggleable(value = settings.relationCards, role = Role.Switch, onValueChange = onRelationCards),
                                )
                            }
                        }
                        Divider()
                        Row(Icons.Rounded.Widgets, stringResource(R.string.add_widget), null, onClick = onAddWidget)
                    }
                    SettingsPage.Days -> {
                        Section(null) {
                            ListItem(
                                headlineContent = { Text(stringResource(R.string.facts_show)) },
                                supportingContent = { Text(stringResource(R.string.facts_show_summary)) },
                                leadingContent = { Icon(Icons.Rounded.Calculate, null) },
                                trailingContent = { Switch(checked = settings.showFacts, onCheckedChange = null) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                modifier = Modifier.toggleable(value = settings.showFacts, role = Role.Switch, onValueChange = onShowFacts),
                            )
                        }
                        // Feiertage direkt auf der Seite statt in einem eigenen Fenster
                        if (settings.showFacts) {
                            Section(stringResource(R.string.holidays_title)) {
                                Text(
                                    stringResource(R.string.holidays_text),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
                                )
                                HolidayChecks(settings.hiddenFacts, onHiddenFacts)
                            }
                        }
                        Section(stringResource(R.string.section_extras)) {
                            ListItem(
                                headlineContent = { Text(stringResource(R.string.celebrate_show)) },
                                supportingContent = { Text(stringResource(R.string.celebrate_show_summary)) },
                                leadingContent = { Icon(Icons.Rounded.Celebration, null) },
                                trailingContent = { Switch(checked = settings.celebrate, onCheckedChange = null) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                modifier = Modifier.toggleable(value = settings.celebrate, role = Role.Switch, onValueChange = onCelebrate),
                            )
                            Divider()
                            ListItem(
                                headlineContent = { Text(stringResource(R.string.recap_show)) },
                                supportingContent = { Text(stringResource(R.string.recap_show_summary)) },
                                leadingContent = { Icon(Icons.Rounded.History, null) },
                                trailingContent = { Switch(checked = settings.showRecap, onCheckedChange = null) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                modifier = Modifier.toggleable(value = settings.showRecap, role = Role.Switch, onValueChange = onShowRecap),
                            )
                        }
                        Text(
                            stringResource(R.string.days_birthday_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                    SettingsPage.Sync -> SyncPage(settings, pairing, sync, folderSync)
                    SettingsPage.Backup -> Section(null) {
                        ListItem(
                            headlineContent = { Text(stringResource(R.string.backup_export)) },
                            supportingContent = { Text(stringResource(R.string.backup_export_summary)) },
                            leadingContent = { Icon(Icons.Rounded.Backup, null) },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier.clickable(onClick = onExportBackup),
                        )
                        Divider()
                        ListItem(
                            headlineContent = { Text(stringResource(R.string.backup_import)) },
                            supportingContent = { Text(stringResource(R.string.backup_import_summary)) },
                            leadingContent = { Icon(Icons.Rounded.Restore, null) },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier.clickable { dialog = "import" },
                        )
                        Divider()
                        ListItem(
                            headlineContent = { Text(stringResource(R.string.backup_auto)) },
                            supportingContent = {
                                Text(
                                    when {
                                        autoBackup == null -> stringResource(R.string.backup_auto_summary)
                                        autoBackup.last > 0 -> stringResource(
                                            R.string.backup_auto_last,
                                            autoBackup.folderName,
                                            Texts.mediumDate(
                                                dateOfMillis(autoBackup.last),
                                            ),
                                        )
                                        else -> stringResource(R.string.backup_auto_folder, autoBackup.folderName)
                                    },
                                )
                            },
                            leadingContent = { Icon(Icons.Rounded.EventRepeat, null) },
                            trailingContent = { Switch(checked = autoBackup != null, onCheckedChange = null) },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier.toggleable(value = autoBackup != null, role = Role.Switch, onValueChange = onAutoBackup),
                        )
                        Divider()
                        ListItem(
                            headlineContent = { Text(stringResource(R.string.locked_open)) },
                            supportingContent = { Text(stringResource(R.string.locked_open_summary)) },
                            leadingContent = { Icon(Icons.Rounded.LockOpen, null) },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier.clickable(onClick = onOpenLocked),
                        )
                    }
                    SettingsPage.Tips -> {
                        Section(null) {
                            ListItem(
                                headlineContent = { Text(stringResource(R.string.tip_edit_moment)) },
                                supportingContent = { Text(stringResource(R.string.tip_edit_moment_summary)) },
                                leadingContent = { Icon(Icons.Rounded.Edit, null) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            )
                            Divider()
                            ListItem(
                                headlineContent = { Text(stringResource(R.string.tip_calendar_day)) },
                                supportingContent = { Text(stringResource(R.string.tip_calendar_day_summary)) },
                                leadingContent = { Icon(Icons.Rounded.CalendarMonth, null) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            )
                            Divider()
                            ListItem(
                                headlineContent = { Text(stringResource(R.string.tip_swipe_back)) },
                                supportingContent = { Text(stringResource(R.string.tip_swipe_back_summary)) },
                                leadingContent = { Icon(Icons.AutoMirrored.Rounded.ArrowBack, null) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            )
                        }
                    }
                    SettingsPage.Updates -> {
                        if (BuildConfig.UPDATE_CHECK) {
                            Section(null) {
                            // Nach einem Update kann noch die alte Meldung gespeichert sein
                            val newVersion = settings.updateVersion
                            if (newVersion != null &&
                                app.sinceus.update.UpdateChecker.isNewer(newVersion, BuildConfig.VERSION_NAME)
                            ) {
                                ListItem(
                                    headlineContent = {
                                        Text(
                                            stringResource(R.string.update_available, newVersion),
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    },
                                    supportingContent = {
                                        Text(
                                            when {
                                                updateProgress == null -> stringResource(R.string.update_tap_to_open)
                                                updateProgress < 0 -> stringResource(R.string.update_downloading)
                                                else -> stringResource(R.string.update_downloading_percent, updateProgress)
                                            },
                                        )
                                    },
                                    leadingContent = { Icon(Icons.Rounded.SystemUpdate, null, tint = MaterialTheme.colorScheme.primary) },
                                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                    modifier = Modifier.clickable(enabled = updateProgress == null, onClick = onOpenUpdate),
                                )
                                Divider()
                            }
                            ListItem(
                                headlineContent = { Text(stringResource(R.string.update_auto)) },
                                supportingContent = { Text(stringResource(R.string.update_auto_summary)) },
                                leadingContent = { Icon(Icons.Rounded.Update, null) },
                                trailingContent = { Switch(checked = settings.updateCheck, onCheckedChange = null) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                modifier = Modifier.toggleable(value = settings.updateCheck, role = Role.Switch, onValueChange = onUpdateCheck),
                            )
                            Divider()
                            Row(Icons.Rounded.Refresh, stringResource(R.string.update_check_now), null, onClick = onCheckUpdates)
                            }
                        }
                    }
                    SettingsPage.About -> {
                        Section(null) {
                            ListItem(
                                headlineContent = { Text(stringResource(R.string.changelog_setting)) },
                                supportingContent = { Text(stringResource(R.string.changelog_setting_summary)) },
                                leadingContent = { Icon(Icons.Rounded.NewReleases, null) },
                                trailingContent = { Switch(checked = settings.showChangelog, onCheckedChange = null) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                modifier = Modifier.toggleable(value = settings.showChangelog, role = Role.Switch, onValueChange = onShowChangelog),
                            )
                            Divider()
                            Row(Icons.Rounded.Public, stringResource(R.string.website), null) { Feedback.openWeb(context, Web.page("index", context)) }
                            Divider()
                            Row(Icons.Rounded.Shield, stringResource(R.string.privacy), null) { dialog = "privacy" }
                            Divider()
                            Row(Icons.Rounded.Gavel, stringResource(R.string.imprint), null) { Feedback.openWeb(context, Web.page("imprint", context)) }
                            Divider()
                            Row(Icons.Rounded.Description, stringResource(R.string.licenses), null, onClick = onOpenLicenses)
                            Divider()
                            ListItem(
                                headlineContent = { Text(stringResource(R.string.how_made)) },
                                supportingContent = { Text(stringResource(R.string.how_made_summary)) },
                                leadingContent = { Icon(Icons.Rounded.Code, null) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                modifier = Modifier.clickable { dialog = "howMade" },
                            )
                            Divider()
                            Row(
                                Icons.Rounded.Info,
                                stringResource(R.string.version),
                                stringResource(R.string.version_value, BuildConfig.VERSION_NAME, BuildConfig.FLAVOR),
                                onClick = onOpenChangelog,
                            )
                        }
                    }
                    SettingsPage.Feedback -> {
                        Section(null) {
                            ListItem(
                                headlineContent = { Text(stringResource(R.string.report_bug)) },
                                supportingContent = { Text(stringResource(R.string.report_bug_summary)) },
                                leadingContent = { Icon(Icons.Rounded.BugReport, null) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                modifier = Modifier.clickable { dialog = "bug" },
                            )
                            Divider()
                            ListItem(
                                headlineContent = { Text(stringResource(R.string.suggest_idea)) },
                                supportingContent = { Text(stringResource(R.string.suggest_idea_summary)) },
                                leadingContent = { Icon(Icons.Rounded.Lightbulb, null) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                modifier = Modifier.clickable { Feedback.openWeb(context, Feedback.ideaUrl()) },
                            )
                            Divider()
                            ListItem(
                                headlineContent = { Text(stringResource(R.string.help_translate)) },
                                supportingContent = { Text(stringResource(R.string.help_translate_summary)) },
                                leadingContent = { Icon(Icons.Rounded.Translate, null) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                modifier = Modifier.clickable { Feedback.openWeb(context, Feedback.WEBLATE) },
                            )
                            Divider()
                            ListItem(
                                headlineContent = { Text(stringResource(R.string.about_scope)) },
                                supportingContent = { Text(stringResource(R.string.about_scope_summary)) },
                                leadingContent = { Icon(Icons.Rounded.Favorite, null) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                modifier = Modifier.clickable { Feedback.openWeb(context, Feedback.SCOPE) },
                            )
                        }
                    }
                    SettingsPage.Reset -> {
                        Text(
                            stringResource(R.string.reset_intro),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                        Section(null) {
                            ListItem(
                                headlineContent = { Text(stringResource(R.string.backup_export)) },
                                supportingContent = { Text(stringResource(R.string.reset_backup_summary)) },
                                leadingContent = { Icon(Icons.Rounded.Backup, null) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                modifier = Modifier.clickable(onClick = onExportBackup),
                            )
                        }
                        Section(null) {
                            ListItem(
                                headlineContent = { Text(stringResource(R.string.restart_setup)) },
                                supportingContent = { Text(stringResource(R.string.restart_setup_summary)) },
                                leadingContent = { Icon(Icons.Rounded.AutoAwesome, null) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                modifier = Modifier.clickable { dialog = "restart" },
                            )
                            Divider()
                            ListItem(
                                headlineContent = { Text(stringResource(R.string.delete_all), color = MaterialTheme.colorScheme.error) },
                                supportingContent = { Text(stringResource(R.string.delete_all_summary)) },
                                leadingContent = { Icon(Icons.Rounded.DeleteForever, null, tint = MaterialTheme.colorScheme.error) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                modifier = Modifier.clickable { dialog = "reset" },
                            )
                        }
                    }
                }
                if (page == null) {
                    Spacer(Modifier.height(8.dp))
                    RainbowCard(stringResource(R.string.all_couples), stringResource(R.string.all_couples_text))
                    Credit()
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    val current = dialog
    when {
        current == null -> {}
        current.startsWith("person:") -> {
            val id = current.removePrefix("person:")
            val fresh = remember(current) { Person(newId(), "") }
            PersonDialog(
                person = settings.person(id) ?: fresh,
                isNew = settings.person(id) == null,
                canDelete = settings.people.size > 2 && settings.person(id) != null,
                onDismiss = { dialog = null },
                onDelete = {
                    onDeletePerson(id)
                    dialog = null
                },
            ) {
                onSavePerson(it)
                dialog = null
            }
        }
    }
    when (current) {
        "remind" -> AlertDialog(
            onDismissRequest = { dialog = null },
            icon = { Icon(Icons.Rounded.Alarm, null) },
            title = { Text(stringResource(R.string.remind_before)) },
            text = {
                Column {
                    REMIND_OPTIONS.forEach { days ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .selectable(selected = settings.remindBefore == days, role = Role.RadioButton) {
                                    onRemindBefore(days)
                                    dialog = null
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = settings.remindBefore == days, onClick = null)
                            Text(stringResource(remindLabel(days)), Modifier.padding(start = 16.dp))
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { dialog = null }) { Text(stringResource(R.string.close)) } },
        )
        "time" -> TimeDialog(
            stringResource(R.string.notify_time_title),
            LocalTime(settings.notifyHour, settings.notifyMinute),
            onDismiss = { dialog = null },
        ) {
            onNotifyTime(it.hour, it.minute)
            dialog = null
        }
        "reset" -> ResetDialog(onDismiss = { dialog = null }, onBackup = onExportBackup) {
            dialog = null
            onResetAll()
        }
        "restart" -> AlertDialog(
            onDismissRequest = { dialog = null },
            icon = { Icon(Icons.Rounded.AutoAwesome, null) },
            title = { Text(stringResource(R.string.restart_setup_question)) },
            text = { Text(stringResource(R.string.restart_setup_text)) },
            confirmButton = {
                TextButton(onClick = {
                    dialog = null
                    onRestartOnboarding()
                }) { Text(stringResource(R.string.restart_setup_confirm)) }
            },
            dismissButton = { TextButton(onClick = { dialog = null }) { Text(stringResource(R.string.cancel)) } },
        )
        "language" -> LanguageDialog(language, onDismiss = { dialog = null }) {
            dialog = null
            onLanguage(it)
        }
        "colors" -> ColorsDialog(settings.colors, onSelect = onColors, onDismiss = { dialog = null })
        "presets" -> PresetDialog(settings.presetIndex, onDismiss = { dialog = null }) {
            onPreset(it)
            dialog = null
        }
        "slides" -> SlidesDialog(
            slides = settings.photoFor(photoTarget?.takeIf { id -> settings.relationships.any { it.id == id } }).slides,
            onAdd = onAddSlides,
            onRemove = onRemoveSlide,
            onDismiss = { dialog = null },
        )
        "import" -> AlertDialog(
            onDismissRequest = { dialog = null },
            icon = { Icon(Icons.Rounded.Restore, null) },
            title = { Text(stringResource(R.string.backup_import_question)) },
            text = { Text(stringResource(R.string.backup_import_text)) },
            confirmButton = {
                TextButton(onClick = {
                    dialog = null
                    onImportBackup()
                }) { Text(stringResource(R.string.backup_import_confirm)) }
            },
            dismissButton = { TextButton(onClick = { dialog = null }) { Text(stringResource(R.string.cancel)) } },
        )
        "bug" -> AlertDialog(
            onDismissRequest = { dialog = null },
            icon = { Icon(Icons.Rounded.BugReport, null) },
            title = { Text(stringResource(R.string.report_bug)) },
            text = { Text(stringResource(R.string.report_bug_text)) },
            confirmButton = {
                TextButton(onClick = { dialog = null; Feedback.openWeb(context, Feedback.bugUrl()) }) { Text(stringResource(R.string.report_github)) }
            },
            dismissButton = {
                TextButton(onClick = { dialog = null; Feedback.mailBug(context) }) { Text(stringResource(R.string.report_email)) }
            },
        )
        "support" -> SupportDialog(onDismiss = { dialog = null })
        "privacy" -> AlertDialog(
            onDismissRequest = { dialog = null },
            icon = { Icon(Icons.Rounded.Shield, null) },
            title = { Text(stringResource(R.string.privacy)) },
            text = {
                Text(stringResource(R.string.privacy_text))
            },
            confirmButton = { TextButton(onClick = { dialog = null }) { Text(stringResource(R.string.ok)) } },
            dismissButton = {
                TextButton(onClick = { Feedback.openWeb(context, Web.page("privacy", context)) }) { Text(stringResource(R.string.privacy_full)) }
            },
        )
        "howMade" -> AlertDialog(
            onDismissRequest = { dialog = null },
            icon = { Icon(Icons.Rounded.Code, null) },
            title = { Text(stringResource(R.string.how_made)) },
            text = {
                Text(stringResource(R.string.how_made_text))
            },
            confirmButton = { TextButton(onClick = { dialog = null }) { Text(stringResource(R.string.ok)) } },
            dismissButton = {
                TextButton(onClick = { dialog = "bug" }) { Text(stringResource(R.string.report_bug)) }
            },
        )
    }
}

/** Ganz unten in den Einstellungen */
@Composable
private fun Credit() {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val style = MaterialTheme.typography.bodySmall
        val color = MaterialTheme.colorScheme.onSurfaceVariant
        Text(stringResource(R.string.credit_before), style = style, color = color)
        Icon(
            Icons.Rounded.Favorite,
            contentDescription = stringResource(R.string.credit_heart),
            tint = if (LocalPrideMonth.current) Color.White else LocalAccent.current.heart,
            modifier = Modifier
                .padding(horizontal = 4.dp)
                .size(14.dp)
                .then(if (LocalPrideMonth.current) Modifier.rainbow() else Modifier),
        )
        Text(stringResource(R.string.credit_after), style = style, color = color)
    }
    val context = LocalContext.current
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        horizontalArrangement = Arrangement.Center,
    ) {
        Row(
            Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(
                    onClickLabel = stringResource(R.string.credit_brand_open),
                    role = Role.Button,
                ) { Feedback.openWeb(context, "https://whirlybyte.dev") }
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.credit_brand),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Image(
                painterResource(R.drawable.whirlybyte_mascot),
                contentDescription = null,
                modifier = Modifier
                    .padding(start = 6.dp, end = 3.dp)
                    .size(24.dp),
            )
            Image(painterResource(R.drawable.whirlybyte_wordmark), contentDescription = "whirlybyte")
        }
    }
}

/** Bereiche der Einstellungen, auf der Übersicht in Gruppen sortiert (Reihenfolge = Anzeige) */
enum class SettingsPage(
    @androidx.annotation.StringRes val title: Int,
    val icon: ImageVector,
    @androidx.annotation.StringRes val group: Int,
) {
    Couple(R.string.settings_couple, Icons.Rounded.People, R.string.settings_group_love),
    Notifications(R.string.section_notifications, Icons.Rounded.NotificationsActive, R.string.settings_group_love),
    Days(R.string.settings_days, Icons.Rounded.Celebration, R.string.settings_group_love),
    Photo(R.string.settings_photo, Icons.Rounded.Image, R.string.section_photo),
    Home(R.string.settings_home, Icons.Rounded.Dashboard, R.string.section_photo),
    Privacy(R.string.section_privacy, Icons.Rounded.Lock, R.string.settings_group_privacy),
    Backup(R.string.section_backup, Icons.Rounded.Backup, R.string.settings_group_privacy),
    Sync(R.string.section_sync, Icons.Rounded.Sync, R.string.settings_group_privacy),
    Reset(R.string.section_reset, Icons.Rounded.RestartAlt, R.string.settings_group_privacy),
    Tips(R.string.settings_tips, Icons.Rounded.TipsAndUpdates, R.string.settings_group_help),
    Updates(R.string.section_updates, Icons.Rounded.SystemUpdate, R.string.settings_group_help),
    Feedback(R.string.section_feedback, Icons.Rounded.Forum, R.string.settings_group_help),
    About(R.string.settings_about, Icons.Rounded.Info, R.string.settings_group_help),
    ;

    /** Updates gibt es nur in der GitHub-Version, F-Droid und Play aktualisieren selbst */
    val visible: Boolean get() = this != Updates || BuildConfig.UPDATE_CHECK
}

/**
 * Ein Eintrag für die Suche: Titel, wohin er führt (Seite oder Fenster auf der Übersicht)
 * und weitere Wörter, unter denen man ihn findet.
 */
private class SearchEntry(
    @androidx.annotation.StringRes val title: Int,
    val page: SettingsPage? = null,
    val dialog: String? = null,
    val words: List<Int> = emptyList(),
)

/** Alles, was die Suche kennt; neue Einstellungen hier mit eintragen */
private val SEARCH = listOf(
    SearchEntry(R.string.add_person, SettingsPage.Couple, words = listOf(R.string.name, R.string.section_people)),
    SearchEntry(R.string.pronouns, SettingsPage.Couple),
    SearchEntry(R.string.birthday, SettingsPage.Couple),
    SearchEntry(R.string.add_relationship, SettingsPage.Couple, words = listOf(R.string.section_relationships, R.string.relationship_kind)),
    SearchEntry(R.string.together_since_date, SettingsPage.Couple, words = listOf(R.string.start_time_optional)),
    SearchEntry(R.string.distance_mode, SettingsPage.Couple, words = listOf(R.string.travel_title, R.string.distance_zone, R.string.distance_meeting)),
    SearchEntry(R.string.relationship_before, SettingsPage.Couple, words = listOf(R.string.relationship_before_summary)),
    SearchEntry(R.string.relationship_start_title, SettingsPage.Couple),
    SearchEntry(R.string.relationship_color, SettingsPage.Couple, words = listOf(R.string.colors_title)),
    SearchEntry(R.string.notify_special, SettingsPage.Notifications),
    SearchEntry(R.string.notify_time, SettingsPage.Notifications),
    SearchEntry(R.string.remind_before, SettingsPage.Notifications),
    SearchEntry(R.string.send_test, SettingsPage.Notifications),
    SearchEntry(R.string.facts_show, SettingsPage.Days, words = listOf(R.string.facts_show_summary)),
    SearchEntry(
        R.string.holidays_title,
        SettingsPage.Days,
        words = listOf(R.string.holiday_valentines, R.string.holiday_halloween, R.string.holiday_christmas, R.string.holiday_new_year),
    ),
    SearchEntry(R.string.celebrate_show, SettingsPage.Days, words = listOf(R.string.celebrate_show_summary)),
    SearchEntry(R.string.recap_show, SettingsPage.Days),
    SearchEntry(R.string.pick_own_photo, SettingsPage.Photo),
    SearchEntry(R.string.pick_preset, SettingsPage.Photo),
    SearchEntry(R.string.slideshow, SettingsPage.Photo),
    SearchEntry(R.string.adjust_crop, SettingsPage.Photo),
    SearchEntry(R.string.reset_photo, SettingsPage.Photo),
    SearchEntry(R.string.font_title, dialog = "font"),
    SearchEntry(R.string.colors_title, dialog = "colors", words = listOf(R.string.colors_search)),
    SearchEntry(R.string.language, dialog = "language"),
    SearchEntry(R.string.moments_show, SettingsPage.Home),
    SearchEntry(R.string.moments_photo_bg, SettingsPage.Home),
    SearchEntry(R.string.moments_hearts, SettingsPage.Home),
    SearchEntry(R.string.relation_cards, SettingsPage.Home),
    SearchEntry(R.string.live_show, SettingsPage.Home),
    SearchEntry(R.string.add_widget, SettingsPage.Home),
    SearchEntry(R.string.discreet, SettingsPage.Privacy, words = listOf(R.string.discreet_summary)),
    SearchEntry(R.string.app_lock, SettingsPage.Privacy, words = listOf(R.string.app_lock_summary)),
    SearchEntry(R.string.backup_export, SettingsPage.Backup),
    SearchEntry(R.string.backup_import, SettingsPage.Backup),
    SearchEntry(R.string.locked_open, SettingsPage.Backup),
    SearchEntry(R.string.backup_auto, SettingsPage.Backup),
    SearchEntry(R.string.section_sync, SettingsPage.Sync),
    SearchEntry(R.string.restart_setup, SettingsPage.Reset),
    SearchEntry(R.string.delete_all, SettingsPage.Reset),
    SearchEntry(R.string.update_auto, SettingsPage.Updates),
    SearchEntry(R.string.update_check_now, SettingsPage.Updates),
    SearchEntry(R.string.settings_tips, SettingsPage.Tips, words = listOf(R.string.calendar_select_day, R.string.calendar_add_on, R.string.calendar_whole_month)),
    SearchEntry(R.string.report_bug, SettingsPage.Feedback),
    SearchEntry(R.string.suggest_idea, SettingsPage.Feedback),
    SearchEntry(R.string.help_translate, SettingsPage.Feedback),
    SearchEntry(R.string.about_scope, SettingsPage.Feedback),
    SearchEntry(R.string.changelog_setting, SettingsPage.About),
    SearchEntry(R.string.website, SettingsPage.About),
    SearchEntry(R.string.privacy, SettingsPage.About),
    SearchEntry(R.string.imprint, SettingsPage.About),
    SearchEntry(R.string.licenses, SettingsPage.About),
    SearchEntry(R.string.how_made, SettingsPage.About),
    SearchEntry(R.string.version, SettingsPage.About),
) + if (BuildConfig.SUPPORT_LINK) listOf(SearchEntry(R.string.support_project, dialog = "support", words = listOf(R.string.support_search))) else emptyList()

/** Vergleich ohne Groß-/Kleinschreibung und ohne Akzente, damit „uber“ auch „Über“ findet */
private fun fold(text: String): String =
    java.text.Normalizer.normalize(text.lowercase(Locale.ROOT), java.text.Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "")

/** Startseite der Einstellungen: Suche und ein Eintrag pro Bereich mit kurzer Zusammenfassung */
@Composable
private fun Overview(
    settings: LoveSettings,
    notificationsAllowed: Boolean,
    pairing: Pairing?,
    appLock: Boolean,
    languageLabel: String,
    query: String,
    onQuery: (String) -> Unit,
    onDialog: (String) -> Unit,
    onOpen: (SettingsPage) -> Unit,
) {
    val context = LocalContext.current
    OutlinedTextField(
        query,
        onQuery,
        placeholder = { Text(stringResource(R.string.settings_search)) },
        leadingIcon = { Icon(Icons.Rounded.Search, null) },
        trailingIcon = if (query.isNotEmpty()) {
            {
                IconButton(onClick = { onQuery("") }) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.settings_search_clear))
                }
            }
        } else {
            null
        },
        singleLine = true,
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .testTag("settings_search"),
    )
    if (query.isNotBlank()) {
        val needle = fold(query.trim())
        val hits = SEARCH.filter { e ->
            (e.page?.visible ?: true) &&
                (listOf(e.title) + e.words + listOfNotNull(e.page?.title)).any { fold(context.getString(it)).contains(needle) }
        }
        if (hits.isEmpty()) {
            Text(
                stringResource(R.string.settings_search_none),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp),
            )
        } else {
            Section(null) {
                hits.forEachIndexed { i, e ->
                    if (i > 0) Divider()
                    ListItem(
                        headlineContent = { Text(stringResource(e.title)) },
                        supportingContent = {
                            Text(
                                stringResource(e.page?.title ?: if (e.dialog == "support") R.string.settings_group_help else R.string.section_photo),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        leadingContent = {
                            val icon = e.page?.icon ?: when (e.dialog) {
                                "font" -> Icons.Rounded.TextFields
                                "colors" -> Icons.Rounded.Palette
                                "support" -> Icons.Rounded.VolunteerActivism
                                else -> Icons.Rounded.Language
                            }
                            Icon(icon, null)
                        },
                        trailingContent = { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null) },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = Modifier.clickable {
                            if (e.page != null) onOpen(e.page) else e.dialog?.let(onDialog)
                        },
                    )
                }
            }
        }
        return
    }

    val updateReady = BuildConfig.UPDATE_CHECK &&
        settings.updateVersion?.let { app.sinceus.update.UpdateChecker.isNewer(it, BuildConfig.VERSION_NAME) } == true
    val photo = buildList {
        add(
            if (settings.photoPath != null) {
                stringResource(R.string.photo_own)
            } else {
                stringResource(Presets.getOrElse(settings.presetIndex) { Presets[0] }.name)
            },
        )
        if (settings.slides.isNotEmpty()) {
            add(pluralStringResource(R.plurals.slideshow_count, settings.slides.size, settings.slides.size.toString()))
        }
    }.joinToString(", ")
    val shownHolidays = FunFacts.HOLIDAYS.filterNot { it in settings.hiddenFacts }.map { stringResource(it.holidayName()) }
    val summaries = mapOf(
        SettingsPage.Couple to if (settings.relationships.size > 1) {
            pluralStringResource(R.plurals.relationships_count, settings.relationships.size, settings.relationships.size.toString()) +
                ", " + Names.join(settings.people.map { it.name })
        } else {
            listOfNotNull(
                settings.names,
                Texts.mediumDate(settings.startDate),
                if (settings.relationship.distance) stringResource(R.string.distance_mode) else null,
            ).joinToString(", ")
        },
        SettingsPage.Days to if (settings.showFacts) {
            shownHolidays.joinToString(", ").ifBlank { stringResource(R.string.settings_days_summary) }
        } else {
            stringResource(R.string.settings_days_summary)
        },
        SettingsPage.Photo to photo,
        SettingsPage.Privacy to listOfNotNull(
            stringResource(if (appLock) R.string.app_lock_on else R.string.app_lock_off),
            if (settings.discreet) stringResource(R.string.discreet) else null,
        ).joinToString(", "),
        SettingsPage.Notifications to when {
            !settings.notificationsEnabled -> stringResource(R.string.notify_off)
            !notificationsAllowed -> stringResource(R.string.notify_blocked)
            else -> stringResource(
                R.string.notify_daily_at,
                Texts.time(context, LocalTime(settings.notifyHour, settings.notifyMinute)),
            )
        },
        SettingsPage.Home to stringResource(R.string.settings_home_summary),
        SettingsPage.Backup to stringResource(R.string.settings_backup_summary),
        SettingsPage.Sync to stringResource(if (pairing != null) R.string.sync_paired else R.string.sync_summary),
        SettingsPage.Reset to stringResource(R.string.reset_summary),
        SettingsPage.Updates to if (updateReady) {
            stringResource(R.string.update_available, settings.updateVersion.orEmpty())
        } else {
            stringResource(if (settings.updateCheck) R.string.updates_auto_on else R.string.updates_auto_off)
        },
        SettingsPage.Tips to stringResource(R.string.settings_tips_summary),
        SettingsPage.Feedback to stringResource(R.string.settings_feedback_summary),
        SettingsPage.About to stringResource(R.string.version_value, BuildConfig.VERSION_NAME, BuildConfig.FLAVOR),
    )
    SettingsPage.entries.filter { it.visible }.groupBy { it.group }.forEach { (group, pages) ->
      Section(stringResource(group)) {
        pages.forEachIndexed { i, p ->
            if (i > 0) Divider()
            val highlight = p == SettingsPage.Updates && updateReady
            ListItem(
                headlineContent = { Text(stringResource(p.title)) },
                supportingContent = {
                    Text(
                        summaries.getValue(p),
                        color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                leadingContent = { Icon(p.icon, null) },
                trailingContent = { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier.clickable { onOpen(p) },
            )
            // Unterstützen direkt unter "Über die App": gut zu finden, aber nicht aufdringlich
            if (p == SettingsPage.About && BuildConfig.SUPPORT_LINK) {
                Divider()
                ListItem(
                    headlineContent = { Text(stringResource(R.string.support_project)) },
                    supportingContent = {
                        Text(
                            stringResource(R.string.support_project_summary),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    leadingContent = { Icon(Icons.Rounded.VolunteerActivism, null) },
                    trailingContent = { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable { onDialog("support") },
                )
            }
            // Schrift, Farben und Sprache direkt hier, ohne eigene Unterseite
            if (p == SettingsPage.Photo) {
                Divider()
                ListItem(
                    headlineContent = { Text(stringResource(R.string.font_title)) },
                    supportingContent = { Text(AppFonts.find(settings.font).label(), color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    leadingContent = { Icon(Icons.Rounded.TextFields, null) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable { onDialog("font") },
                )
                Divider()
                ListItem(
                    headlineContent = { Text(stringResource(R.string.colors_title)) },
                    supportingContent = { Text(colorsLabel(settings.colors), color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    leadingContent = { Icon(Icons.Rounded.Palette, null) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable { onDialog("colors") },
                )
            }
        }
        if (group == R.string.section_photo) {
            Divider()
            ListItem(
                headlineContent = { Text(stringResource(R.string.language)) },
                supportingContent = { Text(languageLabel, color = MaterialTheme.colorScheme.onSurfaceVariant) },
                leadingContent = { Icon(Icons.Rounded.Language, null) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier.clickable { onDialog("language") },
            )
        }
      }
    }
}

/** Feiertage zum An- und Abhaken, in den Einstellungen und in der Einrichtung */
@Composable
internal fun HolidayChecks(hidden: Set<FunFacts.Kind>, onHidden: (Set<FunFacts.Kind>) -> Unit) {
    Column(Modifier.padding(vertical = 4.dp)) {
        FunFacts.HOLIDAYS.forEach { k ->
            val on = k !in hidden
            Row(
                Modifier
                    .fillMaxWidth()
                    .toggleable(value = on, role = Role.Checkbox) { onHidden(if (on) hidden + k else hidden - k) }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(checked = on, onCheckedChange = null)
                Text(stringResource(k.holidayName()), Modifier.padding(start = 16.dp))
            }
        }
    }
}

@Composable
internal fun Section(title: String?, content: @Composable () -> Unit) {
    if (title != null) {
        Text(
            title.uppercase(),
            style = LabelCaps,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp),
        )
    } else {
        Spacer(Modifier.height(8.dp))
    }
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) { Column { content() } }
}

@Composable
internal fun Divider() = HorizontalDivider(
    Modifier.padding(horizontal = 16.dp),
    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
)

@Composable
private fun Row(icon: ImageVector, title: String, value: String?, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = value?.let { { Text(it, color = MaterialTheme.colorScheme.primary) } },
        leadingContent = { Icon(icon, null) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.clickable(onClick = onClick),
    )
}

/** Runder Anfangsbuchstabe als Bild für einen Menschen */
@Composable
private fun Avatar(name: String) {
    Box(
        Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            Names.initial(name).dropLast(1),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}

/** Name, Pronomen und Geburtstag eines Menschen bearbeiten */
@Composable
internal fun PersonDialog(
    person: Person,
    isNew: Boolean,
    canDelete: Boolean,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
    onSave: (Person) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(person.name) }
    var pronouns by rememberSaveable { mutableStateOf(person.pronouns) }
    var birthday by rememberSaveable { mutableStateOf(person.birthday?.toEpochDay()) }
    var pickBirthday by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val caps = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (isNew) R.string.add_person else R.string.edit_person)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    name, { name = it },
                    label = { Text(stringResource(R.string.name)) },
                    singleLine = true,
                    keyboardOptions = caps,
                )
                OutlinedTextField(
                    pronouns, { pronouns = it },
                    label = { Text(stringResource(R.string.pronouns)) },
                    placeholder = { Text(stringResource(R.string.pronouns_hint)) },
                    singleLine = true,
                )
                // Geburtstag ist freiwillig (auch in der Einrichtung überspringbar)
                ListItem(
                    headlineContent = { Text(stringResource(R.string.birthday_optional)) },
                    supportingContent = {
                        Text(
                            birthday?.let { Texts.mediumDate(LocalDate.ofEpochDay(it)) } ?: stringResource(R.string.not_set),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    },
                    leadingContent = { Icon(Icons.Rounded.CardGiftcard, null) },
                    trailingContent = birthday?.let {
                        {
                            IconButton(onClick = { birthday = null }) {
                                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.birthday_remove))
                            }
                        }
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable { pickBirthday = true },
                )
                if (canDelete) {
                    TextButton(
                        onClick = { if (confirmDelete) onDelete() else confirmDelete = true },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) {
                        Text(stringResource(if (confirmDelete) R.string.remove_person_confirm else R.string.remove_person))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(person.copy(name = name, pronouns = pronouns, birthday = birthday?.let { LocalDate.ofEpochDay(it) })) },
                enabled = name.isNotBlank(),
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
    if (pickBirthday) {
        DateDialog(
            birthday?.let { LocalDate.ofEpochDay(it) } ?: LocalDate.now().minusYears(25),
            onDismiss = { pickBirthday = false },
            title = R.string.birthday,
        ) {
            birthday = it.toEpochDay()
            pickBirthday = false
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DateDialog(
    current: LocalDate,
    onDismiss: () -> Unit,
    @androidx.annotation.StringRes title: Int = R.string.together_since_title,
    /** Nur Tage nach diesem wählbar, null = alle */
    after: LocalDate? = null,
    onSave: (LocalDate) -> Unit,
) {
    // Der DatePicker rechnet in UTC-Millisekunden
    val minYear = after?.year ?: Int.MIN_VALUE
    val firstAllowed = after?.plusDays(1)?.toUtcMillis()
    val state = rememberDatePickerState(
        initialSelectedDateMillis = current.toUtcMillis(),
        selectableDates = if (firstAllowed == null) {
            DatePickerDefaults.AllDates
        } else {
            object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis >= firstAllowed
                override fun isSelectableYear(year: Int) = year >= minYear
            }
        },
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let {
                    onSave(LocalDate.ofUtcMillis(it))
                }
            }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    ) {
        DatePicker(state = state, title = { Text(stringResource(title), Modifier.padding(start = 24.dp, top = 16.dp)) })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TimeDialog(
    title: String,
    time: LocalTime?,
    onDismiss: () -> Unit,
    onClear: (() -> Unit)? = null,
    onSave: (LocalTime) -> Unit,
) {
    val state = rememberTimePickerState(
        time?.hour ?: 12,
        time?.minute ?: 0,
        is24Hour = android.text.format.DateFormat.is24HourFormat(LocalContext.current),
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { TimePicker(state) } },
        confirmButton = {
            TextButton(onClick = { onSave(LocalTime(state.hour, state.minute)) }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            Row {
                if (onClear != null && time != null) TextButton(onClick = onClear) { Text(stringResource(R.string.remove)) }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
            }
        },
    )
}

/** Alles löschen: erst eine Sicherung anbieten, dann nur durch langes Drücken bestätigen */
@Composable
internal fun ResetDialog(onDismiss: () -> Unit, onBackup: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.DeleteForever, null, tint = MaterialTheme.colorScheme.error) },
        title = { Text(stringResource(R.string.delete_all_question)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(stringResource(R.string.delete_all_text))
                OutlinedButton(onClick = onBackup, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Backup, null, Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    Text(stringResource(R.string.delete_all_backup_first))
                }
                HoldButton(stringResource(R.string.delete_all_hold), onConfirm)
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** Wie lange der Löschen-Knopf gedrückt gehalten werden muss */
internal const val HOLD_MS = 3000

/** Knopf, der sich beim Gedrückthalten füllt und erst nach [HOLD_MS] auslöst */
@Composable
internal fun HoldButton(text: String, onConfirm: () -> Unit) {
    val progress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val confirm by rememberUpdatedState(onConfirm)
    val shape = RoundedCornerShape(50)
    Box(
        Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.errorContainer)
            .semantics {
                role = Role.Button
                // Mit TalkBack ist ein Doppeltipp schon Bestätigung genug
                onClick(label = text) {
                    confirm()
                    true
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(onPress = {
                    val hold = scope.launch {
                        progress.animateTo(1f, tween(HOLD_MS, easing = LinearEasing))
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        confirm()
                    }
                    tryAwaitRelease()
                    if (progress.value < 1f) {
                        hold.cancel()
                        scope.launch { progress.animateTo(0f, tween(250)) }
                    }
                })
            }
            .testTag("hold_button"),
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(progress.value)
                .background(MaterialTheme.colorScheme.error),
        )
        Text(
            text,
            color = if (progress.value > 0.5f) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onErrorContainer,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.align(Alignment.Center),
        )
    }
}

/** Auswahl der App-Sprache */
@Composable
private fun LanguageDialog(current: String, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Language, null) },
        title = { Text(stringResource(R.string.language)) },
        text = {
            Column {
                AppLanguage.OPTIONS.forEach { tag ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .selectable(selected = tag == current, role = Role.RadioButton) { onPick(tag) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = tag == current, onClick = null, modifier = Modifier.padding(14.dp))
                        Text(languageLabel(tag), Modifier.weight(1f))
                        // Wie weit die Übersetzung ist, damit man sieht, wenn eine Sprache hinterherhinkt
                        AppLanguage.PROGRESS[tag]?.takeIf { tag !in AppLanguage.SOURCE }?.let { pct ->
                            Text(
                                NumberFormat.getPercentInstance(LocalConfiguration.current.locales[0]).format(pct / 100.0),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(end = 12.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** Sprachen stehen immer in ihrer eigenen Sprache da, damit man sie auch in der falschen Sprache findet */
@Composable
private fun languageLabel(tag: String) =
    if (tag.isEmpty()) {
        stringResource(R.string.language_system)
    } else {
        Locale.forLanguageTag(tag).let { locale -> locale.getDisplayName(locale).replaceFirstChar { it.titlecase(locale) } }
    }

@Composable
internal fun PresetDialog(selected: Int, onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.backgrounds)) },
        text = {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
            ) {
                itemsIndexed(Presets) { i, p ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        border = if (i == selected) BorderStroke(3.dp, MaterialTheme.colorScheme.primary) else null,
                        modifier = Modifier
                            .aspectRatio(0.8f)
                            .clip(RoundedCornerShape(16.dp))
                            .selectable(selected = i == selected, role = Role.RadioButton) { onPick(i) },
                    ) {
                        Box {
                            PresetBackground(p, Modifier.fillMaxSize())
                            Text(
                                stringResource(p.name),
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(10.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } },
    )
}

/** Weitere Fotos für die Diashow im Titelbild: ansehen, hinzufügen, entfernen */
@Composable
private fun SlidesDialog(slides: List<String>, onAdd: () -> Unit, onRemove: (String) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Slideshow, null) },
        title = { Text(stringResource(R.string.slideshow)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(if (slides.isEmpty()) R.string.slideshow_empty else R.string.slideshow_hint))
                if (slides.isNotEmpty()) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(slides, key = { it }) { path ->
                            Box(
                                Modifier
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(12.dp)),
                            ) {
                                AsyncImage(
                                    model = File(path),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                                IconButton(
                                    onClick = { onRemove(path) },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.55f)),
                                ) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.slideshow_remove),
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onAdd, enabled = slides.size < MAX_SLIDES) { Text(stringResource(R.string.slideshow_add)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } },
    )
}

/** Text für die Vorab-Erinnerung: aus, 1 Tag oder 1 Woche vorher */
private fun remindLabel(days: Int): Int = when (days) {
    1 -> R.string.remind_day
    7 -> R.string.remind_week
    else -> R.string.remind_off
}

/** Seiten der Website, auf Deutsch oder Englisch passend zur App-Sprache */
private object Web {
    private const val BASE = "https://sinceus.de/"

    fun page(name: String, context: android.content.Context): String {
        val de = context.resources.configuration.locales[0].language == "de"
        return BASE + when (name) {
            "privacy" -> if (de) "privacy-de.html" else "privacy-en.html"
            "imprint" -> if (de) "impressum.html" else "legal-notice.html"
            else -> if (de) "index-de.html" else ""
        }
    }
}

/** Name eines Feiertags aus [FunFacts.HOLIDAYS] */
internal fun FunFacts.Kind.holidayName(): Int = when (this) {
    FunFacts.Kind.VALENTINES -> R.string.holiday_valentines
    FunFacts.Kind.HALLOWEENS -> R.string.holiday_halloween
    FunFacts.Kind.CHRISTMAS -> R.string.holiday_christmas
    else -> R.string.holiday_new_year
}

/** Auswahl oben auf der Foto-Seite: das Foto für alle oder das einer Beziehung (Issue #124) */
@Composable
private fun PhotoTargetPicker(settings: LoveSettings, target: String?, onPick: (String?) -> Unit) {
    androidx.compose.foundation.layout.Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterChip(
            selected = target == null,
            onClick = { onPick(null) },
            label = { Text(stringResource(R.string.relation_photo_all)) },
        )
        settings.relationships.forEach { r ->
            FilterChip(
                selected = target == r.id,
                onClick = { onPick(r.id) },
                label = { Text(settings.namesOf(r), maxLines = 1) },
                leadingIcon = {
                    Box(
                        Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(settings.colorOf(r)),
                    )
                },
            )
        }
    }
}
