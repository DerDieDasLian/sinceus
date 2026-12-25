package app.sinceus.screens

import app.sinceus.data.Moment
import app.sinceus.data.YearReview

/** Was als Bild geteilt werden soll; die Plattform zeichnet das Bild und öffnet das Teilen-Menü */
sealed interface ShareRequest {
    /** Karte mit euren Namen und Tagen zusammen, [text] kommt als Begleittext mit (null = Standardtext) */
    data class Card(val text: String? = null) : ShareRequest

    data class OfMoment(val moment: Moment) : ShareRequest

    data class Year(val review: YearReview) : ShareRequest

    /** Fotobuch als PDF mit [moments] (schon sortiert), eine Seite pro Moment */
    data class Photobook(val moments: List<Moment>) : ShareRequest
}
