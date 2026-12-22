package app.sinceus.data

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.periodUntil
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Ein wichtiger Moment der Beziehung, z. B. „Erstes Date“. */
data class Moment(
    val id: String,
    val title: String,
    val date: LocalDate,
    val note: String = "",
    /** Pfade zu den Fotos im App-Speicher (files/moments/), das erste ist das Titelbild */
    val photos: List<String> = emptyList(),
    /** Am Jahrestag eine Mitteilung schicken */
    val yearlyReminder: Boolean = true,
    /** Gehört zu dieser Beziehung, null = zu allen */
    val relationshipId: String? = null,
    /** Letzte Änderung in Millisekunden, entscheidet beim Abgleich, welche Fassung gilt */
    val updatedAt: Long = 0,
    /** Wer den Moment angelegt hat (ID einer [Person]), null = unbekannt */
    val addedBy: String? = null,
    /** Schlagwörter wie „Urlaub“ oder „Date“, zum Filtern der Zeitleiste */
    val tags: List<String> = emptyList(),
    /** Wo der Moment war, frei geschrieben, leer = kein Ort */
    val place: String = "",
    /** Gewählter Bildausschnitt je Foto (Schlüssel: Pfad aus [photos]); fehlt einer, ist das Foto mittig */
    val frames: Map<String, PhotoFrame> = emptyMap(),
    /** Letzter Tag, wenn der Moment mehrere Tage dauert (z. B. ein Urlaub), null = nur ein Tag (Issue #77) */
    val endDate: LocalDate? = null,
    /**
     * Voller Zähler wie bei der Beziehung (Issue #113): Tage, Wochen, Monate und eigene besondere
     * Tage wie 100 Tage, z. B. für eine Hochzeit. Jahrestage kommen weiter über [yearlyReminder].
     */
    val counter: Boolean = false,
) {
    /** Letzter Tag des Moments; ein Enddatum vor oder am ersten Tag zählt nicht */
    val lastDay: LocalDate get() = endDate?.takeIf { it.isAfter(date) } ?: date

    /** Dauert der Moment mehrere Tage? */
    val isRange: Boolean get() = lastDay != date

    /** Wie viele Tage der Moment dauert, mindestens 1 */
    val dayCount: Long get() = daysBetween(date, lastDay) + 1

    /** Liegt [day] im Zeitraum des Moments (erster und letzter Tag eingeschlossen)? */
    fun covers(day: LocalDate): Boolean = !day.isBefore(date) && !day.isAfter(lastDay)

    /** Titelbild für Zeitleiste, Teilen-Bild und Rückblick, null = kein Foto */
    val photoPath: String? get() = photos.firstOrNull()

    /** Ausschnitt für [path], null = nie gewählt */
    fun frameOf(path: String): PhotoFrame? = frames[path]

    /** Wendet [f] auf jeden Fotopfad an; null fällt weg, doppelte Pfade auch. Die Ausschnitte wandern mit. */
    fun mapPhotos(f: (String) -> String?): Moment {
        val mapped = linkedMapOf<String, PhotoFrame?>()
        photos.forEach { old ->
            val new = f(old) ?: return@forEach
            if (new !in mapped) mapped[new] = frames[old]
        }
        return copy(
            photos = mapped.keys.toList(),
            frames = mapped.mapNotNull { (path, frame) -> frame?.let { path to it } }.toMap(),
        )
    }
}

object MomentCodec {
    fun encode(moments: List<Moment>): String = JsonArray(
        moments.map { m ->
            buildJsonObject {
                put("id", m.id)
                put("title", m.title)
                put("date", m.date.toEpochDay())
                put("note", m.note)
                // "photo" für ältere Versionen, die nur ein Foto kennen
                put("photo", m.photoPath)
                put("photos", stringArray(m.photos))
                put("remind", m.yearlyReminder)
                put("rel", m.relationshipId)
                put("updated", m.updatedAt)
                put("by", m.addedBy)
                put("tags", stringArray(m.tags))
                put("place", m.place)
                // Nur bei mehreren Tagen; ältere Versionen kennen "end" nicht und zeigen den ersten Tag
                if (m.isRange) put("end", m.lastDay.toEpochDay())
                PhotoFrame.encode(m.photos, m.frames)?.let { put("frames", it) }
                // Nur wenn an; ältere Versionen kennen "counter" nicht und zeigen einen normalen Moment
                if (m.counter) put("counter", true)
            }
        },
    ).toString()

    /** Unlesbare Einträge werden übersprungen, statt alle Momente zu verlieren. */
    fun decode(json: String?): List<Moment> {
        if (json.isNullOrBlank()) return emptyList()
        val array = runCatching { parseArray(json) }.getOrNull() ?: return emptyList()
        return array.indices.mapNotNull { i ->
            runCatching {
                val o = array.getObject(i)
                val photos = decodePhotos(o)
                Moment(
                    id = o.getString("id"),
                    title = o.getString("title"),
                    date = LocalDate.ofEpochDay(o.getLong("date")),
                    note = o.optString("note", ""),
                    photos = photos,
                    yearlyReminder = o.optBoolean("remind", true),
                    relationshipId = if (o.isNull("rel")) null else o.optString("rel").ifBlank { null },
                    updatedAt = o.optLong("updated", 0),
                    addedBy = if (o.isNull("by")) null else o.optString("by").ifBlank { null },
                    tags = decodeTags(o),
                    place = o.optString("place", "").trim(),
                    frames = PhotoFrame.decode(photos, o.optArray("frames")),
                    endDate = decodeEnd(o),
                    counter = o.optBoolean("counter", false),
                )
            }.getOrNull()
        }
    }

    /** Enddatum, nur wenn es nach dem ersten Tag liegt; fehlt es (ältere Daten), ist es ein Tag */
    private fun decodeEnd(o: JsonObject): LocalDate? {
        if (!o.has("end") || o.isNull("end")) return null
        val start = LocalDate.ofEpochDay(o.getLong("date"))
        return runCatching { LocalDate.ofEpochDay(o.getLong("end")) }.getOrNull()?.takeIf { it.isAfter(start) }
    }

    private fun decodeTags(o: JsonObject): List<String> {
        val array = o.optArray("tags") ?: return emptyList()
        return MomentTags.clean(array.indices.map { array.optString(it) })
    }

    /** Liest "photos"; Daten aus älteren Versionen haben nur ein Foto unter "photo" */
    private fun decodePhotos(o: JsonObject): List<String> {
        val array = o.optArray("photos")
        if (array != null) return array.indices.mapNotNull { array.optString(it).ifBlank { null } }.distinct()
        return listOfNotNull(if (o.isNull("photo")) null else o.optString("photo").ifBlank { null })
    }
}

object MomentMath {
    /**
     * Anzahl Jahre, wenn [day] ein Jahrestag von [m] ist, sonst null.
     * Ein Moment am 29.02. feiert in Nicht-Schaltjahren am 28.02.
     */
    fun anniversaryOn(m: Moment, day: LocalDate): Int? {
        val years = day.year - m.date.year
        return years.takeIf { it > 0 && m.date.plusYears(it.toLong()) == day }
    }

    /** Momente mit Erinnerung, die heute Jahrestag haben, mit Anzahl der Jahre. */
    fun remindersOn(moments: List<Moment>, day: LocalDate): List<Pair<Moment, Int>> =
        moments.filter { it.yearlyReminder }.mapNotNull { m -> anniversaryOn(m, day)?.let { m to it } }

    /** Nächster Jahrestag ab [today] (einschließlich heute). */
    fun nextAnniversary(m: Moment, today: LocalDate): LocalDate {
        var years = maxOf(1, today.year - m.date.year).toLong()
        var next = m.date.plusYears(years)
        while (next.isBefore(today)) next = m.date.plusYears(++years)
        return next
    }

    /** Jahrestage der Momente mit Erinnerung, die genau auf [day] fallen. */
    fun milestonesOn(moments: List<Moment>, day: LocalDate): List<Milestone> =
        remindersOn(moments, day).map { (m, years) -> Milestone(MilestoneKind.MOMENT, years.toLong(), day, m.title) }

    /** Die nächsten Jahrestage der Momente mit Erinnerung nach [today] (exklusiv), nach Datum sortiert. */
    fun upcoming(moments: List<Moment>, today: LocalDate, count: Int = 4): List<Milestone> =
        moments.filter { it.yearlyReminder }
            .map { m ->
                val next = nextAnniversary(m, today.plusDays(1))
                Milestone(MilestoneKind.MOMENT, (next.year - m.date.year).toLong(), next, m.title)
            }
            .sortedBy { it.date }
            .take(count)

    /** Geplante Momente nach [today] (exklusiv), die nächsten zuerst. */
    fun planned(moments: List<Moment>, today: LocalDate, count: Int = 4): List<Milestone> =
        moments.filter { it.date.isAfter(today) }
            .sortedBy { it.date }
            .take(count)
            .map { Milestone(MilestoneKind.PLANNED, 0, it.date, it.title) }

    /**
     * Momente auf [day], die schon vorher eingetragen wurden, also wirklich geplant waren.
     * Ein Moment, den man am selben Tag nachträgt, ist keine Überraschung mehr.
     */
    fun plannedOn(moments: List<Moment>, day: LocalDate, zone: TimeZone = TimeZone.currentSystemDefault()): List<Moment> =
        moments.filter { m ->
            m.date == day && m.updatedAt > 0 && dateOfMillis(m.updatedAt, zone).isBefore(day)
        }

    /** Tage zwischen [m] und [today]: positiv = vergangen, negativ = in der Zukunft. */
    fun daysSince(m: Moment, today: LocalDate): Long = daysBetween(m.date, today)
}

/**
 * Momente mit vollem Zähler (Issue #113), z. B. eine Hochzeit: Sie zählen wie die Beziehung und
 * haben eigene besondere Tage. Die Anlässe tragen den Namen des Moments als [Milestone.title].
 */
object CounterMath {
    /** Momente mit Zähler, die schon begonnen haben, der älteste zuerst */
    fun counting(moments: List<Moment>, today: LocalDate): List<Moment> =
        moments.filter { it.counter && !it.date.isAfter(today) }.sortedWith(compareBy({ it.date }, { it.id }))

    /**
     * Besondere Tage von [m] an [day]. Ganze Jahre nur, wenn der Moment keine jährliche Erinnerung
     * hat, sonst kämen sie doppelt (als Jahrestag des Moments).
     */
    fun milestonesOf(m: Moment, day: LocalDate): List<Milestone> =
        LoveMath.milestonesOn(m.date, day)
            .filter { it.kind != MilestoneKind.YEARS || !m.yearlyReminder }
            .map { it.copy(title = m.title) }

    /** Besondere Tage aller Momente mit Zähler an [day] */
    fun milestonesOn(moments: List<Moment>, day: LocalDate): List<Milestone> =
        moments.filter { it.counter }.flatMap { milestonesOf(it, day) }

    /**
     * Die nächsten besonderen Tage der Momente mit Zähler nach [today] (exklusiv), nach Datum sortiert.
     * Nur begonnene Zähler: Ein geplanter Moment erscheint vorher schon als geplant.
     */
    fun upcoming(moments: List<Moment>, today: LocalDate, count: Int = 4): List<Milestone> =
        counting(moments, today)
            .flatMap { m ->
                LoveMath.upcoming(m.date, today, count + 2)
                    .filter { it.kind != MilestoneKind.YEARS || !m.yearlyReminder }
                    .map { it.copy(title = m.title) }
            }
            .sortedBy { it.date }
            .take(count)

    /** Gehört der Anlass zum Zähler eines Moments (statt zur Beziehung)? */
    fun isCounter(m: Milestone): Boolean =
        m.title != null && m.kind in listOf(MilestoneKind.YEARS, MilestoneKind.MONTHS, MilestoneKind.DAYS, MilestoneKind.WEEKS)
}

/** Suche und Filter in der Zeitleiste, erst sinnvoll ab einigen Momenten */
object MomentFilter {
    const val MIN_MOMENTS = 8

    /**
     * Passt [m] zu Suchtext, Jahr und Beziehung? Leerer Text und null bedeuten jeweils „alles“.
     * Momente für alle Beziehungen passen zu jeder Beziehung.
     */
    fun matches(m: Moment, query: String, year: Int? = null, relationshipId: String? = null, tag: String? = null): Boolean {
        val q = query.trim()
        if (q.isNotEmpty() && listOf(m.title, m.note, m.place).none { it.contains(q, ignoreCase = true) } &&
            m.tags.none { it.contains(q, ignoreCase = true) }
        ) {
            return false
        }
        if (tag != null && m.tags.none { it.equals(tag, ignoreCase = true) }) return false
        // Ein Zeitraum über Silvester gehört zu beiden Jahren
        if (year != null && year !in m.date.year..m.lastDay.year) return false
        if (relationshipId != null && m.relationshipId != null && m.relationshipId != relationshipId) return false
        return true
    }

    /** Jahre mit Momenten, das neueste zuerst */
    fun years(moments: List<Moment>): List<Int> =
        moments.flatMap { it.date.year..it.lastDay.year }.distinct().sortedDescending()
}

object MomentTags {
    /** So lang darf ein Schlagwort höchstens sein */
    const val MAX_LENGTH = 30

    /** Leerzeichen weg, leere und doppelte (auch in anderer Schreibweise) raus */
    fun clean(tags: List<String>): List<String> =
        tags.map { it.trim().take(MAX_LENGTH) }.filter { it.isNotEmpty() }.distinctBy { it.lowercase() }

    /** Alle benutzten Schlagwörter, die häufigsten zuerst, sonst alphabetisch */
    fun all(moments: List<Moment>): List<String> =
        moments.flatMap { it.tags }
            .groupBy { it.lowercase() }
            .map { (_, same) -> same.first() to same.size }
            .sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first.lowercase() })
            .map { it.first }

    /** Schlüssel für ein Schlagwort, gleich für alle Schreibweisen (z. B. für sein Symbol) */
    fun key(tag: String): String = tag.trim().lowercase()

    /**
     * Benennt [from] in allen Momenten in [to] um (Groß- und Kleinschreibung egal). Gibt es [to] in einem
     * Moment schon, bleibt es nur einmal stehen. Geänderte Momente bekommen [now] als Änderungszeit,
     * damit der Abgleich die neue Fassung übernimmt. Ein leeres [to] ändert nichts.
     */
    fun rename(moments: List<Moment>, from: String, to: String, now: Long): List<Moment> {
        val target = to.trim().take(MAX_LENGTH)
        if (target.isEmpty()) return moments
        return moments.map { m ->
            if (m.tags.none { key(it) == key(from) }) return@map m
            val tags = clean(m.tags.map { if (key(it) == key(from)) target else it })
            if (tags == m.tags) m else m.copy(tags = tags, updatedAt = now)
        }
    }

    /** Nimmt [tag] aus allen Momenten (Groß- und Kleinschreibung egal), mit [now] als Änderungszeit */
    fun remove(moments: List<Moment>, tag: String, now: Long): List<Moment> =
        moments.map { m ->
            if (m.tags.none { key(it) == key(tag) }) m else m.copy(tags = m.tags.filterNot { key(it) == key(tag) }, updatedAt = now)
        }
}

/**
 * Symbole für Schlagwörter (Issue #121). Gespeichert wird je Schlagwort ([MomentTags.key]) ein Wert:
 * „icon:<id>“ für ein gezeichnetes Symbol der App oder ein kurzer eigener Text, z. B. ein Emoji vom Handy.
 */
object TagIcons {
    const val ICON_PREFIX = "icon:"

    /** So lang darf ein eigenes Symbol höchstens sein (ein Emoji kann aus mehreren Zeichen bestehen) */
    const val MAX_CUSTOM = 8

    /** Wert für ein gezeichnetes Symbol */
    fun icon(id: String): String = ICON_PREFIX + id

    /** ID des gezeichneten Symbols, null = eigenes Symbol oder keins */
    fun iconId(value: String?): String? = value?.takeIf { it.startsWith(ICON_PREFIX) }?.removePrefix(ICON_PREFIX)

    /** Eigenes Symbol (z. B. Emoji), null = gezeichnetes Symbol oder keins */
    fun custom(value: String?): String? = value?.takeIf { it.isNotBlank() && !it.startsWith(ICON_PREFIX) }

    /** Bereinigt einen eigenen Text: Leerzeichen weg, höchstens [MAX_CUSTOM] Zeichen, leer = null */
    fun cleanCustom(text: String): String? = text.trim().take(MAX_CUSTOM).takeIf { it.isNotEmpty() && !it.startsWith(ICON_PREFIX) }

    /** Als Text speichern: ein Eintrag je Zeile, Schlüssel und Wert durch Tab getrennt */
    fun encode(icons: Map<String, String>): String =
        icons.entries.filter { it.key.isNotBlank() && it.value.isNotBlank() }
            .joinToString("\n") { "${it.key.replace('\t', ' ').replace('\n', ' ')}\t${it.value.replace('\t', ' ').replace('\n', ' ')}" }

    fun decode(text: String?): Map<String, String> =
        text.orEmpty().lines().mapNotNull { line ->
            val i = line.indexOf('\t')
            if (i <= 0 || i == line.lastIndex) null else line.substring(0, i) to line.substring(i + 1)
        }.toMap()
}

/** Welcher Moment im Erinnerungs-Widget steht */
object MemoryPick {
    /** Wie oft das Widget wechseln kann, in Stunden; 24 = einmal am Tag (Standard, Issue #112) */
    val EVERY_HOURS = listOf(24, 6, 3, 1)

    /**
     * Nummer des Zeitabschnitts, in dem das Widget denselben Moment zeigt. Bei [everyHours] = 24 ist
     * das einfach der Tag, sonst zählt jeder Abschnitt von [everyHours] Stunden ab Mitternacht.
     * Werte, die nicht glatt in einen Tag passen, gelten als einmal am Tag.
     */
    fun slot(today: LocalDate, hour: Int, everyHours: Int): Long {
        if (everyHours !in 1..23 || 24 % everyHours != 0) return today.toEpochDay()
        val perDay = 24 / everyHours
        return today.toEpochDay() * perDay + hour.coerceIn(0, 23) / everyHours
    }

    /**
     * Der Moment für [today]: Hat ein Moment heute Jahrestag, gewinnt er. Sonst wechselt die Wahl
     * mit jedem Zeitabschnitt [slot] (Standard: jeden Tag), Momente mit Foto zuerst.
     * Nur vergangene Momente, null = keine.
     */
    fun pick(moments: List<Moment>, today: LocalDate, slot: Long = today.toEpochDay()): Moment? {
        val past = moments.filter { it.date.isBefore(today) }.sortedWith(compareBy({ it.date }, { it.id }))
        if (past.isEmpty()) return null
        past.filter { MomentMath.anniversaryOn(it, today) != null }.let { if (it.isNotEmpty()) return it[index(slot, it.size)] }
        val pool = past.filter { it.photos.isNotEmpty() }.ifEmpty { past }
        return pool[index(slot, pool.size)]
    }

    enum class Span { DAYS, MONTHS, YEARS }

    /** Wie lange [date] her ist, in der größten passenden Einheit, z. B. 2 Jahre oder 3 Monate */
    fun ago(date: LocalDate, today: LocalDate): Pair<Span, Int> {
        val period = date.periodUntil(today)
        return when {
            period.years > 0 -> Span.YEARS to period.years
            period.years * 12 + period.months > 0 -> Span.MONTHS to period.years * 12 + period.months
            else -> Span.DAYS to daysBetween(date, today).toInt()
        }
    }

    /** Springt von Abschnitt zu Abschnitt durch die Liste, damit nicht nur der nächste Moment drankommt */
    private fun index(slot: Long, size: Int): Int = (slot * 7919L).mod(size.toLong()).toInt()
}

/** Rückblick auf ein Beziehungsjahr: Nummer des Jahres, Zeitraum und die Momente darin */
data class YearReview(val year: Int, val from: LocalDate, val to: LocalDate, val moments: List<Moment>)

object YearReviewMath {
    /** So viele Tage ab dem Jahrestag ist der Rückblick zu sehen */
    const val DAYS_SHOWN = 7

    /** Rückblick am Jahrestag und in der Woche danach, sonst null */
    fun reviewFor(start: LocalDate, today: LocalDate, moments: List<Moment>): YearReview? {
        val years = fullYears(start, today)
        if (years < 1) return null
        if (daysBetween(start.plusYears(years.toLong()), today) >= DAYS_SHOWN) return null
        return reviewOf(start, years, moments)
    }

    /** Wie viele ganze Jahre bis [today] vorbei sind, also für wie viele Jahre es einen Rückblick gibt */
    fun fullYears(start: LocalDate, today: LocalDate): Int {
        var years = today.year - start.year
        // plusYears klemmt den 29.02. auf den 28.02., so wie die Jahrestage in der App
        if (start.plusYears(years.toLong()).isAfter(today)) years--
        return years.coerceAtLeast(0)
    }

    /** Rückblick auf das [year]. Jahr (ab 1), egal wie lange es her ist */
    fun reviewOf(start: LocalDate, year: Int, moments: List<Moment>): YearReview {
        val from = start.plusYears(year - 1L)
        val anniversary = start.plusYears(year.toLong())
        val inYear = moments.filter { !it.date.isBefore(from) && it.date.isBefore(anniversary) }.sortedBy { it.date }
        return YearReview(year, from, anniversary.minusDays(1), inYear)
    }
}
