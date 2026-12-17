package app.sinceus.data

import kotlinx.datetime.LocalDate
import kotlinx.datetime.toJavaLocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

actual fun longDate(d: LocalDate): String = d.toJavaLocalDate().format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG))

actual fun mediumDate(d: LocalDate): String = d.toJavaLocalDate().format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))

actual fun dateWithWeekday(d: LocalDate): String =
    d.toJavaLocalDate().format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.getDefault()))

actual fun dayAndMonth(d: LocalDate): String =
    d.toJavaLocalDate().format(DateTimeFormatter.ofPattern("d MMMM", Locale.getDefault()))
