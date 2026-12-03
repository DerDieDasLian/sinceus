package app.sinceus.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Locale

/** Prüft die eingebaute Städteliste (assets/cities.txt) und die Suche darin */
class PlacesTest {
    private val places by lazy { File("src/main/assets/cities.txt").useLines { Places.parse(it) } }

    @Test
    fun listIsComplete() {
        assertTrue(places.size > 20_000)
        // Jede Zeitzone der Liste muss Android kennen, sonst gäbe es beim Auswählen einen Fehler
        assertTrue(places.all { Distance.isZone(it.zone) })
    }

    @Test
    fun ufaIsFound() {
        val hit = Places.search(places, "ufa").first()
        assertEquals("Ufa", hit.shown)
        assertEquals("RU", hit.place.country)
        assertEquals("Asia/Yekaterinburg", hit.place.zone)
    }

    @Test
    fun otherNamesAndAccentsAreFound() {
        // Gefunden über den deutschen Namen, gezeigt wird auch der deutsche Name
        val munich = Places.search(places, "Münch").first()
        assertEquals("München", munich.shown)
        assertEquals("Europe/Berlin", munich.place.zone)
        assertEquals("München", Places.search(places, "munchen").first().shown)
        assertEquals("Asia/Yekaterinburg", Places.search(places, "Уфа").first().place.zone)
    }

    @Test
    fun biggerCitiesComeFirst() {
        assertEquals("Paris", Places.search(places, "paris").first().place.name)
        assertEquals("FR", Places.search(places, "paris").first().place.country)
        assertTrue(Places.search(places, "").isEmpty())
    }

    @Test
    fun zonesOfACountry() {
        assertEquals(listOf("Europe/Berlin"), Places.zonesOf(places, "DE").map { it.zone })
        assertTrue(Places.zonesOf(places, "RU").size > 5)
        assertTrue(Places.zonesOf(places, "RU").any { it.zone == "Asia/Yekaterinburg" })
    }

    @Test
    fun countryNamesAreTranslated() {
        assertEquals("Russland", Places.countryName("RU", Locale.GERMAN))
        assertEquals("Russia", Places.countryName("RU", Locale.ENGLISH))
        assertTrue(Places.countries(places, Locale.GERMAN).contains("DE"))
    }

    @Test
    fun parseSkipsBrokenLines() {
        val list = Places.parse(sequenceOf("# Kommentar", "Z\tEurope/Berlin", "Berlin\tDE\t0\tBerlín", "Kaputt\tDE\t9", "Kurz"))
        assertEquals(1, list.size)
        assertEquals(listOf("Berlín"), list.single().alternates)
    }
}
