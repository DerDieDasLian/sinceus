package app.sinceus.data

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.periodUntil
import kotlinx.datetime.toInstant

/** Wie lange ihr schon zusammen seid, in verschiedenen Einheiten. */
data class Together(
    val period: DatePeriod,
    val totalMonths: Long,
    val totalWeeks: Long,
    val totalDays: Long,
)

enum class MilestoneKind { YEARS, MONTHS, DAYS, WEEKS, MOMENT, BIRTHDAY, PLANNED, HALF_LIFE }

/**
 * Bei [MilestoneKind.MOMENT] ist [value] die Anzahl Jahre und [title] der Name des Moments,
 * bei [MilestoneKind.BIRTHDAY] und [MilestoneKind.HALF_LIFE] ist [title] der Name des Menschen,
 * bei [MilestoneKind.PLANNED] (ein geplanter Moment in der Zukunft) der Name des Moments.
 */
data class Milestone(val kind: MilestoneKind, val value: Long, val date: LocalDate, val title: String? = null)

object LoveMath {

    fun together(start: LocalDate, today: LocalDate): Together {
        val from = minOf(start, today)
        val to = maxOf(start, today)
        return Together(
            period = from.periodUntil(to),
            totalMonths = monthsBetween(from, to),
            totalWeeks = weeksBetween(from, to),
            totalDays = daysBetween(from, to),
        )
    }

    /** Alle besonderen Anlässe, die genau auf [day] fallen. */
    fun milestonesOn(start: LocalDate, day: LocalDate): List<Milestone> {
        if (!day.isAfter(start)) return emptyList()
        val result = mutableListOf<Milestone>()
        // plusMonths klemmt auf das Monatsende (31.01. + 1 Monat = 28.02.), MONTHS.between
        // zählt dort aber noch einen Monat weniger, daher auch den Folgemonat prüfen
        val months = monthsBetween(start, day).let { m ->
            if (start.plusMonths(m + 1) == day) m + 1 else m
        }
        if (months > 0 && start.plusMonths(months) == day) {
            if (months % 12 == 0L) {
                result += Milestone(MilestoneKind.YEARS, months / 12, day)
            } else {
                result += Milestone(MilestoneKind.MONTHS, months, day)
            }
        }
        val days = daysBetween(start, day)
        if (isSpecialDayCount(days)) result += Milestone(MilestoneKind.DAYS, days, day)
        if (days % 7 == 0L && isSpecialWeekCount(days / 7)) {
            result += Milestone(MilestoneKind.WEEKS, days / 7, day)
        }
        return result
    }

    /** Die nächsten [count] besonderen Tage nach [today] (exklusiv). */
    fun upcoming(start: LocalDate, today: LocalDate, count: Int = 4): List<Milestone> {
        val result = mutableListOf<Milestone>()
        var day = maxOf(today, start).plusDays(1)
        // Spätestens nach gut einem Monat gibt es den nächsten Monatstag
        val limit = day.plusYears(2)
        while (result.size < count && day.isBefore(limit)) {
            result += milestonesOn(start, day)
            day = day.plusDays(1)
        }
        return result.take(count)
    }

    /** Datum des letzten besonderen Tags bis einschließlich [today], sonst der Starttag. */
    fun previousMilestoneDate(start: LocalDate, today: LocalDate): LocalDate {
        var day = today
        while (day.isAfter(start)) {
            if (milestonesOn(start, day).isNotEmpty()) return day
            day = day.minusDays(1)
        }
        return start
    }

    fun isSpecialDayCount(days: Long): Boolean {
        if (days <= 0) return false
        if (days == 50L) return true
        if (days % 100 == 0L) return true
        return days >= 111 && isRepdigit(days)
    }

    fun isSpecialWeekCount(weeks: Long): Boolean =
        weeks > 0 && weeks % 50 == 0L

    private fun isRepdigit(n: Long): Boolean {
        val s = n.toString()
        return s.length > 1 && s.all { it == s[0] }
    }
}

/** Sekundengenauer Abstand zwischen zwei Zeitpunkten, für den Live-Zähler. */
data class LiveSpan(
    val years: Int,
    val months: Int,
    val days: Int,
    val hours: Int,
    val minutes: Int,
    val seconds: Int,
    val totalMonths: Long,
    val totalDays: Long,
    val totalHours: Long,
    val totalMinutes: Long,
    val totalSeconds: Long,
)

fun liveSpan(
    a: LocalDateTime,
    b: LocalDateTime,
    zone: TimeZone = TimeZone.currentSystemDefault(),
): LiveSpan {
    val from = minOf(a, b)
    val to = maxOf(a, b)
    // Uhrzeit-Anteil: wenn die Uhrzeit "zurückliegt", zählt der letzte Tag noch nicht voll
    var endDate = to.date
    var secsOfDay = to.time.toSecondOfDay() - from.time.toSecondOfDay()
    if (secsOfDay < 0) {
        endDate = endDate.minusDays(1)
        secsOfDay += 24 * 3600
    }
    val p = from.date.periodUntil(endDate)
    val total = (to.toInstant(zone) - from.toInstant(zone)).inWholeSeconds
    return LiveSpan(
        years = p.years,
        months = p.months,
        days = p.days,
        hours = secsOfDay / 3600,
        minutes = secsOfDay / 60 % 60,
        seconds = secsOfDay % 60,
        totalMonths = monthsBetween(from, to),
        totalDays = daysBetween(from, to),
        totalHours = total / 3600,
        totalMinutes = total / 60,
        totalSeconds = total,
    )
}
