package app.sinceus.data

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

/** Fernbeziehung: Tage bis zum nächsten Treffen und die Uhrzeit am anderen Ort */
object Distance {
    /** Eine Stadt zur Auswahl: Zeitzone, Stadtname und Name der Zeitzone */
    data class City(val zone: String, val name: String, val zoneName: String)

    /** Erdteile, deren Zeitzonen als Städte zur Auswahl stehen */
    val REGIONS = setOf("Africa", "America", "Antarctica", "Asia", "Atlantic", "Australia", "Europe", "Indian", "Pacific")

    fun isZone(id: String?): Boolean = id != null && runCatching { TimeZone.of(id) }.isSuccess

    /** Tage bis zum Treffen: 0 = heute, null = keins eingetragen oder schon vorbei */
    fun daysUntil(meeting: LocalDate?, today: LocalDate): Long? =
        meeting?.takeIf { !it.isBefore(today) }?.let { daysBetween(today, it) }

    /** „America/New_York“ wird „New York“ */
    fun cityName(zone: String): String = zone.substringAfterLast('/').replace('_', ' ')

    /** Passt die Stadt zur Suche? Gesucht wird im Stadtnamen, im Namen der Zeitzone und in der ID */
    fun matches(city: City, query: String): Boolean {
        val q = query.trim()
        return q.isEmpty() || listOf(city.name, city.zoneName, city.zone).any { it.contains(q, ignoreCase = true) }
    }
}
