package app.sinceus.data

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.abs

/** Fernbeziehung: Tage bis zum nächsten Treffen und die Uhrzeit am anderen Ort */
object Distance {
    fun isZone(id: String?): Boolean = id != null && runCatching { ZoneId.of(id) }.isSuccess

    /** Tage bis zum Treffen: 0 = heute, null = keins eingetragen oder schon vorbei */
    fun daysUntil(meeting: LocalDate?, today: LocalDate): Long? =
        meeting?.takeIf { !it.isBefore(today) }?.let { ChronoUnit.DAYS.between(today, it) }

    /** Unterschied in Minuten zwischen [far] und [here] im Moment [now], positiv = dort ist es später */
    fun offsetMinutes(far: ZoneId, here: ZoneId, now: Instant): Int =
        (far.rules.getOffset(now).totalSeconds - here.rules.getOffset(now).totalSeconds) / 60

    /** „America/New_York“ wird „New York“ */
    fun cityName(zone: String): String = zone.substringAfterLast('/').replace('_', ' ')

    /** Abstand zur Weltzeit im Moment [now], z. B. „UTC+5“, „UTC-3:30“ oder „UTC“ */
    fun utcLabel(zone: ZoneId, now: Instant): String {
        val minutes = zone.rules.getOffset(now).totalSeconds / 60
        if (minutes == 0) return "UTC"
        val sign = if (minutes > 0) "+" else "-"
        val h = abs(minutes) / 60
        val m = abs(minutes) % 60
        return if (m == 0) "UTC$sign$h" else "UTC$sign$h:" + m.toString().padStart(2, '0')
    }
}
