package app.sinceus.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import app.sinceus.data.LoveMath
import app.sinceus.data.LoveSettings
import app.sinceus.data.MemoryPick
import app.sinceus.data.Moment
import app.sinceus.data.Names
import app.sinceus.data.RelationKind
import app.sinceus.data.daysBetween
import app.sinceus.data.formatNumber
import app.sinceus.data.isAfter
import app.sinceus.data.isBefore
import app.sinceus.data.plusDays
import app.sinceus.ui.countText
import app.sinceus.ui.milestoneTitleText
import app.sinceus.ui.res.Res
import app.sinceus.ui.res.days_ago
import app.sinceus.ui.res.distance_meeting
import app.sinceus.ui.res.memory_months_ago
import app.sinceus.ui.res.memory_years_ago
import app.sinceus.ui.res.names_more
import app.sinceus.ui.res.unit_days_together
import app.sinceus.ui.res.widget_countdown_days
import app.sinceus.ui.res.widget_countdown_empty
import app.sinceus.ui.res.widget_countdown_empty_hint
import app.sinceus.ui.res.widget_days_until
import app.sinceus.ui.res.widget_memory_empty
import app.sinceus.ui.res.widget_memory_empty_hint
import app.sinceus.ui.res.widget_next
import app.sinceus.ui.res.widget_today
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/*
 * Daten für die Widgets auf dem iPhone. Widgets laufen dort in einer eigenen kleinen App-Erweiterung
 * (iosApp/Widgets, Swift), die nichts selbst ausrechnet: Die App legt für die nächsten Tage fertige
 * Texte in den gemeinsamen Ordner der App-Gruppe, die Erweiterung zeigt jeden Tag den passenden
 * Eintrag. So bleiben Rechnungen und Texte an einer Stelle und gleich wie auf Android.
 */

/** So viele Tage im Voraus; danach zählt das Widget nur noch die Tage weiter, bis die App wieder offen war */
private const val WIDGET_DAYS = 45

/** Fotos der Erinnerung höchstens so viele Pixel an der längeren Seite */
internal const val WIDGET_PHOTO_PIXELS = 720

/** Ein Tag im Widget, alle Texte schon in der Sprache der App */
private class WidgetDay(
    val date: LocalDate,
    val count: String,
    val label: String,
    val next: String?,
    val progress: Float?,
    val countdownTitle: String?,
    val countdownNumber: String?,
    val countdownLabel: String?,
    val memoryTitle: String?,
    val memoryWhen: String?,
    /** Pfad des Fotos in der App; im Widget heißt es nach [photoName] */
    val memoryPhoto: String?,
)

/** Rechnet die Widget-Tage aus und gibt sie an Swift, sobald sich etwas daran ändert */
@Composable
internal fun WidgetSync(settings: LoveSettings, today: LocalDate) {
    val s = remember(settings) { settings.forWidget() }
    val meetingTitle = stringResource(Res.string.distance_meeting)
    val plan = remember(s, today, meetingTitle) {
        val meeting = s.relationship.takeIf { it.distance }?.nextMeeting?.let { Moment("meeting", meetingTitle, it) }
        val planned = s.visibleMoments + listOfNotNull(meeting)
        (0 until WIDGET_DAYS).map { d ->
            val day = today.plusDays(d.toLong())
            DayPlan(
                day = day,
                days = LoveMath.together(s.startDate, day).totalDays,
                future = s.startDate.isAfter(day),
                next = LoveMath.upcoming(s.startDate, day, 1).firstOrNull(),
                previous = LoveMath.previousMilestoneDate(s.startDate, day),
                countdown = planned.filter { !it.date.isBefore(day) }.minWithOrNull(compareBy({ it.date }, { it.title })),
                memory = MemoryPick.pick(s.visibleMoments, day),
            )
        }
    }
    val days = plan.map { p ->
        val nextTitle = p.next?.let { stringResource(Res.string.widget_next, milestoneTitleText(it)) }
        val progress = p.next?.takeIf { !p.future }?.let {
            val total = daysBetween(p.previous, it.date).coerceAtLeast(1)
            (daysBetween(p.previous, p.day).toFloat() / total).coerceIn(0f, 1f)
        }
        val countdownDays = p.countdown?.let { daysBetween(p.day, it.date) }
        WidgetDay(
            date = p.day,
            count = formatNumber(p.days),
            label = if (p.future) {
                stringResource(Res.string.widget_days_until)
            } else {
                pluralStringResource(Res.plurals.unit_days_together, p.days.coerceAtMost(Int.MAX_VALUE.toLong()).toInt())
            },
            next = nextTitle.takeIf { !p.future },
            progress = progress,
            countdownTitle = p.countdown?.title,
            countdownNumber = countdownDays?.let { if (it == 0L) stringResource(Res.string.widget_today) else formatNumber(it) },
            countdownLabel = countdownDays?.takeIf { it > 0 }?.let {
                pluralStringResource(Res.plurals.widget_countdown_days, it.coerceAtMost(Int.MAX_VALUE.toLong()).toInt())
            },
            memoryTitle = p.memory?.title,
            memoryWhen = p.memory?.let { agoText(it.date, p.day) },
            memoryPhoto = p.memory?.photoPath?.takeIf { !s.discreet },
        )
    }
    val names = s.shownNames().let { all ->
        val (few, more) = Names.shorten(all)
        if (more > 0) listOf(few.joinToString(", ") + " " + stringResource(Res.string.names_more, more)) else all
    }
    val texts = listOf(
        "countdownEmpty" to stringResource(Res.string.widget_countdown_empty),
        "countdownEmptyHint" to stringResource(Res.string.widget_countdown_empty_hint),
        "memoryEmpty" to stringResource(Res.string.widget_memory_empty),
        "memoryEmptyHint" to stringResource(Res.string.widget_memory_empty_hint),
    )
    val photos = days.mapNotNull { it.memoryPhoto }.distinct()
    val json = snapshotJson(s, names, texts, days)
    LaunchedEffect(json) {
        IosSync.services?.updateWidgets(json, photos.map { "$it\t${photoName(it)}" })
    }
}

private class DayPlan(
    val day: LocalDate,
    val days: Long,
    val future: Boolean,
    val next: app.sinceus.data.Milestone?,
    val previous: LocalDate,
    val countdown: Moment?,
    val memory: Moment?,
)

/** „vor 2 Jahren“, „vor 3 Monaten“ oder „vor 5 Tagen“, wie im Erinnerungs-Widget auf Android */
@Composable
private fun agoText(date: LocalDate, today: LocalDate): String {
    val (span, n) = MemoryPick.ago(date, today)
    val res = when (span) {
        MemoryPick.Span.YEARS -> Res.plurals.memory_years_ago
        MemoryPick.Span.MONTHS -> Res.plurals.memory_months_ago
        MemoryPick.Span.DAYS -> Res.plurals.days_ago
    }
    return countText(res, n.toLong())
}

/** Name des verkleinerten Fotos im Ordner der App-Gruppe, gleich für dasselbe Foto */
private fun photoName(path: String): String {
    val base = path.substringAfterLast('/').substringBeforeLast('.')
    val safe = base.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(80)
    return "m-$safe-${(path.hashCode().toLong() and 0xffffffffL).toString(16)}.jpg"
}

private fun snapshotJson(s: LoveSettings, names: List<String>, texts: List<Pair<String, String>>, days: List<WidgetDay>): String =
    buildString {
        append('{')
        append("\"version\":1,")
        append("\"start\":").append(str(s.startDate.toString())).append(',')
        append("\"kind\":").append(
            str(
                when (s.relationship.kind) {
                    RelationKind.LOVE -> "love"
                    RelationKind.FRIENDS -> "friends"
                    RelationKind.FAMILY -> "family"
                },
            ),
        ).append(',')
        append("\"names\":[").append(names.joinToString(",") { str(it) }).append("],")
        append("\"texts\":{").append(texts.joinToString(",") { (k, v) -> str(k) + ":" + str(v) }).append("},")
        append("\"days\":[")
        days.forEachIndexed { i, d ->
            if (i > 0) append(',')
            append('{')
            append("\"date\":").append(str(d.date.toString()))
            append(",\"count\":").append(str(d.count))
            append(",\"label\":").append(str(d.label))
            d.next?.let { append(",\"next\":").append(str(it)) }
            d.progress?.let { append(",\"progress\":").append((it * 1000).toInt() / 1000.0) }
            d.countdownTitle?.let { append(",\"countdownTitle\":").append(str(it)) }
            d.countdownNumber?.let { append(",\"countdownNumber\":").append(str(it)) }
            d.countdownLabel?.let { append(",\"countdownLabel\":").append(str(it)) }
            d.memoryTitle?.let { append(",\"memoryTitle\":").append(str(it)) }
            d.memoryWhen?.let { append(",\"memoryWhen\":").append(str(it)) }
            d.memoryPhoto?.let { append(",\"memoryPhoto\":").append(str(photoName(it))) }
            append('}')
        }
        append("]}")
    }

/** JSON-Text mit Anführungszeichen, Sonderzeichen maskiert */
private fun str(v: String): String = buildString {
    append('"')
    for (c in v) {
        when {
            c == '"' -> append("\\\"")
            c == '\\' -> append("\\\\")
            c == '\n' -> append("\\n")
            c == '\r' -> append("\\r")
            c == '\t' -> append("\\t")
            c < ' ' -> append("\\u").append(c.code.toString(16).padStart(4, '0'))
            else -> append(c)
        }
    }
    append('"')
}
