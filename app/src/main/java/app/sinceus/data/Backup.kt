package app.sinceus.data

import kotlinx.datetime.LocalDate
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

/** Aufbau der Sicherungsdatei (ZIP): backup.json plus die Fotos in photos/, slides/ und moments/. */
object Backup {
    const val MIME = "application/zip"
    const val JSON = BackupReader.JSON
    const val PHOTOS = BackupReader.PHOTOS
    const val SLIDES = BackupReader.SLIDES
    const val MOMENTS = BackupReader.MOMENTS
    val FOLDERS = setOf(PHOTOS, SLIDES, MOMENTS)

    /** Größte erlaubte backup.json, schützt vor kaputten oder untergeschobenen Dateien */
    private const val MAX_JSON_BYTES = BackupReader.MAX_JSON_BYTES

    fun fileName(today: LocalDate) = "since-us-backup-$today.zip"

    /** Nur einfache Dateinamen ohne Ordner oder „..“, damit nichts außerhalb des App-Speichers landet */
    fun isSafeName(name: String) = BackupReader.isSafeName(name)

    /** Größtes erlaubtes Foto in einer Sicherung oder Abgleich-Datei; verkleinerte Fotos sind weit darunter */
    const val MAX_PHOTO_BYTES = BackupReader.MAX_PHOTO_BYTES

    /** So viel Platz bleibt beim Einspielen immer frei, damit das Handy nicht volläuft */
    private const val KEEP_FREE_BYTES = 200L * 1024 * 1024

    /** Wie viel eine Sicherung beim Einspielen insgesamt in [dir] schreiben darf */
    fun budget(dir: File): Long = (dir.usableSpace - KEEP_FREE_BYTES).coerceAtLeast(0)

    /**
     * Kopiert höchstens [max] Bytes und wirft, wenn es mehr sind. Schützt vor kaputten oder
     * präparierten Dateien, die beim Einspielen sonst den Speicher füllen könnten.
     * Liefert die Zahl der kopierten Bytes.
     */
    internal fun copyLimited(input: InputStream, out: OutputStream, max: Long): Long {
        val buffer = ByteArray(8192)
        var total = 0L
        while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            total += n
            if (total > max) throw IOException("file too large")
            out.write(buffer, 0, n)
        }
        return total
    }

    /**
     * Verschiebt [source] nach [target] und ersetzt eine vorhandene Datei. Im selben Speicher braucht
     * das keinen zusätzlichen Platz. Klappt das Umbenennen nicht, wird kopiert und das Original gelöscht.
     */
    internal fun move(source: File, target: File) {
        target.parentFile?.mkdirs()
        if (target.exists()) target.delete()
        if (source.renameTo(target)) return
        source.copyTo(target, overwrite = true)
        source.delete()
    }

    internal fun readLimited(input: InputStream): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            out.write(buffer, 0, n)
            if (out.size() > MAX_JSON_BYTES) throw IOException("backup.json too large")
        }
        return out.toByteArray()
    }
}

/**
 * Wandelt die Daten in das JSON der Sicherung um und zurück. Fotos stehen darin nur mit
 * Dateinamen, die Pfade im App-Speicher setzt erst die Wiederherstellung.
 */
object BackupCodec {
    private const val APP = BackupReader.APP
    /** 2 = mit Menschen und Beziehungen (Poly-Modus), 1 = nur zwei Namen und ein Datum */
    const val FORMAT = BackupReader.FORMAT

    fun encode(s: LoveSettings): String = JSONObject()
        .put("app", APP)
        .put("format", FORMAT)
        .put("people", JSONArray(PeopleCodec.encodePeople(s.people)))
        .put("relationships", JSONArray(PeopleCodec.encodeRelationships(s.relationships)))
        .put("selected", s.selected)
        .put("widgetRelationship", s.widgetRelationship)
        .put("discreet", s.discreet)
        .put("photo", s.photoPath?.let { File(it).name } ?: JSONObject.NULL)
        .put("preset", s.presetIndex)
        .put("focusX", s.focusX.toDouble())
        .put("focusY", s.focusY.toDouble())
        .put("zoom", s.zoom.toDouble())
        .put("notifications", s.notificationsEnabled)
        .put("notifyHour", s.notifyHour)
        .put("notifyMinute", s.notifyMinute)
        .put("remindBefore", s.remindBefore)
        .put("font", s.font)
        .put("colors", s.colors)
        .put("homePage", s.homePage)
        .put("updateCheck", s.updateCheck)
        .put("showMoments", s.showMoments)
        .put("showLive", s.showLive)
        .put("showFacts", s.showFacts)
        .put("hiddenFacts", JSONArray().apply { s.hiddenFacts.forEach { put(it.name) } })
        .put("celebrate", s.celebrate)
        .put("showRecap", s.showRecap)
        .put("newestFirst", s.newestFirst)
        .put("tagIcons", JSONObject().apply { s.tagIcons.forEach { (k, v) -> put(k, v) } })
        .put("relationPhotos", JSONObject(RelationPhotoCodec.encode(s.relationPhotos) { File(it).name }))
        .put("momentsPhoto", s.momentsPhoto)
        .put("momentsPhotoStrength", s.momentsPhotoStrength.toDouble())
        .put("momentsHearts", s.momentsHearts)
        .put("relationCards", s.relationCards)
        .put("showChangelog", s.showChangelog)
        .put("slides", JSONArray().apply { s.slides.forEach { put(File(it).name) } })
        .put(
            "moments",
            JSONArray(MomentCodec.encode(s.moments.map { m -> m.mapPhotos { File(it).name } })),
        )
        .toString(2)

    /** Liest eine Sicherung; wirft eine Exception, wenn es keine (passende) Sicherung von Since Us ist. */
    fun decode(json: String): LoveSettings {
        // Menschen, Beziehungen und Momente liest der gemeinsame Teil, den auch andere Plattformen nutzen
        val core = BackupReader.decode(json)
        val o = JSONObject(json)
        val d = LoveSettings()
        val slides = o.optJSONArray("slides")
        return LoveSettings(
            people = core.people,
            relationships = core.relationships,
            selected = core.selected,
            widgetRelationship = o.optString("widgetRelationship").takeIf { id -> core.relationships.any { it.id == id } }.orEmpty(),
            discreet = core.discreet,
            photoPath = core.photo,
            presetIndex = o.optInt("preset", d.presetIndex),
            notificationsEnabled = o.optBoolean("notifications", d.notificationsEnabled),
            notifyHour = o.optInt("notifyHour", d.notifyHour).coerceIn(0, 23),
            notifyMinute = o.optInt("notifyMinute", d.notifyMinute).coerceIn(0, 59),
            remindBefore = o.optInt("remindBefore", d.remindBefore).takeIf { it in REMIND_OPTIONS } ?: 0,
            font = o.optString("font", d.font).take(40),
            colors = o.optString("colors", d.colors).take(40),
            focusX = o.optDouble("focusX", d.focusX.toDouble()).toFloat().coerceIn(-1f, 1f),
            focusY = o.optDouble("focusY", d.focusY.toDouble()).toFloat().coerceIn(-1f, 1f),
            zoom = o.optDouble("zoom", d.zoom.toDouble()).toFloat().coerceIn(1f, 4f),
            onboardingDone = true,
            homePage = o.optInt("homePage", d.homePage).coerceAtLeast(0),
            updateCheck = o.optBoolean("updateCheck", d.updateCheck),
            moments = core.moments,
            showMoments = o.optBoolean("showMoments", d.showMoments),
            showLive = o.optBoolean("showLive", d.showLive),
            showFacts = o.optBoolean("showFacts", d.showFacts),
            hiddenFacts = o.optJSONArray("hiddenFacts")
                ?.let { a -> FunFacts.holidaysOf((0 until a.length()).map { a.optString(it) }) }
                ?: d.hiddenFacts,
            celebrate = o.optBoolean("celebrate", d.celebrate),
            showRecap = o.optBoolean("showRecap", d.showRecap),
            newestFirst = o.optBoolean("newestFirst", d.newestFirst),
            tagIcons = o.optJSONObject("tagIcons")
                ?.let { j -> j.keys().asSequence().mapNotNull { k -> j.optString(k).takeIf { it.isNotBlank() }?.let { MomentTags.key(k) to it } }.toMap() }
                ?: d.tagIcons,
            relationPhotos = RelationPhotoCodec.decode(o.optJSONObject("relationPhotos")?.toString()) { BackupReader.fileName(it) }
                .filterKeys { id -> core.relationships.any { it.id == id } },
            momentsPhoto = o.optBoolean("momentsPhoto", d.momentsPhoto),
            momentsPhotoStrength = o.optDouble("momentsPhotoStrength", d.momentsPhotoStrength.toDouble()).toFloat().coerceIn(0.1f, 0.6f),
            momentsHearts = o.optBoolean("momentsHearts", d.momentsHearts),
            relationCards = o.optBoolean("relationCards", d.relationCards),
            showChangelog = o.optBoolean("showChangelog", d.showChangelog),
            slides = (0 until (slides?.length() ?: 0))
                .mapNotNull { BackupReader.fileName(slides?.optString(it)) }
                .distinct()
                .take(MAX_SLIDES),
        )
    }
}

/** Liste von Dateipfaden als JSON-Text, für die Diashow-Fotos */
object PathListCodec {
    fun encode(paths: List<String>): String = JSONArray().apply { paths.forEach { put(it) } }.toString()

    fun decode(json: String?): List<String> {
        if (json.isNullOrBlank()) return emptyList()
        val array = runCatching { JSONArray(json) }.getOrNull() ?: return emptyList()
        return (0 until array.length()).mapNotNull { array.optString(it).ifBlank { null } }
    }
}
