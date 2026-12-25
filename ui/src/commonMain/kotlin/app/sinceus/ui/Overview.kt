package app.sinceus.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.sinceus.data.BirthdayMath
import app.sinceus.data.CounterMath
import app.sinceus.data.FunFacts
import app.sinceus.data.LoveMath
import app.sinceus.data.LoveSettings
import app.sinceus.data.Milestone
import app.sinceus.data.MilestoneKind
import app.sinceus.data.Moment
import app.sinceus.data.MomentMath
import app.sinceus.data.RelationKind
import app.sinceus.data.YearRecapMath
import app.sinceus.data.YearReview
import app.sinceus.data.YearReviewMath
import app.sinceus.data.daysBetween
import app.sinceus.data.formatNumber
import app.sinceus.data.isAfter
import app.sinceus.data.longDate
import app.sinceus.ui.res.Res
import app.sinceus.ui.res.all_couples_text
import app.sinceus.ui.res.beginning
import app.sinceus.ui.res.days
import app.sinceus.ui.res.hours
import app.sinceus.ui.res.months
import app.sinceus.ui.res.pride_title
import app.sinceus.ui.res.recap_open
import app.sinceus.ui.res.starts_in
import app.sinceus.ui.res.stat_hours
import app.sinceus.ui.res.stat_months
import app.sinceus.ui.res.stat_weeks
import app.sinceus.ui.res.today_word
import app.sinceus.ui.res.unit_days_dative
import app.sinceus.ui.res.weeks
import app.sinceus.ui.res.year_review_moments
import app.sinceus.ui.res.year_review_range
import app.sinceus.ui.res.year_review_share
import app.sinceus.ui.res.year_review_title
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

// Übersicht der Startseite (erste Seite), auf jeder Plattform gleich. Teilen übernimmt die App.

@Composable
fun Overview(
    settings: LoveSettings,
    today: LocalDate,
    onSelect: (String) -> Unit,
    onSaveRelationship: (app.sinceus.data.Relationship) -> Unit,
    onOpenRecap: (Int) -> Unit,
    /** Startseite als Bild teilen */
    onShare: () -> Unit,
    /** Jahresrückblick als Bild teilen */
    onShareYear: (YearReview) -> Unit,
) {
    val start = settings.startDate
    val kind = settings.relationship.kind
    val together = LoveMath.together(start, today)
    val future = start.isAfter(today)
    // Jahrestage der Momente erscheinen mit, solange die Momente nicht ausgeblendet sind
    val moments = if (settings.showMoments) settings.visibleMoments else emptyList()
    val members = settings.members()
    val todays = LoveMath.milestonesOn(start, today) + MomentMath.milestonesOn(moments, today) +
        BirthdayMath.milestonesOn(members, today) + BirthdayMath.halfLifeOn(members, start, today) +
        MomentMath.plannedOn(moments, today).map { Milestone(MilestoneKind.PLANNED, 0, today, it.title) } +
        CounterMath.milestonesOn(moments, today)
    val upcoming = (
        LoveMath.upcoming(start, today, 4) + MomentMath.upcoming(moments, today, 4) + BirthdayMath.upcoming(members, today, 4) +
            BirthdayMath.halfLifeUpcoming(members, start, today).take(4) + MomentMath.planned(moments, today, 4) +
            CounterMath.upcoming(moments, today, 4)
        )
        .sortedBy { it.date }
        .take(4)
        .map { it to (null as String?) }
    val share = onShare
    // Rückblick am Jahrestag und in der Woche danach, lässt sich in den Einstellungen abschalten
    val review = if (settings.showRecap) YearReviewMath.reviewFor(start, today, moments) else null

    val expressive = LocalExpressive.current
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        if (expressive) ExpressiveHero(settings, onSelect, special = todays.isNotEmpty()) else Hero(settings, onSelect)

        // Karten als Liste: schmal untereinander, auf breiten Bildschirmen (iPhone Duo aufgeklappt,
        // iPad, Mac) abwechselnd auf zwei Spalten verteilt
        val cards = mutableListOf<@Composable () -> Unit>()
        if (together.totalDays == 0L) {
            cards += @Composable {
                if (expressive) {
                    BigCounter(stringResource(kind.forLabel), stringResource(Res.string.today_word), "", stringResource(Res.string.beginning), onShare = share)
                } else {
                    CounterCard(
                        stringResource(kind.forLabel),
                        stringResource(Res.string.today_word),
                        "",
                        stringResource(Res.string.beginning),
                        onShare = share,
                    )
                }
            }
        } else {
            cards += @Composable {
                val label = stringResource(if (future) Res.string.starts_in else kind.forLabel)
                val big = formatNumber(together.totalDays)
                val unit = pluralStringResource(Res.plurals.unit_days_dative, together.totalDays.toInt())
                val sub = periodText(together.period, dative = true)
                if (expressive) {
                    BigCounter(label, big, unit, sub, onShare = share)
                } else {
                    CounterCard(label = label, big = big, unit = unit, sub = sub, onShare = share)
                }
            }
        }
        // Im verspielten Design: Welle bis zum nächsten besonderen Tag direkt unter der Zahl
        if (expressive && upcoming.isNotEmpty()) cards += @Composable { NextWaveCard(upcoming.first().first, today) }
        if (todays.isNotEmpty()) cards += @Composable { TodayBanner(todays.map { milestoneMessageText(it) }) }
        if (settings.relationship.distance) cards += @Composable { DistanceCard(settings.relationship, today, onSaveRelationship) }
        review?.let {
            cards += @Composable {
                YearReviewCard(it, withMoments = settings.showMoments, onOpen = { onOpenRecap(it.year) }) {
                    onShareYear(it)
                }
            }
        }
        if (LocalPrideMonth.current) cards += @Composable { RainbowCard(stringResource(Res.string.pride_title), stringResource(Res.string.all_couples_text)) }
        if (!future) {
            cards += @Composable {
                if (expressive) {
                    ExpressiveStats(
                        listOf(
                            formatNumber(together.totalMonths) to stringResource(Res.string.stat_months),
                            formatNumber(together.totalWeeks) to stringResource(Res.string.stat_weeks),
                            formatNumber(together.totalDays * 24) to stringResource(Res.string.stat_hours),
                        ),
                    )
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatTile(Modifier.weight(1f), formatNumber(together.totalMonths), stringResource(Res.string.stat_months))
                        StatTile(Modifier.weight(1f), formatNumber(together.totalWeeks), stringResource(Res.string.stat_weeks))
                        StatTile(Modifier.weight(1f), formatNumber(together.totalDays * 24), stringResource(Res.string.stat_hours))
                    }
                }
            }
            if (settings.showFacts) {
                cards += @Composable {
                    FunFactsCard(
                        remember(start, today, kind, settings.hiddenFacts, members) {
                            FunFacts.all(start, today, love = kind == RelationKind.LOVE, hidden = settings.hiddenFacts, people = members)
                        },
                    )
                }
            }
        }
        // Momente mit vollem Zähler, z. B. eine Hochzeit (Issue #113)
        CounterMath.counting(moments, today).forEach { c -> cards += @Composable { MomentCounterCard(c, today) } }
        if (upcoming.isNotEmpty()) cards += @Composable { UpcomingCard(upcoming, today) }

        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val columns = if (LocalTwoColumns.current && maxWidth >= TwoColumnWidth) 2 else 1
            Column(
                Modifier
                    .offset(y = if (expressive) 8.dp else (-28).dp)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (columns == 1) {
                    cards.forEach { it() }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        for (col in 0 until columns) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                cards.filterIndexed { i, _ -> i % columns == col }.forEach { it() }
                            }
                        }
                    }
                }

                val earlier = settings.relationship.earlier.takeUnless { settings.showAll }
                Text(
                    listOfNotNull(
                        stringResource(kind.sinceLong, longDate(start)),
                        earlier?.let { (k, d) -> stringResource(k.beforeLong, longDate(d)) },
                    ).joinToString("\n"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                )
            }
        }
        Spacer(Modifier.height(72.dp))
        Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
    }
}

@Composable
fun Hero(settings: LoveSettings, onSelect: (String) -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(heroHeight()),
    ) {
        HeroPhoto(settings, Modifier.fillMaxSize())
        Box(
            Modifier
                .fillMaxSize()
                .background(PhotoScrim),
        )
        NamesOverlay(settings, Modifier.align(Alignment.BottomStart))
        if (settings.relationships.size > 1) RelationshipSwitch(settings, onSelect)
    }
}

/** Rückblick auf das vergangene Jahr mit ein paar Fotos, dem großen Rückblick und dem Knopf zum Teilen */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun YearReviewCard(review: YearReview, withMoments: Boolean, onOpen: () -> Unit, onShare: () -> Unit) {
    val photos = review.moments.mapNotNull { m -> m.photoPath?.let { it to m.frameOf(it) } }.take(3)
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp)) {
            Text(
                stringResource(Res.string.year_review_title, review.year.toString()),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                if (withMoments) {
                    pluralStringResource(Res.plurals.year_review_moments, review.moments.size, formatNumber(review.moments.size.toLong()))
                } else {
                    stringResource(Res.string.year_review_range, longDate(review.from), longDate(review.to))
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (photos.isNotEmpty()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    photos.forEach { (path, frame) ->
                        FramedPhoto(
                            model = path,
                            frame = frame,
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(12.dp)),
                        )
                    }
                }
            }
            review.moments.takeLast(3).forEach {
                Text(
                    it.title,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            FlowRow(
                Modifier.padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(onClick = onOpen) {
                    Icon(Icons.Rounded.History, null)
                    Text(stringResource(Res.string.recap_open), Modifier.padding(start = 8.dp))
                }
                FilledTonalButton(onClick = onShare) {
                    Icon(Icons.Rounded.Share, null)
                    Text(stringResource(Res.string.year_review_share), Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}

/**
 * Zähler eines Moments wie bei der Beziehung (Issue #113): Tage seit dem Moment, als Jahre, Monate
 * und Tage, dazu Monate, Wochen und Stunden in einer Zeile.
 */
@Composable
fun MomentCounterCard(m: Moment, today: LocalDate) {
    val counted = LoveMath.together(m.date, today)
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
    ) {
        Column(Modifier.padding(20.dp)) {
            Text(
                m.title.uppercase(),
                style = LabelCaps,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                if (counted.totalDays == 0L) stringResource(Res.string.today_word) else countText(Res.plurals.days, counted.totalDays),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 4.dp),
            )
            if (counted.totalDays > 0L) {
                Text(
                    periodText(counted.period),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    listOf(
                        countText(Res.plurals.months, counted.totalMonths),
                        countText(Res.plurals.weeks, counted.totalWeeks),
                        countText(Res.plurals.hours, counted.totalDays * 24),
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }
}
