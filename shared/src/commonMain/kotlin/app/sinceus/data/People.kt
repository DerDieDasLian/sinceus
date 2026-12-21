package app.sinceus.data

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.atTime
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.random.Random

/** Ein Mensch in der App, z. B. „Alex“ mit den Pronomen „sie/ihr“. */
data class Person(
    val id: String,
    val name: String,
    /** Freitext, leer = keine Angabe */
    val pronouns: String = "",
    /** Geburtstag, null = keine Angabe */
    val birthday: LocalDate? = null,
    /** Letzte Änderung an den gemeinsamen Angaben ([shared]) in Millisekunden, 0 = unbekannt (ältere Daten) */
    val updatedAt: Long = 0,
    /** Im Poly-Bild zeigen (Issue #180). Gilt nur auf diesem Gerät, wie der Name. */
    val inPicture: Boolean = true,
) {
    /**
     * Was beim Abgleich mit anderen Geräten gilt: Pronomen und Geburtstag. Den Namen kann jedes
     * Gerät für sich ändern (z. B. einen Spitznamen), er kommt nur bei neuen Menschen mit.
     */
    val shared: Person get() = Person(id, "", pronouns, birthday)
}

/** Art einer Beziehung: Liebe (Standard), Freundschaft oder Familie. [id] wird gespeichert. */
enum class RelationKind(val id: String) {
    LOVE("love"),
    FRIENDS("friends"),
    FAMILY("family"),
    ;

    companion object {
        /** Unbekannte oder fehlende Werte (ältere Daten) gelten als Liebe */
        fun of(id: String?): RelationKind = entries.firstOrNull { it.id == id } ?: LOVE
    }
}

/** Verkehrsmittel, mit dem man sich bei einer Fernbeziehung besucht; ändert nur das Symbol. [id] wird gespeichert. */
enum class Travel(val id: String) {
    PLANE("plane"),
    TRAIN("train"),
    CAR("car"),
    BUS("bus"),
    MOTORCYCLE("motorcycle"),
    BIKE("bike"),
    BOAT("boat"),
    LUGGAGE("luggage"),
    ;

    companion object {
        /** Unbekannte oder fehlende Werte (ältere Daten) gelten als Flugzeug */
        fun of(id: String?): Travel = entries.firstOrNull { it.id == id } ?: PLANE
    }
}

/**
 * Eine Beziehung zwischen zwei oder mehr Menschen mit eigenem Startdatum.
 * Ein Paar ist eine Beziehung mit zwei Menschen, eine Triade eine mit dreien. Bei poly Menschen
 * kann es mehrere Beziehungen geben, jede zählt dann ihre eigenen Tage.
 */
data class Relationship(
    val id: String,
    /** IDs der [Person]en, mindestens zwei */
    val members: List<String>,
    val startDate: LocalDate,
    /** Optionale Uhrzeit, zu der alles begann (nur für den Live-Zähler) */
    val startTime: LocalTime? = null,
    /** Eigene Bezeichnung, z. B. „Nesting-Partner“, leer = keine */
    val label: String = "",
    /** Mitteilungen zu den besonderen Tagen dieser Beziehung */
    val notify: Boolean = true,
    /** Fernbeziehung: Countdown zum nächsten Treffen und Uhrzeit am anderen Ort zeigen */
    val distance: Boolean = false,
    /** Zeitzone am anderen Ort, z. B. „America/New_York“, null = wie hier */
    val farZone: String? = null,
    /** Name des Orts dort, z. B. „Ufa“, leer = Name der Zeitzone */
    val farPlace: String = "",
    /** Nächstes Treffen, null = keins eingetragen */
    val nextMeeting: LocalDate? = null,
    /** Hinweis „Tragt euer nächstes Treffen ein“ zeigen, solange keins eingetragen ist (nur auf diesem Gerät) */
    val meetingHint: Boolean = true,
    /** Wie man zueinander reist, nur für das Symbol der Fernbeziehung */
    val travel: Travel = Travel.PLANE,
    /** Liebe, Freundschaft oder Familie; ändert nur Texte und Symbol */
    val kind: RelationKind = RelationKind.LOVE,
    /** Art der Beziehung vor [startDate], z. B. erst Freundschaft und dann Liebe, null = keine frühere Phase */
    val before: RelationKind? = null,
    /** Beginn der früheren Phase, liegt vor [startDate] */
    val beforeStart: LocalDate? = null,
    /** Eigener Titel für den Starttag in der Zeitleiste, z. B. „Wir haben geheiratet“, leer = Standardtext */
    val startTitle: String = "",
    /** Eigene Farbe der Beziehung (Platz in der Farbliste, 0 bis [RELATIONSHIP_COLORS] - 1), null = automatisch */
    val color: Int? = null,
    /** Letzte Änderung an den gemeinsamen Angaben ([shared]) in Millisekunden, 0 = unbekannt (ältere Daten) */
    val updatedAt: Long = 0,
    /** Im Poly-Bild zeigen (Issue #180). Gilt nur auf diesem Gerät, wie der Name. */
    val inPicture: Boolean = true,
) {
    /**
     * Was beim Abgleich mit anderen Geräten gilt: Menschen, Daten, Fernbeziehung, Art und Titel.
     * Bezeichnung, Mitteilungen, Farbe und der Treffen-Hinweis bleiben auf jedem Gerät, wie man sie dort eingestellt hat.
     */
    val shared: Relationship get() = copy(label = "", notify = true, color = null, meetingHint = true, updatedAt = 0)

    /** Übernimmt die gemeinsamen Angaben von [other], die eigenen Einstellungen bleiben */
    fun withSharedFrom(other: Relationship): Relationship = other.copy(label = label, notify = notify, color = color, meetingHint = meetingHint)

    /** Name des Orts am anderen Ende, null = keine Zeitzone eingetragen */
    val farPlaceName: String? get() = farZone?.let { zone -> farPlace.ifBlank { Distance.cityName(zone) } }

    val startDateTime: LocalDateTime get() = startDate.atTime(startTime ?: LocalTime.MIDNIGHT)

    /** Die frühere Phase, nur wenn sie vollständig ist, eine andere Art hat und vor dem Start liegt */
    val earlier: Pair<RelationKind, LocalDate>?
        get() = if (before != null && beforeStart != null && before != kind && beforeStart.isBefore(startDate)) {
            before to beforeStart
        } else {
            null
        }
}

/** Anzahl der Farben, aus denen eine Beziehung wählen kann */
const val RELATIONSHIP_COLORS = 8

/** Höchstzahl Menschen und Beziehungen, damit Startseite und Widget lesbar bleiben (Issue #180) */
const val MAX_PEOPLE = 40
const val MAX_RELATIONSHIPS = 50

/** Ab so vielen Einträgen klappen die Listen in den Einstellungen ein */
const val LIST_FOLD = 8

/** Auswahl „alle Beziehungen“ auf der Startseite */
const val ALL_RELATIONSHIPS = "*"

/** Zufällige ID aus 12 Hex-Zeichen, wie bisher aus einer UUID */
fun newId(): String = Random.nextBytes(6).joinToString("") { (it.toInt() and 0xff).toString(16).padStart(2, '0') }

object Names {
    /** „Alex & Sam“, „Alex, Sam & Kim“ */
    fun join(names: List<String>): String = when (names.size) {
        0 -> ""
        1 -> names[0]
        else -> names.dropLast(1).joinToString(", ") + " & " + names.last()
    }

    /**
     * Lange Namenslisten kürzen (Issue #180): bis [max] Namen bleiben ganz, sonst die ersten
     * [shown] und die Anzahl der übrigen, z. B. „Alex, Sam, Kim und 11 weitere“.
     */
    fun shorten(names: List<String>, max: Int = 4, shown: Int = 3): Pair<List<String>, Int> =
        if (names.size <= max) names to 0 else names.take(shown) to names.size - shown

    /** Anfangsbuchstabe mit Punkt für den diskreten Modus: „Alex“ wird „A.“ */
    fun initial(name: String): String {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return ""
        // Ein Zeichen kann aus zwei Teilen bestehen (z. B. manche Schriftzeichen), dann beide nehmen
        val length = if (trimmed[0].isHighSurrogate() && trimmed.length > 1) 2 else 1
        return trimmed.take(length).uppercase() + "."
    }
}

/** Speichert Menschen und Beziehungen als JSON-Text. */
object PeopleCodec {
    fun encodePeople(people: List<Person>): String = JsonArray(
        people.map {
            buildJsonObject {
                put("id", it.id)
                put("name", it.name)
                put("pronouns", it.pronouns)
                put("birthday", it.birthday?.toEpochDay())
                put("updated", it.updatedAt)
                // Nur wenn ausgeblendet, damit ältere Daten genau gleich bleiben
                if (!it.inPicture) put("picture", false)
            }
        },
    ).toString()

    /** null, wenn nichts gespeichert ist; unlesbare Einträge werden übersprungen */
    fun decodePeople(json: String?): List<Person>? {
        val array = json?.let { runCatching { parseArray(it) }.getOrNull() } ?: return null
        return array.indices.mapNotNull { i ->
            runCatching {
                val o = array.getObject(i)
                Person(
                    id = o.getString("id").take(64),
                    name = o.getString("name").trim().take(MAX_NAME),
                    pronouns = o.optString("pronouns", "").trim().take(MAX_NAME),
                    birthday = if (o.isNull("birthday")) null else LocalDate.ofEpochDay(o.getLong("birthday")),
                    updatedAt = o.optLong("updated", 0).coerceAtLeast(0),
                    inPicture = o.optBoolean("picture", true),
                )
            }.getOrNull()
        }.distinctBy { it.id }
    }

    fun encodeRelationships(relationships: List<Relationship>): String = JsonArray(
        relationships.map { r ->
            buildJsonObject {
                put("id", r.id)
                put("members", stringArray(r.members))
                put("start", r.startDate.toEpochDay())
                put("time", r.startTime?.toSecondOfDay())
                put("label", r.label)
                put("notify", r.notify)
                put("distance", r.distance)
                put("farZone", r.farZone)
                // Nur wenn gesetzt, damit ältere Daten genau gleich bleiben
                if (r.farPlace.isNotEmpty()) put("farPlace", r.farPlace)
                put("meeting", r.nextMeeting?.toEpochDay())
                if (!r.meetingHint) put("meetingHint", false)
                put("travel", r.travel.id)
                put("kind", r.kind.id)
                put("before", r.before?.id)
                put("beforeStart", r.beforeStart?.toEpochDay())
                put("startTitle", r.startTitle)
                put("color", r.color)
                put("updated", r.updatedAt)
            }
        },
    ).toString()

    fun decodeRelationships(json: String?): List<Relationship>? {
        val array = json?.let { runCatching { parseArray(it) }.getOrNull() } ?: return null
        return array.indices.mapNotNull { i ->
            runCatching {
                val o = array.getObject(i)
                val members = o.getArray("members")
                Relationship(
                    id = o.getString("id").take(64),
                    members = members.indices.map { members.getString(it) }.distinct(),
                    startDate = LocalDate.ofEpochDay(o.getLong("start")),
                    startTime = if (o.isNull("time")) null else LocalTime.ofSecondOfDay(o.getLong("time")),
                    label = o.optString("label", "").trim().take(MAX_NAME),
                    notify = o.optBoolean("notify", true),
                    distance = o.optBoolean("distance", false),
                    farZone = if (o.isNull("farZone")) null else o.optString("farZone").takeIf { Distance.isZone(it) },
                    farPlace = o.optString("farPlace", "").trim().take(MAX_NAME),
                    nextMeeting = if (o.isNull("meeting")) null else LocalDate.ofEpochDay(o.getLong("meeting")),
                    meetingHint = o.optBoolean("meetingHint", true),
                    travel = Travel.of(o.optString("travel")),
                    kind = RelationKind.of(o.optString("kind")),
                    before = if (o.isNull("before")) null else RelationKind.entries.firstOrNull { it.id == o.optString("before") },
                    beforeStart = if (o.isNull("beforeStart")) null else LocalDate.ofEpochDay(o.getLong("beforeStart")),
                    startTitle = o.optString("startTitle", "").trim().take(MAX_TITLE),
                    color = if (o.isNull("color")) null else o.optInt("color", -1).takeIf { it in 0 until RELATIONSHIP_COLORS },
                    updatedAt = o.optLong("updated", 0).coerceAtLeast(0),
                )
            }.getOrNull()
        }.distinctBy { it.id }
    }

    /**
     * Bringt Menschen und Beziehungen in einen gültigen Zustand: Beziehungen nennen nur bekannte
     * Menschen und haben mindestens zwei davon. Bleibt keine Beziehung übrig, gehören alle zu einer.
     */
    fun sanitize(
        people: List<Person>,
        relationships: List<Relationship>,
        fallbackStart: LocalDate,
    ): Pair<List<Person>, List<Relationship>> {
        val persons = people.distinctBy { it.id }.take(MAX_PEOPLE).toMutableList()
        while (persons.size < 2) persons += Person(newId(), "")
        val ids = persons.map { it.id }.toSet()
        val rels = relationships
            .map { r -> r.copy(members = r.members.filter { it in ids }.distinct()) }
            .filter { it.members.size >= 2 }
            .distinctBy { it.id }
            .take(MAX_RELATIONSHIPS)
            .ifEmpty { listOf(Relationship(MAIN_ID, persons.map { it.id }, fallbackStart)) }
        return persons to rels
    }

    /**
     * Setzt [Person.updatedAt] und [Relationship.updatedAt] auf [now], wenn sich die gemeinsamen
     * Angaben gegenüber [oldPeople] und [oldRelationships] geändert haben oder etwas neu ist.
     * So weiß der Abgleich, welche Änderung die neuere ist.
     */
    fun stamp(
        oldPeople: List<Person>,
        oldRelationships: List<Relationship>,
        people: List<Person>,
        relationships: List<Relationship>,
        now: Long,
    ): Pair<List<Person>, List<Relationship>> {
        val p = people.map { n ->
            val o = oldPeople.firstOrNull { it.id == n.id }
            when {
                o == null -> n.copy(updatedAt = maxOf(n.updatedAt, now))
                o.shared != n.shared -> n.copy(updatedAt = now)
                else -> n.copy(updatedAt = maxOf(n.updatedAt, o.updatedAt))
            }
        }
        val r = relationships.map { n ->
            val o = oldRelationships.firstOrNull { it.id == n.id }
            when {
                o == null -> n.copy(updatedAt = maxOf(n.updatedAt, now))
                o.shared != n.shared -> n.copy(updatedAt = now)
                else -> n.copy(updatedAt = maxOf(n.updatedAt, o.updatedAt))
            }
        }
        return p to r
    }

    const val MAX_NAME = 40

    /** Höchstlänge für [Relationship.startTitle] */
    const val MAX_TITLE = 60

    /** IDs für Daten aus der Zeit vor dem Poly-Modus */
    const val MAIN_ID = "main"
    const val FIRST_ID = "a"
    const val SECOND_ID = "b"
}

object BirthdayMath {
    /** Nächster Geburtstag ab [from] (einschließlich). Wer am 29.02. geboren ist, feiert sonst am 28.02. */
    fun next(birthday: LocalDate, from: LocalDate): LocalDate {
        var years = maxOf(0, from.year - birthday.year).toLong()
        var next = birthday.plusYears(years)
        while (next.isBefore(from)) next = birthday.plusYears(++years)
        return next
    }

    /** Geburtstage, die genau auf [day] fallen; [title] ist der Name, [value] das neue Alter. */
    fun milestonesOn(people: List<Person>, day: LocalDate, name: (Person) -> String = { it.name }): List<Milestone> =
        people.mapNotNull { p ->
            val b = p.birthday ?: return@mapNotNull null
            if (!day.isAfter(b) || next(b, day) != day) return@mapNotNull null
            Milestone(MilestoneKind.BIRTHDAY, (day.year - b.year).toLong(), day, name(p))
        }

    /** Die nächsten Geburtstage nach [today] (exklusiv), nach Datum sortiert. */
    fun upcoming(people: List<Person>, today: LocalDate, count: Int = 4, name: (Person) -> String = { it.name }): List<Milestone> =
        people.mapNotNull { p ->
            val b = p.birthday ?: return@mapNotNull null
            val next = next(b, today.plusDays(1))
            if (next == b) return@mapNotNull null
            Milestone(MilestoneKind.BIRTHDAY, (next.year - b.year).toLong(), next, name(p))
        }
            .sortedBy { it.date }
            .take(count)

    /**
     * Tag, ab dem [person] die Hälfte des Lebens mit der Beziehung ab [start] verbracht hat:
     * dann ist die gemeinsame Zeit so lang wie die Zeit davor. null ohne Geburtstag vor [start].
     */
    fun halfLife(person: Person, start: LocalDate): LocalDate? {
        val b = person.birthday?.takeIf { it.isBefore(start) } ?: return null
        return start.plusDays(daysBetween(b, start))
    }

    /** „Halbes Leben zusammen“, das genau auf [day] fällt; [title] ist der Name. */
    fun halfLifeOn(people: List<Person>, start: LocalDate, day: LocalDate, name: (Person) -> String = { it.name }): List<Milestone> =
        people.mapNotNull { p ->
            halfLife(p, start)?.takeIf { it == day }?.let { Milestone(MilestoneKind.HALF_LIFE, 0, it, name(p)) }
        }

    /** Die nächsten „Halbes Leben zusammen“ nach [today] (exklusiv), nach Datum sortiert. */
    fun halfLifeUpcoming(people: List<Person>, start: LocalDate, today: LocalDate, name: (Person) -> String = { it.name }): List<Milestone> =
        people.mapNotNull { p ->
            halfLife(p, start)?.takeIf { it.isAfter(today) }?.let { Milestone(MilestoneKind.HALF_LIFE, 0, it, name(p)) }
        }.sortedBy { it.date }
}
