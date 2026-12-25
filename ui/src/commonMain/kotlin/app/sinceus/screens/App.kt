package app.sinceus.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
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
import app.sinceus.data.LoveSettings
import app.sinceus.data.MomentTags
import app.sinceus.data.Names
import app.sinceus.ui.AutoBackupInfo
import app.sinceus.ui.FontCatalog
import app.sinceus.ui.FontsPage
import app.sinceus.ui.HomeScreen
import app.sinceus.ui.HomeSharing
import app.sinceus.ui.LocalSideColumn
import app.sinceus.ui.LocalTwoColumns
import app.sinceus.ui.besideColumn
import app.sinceus.ui.MomentEditorScreen
import app.sinceus.ui.OnboardingScreen
import app.sinceus.ui.PhotoEditorScreen
import app.sinceus.ui.SettingsPlatform
import app.sinceus.ui.SettingsScreen
import app.sinceus.ui.fontsBundled
import app.sinceus.ui.label
import app.sinceus.ui.rememberPhotoPicker
import app.sinceus.ui.res.Res
import app.sinceus.ui.res.test_notification
import app.sinceus.ui.sideColumnFromInsets
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/**
 * Die App auf iPhone und Desktop: Startseite und Momente bearbeiten, Daten aus [data].
 * Ohne Daten startet die Einrichtung wie auf Android (dort lässt sich auch eine Sicherung laden).
 * Das Zahnrad öffnet die Einstellungen; Bereiche, die es nur auf Android gibt, fehlen dort.
 */
@Composable
fun SinceUsApp(
    data: AppData,
    onPickBackup: () -> Unit,
    importFailed: Boolean,
    versionName: String = "0.1",
    /** Sicherung schreiben und zum Speichern oder Teilen anbieten */
    onExportBackup: () -> Unit = {},
    /** App-Sperre: ob sie an ist und wie man sie schaltet, null = gibt es hier nicht */
    appLock: Boolean = false,
    onAppLock: ((Boolean) -> Unit)? = null,
    /** Automatische Sicherung: Stand (null = aus) und Schalter, onAutoBackup null = gibt es hier nicht */
    autoBackup: AutoBackupInfo? = null,
    onAutoBackup: ((Boolean) -> Unit)? = null,
    /** Seite „Abgleich“ in den Einstellungen, null = gibt es hier nicht; syncPaired = schon gekoppelt */
    syncPage: (@Composable (LoveSettings) -> Unit)? = null,
    syncPaired: Boolean = false,
    /** Geschütztes Fotobuch oder geschützte Sicherung öffnen, null = gibt es hier nicht */
    onOpenLocked: (() -> Unit)? = null,
    /** Widget hinzufügen (Knopf in den Einstellungen), null = keine Widgets */
    onAddWidget: (() -> Unit)? = null,
    /** Karte, Moment oder Jahresrückblick als Bild teilen, Fotobuch als PDF */
    onShare: (ShareRequest) -> Unit = {},
    /** Name der App-Sprache und wie man sie ändert (iPhone: in den Einstellungen des Systems), null = gibt es hier nicht */
    languageLabel: String? = null,
    onLanguage: (() -> Unit)? = null,
) {
    val texts = remember { Texts.current() }
    val settings by data.settings.collectAsState(null)
    val scope = rememberCoroutineScope()
    // Bleibt die App über Mitternacht offen oder kommt sie Tage später nach vorne, zählt sie weiter
    TodayTicker()
    val today = Today.value
    // Moment im Editor: "" = neuer Moment, sonst seine ID
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    var newOn by remember { mutableStateOf<LocalDate?>(null) }
    var suggestion by remember { mutableStateOf<String?>(null) }
    // Einrichtung: aktueller Schritt und ob gerade der Ausschnitt des Fotos bearbeitet wird
    var step by rememberSaveable { mutableStateOf(0) }
    var adjusting by remember { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    // Für wen das Foto bearbeitet wird: ID einer Beziehung, null = das Foto für alle
    var photoTarget by rememberSaveable { mutableStateOf<String?>(null) }
    val pickPhoto = rememberPhotoPicker { picked ->
        picked.firstOrNull()?.let { path -> scope.launch { data.setPhotoFor(photoTarget, path) } }
    }
    // Ob das System Mitteilungen erlaubt
    var allowed by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) { LocalNotifications.check { allowed = it } }
    val setNotifications: (Boolean) -> Unit = { on ->
        scope.launch { data.setNotifications(on) }
        if (on) LocalNotifications.request { allowed = it }
    }
    val testText = stringResource(Res.string.test_notification)
    val pickSlides = rememberPhotoPicker { picked -> scope.launch { data.addSlides(picked, photoTarget) } }
    val s = settings
    if (s == null) {
        SinceUsTheme { Screen { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() } } }
        return
    }
    if (!s.onboardingDone) {
        SinceUsTheme(s.colors, s.font) {
            Screen {
                Box(Modifier.fillMaxSize()) {
                    if (adjusting && s.photoPath != null) {
                        Beside { PhotoEditor(s, null, data, pickPhoto) { adjusting = false } }
                    } else Beside {
                        OnboardingScreen(
                            settings = s,
                            notificationsAllowed = allowed,
                            onNames = { scope.launch { data.setNames(it) } },
                            onStartDate = { scope.launch { data.setStartDate(it) } },
                            onPickPhoto = {
                                // Bei der Einrichtung gibt es nur das Foto für alle
                                photoTarget = null
                                pickPhoto()
                            },
                            onAdjustPhoto = {
                                photoTarget = null
                                adjusting = true
                            },
                            onPreset = { scope.launch { data.setPreset(it) } },
                            onNotifications = setNotifications,
                            onNotifyTime = { h, m -> scope.launch { data.setNotifyTime(h, m) } },
                            onFinish = { scope.launch { data.setOnboardingDone(true) } },
                            onStartTime = { scope.launch { data.setStartTime(it) } },
                            step = step,
                            onStep = { step = it },
                            onRestoreBackup = onPickBackup,
                            onSaveRelationship = { scope.launch { data.saveRelationship(it) } },
                            onSavePerson = { scope.launch { data.savePerson(it) } },
                            onHiddenFacts = { scope.launch { data.setHiddenFacts(it) } },
                        )
                    }
                    if (importFailed) ImportFailedNote(texts)
                }
            }
        }
        return
    }
    NotificationSync(s, today)
    SinceUsTheme(s.colors, s.font) {
        Screen {
            Box(Modifier.fillMaxSize()) {
                val id = editing
                if (adjusting && s.photoFor(photoTarget).photoPath != null) {
                    Beside { PhotoEditor(s, photoTarget, data, pickPhoto) { adjusting = false } }
                } else if (showSettings) Beside(narrow = true) {
                    SettingsScreen(
                        settings = s,
                        notificationsAllowed = allowed,
                        platform = SettingsPlatform(
                            versionName = versionName,
                            source = "ios",
                            testNotification = true,
                            // Ein Fenster mit Neuigkeiten nach Updates gibt es hier (noch) nicht
                            changelog = false,
                            appLock = onAppLock != null,
                            autoBackup = onAutoBackup != null,
                            syncPage = syncPage?.let { page -> { page(s) } },
                            syncPaired = syncPaired,
                            lockedFiles = onOpenLocked != null,
                            widgets = onAddWidget != null,
                            languageLabel = languageLabel?.takeIf { onLanguage != null },
                            // Kein eigenes Fenster: gleich dorthin wechseln, wo das System die Sprache ändert
                            languageDialog = onLanguage?.let { open ->
                                { onDismiss ->
                                    LaunchedEffect(Unit) {
                                        open()
                                        onDismiss()
                                    }
                                }
                            },
                            fontLabel = if (fontsBundled) FontCatalog.find(s.font).label() else null,
                            fontPage = { onClose ->
                                FontsPage(s.font, onSelect = { id -> scope.launch { data.setFont(id) } }, onClose = onClose)
                            },
                        ),
                        onTestNotification = {
                            if (allowed) LocalNotifications.showNow(Names.join(s.shownNames()), testText) else setNotifications(true)
                        },
                        onBack = { showSettings = false },
                        onPickPhoto = pickPhoto,
                        onPreset = { scope.launch { data.setPreset(it) } },
                        onResetPhoto = { scope.launch { data.setPreset(0) } },
                        onNotifications = setNotifications,
                        onNotifyTime = { h, m -> scope.launch { data.setNotifyTime(h, m) } },
                        onRemindBefore = { scope.launch { data.setRemindBefore(it) } },
                        onColors = { scope.launch { data.setColors(it) } },
                        onAdjustPhoto = { adjusting = true },
                        onRestartOnboarding = {
                            step = 0
                            scope.launch { data.setOnboardingDone(false) }
                        },
                        onResetAll = {
                            step = 0
                            showSettings = false
                            scope.launch { data.resetAll() }
                        },
                        onShowMoments = { scope.launch { data.setShowMoments(it) } },
                        onShowLive = { scope.launch { data.setShowLive(it) } },
                        onShowFacts = { scope.launch { data.setShowFacts(it) } },
                        onHiddenFacts = { scope.launch { data.setHiddenFacts(it) } },
                        onCelebrate = { scope.launch { data.setCelebrate(it) } },
                        onShowRecap = { scope.launch { data.setShowRecap(it) } },
                        onAddSlides = pickSlides,
                        onRemoveSlide = { path -> scope.launch { data.removeSlide(path, photoTarget) } },
                        photoTarget = photoTarget,
                        onPhotoTarget = { photoTarget = it },
                        onRemoveRelationPhoto = { photoTarget?.let { t -> scope.launch { data.removeRelationPhoto(t) } } },
                        onShowMomentsPhoto = { scope.launch { data.setMomentsPhoto(it) } },
                        onMomentsPhotoStrength = { scope.launch { data.setMomentsPhotoStrength(it) } },
                        onMomentsHearts = { scope.launch { data.setMomentsHearts(it) } },
                        onRelationCards = { scope.launch { data.setRelationCards(it) } },
                        onImportBackup = onPickBackup,
                        onExportBackup = onExportBackup,
                        onShowChangelog = { scope.launch { data.setShowChangelog(it) } },
                        onSavePerson = { scope.launch { data.savePerson(it) } },
                        onDeletePerson = { scope.launch { data.deletePerson(it) } },
                        onSaveRelationship = { scope.launch { data.saveRelationship(it) } },
                        onDeleteRelationship = { scope.launch { data.deleteRelationship(it) } },
                        onWidgetRelationship = { scope.launch { data.setWidgetRelationship(it) } },
                        onDiscreet = { scope.launch { data.setDiscreet(it) } },
                        appLock = appLock,
                        onAppLock = { on -> onAppLock?.invoke(on) },
                        autoBackup = autoBackup,
                        onAutoBackup = { on -> onAutoBackup?.invoke(on) },
                        onOpenLocked = { onOpenLocked?.invoke() },
                        onAddWidget = { onAddWidget?.invoke() },
                    )
                } else if (id != null) Beside(narrow = true) {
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
                        onShare = { onShare(ShareRequest.OfMoment(it)) },
                    )
                } else {
                    HomeScreen(
                        s,
                        today,
                        onOpenSettings = { showSettings = true },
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
                        onPhotobook = { moments -> onShare(ShareRequest.Photobook(moments)) },
                        sharing = HomeSharing(
                            card = { _, _ -> onShare(ShareRequest.Card()) },
                            live = { _, _, text -> onShare(ShareRequest.Card(text)) },
                            year = { _, review -> onShare(ShareRequest.Year(review)) },
                        ),
                    )
                }
                if (importFailed) ImportFailedNote(texts)
            }
        }
    }
}

/** Ausschnitt des Fotos für alle ([target] null) oder einer Beziehung bearbeiten */
@Composable
private fun PhotoEditor(s: LoveSettings, target: String?, data: AppData, pickPhoto: () -> Unit, onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    PhotoEditorScreen(
        settings = s.photoFor(target),
        onPickOther = pickPhoto,
        onCancel = onClose,
        onSave = { x, y, z ->
            scope.launch { if (target == null) data.setPhotoFrame(x, y, z) else data.setRelationFrame(target, x, y, z) }
            onClose()
        },
    )
}

/** Hinweis oben, wenn die gewählte Sicherung nicht geladen werden konnte */
@Composable
private fun BoxScope.ImportFailedNote(texts: Texts) {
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

/**
 * Hintergrund für jeden Bildschirm. Steht die Uhrzeit in einer Spalte an der Seite
 * (iPhone Duo zugeklappt oder aufgeklappt quer), erfährt der Inhalt das über [LocalSideColumn].
 */
@Composable
private fun Screen(content: @Composable () -> Unit) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        CompositionLocalProvider(LocalSideColumn provides (sideColumnFromInsets() ?: LocalSideColumn.current), LocalTwoColumns provides true) { content() }
    }
}

/**
 * Hält Bildschirme ohne eigene senkrechte Leiste aus der Spalte an der Seite heraus. Auf großen
 * Bildschirmen (iPhone Duo aufgeklappt, iPad, Mac) bleiben Listen und Formulare lesbar schmal.
 */
@Composable
private fun Beside(narrow: Boolean = false, content: @Composable () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .besideColumn(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(if (narrow) Modifier.widthIn(max = ReadableWidth).fillMaxSize() else Modifier.fillMaxSize()) { content() }
    }
}

/** Breiteste Spalte für Einstellungen und den Moment-Editor */
private val ReadableWidth = 680.dp

@Composable
private fun BrokenNote(texts: Texts) {
    Text(
        texts.broken,
        color = MaterialTheme.colorScheme.error,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}
