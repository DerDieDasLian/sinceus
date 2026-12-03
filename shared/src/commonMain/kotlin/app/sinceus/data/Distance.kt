package app.sinceus.data

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone

/** Fernbeziehung: Tage bis zum nächsten Treffen und die Uhrzeit am anderen Ort */
object Distance {
    fun isZone(id: String?): Boolean = id != null && runCatching { TimeZone.of(id) }.isSuccess

    /** Tage bis zum Treffen: 0 = heute, null = keins eingetragen oder schon vorbei */
    fun daysUntil(meeting: LocalDate?, today: LocalDate): Long? =
        meeting?.takeIf { !it.isBefore(today) }?.let { daysBetween(today, it) }

    /** „America/New_York“ wird „New York“ */
    fun cityName(zone: String): String = zone.substringAfterLast('/').replace('_', ' ')
}
