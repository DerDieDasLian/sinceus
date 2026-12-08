package app.sinceus.data

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/**
 * Der Teil einer Sicherung, den jede Version von Since Us lesen kann: Menschen, Beziehungen und
 * Momente. Fotos stehen hier nur als Dateinamen, ohne Ordner. Einstellungen wie Schrift oder
 * Mitteilungen liest die Android-App selbst dazu.
 */
data class BackupCore(
    val people: List<Person>,
    val relationships: List<Relationship>,
    /** Auf der Startseite gezeigte Beziehung, [ALL_RELATIONSHIPS] = alle zusammen */
    val selected: String,
    /** Momente nach Datum sortiert, Fotos als Dateinamen im Ordner [BackupReader.MOMENTS] */
    val moments: List<Moment>,
    /** Foto der Startseite als Dateiname im Ordner [BackupReader.PHOTOS], null = keins */
    val photo: String?,
    /** Diskreter Modus: nur Anfangsbuchstaben statt Namen */
    val discreet: Boolean,
)

/** Liest die Sicherungsdatei (ZIP mit backup.json und den Fotos) auf allen Plattformen. */
object BackupReader {
    const val APP = "app.sinceus"

    /** 2 = mit Menschen und Beziehungen (Poly-Modus), 1 = nur zwei Namen und ein Datum */
    const val FORMAT = 2

    const val JSON = "backup.json"
    const val PHOTOS = "photos"
    const val SLIDES = "slides"
    const val MOMENTS = "moments"

    /** Größte erlaubte backup.json, schützt vor kaputten oder untergeschobenen Dateien */
    const val MAX_JSON_BYTES = 5 * 1024 * 1024

    /** Größtes erlaubtes Foto in einer Sicherung oder Abgleich-Datei; verkleinerte Fotos sind weit darunter */
    const val MAX_PHOTO_BYTES = 50L * 1024 * 1024

    private val SAFE_NAME = Regex("[A-Za-z0-9_-][A-Za-z0-9._-]{0,127}")

    /** Nur einfache Dateinamen ohne Ordner oder „..“, damit nichts außerhalb des App-Speichers landet */
    fun isSafeName(name: String) = SAFE_NAME.matches(name) && name != "." && name != ".."

    /** Liest backup.json aus [zip]; wirft eine Exception, wenn es keine (passende) Sicherung ist. */
    fun read(zip: ZipReader, today: LocalDate = LocalDate.now()): BackupCore {
        val json = zip.read(JSON, MAX_JSON_BYTES.toLong()) ?: throw IllegalArgumentException("no backup.json")
        return decode(json.decodeToString(), today)
    }

    /** Liest backup.json; wirft eine Exception, wenn es keine (passende) Sicherung von Since Us ist. */
    fun decode(json: String, today: LocalDate = LocalDate.now()): BackupCore {
        val o = parseObject(json)
        require(o.optString("app") == APP) { "not a Since Us backup" }
        require(o.optInt("format", 0) in 1..FORMAT) { "unsupported backup format" }
        val people: List<Person>
        val relationships: List<Relationship>
        if (o.has("people")) {
            people = PeopleCodec.decodePeople(o.optArray("people")?.toString()).orEmpty()
            relationships = PeopleCodec.decodeRelationships(o.optArray("relationships")?.toString()).orEmpty()
        } else {
            // Format 1: ein Paar
            people = listOf(
                Person(PeopleCodec.FIRST_ID, o.optString("name1").trim()),
                Person(PeopleCodec.SECOND_ID, o.optString("name2").trim()),
            )
            relationships = listOf(
                Relationship(
                    PeopleCodec.MAIN_ID,
                    listOf(PeopleCodec.FIRST_ID, PeopleCodec.SECOND_ID),
                    LocalDate.ofEpochDay(o.getLong("startDate")),
                    if (o.isNull("startTime")) null else LocalTime.ofSecondOfDay(o.getLong("startTime")),
                ),
            )
        }
        require(people.size >= 2 && people.all { it.name.isNotEmpty() }) { "names missing" }
        require(relationships.any { r -> r.members.count { id -> people.any { it.id == id } } >= 2 }) { "relationship missing" }
        val (cleanPeople, cleanRelationships) = PeopleCodec.sanitize(people, relationships, today)
        val selected = o.optString("selected")
            .takeIf { id -> id == ALL_RELATIONSHIPS || cleanRelationships.any { it.id == id } }
            ?: cleanRelationships.first().id
        return BackupCore(
            people = cleanPeople,
            relationships = cleanRelationships,
            selected = selected,
            moments = MomentCodec.decode(o.optArray("moments")?.toString())
                .map { m -> m.mapPhotos { fileName(it) } }
                .sortedBy { it.date },
            photo = if (o.isNull("photo")) null else fileName(o.optString("photo")),
            discreet = o.optBoolean("discreet", false),
        )
    }

    /** Dateiname aus der Sicherung, null wenn er unsicher ist */
    fun fileName(value: String?): String? = value?.takeIf { isSafeName(it) }
}
