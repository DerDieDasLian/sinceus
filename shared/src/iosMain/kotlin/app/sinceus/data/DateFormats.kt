package app.sinceus.data

import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import platform.Foundation.NSCalendar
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

private fun nsDate(d: LocalDate) = NSCalendar.currentCalendar.dateFromComponents(
    NSDateComponents().apply {
        year = d.year.toLong()
        month = d.month.ordinal.toLong() + 1
        day = d.day.toLong()
        hour = 12
    },
)

private fun styled(d: LocalDate, style: NSDateFormatterStyle): String {
    val f = NSDateFormatter()
    f.dateStyle = style
    f.timeStyle = NSDateFormatterNoStyle
    return nsDate(d)?.let { f.stringFromDate(it) } ?: d.toString()
}

private fun template(d: LocalDate, skeleton: String): String {
    val f = NSDateFormatter()
    f.locale = NSLocale.currentLocale
    f.setLocalizedDateFormatFromTemplate(skeleton)
    return nsDate(d)?.let { f.stringFromDate(it) } ?: d.toString()
}

actual fun monthName(m: Month): String {
    val f = NSDateFormatter()
    f.locale = NSLocale.currentLocale
    return f.standaloneMonthSymbols.getOrNull(m.ordinal) as? String ?: m.name
}
