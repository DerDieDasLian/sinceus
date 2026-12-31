package app.sinceus.data

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/*
 * Alle Einstellungen und Daten der App, wie sie auf jeder Plattform gelesen werden.
 * Gespeichert werden sie von [LoveStore].
 */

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

    /** Beziehungen, die enden, wenn [personId] entfernt wird: Danach wären darin keine zwei Menschen mehr */
    fun endingWithout(personId: String): List<Relationship> =
        relationships.filter { r -> personId in r.members && r.members.count { it != personId && person(it) != null } < 2 }

    /**
     * [personId] darf weg, wenn danach noch zwei Menschen und mindestens eine Beziehung bleiben.
     * Sonst müsste die App sich selbst eine neue Beziehung ausdenken.
     */
    fun canRemovePerson(personId: String): Boolean =
        people.size > 2 && person(personId) != null && endingWithout(personId).size < relationships.size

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
    fun encode(map: Map<String, RelationPhoto>, name: (String) -> String = { it }): String = buildJsonObject {
        map.forEach { (id, r) ->
            put(
                id,
                buildJsonObject {
                    put("path", name(r.path))
                    put("focusX", r.focusX.toDouble())
                    put("focusY", r.focusY.toDouble())
                    put("zoom", r.zoom.toDouble())
                    put("slides", JsonArray(r.slides.map { JsonPrimitive(name(it)) }))
                },
            )
        }
    }.toString()

    fun decode(text: String?, file: (String) -> String?): Map<String, RelationPhoto> {
        val o = text?.let { runCatching { parseObject(it) }.getOrNull() } ?: return emptyMap()
        return o.keys.mapNotNull { id ->
            val r = o.optObject(id) ?: return@mapNotNull null
            val path = r.optString("path").takeIf { it.isNotBlank() }?.let(file) ?: return@mapNotNull null
            val slides = r.optArray("slides")
            id to RelationPhoto(
                path = path,
                focusX = r.optDouble("focusX", 0.0).toFloat().coerceIn(-1f, 1f),
                focusY = r.optDouble("focusY", DEFAULT_FOCUS_Y.toDouble()).toFloat().coerceIn(-1f, 1f),
                zoom = r.optDouble("zoom", 1.0).toFloat().coerceIn(1f, 4f),
                slides = (0 until (slides?.size ?: 0))
                    .mapNotNull { i -> slides?.optString(i)?.takeIf { it.isNotBlank() }?.let(file) }
                    .distinct()
                    .take(MAX_SLIDES),
            )
        }.toMap()
    }
}

/** Liste von Dateipfaden als JSON (Diashow) */
object PathListCodec {
    fun encode(paths: List<String>): String = JsonArray(paths.map { JsonPrimitive(it) }).toString()

    fun decode(json: String?): List<String> {
        if (json.isNullOrBlank()) return emptyList()
        val array = runCatching { parseArray(json) }.getOrNull() ?: return emptyList()
        return (0 until array.size).mapNotNull { array.optString(it).ifBlank { null } }
    }
}

/** Höchstzahl weiterer Fotos in der Diashow */
const val MAX_SLIDES = 20
