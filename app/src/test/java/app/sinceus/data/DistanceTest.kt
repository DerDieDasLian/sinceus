package app.sinceus.data

import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlinx.datetime.TimeZone
import kotlin.time.Instant

// JSON braucht die echte Android-Umgebung, daher Robolectric
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DistanceTest {
    private val today = LocalDate.of(2026, 10, 3)

    @Test
    fun daysUntilTheMeeting() {
        assertEquals(12L, Distance.daysUntil(today.plusDays(12), today))
        assertEquals(0L, Distance.daysUntil(today, today))
        assertNull(Distance.daysUntil(today.minusDays(1), today))
        assertNull(Distance.daysUntil(null, today))
    }

    @Test
    fun offsetFollowsSummerTime() {
        val berlin = TimeZone.of("Europe/Berlin")
        val newYork = TimeZone.of("America/New_York")
        // Im Sommer sechs Stunden, im Herbst kurz fünf, weil die USA später auf Winterzeit gehen
        assertEquals(-360, Distance.offsetMinutes(newYork, berlin, Instant.parse("2026-07-01T12:00:00Z")))
        assertEquals(-300, Distance.offsetMinutes(newYork, berlin, Instant.parse("2026-10-27T12:00:00Z")))
        assertEquals(210, Distance.offsetMinutes(TimeZone.of("Asia/Kolkata"), berlin, Instant.parse("2026-07-01T12:00:00Z")))
    }

    @Test
    fun utcLabelShowsTheOffset() {
        val summer = Instant.parse("2026-07-01T12:00:00Z")
        assertEquals("UTC+5", Distance.utcLabel(TimeZone.of("Asia/Yekaterinburg"), summer))
        assertEquals("UTC+2", Distance.utcLabel(TimeZone.of("Europe/Berlin"), summer))
        assertEquals("UTC-2:30", Distance.utcLabel(TimeZone.of("America/St_Johns"), summer))
        assertEquals("UTC+5:30", Distance.utcLabel(TimeZone.of("Asia/Kolkata"), summer))
        assertEquals("UTC", Distance.utcLabel(TimeZone.of("UTC"), summer))
    }

    @Test
    fun relationshipKeepsDistanceSettings() {
        val r = Relationship("r", listOf("a", "b"), today, distance = true, farZone = "Asia/Yekaterinburg", farPlace = "Ufa", nextMeeting = today.plusDays(5))
        val back = PeopleCodec.decodeRelationships(PeopleCodec.encodeRelationships(listOf(r)))!!.single()
        assertEquals(r, back)
        val old = PeopleCodec.decodeRelationships("""[{"id":"r","members":["a","b"],"start":0}]""")!!.single()
        assertEquals(false, old.distance)
        assertNull(old.farZone)
        assertEquals("", old.farPlace)
        assertNull(old.farPlaceName)
        assertEquals("Ufa", r.farPlaceName)
        assertEquals("Tokyo", r.copy(farZone = "Asia/Tokyo", farPlace = "").farPlaceName)
        assertNull(old.nextMeeting)
    }
}
