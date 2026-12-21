package app.sinceus.data

import kotlinx.datetime.TimeZone
import kotlinx.datetime.offsetAt
import kotlin.math.abs
import kotlin.time.Instant

// Teile der Fernbeziehung, die die Regeln der Zeitzonen brauchen

/** Unterschied in Minuten zwischen [far] und [here] im Moment [now], positiv = dort ist es später */
fun Distance.offsetMinutes(far: TimeZone, here: TimeZone, now: Instant): Int =
    (far.offsetAt(now).totalSeconds - here.offsetAt(now).totalSeconds) / 60

/** Abstand zur Weltzeit im Moment [now], z. B. „UTC+5“, „UTC-3:30“ oder „UTC“ */
fun Distance.utcLabel(zone: TimeZone, now: Instant): String {
    val minutes = zone.offsetAt(now).totalSeconds / 60
    if (minutes == 0) return "UTC"
    val sign = if (minutes > 0) "+" else "-"
    val h = abs(minutes) / 60
    val m = abs(minutes) % 60
    return if (m == 0) "UTC$sign$h" else "UTC$sign$h:" + m.toString().padStart(2, '0')
}
