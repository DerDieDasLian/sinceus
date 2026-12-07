package app.sinceus.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import app.sinceus.notify.Notifier
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Poly-Modus: mehrere Menschen und Beziehungen */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "de")
class PeopleTest {
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    private val poly = LoveSettings(
        people = listOf(Person("a", "Alex"), Person("s", "Sam", "they/them", LocalDate.of(1998, 8, 20)), Person("k", "Kim")),
        relationships = listOf(
            Relationship("r1", listOf("a", "s"), LocalDate.of(2025, 3, 15), LocalTime(20, 0)),
            Relationship("r2", listOf("a", "k"), LocalDate.of(2024, 6, 1), label = "Nesting", notify = false),
        ),
        selected = ALL_RELATIONSHIPS,
        widgetRelationship = "r2",
        discreet = true,
        onboardingDone = true,
        moments = listOf(Moment("m", "Erstes Date", LocalDate.of(2024, 5, 1), relationshipId = "r2")),
    )

    @After
    fun cleanUp(): Unit = runBlocking { LoveRepository(context).resetAll() }

    @Test
    fun namesAndInitials() {
        assertEquals("Alex & Sam", Names.join(listOf("Alex", "Sam")))
        assertEquals("Alex, Sam & Kim", Names.join(listOf("Alex", "Sam", "Kim")))
        assertEquals("Ö.", Names.initial("öznur"))
        assertEquals("", Names.initial("  "))
    }

    @Test
    fun derivedValues() {
        assertTrue(poly.showAll)
        assertTrue(poly.isPoly)
        assertEquals("r1", poly.relationship.id)
        assertEquals(listOf("A.", "K."), poly.forWidget().shownNames())
        assertEquals(LocalDate.of(2024, 6, 1), poly.forWidget().startDate)
        assertEquals(1, poly.visibleMoments.size)
        assertTrue(poly.copy(selected = "r1").visibleMoments.isEmpty())
        assertTrue(!LoveSettings.couple("A", "B", LocalDate.of(2025, 1, 1)).isPoly)
    }

    @Test
    fun codecKeepsEverything() {
        assertEquals(poly.people, PeopleCodec.decodePeople(PeopleCodec.encodePeople(poly.people)))
        assertEquals(poly.relationships, PeopleCodec.decodeRelationships(PeopleCodec.encodeRelationships(poly.relationships)))
        assertNull(PeopleCodec.decodePeople(null))
        assertEquals(poly.moments, MomentCodec.decode(MomentCodec.encode(poly.moments)))
    }

    @Test
    fun sanitizeDropsBrokenRelationships() {
        val (people, rels) = PeopleCodec.sanitize(
            poly.people,
            listOf(Relationship("x", listOf("a", "unknown"), LocalDate.of(2025, 1, 1))),
            LocalDate.of(2020, 1, 1),
        )
        assertEquals(3, people.size)
        // Keine gültige Beziehung übrig: alle zusammen ab dem Ersatzdatum
        assertEquals(listOf("a", "s", "k"), rels.single().members)
        assertEquals(LocalDate.of(2020, 1, 1), rels.single().startDate)
    }

    @Test
    fun backupKeepsPolyData() {
        val decoded = BackupCodec.decode(BackupCodec.encode(poly))
        assertEquals(poly, decoded)
    }

    @Test
    fun oldBackupBecomesCouple() {
        val s = BackupCodec.decode(
            """{"app":"app.sinceus","format":1,"name1":"Alex","name2":"Sam","startDate":${LocalDate.of(2025, 3, 15).toEpochDay()},"startTime":null}""",
        )
        assertEquals("Alex & Sam", s.names)
        assertEquals(LocalDate.of(2025, 3, 15), s.startDate)
        assertEquals(1, s.relationships.size)
    }

    @Test
    fun repositoryHandlesPeopleAndRelationships(): Unit = runBlocking {
        val repo = LoveRepository(context)
        repo.resetAll()
        repo.setNames(listOf("Alex", "Sam", "Kim"))
        repo.setStartDate(LocalDate.of(2025, 3, 15))
        var s = repo.current()
        assertEquals("Alex, Sam & Kim", s.names)
        assertEquals(LocalDate.of(2025, 3, 15), s.startDate)

        val kim = s.people[2]
        repo.saveRelationship(Relationship("r2", listOf(s.people[0].id, kim.id), LocalDate.of(2024, 6, 1)))
        repo.savePerson(kim.copy(pronouns = "sie/ihr"))
        s = repo.current()
        assertEquals(2, s.relationships.size)
        assertEquals("sie/ihr", s.person(kim.id)?.pronouns)

        // Ohne Kim bleibt nur die erste Beziehung (Alex & Sam)
        repo.deletePerson(kim.id)
        s = repo.current()
        assertEquals(1, s.relationships.size)
        assertEquals("Alex & Sam", s.names)
    }

    @Test
    fun notificationNamesBothRelationships() {
        // Beide Beziehungen haben am selben Tag einen Monatstag
        val s = poly.copy(
            relationships = listOf(
                Relationship("r1", listOf("a", "s"), LocalDate.of(2025, 3, 15)),
                Relationship("r2", listOf("a", "k"), LocalDate.of(2025, 1, 15)),
            ),
            discreet = false,
            moments = emptyList(),
        )
        val (title, lines) = Notifier.dueToday(context, s, LocalDate.of(2025, 5, 15))!!
        assertEquals("Alex, Sam & Kim", title)
        assertEquals(2, lines.size)
        assertTrue(lines[0].startsWith("Alex & Sam: "))
        assertTrue(lines[1].startsWith("Alex & Kim: "))

        // Ohne Mitteilungen für die zweite Beziehung bleibt nur die erste
        val one = s.copy(relationships = listOf(s.relationships[0], s.relationships[1].copy(notify = false)))
        assertEquals("Alex & Sam", Notifier.dueToday(context, one, LocalDate.of(2025, 5, 15))!!.first)
        assertNull(Notifier.dueToday(context, s, LocalDate.of(2025, 5, 16)))
    }

    @Test
    fun birthdays() {
        val leap = Person("l", "Lou", birthday = LocalDate.of(2000, 2, 29))
        val sam = poly.people[1]
        // Am 29.02. Geborene feiern in anderen Jahren am 28.02.
        assertEquals(LocalDate.of(2025, 2, 28), BirthdayMath.next(leap.birthday!!, LocalDate.of(2025, 1, 1)))
        assertEquals(LocalDate.of(2028, 2, 29), BirthdayMath.next(leap.birthday!!, LocalDate.of(2028, 1, 1)))
        val today = BirthdayMath.milestonesOn(listOf(leap, sam), LocalDate.of(2025, 2, 28)).single()
        assertEquals(MilestoneKind.BIRTHDAY, today.kind)
        assertEquals("Lou", today.title)
        assertEquals(25L, today.value)
        // Am Tag der Geburt selbst und ohne Datum gibt es nichts zu feiern
        assertTrue(BirthdayMath.milestonesOn(listOf(leap, poly.people[0]), LocalDate.of(2000, 2, 29)).isEmpty())

        val next = BirthdayMath.upcoming(listOf(leap, sam, poly.people[0]), LocalDate.of(2025, 3, 1))
        assertEquals(listOf("Sam", "Lou"), next.map { it.title })
        assertEquals(LocalDate.of(2025, 8, 20), next[0].date)

        // Mitteilung, im diskreten Modus nur mit Anfangsbuchstaben
        val s = poly.copy(moments = emptyList())
        val (_, lines) = Notifier.dueToday(context, s, LocalDate.of(2025, 8, 20))!!
        assertEquals(listOf("Heute hat S. Geburtstag."), lines)
        assertEquals("Geburtstag von Sam", Texts.milestoneTitle(context, next[0]))
        // Keine Mitteilung, wenn alle Beziehungen dieses Menschen stumm sind
        val quiet = s.copy(relationships = s.relationships.map { it.copy(notify = false) })
        assertNull(Notifier.dueToday(context, quiet, LocalDate.of(2025, 8, 20)))
    }

    @Test
    fun remindBeforeAndPlanned() {
        val start = LocalDate.of(2025, 3, 15)
        val couple = LoveSettings.couple("Alex", "Sam", start).copy(onboardingDone = true)
        // Eine Woche vor dem 6-Monats-Tag
        val week = couple.copy(remindBefore = 7)
        val (_, lines) = Notifier.dueToday(context, week, LocalDate.of(2025, 9, 8))!!
        assertEquals(listOf("In einer Woche: 6 Monate"), lines)
        assertNull(Notifier.dueToday(context, couple, LocalDate.of(2025, 9, 8)))
        val day = couple.copy(remindBefore = 1)
        assertEquals(listOf("Morgen: 6 Monate"), Notifier.dueToday(context, day, LocalDate.of(2025, 9, 14))!!.second)

        // Geplanter Moment: am Tag selbst und vorab
        val millis = LocalDate.of(2025, 8, 1).atStartOfDayIn(TimeZone.currentSystemDefault()).toEpochMilliseconds()
        val trip = Moment("t", "Urlaub", LocalDate.of(2025, 8, 20), updatedAt = millis)
        val planned = couple.copy(moments = listOf(trip), remindBefore = 1)
        assertEquals(listOf("Morgen: Urlaub"), Notifier.dueToday(context, planned, LocalDate.of(2025, 8, 19))!!.second)
        assertEquals(listOf("Heute ist es so weit: Urlaub"), Notifier.dueToday(context, planned, LocalDate.of(2025, 8, 20))!!.second)

        // Die Einstellung kommt mit in die Sicherung
        assertEquals(7, BackupCodec.decode(BackupCodec.encode(week)).remindBefore)
    }

    @Test
    fun relationshipKindIsStoredAndOldDataStaysLove() {
        val friends = Relationship("f", listOf("a", "b"), LocalDate.of(2025, 3, 15), kind = RelationKind.FRIENDS)
        val family = friends.copy(id = "g", kind = RelationKind.FAMILY)
        val back = PeopleCodec.decodeRelationships(PeopleCodec.encodeRelationships(listOf(friends, family)))!!
        assertEquals(listOf(RelationKind.FRIENDS, RelationKind.FAMILY), back.map { it.kind })

        // Daten von vor dieser Version haben kein "kind" und gelten als Liebe
        val old = """[{"id":"main","members":["a","b"],"start":${LocalDate.of(2025, 3, 15).toEpochDay()}}]"""
        assertEquals(RelationKind.LOVE, PeopleCodec.decodeRelationships(old)!!.single().kind)
        assertEquals(RelationKind.LOVE, RelationKind.of("unbekannt"))
    }

    @Test
    fun earlierPhaseRoundTripsAndIsChecked() {
        val r = Relationship(
            "p", listOf("a", "b"), LocalDate.of(2025, 3, 15),
            before = RelationKind.FRIENDS, beforeStart = LocalDate.of(2022, 6, 1),
        )
        val back = PeopleCodec.decodeRelationships(PeopleCodec.encodeRelationships(listOf(r)))!!.single()
        assertEquals(RelationKind.FRIENDS to LocalDate.of(2022, 6, 1), back.earlier)
        // Ohne frühere Phase bleibt alles leer
        val plain = PeopleCodec.decodeRelationships(PeopleCodec.encodeRelationships(listOf(r.copy(before = null, beforeStart = null))))!!.single()
        assertEquals(null, plain.earlier)
        // Gleiche Art oder Datum nicht vor dem Start zählt nicht
        assertEquals(null, r.copy(before = RelationKind.LOVE).earlier)
        assertEquals(null, r.copy(beforeStart = r.startDate).earlier)
    }

    @Test
    fun colorRoundTripsAndInvalidOrOldIsAutomatic() {
        val r = Relationship("p", listOf("a", "b"), LocalDate.of(2025, 3, 15), color = 6)
        assertEquals(6, PeopleCodec.decodeRelationships(PeopleCodec.encodeRelationships(listOf(r)))!!.single().color)
        val auto = Relationship("q", listOf("a", "b"), LocalDate.of(2025, 3, 15))
        assertEquals(null, PeopleCodec.decodeRelationships(PeopleCodec.encodeRelationships(listOf(auto)))!!.single().color)
        val broken = """[{"id":"p","members":["a","b"],"start":20162,"color":99}]"""
        assertEquals(null, PeopleCodec.decodeRelationships(broken)!!.single().color)
    }

    @Test
    fun startTitleRoundTripsAndOldDataHasNone() {
        val r = Relationship("p", listOf("a", "b"), LocalDate.of(2025, 3, 15), startTitle = "Wir haben geheiratet")
        assertEquals("Wir haben geheiratet", PeopleCodec.decodeRelationships(PeopleCodec.encodeRelationships(listOf(r)))!!.single().startTitle)
        val old = PeopleCodec.decodeRelationships("""[{"id":"p","members":["a","b"],"start":20162,"time":null}]""")!!.single()
        assertEquals("", old.startTitle)
    }

    @Test
    fun travelRoundTripsAndOldDataFlies() {
        val r = Relationship("p", listOf("a", "b"), LocalDate.of(2025, 3, 15), distance = true, travel = Travel.TRAIN)
        assertEquals(Travel.TRAIN, PeopleCodec.decodeRelationships(PeopleCodec.encodeRelationships(listOf(r)))!!.single().travel)
        val old = PeopleCodec.decodeRelationships("""[{"id":"p","members":["a","b"],"start":20162,"distance":true}]""")!!.single()
        assertEquals(Travel.PLANE, old.travel)
        assertEquals(Travel.PLANE, Travel.of("rocket"))
    }

    @Test
    fun halfLifeTogether() {
        val start = LocalDate.of(2020, 1, 1)
        val alex = Person("a", "Alex", birthday = LocalDate.of(2000, 1, 1))
        // 20 Jahre vor dem Start, also 20 Jahre danach
        val day = LocalDate.of(2040, 1, 1)
        assertEquals(day, BirthdayMath.halfLife(alex, start))
        assertEquals(null, BirthdayMath.halfLife(Person("b", "Sam"), start))
        assertEquals(null, BirthdayMath.halfLife(alex.copy(birthday = start), start))
        val on = BirthdayMath.halfLifeOn(listOf(alex), start, day).single()
        assertEquals(MilestoneKind.HALF_LIFE to "Alex", on.kind to on.title)
        assertTrue(BirthdayMath.halfLifeOn(listOf(alex), start, day.minusDays(1)).isEmpty())
        assertEquals(listOf(day), BirthdayMath.halfLifeUpcoming(listOf(alex), start, LocalDate.of(2030, 1, 1)).map { it.date })
        assertTrue(BirthdayMath.halfLifeUpcoming(listOf(alex), start, day).isEmpty())
    }

    @Test
    fun relationPhotosPerRelationshipAndMixedForAll() {
        val s = poly.copy(
            photoPath = "/f/photos/all.jpg",
            slides = listOf("/f/slides/a.jpg"),
            relationPhotos = mapOf("r2" to RelationPhoto("/f/slides/r2.jpg", focusX = 0.5f, slides = listOf("/f/slides/r2_1.jpg"))),
        )
        // Bei „Alle“: Foto für alle, Diashow mit allen Fotos
        val all = s.shownPhotos()
        assertEquals("/f/photos/all.jpg", all.photoPath)
        assertEquals(listOf("/f/slides/a.jpg", "/f/slides/r2.jpg", "/f/slides/r2_1.jpg"), all.slides)
        // Beziehung mit eigenem Foto
        val r2 = s.copy(selected = "r2").shownPhotos()
        assertEquals("/f/slides/r2.jpg", r2.photoPath)
        assertEquals(0.5f, r2.focusX, 0.001f)
        assertEquals(listOf("/f/slides/r2_1.jpg"), r2.slides)
        // Beziehung ohne eigenes Foto nutzt das für alle
        val r1 = s.copy(selected = "r1").shownPhotos()
        assertEquals("/f/photos/all.jpg", r1.photoPath)
        assertEquals(listOf("/f/slides/a.jpg"), r1.slides)
        // Schon aufgelöst: ein zweites Mal ändert nichts
        assertEquals(r2, r2.shownPhotos())
    }

    @Test
    fun relationPhotosInBackupWithFileNames() {
        val s = poly.copy(
            relationPhotos = mapOf(
                "r2" to RelationPhoto("/f/slides/r2.jpg", zoom = 2f, slides = listOf("/f/slides/r2_1.jpg")),
                "gone" to RelationPhoto("/f/slides/x.jpg"),
            ),
            momentsPhoto = true,
            momentsPhotoStrength = 0.4f,
            relationCards = true,
        )
        val back = BackupCodec.decode(BackupCodec.encode(s))
        // Nur Dateinamen, und nur für Beziehungen, die es gibt
        assertEquals(mapOf("r2" to RelationPhoto("r2.jpg", zoom = 2f, slides = listOf("r2_1.jpg"))), back.relationPhotos)
        assertEquals(true, back.momentsPhoto)
        assertEquals(0.4f, back.momentsPhotoStrength, 0.001f)
        assertEquals(true, back.relationCards)
    }
}
