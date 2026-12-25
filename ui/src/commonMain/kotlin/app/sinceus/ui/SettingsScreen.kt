package app.sinceus.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Slideshow
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.sinceus.data.FunFacts
import app.sinceus.data.LoveSettings
import app.sinceus.data.LIST_FOLD
import app.sinceus.data.MAX_PEOPLE
import app.sinceus.data.MAX_RELATIONSHIPS
import app.sinceus.data.MAX_SLIDES
import app.sinceus.data.Names
import app.sinceus.data.Person
import app.sinceus.data.Places
import app.sinceus.data.REMIND_OPTIONS
import app.sinceus.data.Relationship
import app.sinceus.data.dateOfMillis
import app.sinceus.data.isNewerVersion
import app.sinceus.data.mediumDate
import app.sinceus.data.minusYears
import app.sinceus.data.newId
import app.sinceus.data.now
import app.sinceus.data.ofEpochDay
import app.sinceus.data.toEpochDay
import app.sinceus.ui.res.Res
import app.sinceus.ui.res.about_scope
import app.sinceus.ui.res.about_scope_summary
import app.sinceus.ui.res.add_person
import app.sinceus.ui.res.add_relationship
import app.sinceus.ui.res.add_widget
import app.sinceus.ui.res.adjust_crop
import app.sinceus.ui.res.all_couples
import app.sinceus.ui.res.all_couples_text
import app.sinceus.ui.res.app_lock
import app.sinceus.ui.res.app_lock_off
import app.sinceus.ui.res.app_lock_on
import app.sinceus.ui.res.app_lock_summary
import app.sinceus.ui.res.back
import app.sinceus.ui.res.backup_auto
import app.sinceus.ui.res.backup_auto_folder
import app.sinceus.ui.res.backup_auto_last
import app.sinceus.ui.res.backup_auto_summary
import app.sinceus.ui.res.backup_export
import app.sinceus.ui.res.backup_export_summary
import app.sinceus.ui.res.backup_import
import app.sinceus.ui.res.backup_import_confirm
import app.sinceus.ui.res.backup_import_question
import app.sinceus.ui.res.backup_import_summary
import app.sinceus.ui.res.backup_import_text
import app.sinceus.ui.res.birthday
import app.sinceus.ui.res.birthday_optional
import app.sinceus.ui.res.birthday_remove
import app.sinceus.ui.res.calendar_add_on
import app.sinceus.ui.res.calendar_select_day
import app.sinceus.ui.res.calendar_whole_month
import app.sinceus.ui.res.cancel
import app.sinceus.ui.res.celebrate_show
import app.sinceus.ui.res.celebrate_show_summary
import app.sinceus.ui.res.changelog_setting
import app.sinceus.ui.res.changelog_setting_summary
import app.sinceus.ui.res.close
import app.sinceus.ui.res.colors_search
import app.sinceus.ui.res.colors_title
import app.sinceus.ui.res.design_expressive
import app.sinceus.ui.res.design_expressive_summary
import app.sinceus.ui.res.count_of_max
import app.sinceus.ui.res.credit_after
import app.sinceus.ui.res.credit_before
import app.sinceus.ui.res.credit_brand
import app.sinceus.ui.res.credit_brand_open
import app.sinceus.ui.res.credit_heart
import app.sinceus.ui.res.days_birthday_hint
import app.sinceus.ui.res.delete_all
import app.sinceus.ui.res.delete_all_summary
import app.sinceus.ui.res.discreet
import app.sinceus.ui.res.discreet_off
import app.sinceus.ui.res.discreet_summary
import app.sinceus.ui.res.distance_meeting
import app.sinceus.ui.res.distance_mode
import app.sinceus.ui.res.distance_zone
import app.sinceus.ui.res.edit_person
import app.sinceus.ui.res.facts_show
import app.sinceus.ui.res.facts_show_summary
import app.sinceus.ui.res.font_title
import app.sinceus.ui.res.help_translate
import app.sinceus.ui.res.help_translate_summary
import app.sinceus.ui.res.holiday_christmas
import app.sinceus.ui.res.holiday_halloween
import app.sinceus.ui.res.holiday_new_year
import app.sinceus.ui.res.holiday_valentines
import app.sinceus.ui.res.holidays_text
import app.sinceus.ui.res.holidays_title
import app.sinceus.ui.res.how_made
import app.sinceus.ui.res.how_made_summary
import app.sinceus.ui.res.how_made_text
import app.sinceus.ui.res.imprint
import app.sinceus.ui.res.in_picture
import app.sinceus.ui.res.in_picture_summary
import app.sinceus.ui.res.language
import app.sinceus.ui.res.licenses
import app.sinceus.ui.res.live_show
import app.sinceus.ui.res.live_show_summary
import app.sinceus.ui.res.locked_open
import app.sinceus.ui.res.locked_open_summary
import app.sinceus.ui.res.moments_hearts
import app.sinceus.ui.res.moments_hearts_summary
import app.sinceus.ui.res.moments_photo_bg
import app.sinceus.ui.res.moments_photo_bg_summary
import app.sinceus.ui.res.moments_photo_strength
import app.sinceus.ui.res.moments_show
import app.sinceus.ui.res.moments_show_summary
import app.sinceus.ui.res.name
import app.sinceus.ui.res.not_set
import app.sinceus.ui.res.notify_blocked
import app.sinceus.ui.res.notify_daily_at
import app.sinceus.ui.res.notify_off
import app.sinceus.ui.res.notify_special
import app.sinceus.ui.res.notify_summary
import app.sinceus.ui.res.notify_time
import app.sinceus.ui.res.notify_time_title
import app.sinceus.ui.res.ok
import app.sinceus.ui.res.people_full
import app.sinceus.ui.res.photo_own
import app.sinceus.ui.res.pick_own_photo
import app.sinceus.ui.res.pick_preset
import app.sinceus.ui.res.poly_hint
import app.sinceus.ui.res.privacy
import app.sinceus.ui.res.privacy_full
import app.sinceus.ui.res.privacy_text
import app.sinceus.ui.res.pronouns
import app.sinceus.ui.res.pronouns_hint
import app.sinceus.ui.res.recap_show
import app.sinceus.ui.res.recap_show_summary
import app.sinceus.ui.res.relation_cards
import app.sinceus.ui.res.relation_cards_summary
import app.sinceus.ui.res.relation_photo_all
import app.sinceus.ui.res.relation_photo_pick
import app.sinceus.ui.res.relation_photo_remove
import app.sinceus.ui.res.relation_photo_shared
import app.sinceus.ui.res.relation_photo_shared_summary
import app.sinceus.ui.res.relationship_before
import app.sinceus.ui.res.relationship_before_summary
import app.sinceus.ui.res.relationship_color
import app.sinceus.ui.res.relationship_kind
import app.sinceus.ui.res.relationship_start_title
import app.sinceus.ui.res.relationships_count
import app.sinceus.ui.res.relationships_full
import app.sinceus.ui.res.remind_before
import app.sinceus.ui.res.remind_day
import app.sinceus.ui.res.remind_off
import app.sinceus.ui.res.remind_week
import app.sinceus.ui.res.remove_person
import app.sinceus.ui.res.remove_person_confirm
import app.sinceus.ui.res.report_bug
import app.sinceus.ui.res.report_bug_summary
import app.sinceus.ui.res.report_bug_text
import app.sinceus.ui.res.report_email
import app.sinceus.ui.res.report_github
import app.sinceus.ui.res.reset_backup_summary
import app.sinceus.ui.res.reset_intro
import app.sinceus.ui.res.reset_photo
import app.sinceus.ui.res.reset_summary
import app.sinceus.ui.res.restart_setup
import app.sinceus.ui.res.restart_setup_confirm
import app.sinceus.ui.res.restart_setup_question
import app.sinceus.ui.res.restart_setup_summary
import app.sinceus.ui.res.restart_setup_text
import app.sinceus.ui.res.save
import app.sinceus.ui.res.section_backup
import app.sinceus.ui.res.section_extras
import app.sinceus.ui.res.section_feedback
import app.sinceus.ui.res.section_notifications
import app.sinceus.ui.res.section_people
import app.sinceus.ui.res.section_photo
import app.sinceus.ui.res.section_privacy
import app.sinceus.ui.res.section_relationships
import app.sinceus.ui.res.section_reset
import app.sinceus.ui.res.section_sync
import app.sinceus.ui.res.section_updates
import app.sinceus.ui.res.send_test
import app.sinceus.ui.res.settings
import app.sinceus.ui.res.settings_about
import app.sinceus.ui.res.settings_backup_summary
import app.sinceus.ui.res.settings_couple
import app.sinceus.ui.res.settings_days
import app.sinceus.ui.res.settings_days_summary
import app.sinceus.ui.res.settings_feedback_summary
import app.sinceus.ui.res.settings_group_help
import app.sinceus.ui.res.settings_group_love
import app.sinceus.ui.res.settings_group_privacy
import app.sinceus.ui.res.settings_home
import app.sinceus.ui.res.settings_home_summary
import app.sinceus.ui.res.settings_photo
import app.sinceus.ui.res.settings_search
import app.sinceus.ui.res.settings_search_clear
import app.sinceus.ui.res.settings_search_none
import app.sinceus.ui.res.settings_tips
import app.sinceus.ui.res.settings_tips_summary
import app.sinceus.ui.res.show_all_people
import app.sinceus.ui.res.show_all_relationships
import app.sinceus.ui.res.show_less
import app.sinceus.ui.res.slideshow
import app.sinceus.ui.res.slideshow_add
import app.sinceus.ui.res.slideshow_count
import app.sinceus.ui.res.slideshow_empty
import app.sinceus.ui.res.slideshow_hint
import app.sinceus.ui.res.slideshow_off
import app.sinceus.ui.res.slideshow_remove
import app.sinceus.ui.res.start_time_optional
import app.sinceus.ui.res.suggest_idea
import app.sinceus.ui.res.suggest_idea_summary
import app.sinceus.ui.res.support_project
import app.sinceus.ui.res.support_project_summary
import app.sinceus.ui.res.support_search
import app.sinceus.ui.res.sync_paired
import app.sinceus.ui.res.sync_summary
import app.sinceus.ui.res.tip_calendar_day
import app.sinceus.ui.res.tip_calendar_day_summary
import app.sinceus.ui.res.tip_edit_moment
import app.sinceus.ui.res.tip_edit_moment_summary
import app.sinceus.ui.res.tip_swipe_back
import app.sinceus.ui.res.tip_swipe_back_summary
import app.sinceus.ui.res.together_since_date
import app.sinceus.ui.res.travel_title
import app.sinceus.ui.res.update_auto
import app.sinceus.ui.res.update_auto_summary
import app.sinceus.ui.res.update_available
import app.sinceus.ui.res.update_check_now
import app.sinceus.ui.res.update_downloading
import app.sinceus.ui.res.update_downloading_percent
import app.sinceus.ui.res.update_tap_to_open
import app.sinceus.ui.res.updates_auto_off
import app.sinceus.ui.res.updates_auto_on
import app.sinceus.ui.res.version
import app.sinceus.ui.res.version_value
import app.sinceus.ui.res.website
import app.sinceus.ui.res.whirlybyte_mascot
import app.sinceus.ui.res.whirlybyte_wordmark
import coil3.compose.AsyncImage
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Was nur die jeweilige Plattform kennt; Bereiche mit null oder false fehlen dort */
class SettingsPlatform(
    val versionName: String,
    /** Bezugsquelle, z. B. github, fdroid, play oder ios */
    val source: String,
    /** Fehlermeldung auf GitHub mit ausgefüllter Version und Gerät */
    val bugUrl: String = Links.REPO + "/issues/new?template=bug_report.yml",
    val onMailBug: () -> Unit = {},
    /** Update-Suche (nur GitHub-Version) */
    val updateCheck: Boolean = false,
    /** Hinweis auf Open Collective (nicht in Stores) */
    val supportLink: Boolean = false,
    /** App-Sperre mit Fingerabdruck, Gesicht oder PIN */
    val appLock: Boolean = false,
    /** Automatische Sicherung in einen Ordner */
    val autoBackup: Boolean = false,
    /** Geschützte Fotobücher und Sicherungen öffnen */
    val lockedFiles: Boolean = false,
    /** Widgets auf dem Startbildschirm */
    val widgets: Boolean = false,
    /** Testmitteilung senden */
    val testNotification: Boolean = false,
    /** Fenster mit Neuigkeiten nach Updates (Schalter dafür unter „Über die App“) */
    val changelog: Boolean = true,
    /** Seite für den Abgleich, null = gibt es hier nicht */
    val syncPage: (@Composable () -> Unit)? = null,
    val syncPaired: Boolean = false,
    /** Gewählte App-Sprache und Auswahlfenster, null = Sprache kommt vom System */
    val languageLabel: String? = null,
    val languageDialog: (@Composable (onDismiss: () -> Unit) -> Unit)? = null,
    /** Name der gewählten Schrift und Auswahlseite, null = keine Schriftwahl */
    val fontLabel: String? = null,
    val fontPage: (@Composable (onClose: () -> Unit) -> Unit)? = null,
)

/** Stand der automatischen Sicherung: Ordnername und Zeitpunkt der letzten (0 = noch keine) */
class AutoBackupInfo(val folderName: String, val last: Long)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: LoveSettings,
    notificationsAllowed: Boolean,
    /** Was nur die jeweilige Plattform kennt (Version, Abgleich, Sprache, Schriften ...) */
    platform: SettingsPlatform,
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
    /** Verspieltes Design ein- und ausschalten (Vorschau) */
    onExpressive: (Boolean) -> Unit = {},
    onExportBackup: () -> Unit = {},
    onImportBackup: () -> Unit = {},
    /** Geschütztes Fotobuch (oder geschützte Sicherung) öffnen */
    onOpenLocked: () -> Unit = {},
    /** Automatische Sicherung, null = aus */
    autoBackup: AutoBackupInfo? = null,
    onAutoBackup: (Boolean) -> Unit = {},
    onShowChangelog: (Boolean) -> Unit = {},
    /** Neuigkeiten dieser Version zeigen */
    onOpenChangelog: () -> Unit = {},
    onSavePerson: (Person) -> Unit = {},
    onDeletePerson: (String) -> Unit = {},
    onSaveRelationship: (Relationship) -> Unit = {},
    onDeleteRelationship: (String) -> Unit = {},
    onWidgetRelationship: (String) -> Unit = {},
    onDiscreet: (Boolean) -> Unit = {},
    onColors: (String) -> Unit = {},
    /** App-Sperre mit Fingerabdruck, Gesicht oder PIN */
    appLock: Boolean = false,
    onAppLock: (Boolean) -> Unit = {},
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
    val openWeb = rememberOpenWeb()
    val language = Locale.current.language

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
                personDialog = { person, onDismiss, onSave ->
                    PersonDialog(person = person, isNew = true, canDelete = false, onDismiss = onDismiss, onDelete = {}, onSave = onSave)
                },
            ) {
                onSaveRelationship(it)
                editing = null
            }
        }
        return
    }
    // Die Schriftauswahl ist eine eigene Seite, kein Fenster: so passt die lange Liste auf den ganzen Bildschirm
    val fontPage = platform.fontPage
    if (dialog == "font" && fontPage != null) {
        fontPage { dialog = null }
        return
    }
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())

    Scaffold(
        modifier = Modifier.backPreview(backPreview).nestedScroll(scroll.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text(stringResource(page?.title ?: Res.string.settings)) },
                navigationIcon = {
                    IconButton(onClick = { if (page != null) page = null else onBack() }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(Res.string.back))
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
                        platform,
                        appLock = appLock,
                        query = query,
                        onQuery = { query = it },
                        onDialog = { dialog = it },
                        onOpen = { page = it },
                        onExpressive = onExpressive,
                    )
                    SettingsPage.Couple -> {
                        if (!settings.isPoly) {
                            Text(
                                stringResource(Res.string.poly_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            )
                        }
                        // Lange Listen klappen ein (Issue #180)
                        var allPeople by rememberSaveable { mutableStateOf(false) }
                        var allRelationships by rememberSaveable { mutableStateOf(false) }
                        Section(stringResource(Res.string.section_people)) {
                            val people = if (allPeople) settings.people else settings.people.take(LIST_FOLD)
                            people.forEachIndexed { i, p ->
                                if (i > 0) Divider()
                                ListItem(
                                    headlineContent = { Text(p.name.ifBlank { "?" }) },
                                    supportingContent = listOfNotNull(p.pronouns.ifBlank { null }, p.birthday?.let(::mediumDate))
                                        .joinToString(" · ").ifBlank { null }?.let { { Text(it) } },
                                    leadingContent = { Avatar(p.name) },
                                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                    modifier = Modifier.clickable(role = Role.Button) { dialog = "person:${p.id}" },
                                )
                            }
                            if (settings.people.size > LIST_FOLD) {
                                Divider()
                                ShowAllRow(allPeople, stringResource(Res.string.show_all_people, settings.people.size)) { allPeople = !allPeople }
                            }
                            Divider()
                            AddRow(
                                Icons.Rounded.PersonAdd,
                                stringResource(Res.string.add_person),
                                count = settings.people.size,
                                max = MAX_PEOPLE,
                                full = stringResource(Res.string.people_full, MAX_PEOPLE),
                            ) { dialog = "person:" }
                        }
                        Section(stringResource(Res.string.section_relationships)) {
                            val relationships = if (allRelationships) settings.relationships else settings.relationships.take(LIST_FOLD)
                            relationships.forEachIndexed { i, r ->
                                if (i > 0) Divider()
                                ListItem(
                                    headlineContent = { Text(settings.namesOf(r)) },
                                    supportingContent = {
                                        Text(
                                            listOfNotNull(
                                                r.label.ifBlank { null },
                                                if (r.distance) stringResource(Res.string.distance_mode) else null,
                                                stringResource(r.kind.sinceLong, mediumDate(r.startDate)),
                                                r.earlier?.let { (k, d) -> stringResource(k.beforeLong, mediumDate(d)) },
                                            ).joinToString(" · "),
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    },
                                    leadingContent = { Icon(r.kind.icon, null) },
                                    trailingContent = { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null) },
                                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                    modifier = Modifier.clickable(role = Role.Button) { editing = r.id },
                                )
                            }
                            if (settings.relationships.size > LIST_FOLD) {
                                Divider()
                                ShowAllRow(allRelationships, stringResource(Res.string.show_all_relationships, settings.relationships.size)) {
                                    allRelationships = !allRelationships
                                }
                            }
                            Divider()
                            AddRow(
                                Icons.Rounded.Add,
                                stringResource(Res.string.add_relationship),
                                count = settings.relationships.size,
                                max = MAX_RELATIONSHIPS,
                                full = stringResource(Res.string.relationships_full, MAX_RELATIONSHIPS),
                            ) { editing = "" }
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
                                    headlineContent = { Text(stringResource(Res.string.relation_photo_shared)) },
                                    supportingContent = { Text(stringResource(Res.string.relation_photo_shared_summary)) },
                                    leadingContent = { Icon(Icons.Rounded.Image, null) },
                                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                )
                                Divider()
                                Row(Icons.Rounded.AddPhotoAlternate, stringResource(Res.string.relation_photo_pick), null, onClick = onPickPhoto)
                            } else {
                                Row(Icons.Rounded.AddPhotoAlternate, stringResource(Res.string.pick_own_photo), null, onClick = onPickPhoto)
                                Divider()
                                if (photo.photoPath != null) {
                                    Row(Icons.Rounded.Crop, stringResource(Res.string.adjust_crop), null, onClick = onAdjustPhoto)
                                    Divider()
                                }
                                if (target == null) {
                                    Row(Icons.Rounded.Collections, stringResource(Res.string.pick_preset), null) { dialog = "presets" }
                                    Divider()
                                }
                                Row(
                                    Icons.Rounded.Slideshow,
                                    stringResource(Res.string.slideshow),
                                    if (photo.slides.isEmpty()) {
                                        stringResource(Res.string.slideshow_off)
                                    } else {
                                        pluralStringResource(Res.plurals.slideshow_count, photo.slides.size, photo.slides.size.toString())
                                    },
                                ) { dialog = "slides" }
                                Divider()
                                if (target == null) {
                                    Row(Icons.Rounded.RestartAlt, stringResource(Res.string.reset_photo), null, onClick = onResetPhoto)
                                } else {
                                    Row(Icons.Rounded.RestartAlt, stringResource(Res.string.relation_photo_remove), null, onClick = onRemoveRelationPhoto)
                                }
                            }
                        }
                    }
                    SettingsPage.Privacy -> Section(null) {
                        ListItem(
                            headlineContent = { Text(stringResource(Res.string.discreet)) },
                            supportingContent = { Text(stringResource(Res.string.discreet_summary)) },
                            leadingContent = { Icon(Icons.Rounded.VisibilityOff, null) },
                            trailingContent = { Switch(checked = settings.discreet, onCheckedChange = null) },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier.toggleable(value = settings.discreet, role = Role.Switch, onValueChange = onDiscreet),
                        )
                        if (platform.appLock) {
                            Divider()
                            ListItem(
                                headlineContent = { Text(stringResource(Res.string.app_lock)) },
                                supportingContent = { Text(stringResource(Res.string.app_lock_summary)) },
                                leadingContent = { Icon(Icons.Rounded.Lock, null) },
                                trailingContent = { Switch(checked = appLock, onCheckedChange = null) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                modifier = Modifier.toggleable(value = appLock, role = Role.Switch, onValueChange = onAppLock),
                            )
                        }
                    }
                    SettingsPage.Notifications -> Section(null) {
                        ListItem(
                            headlineContent = { Text(stringResource(Res.string.notify_special)) },
                            supportingContent = {
                                Text(
                                    if (settings.notificationsEnabled && !notificationsAllowed) {
                                        stringResource(Res.string.notify_blocked)
                                    } else {
                                        stringResource(Res.string.notify_summary)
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
                                stringResource(Res.string.notify_time),
                                timeText(LocalTime(settings.notifyHour, settings.notifyMinute)),
                            ) { dialog = "time" }
                            Divider()
                            Row(
                                Icons.Rounded.Alarm,
                                stringResource(Res.string.remind_before),
                                stringResource(remindLabel(settings.remindBefore)),
                            ) { dialog = "remind" }
                            if (platform.testNotification) {
                                Divider()
                                Row(Icons.Rounded.Send, stringResource(Res.string.send_test), null, onClick = onTestNotification)
                            }
                        }
                    }
                    SettingsPage.Home -> Section(null) {
                        ListItem(
                            headlineContent = { Text(stringResource(Res.string.moments_show)) },
                            supportingContent = { Text(stringResource(Res.string.moments_show_summary)) },
                            leadingContent = { Icon(Icons.Rounded.AutoStories, null) },
                            trailingContent = { Switch(checked = settings.showMoments, onCheckedChange = null) },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier.toggleable(value = settings.showMoments, role = Role.Switch, onValueChange = onShowMoments),
                        )
                        Divider()
                        ListItem(
                            headlineContent = { Text(stringResource(Res.string.live_show)) },
                            supportingContent = { Text(stringResource(Res.string.live_show_summary)) },
                            leadingContent = { Icon(Icons.Rounded.Timer, null) },
                            trailingContent = { Switch(checked = settings.showLive, onCheckedChange = null) },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier.toggleable(value = settings.showLive, role = Role.Switch, onValueChange = onShowLive),
                        )
                        if (settings.showMoments) {
                            Divider()
                            ListItem(
                                headlineContent = { Text(stringResource(Res.string.moments_photo_bg)) },
                                supportingContent = { Text(stringResource(Res.string.moments_photo_bg_summary)) },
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
                                        stringResource(Res.string.moments_photo_strength),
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
                                headlineContent = { Text(stringResource(Res.string.moments_hearts)) },
                                supportingContent = { Text(stringResource(Res.string.moments_hearts_summary)) },
                                leadingContent = { Icon(Icons.Rounded.Favorite, null) },
                                trailingContent = { Switch(checked = settings.momentsHearts, onCheckedChange = null) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                modifier = Modifier.toggleable(value = settings.momentsHearts, role = Role.Switch, onValueChange = onMomentsHearts),
                            )
                            if (settings.relationships.size > 1) {
                                Divider()
                                ListItem(
                                    headlineContent = { Text(stringResource(Res.string.relation_cards)) },
                                    supportingContent = { Text(stringResource(Res.string.relation_cards_summary)) },
                                    leadingContent = { Icon(Icons.Rounded.Palette, null) },
                                    trailingContent = { Switch(checked = settings.relationCards, onCheckedChange = null) },
                                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                    modifier = Modifier.toggleable(value = settings.relationCards, role = Role.Switch, onValueChange = onRelationCards),
                                )
                            }
                        }
                        if (platform.widgets) {
                            Divider()
                            Row(Icons.Rounded.Widgets, stringResource(Res.string.add_widget), null, onClick = onAddWidget)
                        }
                    }
                    SettingsPage.Days -> {
                        Section(null) {
                            ListItem(
                                headlineContent = { Text(stringResource(Res.string.facts_show)) },
                                supportingContent = { Text(stringResource(Res.string.facts_show_summary)) },
                                leadingContent = { Icon(Icons.Rounded.Calculate, null) },
                                trailingContent = { Switch(checked = settings.showFacts, onCheckedChange = null) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                modifier = Modifier.toggleable(value = settings.showFacts, role = Role.Switch, onValueChange = onShowFacts),
                            )
                        }
                        // Feiertage direkt auf der Seite statt in einem eigenen Fenster
                        if (settings.showFacts) {
                            Section(stringResource(Res.string.holidays_title)) {
                                Text(
                                    stringResource(Res.string.holidays_text),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
                                )
                                HolidayChecks(settings.hiddenFacts, onHiddenFacts)
                            }
                        }
                        Section(stringResource(Res.string.section_extras)) {
                            ListItem(
                                headlineContent = { Text(stringResource(Res.string.celebrate_show)) },
                                supportingContent = { Text(stringResource(Res.string.celebrate_show_summary)) },
                                leadingContent = { Icon(Icons.Rounded.Celebration, null) },
                                trailingContent = { Switch(checked = settings.celebrate, onCheckedChange = null) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                modifier = Modifier.toggleable(value = settings.celebrate, role = Role.Switch, onValueChange = onCelebrate),
                            )
                            Divider()
                            ListItem(
                                headlineContent = { Text(stringResource(Res.string.recap_show)) },
                                supportingContent = { Text(stringResource(Res.string.recap_show_summary)) },
                                leadingContent = { Icon(Icons.Rounded.History, null) },
                                trailingContent = { Switch(checked = settings.showRecap, onCheckedChange = null) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                modifier = Modifier.toggleable(value = settings.showRecap, role = Role.Switch, onValueChange = onShowRecap),
                            )
                        }
                        Text(
                            stringResource(Res.string.days_birthday_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                    SettingsPage.Sync -> platform.syncPage?.invoke()
                    SettingsPage.Backup -> Section(null) {
                        ListItem(
                            headlineContent = { Text(stringResource(Res.string.backup_export)) },
                            supportingContent = { Text(stringResource(Res.string.backup_export_summary)) },
                            leadingContent = { Icon(Icons.Rounded.Backup, null) },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier.clickable(role = Role.Button, onClick = onExportBackup),
                        )
                        Divider()
                        ListItem(
                            headlineContent = { Text(stringResource(Res.string.backup_import)) },
                            supportingContent = { Text(stringResource(Res.string.backup_import_summary)) },
                            leadingContent = { Icon(Icons.Rounded.Restore, null) },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier.clickable(role = Role.Button) { dialog = "import" },
                        )
                        if (platform.autoBackup) {
                            Divider()
                            ListItem(
                                headlineContent = { Text(stringResource(Res.string.backup_auto)) },
                                supportingContent = {
                                    Text(
                                        when {
                                            autoBackup == null -> stringResource(Res.string.backup_auto_summary)
                                            autoBackup.last > 0 -> stringResource(
                                                Res.string.backup_auto_last,
                                                autoBackup.folderName,
                                                mediumDate(
                                                    dateOfMillis(autoBackup.last),
                                                ),
                                            )
                                            else -> stringResource(Res.string.backup_auto_folder, autoBackup.folderName)
                                        },
                                    )
                                },
                                leadingContent = { Icon(Icons.Rounded.EventRepeat, null) },
                                trailingContent = { Switch(checked = autoBackup != null, onCheckedChange = null) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                modifier = Modifier.toggleable(value = autoBackup != null, role = Role.Switch, onValueChange = onAutoBackup),
                            )
                        }
                        if (platform.lockedFiles) {
                            Divider()
                            ListItem(
                                headlineContent = { Text(stringResource(Res.string.locked_open)) },
                                supportingContent = { Text(stringResource(Res.string.locked_open_summary)) },
                                leadingContent = { Icon(Icons.Rounded.LockOpen, null) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                modifier = Modifier.clickable(role = Role.Button, onClick = onOpenLocked),
                            )
                        }
                    }
                    SettingsPage.Tips -> {
                        Section(null) {
                            ListItem(
                                headlineContent = { Text(stringResource(Res.string.tip_edit_moment)) },
                                supportingContent = { Text(stringResource(Res.string.tip_edit_moment_summary)) },
                                leadingContent = { Icon(Icons.Rounded.Edit, null) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            )
                            Divider()
                            ListItem(
                                headlineContent = { Text(stringResource(Res.string.tip_calendar_day)) },
                                supportingContent = { Text(stringResource(Res.string.tip_calendar_day_summary)) },
                                leadingContent = { Icon(Icons.Rounded.CalendarMonth, null) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            )
                            Divider()
                            ListItem(
                                headlineContent = { Text(stringResource(Res.string.tip_swipe_back)) },
                                supportingContent = { Text(stringResource(Res.string.tip_swipe_back_summary)) },
                                leadingContent = { Icon(Icons.AutoMirrored.Rounded.ArrowBack, null) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            )
                        }
                    }
                    SettingsPage.Updates -> {
                        if (platform.updateCheck) {
                            Section(null) {
                            // Nach einem Update kann noch die alte Meldung gespeichert sein
                            val newVersion = settings.updateVersion
                            if (newVersion != null &&
                                isNewerVersion(newVersion, platform.versionName)
                            ) {
                                ListItem(
                                    headlineContent = {
                                        Text(
                                            stringResource(Res.string.update_available, newVersion),
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    },
                                    supportingContent = {
                                        Text(
                                            when {
                                                updateProgress == null -> stringResource(Res.string.update_tap_to_open)
                                                updateProgress < 0 -> stringResource(Res.string.update_downloading)
                                                else -> stringResource(Res.string.update_downloading_percent, updateProgress)
                                            },
                                        )
                                    },
                                    leadingContent = { Icon(Icons.Rounded.SystemUpdate, null, tint = MaterialTheme.colorScheme.primary) },
                                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                    modifier = Modifier.clickable(enabled = updateProgress == null, role = Role.Button, onClick = onOpenUpdate),
                                )
                                Divider()
                            }
                            ListItem(
                                headlineContent = { Text(stringResource(Res.string.update_auto)) },
                                supportingContent = { Text(stringResource(Res.string.update_auto_summary)) },
                                leadingContent = { Icon(Icons.Rounded.Update, null) },
                                trailingContent = { Switch(checked = settings.updateCheck, onCheckedChange = null) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                modifier = Modifier.toggleable(value = settings.updateCheck, role = Role.Switch, onValueChange = onUpdateCheck),
                            )
                            Divider()
                            Row(Icons.Rounded.Refresh, stringResource(Res.string.update_check_now), null, onClick = onCheckUpdates)
                            }
                        }
                    }
                    SettingsPage.About -> {
                        Section(null) {
                            if (platform.changelog) {
                                ListItem(
                                    headlineContent = { Text(stringResource(Res.string.changelog_setting)) },
                                    supportingContent = { Text(stringResource(Res.string.changelog_setting_summary)) },
                                    leadingContent = { Icon(Icons.Rounded.NewReleases, null) },
                                    trailingContent = { Switch(checked = settings.showChangelog, onCheckedChange = null) },
                                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                    modifier = Modifier.toggleable(value = settings.showChangelog, role = Role.Switch, onValueChange = onShowChangelog),
                                )
                                Divider()
                            }
                            Row(Icons.Rounded.Public, stringResource(Res.string.website), null) { openWeb(Links.page("index", language)) }
                            Divider()
                            Row(Icons.Rounded.Shield, stringResource(Res.string.privacy), null) { dialog = "privacy" }
                            Divider()
                            Row(Icons.Rounded.Gavel, stringResource(Res.string.imprint), null) { openWeb(Links.page("imprint", language)) }
                            Divider()
                            Row(Icons.Rounded.Description, stringResource(Res.string.licenses), null, onClick = onOpenLicenses)
                            Divider()
                            ListItem(
                                headlineContent = { Text(stringResource(Res.string.how_made)) },
                                supportingContent = { Text(stringResource(Res.string.how_made_summary)) },
                                leadingContent = { Icon(Icons.Rounded.Code, null) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                modifier = Modifier.clickable(role = Role.Button) { dialog = "howMade" },
                            )
                            Divider()
                            Row(
                                Icons.Rounded.Info,
                                stringResource(Res.string.version),
                                stringResource(Res.string.version_value, platform.versionName, platform.source),
                                onClick = onOpenChangelog,
                            )
                        }
                    }
                    SettingsPage.Feedback -> {
                        Section(null) {
                            ListItem(
                                headlineContent = { Text(stringResource(Res.string.report_bug)) },
                                supportingContent = { Text(stringResource(Res.string.report_bug_summary)) },
                                leadingContent = { Icon(Icons.Rounded.BugReport, null) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                modifier = Modifier.clickable(role = Role.Button) { dialog = "bug" },
                            )
                            Divider()
                            ListItem(
                                headlineContent = { Text(stringResource(Res.string.suggest_idea)) },
                                supportingContent = { Text(stringResource(Res.string.suggest_idea_summary)) },
                                leadingContent = { Icon(Icons.Rounded.Lightbulb, null) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                modifier = Modifier.clickable(role = Role.Button) { openWeb(Links.IDEA) },
                            )
                            Divider()
                            ListItem(
                                headlineContent = { Text(stringResource(Res.string.help_translate)) },
                                supportingContent = { Text(stringResource(Res.string.help_translate_summary)) },
                                leadingContent = { Icon(Icons.Rounded.Translate, null) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                modifier = Modifier.clickable(role = Role.Button) { openWeb(Links.WEBLATE) },
                            )
                            Divider()
                            ListItem(
                                headlineContent = { Text(stringResource(Res.string.about_scope)) },
                                supportingContent = { Text(stringResource(Res.string.about_scope_summary)) },
                                leadingContent = { Icon(Icons.Rounded.Favorite, null) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                modifier = Modifier.clickable(role = Role.Button) { openWeb(Links.SCOPE) },
                            )
                        }
                    }
                    SettingsPage.Reset -> {
                        Text(
                            stringResource(Res.string.reset_intro),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                        Section(null) {
                            ListItem(
                                headlineContent = { Text(stringResource(Res.string.backup_export)) },
                                supportingContent = { Text(stringResource(Res.string.reset_backup_summary)) },
                                leadingContent = { Icon(Icons.Rounded.Backup, null) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                modifier = Modifier.clickable(role = Role.Button, onClick = onExportBackup),
                            )
                        }
                        Section(null) {
                            ListItem(
                                headlineContent = { Text(stringResource(Res.string.restart_setup)) },
                                supportingContent = { Text(stringResource(Res.string.restart_setup_summary)) },
                                leadingContent = { Icon(Icons.Rounded.AutoAwesome, null) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                modifier = Modifier.clickable(role = Role.Button) { dialog = "restart" },
                            )
                            Divider()
                            ListItem(
                                headlineContent = { Text(stringResource(Res.string.delete_all), color = MaterialTheme.colorScheme.error) },
                                supportingContent = { Text(stringResource(Res.string.delete_all_summary)) },
                                leadingContent = { Icon(Icons.Rounded.DeleteForever, null, tint = MaterialTheme.colorScheme.error) },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                modifier = Modifier.clickable(role = Role.Button) { dialog = "reset" },
                            )
                        }
                    }
                }
                if (page == null) {
                    Spacer(Modifier.height(8.dp))
                    RainbowCard(stringResource(Res.string.all_couples), stringResource(Res.string.all_couples_text))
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
                // Ausblenden lohnt sich erst, wenn das Poly-Bild voll wird (Issue #180)
                pictureOption = settings.people.size > 2,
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
            title = { Text(stringResource(Res.string.remind_before)) },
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
            confirmButton = { TextButton(onClick = { dialog = null }) { Text(stringResource(Res.string.close)) } },
        )
        "time" -> TimeDialog(
            stringResource(Res.string.notify_time_title),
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
            title = { Text(stringResource(Res.string.restart_setup_question)) },
            text = { Text(stringResource(Res.string.restart_setup_text)) },
            confirmButton = {
                TextButton(onClick = {
                    dialog = null
                    onRestartOnboarding()
                }) { Text(stringResource(Res.string.restart_setup_confirm)) }
            },
            dismissButton = { TextButton(onClick = { dialog = null }) { Text(stringResource(Res.string.cancel)) } },
        )
        "language" -> platform.languageDialog?.invoke { dialog = null }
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
            title = { Text(stringResource(Res.string.backup_import_question)) },
            text = { Text(stringResource(Res.string.backup_import_text)) },
            confirmButton = {
                TextButton(onClick = {
                    dialog = null
                    onImportBackup()
                }) { Text(stringResource(Res.string.backup_import_confirm)) }
            },
            dismissButton = { TextButton(onClick = { dialog = null }) { Text(stringResource(Res.string.cancel)) } },
        )
        "bug" -> AlertDialog(
            onDismissRequest = { dialog = null },
            icon = { Icon(Icons.Rounded.BugReport, null) },
            title = { Text(stringResource(Res.string.report_bug)) },
            text = { Text(stringResource(Res.string.report_bug_text)) },
            confirmButton = {
                TextButton(onClick = { dialog = null; openWeb(platform.bugUrl) }) { Text(stringResource(Res.string.report_github)) }
            },
            dismissButton = {
                TextButton(onClick = { dialog = null; platform.onMailBug() }) { Text(stringResource(Res.string.report_email)) }
            },
        )
        "support" -> SupportDialog(onDismiss = { dialog = null })
        "privacy" -> AlertDialog(
            onDismissRequest = { dialog = null },
            icon = { Icon(Icons.Rounded.Shield, null) },
            title = { Text(stringResource(Res.string.privacy)) },
            text = {
                Text(stringResource(Res.string.privacy_text))
            },
            confirmButton = { TextButton(onClick = { dialog = null }) { Text(stringResource(Res.string.ok)) } },
            dismissButton = {
                TextButton(onClick = { openWeb(Links.page("privacy", language)) }) { Text(stringResource(Res.string.privacy_full)) }
            },
        )
        "howMade" -> AlertDialog(
            onDismissRequest = { dialog = null },
            icon = { Icon(Icons.Rounded.Code, null) },
            title = { Text(stringResource(Res.string.how_made)) },
            text = {
                Text(stringResource(Res.string.how_made_text))
            },
            confirmButton = { TextButton(onClick = { dialog = null }) { Text(stringResource(Res.string.ok)) } },
            dismissButton = {
                TextButton(onClick = { dialog = "bug" }) { Text(stringResource(Res.string.report_bug)) }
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
        Text(stringResource(Res.string.credit_before), style = style, color = color)
        Icon(
            Icons.Rounded.Favorite,
            contentDescription = stringResource(Res.string.credit_heart),
            tint = if (LocalPrideMonth.current) Color.White else LocalAccent.current.heart,
            modifier = Modifier
                .padding(horizontal = 4.dp)
                .size(14.dp)
                .then(if (LocalPrideMonth.current) Modifier.rainbow() else Modifier),
        )
        Text(stringResource(Res.string.credit_after), style = style, color = color)
    }
    val openWeb = rememberOpenWeb()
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
                    onClickLabel = stringResource(Res.string.credit_brand_open),
                    role = Role.Button,
                ) { openWeb("https://whirlybyte.dev") }
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(Res.string.credit_brand),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Image(
                painterResource(Res.drawable.whirlybyte_mascot),
                contentDescription = null,
                modifier = Modifier
                    .padding(start = 6.dp, end = 3.dp)
                    .size(24.dp),
            )
            Image(painterResource(Res.drawable.whirlybyte_wordmark), contentDescription = "whirlybyte")
        }
    }
}

/** Bereiche der Einstellungen, auf der Übersicht in Gruppen sortiert (Reihenfolge = Anzeige) */
enum class SettingsPage(
    val title: StringResource,
    val icon: ImageVector,
    val group: StringResource,
) {
    Couple(Res.string.settings_couple, Icons.Rounded.People, Res.string.settings_group_love),
    Notifications(Res.string.section_notifications, Icons.Rounded.NotificationsActive, Res.string.settings_group_love),
    Days(Res.string.settings_days, Icons.Rounded.Celebration, Res.string.settings_group_love),
    Photo(Res.string.settings_photo, Icons.Rounded.Image, Res.string.section_photo),
    Home(Res.string.settings_home, Icons.Rounded.Dashboard, Res.string.section_photo),
    Privacy(Res.string.section_privacy, Icons.Rounded.Lock, Res.string.settings_group_privacy),
    Backup(Res.string.section_backup, Icons.Rounded.Backup, Res.string.settings_group_privacy),
    Sync(Res.string.section_sync, Icons.Rounded.Sync, Res.string.settings_group_privacy),
    Reset(Res.string.section_reset, Icons.Rounded.RestartAlt, Res.string.settings_group_privacy),
    Tips(Res.string.settings_tips, Icons.Rounded.TipsAndUpdates, Res.string.settings_group_help),
    Updates(Res.string.section_updates, Icons.Rounded.SystemUpdate, Res.string.settings_group_help),
    Feedback(Res.string.section_feedback, Icons.Rounded.Forum, Res.string.settings_group_help),
    About(Res.string.settings_about, Icons.Rounded.Info, Res.string.settings_group_help),
    ;

    /** Updates gibt es nur in der GitHub-Version (F-Droid und Play aktualisieren selbst), den Abgleich nur auf Android */
    fun visible(platform: SettingsPlatform): Boolean = when (this) {
        Updates -> platform.updateCheck
        Sync -> platform.syncPage != null
        else -> true
    }
}

/**
 * Ein Eintrag für die Suche: Titel, wohin er führt (Seite oder Fenster auf der Übersicht)
 * und weitere Wörter, unter denen man ihn findet.
 */
private class SearchEntry(
    val title: StringResource,
    val page: SettingsPage? = null,
    val dialog: String? = null,
    val words: List<StringResource> = emptyList(),
)

/** Alles, was die Suche kennt; neue Einstellungen hier mit eintragen */
private val SEARCH = listOf(
    SearchEntry(Res.string.add_person, SettingsPage.Couple, words = listOf(Res.string.name, Res.string.section_people)),
    SearchEntry(Res.string.pronouns, SettingsPage.Couple),
    SearchEntry(Res.string.birthday, SettingsPage.Couple),
    SearchEntry(Res.string.add_relationship, SettingsPage.Couple, words = listOf(Res.string.section_relationships, Res.string.relationship_kind)),
    SearchEntry(Res.string.together_since_date, SettingsPage.Couple, words = listOf(Res.string.start_time_optional)),
    SearchEntry(Res.string.distance_mode, SettingsPage.Couple, words = listOf(Res.string.travel_title, Res.string.distance_zone, Res.string.distance_meeting)),
    SearchEntry(Res.string.relationship_before, SettingsPage.Couple, words = listOf(Res.string.relationship_before_summary)),
    SearchEntry(Res.string.relationship_start_title, SettingsPage.Couple),
    SearchEntry(Res.string.relationship_color, SettingsPage.Couple, words = listOf(Res.string.colors_title)),
    SearchEntry(Res.string.notify_special, SettingsPage.Notifications),
    SearchEntry(Res.string.notify_time, SettingsPage.Notifications),
    SearchEntry(Res.string.remind_before, SettingsPage.Notifications),
    SearchEntry(Res.string.send_test, SettingsPage.Notifications),
    SearchEntry(Res.string.facts_show, SettingsPage.Days, words = listOf(Res.string.facts_show_summary)),
    SearchEntry(
        Res.string.holidays_title,
        SettingsPage.Days,
        words = listOf(Res.string.holiday_valentines, Res.string.holiday_halloween, Res.string.holiday_christmas, Res.string.holiday_new_year),
    ),
    SearchEntry(Res.string.celebrate_show, SettingsPage.Days, words = listOf(Res.string.celebrate_show_summary)),
    SearchEntry(Res.string.recap_show, SettingsPage.Days),
    SearchEntry(Res.string.pick_own_photo, SettingsPage.Photo),
    SearchEntry(Res.string.pick_preset, SettingsPage.Photo),
    SearchEntry(Res.string.slideshow, SettingsPage.Photo),
    SearchEntry(Res.string.adjust_crop, SettingsPage.Photo),
    SearchEntry(Res.string.reset_photo, SettingsPage.Photo),
    SearchEntry(Res.string.font_title, dialog = "font"),
    SearchEntry(Res.string.colors_title, dialog = "colors", words = listOf(Res.string.colors_search)),
    SearchEntry(Res.string.language, dialog = "language"),
    SearchEntry(Res.string.moments_show, SettingsPage.Home),
    SearchEntry(Res.string.moments_photo_bg, SettingsPage.Home),
    SearchEntry(Res.string.moments_hearts, SettingsPage.Home),
    SearchEntry(Res.string.relation_cards, SettingsPage.Home),
    SearchEntry(Res.string.live_show, SettingsPage.Home),
    SearchEntry(Res.string.add_widget, SettingsPage.Home),
    SearchEntry(Res.string.discreet, SettingsPage.Privacy, words = listOf(Res.string.discreet_summary)),
    SearchEntry(Res.string.app_lock, SettingsPage.Privacy, words = listOf(Res.string.app_lock_summary)),
    SearchEntry(Res.string.backup_export, SettingsPage.Backup),
    SearchEntry(Res.string.backup_import, SettingsPage.Backup),
    SearchEntry(Res.string.locked_open, SettingsPage.Backup),
    SearchEntry(Res.string.backup_auto, SettingsPage.Backup),
    SearchEntry(Res.string.section_sync, SettingsPage.Sync),
    SearchEntry(Res.string.restart_setup, SettingsPage.Reset),
    SearchEntry(Res.string.delete_all, SettingsPage.Reset),
    SearchEntry(Res.string.update_auto, SettingsPage.Updates),
    SearchEntry(Res.string.update_check_now, SettingsPage.Updates),
    SearchEntry(Res.string.settings_tips, SettingsPage.Tips, words = listOf(Res.string.calendar_select_day, Res.string.calendar_add_on, Res.string.calendar_whole_month)),
    SearchEntry(Res.string.report_bug, SettingsPage.Feedback),
    SearchEntry(Res.string.suggest_idea, SettingsPage.Feedback),
    SearchEntry(Res.string.help_translate, SettingsPage.Feedback),
    SearchEntry(Res.string.about_scope, SettingsPage.Feedback),
    SearchEntry(Res.string.changelog_setting, SettingsPage.About),
    SearchEntry(Res.string.website, SettingsPage.About),
    SearchEntry(Res.string.privacy, SettingsPage.About),
    SearchEntry(Res.string.imprint, SettingsPage.About),
    SearchEntry(Res.string.licenses, SettingsPage.About),
    SearchEntry(Res.string.how_made, SettingsPage.About),
    SearchEntry(Res.string.version, SettingsPage.About),
    SearchEntry(Res.string.support_project, dialog = "support", words = listOf(Res.string.support_search)),
)

/** Vergleich ohne Groß-/Kleinschreibung und ohne Akzente, damit „uber“ auch „Über“ findet */
private fun fold(text: String): String = Places.fold(text)

/** Startseite der Einstellungen: Suche und ein Eintrag pro Bereich mit kurzer Zusammenfassung */
@Composable
private fun Overview(
    settings: LoveSettings,
    notificationsAllowed: Boolean,
    platform: SettingsPlatform,
    appLock: Boolean,
    query: String,
    onQuery: (String) -> Unit,
    onDialog: (String) -> Unit,
    onOpen: (SettingsPage) -> Unit,
    onExpressive: (Boolean) -> Unit = {},
) {
    OutlinedTextField(
        query,
        onQuery,
        placeholder = { Text(stringResource(Res.string.settings_search)) },
        leadingIcon = { Icon(Icons.Rounded.Search, null) },
        trailingIcon = if (query.isNotEmpty()) {
            {
                IconButton(onClick = { onQuery("") }) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.settings_search_clear))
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
        val names = SEARCH.flatMap { e -> listOf(e.title) + e.words + listOfNotNull(e.page?.title) }.distinct()
            .associateWith { fold(stringResource(it)) }
        val hits = SEARCH.filter { e ->
            (e.page?.visible(platform) ?: true) &&
                when (e.dialog) {
                    "support" -> platform.supportLink
                    "font" -> platform.fontPage != null
                    "language" -> platform.languageDialog != null
                    else -> true
                } &&
                (e.title != Res.string.add_widget || platform.widgets) &&
                (e.title != Res.string.send_test || platform.testNotification) &&
                (e.title != Res.string.changelog_setting || platform.changelog) &&
                (listOf(e.title) + e.words + listOfNotNull(e.page?.title)).any { names.getValue(it).contains(needle) }
        }
        if (hits.isEmpty()) {
            Text(
                stringResource(Res.string.settings_search_none),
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
                                stringResource(e.page?.title ?: if (e.dialog == "support") Res.string.settings_group_help else Res.string.section_photo),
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
                        modifier = Modifier.clickable(role = Role.Button) {
                            if (e.page != null) onOpen(e.page) else e.dialog?.let(onDialog)
                        },
                    )
                }
            }
        }
        return
    }

    val updateReady = platform.updateCheck &&
        settings.updateVersion?.let { isNewerVersion(it, platform.versionName) } == true
    val photo = buildList {
        add(
            if (settings.photoPath != null) {
                stringResource(Res.string.photo_own)
            } else {
                stringResource(Presets.getOrElse(settings.presetIndex) { Presets[0] }.name)
            },
        )
        if (settings.slides.isNotEmpty()) {
            add(pluralStringResource(Res.plurals.slideshow_count, settings.slides.size, settings.slides.size.toString()))
        }
    }.joinToString(", ")
    val shownHolidays = FunFacts.HOLIDAYS.filterNot { it in settings.hiddenFacts }.map { org.jetbrains.compose.resources.stringResource(it.holidayName()) }
    val summaries = mapOf(
        SettingsPage.Couple to if (settings.relationships.size > 1) {
            pluralStringResource(Res.plurals.relationships_count, settings.relationships.size, settings.relationships.size.toString()) +
                ", " + Names.join(settings.people.map { it.name })
        } else {
            listOfNotNull(
                settings.names,
                mediumDate(settings.startDate),
                if (settings.relationship.distance) stringResource(Res.string.distance_mode) else null,
            ).joinToString(", ")
        },
        SettingsPage.Days to if (settings.showFacts) {
            shownHolidays.joinToString(", ").ifBlank { stringResource(Res.string.settings_days_summary) }
        } else {
            stringResource(Res.string.settings_days_summary)
        },
        SettingsPage.Photo to photo,
        SettingsPage.Privacy to if (platform.appLock) {
            listOfNotNull(
                stringResource(if (appLock) Res.string.app_lock_on else Res.string.app_lock_off),
                if (settings.discreet) stringResource(Res.string.discreet) else null,
            ).joinToString(", ")
        } else {
            // Ohne App-Sperre (iPhone) sonst leere Zeile: Stand des diskreten Modus zeigen
            stringResource(if (settings.discreet) Res.string.discreet else Res.string.discreet_off)
        },
        SettingsPage.Notifications to when {
            !settings.notificationsEnabled -> stringResource(Res.string.notify_off)
            !notificationsAllowed -> stringResource(Res.string.notify_blocked)
            else -> stringResource(
                Res.string.notify_daily_at,
                timeText(LocalTime(settings.notifyHour, settings.notifyMinute)),
            )
        },
        SettingsPage.Home to stringResource(Res.string.settings_home_summary),
        SettingsPage.Backup to stringResource(Res.string.settings_backup_summary),
        SettingsPage.Sync to stringResource(if (platform.syncPaired) Res.string.sync_paired else Res.string.sync_summary),
        SettingsPage.Reset to stringResource(Res.string.reset_summary),
        SettingsPage.Updates to if (updateReady) {
            stringResource(Res.string.update_available, settings.updateVersion.orEmpty())
        } else {
            stringResource(if (settings.updateCheck) Res.string.updates_auto_on else Res.string.updates_auto_off)
        },
        SettingsPage.Tips to stringResource(Res.string.settings_tips_summary),
        SettingsPage.Feedback to stringResource(Res.string.settings_feedback_summary),
        SettingsPage.About to stringResource(Res.string.version_value, platform.versionName, platform.source),
    )
    SettingsPage.entries.filter { it.visible(platform) }.groupBy { it.group }.forEach { (group, pages) ->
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
                leadingContent = { ShapedIcon(p.icon, p.ordinal) },
                trailingContent = { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier.clickable(role = Role.Button) { onOpen(p) },
            )
            // Unterstützen direkt unter "Über die App": gut zu finden, aber nicht aufdringlich
            if (p == SettingsPage.About && platform.supportLink) {
                Divider()
                ListItem(
                    headlineContent = { Text(stringResource(Res.string.support_project)) },
                    supportingContent = {
                        Text(
                            stringResource(Res.string.support_project_summary),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    leadingContent = { Icon(Icons.Rounded.VolunteerActivism, null) },
                    trailingContent = { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable(role = Role.Button) { onDialog("support") },
                )
            }
            // Schrift, Farben und Sprache direkt hier, ohne eigene Unterseite
            if (p == SettingsPage.Photo) {
                platform.fontLabel?.let { font ->
                    Divider()
                    ListItem(
                        headlineContent = { Text(stringResource(Res.string.font_title)) },
                        supportingContent = { Text(font, color = MaterialTheme.colorScheme.onSurfaceVariant) },
                        leadingContent = { Icon(Icons.Rounded.TextFields, null) },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = Modifier.clickable(role = Role.Button) { onDialog("font") },
                    )
                }
                Divider()
                ListItem(
                    headlineContent = { Text(stringResource(Res.string.colors_title)) },
                    supportingContent = { Text(colorsLabel(settings.colors), color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    leadingContent = { Icon(Icons.Rounded.Palette, null) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable(role = Role.Button) { onDialog("colors") },
                )
                Divider()
                ListItem(
                    headlineContent = { Text(stringResource(Res.string.design_expressive)) },
                    supportingContent = { Text(stringResource(Res.string.design_expressive_summary), color = MaterialTheme.colorScheme.onSurfaceVariant) },
                    leadingContent = { Icon(Icons.Rounded.AutoAwesome, null) },
                    trailingContent = { Switch(checked = settings.expressive, onCheckedChange = null) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.toggleable(value = settings.expressive, role = Role.Switch, onValueChange = onExpressive),
                )
            }
        }
        val languageLabel = platform.languageLabel
        if (group == Res.string.section_photo && languageLabel != null) {
            Divider()
            ListItem(
                headlineContent = { Text(stringResource(Res.string.language)) },
                supportingContent = { Text(languageLabel, color = MaterialTheme.colorScheme.onSurfaceVariant) },
                leadingContent = { Icon(Icons.Rounded.Language, null) },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                modifier = Modifier.clickable(role = Role.Button) { onDialog("language") },
            )
        }
      }
    }
}

/** „Alle 14 zeigen“ unter einer eingeklappten Liste, nochmal tippen klappt sie wieder ein */
@Composable
private fun ShowAllRow(open: Boolean, title: String, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(if (open) stringResource(Res.string.show_less) else title, color = MaterialTheme.colorScheme.primary) },
        leadingContent = { Icon(if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.clickable(onClick = onClick),
    )
}

/**
 * „Hinzufügen“ mit Zähler („14 von 40“), sobald die Liste lang wird. Ist die Höchstzahl
 * erreicht, steht dort stattdessen ein ruhiger Hinweis, damit der Knopf nicht einfach verschwindet.
 */
@Composable
private fun AddRow(icon: ImageVector, title: String, count: Int, max: Int, full: String, onClick: () -> Unit) {
    if (count >= max) {
        ListItem(
            headlineContent = { Text(full, color = MaterialTheme.colorScheme.onSurfaceVariant) },
            leadingContent = { Icon(Icons.Rounded.Info, null) },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        )
    } else {
        Row(icon, title, if (count >= LIST_FOLD) stringResource(Res.string.count_of_max, count, max) else null, onClick)
    }
}

@Composable
private fun Row(icon: ImageVector, title: String, value: String?, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = value?.let { { Text(it, color = MaterialTheme.colorScheme.primary) } },
        leadingContent = { Icon(icon, null) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.clickable(role = Role.Button, onClick = onClick),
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

/** Name, Pronomen und Geburtstag eines Menschen bearbeiten, bei mehreren Menschen auch, ob er im Poly-Bild steht */
@Composable
internal fun PersonDialog(
    person: Person,
    isNew: Boolean,
    canDelete: Boolean,
    pictureOption: Boolean = false,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
    onSave: (Person) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(person.name) }
    var pronouns by rememberSaveable { mutableStateOf(person.pronouns) }
    var birthday by rememberSaveable { mutableStateOf(person.birthday?.toEpochDay()) }
    var inPicture by rememberSaveable { mutableStateOf(person.inPicture) }
    var pickBirthday by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val caps = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (isNew) Res.string.add_person else Res.string.edit_person)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    name, { name = it },
                    label = { Text(stringResource(Res.string.name)) },
                    singleLine = true,
                    keyboardOptions = caps,
                )
                OutlinedTextField(
                    pronouns, { pronouns = it },
                    label = { Text(stringResource(Res.string.pronouns)) },
                    placeholder = { Text(stringResource(Res.string.pronouns_hint)) },
                    singleLine = true,
                )
                // Geburtstag ist freiwillig (auch in der Einrichtung überspringbar)
                ListItem(
                    headlineContent = { Text(stringResource(Res.string.birthday_optional)) },
                    supportingContent = {
                        Text(
                            birthday?.let { mediumDate(LocalDate.ofEpochDay(it)) } ?: stringResource(Res.string.not_set),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    },
                    leadingContent = { Icon(Icons.Rounded.CardGiftcard, null) },
                    trailingContent = birthday?.let {
                        {
                            IconButton(onClick = { birthday = null }) {
                                Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.birthday_remove))
                            }
                        }
                    },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable(role = Role.Button) { pickBirthday = true },
                )
                if (pictureOption) {
                    ListItem(
                        headlineContent = { Text(stringResource(Res.string.in_picture)) },
                        supportingContent = { Text(stringResource(Res.string.in_picture_summary)) },
                        leadingContent = { Icon(Icons.Rounded.Hub, null) },
                        trailingContent = { Switch(checked = inPicture, onCheckedChange = null) },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = Modifier.toggleable(inPicture, role = Role.Switch) { inPicture = it },
                    )
                }
                if (canDelete) {
                    TextButton(
                        onClick = { if (confirmDelete) onDelete() else confirmDelete = true },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) {
                        Text(stringResource(if (confirmDelete) Res.string.remove_person_confirm else Res.string.remove_person))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(person.copy(name = name, pronouns = pronouns, birthday = birthday?.let { LocalDate.ofEpochDay(it) }, inPicture = inPicture)) },
                enabled = name.isNotBlank(),
            ) { Text(stringResource(Res.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
    if (pickBirthday) {
        DateDialog(
            birthday?.let { LocalDate.ofEpochDay(it) } ?: LocalDate.now().minusYears(25),
            onDismiss = { pickBirthday = false },
            title = Res.string.birthday,
        ) {
            birthday = it.toEpochDay()
            pickBirthday = false
        }
    }
}

/** Weitere Fotos für die Diashow im Titelbild: ansehen, hinzufügen, entfernen */
@Composable
private fun SlidesDialog(slides: List<String>, onAdd: () -> Unit, onRemove: (String) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Slideshow, null) },
        title = { Text(stringResource(Res.string.slideshow)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(if (slides.isEmpty()) Res.string.slideshow_empty else Res.string.slideshow_hint))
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
                                    model = path,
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
                                        contentDescription = stringResource(Res.string.slideshow_remove),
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
            TextButton(onClick = onAdd, enabled = slides.size < MAX_SLIDES) { Text(stringResource(Res.string.slideshow_add)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.close)) } },
    )
}

/** Text für die Vorab-Erinnerung: aus, 1 Tag oder 1 Woche vorher */
private fun remindLabel(days: Int): StringResource = when (days) {
    1 -> Res.string.remind_day
    7 -> Res.string.remind_week
    else -> Res.string.remind_off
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
            label = { Text(stringResource(Res.string.relation_photo_all)) },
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
