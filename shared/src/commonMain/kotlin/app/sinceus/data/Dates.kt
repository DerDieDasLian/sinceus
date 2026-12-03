package app.sinceus.data

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.YearMonth
import kotlinx.datetime.daysUntil
import kotlinx.datetime.minus
import kotlinx.datetime.monthsUntil
import kotlinx.datetime.number
import kotlinx.datetime.onDay
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.todayIn
import kotlinx.datetime.yearMonth
import kotlin.time.Clock
import kotlin.time.Instant

/*
 * Kleine Helfer für Datum und Uhrzeit, die auf allen Plattformen gleich funktionieren
 * (kotlinx-datetime). Die Namen sind dieselben wie bei java.time, das die App bis Version 3.6
 * benutzt hat. So liest sich der Code wie vorher, und die Rechnungen bleiben gleich:
 * Monate und Jahre klemmen auf das Monatsende (31.01. + 1 Monat = 28.02., 29.02. + 1 Jahr = 28.02.).
 */

fun LocalDate.plusDays(days: Long): LocalDate = plus(days, DateTimeUnit.DAY)
fun LocalDate.minusDays(days: Long): LocalDate = minus(days, DateTimeUnit.DAY)
fun LocalDate.plusWeeks(weeks: Long): LocalDate = plus(weeks, DateTimeUnit.WEEK)
fun LocalDate.minusWeeks(weeks: Long): LocalDate = minus(weeks, DateTimeUnit.WEEK)
fun LocalDate.plusMonths(months: Long): LocalDate = plus(months, DateTimeUnit.MONTH)
fun LocalDate.minusMonths(months: Long): LocalDate = minus(months, DateTimeUnit.MONTH)
fun LocalDate.plusYears(years: Long): LocalDate = plus(years, DateTimeUnit.YEAR)
fun LocalDate.minusYears(years: Long): LocalDate = minus(years, DateTimeUnit.YEAR)

fun LocalDate.isAfter(other: LocalDate): Boolean = this > other
fun LocalDate.isBefore(other: LocalDate): Boolean = this < other

/** Monat als Zahl, 1 = Januar */
val LocalDate.monthValue: Int get() = month.number

/** Gleicher Tag in [year]; der 29.02. wird in Nicht-Schaltjahren zum 28.02. */
fun LocalDate.withYear(year: Int): LocalDate = YearMonth(year, month).let { it.onDay(minOf(day, it.numberOfDays)) }

/** Tage seit dem 01.01.1970, so werden Daten gespeichert */
fun LocalDate.toEpochDay(): Long = toEpochDays()
fun LocalDate.Companion.ofEpochDay(day: Long): LocalDate = fromEpochDays(day)
fun LocalDate.Companion.of(year: Int, month: Int, day: Int): LocalDate = LocalDate(year, month, day)

/** Heute in [zone], normalerweise der Zeitzone des Geräts */
fun LocalDate.Companion.now(zone: TimeZone = TimeZone.currentSystemDefault()): LocalDate = Clock.System.todayIn(zone)

/** Ganze Tage von [from] bis [to], negativ wenn [to] davor liegt */
fun daysBetween(from: LocalDate, to: LocalDate): Long = from.daysUntil(to).toLong()

/** Ganze Wochen von [from] bis [to] */
fun weeksBetween(from: LocalDate, to: LocalDate): Long = daysBetween(from, to) / 7

/** Ganze Monate von [from] bis [to] */
fun monthsBetween(from: LocalDate, to: LocalDate): Long = from.monthsUntil(to).toLong()

/** Ganze Monate von [from] bis [to], die Uhrzeit zählt mit (ein Monat ist erst zur selben Uhrzeit voll) */
fun monthsBetween(from: LocalDateTime, to: LocalDateTime): Long = monthsBetween(from.date, endDate(from, to))

/** Ganze Tage von [from] bis [to], die Uhrzeit zählt mit */
fun daysBetween(from: LocalDateTime, to: LocalDateTime): Long = daysBetween(from.date, endDate(from, to))

/** Wie java.time: ist die Uhrzeit am Ende noch nicht erreicht, zählt der letzte Tag nicht voll */
private fun endDate(from: LocalDateTime, to: LocalDateTime): LocalDate = when {
    to.date > from.date && to.time < from.time -> to.date.minusDays(1)
    to.date < from.date && to.time > from.time -> to.date.plusDays(1)
    else -> to.date
}

fun LocalTime.Companion.ofSecondOfDay(seconds: Long): LocalTime = fromSecondOfDay(seconds.toInt())
val LocalTime.Companion.MIDNIGHT: LocalTime get() = LocalTime(0, 0)

/** Jetzt in [zone], normalerweise der Zeitzone des Geräts */
fun LocalDateTime.Companion.now(zone: TimeZone = TimeZone.currentSystemDefault()): LocalDateTime =
    Clock.System.now().toLocalDateTime(zone)

/** Datum und Uhrzeit von [epochMillis] in [zone] */
fun dateTimeOfMillis(epochMillis: Long, zone: TimeZone = TimeZone.currentSystemDefault()): LocalDateTime =
    Instant.fromEpochMilliseconds(epochMillis).toLocalDateTime(zone)

/** Kalendertag von [epochMillis] in [zone] */
fun dateOfMillis(epochMillis: Long, zone: TimeZone = TimeZone.currentSystemDefault()): LocalDate =
    Instant.fromEpochMilliseconds(epochMillis).toLocalDateTime(zone).date

private const val MILLIS_PER_DAY = 86_400_000L

/** Mitternacht in UTC als Millisekunden, so erwarten Datumsauswahlen ihre Werte */
fun LocalDate.toUtcMillis(): Long = toEpochDay() * MILLIS_PER_DAY

/** Gegenstück zu [toUtcMillis] */
fun LocalDate.Companion.ofUtcMillis(millis: Long): LocalDate = ofEpochDay(millis.floorDiv(MILLIS_PER_DAY))

/** Jetzt in Millisekunden seit 1970, wie System.currentTimeMillis() */
fun nowMillis(): Long = Clock.System.now().toEpochMilliseconds()

// Monate für den Kalender

fun YearMonth.atDay(day: Int): LocalDate = onDay(day)
fun YearMonth.atEndOfMonth(): LocalDate = lastDay
fun YearMonth.lengthOfMonth(): Int = numberOfDays
val YearMonth.monthValue: Int get() = month.number
fun YearMonth.plusMonths(months: Long): YearMonth = plus(months, DateTimeUnit.MONTH)
fun YearMonth.minusMonths(months: Long): YearMonth = minus(months, DateTimeUnit.MONTH)
fun YearMonth.Companion.from(date: LocalDate): YearMonth = date.yearMonth
fun YearMonth.Companion.of(year: Int, month: Int): YearMonth = YearMonth(year, month)
fun YearMonth.Companion.now(zone: TimeZone = TimeZone.currentSystemDefault()): YearMonth = LocalDate.now(zone).yearMonth
