package app.sinceus.data

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PolyculeLayoutTest {
    private val a = Person("Alice", "Alice")
    private val b = Person("Bob", "Bob")
    private val c = Person("Charlie", "Charlie")
    private val d = Person("David", "David")

    @Test
    fun `no crossings for empty edges`() {
        assertEquals(
            0,
            PolyculeLayout.countCrossings(
                listOf(a, b, c, d),
                emptyList()
            )
        )
    }

    @Test
    fun `no crossings for a single edge`() {
        assertEquals(
            0,
            PolyculeLayout.countCrossings(
                listOf(a, b, c, d),
                listOf(a to c)
            )
        )
    }

    @Test
    fun `detects crossing edges`() {
        assertEquals(
            1,
            PolyculeLayout.countCrossings(
                listOf(a, b, c, d),
                listOf(a to c, b to d)
            )
        )
    }

    @Test
    fun `does not count non-crossing edges`() {
        assertEquals(
            0,
            PolyculeLayout.countCrossings(
                listOf(a, b, c, d),
                listOf(a to b, c to d)
            )
        )
    }

    @Test
    fun `does not count nested edges as crossings`() {
        assertEquals(
            0,
            PolyculeLayout.countCrossings(
                listOf(a, b, c, d),
                listOf(a to d, b to c)
            )
        )
    }

    @Test
    fun `ignores edges sharing a person`() {
        assertEquals(
            0,
            PolyculeLayout.countCrossings(
                listOf(a, b, c, d),
                listOf(a to c, a to d)
            )
        )
    }

    @Test
    fun `counts multiple crossings`() {
        assertEquals(
            1,
            PolyculeLayout.countCrossings(
                listOf(a, b, c, d),
                listOf(a to c, a to d, b to d)
            )
        )
    }

    @Test
    fun `minimizes crossings`() {
        val persons = mutableListOf(a, b, c, d)
        val relationships = listOf(
            Relationship("ac", listOf(a.id, c.id), startDate = LocalDate.now()),
            Relationship("bd", listOf(b.id, d.id), startDate = LocalDate.now())
        )

        val sorted = PolyculeLayout.minimizeCrossings(persons, relationships)

        assertEquals(
            0,
            PolyculeLayout.countCrossings(
                sorted,
                listOf(a to c, b to d)
            )
        )
    }

    @Test
    fun `handles empty relationships`() {
        val persons = mutableListOf(a, b, c, d)

        PolyculeLayout.minimizeCrossings(persons, emptyList())

        assertEquals(listOf(a, b, c, d), persons)
    }

    @Test
    fun `handles a single relationship`() {
        val persons = mutableListOf(a, b, c)
        val relationships = listOf(Relationship("abc", listOf(a.id, b.id, c.id), LocalDate.now()))

        PolyculeLayout.minimizeCrossings(persons, relationships)

        assertEquals(3, persons.size)
        assertTrue(persons.containsAll(listOf(a, b, c)))
    }

    @Test
    fun `does not change an already optimal ordering`() {
        val persons = mutableListOf(a, b, c, d)
        val relationships = listOf(
            Relationship("ab", listOf(a.id, b.id), LocalDate.now()),
            Relationship("cd", listOf(c.id, d.id), LocalDate.now())
        )
        val sorted = PolyculeLayout.minimizeCrossings(persons, relationships)

        assertEquals(persons, sorted)
    }


    @Test
    fun `handles screenshot polycule layout`() {
        val alex = Person("Alex", "Alex")
        val sam = Person("Sam", "Sam")
        val robin = Person("Robin", "Robin")
        val noa = Person("Noa", "Noa")
        val jo = Person("Jo", "Jo")
        val eli = Person("Eli", "Eli")
        val charlie = Person("Charlie", "Charlie")
        val mika = Person("Mika", "Mika")
        val luca = Person("Luca", "Luca")
        val sasha = Person("Sasha", "Sasha")
        val kim = Person("Kim", "Kim")
        val jules = Person("Jules", "Jules")
        val ari = Person("Ari", "Ari")
        val toni = Person("Toni", "Toni")

        // Initial circular ordering from the screenshot.
        var persons = listOf(
            alex, sam, robin, noa, jo, eli, charlie, mika, luca, sasha, kim, jules, ari, toni
        )

        val relationships = listOf(
            listOf(toni, ari),
            listOf(ari, jules),
            listOf(kim, jules),

            listOf(sasha, luca),

            listOf(alex, sam),
            listOf(sam, robin),
            listOf(robin, noa),
            listOf(noa, jo),
            listOf(jo, eli),
            listOf(eli, charlie),
            listOf(charlie, mika),

            // Additional connections.
            listOf(kim, alex),
            listOf(alex, mika),
            listOf(sam, luca)
        ).map { members -> Relationship(members.toString(), members.map{it.id}, LocalDate.now()) }

        val edges = relationships.flatMap {
            it.members.flatMapIndexed { i, a ->
                it.members.drop(i + 1).map { b -> a to b }
            }
        }.distinct()

        val optimalOrder = mutableListOf(
            alex,
            toni,
            ari,
            jules,
            kim,
            sam,
            sasha,
            luca,
            robin,
            noa,
            jo,
            eli,
            charlie,
            mika
        )

        assertEquals(
            0,
            PolyculeLayout.score(
                optimalOrder,
                edges
            )
        )

        val initialCrossings = PolyculeLayout.countCrossings(persons.asIterable().map{it.id}, edges)
        assertEquals(1, initialCrossings)

        persons = PolyculeLayout.minimizeCrossings(persons, relationships)

        val finalCrossings = PolyculeLayout.countCrossings(persons.asIterable().map{it.id}, edges)

        assertTrue(
            finalCrossings <= initialCrossings,
            "Expected fewer or equal crossings: $initialCrossings -> $finalCrossings"
        )

        assertEquals(14, persons.size)
        assertEquals(14, persons.distinct().size)
        assertEquals(0, finalCrossings, "found order: ${persons.map{it.name}}")
    }


    @Test
    fun `handles another example polycule`() {
        val r = Person("r", "r")
        val c = Person("c", "c")
        val t = Person("t", "t")
        val l = Person("l", "l")
        val j = Person("j", "j")
        val k = Person("k", "k")
        val p = Person("p", "p", "", null, 0, false)

        // Initial circular ordering from the screenshot.
        var persons = listOf(
            r, c, t, l, j, k, p
        )

        val relationships = listOf(
            listOf(j, l),
            listOf(j, k),
            listOf(r, t),
            listOf(c, l),
            listOf(t, l),
            listOf(p, k),
        ).map { members -> Relationship(members.toString(), members.map{it.id}, LocalDate.now()) }

        val edges = relationships.flatMap {
            it.members.flatMapIndexed { i, a ->
                it.members.drop(i + 1).map { b -> a to b }
            }
        }.distinct()

        val initialCrossings = PolyculeLayout.score(persons, edges)
        assertEquals(1, initialCrossings)

        persons = PolyculeLayout.minimizeCrossings(persons, relationships)

        val finalCrossings = PolyculeLayout.score(persons, edges)

        assertTrue(
            finalCrossings <= initialCrossings,
            "Expected fewer or equal crossings: $initialCrossings -> $finalCrossings"
        )

        assertEquals(0, finalCrossings, "found order: ${persons.map{it.name}}")
    }

}
