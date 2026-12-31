package app.sinceus.widget

import app.sinceus.data.LoveSettings
import app.sinceus.data.of
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ClockWidgetTest {
    private val base = LoveSettings.couple("Alex", "Sam", LocalDate.of(2025, 3, 15))
    private val main = base.relationships.first()

    @Test
    fun noPlaceWithoutZone() {
        assertNull(ClockWidget.place(base))
        // Unbekannte Zeitzone zählt nicht
        assertNull(ClockWidget.place(base.copy(relationships = listOf(main.copy(distance = true, farZone = "Mars/Base")))))
    }

    @Test
    fun widgetRelationshipComesFirst() {
        val other = main.copy(id = "other", distance = true, farZone = "Asia/Manila")
        val mine = main.copy(distance = true, farZone = "Asia/Tokyo")
        val settings = base.copy(relationships = listOf(mine, other), widgetRelationship = "other")
        assertEquals("Asia/Manila", ClockWidget.place(settings)?.farZone)
    }

    @Test
    fun longDistanceBeatsOldPlace() {
        // Ort noch eingetragen, Fernbeziehung aber aus: eine echte Fernbeziehung geht vor
        val old = main.copy(distance = false, farZone = "Asia/Tokyo")
        val far = main.copy(id = "far", distance = true, farZone = "Asia/Manila")
        assertEquals("far", ClockWidget.place(base.copy(relationships = listOf(old, far)))?.id)
        // Gibt es nur den alten Ort, zeigt das Widget ihn trotzdem
        assertEquals("Asia/Tokyo", ClockWidget.place(base.copy(relationships = listOf(old)))?.farZone)
    }
}
