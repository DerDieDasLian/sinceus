package app.sinceus.data

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month

/*
 * Datum als Text in der Sprache und im Format des Geräts. Jede Plattform nutzt dafür
 * ihre eigenen Regeln (Android/Desktop: java.time, iPhone: NSDateFormatter).
 */

/** Langes Datum, z. B. „15. März 2025“ oder „March 15, 2025“ */
expect fun longDate(d: LocalDate): String

/** Mittleres Datum, z. B. „15.03.2025“ oder „Mar 15, 2025“ */
expect fun mediumDate(d: LocalDate): String

/** Kurzes Datum mit Wochentag, z. B. „Fr., 30. Okt. 2026“ oder „Fri, Oct 30, 2026“ */
expect fun dateWithWeekday(d: LocalDate): String

/** Tag und Monat ohne Jahr, z. B. „12. Juli“ oder „July 12“ */
expect fun dayAndMonth(d: LocalDate): String

/** Voller Monatsname zum Alleinstehen, z. B. „Juli“ */
expect fun monthName(m: Month): String

/** Monat mit Jahr für Überschriften, z. B. „März 2025“ */
expect fun monthAndYear(year: Int, month: Month): String

/** Erster Tag der Woche in der Region des Geräts */
expect fun firstDayOfWeek(): DayOfWeek

/** Ganz kurzer Name eines Wochentags für Kalenderköpfe, z. B. „M“ */
expect fun narrowDayName(d: DayOfWeek): String
