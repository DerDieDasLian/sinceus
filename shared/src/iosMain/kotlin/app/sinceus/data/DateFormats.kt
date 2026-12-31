package app.sinceus.data

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarIdentifierGregorian
import platform.Foundation.NSDateComponents
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSDateFormatterLongStyle
import platform.Foundation.NSDateFormatterMediumStyle
import platform.Foundation.NSDateFormatterNoStyle
import platform.Foundation.NSDateFormatterStyle
import platform.Foundation.NSLocale
import platform.Foundation.currentLocale

actual fun longDate(d: LocalDate): String = styled(d, NSDateFormatterLongStyle)

actual fun mediumDate(d: LocalDate): String = styled(d, NSDateFormatterMediumStyle)

actual fun dateWithWeekday(d: LocalDate): String = template(d, "EEEdMMMyyyy")

actual fun dayAndMonth(d: LocalDate): String = template(d, "dMMMM")

/**
 * Die App rechnet im gregorianischen Kalender. Ist am iPhone ein anderer eingestellt (z. B.
 * buddhistisch oder japanisch), wären Jahr und Monate sonst falsch. Wie auf Android bleiben
 * Daten deshalb gregorianisch, nur Sprache und Schreibweise kommen vom iPhone.
 */
private val gregorian: NSCalendar = NSCalendar.calendarWithIdentifier(NSCalendarIdentifierGregorian) ?: NSCalendar.currentCalendar

private fun formatter() = NSDateFormatter().apply {
    calendar = gregorian
    locale = NSLocale.currentLocale
}

private fun nsDate(d: LocalDate) = gregorian.dateFromComponents(
    NSDateComponents().apply {
        year = d.year.toLong()
        month = d.month.ordinal.toLong() + 1
        day = d.day.toLong()
        hour = 12
    },
)

private fun styled(d: LocalDate, style: NSDateFormatterStyle): String {
    val f = formatter()
    f.dateStyle = style
    f.timeStyle = NSDateFormatterNoStyle
    return nsDate(d)?.let { f.stringFromDate(it) } ?: d.toString()
}

private fun template(d: LocalDate, skeleton: String): String {
    val f = formatter()
    f.setLocalizedDateFormatFromTemplate(skeleton)
    return nsDate(d)?.let { f.stringFromDate(it) } ?: d.toString()
}

actual fun monthName(m: Month): String {
    val f = formatter()
    return f.standaloneMonthSymbols.getOrNull(m.ordinal) as? String ?: m.name
}

actual fun monthAndYear(year: Int, month: Month): String {
    val f = formatter()
    f.setLocalizedDateFormatFromTemplate("LLLLy")
    val text = nsDate(LocalDate(year, month, 1))?.let { f.stringFromDate(it) } ?: "${month.name} $year"
    return text.replaceFirstChar { it.titlecase() }
}

// NSCalendar zählt Wochentage ab Sonntag = 1
actual fun firstDayOfWeek(): DayOfWeek =
    DayOfWeek.entries[((NSCalendar.currentCalendar.firstWeekday.toInt() + 5) % 7)]

actual fun narrowDayName(d: DayOfWeek): String {
    val f = formatter()
    // Symbole beginnen mit Sonntag, DayOfWeek mit Montag
    return f.veryShortStandaloneWeekdaySymbols.getOrNull((d.ordinal + 1) % 7) as? String ?: d.name.take(1)
}
