package app.sinceus.data

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Speicherformat von Menschen und Beziehungen, muss mit allen älteren Versionen lesbar bleiben */
class PeopleCodecTest {
    private val people = listOf(
        Person("a", "Alex"),
        Person("s", "Sam", "they/them", LocalDate(1998, 8, 20), updatedAt = 1_700_000_000_000),
    )
    private val relationships = listOf(
        Relationship("r1", listOf("a", "s"), LocalDate(2025, 3, 15), LocalTime(20, 0), updatedAt = 5),
        Relationship(
            "r2", listOf("a", "s"), LocalDate(2024, 6, 1), label = "Nesting", notify = false, distance = true,
            farZone = "Asia/Tokyo", nextMeeting = LocalDate(2026, 1, 2), travel = Travel.TRAIN, kind = RelationKind.FRIENDS,
            before = RelationKind.FAMILY, beforeStart = LocalDate(2020, 1, 1), startTitle = "Wir", color = 3,
            meetingHint = false,
        ),
    )

    @Test
    fun roundTrip() {
        assertEquals(people, PeopleCodec.decodePeople(PeopleCodec.encodePeople(people)))
        assertEquals(relationships, PeopleCodec.decodeRelationships(PeopleCodec.encodeRelationships(relationships)))
        assertNull(PeopleCodec.decodePeople(null))
        assertNull(PeopleCodec.decodeRelationships("kaputt"))
    }

    /** Der Treffen-Hinweis gilt nur auf diesem Gerät und wird beim Abgleich nicht überschrieben */
    @Test
    fun meetingHintStaysOnThisDevice() {
        val mine = relationships[1]
        val theirs = mine.copy(meetingHint = true, nextMeeting = LocalDate(2026, 2, 3))
        assertEquals(mine.shared, mine.copy(meetingHint = true).shared)
        assertEquals(false, mine.withSharedFrom(theirs).meetingHint)
        assertEquals(LocalDate(2026, 2, 3), mine.withSharedFrom(theirs).nextMeeting)
    }

    /** So hat die App bis Version 3.6 mit org.json gespeichert */
    @Test
    fun readsDataFromOlderVersions() {
        val oldPeople = """[{"id":"a","name":" Alex ","pronouns":"","birthday":null,"updated":0},""" +
            """{"id":"s","name":"Sam","pronouns":"they\/them","birthday":10458,"updated":12}]"""
        assertEquals(
            listOf(Person("a", "Alex"), Person("s", "Sam", "they/them", LocalDate(1998, 8, 20), 12)),
            PeopleCodec.decodePeople(oldPeople),
        )
        // Ganz alte Daten ohne die neueren Felder
        val oldRels = """[{"id":"main","members":["a","s","a"],"start":20162,"time":72000},{"members":["a"]}]"""
        val rel = PeopleCodec.decodeRelationships(oldRels)!!.single()
        assertEquals(listOf("a", "s"), rel.members)
        assertEquals(LocalDate(2025, 3, 15), rel.startDate)
        assertEquals(LocalTime(20, 0), rel.startTime)
        assertTrue(rel.notify)
        assertTrue(rel.meetingHint)
        assertEquals(Travel.PLANE, rel.travel)
        assertEquals(RelationKind.LOVE, rel.kind)
        assertNull(rel.farZone)
        // Unbekannte Zeitzone und Farbe außerhalb der Liste fallen weg
        val odd = """[{"id":"x","members":["a","s"],"start":0,"farZone":"Mars/Base","color":99,"kind":"neu"}]"""
        val x = PeopleCodec.decodeRelationships(odd)!!.single()
        assertNull(x.farZone)
        assertNull(x.color)
        assertEquals(RelationKind.LOVE, x.kind)
    }

    @Test
    fun writesSameFieldsAsBefore() {
        val json = PeopleCodec.encodeRelationships(relationships.take(1))
        assertEquals(
            """[{"id":"r1","members":["a","s"],"start":20162,"time":72000,"label":"","notify":true,"distance":false,""" +
                """"farZone":null,"meeting":null,"travel":"plane","kind":"love","before":null,"beforeStart":null,""" +
                """"startTitle":"","color":null,"updated":5}]""",
            json,
        )
    }

    @Test
    fun namesAndIds() {
        assertEquals("Ö.", Names.initial("öznur"))
        assertEquals("", Names.initial("  "))
        assertEquals("Alex, Sam & Kim", Names.join(listOf("Alex", "Sam", "Kim")))
        val id = newId()
        assertEquals(12, id.length)
        assertTrue(id.all { it in "0123456789abcdef" })
    }

    /** Issue #180: „Im Bild zeigen“ wird nur gespeichert, wenn es aus ist, und gehört nicht zum Abgleich */
    @Test
    fun inPictureStaysLocal() {
        assertTrue(!PeopleCodec.encodePeople(people).contains("picture"))
        val hidden = listOf(people[0].copy(inPicture = false), people[1])
        assertTrue(PeopleCodec.encodePeople(hidden).contains("\"picture\":false"))
        assertEquals(hidden, PeopleCodec.decodePeople(PeopleCodec.encodePeople(hidden)))
        assertEquals(people[0].shared, hidden[0].shared)
    }

    /** Issue #180: Platz für 40 Menschen und 50 Beziehungen, auch nach dem Aufräumen */
    @Test
    fun roomForBigPolycules() {
        val many = (1..45).map { Person("p$it", "P$it") }
        val rels = (1..55).map { Relationship("r$it", listOf("p1", "p${it % 40 + 2}"), LocalDate(2025, 3, 15)) }
        val (p, r) = PeopleCodec.sanitize(many, rels, LocalDate(2025, 3, 15))
        assertEquals(MAX_PEOPLE, p.size)
        assertEquals(40, MAX_PEOPLE)
        assertEquals(MAX_RELATIONSHIPS, r.size)
        assertEquals(50, MAX_RELATIONSHIPS)
    }

    @Test
    fun shortenNames() {
        val four = listOf("Alex", "Sam", "Kim", "Robin")
        assertEquals(four to 0, Names.shorten(four))
        val many = four + listOf("Jules", "Noa", "Mika")
        assertEquals(listOf("Alex", "Sam", "Kim") to 4, Names.shorten(many))
    }
}
