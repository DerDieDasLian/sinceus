package app.sinceus.data

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MomentTest {
    private val firstDate = Moment("a", "Erstes Date", LocalDate.of(2024, 5, 10), "Kino", listOf("/x/a.jpg", "/x/b.jpg"), true)
    private val leap = Moment("b", "Schaltjahr", LocalDate.of(2024, 2, 29), yearlyReminder = true)
    private val quiet = Moment("c", "Ohne Erinnerung", LocalDate.of(2024, 5, 10), yearlyReminder = false)

    @Test
    fun jsonRoundTrip() {
        val list = listOf(firstDate, leap, quiet)
        assertEquals(list, MomentCodec.decode(MomentCodec.encode(list)))
    }

    @Test
    fun tagsAndPlaceRoundTrip() {
        val trip = firstDate.copy(tags = listOf("Urlaub", "Date"), place = "Lissabon")
        assertEquals(listOf(trip), MomentCodec.decode(MomentCodec.encode(listOf(trip))))
        // Ältere Daten ohne Schlagwörter und Ort
        val old = MomentCodec.decode("""[{"id":"a","title":"Alt","date":19000}]""")[0]
        assertEquals(emptyList<String>(), old.tags)
        assertEquals("", old.place)
    }

    @Test
    fun framesRoundTripAndFollowPhotos() {
        val framed = firstDate.copy(frames = mapOf("/x/b.jpg" to PhotoFrame(0.5f, -1f, 2f)))
        assertEquals(listOf(framed), MomentCodec.decode(MomentCodec.encode(listOf(framed))))
        // Ohne Ausschnitte bleibt das JSON wie bisher
        assertTrue(!MomentCodec.encode(listOf(firstDate)).contains("frames"))
        // Backup und Abgleich ändern die Pfade, der Ausschnitt wandert mit
        val moved = framed.mapPhotos { it.substringAfterLast('/') }
        assertEquals(listOf("a.jpg", "b.jpg"), moved.photos)
        assertEquals(PhotoFrame(0.5f, -1f, 2f), moved.frameOf("b.jpg"))
        assertNull(moved.frameOf("a.jpg"))
        // Fällt ein Foto weg, fällt sein Ausschnitt auch weg
        assertEquals(emptyMap<String, PhotoFrame>(), framed.mapPhotos { it.takeIf { p -> p.endsWith("a.jpg") } }.frames)
    }

    @Test
    fun framesAreCleaned() {
        val json = """[{"id":"a","title":"A","date":19000,"photos":["/p/1.jpg","/p/2.jpg"],"frames":[{"x":5,"y":-0.2,"z":9},null]}]"""
        val m = MomentCodec.decode(json)[0]
        assertEquals(PhotoFrame(1f, -0.2f, PhotoFrame.MAX_ZOOM), m.frameOf("/p/1.jpg"))
        assertNull(m.frameOf("/p/2.jpg"))
        val map = mapOf("content://x/1" to PhotoFrame(0.1f, 0.2f, 1.5f))
        assertEquals(map, PhotoFrame.decodeMap(PhotoFrame.encodeMap(map)))
        assertEquals(emptyMap<String, PhotoFrame>(), PhotoFrame.decodeMap("kaputt"))
    }

    @Test
    fun tagsAreCleaned() {
        assertEquals(listOf("Urlaub", "Date"), MomentTags.clean(listOf(" Urlaub ", "", "urlaub", "Date")))
        val a = firstDate.copy(id = "1", tags = listOf("Date"))
        val b = firstDate.copy(id = "2", tags = listOf("Urlaub", "date"))
        assertEquals(listOf("Date", "Urlaub"), MomentTags.all(listOf(a, b)))
    }

    @Test
    fun filterByTagAndPlace() {
        val trip = firstDate.copy(tags = listOf("Urlaub"), place = "Lissabon")
        assertTrue(MomentFilter.matches(trip, "", tag = "urlaub"))
        assertTrue(!MomentFilter.matches(firstDate, "", tag = "Urlaub"))
        assertTrue(MomentFilter.matches(trip, "lissa"))
        assertTrue(MomentFilter.matches(trip, "urlau"))
    }

    @Test
    fun memoryPrefersAnniversaryThenPhotos() {
        val today = LocalDate.of(2026, 5, 10)
        val planned = Moment("f", "Zukunft", LocalDate.of(2026, 8, 1), photos = listOf("/x/f.jpg"))
        // firstDate hat heute Jahrestag
        assertEquals(firstDate, MemoryPick.pick(listOf(planned, leap, firstDate), today))
        val other = LocalDate.of(2026, 5, 11)
        // Ohne Jahrestag nur Momente mit Foto, solange es welche gibt
        assertEquals(firstDate, MemoryPick.pick(listOf(leap, quiet, firstDate), other))
        assertNull(MemoryPick.pick(listOf(planned), other))
        // Ohne Fotos kommt trotzdem ein Moment
        assertTrue(MemoryPick.pick(listOf(leap, quiet), other) in listOf(leap, quiet))
    }

    @Test
    fun memoryChangesDaily() {
        val moments = (1..5).map { Moment("m$it", "M$it", LocalDate.of(2020, 1, it), photos = listOf("/x/$it.jpg")) }
        val picks = (0L until 5L).map { MemoryPick.pick(moments, LocalDate.of(2026, 6, 1).plusDays(it)) }.toSet()
        assertTrue(picks.size > 1)
    }

    @Test
    fun memoryChangesWithChosenInterval() {
        val day = LocalDate.of(2026, 6, 1)
        // Einmal am Tag: der Abschnitt ist der Tag, egal zu welcher Stunde
        assertEquals(day.toEpochDay(), MemoryPick.slot(day, 0, 24))
        assertEquals(day.toEpochDay(), MemoryPick.slot(day, 23, 24))
        // Unpassende Werte gelten als einmal am Tag
        assertEquals(day.toEpochDay(), MemoryPick.slot(day, 15, 5))
        // Alle 6 Stunden: vier Abschnitte am Tag, lückenlos über Mitternacht
        assertEquals(MemoryPick.slot(day, 5, 6), MemoryPick.slot(day, 0, 6))
        assertEquals(MemoryPick.slot(day, 0, 6) + 1, MemoryPick.slot(day, 6, 6))
        assertEquals(MemoryPick.slot(day, 23, 6) + 1, MemoryPick.slot(day.plusDays(1), 0, 6))
        // Jede Stunde: nie zweimal hintereinander derselbe Moment
        val moments = (1..5).map { Moment("m$it", "M$it", LocalDate.of(2020, 1, it), photos = listOf("/x/$it.jpg")) }
        val picks = (0..23).map { MemoryPick.pick(moments, day, MemoryPick.slot(day, it, 1)) }
        picks.zipWithNext().forEach { (a, b) -> assertTrue(a != b) }
        // Standard bleibt wie bisher: ohne Abschnitt wechselt die Wahl täglich
        assertEquals(MemoryPick.pick(moments, day), MemoryPick.pick(moments, day, MemoryPick.slot(day, 12, 24)))
    }

    @Test
    fun memoryAgo() {
        val today = LocalDate.of(2026, 5, 10)
        assertEquals(MemoryPick.Span.YEARS to 2, MemoryPick.ago(LocalDate.of(2024, 5, 10), today))
        assertEquals(MemoryPick.Span.MONTHS to 11, MemoryPick.ago(LocalDate.of(2025, 6, 1), today))
        assertEquals(MemoryPick.Span.DAYS to 9, MemoryPick.ago(LocalDate.of(2026, 5, 1), today))
    }

    @Test
    fun firstPhotoIsCover() {
        assertEquals("/x/a.jpg", firstDate.photoPath)
        assertNull(leap.photoPath)
    }

    @Test
    fun oldJsonWithOnePhotoStillWorks() {
        val old = """[{"id":"a","title":"Alt","date":19000,"photo":"/x/alt.jpg"},{"id":"b","title":"Ohne","date":19000,"photo":null}]"""
        val moments = MomentCodec.decode(old)
        assertEquals(listOf("/x/alt.jpg"), moments[0].photos)
        assertEquals(emptyList<String>(), moments[1].photos)
    }

    @Test
    fun newJsonKeepsCoverForOlderVersions() {
        // Ältere Versionen lesen nur "photo" und sehen so wenigstens das Titelbild
        val json = Json.parseToJsonElement(MomentCodec.encode(listOf(firstDate))).jsonArray[0].jsonObject
        assertEquals("/x/a.jpg", json["photo"]!!.jsonPrimitive.content)
        assertEquals(2, json["photos"]!!.jsonArray.size)
    }

    @Test
    fun brokenJsonKeepsReadableEntries() {
        assertEquals(emptyList<Moment>(), MomentCodec.decode("kein json"))
        assertEquals(emptyList<Moment>(), MomentCodec.decode(null))
        val mixed = """[{"id":"a","title":"Ok","date":19000},{"title":"ohne id"}]"""
        assertEquals(listOf("Ok"), MomentCodec.decode(mixed).map { it.title })
    }

    @Test
    fun anniversaries() {
        assertEquals(2, MomentMath.anniversaryOn(firstDate, LocalDate.of(2026, 5, 10)))
        assertNull(MomentMath.anniversaryOn(firstDate, LocalDate.of(2024, 5, 10)))
        assertNull(MomentMath.anniversaryOn(firstDate, LocalDate.of(2026, 5, 11)))
        // 29.02. wird in Nicht-Schaltjahren am 28.02. gefeiert
        assertEquals(1, MomentMath.anniversaryOn(leap, LocalDate.of(2025, 2, 28)))
        assertEquals(4, MomentMath.anniversaryOn(leap, LocalDate.of(2028, 2, 29)))
    }

    @Test
    fun remindersOnlyForEnabledMoments() {
        val hits = MomentMath.remindersOn(listOf(firstDate, quiet), LocalDate.of(2026, 5, 10))
        assertEquals(listOf(firstDate to 2), hits)
    }

    @Test
    fun nextAnniversary() {
        assertEquals(LocalDate.of(2026, 5, 10), MomentMath.nextAnniversary(firstDate, LocalDate.of(2025, 9, 30)))
        assertEquals(LocalDate.of(2026, 5, 10), MomentMath.nextAnniversary(firstDate, LocalDate.of(2026, 5, 10)))
        assertEquals(LocalDate.of(2025, 5, 10), MomentMath.nextAnniversary(firstDate, LocalDate.of(2024, 6, 1)))
        assertTrue(MomentMath.nextAnniversary(leap, LocalDate.of(2025, 3, 1)) == LocalDate.of(2026, 2, 28))
    }

    @Test
    fun upcomingAnniversariesForOverview() {
        val list = listOf(firstDate, leap, quiet)
        val next = MomentMath.upcoming(list, LocalDate.of(2026, 1, 1))
        // Ohne Erinnerung taucht nicht auf, Schaltjahr-Moment feiert am 28.02.
        assertEquals(
            listOf(
                Milestone(MilestoneKind.MOMENT, 2, LocalDate.of(2026, 2, 28), "Schaltjahr"),
                Milestone(MilestoneKind.MOMENT, 2, LocalDate.of(2026, 5, 10), "Erstes Date"),
            ),
            next,
        )
        // Heute zählt nicht als "nächster" Jahrestag, sondern steht im Heute-Hinweis
        assertEquals(LocalDate.of(2027, 5, 10), MomentMath.upcoming(list, LocalDate.of(2026, 5, 10)).last().date)
        assertEquals(
            listOf(Milestone(MilestoneKind.MOMENT, 2, LocalDate.of(2026, 5, 10), "Erstes Date")),
            MomentMath.milestonesOn(list, LocalDate.of(2026, 5, 10)),
        )
    }

    @Test
    fun filterBySearchYearAndRelationship() {
        val forR1 = firstDate.copy(id = "d", relationshipId = "r1")
        val forR2 = quiet.copy(id = "e", date = LocalDate.of(2025, 1, 2), relationshipId = "r2")
        assertTrue(MomentFilter.matches(firstDate, "kino"))
        assertTrue(MomentFilter.matches(firstDate, " erstes "))
        assertTrue(!MomentFilter.matches(firstDate, "Urlaub"))
        assertTrue(MomentFilter.matches(leap, "", year = 2024))
        assertTrue(!MomentFilter.matches(forR2, "", year = 2024))
        assertTrue(MomentFilter.matches(forR1, "", relationshipId = "r1"))
        assertTrue(!MomentFilter.matches(forR2, "", relationshipId = "r1"))
        // Momente für alle Beziehungen passen überall
        assertTrue(MomentFilter.matches(firstDate, "", relationshipId = "r2"))
        assertEquals(listOf(2025, 2024), MomentFilter.years(listOf(firstDate, leap, forR2)))
    }

    @Test
    fun plannedMoments() {
        val today = LocalDate.of(2026, 5, 1)
        val zone = TimeZone.UTC
        val millis = { d: LocalDate -> d.atStartOfDayIn(zone).toEpochMilliseconds() }
        val trip = Moment("t", "Urlaub", LocalDate.of(2026, 5, 20), updatedAt = millis(LocalDate.of(2026, 4, 1)))
        val party = Moment("p", "Party", LocalDate.of(2026, 5, 3), updatedAt = millis(LocalDate.of(2026, 4, 2)))
        val list = MomentMath.planned(listOf(firstDate, trip, party), today)
        assertEquals(listOf("Party", "Urlaub"), list.map { it.title })
        assertEquals(MilestoneKind.PLANNED, list[0].kind)
        // Am Tag selbst nur, wenn der Moment vorher eingetragen wurde
        assertEquals(listOf(trip), MomentMath.plannedOn(listOf(trip), trip.date, zone))
        val sameDay = trip.copy(updatedAt = millis(trip.date) + 3_600_000)
        assertTrue(MomentMath.plannedOn(listOf(sameDay), trip.date, zone).isEmpty())
    }

    @Test
    fun yearReview() {
        val start = LocalDate.of(2024, 3, 15)
        val inFirstYear = Moment("a", "Erstes Date", LocalDate.of(2024, 5, 10))
        val inSecondYear = Moment("b", "Umzug", LocalDate.of(2025, 4, 1))
        val moments = listOf(inSecondYear, inFirstYear)
        val review = YearReviewMath.reviewFor(start, LocalDate.of(2025, 3, 15), moments)!!
        assertEquals(1, review.year)
        assertEquals(listOf(inFirstYear), review.moments)
        assertEquals(LocalDate.of(2025, 3, 14), review.to)
        // Noch eine Woche lang zu sehen, danach nicht mehr
        assertEquals(1, YearReviewMath.reviewFor(start, LocalDate.of(2025, 3, 21), moments)?.year)
        assertNull(YearReviewMath.reviewFor(start, LocalDate.of(2025, 3, 22), moments))
        assertNull(YearReviewMath.reviewFor(start, LocalDate.of(2024, 3, 20), moments))
        // Start am 29.02.: Jahrestag am 28.02.
        assertEquals(1, YearReviewMath.reviewFor(LocalDate.of(2024, 2, 29), LocalDate.of(2025, 2, 28), moments)?.year)
    }

    @Test
    fun momentOverSeveralDays() {
        val trip = Moment("t", "Urlaub", LocalDate.of(2026, 7, 12), endDate = LocalDate.of(2026, 7, 19))
        assertTrue(trip.isRange)
        assertEquals(8L, trip.dayCount)
        assertTrue(trip.covers(LocalDate.of(2026, 7, 12)))
        assertTrue(trip.covers(LocalDate.of(2026, 7, 19)))
        assertTrue(!trip.covers(LocalDate.of(2026, 7, 20)))
        // Enddatum am oder vor dem ersten Tag zählt nicht
        val odd = trip.copy(endDate = LocalDate.of(2026, 7, 1))
        assertTrue(!odd.isRange)
        assertEquals(trip.date, odd.lastDay)
        assertEquals(1L, odd.dayCount)
    }

    @Test
    fun endDateSurvivesCodecAndOldDataStaysOneDay() {
        val trip = Moment("t", "Urlaub", LocalDate.of(2026, 7, 12), endDate = LocalDate.of(2026, 7, 19))
        val back = MomentCodec.decode(MomentCodec.encode(listOf(trip, quiet)))
        assertEquals(LocalDate.of(2026, 7, 19), back[0].endDate)
        assertNull(back[1].endDate)
        // Ein Tag schreibt kein "end", ältere Versionen sehen also nichts Neues
        assertTrue(!MomentCodec.encode(listOf(quiet)).contains("\"end\""))
        // Daten ohne "end" (alte Backups) und ein ungültiges Ende ergeben einen Tag
        val start = LocalDate.of(2026, 7, 12).toEpochDay()
        val old = MomentCodec.decode("""[{"id":"o","title":"Alt","date":$start}]""")
        assertNull(old.single().endDate)
        val broken = MomentCodec.decode("""[{"id":"o","title":"Alt","date":$start,"end":${start - 3}}]""")
        assertNull(broken.single().endDate)
    }

    @Test
    fun rangeOverNewYearBelongsToBothYears() {
        val newYear = Moment("n", "Silvester", LocalDate.of(2025, 12, 30), endDate = LocalDate.of(2026, 1, 2))
        assertTrue(MomentFilter.matches(newYear, "", year = 2025))
        assertTrue(MomentFilter.matches(newYear, "", year = 2026))
        assertTrue(!MomentFilter.matches(newYear, "", year = 2027))
        assertEquals(listOf(2026, 2025), MomentFilter.years(listOf(newYear)))
    }

    @Test
    fun renameTagInAllMoments() {
        val a = Moment("a", "A", LocalDate.of(2024, 1, 1), tags = listOf("urlaub", "Date"), updatedAt = 1)
        val b = Moment("b", "B", LocalDate.of(2024, 2, 1), tags = listOf("Reise", "Urlaub"), updatedAt = 1)
        val c = Moment("c", "C", LocalDate.of(2024, 3, 1), tags = listOf("Date"), updatedAt = 1)
        val out = MomentTags.rename(listOf(a, b, c), "Urlaub", "Reise", now = 9)
        assertEquals(listOf("Reise", "Date"), out[0].tags)
        // „Reise“ gab es schon: bleibt nur einmal
        assertEquals(listOf("Reise"), out[1].tags)
        assertEquals(9L, out[0].updatedAt)
        // Unberührte Momente behalten ihre Änderungszeit
        assertEquals(c, out[2])
        // Leerer neuer Name ändert nichts
        assertEquals(listOf(a, b, c), MomentTags.rename(listOf(a, b, c), "Urlaub", "  ", now = 9))
    }

    @Test
    fun removeTagFromAllMoments() {
        val a = Moment("a", "A", LocalDate.of(2024, 1, 1), tags = listOf("Urlaub", "Date"), updatedAt = 1)
        val c = Moment("c", "C", LocalDate.of(2024, 3, 1), tags = listOf("Date"), updatedAt = 1)
        val out = MomentTags.remove(listOf(a, c), "urlaub", now = 9)
        assertEquals(listOf("Date"), out[0].tags)
        assertEquals(9L, out[0].updatedAt)
        assertEquals(c, out[1])
    }

    @Test
    fun tagIconsRoundTrip() {
        val icons = mapOf("urlaub" to TagIcons.icon("flight"), "date" to "\u2764\uFE0F")
        assertEquals(icons, TagIcons.decode(TagIcons.encode(icons)))
        assertEquals("flight", TagIcons.iconId(icons["urlaub"]))
        assertNull(TagIcons.custom(icons["urlaub"]))
        assertEquals("\u2764\uFE0F", TagIcons.custom(icons["date"]))
        assertNull(TagIcons.cleanCustom("   "))
        assertTrue(TagIcons.decode(null).isEmpty())
    }

    @Test
    fun fullCounterHasOwnSpecialDays() {
        val wedding = Moment("w", "Hochzeit", LocalDate.of(2026, 1, 10), counter = true)
        // 100 Tage nach der Hochzeit, mit dem Namen des Moments
        val day100 = LocalDate.of(2026, 4, 20)
        assertEquals(
            listOf(Milestone(MilestoneKind.DAYS, 100, day100, "Hochzeit")),
            CounterMath.milestonesOn(listOf(wedding), day100),
        )
        assertTrue(CounterMath.isCounter(CounterMath.milestonesOn(listOf(wedding), day100).first()))
        // Ganze Jahre kommen schon über die jährliche Erinnerung, also nicht doppelt
        val year = LocalDate.of(2027, 1, 10)
        assertTrue(CounterMath.milestonesOn(listOf(wedding), year).none { it.kind == MilestoneKind.YEARS })
        assertEquals(1, MomentMath.milestonesOn(listOf(wedding), year).size)
        // Ohne jährliche Erinnerung zählt der Zähler die Jahre selbst
        assertTrue(CounterMath.milestonesOn(listOf(wedding.copy(yearlyReminder = false)), year).any { it.kind == MilestoneKind.YEARS })
        // Normale Momente und Anlässe der Beziehung sind keine Zähler
        assertTrue(CounterMath.milestonesOn(listOf(wedding.copy(counter = false)), day100).isEmpty())
        assertTrue(!CounterMath.isCounter(Milestone(MilestoneKind.DAYS, 100, day100)))
        // Erst ab dem Tag selbst, ein geplanter Zähler erscheint vorher nicht in der Vorschau
        assertTrue(CounterMath.counting(listOf(wedding), LocalDate.of(2026, 1, 9)).isEmpty())
        assertTrue(CounterMath.upcoming(listOf(wedding), LocalDate.of(2026, 1, 9)).isEmpty())
        val next = CounterMath.upcoming(listOf(wedding), LocalDate.of(2026, 1, 10), 2)
        assertEquals(listOf(MilestoneKind.MONTHS, MilestoneKind.DAYS), next.map { it.kind })
        assertTrue(next.all { it.title == "Hochzeit" })
    }

    @Test
    fun fullCounterSurvivesJson() {
        val wedding = Moment("w", "Hochzeit", LocalDate.of(2026, 1, 10), counter = true)
        val plain = Moment("p", "Date", LocalDate.of(2026, 1, 11))
        val json = MomentCodec.encode(listOf(wedding, plain))
        assertEquals(listOf(true, false), MomentCodec.decode(json).map { it.counter })
        // Normale Momente schreiben das Feld gar nicht, ältere Versionen bleiben unberührt
        assertEquals(1, Regex("\"counter\"").findAll(json).count())
    }
}
