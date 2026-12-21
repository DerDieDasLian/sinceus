package app.sinceus.data

import android.text.format.DateFormat
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toJavaDayOfWeek
import kotlinx.datetime.toKotlinDayOfWeek
import kotlinx.datetime.Month
import kotlinx.datetime.toJavaMonth
import kotlinx.datetime.toJavaLocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.time.temporal.WeekFields
import java.util.Locale

actual fun longDate(d: LocalDate): String = d.toJavaLocalDate().format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG))

actual fun mediumDate(d: LocalDate): String = d.toJavaLocalDate().format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))

actual fun dateWithWeekday(d: LocalDate): String = best(d, "EEEdMMMyyyy")

actual fun dayAndMonth(d: LocalDate): String = best(d, "dMMMM")

private fun best(d: LocalDate, skeleton: String): String {
    val locale = Locale.getDefault()
    return d.toJavaLocalDate().format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale))
}

actual fun monthName(m: Month): String = m.toJavaMonth().getDisplayName(TextStyle.FULL_STANDALONE, Locale.getDefault())

actual fun monthAndYear(year: Int, month: Month): String {
    val locale = Locale.getDefault()
    return java.time.YearMonth.of(year, month.toJavaMonth())
        .format(DateTimeFormatter.ofPattern("LLLL yyyy", locale))
        .replaceFirstChar { it.titlecase(locale) }
}

actual fun firstDayOfWeek(): DayOfWeek = WeekFields.of(Locale.getDefault()).firstDayOfWeek.toKotlinDayOfWeek()

actual fun narrowDayName(d: DayOfWeek): String = d.toJavaDayOfWeek().getDisplayName(TextStyle.NARROW, Locale.getDefault())
