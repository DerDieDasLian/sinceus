package app.sinceus.ui

import androidx.compose.runtime.Composable
import kotlinx.datetime.LocalTime
import platform.Foundation.NSCalendar
import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSDateFormatterNoStyle
import platform.Foundation.NSDateFormatterShortStyle

// Apple setzt „Uhr“ bzw. AM/PM selbst passend zur Sprache
@Composable
actual fun timeText(t: LocalTime): String {
    val date = NSCalendar.currentCalendar.dateBySettingHour(t.hour.toLong(), t.minute.toLong(), 0, NSDate(), 0u) ?: return t.toString()
    val f = NSDateFormatter()
    f.dateStyle = NSDateFormatterNoStyle
    f.timeStyle = NSDateFormatterShortStyle
    return f.stringFromDate(date)
}
