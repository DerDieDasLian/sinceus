package app.sinceus.ui

import androidx.compose.runtime.Composable
import kotlinx.datetime.LocalTime
import platform.Foundation.NSCalendar
import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSDateFormatterNoStyle
import platform.Foundation.NSDateFormatterShortStyle
import platform.Foundation.NSLocale
import platform.Foundation.currentLocale

// Apple setzt „Uhr“ bzw. AM/PM selbst passend zur Sprache
@Composable
actual fun timeText(t: LocalTime): String {
    val date = NSCalendar.currentCalendar.dateBySettingHour(t.hour.toLong(), t.minute.toLong(), 0, NSDate(), 0u) ?: return t.toString()
    val f = NSDateFormatter()
    f.dateStyle = NSDateFormatterNoStyle
    f.timeStyle = NSDateFormatterShortStyle
    return f.stringFromDate(date)
}

// Ohne „a“ (AM/PM) in der Vorlage nutzt das Gerät 24 Stunden
@Composable
actual fun is24Hour(): Boolean =
    NSDateFormatter.dateFormatFromTemplate("j", 0u, NSLocale.currentLocale)?.contains('a') != true
