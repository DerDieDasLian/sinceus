package app.sinceus.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Namen der gespeicherten Werte. Nie ändern, sonst sind gespeicherte Daten weg. */
object StoreKeys {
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
fun Preferences.model(): Pair<List<Person>, List<Relationship>> {
    val start = this[StoreKeys.start]?.let { LocalDate.ofEpochDay(it) } ?: LocalDate.now()
    val people = PeopleCodec.decodePeople(this[StoreKeys.people]) ?: listOf(
        Person(PeopleCodec.FIRST_ID, this[StoreKeys.name1].orEmpty()),
        Person(PeopleCodec.SECOND_ID, this[StoreKeys.name2].orEmpty()),
    )
    val relationships = PeopleCodec.decodeRelationships(this[StoreKeys.relationships]) ?: listOf(
        Relationship(
            PeopleCodec.MAIN_ID,
            listOf(PeopleCodec.FIRST_ID, PeopleCodec.SECOND_ID),
            start,
            this[StoreKeys.startTime]?.let { LocalTime.ofSecondOfDay(it.toLong()) },
        ),
    )
    return PeopleCodec.sanitize(people, relationships, start)
}

/**
 * Schreibt Menschen und Beziehungen. Mit [stamp] bekommen geänderte Angaben einen neuen Zeitstempel
 * für den Abgleich; beim Übernehmen von Abgleich oder Sicherung bleiben die mitgebrachten Zeitstempel.
 */
fun MutablePreferences.writeModel(people: List<Person>, relationships: List<Relationship>, stamp: Boolean = true) {
    val (cleanPeople, cleanRelationships) = PeopleCodec.sanitize(people, relationships, LocalDate.now())
    val (p, r) = if (stamp) {
        val (oldPeople, oldRelationships) = model()
        PeopleCodec.stamp(oldPeople, oldRelationships, cleanPeople, cleanRelationships, nowMillis())
    } else {
        cleanPeople to cleanRelationships
    }
    this[StoreKeys.people] = PeopleCodec.encodePeople(p)
    this[StoreKeys.relationships] = PeopleCodec.encodeRelationships(r)
    // Die alten Einträge stehen jetzt in den neuen
    remove(StoreKeys.name1)
    remove(StoreKeys.name2)
    remove(StoreKeys.start)
    remove(StoreKeys.startTime)
}

/**
 * Liest und schreibt alle Einstellungen und Daten, auf jeder Plattform gleich.
 * [exists] prüft, ob eine Fotodatei noch da ist; [versionCode] ist die Version der App.
 * Was Dateien oder Fotos kopiert, ergänzt die jeweilige App (Android: LoveRepository).
 */
open class LoveStore(
    protected val dataStore: DataStore<Preferences>,
    private val versionCode: Int,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val exists: (String) -> Boolean,
) {
    /** Liest im Hintergrund: Momente-JSON entpacken und Fotos prüfen soll den Bildschirm nie bremsen */
    val settings: Flow<LoveSettings> = dataStore.data.map { it.toSettings() }.flowOn(dispatcher)

    suspend fun current(): LoveSettings = settings.first()

    private fun Preferences.toSettings(): LoveSettings {
        val d = LoveSettings()
        val (people, relationships) = model()
        return LoveSettings(
            people = people,
            relationships = relationships,
            selected = this[StoreKeys.selected]
                ?.takeIf { id -> id == ALL_RELATIONSHIPS || relationships.any { it.id == id } }
                ?: relationships.first().id,
            widgetRelationship = this[StoreKeys.widgetRelationship].orEmpty(),
            discreet = this[StoreKeys.discreet] ?: false,
            photoPath = this[StoreKeys.photo]?.takeIf { exists(it) },
            presetIndex = this[StoreKeys.preset] ?: d.presetIndex,
            notificationsEnabled = this[StoreKeys.notify] ?: d.notificationsEnabled,
            notifyHour = this[StoreKeys.notifyHour] ?: d.notifyHour,
            notifyMinute = this[StoreKeys.notifyMinute] ?: d.notifyMinute,
            remindBefore = this[StoreKeys.remindBefore] ?: d.remindBefore,
            font = this[StoreKeys.font] ?: d.font,
            colors = this[StoreKeys.colors] ?: d.colors,
            focusX = this[StoreKeys.focusX] ?: d.focusX,
            focusY = this[StoreKeys.focusY] ?: d.focusY,
            zoom = this[StoreKeys.zoom] ?: d.zoom,
            onboardingDone = this[StoreKeys.onboardingDone] ?: d.onboardingDone,
            homePage = this[StoreKeys.homePage] ?: d.homePage,
            updateCheck = this[StoreKeys.updateCheck] ?: d.updateCheck,
            updateVersion = this[StoreKeys.updateVersion],
            updateUrl = this[StoreKeys.updateUrl],
            updateApkUrl = this[StoreKeys.updateApkUrl],
            moments = MomentCodec.decode(this[StoreKeys.moments]).sortedBy { it.date },
            showMoments = this[StoreKeys.showMoments] ?: d.showMoments,
            showLive = this[StoreKeys.showLive] ?: d.showLive,
            showFacts = this[StoreKeys.showFacts] ?: d.showFacts,
            hiddenFacts = this[StoreKeys.hiddenFacts]?.let(FunFacts::holidaysOf) ?: d.hiddenFacts,
            celebrate = this[StoreKeys.celebrate] ?: d.celebrate,
            showRecap = this[StoreKeys.showRecap] ?: d.showRecap,
            slides = PathListCodec.decode(this[StoreKeys.slides]).filter { exists(it) },
            changelogSeen = this[StoreKeys.changelogSeen] ?: d.changelogSeen,
            showChangelog = this[StoreKeys.showChangelog] ?: d.showChangelog,
            newestFirst = this[StoreKeys.newestFirst] ?: d.newestFirst,
            tagIcons = TagIcons.decode(this[StoreKeys.tagIcons]),
            relationPhotos = RelationPhotoCodec.decode(this[StoreKeys.relationPhotos]) { p -> p.takeIf { exists(it) } },
            momentsPhoto = this[StoreKeys.momentsPhoto] ?: d.momentsPhoto,
            momentsPhotoStrength = this[StoreKeys.momentsPhotoStrength] ?: d.momentsPhotoStrength,
            momentsHearts = this[StoreKeys.momentsHearts] ?: d.momentsHearts,
            relationCards = this[StoreKeys.relationCards] ?: d.relationCards,
        )
    }

    /**
     * Namen aus der Einrichtung: bestehende Menschen behalten ihre ID (und Pronomen), weitere kommen
     * dazu, überzählige fallen weg. Gibt es nur eine Beziehung, gehören alle Genannten dazu.
     */
    suspend fun setNames(names: List<String>) = dataStore.edit { prefs ->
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
    suspend fun setStartDate(date: LocalDate) = dataStore.edit { prefs ->
        val (people, relationships) = prefs.model()
        prefs.writeModel(people, listOf(relationships[0].copy(startDate = date)) + relationships.drop(1))
    }

    /** Uhrzeit der ersten Beziehung (aus der Einrichtung) */
    suspend fun setStartTime(time: LocalTime?) = dataStore.edit { prefs ->
        val (people, relationships) = prefs.model()
        prefs.writeModel(people, listOf(relationships[0].copy(startTime = time)) + relationships.drop(1))
    }

    /** Neuer oder geänderter Mensch */
    suspend fun savePerson(person: Person) = dataStore.edit { prefs ->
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
    /**
     * Entfernt einen Menschen. Beziehungen, in denen danach keine zwei Menschen mehr sind, enden
     * mit (samt eigenem Foto); die letzte Beziehung nie, siehe [LoveSettings.canRemovePerson].
     */
    suspend fun deletePerson(id: String) {
        val s = current()
        if (!s.canRemovePerson(id)) return
        s.endingWithout(id).forEach { endRelationship(it.id) }
        dataStore.edit { prefs ->
            val (people, relationships) = prefs.model()
            if (people.size <= 2) return@edit
            prefs.writeModel(people.filterNot { it.id == id }, relationships)
        }
    }

    /** Beendet eine Beziehung beim Entfernen eines Menschen; die Apps räumen dabei auch Fotos weg */
    protected open suspend fun endRelationship(id: String) {
        deleteRelationshipData(id)
    }

    /** Neue oder geänderte Beziehung */
    suspend fun saveRelationship(relationship: Relationship) = dataStore.edit { prefs ->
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

    protected suspend fun deleteRelationshipData(id: String) = dataStore.edit { prefs ->
        val (people, relationships) = prefs.model()
        if (relationships.size <= 1) return@edit
        prefs.writeModel(people, relationships.filterNot { it.id == id })
        prefs[StoreKeys.moments] = MomentCodec.encode(
            MomentCodec.decode(prefs[StoreKeys.moments]).map { if (it.relationshipId == id) it.copy(relationshipId = null) else it },
        )
        if (prefs[StoreKeys.selected] == id) prefs.remove(StoreKeys.selected)
        if (prefs[StoreKeys.widgetRelationship] == id) prefs.remove(StoreKeys.widgetRelationship)
    }

    suspend fun setSelected(id: String) = dataStore.edit { it[StoreKeys.selected] = id }

    suspend fun setWidgetRelationship(id: String) = dataStore.edit { it[StoreKeys.widgetRelationship] = id }

    suspend fun setDiscreet(on: Boolean) = dataStore.edit { it[StoreKeys.discreet] = on }

    suspend fun setShowMoments(show: Boolean) = dataStore.edit { it[StoreKeys.showMoments] = show }

    suspend fun setShowLive(show: Boolean) = dataStore.edit { it[StoreKeys.showLive] = show }

    suspend fun setShowFacts(show: Boolean) = dataStore.edit { it[StoreKeys.showFacts] = show }

    suspend fun setHiddenFacts(hidden: Set<FunFacts.Kind>) =
        dataStore.edit { it[StoreKeys.hiddenFacts] = hidden.map { k -> k.name }.toSet() }

    suspend fun setCelebrate(on: Boolean) = dataStore.edit { it[StoreKeys.celebrate] = on }

    suspend fun setShowRecap(show: Boolean) = dataStore.edit { it[StoreKeys.showRecap] = show }

    /**
     * Schlagwort bearbeiten (Issues #120 und #121): [from] wird in allen Momenten zu [to] (leer = bleibt),
     * und es bekommt das Symbol [icon] (null = keins). Beides in einem Schritt.
     */
    suspend fun editTag(from: String, to: String, icon: String?) = dataStore.edit { prefs ->
        val name = to.trim().ifEmpty { from }
        if (name != from) {
            val now = nowMillis()
            prefs[StoreKeys.moments] = MomentCodec.encode(MomentTags.rename(MomentCodec.decode(prefs[StoreKeys.moments]), from, name, now))
        }
        val icons = TagIcons.decode(prefs[StoreKeys.tagIcons]) - MomentTags.key(from) - MomentTags.key(name)
        prefs[StoreKeys.tagIcons] = TagIcons.encode(if (icon.isNullOrBlank()) icons else icons + (MomentTags.key(name) to icon))
    }

    /** Nimmt ein Schlagwort aus allen Momenten, die Momente selbst bleiben (Issue #120) */
    suspend fun deleteTag(tag: String) = dataStore.edit { prefs ->
        val now = nowMillis()
        prefs[StoreKeys.moments] = MomentCodec.encode(MomentTags.remove(MomentCodec.decode(prefs[StoreKeys.moments]), tag, now))
        prefs[StoreKeys.tagIcons] = TagIcons.encode(TagIcons.decode(prefs[StoreKeys.tagIcons]) - MomentTags.key(tag))
    }

    /**
     * Speichert das Ergebnis eines Abgleichs. Zusammengeführt wird dabei noch einmal mit dem Stand,
     * der in diesem Augenblick gespeichert ist. So geht nichts verloren, was während des Abgleichs
     * gespeichert oder gelöscht wurde (zum Beispiel ein neuer Moment, während der Ordner-Abgleich läuft).
     *
     * [prepared] sind die übernommenen Momente aus einem ersten Durchgang, ihre Fotos liegen schon
     * im App-Speicher. Liefert das Ergebnis und die Fotos, die danach kein Moment mehr braucht;
     * die darf die App löschen.
     */
    protected suspend fun commitSync(
        remote: app.sinceus.data.sync.SyncData,
        prepared: Map<String, Moment>,
    ): Pair<app.sinceus.data.sync.MergeResult, Set<String>> {
        var outcome: app.sinceus.data.sync.MergeResult? = null
        var unused = emptySet<String>()
        dataStore.edit { prefs ->
            val (people, relationships) = prefs.model()
            val moments = MomentCodec.decode(prefs[StoreKeys.moments])
            val result = app.sinceus.data.sync.SyncMerge.merge(
                people,
                relationships,
                moments,
                decodeDeleted(prefs[StoreKeys.deleted]),
                remote,
                nowMillis(),
            )
            val takenIds = result.taken.map { it.id }.toSet()
            // Ohne vorbereitete Fotos (sollte nicht vorkommen) lieber ohne Fotos als mit kaputten Pfaden
            val final = result.moments.map { m -> if (m.id in takenIds) prepared[m.id] ?: m.mapPhotos { null } else m }
            val keep = final.flatMap { it.photos }.toSet()
            unused = (moments.flatMap { it.photos } + prepared.values.flatMap { it.photos }).filter { it !in keep }.toSet()
            prefs.writeModel(result.people, result.relationships, stamp = false)
            prefs[StoreKeys.moments] = MomentCodec.encode(final)
            prefs[StoreKeys.deleted] = encodeDeleted(result.deleted)
            outcome = result.copy(moments = final)
        }
        return checkNotNull(outcome) to unused
    }

    /** Merker gelöschter Momente: ID und Zeitpunkt */
    protected fun decodeDeleted(json: String?): Map<String, Long> {
        val o = json?.let { runCatching { parseObject(it) }.getOrNull() } ?: return emptyMap()
        return o.keys.associateWith { o.optLong(it) }
    }

    protected fun encodeDeleted(map: Map<String, Long>): String =
        buildJsonObject { map.forEach { (id, time) -> put(id, time) } }.toString()

    /** Ändert die eigenen Fotos der Beziehungen in einem Schritt */
    protected suspend fun editRelationPhotos(f: (Map<String, RelationPhoto>) -> Map<String, RelationPhoto>) =
        dataStore.edit { prefs ->
            prefs[StoreKeys.relationPhotos] = RelationPhotoCodec.encode(f(RelationPhotoCodec.decode(prefs[StoreKeys.relationPhotos]) { it }))
        }

    suspend fun setRelationFrame(target: String, focusX: Float, focusY: Float, zoom: Float) = editRelationPhotos { map ->
        val r = map[target] ?: return@editRelationPhotos map
        map + (target to r.copy(focusX = focusX, focusY = focusY, zoom = zoom))
    }

    suspend fun setMomentsPhoto(on: Boolean) = dataStore.edit { it[StoreKeys.momentsPhoto] = on }

    suspend fun setMomentsPhotoStrength(value: Float) =
        dataStore.edit { it[StoreKeys.momentsPhotoStrength] = value.coerceIn(0.1f, 0.6f) }

    suspend fun setMomentsHearts(on: Boolean) = dataStore.edit { it[StoreKeys.momentsHearts] = on }

    suspend fun setRelationCards(on: Boolean) = dataStore.edit { it[StoreKeys.relationCards] = on }

    suspend fun setNotifications(enabled: Boolean) = dataStore.edit {
        it[StoreKeys.notify] = enabled
    }

    suspend fun setNotifyTime(hour: Int, minute: Int) = dataStore.edit {
        it[StoreKeys.notifyHour] = hour
        it[StoreKeys.notifyMinute] = minute
    }

    suspend fun setPhotoFrame(focusX: Float, focusY: Float, zoom: Float) = dataStore.edit {
        it[StoreKeys.focusX] = focusX
        it[StoreKeys.focusY] = focusY
        it[StoreKeys.zoom] = zoom
    }

    suspend fun setOnboardingDone(done: Boolean) = dataStore.edit {
        it[StoreKeys.onboardingDone] = done
        // Wer gerade erst eingerichtet hat, braucht keine Neuigkeiten zu dieser Version
        if (done && it[StoreKeys.changelogSeen] == null) it[StoreKeys.changelogSeen] = versionCode
    }

    /**
     * Ersetzt alle Daten durch [restored], z. B. aus einer Sicherung. Fotopfade müssen schon auf
     * Dateien im App-Speicher zeigen; die kopiert jede Plattform vorher selbst.
     */
    suspend fun replaceAll(restored: LoveSettings) = dataStore.edit { p ->
        // Merker für schon verschickte Mitteilungen behalten, damit nichts doppelt kommt
        val lastNotified = p[StoreKeys.lastNotified]
        p.clear()
        lastNotified?.let { p[StoreKeys.lastNotified] = it }
        p.writeModel(restored.people, restored.relationships, stamp = false)
        p[StoreKeys.selected] = restored.selected
        if (restored.widgetRelationship.isNotEmpty()) p[StoreKeys.widgetRelationship] = restored.widgetRelationship
        p[StoreKeys.discreet] = restored.discreet
        restored.photoPath?.let { p[StoreKeys.photo] = it }
        p[StoreKeys.preset] = restored.presetIndex
        p[StoreKeys.notify] = restored.notificationsEnabled
        p[StoreKeys.notifyHour] = restored.notifyHour
        p[StoreKeys.notifyMinute] = restored.notifyMinute
        p[StoreKeys.remindBefore] = restored.remindBefore
        p[StoreKeys.font] = restored.font
        p[StoreKeys.colors] = restored.colors
        p[StoreKeys.focusX] = restored.focusX
        p[StoreKeys.focusY] = restored.focusY
        p[StoreKeys.zoom] = restored.zoom
        p[StoreKeys.onboardingDone] = true
        if (p[StoreKeys.changelogSeen] == null) p[StoreKeys.changelogSeen] = versionCode
        p[StoreKeys.homePage] = restored.homePage
        p[StoreKeys.updateCheck] = restored.updateCheck
        p[StoreKeys.moments] = MomentCodec.encode(restored.moments)
        p[StoreKeys.showMoments] = restored.showMoments
        p[StoreKeys.showLive] = restored.showLive
        p[StoreKeys.showFacts] = restored.showFacts
        p[StoreKeys.hiddenFacts] = restored.hiddenFacts.map { it.name }.toSet()
        p[StoreKeys.celebrate] = restored.celebrate
        p[StoreKeys.showRecap] = restored.showRecap
        p[StoreKeys.slides] = PathListCodec.encode(restored.slides)
        p[StoreKeys.newestFirst] = restored.newestFirst
        p[StoreKeys.tagIcons] = TagIcons.encode(restored.tagIcons)
        p[StoreKeys.relationPhotos] = RelationPhotoCodec.encode(restored.relationPhotos)
        p[StoreKeys.momentsPhoto] = restored.momentsPhoto
        p[StoreKeys.momentsPhotoStrength] = restored.momentsPhotoStrength
        p[StoreKeys.momentsHearts] = restored.momentsHearts
        p[StoreKeys.relationCards] = restored.relationCards
        p[StoreKeys.showChangelog] = restored.showChangelog
    }

    suspend fun setChangelogSeen(code: Int) = dataStore.edit { it[StoreKeys.changelogSeen] = code }

    suspend fun setShowChangelog(on: Boolean) = dataStore.edit { it[StoreKeys.showChangelog] = on }

    suspend fun setNewestFirst(on: Boolean) = dataStore.edit { it[StoreKeys.newestFirst] = on }

    suspend fun setUpdateCheck(enabled: Boolean) = dataStore.edit { it[StoreKeys.updateCheck] = enabled }

    suspend fun lastUpdateCheck(): Long = dataStore.data.first()[StoreKeys.lastUpdateCheck] ?: 0L

    /** Speichert das Ergebnis einer Update-Suche; [version] null = aktuell. */
    suspend fun setUpdateResult(version: String?, url: String?, apkUrl: String? = null) = dataStore.edit {
        it[StoreKeys.lastUpdateCheck] = nowMillis()
        if (version == null || url == null) {
            it.remove(StoreKeys.updateVersion)
            it.remove(StoreKeys.updateUrl)
            it.remove(StoreKeys.updateApkUrl)
        } else {
            it[StoreKeys.updateVersion] = version
            it[StoreKeys.updateUrl] = url
            if (apkUrl != null) it[StoreKeys.updateApkUrl] = apkUrl else it.remove(StoreKeys.updateApkUrl)
        }
    }

    /** true, wenn für [version] noch keine Update-Mitteilung gezeigt wurde (und merkt es sich). */
    suspend fun markUpdateNotified(version: String): Boolean {
        var fresh = false
        dataStore.edit {
            if (it[StoreKeys.updateNotified] != version) {
                it[StoreKeys.updateNotified] = version
                fresh = true
            }
        }
        return fresh
    }

    suspend fun setRemindBefore(days: Int) = dataStore.edit { it[StoreKeys.remindBefore] = days }

    suspend fun setFont(id: String) = dataStore.edit { it[StoreKeys.font] = id }

    suspend fun setColors(id: String) = dataStore.edit { it[StoreKeys.colors] = id }

    suspend fun setHomePage(page: Int) = dataStore.edit { it[StoreKeys.homePage] = page }

    /** true, wenn für [day] noch keine Mitteilung verschickt wurde (und merkt ihn sich). */
    suspend fun markNotified(day: LocalDate): Boolean {
        var fresh = false
        dataStore.edit {
            if ((it[StoreKeys.lastNotified] ?: Long.MIN_VALUE) < day.toEpochDay()) {
                it[StoreKeys.lastNotified] = day.toEpochDay()
                fresh = true
            }
        }
        return fresh
    }
}
