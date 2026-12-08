package app.sinceus.data

import app.sinceus.BuildConfig
import android.content.Context
import android.net.Uri
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

private val Context.dataStore by preferencesDataStore(name = "love")

/** Mögliche Vorab-Erinnerungen in Tagen, 0 = aus */
val REMIND_OPTIONS = listOf(0, 1, 7)

/** Die meisten Paarfotos haben die Gesichter im oberen Bilddrittel */
const val DEFAULT_FOCUS_Y = -0.6f

data class LoveSettings(
    /** Alle Menschen, mindestens zwei */
    val people: List<Person> = listOf(Person(PeopleCodec.FIRST_ID, ""), Person(PeopleCodec.SECOND_ID, "")),
    /** Alle Beziehungen, mindestens eine. Bei einem Paar gibt es genau eine. */
    val relationships: List<Relationship> = listOf(
        Relationship(PeopleCodec.MAIN_ID, people.map { it.id }, LocalDate.now()),
    ),
    /** Auf der Startseite gezeigte Beziehung, [ALL_RELATIONSHIPS] = alle zusammen */
    val selected: String = relationships.first().id,
    /** Beziehung für die Widgets, leer = die erste */
    val widgetRelationship: String = "",
    /** Diskreter Modus: Widgets und Mitteilungen zeigen nur Anfangsbuchstaben */
    val discreet: Boolean = false,
    /** Pfad zum eigenen Foto im App-Speicher, null = Standardmotiv */
    val photoPath: String? = null,
    val presetIndex: Int = 0,
    val notificationsEnabled: Boolean = true,
    val notifyHour: Int = 9,
    val notifyMinute: Int = 0,
    /** Zusätzlich so viele Tage vorher erinnern (1 oder 7), 0 = nur am Tag selbst */
    val remindBefore: Int = 0,
    /** Gewählte Schrift (ID aus AppFonts), "" = Standardschrift der App */
    val font: String = "",
    /** Farbthema (ID aus AppColorThemes), "" = Wein, "system" = Farben vom Hintergrundbild */
    val colors: String = "",
    /** Bildausschnitt: Fokuspunkt (-1..1) und Zoom (1..4) */
    val focusX: Float = 0f,
    val focusY: Float = DEFAULT_FOCUS_Y,
    val zoom: Float = 1f,
    val onboardingDone: Boolean = false,
    /** 0 = Übersicht, 1 = Live-Zähler */
    val homePage: Int = 0,
    /** Nur GitHub-Variante: automatisch nach neuen Versionen suchen */
    val updateCheck: Boolean = true,
    /** Neuere Version auf GitHub, falls gefunden */
    val updateVersion: String? = null,
    val updateUrl: String? = null,
    /** Direkter Download der neuen APK, falls das Release eine enthält */
    val updateApkUrl: String? = null,
    /** Wichtige Momente der Beziehung, sortiert nach Datum */
    val moments: List<Moment> = emptyList(),
    /** Bereich „Momente“ anzeigen (lässt sich ausblenden, die Daten bleiben erhalten) */
    val showMoments: Boolean = true,
    /** Live-Zähler anzeigen (lässt sich ausblenden) */
    val showLive: Boolean = true,
    /** Lustige Zahlen auf der Übersicht (z. B. Wochenenden und Vollmonde zusammen) */
    val showFacts: Boolean = true,
    /** Ausgeblendete Feiertage bei den lustigen Zahlen (aus [FunFacts.HOLIDAYS]) */
    val hiddenFacts: Set<FunFacts.Kind> = emptySet(),
    /** Kleine Konfetti-Feier an Jahrestagen und runden Tagen */
    val celebrate: Boolean = true,
    /** Jahresrückblick rund um den Jahrestag und frühere Jahre bei den Momenten */
    val showRecap: Boolean = true,
    /** Weitere Fotos für die Diashow im Titelbild (Pfade im App-Speicher, files/slides/) */
    val slides: List<String> = emptyList(),
    /** Version (versionCode), deren Neuigkeiten schon gezeigt wurden, 0 = unbekannt */
    val changelogSeen: Int = 0,
    /** Nach einem Update zeigen, was neu ist */
    val showChangelog: Boolean = true,
    /** Momente-Zeitleiste mit den neuesten oben */
    val newestFirst: Boolean = false,
    /** Symbole der Schlagwörter, Schlüssel ist [MomentTags.key], Wert siehe [TagIcons] (Issue #121) */
    val tagIcons: Map<String, String> = emptyMap(),
    /** Eigene Titelfotos mit Diashow je Beziehung (Issue #124), Schlüssel ist die ID der Beziehung */
    val relationPhotos: Map<String, RelationPhoto> = emptyMap(),
    /** Momente-Tab: das Titelfoto verschwommen als Hintergrund (Issue #122) */
    val momentsPhoto: Boolean = false,
    /** Wie deutlich das Foto im Momente-Tab zu sehen ist, 0.1 bis 0.6 */
    val momentsPhotoStrength: Float = 0.3f,
    /** Momente-Tab: schwebende Herzen wie im Live-Zähler */
    val momentsHearts: Boolean = false,
    /** Bei „Alle“ die Momente-Karten leicht in der Farbe ihrer Beziehung einfärben */
    val relationCards: Boolean = false,
) {
    /** Die gerade gezeigte Beziehung (bei „alle“ die erste) */
    val relationship: Relationship
        get() = relationships.firstOrNull { it.id == selected } ?: relationships.first()

    /** true, wenn die Startseite alle Beziehungen zusammen zeigt */
    val showAll: Boolean get() = selected == ALL_RELATIONSHIPS && relationships.size > 1

    /** Mehr als zwei Menschen oder mehrere Beziehungen */
    val isPoly: Boolean get() = people.size > 2 || relationships.size > 1

    fun person(id: String): Person? = people.firstOrNull { it.id == id }

    fun members(r: Relationship = relationship): List<Person> = r.members.mapNotNull(::person)

    fun memberNames(r: Relationship = relationship): List<String> = members(r).map { it.name }

    fun namesOf(r: Relationship): String = Names.join(memberNames(r))

    /** Namen für Widgets und Mitteilungen, im diskreten Modus nur Anfangsbuchstaben */
    fun shownNames(r: Relationship = relationship): List<String> =
        memberNames(r).map { if (discreet) Names.initial(it) else it }

    val names: String get() = namesOf(relationship)
    val name1: String get() = memberNames().getOrElse(0) { "" }
    val name2: String get() = memberNames().getOrElse(1) { "" }
    val startDate: LocalDate get() = relationship.startDate
    val startTime: LocalTime? get() = relationship.startTime
    val startDateTime: LocalDateTime get() = relationship.startDateTime

    /** Beziehung der Widgets */
    val widget: Relationship get() = relationships.firstOrNull { it.id == widgetRelationship } ?: relationships.first()

    /**
     * Fotoeinstellungen für [target] (ID einer Beziehung, null = das Foto für alle) als einfache
     * Einstellungen: [photoPath], Ausschnitt und [slides] sind dann die von [target]. Hat die Beziehung
     * kein eigenes Foto, gilt das für alle. Für Einstellungen und Foto-Editor.
     */
    fun photoFor(target: String?): LoveSettings {
        val own = target?.let { relationPhotos[it] }
        val base = if (own == null) {
            this
        } else {
            copy(photoPath = own.path, focusX = own.focusX, focusY = own.focusY, zoom = own.zoom, slides = own.slides)
        }
        return base.copy(relationPhotos = emptyMap())
    }

    /**
     * Was Startseite und Live zeigen (Issue #124): bei einer Beziehung ihr eigenes Foto mit Diashow
     * (sonst das für alle), bei „Alle“ das Foto für alle und dazu die Fotos aller Beziehungen in der Diashow.
     */
    fun shownPhotos(): LoveSettings = when {
        relationPhotos.isEmpty() -> this
        showAll -> copy(
            slides = (slides + relationships.flatMap { r -> relationPhotos[r.id]?.let { listOf(it.path) + it.slides }.orEmpty() })
                .distinct()
                .filterNot { it == photoPath },
            relationPhotos = emptyMap(),
        )
        else -> photoFor(relationship.id)
    }

    /** Dieselben Daten mit der Beziehung der Widgets als gezeigter Beziehung */
    fun forWidget(): LoveSettings = copy(selected = widget.id)

    /** Momente einer Beziehung: ihre eigenen und die für alle */
    fun momentsOf(r: Relationship): List<Moment> =
        moments.filter { it.relationshipId == null || it.relationshipId == r.id || relationships.none { x -> x.id == it.relationshipId } }

    /** Momente der gezeigten Beziehung, bei „alle“ sämtliche */
    val visibleMoments: List<Moment> get() = if (showAll) moments else momentsOf(relationship)

    companion object {
        /** Ein Paar mit einer Beziehung, z. B. für Tests und Vorschauen */
        fun couple(name1: String, name2: String, startDate: LocalDate, startTime: LocalTime? = null) = LoveSettings(
            people = listOf(Person(PeopleCodec.FIRST_ID, name1), Person(PeopleCodec.SECOND_ID, name2)),
            relationships = listOf(
                Relationship(
                    PeopleCodec.MAIN_ID,
                    listOf(PeopleCodec.FIRST_ID, PeopleCodec.SECOND_ID),
                    startDate,
                    startTime,
                ),
            ),
        )
    }
}

/** Eigenes Titelfoto einer Beziehung mit Ausschnitt und eigener Diashow (Issue #124) */
data class RelationPhoto(
    val path: String,
    val focusX: Float = 0f,
    val focusY: Float = DEFAULT_FOCUS_Y,
    val zoom: Float = 1f,
    val slides: List<String> = emptyList(),
)

/** Speichert die eigenen Fotos der Beziehungen als JSON; [file] wandelt Pfade beim Lesen um (null = weglassen) */
object RelationPhotoCodec {
    fun encode(map: Map<String, RelationPhoto>, name: (String) -> String = { it }): String = JSONObject().apply {
        map.forEach { (id, r) ->
            put(
                id,
                JSONObject()
                    .put("path", name(r.path))
                    .put("focusX", r.focusX.toDouble())
                    .put("focusY", r.focusY.toDouble())
                    .put("zoom", r.zoom.toDouble())
                    .put("slides", org.json.JSONArray().apply { r.slides.forEach { put(name(it)) } }),
            )
        }
    }.toString()

    fun decode(text: String?, file: (String) -> String?): Map<String, RelationPhoto> {
        val o = text?.let { runCatching { JSONObject(it) }.getOrNull() } ?: return emptyMap()
        return o.keys().asSequence().mapNotNull { id ->
            val r = o.optJSONObject(id) ?: return@mapNotNull null
            val path = r.optString("path").takeIf { it.isNotBlank() }?.let(file) ?: return@mapNotNull null
            val slides = r.optJSONArray("slides")
            id to RelationPhoto(
                path = path,
                focusX = r.optDouble("focusX", 0.0).toFloat().coerceIn(-1f, 1f),
                focusY = r.optDouble("focusY", DEFAULT_FOCUS_Y.toDouble()).toFloat().coerceIn(-1f, 1f),
                zoom = r.optDouble("zoom", 1.0).toFloat().coerceIn(1f, 4f),
                slides = (0 until (slides?.length() ?: 0))
                    .mapNotNull { i -> slides?.optString(i)?.takeIf { it.isNotBlank() }?.let(file) }
                    .distinct()
                    .take(MAX_SLIDES),
            )
        }.toMap()
    }
}

private object Keys {
    val name1 = stringPreferencesKey("name1")
    val name2 = stringPreferencesKey("name2")
    val start = longPreferencesKey("start_epoch_day")
    val startTime = intPreferencesKey("start_second_of_day")
    val photo = stringPreferencesKey("photo_path")
    val preset = intPreferencesKey("preset")
    val notify = booleanPreferencesKey("notify")
    val notifyHour = intPreferencesKey("notify_hour")
    val notifyMinute = intPreferencesKey("notify_minute")
    val remindBefore = intPreferencesKey("remind_before")
    val font = stringPreferencesKey("font")
    val colors = stringPreferencesKey("colors")
    val changelogSeen = intPreferencesKey("changelog_seen")
    val showChangelog = booleanPreferencesKey("show_changelog")
    val newestFirst = booleanPreferencesKey("moments_newest_first")
    val tagIcons = stringPreferencesKey("tag_icons")
    val relationPhotos = stringPreferencesKey("relation_photos")
    val momentsPhoto = booleanPreferencesKey("moments_photo")
    val momentsPhotoStrength = floatPreferencesKey("moments_photo_strength")
    val momentsHearts = booleanPreferencesKey("moments_hearts")
    val relationCards = booleanPreferencesKey("relation_cards")
    val lastNotified = longPreferencesKey("last_notified_epoch_day")
    val focusX = floatPreferencesKey("focus_x")
    val focusY = floatPreferencesKey("focus_y")
    val zoom = floatPreferencesKey("zoom")
    val onboardingDone = booleanPreferencesKey("onboarding_done")
    val homePage = intPreferencesKey("home_page")
    val updateCheck = booleanPreferencesKey("update_check")
    val lastUpdateCheck = longPreferencesKey("last_update_check")
    val updateVersion = stringPreferencesKey("update_version")
    val updateUrl = stringPreferencesKey("update_url")
    val updateApkUrl = stringPreferencesKey("update_apk_url")
    val updateNotified = stringPreferencesKey("update_notified")
    val moments = stringPreferencesKey("moments")
    val showMoments = booleanPreferencesKey("show_moments")
    val showLive = booleanPreferencesKey("show_live")
    val showFacts = booleanPreferencesKey("show_facts")
    val hiddenFacts = stringSetPreferencesKey("hidden_facts")
    val celebrate = booleanPreferencesKey("celebrate")
    val showRecap = booleanPreferencesKey("show_year_recap")
    val slides = stringPreferencesKey("slides")
    val people = stringPreferencesKey("people")
    val relationships = stringPreferencesKey("relationships")
    val selected = stringPreferencesKey("selected_relationship")
    val widgetRelationship = stringPreferencesKey("widget_relationship")
    val discreet = booleanPreferencesKey("discreet")
    val deleted = stringPreferencesKey("deleted_moments")
}

/**
 * Menschen und Beziehungen aus den gespeicherten Daten. Ältere Versionen kannten nur zwei Namen
 * und ein Datum, daraus wird hier ein Paar mit einer Beziehung.
 */
private fun Preferences.model(): Pair<List<Person>, List<Relationship>> {
    val start = this[Keys.start]?.let { LocalDate.ofEpochDay(it) } ?: LocalDate.now()
    val people = PeopleCodec.decodePeople(this[Keys.people]) ?: listOf(
        Person(PeopleCodec.FIRST_ID, this[Keys.name1].orEmpty()),
        Person(PeopleCodec.SECOND_ID, this[Keys.name2].orEmpty()),
    )
    val relationships = PeopleCodec.decodeRelationships(this[Keys.relationships]) ?: listOf(
        Relationship(
            PeopleCodec.MAIN_ID,
            listOf(PeopleCodec.FIRST_ID, PeopleCodec.SECOND_ID),
            start,
            this[Keys.startTime]?.let { LocalTime.ofSecondOfDay(it.toLong()) },
        ),
    )
    return PeopleCodec.sanitize(people, relationships, start)
}

/**
 * Schreibt Menschen und Beziehungen. Mit [stamp] bekommen geänderte Angaben einen neuen Zeitstempel
 * für den Abgleich; beim Übernehmen von Abgleich oder Sicherung bleiben die mitgebrachten Zeitstempel.
 */
private fun MutablePreferences.writeModel(people: List<Person>, relationships: List<Relationship>, stamp: Boolean = true) {
    val (cleanPeople, cleanRelationships) = PeopleCodec.sanitize(people, relationships, LocalDate.now())
    val (p, r) = if (stamp) {
        val (oldPeople, oldRelationships) = model()
        PeopleCodec.stamp(oldPeople, oldRelationships, cleanPeople, cleanRelationships, System.currentTimeMillis())
    } else {
        cleanPeople to cleanRelationships
    }
    this[Keys.people] = PeopleCodec.encodePeople(p)
    this[Keys.relationships] = PeopleCodec.encodeRelationships(r)
    // Die alten Einträge stehen jetzt in den neuen
    remove(Keys.name1)
    remove(Keys.name2)
    remove(Keys.start)
    remove(Keys.startTime)
}

/** Höchstzahl weiterer Fotos in der Diashow */
const val MAX_SLIDES = 20

class LoveRepository(private val context: Context) {

    /** Liest im Hintergrund: Momente-JSON entpacken und Fotos prüfen soll den Bildschirm nie bremsen */
    val settings: Flow<LoveSettings> = context.dataStore.data.map { it.toSettings() }.flowOn(Dispatchers.IO)

    suspend fun current(): LoveSettings = settings.first()

    private fun Preferences.toSettings(): LoveSettings {
        val d = LoveSettings()
        val (people, relationships) = model()
        return LoveSettings(
            people = people,
            relationships = relationships,
            selected = this[Keys.selected]
                ?.takeIf { id -> id == ALL_RELATIONSHIPS || relationships.any { it.id == id } }
                ?: relationships.first().id,
            widgetRelationship = this[Keys.widgetRelationship].orEmpty(),
            discreet = this[Keys.discreet] ?: false,
            photoPath = this[Keys.photo]?.takeIf { File(it).exists() },
            presetIndex = this[Keys.preset] ?: d.presetIndex,
            notificationsEnabled = this[Keys.notify] ?: d.notificationsEnabled,
            notifyHour = this[Keys.notifyHour] ?: d.notifyHour,
            notifyMinute = this[Keys.notifyMinute] ?: d.notifyMinute,
            remindBefore = this[Keys.remindBefore] ?: d.remindBefore,
            font = this[Keys.font] ?: d.font,
            colors = this[Keys.colors] ?: d.colors,
            focusX = this[Keys.focusX] ?: d.focusX,
            focusY = this[Keys.focusY] ?: d.focusY,
            zoom = this[Keys.zoom] ?: d.zoom,
            onboardingDone = this[Keys.onboardingDone] ?: d.onboardingDone,
            homePage = this[Keys.homePage] ?: d.homePage,
            updateCheck = this[Keys.updateCheck] ?: d.updateCheck,
            updateVersion = this[Keys.updateVersion],
            updateUrl = this[Keys.updateUrl],
            updateApkUrl = this[Keys.updateApkUrl],
            moments = MomentCodec.decode(this[Keys.moments]).sortedBy { it.date },
            showMoments = this[Keys.showMoments] ?: d.showMoments,
            showLive = this[Keys.showLive] ?: d.showLive,
            showFacts = this[Keys.showFacts] ?: d.showFacts,
            hiddenFacts = this[Keys.hiddenFacts]?.let(FunFacts::holidaysOf) ?: d.hiddenFacts,
            celebrate = this[Keys.celebrate] ?: d.celebrate,
            showRecap = this[Keys.showRecap] ?: d.showRecap,
            slides = PathListCodec.decode(this[Keys.slides]).filter { File(it).exists() },
            changelogSeen = this[Keys.changelogSeen] ?: d.changelogSeen,
            showChangelog = this[Keys.showChangelog] ?: d.showChangelog,
            newestFirst = this[Keys.newestFirst] ?: d.newestFirst,
            tagIcons = TagIcons.decode(this[Keys.tagIcons]),
            relationPhotos = RelationPhotoCodec.decode(this[Keys.relationPhotos]) { p -> p.takeIf { File(it).exists() } },
            momentsPhoto = this[Keys.momentsPhoto] ?: d.momentsPhoto,
            momentsPhotoStrength = this[Keys.momentsPhotoStrength] ?: d.momentsPhotoStrength,
            momentsHearts = this[Keys.momentsHearts] ?: d.momentsHearts,
            relationCards = this[Keys.relationCards] ?: d.relationCards,
        )
    }

    /**
     * Namen aus der Einrichtung: bestehende Menschen behalten ihre ID (und Pronomen), weitere kommen
     * dazu, überzählige fallen weg. Gibt es nur eine Beziehung, gehören alle Genannten dazu.
     */
    suspend fun setNames(names: List<String>) = context.dataStore.edit { prefs ->
        val (people, relationships) = prefs.model()
        val cleaned = names.map { it.trim().take(PeopleCodec.MAX_NAME) }.filter { it.isNotEmpty() }.take(MAX_PEOPLE)
        val updated = cleaned.mapIndexed { i, name ->
            people.getOrNull(i)?.copy(name = name) ?: Person(newId(), name)
        }
        val rels = if (relationships.size == 1) {
            listOf(relationships[0].copy(members = updated.map { it.id }))
        } else {
            relationships
        }
        prefs.writeModel(updated, rels)
    }

    /** Startdatum der ersten Beziehung (aus der Einrichtung) */
    suspend fun setStartDate(date: LocalDate) = context.dataStore.edit { prefs ->
        val (people, relationships) = prefs.model()
        prefs.writeModel(people, listOf(relationships[0].copy(startDate = date)) + relationships.drop(1))
    }

    /** Uhrzeit der ersten Beziehung (aus der Einrichtung) */
    suspend fun setStartTime(time: LocalTime?) = context.dataStore.edit { prefs ->
        val (people, relationships) = prefs.model()
        prefs.writeModel(people, listOf(relationships[0].copy(startTime = time)) + relationships.drop(1))
    }

    /** Neuer oder geänderter Mensch */
    suspend fun savePerson(person: Person) = context.dataStore.edit { prefs ->
        val (people, relationships) = prefs.model()
        val clean = person.copy(
            name = person.name.trim().take(PeopleCodec.MAX_NAME),
            pronouns = person.pronouns.trim().take(PeopleCodec.MAX_NAME),
        )
        val list = if (people.any { it.id == clean.id }) {
            people.map { if (it.id == clean.id) clean else it }
        } else {
            people + clean
        }
        prefs.writeModel(list, relationships)
    }

    /** Entfernt einen Menschen; Beziehungen mit weniger als zwei Menschen fallen dabei weg. */
    suspend fun deletePerson(id: String) = context.dataStore.edit { prefs ->
        val (people, relationships) = prefs.model()
        if (people.size <= 2) return@edit
        prefs.writeModel(people.filterNot { it.id == id }, relationships)
    }

    /** Neue oder geänderte Beziehung */
    suspend fun saveRelationship(relationship: Relationship) = context.dataStore.edit { prefs ->
        val (people, relationships) = prefs.model()
        val clean = relationship.copy(
            label = relationship.label.trim().take(PeopleCodec.MAX_NAME),
            startTitle = relationship.startTitle.trim().take(PeopleCodec.MAX_TITLE),
        )
        val list = if (relationships.any { it.id == clean.id }) {
            relationships.map { if (it.id == clean.id) clean else it }
        } else {
            relationships + clean
        }
        prefs.writeModel(people, list)
    }

    /** Entfernt eine Beziehung (nie die letzte); ihre Momente gelten danach für alle. */
    suspend fun deleteRelationship(id: String) {
        if (current().relationships.size <= 1) return
        // Eigenes Foto und Diashow der Beziehung gehen mit (Issue #124)
        removeRelationPhoto(id)
        deleteRelationshipData(id)
    }

    private suspend fun deleteRelationshipData(id: String) = context.dataStore.edit { prefs ->
        val (people, relationships) = prefs.model()
        if (relationships.size <= 1) return@edit
        prefs.writeModel(people, relationships.filterNot { it.id == id })
        prefs[Keys.moments] = MomentCodec.encode(
            MomentCodec.decode(prefs[Keys.moments]).map { if (it.relationshipId == id) it.copy(relationshipId = null) else it },
        )
        if (prefs[Keys.selected] == id) prefs.remove(Keys.selected)
        if (prefs[Keys.widgetRelationship] == id) prefs.remove(Keys.widgetRelationship)
    }

    suspend fun setSelected(id: String) = context.dataStore.edit { it[Keys.selected] = id }

    suspend fun setWidgetRelationship(id: String) = context.dataStore.edit { it[Keys.widgetRelationship] = id }

    suspend fun setDiscreet(on: Boolean) = context.dataStore.edit { it[Keys.discreet] = on }

    /**
     * Speichert einen neuen oder geänderten Moment. [photos] ist die gewünschte Fotoreihenfolge:
     * Pfade bisheriger Fotos bleiben, neu gewählte Fotos kommen als content-Uri und werden
     * verkleinert in den App-Speicher kopiert. Weggelassene Fotos werden gelöscht.
     */
    suspend fun saveMoment(moment: Moment, photos: List<String>) {
        val old = current().moments.firstOrNull { it.id == moment.id }
        val oldPhotos = old?.photos.orEmpty()
        val stamp = System.currentTimeMillis()
        // Ausschnitte hängen am Eintrag aus dem Editor (Pfad oder content-Uri) und wandern mit
        val placed = withContext(Dispatchers.IO) {
            photos.distinct().mapIndexedNotNull { i, item ->
                if (item in oldPhotos) return@mapIndexedNotNull item to item
                val uri = Uri.parse(item).takeIf { it.scheme == "content" } ?: return@mapIndexedNotNull null
                val file = File(momentDir(), "${moment.id}_${stamp}_$i.jpg")
                if (PhotoShrink.copy(context, uri, file)) item to file.absolutePath else null
            }
        }
        val kept = placed.map { it.second }
        val saved = moment.copy(
            photos = kept,
            frames = placed.mapNotNull { (item, path) ->
                moment.frames[item]?.clean()?.takeIf { it != PhotoFrame.CENTER }?.let { path to it }
            }.toMap(),
            updatedAt = System.currentTimeMillis(),
            addedBy = old?.addedBy ?: moment.addedBy ?: PairingStore.load(context)?.me,
        )
        context.dataStore.edit { prefs ->
            val list = MomentCodec.decode(prefs[Keys.moments]).filterNot { it.id == moment.id } + saved
            prefs[Keys.moments] = MomentCodec.encode(list)
        }
        // Alte Fotos erst löschen, wenn der Moment gespeichert ist
        oldPhotos.filter { it !in kept }.forEach { deleteFile(it) }
    }

    suspend fun setShowMoments(show: Boolean) = context.dataStore.edit { it[Keys.showMoments] = show }

    suspend fun setShowLive(show: Boolean) = context.dataStore.edit { it[Keys.showLive] = show }

    suspend fun setShowFacts(show: Boolean) = context.dataStore.edit { it[Keys.showFacts] = show }

    suspend fun setHiddenFacts(hidden: Set<FunFacts.Kind>) =
        context.dataStore.edit { it[Keys.hiddenFacts] = hidden.map { k -> k.name }.toSet() }

    suspend fun setCelebrate(on: Boolean) = context.dataStore.edit { it[Keys.celebrate] = on }

    suspend fun setShowRecap(show: Boolean) = context.dataStore.edit { it[Keys.showRecap] = show }

    /**
     * Schlagwort bearbeiten (Issues #120 und #121): [from] wird in allen Momenten zu [to] (leer = bleibt),
     * und es bekommt das Symbol [icon] (null = keins). Beides in einem Schritt.
     */
    suspend fun editTag(from: String, to: String, icon: String?) = context.dataStore.edit { prefs ->
        val name = to.trim().ifEmpty { from }
        if (name != from) {
            val now = System.currentTimeMillis()
            prefs[Keys.moments] = MomentCodec.encode(MomentTags.rename(MomentCodec.decode(prefs[Keys.moments]), from, name, now))
        }
        val icons = TagIcons.decode(prefs[Keys.tagIcons]) - MomentTags.key(from) - MomentTags.key(name)
        prefs[Keys.tagIcons] = TagIcons.encode(if (icon.isNullOrBlank()) icons else icons + (MomentTags.key(name) to icon))
    }

    /** Nimmt ein Schlagwort aus allen Momenten, die Momente selbst bleiben (Issue #120) */
    suspend fun deleteTag(tag: String) = context.dataStore.edit { prefs ->
        val now = System.currentTimeMillis()
        prefs[Keys.moments] = MomentCodec.encode(MomentTags.remove(MomentCodec.decode(prefs[Keys.moments]), tag, now))
        prefs[Keys.tagIcons] = TagIcons.encode(TagIcons.decode(prefs[Keys.tagIcons]) - MomentTags.key(tag))
    }

    suspend fun deleteMoment(id: String) {
        val old = current().moments.firstOrNull { it.id == id } ?: return
        old.photos.forEach { deleteFile(it) }
        context.dataStore.edit { prefs ->
            prefs[Keys.moments] = MomentCodec.encode(MomentCodec.decode(prefs[Keys.moments]).filterNot { it.id == id })
            // Merker fürs Löschen, damit der Abgleich den Moment nicht wiederbringt
            prefs[Keys.deleted] = encodeDeleted(decodeDeleted(prefs[Keys.deleted]) + (id to System.currentTimeMillis()))
        }
    }

    /**
     * Schreibt eine verschlüsselte Abgleich-Datei für das gekoppelte Handy: Menschen, Beziehungen,
     * Momente mit Fotos und gelöschte Momente. Der Stream wird danach geschlossen.
     */
    suspend fun exportSync(out: OutputStream, pairing: Pairing) {
        val s = current()
        val deleted = decodeDeleted(context.dataStore.data.first()[Keys.deleted])
        withContext(Dispatchers.IO) {
            val zipFile = File(context.cacheDir, "sync-out.zip")
            try {
                ZipOutputStream(zipFile.outputStream().buffered()).use { zip ->
                    zip.putNextEntry(ZipEntry(SyncCodec.JSON))
                    zip.write(
                        SyncCodec.encode(SyncData(s.people, s.relationships, s.moments, deleted, pairing.me))
                            .toByteArray(Charsets.UTF_8),
                    )
                    zip.closeEntry()
                    val written = mutableSetOf<String>()
                    s.moments.flatMap { it.photos }.forEach { path ->
                        val file = File(path).takeIf { it.isFile } ?: return@forEach
                        if (!written.add(file.name)) return@forEach
                        zip.putNextEntry(ZipEntry("${Backup.MOMENTS}/${file.name}"))
                        file.inputStream().use { it.copyTo(zip) }
                        zip.closeEntry()
                    }
                }
                out.buffered().use { o -> zipFile.inputStream().buffered().use { SyncCrypto.encrypt(it, o, pairing.key) } }
            } finally {
                zipFile.delete()
            }
        }
    }

    /**
     * Fingerabdruck dessen, was [exportSync] gerade schreiben würde. Der Ordner-Abgleich schreibt
     * seine Datei nur neu, wenn er sich geändert hat, damit die Ordner-App nicht ständig hochlädt.
     */
    suspend fun syncFingerprint(pairing: Pairing): String {
        val s = current()
        val deleted = decodeDeleted(context.dataStore.data.first()[Keys.deleted])
        val json = SyncCodec.encode(SyncData(s.people, s.relationships, s.moments, deleted, pairing.me))
        return java.security.MessageDigest.getInstance("SHA-256").digest(json.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }

    /**
     * Übernimmt eine Abgleich-Datei vom gekoppelten Handy und führt sie mit den eigenen Daten
     * zusammen. Gehört die Datei zu keiner Kopplung mit diesem Handy oder ist sie beschädigt,
     * wird eine Exception geworfen und nichts verändert.
     */
    suspend fun importSync(input: InputStream, pairing: Pairing): MergeResult {
        val dir = File(context.cacheDir, "sync-in")
        try {
            return mergeSync(input, pairing, dir)
        } finally {
            // Auch nach einem Fehler nichts im Zwischenspeicher liegen lassen
            withContext(NonCancellable + Dispatchers.IO) { dir.deleteRecursively() }
        }
    }

    private suspend fun mergeSync(input: InputStream, pairing: Pairing, dir: File): MergeResult {
        val remote = withContext(Dispatchers.IO) {
            dir.deleteRecursively()
            dir.mkdirs()
            val zipFile = File(dir, "sync.zip")
            zipFile.outputStream().buffered().use { SyncCrypto.decrypt(input.buffered(), it, pairing.key) }
            var json: String? = null
            var budget = Backup.budget(context.cacheDir)
            ZipInputStream(zipFile.inputStream().buffered()).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    if (entry.isDirectory) continue
                    val parts = entry.name.split('/')
                    if (entry.name == SyncCodec.JSON) {
                        json = Backup.readLimited(zip).toString(Charsets.UTF_8)
                    } else if (parts.size == 2 && parts[0] == Backup.MOMENTS && Backup.isSafeName(parts[1])) {
                        File(File(dir, Backup.MOMENTS).apply { mkdirs() }, parts[1]).outputStream().use {
                            budget -= Backup.copyLimited(zip, it, minOf(Backup.MAX_PHOTO_BYTES, budget))
                        }
                    }
                }
            }
            zipFile.delete()
            SyncCodec.decode(json ?: throw IOException("sync.json missing"))
        }

        val local = current()
        val result = SyncMerge.merge(
            local.people,
            local.relationships,
            local.moments,
            decodeDeleted(context.dataStore.data.first()[Keys.deleted]),
            remote,
        )
        // Fotos der übernommenen Momente in den App-Speicher holen, alte Fotos aufräumen
        val takenIds = result.taken.map { it.id }.toSet()
        val moments = withContext(Dispatchers.IO) {
            val moved = mutableSetOf<String>()
            val merged = result.moments.map { m ->
                if (m.id !in takenIds) return@map m
                m.mapPhotos { name ->
                    val target = File(momentDir(), name)
                    // Dasselbe Foto in einem zweiten Moment: Es wurde schon verschoben
                    if (name in moved) return@mapPhotos target.absolutePath
                    val source = File(File(dir, Backup.MOMENTS), name).takeIf { it.isFile } ?: return@mapPhotos null
                    Backup.move(source, target)
                    moved += name
                    target.absolutePath
                }
            }
            val keep = merged.flatMap { it.photos }.toSet()
            local.moments.flatMap { it.photos }.filter { it !in keep }.forEach { File(it).delete() }
            dir.deleteRecursively()
            merged
        }
        context.dataStore.edit { prefs ->
            prefs.writeModel(result.people, result.relationships, stamp = false)
            prefs[Keys.moments] = MomentCodec.encode(moments)
            prefs[Keys.deleted] = encodeDeleted(result.deleted)
        }
        PairingStore.save(context, pairing.copy(lastSync = System.currentTimeMillis()))
        return result
    }

    private fun decodeDeleted(json: String?): Map<String, Long> {
        val o = json?.let { runCatching { JSONObject(it) }.getOrNull() } ?: return emptyMap()
        return o.keys().asSequence().associateWith { o.optLong(it) }
    }

    private fun encodeDeleted(map: Map<String, Long>): String =
        JSONObject().apply { map.forEach { (id, time) -> put(id, time) } }.toString()

    private fun momentDir() = File(context.filesDir, "moments").apply { mkdirs() }

    private suspend fun deleteFile(path: String) = withContext(Dispatchers.IO) { File(path).delete() }

    /** Fügt weitere Fotos für die Diashow hinzu (höchstens [MAX_SLIDES] insgesamt). */
    suspend fun addSlides(uris: List<Uri>) {
        val room = MAX_SLIDES - current().slides.size
        if (room <= 0 || uris.isEmpty()) return
        val stamp = System.currentTimeMillis()
        val added = withContext(Dispatchers.IO) {
            uris.take(room).mapIndexedNotNull { i, uri ->
                val file = File(slideDir(), "slide_${stamp}_$i.jpg")
                if (PhotoShrink.copy(context, uri, file)) file.absolutePath else null
            }
        }
        context.dataStore.edit { prefs ->
            prefs[Keys.slides] = PathListCodec.encode(PathListCodec.decode(prefs[Keys.slides]) + added)
        }
    }

    /** Ändert die eigenen Fotos der Beziehungen in einem Schritt */
    private suspend fun editRelationPhotos(f: (Map<String, RelationPhoto>) -> Map<String, RelationPhoto>) =
        context.dataStore.edit { prefs ->
            prefs[Keys.relationPhotos] = RelationPhotoCodec.encode(f(RelationPhotoCodec.decode(prefs[Keys.relationPhotos]) { it }))
        }

    /** Eigenes Titelfoto einer Beziehung (Issue #124); die Diashow der Beziehung bleibt */
    suspend fun setRelationPhoto(target: String, uri: Uri) {
        val file = withContext(Dispatchers.IO) {
            val file = File(slideDir(), "relation_${System.currentTimeMillis()}.jpg")
            if (PhotoShrink.copy(context, uri, file)) file else null
        } ?: return
        val old = current().relationPhotos[target]?.path
        editRelationPhotos { map ->
            map + (target to (map[target]?.copy(path = file.absolutePath, focusX = 0f, focusY = DEFAULT_FOCUS_Y, zoom = 1f) ?: RelationPhoto(file.absolutePath)))
        }
        old?.let { deleteFile(it) }
    }

    suspend fun setRelationFrame(target: String, focusX: Float, focusY: Float, zoom: Float) = editRelationPhotos { map ->
        val r = map[target] ?: return@editRelationPhotos map
        map + (target to r.copy(focusX = focusX, focusY = focusY, zoom = zoom))
    }

    /** Weitere Fotos für die Diashow einer Beziehung, nur wenn sie ein eigenes Foto hat */
    suspend fun addRelationSlides(target: String, uris: List<Uri>) {
        val room = MAX_SLIDES - (current().relationPhotos[target] ?: return).slides.size
        if (room <= 0 || uris.isEmpty()) return
        val stamp = System.currentTimeMillis()
        val added = withContext(Dispatchers.IO) {
            uris.take(room).mapIndexedNotNull { i, uri ->
                val file = File(slideDir(), "relation_slide_${stamp}_$i.jpg")
                if (PhotoShrink.copy(context, uri, file)) file.absolutePath else null
            }
        }
        editRelationPhotos { map ->
            val r = map[target] ?: return@editRelationPhotos map
            map + (target to r.copy(slides = (r.slides + added).take(MAX_SLIDES)))
        }
    }

    suspend fun removeRelationSlide(target: String, path: String) {
        editRelationPhotos { map ->
            val r = map[target] ?: return@editRelationPhotos map
            map + (target to r.copy(slides = r.slides - path))
        }
        deleteFile(path)
    }

    /** Beziehung nutzt wieder das Foto für alle; ihr eigenes Foto und ihre Diashow werden gelöscht */
    suspend fun removeRelationPhoto(target: String) {
        val old = current().relationPhotos[target] ?: return
        editRelationPhotos { it - target }
        (listOf(old.path) + old.slides).forEach { deleteFile(it) }
    }

    suspend fun setMomentsPhoto(on: Boolean) = context.dataStore.edit { it[Keys.momentsPhoto] = on }

    suspend fun setMomentsPhotoStrength(value: Float) =
        context.dataStore.edit { it[Keys.momentsPhotoStrength] = value.coerceIn(0.1f, 0.6f) }

    suspend fun setMomentsHearts(on: Boolean) = context.dataStore.edit { it[Keys.momentsHearts] = on }

    suspend fun setRelationCards(on: Boolean) = context.dataStore.edit { it[Keys.relationCards] = on }

    suspend fun removeSlide(path: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.slides] = PathListCodec.encode(PathListCodec.decode(prefs[Keys.slides]) - path)
        }
        deleteFile(path)
    }

    private fun slideDir() = File(context.filesDir, "slides").apply { mkdirs() }

    /**
     * Schreibt alle Daten mit Fotos als ZIP-Datei in [out]: backup.json plus die Ordner
     * photos/, slides/ und moments/. Der Stream wird danach geschlossen.
     */
    suspend fun exportBackup(out: OutputStream) {
        val s = current()
        withContext(Dispatchers.IO) {
            ZipOutputStream(out.buffered()).use { zip ->
                zip.putNextEntry(ZipEntry(Backup.JSON))
                zip.write(BackupCodec.encode(s).toByteArray(Charsets.UTF_8))
                zip.closeEntry()
                val written = mutableSetOf<String>()
                fun add(folder: String, path: String?) {
                    val file = path?.let(::File)?.takeIf { it.isFile } ?: return
                    val name = "$folder/${file.name}"
                    if (!written.add(name)) return
                    zip.putNextEntry(ZipEntry(name))
                    file.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                }
                add(Backup.PHOTOS, s.photoPath)
                s.slides.forEach { add(Backup.SLIDES, it) }
                // Eigene Fotos der Beziehungen liegen bei den Diashow-Fotos
                s.relationPhotos.values.forEach { r -> (listOf(r.path) + r.slides).forEach { add(Backup.SLIDES, it) } }
                s.moments.forEach { m -> m.photos.forEach { add(Backup.MOMENTS, it) } }
            }
        }
    }

    /**
     * Stellt eine Sicherung aus [input] wieder her und ersetzt dabei alle bisherigen Daten.
     * Ist die Datei keine gültige Sicherung, wird eine Exception geworfen und nichts verändert.
     */
    suspend fun importBackup(input: InputStream) {
        val restore = File(context.cacheDir, "restore")
        try {
            restoreBackup(input, restore)
        } finally {
            // Auch nach einem Fehler nichts im Zwischenspeicher liegen lassen
            withContext(NonCancellable + Dispatchers.IO) { restore.deleteRecursively() }
        }
    }

    private suspend fun restoreBackup(input: InputStream, restore: File) {
        val data = withContext(Dispatchers.IO) {
            restore.deleteRecursively()
            var json: String? = null
            var budget = Backup.budget(context.cacheDir)
            ZipInputStream(input.buffered()).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    if (entry.isDirectory) continue
                    val parts = entry.name.split('/')
                    if (entry.name == Backup.JSON) {
                        json = Backup.readLimited(zip).toString(Charsets.UTF_8)
                    } else if (parts.size == 2 && parts[0] in Backup.FOLDERS && Backup.isSafeName(parts[1])) {
                        // Nur einfache Dateinamen in den bekannten Ordnern, nie Pfade nach außerhalb
                        val target = File(File(restore, parts[0]).apply { mkdirs() }, parts[1])
                        target.outputStream().use { budget -= Backup.copyLimited(zip, it, minOf(Backup.MAX_PHOTO_BYTES, budget)) }
                    }
                }
                // Bis zum Ende lesen: Bei einer geschützten Sicherung prüft erst das das letzte Siegel,
                // so fällt auch eine abgeschnittene oder am Ende veränderte Datei auf
                val rest = ByteArray(8192)
                while (input.read(rest) >= 0) Unit
            }
            BackupCodec.decode(json ?: throw IOException("backup.json missing"))
        }

        // Ab hier ist die Sicherung gültig: alte Dateien durch die aus der Sicherung ersetzen
        val restored = withContext(Dispatchers.IO) {
            // Verschieben statt kopieren: Das braucht keinen zusätzlichen Platz und kann deshalb nicht
            // mittendrin am vollen Speicher scheitern, nachdem die alten Fotos schon gelöscht sind
            val moved = mutableSetOf<String>()
            fun move(folder: String, dir: File, name: String?): String? {
                if (name == null) return null
                val target = File(dir, name)
                // Dasselbe Foto ein zweites Mal: Es wurde schon verschoben
                if ("$folder/$name" in moved) return target.absolutePath
                val source = File(File(restore, folder), name).takeIf { it.isFile } ?: return null
                Backup.move(source, target)
                moved += "$folder/$name"
                return target.absolutePath
            }
            deletePhotos()
            slideDir().listFiles()?.forEach { it.delete() }
            momentDir().listFiles()?.forEach { it.delete() }
            val result = data.copy(
                photoPath = move(Backup.PHOTOS, photoDir(), data.photoPath),
                slides = data.slides.mapNotNull { move(Backup.SLIDES, slideDir(), it) },
                relationPhotos = data.relationPhotos.mapNotNull { (id, r) ->
                    val path = move(Backup.SLIDES, slideDir(), r.path) ?: return@mapNotNull null
                    id to r.copy(path = path, slides = r.slides.mapNotNull { move(Backup.SLIDES, slideDir(), it) })
                }.toMap(),
                moments = data.moments.map { m -> m.mapPhotos { move(Backup.MOMENTS, momentDir(), it) } },
            )
            restore.deleteRecursively()
            result
        }

        context.dataStore.edit { p ->
            // Merker für schon verschickte Mitteilungen behalten, damit nichts doppelt kommt
            val lastNotified = p[Keys.lastNotified]
            p.clear()
            lastNotified?.let { p[Keys.lastNotified] = it }
            p.writeModel(restored.people, restored.relationships, stamp = false)
            p[Keys.selected] = restored.selected
            if (restored.widgetRelationship.isNotEmpty()) p[Keys.widgetRelationship] = restored.widgetRelationship
            p[Keys.discreet] = restored.discreet
            restored.photoPath?.let { p[Keys.photo] = it }
            p[Keys.preset] = restored.presetIndex
            p[Keys.notify] = restored.notificationsEnabled
            p[Keys.notifyHour] = restored.notifyHour
            p[Keys.notifyMinute] = restored.notifyMinute
            p[Keys.remindBefore] = restored.remindBefore
            p[Keys.font] = restored.font
            p[Keys.colors] = restored.colors
            p[Keys.focusX] = restored.focusX
            p[Keys.focusY] = restored.focusY
            p[Keys.zoom] = restored.zoom
            p[Keys.onboardingDone] = true
            if (p[Keys.changelogSeen] == null) p[Keys.changelogSeen] = BuildConfig.VERSION_CODE
            p[Keys.homePage] = restored.homePage
            p[Keys.updateCheck] = restored.updateCheck
            p[Keys.moments] = MomentCodec.encode(restored.moments)
            p[Keys.showMoments] = restored.showMoments
            p[Keys.showLive] = restored.showLive
            p[Keys.showFacts] = restored.showFacts
            p[Keys.hiddenFacts] = restored.hiddenFacts.map { it.name }.toSet()
            p[Keys.celebrate] = restored.celebrate
            p[Keys.showRecap] = restored.showRecap
            p[Keys.slides] = PathListCodec.encode(restored.slides)
            p[Keys.newestFirst] = restored.newestFirst
            p[Keys.tagIcons] = TagIcons.encode(restored.tagIcons)
            p[Keys.relationPhotos] = RelationPhotoCodec.encode(restored.relationPhotos)
            p[Keys.momentsPhoto] = restored.momentsPhoto
            p[Keys.momentsPhotoStrength] = restored.momentsPhotoStrength
            p[Keys.momentsHearts] = restored.momentsHearts
            p[Keys.relationCards] = restored.relationCards
            p[Keys.showChangelog] = restored.showChangelog
        }
    }

    /** Löscht alle Daten und das Foto, danach startet die Einrichtung neu. */
    suspend fun resetAll() {
        deletePhotos()
        withContext(Dispatchers.IO) {
            momentDir().listFiles()?.forEach { it.delete() }
            slideDir().listFiles()?.forEach { it.delete() }
        }
        context.dataStore.edit {
            it.clear()
        }
        // Mit allen Daten verschwindet auch die Kopplung mit dem anderen Handy und die automatische Sicherung
        PairingStore.clear(context)
        FolderSync.disable(context)
        AutoBackup.disable(context)
    }

    suspend fun setNotifications(enabled: Boolean) = context.dataStore.edit {
        it[Keys.notify] = enabled
    }

    suspend fun setNotifyTime(hour: Int, minute: Int) = context.dataStore.edit {
        it[Keys.notifyHour] = hour
        it[Keys.notifyMinute] = minute
    }

    suspend fun setPreset(index: Int) {
        deletePhotos()
        context.dataStore.edit {
            it.remove(Keys.photo)
            it[Keys.preset] = index
        }
    }

    suspend fun resetPhoto() = setPreset(0)

    /** Kopiert das gewählte Bild in den privaten App-Speicher. */
    suspend fun setPhoto(uri: Uri) {
        val target = withContext(Dispatchers.IO) {
            deletePhotos()
            // Neuer Dateiname pro Foto, damit der Bild-Cache sicher aktualisiert
            val file = File(photoDir(), "photo_${System.currentTimeMillis()}.jpg")
            if (!PhotoShrink.copy(context, uri, file)) return@withContext null
            file
        } ?: return
        context.dataStore.edit {
            it[Keys.photo] = target.absolutePath
            // Neues Foto startet mit dem Standard-Ausschnitt
            it.remove(Keys.focusX)
            it.remove(Keys.focusY)
            it.remove(Keys.zoom)
        }
    }

    suspend fun setPhotoFrame(focusX: Float, focusY: Float, zoom: Float) = context.dataStore.edit {
        it[Keys.focusX] = focusX
        it[Keys.focusY] = focusY
        it[Keys.zoom] = zoom
    }

    suspend fun setOnboardingDone(done: Boolean) = context.dataStore.edit {
        it[Keys.onboardingDone] = done
        // Wer gerade erst eingerichtet hat, braucht keine Neuigkeiten zu dieser Version
        if (done && it[Keys.changelogSeen] == null) it[Keys.changelogSeen] = BuildConfig.VERSION_CODE
    }

    suspend fun setChangelogSeen(code: Int) = context.dataStore.edit { it[Keys.changelogSeen] = code }

    suspend fun setShowChangelog(on: Boolean) = context.dataStore.edit { it[Keys.showChangelog] = on }

    suspend fun setNewestFirst(on: Boolean) = context.dataStore.edit { it[Keys.newestFirst] = on }

    suspend fun setUpdateCheck(enabled: Boolean) = context.dataStore.edit { it[Keys.updateCheck] = enabled }

    suspend fun lastUpdateCheck(): Long = context.dataStore.data.first()[Keys.lastUpdateCheck] ?: 0L

    /** Speichert das Ergebnis einer Update-Suche; [version] null = aktuell. */
    suspend fun setUpdateResult(version: String?, url: String?, apkUrl: String? = null) = context.dataStore.edit {
        it[Keys.lastUpdateCheck] = System.currentTimeMillis()
        if (version == null || url == null) {
            it.remove(Keys.updateVersion)
            it.remove(Keys.updateUrl)
            it.remove(Keys.updateApkUrl)
        } else {
            it[Keys.updateVersion] = version
            it[Keys.updateUrl] = url
            if (apkUrl != null) it[Keys.updateApkUrl] = apkUrl else it.remove(Keys.updateApkUrl)
        }
    }

    /** true, wenn für [version] noch keine Update-Mitteilung gezeigt wurde (und merkt es sich). */
    suspend fun markUpdateNotified(version: String): Boolean {
        var fresh = false
        context.dataStore.edit {
            if (it[Keys.updateNotified] != version) {
                it[Keys.updateNotified] = version
                fresh = true
            }
        }
        return fresh
    }

    suspend fun setRemindBefore(days: Int) = context.dataStore.edit { it[Keys.remindBefore] = days }

    suspend fun setFont(id: String) = context.dataStore.edit { it[Keys.font] = id }

    suspend fun setColors(id: String) = context.dataStore.edit { it[Keys.colors] = id }

    suspend fun setHomePage(page: Int) = context.dataStore.edit { it[Keys.homePage] = page }

    /** true, wenn für [day] noch keine Mitteilung verschickt wurde (und merkt ihn sich). */
    suspend fun markNotified(day: LocalDate): Boolean {
        var fresh = false
        context.dataStore.edit {
            if ((it[Keys.lastNotified] ?: Long.MIN_VALUE) < day.toEpochDay()) {
                it[Keys.lastNotified] = day.toEpochDay()
                fresh = true
            }
        }
        return fresh
    }

    private fun photoDir() = File(context.filesDir, "photos").apply { mkdirs() }

    /** Verkleinert große Fotos aus älteren Versionen, aus Sicherungen oder vom Abgleich */
    suspend fun shrinkPhotos() = withContext(Dispatchers.IO) {
        PhotoShrink.shrinkAll(listOf(photoDir(), slideDir(), momentDir()))
    }

    private suspend fun deletePhotos() = withContext(Dispatchers.IO) {
        photoDir().listFiles()?.forEach { it.delete() }
    }
}
