package app.sinceus.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import app.sinceus.data.LoveMath
import app.sinceus.data.LoveSettings
import app.sinceus.data.Names
import app.sinceus.data.RelationKind
import app.sinceus.data.daysBetween
import app.sinceus.data.formatNumber
import app.sinceus.data.isAfter
import app.sinceus.data.longDate
import app.sinceus.ui.countText
import app.sinceus.ui.momentDateText
import app.sinceus.ui.periodText
import app.sinceus.ui.res.Res
import app.sinceus.ui.res.days_ago
import app.sinceus.ui.res.in_days
import app.sinceus.ui.res.share_text
import app.sinceus.ui.res.today_word
import app.sinceus.ui.res.unit_days_together
import app.sinceus.ui.res.widget_days_until
import app.sinceus.ui.res.year_review_moments
import app.sinceus.ui.res.year_review_range
import app.sinceus.ui.res.year_review_title
import app.sinceus.ui.sinceLong
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/*
 * Teilen als Bild auf dem iPhone, wie ShareCard.kt auf Android: gleiche Texte, gleicher Aufbau
 * (Foto oder Weinrot, Schriftzug oben, Texte von unten nach oben). Die Texte entstehen hier in der
 * Sprache der App, gezeichnet und geteilt wird in Swift (ShareCard in SinceUsApp.swift).
 *
 * Jede Zeile geht als "Art<Tab>Abstand<Tab>Text" an Swift, von unten nach oben. Der Abstand ist,
 * wie weit die nächste Zeile darüber steht (in Bildpunkten bei 1080 x 1350, wie auf Android).
 */

internal object IosShare {
    /** Gewünschtes Bild; wird gezeichnet, sobald die Texte dafür feststehen */
    val pending = mutableStateOf<ShareRequest?>(null)
}

private fun line(kind: String, gap: Int, text: String) = "$kind\t$gap\t$text"

/** Zeichnet das gewünschte Bild, sobald [IosShare.pending] gesetzt ist */
@Composable
internal fun ShareLayer(settings: LoveSettings?, today: LocalDate) {
    val request = IosShare.pending.value ?: return
    val s = settings ?: return
    val card = when (request) {
        is ShareRequest.Card -> dayCard(s, today, request.text)
        is ShareRequest.OfMoment -> momentCard(s, request, today)
        is ShareRequest.Year -> yearCard(s, request)
    }
    LaunchedEffect(request) {
        IosShare.pending.value = null
        IosSync.services?.shareCard(card.photos, card.lines, card.names, card.symbol, card.text)
    }
}

private class Card(val photos: List<String>, val lines: List<String>, val names: List<String>, val symbol: String, val text: String)

private fun symbolOf(kind: RelationKind) = when (kind) {
    RelationKind.LOVE -> "heart.fill"
    RelationKind.FRIENDS -> "person.2.fill"
    RelationKind.FAMILY -> "house.fill"
}

/** Karte der Startseite: Namen mit Herz, Tage zusammen, Zeitspanne und seit wann */
@Composable
private fun dayCard(s: LoveSettings, today: LocalDate, text: String?): Card {
    val together = LoveMath.together(s.startDate, today)
    val future = s.startDate.isAfter(today)
    val unit = if (future) {
        stringResource(Res.string.widget_days_until)
    } else {
        pluralStringResource(Res.plurals.unit_days_together, together.totalDays.coerceAtMost(Int.MAX_VALUE.toLong()).toInt())
    }
    val period = periodText(together.period)
    val lines = listOf(
        line("small", 64, stringResource(s.relationship.kind.sinceLong, longDate(s.startDate))),
        line("medium", 72, period),
        line("number", 250, formatNumber(together.totalDays) + "\t" + unit),
        line("names", 150, ""),
        line("accent", 0, ""),
    )
    val photo = s.photoFor(s.relationship.id).photoPath ?: s.photoPath
    return Card(
        photos = listOfNotNull(photo),
        lines = lines,
        names = s.memberNames(),
        symbol = symbolOf(s.relationship.kind),
        text = text ?: stringResource(Res.string.share_text, s.names, period),
    )
}

/** Ein Moment: Foto, Titel, Datum und wie lange es her ist */
@Composable
private fun momentCard(s: LoveSettings, request: ShareRequest.OfMoment, today: LocalDate): Card {
    val m = request.moment
    val days = daysBetween(m.date, today)
    val relative = when {
        days == 0L -> stringResource(Res.string.today_word)
        days > 0 -> countText(Res.plurals.days_ago, days)
        else -> countText(Res.plurals.in_days, -days)
    }
    val relation = s.relationships.firstOrNull { it.id == m.relationshipId } ?: s.relationship
    val photo = m.photoPath ?: s.photoFor(relation.id).photoPath ?: s.photoPath
    return Card(
        photos = listOfNotNull(photo),
        lines = listOf(
            line("small", 90, momentDateText(m) + " · " + relative),
            line("title", 8, m.title),
            line("namesSmall", 92, Names.join(s.memberNames(relation))),
            line("accent", 0, ""),
        ),
        names = emptyList(),
        symbol = symbolOf(relation.kind),
        text = m.title,
    )
}

/** Jahresrückblick: bis zu vier Fotos, die Zahl der Momente und das Jahr */
@Composable
private fun yearCard(s: LoveSettings, request: ShareRequest.Year): Card {
    val review = request.review
    val title = stringResource(Res.string.year_review_title, review.year.toString())
    val photos = review.moments.mapNotNull { it.photoPath }.take(4)
    return Card(
        photos = photos.ifEmpty { listOfNotNull(s.photoFor(s.relationship.id).photoPath ?: s.photoPath) },
        lines = listOf(
            line("small", 72, stringResource(Res.string.year_review_range, longDate(review.from), longDate(review.to))),
            line("count", 100, pluralStringResource(Res.plurals.year_review_moments, review.moments.size, formatNumber(review.moments.size.toLong()))),
            line("yearTitle", 150, title),
            line("namesSmall", 96, Names.join(s.memberNames())),
            line("accent", 0, ""),
        ),
        names = emptyList(),
        symbol = symbolOf(s.relationship.kind),
        text = title,
    )
}
