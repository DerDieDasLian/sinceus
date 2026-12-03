package app.sinceus.data

import java.time.Instant
import java.time.ZoneId
import kotlin.math.abs

// Teile der Fernbeziehung, die Namen und Regeln der Zeitzonen von Android brauchen

/** Unterschied in Minuten zwischen [far] und [here] im Moment [now], positiv = dort ist es später */
fun Distance.offsetMinutes(far: ZoneId, here: ZoneId, now: Instant): Int =
    (far.rules.getOffset(now).totalSeconds - here.rules.getOffset(now).totalSeconds) / 60

/** Abstand zur Weltzeit im Moment [now], z. B. „UTC+5“, „UTC-3:30“ oder „UTC“ */
fun Distance.utcLabel(zone: ZoneId, now: Instant): String {
    val minutes = zone.rules.getOffset(now).totalSeconds / 60
    if (minutes == 0) return "UTC"
    val sign = if (minutes > 0) "+" else "-"
    val h = abs(minutes) / 60
    val m = abs(minutes) % 60
    return if (m == 0) "UTC$sign$h" else "UTC$sign$h:" + m.toString().padStart(2, '0')
}
