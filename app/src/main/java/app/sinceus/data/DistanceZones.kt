package app.sinceus.data

import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import java.util.TimeZone

// Teile der Fernbeziehung, die Namen und Regeln der Zeitzonen von Android brauchen

/** Unterschied in Minuten zwischen [far] und [here] im Moment [now], positiv = dort ist es später */
fun Distance.offsetMinutes(far: ZoneId, here: ZoneId, now: Instant): Int =
    (far.rules.getOffset(now).totalSeconds - here.rules.getOffset(now).totalSeconds) / 60

/** Alle Städte mit eigener Zeitzone, nach Namen sortiert */
fun Distance.cities(locale: Locale): List<Distance.City> = ZoneId.getAvailableZoneIds()
    .filter { id -> id.substringBefore('/') in REGIONS && id.count { it == '/' } >= 1 }
    .map { id -> Distance.City(id, cityName(id), TimeZone.getTimeZone(id).getDisplayName(false, TimeZone.LONG, locale)) }
    .distinctBy { it.name to it.zoneName }
    .sortedBy { it.name.lowercase(locale) }
