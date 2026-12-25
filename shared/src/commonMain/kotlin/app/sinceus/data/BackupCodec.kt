package app.sinceus.data

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Wandelt die Daten in das JSON der Sicherung um und zurück, auf allen Plattformen gleich.
 * Fotos stehen darin nur mit Dateinamen, die Pfade im App-Speicher setzt erst die Wiederherstellung.
 */
object BackupCodec {
    private const val APP = BackupReader.APP

    /** 2 = mit Menschen und Beziehungen (Poly-Modus), 1 = nur zwei Namen und ein Datum */
    const val FORMAT = BackupReader.FORMAT

    @OptIn(ExperimentalSerializationApi::class)
    private val pretty = Json {
        prettyPrint = true
        prettyPrintIndent = "  "
    }

    private fun name(path: String) = path.substringAfterLast('/')

    fun encode(s: LoveSettings): String = pretty.encodeToString(
        kotlinx.serialization.json.JsonObject.serializer(),
        buildJsonObject {
            put("app", APP)
            put("format", FORMAT)
            put("people", parseArray(PeopleCodec.encodePeople(s.people)))
            put("relationships", parseArray(PeopleCodec.encodeRelationships(s.relationships)))
            put("selected", s.selected)
            put("widgetRelationship", s.widgetRelationship)
            put("discreet", s.discreet)
            put("photo", s.photoPath?.let { JsonPrimitive(name(it)) } ?: JsonNull)
            put("preset", s.presetIndex)
            put("focusX", s.focusX.toDouble())
            put("focusY", s.focusY.toDouble())
            put("zoom", s.zoom.toDouble())
            put("notifications", s.notificationsEnabled)
            put("notifyHour", s.notifyHour)
            put("notifyMinute", s.notifyMinute)
            put("remindBefore", s.remindBefore)
            put("font", s.font)
            put("colors", s.colors)
            put("homePage", s.homePage)
            put("updateCheck", s.updateCheck)
            put("showMoments", s.showMoments)
            put("showLive", s.showLive)
            put("showFacts", s.showFacts)
            put("hiddenFacts", stringArray(s.hiddenFacts.map { it.name }))
            put("celebrate", s.celebrate)
            put("showRecap", s.showRecap)
            put("newestFirst", s.newestFirst)
            put("tagIcons", buildJsonObject { s.tagIcons.forEach { (k, v) -> put(k, v) } })
            put("relationPhotos", parseObject(RelationPhotoCodec.encode(s.relationPhotos) { name(it) }))
            put("momentsPhoto", s.momentsPhoto)
            put("momentsPhotoStrength", s.momentsPhotoStrength.toDouble())
            put("momentsHearts", s.momentsHearts)
            put("relationCards", s.relationCards)
            put("expressive", s.expressive)
            put("showChangelog", s.showChangelog)
            put("slides", stringArray(s.slides.map { name(it) }))
            put("moments", parseArray(MomentCodec.encode(s.moments.map { m -> m.mapPhotos { name(it) } })))
        },
    )

    /** Liest eine Sicherung; wirft eine Exception, wenn es keine (passende) Sicherung von Since Us ist. */
    fun decode(json: String): LoveSettings {
        // Menschen, Beziehungen und Momente liest BackupReader, den auch die Vorschau nutzt
        val core = BackupReader.decode(json)
        val o = parseObject(json)
        val d = LoveSettings()
        val slides: JsonArray? = o.optArray("slides")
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
            hiddenFacts = o.optArray("hiddenFacts")
                ?.let { a -> FunFacts.holidaysOf(a.indices.map { a.optString(it) }) }
                ?: d.hiddenFacts,
            celebrate = o.optBoolean("celebrate", d.celebrate),
            showRecap = o.optBoolean("showRecap", d.showRecap),
            newestFirst = o.optBoolean("newestFirst", d.newestFirst),
            tagIcons = o.optObject("tagIcons")
                ?.let { j -> j.keys.mapNotNull { k -> j.optString(k).takeIf { it.isNotBlank() }?.let { MomentTags.key(k) to it } }.toMap() }
                ?: d.tagIcons,
            relationPhotos = RelationPhotoCodec.decode(o.optObject("relationPhotos")?.toString()) { BackupReader.fileName(it) }
                .filterKeys { id -> core.relationships.any { it.id == id } },
            momentsPhoto = o.optBoolean("momentsPhoto", d.momentsPhoto),
            momentsPhotoStrength = o.optDouble("momentsPhotoStrength", d.momentsPhotoStrength.toDouble()).toFloat().coerceIn(0.1f, 0.6f),
            momentsHearts = o.optBoolean("momentsHearts", d.momentsHearts),
            relationCards = o.optBoolean("relationCards", d.relationCards),
            expressive = o.optBoolean("expressive", d.expressive),
            showChangelog = o.optBoolean("showChangelog", d.showChangelog),
            slides = (0 until (slides?.size ?: 0))
                .mapNotNull { BackupReader.fileName(slides?.optString(it)) }
                .distinct()
                .take(MAX_SLIDES),
        )
    }
}
