package app.sinceus.ui

import androidx.compose.runtime.Composable
import app.sinceus.data.CounterMath
import app.sinceus.data.Milestone
import app.sinceus.data.MilestoneKind
import app.sinceus.data.Moment
import app.sinceus.data.dayAndMonth
import app.sinceus.data.formatNumber
import app.sinceus.data.isAfter
import app.sinceus.data.longDate
import app.sinceus.ui.res.Res
import app.sinceus.ui.res.and_word
import app.sinceus.ui.res.anniversary_title
import app.sinceus.ui.res.birthday_title
import app.sinceus.ui.res.counter_milestone_title
import app.sinceus.ui.res.days
import app.sinceus.ui.res.days_dative
import app.sinceus.ui.res.half_life_title
import app.sinceus.ui.res.moment_anniversary_title
import app.sinceus.ui.res.months
import app.sinceus.ui.res.months_dative
import app.sinceus.ui.res.msg_anniversary
import app.sinceus.ui.res.msg_birthday
import app.sinceus.ui.res.msg_counter
import app.sinceus.ui.res.msg_exact
import app.sinceus.ui.res.msg_half_life
import app.sinceus.ui.res.msg_planned
import app.sinceus.ui.res.msg_together
import app.sinceus.ui.res.notify_moment
import app.sinceus.ui.res.weeks
import app.sinceus.ui.res.year_review_range
import app.sinceus.ui.res.years
import app.sinceus.ui.res.years_dative
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.PluralStringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/*
 * Texte aus Zahlen und Daten für die Bildschirme, auf jeder Plattform gleich.
 * Gegenstück zu Texts.kt der Android-App (dort für Widgets und Mitteilungen).
 */

/** „5 Tage“, „1 Jahr“ usw. mit Tausenderpunkten */
@Composable
fun countText(res: PluralStringResource, n: Long): String =
    pluralStringResource(res, n.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(), formatNumber(n))

/** „1 Jahr, 5 Monate und 3 Tage“, mit [dative] passend für „seit 5 Monaten“ */
@Composable
fun periodText(p: DatePeriod, dative: Boolean = false): String {
    val parts = buildList {
        if (p.years > 0) add(countText(if (dative) Res.plurals.years_dative else Res.plurals.years, p.years.toLong()))
        if (p.months > 0) add(countText(if (dative) Res.plurals.months_dative else Res.plurals.months, p.months.toLong()))
        if (p.days > 0 || isEmpty()) {
            add(countText(if (dative) Res.plurals.days_dative else Res.plurals.days, p.days.toLong()))
        }
    }
    // Leerzeichen selbst setzen, damit sie nicht vom Einlesen der Texte abhängen.
    // Auch Anführungszeichen weg, falls sie doch einmal durchrutschen (" y " aus Weblate)
    val and = " " + stringResource(Res.string.and_word).trim(' ', '"') + " "
    return if (parts.size == 1) parts[0] else parts.dropLast(1).joinToString(", ") + and + parts.last()
}

/** Überschrift eines besonderen Tags, z. B. „2. Jahrestag“ oder „1.000 Tage“ */
@Composable
fun milestoneTitleText(m: Milestone): String = if (CounterMath.isCounter(m)) {
    // Zähler eines Moments, z. B. „Hochzeit: 100 Tage“ (Issue #113)
    stringResource(Res.string.counter_milestone_title, m.title.orEmpty(), plainTitleText(m))
} else {
    plainTitleText(m)
}

@Composable
private fun plainTitleText(m: Milestone): String = when (m.kind) {
    MilestoneKind.YEARS -> stringResource(Res.string.anniversary_title, formatNumber(m.value))
    MilestoneKind.MONTHS -> countText(Res.plurals.months, m.value)
    MilestoneKind.DAYS -> countText(Res.plurals.days, m.value)
    MilestoneKind.WEEKS -> countText(Res.plurals.weeks, m.value)
    MilestoneKind.MOMENT -> stringResource(Res.string.moment_anniversary_title, m.title.orEmpty(), countText(Res.plurals.years, m.value))
    MilestoneKind.BIRTHDAY -> stringResource(Res.string.birthday_title, m.title.orEmpty())
    MilestoneKind.PLANNED -> m.title.orEmpty()
    MilestoneKind.HALF_LIFE -> stringResource(Res.string.half_life_title, m.title.orEmpty())
}

/** Satz zu einem besonderen Tag für das Banner auf der Startseite */
@Composable
fun milestoneMessageText(m: Milestone): String = if (CounterMath.isCounter(m)) {
    stringResource(Res.string.msg_counter, m.title.orEmpty(), plainTitleText(m))
} else {
    when (m.kind) {
        MilestoneKind.YEARS -> stringResource(Res.string.msg_anniversary, milestoneTitleText(m), countText(Res.plurals.years_dative, m.value))
        MilestoneKind.MONTHS -> stringResource(Res.string.msg_exact, milestoneTitleText(m))
        MilestoneKind.MOMENT -> stringResource(Res.string.notify_moment, countText(Res.plurals.years_dative, m.value), m.title.orEmpty())
        MilestoneKind.BIRTHDAY -> stringResource(Res.string.msg_birthday, m.title.orEmpty())
        MilestoneKind.PLANNED -> stringResource(Res.string.msg_planned, m.title.orEmpty())
        MilestoneKind.HALF_LIFE -> stringResource(Res.string.msg_half_life, m.title.orEmpty())
        else -> stringResource(Res.string.msg_together, milestoneTitleText(m))
    }
}

/** Zeitraum „12. Juli bis 19. Juli 2026“; im selben Jahr steht das Jahr nur einmal (Issue #77) */
@Composable
fun dateRangeText(from: LocalDate, to: LocalDate): String {
    if (!to.isAfter(from)) return longDate(from)
    val start = if (from.year == to.year) dayAndMonth(from) else longDate(from)
    return stringResource(Res.string.year_review_range, start, longDate(to))
}

/** Datum eines Moments: ein Tag oder ein Zeitraum */
@Composable
fun momentDateText(m: Moment): String = dateRangeText(m.date, m.lastDay)
