package app.sinceus.data

import android.content.Context
import android.text.format.DateFormat
import androidx.annotation.PluralsRes
import app.sinceus.R
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.toJavaLocalTime
import java.time.ZoneId
import java.util.Date

/** Alle sprachabhängigen Texte, die aus Zahlen und Daten zusammengesetzt werden. */
object Texts {

    fun count(context: Context, @PluralsRes id: Int, n: Long): String =
        context.resources.getQuantityString(id, n.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(), formatNumber(n))

    /** "1 Jahr, 5 Monate und 3 Tage", mit [dative] passend für "seit 5 Monaten". */
    fun period(context: Context, p: DatePeriod, dative: Boolean = false): String {
        val parts = buildList {
            if (p.years > 0) add(count(context, if (dative) R.plurals.years_dative else R.plurals.years, p.years.toLong()))
            if (p.months > 0) add(count(context, if (dative) R.plurals.months_dative else R.plurals.months, p.months.toLong()))
            if (p.days > 0 || isEmpty()) {
                add(count(context, if (dative) R.plurals.days_dative else R.plurals.days, p.days.toLong()))
            }
        }
        return if (parts.size == 1) {
            parts[0]
        } else {
            parts.dropLast(1).joinToString(", ") + context.getString(R.string.and_word) + parts.last()
        }
    }

    fun milestoneTitle(context: Context, m: Milestone): String = if (CounterMath.isCounter(m)) {
        // Zähler eines Moments, z. B. „Hochzeit: 100 Tage“ (Issue #113)
        context.getString(R.string.counter_milestone_title, m.title.orEmpty(), plainTitle(context, m))
    } else {
        plainTitle(context, m)
    }

    private fun plainTitle(context: Context, m: Milestone): String = when (m.kind) {
        MilestoneKind.YEARS -> context.getString(R.string.anniversary_title, formatNumber(m.value))
        MilestoneKind.MONTHS -> count(context, R.plurals.months, m.value)
        MilestoneKind.DAYS -> count(context, R.plurals.days, m.value)
        MilestoneKind.WEEKS -> count(context, R.plurals.weeks, m.value)
        MilestoneKind.MOMENT -> context.getString(
            R.string.moment_anniversary_title,
            m.title.orEmpty(),
            count(context, R.plurals.years, m.value),
        )
        MilestoneKind.BIRTHDAY -> context.getString(R.string.birthday_title, m.title.orEmpty())
        MilestoneKind.PLANNED -> m.title.orEmpty()
        MilestoneKind.HALF_LIFE -> context.getString(R.string.half_life_title, m.title.orEmpty())
    }

    fun milestoneMessage(context: Context, m: Milestone): String = if (CounterMath.isCounter(m)) {
        context.getString(R.string.msg_counter, m.title.orEmpty(), plainTitle(context, m))
    } else {
        plainMessage(context, m)
    }

    private fun plainMessage(context: Context, m: Milestone): String = when (m.kind) {
        MilestoneKind.YEARS -> context.getString(
            R.string.msg_anniversary,
            milestoneTitle(context, m),
            count(context, R.plurals.years_dative, m.value),
        )
        MilestoneKind.MONTHS -> context.getString(R.string.msg_exact, milestoneTitle(context, m))
        MilestoneKind.MOMENT -> context.getString(
            R.string.notify_moment,
            count(context, R.plurals.years_dative, m.value),
            m.title.orEmpty(),
        )
        MilestoneKind.BIRTHDAY -> context.getString(R.string.msg_birthday, m.title.orEmpty())
        MilestoneKind.PLANNED -> context.getString(R.string.msg_planned, m.title.orEmpty())
        MilestoneKind.HALF_LIFE -> context.getString(R.string.msg_half_life, m.title.orEmpty())
        else -> context.getString(R.string.msg_together, milestoneTitle(context, m))
    }

    /** „Heute vor 2 Jahren: Erstes Date“ */
    fun momentMessage(context: Context, m: Moment, years: Int): String =
        context.getString(R.string.notify_moment, count(context, R.plurals.years_dative, years.toLong()), m.title)

    /** Uhrzeit im Format des Geräts (12/24 Stunden), z. B. "09:00 Uhr" oder "9:00 AM". */
    fun time(context: Context, t: LocalTime): String {
        val date = Date.from(java.time.LocalDate.now().atTime(t.toJavaLocalTime()).atZone(ZoneId.systemDefault()).toInstant())
        return context.getString(R.string.time_value, DateFormat.getTimeFormat(context).format(date))
    }

    // Datumsformate liegen im gemeinsamen Teil (DateFormats.kt)
    fun longDate(d: LocalDate): String = app.sinceus.data.longDate(d)

    /**
     * Datum eines Moments: ein Tag wie [longDate], ein Zeitraum als "12. Juli bis 19. Juli 2026"
     * oder "July 12 to July 19, 2026". Im selben Jahr steht das Jahr nur einmal (Issue #77).
     */
    fun momentDate(context: Context, m: Moment): String = dateRange(context, m.date, m.lastDay)

    fun dateRange(context: Context, from: LocalDate, to: LocalDate): String {
        if (!to.isAfter(from)) return longDate(from)
        val start = if (from.year == to.year) {
            dayAndMonth(from)
        } else {
            longDate(from)
        }
        return context.getString(R.string.year_review_range, start, longDate(to))
    }

    fun mediumDate(d: LocalDate): String = app.sinceus.data.mediumDate(d)

    /** Kurzes Datum mit Wochentag, z. B. "Fr., 30. Okt. 2026" oder "Fri, Oct 30, 2026". */
    fun dateWithWeekday(d: LocalDate): String = app.sinceus.data.dateWithWeekday(d)
}
