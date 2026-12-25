package app.sinceus

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.IntentCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.sinceus.data.Backup
import app.sinceus.data.Changelog
import app.sinceus.data.LockedFile
import app.sinceus.data.MAX_SLIDES
import app.sinceus.data.ofEpochDay
import app.sinceus.data.toEpochDay
import app.sinceus.notify.Notifier
import app.sinceus.notify.UpdateTap
import app.sinceus.share.ShareCard
import app.sinceus.ui.AutoBackupInfo
import app.sinceus.ui.ChangelogDialog
import app.sinceus.ui.HomeScreen
import app.sinceus.ui.HomeSharing
import app.sinceus.ui.LicensesScreen
import app.sinceus.ui.LocalExpressive
import app.sinceus.ui.LocalPrideMonth
import app.sinceus.ui.LockScreen
import app.sinceus.ui.LoveTheme
import app.sinceus.ui.LoveViewModel
import app.sinceus.ui.MomentEditorScreen
import app.sinceus.ui.OnboardingScreen
import app.sinceus.ui.PhotoEditorScreen
import app.sinceus.ui.ProtectDialog
import app.sinceus.ui.SettingsScreen
import app.sinceus.ui.SyncActions
import app.sinceus.ui.UnlockDialog
import app.sinceus.ui.androidSettingsPlatform
import app.sinceus.ui.isPrideMonth
import app.sinceus.widget.PhotoWidgetReceiver
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

class MainActivity : ComponentActivity() {
    private val vm: LoveViewModel by viewModels()

    // App-Sperre: an/aus, gerade gesperrt, wann die App zuletzt in den Hintergrund ging
    private var lockOn by mutableStateOf(false)
    private var locked by mutableStateOf(false)
    private var leftAt = 0L
    private var autoPrompted = false

    // Was während der Sperre geöffnet wurde, kommt erst nach dem Entsperren dran
    private var waiting: Intent? = null

    // Bis Android 10 fragt der Bildschirm der Displaysperre nach PIN oder Fingerabdruck
    private val credential = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (it.resultCode == RESULT_OK) unlocked()
    }

    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(AppLanguage.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        lockOn = AppLock.isEnabled(this)
        // Nach dem Drehen entsperrt bleiben, nach langer Pause (App vom System beendet) wieder sperren
        val away = System.currentTimeMillis() - (savedInstanceState?.getLong(KEY_SAVED_AT) ?: 0L)
        locked = lockOn && (savedInstanceState?.getBoolean(KEY_LOCKED) != false || away >= AppLock.GRACE_MS)
        AppLock.hideInRecents(this, lockOn)
        if (savedInstanceState == null) handleIntent(intent)
        setContent {
            val settings by vm.settings.collectAsStateWithLifecycle()
            LoveTheme(font = settings?.font.orEmpty(), colors = settings?.colors.orEmpty(), expressive = settings?.expressive == true) {
                val today by vm.today.collectAsStateWithLifecycle()
                val updateProgress by vm.updateProgress.collectAsStateWithLifecycle()
                val pairing by vm.pairing.collectAsStateWithLifecycle()
                val autoBackup by vm.autoBackup.collectAsStateWithLifecycle()
                val folderSync by vm.folderSync.collectAsStateWithLifecycle()
                val scope = rememberCoroutineScope()
                var showSettings by rememberSaveable { mutableStateOf(false) }
                var editingPhoto by rememberSaveable { mutableStateOf(false) }
                // Für wen das Foto gerade bearbeitet wird: ID einer Beziehung, null = das Foto für alle (Issue #124)
                var photoTarget by rememberSaveable { mutableStateOf<String?>(null) }
                var showLicenses by rememberSaveable { mutableStateOf(false) }
                // Moment-Editor: null = zu, "" = neuer Moment, sonst ID; dazu optional ein vorgeschlagener Titel
                var editingMoment by rememberSaveable { mutableStateOf<String?>(null) }
                var momentSuggestion by rememberSaveable { mutableStateOf<String?>(null) }
                // Datum für einen neuen Moment aus dem Kalender (Epochentag), null = heute
                var momentDay by rememberSaveable { mutableStateOf<Long?>(null) }
                var onboardingStep by rememberSaveable { mutableIntStateOf(0) }
                // Ändert sich bei jedem Zurückkehren, damit der Berechtigungsstatus neu gelesen wird
                var resumeCount by rememberSaveable { mutableIntStateOf(0) }

                LifecycleResumeEffect(Unit) {
                    vm.refreshToday()
                    resumeCount++
                    onPauseOrDispose { }
                }
                val allowed = remember(resumeCount) { Notifier.canNotify(this@MainActivity) }

                // Nach einem Update einmal zeigen, was neu ist (abschaltbar); null = kein Dialog
                var changelog by remember { mutableStateOf<List<String>?>(null) }
                // true = nach einem Update von selbst geöffnet, false = aus den Einstellungen
                var changelogAuto by remember { mutableStateOf(true) }
                LaunchedEffect(settings?.onboardingDone, settings?.changelogSeen, settings?.showChangelog) {
                    val st = settings ?: return@LaunchedEffect
                    val current = BuildConfig.VERSION_CODE
                    if (!st.onboardingDone || st.changelogSeen >= current) return@LaunchedEffect
                    val lines = if (st.showChangelog) Changelog.linesSince(this@MainActivity, st.changelogSeen, current) else emptyList()
                    if (lines.isEmpty()) {
                        vm.setChangelogSeen(current)
                    } else {
                        changelogAuto = true
                        changelog = lines
                    }
                }

                // App-Abkürzungen passend zu den eingeschalteten Bereichen (und in der gewählten Sprache)
                LaunchedEffect(settings?.onboardingDone, settings?.showMoments, settings?.showLive) {
                    settings?.let { Shortcuts.publish(this@MainActivity, it) }
                }
                // Tipp auf eine Abkürzung: neuen Moment anlegen oder zum Live-Zähler
                val jump by vm.jump.collectAsStateWithLifecycle()
                var homeJump by remember { mutableStateOf<String?>(null) }
                LaunchedEffect(jump, settings?.onboardingDone) {
                    val target = jump ?: return@LaunchedEffect
                    if (settings?.onboardingDone != true) return@LaunchedEffect
                    vm.jump.value = null
                    showSettings = false
                    showLicenses = false
                    editingPhoto = false
                    if (target == "moment") {
                        momentSuggestion = null
                        momentDay = null
                        editingMoment = ""
                    } else {
                        editingMoment = null
                        homeJump = target
                    }
                }

                val permission = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestPermission(),
                ) { resumeCount++ }
                fun askPermission() {
                    if (Build.VERSION.SDK_INT >= 33) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                fun setNotifications(on: Boolean) {
                    vm.setNotifications(on)
                    if (on && !allowed) askPermission()
                }

                // Nach der Auswahl direkt den Bildausschnitt anpassen lassen
                val photoPicker = rememberLauncherForActivityResult(
                    ActivityResultContracts.PickVisualMedia(),
                ) { uri ->
                    if (uri != null) {
                        scope.launch {
                            vm.setPhoto(uri, photoTarget).join()
                            editingPhoto = true
                        }
                    }
                }
                fun pickPhoto() = photoPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )

                // Weitere Fotos für die Diashow im Titelbild
                val slidePicker = rememberLauncherForActivityResult(
                    ActivityResultContracts.PickMultipleVisualMedia(MAX_SLIDES),
                ) { uris -> if (uris.isNotEmpty()) vm.addSlides(uris, photoTarget) }
                fun pickSlides() = slidePicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )

                // Sicherung als Datei über den Dateidialog von Android, ganz ohne Internet
                val backupSaver = rememberLauncherForActivityResult(
                    ActivityResultContracts.CreateDocument(Backup.MIME),
                ) { uri -> if (uri != null) vm.exportBackup(uri) }
                // Mit Passwort geschützt: eigene Endung, damit Since Us die Datei beim Öffnen erkennt
                val lockedBackupSaver = rememberLauncherForActivityResult(
                    ActivityResultContracts.CreateDocument(LockedFile.MIME),
                ) { uri -> if (uri != null) vm.exportBackup(uri, locked = true) else vm.setExportPassword(null) }
                // Fotobuch: die gezeigten Momente merken, bis die Datei gewählt ist. Nur die IDs, damit sie
                // auch ein Drehen des Handys oder ein Neustart der App während der Dateiauswahl überstehen
                var photobookIds by rememberSaveable { mutableStateOf(ArrayList<String>()) }
                val photobookSaver = rememberLauncherForActivityResult(
                    ActivityResultContracts.CreateDocument(app.sinceus.share.Photobook.MIME),
                ) { uri -> if (uri != null && photobookIds.isNotEmpty()) vm.exportPhotobook(uri, photobookIds) }
                val lockedPhotobookSaver = rememberLauncherForActivityResult(
                    ActivityResultContracts.CreateDocument(LockedFile.MIME),
                ) { uri ->
                    if (uri != null && photobookIds.isNotEmpty()) vm.exportPhotobook(uri, photobookIds, locked = true) else vm.setExportPassword(null)
                }
                // Geschütztes Fotobuch nach dem Entsperren wieder als normales PDF speichern
                val unlockedPdfSaver = rememberLauncherForActivityResult(
                    ActivityResultContracts.CreateDocument(app.sinceus.share.Photobook.MIME),
                ) { uri -> vm.saveUnlockedPdf(uri) }
                // Vor dem Speichern fragen: normal oder mit Passwort? null = kein Dialog
                var protecting by rememberSaveable { mutableStateOf<LockedFile.Kind?>(null) }
                val unlockRequest by vm.unlock.collectAsStateWithLifecycle()
                val pdfReady by vm.pdfReady.collectAsStateWithLifecycle()
                LaunchedEffect(pdfReady) {
                    if (pdfReady) {
                        vm.pdfPickerShown()
                        unlockedPdfSaver.launch(app.sinceus.share.Photobook.fileName(this@MainActivity, today))
                    }
                }
                val lockedOpener = rememberLauncherForActivityResult(
                    ActivityResultContracts.OpenDocument(),
                ) { uri -> if (uri != null) vm.openLocked(uri) }
                val backupLoader = rememberLauncherForActivityResult(
                    ActivityResultContracts.OpenDocument(),
                ) { uri -> if (uri != null) vm.importBackup(uri) }
                // Abgleich: QR-Code des anderen Handys scannen und Abgleich-Dateien von Hand öffnen
                var scanningFor by rememberSaveable { mutableStateOf<String?>(null) }
                val scanner = rememberLauncherForActivityResult(ScanContract()) { result ->
                    if (result.contents != null) {
                        val ok = vm.acceptPairing(result.contents, scanningFor)
                        Toast.makeText(
                            this@MainActivity,
                            getString(if (ok) R.string.sync_paired_now else R.string.sync_bad_qr),
                            Toast.LENGTH_LONG,
                        ).show()
                    }
                }
                fun scanPairing(me: String?) {
                    scanningFor = me
                    scanner.launch(
                        ScanOptions()
                            .setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                            .setPrompt(getString(R.string.sync_scan_prompt))
                            .setBeepEnabled(false)
                            .setOrientationLocked(false),
                    )
                }
                // Ordner für die automatische Sicherung
                val folderPicker = rememberLauncherForActivityResult(
                    ActivityResultContracts.OpenDocumentTree(),
                ) { uri -> if (uri != null) vm.enableAutoBackup(uri) }
                // Ordner für den Abgleich mit den anderen Geräten
                val syncFolderPicker = rememberLauncherForActivityResult(
                    ActivityResultContracts.OpenDocumentTree(),
                ) { uri -> if (uri != null) vm.enableFolderSync(uri) }
                val syncOpener = rememberLauncherForActivityResult(
                    ActivityResultContracts.OpenDocument(),
                ) { uri -> if (uri != null) vm.importSync(uri) }

                fun saveBackup() {
                    protecting = LockedFile.Kind.BACKUP
                }
                // Alle Dateien zeigen: manche Dateimanager melden ZIP-Dateien mit seltsamem Typ,
                // ob es wirklich eine Sicherung ist, prüft die App beim Laden selbst
                fun loadBackup() = backupLoader.launch(arrayOf("*/*"))

                val s = settings
                val screen = when {
                    s == null -> "loading"
                    editingPhoto && s.photoFor(photoTarget).photoPath != null -> "editor"
                    editingMoment != null && s.onboardingDone -> "moment"
                    !s.onboardingDone -> "onboarding"
                    showSettings && showLicenses -> "licenses"
                    showSettings -> "settings"
                    else -> "home"
                }
                // Im Juni (Pride Month) ist die App ein bisschen bunter
                CompositionLocalProvider(LocalPrideMonth provides isPrideMonth(today), LocalExpressive provides (s?.expressive == true)) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background),
                ) {
                    if (locked) {
                        LockScreen(onUnlock = ::unlock)
                    } else {
                        AnimatedContent(
                            targetState = screen,
                            transitionSpec = {
                                // Tiefer hinein (Einstellungen, Lizenzen) gleitet von rechts herein, zurück wieder hinaus
                                if (targetState == "licenses" || (targetState == "settings" && initialState != "licenses")) {
                                    (slideInHorizontally { it / 3 } + fadeIn()) togetherWith fadeOut()
                                } else if (initialState == "settings" || initialState == "licenses") {
                                    fadeIn() togetherWith (slideOutHorizontally { it / 3 } + fadeOut())
                                } else {
                                    fadeIn() togetherWith fadeOut()
                                }
                            },
                            label = "screen",
                        ) { target ->
                            if (s == null) return@AnimatedContent
                            when (target) {
                                "licenses" -> LicensesScreen(onBack = { showLicenses = false })
                                "moment" -> MomentEditorScreen(
                                    existing = s.moments.firstOrNull { it.id == editingMoment },
                                    suggestedTitle = momentSuggestion,
                                    defaultDate = momentDay?.let { LocalDate.ofEpochDay(it) } ?: today,
                                    onClose = { editingMoment = null },
                                    onSave = { moment, photos ->
                                        vm.saveMoment(moment, photos)
                                        editingMoment = null
                                    },
                                    onDelete = {
                                        vm.deleteMoment(it.id)
                                        editingMoment = null
                                    },
                                    relationships = s.relationships.map { it.id to s.namesOf(it) },
                                    defaultRelationship = if (s.showAll) null else s.relationship.id,
                                    onShare = { ShareCard.shareMoment(this@MainActivity, s, it, today) },
                                    knownTags = app.sinceus.data.MomentTags.all(s.moments),
                                    tagIcons = s.tagIcons,
                                    onEditTag = { from, to, icon -> vm.editTag(from, to, icon) },
                                    onDeleteTag = { vm.deleteTag(it) },
                                    readPhotoDate = { app.sinceus.data.PhotoDate.read(this@MainActivity, Uri.parse(it)) },
                                )
                                "editor" -> PhotoEditorScreen(
                                    settings = s.photoFor(photoTarget),
                                    onPickOther = ::pickPhoto,
                                    onCancel = { editingPhoto = false },
                                    onSave = { x, y, z ->
                                        vm.setPhotoFrame(x, y, z, photoTarget)
                                        editingPhoto = false
                                    },
                                )
                                "onboarding" -> OnboardingScreen(
                                    settings = s,
                                    notificationsAllowed = allowed,
                                    onNames = vm::setNames,
                                    onStartDate = vm::setStartDate,
                                    onPickPhoto = {
                                        // Bei der Einrichtung gibt es nur das Foto für alle
                                        photoTarget = null
                                        pickPhoto()
                                    },
                                    onAdjustPhoto = {
                                        photoTarget = null
                                        editingPhoto = true
                                    },
                                    onPreset = vm::setPreset,
                                    onNotifications = ::setNotifications,
                                    onNotifyTime = vm::setNotifyTime,
                                    onStartTime = vm::setStartTime,
                                    onFinish = {
                                        vm.setOnboardingDone(true)
                                        showSettings = false
                                    },
                                    step = onboardingStep,
                                    onStep = { onboardingStep = it },
                                    onRestoreBackup = ::loadBackup,
                                    onSaveRelationship = vm::saveRelationship,
                                    onSavePerson = vm::savePerson,
                                    onHiddenFacts = vm::setHiddenFacts,
                                )
                                "settings" -> SettingsScreen(
                                    settings = s,
                                    notificationsAllowed = allowed,
                                    platform = androidSettingsPlatform(
                                        settings = s,
                                        language = remember { AppLanguage.current(this@MainActivity) },
                                        onLanguage = { AppLanguage.set(this@MainActivity, it) },
                                        onFont = vm::setFont,
                                        pairing = pairing,
                                        sync = SyncActions(
                                            onCreate = vm::createPairing,
                                            onScan = ::scanPairing,
                                            onShareCode = vm::shareCode,
                                            onPasteCode = { text, me ->
                                                vm.acceptPairing(text, me).also { ok ->
                                                    if (ok) {
                                                        Toast.makeText(this@MainActivity, getString(R.string.sync_paired_now), Toast.LENGTH_LONG).show()
                                                    }
                                                }
                                            },
                                            onMe = vm::setMe,
                                            onUnpair = vm::unpair,
                                            onSend = { vm.shareSync() },
                                            onOpen = { syncOpener.launch(arrayOf("*/*")) },
                                            onFolder = { on -> if (on) syncFolderPicker.launch(null) else vm.disableFolderSync() },
                                            onSyncNow = { vm.syncFolderNow() },
                                        ),
                                        folderSync = folderSync,
                                    ),
                                    onBack = { showSettings = false },
                                    onPickPhoto = ::pickPhoto,
                                    onPreset = vm::setPreset,
                                    onResetPhoto = vm::resetPhoto,
                                    onNotifications = ::setNotifications,
                                    onNotifyTime = vm::setNotifyTime,
                                    onRemindBefore = vm::setRemindBefore,
                                onColors = vm::setColors,
                                    onTestNotification = {
                                        if (allowed) vm.sendTestNotification() else askPermission()
                                    },
                                    onAddWidget = ::pinWidget,
                                    onAdjustPhoto = { editingPhoto = true },
                                    onRestartOnboarding = {
                                        onboardingStep = 0
                                        vm.setOnboardingDone(false)
                                    },
                                    onResetAll = {
                                        setAppLock(false)
                                        onboardingStep = 0
                                        showSettings = false
                                        vm.resetAll()
                                    },
                                    onUpdateCheck = vm::setUpdateCheck,
                                    onShowMoments = vm::setShowMoments,
                                    onShowLive = vm::setShowLive,
                                    onShowFacts = vm::setShowFacts,
                                    onHiddenFacts = vm::setHiddenFacts,
                                    onCelebrate = vm::setCelebrate,
                                    onShowRecap = vm::setShowRecap,
                                    onCheckUpdates = vm::checkUpdatesNow,
                                    onOpenUpdate = vm::installUpdate,
                                    updateProgress = updateProgress,
                                    onOpenLicenses = { showLicenses = true },
                                    onAddSlides = ::pickSlides,
                                    onRemoveSlide = { vm.removeSlide(it, photoTarget) },
                                    photoTarget = photoTarget,
                                    onPhotoTarget = { photoTarget = it },
                                    onRemoveRelationPhoto = { photoTarget?.let(vm::removeRelationPhoto) },
                                    onShowMomentsPhoto = vm::setMomentsPhoto,
                                    onMomentsPhotoStrength = vm::setMomentsPhotoStrength,
                                    onMomentsHearts = vm::setMomentsHearts,
                                    onRelationCards = vm::setRelationCards,
                                    onExpressive = vm::setExpressive,
                                    onExportBackup = ::saveBackup,
                                    onImportBackup = ::loadBackup,
                                    onOpenLocked = { lockedOpener.launch(arrayOf("*/*")) },
                                    autoBackup = autoBackup?.let { AutoBackupInfo(it.folderName, it.last) },
                                    onShowChangelog = vm::setShowChangelog,
                                    onOpenChangelog = {
                                        val lines = Changelog.linesSince(this@MainActivity, BuildConfig.VERSION_CODE - 1, BuildConfig.VERSION_CODE)
                                        if (lines.isNotEmpty()) {
                                            changelogAuto = false
                                            changelog = lines
                                        }
                                    },
                                    onAutoBackup = { on -> if (on) folderPicker.launch(null) else vm.disableAutoBackup() },
                                    onSavePerson = vm::savePerson,
                                    onDeletePerson = vm::deletePerson,
                                    onSaveRelationship = vm::saveRelationship,
                                    onDeleteRelationship = vm::deleteRelationship,
                                    onWidgetRelationship = vm::setWidgetRelationship,
                                    onDiscreet = vm::setDiscreet,
                                    appLock = lockOn,
                                    onAppLock = ::setAppLock,
                                )
                                else -> HomeScreen(
                                    s,
                                    today,
                                    onOpenSettings = { showSettings = true },
                                    onPageChange = vm::setHomePage,
                                    onAddMoment = { title ->
                                        momentSuggestion = title
                                        momentDay = null
                                        editingMoment = ""
                                    },
                                    onAddMomentOn = { day ->
                                        momentSuggestion = null
                                        momentDay = day.toEpochDay()
                                        editingMoment = ""
                                    },
                                    onOpenMoment = {
                                        momentSuggestion = null
                                        editingMoment = it.id
                                    },
                                    onNewestFirst = vm::setNewestFirst,
                                    onPhotobook = { moments ->
                                        photobookIds = ArrayList(moments.map { it.id })
                                        protecting = LockedFile.Kind.PHOTOBOOK
                                    },
                                    onSelect = vm::setSelected,
                                    onEditTag = { from, to, icon -> vm.editTag(from, to, icon) },
                                    onDeleteTag = { vm.deleteTag(it) },
                                    onSaveRelationship = vm::saveRelationship,
                                    jumpTo = homeJump,
                                    onJumped = { homeJump = null },
                                    sharing = HomeSharing(
                                        card = { st, day -> ShareCard.share(this@MainActivity, st, day, ShareCard.defaultText(this@MainActivity, st, day)) },
                                        live = { st, day, text -> ShareCard.share(this@MainActivity, st, day, text) },
                                        year = { st, review -> ShareCard.shareYear(this@MainActivity, st, review) },
                                    ),
                                )
                            }
                        }
                        protecting?.let { kind ->
                            ProtectDialog(
                                kind = kind,
                                onDismiss = { protecting = null },
                                onConfirm = { password ->
                                    protecting = null
                                    val photobook = kind == LockedFile.Kind.PHOTOBOOK
                                    val name = if (photobook) {
                                        app.sinceus.share.Photobook.fileName(this@MainActivity, today)
                                    } else {
                                        Backup.fileName(today)
                                    }
                                    when {
                                        password == null && photobook -> photobookSaver.launch(name)
                                        password == null -> backupSaver.launch(name)
                                        else -> {
                                            vm.setExportPassword(password)
                                            val locked = LockedFile.fileName(name.substringBeforeLast('.'))
                                            if (photobook) lockedPhotobookSaver.launch(locked) else lockedBackupSaver.launch(locked)
                                        }
                                    }
                                },
                            )
                        }
                        unlockRequest?.let { request ->
                            UnlockDialog(request, onDismiss = vm::cancelUnlock, onUnlock = vm::unlock)
                        }
                        changelog?.let { lines ->
                            val close = {
                                vm.setChangelogSeen(BuildConfig.VERSION_CODE)
                                changelog = null
                            }
                            ChangelogDialog(
                                lines,
                                onClose = close,
                                onNeverAgain = if (changelogAuto) {
                                    {
                                        vm.setShowChangelog(false)
                                        close()
                                    }
                                } else {
                                    null
                                },
                            )
                        }
                    }
                }
                }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_LOCKED, locked)
        outState.putLong(KEY_SAVED_AT, System.currentTimeMillis())
    }

    override fun onStop() {
        super.onStop()
        leftAt = SystemClock.elapsedRealtime()
    }

    override fun onStart() {
        super.onStart()
        // Nach mehr als einer Minute im Hintergrund wieder sperren
        if (lockOn && leftAt != 0L && AppLock.shouldLock(leftAt)) {
            locked = true
            autoPrompted = false
        }
    }

    override fun onResume() {
        super.onResume()
        // Einmal von selbst fragen; wer abbricht, kann über den Knopf erneut entsperren
        if (locked && !autoPrompted) {
            autoPrompted = true
            unlock()
        }
    }

    private fun unlock() {
        if (!AppLock.canLock(this)) {
            // Displaysperre am Handy entfernt: dann kann auch die App nicht mehr gesperrt bleiben
            setAppLock(false)
            return
        }
        if (AppLock.prompt(this) { unlocked() }) return
        // Bis Android 10 oder wenn der Systemdialog nicht geht: Displaysperre des Handys.
        // Geht auch das nicht, lieber entsperren als die App unbenutzbar zu machen.
        val intent = AppLock.credentialIntent(this)
        if (intent == null || runCatching { credential.launch(intent) }.isFailure) unlocked()
    }

    private fun unlocked() {
        locked = false
        waiting?.let {
            waiting = null
            handleIntent(it)
        }
    }

    private fun setAppLock(on: Boolean) {
        if (on && !AppLock.canLock(this)) {
            Toast.makeText(this, getString(R.string.lock_no_screen_lock), Toast.LENGTH_LONG).show()
            return
        }
        AppLock.setEnabled(this, on)
        lockOn = on
        if (!on) unlocked()
        AppLock.hideInRecents(this, on)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    /**
     * Tipp auf die Update-Mitteilung: Update direkt laden und installieren.
     * Geöffnete oder geteilte Abgleich-Datei: mit den eigenen Daten zusammenführen.
     * App-Abkürzung: neuer Moment oder Live-Zähler.
     * Bei gesperrter App passiert das alles erst nach dem Entsperren.
     */
    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        if (locked) {
            waiting = intent
            return
        }
        when (intent.action) {
            // Nur die eigene Mitteilung startet den Download, und nur bei eingeschalteter Update-Suche
            Notifier.ACTION_INSTALL_UPDATE ->
                if (UpdateTap.consume(this, intent) && vm.settings.value?.updateCheck != false) vm.installUpdate()
            Shortcuts.ACTION_ADD_MOMENT -> vm.jump.value = "moment"
            Shortcuts.ACTION_LIVE -> vm.jump.value = "live"
            Intent.ACTION_VIEW -> intent.data?.let(vm::importSync)
            Intent.ACTION_SEND -> IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                ?.let(vm::importSync)
        }
    }

    private companion object {
        const val KEY_LOCKED = "locked"
        const val KEY_SAVED_AT = "saved_at"
    }

    private fun pinWidget() {
        val manager = getSystemService(AppWidgetManager::class.java)
        if (manager.isRequestPinAppWidgetSupported) {
            manager.requestPinAppWidget(ComponentName(this, PhotoWidgetReceiver::class.java), null, null)
        } else {
            Toast.makeText(
                this,
                getString(R.string.widget_manual_hint),
                Toast.LENGTH_LONG,
            ).show()
        }
    }
}
